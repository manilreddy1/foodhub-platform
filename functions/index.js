const functions = require("firebase-functions");
const admin = require("firebase-admin");
const crypto = require("crypto");

admin.initializeApp();

const db = admin.firestore();
const MAX_DISPATCH_RADIUS_KM = 15;
const MAX_OTP_ATTEMPTS = 5;

function haversineKm(lat1, lng1, lat2, lng2) {
    const toRad = (deg) => (deg * Math.PI) / 180;
    const R = 6371;
    const dLat = toRad(lat2 - lat1);
    const dLng = toRad(lng2 - lng1);
    const a =
        Math.sin(dLat / 2) ** 2 +
        Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLng / 2) ** 2;
    return 2 * R * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function hasValidCoords(lat, lng) {
    return typeof lat === "number" && typeof lng === "number" && (lat !== 0 || lng !== 0);
}

/**
 * Notify the restaurant when a new order is created and generate a server-side delivery OTP.
 */
exports.onOrderCreated = functions.firestore
    .document("orders/{orderId}")
    .onCreate(async (snap, context) => {
        const order = snap.data() || {};
        const orderId = context.params.orderId;
        const restaurantId = order.restaurantId;

        if (!restaurantId || typeof restaurantId !== "string") {
            console.warn(`Order ${orderId} missing valid restaurantId; skipping.`);
            return null;
        }

        // Generate server-side 4-digit delivery OTP (kept private in order_secrets)
        const serverOtp = String(crypto.randomInt(1000, 10000));
        await db.collection("order_secrets").doc(orderId).set({
            deliveryOtp: serverOtp,
            attempts: 0,
            createdAt: admin.firestore.FieldValue.serverTimestamp(),
        });

        const restaurantDoc = await db.collection("restaurants").doc(restaurantId).get();
        if (!restaurantDoc.exists) {
            console.warn(`Restaurant ${restaurantId} not found for order ${orderId}.`);
            return null;
        }

        const fcmToken = restaurantDoc.data()?.fcmToken;
        if (!fcmToken) {
            console.log(`Restaurant ${restaurantId} has no FCM token registered.`);
            return null;
        }

        const payload = {
            notification: {
                title: "New Order Arrived!",
                body: `Order #${orderId} for ₹${order.totalAmount ?? 0}`,
            },
            data: {
                orderId: String(orderId),
                type: "NEW_ORDER",
            },
            token: fcmToken,
            android: {
                priority: "high",
                notification: {
                    channelId: "high_priority_orders",
                    sound: "default",
                },
            },
        };

        try {
            await admin.messaging().send(payload);
            console.log(`Pushed notification to restaurant ${restaurantId} for order ${orderId}`);
        } catch (error) {
            console.error(`Error pushing notification to restaurant ${restaurantId}:`, error);
        }
        return null;
    });

/**
 * Dispatch FCM delivery offers ONLY to APPROVED + ONLINE partners within MAX_DISPATCH_RADIUS_KM.
 */
exports.onOrderStatusChanged = functions.firestore
    .document("orders/{orderId}")
    .onUpdate(async (change, context) => {
        const newOrder = change.after.data() || {};
        const oldOrder = change.before.data() || {};
        const orderId = context.params.orderId;

        if (newOrder.status !== "READY_FOR_PICKUP" || oldOrder.status === "READY_FOR_PICKUP") {
            return null;
        }
        if (newOrder.deliveryPartnerId) {
            return null;
        }

        const [canonicalSnap, legacySnap] = await Promise.all([
            db
                .collection("delivery_partners")
                .where("approvalStatus", "==", "APPROVED")
                .where("isOnline", "==", true)
                .limit(100)
                .get(),
            db
                .collection("deliveryPartners")
                .where("approvalStatus", "==", "APPROVED")
                .where("isOnline", "==", true)
                .limit(100)
                .get(),
        ]);

        const partnerMap = new Map();
        for (const snap of [canonicalSnap, legacySnap]) {
            snap.forEach((doc) => {
                if (!partnerMap.has(doc.id)) {
                    partnerMap.set(doc.id, doc.data() || {});
                }
            });
        }

        const restLat = newOrder.restaurantLat;
        const restLng = newOrder.restaurantLng;
        const filterByDistance = hasValidCoords(restLat, restLng);

        const eligible = [];
        for (const [partnerId, data] of partnerMap.entries()) {
            const token = typeof data.fcmToken === "string" ? data.fcmToken.trim() : "";
            if (!token) continue;

            const pLat = data.currentLat ?? data.deliveryPartnerLat;
            const pLng = data.currentLng ?? data.deliveryPartnerLng;
            let distanceKm = 0;

            if (filterByDistance && hasValidCoords(pLat, pLng)) {
                distanceKm = haversineKm(restLat, restLng, pLat, pLng);
                if (distanceKm > MAX_DISPATCH_RADIUS_KM) {
                    continue;
                }
            }
            eligible.push({ partnerId, token, distanceKm });
        }

        eligible.sort((a, b) => a.distanceKm - b.distanceKm);
        const tokens = Array.from(new Set(eligible.slice(0, 25).map((p) => p.token)));

        if (tokens.length === 0) {
            console.log(`No nearby approved/online delivery partners found for order ${orderId}.`);
            return null;
        }

        const message = {
            notification: {
                title: "New Delivery Request Nearby",
                body: `Pickup ready at ${newOrder.restaurantName || "Restaurant"} • Order #${orderId}`,
            },
            data: {
                orderId: String(orderId),
                type: "DELIVERY_OFFER",
                restaurantId: String(newOrder.restaurantId || ""),
            },
            android: {
                priority: "high",
                notification: {
                    channelId: "high_priority_orders",
                    sound: "default",
                },
            },
            tokens,
        };

        try {
            const response = await admin.messaging().sendEachForMulticast(message);
            console.log(
                `Dispatched order ${orderId} to ${tokens.length} nearby approved partners (success=${response.successCount}, failure=${response.failureCount})`
            );
        } catch (error) {
            console.error(`Error dispatching delivery offer for order ${orderId}:`, error);
        }
        return null;
    });

/**
 * Atomic transactional order claim for approved & online delivery partners.
 */
exports.claimOrder = functions.https.onCall(async (data, context) => {
    if (!context.auth) {
        throw new functions.https.HttpsError("unauthenticated", "Authentication required.");
    }

    const uid = context.auth.uid;
    const orderId = typeof data?.orderId === "string" ? data.orderId.trim() : "";
    if (!orderId) {
        throw new functions.https.HttpsError("invalid-argument", "orderId is required.");
    }

    const [canonicalDoc, legacyDoc] = await Promise.all([
        db.collection("delivery_partners").doc(uid).get(),
        db.collection("deliveryPartners").doc(uid).get(),
    ]);
    const partnerData = canonicalDoc.exists ? canonicalDoc.data() : legacyDoc.exists ? legacyDoc.data() : null;

    if (!partnerData || partnerData.approvalStatus !== "APPROVED") {
        throw new functions.https.HttpsError("permission-denied", "Approved delivery partner profile required.");
    }
    if (partnerData.isOnline !== true) {
        throw new functions.https.HttpsError("failed-precondition", "Partner must be online to claim an order.");
    }

    const orderRef = db.collection("orders").doc(orderId);
    return db.runTransaction(async (tx) => {
        const orderSnap = await tx.get(orderRef);
        if (!orderSnap.exists) {
            throw new functions.https.HttpsError("not-found", "Order not found.");
        }
        const order = orderSnap.data() || {};
        if (!["PLACED", "READY_FOR_PICKUP"].includes(order.status)) {
            throw new functions.https.HttpsError("failed-precondition", "Order is not available for pickup claim.");
        }
        if (order.deliveryPartnerId && order.deliveryPartnerId !== uid) {
            throw new functions.https.HttpsError("already-exists", "Order already claimed by another partner.");
        }

        tx.update(orderRef, {
            deliveryPartnerId: uid,
            deliveryPartnerName: partnerData.name || "Delivery Partner",
            deliveryPartnerPhone: partnerData.phone || "",
            status: "DELIVERY_ASSIGNED",
            assignedAt: admin.firestore.FieldValue.serverTimestamp(),
            updatedAt: Date.now(),
        });

        return { success: true, orderId, assignedTo: uid };
    });
});

/**
 * Trusted server-side Delivery OTP verification using Admin SDK.
 */
exports.verifyDeliveryOtp = functions.https.onCall(async (data, context) => {
    if (!context.auth) {
        throw new functions.https.HttpsError("unauthenticated", "Authentication required.");
    }

    const uid = context.auth.uid;
    const orderId = typeof data?.orderId === "string" ? data.orderId.trim() : "";
    const submittedOtp = typeof data?.otp === "string" ? data.otp.trim() : "";

    if (!orderId || !submittedOtp) {
        throw new functions.https.HttpsError("invalid-argument", "orderId and otp are required.");
    }

    const orderRef = db.collection("orders").doc(orderId);
    const secretRef = db.collection("order_secrets").doc(orderId);

    return db.runTransaction(async (tx) => {
        const [orderSnap, secretSnap] = await Promise.all([tx.get(orderRef), tx.get(secretRef)]);
        if (!orderSnap.exists) {
            throw new functions.https.HttpsError("not-found", "Order not found.");
        }
        const order = orderSnap.data() || {};
        if (order.deliveryPartnerId !== uid) {
            throw new functions.https.HttpsError("permission-denied", "Only the assigned partner can complete delivery.");
        }
        if (!["PICKED_UP", "OUT_FOR_DELIVERY"].includes(order.status)) {
            throw new functions.https.HttpsError("failed-precondition", "Order must be picked up before completion.");
        }

        const secretData = secretSnap.exists ? secretSnap.data() : {};
        const attempts = secretData.attempts || 0;
        if (attempts >= MAX_OTP_ATTEMPTS) {
            throw new functions.https.HttpsError("resource-exhausted", "Maximum OTP verification attempts exceeded.");
        }

        const expectedOtp = String(secretData.deliveryOtp || order.deliveryOtp || "").trim();
        if (!expectedOtp || submittedOtp !== expectedOtp) {
            if (secretSnap.exists) {
                tx.update(secretRef, { attempts: attempts + 1 });
            }
            throw new functions.https.HttpsError("invalid-argument", "Incorrect delivery OTP.");
        }

        tx.update(orderRef, {
            status: "DELIVERED",
            deliveryOtpConfirmed: true,
            deliveryStatus: "COMPLETED",
            deliveredAt: admin.firestore.FieldValue.serverTimestamp(),
            updatedAt: Date.now(),
        });
        if (secretSnap.exists) {
            tx.update(secretRef, {
                verifiedAt: admin.firestore.FieldValue.serverTimestamp(),
                verifiedBy: uid,
            });
        }

        return { success: true, orderId, status: "DELIVERED" };
    });
});

const functions = require("firebase-functions");
const admin = require("firebase-admin");
const crypto = require("crypto");

if (!admin.apps.length) {
    admin.initializeApp();
}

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
 * Core handler for order creation:
 * 1) Generates a server-side 4-digit delivery OTP in private `order_secrets/{orderId}`.
 * 2) Delivers the OTP privately to the customer via `users/{customerId}/order_otps/{orderId}` and FCM.
 * 3) Notifies the restaurant via FCM.
 */
async function handleOrderCreated(snap, context, deps = {}) {
    const db = deps.db || admin.firestore();
    const messaging = deps.messaging || admin.messaging();
    const serverTimestamp = deps.serverTimestamp || admin.firestore.FieldValue.serverTimestamp;
    const randomInt = deps.randomInt || crypto.randomInt;

    const order = (typeof snap.data === "function" ? snap.data() : snap) || {};
    const orderId = context?.params?.orderId;
    const restaurantId = order.restaurantId;
    const customerId = order.customerId;

    if (!orderId || !restaurantId || typeof restaurantId !== "string") {
        console.warn(`Order ${orderId} missing valid restaurantId; skipping.`);
        return null;
    }

    const serverOtp = String(randomInt(1000, 10000));
    const writes = [
        db.collection("order_secrets").doc(orderId).set({
            deliveryOtp: serverOtp,
            attempts: 0,
            createdAt: serverTimestamp(),
        }),
    ];

    if (customerId && typeof customerId === "string") {
        writes.push(
            db
                .collection("users")
                .doc(customerId)
                .collection("order_otps")
                .doc(orderId)
                .set({
                    otp: serverOtp,
                    orderId: String(orderId),
                    verified: false,
                    createdAt: serverTimestamp(),
                })
        );
    }

    await Promise.all(writes);

    // Send OTP push notification to Customer if registered for FCM
    if (customerId && typeof customerId === "string") {
        const customerDoc = await db.collection("users").doc(customerId).get();
        const customerFcmToken = customerDoc.exists ? customerDoc.data()?.fcmToken : null;
        if (customerFcmToken) {
            try {
                await messaging.send({
                    notification: {
                        title: "Your FoodHub Delivery OTP",
                        body: `Share OTP ${serverOtp} with your delivery partner upon arrival for Order #${orderId}.`,
                    },
                    data: {
                        orderId: String(orderId),
                        type: "DELIVERY_OTP",
                        deliveryOtp: serverOtp,
                    },
                    token: customerFcmToken,
                    android: {
                        priority: "high",
                        notification: {
                            channelId: "high_priority_orders",
                            sound: "default",
                        },
                    },
                });
            } catch (error) {
                console.error(`Error sending OTP notification to customer ${customerId}:`, error);
            }
        }
    }

    // Notify Restaurant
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

    try {
        await messaging.send({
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
        });
        console.log(`Pushed notification to restaurant ${restaurantId} for order ${orderId}`);
    } catch (error) {
        console.error(`Error pushing notification to restaurant ${restaurantId}:`, error);
    }
    return { orderId, otpDelivered: Boolean(customerId) };
}

/**
 * Core handler for order status change:
 * Dispatches FCM delivery offers ONLY to APPROVED + ONLINE partners within MAX_DISPATCH_RADIUS_KM.
 */
async function handleOrderStatusChanged(change, context, deps = {}) {
    const db = deps.db || admin.firestore();
    const messaging = deps.messaging || admin.messaging();

    const newOrder = (typeof change.after?.data === "function" ? change.after.data() : change.after) || {};
    const oldOrder = (typeof change.before?.data === "function" ? change.before.data() : change.before) || {};
    const orderId = context?.params?.orderId;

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
        return { dispatchedCount: 0 };
    }

    try {
        const response = await messaging.sendEachForMulticast({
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
        });
        console.log(
            `Dispatched order ${orderId} to ${tokens.length} nearby approved partners (success=${response.successCount}, failure=${response.failureCount})`
        );
        return { dispatchedCount: tokens.length, successCount: response.successCount };
    } catch (error) {
        console.error(`Error dispatching delivery offer for order ${orderId}:`, error);
        return { dispatchedCount: 0, error: error.message };
    }
}

/**
 * Core handler for atomic transactional order claiming.
 */
async function handleClaimOrder(data, context, deps = {}) {
    const db = deps.db || admin.firestore();
    const serverTimestamp = deps.serverTimestamp || admin.firestore.FieldValue.serverTimestamp;
    const HttpsError = deps.HttpsError || functions.https.HttpsError;

    if (!context?.auth?.uid) {
        throw new HttpsError("unauthenticated", "Authentication required.");
    }

    const uid = context.auth.uid;
    const orderId = typeof data?.orderId === "string" ? data.orderId.trim() : "";
    if (!orderId) {
        throw new HttpsError("invalid-argument", "orderId is required.");
    }

    const [canonicalDoc, legacyDoc] = await Promise.all([
        db.collection("delivery_partners").doc(uid).get(),
        db.collection("deliveryPartners").doc(uid).get(),
    ]);
    const partnerData = canonicalDoc.exists ? canonicalDoc.data() : legacyDoc.exists ? legacyDoc.data() : null;

    if (!partnerData || partnerData.approvalStatus !== "APPROVED") {
        throw new HttpsError("permission-denied", "Approved delivery partner profile required.");
    }
    if (partnerData.isOnline !== true) {
        throw new HttpsError("failed-precondition", "Partner must be online to claim an order.");
    }

    const orderRef = db.collection("orders").doc(orderId);
    return db.runTransaction(async (tx) => {
        const orderSnap = await tx.get(orderRef);
        if (!orderSnap.exists) {
            throw new HttpsError("not-found", "Order not found.");
        }
        const order = orderSnap.data() || {};
        if (!["PLACED", "READY_FOR_PICKUP"].includes(order.status)) {
            throw new HttpsError("failed-precondition", "Order is not available for pickup claim.");
        }
        if (order.deliveryPartnerId && order.deliveryPartnerId !== uid) {
            throw new HttpsError("already-exists", "Order already claimed by another partner.");
        }

        tx.update(orderRef, {
            deliveryPartnerId: uid,
            deliveryPartnerName: partnerData.name || "Delivery Partner",
            deliveryPartnerPhone: partnerData.phone || "",
            status: "DELIVERY_ASSIGNED",
            assignedAt: serverTimestamp(),
            updatedAt: Date.now(),
        });

        return { success: true, orderId, assignedTo: uid };
    });
}

/**
 * Core handler for server-side Delivery OTP verification.
 * Commits failed-attempt increments inside the transaction before throwing outside
 * so the 5-attempt lockout persists properly instead of rolling back.
 */
async function handleVerifyDeliveryOtp(data, context, deps = {}) {
    const db = deps.db || admin.firestore();
    const serverTimestamp = deps.serverTimestamp || admin.firestore.FieldValue.serverTimestamp;
    const HttpsError = deps.HttpsError || functions.https.HttpsError;

    if (!context?.auth?.uid) {
        throw new HttpsError("unauthenticated", "Authentication required.");
    }

    const uid = context.auth.uid;
    const orderId = typeof data?.orderId === "string" ? data.orderId.trim() : "";
    const submittedOtp = typeof data?.otp === "string" ? data.otp.trim() : "";

    if (!orderId || !submittedOtp) {
        throw new HttpsError("invalid-argument", "orderId and otp are required.");
    }

    const orderRef = db.collection("orders").doc(orderId);
    const secretRef = db.collection("order_secrets").doc(orderId);

    const txResult = await db.runTransaction(async (tx) => {
        const [orderSnap, secretSnap] = await Promise.all([tx.get(orderRef), tx.get(secretRef)]);
        if (!orderSnap.exists) {
            return { ok: false, code: "not-found", message: "Order not found." };
        }
        const order = orderSnap.data() || {};
        if (order.deliveryPartnerId !== uid) {
            return { ok: false, code: "permission-denied", message: "Only the assigned partner can complete delivery." };
        }
        if (!["PICKED_UP", "OUT_FOR_DELIVERY"].includes(order.status)) {
            return { ok: false, code: "failed-precondition", message: "Order must be picked up before completion." };
        }

        const secretData = secretSnap.exists ? secretSnap.data() : {};
        const attempts = secretData.attempts || 0;
        if (attempts >= MAX_OTP_ATTEMPTS) {
            return { ok: false, code: "resource-exhausted", message: "Maximum OTP verification attempts exceeded." };
        }

        const expectedOtp = String(secretData.deliveryOtp || order.deliveryOtp || "").trim();
        if (!expectedOtp || submittedOtp !== expectedOtp) {
            const nextAttempts = attempts + 1;
            if (secretSnap.exists) {
                tx.update(secretRef, { attempts: nextAttempts });
            } else {
                tx.set(secretRef, { deliveryOtp: expectedOtp, attempts: nextAttempts }, { merge: true });
            }
            return {
                ok: false,
                code: "invalid-argument",
                message: `Incorrect delivery OTP. ${Math.max(0, MAX_OTP_ATTEMPTS - nextAttempts)} attempt(s) remaining.`,
            };
        }

        tx.update(orderRef, {
            status: "DELIVERED",
            deliveryOtpConfirmed: true,
            deliveryStatus: "COMPLETED",
            deliveredAt: serverTimestamp(),
            updatedAt: Date.now(),
        });
        if (secretSnap.exists) {
            tx.update(secretRef, {
                verifiedAt: serverTimestamp(),
                verifiedBy: uid,
            });
        }
        if (order.customerId) {
            const customerOtpRef = db
                .collection("users")
                .doc(order.customerId)
                .collection("order_otps")
                .doc(orderId);
            tx.set(
                customerOtpRef,
                { verified: true, verifiedAt: serverTimestamp() },
                { merge: true }
            );
        }

        return { ok: true, orderId, status: "DELIVERED" };
    });

    if (!txResult.ok) {
        throw new HttpsError(txResult.code, txResult.message);
    }

    return { success: true, orderId: txResult.orderId, status: txResult.status };
}

exports.onOrderCreated = functions.firestore
    .document("orders/{orderId}")
    .onCreate((snap, context) => handleOrderCreated(snap, context));

exports.onOrderStatusChanged = functions.firestore
    .document("orders/{orderId}")
    .onUpdate((change, context) => handleOrderStatusChanged(change, context));

exports.claimOrder = functions.https.onCall((data, context) =>
    handleClaimOrder(data, context)
);

exports.verifyDeliveryOtp = functions.https.onCall((data, context) =>
    handleVerifyDeliveryOtp(data, context)
);

exports._handlers = {
    handleOrderCreated,
    handleOrderStatusChanged,
    handleClaimOrder,
    handleVerifyDeliveryOtp,
    haversineKm,
    MAX_OTP_ATTEMPTS,
    MAX_DISPATCH_RADIUS_KM,
};

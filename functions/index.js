const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

const db = admin.firestore();

/**
 * Notify the restaurant when a valid new order is placed.
 */
exports.onOrderCreated = functions.firestore
    .document("orders/{orderId}")
    .onCreate(async (snap, context) => {
        const order = snap.data() || {};
        const orderId = context.params.orderId;
        const restaurantId = order.restaurantId;

        if (!restaurantId || typeof restaurantId !== "string") {
            console.warn(`Order ${orderId} missing valid restaurantId; skipping notification.`);
            return null;
        }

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
 * Dispatch FCM delivery offers to online delivery partners when an order becomes READY_FOR_PICKUP.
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

        const [primarySnap, altSnap] = await Promise.all([
            db.collection("deliveryPartners").where("isOnline", "==", true).limit(50).get(),
            db.collection("delivery_partners").where("isOnline", "==", true).limit(50).get(),
        ]);

        const tokens = new Set();
        for (const snap of [primarySnap, altSnap]) {
            snap.forEach((doc) => {
                const token = doc.data()?.fcmToken;
                if (typeof token === "string" && token.trim().length > 0) {
                    tokens.add(token.trim());
                }
            });
        }

        if (tokens.size === 0) {
            console.log(`No online delivery partner FCM tokens found for order ${orderId}.`);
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
            tokens: Array.from(tokens),
        };

        try {
            const response = await admin.messaging().sendEachForMulticast(message);
            console.log(
                `Dispatched order ${orderId} to ${tokens.size} partners (success=${response.successCount}, failure=${response.failureCount})`
            );
        } catch (error) {
            console.error(`Error dispatching delivery offer for order ${orderId}:`, error);
        }
        return null;
    });

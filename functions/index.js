const functions = require("firebase-functions");
const admin = require("firebase-admin");
admin.initializeApp();

exports.onOrderCreated = functions.firestore
    .document("orders/{orderId}")
    .onCreate(async (snap, context) => {
        const order = snap.data();
        const restaurantId = order.restaurantId;

        // 1. Send Notification to Restaurant
        const restaurantDoc = await admin.firestore().collection("restaurants").doc(restaurantId).get();
        const fcmToken = restaurantDoc.data()?.fcmToken;

        if (fcmToken) {
            const payload = {
                notification: {
                    title: "New Order Arrived!",
                    body: `Order #${context.params.orderId} for ${order.totalAmount}`,
                },
                data: {
                    orderId: context.params.orderId,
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
                console.log(`Pushed notification to restaurant: ${restaurantId}`);
            } catch (error) {
                console.error("Error pushing notification to restaurant:", error);
            }
        }
    });

exports.onOrderStatusChanged = functions.firestore
    .document("orders/{orderId}")
    .onUpdate(async (change, context) => {
        const newOrder = change.after.data();
        const oldOrder = change.before.data();
        
        if (newOrder.status === "READY_FOR_PICKUP" && oldOrder.status !== "READY_FOR_PICKUP") {
            // Logic to find online delivery partners and send them an FCM push can go here
        }
    });

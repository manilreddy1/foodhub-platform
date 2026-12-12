import { readFileSync } from "node:fs";
import { resolve, dirname } from "node:path";
import { fileURLToPath } from "node:url";
import { after, before, beforeEach, describe, it } from "node:test";
import {
    assertFails,
    assertSucceeds,
    initializeTestEnvironment,
} from "@firebase/rules-unit-testing";
import { doc, getDoc, setDoc, updateDoc } from "firebase/firestore";

const __dirname = dirname(fileURLToPath(import.meta.url));
const RULES_PATH = resolve(__dirname, "../../firestore.rules");

let testEnv;

before(async () => {
    testEnv = await initializeTestEnvironment({
        projectId: "demo-foodhub",
        firestore: {
            rules: readFileSync(RULES_PATH, "utf8"),
            host: "127.0.0.1",
            port: 8080,
        },
    });
});

beforeEach(async () => {
    await testEnv.clearFirestore();
});

after(async () => {
    await testEnv.cleanup();
});

describe("FoodHub Firestore Security Rules", () => {
    it("denies unauthenticated reads and writes", async () => {
        const anonDb = testEnv.unauthenticatedContext().firestore();
        await assertFails(getDoc(doc(anonDb, "orders/ord-1")));
        await assertFails(getDoc(doc(anonDb, "restaurants/rest-1")));
        await assertFails(setDoc(doc(anonDb, "users/u1"), { role: "CUSTOMER" }));
    });

    it("blocks client-side admin and partner role escalation on users collection", async () => {
        const userDb = testEnv.authenticatedContext("cust-1").firestore();
        await assertFails(
            setDoc(doc(userDb, "users/cust-1"), {
                uid: "cust-1",
                role: "SUPER_ADMIN",
                isAdmin: false,
            })
        );
        await assertFails(
            setDoc(doc(userDb, "users/cust-1"), {
                uid: "cust-1",
                role: "DELIVERY_PARTNER",
                isAdmin: false,
            })
        );
        await assertFails(
            setDoc(doc(userDb, "users/cust-1"), {
                uid: "cust-1",
                role: "CUSTOMER",
                isAdmin: true,
            })
        );
        await assertSucceeds(
            setDoc(doc(userDb, "users/cust-1"), {
                uid: "cust-1",
                role: "CUSTOMER",
                isAdmin: false,
            })
        );
    });

    it("prevents pending delivery partner applications from reading or claiming open orders", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "orders/ord-open"), {
                customerId: "cust-a",
                restaurantId: "rest-1",
                status: "READY_FOR_PICKUP",
                totalAmount: 250,
                deliveryPartnerId: "",
            });
        });

        const attackerDb = testEnv.authenticatedContext("attacker-1").firestore();
        await assertSucceeds(
            setDoc(doc(attackerDb, "delivery_partners/attacker-1"), {
                partnerId: "attacker-1",
                approvalStatus: "PENDING",
                approved: false,
                isOnline: true,
            })
        );

        await assertFails(getDoc(doc(attackerDb, "orders/ord-open")));
        await assertFails(
            updateDoc(doc(attackerDb, "orders/ord-open"), {
                deliveryPartnerId: "attacker-1",
                status: "DELIVERY_ASSIGNED",
            })
        );
    });

    it("isolates orders, nested in-order chats, and private customer OTPs", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "orders/ord-1"), {
                customerId: "cust-a",
                restaurantId: "rest-1",
                deliveryPartnerId: "drv-1",
                status: "OUT_FOR_DELIVERY",
                totalAmount: 250,
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-1/chats/msg-1"), {
                senderId: "cust-a",
                text: "Please ring the bell",
            });
            await setDoc(doc(ctx.firestore(), "users/cust-a/order_otps/ord-1"), {
                otp: "4829",
                orderId: "ord-1",
            });
            await setDoc(doc(ctx.firestore(), "order_secrets/ord-1"), {
                deliveryOtp: "4829",
                attempts: 0,
            });
        });

        const custADb = testEnv.authenticatedContext("cust-a").firestore();
        const drvDb = testEnv.authenticatedContext("drv-1").firestore();
        const custBDb = testEnv.authenticatedContext("cust-b").firestore();

        // Nested chats allow participants only
        await assertSucceeds(getDoc(doc(custADb, "orders/ord-1")));
        await assertSucceeds(getDoc(doc(custADb, "orders/ord-1/chats/msg-1")));
        await assertSucceeds(
            setDoc(doc(drvDb, "orders/ord-1/chats/msg-2"), {
                senderId: "drv-1",
                text: "On my way!",
            })
        );
        await assertFails(getDoc(doc(custBDb, "orders/ord-1")));
        await assertFails(getDoc(doc(custBDb, "orders/ord-1/chats/msg-1")));
        await assertFails(
            setDoc(doc(custBDb, "orders/ord-1/chats/msg-3"), {
                senderId: "cust-b",
                text: "Unauthorized message",
            })
        );

        // Customer reads their own OTP; partner & other customers cannot read or write OTPs/secrets
        await assertSucceeds(getDoc(doc(custADb, "users/cust-a/order_otps/ord-1")));
        await assertFails(getDoc(doc(drvDb, "users/cust-a/order_otps/ord-1")));
        await assertFails(getDoc(doc(custBDb, "users/cust-a/order_otps/ord-1")));
        await assertFails(setDoc(doc(custADb, "users/cust-a/order_otps/ord-1"), { otp: "0000" }));
        await assertFails(getDoc(doc(custADb, "order_secrets/ord-1")));
        await assertFails(getDoc(doc(drvDb, "order_secrets/ord-1")));
    });

    it("prevents customers from approving restaurants or editing menus", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "restaurants/rest-1"), {
                ownerUid: "owner-1",
                approvalStatus: "PENDING",
                approved: false,
            });
        });

        const custDb = testEnv.authenticatedContext("cust-1").firestore();
        const ownerDb = testEnv.authenticatedContext("owner-1").firestore();
        const adminDb = testEnv.authenticatedContext("adm-1", { admin: true }).firestore();

        await assertFails(updateDoc(doc(custDb, "restaurants/rest-1"), { approved: true }));
        await assertFails(setDoc(doc(custDb, "restaurants/rest-1/menu/m1"), { name: "Pizza", price: 100 }));
        await assertFails(updateDoc(doc(ownerDb, "restaurants/rest-1"), { approved: true }));

        await assertSucceeds(setDoc(doc(ownerDb, "restaurants/rest-1/menu/m1"), { name: "Pizza", price: 100 }));
        await assertSucceeds(updateDoc(doc(adminDb, "restaurants/rest-1"), { approved: true, approvalStatus: "APPROVED" }));
    });

    it("enforces Cloud Functions for order claiming and delivery OTP completion", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "delivery_partners/drv-1"), {
                partnerId: "drv-1",
                aadhaarNumber: "123456789012",
                approvalStatus: "APPROVED",
                isOnline: true,
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-2"), {
                customerId: "cust-1",
                restaurantId: "rest-1",
                deliveryPartnerId: "",
                status: "READY_FOR_PICKUP",
                totalAmount: 300,
            });
        });

        const custDb = testEnv.authenticatedContext("cust-1").firestore();
        const drvDb = testEnv.authenticatedContext("drv-1").firestore();
        const adminDb = testEnv.authenticatedContext("adm-1", { admin: true }).firestore();

        // Customer cannot read partner PII
        await assertFails(getDoc(doc(custDb, "delivery_partners/drv-1")));
        await assertSucceeds(getDoc(doc(drvDb, "delivery_partners/drv-1")));

        // Direct client-side claiming is blocked (must go through claimOrder Cloud Function)
        await assertFails(
            updateDoc(doc(drvDb, "orders/ord-2"), {
                deliveryPartnerId: "drv-1",
                status: "DELIVERY_ASSIGNED",
            })
        );

        // Simulate trusted Admin SDK claim via claimOrder
        await assertSucceeds(
            updateDoc(doc(adminDb, "orders/ord-2"), {
                deliveryPartnerId: "drv-1",
                status: "DELIVERY_ASSIGNED",
            })
        );

        // Assigned approved partner can progress to OUT_FOR_DELIVERY
        await assertSucceeds(
            updateDoc(doc(drvDb, "orders/ord-2"), {
                status: "OUT_FOR_DELIVERY",
            })
        );

        // Client MUST NOT assert deliveryOtpConfirmed or mark DELIVERED directly
        await assertFails(
            updateDoc(doc(drvDb, "orders/ord-2"), {
                status: "DELIVERED",
                deliveryOtpConfirmed: true,
            })
        );

        // Trusted Admin / verifyDeliveryOtp backend CAN mark DELIVERED
        await assertSucceeds(
            updateDoc(doc(adminDb, "orders/ord-2"), {
                status: "DELIVERED",
                deliveryOtpConfirmed: true,
            })
        );
    });

    it("rejects invalid status transition jumps by delivery partners and restaurants", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "delivery_partners/drv-1"), {
                partnerId: "drv-1",
                approvalStatus: "APPROVED",
                isOnline: true,
            });
            await setDoc(doc(ctx.firestore(), "restaurants/rest-1"), {
                ownerUid: "owner-1",
                approvalStatus: "APPROVED",
                approved: true,
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-placed"), {
                customerId: "cust-1",
                restaurantId: "rest-1",
                deliveryPartnerId: "drv-1",
                status: "PLACED",
                totalAmount: 200,
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-ofd"), {
                customerId: "cust-1",
                restaurantId: "rest-1",
                deliveryPartnerId: "drv-1",
                status: "OUT_FOR_DELIVERY",
                totalAmount: 200,
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-done"), {
                customerId: "cust-1",
                restaurantId: "rest-1",
                deliveryPartnerId: "drv-1",
                status: "DELIVERED",
                deliveryOtpConfirmed: true,
                totalAmount: 200,
            });
        });

        const drvDb = testEnv.authenticatedContext("drv-1").firestore();
        const ownerDb = testEnv.authenticatedContext("owner-1").firestore();

        // Invalid delivery-partner status jumps
        await assertFails(updateDoc(doc(drvDb, "orders/ord-placed"), { status: "DELIVERED" }));
        await assertFails(updateDoc(doc(drvDb, "orders/ord-placed"), { status: "CANCELLED" }));
        await assertFails(updateDoc(doc(drvDb, "orders/ord-ofd"), { status: "PLACED" }));
        await assertFails(updateDoc(doc(drvDb, "orders/ord-ofd"), { status: "PICKED_UP" }));
        await assertFails(updateDoc(doc(drvDb, "orders/ord-ofd"), { status: "CANCELLED" }));
        await assertFails(updateDoc(doc(drvDb, "orders/ord-done"), { status: "OUT_FOR_DELIVERY" }));

        // Invalid restaurant status jumps
        await assertFails(updateDoc(doc(ownerDb, "orders/ord-placed"), { status: "DELIVERED" }));
        await assertFails(updateDoc(doc(ownerDb, "orders/ord-done"), { status: "PLACED" }));
    });

    it("enforces immediate access denial upon custom-claim revocation", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "restaurants/rest-1"), {
                ownerUid: "owner-1",
                approvalStatus: "PENDING",
                approved: false,
            });
            await setDoc(doc(ctx.firestore(), "audit_logs/log-1"), {
                action: "BOOT",
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-open"), {
                customerId: "cust-1",
                restaurantId: "rest-1",
                deliveryPartnerId: "",
                status: "READY_FOR_PICKUP",
                totalAmount: 180,
            });
        });

        // Admin custom claim active -> allowed
        const activeAdminDb = testEnv.authenticatedContext("adm-revoke", { admin: true }).firestore();
        await assertSucceeds(getDoc(doc(activeAdminDb, "audit_logs/log-1")));

        // Admin custom claim revoked -> immediately denied
        const revokedAdminDb = testEnv.authenticatedContext("adm-revoke", { admin: false }).firestore();
        await assertFails(getDoc(doc(revokedAdminDb, "audit_logs/log-1")));
        await assertFails(updateDoc(doc(revokedAdminDb, "restaurants/rest-1"), { approved: true }));

        // Delivery partner custom claim active -> can read open orders
        const activePartnerClaimDb = testEnv.authenticatedContext("drv-claim", { role: "DELIVERY_PARTNER" }).firestore();
        await assertSucceeds(getDoc(doc(activePartnerClaimDb, "orders/ord-open")));

        // Delivery partner custom claim revoked -> immediately denied
        const revokedPartnerClaimDb = testEnv.authenticatedContext("drv-claim", {}).firestore();
        await assertFails(getDoc(doc(revokedPartnerClaimDb, "orders/ord-open")));
    });

    it("blocks deactivated or offline delivery partners from reading or progressing orders", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "delivery_partners/drv-1"), {
                partnerId: "drv-1",
                approvalStatus: "APPROVED",
                isOnline: true,
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-open"), {
                customerId: "cust-1",
                restaurantId: "rest-1",
                deliveryPartnerId: "",
                status: "READY_FOR_PICKUP",
                totalAmount: 220,
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-assigned"), {
                customerId: "cust-1",
                restaurantId: "rest-1",
                deliveryPartnerId: "drv-1",
                status: "DELIVERY_ASSIGNED",
                totalAmount: 220,
            });
        });

        const drvDb = testEnv.authenticatedContext("drv-1", { role: "DELIVERY_PARTNER" }).firestore();
        const adminDb = testEnv.authenticatedContext("adm-1", { admin: true }).firestore();

        // While APPROVED & online, partner can read open orders
        await assertSucceeds(getDoc(doc(drvDb, "orders/ord-open")));

        // Partner goes offline -> cannot read open dispatch orders
        await assertSucceeds(updateDoc(doc(drvDb, "delivery_partners/drv-1"), { isOnline: false }));
        await assertFails(getDoc(doc(drvDb, "orders/ord-open")));

        // Admin suspends/deactivates partner -> denied even if token still carries old role claim
        await assertSucceeds(
            updateDoc(doc(adminDb, "delivery_partners/drv-1"), {
                approvalStatus: "SUSPENDED",
                isOnline: true,
            })
        );
        await assertFails(getDoc(doc(drvDb, "orders/ord-open")));
        await assertFails(updateDoc(doc(drvDb, "orders/ord-assigned"), { status: "PICKED_UP" }));

        // Suspended partner cannot reactivate themselves
        await assertFails(
            updateDoc(doc(drvDb, "delivery_partners/drv-1"), { approvalStatus: "APPROVED" })
        );
    });
});

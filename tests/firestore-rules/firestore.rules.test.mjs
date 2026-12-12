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

    it("prevents pending delivery partner applications from claiming or reading open orders", async () => {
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
        // Create a PENDING delivery partner application
        await assertSucceeds(
            setDoc(doc(attackerDb, "delivery_partners/attacker-1"), {
                partnerId: "attacker-1",
                approvalStatus: "PENDING",
                approved: false,
                isOnline: true,
            })
        );

        // Pending partner MUST NOT read or claim open orders
        await assertFails(getDoc(doc(attackerDb, "orders/ord-open")));
        await assertFails(
            updateDoc(doc(attackerDb, "orders/ord-open"), {
                deliveryPartnerId: "attacker-1",
                status: "DELIVERY_ASSIGNED",
            })
        );
    });

    it("isolates orders and nested in-order chats between participants and non-participants", async () => {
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
        });

        const custADb = testEnv.authenticatedContext("cust-a").firestore();
        const drvDb = testEnv.authenticatedContext("drv-1").firestore();
        const custBDb = testEnv.authenticatedContext("cust-b").firestore();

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

    it("allows approved online partner to claim order and blocks client-asserted DELIVERED status", async () => {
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

        // Approved & online partner can claim unassigned order and progress to OUT_FOR_DELIVERY
        await assertSucceeds(
            updateDoc(doc(drvDb, "orders/ord-2"), {
                deliveryPartnerId: "drv-1",
                status: "DELIVERY_ASSIGNED",
            })
        );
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
});

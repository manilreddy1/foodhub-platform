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

    it("blocks client-side admin role escalation on users collection", async () => {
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

    it("isolates orders between unrelated customers", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "orders/ord-1"), {
                customerId: "cust-a",
                restaurantId: "rest-1",
                status: "PLACED",
                totalAmount: 250,
                deliveryPartnerId: "",
            });
        });

        const custADb = testEnv.authenticatedContext("cust-a").firestore();
        const custBDb = testEnv.authenticatedContext("cust-b").firestore();

        await assertSucceeds(getDoc(doc(custADb, "orders/ord-1")));
        await assertFails(getDoc(doc(custBDb, "orders/ord-1")));
        await assertFails(updateDoc(doc(custBDb, "orders/ord-1"), { status: "CANCELLED" }));
        await assertFails(updateDoc(doc(custADb, "orders/ord-1"), { status: "DELIVERED" }));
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

    it("protects delivery partner PII and requires OTP confirmation for DELIVERED", async () => {
        await testEnv.withSecurityRulesDisabled(async (ctx) => {
            await setDoc(doc(ctx.firestore(), "deliveryPartners/drv-1"), {
                partnerId: "drv-1",
                aadhaarNumber: "123456789012",
                approvalStatus: "APPROVED",
            });
            await setDoc(doc(ctx.firestore(), "orders/ord-2"), {
                customerId: "cust-1",
                restaurantId: "rest-1",
                deliveryPartnerId: "drv-1",
                status: "OUT_FOR_DELIVERY",
                totalAmount: 300,
            });
        });

        const custDb = testEnv.authenticatedContext("cust-1").firestore();
        const drvDb = testEnv.authenticatedContext("drv-1", { role: "DELIVERY_PARTNER" }).firestore();

        await assertFails(getDoc(doc(custDb, "deliveryPartners/drv-1")));
        await assertSucceeds(getDoc(doc(drvDb, "deliveryPartners/drv-1")));

        await assertFails(updateDoc(doc(drvDb, "orders/ord-2"), { status: "DELIVERED" }));
        await assertSucceeds(
            updateDoc(doc(drvDb, "orders/ord-2"), {
                status: "DELIVERED",
                deliveryOtpConfirmed: true,
            })
        );
    });
});

import assert from "node:assert/strict";
import { beforeEach, describe, it } from "node:test";
import { createRequire } from "node:module";

const require = createRequire(import.meta.url);
const { _handlers } = require("../index.js");

class MockHttpsError extends Error {
    constructor(code, message) {
        super(message);
        this.code = code;
    }
}

/**
 * Lightweight transactional in-memory Firestore supporting `runTransaction`
 * atomicity & rollback-on-throw so transaction bugs fail tests accurately.
 */
function createMockFirestore(initialDocs = {}) {
    const store = new Map();
    for (const [path, data] of Object.entries(initialDocs)) {
        store.set(path, structuredClone(data));
    }

    let txQueue = Promise.resolve();

    function makeDocRef(path, activeStore = store, txWrites = null) {
        return {
            id: path.split("/").pop(),
            path,
            collection(sub) {
                return makeCollectionRef(`${path}/${sub}`, activeStore, txWrites);
            },
            async get() {
                const exists = activeStore.has(path);
                const data = exists ? structuredClone(activeStore.get(path)) : undefined;
                return { id: this.id, exists, data: () => data };
            },
            async set(data, opts) {
                const prev = activeStore.get(path) || {};
                const next = opts?.merge ? { ...prev, ...data } : { ...data };
                if (txWrites) txWrites.push({ op: "set", path, data: next });
                else activeStore.set(path, structuredClone(next));
            },
            async update(data) {
                if (!activeStore.has(path)) throw new Error(`No document at ${path}`);
                const next = { ...activeStore.get(path), ...data };
                if (txWrites) txWrites.push({ op: "set", path, data: next });
                else activeStore.set(path, structuredClone(next));
            },
        };
    }

    function makeCollectionRef(prefix, activeStore = store, txWrites = null) {
        const filters = [];
        return {
            doc(id) {
                return makeDocRef(`${prefix}/${id}`, activeStore, txWrites);
            },
            where(field, op, value) {
                filters.push({ field, op, value });
                return this;
            },
            limit() {
                return this;
            },
            async get() {
                const docs = [];
                for (const [k, v] of activeStore.entries()) {
                    if (!k.startsWith(`${prefix}/`)) continue;
                    const rest = k.slice(prefix.length + 1);
                    if (rest.includes("/")) continue;
                    const match = filters.every((f) => (f.op === "==" ? v[f.field] === f.value : true));
                    if (match) {
                        docs.push({ id: rest, exists: true, data: () => structuredClone(v) });
                    }
                }
                return {
                    forEach(cb) {
                        docs.forEach(cb);
                    },
                };
            },
        };
    }

    return {
        _store: store,
        collection(name) {
            return makeCollectionRef(name);
        },
        runTransaction(fn) {
            // Serialize transactions sequentially like Firestore optimistic/pessimistic locking
            const run = txQueue.then(async () => {
                const stagedWrites = [];
                const tx = {
                    async get(docRef) {
                        return makeDocRef(docRef.path).get();
                    },
                    update(docRef, data) {
                        if (!store.has(docRef.path)) throw new Error(`Missing doc ${docRef.path}`);
                        const next = { ...store.get(docRef.path), ...data };
                        stagedWrites.push({ path: docRef.path, data: next });
                    },
                    set(docRef, data, opts) {
                        const prev = store.get(docRef.path) || {};
                        const next = opts?.merge ? { ...prev, ...data } : { ...data };
                        stagedWrites.push({ path: docRef.path, data: next });
                    },
                };
                const result = await fn(tx);
                // Commit staged writes only if fn returns without throwing
                for (const w of stagedWrites) {
                    store.set(w.path, structuredClone(w.data));
                }
                return result;
            });
            txQueue = run.catch(() => {});
            return run;
        },
    };
}

describe("Cloud Functions Security & Dispatch Handlers", () => {
    let db;
    let sentMessages;
    let multicastMessages;
    let deps;

    beforeEach(() => {
        sentMessages = [];
        multicastMessages = [];
        db = createMockFirestore({
            "users/cust-1": { uid: "cust-1", fcmToken: "cust-fcm-1" },
            "restaurants/rest-1": { name: "Spice Hub", fcmToken: "rest-fcm-1" },
            "delivery_partners/drv-1": {
                name: "Ravi",
                phone: "+919000000001",
                approvalStatus: "APPROVED",
                isOnline: true,
                currentLat: 12.972,
                currentLng: 77.595,
                fcmToken: "drv1-fcm",
            },
            "delivery_partners/drv-2": {
                name: "Kiran",
                phone: "+919000000002",
                approvalStatus: "APPROVED",
                isOnline: true,
                currentLat: 12.975,
                currentLng: 77.598,
                fcmToken: "drv2-fcm",
            },
            "delivery_partners/drv-pending": {
                name: "Pending Driver",
                approvalStatus: "PENDING",
                isOnline: true,
                currentLat: 12.972,
                currentLng: 77.595,
                fcmToken: "pending-fcm",
            },
            "delivery_partners/drv-far": {
                name: "Far Driver",
                approvalStatus: "APPROVED",
                isOnline: true,
                currentLat: 13.5, // > 50km away
                currentLng: 78.2,
                fcmToken: "far-fcm",
            },
            "delivery_partners/drv-offline": {
                name: "Offline Driver",
                approvalStatus: "APPROVED",
                isOnline: false,
                currentLat: 12.972,
                currentLng: 77.595,
                fcmToken: "offline-fcm",
            },
            "orders/ord-1": {
                customerId: "cust-1",
                restaurantId: "rest-1",
                restaurantName: "Spice Hub",
                restaurantLat: 12.9716,
                restaurantLng: 77.5946,
                status: "READY_FOR_PICKUP",
                totalAmount: 420,
                deliveryPartnerId: "",
            },
        });
        deps = {
            db,
            serverTimestamp: () => "SERVER_TIMESTAMP",
            HttpsError: MockHttpsError,
            randomInt: () => 4829,
            messaging: {
                async send(msg) {
                    sentMessages.push(msg);
                    return "msg-id";
                },
                async sendEachForMulticast(msg) {
                    multicastMessages.push(msg);
                    return { successCount: msg.tokens.length, failureCount: 0 };
                },
            },
        };
    });

    it("onOrderCreated stores OTP in order_secrets and delivers it privately to customer", async () => {
        await _handlers.handleOrderCreated(
            { data: () => db._store.get("orders/ord-1") },
            { params: { orderId: "ord-1" } },
            deps
        );

        const secret = db._store.get("order_secrets/ord-1");
        const customerOtp = db._store.get("users/cust-1/order_otps/ord-1");
        const publicOrder = db._store.get("orders/ord-1");

        assert.equal(secret.deliveryOtp, "4829");
        assert.equal(secret.attempts, 0);
        assert.equal(customerOtp.otp, "4829");
        assert.equal(customerOtp.verified, false);
        assert.equal(publicOrder.deliveryOtp, undefined);
        assert.equal(sentMessages.length, 2);
        assert.equal(sentMessages[0].token, "cust-fcm-1");
        assert.equal(sentMessages[0].data.deliveryOtp, "4829");
        assert.equal(sentMessages[1].token, "rest-fcm-1");
    });

    it("onOrderStatusChanged dispatches only to nearby APPROVED and ONLINE partners", async () => {
        const res = await _handlers.handleOrderStatusChanged(
            {
                before: { data: () => ({ status: "PREPARING" }) },
                after: { data: () => db._store.get("orders/ord-1") },
            },
            { params: { orderId: "ord-1" } },
            deps
        );

        assert.equal(res.dispatchedCount, 2);
        assert.deepEqual(multicastMessages[0].tokens.sort(), ["drv1-fcm", "drv2-fcm"]);
    });

    it("claimOrder rejects unauthenticated, unapproved, offline, and concurrent second claims", async () => {
        await assert.rejects(
            () => _handlers.handleClaimOrder({ orderId: "ord-1" }, {}, deps),
            (err) => err.code === "unauthenticated"
        );
        await assert.rejects(
            () => _handlers.handleClaimOrder({ orderId: "ord-1" }, { auth: { uid: "drv-pending" } }, deps),
            (err) => err.code === "permission-denied"
        );
        await assert.rejects(
            () => _handlers.handleClaimOrder({ orderId: "ord-1" }, { auth: { uid: "drv-offline" } }, deps),
            (err) => err.code === "failed-precondition"
        );

        // Simulate concurrent claims from two eligible drivers
        const results = await Promise.allSettled([
            _handlers.handleClaimOrder({ orderId: "ord-1" }, { auth: { uid: "drv-1" } }, deps),
            _handlers.handleClaimOrder({ orderId: "ord-1" }, { auth: { uid: "drv-2" } }, deps),
        ]);

        const fulfilled = results.filter((r) => r.status === "fulfilled");
        const rejected = results.filter((r) => r.status === "rejected");

        assert.equal(fulfilled.length, 1);
        assert.equal(rejected.length, 1);
        assert.equal(rejected[0].reason.code, "failed-precondition"); // status transitioned to DELIVERY_ASSIGNED
        assert.equal(db._store.get("orders/ord-1").deliveryPartnerId, "drv-1");
        assert.equal(db._store.get("orders/ord-1").status, "DELIVERY_ASSIGNED");
    });

    it("verifyDeliveryOtp commits failed attempts, locks after 5 tries, rejects unauthorized drivers, and succeeds on valid OTP", async () => {
        await _handlers.handleOrderCreated(
            { data: () => db._store.get("orders/ord-1") },
            { params: { orderId: "ord-1" } },
            deps
        );
        await _handlers.handleClaimOrder({ orderId: "ord-1" }, { auth: { uid: "drv-1" } }, deps);
        db._store.set("orders/ord-1", { ...db._store.get("orders/ord-1"), status: "OUT_FOR_DELIVERY" });

        // Wrong driver cannot verify
        await assert.rejects(
            () => _handlers.handleVerifyDeliveryOtp({ orderId: "ord-1", otp: "4829" }, { auth: { uid: "drv-2" } }, deps),
            (err) => err.code === "permission-denied"
        );

        // 5 wrong OTP attempts MUST persist attempts=1..5 despite throwing HttpsError
        for (let i = 1; i <= 5; i++) {
            await assert.rejects(
                () => _handlers.handleVerifyDeliveryOtp({ orderId: "ord-1", otp: "0000" }, { auth: { uid: "drv-1" } }, deps),
                (err) => err.code === "invalid-argument"
            );
            assert.equal(db._store.get("order_secrets/ord-1").attempts, i);
        }

        // 6th attempt is locked out even if correct OTP is provided
        await assert.rejects(
            () => _handlers.handleVerifyDeliveryOtp({ orderId: "ord-1", otp: "4829" }, { auth: { uid: "drv-1" } }, deps),
            (err) => err.code === "resource-exhausted"
        );

        // Reset secret attempts and verify happy path
        db._store.set("order_secrets/ord-1", { deliveryOtp: "4829", attempts: 0 });
        const okRes = await _handlers.handleVerifyDeliveryOtp(
            { orderId: "ord-1", otp: "4829" },
            { auth: { uid: "drv-1" } },
            deps
        );
        assert.equal(okRes.success, true);
        assert.equal(db._store.get("orders/ord-1").status, "DELIVERED");
        assert.equal(db._store.get("orders/ord-1").deliveryOtpConfirmed, true);
        assert.equal(db._store.get("users/cust-1/order_otps/ord-1").verified, true);
        assert.equal(db._store.get("order_secrets/ord-1").invalidated, true);

        // Reuse after verification is blocked
        await assert.rejects(
            () => _handlers.handleVerifyDeliveryOtp({ orderId: "ord-1", otp: "4829" }, { auth: { uid: "drv-1" } }, deps),
            (err) => err.code === "failed-precondition"
        );
    });

    it("tracks FCM OTP delivery failures and enforces resend cooldown, rate limit, and OTP expiry", async () => {
        let fakeClock = 1_000_000;
        let nextOtp = 4829;
        const failingDeps = {
            ...deps,
            now: () => fakeClock,
            randomInt: () => nextOtp,
            messaging: {
                async send() {
                    throw new Error("messaging/registration-token-not-registered");
                },
                async sendEachForMulticast() {
                    return { successCount: 0, failureCount: 0 };
                },
            },
        };

        await _handlers.handleOrderCreated(
            { data: () => db._store.get("orders/ord-1") },
            { params: { orderId: "ord-1" } },
            failingDeps
        );

        // FCM error is recorded in both order_secrets and user's private order_otps
        const secretAfterFail = db._store.get("order_secrets/ord-1");
        const custOtpAfterFail = db._store.get("users/cust-1/order_otps/ord-1");
        assert.equal(secretAfterFail.fcmDeliveryStatus, "FAILED");
        assert.match(secretAfterFail.fcmError, /registration-token-not-registered/);
        assert.equal(custOtpAfterFail.fcmDeliveryStatus, "FAILED");

        // Another user cannot trigger resend
        await assert.rejects(
            () => _handlers.handleResendDeliveryOtp({ orderId: "ord-1" }, { auth: { uid: "cust-other" } }, failingDeps),
            (err) => err.code === "permission-denied"
        );

        // Resend within cooldown (60s) is rejected
        fakeClock += 10_000;
        await assert.rejects(
            () => _handlers.handleResendDeliveryOtp({ orderId: "ord-1" }, { auth: { uid: "cust-1" } }, failingDeps),
            (err) => err.code === "resource-exhausted"
        );

        // Advance past cooldown -> resend rotates OTP & resets attempts
        fakeClock += _handlers.OTP_RESEND_COOLDOWN_MS + 1000;
        nextOtp = 7391;
        const resendRes = await _handlers.handleResendDeliveryOtp(
            { orderId: "ord-1" },
            { auth: { uid: "cust-1" } },
            { ...deps, now: () => fakeClock, randomInt: () => nextOtp }
        );
        assert.equal(resendRes.success, true);
        assert.equal(resendRes.resendCount, 1);
        assert.equal(resendRes.fcmDeliveryStatus, "SENT");
        assert.equal(db._store.get("order_secrets/ord-1").deliveryOtp, "7391");
        assert.equal(db._store.get("users/cust-1/order_otps/ord-1").otp, "7391");

        // Exhaust remaining resends up to MAX_OTP_RESENDS (5)
        for (let r = 2; r <= _handlers.MAX_OTP_RESENDS; r++) {
            fakeClock += _handlers.OTP_RESEND_COOLDOWN_MS + 1000;
            nextOtp = 8000 + r;
            const res = await _handlers.handleResendDeliveryOtp(
                { orderId: "ord-1" },
                { auth: { uid: "cust-1" } },
                { ...deps, now: () => fakeClock, randomInt: () => nextOtp }
            );
            assert.equal(res.resendCount, r);
        }

        // 6th resend exceeds MAX_OTP_RESENDS
        fakeClock += _handlers.OTP_RESEND_COOLDOWN_MS + 1000;
        await assert.rejects(
            () => _handlers.handleResendDeliveryOtp({ orderId: "ord-1" }, { auth: { uid: "cust-1" } }, { ...deps, now: () => fakeClock }),
            (err) => err.code === "resource-exhausted"
        );

        // Expired OTP is rejected and invalidated
        await _handlers.handleClaimOrder({ orderId: "ord-1" }, { auth: { uid: "drv-1" } }, deps);
        db._store.set("orders/ord-1", { ...db._store.get("orders/ord-1"), status: "OUT_FOR_DELIVERY" });
        fakeClock += _handlers.OTP_TTL_MS + 1000;
        await assert.rejects(
            () => _handlers.handleVerifyDeliveryOtp(
                { orderId: "ord-1", otp: String(nextOtp) },
                { auth: { uid: "drv-1" } },
                { ...deps, now: () => fakeClock }
            ),
            (err) => err.code === "deadline-exceeded"
        );
        assert.equal(db._store.get("order_secrets/ord-1").invalidated, true);
    });
});

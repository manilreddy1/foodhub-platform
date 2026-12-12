const fs = require("fs");
const path = require("path");

function loadRootEnv() {
    const envPath = path.resolve(__dirname, "../.env");
    const env = {};
    if (fs.existsSync(envPath)) {
        const lines = fs.readFileSync(envPath, "utf8").split(/\r?\n/);
        for (const rawLine of lines) {
            const line = rawLine.trim();
            if (!line || line.startsWith("#") || !line.includes("=")) continue;
            const idx = line.indexOf("=");
            const key = line.slice(0, idx).trim();
            const val = line.slice(idx + 1).trim().replace(/^["']|["']$/g, "");
            if (key) env[key] = val;
        }
    }
    return env;
}

const rootEnv = loadRootEnv();
const API_KEY = process.env.FIREBASE_API_KEY || rootEnv.FIREBASE_API_KEY;
const PROJECT_ID = process.env.FIREBASE_PROJECT_ID || rootEnv.FIREBASE_PROJECT_ID;

if (!API_KEY || !PROJECT_ID) {
    console.error("Missing FIREBASE_API_KEY or FIREBASE_PROJECT_ID in root .env");
    process.exit(1);
}

const BASE_URL = `https://firestore.googleapis.com/v1/projects/${PROJECT_ID}/databases/(default)/documents`;

async function resetOrders() {
    try {
        console.log("Fetching orders from REST API...");
        const response = await fetch(`${BASE_URL}/orders?key=${API_KEY}`);
        const data = await response.json();

        if (!data.documents) {
            console.log("No orders found. Response was:", JSON.stringify(data, null, 2));
            return;
        }

        let count = 0;
        for (const doc of data.documents) {
            const fields = doc.fields || {};
            const status = fields.status?.stringValue;
            const partnerId = fields.deliveryPartnerId?.stringValue;

            if (partnerId && status !== "DELIVERED" && status !== "CANCELLED") {
                console.log(`Unassigning order ${doc.name}...`);

                const updateMask = [
                    "status",
                    "deliveryPartnerId",
                    "deliveryPartnerName",
                    "deliveryPartnerPhone",
                ].map((field) => `updateMask.fieldPaths=${field}`).join("&");

                const patchData = {
                    fields: Object.assign({}, fields, {
                        status: { stringValue: "READY_FOR_PICKUP" },
                    }),
                };

                delete patchData.fields.deliveryPartnerId;
                delete patchData.fields.deliveryPartnerName;
                delete patchData.fields.deliveryPartnerPhone;

                const patchUrl = `${BASE_URL}/${doc.name.split("/documents/")[1]}?${updateMask}&key=${API_KEY}`;

                const patchResponse = await fetch(patchUrl, {
                    method: "PATCH",
                    headers: { "Content-Type": "application/json" },
                    body: JSON.stringify(patchData),
                });

                if (patchResponse.ok) {
                    count++;
                    console.log("Success.");
                } else {
                    console.error("Failed to patch:", await patchResponse.text());
                }
            }
        }

        console.log(`Successfully reset ${count} orders.`);
    } catch (e) {
        console.error("Error:", e);
    }
}

resetOrders();

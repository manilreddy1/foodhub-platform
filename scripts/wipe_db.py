import os
from pathlib import Path
import requests


def load_project_id() -> str:
    env_path = Path(__file__).resolve().parent.parent / ".env"
    if env_path.exists():
        for line in env_path.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if line.startswith("FIREBASE_PROJECT_ID="):
                return line.split("=", 1)[1].strip().strip('"').strip("'")
    pid = os.environ.get("FIREBASE_PROJECT_ID", "").strip()
    if not pid:
        raise RuntimeError("FIREBASE_PROJECT_ID is not set in root .env or environment.")
    return pid


PROJECT_ID = load_project_id()
BASE_URL = f"https://firestore.googleapis.com/v1/projects/{PROJECT_ID}/databases/(default)/documents"

collections = [
    "restaurants",
    "delivery_partners",
    "customers",
    "orders",
    "coupons",
    "categories",
    "cities_zones",
    "support_tickets",
    "audit_logs",
]

for col in collections:
    print(f"Checking collection {col}...")
    url = f"{BASE_URL}/{col}?pageSize=1000"
    response = requests.get(url, timeout=15)
    if response.status_code == 200:
        data = response.json()
        documents = data.get("documents", [])
        if not documents:
            print(f"Collection {col} is already empty.")
        else:
            print(f"Found {len(documents)} documents in {col}. Deleting...")
            for doc in documents:
                doc_name = doc.get("name")
                if doc_name:
                    del_res = requests.delete(f"https://firestore.googleapis.com/v1/{doc_name}", timeout=15)
                    if del_res.status_code == 200:
                        print(f"Deleted {doc_name}")
                    else:
                        print(f"Failed to delete {doc_name}: {del_res.status_code} {del_res.text}")
    else:
        print(f"Failed to fetch {col}: {response.status_code} {response.text}")

print("Database wipe complete.")

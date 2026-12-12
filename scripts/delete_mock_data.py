import os
import time
from pathlib import Path
import requests
from requests.adapters import HTTPAdapter
from urllib3.util.retry import Retry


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

mock_documents = {
    "restaurants": ["RST-101", "RST-102", "RST-103", "RST-104"],
    "delivery_partners": ["DRV-501", "DRV-502", "DRV-503"],
    "customers": ["CUST-901", "CUST-902", "CUST-903"],
    "orders": ["ORD-8001", "ORD-8002", "ORD-8003"],
    "coupons": ["CPN-WEL100", "CPN-FOODHUB50", "CPN-SUPER20"],
    "categories": ["CAT-1", "CAT-2", "CAT-3", "CAT-4", "CAT-5"],
    "cities_zones": ["ZONE-1", "ZONE-2", "ZONE-3", "ZONE-4", "ZONE-5"],
    "support_tickets": ["TCK-8921", "TCK-8922"],
    "audit_logs": ["LOG-1", "LOG-2", "LOG-3"],
}

session = requests.Session()
retries = Retry(total=5, backoff_factor=1, status_forcelist=[500, 502, 503, 504])
session.mount("https://", HTTPAdapter(max_retries=retries))

for collection, ids in mock_documents.items():
    for doc_id in ids:
        url = f"{BASE_URL}/{collection}/{doc_id}"
        success = False
        attempts = 0
        while not success and attempts < 5:
            try:
                print(f"Deleting {collection}/{doc_id} (Attempt {attempts + 1})...")
                response = session.delete(url, timeout=10)
                if response.status_code == 200:
                    print(f"Successfully deleted {collection}/{doc_id}")
                else:
                    print(f"Failed to delete {collection}/{doc_id}: {response.status_code} {response.text}")
                success = True
            except requests.exceptions.RequestException as e:
                attempts += 1
                print(f"Connection error deleting {collection}/{doc_id}: {e}. Retrying...")
                time.sleep(2)

print("Done deleting mock data.")

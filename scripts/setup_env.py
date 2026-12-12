"""Generate Firebase config files (google-services.json and .firebaserc) from root .env."""

import argparse
import json
import os
from pathlib import Path

ROOT_DIR = Path(__file__).resolve().parent.parent
ENV_PATH = ROOT_DIR / ".env"


def load_env(path: Path) -> dict[str, str]:
    env = dict(os.environ)
    if not path.exists():
        raise FileNotFoundError(f"Missing {path}. Copy .env.example to .env and fill in your keys first.")
    for raw_line in path.read_text(encoding="utf-8").splitlines():
        line = raw_line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, val = line.split("=", 1)
        key = key.strip()
        val = val.strip().strip('"').strip("'")
        if key:
            env[key] = val
    return env


def build_google_services(env: dict[str, str], app_id: str, package_name: str) -> dict:
    oauth_clients = []
    services = {}
    web_client_id = env.get("FIREBASE_OAUTH_WEB_CLIENT_ID", "")
    if web_client_id:
        oauth_clients.append({"client_id": web_client_id, "client_type": 3})
        services = {
            "appinvite_service": {
                "other_platform_oauth_client": [
                    {"client_id": web_client_id, "client_type": 3}
                ]
            }
        }
    return {
        "project_info": {
            "project_number": env["FIREBASE_PROJECT_NUMBER"],
            "project_id": env["FIREBASE_PROJECT_ID"],
            "storage_bucket": env["FIREBASE_STORAGE_BUCKET"],
        },
        "client": [
            {
                "client_info": {
                    "mobilesdk_app_id": app_id,
                    "android_client_info": {"package_name": package_name},
                },
                "oauth_client": oauth_clients,
                "api_key": [{"current_key": env["FIREBASE_API_KEY"]}],
                "services": services,
            }
        ],
        "configuration_version": "1",
    }


def is_placeholder(val: str) -> bool:
    upper = val.strip().upper()
    return (
        not upper
        or upper.startswith("YOUR_")
        or "YOUR-FIREBASE-PROJECT-ID" in upper
        or upper.startswith("1:123456789012:")
        or upper == "123456789012"
    )


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate local Firebase config files from root .env")
    parser.add_argument("--force", action="store_true", help="Overwrite existing google-services.json and .firebaserc")
    parser.add_argument(
        "--allow-placeholders",
        action="store_true",
        help="Allow placeholder values from .env.example (useful for CI compilation)",
    )
    args = parser.parse_args()

    env = load_env(ENV_PATH)
    required = [
        "FIREBASE_PROJECT_ID",
        "FIREBASE_PROJECT_NUMBER",
        "FIREBASE_API_KEY",
        "FIREBASE_STORAGE_BUCKET",
        "FIREBASE_CUSTOMER_APP_ID",
        "FIREBASE_ADMIN_APP_ID",
        "FIREBASE_DELIVERY_APP_ID",
        "FIREBASE_RESTAURANT_APP_ID",
    ]
    missing = [k for k in required if not env.get(k)]
    if missing:
        raise ValueError(f"Missing required keys in .env: {', '.join(missing)}")
    if not args.allow_placeholders:
        placeholders = [k for k in required if is_placeholder(env.get(k, ""))]
        if placeholders:
            raise ValueError(
                f"Placeholder values detected in .env for: {', '.join(placeholders)}. "
                "Replace them with your real Firebase values (or pass --allow-placeholders for CI)."
            )

    apps = [
        ("foodhub-customer/app/google-services.json", env["FIREBASE_CUSTOMER_APP_ID"], "foodeats.com"),
        ("foodhub-admin/app/google-services.json", env["FIREBASE_ADMIN_APP_ID"], "com.aistudio.foodhubadmin.v2"),
        ("foodhub-delivery-partner/app/google-services.json", env["FIREBASE_DELIVERY_APP_ID"], "DeliveryPartner.fleeteats"),
        ("foodhub-restaurant-partner/app/google-services.json", env["FIREBASE_RESTAURANT_APP_ID"], "com.aistudio.foodhubpartner.app"),
    ]

    for rel_path, app_id, pkg in apps:
        out = ROOT_DIR / rel_path
        if out.exists() and not args.force:
            print(f"[SKIP] {rel_path} already exists (use --force to overwrite)")
            continue
        payload = build_google_services(env, app_id, pkg)
        out.write_text(json.dumps(payload, indent=2) + "\n", encoding="utf-8")
        print(f"[OK] Wrote {rel_path}")

    firebaserc = ROOT_DIR / "functions/.firebaserc"
    if firebaserc.exists() and not args.force:
        print("[SKIP] functions/.firebaserc already exists (use --force to overwrite)")
    else:
        rc_payload = {"projects": {"default": env["FIREBASE_PROJECT_ID"]}}
        firebaserc.write_text(json.dumps(rc_payload, indent=2) + "\n", encoding="utf-8")
        print("[OK] Wrote functions/.firebaserc")


if __name__ == "__main__":
    main()

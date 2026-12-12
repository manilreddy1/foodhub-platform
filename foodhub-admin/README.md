# FoodHub Admin Control Center

Native Android admin dashboard for overseeing orders, approving restaurants & delivery partners, managing promotions/offer banners, and viewing live fleet tracking.

## Setup & Build

Configuration (`FIREBASE_*`, optional local dev `ADMIN_*` settings, and signing keys) is loaded automatically from the **single `.env` file at the repository root**.

From the repository root ([`manilreddy1/foodhub-platform`](https://github.com/manilreddy1/foodhub-platform)):

```bash
# Build just Admin App into ./dist/foodhub-admin-debug.apk
python scripts/build_apps.py admin
```

Or inside this folder:
```bash
./gradlew assembleDebug
```

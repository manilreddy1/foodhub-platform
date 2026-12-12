# FoodHub Delivery Partner App

Native Android delivery driver application supporting registration & KYC, foreground GPS location broadcasting, order offer acceptance, OTP delivery verification, and earnings tracking.

## Setup & Build

Configuration (`GEMINI_API_KEY`, `FIREBASE_*`, signing keys) is loaded automatically from the **single `.env` file at the repository root**.

From the repository root ([`manilreddy1/foodhub-platform`](https://github.com/manilreddy1/foodhub-platform)):

```bash
# Build just Delivery Partner App into ./dist/foodhub-delivery-partner-debug.apk
python scripts/build_apps.py delivery
```

Or inside this folder:
```bash
./gradlew assembleDebug
```

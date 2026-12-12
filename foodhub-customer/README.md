# FoodHub Customer App

Native Android customer application for browsing restaurants, customizing meals, paying with digital wallet/coupons, and tracking deliveries in real time.

## Setup & Build

Configuration and API keys (`MAPS_API_KEY`, `FIREBASE_*`, signing keys) are loaded automatically from the **single `.env` file at the repository root**.

From the repository root ([`manilreddy1/foodhub-platform`](https://github.com/manilreddy1/foodhub-platform)):

```bash
# Build just Customer App into ./dist/foodhub-customer-debug.apk
python scripts/build_apps.py customer
```

Or inside this folder:
```bash
./gradlew assembleDebug
```

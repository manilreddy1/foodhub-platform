# FoodHub Restaurant Partner App

Native Android merchant application for restaurant onboarding, menu management, real-time order processing, analytics, payouts, and customer reviews.

## Setup & Build

Configuration (`GEMINI_API_KEY`, `FIREBASE_*`, signing keys) is loaded automatically from the **single `.env` file at the repository root**.

From the repository root ([`manilreddy1/foodhub-platform`](https://github.com/manilreddy1/foodhub-platform)):

```bash
# Build just Restaurant Partner App into ./dist/foodhub-restaurant-partner-debug.apk
python scripts/build_apps.py restaurant
```

Or inside this folder:
```bash
./gradlew assembleDebug
```

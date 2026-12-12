<div align="center">

<img src="./docs/assets/banner.svg" alt="FoodHub Platform Banner" width="100%" />

<br/><br/>

# FoodHub Platform

**An end-to-end, open-source, multi-app food delivery ecosystem built with Kotlin, Jetpack Compose, and Firebase.**

[![Repository](https://img.shields.io/badge/GitHub-manilreddy1%2Ffoodhub--platform-181717?style=for-the-badge&logo=github)](https://github.com/manilreddy1/foodhub-platform)
[![Android CI](https://github.com/manilreddy1/foodhub-platform/actions/workflows/android-ci.yml/badge.svg)](https://github.com/manilreddy1/foodhub-platform/actions/workflows/android-ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-22C55E?style=for-the-badge&logo=opensourceinitiative&logoColor=white)](./LICENSE)
[![Stars](https://img.shields.io/github/stars/manilreddy1/foodhub-platform?style=for-the-badge&color=F59E0B)](https://github.com/manilreddy1/foodhub-platform/stargazers)
[![Issues](https://img.shields.io/github/issues/manilreddy1/foodhub-platform?style=for-the-badge&color=EF4444)](https://github.com/manilreddy1/foodhub-platform/issues)

<br/>

![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)
![Android](https://img.shields.io/badge/Android-SDK%2024--36-3DDC84?style=for-the-badge&logo=android&logoColor=white)
![Firebase](https://img.shields.io/badge/Firebase-Auth%20%7C%20Firestore%20%7C%20FCM-FFCA28?style=for-the-badge&logo=firebase&logoColor=black)
![Google Maps](https://img.shields.io/badge/Google%20Maps-SDK-4285F4?style=for-the-badge&logo=googlemaps&logoColor=white)
![Node.js](https://img.shields.io/badge/Cloud%20Functions-Node.js%2022-339933?style=for-the-badge&logo=nodedotjs&logoColor=white)
![Python](https://img.shields.io/badge/Tooling-Python%203.10+-3776AB?style=for-the-badge&logo=python&logoColor=white)

</div>

---

## Table of Contents

- [Applications Included](#applications-included)
- [How Everything Connects](#how-everything-connects)
- [Prerequisites](#prerequisites)
- [Quick Start (Single Root `.env`)](#quick-start-single-root-env)
- [Building APKs (All Apps or Single App)](#building-apks-all-apps-or-single-app)
- [Environment Variables Reference](#environment-variables-reference)
- [Project Structure](#project-structure)
- [Utility Scripts & Cloud Functions](#utility-scripts--cloud-functions)
- [Troubleshooting](#troubleshooting)
- [Contributing & Security](#contributing--security)
- [License](#license)

---

## Applications Included

This monorepo contains **4 native Android apps** and a **Firebase Cloud Functions** backend working together in real time over Cloud Firestore:

<table>
  <tr>
    <td align="center" width="25%">
      <img src="./foodhub-customer/app/src/main/res/drawable/foodhub_app_icon_1784903237461.jpg" width="76" height="76" alt="Customer App Icon" style="border-radius:16px;" /><br/>
      <strong><a href="./foodhub-customer">Customer App</a></strong><br/>
      <sub><code>foodhub-customer/</code></sub>
    </td>
    <td align="center" width="25%">
      <img src="./foodhub-restaurant-partner/app/src/main/res/drawable/img_app_icon_1784912183805.jpg" width="76" height="76" alt="Restaurant Partner App Icon" style="border-radius:16px;" /><br/>
      <strong><a href="./foodhub-restaurant-partner">Restaurant Partner</a></strong><br/>
      <sub><code>foodhub-restaurant-partner/</code></sub>
    </td>
    <td align="center" width="25%">
      <img src="./foodhub-delivery-partner/app/src/main/res/drawable/img_delivery_app_icon.jpg" width="76" height="76" alt="Delivery Partner App Icon" style="border-radius:16px;" /><br/>
      <strong><a href="./foodhub-delivery-partner">Delivery Partner</a></strong><br/>
      <sub><code>foodhub-delivery-partner/</code></sub>
    </td>
    <td align="center" width="25%">
      <img src="./docs/assets/admin-icon.svg" width="76" height="76" alt="Admin Control Center Icon" /><br/>
      <strong><a href="./foodhub-admin">Admin Control Center</a></strong><br/>
      <sub><code>foodhub-admin/</code></sub>
    </td>
  </tr>
  <tr>
    <td valign="top">
      <ul>
        <li>Email, Phone OTP &amp; Google Sign-In</li>
        <li>Restaurant browsing &amp; dish customization</li>
        <li>Cart, coupons &amp; digital wallet</li>
        <li>Live bike tracking on map</li>
        <li>Delivery handover OTP &amp; in-app chat</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li>Merchant registration &amp; onboarding</li>
        <li>Menu &amp; inventory management</li>
        <li>Real-time incoming order queue</li>
        <li>Order status updates &amp; prep flow</li>
        <li>Analytics, payouts &amp; customer reviews</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li>Driver registration &amp; KYC verification</li>
        <li>Online/offline shift toggle</li>
        <li>Incoming delivery offers &amp; countdown</li>
        <li>Foreground GPS location broadcasting</li>
        <li>Pickup &amp; customer OTP verification + earnings</li>
      </ul>
    </td>
    <td valign="top">
      <ul>
        <li>Platform overview &amp; revenue analytics</li>
        <li>Restaurant &amp; driver KYC approvals</li>
        <li>Live fleet &amp; order tracking map</li>
        <li>Promotions, offer banners &amp; zones</li>
        <li>Support tickets &amp; security audit logs</li>
      </ul>
    </td>
  </tr>
</table>

---

## How Everything Connects

```mermaid
flowchart LR
    C["Customer App"] -->|Places order & watches GPS/OTP| FS[("Cloud Firestore")]
    R["Restaurant Partner App"] -->|Accepts & marks READY_FOR_PICKUP| FS
    D["Delivery Partner App"] -->|Accepts offer & streams live GPS| FS
    A["Admin Control Center"] -->|Approves partners, manages promos & monitors| FS
    FS -->|onOrderCreated / onOrderStatusChanged| CF["Firebase Cloud Functions"]
    CF -->|FCM Push Notifications| R
    CF -->|FCM Push Notifications| D
```

**Typical End-to-End Order Lifecycle:**
1. **Customer** places an order in `foodhub-customer`.
2. **Cloud Functions** detects the new order in Firestore and pushes an FCM alert to the restaurant.
3. **Restaurant Partner** accepts and marks the order `READY_FOR_PICKUP`.
4. **Delivery Partner** receives the offer, picks up the order, and streams live GPS coordinates via a foreground service.
5. **Customer** watches the delivery partner's live bike marker on the map and shares the **Delivery OTP** at the doorstep to complete delivery.
6. **Admin Control Center** monitors all live orders, approves new partners/restaurants, and manages platform promotions.

---

## Prerequisites

Before building or running the project, make sure you have:

- **Android Studio** (Ladybug or newer) with **JDK 11+**
- **Android SDK** (`compileSdk 36`, `minSdk 24`)
- **Python 3.10+** (used by the unified build and environment setup scripts)
- **Node.js 18+** & **Firebase CLI** *(only needed if deploying Cloud Functions)*
- A **Firebase project** with:
  - Authentication enabled (**Email/Password**, **Phone**, and optionally **Google**)
  - **Cloud Firestore** database created
  - **Cloud Messaging (FCM)** enabled
- A **Google Maps SDK for Android** API key *(for Customer App live tracking maps)*

---

## Quick Start (Single Root `.env`)

All sensitive keys, Firebase identifiers, and optional signing/dev credentials live in **one `.env` file** at the repository root — nothing sensitive is stored inside individual app folders or committed to Git.

### 1. Clone the repository
```bash
git clone https://github.com/manilreddy1/foodhub-platform.git
cd foodhub-platform
```

### 2. Create your root `.env` file
```bash
# macOS / Linux
cp .env.example .env

# Windows PowerShell
Copy-Item .env.example .env
```
Open `.env` and fill in your Firebase project values and Google Maps API key (see the [Environment Variables Reference](#environment-variables-reference)).

### 3. Generate Firebase config files automatically
```bash
python scripts/setup_env.py
```
This reads your root `.env` and generates the gitignored `app/google-services.json` files for all 4 Android apps plus `functions/.firebaserc`.

> **Tip:** Prefer downloading `google-services.json` directly from Firebase Console (for example, if you configure Android SHA-1 fingerprints for Google Sign-In or Phone Auth)? Simply place each file at `<app>/app/google-services.json` — `setup_env.py` skips existing files unless `--force` is passed.

### 4. Deploy Firestore Security Rules
Review [`firestore.rules`](./firestore.rules) and deploy them in Firebase Console or via CLI:
```bash
firebase deploy --only firestore:rules
```

---

## Building APKs (All Apps or Single App)

You don't need to open 4 separate Gradle projects manually. Use the unified build command from the repository root — **all built APKs are collected into one [`./dist/`](./dist) folder**.

### Build ALL 4 Apps in One Command
```bash
# Windows
build.bat

# macOS / Linux
./build.sh

# Cross-platform Python
python scripts/build_apps.py
```
After completion, all 4 APKs are waiting in `./dist/`:
- `dist/foodhub-customer-debug.apk`
- `dist/foodhub-restaurant-partner-debug.apk`
- `dist/foodhub-delivery-partner-debug.apk`
- `dist/foodhub-admin-debug.apk`

### Build ONLY the Single App You Are Working On
```bash
# Build just Customer App
build.bat customer          # Windows
./build.sh customer         # macOS / Linux

# Build just Restaurant Partner App
build.bat restaurant

# Build just Delivery Partner App
build.bat delivery

# Build just Admin App
build.bat admin
```

### Useful Build Flags
| Command | What It Does |
| :--- | :--- |
| `python scripts/build_apps.py --list` | Show all app target names and aliases (`c`, `r`, `d`, `a`, etc.) |
| `python scripts/build_apps.py customer delivery` | Build multiple specific apps |
| `python scripts/build_apps.py customer --install` | Build Customer App and install it via `adb install -r` |
| `python scripts/build_apps.py delivery --install --serial <DEVICE_ID>` | Build and install onto a specific phone or emulator |
| `python scripts/build_apps.py --type release` | Build release APKs (requires keystore vars in `.env`) |
| `python scripts/build_apps.py customer --clean --no-cache` | Run a clean build without Gradle configuration cache |

> You can also open any of the 4 folders (`foodhub-customer`, `foodhub-restaurant-partner`, `foodhub-delivery-partner`, `foodhub-admin`) directly in Android Studio — each `app/build.gradle.kts` automatically reads from the single root `.env`.

---

## Environment Variables Reference

| Variable | Used By | Description |
| :--- | :--- | :--- |
| `MAPS_API_KEY` | Customer App | Google Maps SDK for Android API key (restrict by package name + SHA-1 in Google Cloud Console). |
| `GEMINI_API_KEY` | Backend / Cloud Functions | Optional server-side Gemini API key (never compiled into client APK `BuildConfig`). |
| `FIREBASE_PROJECT_ID` | All Apps, Scripts, Functions | Your Firebase project ID. |
| `FIREBASE_PROJECT_NUMBER` | All Apps, `setup_env.py` | Your Firebase project number (GCM/FCM sender ID). |
| `FIREBASE_API_KEY` | All Apps, `reset_orders.js` | Firebase Web/Android API key. |
| `FIREBASE_STORAGE_BUCKET` | Customer App, `setup_env.py` | Firebase Storage bucket (`<project-id>.firebasestorage.app`). |
| `FIREBASE_OAUTH_WEB_CLIENT_ID` | `setup_env.py` | OAuth 2.0 Web Client ID from Firebase / Google Cloud Console. |
| `FIREBASE_*_APP_ID` | `setup_env.py`, Customer App | Android App IDs for Customer, Admin, Delivery, and Restaurant apps. |
| `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` | All Apps (Release) | Optional release signing keystore configuration. |

> **Security Note:** Admin authentication strictly uses **Firebase Authentication** and custom claims (`admin == true`) / server-verified `isAdmin` flags rather than client-embedded `BuildConfig` credentials.

---

## Implemented vs. Planned Capabilities

- **Implemented in Client Apps & Rules:**
  - Multi-app Kotlin + Jetpack Compose UI across Customer, Restaurant Partner, Delivery Partner, and Admin Control Center
  - Role-based `firestore.rules` with document ownership validation, immutable commercial fields, and order state-transition checks
  - Customer live bike tracking, delivery OTP handover verification, and in-order chat
- **Requires Firebase Blaze Plan (Cloud Functions Deployment):**
  - Automated server-side FCM order alerts (`onOrderCreated`) and delivery partner dispatch (`onOrderStatusChanged`) in `functions/index.js`
  - Server-side payment gateway webhooks and immutable wallet ledger transactions (currently client/local state only)

---

## Security Rule Testing (Firebase Emulator)

Run automated Firestore access-control tests locally:

```bash
npm --prefix tests/firestore-rules install
npx -y firebase-tools@latest emulators:exec --only firestore --project demo-foodhub "npm --prefix tests/firestore-rules test"
```

---

## Project Structure

```text
foodhub-platform/
├── .env.example                 # Template for the single root .env file
├── .gitignore                   # Ignores .env, google-services.json, keystores, dist/, builds
├── build.bat / build.sh         # One-command build wrappers (all apps or single app -> dist/)
├── firestore.rules              # Firestore security rules
├── LICENSE                      # MIT License
├── README.md
├── CONTRIBUTING.md
├── SECURITY.md
├── docs/assets/                 # README banner & vector icons
├── scripts/
│   ├── build_apps.py            # Unified builder collecting APKs into dist/
│   ├── setup_env.py             # Generates google-services.json & .firebaserc from .env
│   ├── delete_mock_data.py      # Removes sample/seeded docs from Firestore
│   └── wipe_db.py               # Clears test Firestore collections
├── functions/                   # Firebase Cloud Functions (FCM triggers & reset_orders.js)
├── foodhub-customer/            # Customer Android App
├── foodhub-restaurant-partner/  # Restaurant Partner Android App
├── foodhub-delivery-partner/    # Delivery Partner Android App
└── foodhub-admin/               # Admin Control Center Android App
```

---

## Utility Scripts & Cloud Functions

- **Cloud Functions (`functions/`)**:
  ```bash
  cd functions
  npm install
  firebase deploy --only functions
  ```
- **Reset active test orders (`functions/reset_orders.js`)**:
  ```bash
  node functions/reset_orders.js
  ```
- **Clear mock/test Firestore data (`scripts/`)**:
  ```bash
  pip install requests
  python scripts/delete_mock_data.py
  # Or wipe test collections completely:
  python scripts/wipe_db.py
  ```

---

## Troubleshooting

- **Build fails looking for `google-services.json`:** Make sure you copied `.env.example` to `.env`, filled in your Firebase values, and ran `python scripts/setup_env.py`.
- **Phone OTP SMS not arriving on physical devices:** Add your debug SHA-1 and SHA-256 certificates in **Firebase Console → Project Settings → Your Android Apps**, or configure **Phone numbers for testing** under **Firebase Authentication → Sign-in method → Phone**.
- **Google Maps shows a blank grid in Customer App:** Verify `MAPS_API_KEY` is set in root `.env` and **Maps SDK for Android** is enabled in Google Cloud Console.
- **Permission denied errors in Firestore:** Ensure you deployed [`firestore.rules`](./firestore.rules) and the user is signed in via Firebase Auth.

---

## Contributing & Security

- Contributions are welcome! Please read [CONTRIBUTING.md](./CONTRIBUTING.md) before opening a pull request.
- Never commit `.env`, `google-services.json`, `functions/.firebaserc`, or `*.jks` keystores. See [SECURITY.md](./SECURITY.md) to report vulnerabilities responsibly.

## License

This project is licensed under the **MIT License** — see [LICENSE](./LICENSE) for details.

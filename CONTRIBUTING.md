# Contributing to FoodHub Platform

Thank you for your interest in contributing to **FoodHub Platform** ([manilreddy1/foodhub-platform](https://github.com/manilreddy1/foodhub-platform))!

## Getting Started

1. Fork and clone the repository:
   ```bash
   git clone https://github.com/manilreddy1/foodhub-platform.git
   cd foodhub-platform
   ```
2. Copy `.env.example` to `.env` in the repository root and configure your Firebase and Google Maps credentials.
3. Run `python scripts/setup_env.py` to generate local `google-services.json` and `functions/.firebaserc` files.
4. Build the app(s) you are working on using the unified build script:
   ```bash
   # Build a single app (output in ./dist/)
   python scripts/build_apps.py customer

   # Or build all 4 apps at once
   python scripts/build_apps.py
   ```

## Security & Pull Request Checklist

- **Never commit secrets**: Do not commit `.env`, `google-services.json`, `functions/.firebaserc`, keystores (`*.jks`, `*.keystore`), `dist/`, or service account JSON files.
- Keep environment configuration centralized in the root `.env` and `.env.example`.
- Verify the relevant Android app(s) compile cleanly (`python scripts/build_apps.py <target>`) before opening a PR.
- Follow existing Kotlin / Jetpack Compose conventions and keep changes focused.

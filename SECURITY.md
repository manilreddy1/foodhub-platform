# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability or accidentally exposed credential in **FoodHub Platform** (`manilreddy1/foodhub-platform`), please **do not** open a public issue with sensitive details. Instead:

1. Contact the repository maintainers privately via [GitHub Security Advisories](https://github.com/manilreddy1/foodhub-platform/security/advisories/new).
2. Include steps to reproduce and the affected application/module.

## Secret Management

- All API keys, Firebase identifiers, signing keystore credentials, and optional local dev settings live in a single gitignored `.env` file at the repository root.
- Built APKs (`dist/`) and generated Firebase configs (`google-services.json`, `functions/.firebaserc`) are gitignored by default.
- Always rotate keys immediately in Google Cloud / Firebase Console if any credential is ever exposed in commit history.

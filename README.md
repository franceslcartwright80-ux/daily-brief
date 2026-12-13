# Daily Brief
Web and Android source for FrancesLou1980 LLC. No Twilio tool, signup list, or private records are included in this release. The SMS pilot is separate and is not operating.
## Web
Serve docs locally with python3 -m http.server --directory docs 8000. Run node tests/smoke.cjs. For GitHub Pages select GitHub Actions as the publishing source. The workflow ships only docs. Test installation and offline mode on an HTTPS deployment. See docs/privacy.html.
## Android
This app bundles the web files and serves them from the Android WebView asset origin. It does not require a purchased domain or a remote server to open. JDK 17, Gradle 8.11.1, Android SDK 36 and Android Build Tools 35.0.0 are used in CI. From the repo root run gradle -p android :app:assembleDebug :app:bundleRelease. The checked-in build does not configure an upload signing key. A successful release build is an unsigned AAB until signed with the Daily Brief upload key. Android offers optional local notifications, scheduled around the selected time; the website uses a calendar file instead. Do not use another app’s signing key or commit any secrets. Start with Play testing only; follow the account-specific dashboard and PLAY-LISTING.md.
## Monthly maintenance
Update docs/prices.json after BLS publishes the next month’s CPI. Keep the source link, period, and in-app fallback rates in sync. Android includes the rates at build time, but users can edit each rate. A new Android build is needed to update those bundled defaults.

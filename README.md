# Daily Brief
Web and Android source for FrancesLou1980 LLC. No Twilio tool, signup list, or private records are included in this release. The SMS pilot is separate and is not operating.
## Web
Serve docs locally with python3 -m http.server --directory docs 8000. Run node tests/smoke.cjs. For GitHub Pages select GitHub Actions as the publishing source. The workflow ships only docs. Test installation and offline mode on an HTTPS deployment. See docs/privacy.html.
## Android
This app bundles the web files and serves them from the Android WebView asset origin. It does not require a purchased domain or a remote server to open. JDK 17, Gradle 8.11.1, Android SDK 36 and Android Build Tools 35.0.0 are used in CI. From the repo root run gradle -p android :app:assembleDebug :app:bundleRelease. The checked-in build does not configure an upload signing key. A successful release build is an unsigned AAB until signed with the Daily Brief upload key. Android offers optional local notifications, scheduled around the selected time; the website uses a calendar file instead. Do not use another app’s signing key or commit any secrets. Start with Play testing only; follow the account-specific dashboard and PLAY-LISTING.md.
## Monthly maintenance
Update docs/prices.json after BLS publishes the next month’s CPI. Keep the source link, period, and in-app fallback rates in sync. Android includes the rates at build time, but users can edit each rate. A new Android build is needed to update those bundled defaults.


## Daily planner (1.1.0)
The web and bundled Android UI include a money-until-income estimate, one-time bills with paid status/edit/undo, calendar reminders, daily tasks by concern, a weekly actual-savings log, ZIP-guided resource directories, and a tester feedback email draft. All planner entries stay in local storage under dailybrief-planner-v1. There is no bank connection or automatic external search.

The estimate subtracts all unpaid bills due through the selected income date (including overdue bills) and separately entered essentials from money available now. Future income is not counted. Users update available money after payments; marking a bill paid does not change a bank balance. Weekly savings starts Monday in the device’s local calendar and is separate from the plan. Bill events contain a generic title, never bill names or amounts. Android opens the calendar insert screen; users save the event and set its alert. Web exports an ICS with a display alarm.

Resource directory links were checked on 2026-12-22: Feeding America, United Way 211, USAGov energy help, and Michigan 211. Users enter their ZIP in the provider directory; individual program availability is not cached or guaranteed. Recheck these links periodically and update the displayed review date only after verification.

Checks: node tests/smoke.cjs; node tests/planner.cjs; python tests/browser.py; python tests/planner-browser.py. Pages CI runs Chromium tests before publishing. Android CI builds versionCode 3/versionName 1.1.0. Its release AAB still needs the existing Daily Brief upload key before Google Play upload.

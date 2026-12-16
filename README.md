# ExpenseTracker

A small native Android app for keeping a private, offline record of personal spending. It uses Java, XML views, SQLite, and Android's notification listener. There is no login, backend, analytics, or `INTERNET` permission.

## Features

- Month dashboard with received, spent, net cash flow (not a balance), count, category breakdown, recent entries, and a six-month spending bar view.
- Searchable transactions, month navigation, category/application/direction filters, manual add/edit/delete, own-account transfer marking, and CSV export.
- Local categorization rules that remember a category after a transaction is edited.
- Opt-in notification parsing for Google Pay, PhonePe, Paytm, BHIM, Kotak Bank, MobiKwik, and IDFC FIRST Bank. Only notifications from these packages are examined and each app must be enabled in Settings. The listener checks Android's standard title, body, expanded text, inbox lines, and messaging text fields, including active notices when access reconnects. Only recognized successful payment notices are saved; MobiKwik wallet loads without a clear direction are retained as `UNKNOWN` for review.
- Statement import through Android's document picker or Android Share. The picker accepts provider MIME types broadly, then detects PDF by its file signature/name and parses CSV with comma, semicolon, tab or pipe separators, BOMs, and common bank/UPI headings. Preview includes date filters, editable rows, and duplicate checks.
- SQLite tables for transactions, categories, merchant rules, and import history. Amounts are integer paise.
- Local database backup and restore through Android's document picker.
- System/light/dark appearance choice; the app follows system automatically on Android versions before per-app night mode is available.

The added bank/payment app package IDs are `com.kotak.bank.mobile`, `com.mobikwik_new`, and `com.idfcfirstbank.optimus`. Kotak's retired app package `com.msf.kbank.mobile` is also recognized. Current store listings: [Kotak Bank](https://play.google.com/store/apps/details?id=com.kotak.bank.mobile), [MobiKwik](https://play.google.com/store/apps/details?id=com.mobikwik_new), and [IDFC FIRST Bank](https://play.google.com/store/apps/details?id=com.idfcfirstbank.optimus). Notification wording can change between app versions; these IDs and synthetic parsers do not establish real-device compatibility.

## Stack and pinned versions

| Component | Version |
|---|---|
| Java | 17 |
| Gradle | 8.9 |
| Android Gradle Plugin | 8.7.3 |
| Compile / target SDK | 35 |
| Minimum SDK | 26 (Android 8.0) |
| PDF text extraction | PDFBox Android 2.0.27.0 |
| Unit tests | JUnit 4.13.2 |

The only runtime library is PDFBox Android, used to extract selectable text from PDFs. Scanned/image PDFs need OCR, which is not included; use a selectable-text statement PDF or export CSV. XLSX is deliberately not bundled because a dependable spreadsheet parser adds substantial dependency weight; save spreadsheets as CSV before importing. The app does not need network access at runtime.

## Project structure

```text
app/src/main/java/com/personal/expenses/
  MainActivity.java             Dashboard, transactions, settings, navigation
  data/ExpenseDb.java            SQLiteOpenHelper and totals / deduplication
  importer/                      Document import and CSV/PDF parsers
  model/Transaction.java
  parser/PaymentParser.java      App package allowlist and notice parsing
  service/PaymentNotificationListener.java
  ui/Ui.java                     Small native view helpers
  utils/                         Currency, category, duplicate helpers
app/src/main/res/                 XML layout and light/dark resources
app/src/test/                     Synthetic parser and utility tests
.github/workflows/build.yml       Cloud tests and APK artifact
```

## Build on Linux without Android Studio

Install a Java 17 JDK, `curl`, `unzip`, and Android command-line SDK tools. Install SDK platform 35 and build tools 35.0.0, and set `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) to the SDK location. Gradle is downloaded by the wrapper on first run.

```sh
export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$PATH"
sdkmanager --licenses
sdkmanager 'platforms;android-35' 'build-tools;35.0.0'
chmod +x gradlew
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

If the shell environment does not allow writes to the default Gradle cache directory, set a writable cache path, for example `GRADLE_USER_HOME=/tmp/expenses-gradle ./gradlew testDebugUnitTest`.

## GitHub Actions build

Create a GitHub repository, add this project, and push to `main`. The workflow also supports **Actions → Android APK → Run workflow**. CI uses Ubuntu, Temurin 17, SDK 35/build tools 35.0.0 and Gradle 8.9, runs local unit tests, and uploads an artifact named **ExpenseTracker-APK**. Download it from the completed workflow run's Artifacts section. It contains the debug APK; with signing secrets configured it also contains the signed release APK.

### Consistent release signing (recommended for updates)

An APK update must have the same application ID and signing key as the installed APK. CI debug keys are ephemeral, so use a persistent release key for builds you intend to install/update. Keep a secure offline copy of the keystore; losing it prevents signing updates to that installation. Never commit the keystore or passwords.

Create a keystore on a trusted machine (keep the generated file outside this repository):

```sh
keytool -genkeypair -v -keystore expense-release.jks -alias expense -keyalg RSA -keysize 2048 -validity 10000
base64 -w 0 expense-release.jks
```

In GitHub repository **Settings → Secrets and variables → Actions**, add:

- `ANDROID_KEYSTORE_BASE64`: output of the base64 command
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS` (for the example, `expense`)
- `ANDROID_KEY_PASSWORD`

The workflow decodes the secret only in its temporary runner directory and uses it to sign `assembleRelease`. The signing key is never checked into Git. Download `app-release.apk` from the same artifact for stable updates. The debug APK is useful for first tryout, but a debug-signed install cannot be updated by an APK signed with a different debug key.

## Install and debug on your phone

Enable Android's developer options and USB debugging, connect the phone, then:

```sh
adb devices
adb install app/build/outputs/apk/debug/app-debug.apk
# For a new APK signed by the same key:
adb install -r app/build/outputs/apk/release/app-release.apk
adb logcat --pid="$(adb shell pidof -s com.personal.expenses)"
```

The app requests no broad storage or SMS access. Android's document picker grants access only to the selected statement or backup.

## Enable notification tracking

1. Open ExpenseTracker → **Settings** and enable only the payment apps you want tracked.
2. Tap **Open notification access settings**, select ExpenseTracker, and explicitly allow access.
3. On recent Android versions, sideloaded apps that request a restricted setting may be blocked initially. If Android shows **Restricted setting**, open system **Settings → Apps → ExpenseTracker → ⋮ → Allow restricted settings**, then return to **Special app access → Notification access** and grant it. Android menu wording varies by manufacturer.
4. Send/receive a real payment and check the resulting transaction. Revoke access from the same system page whenever desired.

The notification listener sees notification text for enabled app packages while Android permits it to run. In ExpenseTracker Settings, grant Android notification access and turn on each app's checkbox; also make sure transaction notifications are enabled inside the payment or bank app. This is not a payment API and cannot read private in-app transaction history: the app never logs in, initiates or authorizes a payment. Some tracking apps use SMS access; this app intentionally does not request SMS permission. Battery restrictions, force-stop, notification privacy settings, app updates, and vendor-specific notification wording can still prevent capture. Notifications without clear direction, amount, or success language are ignored; missing counterparty/reference values are marked for review. Notification text formats need real-device validation before relying on them.

## Import a historical statement

Download/export a CSV statement from the payment app or bank, then use **Import → Choose statement file**. The document picker accepts files even when a provider reports an unusual MIME type; select **any file** and ExpenseTracker will identify PDF files and treat other text files as CSV. You can also use Android Share for CSV or PDF statements. Select the source, optionally enter inclusive `YYYY-MM-DD` range bounds, review the rows, correct category/person/direction/amount, and confirm. CSV input expects a date plus amount (or debit and credit) and can optionally include type/direction, description/counterparty, and UTR/reference columns. Comma, semicolon, tab, and pipe separators, UTF-8/UTF-16 text, a byte order mark, and a few introductory lines before the header are supported. When direction is missing, the row is marked `UNKNOWN`, excluded from income/expense totals, and held for correction. Header spelling is matched conservatively. A selectable-text PDF is parsed from dated transaction rows; lines with multiple amounts are marked for review. Scanned/image PDFs cannot be text-extracted because OCR is not bundled.

Duplicate handling uses a UPI reference when supplied. Otherwise it skips only same amount, direction, close timestamp, and same counterparty; uncertain rows are kept and marked for review. This errs toward retaining a possible duplicate over deleting a real purchase. App statement layouts vary; there are no public transaction-history APIs assumed here. XLSX must be exported to CSV. The preview is not a bank reconciliation.

## Backup, restore, and privacy

In Settings choose **Back up local database** and save the `.db` file to a location you control. Restore accepts a database backup made by this app; restoring replaces current data. Keep the backup private and protected. CSV export is useful for records but does not restore the app's rules or import history. Android automatic backup is disabled (`allowBackup=false`).

The database resides in app-private storage. A backup file is a plain SQLite database and is not encrypted, so save it to a private location. There is no internet permission, remote service, tracking SDK, or credential collection. Notification access is powerful: this app's code allowlists the seven selected financial app package names and doesn't persist unrelated notification content. No OTP, PIN, password, or account credential fields are stored. Financial data is not logged. Dashboard received totals include refunds as incoming cash; spent totals show debits, so net cash flow includes refunds once as receipts.

## Tests and limitations

Run `./gradlew testDebugUnitTest`. Unit fixtures are synthetic and cover sample Google Pay, PhonePe, Paytm, BHIM, Kotak Bank, MobiKwik, and IDFC FIRST Bank notification language, success/failure/refund handling, currency, categories, duplicate matching, and CSV parsing. They do not prove compatibility with live notification or statement layouts. The monthly dashboard reads totals from SQLite; real-device checks are still needed for Android notification permission behavior, statement exports, appearance across manufacturers, APK update signing, backup/restore, and accessibility/layout on different screen sizes.

There is currently no account-balance calculation, cloud sync, XLSX parser, scan/OCR for PDFs, or bank API integration. The net number is received money less spent money in the selected month, not actual available funds. Categorization is a local keyword/rule helper, not financial advice.

## Troubleshooting and extending parsers

- **Build says SDK is missing:** check `ANDROID_HOME`, accept licenses, and install platform 35/build-tools 35.0.0.
- **Notification access is missing:** reopen the system Special app access page; check Android's restricted-settings flow for sideloaded builds.
- **A payment was not captured:** verify both Android notification access and that app's checkbox in ExpenseTracker Settings. Enable transaction notifications inside the payment app, then confirm Android actually shows a notification for the completed payment. The listener cannot import app history that was not published as a notification. Device battery restrictions, force-stop, private notification settings, unsupported package changes, or new wording can prevent capture. Avoid logging real notification bodies while diagnosing.
- **CSV rejected or rows absent:** use a header row with `date`, `amount`, `type` or `direction`, `description`, and optional `reference`/`UTR`. Review sign and DR/CR conventions before import.
- **PDF rejected:** export a CSV or manually add the missing transactions. Image-only statements are unsupported.
- **APK update says signature mismatch:** install an APK built with the exact same signing key; do not uninstall first if you need to retain local data. Restore a backup before changing signing setup.

To add a notification format, update `PaymentParser.appName()` with the verified package name, add a specific success pattern, and enable that app in the Settings list. Add narrowly scoped direction, amount, person, and reference patterns. Keep OTP/request/failure/pending exclusions. Add synthetic fixtures for incoming and outgoing notices. For statement exports, add safe header aliases or a dedicated source parser in `StatementParser`; reject ambiguous amount/date layouts, and test a synthetic CSV fixture. Validate with redacted examples on a real device before treating compatibility as verified.

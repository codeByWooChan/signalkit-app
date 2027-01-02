<p align="center"><img src="docs/images/banner.svg" alt="SignalKit — turn the SMS and app alerts you allow into organized records" width="100%"></p>

<p align="center"><b>English</b> · <a href="README_KO.md">한국어</a></p>

<p align="center">
  <a href="https://github.com/codeByWooChan/signalkit-app/actions/workflows/ci.yml"><img alt="CI" src="https://github.com/codeByWooChan/signalkit-app/actions/workflows/ci.yml/badge.svg?branch=main"></a>
  <img alt="Kotlin 2.4" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Android 8.0+ (minSdk 26)" src="https://img.shields.io/badge/Android-8.0%2B%20(minSdk%2026)-3DDC84?logo=android&logoColor=white">
  <img alt="Jetpack Compose Material 3" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="Gradle 9.6" src="https://img.shields.io/badge/Gradle-9.6-02303A?logo=gradle&logoColor=white">
  <img alt="Version 0.6.2" src="https://img.shields.io/badge/version-0.6.2-2563EB">
</p>

**SignalKit** is an Android app that turns the text messages and app notifications **you choose** into an organized, searchable record. Card approvals, bank deposits and withdrawals, payments, deliveries and subscriptions are all covered, and none of it leaves your phone. You decide which senders and apps to watch. Simple rules extract amounts, balances or tracking numbers, and everything is stored on the device.

It is also the **reference application** for the [SignalKit SDK](https://github.com/codeByWooChan/signalkit-sdk). Every collection, privacy and rule feature here comes from the SDK.

> Status: personal project, version 0.6.2, Korean UI. Not on Google Play; build it from source. Licensed under Apache-2.0.

<table><tr><td align="center" width="33%"><img src="docs/screenshots/dashboard.webp" width="240" alt="Dashboard: collection status, today's counts and recent events"><br><sub>Dashboard — status and today's numbers</sub></td><td align="center" width="33%"><img src="docs/screenshots/events.webp" width="240" alt="Event list with category icons and amounts extracted from card, bank, payment and parcel alerts"><br><sub>Events — what was collected, with extracted values</sub></td><td align="center" width="33%"><img src="docs/screenshots/rule-tester-result.webp" width="240" alt="Rule tester: privacy checks, matched conditions and extracted fields"><br><sub>Rule tester — why a message matches</sub></td></tr></table>
<p align="center"><sub>Screens rendered from the real Compose UI with synthetic demo data. More in the <a href="docs/GALLERY.md">gallery</a>.</sub></p>

## Features
- **Collect only what you allow**: SMS from the numbers you add, and notifications from the apps you pick, including chat/RCS messages via the messaging app's notifications.
- **Rules without code**: keyword rules in a simple editor, or AND/OR/NOT conditions and regular expressions in advanced mode. Eight templates cover card, bank, payments, parcels, brokerage and subscriptions.
- **Rule tester**: paste a message and see each privacy check, the matching rules and the extracted fields before anything is stored.
- **Past messages**: import existing SMS/MMS with a preview step. Duplicates are skipped automatically.
- **Search and statistics**: filter by period, source, rule, app, sender or amount range; daily trend chart.
- **Diagnostics**: see why a message was or wasn't stored, the listener connection history and platform limits.
- **Private by design**: no internet permission, no analytics, OTP/passwords excluded, message bodies not stored by default, screen capture blocked by default.

## Screens
| Screen | What you can do |
|---|---|
| **Home** | collection status badge, received/stored counts (failures highlighted), recent events, 7/30-day chart, setup checklist |
| **Events** | category icons (card, cancel, deposit, withdrawal, payment, parcel, subscription); search by merchant, amount, app or number; period chips; filters (source, rule, field range) |
| **Event detail** | extracted values, source, times, collection path, the rule version that matched it; delete |
| **Rules** | enable/disable, duplicate, test, delete; templates; simple and advanced editor with version history; apps shown by name and icon |
| **Rule tester** | try any text against your rules; shows each check and extracted fields; nothing is saved |
| **Import** | find financial senders in your inbox (counts only), then import past messages in five steps with a preview |
| **Settings** | collection switches, allowed numbers and apps, permissions, background status, privacy, data management |
| **Diagnostics** | per-outcome counts, feature support status, listener history, recent processing logs (no content) |

<table><tr>
<td align="center" width="33%"><img src="docs/screenshots/event-detail.webp" width="240" alt="Event detail with extracted amount, installment and cumulative total"><br><sub>Event detail</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/rule-editor.webp" width="240" alt="Rule editor in simple mode: sources shown with app names and icons, keywords"><br><sub>Rule editor</sub></td>
<td align="center" width="33%"><img src="docs/screenshots/diagnostics.webp" width="240" alt="Diagnostics: counts per outcome and feature support"><br><sub>Diagnostics</sub></td>
</tr></table>

## Light and dark
Both themes share the same layout and the same category colors, tuned for contrast.

<table>
  <tr><th></th><th>Light</th><th>Dark</th></tr>
  <tr><td><b>Dashboard</b></td><td><img src="docs/screenshots/dashboard.webp" width="200" alt="Dashboard in light theme"></td><td><img src="docs/screenshots/dashboard-dark.webp" width="200" alt="Dashboard in dark theme"></td></tr>
  <tr><td><b>Events</b></td><td><img src="docs/screenshots/events.webp" width="200" alt="Event list in light theme"></td><td><img src="docs/screenshots/events-dark.webp" width="200" alt="Event list in dark theme"></td></tr>
</table>

## Install and build
Requirements: JDK 17, Android SDK platform 37.1, an Android 8.0+ device.

The SignalKit SDK (`io.github.codebywoochan:signalkit:0.1.0`) is downloaded from Maven Central like any other dependency.

```bash
git clone https://github.com/codeByWooChan/signalkit-app.git
cd signalkit-app
./gradlew :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:installDebug           # USB-connected device
./gradlew :app:testDebugUnitTest      # unit tests + screenshot rendering
```

The app is signed with your local debug key. Updating with the same key keeps your data; uninstalling deletes it.

## First-time setup
The **Start** checklist on the home screen walks through these steps:
1. **Notification access**: Settings → Notification access → allow SignalKit. If it is blocked, open *App info → ⋮ → Allow restricted settings* first (sideloaded apps, Android 13+).
2. **SMS permission**: allow receiving SMS. Push notifications still work without it.
3. **Sources**: add SMS sender numbers (bank/card presets available) and pick apps whose notifications to collect.
4. **Rules**: add a template or write keywords; check them in the Rule tester.
5. **Background**: allow the battery-optimization exemption (and, on Samsung, add SignalKit to the never-sleeping apps list).
6. Turn **Collection** on.

## SMS and notification collection
- Regular SMS arrive in real time from allowed numbers.
- Notifications come from allowed apps. Notifications still in the shade are recovered when the listener reconnects.
- Chat/RCS messages never reach apps as SMS. Turn on *Settings → Collection → Messaging app notifications* to collect them from the messaging app's notifications.

## Rules
Each rule has sources (SMS/app, optional specific numbers or apps), conditions (include/exclude keywords, or an advanced AND/OR/NOT tree with regex) and fields to extract (amount, balance, installment, tracking number …). Editing a rule creates a new version; events remember which version matched. A rule with no condition and no source restriction cannot be saved.

## Rule tester
Under **Rules → Rule tester**, paste a message as SMS or as a notification. You see:
- each check: collection on, allowed source, not sensitive
- the rules that match and the fields they extract

Nothing is stored.

## Importing past messages
- **Find senders**: counts messages per sender without reading personal chats (bodies of personal mobile numbers are never read), and suggests numbers that look like transaction alerts.
- **Import**: choose target numbers and rules, pick a period, preview the result, then import. It resumes from the last completed import and skips duplicates. You can undo an import by deleting "by saved date" in data management.

## Statistics and diagnostics
The home screen shows today's counts and a 7/30-day chart. **Detailed status** shows:
- how many messages were stored, duplicated, unmatched, sensitive or failed
- each feature's support status (SMS, MMS, RCS, push recovery, background)
- listener connection history

## Privacy
- **On-device only**: no internet permission, no analytics or ads SDKs, no account.
- **Only allowed sources** are processed; everything else is ignored before any rule runs.
- **Sensitive messages** recognized by keyword (OTP, verification codes, passwords, plus your own keywords) are not stored. Keyword matching cannot catch every format, so check your rules with the Rule tester.
- **No message bodies** by default, only metadata and the values your rules extract (such as an amount or a shop name, which are parts of the message). An optional mode stores digit-masked text.
- **Screen capture is blocked** by default. You can allow it in Settings → Privacy; recent-apps previews stay hidden.
- App data is excluded from Android cloud backup and device-to-device transfer (`data_extraction_rules.xml`). The database itself is not encrypted; it relies on Android app sandboxing.
- Report security issues privately: [SECURITY.md](SECURITY.md).

## Tech stack
Kotlin 2.4 · Jetpack Compose (Material 3) · Coroutines/Flow · Room and Paging (through the SDK) · SignalKit SDK · AGP 9.5 · Gradle 9.6 · Robolectric (unit tests and screenshot rendering). No DI framework, no network libraries.

## Architecture
```mermaid
flowchart LR
  subgraph App["SignalKit app (this repository)"]
    UI["Compose screens<br/>Home · Events · Rules · Import · Settings"]
    P["App presets<br/>sender numbers · rule templates"]
  end
  subgraph SDK["SignalKit SDK"]
    C["collector<br/>SMS · notifications · history"]
    G["privacy gate"]
    R["rules engine"]
    S["storage (Room)"]
  end
  C --> G --> S
  R --> S
  UI <--> S
  P --> UI
```
The app adds only UI, presets and domain hints (for example, which senders look like bank alerts). Collection, filtering, rules and storage are SDK code.

## SignalKit SDK
The [SignalKit SDK](https://github.com/codeByWooChan/signalkit-sdk) is the reusable Android library behind this app:
- one privacy gate for every source
- user-defined rules with typed field extraction
- `MatchedSignalSink` for apps that keep their own database
- optional Room storage with Keystore-HMAC duplicate keys
- no permissions added by the library

| Repository | Role |
|---|---|
| [signalkit-sdk](https://github.com/codeByWooChan/signalkit-sdk) | reusable Android library (collector, rules, storage) |
| signalkit-app (this) | end-user application and SDK reference |

## Requirements and limitations
- Android 8.0 (API 26) or later; tested on a Samsung Galaxy with Android 17 / One UI 9. The UI is Korean.
- Chat/RCS and long MMS do not arrive as SMS. Messaging-app notification collection gets them only as far as the notification shows them (text may be shortened; muted chats are not delivered).
- Android 15+ redacts notifications that contain a one-time code for notification listeners. Android 17 holds SMS with a one-time code for three hours from apps targeting API 37 or higher (this app targets 36; WebOTP-format messages are held for all apps). OTPs are never stored here anyway.
- Notifications dismissed while the listener was disconnected cannot be recovered. Force-stopping the app pauses collection until it is opened again.
- Message formats differ by bank and card company. Templates are starting points; check them with the Rule tester.

## Roadmap
- English UI
- Export (CSV) of extracted values
- Features driven by real use

## Contributing
See [CONTRIBUTING.md](CONTRIBUTING.md). Never include real messages, phone numbers, account or card numbers in issues, code or screenshots. Use the demo data in `DocsScreenshotTest`.

## License
Copyright 2026 codebywoochan. Licensed under the [Apache License, Version 2.0](LICENSE).

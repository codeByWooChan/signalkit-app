# Changelog

All notable changes to the SignalKit app. Versions follow `appVersionName` in `gradle.properties`.

## [Unreleased]
### Changed
- Uses SignalKit SDK 0.1.0 from Maven Central (previously a local 0.1.0-SNAPSHOT build); building the app no longer needs the SDK repository.
- New logo and launcher icon: a message bubble with narrowing lines (messages in, only what matters out); themed icon uses an outline version.
- Home: status badge, larger received/stored counts, failures highlighted when > 0, recent events shown before the chart, clearer chart axis and legend, logo in the title.
- Events and event detail: category icons and colors (card, cancel, deposit, withdrawal, payment, parcel, subscription, trade) inferred from the rule name; falls back to the source avatar. Shapes and names are shown together with colors.
- Rule editor: allowed apps shown with app name and icon (package name only as fallback).
- SDK status and validation messages are shown in Korean through an app-side mapping (`SdkTextKo`); the SDK now returns English text.
- Licensed under the Apache License 2.0.
### Fixed
- Sender IDs with letters and digits (e.g. `BANK123`) are no longer treated as the same sender as another ID or number with the same digits. An allowed sender of this kind saved by an earlier version must be added again.

## [0.6.2] — 2027-01-01
### Added
- Data management: delete by **saved date** (e.g. undo a history import) in addition to message date.
- Public README, gallery and screenshots rendered from the real UI with synthetic demo data (`DocsScreenshotTest`).

## [0.6.1] — 2026-12-31
### Added
- Settings → Privacy → **Allow screen capture** (off by default; recent-apps preview stays hidden).
### Fixed
- Rules saved without any keyword no longer match every message (SDK validation and engine fix).

## [0.6.0] — 2026-12-31
### Changed
- Collection, rules and storage moved to the standalone **SignalKit SDK** (`io.github.codebywoochan:signalkit`); this repository contains only the app.
- Privacy gate now runs before every sink and observer; sender discovery reads only metadata for personal numbers.
- Existing data, settings, permissions and notification access are kept on update (same component names).

## [0.5.0]
- SDK pre-refactoring: explicit API, internal Room entities, capabilities API, rule repository with versions.

## [0.4.x]
- Past SMS/MMS import with preview and resume, sender discovery, rule tester, UI redesign (light/dark), diagnostics, processing logs, performance measurement.

## [0.3.0]
- User-defined rule engine: AND/OR/NOT, regex with timeout, typed field extraction, rule templates.

## [0.2.0]
- Room storage, duplicate detection, search and paging.

## [0.1.0]
- Realtime SMS and notification collection from allowed sources; sensitive-message exclusion.

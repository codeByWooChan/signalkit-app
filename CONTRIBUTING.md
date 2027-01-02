# Contributing

Thanks for your interest. This app is the reference application for the [SignalKit SDK](https://github.com/codeByWooChan/signalkit-sdk). Collection, privacy and rule logic belong in the SDK; this repository holds UI, presets and app-level hints.

## Build
```bash
./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug
```
The SDK comes from Maven Central. To try an unreleased SDK change, publish it from the SDK repository with `./gradlew publishToMavenLocal` and temporarily add `mavenLocal()` (limited to `io.github.codebywoochan`) in `settings.gradle.kts`; do not commit that.
Screenshots for docs: `scripts/update-readme-screenshots.sh`.

## Rules
- **No real data.** Never commit real messages, phone numbers, account or card numbers, screenshots of a real device, or database files. Use the demo data in `DocsScreenshotTest` (`1588-0000`, `com.example.*`, "가상/예시" merchants).
- Do not log message bodies, titles or senders.
- Do not add the `INTERNET` permission, analytics or ad SDKs.
- Keep `applicationId`, settings names and manifest component names (`kr.signal.collector.*`) unchanged; existing users' data and permissions depend on them.
- UI: reuse `ui/theme` and `ui/components`; no hard-coded colors. After UI changes, run the screenshot tests and look at the images.
- Keep `docs/private/` out of commits (personal notes; ignored by Git).

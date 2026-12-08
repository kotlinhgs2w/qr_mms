# QR MASTER PRO — LIQUID GLASS EDITION

Native Android QR utility built with Kotlin, Jetpack Compose, CameraX, ML Kit, ZXing and Room.

## Current functionality

- Live CameraX scanner with a centered viewfinder frame and center-area QR recognition.
- ML Kit barcode decoding.
- Result screen classifies website, Wi-Fi, email, phone, SMS, location, contact and plain text payloads.
- Website links are **never opened automatically**: the user reviews the decoded address and taps “Перейти на сайт”.
- Phone, email, SMS and map actions open the relevant Android app only after the user taps the action.
- Wi-Fi SSID/password are displayed for review; the password can be copied.
- QR generation and QR preview using ZXing.
- Local Room history, favorites, search and clipboard copy.
- Soft mint/lavender dark-glass visual theme.
- GitHub Actions compiles, runs JVM unit tests and builds a debug APK.

## Build

Requires JDK 17 and Android SDK 36.

```bash
gradle :app:compileDebugKotlin
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs on pushes to `main` and manual workflow dispatch. Download the `QR-MASTER-PRO-debug` artifact from the successful Actions run.

## Remaining work

The current branch is an evolving implementation, not a claim that every planned feature is complete. Structured Wi-Fi/contact/calendar creation forms, gallery scanning, QR color/style editor, persistent DataStore settings, full Navigation Compose routing, sharing/saving PNG, torch/camera switching and device-level QA still need implementation and testing.

# QR MASTER PRO — LIQUID GLASS EDITION

Native Android application using Kotlin, Jetpack Compose, CameraX, ML Kit, ZXing and Room.

## Build
Requires JDK 17 and Android SDK 36.

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest
```

APK: `app/build/outputs/apk/debug/app-debug.apk`

GitHub Actions builds on pushes to `main` and manual workflow dispatch. Download the `QR-MASTER-PRO-debug` artifact from Actions.

Core functions in this initial repository version: QR generation, live camera scanning, local Room history/favorites, search, clipboard copy, and QR preview. Structured Wi-Fi/vCard/calendar forms, gallery import, full settings persistence, QR styling and on-device QA are follow-up work.

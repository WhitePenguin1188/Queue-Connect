# QueueConnect — Android starter app

A native Kotlin + Jetpack Compose receptionist app with a Google Material-inspired UI.

## Included
- Customer name and phone entry
- Small local queue list
- Editable SMS and WhatsApp templates, with `{name}` placeholder
- Editable Hindi, Telugu and English call scripts
- Microphone dictation through Android's speech-recognition intent (asks for microphone permission)
- On-device Android TextToSpeech preview for Hindi, Telugu and English (availability depends on installed TTS voices)
- SMS composer handoff using the phone's own SIM
- WhatsApp handoff using a prefilled `wa.me` message
- Phone dialer handoff using the phone's own SIM
- Local persistence with Android DataStore; no cloud database

## Important platform limitations
1. SMS opens the system composer. The receptionist reviews and taps Send. Silent SMS sending requires sensitive permissions and may be restricted by Google Play policy.
2. WhatsApp opens a prefilled chat. The receptionist taps Send; the regular WhatsApp app does not provide a supported way for this app to silently send messages.
3. The app can open the phone dialer for a SIM call, but an ordinary third-party Android app cannot reliably inject synthesized audio into an active cellular call or implement a carrier-grade IVR. “Press 1/2/3” automated call menus require a telephony/IVR provider or a supported managed telephony integration.
4. Android speech recognition may rely on the device's configured recognition service and may require network access depending on installed language packs/provider.
5. TTS language support depends on the Android device's installed voice data. Install Hindi, Telugu and English voices in Android Text-to-Speech settings if missing.

## Build
- Open this folder in Android Studio (Ladybug or newer recommended).
- Allow Gradle sync and install Android SDK 35.
- Run on an Android 8.0+ device.
- Grant microphone permission when prompted.

This is a source project, not a signed APK. Build/sign the APK from Android Studio for installation or distribution.

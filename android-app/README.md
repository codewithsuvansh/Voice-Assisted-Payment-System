# android-app

Native Android app (Kotlin, Jetpack Compose, Material 3) for voice-assisted UPI payments. The user taps the mic, says who to pay, confirms on a large-text screen, and then finishes the payment in their own UPI app (GPay, PhonePe, …), entering their PIN there.

This app never moves money itself and never sees or stores a UPI PIN.

## Requirements

- Android Studio (a recent stable release that supports AGP 9.4).
- Android SDK Platform 37 (`compileSdk`). Android Studio offers to install it on first sync if it is missing.
- JDK 17 or newer. Android Studio's bundled JDK works.
- A phone or emulator on Android 7.0 (API 24) or newer.

| Tool | Version |
|---|---|
| Gradle (wrapper) | 9.6.0 |
| Android Gradle Plugin | 9.4.1 (compiles Kotlin itself, so no `kotlin-android` plugin) |
| Kotlin / Compose compiler | 2.2.10 |
| Compose BOM | 2026.02.01 |
| Room / KSP | 2.8.5 / 2.3.12 |

## Open and run

1. In Android Studio choose **File → Open** and select this `android-app/` folder, not the repository root.
2. Let Gradle sync. Android Studio creates `local.properties` with your SDK path.
3. Pick a device and press **Run ▶**. The app starts in **Demo Mode** (see below), so no backend or UPI app is needed to try every screen.

From a terminal:

```bash
cd android-app
./gradlew assembleDebug        # APK in app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # JVM unit tests
./gradlew installDebug         # install on a connected device
```

## Connecting to the backend

The backend URL is read from `local.properties`, which is git-ignored:

```properties
backend.url=http://192.168.1.20:3000
```

- **Emulator:** leave it unset. The default `http://10.0.2.2:3000` reaches a backend running on your laptop.
- **Phone on the same Wi-Fi:** use your laptop's LAN IP, as above.
- **Deployed backend:** use its `https://` URL.

Debug builds allow plain HTTP for local development (`src/debug/res/xml/network_security_config.xml`). Release builds only allow HTTPS.

Re-sync Gradle after changing `backend.url`. The URL in use is shown at the bottom of **Settings**.

Start the backend as described in [`backend/README.md`](../backend/README.md).

## Demo Mode

Demo Mode is **on by default**. While it is on:

- a yellow **"DEMO MODE · no real money moves"** banner is shown on every screen;
- confirming a payment never opens a UPI app; the result is simulated;
- every simulated result screen says **"SIMULATED RESULT … no money was sent"**.

In **Settings → Demo Mode** you can choose:

- **After recording, use:** the real backend (`/pay`), or a simulated reply ("payment understood", "information missing", "contact not found", "not understood"). The simulated replies need no backend or API keys. With the real backend, payments still stay simulated while Demo Mode is on.
- **Simulated payment result:** Success, Failure, or No response from UPI app.

Turning Demo Mode off asks for confirmation. Whether a payment is simulated is fixed when the confirmation screen opens, so toggling the setting later cannot turn a demo payment into a real one.

## Real payments

With Demo Mode off, **Confirm and pay** opens the phone's UPI app with
`upi://pay?pa=<upi id>&pn=<name>&am=<amount>&cu=INR`. The user enters their PIN in that app.

- The link is always built from the amount, name and UPI ID shown on the confirmation screen. The backend's `upi_uri` is not used, so what is paid is what was confirmed.
- The app shows **success only if the UPI app explicitly returns `Status=SUCCESS`**. An explicit failure shows "Payment failed". Anything else (no response, back pressed, `SUBMITTED`/pending) shows **"We could not confirm this payment"** and tells the user to check their UPI app before trying again.
- The seeded sample contacts use the non-existent `@example` handle. The real payment path refuses them, so add a real contact to test real payments.

## Screens

| Screen | When |
|---|---|
| Language | First launch; later from Settings |
| Idle | Big mic button, "Tap and say who to pay", Contacts, Settings |
| Listening | Recording 16 kHz mono WAV (stops on "Done speaking" or at 30 s) |
| Processing | "One moment…" while `/pay` runs (or while a demo payment is simulated) |
| Missing information | `status: need_info`: shows the backend's question, "Speak again" |
| Confirmation | Amount, name, UPI ID, Read aloud, Confirm / Cancel |
| Waiting for UPI app | Real payments only, while the UPI app is open |
| Result | Success / Failed / Not confirmed (labelled when simulated) |
| Failure | Errors, `not_understood`, `contact_not_found` (with "Open contacts"), Try again / Cancel |
| Contacts → Amount | Pick a contact, type the amount on a large keypad, then Confirmation |
| Add contact | Name and UPI ID, validated |

## How the app uses `/pay`

The backend returns only what it heard: `payment: {payee_name, amount}` (see the root README).

1. On `confirm`, the app looks up `payee_name` in the on-device contacts (case-insensitive).
   - Found → Confirmation screen with the contact's UPI ID.
   - Not found → the app emits "contact not found" itself, with its own message and an **Open contacts** button. The backend's confirm audio is not played in this case.
2. On `need_info`, the backend's question (for example "How much do you want to send to Ramesh?") is shown and spoken, with **Speak again**.
3. On `not_understood`, the error screen offers **Try again**.

Spoken replies play the backend's `tts_audio` (MP3). If it is empty because the backend's TTS failed, the app reads `speech` aloud with the phone's own text-to-speech.

## Code layout

```
com.example.voicepay
├── MainActivity.kt          # hosts Compose; launches the UPI intent and receives its result
├── VoicePayApplication.kt   # app-wide singletons (settings, contacts, /pay client)
├── ui/
│   ├── PayViewModel.kt      # all screen transitions
│   ├── Screen.kt            # sealed Screen state, UiText, one-off Effects
│   ├── VoicePayRoot.kt      # maps Screen -> composable, mic permission, Back handling
│   ├── components/          # large buttons, mic button, demo banner
│   ├── screens/             # Voice, Payment, Contact, Settings screens
│   └── theme/               # high-contrast colours, enlarged typography
├── network/                 # /pay client (OkHttp + kotlinx.serialization), response mapping
├── voice/                   # AudioRecord capture, WAV header, reply playback
├── payment/                 # REAL path: amounts, UPI ID checks, upi:// link, result parsing
├── demo/                    # DEMO path: fake /pay replies, simulated payment outcomes
├── data/                    # Room: contacts, seeded with sample contacts
└── settings/                # language and Demo Mode preferences
```

## Known limitations (prototype)

- If Android kills the app while the UPI app is open, the result is lost and the app restarts on the Idle screen. The user must check their UPI app.
- UPI apps report results inconsistently, which is why anything without an explicit `Status=SUCCESS` is shown as "not confirmed". Some UPI apps also reject person-to-person intents launched from third-party apps.
- **"Speak again" starts over.** `/pay` is stateless, so after "How much do you want to send to Ramesh?" the user must repeat the whole request ("Pay 500 to Ramesh"); saying only "500" gets asked for the payee. Supporting short answers needs the backend to accept context from the previous turn.
- Name matching is exact (ignoring case). A name the speech service spells differently from the saved contact (for example "Ramesh" vs "Rames") is reported as not found.
- On-screen text, and the app's own spoken messages (such as "contact not found"), are English only. Speech recognition and the backend's spoken replies use the chosen language.

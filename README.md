# JARVIS — Advanced Android Assistant

A native Android personal assistant with a Stark-inspired holographic interface, tap-to-talk voice input, spoken responses, configurable AI connectivity, local conversation history, private on-device memory and Android shortcuts.

## Implemented features

- Kotlin + Jetpack Compose Android app.
- Animated cyan holographic HUD and dark interface.
- Text chat, tap-to-talk speech recognition and Android Text-to-Speech.
- Configurable OpenAI-compatible chat-completions endpoint and model.
- API key encrypted using AES-GCM with an Android Keystore key.
- Local conversation history (last 100 messages).
- User-controlled local memory commands:
  - `remember that <fact>`
  - `what do you remember about me`
  - `forget all memories`
- Device commands:
  - `open <app name>`
  - `open settings`
  - `search <query>`
  - `call <phone number>` (opens dialer; does not place the call)
  - `sms <phone number> <message>` (opens a draft; does not send automatically)
  - `navigate to <place>` (opens a maps app)
  - `set alarm for HH:MM`
  - `remind me in 20 minutes to <task>`
  - `remind me at HH:MM to <task>`
  - `what time is it` and `what is the date`
  - `clear chat` or `delete chat history`
- Reminder notifications, with Android notification permission handling and reboot restoration.
- GitHub Actions builds a debug APK and uploads it as an artifact.

## AI provider configuration

1. Install and open JARVIS.
2. Open the gear/settings control.
3. Enter an API key from a provider that supports the OpenAI chat-completions request format.
4. Enter that provider's HTTPS chat-completions endpoint and model identifier.
5. Save and send a message.

The key is stored encrypted on the device. It is not part of the source code, Git history or repository. API usage may incur charges according to the provider. The app does not provide an API subscription or free quota.

## Build

Requirements: Android Studio, JDK 17, Android SDK 35 and Gradle 8.9.

- Open the repository in Android Studio and allow Gradle sync.
- Run the `app` configuration on a device or emulator.
- Or run `gradle assembleDebug`.
- The debug APK is generated at `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions also uploads the APK as the `jarvis-debug-apk` artifact for successful builds.

## Privacy and safety

- The app only starts microphone recognition after the user taps the microphone.
- Android speech recognition may use the device's configured recognition service and may process audio online.
- AI chat content and user-approved saved memory are sent to the configured AI provider when an AI answer is requested.
- Personal memory and conversation history are stored locally in app preferences. Use the memory commands to clear saved facts.
- API credentials are encrypted with Android Keystore. Do not paste keys into GitHub, source files or public issues.
- Device actions are restricted to explicit commands and Android intents.

## Not yet complete / requires real-device validation

- Always-on wake-word activation. This needs an explicit privacy and foreground-service design and cannot be guaranteed across Android manufacturers or battery policies.
- Full physical-device QA across Android versions and manufacturer ROMs.
- Signed release APK and release signing-key setup.
- Optional integrations beyond the generic OpenAI-compatible AI endpoint.

## Current status

The project is under active development. GitHub Actions is the source of truth for whether the latest commit builds. A successful debug build does not replace physical-device testing.

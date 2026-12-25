# JARVIS build and release status

## Automated build

- Latest verified main commit: `0ac080ce71c51d7fc1232207b6d50136ecd86dfd`.
- Latest GitHub Actions run: `51853048030` — build and unit-test workflow succeeded and uploaded `jarvis-debug-apk`.

- GitHub Actions workflow: `.github/workflows/android.yml`
- Runs unit tests and assembles the Android debug APK on pushes and pull requests.
- Successful runs upload an artifact named `jarvis-debug-apk`.
- Always use the artifact from the latest successful run; an older successful artifact may not contain the latest features.

## Implemented in the repository

- Native Android Compose app and animated holographic HUD.
- Tap-to-talk voice input and text-to-speech output.
- OpenAI-compatible AI chat endpoint and configurable model.
- API key encrypted with Android Keystore.
- Local chat history and user-controlled local memory.
- Explicit Android commands for app launch, settings, web search, alarms, reminders, dialer, SMS draft and map intents.
- Reminder notifications with local persistence and reboot restoration.

## Still requires owner/device participation

- Supply an AI provider API key in the app. Never commit it to this public repository.
- Install the APK and grant microphone and notification permissions.
- Test voice recognition, AI provider configuration, reminders, app intents and device-specific behaviour on the actual phone.
- Decide whether to enable a wake-word service. It needs an explicit always-on microphone/privacy decision and is not included in this build.
- Create and protect a release-signing keystore before producing a distributable signed release APK.

A passing cloud build confirms compilation and automated unit tests only. It does not certify physical-device behaviour.

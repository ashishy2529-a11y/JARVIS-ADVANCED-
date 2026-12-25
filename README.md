# JARVIS-ADVANCED-

A native Android personal-assistant project, built in real milestones rather than as a static demo.

## Current build: 0.1.0

- Native Android application using Kotlin and Jetpack Compose.
- Tony Stark-inspired dark holographic HUD with animated cyan circular instrumentation.
- Text conversation screen.
- Tap-to-talk speech recognition using the Android speech service.
- Spoken responses using Android Text-to-Speech.
- Local starter commands for greetings, date, time and help.
- Android intents for opening installed apps, opening system settings, web search and setting alarms through the Clock app.
- No API key or account required for this starter build.

## Build and run

Requirements: Android Studio, JDK 17, Android SDK 35 and Gradle 8.9.

1. Clone this repository.
2. Open the project folder in Android Studio.
3. Allow Gradle sync to finish.
4. Connect an Android phone with USB debugging enabled, or use an emulator.
5. Run the `app` configuration.
6. Allow microphone permission when you first tap the microphone.

You can also build a debug APK from a machine with Gradle installed:

```bash
gradle assembleDebug
```

APK location: `app/build/outputs/apk/debug/app-debug.apk`.

## Privacy and current limitations

- The microphone is activated only after the user taps the microphone control.
- Android's speech recognition service may process audio using its own network service, depending on device configuration.
- This version does not upload chat messages to a custom server.
- Do not commit API keys, passwords, personal data or signing credentials to this public repository.
- There is no hidden always-listening service in this version.
- The starter response engine is not a general-purpose AI model.

## Roadmap

1. Starter voice/text app and local commands.
2. Optional AI provider configuration, conversation history and persistent memory.
3. User-approved Android actions: open apps, alarms, reminders and supported intents.
4. Opt-in wake-word/background mode with visible notification and battery controls.
5. Testing, privacy review, release signing and APK distribution.

## Project status

Early development. The latest Android build is being verified by GitHub Actions. Cloud AI, persistent memory, background wake word and device testing are not complete yet.

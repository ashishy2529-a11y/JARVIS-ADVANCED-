# First-run setup guide

This guide covers the owner actions needed after downloading a successful debug build.

## 1. Download the APK

1. Open the repository's **Actions** tab on GitHub.
2. Open the newest **Android CI** run with a green success check.
3. In its Artifacts section, download `jarvis-debug-apk`.
4. Extract the ZIP archive. It contains `app-debug.apk`.
5. Transfer the APK to your Android phone if you downloaded it elsewhere.

Always use the artifact from the newest successful run, not an older run.

## 2. Install and grant permissions

1. Open `app-debug.apk` on the phone and approve Android's one-time install-from-this-source prompt if shown.
2. Launch **JARVIS**.
3. Tap the microphone and allow microphone permission.
4. When creating your first reminder, allow notifications so reminder alerts can appear.
5. Keep the microphone permission enabled for tap-to-talk voice input.

## 3. Connect an AI provider

The app includes a generic OpenAI-compatible chat-completions client. You must have an API key from a provider that supports this request format.

1. Create an account with your chosen provider and create an API key in its official dashboard.
2. Check the provider's current pricing, free quota, model names and API endpoint before using it. API calls may cost money.
3. Open JARVIS and tap the gear icon.
4. Paste the API key into **API key**.
5. Enter the provider's HTTPS chat-completions endpoint.
6. Enter the exact model identifier supplied by the provider.
7. Tap **SAVE**, then send a normal question to test it.

The key is encrypted on the phone using Android Keystore. Never put it in this public repository, a source file, a screenshot or a GitHub issue. Use **REMOVE SAVED API KEY** in settings to delete it from the app.

## 4. Try the built-in commands

Type or say these phrases:

- `open YouTube` — opens an installed app by name.
- `open settings` — opens Android Settings.
- `search best beginner Java tutorials` — opens web search.
- `set alarm for 07:30` — opens the Clock app to create an alarm.
- `remind me in 20 minutes to take a break` — schedules a reminder.
- `remind me at 18:30 to study` — schedules a reminder for the next occurrence of that time.
- `call 9876543210` — opens the dialer; you still decide whether to place the call.
- `sms 9876543210 Hello` — opens a message draft; it is not sent automatically.
- `navigate to Raipur railway station` — opens a maps app.
- `what time is it` or `what is the date` — works locally without AI.

## 5. Use local memory and privacy commands

- `remember that I prefer concise answers` — saves a fact locally on the phone.
- `what do you remember about me` — lists saved facts.
- `forget all memories` — deletes saved personal facts.
- `clear chat` — clears saved conversation history.

When an AI answer is requested, saved facts may be included in the request sent to your configured AI provider. Do not save sensitive information.

## 6. What is not included in this build

- Always-on "Hey JARVIS" wake-word listening is not implemented. The microphone currently starts only when you tap it. An always-on mode would require a separate opt-in foreground microphone service, privacy disclosures and testing against your phone's Android/battery restrictions.
- A signed release APK is not generated yet. The release workflow is ready, but it requires you to create a signing keystore and add its credentials as private GitHub Actions secrets (see step 7).
- Physical-device testing is still required. Test voice recognition, reminders, app launching, dialer/SMS/map intents and AI connectivity on your own phone.

## 7. Prepare a signed release APK

The repository includes a manual **Android Release** workflow. It will not run until you create a signing keystore and add its values as GitHub Actions secrets.

1. On a computer with JDK 17 installed, create a keystore and alias. Keep the file and passwords private:

   `keytool -genkeypair -v -keystore jarvis-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias jarvis`

2. Convert the keystore file to a Base64 string. On Linux use `base64 -w 0 jarvis-release.jks`. On macOS use `base64 jarvis-release.jks | tr -d '\n'`.
3. In the GitHub repository, open **Settings → Secrets and variables → Actions → New repository secret**.
4. Add these four secrets:
   - `JARVIS_KEYSTORE_BASE64` — the Base64 string from step 2.
   - `JARVIS_STORE_PASSWORD` — the keystore password.
   - `JARVIS_KEY_ALIAS` — `jarvis`.
   - `JARVIS_KEY_PASSWORD` — the key password.
5. Open the **Actions** tab, select **Android Release**, choose **Run workflow** and start it.
6. When it succeeds, download the `jarvis-release-apk` artifact.

Never commit the keystore or its passwords to this public repository. Keep a secure backup of the keystore; losing it can prevent you from updating the same app signing identity.

## 8. Before sharing the app

Do not share the debug APK as a production release. First complete physical-device testing and decide whether you want always-on wake-word mode. The current app listens only after you tap the microphone.

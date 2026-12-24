# ASCENSION AI 2.0 — Android client

A clean-room Android assistant client built independently from the supplied decompiled package. It does **not** contain OpenAI's proprietary application code, branding assets, credentials, private endpoints, or signing keys.

## Current functionality

- Native Android application using Kotlin and Jetpack Compose.
- Chat interface with conversation history stored locally.
- Configurable HTTPS endpoint for providers implementing the OpenAI-compatible `/v1/chat/completions` contract.
- Configurable model identifier, API key, and system instruction.
- API key encrypted at rest using Android Keystore AES-GCM.
- HTTP error reporting and request timeouts.
- GitHub Actions workflow that runs unit tests and builds a debug APK.

## Requirements

- JDK 17
- Android SDK Platform 35 and Build Tools 35.0.0
- Gradle 8.9
- Android device or emulator with Android 8.0 (API 26) or newer

## Build locally

```bash
gradle :app:testDebugUnitTest
gradle :app:assembleDebug
```

APK output:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The repository does not include a Gradle wrapper JAR. GitHub Actions installs Gradle 8.9 explicitly. You can also generate a wrapper locally with `gradle wrapper --gradle-version 8.9` and commit the resulting wrapper files.

## Build on GitHub

1. Create a new GitHub repository.
2. Upload the contents of this folder to the repository root.
3. Open **Actions** and enable workflows if prompted.
4. Run **Android CI** using `workflow_dispatch`, or push to `main`.
5. Download `ascension-ai-debug-apk` from the successful workflow run's Artifacts section.

The workflow produces a debug-signed APK suitable for testing. For public distribution, configure a release signing process with a key held in GitHub Actions secrets; never commit the keystore or passwords.

## Configure the AI provider

Open Settings in the app and enter:

- Base URL, for example `https://api.openai.com`
- Model identifier supported by your provider
- API key issued by that provider
- Optional system instruction

The client sends a request to `<base-url>/v1/chat/completions` (or appends only `/chat/completions` if the URL already ends in `/v1`). Provider compatibility varies. The configured provider must support the OpenAI-compatible Chat Completions request/response format.

**Security note:** Android Keystore protects the stored key at rest, but a key used by a mobile app can still be exposed on a compromised/rooted device or through runtime instrumentation. For a production multi-user product, use an authenticated backend proxy and do not embed a shared provider key in the APK.

## What this is not

- It is not the official ChatGPT application and does not sign in to OpenAI's consumer ChatGPT account.
- It does not reproduce paid ChatGPT features, private services, model weights, voice, image generation, browsing, or account entitlements.
- It does not contain a local foundation model. Responses require a configured compatible provider and internet access.
- It does not claim autonomous model training or scientific discovery. Those require separate datasets, compute, model infrastructure, evaluation, and implementations.

## Project structure

```text
app/src/main/java/com/ascension/ai/
  MainActivity.kt
  data/
    ApiSettingsStore.kt
    ChatModels.kt
    ConversationStore.kt
    EndpointTools.kt
    OpenAiCompatibleClient.kt
  ui/
    AscensionApp.kt
app/src/test/java/com/ascension/ai/data/
  EndpointToolsTest.kt
.github/workflows/android.yml
```

## License and provenance

This clean-room project is an independent implementation. The uploaded archive was treated as an inspection reference only; its proprietary code and assets were not copied into this application. Add an appropriate license before publishing this repository.

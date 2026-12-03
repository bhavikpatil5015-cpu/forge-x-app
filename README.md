# Forge X

Forge X is a native Android, local-first chat workspace. Conversation history
is stored on-device. OpenRouter chat is available when the user supplies an
OpenRouter API key; the app does not require a paid model.

## Requirements

- JDK 17
- Android SDK platform 35 and Build Tools 35.0.0

## Build and test

Use the Gradle wrapper to build and run the device integration tests (an Android
emulator or connected device is required):

```shell
./gradlew compileDebugAndroidTestKotlin
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Current capabilities

- Room-backed local conversation history, message persistence, deletion, and search.
- DataStore-backed System, Dark, and Light appearance preferences.
- Local chat, conversation search/history, settings, and app information screens.
- OpenRouter model discovery, free-model labeling, and on-device model selection.
- Streamed OpenRouter chat responses with conversation context, cancellation, and retry.
- OpenRouter API keys encrypted with AES-GCM using a key held by Android Keystore.
- User and assistant messages stored locally with a versioned Room migration.

## Provider setup

Open **Settings → AI provider**, enter an OpenRouter API key, then load the live
model list and select a model. Availability and free-model offerings come from
OpenRouter and can change. Forge X does not bundle provider credentials.
When AI responses are requested, the conversation context is sent to OpenRouter
for processing; conversation history is also retained locally on the device.

## Phase 2 status

OpenRouter chat is implemented. Termux command execution, OpenCode agent
sessions, approval orchestration, file-change reporting, and Cline integration
are not implemented yet. Cline CLI's published platform binaries target
Linux/macOS/Windows; its official CLI documentation does not list Android or
Termux, so Forge X does not claim Cline compatibility.

OpenCode publishes a JSON-event CLI (`opencode run --format json`), but its
official docs do not establish Termux support. A separate community package,
[`opencode-termux`](https://www.npmjs.com/package/opencode-termux), advertises
an Android/Termux runtime; it has not been installed or validated on a device,
so Forge X does not yet invoke or install it.

- [OpenCode CLI documentation](https://opencode.ai/docs/cli/commands/)
- [Termux RUN_COMMAND requirements](https://github.com/termux/termux-app/wiki/RUN_COMMAND-Intent)
- [Cline CLI platform/install documentation](https://github.com/cline/cline/blob/main/apps/cli/README.md)
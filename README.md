# Forge X

Forge X is a native Android, local-first chat workspace. Phase 1 stores user
messages and conversation metadata on-device; it does not connect to an AI
provider or execute agent/terminal tasks.

## Requirements

- JDK 17
- Android SDK platform 35 and Build Tools 35.0.0

## Build and test

Use the Gradle wrapper to build and run the device integration tests (an Android
emulator or connected device is required):

```shell
./gradlew compileDebugAndroidTestKotlin
./gradlew connectedDebugAndroidTest
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Phase 1 capabilities

- Room-backed local conversation history, message persistence, deletion, and search.
- DataStore-backed System, Dark, and Light appearance preferences.
- Local chat, conversation search/history, settings, and app information screens.

AI responses, model selection, account/profile, cloud sync, file attachments,
projects, and terminal execution are intentionally unavailable until their
real services are implemented.
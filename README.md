# Hearing Support

Hearing Support is a personalized Android application for people with hearing impairments. It helps users create an individual hearing profile, process audio in real time, recognize important words and environmental sounds, and make in-app voice calls with additional audio support.

## Project Overview

The app combines several hearing-support workflows in one mobile product:

- hearing test flow with saved results;
- personal frequency correction profile;
- real-time microphone audio processing through headphones;
- uploaded audio file processing;
- gain and equalizer adjustment for different listening situations;
- keyword recognition with notifications;
- environmental sound detection with TensorFlow Lite and YAMNet;
- hearing test calendar and history;
- contacts and voice calls powered by Agora;
- Firebase Authentication, Firestore user/signaling data, and FCM incoming-call notifications.

This project is not a medical diagnostic tool. It is intended for personal audio assistance, accessibility-oriented experiments, and demonstration of mobile audio-processing features.

## Main Screens

- **Welcome / Login / Register** - onboarding, sign in, and account creation.
- **Home** - app overview, getting-started guidance, and safe listening status.
- **Hearing Test** - hearing threshold check and results flow.
- **Audio Processing** - real-time and uploaded-audio processing modes.
- **Situation Cards** - listening profiles for different environments.
- **Calendar** - saved hearing tests and threshold history.
- **Contacts** - user contacts and call entry point.
- **Word Settings** - tracked keywords and alert behavior.
- **Sound Settings** - tracked environmental sounds.
- **Profile** - user information and sign out.
- **Active Call** - incoming and outgoing call experience.

## Tech Stack

- Kotlin
- Android SDK
- Jetpack Compose and Material 3
- Navigation Compose
- Coroutines / Flow
- Hilt
- Room
- DataStore Preferences
- Firebase Auth, Firestore, Firebase Cloud Messaging
- Agora Voice SDK
- Android `AudioRecord` / `AudioTrack`
- Vosk Android for speech recognition
- TensorFlow Lite with YAMNet for sound classification
- Gradle Kotlin DSL

## Build Versions

| Component | Version / value |
| --- | --- |
| Gradle Wrapper | 8.13 |
| Android Gradle Plugin | 8.13.2 |
| Kotlin | 2.0.21 |
| KSP | 2.0.21-1.0.25 |
| Java target | 11 |
| compileSdk | 36 |
| minSdk | 26 |
| targetSdk | 36 |
| applicationId | `com.example.hearingsupport` |
| versionCode | 1 |
| versionName | 1.0 |
| Jetpack Compose BOM | 2024.09.00 |
| Room | 2.6.1 |
| Hilt | 2.56.2 |
| Firebase BoM | 34.11.0 |
| Agora Voice SDK | 4.6.1 |
| Vosk Android | 0.3.47 |
| TensorFlow Lite | 2.16.1 |

## Project Structure

```text
.
|-- app/
|   |-- build.gradle.kts
|   |-- google-services.json
|   `-- src/main/
|       |-- assets/
|       |   `-- yamnet.tflite
|       |-- java/com/example/hearingsupport/
|       |   |-- data/          # local DB, DataStore, Firebase and Agora implementations
|       |   |-- di/            # Hilt modules
|       |   |-- domain/        # models, repositories and business logic
|       |   |-- feature/       # screens and ViewModels grouped by feature
|       |   |-- navigation/    # routes and NavHost
|       |   `-- ui/            # theme and shared UI shell
|       `-- AndroidManifest.xml
|-- gradle/libs.versions.toml  # dependency version catalog
|-- build.gradle.kts           # root Gradle plugins
`-- settings.gradle.kts
```

## Requirements

- Android Studio with Gradle 8.x and Android Gradle Plugin 8.x support.
- Android SDK Platform 36.
- JDK 11 or a compatible JDK configured in Android Studio.
- Android device or emulator running Android 8.0+.
- Microphone access on the test device.
- Valid Firebase and Agora configuration for authentication, push notifications, and calls.

## Run After Getting the Project

1. Open the project root folder in Android Studio.
2. Wait for Gradle Sync to finish.
3. Make sure `app/google-services.json` exists and belongs to your Firebase project.
4. Check Agora values in `app/build.gradle.kts`: `AGORA_APP_ID`, `AGORA_TEMP_TOKEN`, and `AGORA_TEMP_CHANNEL`.
5. Connect an Android device or start an emulator.
6. Run the `app` configuration from Android Studio.
7. Grant microphone and notification permissions on first launch.

## Build Commands

Windows:

```powershell
.\gradlew.bat assembleDebug
```

macOS / Linux:

```bash
./gradlew assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

Release build:

```powershell
.\gradlew.bat assembleRelease
```

A production release build requires proper app signing configuration. The current `release` build type has code minification disabled with `isMinifyEnabled = false`.

## Tests

Unit tests:

```powershell
.\gradlew.bat test
```

Android instrumentation tests:

```powershell
.\gradlew.bat connectedAndroidTest
```

Full Gradle verification:

```powershell
.\gradlew.bat check
```

## Android Permissions

The app uses permissions related to audio capture, foreground audio processing, notifications, networking, Bluetooth, and calls:

- `RECORD_AUDIO`
- `POST_NOTIFICATIONS`
- `FOREGROUND_SERVICE`
- `FOREGROUND_SERVICE_MICROPHONE`
- `INTERNET`
- `MODIFY_AUDIO_SETTINGS`
- `ACCESS_NETWORK_STATE`
- `ACCESS_WIFI_STATE`
- `BLUETOOTH`
- `BLUETOOTH_CONNECT`
- `READ_PHONE_STATE`
- `VIBRATE`
- `USE_FULL_SCREEN_INTENT`

## Local Data and Models

- Room stores users, hearing tests, thresholds, hearing profiles, keywords, situations, contacts, and tracked sounds.
- DataStore stores session data, safe listening state, and local maintenance metadata.
- `app/src/main/assets/yamnet.tflite` is used for environmental sound classification.

## External Services

Firebase is used for:

- user authentication;
- user directory and call signaling data in Firestore;
- incoming-call push notifications through FCM.

Agora is used for the voice channel during active calls. The project currently keeps demo/temp Agora values in `BuildConfig`, so real deployments should replace them with values from your Agora project and use a proper token issuing flow.

## GitHub Description

Kotlin + Jetpack Compose Android app for personalized hearing support with hearing tests, real-time audio processing, keyword and sound recognition, Firebase auth, and Agora voice calls.

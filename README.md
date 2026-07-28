# Personalized Hearing Assistance Application

An Android application designed to provide personalized sound enhancement for people with hearing impairments.

The application allows users to evaluate their hearing, process uploaded audio recordings, enhance sound in real time, and configure frequency amplification according to their individual hearing profile, personal preferences, and surrounding environment.

## Project Purpose

The purpose of this project is to develop an Android application that improves sound perception through personalized audio processing.

The application provides hearing assessment tools and allows users to adjust sound amplification models for different situations. It can process both uploaded audio files and live audio captured through the device microphone.

## Main Features

* User registration and authorization
* Application information and onboarding
* Personalized hearing assessment
* Audio file uploading and processing
* Real-time audio processing
* Frequency amplification configuration
* Sound processing modes for different environments
* Personalized sound enhancement models
* In-app calls with signal processing
* Contact management
* Word dictionary with individual volume settings for each word
* User profile and application settings

## Technology Stack

### Development

* Android Studio
* Kotlin
* Gradle
* Kotlin DSL

### Android Frameworks and Libraries

* Jetpack Compose
* Kotlin Coroutines
* Flow
* Hilt Dependency Injection
* Room Database

### Audio Processing

* AudioRecord
* AudioTrack

### Speech Recognition

* Vosk Speech Recognition

## Application Structure

### Authentication

The authentication module handles user registration, authorization, and access to personalized application features.

### Application Information

This section provides users with information about the purpose of the application, its functionality, and the available sound enhancement tools.

### Hearing Assessment

Users can complete a hearing test to identify individual hearing characteristics. The results can be used to configure personalized frequency amplification.

### Audio File Processing

Users can upload audio recordings and process them using the selected sound enhancement settings.

### Real-Time Audio Processing

The application captures sound through the device microphone, processes it, and plays the enhanced signal through connected headphones or the device audio output.

### Sound Enhancement Models

Users can create and configure different sound amplification models depending on their environment, such as quiet rooms, public spaces, outdoor areas, or conversations.

### In-App Calls

The application supports calls with real-time audio signal processing and contact management.

### Personalized Word Dictionary

Users can add words to a personal dictionary and configure an individual volume level for each word to improve speech perception.

### Profile Settings

Users can update their profile information and manage application preferences, audio settings, and personalized sound processing options.

## Installation and Setup

### Requirements

* Android Studio
* Android SDK
* Android device or emulator
* Microphone access
* Audio output device or headphones

### Running the Application

1. Install Android Studio.
2. Clone or download the project.
3. Open Android Studio.
4. Select the root folder of the project.
5. Wait for Gradle Sync to complete.
6. Connect an Android device or start an emulator.
7. Grant the required microphone and storage permissions.
8. Run the application using the **Run** button in Android Studio.

## Required Permissions

Depending on the enabled functionality, the application may require access to the following Android permissions.

* Microphone access for real-time audio processing
* Audio and media access for uploading audio files
* Contact access for in-app contact management
* Internet access for application services and speech recognition components

## Audio Processing Workflow

1. The application captures or loads an audio signal.
2. The selected sound enhancement model is applied.
3. Individual frequencies are amplified according to the user settings.
4. The processed signal is played through the selected audio output.
5. Users can adjust the processing parameters based on their hearing needs and environment.

## Project Goals

* Improve speech and sound perception
* Provide personalized frequency amplification
* Support real-time audio enhancement
* Adapt sound processing to different environments
* Make hearing assistance tools accessible through a mobile device
* Provide flexible configuration based on individual user needs

## Build Configuration

The project uses Gradle with Kotlin DSL for dependency management and build configuration.

Before running the application, make sure that all project dependencies are successfully downloaded and that Gradle Sync completes without errors.

## License

This project is intended for educational and research purposes.

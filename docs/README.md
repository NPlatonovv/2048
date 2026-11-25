# 2048

Client-server Android implementation of
the 2048 puzzle game.

## Technology Stack

### Android
- Kotlin
- Java
- Jetpack Compose
- Material 3

### Backend
- Java 21
- Spring Boot
- PostgreSQL

## Project Structure

- android-client/app - Android application
- android-client/game-core - Java game engine
- server - Backend application
- docs - Architecture decisions and documentation

## Build

Open android-client in Android Studio.

To build the Android application:

```powershell
cd android-client
.\gradlew.bat :app:assembleDebug
```

# Local Lemon Car

Local Lemon Car is an Android app for discovering nearby vehicles, contacting sellers,
and managing title, payment, auction, closing, and support workflows. The app is built
with Kotlin, Jetpack Compose, Firebase, Google Maps, and WebRTC.

## Prerequisites

- Android Studio or the Android SDK with API 36
- JDK 17 or newer
- Node.js 20 or newer
- Firebase CLI dependencies installed through this repository

The Gradle wrapper is configured for Gradle 9.3.1.

## Android app setup

1. Copy the environment template:

   ```sh
   cp .env.example .env
   ```

2. Replace the placeholder values in `.env`:

   - `CARSXE_API_KEY` for vehicle-history checks
   - `MAPS_API_KEY` for Google Maps

   The build reads these values through the Secrets Gradle Plugin. `.env` is ignored by
   Git and must not be committed.

3. Place the Firebase Android configuration file at `app/google-services.json`. The
   Firebase Gradle plugin warns when this file is missing; a configured file is required
   for authenticated Firebase features.

4. Open the repository in Android Studio and use the Gradle sync, or build from the terminal:

   ```sh
   ./gradlew assembleDebug
   ```

The debug build uses `debug.keystore` from the repository root. The release build
expects `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables.
If `KEYSTORE_PATH` is omitted, it defaults to `my-upload-key.jks` in the repository root.

## Running tests

Run Android unit tests with:

```sh
./gradlew test
```

For the local Firestore security-rules suite:

```sh
npm install
npm test
```

This starts the Firestore emulator on `127.0.0.1:8085`, runs `firestore.test.js`, and
stops the emulator afterward. The emulator configuration is in `firebase.json`.
The direct rules-test command is available separately when an emulator is already running:

```sh
npm run test:firestore
```

To keep the emulator running separately while developing:

```sh
npm install
npm run emulators
npm run test:firestore
```

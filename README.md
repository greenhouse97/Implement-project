# Local Lemon Car

Local Lemon Car is an Android app for discovering nearby vehicles, contacting sellers,
and managing title, payment, auction, closing, and support workflows. It also includes
a dedicated **Rent-to-Own & Gig-Approval Path** alongside the MSO Title Readiness flow.
The app is built with Kotlin, Jetpack Compose (Material 3), Firebase, Google Maps, and
WebRTC.

## Local Vehicle Comparison

Explore lets buyers compare up to three nearby listings side by side and estimate
monthly ownership and first-year costs. Buyers can adjust shared financing, driving,
energy, insurance, and maintenance assumptions. Local title and registration fees are
included only when the listing city matches a supported jurisdiction; estimates are
planning aids, not quotes, and the buyer's registration location may differ.

## Rent-to-Own & Gig-Approval Workflows

- **Explore Badge & Quick Filter**: Eligible listings display a gig-eligible `$0 Down`
  badge and can be filtered directly from vehicle discovery.
- **4-Step Gig-Lease Onboarding**: Collects identity and driver's license details (age
  21+, driving history attestations, Photo Picker upload without broad storage
  permissions), intended use and active gig platforms (optional approval screenshot to
  waive the `$40` background check fee), payment plan selection with a live
  Due-at-Pickup Civic Ledger (Ownership Track – Weekly, Pay As You Earn, or 6-Month
  Lease), and mandatory rideshare/delivery insurance readiness checks with clear
  TILA/UDAAP/ECOA disclosures.
- **Application Tracking Dashboard**: Accessible from the Profile Hub as a live summary
  card opening a full-screen tracker with status filter chips, live count badges, a
  4-stage review timeline, verification and fee breakdowns, draft resume, Action Needed
  edits/resubmission, and withdrawal controls.
- **Approved Pickup & Payment Tracker**: Once approved, drivers receive an in-app alert
  banner and local status notification, then progress through a 5-item pickup checklist
  and payment schedule tracker supporting weekly, multi-day Pay As You Earn, and 6-month
  lease tracking.

## Prerequisites

- Android Studio or the Android SDK with API 36 (`compileSdk 36`, `targetSdk 36`, `minSdk 24`)
- JDK 17 or newer
- Node.js 20 or newer (required for the built-in `node:test` runner)
- Firebase CLI dependencies installed through this repository (`npm install`)

The Gradle wrapper is configured for Gradle 9.3.1.

## Android app setup

### Option A: Google AI Studio Build

- Manage API keys (`CARSXE_API_KEY` and `MAPS_API_KEY`) in the **Secrets panel in AI
  Studio**. Do not create or use `local.properties` for API keys.
- Firebase AI Logic uses Firebase App Check attestation and does not require a
  `GEMINI_API_KEY`.
- Preview builds, debug signing, and managed Firebase configuration are handled by the
  AI Studio runtime environment.

### Option B: Local Android Studio

1. Copy the environment template:

   ```sh
   cp .env.example .env
   ```

2. Replace the placeholder values in `.env`:

   - `CARSXE_API_KEY` for vehicle-history checks
   - `MAPS_API_KEY` for Google Maps

   The build reads `.env` and `.env.example` through the Secrets Gradle Plugin (and
   `MAPS_API_KEY` from the environment for manifest placeholders). `.env` is ignored by
   Git and must not be committed. Do not store API keys in `local.properties`.

   Firebase AI Logic uses Firebase App Check attestation and does not require a
   `GEMINI_API_KEY`.

3. Place the Firebase Android configuration file at `app/google-services.json`. The
   Firebase Gradle plugin warns when this file is missing; a configured file is required
   for authenticated Firebase features (including Google Sign-In via Credential Manager
   and owner-scoped Firestore access).

   The project uses the named Firestore database
   `ai-studio-android-localdri-caf7eb21-ed13-4be9-bf26-68e51d1636b3` configured in
   `firebase.json`.

4. Open the repository in Android Studio and run Gradle sync, or build from the
   terminal:

   ```sh
   ./gradlew assembleDebug
   ```

### Signing

The debug build uses `debug.keystore` from the repository root (ignored by Git). The
release build expects `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment
variables. If `KEYSTORE_PATH` is omitted, it defaults to `my-upload-key.jks` in the
repository root.

## Running tests

Run Android JVM/Robolectric unit tests with:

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

The direct rules-test command is available separately when an emulator is already
running:

```sh
npm run test:firestore
```

To keep the emulator running separately while developing:

```sh
npm install
npm run emulators
npm run test:firestore
```

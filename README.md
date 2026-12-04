# Noteit

An offline-first personal knowledge and idea manager with an Android client and
a web PWA, sharing one Firebase backend.

## Repository layout

```
android/   Native Kotlin + Jetpack Compose client
web/       React + TypeScript + Vite PWA
firebase/  Firestore rules and indexes
docs/      Product specification and decisions
```

## Status

- Web: https://note-it.pages.dev
- Firebase project: `noteit-immodi-1ce55` (Firestore in `eur3`)
- Authentication still needs its one-time console initialization. See
  [`docs/firebase-setup.md`](docs/firebase-setup.md).

## Firebase

- Project: `noteit-immodi-1ce55`
- Firestore: `eur3`
- Auth: email/password and Google
- Web app and Android app are registered in the project.

## Prerequisites

- Node.js 24+ and pnpm
- Firebase CLI (`firebase login`)
- Wrangler (`wrangler login`)
- Docker for Android builds (image `ghcr.io/cirruslabs/android-sdk:35`)

## Web development

```bash
pnpm install
pnpm web:dev
```

To run against the Firebase Emulator Suite:

```bash
pnpm emulators
```

The web app connects to the emulators automatically when `VITE_USE_EMULATORS=1`
is set, and otherwise uses the configured Firebase project.

## Tests

```bash
pnpm web:test   # unit tests
pnpm web:e2e    # Playwright, expects the emulators to be running
```

Android:

```bash
./scripts/android-emulator.sh start
./scripts/android-emulator.sh test
```

The Android emulator harness is documented in
[`docs/firebase-setup.md`](docs/firebase-setup.md). It uses a cached derived
Docker image and does not require Android Studio.

## Android development

The Android project uses the Android SDK 35 container:

```bash
mkdir -p ~/.cache/noteit/gradle
docker run --rm \
  -v "$PWD/android:/workspace" \
  -v "$HOME/.cache/noteit/gradle:/root/.gradle" \
  -w /workspace \
  ghcr.io/cirruslabs/android-sdk:35 \
  ./gradlew assembleDebug
```

The debug APK is written to `android/app/build/outputs/apk/debug/`.

## Deployment

- Firestore rules: `pnpm deploy:rules`
- Web: `pnpm deploy:web` (Cloudflare Pages project `note-it`)

## Current milestone

Milestone 1: foundation, authentication, schema, and security rules.

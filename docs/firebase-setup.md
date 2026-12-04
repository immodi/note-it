# Firebase and deployment setup

Project: `noteit-immodi-1ce55`
Firestore location: `eur3`

## Authentication

Firebase Authentication is configured:

- Email/password is enabled.
- Google is enabled.
- Authorized domains include `localhost`, the Firebase auth domains, and
  `note-it.pages.dev`.
- The Android Google web client ID is set in
  `android/app/src/main/java/com/immodi/noteit/auth/GoogleSignIn.kt`.

## API key restrictions

- The browser key is restricted to the Firebase auth domains, `note-it.pages.dev`,
  and local Vite origins.
- The Android key is restricted to `com.immodi.noteit` with the release and
  debug SHA-1 fingerprints.

If a new domain or signing key is added, update the corresponding key
restriction in Google Cloud → APIs & Services → Credentials.

## Already configured

- Firestore database in `eur3`.
- Web app: `1:795269764522:web:2445a3bc0ddf4dcfb407d3`.
- Android app: `1:795269764522:android:5401318e51fdb27db407d3`.
- Firestore rules deployed.
- Android SHA-1 and SHA-256 fingerprints for the release and debug keystores.
- Cloudflare Pages project `note-it`.

## Local emulators

```bash
pnpm emulators
```

Ports:

- Auth: `9099`
- Firestore: `8088`
- Emulator UI: `4000`

The web client uses the emulators when `VITE_USE_EMULATORS=1`.

## Release keystore

The generated keystore is outside the repository:

- `~/.config/noteit/release.jks`
- `~/.config/noteit/keystore.properties`

The same values are stored as GitHub Actions secrets:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`

Back up both files. Without the keystore, future releases cannot update an
installed APK.

## Releasing

Milestone releases are tag-driven:

```bash
git tag v0.1.0
git push origin v0.1.0
```

The `Android release` workflow builds a signed APK and attaches it to a GitHub
release. It does not run on every commit.

## Headless Android emulator

The build image does not include the emulator. A derived image adds it once and
Docker caches the layers afterwards.

```bash
./scripts/android-emulator.sh image   # one-time; ~1.2 GiB download
./scripts/android-emulator.sh start
./scripts/android-emulator.sh install
./scripts/android-emulator.sh test
./scripts/android-emulator.sh screenshot
./scripts/android-emulator.sh stop
```

- Derived image: `noteit-android-emulator:35`
- AVD state: Docker volume `noteit-avd`
- Gradle cache: `~/.cache/noteit/gradle`
- Host debug keystore: `~/.android/debug.keystore` (stable signature, registered
  SHA-1)
- Debug builds use `BuildConfig.EMULATOR_HOST`.
  - Android emulator: `10.0.2.2` (the default)
  - Physical device: build with `-PemulatorHost=127.0.0.1` and run:

  ```bash
  adb reverse tcp:9099 tcp:9099
  adb reverse tcp:8088 tcp:8088
  ./gradlew -PemulatorHost=127.0.0.1 assembleDebug
  ```

- JVM unit tests:

  ```bash
  docker exec -w /workspace noteit-emulator \
    /opt/gradle/bin/gradle testDebugUnitTest
  ```

## Web deployment

```bash
pnpm web:build
pnpm deploy:web
```

CI deployment is intentionally manual for now.

# Firebase and deployment setup

Project: `noteit-immodi-1ce55`
Firestore location: `eur3`

## Console steps that still need a human

The Firebase CLI can manage projects, apps, Firestore, rules, and SHA
certificates, but Firebase Authentication must be initialized once from the
console.

1. Open the [Firebase console](https://console.firebase.google.com/project/noteit-immodi-1ce55/authentication).
2. Choose **Get started**.
3. Enable **Email/Password**.
4. Enable **Google**. Accept the default support email and finish the provider
   setup. This also creates the web OAuth client.
5. Open **Authentication → Settings → Authorized domains** and add:
   - `note-it.pages.dev`
   - any custom domain later attached to Cloudflare Pages
6. Copy the **Web client ID** from the Google provider settings (or from Google
   Cloud → APIs & Services → Credentials) into
   `android/app/src/main/java/com/immodi/noteit/auth/GoogleSignIn.kt`
   (`GoogleAuthConfig.WEB_CLIENT_ID`). The web client does not need an explicit
   client ID because it uses the Firebase Google provider popup.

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

## Web deployment

```bash
pnpm web:build
pnpm deploy:web
```

CI deployment will need a Cloudflare API token with Pages edit permission.

# Kestriel

Single-user premium all-in-one media player & downloader for Android.

**Stack**
- Kotlin + Jetpack Compose
- Media3 / ExoPlayer
- Room + DataStore
- WorkManager + foreground service
- AndroidX Security Crypto (AES-GCM vault)
- OkHttp (HTTP download + Cobalt)
- Optional Rust/JNI for vault seal (post-v1)

**Not a PWA.** Native Android application. Web prototype from earlier sandbox is abandoned.

## Build

Local (Android Studio / SDK):

```bash
./gradlew :app:assembleDebug
```

CI: GitHub Actions workflow `.github/workflows/build-apk.yml` produces debug APK artifacts.

Release signing: add keystore secrets, then `assembleRelease` + tag `v1.0.0`.

## Spec

Full product requirements: [docs/SPEC.md](docs/SPEC.md)

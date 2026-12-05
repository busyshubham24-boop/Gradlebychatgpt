# Gradlebychatgpt

A minimal native Android starter app built with Java and the Android Gradle Plugin.

## Build and verify APKs

Every push to `main` starts the GitHub Actions workflow in `.github/workflows/android-build.yml`.

The workflow runs three independent clean builds on fresh GitHub-hosted runners. Each pass:
- Installs JDK 17, Android SDK platform 36, and Build Tools 36.0.0.
- Uses Gradle 9.6.0 with Android Gradle Plugin 9.5.3.
- Runs the debug APK build, the unit-test task, and Android lint.
- Validates the manifest, APK ZIP structure, package ID, and APK signature.
- Uploads a separate `app-debug-apk-pass-N` artifact.

You can also start it manually from the repository's **Actions** tab using **Android Build Verification**.

## Local build

Requirements: JDK 17, Android SDK platform 36, Build Tools 36.0.0, and Gradle 9.6.0.

```bash
gradle --no-daemon :app:assembleDebug
```

The generated debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

# Gradlebychatgpt

A minimal native Android starter app built with Java and Gradle.

## Build an APK

Every push to `main` starts the GitHub Actions workflow in `.github/workflows/android-build.yml`.

You can also start it manually from the repository's **Actions** tab using **Android debug APK**.

When the workflow succeeds, open its run and download the **app-debug-apk** artifact. The APK is at `app/build/outputs/apk/debug/app-debug.apk`.

## Local build

Requirements: JDK 17, Android SDK (platform 35), and Gradle 8.9.

```bash
gradle :app:assembleDebug
```

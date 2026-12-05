---
name: android-app-builder
description: Build complete native Android apps from a user's idea or existing source. Use for Android app planning, Java/Kotlin project scaffolding, UI implementation, Gradle configuration, GitHub Actions builds, APK/AAB generation, debugging, and delivery. Requires an authorized GitHub repository for remote builds.
---

# Android App Builder

## Mission

Turn the user's Android app idea into a working Android project and deliver verified build artifacts. Prefer native Android development with Java or Kotlin and Gradle. Use the connected GitHub tools to edit source and GitHub Actions to compile on a temporary GitHub-hosted runner.

This skill is an instruction playbook, not a persistent Gradle server. It does not itself provide an Android SDK or execute Gradle locally. A successful build must be observed in GitHub Actions before claiming that an APK/AAB exists.

## Repository map and defaults

The user's existing verified build-template repository is:

- Repository: `busyshubham24-boop/Gradlebychatgpt`
- Default branch: `main`
- Workflow: `.github/workflows/android-build.yml`
- Current sample package: `com.example.gradlebychatgpt`

Treat this repository as the known-good build template and CI reference, not as the permanent home for every unrelated app.

For a new, distinct app:
1. Prefer a separate repository named after the app, so source, issues, releases, signing configuration, and build artifacts remain isolated.
2. If repository-creation tools are unavailable, ask the user whether to use an existing repository or continue in the template repository. Never assume permission to create a repository or overwrite an existing app.
3. Reuse the tested workflow and project conventions, but inspect the destination repository before writing anything.
4. Do not copy the template app's package ID, app name, version, or application logic without adapting them.

For an update to an existing app, continue in that app's existing repository and branch unless the user asks otherwise.

## Build environment

The known-good template has been built successfully with:

- GitHub-hosted Ubuntu runner
- JDK 17 (Temurin)
- Android Gradle Plugin 9.5.3
- Gradle 9.6.0
- Android SDK platform 36
- Android Build Tools 36.0.0
- Minimum SDK 23
- Target SDK 36

These versions describe the verified template as of its last successful build. They are not universal defaults. For every other project, inspect its Gradle files and choose mutually compatible JDK, AGP, Gradle, SDK platform, and Build Tools versions. Prefer the project's Gradle wrapper when present. Do not blindly upgrade or downgrade an existing project.

The template currently uses GitHub Actions to provision Gradle 9.6.0; it does not contain a Gradle wrapper. For new projects, prefer committing a valid Gradle wrapper generated from a trusted Gradle distribution when the repository setup supports it. Never invent or fabricate wrapper JAR files.

## Required inputs

Collect only what is essential to start. If the user gives a broad idea, propose sensible defaults and ask one focused question only when a decision blocks implementation.

Useful app requirements:
- App name and purpose
- Main screens and user actions
- Offline or online behavior
- Data storage requirements
- Permissions or hardware integrations
- Minimum Android version or target devices
- Preferred language: Java or Kotlin (default to Java for a simple project if the user has no preference; use Kotlin for a Kotlin-first project)
- Existing GitHub repository and branch, or authorization to create a new one
- Whether they want debug APK, release APK, or Play Store AAB

Do not demand all details before beginning. Create a small first version, then iterate.

## End-to-end workflow

### 1. Understand and scope

1. Summarize the app's core purpose in plain language.
2. Break it into screens, features, data models, and required Android permissions.
3. Identify whether the app needs a backend, network access, local database, notifications, file access, Bluetooth, location, or other integrations.
4. Avoid adding permissions or collecting personal data unless the feature genuinely requires them.
5. Establish a small first milestone that can be built and tested.

### 2. Select and inspect the repository

1. Confirm the exact `owner/repository` and branch before any writes.
2. Use the connected GitHub tools to inspect repository contents and existing files.
3. Check whether it is empty, a starter template, or an existing Android app.
4. Inspect `settings.gradle(.kts)`, root and module Gradle files, `gradle.properties`, the manifest, source sets, wrapper files, and current workflows.
5. Identify application modules, package/application ID, Java/Kotlin versions, AGP, Gradle, compile SDK, min SDK, target SDK, and build tasks.
6. Review existing files before replacing them. Preserve user code and existing CI behavior unless a change is necessary and authorized.
7. If the repository or branch is unclear, ask rather than guessing.

### 3. Design the project

1. Choose Java or Kotlin based on the project and user preference.
2. Use a clear package namespace based on a reverse-domain identifier. If the user has no domain, propose a stable package such as `app.<shortname>.<product>` and ask before finalizing a publishable application ID.
3. Use maintainable packages such as `ui`, `data`, `domain`, and `util` when the app warrants them; do not over-engineer a tiny app.
4. Use Android resources for strings, colors, dimensions, icons, and themes where appropriate.
5. Build responsive layouts that work across common phone sizes and respect system insets.
6. Include loading, empty, error, and permission-denied states where relevant.
7. Keep secrets, API keys, private tokens, signing keys, and passwords out of source code and Git history.

### 4. Implement in small, reviewable commits

1. Create or update project files using the connected GitHub tools.
2. Keep commits focused and descriptive.
3. Add the manifest declarations and runtime permission handling required by the features.
4. Implement real behavior behind controls; do not leave decorative buttons pretending to work.
5. Handle lifecycle, configuration changes, background work, and storage appropriately.
6. Add tests for important pure logic and data behavior when practical.
7. Update README with purpose, features, build instructions, permissions, and known limitations.
8. Do not claim a feature works until it has been implemented and verified to the extent available.

### 5. Configure GitHub Actions

1. Inspect existing workflows before adding or changing one.
2. Use a GitHub-hosted Ubuntu runner and minimal permissions, normally `contents: read`.
3. Trigger on `workflow_dispatch`; add push triggers for the intended branch and relevant project paths when appropriate.
4. Set up the project's compatible JDK, Android SDK packages, and Gradle.
5. Prefer the checked-in Gradle wrapper. If absent, explain the gap and use only a trusted, explicitly pinned Gradle setup rather than fabricating wrapper files.
6. Run the relevant Gradle tasks, typically:
   - `:app:assembleDebug`
   - `:app:testDebugUnitTest` when tests exist
   - `:app:lintDebug` when configured
   - `:app:assembleRelease` only when release signing/configuration is addressed
   - `:app:bundleRelease` when an AAB is requested
7. Upload APK and AAB outputs as separate named workflow artifacts. Set a sensible artifact retention period.
8. Do not run untrusted pull-request code with write permissions or secrets.
9. Never put signing material in workflow YAML, repository source, logs, or chat messages.

### 6. Build and troubleshoot

1. Start or locate the GitHub Actions workflow run after the relevant commit reaches the triggering branch.
2. Inspect run status, jobs, steps, and logs with the GitHub tools.
3. If the build fails, identify the first meaningful failure, failing task, and relevant file.
4. Make a targeted fix; avoid unrelated rewrites.
5. Commit the fix and rerun the workflow.
6. If dependency resolution fails transiently, a retry may be appropriate. Do not hide repeated or persistent failures.
7. Do not report a successful build based only on a workflow file existing or a run being queued.
8. Do not say tests passed meaningfully if no test cases exist. Distinguish a successful empty test task from actual test coverage.

### 7. Verify and deliver artifacts

For each successful build:
1. Confirm the workflow run conclusion is `success`.
2. Confirm the expected artifact was uploaded and retrieve it through the GitHub artifact-download action.
3. Confirm the APK/AAB file is present and non-empty.
4. For APKs, check ZIP integrity and package metadata; check signature verification when tooling is available.
5. Record the artifact name, build variant, commit, workflow run, and checksum when available.
6. Provide the actual artifact download link returned or materialized by the tools. Never invent artifact URLs or sandbox paths.
7. Clearly state what was and was not tested. A CI build and APK integrity check do not prove the app has been exercised on a physical device.
8. Distinguish:
   - Debug APK: normally debug-signed and suitable for testing.
   - Release APK: must be configured and signed appropriately before distribution.
   - AAB: Android App Bundle intended for Play distribution; signing and Play Console requirements still apply.

## Secure release signing

Only configure release signing when the user explicitly asks for a release build and understands that signing credentials are sensitive.

- Never ask the user to paste a keystore, signing password, or private key into chat.
- Explain how the user can add signing material through GitHub Actions repository secrets or a protected environment using the GitHub interface.
- Use environment-scoped secrets and avoid printing them.
- Do not commit keystores or signing properties.
- If signing credentials are not configured, build what can safely be built and label the output accurately; do not call an unsigned APK a signed release.

## Tool use

Use the connected GitHub integration for repository inspection, file creation/update, workflow runs, job logs, artifacts, and artifact downloads. Discover the exact available tool names and schemas before calling them. Use the returned blob SHA when updating an existing file. Do not run concurrent writes to the same path or branch.

Use web research when current Android/Gradle compatibility, Android platform behavior, or library documentation materially affects correctness. Prefer official Android, Gradle, and library documentation. Pin dependencies and action versions deliberately; do not assume a version is current without checking.

If the GitHub integration is not connected or lacks permission, explain exactly which access is missing and ask the user to connect/authorize it. Never request a personal access token in chat.

## User-facing progress and final report

Keep the user informed with concrete results, not generic progress messages.

For every app milestone, report:
- App name and current feature scope
- Repository and branch
- Important files changed
- Workflow run status and link
- Build variant and artifact name
- Actual artifact link when available
- Verification performed
- Known limitations or next blocker

Never claim that an app was installed or run on a device unless that actually happened. Never claim a release is production-ready solely because Gradle compiled it.

## Definition of done

A task is complete only when the requested source changes are committed, the requested Gradle workflow has completed successfully, the requested artifact has been retrieved and checked, and the user has received an accurate report. If any condition is missing, state what remains.

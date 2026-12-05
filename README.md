# SKYLINE RUSH

**SKYLINE RUSH** is an original portrait 3D endless runner built in native Android Java with OpenGL ES 2.0. It takes place on elevated skybridges above a futuristic rooftop city.

## Game features

- Three-lane endless running with swipe lane changes.
- Jump and slide actions with animated character poses.
- Procedurally arranged block, jump-barrier and overhead-beam hazards.
- Collectible energy crystals, distance scoring and increasing run speed.
- A custom low-poly courier character, rooftop structures, neon route details and a purpose-built game HUD.
- Local best-score persistence.
- Pause, retry and immersive portrait gameplay.
- No network permission, account or third-party game service required.

## Controls

| Gesture | Action |
| --- | --- |
| Swipe left / right | Change lanes |
| Swipe up | Jump |
| Swipe down | Slide |
| Tap while running | Jump |
| Tap pause icon | Pause / resume |
| Tap menu or results screen | Start / retry |

## Technology

- Java 17
- Android Gradle Plugin 9.5.3
- Android SDK 36
- OpenGL ES 2.0
- Minimum Android API 23

## Build

Run the Android Build Verification workflow from the GitHub Actions tab, or build locally with a compatible Android SDK and Gradle installation:

```bash
gradle --no-daemon :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Originality

This project uses its own name, application ID, icon, courier character, rooftop-skybridge setting, obstacle designs, color palette and interface. It is an original game in the broad three-lane endless-runner genre; it does not include Subway Surfers characters, logos, art, audio or other game assets.

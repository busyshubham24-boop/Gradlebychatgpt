# SKYLINE RUSH

An original portrait 3D endless runner. Its gameplay prototype is being upgraded with a Filament + glTF asset pipeline for high-detail cartoon Tripo assets.

## Current features
- Three-lane running with swipe lane changes, jump and slide controls.
- Procedural rooftop course, hazards, energy pickups and increasing speed.
- Local best-score persistence, pause/retry and portrait HUD.
- Filament GLB preview screen reachable from the title menu.
- Tripo asset-generation workflow for a streetwear parkour runner and environment.
- No Tripo API key is stored in the app or repository.

## Filament and Tripo pipeline

The Android app includes matching Google Filament runtime modules (`filament-android`, `gltfio-android`, and `filament-utils-android`) and a GLB preview screen. Filament's glTF loader supports binary glTF assets and skeletal animation.

The Tripo workflow is `.github/workflows/tripo-assets.yml`. It is manual because generation can consume Tripo account credits.

### Configure Tripo
1. Create a Tripo API key in the Tripo developer console.
2. In GitHub repository Settings → Secrets and variables → Actions → New repository secret, create `TRIPO_API_KEY`.
3. Paste the key into GitHub's secret field. Never commit it or paste it into chat.
4. Open Actions → Tripo 3D asset build → Run workflow.
5. The workflow generates runner and environment GLB files, builds a debug APK and uploads the APK plus raw model files as artifacts.

The workflow uses Tripo's asynchronous task API and downloads generated model URLs immediately because they expire quickly. The character step also requests humanoid rigging and walk/run/idle animation retargeting.

### Expected asset layout

    app/src/main/assets/models/runner.glb
    app/src/main/assets/models/rooftop_environment.glb
    app/src/main/assets/models/tripo_manifest.json

The in-app Preview 3D Character action opens the Filament-powered GLB viewer. Once the Tripo workflow has generated the models and the assets are included in a build, the preview loads `runner.glb`.

## Build

    gradle --no-daemon :app:assembleDebug

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Current migration boundary

The Filament dependency, GLB loading/preview integration and Tripo generation pipeline are implemented. The existing endless-runner gameplay world and collision simulation still use the original renderer. Replacing all gameplay geometry and wiring the rigged character's animation states into lane/jump/slide gameplay is the next integration milestone after real Tripo assets are generated and reviewed.

## Originality

SKYLINE RUSH uses its own name, package ID, character brief, setting, art direction and UI. It does not bundle Subway Surfers characters, logos, audio or game assets.
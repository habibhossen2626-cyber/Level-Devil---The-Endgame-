# TrapCraft Technical Documentation

## 1. Architecture Overview
TrapCraft is a native Android 2D minimalist trap platformer built with **Kotlin**, **Jetpack Compose**, and a **custom deterministic 60Hz fixed-timestep game engine** (`GameSimulation` + `GameWorldCanvas`) designed for zero-overhead 60 FPS performance on low-end and modern Android devices.

### Why Native Kotlin + Compose Canvas?
- **Instant Live Hot-Reloading**: Edits made in the 12 in-game Developer Mode editors (levels, traps, physics, assets, UI, controls, shop) apply immediately to live state and persist as structured JSON without rebuilding or restarting the app.
- **Native Android Integration**: Direct access to Android Photo Picker (`PickVisualMedia`), Storage Access Framework (`CreateDocument` / `OpenDocument`), Google Play Billing Library `9.1.0`, `AudioTrack` PCM synthesis, and hardware haptics.

### Package Structure
- `com.example.model.GameConfigModels`: `@Serializable` data-driven schemas for `DeveloperConfig` and `PlayerSaveData`.
- `com.example.data.DefaultLevels`: 20 hand-crafted levels across 5 difficulty tiers (`Beginner`, `Easy/Medium`, `Medium`, `Hard`, `Expert`).
- `com.example.data.ConfigAndSaveRepository`: Strictly separated JSON persistence (`developer_config.json`, `player_save.json`, `config_backups.json`), custom asset file storage (`filesDir/custom_assets/`), salted SHA-256 owner PIN hashing, and import/export helpers.
- `com.example.engine.GameSimulation`: Deterministic 60Hz physics loop with sub-stepped AABB collision, coyote time, jump buffer, reversible gravity zones, moving platforms, falling floors, dashed disappearing ledges, sudden closing walls, fake safe paths, hidden proximity spikes, moving concentric saws, crushers, cannons, checkpoints, and particle bursts.
- `com.example.billing.PlayBillingManager`: Google Play Billing `9.1.0` client supporting one-time consumables, non-consumables, pending purchases, restore purchases, purchase history, and optional HTTPS server-side receipt verification.
- `com.example.audio.SoundEngine`: Procedural 8-bit PCM sound synthesizer + custom user-uploaded audio playback + vibration.
- `com.example.ui.dev.*`: Protected Developer Studio with 12 functional editors.

## 2. Build & Export Instructions (APK & AAB)
Because this project uses standard Android Gradle Kotlin DSL:
1. **Debug APK**:
   ```bash
   gradle :app:assembleDebug
   ```
   Output: `app/build/outputs/apk/debug/app-debug.apk`
2. **Release Android App Bundle (AAB) for Google Play**:
   Set `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` environment variables, then run:
   ```bash
   gradle :app:bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`

## 3. Server-Side Google Play Purchase Verification
See `backend/verify-purchase.js` for a ready-to-deploy Node.js verification endpoint using the Google Play Developer API (`androidpublisher.purchases.products.get`). Once deployed to HTTPS, enter its URL inside **Developer Mode -> 8. Game Settings -> Google Play Server Verification URL**.

# Security Summary

TrapCraft was audited and hardened for owner access control, persistent state integrity, and in-app billing verification prior to release:

1. **Build-Time Owner Provisioning & Removal of First-Time Setup Bypass**:
   - Normal players can no longer claim Developer Mode ownership by tapping the logo 7 times on a fresh install. When `TRAPCRAFT_OWNER_PIN` (or precomputed `TRAPCRAFT_OWNER_PIN_HASH` and `TRAPCRAFT_OWNER_PIN_SALT`) is absent at build time, `BuildConfig.PROVISIONED_OWNER_PIN_HASH` is empty, `authenticateAdminPin()` returns `AuthResult.NotProvisioned`, and the hidden dialog informs the user that Developer Mode is disabled in this release.
   - When configured via build secrets, `app/build.gradle.kts` hashes the owner PIN at build time using a 16-byte random salt and 4,096 rounds of SHA-256 and excludes raw PIN/hash secrets from the Secrets Gradle plugin's generated fields.

2. **Reinstall & Clear-Data Resistance**:
   - Owner authorization is anchored in the signed APK's `BuildConfig` rather than mutable local JSON files.
   - `ConfigAndSaveRepository.enforceOwnerSecurity()` ignores or strips any forged `adminSecurity` hash written to `developer_config.json` on unprovisioned builds and restores the provisioned hash/salt on provisioned builds even if app files are cleared.
   - `AndroidManifest.xml` disables `android:allowBackup` so saved developer configuration files cannot be extracted or injected via ADB/cloud backup.
   - Rotating the owner PIN in-app requires an active authenticated owner session (`hasAuthorizedDeveloperSession()`) and an in-memory session secret (`adminSessionSecret`), and applies 5-attempt exponential lockout on failed PIN entries.

3. **Logic-Layer Authorization & Navigation Enforcement**:
   - Every administrative mutation in `TrapCraftViewModel` (level editing/duplication/reset, physics, character, asset imports/resets, UI page/control overrides, shop/billing configuration, save/backup/restore/import/export, and PIN rotation) checks `hasAuthorizedDeveloperSession()` before mutating state.
   - `RouteDeveloperHub` verifies `isDevUnlocked && viewModel.hasAuthorizedDeveloperSession()` and pops back to `RouteMainMenu` if accessed without a valid owner session.
   - `exportConfigJson()` redacts `adminSecurity` hashes, salts, and session tokens, and caps imported JSON payloads (`max 2 MB`).

4. **Google Play Billing Security**:
   - `PlayBillingManager` blocks purchase launches unless `billingVerificationEndpoint` passes `isValidVerificationUrl` (HTTPS only; rejects `localhost`, loopback, private/link-local IPv4 ranges, and embedded userinfo), disables HTTP redirects on verification POSTs, and requires a `{"valid": true}` backend response before acknowledging/consuming purchases.
   - `TrapCraftViewModel.grantRealMoneyPurchase()` independently enforces `record.verifiedServerSide == true`, `PurchaseStatus.PURCHASED`, a recognized SKU in `shop.realMoneyProducts`, and rejects duplicate `purchaseToken` or `orderId` replays.

## PoC Verification

All checks were verified via local JVM and Robolectric Compose UI test suites (`gradle :app:testDebugUnitTest --console=plain`):

- **Security & Admin Guard Tests (`TrapCraftSecurityAndAdminGuardTest`)**:
  - Confirmed unprovisioned builds reject `authenticateAdminPin`, reject forged `developer_config.json` `adminSecurity` credentials, block all 13 administrative methods, and keep `isDevUnlocked == false`.
  - Confirmed provisioned builds resist `clearAppFiles` tampering, enforce 5-attempt lockout, redact secrets on JSON export, reject insecure/loopback/private-IP billing endpoints, and reject unverified, pending, unknown-SKU, or replayed `PurchaseRecord` entitlements.
- **Owner Auth & Navigation UI Tests (`TrapCraftNavigationAndOwnerUiTest` & `TrapCraftCujAndUiTest`)**:
  - Verified normal menus omit Developer Mode controls, locked levels (e.g., Level 2 and Level 15) cannot be opened without progression, 7-tap on an unprovisioned build shows `dev_unprovisioned_notice` without any PIN-creation dialog, and provisioned 7-tap authentication enforces PIN validation and revokes session state cleanly on lock.
- **Full 20-Level Gameplay & Trap Physics Tests (`TrapCraftEngineAndLevelsTest`, `TrapCraftLevelPlaythroughTest`, `TrapCraftAll20LevelsTest`)**:
  - Verified scripted deterministic playthroughs to `SimulationOutcome.COMPLETED` across all 20 default levels (Levels 1–20), plus dedicated verification of `FALLING_CRUSHER`, `LASER_BARRIER`, `DISAPPEARING_DASHED`, `CHECKPOINT`, and checkpoint-preserving vs. full respawn resets.
- **Multi-Screen Touch Control UI Tests (`TouchControlsUiTest`)**:
  - Verified all three touch control schemes (`BUTTONS`, `LEFT_HANDED`, `JOYSTICK`) across four landscape configurations (`w568dp-h320dp`, `w800dp-h400dp`, `w960dp-h440dp`, `w1280dp-h800dp`) for bounds, `>= 48dp` hit targets, non-overlapping buttons, and multi-touch input handling.

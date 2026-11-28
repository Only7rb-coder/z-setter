# Z Setter 1.0.0 audit and delivery report

## Scope

This report covers the transformation of `jqssun/android-gps-setter` at upstream commit `0577d8e` into Z Setter 1.0.0 (version code 7), credited to MARO_ROOT. The upstream application ID `io.github.jqssun.gpssetter` is retained for package/signature compatibility; user-facing branding is Z Setter.

The audit covered Gradle and wrapper configuration, dependencies, manifests, Xposed entry points and hooks, activities and view models, favorites/Room persistence, preferences, update download/install flow, notifications, joystick service, utility extensions, layouts, themes, icons, store metadata, and CI publication configuration. The ZRoot Control Center's delivered web source was inspected before choosing an integration route.

## Original findings and implemented fixes

### Location and map behavior

- Corrected inverted favorite-selection behavior and removed unsafe map-state assertions.
- Preserved coordinates as `Double` end to end instead of truncating them through `Float`.
- Added finite/world-bounds validation and a tested coordinate parser/formatter.
- Coordinate-pair search now works offline; only place-name geocoding requires network access.
- Added current-location permission and provider-enabled checks, modern fused-location requests, failure callbacks, and lifecycle cleanup.
- FOSS uses MapLibre demo tiles without an embedded token and exposes only its supported Standard map type. Full builds use Google Maps and require the builder's own `MAPS_API_KEY`.

### Favorites, lifecycle, and resource handling

- Moved Room writes off the main thread and exposed favorites through lifecycle-aware Flow collection.
- Removed repeated favorite observers and corrected empty-list and deletion behavior.
- Enabled Room schema export at `app/schemas` for reviewable database evolution.
- Closed DownloadManager cursors with `use`, unregistered receivers/observers, and cancelled collectors with dialog lifecycle.

### Update security and reliability

- Replaced broken/inverted update comparisons with a tested semantic version comparator.
- Constrained update assets to the configured Z Setter repository, installed flavor, supported ABI or universal APK, HTTPS URLs, safe APK filenames, and names not containing `unsigned`.
- Removed unsafe asset `!!` assertions.
- Validated the canonical download destination to prevent path traversal through an asset name.
- Used the appropriate exported runtime receiver for DownloadManager's system completion broadcast; completion still verifies the actual download ID and status.
- Restricted FileProvider paths to the update cache directory.
- Fixed cancel-button dismissal and a race that could delete an APK immediately after handing it to Android's package installer. The installer performs the final APK signature verification.

### Joystick, notifications, and permissions

- Replaced joystick crash stubs with bounded coordinate movement and safe overlay creation/removal.
- Added overlay and active-location prerequisites, service cleanup, and user-visible failure handling.
- Added Android 13+ notification-permission handling and avoided notification calls when notifications are disabled.
- Removed broad/obsolete external-storage and invalid overlay declarations. No root shell execution was added.
- Disabled Android cloud backup for the app's location preferences to reduce coordinate/settings leakage.

### Xposed and logging

- Preserved the Xposed entry point and location-hook functionality while removing precise-coordinate logging.
- Kept the module activation bridge and required R8 keep rules.
- Z Setter reports inactive module status honestly; map/favorites remain usable without claiming that an override is active.

### Build, dependencies, and publication safety

- Updated to compile/target SDK 35, minimum SDK 27, JDK 17, stable AndroidX dependencies, and explicit Build Tools 35.0.0.
- Corrected the nonexistent splash-screen dependency during the first real build.
- Added optional environment-based release signing. No keystore, password, or token is embedded.
- Added universal-only development builds (`Z_SETTER_UNIVERSAL_APK=true`) while retaining ABI split plus universal release APK support.
- Replaced the old CI workflow, which could publish to `Xposed-Modules-Repo/io.github.jqssun.gpssetter`, with read-only CI that tests and builds only this repository.
- Removed obsolete upstream screenshots/video metadata and updated F-Droid/Fastlane branding.
- Added `.gitattributes`, expanded generated-file/secret ignores, and retained Gradle wrapper distribution checksum verification.

## Rebranding and UX

- App name, splash, about/developer credit, notification text, drawer, settings, store descriptions, and Xposed description now use Z Setter/MARO_ROOT.
- Added an original vector Z/location-pin launcher identity, adaptive and monochrome icons, notification/panel icons, and a ZRoot-themed palette.
- Added Material light/dark resources, edge-to-edge dashboard layouts, status text, coordinate readout, improved errors, favorites empty state, and native control-panel explanation screen.
- Upstream attribution and GPL-3.0 license are preserved.

## Control-panel integration evidence

The inspected panel stores public Supabase configuration in `zroot.cloud.public-config` and calls `POST {supabaseUrl}/functions/v1/admin-api` with an `apikey`, administrator bearer token, and actions including `overview`, `list-licenses`, `list-devices`, `list-users`, `list-audit`, `list-releases`, and `publish-release`.

That is an administrator workflow, not a public Android integration API. No anonymous update API, Android license endpoint, SDK, or app deep-link contract was found. Z Setter therefore opens `https://only7rb-coder.github.io/zroot-control-center/` in the external browser and clearly states its limitations. It does not collect the panel's administrator credentials or claim cloud sync, authentication, licensing, or remote control.

A direct integration requires a documented, authenticated, least-privilege Android API or versioned deep-link contract on the panel side.

## Build and test evidence

Environment checks passed with portable JDK 17, Android SDK Platform 35, Build Tools 35.0.0, and platform tools inside the task workspace.

Actual commands completed successfully:

```bash
./gradlew.bat assembleFossDebug
./gradlew.bat assembleFullDebug
./gradlew.bat testFossDebugUnitTest testFullDebugUnitTest --no-daemon --stacktrace
./gradlew.bat assembleRelease bundleRelease --no-daemon --stacktrace
```

Universal debug packaging used `Z_SETTER_UNIVERSAL_APK=true`. Both final debug builds produced `BUILD_OK` receipts:

- FOSS: `947ce9df8326ead496b7bf734995d2a9d8535a025c8fb6f6f65bbe99bfbc5a8a`
- Full: `5085da46ad2b8428e2d0b509b3f306e246dc03bbe5e497756f7f215e2d6098ec`

Unit-test XML reports show five tests per flavor, ten executions total, with zero failures, errors, or skips. They cover coordinate bounds/parsing and newer/same/older/malformed version comparisons.

Release builds completed R8 minification, resource shrinking, and `lintVitalFossRelease` / `lintVitalFullRelease`. The MapLibre marker APIs remain deprecated but available; this is a compiler warning, not a failed build.

Static artifact inspection confirmed:

- Application label `Z Setter`.
- Package `io.github.jqssun.gpssetter`.
- Version code 7; FOSS version name 1.0.0 and full version name 1.0.0-full.
- Minimum API 27, target/compile API 35.
- Debug APKs verify with APK Signature Scheme v2 and certificate `CN=Android Debug`.
- Release APKs do not pass signature verification, as expected for unsigned artifacts.
- Release AABs contain no JAR signature entries.
- Every delivered APK/AAB passes ZIP integrity checking.

## Untested behavior and limitations

No attached device or existing AVD was available (`adb devices -l` returned no devices; emulator inventory returned no devices or AVDs). Therefore no runtime, rendered-UI, screenshot, instrumentation, physical GPS, notification-permission prompt, overlay, browser handoff, package-installer, root, LSPosed/LSPatch, or Xposed-hook acceptance test was performed. Compilation and static inspection do not establish those behaviors.

Additional limitations:

- FOSS map tiles and place-name search need network access; the MapLibre demo tile service is not a guaranteed production tile SLA.
- The supplied full debug APK was compiled without a Google Maps key. Rebuild with your own `MAPS_API_KEY` for a functional full-flavor map.
- Release outputs are unsigned and are not production releases or installable signed release APKs.
- Debug APKs are development-only and cannot replace an upstream or production installation signed with another key without Android's normal signature-mismatch handling.
- No GitHub production release or production download URL is claimed without the owner's signing key.

## Remaining release steps

Provide an existing authorized keystore through the four `Z_SETTER_*` environment variables documented in README.md, rebuild, verify the signed APKs, perform device/LSPosed acceptance testing, then tag and publish the signed release. Never commit the keystore or passwords.

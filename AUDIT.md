# Z Setter 1.2.0 unified-map addendum

Version **1.2.0 (version code 10)** replaces the separate MapLibre and Google Maps activities with one shared Google Maps activity in the main source set. Both flavor channels use Google Play services maps/location dependencies and expose Standard, Satellite, Terrain, and Hybrid map types. The `foss` name is retained only for APK/update-channel compatibility and no longer denotes a MapLibre/microG implementation.

The reported start-action freeze was addressed by moving the synchronous preference `commit()` to `Dispatchers.IO`, disabling start/stop buttons during the write, and performing UI callbacks afterward on the main lifecycle coroutine. Reverse-geocoding already used `Dispatchers.IO` and was not blocking the main thread in the inspected source.

All 28 unit-test executions passed and both lint variants reported 0 errors after unification. The official Android wrapper returned `BUILD_OK` for both universal debug APKs. These compile-verification builds were deliberately made without a Maps key and are not represented as working-map deliverables. A valid `MAPS_API_KEY`, correct Android package/certificate restrictions, and an on-device test are still required to verify tiles and the freeze fix.

# Z Setter 1.1.1 hotfix audit and delivery report

## Scope and evidence

This report covers **Z Setter 1.1.1 (version code 9)**, package **`com.maroroot.zsetter`**, maintained for **MARO_ROOT**. It follows the 1.1.0 rebrand and investigates two user screenshots showing a blank beige Google Map while the drawer and coordinate/search controls opened normally.

The 1.1.0 source and its actual delivered Full APK were inspected, along with the preference-sharing path and Xposed location hooks. `aapt dump xmltree` confirmed the old Full APK contained `com.google.android.geo.API_KEY` with `android:value=""`. `assets/xposed_init` correctly named `com.maroroot.zsetter.xposed.HookEntry`, so a missing Xposed entry point was not the cause of that map rendering failure.

No Android device was attached during this hotfix. Static inspection and tests establish the defects below, but cannot prove every device/LSPosed combination is fixed.

## Root causes and fixes

### 1. Full map rendered blank without an API key

The Full APK was built with an empty Google Maps key. A blank map with the Google logo is consistent with that confirmed manifest state. Version 1.1.1 exposes `MAPS_API_KEY` through BuildConfig and displays a centered explanation when it is blank. It leaves exact-coordinate use available and no longer implies Google Maps is functional. FOSS remains the recommended ready-to-use variant.

### 2. Preference sharing could fail silently

`PrefManager` caught `SecurityException` from deprecated `MODE_WORLD_READABLE` and silently used `MODE_PRIVATE`. Private app preferences are not thereby made available through the LSPosed `XSharedPreferences` channel. The old `update()` also used asynchronous `apply()` and returned success unconditionally, creating a cross-process visibility race and a false “Location override active” state.

The hotfix records sharing availability, uses synchronous `commit()` and returns its result, rejects override activation when sharing is unavailable, and distinguishes invalid coordinates, unavailable sharing, and storage failures. The main screen has a persistent error line rather than relying only on a toast or dismissible module dialog. The UI does not display active status when sharing is unavailable.

A Robolectric test application deliberately throws `SecurityException` for world-readable preferences. The test verifies that sharing is reported unavailable, the write returns false, and started state is not set.

### 3. `Location.set(Location)` targeted the source instead of the destination

The previous hook replaced `param.args[0]`, which is the source passed to `Location.set()`. Android's setter must update `param.thisObject`, the destination receiving the call. The hotfix introduces `LocationOverrideApplier`, manually copies source metadata without recursively invoking the hooked setter, writes the destination, preserves the source, and skips the original call with `param.result = null`.

Normal copied fake locations use the same applier. Metadata includes provider, timestamps, base accuracy/altitude/speed/bearing fields, available accuracy fields, and extras before override coordinates, altitude, speed, and accuracy are applied. Removal methods introduced in API 33 are guarded for API 27–32 compatibility.

A Robolectric regression verifies that the destination receives the override and the source coordinates and accuracy remain unchanged.

### Diagnostics

`HookEntry` logs one line per loaded package with package name and `preferenceFileReadable=true/false`. It does not log on every 80 ms location update and never logs coordinates. This provides concrete evidence at the app/Xposed settings boundary if device-specific trouble remains.

## Regression process and final checks

The new tests initially failed compilation because `isPreferenceSharingAvailable` and `LocationOverrideApplier` did not exist. After adding the APIs, the preference test reached a runtime failure while `update()` still returned success. The test environment was then corrected to simulate Android's security denial explicitly rather than assuming Robolectric rejects world-readable mode by default.

Final successful command:

```bash
./gradlew.bat lintFossDebug lintFullDebug testFossDebugUnitTest testFullDebugUnitTest --no-daemon
```

- FOSS: 14 tests, 0 failures/errors/skips; lint 0 errors, 20 warnings.
- Full: 14 tests, 0 failures/errors/skips; lint 0 errors, 19 warnings.
- Total: 28 test executions, all passed.
- Warnings are dependency-update notices and existing resource/vector notices. MapLibre marker deprecation compiler warnings remain; the APIs compile and are still available.
- A fresh Android build-environment report had every required check `ready`: JDK 17, SDK Platform 35, Build Tools 35.0.0.

The official Android `native-build.sh` wrapper built universal FOSS and Full debug APKs separately with explicit flavor metadata. Both returned `BUILD_OK`, package `com.maroroot.zsetter`. An initial default-wrapper invocation compiled successfully but could not find unflavored `apk/debug/output-metadata.json`; this was a wrapper metadata-path mismatch, not a source build failure, and was corrected with the documented `--task`/`--metadata` arguments.

`./gradlew.bat assembleRelease bundleRelease --no-daemon` also passed, including R8, resource shrinking, and release lint-vital.

## Artifact verification

All six 1.1.1 artifacts pass ZIP integrity. Every APK contains `assets/xposed_init` with `com.maroroot.zsetter.xposed.HookEntry`. Static APK inspection confirms package `com.maroroot.zsetter`, version code `9`, label `Z Setter`, and version names `1.1.1` / `1.1.1-full`.

- FOSS debug: 51,366,389 bytes; SHA-256 `23cb1cbd541674483775e83c651e8af804e7f819af8dbf03322b15701af776e9`
- Full debug: 8,476,956 bytes; SHA-256 `ed43c808a30b29eb88b6147cdb237a267c71a20048fe7c4fed36f6be71715ce0`
- FOSS unsigned APK: `da5624f58a5e3d05546ef097565786a8590b28410aa13a7cca3aed0daa7df31a`
- Full unsigned APK: `1b49348cd27dcc364639347d487645e88db8b38ae23e62eaf832b367012f1916`
- FOSS unsigned AAB: `b36576b6dd076c7854025e288c28f4ab78acaa092dd4113405f1e1c0167cb562`
- Full unsigned AAB: `479ea732252e692129017f7d8967e1d598872bba3e29243d887d137b9be0fb28`

Both debug APKs verify using APK Signature Scheme v2 with `CN=Android Debug` and the same certificate as 1.1.0. Both release APKs correctly fail signature verification because they are unsigned. Neither AAB contains JAR signature entries. The workspace artifact manifest records exact per-file evidence.

## Remaining limitations and acceptance steps

- No physical device or emulator was available. Runtime UI, map networking, GPS, notification prompts, overlays, root, LSPosed/LSPatch, and actual hooked-app results remain unverified.
- The Full debug APK intentionally remains keyless; it now explains that state. FOSS map tiles and place-name geocoding require network access.
- Debug APKs are development builds. Unsigned release APK/AAB outputs are compile-verification artifacts and must not be distributed as production releases.
- Install the FOSS hotfix, enable its LSPosed scope, force-stop Z Setter and scoped apps, then retry. If it still fails, collect only the bounded `Z Setter:` / `preferenceFileReadable=` LSPosed lines, without coordinates or private app data.
- Production release still requires an authorized signing key, signed-artifact verification, on-device acceptance, and only then a tagged production release.

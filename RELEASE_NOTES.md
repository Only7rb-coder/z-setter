# Z Setter 1.2.0 unified Google Maps development notes

- Version: **1.2.0**, version code **10**
- Package: **`com.maroroot.zsetter`**
- Maintainer credit: **MARO_ROOT**

Both retained APK channels now compile the same Google Maps `MapActivity`, Google Play services location APIs, and all four Google map types. The previous MapLibre/microG FOSS implementation has been removed, so the historical `foss` channel name no longer means a FOSS-only map stack.

The start/stop preference commit now runs on `Dispatchers.IO`; buttons are disabled during the write and UI callbacks return to the main thread. This targets the reported interface freeze by removing main-thread preference I/O without reverting the synchronous cross-process write; on-device confirmation is still required.

**A valid Google Maps SDK for Android key is still required in both APKs.** The compile-verification builds produced without `MAPS_API_KEY` are not claimed to render Google Maps. Add the key through untracked `local.properties` or the build environment, register package `com.maroroot.zsetter` and the correct signing-certificate SHA-1 in Google Cloud, then rebuild.

Validation for the unified source: 28 unit-test executions passed, both lint variants reported 0 errors, and both universal debug APK builds returned `BUILD_OK`. No attached device or valid Maps key was available, so tile rendering and the on-device freeze fix remain unverified.

## Z Setter 1.1.1 hotfix release notes

- Version: **1.1.1**
- Version code: **9**
- Package: **`com.maroroot.zsetter`**
- Maintainer credit: **MARO_ROOT**

## Fixed failures

1. **Blank Full-variant map:** inspection of the previously delivered 1.1.0 Full APK confirmed `com.google.android.geo.API_KEY` had an empty value. The 1.1.1 Full build now displays a clear missing-key message instead of a blank map. Use the FOSS APK for the ready-to-use map, or rebuild Full with `MAPS_API_KEY`. Exact-coordinate entry remains available without a Google Maps key.
2. **Settings not shared with hooked apps:** `MODE_WORLD_READABLE` can be denied, and the former silent private-preferences fallback could still report success. Z Setter now detects that state, refuses false activation, saves with synchronous `commit()`, and shows a persistent LSPosed/settings-sharing error.
3. **`Location.set(Location)` changed the wrong object:** the hook replaced the source argument rather than updating the destination on which `set()` was called. It now copies metadata into the destination and applies the override without mutating the source or recursively calling the hooked method.

The hook also emits one bounded LSPosed diagnostic per package containing `preferenceFileReadable=true/false`. It does not log coordinates.

## Install and verify

Use **`Z-Setter-1.1.1-foss-debug.apk`** for the recommended development hotfix. This is signed with the local Android debug certificate and can upgrade the earlier debug build with the same certificate. It is not a production-signed release.

1. Install the FOSS hotfix and keep package `com.maroroot.zsetter` enabled in LSPosed.
2. Configure only the intended application scope, then force-stop Z Setter and the scoped apps.
3. Reopen Z Setter. If a sharing/setup error remains visible, follow it instead of assuming the override is active.
4. Enter exact coordinates or select a map point, tap **Set location**, then force-stop and reopen the scoped test app.
5. If it still fails, provide the LSPosed lines containing `Z Setter:` and `preferenceFileReadable=` from both Z Setter and the scoped app. Do not include location coordinates or private app data.

## Validation

- Unit tests: **14 per flavor, 28 executions total; 0 failures, 0 errors, 0 skips**. New Robolectric regressions cover denied preference sharing and destination/source location behavior.
- Lint: **0 errors**; 20 warnings in FOSS and 19 in Full, consisting of dependency-update notices and existing resource/vector notices.
- Official Android build wrapper: FOSS and Full universal debug APKs returned `BUILD_OK` and package `com.maroroot.zsetter`.
- Release APK/AAB builds, R8, resource shrinking, and lint-vital: passed.
- APK identity: version code 9; version names `1.1.1` and `1.1.1-full`; label `Z Setter`.
- Both debug APKs verify with APK Signature Scheme v2 and certificate `CN=Android Debug`.
- All six artifacts pass ZIP integrity; every APK contains `assets/xposed_init` naming `com.maroroot.zsetter.xposed.HookEntry`.
- No device was attached. Actual LSPosed behavior, GPS effects, UI rendering, overlays, and map networking on the user's device remain unverified until installation and acceptance testing.

## Artifact SHA-256

### Debug-signed development APKs

- FOSS: `23cb1cbd541674483775e83c651e8af804e7f819af8dbf03322b15701af776e9`
- Full: `ed43c808a30b29eb88b6147cdb237a267c71a20048fe7c4fed36f6be71715ce0`

### Unsigned compile-verification artifacts — not production downloads

- FOSS APK: `da5624f58a5e3d05546ef097565786a8590b28410aa13a7cca3aed0daa7df31a`
- Full APK: `1b49348cd27dcc364639347d487645e88db8b38ae23e62eaf832b367012f1916`
- FOSS AAB: `b36576b6dd076c7854025e288c28f4ab78acaa092dd4113405f1e1c0167cb562`
- Full AAB: `479ea732252e692129017f7d8967e1d598872bba3e29243d887d137b9be0fb28`

## Package migration and production signing

Version 1.1.x intentionally does not upgrade 1.0.0 package `io.github.jqssun.gpssetter` in place. Enable `com.maroroot.zsetter` separately and recreate its settings and favorites.

No production signing key or signed production release is claimed. Unsigned release outputs exist only to verify release compilation. Before a production release, supply the documented `Z_SETTER_*` signing variables, rebuild and verify the signed artifacts, and perform on-device LSPosed acceptance testing.

## Credits and license

Z Setter is maintained for MARO_ROOT as a fork of jqssun/android-gps-setter and Android1500/GpsSetter. GNU GPL v3 and upstream attribution are preserved.

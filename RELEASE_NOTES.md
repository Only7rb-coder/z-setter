# Z Setter 1.1.0 release notes

- Version: **1.1.0**
- Version code: **8**
- Package: **`com.maroroot.zsetter`**
- Maintainer credit: **MARO_ROOT**

## Highlights

- New MARO_ROOT package identity across the app, Xposed entry points, tests, ProGuard rules, and Room schema.
- Completely redesigned midnight cyan/violet folded-Z launcher, adaptive/monochrome icons, and splash artwork.
- Fixed Android 8.1 hidden-API compatibility and Android 13+ notification dispatch checks.
- Fixed asymmetric/polar random offsets and made settings snapshots consistent per location update.
- Stronger version parsing, backup exclusions, favorite input accessibility, and resource cleanup.
- Expanded tests from 5 to 12 per flavor.

## Important installation change

This release intentionally does **not** upgrade the 1.0.0 package `io.github.jqssun.gpssetter` in place. Uninstall the old app or keep it as a separate installation. Enable `com.maroroot.zsetter` in LSPosed, configure its scope again, and recreate preferences/favorites; app data does not migrate automatically.

Android 8.1 (API 27) or later is required. Location overrides require LSPosed or a compatible Xposed environment and an authorized configured scope.

## Validation

- FOSS/full debug lint: **0 errors** each; 18 warnings each, limited to dependency-update notices and the existing settings-vector path.
- Unit tests: **24 executions** total; **0 failures, 0 errors, 0 skips**.
- FOSS/full debug builds: passed with `BUILD_OK` receipts.
- FOSS/full release APK/AAB, R8, shrinking, and lint-vital: passed.
- APK identity: `com.maroroot.zsetter`, version code 8, label `Z Setter`.
- Debug APK v2 signatures and all ZIP integrity checks: passed.
- Runtime/device/Xposed/UI testing: not performed; no device or emulator was available.
- Release signing: not configured; release outputs are unsigned and are not production releases.

See AUDIT.md for complete evidence and limitations.

## Development APK installation

The debug APKs are development builds. On an authorized test device:

```bash
adb install Z-Setter-1.1.0-foss-debug.apk
```

Or transfer the APK to the phone and open it. The full debug APK was built without `MAPS_API_KEY`; rebuild with your own key for Google Maps. The FOSS flavor needs internet for map tiles and place-name geocoding.

## Artifact SHA-256

### Debug-signed development APKs

- FOSS: `5b361fe08302ce80e5bd7c8dc9eb88b49590d09325d298d629d93937d6f9f192`
- Full: `48dd2c219037057219a54bf28c15c9d6b325833a5fa0d0069faa6924c63c4862`

### Unsigned compile-verification artifacts

- FOSS APK: `795b82dade8d68700bb219c77d19931e611b41642c8daef247eec89c566c7a18`
- Full APK: `024b69b73b1bf6c5498d041c4fd5c8ca770bff5e5ae08a0479f21ee18a7a8e1b`
- FOSS AAB: `803885c3886202bac22e8c93528d757c2d5f0f818b913719cb39147e7fb768a2`
- Full AAB: `52f02ba7767e812e68efd4ae2460f89ff1b6cce1ff98faef1c5556e9d31787e1`

## Production signing

No production release is published without the owner's signing key and runtime acceptance. After supplying the four documented `Z_SETTER_*` variables, run:

```bash
export Z_SETTER_UNIVERSAL_APK=true
./gradlew testFossDebugUnitTest testFullDebugUnitTest
./gradlew assembleRelease bundleRelease
```

Verify signed outputs with `apksigner`, test them on an authorized LSPosed device, then tag `v1.1.0` and publish only the signed production assets. Never attach the unsigned compile-verification artifacts as a production release.

## Credits and license

Z Setter is maintained for MARO_ROOT as a fork of jqssun/android-gps-setter and Android1500/GpsSetter. GNU GPL v3 and upstream attribution are preserved.

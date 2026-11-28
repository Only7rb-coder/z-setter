# Z Setter 1.0.0 release notes

Version: **1.0.0**  
Version code: **7**  
Maintainer credit: **MARO_ROOT**

## Highlights

- Complete Z Setter rebrand with original adaptive/monochrome launcher artwork, splash logo, Material light/dark themes, and MARO_ROOT credit.
- Modern map dashboard, exact-coordinate input, offline coordinate parsing, current-location checks, favorites, random nearby positions, and joystick controls.
- Double-precision favorite storage, lifecycle-aware Room access, safer map state, modern fused-location APIs, and improved permission/error handling.
- Reliable update version comparison with flavor/ABI/HTTPS/filename/path validation and safer download/install lifecycle handling.
- Native ZRoot Control Center information screen and external-browser navigation to the official panel. No unsupported cloud API or credential integration is claimed.
- FOSS MapLibre/microG and full Google Maps/GMS build flavors.
- Optional environment-based release signing; no embedded map token or signing secret.
- CI limited to testing and building this repository; upstream publishing removed.

## Compatibility

Android 8.1 (API 27) or later. Normal location overrides require LSPosed or a compatible Xposed environment and an authorized configured scope. LSPatch compatibility depends on its own tooling and the target app.

## Validation

- FOSS and full debug compilation: passed, with `BUILD_OK` receipts.
- FOSS and full release APK/AAB compilation, R8, resource shrinking, and lint-vital: passed.
- Unit tests: five per flavor, ten executions total; zero failures/errors/skips.
- APK/AAB ZIP integrity: passed.
- Debug APK v2 signatures: passed with Android debug certificate.
- Release signing: not configured; release APK/AAB outputs are unsigned.
- Runtime/device/Xposed/UI testing: not performed because no device or AVD was available.

See AUDIT.md for the complete findings and evidence.

## Development APK installation

The debug APKs are development builds, not production releases. On an authorized test device with ADB enabled:

```bash
adb install -r Z-Setter-1.0.0-foss-debug.apk
```

Or transfer the APK to the phone, open it, and allow installation from that source when Android prompts. The exact prompt varies by device/Android version. A signature mismatch with an upstream or production installation requires the normal uninstall/backup decision; do not delete user data just to bypass this check.

The full debug artifact was built without `MAPS_API_KEY`; rebuild the full flavor with your own key for Google Maps functionality. The FOSS flavor needs internet for map tiles and place-name geocoding.

## Artifact SHA-256

### Development APKs (debug-signed)

- FOSS: `947ce9df8326ead496b7bf734995d2a9d8535a025c8fb6f6f65bbe99bfbc5a8a`
- Full: `5085da46ad2b8428e2d0b509b3f306e246dc03bbe5e497756f7f215e2d6098ec`

### Unsigned compile-verification artifacts (not production releases)

- FOSS APK: `77403db6246cb13a0a4a8780dacb6c11d2b70c31bbc9b3b5dab7df2b73c8f0d4`
- Full APK: `2e7d9cb91bdec62e74990a313690b90160b1ea1e9f304f4530b522751a2d1a76`
- FOSS AAB: `ba75ca7009b5ba68e1e57d4602a0fc6a5343deeac7deff392bbb39e1c6f51922`
- Full AAB: `4b8838d3885d7542ef625957be73b2720a96e16d3bcf7241838d8e3081d73f2a`

## Signing and publishing the production release

No production GitHub Release, version tag, APK download URL, or AAB download URL is published without the owner's signing key. To produce signed universal artifacts:

```bash
export Z_SETTER_STORE_FILE=/secure/path/z-setter-upload.jks
export Z_SETTER_STORE_PASSWORD='your-store-password'
export Z_SETTER_KEY_ALIAS='your-key-alias'
export Z_SETTER_KEY_PASSWORD='your-key-password'
export Z_SETTER_UNIVERSAL_APK=true

./gradlew testFossDebugUnitTest testFullDebugUnitTest
./gradlew assembleRelease bundleRelease
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs \
  app/build/outputs/apk/foss/release/app-foss-release.apk
"$ANDROID_HOME/build-tools/35.0.0/apksigner" verify --verbose --print-certs \
  app/build/outputs/apk/full/release/app-full-release.apk
```

On Windows use `gradlew.bat`, `apksigner.bat`, and the appropriate shell environment syntax. After runtime acceptance on an authorized LSPosed device, create and push `v1.0.0`, then publish the signed APK/AAB assets through GitHub. Do not attach the unsigned artifacts as a production release.

## Credits and license

Z Setter is maintained for MARO_ROOT as a fork of jqssun/android-gps-setter (base commit `0577d8e`) and Android1500/GpsSetter. GNU GPL v3 and upstream attribution are preserved.

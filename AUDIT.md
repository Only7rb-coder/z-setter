# Z Setter 1.1.0 audit and delivery report

## Scope

This report covers Z Setter **1.1.0 (version code 8)**, maintained for **MARO_ROOT**, based on the previously delivered 1.0.0 fork of `jqssun/android-gps-setter`. The application ID and internal namespace are now **`com.maroroot.zsetter`**. This intentionally replaces the 1.0.0 identity `io.github.jqssun.gpssetter`; Android will treat 1.1.0 as a separate application, not a signature-compatible upgrade. Users must uninstall the old package or install the new one separately, enable it in LSPosed, reconfigure scope, and recreate settings/favorites.

The review covered source/package references, Xposed entry points, hook compatibility, settings reloads, random coordinates, notifications, backup policy, layouts/resources, launcher/adaptive/monochrome artwork, tests, build variants, release outputs, store metadata, and artifact identity/integrity.

## Findings and fixes in 1.1.0

### Correctness and compatibility

- Added an explicit Android 13+ notification-permission check, notification-enabled check, and `SecurityException` handling around dispatch.
- Guarded `HiddenApiBypass.invoke()` to API 28+, with an Xposed reflection fallback on API 27; failures are contained and logged without coordinates.
- Replaced asymmetric random integer offsets with symmetric, bounded uniform east/north offsets. Added coordinate validation and a safe base-coordinate fallback at polar latitudes where longitude scaling is unstable.
- Added a single `XSharedPreferences.reload()` snapshot per location update so started state, coordinates, randomization, system-hook state, and accuracy come from one settings generation.
- Hardened semantic-version parsing against signed, empty, malformed, and overflowing numeric components while retaining suffix handling.

### Resources, privacy, and UX

- Added Android 12+ data-extraction rules and pre-12 full-backup exclusions consistent with disabled backup.
- Replaced the private AppCompat back resource with an app-owned vector.
- Added favorite-name keyboard, hint/accessibility, single-line, and autofill behavior.
- Removed root overdraw and genuinely unused resources; corrected the overscroll filename and obsolete launcher resource qualifier.
- Documented the intentional FOSS/full map-array difference and the WindowManager-specific null-root joystick inflation instead of hiding unrelated lint findings.
- Replaced the former green pin with an original midnight-gradient, cyan/violet folded-Z route monogram, orbit accents, matching splash artwork, and a legible monochrome icon.

### Package migration

- Migrated Gradle namespace/application ID, all Kotlin source and test packages, flavor sources, Xposed/Yuki entry points, hardcoded activation-hook class, ProGuard keep rules, and Room schema path to `com.maroroot.zsetter`.
- Verified that preferences, FileProvider authority, and module activation derive from the new `BuildConfig.APPLICATION_ID`.
- Searched source and executable metadata for the old package; only intentional migration notes retain the old identity.

## Build and test evidence

The completed-project Android environment report passed with every required build check `ready`: JDK 17, Android SDK Platform 35, and Build Tools 35.0.0. ADB was present, but `adb devices -l` returned no attached devices and the emulator executable was not installed.

Successful commands/checks:

```bash
./gradlew.bat clean lintFossDebug lintFullDebug testFossDebugUnitTest testFullDebugUnitTest
# FOSS lint: 0 errors, 18 warnings
# Full lint: 0 errors, 18 warnings
# Unit tests: 12 per flavor, 24 executions; 0 failures/errors/skips

# Official native-build wrapper, universal APK mode:
:app:assembleFossDebug  -> BUILD_OK, package com.maroroot.zsetter
:app:assembleFullDebug  -> BUILD_OK, package com.maroroot.zsetter

./gradlew.bat assembleRelease bundleRelease
# Both release APK/AAB variants, R8, resource shrinking, and lint-vital passed.
```

The 18 lint warnings in each flavor are dependency-update notices plus the existing long settings-vector path. They are not lint errors. MapLibre marker deprecation compiler warnings also remain; the deprecated API is still available and compiled successfully. No lint baseline was introduced.

Test coverage now includes world bounds, malformed/non-finite coordinates, whitespace parsing, locale-stable formatting, 250 seeded randomization bounds checks per flavor, polar/zero/NaN-radius fallbacks, newer/same/older versions, build/prerelease suffixes, and malformed/signed/overflowing versions.

## Artifact verification

All six current artifacts pass ZIP integrity checks. Static APK inspection confirms package `com.maroroot.zsetter`, label `Z Setter`, version code `8`, and version names `1.1.0` / `1.1.0-full`.

- FOSS debug SHA-256: `5b361fe08302ce80e5bd7c8dc9eb88b49590d09325d298d629d93937d6f9f192`
- Full debug SHA-256: `48dd2c219037057219a54bf28c15c9d6b325833a5fa0d0069faa6924c63c4862`
- FOSS unsigned APK: `795b82dade8d68700bb219c77d19931e611b41642c8daef247eec89c566c7a18`
- Full unsigned APK: `024b69b73b1bf6c5498d041c4fd5c8ca770bff5e5ae08a0479f21ee18a7a8e1b`
- FOSS unsigned AAB: `803885c3886202bac22e8c93528d757c2d5f0f818b913719cb39147e7fb768a2`
- Full unsigned AAB: `52f02ba7767e812e68efd4ae2460f89ff1b6cce1ff98faef1c5556e9d31787e1`

Both debug APKs verify with APK Signature Scheme v2 and certificate `CN=Android Debug`. Both release APKs correctly fail signature verification because they are unsigned. Neither AAB contains JAR signature entries. The artifact manifest records per-file evidence.

## Limitations

- No physical device or emulator was available. Runtime UI, GPS, notification prompt, overlay, browser handoff, package installer, root, LSPosed/LSPatch, and actual Xposed behavior remain unverified.
- The full debug APK was built without `MAPS_API_KEY`; provide a key for functional Google Maps. FOSS map tiles and place-name geocoding require network access.
- Debug APKs are development builds, not production releases. Release APK/AAB outputs are unsigned compile-verification artifacts and must not be published as production downloads.
- The new package has a new preference filename and app data directory; old settings/favorites do not carry over automatically.
- No production signing key, GitHub production release, tag, or signed production download URL is claimed.

## Remaining release steps

Perform on-device LSPosed acceptance testing, provide an authorized keystore through the documented `Z_SETTER_*` environment variables, rebuild and verify signed artifacts, then tag/publish a production release. Keep all credentials outside Git.

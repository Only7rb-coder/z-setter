# Z Setter

Z Setter is a user-controlled Android location-setting utility for LSPosed and compatible Xposed environments. It is a rebranded and modernized fork of [jqssun/android-gps-setter](https://github.com/jqssun/android-gps-setter), maintained for **MARO_ROOT**.

Choose a Google Maps point or enter exact coordinates, save favorites, search by place name, optionally randomize nearby coordinates, and adjust the selected point with an on-screen joystick. The Xposed component supplies the selected location to applications included in the user's configured scope.

> Z Setter does not root a device, install LSPosed, grant itself location permissions, or bypass another application's security controls. Use it only on devices and applications you are authorized to test.

## Features

- **The same Google Maps implementation in both APK variants**, including Standard, Satellite, Terrain, and Hybrid map types, markers, gestures, and current-location controls.
- Exact `latitude, longitude` entry with offline coordinate parsing.
- Saved favorites backed by Room with double-precision coordinates.
- Optional bounded random nearby positions and an on-screen joystick.
- Per-application or system-server operation through the user's LSPosed scope.
- Light and dark Material themes and MARO_ROOT launcher branding.
- GitHub update checks constrained to this repository, the installed flavor and ABI, HTTPS assets, and non-unsigned asset names.

## Google Maps API key requirement

Both variants require a valid **Google Maps SDK for Android API key** to render map tiles. A keyless build shows an explanatory message rather than a blank map; exact-coordinate entry remains available, but this does not make Google Maps functional.

Provide your own key through the `MAPS_API_KEY` environment variable or an untracked `local.properties` entry before building either APK:

```properties
MAPS_API_KEY=your_key_here
```

Enable **Maps SDK for Android** for the key's Google Cloud project. Restrict the Android key to package `com.maroroot.zsetter` and the signing certificate's SHA-1 fingerprint. The debug and production signing certificates have different fingerprints, so register each certificate you intend to use. Never commit a billable or otherwise sensitive key to Git.

## ZRoot Control Center

The navigation drawer includes a native **ZRoot Control Center** screen and an **Open control panel** action for:

https://only7rb-coder.github.io/zroot-control-center/

The panel opens in the user's external browser; it is not wrapped in a WebView. The current public panel exposes an administrator-oriented Supabase edge-function workflow, not a public Android SDK, anonymous update API, license API, or deep-link contract. Z Setter therefore does **not** claim cloud synchronization, license validation, remote device control, or panel authentication. No administrator bearer token or Supabase credential is collected or stored by the app.

## Compatibility and build variants

- Android 8.1 (API 27) and later; compiled against and targeting API 35.
- Root with LSPosed or a compatible Xposed implementation for normal module use.
- LSPatch compatibility depends on its tooling, the selected app, and Android version.
- The retained `foss` and `full` flavor names identify the existing APK/update channels. From version 1.2.0, **both use Google Maps and Google Play services location APIs**; `foss` is no longer a MapLibre/microG build.

Physical GPS behavior, Xposed hooks, Google Maps rendering, and overlay behavior must still be validated on each target device and Android/LSPosed combination.

## Build and test

Requirements: JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0, platform tools, and a Google Maps key for functional maps.

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk
export MAPS_API_KEY='your_key_here'

./gradlew testFossDebugUnitTest testFullDebugUnitTest
Z_SETTER_UNIVERSAL_APK=true ./gradlew assembleFossDebug assembleFullDebug
```

On Windows, use `gradlew.bat` and the appropriate shell syntax. Debug APKs are development builds signed with the local Android debug key, not production releases.

### Signed release builds

Release signing is enabled only when all four environment variables are present:

```bash
export Z_SETTER_STORE_FILE=/secure/path/z-setter-upload.jks
export Z_SETTER_STORE_PASSWORD='your-store-password'
export Z_SETTER_KEY_ALIAS='your-key-alias'
export Z_SETTER_KEY_PASSWORD='your-key-password'

./gradlew assembleRelease bundleRelease
```

Keep the keystore and passwords outside Git. Without these variables, release compilation produces unsigned artifacts that must not be distributed as production releases. AABs are intended for app-store upload and are not directly installable APKs.

## Installation

1. Build or install a signed APK with a valid Maps API key registered for its package and signing certificate.
2. Enable Z Setter in LSPosed and select only the intended application scope.
3. Reboot or restart the scoped applications as required by LSPosed.
4. Open Z Setter, grant only the permissions needed for the features you use, select a location, and tap **Set location**.
5. Verify the result with a location application you are authorized to test. Stop the override when it is no longer needed.

Version 1.2.0 uses **`com.maroroot.zsetter`** as its application ID and internal namespace. It is not an in-place upgrade from 1.0.0 package `io.github.jqssun.gpssetter`; enable the new module separately and recreate settings/favorites when migrating from that old package.

## Reliability fixes

Version 1.1.1 corrected the `Location.set(Location)` destination, false activation when preference sharing is unavailable, and settings-write races. Version 1.2.0 additionally performs the synchronous disk commit on `Dispatchers.IO`, disables repeated start/stop taps while saving, and returns to the main thread before updating UI. This prevents preference I/O from blocking the visible interface.

If sharing fails, force-stop and reopen Z Setter after checking its LSPosed activation. LSPosed logs include one line per hooked package with `preferenceFileReadable=true/false`; coordinates are never logged.

## Permissions

- `INTERNET`, `ACCESS_NETWORK_STATE`: Google Maps, geocoding, network state, and update checks.
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`: current-location selection and location state.
- `POST_NOTIFICATIONS` (Android 13+): optional status notifications.
- `SYSTEM_ALERT_WINDOW`: optional joystick overlay, granted explicitly through system settings.
- `REQUEST_INSTALL_PACKAGES`: user-confirmed installation of an update downloaded from this repository's releases.
- Xposed shared-preference support: module configuration exchange; no broad external-storage permission is requested.

## Project status and validation

See [AUDIT.md](AUDIT.md) for audit findings and build evidence and [RELEASE_NOTES.md](RELEASE_NOTES.md) for version history and signing status. No keyless APK is claimed to have working Google Maps, and no unsigned artifact is a production release.

## Credits and license

- **Z Setter rebrand and maintenance:** MARO_ROOT.
- **Upstream fork:** [jqssun/android-gps-setter](https://github.com/jqssun/android-gps-setter), based at commit `0577d8e`.
- **Original project:** [Android1500/GpsSetter](https://github.com/Android1500/GpsSetter).
- Google Maps/Play services and the other dependencies listed in Gradle.

This fork preserves the GNU General Public License v3. See [LICENSE](LICENSE). Upstream attribution does not imply that upstream maintains or endorses Z Setter.

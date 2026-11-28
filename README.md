# Z Setter

Z Setter is a user-controlled Android location-setting utility for LSPosed and compatible Xposed environments. It is a rebranded and modernized fork of [jqssun/android-gps-setter](https://github.com/jqssun/android-gps-setter), maintained for **MARO_ROOT**.

The application lets you choose a location on a map, save favorites, search by place name or exact coordinates, optionally randomize nearby coordinates, and adjust the selected point with an on-screen joystick. The Xposed component supplies the selected location to applications included in the user's configured scope.

> Z Setter does not root a device, install LSPosed, grant itself location permissions, or bypass another application's security controls. Use it only on devices and applications you are authorized to test.

## Features

- Map-based location selection and exact `latitude, longitude` entry, including offline coordinate parsing.
- Current-location acquisition with runtime permission and provider-status checks.
- Saved favorites backed by Room, with lifecycle-aware collection and double-precision coordinates.
- Optional random location with symmetric offsets bounded to 50 meters and polar-safe fallbacks.
- Optional joystick overlay with explicit overlay and location permission handling.
- Per-application or system-server operation through the user's LSPosed scope configuration.
- Light and dark Material themes, edge-to-edge layouts, adaptive/monochrome launcher icons, and Z Setter branding.
- GitHub update checks constrained to this repository, the installed build flavor and ABI, HTTPS assets, and non-unsigned release asset names. Android’s package installer performs the final APK signature check.
- FOSS and Google Mobile Services build flavors.

## ZRoot Control Center

The navigation drawer includes a native **ZRoot Control Center** screen and an **Open control panel** action for:

https://only7rb-coder.github.io/zroot-control-center/

The panel opens in the user's external browser; it is not wrapped in a WebView. The current public panel exposes an administrator-oriented Supabase edge-function workflow, not a public Android SDK, anonymous update API, license API, or deep-link contract. Z Setter therefore does **not** claim cloud synchronization, license validation, remote device control, or panel authentication. No administrator bearer token or Supabase credential is collected or stored by the app.

A direct future integration requires a documented, authenticated, least-privilege Android API (or versioned deep-link contract), with separate user credentials and explicit privacy behavior.

## Compatibility

- Android 8.1 (API 27) and later.
- Compiled against Android API 35; target API 35.
- Root with LSPosed or a compatible Xposed implementation for normal module use.
- LSPatch can be used where supported by its own tooling and the selected application; compatibility depends on the patched app and Android version.
- The FOSS flavor uses MapLibre and microG location APIs. The full flavor uses Google Maps and Google Play services location APIs.

Physical GPS behavior, Xposed hooks, and overlay behavior must still be validated on each target device and Android/LSPosed combination.

## Build flavors

| Flavor | Mapping | Location provider | Configuration |
| --- | --- | --- | --- |
| `foss` | MapLibre demo style | microG location APIs | No embedded map token; Standard map type |
| `full` | Google Maps | Google Play services location | Supply your own `MAPS_API_KEY` |

Do not commit a Google Maps key. Provide it through the `MAPS_API_KEY` environment variable or an untracked `local.properties` entry:

```properties
MAPS_API_KEY=your_key_here
```

## Build and test

Requirements: JDK 17, Android SDK Platform 35, Android Build Tools 35.0.0, and platform tools.

```bash
export JAVA_HOME=/path/to/jdk-17
export ANDROID_HOME=/path/to/android-sdk

./gradlew testFossDebugUnitTest testFullDebugUnitTest
Z_SETTER_UNIVERSAL_APK=true ./gradlew assembleFossDebug assembleFullDebug
```

On Windows, use `gradlew.bat` and set `JAVA_HOME` and `ANDROID_HOME` with the appropriate shell syntax.

Debug APKs are development builds signed with the local Android debug key. They are not production releases.

### Signed release builds

Release signing is enabled only when all four environment variables are present:

```bash
export Z_SETTER_STORE_FILE=/secure/path/z-setter-upload.jks
export Z_SETTER_STORE_PASSWORD='your-store-password'
export Z_SETTER_KEY_ALIAS='your-key-alias'
export Z_SETTER_KEY_PASSWORD='your-key-password'

./gradlew assembleRelease bundleRelease
```

Keep the keystore and passwords outside Git. Without these variables, release compilation produces unsigned artifacts; they must not be distributed as production releases. AABs are intended for app-store upload and are not directly installable APKs.

## Installation

1. Install a signed APK matching your flavor and device ABI, or use the universal APK.
2. Enable Z Setter in LSPosed and select only the intended application scope.
3. Reboot or restart the scoped applications as required by LSPosed.
4. Open Z Setter, grant only the permissions needed for the features you use, select a location, and tap **Start**.
5. Verify the result with a location application you are authorized to test. Stop the setter when it is no longer needed.

Version 1.1.1 uses **`com.maroroot.zsetter`** as both its application ID and internal namespace, carrying the MARO_ROOT credit. This is intentionally a new package identity rather than an in-place upgrade from 1.0.0 (`io.github.jqssun.gpssetter`). Uninstall the old package or keep it as a separate installation, then enable the new module in LSPosed and configure its scope again. Preferences and favorites do not migrate automatically.

### 1.1.1 hotfix notes

- The FOSS APK is the recommended ready-to-use variant. The Full APK still requires your own Google Maps key; without one it now displays an explanatory message instead of a blank map, while exact-coordinate entry remains available.
- Z Setter now refuses to report an active override when Android denies cross-process preference sharing. Enable the module in LSPosed, force-stop Z Setter, reopen it, and follow the persistent on-screen setup message if one appears.
- `Location.set(Location)` now updates the destination object without modifying the source, and override writes are committed synchronously before success is shown.
- LSPosed logs include one line per hooked package with `preferenceFileReadable=true/false`; coordinates are never logged.

## Permissions

- `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` (FOSS dependency): map tiles, geocoding, network state, and update checks.
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`: current-location selection and location state.
- `POST_NOTIFICATIONS` (Android 13+): optional status notifications.
- `SYSTEM_ALERT_WINDOW`: optional joystick overlay, granted explicitly through system settings.
- `REQUEST_INSTALL_PACKAGES`: user-confirmed installation of an update downloaded from this repository's releases.
- Xposed shared-preference support: module configuration exchange; no broad external-storage permission is requested.

## Project status and validation

See [AUDIT.md](AUDIT.md) for audit findings, fixes, build evidence, test results, and known limitations. See [RELEASE_NOTES.md](RELEASE_NOTES.md) for version 1.1.1 notes and signing status.

## Credits and license

- **Z Setter rebrand and maintenance:** MARO_ROOT.
- **Upstream fork:** [jqssun/android-gps-setter](https://github.com/jqssun/android-gps-setter), based at commit `0577d8e`.
- **Original project:** [Android1500/GpsSetter](https://github.com/Android1500/GpsSetter).
- [MapLibre](https://github.com/maplibre/maplibre-native), [microG](https://github.com/microg/GmsCore), Google Maps/Play services, and the other dependencies listed in Gradle.

This fork preserves the GNU General Public License v3. See [LICENSE](LICENSE). Upstream attribution does not imply that upstream maintains or endorses Z Setter.

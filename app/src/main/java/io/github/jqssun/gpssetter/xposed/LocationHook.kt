package io.github.jqssun.gpssetter.xposed

import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import io.github.jqssun.gpssetter.BuildConfig
import io.github.jqssun.gpssetter.utils.LocationCoordinates
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.util.Random
import kotlin.math.cos

object LocationHook {
    private const val EARTH_RADIUS = 6_378_137.0
    private const val UPDATE_INTERVAL_MS = 80L
    private val random = Random()
    private val settings = Xshare()
    private val ignoredPackages = setOf("com.android.location.fused", BuildConfig.APPLICATION_ID)
    private var lastUpdated = 0L
    private var newLat = 40.7128
    private var newLng = -74.0060
    private var accuracy = 10f

    fun initHooks(loadPackage: XC_LoadPackage.LoadPackageParam) {
        if (loadPackage.packageName == "android") {
            initSystemHooks(loadPackage)
        } else {
            initApplicationHooks(loadPackage)
        }
    }

    private fun shouldOverride(packageName: String): Boolean =
        settings.isStarted && packageName !in ignoredPackages

    private fun shouldOverrideSystem(): Boolean = settings.isStarted && settings.isHookedSystem

    @Synchronized
    private fun updateLocation(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastUpdated <= UPDATE_INTERVAL_MS) return
        lastUpdated = now
        val baseLat = settings.getLat
        val baseLng = settings.getLng
        if (!LocationCoordinates.isValid(baseLat, baseLng)) return
        accuracy = (settings.accuracy.toFloatOrNull() ?: 10f).coerceIn(0.1f, 10_000f)
        if (settings.isRandomPosition) {
            val offsetX = (random.nextInt(50) - 15).toDouble()
            val offsetY = (random.nextInt(50) - 15).toDouble()
            val latOffset = offsetY / EARTH_RADIUS
            val lngOffset = offsetX / (EARTH_RADIUS * cos(Math.toRadians(baseLat)))
            newLat = baseLat + Math.toDegrees(latOffset)
            newLng = baseLng + Math.toDegrees(lngOffset)
        } else {
            newLat = baseLat
            newLng = baseLng
        }
    }

    private fun fakeLocation(original: Location? = null, provider: String? = null): Location {
        updateLocation()
        val location = original?.let(::Location) ?: Location(provider ?: LocationManager.GPS_PROVIDER).apply {
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        }
        location.latitude = newLat
        location.longitude = newLng
        location.altitude = 0.0
        location.speed = 0f
        location.accuracy = accuracy
        location.speedAccuracyMetersPerSecond = 0f
        runCatching {
            HiddenApiBypass.invoke(location.javaClass, location, "setIsFromMockProvider", false)
        }
        return location
    }

    private fun initSystemHooks(loadPackage: XC_LoadPackage.LoadPackageParam) = runCatching {
        val serviceClass = XposedHelpers.findClass(
            if (Build.VERSION.SDK_INT < 34) "com.android.server.LocationManagerService"
            else "com.android.server.location.LocationManagerService",
            loadPackage.classLoader,
        )
        serviceClass.declaredMethods.forEach { method ->
            when {
                method.name == "getLastLocation" && method.returnType == Location::class.java -> {
                    XposedBridge.hookMethod(method, object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            if (shouldOverrideSystem()) param.result = fakeLocation()
                        }
                    })
                }
                method.name in DISABLED_GNSS_METHODS && method.returnType == java.lang.Boolean.TYPE -> {
                    XposedBridge.hookMethod(method, object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            if (shouldOverrideSystem()) param.result = false
                        }
                    })
                }
                method.name in DISABLED_GNSS_METHODS && method.returnType == Void.TYPE -> {
                    XposedBridge.hookMethod(method, object : XC_MethodHook() {
                        override fun beforeHookedMethod(param: MethodHookParam) {
                            if (shouldOverrideSystem()) param.result = null
                        }
                    })
                }
            }
        }
        if (Build.VERSION.SDK_INT < 34) {
            XposedHelpers.findAndHookMethod(
                "com.android.server.LocationManagerService.Receiver",
                loadPackage.classLoader,
                "callLocationChangedLocked",
                Location::class.java,
                locationReplacementHook(),
            )
        } else {
            XposedHelpers.findAndHookMethod(
                serviceClass,
                "injectLocation",
                Location::class.java,
                locationReplacementHook(),
            )
        }
    }.onFailure { XposedBridge.log("Z Setter: system location hooks unavailable: ${it.message}") }

    private fun locationReplacementHook() = object : XC_MethodHook() {
        override fun beforeHookedMethod(param: MethodHookParam) {
            if (!shouldOverrideSystem()) return
            val original = param.args.getOrNull(0) as? Location
            param.args[0] = fakeLocation(original)
        }
    }

    private fun initApplicationHooks(loadPackage: XC_LoadPackage.LoadPackageParam) {
        val packageName = loadPackage.packageName
        val locationClass = XposedHelpers.findClass("android.location.Location", loadPackage.classLoader)
        locationClass.declaredMethods.forEach { method ->
            if (method.name !in setOf("getLatitude", "getLongitude", "getAccuracy")) return@forEach
            XposedBridge.hookMethod(method, object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!shouldOverride(packageName)) return
                    updateLocation()
                    param.result = when (method.name) {
                        "getLatitude" -> newLat
                        "getLongitude" -> newLng
                        else -> accuracy
                    }
                }
            })
        }
        XposedHelpers.findAndHookMethod(
            locationClass,
            "set",
            Location::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!shouldOverride(packageName)) return
                    val original = param.args.getOrNull(0) as? Location
                    param.args[0] = fakeLocation(original)
                }
            },
        )
        XposedHelpers.findAndHookMethod(
            "android.location.LocationManager",
            loadPackage.classLoader,
            "getLastKnownLocation",
            String::class.java,
            object : XC_MethodHook() {
                override fun beforeHookedMethod(param: MethodHookParam) {
                    if (!shouldOverride(packageName)) return
                    param.result = fakeLocation(provider = param.args[0] as? String)
                }
            },
        )
    }

    private val DISABLED_GNSS_METHODS = setOf(
        "addGnssBatchingCallback",
        "startGnssBatch",
        "addGnssAntennaInfoListener",
        "addGnssMeasurementsListener",
        "addGnssNavigationMessageListener",
    )
}

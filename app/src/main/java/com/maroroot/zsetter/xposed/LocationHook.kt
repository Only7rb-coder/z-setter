package com.maroroot.zsetter.xposed

import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.SystemClock
import com.maroroot.zsetter.BuildConfig
import com.maroroot.zsetter.utils.LocationCoordinates
import de.robv.android.xposed.XC_MethodHook
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.XposedHelpers
import de.robv.android.xposed.callbacks.XC_LoadPackage
import org.lsposed.hiddenapibypass.HiddenApiBypass
import java.util.Random

object LocationHook {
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
        settings.snapshot().isStarted && packageName !in ignoredPackages

    private fun shouldOverrideSystem(): Boolean = settings.snapshot().let { it.isStarted && it.isHookedSystem }

    @Synchronized
    private fun updateLocation(force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastUpdated <= UPDATE_INTERVAL_MS) return
        lastUpdated = now
        val snapshot = settings.snapshot()
        val baseLat = snapshot.latitude
        val baseLng = snapshot.longitude
        if (!LocationCoordinates.isValid(baseLat, baseLng)) return
        accuracy = (snapshot.accuracy.toFloatOrNull() ?: 10f).coerceIn(0.1f, 10_000f)
        newLat = baseLat
        newLng = baseLng
        if (snapshot.isRandomPosition) {
            val randomized = LocationCoordinates.randomNearby(baseLat, baseLng, random)
            newLat = randomized.first
            newLng = randomized.second
        }
    }

    private fun fakeLocation(original: Location? = null, provider: String? = null): Location {
        updateLocation()
        val location = original?.let {
            Location(it.provider).also { destination ->
                LocationOverrideApplier.apply(destination, it, newLat, newLng, accuracy)
            }
        } ?: Location(provider ?: LocationManager.GPS_PROVIDER).apply {
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            latitude = newLat
            longitude = newLng
            altitude = 0.0
            speed = 0f
            accuracy = this@LocationHook.accuracy
            speedAccuracyMetersPerSecond = 0f
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= 28) {
                HiddenApiBypass.invoke(location.javaClass, location, "setIsFromMockProvider", false)
            } else {
                XposedHelpers.callMethod(location, "setIsFromMockProvider", false)
            }
        }.onFailure { XposedBridge.log("Z Setter: unable to clear mock-provider flag: ${it.message}") }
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
                    val source = param.args.getOrNull(0) as? Location ?: return
                    val destination = param.thisObject as? Location ?: return
                    LocationOverrideApplier.apply(destination, source, newLat, newLng, accuracy)
                    param.result = null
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

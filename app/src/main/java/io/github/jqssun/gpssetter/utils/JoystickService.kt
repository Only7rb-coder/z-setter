package io.github.jqssun.gpssetter.utils

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import io.github.controlwear.virtual.joystick.android.JoystickView
import io.github.jqssun.gpssetter.R
import io.github.jqssun.gpssetter.utils.ext.showToast
import timber.log.Timber
import kotlin.math.cos
import kotlin.math.sin

class JoystickService : Service() {
    private var windowManager: WindowManager? = null
    private var containerView: View? = null
    private var latitude = PrefManager.getLat
    private var longitude = PrefManager.getLng

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        isRunning = true
        if (!Settings.canDrawOverlays(this) || !PrefManager.isStarted) {
            PrefManager.isJoystickEnabled = false
            stopSelf()
            return
        }
        runCatching {
            windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
            val view = LayoutInflater.from(this).inflate(R.layout.joystick, null).also { containerView = it }
            val joystick = view.findViewById<JoystickView>(R.id.joystickView_right)
            joystick.setOnMoveListener { angle, strength, _ -> move(angle, strength) }
            joystick.setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    latitude = PrefManager.getLat
                    longitude = PrefManager.getLng
                }
                false
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
                PixelFormat.TRANSLUCENT,
            ).apply { gravity = Gravity.TOP or Gravity.START }
            windowManager?.addView(view, params)
        }.onFailure {
            Timber.w(it, "Unable to create joystick overlay")
            PrefManager.isJoystickEnabled = false
            showToast(getString(R.string.joystick_failed))
            stopSelf()
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_NOT_STICKY
    override fun onBind(intent: Intent?): IBinder? = null

    private fun move(angle: Int, strength: Int) {
        val radians = Math.toRadians(angle.toDouble())
        val scale = strength.coerceIn(0, 100) / 30.0
        val nextLongitude = PrefManager.getLng + cos(radians) / 100_000.0 * scale
        val nextLatitude = PrefManager.getLat + sin(radians) / 100_000.0 * scale
        if (!LocationCoordinates.isValid(nextLatitude, nextLongitude)) return
        latitude = nextLatitude
        longitude = nextLongitude
        PrefManager.update(PrefManager.isStarted, latitude, longitude)
    }

    override fun onDestroy() {
        containerView?.let { view ->
            runCatching { windowManager?.removeViewImmediate(view) }
        }
        containerView = null
        windowManager = null
        isRunning = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        var isRunning: Boolean = false
            private set
    }
}

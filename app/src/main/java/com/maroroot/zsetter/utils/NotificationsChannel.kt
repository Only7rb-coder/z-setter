package com.maroroot.zsetter.utils

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.maroroot.zsetter.R

class NotificationsChannel {
    private fun createChannel(context: Context) {
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManager.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.title))
            .setDescription(context.getString(R.string.des))
            .build()
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    fun showNotification(context: Context, options: (NotificationCompat.Builder) -> Unit) {
        val manager = NotificationManagerCompat.from(context)
        val hasPermission = Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPermission || !manager.areNotificationsEnabled()) return

        createChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID).apply { options(this) }.build()
        try {
            manager.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission can be revoked between the check and dispatch.
        }
    }

    fun cancelLocationNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private companion object {
        const val CHANNEL_ID = "z_setter.location"
        const val NOTIFICATION_ID = 123
    }
}

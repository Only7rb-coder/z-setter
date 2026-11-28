package io.github.jqssun.gpssetter.utils

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.jqssun.gpssetter.R

class NotificationsChannel {
    private fun createChannel(context: Context) {
        val channel = NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManager.IMPORTANCE_DEFAULT)
            .setName(context.getString(R.string.title))
            .setDescription(context.getString(R.string.des))
            .build()
        NotificationManagerCompat.from(context).createNotificationChannel(channel)
    }

    fun showNotification(context: Context, options: (NotificationCompat.Builder) -> Unit) {
        createChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID).apply { options(this) }.build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancelLocationNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private companion object {
        const val CHANNEL_ID = "z_setter.location"
        const val NOTIFICATION_ID = 123
    }
}

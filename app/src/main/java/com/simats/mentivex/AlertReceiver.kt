package com.simats.mentivex

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class AlertReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val sharedPref = context.getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
        if (!sharedPref.getBoolean("notifications_enabled", true)) return

        val notificationHelper = NotificationHelper(context)
        val nb = notificationHelper.channelNotification
        notificationHelper.manager?.notify(1, nb.build())
    }
}

class NotificationHelper(base: Context) : android.content.ContextWrapper(base) {
    private var mManager: NotificationManager? = null

    init {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            createChannel()
        }
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelID,
                channelName,
                NotificationManager.IMPORTANCE_DEFAULT
            )
            manager?.createNotificationChannel(channel)
        }
    }

    val manager: NotificationManager?
        get() {
            if (mManager == null) {
                mManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            }
            return mManager
        }

    val channelNotification: NotificationCompat.Builder
        get() {
            val intent = Intent(this, HomeActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(this, 1, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

            // Using standard notification icon or launcher if custom not found
            // Assuming ic_notification (bell) exists from Home layout usage
            // But for small icon in status bar, it usually needs to be transparent/white.
            // Safe bet is ic_launcher_foreground if adaptive, or just ic_launcher.
            // Let's use R.drawable.splash_logo or R.drawable.ic_notification if appropriate.
            // Ideally should be a silhouette icon.
            
            return NotificationCompat.Builder(applicationContext, channelID)
                .setContentTitle("Mentivex Reminder")
                .setContentText("Time to work on your roadmap goals!")
                .setSmallIcon(R.drawable.ic_notification) 
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH) 
        }

    companion object {
        const val channelID = "channelID"
        const val channelName = "Channel Name"
    }
}

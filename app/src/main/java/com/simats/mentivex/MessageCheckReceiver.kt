package com.simats.mentivex

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class MessageCheckReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        
        val sharedPref = context.getSharedPreferences("mentivex_user_prefs", Context.MODE_PRIVATE)
        val email = sharedPref.getString("user_email", "") ?: ""
        val role = sharedPref.getString("user_role", "") ?: ""
        val notificationsEnabled = sharedPref.getBoolean("notifications_enabled", true)

        if (email.isEmpty() || !notificationsEnabled) {
            pendingResult.finish()
            return
        }

        RetrofitClient.instance.getRequests(email, role).enqueue(object : Callback<GetRequestsResponse> {
            override fun onResponse(call: Call<GetRequestsResponse>, response: Response<GetRequestsResponse>) {
                try {
                    if (response.isSuccessful && response.body()?.status == "success") {
                        val requests = response.body()?.requests ?: emptyList()
                        val totalUnread = requests.sumOf { it.unread_count ?: 0 }
                        
                        if (totalUnread > 0) {
                            val senderName = requests.find { (it.unread_count ?: 0) > 0 }?.let { 
                                if (role.equals("mentor", ignoreCase = true)) it.student_name else it.mentor_name 
                            } ?: "someone"
                            
                            showNotification(context, totalUnread, senderName)
                        }
                    }
                } finally {
                    // Always schedule next and finish
                    scheduleNext(context)
                    pendingResult.finish()
                }
            }
            override fun onFailure(call: Call<GetRequestsResponse>, t: Throwable) {
                scheduleNext(context)
                pendingResult.finish()
            }
        })
    }

    private fun scheduleNext(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MessageCheckReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, 1001, intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val interval = 1 * 60 * 1000L // 1 minute for faster testing
        val triggerTime = System.currentTimeMillis() + interval

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
            }
        } catch (e: Exception) {
            // Fallback for exact alarm permission issues
            alarmManager.set(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        }
    }

    private fun showNotification(context: Context, count: Int, sender: String) {
        val channelId = "message_notifications"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Message Notifications", NotificationManager.IMPORTANCE_HIGH)
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(context, SplashActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, 
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val message = if (count == 1) "You received a new message from $sender" else "You have $count new messages"

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("New Message")
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(1001, notification)
    }
}

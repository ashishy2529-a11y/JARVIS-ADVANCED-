package com.ashish.jarvis

import android.app.Notification
import android.app.PendingIntent
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val store = ReminderStore(context)
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
            store.all().filter { it.triggerAt > System.currentTimeMillis() }.forEach { entry ->
                val pendingIntent = PendingIntent.getBroadcast(context, entry.id,
                    Intent(context, ReminderReceiver::class.java).putExtra("title", entry.title).putExtra("id", entry.id),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                alarm.setAndAllowWhileIdle(android.app.AlarmManager.RTC_WAKEUP, entry.triggerAt, pendingIntent)
            }
            return
        }
        val id = intent.getIntExtra("id", 1001)
        store.remove(id)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "jarvis_reminders"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(NotificationChannel(channelId, "JARVIS reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val title = intent.getStringExtra("title") ?: "Your reminder"
        val openApp = PendingIntent.getActivity(context, 0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val notification = Notification.Builder(context, channelId)
            .setContentIntent(openApp)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("JARVIS REMINDER")
            .setContentText(title)
            .setAutoCancel(true)
            .setPriority(Notification.PRIORITY_HIGH)
            .build()
        if (Build.VERSION.SDK_INT < 33 || context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            manager.notify(intent.getIntExtra("id", 1001), notification)
        }
    }
}

package com.example.mathalarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val WAKE_CHANNEL_ID = "wake_check_channel"
        private const val WAKE_NOTIF_ID = 4042
    }

    override fun onReceive(context: Context, intent: Intent) {
        val mission = intent.getStringExtra(AlarmScheduler.EXTRA_MISSION_TYPE) ?: MissionType.MATH.name
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه التحدي"
        val alarmId = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)

        when (intent.action) {
            AlarmScheduler.ACTION_TRIGGER_ALARM -> {
                if (alarmId > 0) {
                    val prefs = AlarmPrefs(context)
                    val alarms = prefs.getAlarms()
                    val item = alarms.find { it.id == alarmId }
                    if (item != null) {
                        if (item.daysOfWeek.isEmpty()) {
                            item.enabled = false
                            prefs.saveAlarms(alarms)
                        } else {
                            AlarmScheduler.scheduleAlarm(context, item)
                        }
                    }
                }
                val serviceIntent = Intent(context, AlarmService::class.java).apply {
                    putExtra(AlarmScheduler.EXTRA_MISSION_TYPE, mission)
                    putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }
            AlarmScheduler.ACTION_WAKE_CHECK -> {
                showWakeCheckNotificationAndScreen(context, mission, label)
            }
        }
    }

    private fun showWakeCheckNotificationAndScreen(context: Context, mission: String, label: String) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            WAKE_CHANNEL_ID,
            "فحص الاستيقاظ",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "رسالة التأكد هل إنت صاحي"
            enableVibration(true)
        }
        manager.createNotificationChannel(channel)

        val wakeIntent = Intent(context, WakeCheckActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(AlarmScheduler.EXTRA_MISSION_TYPE, mission)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            2001,
            wakeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, WAKE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("هل إنت صاحي؟")
            .setContentText("اضغط للتأكيد قبل ما المنبه يرجع يشتغل!")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSound(notifSound)
            .setAutoCancel(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .build()

        manager.notify(WAKE_NOTIF_ID, notification)

        if (Settings.canDrawOverlays(context)) {
            context.startActivity(wakeIntent)
        }
    }
}

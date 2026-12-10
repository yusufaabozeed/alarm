package com.example.mathalarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.util.Calendar

object AlarmScheduler {
    const val ACTION_TRIGGER_ALARM = "com.example.mathalarm.ACTION_TRIGGER_ALARM"
    const val ACTION_WAKE_CHECK = "com.example.mathalarm.ACTION_WAKE_CHECK"
    const val EXTRA_ALARM_ID = "extra_alarm_id"
    const val EXTRA_MISSION_TYPE = "extra_mission_type"
    const val EXTRA_ALARM_LABEL = "extra_alarm_label"
    private const val REQ_WAKE_CHECK = 9001

    fun computeNextTriggerMillis(alarm: AlarmItem): Long {
        val now = Calendar.getInstance()
        val candidate = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (alarm.daysOfWeek.isEmpty()) {
            if (candidate.timeInMillis <= now.timeInMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }
        for (offset in 0..7) {
            val test = (candidate.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            if (alarm.daysOfWeek.contains(test.get(Calendar.DAY_OF_WEEK)) &&
                test.timeInMillis > now.timeInMillis
            ) {
                return test.timeInMillis
            }
        }
        candidate.add(Calendar.DAY_OF_YEAR, 1)
        return candidate.timeInMillis
    }

    fun scheduleAlarm(context: Context, alarm: AlarmItem) {
        if (!alarm.enabled) {
            cancelAlarm(context, alarm.id)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = computeNextTriggerMillis(alarm)

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, alarm.id)
            putExtra(EXTRA_MISSION_TYPE, alarm.missionType.name)
            putExtra(EXTRA_ALARM_LABEL, alarm.label)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            val info = AlarmManager.AlarmClockInfo(triggerAt, showIntent)
            alarmManager.setAlarmClock(info, pi)
        }
    }

    fun cancelAlarm(context: Context, alarmId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context,
            alarmId,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) alarmManager.cancel(pi)
    }

    fun rescheduleAll(context: Context) {
        val prefs = AlarmPrefs(context)
        prefs.getAlarms().forEach { alarm ->
            if (alarm.enabled) scheduleAlarm(context, alarm)
        }
    }

    fun scheduleWakeCheck(context: Context, delaySeconds: Int, missionType: String, label: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val triggerAt = System.currentTimeMillis() + delaySeconds * 1000L

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_WAKE_CHECK
            putExtra(EXTRA_MISSION_TYPE, missionType)
            putExtra(EXTRA_ALARM_LABEL, label)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQ_WAKE_CHECK,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        } else {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    fun triggerNow(context: Context, missionType: MissionType = MissionType.MATH, label: String = "تجربة المنبه") {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_TRIGGER_ALARM
            putExtra(EXTRA_ALARM_ID, -1)
            putExtra(EXTRA_MISSION_TYPE, missionType.name)
            putExtra(EXTRA_ALARM_LABEL, label)
        }
        context.sendBroadcast(intent)
    }
}

package com.example.mathalarm

import android.content.Context
import android.net.Uri
import org.json.JSONArray

class AlarmPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("math_alarm_pro_prefs", Context.MODE_PRIVATE)

    var customAudioUri: String?
        get() = prefs.getString("custom_audio_uri", null)
        set(value) = prefs.edit().putString("custom_audio_uri", value).apply()

    var volumePercent: Int
        get() = prefs.getInt("volume_percent", 100)
        set(value) = prefs.edit().putInt("volume_percent", value.coerceIn(10, 100)).apply()

    var gradualVolume: Boolean
        get() = prefs.getBoolean("gradual_volume", false)
        set(value) = prefs.edit().putBoolean("gradual_volume", value).apply()

    var lockVolume: Boolean
        get() = prefs.getBoolean("lock_volume", true)
        set(value) = prefs.edit().putBoolean("lock_volume", value).apply()

    var flashEnabled: Boolean
        get() = prefs.getBoolean("flash_enabled", false)
        set(value) = prefs.edit().putBoolean("flash_enabled", value).apply()

    var difficulty: MathDifficulty
        get() = try {
            MathDifficulty.valueOf(prefs.getString("difficulty", MathDifficulty.MEDIUM.name)!!)
        } catch (_: Exception) { MathDifficulty.MEDIUM }
        set(value) = prefs.edit().putString("difficulty", value.name).apply()

    var mathProblemCount: Int
        get() = prefs.getInt("math_count", 2)
        set(value) = prefs.edit().putInt("math_count", value.coerceIn(1, 5)).apply()

    var shakeTargetCount: Int
        get() = prefs.getInt("shake_count", 25)
        set(value) = prefs.edit().putInt("shake_count", value.coerceIn(10, 60)).apply()

    var solveTimeoutSeconds: Int
        get() = prefs.getInt("solve_timeout_sec", 45)
        set(value) = prefs.edit().putInt("solve_timeout_sec", value).apply()

    var wakeCheckEnabled: Boolean
        get() = prefs.getBoolean("wake_check_enabled", true)
        set(value) = prefs.edit().putBoolean("wake_check_enabled", value).apply()

    var wakeCheckDelaySeconds: Int
        get() = prefs.getInt("wake_delay_sec", 300)
        set(value) = prefs.edit().putInt("wake_delay_sec", value).apply()

    var wakeCheckResponseSeconds: Int
        get() = prefs.getInt("wake_response_sec", 30)
        set(value) = prefs.edit().putInt("wake_response_sec", value).apply()

    fun getParsedAudioUri(): Uri? = customAudioUri?.let { Uri.parse(it) }

    fun getAlarms(): MutableList<AlarmItem> {
        val raw = prefs.getString("alarms_json", null) ?: return mutableListOf(
            AlarmItem(id = 101, hour = 7, minute = 0, label = "الاستيقاظ الصباحي", enabled = false)
        )
        val list = mutableListOf<AlarmItem>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                list.add(AlarmItem.fromJson(arr.getJSONObject(i)))
            }
        } catch (_: Exception) {}
        return list
    }

    fun saveAlarms(alarms: List<AlarmItem>) {
        val arr = JSONArray()
        alarms.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("alarms_json", arr.toString()).apply()
    }
}

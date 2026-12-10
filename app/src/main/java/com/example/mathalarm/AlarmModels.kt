package com.example.mathalarm

import org.json.JSONArray
import org.json.JSONObject

enum class MissionType(val labelAr: String) {
    MATH("مسائل رياضية"),
    SHAKE("هز الموبايل"),
    TYPING("كتابة كود التأكيد")
}

enum class MathDifficulty(val labelAr: String) {
    EASY("سهل"),
    MEDIUM("متوسط"),
    HARD("صعب"),
    GENIUS("عبقري")
}

data class AlarmItem(
    val id: Int,
    var hour: Int,
    var minute: Int,
    var label: String = "منبه جديد",
    var enabled: Boolean = true,
    var daysOfWeek: MutableSet<Int> = mutableSetOf(),
    var missionType: MissionType = MissionType.MATH
) {
    fun toJson(): JSONObject {
        val obj = JSONObject()
        obj.put("id", id)
        obj.put("hour", hour)
        obj.put("minute", minute)
        obj.put("label", label)
        obj.put("enabled", enabled)
        obj.put("missionType", missionType.name)
        val arr = JSONArray()
        daysOfWeek.forEach { arr.put(it) }
        obj.put("days", arr)
        return obj
    }

    companion object {
        fun fromJson(obj: JSONObject): AlarmItem {
            val days = mutableSetOf<Int>()
            val arr = obj.optJSONArray("days")
            if (arr != null) {
                for (i in 0 until arr.length()) days.add(arr.getInt(i))
            }
            val mType = try {
                MissionType.valueOf(obj.optString("missionType", MissionType.MATH.name))
            } catch (_: Exception) {
                MissionType.MATH
            }
            return AlarmItem(
                id = obj.getInt("id"),
                hour = obj.getInt("hour"),
                minute = obj.getInt("minute"),
                label = obj.optString("label", "منبه"),
                enabled = obj.optBoolean("enabled", true),
                daysOfWeek = days,
                missionType = mType
            )
        }
    }
}

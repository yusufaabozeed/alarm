package com.example.mathalarm

import android.Manifest
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.TimePicker
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import java.util.Calendar

class MainActivity : AppCompatActivity() {

    private lateinit var prefs: AlarmPrefs
    private lateinit var alarms: MutableList<AlarmItem>
    private lateinit var adapter: AlarmAdapter
    private lateinit var tvNextAlarm: TextView
    private lateinit var btnOverlayPerm: Button

    private val notifPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        prefs = AlarmPrefs(this)
        requestNotificationPermissionIfNeeded()

        tvNextAlarm = findViewById(R.id.tvNextAlarmBanner)
        btnOverlayPerm = findViewById(R.id.btnOverlayPermission)
        btnOverlayPerm.setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }

        findViewById<Button>(R.id.btnOpenSettings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }

        alarms = prefs.getAlarms()
        val rv: RecyclerView = findViewById(R.id.rvAlarms)
        rv.layoutManager = LinearLayoutManager(this)
        adapter = AlarmAdapter(
            items = alarms,
            onToggle = { item, enabled ->
                item.enabled = enabled
                prefs.saveAlarms(alarms)
                AlarmScheduler.scheduleAlarm(this, item)
                updateNextAlarmBanner()
            },
            onEdit = { item -> showAlarmDialog(item) },
            onDelete = { item ->
                AlarmScheduler.cancelAlarm(this, item.id)
                alarms.remove(item)
                prefs.saveAlarms(alarms)
                adapter.notifyDataSetChanged()
                updateNextAlarmBanner()
            },
            onTest = { item ->
                AlarmScheduler.triggerNow(this, item.missionType, item.label)
            }
        )
        rv.adapter = adapter

        findViewById<FloatingActionButton>(R.id.fabAddAlarm).setOnClickListener {
            showAlarmDialog(null)
        }

        updateNextAlarmBanner()
    }

    override fun onResume() {
        super.onResume()
        alarms.clear()
        alarms.addAll(prefs.getAlarms())
        adapter.notifyDataSetChanged()
        updateNextAlarmBanner()
        updateOverlayButton()
    }

    private fun updateOverlayButton() {
        btnOverlayPerm.text = if (Settings.canDrawOverlays(this)) {
            "الظهور فوق التطبيقات: مفعّل ✓"
        } else {
            "تفعيل الظهور برا التطبيق (اضغط هنا)"
        }
    }

    private fun updateNextAlarmBanner() {
        val next = alarms.filter { it.enabled }.minByOrNull { AlarmScheduler.computeNextTriggerMillis(it) }
        if (next == null) {
            tvNextAlarm.text = "لا توجد منبهات مفعّلة حالياً"
        } else {
            val diffMin = ((AlarmScheduler.computeNextTriggerMillis(next) - System.currentTimeMillis()) / 60000L).coerceAtLeast(0)
            val hrs = diffMin / 60
            val mins = diffMin % 60
            tvNextAlarm.text = String.format("المنبه القادم (%02d:%02d) بعد %d س و %d د", next.hour, next.minute, hrs, mins)
        }
    }

    private fun showAlarmDialog(existing: AlarmItem?) {
        val view = layoutInflater.inflate(R.layout.dialog_edit_alarm, null)
        val tp: TimePicker = view.findViewById(R.id.dialogTimePicker)
        tp.setIs24HourView(true)
        val etLabel: EditText = view.findViewById(R.id.dialogEtLabel)
        val spinnerMission: Spinner = view.findViewById(R.id.dialogSpinnerMission)
        spinnerMission.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, MissionType.values().map { it.labelAr })

        val dayChecks = mapOf(
            Calendar.SATURDAY to view.findViewById<CheckBox>(R.id.cbSat),
            Calendar.SUNDAY to view.findViewById<CheckBox>(R.id.cbSun),
            Calendar.MONDAY to view.findViewById<CheckBox>(R.id.cbMon),
            Calendar.TUESDAY to view.findViewById<CheckBox>(R.id.cbTue),
            Calendar.WEDNESDAY to view.findViewById<CheckBox>(R.id.cbWed),
            Calendar.THURSDAY to view.findViewById<CheckBox>(R.id.cbThu),
            Calendar.FRIDAY to view.findViewById<CheckBox>(R.id.cbFri)
        )

        if (existing != null) {
            tp.hour = existing.hour
            tp.minute = existing.minute
            etLabel.setText(existing.label)
            spinnerMission.setSelection(existing.missionType.ordinal)
            dayChecks.forEach { (day, cb) -> cb.isChecked = existing.daysOfWeek.contains(day) }
        } else {
            etLabel.setText("منبه جديد")
        }

        AlertDialog.Builder(this)
            .setTitle(if (existing == null) "إضافة منبه جديد" else "تعديل المنبه")
            .setView(view)
            .setPositiveButton("حفظ") { _, _ ->
                val selectedDays = dayChecks.filter { it.value.isChecked }.keys.toMutableSet()
                val mission = MissionType.values()[spinnerMission.selectedItemPosition]
                val label = etLabel.text.toString().trim().ifEmpty { "منبه" }

                if (existing != null) {
                    existing.hour = tp.hour
                    existing.minute = tp.minute
                    existing.label = label
                    existing.missionType = mission
                    existing.daysOfWeek = selectedDays
                    existing.enabled = true
                    AlarmScheduler.scheduleAlarm(this, existing)
                } else {
                    val newId = (alarms.maxOfOrNull { it.id } ?: 100) + 1
                    val newItem = AlarmItem(newId, tp.hour, tp.minute, label, true, selectedDays, mission)
                    alarms.add(newItem)
                    AlarmScheduler.scheduleAlarm(this, newItem)
                }
                prefs.saveAlarms(alarms)
                adapter.notifyDataSetChanged()
                updateNextAlarmBanner()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}

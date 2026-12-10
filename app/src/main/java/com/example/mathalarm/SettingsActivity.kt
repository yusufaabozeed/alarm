package com.example.mathalarm

import android.content.Intent
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.materialswitch.MaterialSwitch

class SettingsActivity : AppCompatActivity() {

    private lateinit var prefs: AlarmPrefs
    private lateinit var tvAudioStatus: TextView

    private val pickAudioLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            prefs.customAudioUri = uri.toString()
            tvAudioStatus.text = "الصوت: ملف مخصص من الموبايل ✓"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        prefs = AlarmPrefs(this)

        findViewById<Button>(R.id.btnBackSettings).setOnClickListener { finish() }

        tvAudioStatus = findViewById(R.id.tvAudioStatus)
        tvAudioStatus.text = if (prefs.customAudioUri != null) {
            "الصوت: ملف مخصص من الموبايل ✓"
        } else {
            "الصوت: الافتراضي (أو res/raw/end_of_the_world)"
        }

        findViewById<Button>(R.id.btnPickAudio).setOnClickListener {
            pickAudioLauncher.launch(arrayOf("audio/*"))
        }

        val seekVolume: SeekBar = findViewById(R.id.seekVolume)
        val tvVolumeLabel: TextView = findViewById(R.id.tvVolumeLabel)
        seekVolume.progress = prefs.volumePercent
        tvVolumeLabel.text = "مستوى الصوت: ${prefs.volumePercent}%"
        seekVolume.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                val vol = progress.coerceAtLeast(10)
                prefs.volumePercent = vol
                tvVolumeLabel.text = "مستوى الصوت: $vol%"
            }
            override fun onStartTrackingTouch(sb: SeekBar?) {}
            override fun onStopTrackingTouch(sb: SeekBar?) {}
        })

        val swGradual: MaterialSwitch = findViewById(R.id.swGradualVolume)
        val swLockVol: MaterialSwitch = findViewById(R.id.swLockVolume)
        val swFlash: MaterialSwitch = findViewById(R.id.swFlashlight)
        val swWakeCheck: MaterialSwitch = findViewById(R.id.swWakeCheck)

        swGradual.isChecked = prefs.gradualVolume
        swLockVol.isChecked = prefs.lockVolume
        swFlash.isChecked = prefs.flashEnabled
        swWakeCheck.isChecked = prefs.wakeCheckEnabled

        val spinnerDifficulty: Spinner = findViewById(R.id.spinnerDifficulty)
        spinnerDifficulty.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, MathDifficulty.values().map { it.labelAr })
        spinnerDifficulty.setSelection(prefs.difficulty.ordinal)

        val countOptions = listOf(1, 2, 3, 5)
        val spinnerCount: Spinner = findViewById(R.id.spinnerMathCount)
        spinnerCount.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, countOptions.map { "$it مسائل" })
        spinnerCount.setSelection(countOptions.indexOf(prefs.mathProblemCount).coerceAtLeast(0))

        val shakeOptions = listOf(15, 25, 40, 60)
        val spinnerShake: Spinner = findViewById(R.id.spinnerShakeCount)
        spinnerShake.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, shakeOptions.map { "$it هزة" })
        spinnerShake.setSelection(shakeOptions.indexOf(prefs.shakeTargetCount).coerceAtLeast(0))

        val timeoutOptions = listOf(20, 30, 45, 60)
        val spinnerTimeout: Spinner = findViewById(R.id.spinnerSolveTimeout)
        spinnerTimeout.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, timeoutOptions.map { "$it ثانية" })
        spinnerTimeout.setSelection(timeoutOptions.indexOf(prefs.solveTimeoutSeconds).coerceAtLeast(0))

        val wakeDelayOptions = listOf(60, 180, 300, 600)
        val wakeDelayLabels = listOf("1 دقيقة", "3 دقائق", "5 دقائق (الأساسي)", "10 دقائق")
        val spinnerWakeDelay: Spinner = findViewById(R.id.spinnerWakeDelay)
        spinnerWakeDelay.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, wakeDelayLabels)
        spinnerWakeDelay.setSelection(wakeDelayOptions.indexOf(prefs.wakeCheckDelaySeconds).coerceAtLeast(2))

        findViewById<Button>(R.id.btnSaveSettings).setOnClickListener {
            prefs.gradualVolume = swGradual.isChecked
            prefs.lockVolume = swLockVol.isChecked
            prefs.flashEnabled = swFlash.isChecked
            prefs.wakeCheckEnabled = swWakeCheck.isChecked
            prefs.difficulty = MathDifficulty.values()[spinnerDifficulty.selectedItemPosition]
            prefs.mathProblemCount = countOptions[spinnerCount.selectedItemPosition]
            prefs.shakeTargetCount = shakeOptions[spinnerShake.selectedItemPosition]
            prefs.solveTimeoutSeconds = timeoutOptions[spinnerTimeout.selectedItemPosition]
            prefs.wakeCheckDelaySeconds = wakeDelayOptions[spinnerWakeDelay.selectedItemPosition]
            Toast.makeText(this, "تم حفظ الإعدادات بنجاح ✓", Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}

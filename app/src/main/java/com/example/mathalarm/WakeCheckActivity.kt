package com.example.mathalarm

import android.app.NotificationManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.view.WindowManager
import android.widget.Button
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

class WakeCheckActivity : AppCompatActivity() {

    private var responseTimer: CountDownTimer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupLockScreenFlags()
        setContentView(R.layout.activity_wake_check)

        getSystemService(NotificationManager::class.java).cancel(4042)

        val prefs = AlarmPrefs(this)
        val missionName = intent.getStringExtra(AlarmScheduler.EXTRA_MISSION_TYPE) ?: MissionType.MATH.name
        val label = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه التحدي"
        val missionType = try { MissionType.valueOf(missionName) } catch (_: Exception) { MissionType.MATH }

        val tvTimer: TextView = findViewById(R.id.tvWakeCheckTimer)
        val progress: ProgressBar = findViewById(R.id.progressWakeCheck)
        val btnAwake: Button = findViewById(R.id.btnConfirmAwake)

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {}
        })

        btnAwake.setOnClickListener {
            responseTimer?.cancel()
            finish()
        }

        val totalSec = prefs.wakeCheckResponseSeconds
        progress.max = totalSec
        progress.progress = totalSec

        responseTimer = object : CountDownTimer(totalSec * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = (millisUntilFinished / 1000L).toInt() + 1
                tvTimer.text = "${sec}s"
                progress.progress = sec
            }

            override fun onFinish() {
                AlarmScheduler.triggerNow(this@WakeCheckActivity, missionType, label)
                finish()
            }
        }.start()
    }

    private fun setupLockScreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onDestroy() {
        responseTimer?.cancel()
        super.onDestroy()
    }
}

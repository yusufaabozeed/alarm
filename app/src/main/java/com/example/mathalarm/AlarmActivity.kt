package com.example.mathalarm

import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.CountDownTimer
import android.text.InputType
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import kotlin.math.sqrt

class AlarmActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var prefs: AlarmPrefs
    private lateinit var tvLabel: TextView
    private lateinit var tvMissionProgress: TextView
    private lateinit var tvQuestion: TextView
    private lateinit var tvFeedback: TextView
    private lateinit var tvTimer: TextView
    private lateinit var progressTimer: ProgressBar
    private lateinit var etAnswer: EditText
    private lateinit var btnSubmit: Button
    private lateinit var layoutShake: LinearLayout
    private lateinit var tvShakeCounter: TextView
    private lateinit var progressShake: ProgressBar

    private var missionType: MissionType = MissionType.MATH
    private var alarmLabel: String = "منبه التحدي"
    private var currentProblem: MathProblem? = null
    private var targetTypingCode: String = ""
    private var solvedCount = 0
    private var totalMathRequired = 1
    private var solveTimer: CountDownTimer? = null

    private var sensorManager: SensorManager? = null
    private var shakeCount = 0
    private var targetShakes = 25
    private var lastShakeTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupLockScreenFlags()
        setContentView(R.layout.activity_alarm)

        prefs = AlarmPrefs(this)
        missionType = try {
            MissionType.valueOf(intent.getStringExtra(AlarmScheduler.EXTRA_MISSION_TYPE) ?: MissionType.MATH.name)
        } catch (_: Exception) { MissionType.MATH }
        alarmLabel = intent.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه التحدي"

        tvLabel = findViewById(R.id.tvAlarmLabel)
        tvMissionProgress = findViewById(R.id.tvMissionProgress)
        tvQuestion = findViewById(R.id.tvMathQuestion)
        tvFeedback = findViewById(R.id.tvMathFeedback)
        tvTimer = findViewById(R.id.tvSolveTimer)
        progressTimer = findViewById(R.id.progressSolveTimer)
        etAnswer = findViewById(R.id.etMathAnswer)
        btnSubmit = findViewById(R.id.btnSubmitMath)
        layoutShake = findViewById(R.id.layoutShakeMission)
        tvShakeCounter = findViewById(R.id.tvShakeCounter)
        progressShake = findViewById(R.id.progressShake)

        tvLabel.text = alarmLabel

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                tvFeedback.text = "لازم تخلص التحدي عشان المنبه يقفل!"
            }
        })

        btnSubmit.setOnClickListener { checkTextOrMathAnswer() }
        setupMission()
    }

    private fun setupMission() {
        when (missionType) {
            MissionType.MATH -> {
                totalMathRequired = prefs.mathProblemCount
                solvedCount = 0
                layoutShake.visibility = View.GONE
                etAnswer.visibility = View.VISIBLE
                btnSubmit.visibility = View.VISIBLE
                etAnswer.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_SIGNED
                etAnswer.hint = "اكتب الناتج"
                loadNextMathProblem()
            }
            MissionType.TYPING -> {
                layoutShake.visibility = View.GONE
                etAnswer.visibility = View.VISIBLE
                btnSubmit.visibility = View.VISIBLE
                etAnswer.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_CHARACTERS
                etAnswer.hint = "اكتب الكود زي ما هو"
                targetTypingCode = MathProblemGenerator.generateTypingCode()
                tvMissionProgress.text = "تحدي الكتابة"
                tvQuestion.text = targetTypingCode
                etAnswer.setText("")
                startSolveTimer()
            }
            MissionType.SHAKE -> {
                etAnswer.visibility = View.GONE
                btnSubmit.visibility = View.GONE
                layoutShake.visibility = View.VISIBLE
                targetShakes = prefs.shakeTargetCount
                shakeCount = 0
                tvMissionProgress.text = "تحدي هز الموبايل"
                tvQuestion.text = "هز الموبايل بقوة!"
                progressShake.max = targetShakes
                progressShake.progress = 0
                tvShakeCounter.text = "0 / $targetShakes"
                sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
                sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                    sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
                }
                startSolveTimer()
            }
        }
    }

    private fun loadNextMathProblem() {
        currentProblem = MathProblemGenerator.generate(prefs.difficulty)
        tvMissionProgress.text = "المسألة ${solvedCount + 1} من $totalMathRequired"
        tvQuestion.text = currentProblem?.question
        etAnswer.setText("")
        tvFeedback.text = ""
        startSolveTimer()
    }

    private fun startSolveTimer() {
        solveTimer?.cancel()
        val totalSec = prefs.solveTimeoutSeconds
        progressTimer.max = totalSec
        progressTimer.progress = totalSec

        solveTimer = object : CountDownTimer(totalSec * 1000L, 1000L) {
            override fun onTick(millisUntilFinished: Long) {
                val sec = (millisUntilFinished / 1000L).toInt() + 1
                tvTimer.text = "${sec}s"
                progressTimer.progress = sec
            }
            override fun onFinish() {
                tvFeedback.text = "انتهت المهلة! الصوت مستمر — التحدي اتجدد"
                if (missionType == MissionType.MATH) {
                    solvedCount = 0
                    loadNextMathProblem()
                } else if (missionType == MissionType.TYPING) {
                    targetTypingCode = MathProblemGenerator.generateTypingCode()
                    tvQuestion.text = targetTypingCode
                    etAnswer.setText("")
                    startSolveTimer()
                } else {
                    shakeCount = 0
                    progressShake.progress = 0
                    tvShakeCounter.text = "0 / $targetShakes"
                    startSolveTimer()
                }
            }
        }.start()
    }

    private fun checkTextOrMathAnswer() {
        if (missionType == MissionType.MATH) {
            val input = etAnswer.text.toString().trim().toIntOrNull()
            if (input == null || input != currentProblem?.answer) {
                tvFeedback.text = "إجابة غلط! حاول تاني"
                etAnswer.setText("")
                return
            }
            solvedCount++
            if (solvedCount < totalMathRequired) {
                loadNextMathProblem()
                return
            }
            completeMission()
        } else if (missionType == MissionType.TYPING) {
            val input = etAnswer.text.toString().trim().uppercase()
            if (input != targetTypingCode) {
                tvFeedback.text = "الكود غير مطابق! اكتب $targetTypingCode"
                return
            }
            completeMission()
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null || missionType != MissionType.SHAKE) return
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        val gForce = sqrt((x * x + y * y + z * z).toDouble()) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()
        if (gForce > 2.1 && now - lastShakeTime > 220) {
            lastShakeTime = now
            shakeCount++
            progressShake.progress = shakeCount
            tvShakeCounter.text = "$shakeCount / $targetShakes"
            if (shakeCount >= targetShakes) {
                completeMission()
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun completeMission() {
        solveTimer?.cancel()
        sensorManager?.unregisterListener(this)
        stopService(Intent(this, AlarmService::class.java))
        if (prefs.wakeCheckEnabled) {
            AlarmScheduler.scheduleWakeCheck(this, prefs.wakeCheckDelaySeconds, missionType.name, alarmLabel)
        }
        finish()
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
        solveTimer?.cancel()
        sensorManager?.unregisterListener(this)
        super.onDestroy()
    }
}

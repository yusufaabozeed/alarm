package com.example.mathalarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraManager
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationCompat

class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())
    private var currentRampVol = 0.15f
    private var flashState = false
    private var cameraId: String? = null

    companion object {
        private const val CHANNEL_ID = "math_alarm_pro_channel"
        private const val NOTIF_ID = 4041
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        acquireWakeLock()
        createChannel()

        val mission = intent?.getStringExtra(AlarmScheduler.EXTRA_MISSION_TYPE) ?: MissionType.MATH.name
        val label = intent?.getStringExtra(AlarmScheduler.EXTRA_ALARM_LABEL) ?: "منبه التحدي"

        val fullScreenIntent = Intent(this, AlarmActivity::class.java).apply {
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
            putExtra(AlarmScheduler.EXTRA_MISSION_TYPE, mission)
            putExtra(AlarmScheduler.EXTRA_ALARM_LABEL, label)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            0,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(label)
            .setContentText("أكمل التحدي لإيقاف المنبه")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()

        startForeground(NOTIF_ID, notification)
        if (Settings.canDrawOverlays(this)) {
            startActivity(fullScreenIntent)
        }
        startAlarmAudio()
        startVibration()
        startVolumeGuard()
        startFlashIfEnabled()

        return START_STICKY
    }

    private fun startAlarmAudio() {
        stopAudio()
        val prefs = AlarmPrefs(this)
        val targetVol = prefs.volumePercent / 100f

        val rawResId = resources.getIdentifier("end_of_the_world", "raw", packageName)
        val customUri = prefs.getParsedAudioUri()
        val fallbackUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)

        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            isLooping = true
            try {
                when {
                    customUri != null -> setDataSource(this@AlarmService, customUri)
                    rawResId != 0 -> {
                        val afd = resources.openRawResourceFd(rawResId)
                        setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                        afd.close()
                    }
                    else -> setDataSource(this@AlarmService, fallbackUri)
                }
                prepare()
                if (prefs.gradualVolume) {
                    currentRampVol = 0.1f
                    setVolume(currentRampVol, currentRampVol)
                    startVolumeRamp(targetVol)
                } else {
                    setVolume(targetVol, targetVol)
                }
                start()
            } catch (_: Exception) {
                reset()
                setDataSource(this@AlarmService, fallbackUri)
                prepare()
                setVolume(targetVol, targetVol)
                start()
            }
        }
    }

    private fun startVolumeGuard() {
        val prefs = AlarmPrefs(this)
        if (!prefs.lockVolume) return
        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val desired = ((prefs.volumePercent / 100f) * maxVol).toInt().coerceAtLeast(1)
        handler.post(object : Runnable {
            override fun run() {
                if (mediaPlayer == null) return
                try {
                    if (audioManager.getStreamVolume(AudioManager.STREAM_ALARM) < desired) {
                        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, desired, 0)
                    }
                } catch (_: Exception) {}
                handler.postDelayed(this, 1500)
            }
        })
    }

    private fun startFlashIfEnabled() {
        val prefs = AlarmPrefs(this)
        if (!prefs.flashEnabled) return
        try {
            val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cameraId = cm.cameraIdList.firstOrNull() ?: return
            handler.post(object : Runnable {
                override fun run() {
                    if (mediaPlayer == null) return
                    flashState = !flashState
                    try {
                        cm.setTorchMode(cameraId!!, flashState)
                    } catch (_: Exception) {}
                    handler.postDelayed(this, 450)
                }
            })
        } catch (_: Exception) {}
    }

    private fun startVolumeRamp(target: Float) {
        handler.postDelayed(object : Runnable {
            override fun run() {
                val mp = mediaPlayer ?: return
                if (currentRampVol < target) {
                    currentRampVol = (currentRampVol + 0.08f).coerceAtMost(target)
                    mp.setVolume(currentRampVol, currentRampVol)
                    handler.postDelayed(this, 800)
                }
            }
        }, 800)
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
        val pattern = longArrayOf(0, 600, 400)
        vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
    }

    private fun stopAudio() {
        handler.removeCallbacksAndMessages(null)
        mediaPlayer?.let {
            if (it.isPlaying) it.stop()
            it.release()
        }
        mediaPlayer = null
        vibrator?.cancel()
        try {
            if (flashState && cameraId != null) {
                val cm = getSystemService(Context.CAMERA_SERVICE) as CameraManager
                cm.setTorchMode(cameraId!!, false)
            }
        } catch (_: Exception) {}
        flashState = false
    }

    private fun acquireWakeLock() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "MathAlarm::AlarmWakeLock").apply {
            acquire(15 * 60 * 1000L)
        }
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            "منبه التحدي Pro",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "إشعار المنبه فوق شاشة القفل"
            setSound(null, null)
        }
        manager.createNotificationChannel(channel)
    }

    override fun onDestroy() {
        stopAudio()
        wakeLock?.let { if (it.isHeld) it.release() }
        super.onDestroy()
    }
}

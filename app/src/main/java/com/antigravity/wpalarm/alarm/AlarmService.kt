package com.antigravity.wpalarm.alarm

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.*
import android.util.Log
import androidx.core.app.NotificationCompat
import com.antigravity.wpalarm.WpAlarmApp
import com.antigravity.wpalarm.data.AlarmRepository
import com.antigravity.wpalarm.data.AppDatabase
import com.antigravity.wpalarm.ui.firing.AlarmFiringActivity
import kotlinx.coroutines.*

/**
 * アラーム発火時に起動するForeground Service。
 * アプリが閉じていても・節電モードでも動作する。
 */
class AlarmService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ALARM -> {
                val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
                if (alarmId != -1) startAlarm(alarmId)
            }
            ACTION_STOP_ALARM -> stopAlarm()
            ACTION_SNOOZE -> {
                val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
                if (alarmId != -1) snoozeAlarm(alarmId)
            }
        }
        return START_NOT_STICKY
    }

    private fun startAlarm(alarmId: Int) {
        val repository = AlarmRepository(AppDatabase.getDatabase(applicationContext).alarmDao())

        serviceScope.launch {
            val alarm = withContext(Dispatchers.IO) { repository.getAlarmById(alarmId) }
                ?: run { stopSelf(); return@launch }

            // Foregroundとして起動（通知必須）
            startForeground(NOTIFICATION_ID, buildNotification(alarmId, alarm.label))

            // アラーム音再生
            playAlarmSound(alarm.gradualVolume)

            // バイブレーション
            if (alarm.vibrationEnabled) startVibration()

            // フルスクリーンActivity起動（ロック画面上に表示）
            val activityIntent = Intent(applicationContext, AlarmFiringActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_NO_USER_ACTION
                putExtra(AlarmFiringActivity.EXTRA_ALARM_ID, alarmId)
            }
            startActivity(activityIntent)
        }
    }

    private fun playAlarmSound(gradualVolume: Boolean) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = true
                prepare()

                if (gradualVolume) {
                    setVolume(0.1f, 0.1f)
                    start()
                    // 30秒かけて徐々に最大音量へ
                    val handler = Handler(Looper.getMainLooper())
                    var vol = 0.1f
                    val ramp = object : Runnable {
                        override fun run() {
                            vol = minOf(vol + 0.05f, 1.0f)
                            setVolume(vol, vol)
                            if (vol < 1.0f) handler.postDelayed(this, 1500L)
                        }
                    }
                    handler.postDelayed(ramp, 1500L)
                } else {
                    start()
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "アラーム音の再生に失敗", e)
        }
    }

    private fun startVibration() {
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        val pattern = longArrayOf(0, 600, 400, 600, 400)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern, 0)
        }
    }

    fun stopAlarm() {
        mediaPlayer?.apply { if (isPlaying) stop(); release() }
        mediaPlayer = null
        vibrator?.cancel()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun snoozeAlarm(alarmId: Int) {
        val repository = AlarmRepository(AppDatabase.getDatabase(applicationContext).alarmDao())
        val scheduler = AlarmScheduler(applicationContext)

        serviceScope.launch {
            val alarm = withContext(Dispatchers.IO) { repository.getAlarmById(alarmId) }
            alarm?.let { scheduler.scheduleSnooze(it) }
            stopAlarm()
        }
    }

    private fun buildNotification(alarmId: Int, label: String): Notification {
        val fullScreenIntent = Intent(this, AlarmFiringActivity::class.java).apply {
            putExtra(AlarmFiringActivity.EXTRA_ALARM_ID, alarmId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val fullScreenPi = PendingIntent.getActivity(
            this, alarmId + 1000, fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = ACTION_STOP_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        val stopPi = PendingIntent.getService(
            this, alarmId, stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, WpAlarmApp.CHANNEL_ALARM)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(label.ifBlank { "アラーム" })
            .setContentText("タップして確認")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(android.R.drawable.ic_delete, "停止", stopPi)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
        mediaPlayer?.release()
        vibrator?.cancel()
    }

    companion object {
        private const val TAG = "AlarmService"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_START_ALARM = "com.antigravity.wpalarm.START_ALARM"
        const val ACTION_STOP_ALARM = "com.antigravity.wpalarm.STOP_ALARM"
        const val ACTION_SNOOZE = "com.antigravity.wpalarm.SNOOZE"
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}

package com.antigravity.wpalarm

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.antigravity.wpalarm.data.AlarmRepository
import com.antigravity.wpalarm.data.AppDatabase

class WpAlarmApp : Application() {

    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy { AlarmRepository(database.alarmDao()) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val alarmChannel = NotificationChannel(
                CHANNEL_ALARM,
                "アラーム",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "アラームの通知チャンネル"
                setBypassDnd(true)
                setShowBadge(false)
            }

            manager.createNotificationChannel(alarmChannel)
        }
    }

    companion object {
        const val CHANNEL_ALARM = "alarm_channel"
    }
}

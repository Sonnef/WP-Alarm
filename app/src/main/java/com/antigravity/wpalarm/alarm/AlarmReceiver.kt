package com.antigravity.wpalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_ALARM_FIRED) return
        val alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        if (alarmId == -1) return

        val serviceIntent = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.ACTION_START_ALARM
            putExtra(AlarmService.EXTRA_ALARM_ID, alarmId)
        }
        context.startForegroundService(serviceIntent)
    }

    companion object {
        const val ACTION_ALARM_FIRED = "com.antigravity.wpalarm.ALARM_FIRED"
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}

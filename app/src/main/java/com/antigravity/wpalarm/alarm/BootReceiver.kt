package com.antigravity.wpalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.antigravity.wpalarm.data.AlarmRepository
import com.antigravity.wpalarm.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 端末再起動後にアラームを再スケジュールする。
 * AlarmManagerの予約は再起動でリセットされるため必要。
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val repository = AlarmRepository(AppDatabase.getDatabase(context).alarmDao())
        val scheduler = AlarmScheduler(context)

        CoroutineScope(Dispatchers.IO).launch {
            repository.getEnabledAlarms().forEach { alarm ->
                scheduler.schedule(alarm)
            }
        }
    }
}

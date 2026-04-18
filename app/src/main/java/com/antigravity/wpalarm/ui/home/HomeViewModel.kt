package com.antigravity.wpalarm.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antigravity.wpalarm.WpAlarmApp
import com.antigravity.wpalarm.alarm.AlarmScheduler
import com.antigravity.wpalarm.data.Alarm
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as WpAlarmApp).repository
    private val scheduler = AlarmScheduler(application)

    val alarms: StateFlow<List<Alarm>> = repository.allAlarms
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // 1分ごとにtickしてカウントダウンを再計算
    private val minuteTicker: Flow<Unit> = flow {
        while (true) { emit(Unit); delay(60_000L) }
    }

    val nextAlarmText: StateFlow<String?> = combine(alarms, minuteTicker) { list, _ ->
        computeNextAlarmText(list)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun computeNextAlarmText(alarms: List<Alarm>): String? {
        val enabled = alarms.filter { it.isEnabled }
        if (enabled.isEmpty()) return null

        val now = System.currentTimeMillis()
        val nextMs = enabled.minOfOrNull { getNextTriggerMillis(it) } ?: return null
        val diffMs = nextMs - now
        if (diffMs <= 0) return null

        val hours = (diffMs / 3_600_000).toInt()
        val minutes = ((diffMs % 3_600_000) / 60_000).toInt()

        val nextAlarm = enabled.minByOrNull { getNextTriggerMillis(it) }
        val timeStr = nextAlarm?.timeString() ?: ""

        return when {
            hours == 0 && minutes == 0 -> "まもなく鳴ります ($timeStr)"
            hours == 0 -> "${minutes}分後に鳴ります ($timeStr)"
            minutes == 0 -> "${hours}時間後に鳴ります ($timeStr)"
            else -> "${hours}時間${minutes}分後に鳴ります ($timeStr)"
        }
    }

    private fun getNextTriggerMillis(alarm: Alarm): Long {
        val now = Calendar.getInstance()
        val repeatDays = alarm.repeatDaysList()

        if (repeatDays.isEmpty()) {
            val t = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            if (t <= now) t.add(Calendar.DAY_OF_MONTH, 1)
            return t.timeInMillis
        }

        for (d in 0..7) {
            val c = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, d)
            }
            val calDay = c.get(Calendar.DAY_OF_WEEK)
            val ourDay = if (calDay == Calendar.SUNDAY) 7 else calDay - 1
            if (ourDay in repeatDays && c > now) return c.timeInMillis
        }
        return Long.MAX_VALUE
    }

    fun toggleAlarm(alarm: Alarm, enabled: Boolean) {
        viewModelScope.launch {
            repository.setAlarmEnabled(alarm.id, enabled)
            val updated = alarm.copy(isEnabled = enabled)
            if (enabled) scheduler.schedule(updated) else scheduler.cancel(updated)
        }
    }

    fun deleteAlarm(alarm: Alarm) {
        viewModelScope.launch {
            scheduler.cancel(alarm)
            repository.deleteAlarm(alarm)
        }
    }
}

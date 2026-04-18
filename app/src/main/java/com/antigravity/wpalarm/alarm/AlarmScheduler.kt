package com.antigravity.wpalarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.antigravity.wpalarm.data.Alarm
import java.util.Calendar

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun schedule(alarm: Alarm) {
        if (!alarm.isEnabled) return
        val triggerTime = getNextTriggerTime(alarm)
        val pendingIntent = createPendingIntent(alarm)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return // 正確なアラームの権限がない場合はスキップ
        }
        alarmManager.setAlarmClock(
            AlarmManager.AlarmClockInfo(triggerTime, pendingIntent),
            pendingIntent
        )
    }

    fun cancel(alarm: Alarm) {
        alarmManager.cancel(createPendingIntent(alarm))
    }

    fun scheduleSnooze(alarm: Alarm) {
        if (!alarm.snoozeEnabled) return
        val triggerTime = System.currentTimeMillis() + alarm.snoozeIntervalMinutes * 60_000L
        val pendingIntent = createPendingIntent(alarm)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            return
        }
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent
        )
    }

    private fun createPendingIntent(alarm: Alarm): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_ALARM_FIRED
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
        }
        return PendingIntent.getBroadcast(
            context,
            alarm.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun getNextTriggerTime(alarm: Alarm): Long {
        val now = Calendar.getInstance()
        val repeatDays = alarm.repeatDaysList()

        if (repeatDays.isEmpty()) {
            // 1回限り: 今日の指定時刻が過ぎていたら翌日
            val target = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (target <= now) target.add(Calendar.DAY_OF_MONTH, 1)
            return target.timeInMillis
        }

        // 繰り返し: 次の一致する曜日を探す
        for (daysAhead in 0..7) {
            val candidate = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, alarm.hour)
                set(Calendar.MINUTE, alarm.minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_MONTH, daysAhead)
            }
            // Calendar: SUNDAY=1, MONDAY=2...SATURDAY=7 → 1=月...7=日 に変換
            val calDay = candidate.get(Calendar.DAY_OF_WEEK)
            val ourDay = if (calDay == Calendar.SUNDAY) 7 else calDay - 1
            if (ourDay in repeatDays && candidate > now) {
                return candidate.timeInMillis
            }
        }

        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, alarm.hour)
            set(Calendar.MINUTE, alarm.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 1)
        }.timeInMillis
    }
}

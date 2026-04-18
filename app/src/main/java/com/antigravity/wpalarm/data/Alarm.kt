package com.antigravity.wpalarm.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alarms")
data class Alarm(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val hour: Int,
    val minute: Int,
    val label: String = "",
    val isEnabled: Boolean = true,
    // カンマ区切りの曜日番号: 1=月, 2=火, 3=水, 4=木, 5=金, 6=土, 7=日
    // 空文字列 = 繰り返しなし（1回限り）
    val repeatDays: String = "",
    val snoozeEnabled: Boolean = true,
    val snoozeIntervalMinutes: Int = 5,
    val message: String = "",
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    // メッセージ再生中に画面を閉じさせない
    val forcedListening: Boolean = false,
    // 読み上げ後に「やります！」ボタンを要求
    val requireConfirmation: Boolean = true,
    val gradualVolume: Boolean = false,
    val vibrationEnabled: Boolean = true
) {
    fun timeString(): String = String.format("%02d:%02d", hour, minute)

    fun repeatDaysList(): List<Int> =
        if (repeatDays.isBlank()) emptyList()
        else repeatDays.split(",").mapNotNull { it.trim().toIntOrNull() }

    fun repeatDaysLabel(): String {
        val days = repeatDaysList()
        if (days.isEmpty()) return "繰り返しなし"
        val dayNames = mapOf(1 to "月", 2 to "火", 3 to "水", 4 to "木", 5 to "金", 6 to "土", 7 to "日")
        return when {
            days.size == 7 -> "毎日"
            days == listOf(1, 2, 3, 4, 5) -> "平日"
            days == listOf(6, 7) -> "週末"
            else -> days.mapNotNull { dayNames[it] }.joinToString("・")
        }
    }
}

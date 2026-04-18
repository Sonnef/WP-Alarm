package com.antigravity.wpalarm.ui.edit

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antigravity.wpalarm.WpAlarmApp
import com.antigravity.wpalarm.alarm.AlarmScheduler
import com.antigravity.wpalarm.data.Alarm
import com.antigravity.wpalarm.tts.TtsManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

data class EditUiState(
    val hour: Int = 7,
    val minute: Int = 0,
    val label: String = "",
    val repeatDays: Set<Int> = emptySet(),
    val snoozeEnabled: Boolean = true,
    val snoozeIntervalMinutes: Int = 5,
    val message: String = "",
    val ttsSpeed: Float = 1.0f,
    val ttsPitch: Float = 1.0f,
    val forcedListening: Boolean = false,
    val requireConfirmation: Boolean = true,
    val gradualVolume: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    // 保存後に表示するSnackbar文言 e.g. "⏰ 7時間32分後に鳴ります"
    val savedMessage: String? = null,
    // TTS試し読み中かどうか
    val isPreviewPlaying: Boolean = false
)

class AlarmEditViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as WpAlarmApp).repository
    private val scheduler = AlarmScheduler(application)
    val ttsManager = TtsManager(application)

    private val _uiState = MutableStateFlow(EditUiState())
    val uiState: StateFlow<EditUiState> = _uiState.asStateFlow()

    private var editingAlarmId: Int = -1

    fun loadAlarm(alarmId: Int) {
        if (alarmId == -1) {
            val cal = Calendar.getInstance().apply { add(Calendar.HOUR_OF_DAY, 1) }
            _uiState.value = EditUiState(
                hour = cal.get(Calendar.HOUR_OF_DAY),
                minute = cal.get(Calendar.MINUTE)
            )
            return
        }
        editingAlarmId = alarmId
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            val alarm = repository.getAlarmById(alarmId) ?: return@launch
            _uiState.value = EditUiState(
                hour = alarm.hour,
                minute = alarm.minute,
                label = alarm.label,
                repeatDays = alarm.repeatDaysList().toSet(),
                snoozeEnabled = alarm.snoozeEnabled,
                snoozeIntervalMinutes = alarm.snoozeIntervalMinutes,
                message = alarm.message,
                ttsSpeed = alarm.ttsSpeed,
                ttsPitch = alarm.ttsPitch,
                forcedListening = alarm.forcedListening,
                requireConfirmation = alarm.requireConfirmation,
                gradualVolume = alarm.gradualVolume,
                vibrationEnabled = alarm.vibrationEnabled,
                isLoading = false
            )
        }
    }

    fun update(block: EditUiState.() -> EditUiState) {
        _uiState.value = _uiState.value.block()
    }

    fun toggleRepeatDay(day: Int) {
        val days = _uiState.value.repeatDays.toMutableSet()
        if (day in days) days.remove(day) else days.add(day)
        _uiState.value = _uiState.value.copy(repeatDays = days)
    }

    /** 寝る前にメッセージを試し読みする */
    fun previewTts() {
        val s = _uiState.value
        val text = s.message.ifBlank { "メッセージを入力してください" }
        _uiState.value = s.copy(isPreviewPlaying = true)
        ttsManager.speak(
            text = text,
            speed = s.ttsSpeed,
            pitch = s.ttsPitch
        ) {
            _uiState.value = _uiState.value.copy(isPreviewPlaying = false)
        }
    }

    fun stopPreview() {
        ttsManager.stop()
        _uiState.value = _uiState.value.copy(isPreviewPlaying = false)
    }

    fun save() {
        val s = _uiState.value
        viewModelScope.launch {
            val alarm = Alarm(
                id = if (editingAlarmId == -1) 0 else editingAlarmId,
                hour = s.hour,
                minute = s.minute,
                label = s.label,
                isEnabled = true,
                repeatDays = s.repeatDays.sorted().joinToString(","),
                snoozeEnabled = s.snoozeEnabled,
                snoozeIntervalMinutes = s.snoozeIntervalMinutes,
                message = s.message,
                ttsSpeed = s.ttsSpeed,
                ttsPitch = s.ttsPitch,
                forcedListening = s.forcedListening,
                requireConfirmation = s.requireConfirmation,
                gradualVolume = s.gradualVolume,
                vibrationEnabled = s.vibrationEnabled
            )
            val savedId = if (editingAlarmId == -1) {
                repository.insertAlarm(alarm).toInt()
            } else {
                repository.updateAlarm(alarm); editingAlarmId
            }
            scheduler.schedule(alarm.copy(id = savedId))

            val untilText = computeTimeUntilText(s.hour, s.minute)
            _uiState.value = _uiState.value.copy(
                isSaved = true,
                savedMessage = "⏰ $untilText"
            )
        }
    }

    fun clearSavedMessage() {
        _uiState.value = _uiState.value.copy(savedMessage = null)
    }

    private fun computeTimeUntilText(hour: Int, minute: Int): String {
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        if (target <= now) target.add(Calendar.DAY_OF_MONTH, 1)
        val diffMs = target.timeInMillis - now.timeInMillis
        val h = (diffMs / 3_600_000).toInt()
        val m = ((diffMs % 3_600_000) / 60_000).toInt()
        return when {
            h == 0 -> "${m}分後に鳴ります"
            m == 0 -> "${h}時間後に鳴ります"
            else -> "${h}時間${m}分後に鳴ります"
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
    }
}

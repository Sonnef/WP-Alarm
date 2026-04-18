package com.antigravity.wpalarm.ui.firing

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.antigravity.wpalarm.WpAlarmApp
import com.antigravity.wpalarm.data.Alarm
import com.antigravity.wpalarm.tts.TtsManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

enum class FiringPhase {
    RINGING,        // アラーム音鳴動中
    TTS_PLAYING,    // メッセージ読み上げ中
    CONFIRM,        // 「やります！」確認待ち
    DONE            // 完了（Activityを閉じる）
}

data class FiringUiState(
    val alarm: Alarm? = null,
    val phase: FiringPhase = FiringPhase.RINGING,
    val confirmCountdown: Int = 30,
    val snoozeCount: Int = 0,       // スヌーズした回数
    val isSnoozed: Boolean = false
)

class AlarmFiringViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = (application as WpAlarmApp).repository
    val ttsManager = TtsManager(application)

    private val _uiState = MutableStateFlow(FiringUiState())
    val uiState: StateFlow<FiringUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null
    private var snoozeCount = 0

    fun loadAlarm(alarmId: Int) {
        viewModelScope.launch {
            val alarm = repository.getAlarmById(alarmId) ?: return@launch
            _uiState.value = _uiState.value.copy(alarm = alarm)
        }
    }

    /**
     * 「止める」タップ後:
     * TTS冒頭に「おはよう！今は◯時◯分です。」を付与して読み上げ
     */
    fun onStopAlarm() {
        val alarm = _uiState.value.alarm ?: return
        _uiState.value = _uiState.value.copy(phase = FiringPhase.TTS_PLAYING)

        val cal = Calendar.getInstance()
        val timeGreeting = String.format(
            "おはよう！今は%d時%d分です。",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE)
        )
        val fullText = if (alarm.message.isNotBlank()) {
            "$timeGreeting ${alarm.message}"
        } else {
            "${timeGreeting}今日も全力でいこう！"
        }

        ttsManager.speak(
            text = fullText,
            speed = alarm.ttsSpeed,
            pitch = alarm.ttsPitch
        ) {
            if (alarm.requireConfirmation) {
                _uiState.value = _uiState.value.copy(phase = FiringPhase.CONFIRM)
                startConfirmCountdown()
            } else {
                _uiState.value = _uiState.value.copy(phase = FiringPhase.DONE)
            }
        }
    }

    fun onConfirm() {
        countdownJob?.cancel()
        _uiState.value = _uiState.value.copy(phase = FiringPhase.DONE, isSnoozed = false)
    }

    private fun startConfirmCountdown() {
        val alarm = _uiState.value.alarm ?: return
        countdownJob = viewModelScope.launch {
            for (remaining in 30 downTo 0) {
                _uiState.value = _uiState.value.copy(confirmCountdown = remaining)
                delay(1000L)
            }
            // タイムアウト → スヌーズ
            snoozeCount++
            _uiState.value = _uiState.value.copy(
                isSnoozed = alarm.snoozeEnabled,
                snoozeCount = snoozeCount,
                phase = FiringPhase.DONE
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        ttsManager.shutdown()
        countdownJob?.cancel()
    }
}

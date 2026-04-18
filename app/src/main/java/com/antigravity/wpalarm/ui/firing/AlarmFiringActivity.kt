package com.antigravity.wpalarm.ui.firing

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import com.antigravity.wpalarm.alarm.AlarmService
import com.antigravity.wpalarm.ui.theme.WPAlarmTheme
import kotlinx.coroutines.launch

/**
 * アラーム発火時に表示されるフルスクリーンActivity。
 * ロック画面の上に表示される。
 * AndroidManifest.xmlで showWhenLocked=true, turnScreenOn=true を設定済み。
 */
class AlarmFiringActivity : ComponentActivity() {

    private val viewModel: AlarmFiringViewModel by viewModels()
    private var alarmId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // 画面をロック画面の上に表示・スリープ解除
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
        )

        alarmId = intent.getIntExtra(EXTRA_ALARM_ID, -1)
        viewModel.loadAlarm(alarmId)

        // フェーズがDONEになったらActivityを閉じる
        lifecycleScope.launch {
            viewModel.uiState.collect { state ->
                if (state.phase == FiringPhase.DONE) {
                    if (state.isSnoozed) {
                        // スヌーズ: AlarmServiceに通知
                        sendToService(AlarmService.ACTION_SNOOZE)
                    } else {
                        // 完全終了: AlarmServiceを停止
                        sendToService(AlarmService.ACTION_STOP_ALARM)
                    }
                    finish()
                }
            }
        }

        setContent {
            WPAlarmTheme {
                val uiState by viewModel.uiState.collectAsState()

                AlarmFiringScreen(
                    uiState = uiState,
                    onStopAlarm = {
                        // まずAlarmServiceのアラーム音を止める
                        sendToService(AlarmService.ACTION_STOP_ALARM)
                        // TTSフェーズへ（ViewModelが担当）
                        viewModel.onStopAlarm()
                    },
                    onConfirm = viewModel::onConfirm
                )
            }
        }
    }

    override fun onBackPressed() {
        val state = viewModel.uiState.value
        // 強制リスニング中はバックキーを無効化
        if (state.phase == FiringPhase.TTS_PLAYING && state.alarm?.forcedListening == true) {
            return
        }
        super.onBackPressed()
    }

    private fun sendToService(action: String) {
        val intent = Intent(this, AlarmService::class.java).apply {
            this.action = action
            putExtra(AlarmService.EXTRA_ALARM_ID, alarmId)
        }
        startService(intent)
    }

    companion object {
        const val EXTRA_ALARM_ID = "alarm_id"
    }
}

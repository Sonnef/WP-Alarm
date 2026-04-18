package com.antigravity.wpalarm.ui.edit

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antigravity.wpalarm.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditScreen(
    alarmId: Int,
    onBack: () -> Unit,
    viewModel: AlarmEditViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(alarmId) { viewModel.loadAlarm(alarmId) }

    // 保存後: Snackbarを表示してから戻る
    LaunchedEffect(state.savedMessage) {
        state.savedMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSavedMessage()
            onBack()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(if (alarmId == -1) "新しいアラーム" else "アラームを編集") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, "戻る")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.save() }) {
                        Icon(Icons.Default.Check, "保存", tint = AccentGold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DeepNavy)
            )
        },
        containerColor = DeepNavy
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- 時刻 ---
            SectionCard(title = "時刻") {
                TimePickerRow(
                    hour = state.hour,
                    minute = state.minute,
                    onHourChange = { viewModel.update { copy(hour = it) } },
                    onMinuteChange = { viewModel.update { copy(minute = it) } }
                )
            }

            // --- ラベル ---
            SectionCard(title = "ラベル（任意）") {
                OutlinedTextField(
                    value = state.label,
                    onValueChange = { viewModel.update { copy(label = it.take(30)) } },
                    placeholder = { Text("例：朝のランニング", color = TextSecondary) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    colors = outlinedTextFieldColors()
                )
            }

            // --- 繰り返し ---
            SectionCard(title = "繰り返し") {
                RepeatDaysSelector(
                    selectedDays = state.repeatDays,
                    onToggle = { viewModel.toggleRepeatDay(it) }
                )
            }

            // --- 起床メッセージ（核心） ---
            SectionCard(title = "起床メッセージ ✦") {
                Text(
                    "アラームを止めた直後に読み上げます。就寝前に入力してください。",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 18.sp
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.message,
                    onValueChange = { if (it.length <= 200) viewModel.update { copy(message = it) } },
                    placeholder = {
                        Text(
                            "例：今日は公園で20分ランニング。終わった後のシャワーは最高だぞ！",
                            color = TextSecondary,
                            fontSize = 13.sp
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6,
                    supportingText = {
                        Text(
                            "${state.message.length}/200",
                            color = if (state.message.length > 180) ErrorRed else TextSecondary
                        )
                    },
                    colors = outlinedTextFieldColors()
                )

                Spacer(Modifier.height(10.dp))

                // TTS試し読みボタン
                Button(
                    onClick = {
                        if (state.isPreviewPlaying) viewModel.stopPreview()
                        else viewModel.previewTts()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (state.isPreviewPlaying) ErrorRed
                        else AccentGold.copy(alpha = 0.15f),
                        contentColor = if (state.isPreviewPlaying) Color.White else AccentGold
                    )
                ) {
                    Icon(
                        imageVector = if (state.isPreviewPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (state.isPreviewPlaying) "停止" else "試し読み（寝る前に確認）",
                        fontSize = 14.sp
                    )
                }

                Spacer(Modifier.height(12.dp))

                // テンプレート
                Text("定型文テンプレート", fontSize = 12.sp, color = TextSecondary)
                Spacer(Modifier.height(4.dp))
                val templates = listOf(
                    "今日の自分を信じろ！昨夜の決意を思い出せ。",
                    "起きた瞬間が一番きつい。立ち上がれば後は楽だ。",
                    "未来の自分が感謝するために、今動け！",
                    "今日という日は二度と来ない。さあ始めよう。"
                )
                templates.forEach { template ->
                    OutlinedButton(
                        onClick = { viewModel.update { copy(message = template) } },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentGold),
                        border = ButtonDefaults.outlinedButtonBorder.copy(
                            brush = androidx.compose.ui.graphics.SolidColor(AccentGold.copy(alpha = 0.3f))
                        )
                    ) {
                        Text(template, fontSize = 12.sp, modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            // --- TTS設定 ---
            SectionCard(title = "読み上げ設定") {
                SliderRow(
                    label = "速さ",
                    value = state.ttsSpeed,
                    range = 0.5f..2.0f,
                    onValueChange = { viewModel.update { copy(ttsSpeed = it) } },
                    displayValue = String.format("%.1f", state.ttsSpeed)
                )
                Spacer(Modifier.height(4.dp))
                SliderRow(
                    label = "音程",
                    value = state.ttsPitch,
                    range = 0.5f..2.0f,
                    onValueChange = { viewModel.update { copy(ttsPitch = it) } },
                    displayValue = String.format("%.1f", state.ttsPitch)
                )
            }

            // --- 二度寝防止 ---
            SectionCard(title = "二度寝防止") {
                SwitchRow(
                    label = "強制リスニング",
                    description = "読み上げ中はバックキー無効",
                    checked = state.forcedListening,
                    onCheckedChange = { viewModel.update { copy(forcedListening = it) } }
                )
                SwitchRow(
                    label = "「やります！」確認",
                    description = "押さないとスヌーズに戻る",
                    checked = state.requireConfirmation,
                    onCheckedChange = { viewModel.update { copy(requireConfirmation = it) } }
                )
            }

            // --- アラーム設定 ---
            SectionCard(title = "アラーム設定") {
                SwitchRow(
                    label = "スヌーズ",
                    checked = state.snoozeEnabled,
                    onCheckedChange = { viewModel.update { copy(snoozeEnabled = it) } }
                )
                AnimatedVisibility(visible = state.snoozeEnabled) {
                    SliderRow(
                        label = "間隔",
                        value = state.snoozeIntervalMinutes.toFloat(),
                        range = 1f..30f,
                        steps = 28,
                        onValueChange = { viewModel.update { copy(snoozeIntervalMinutes = it.toInt()) } },
                        displayValue = "${state.snoozeIntervalMinutes}分"
                    )
                }
                SwitchRow(
                    label = "徐々に音量UP",
                    checked = state.gradualVolume,
                    onCheckedChange = { viewModel.update { copy(gradualVolume = it) } }
                )
                SwitchRow(
                    label = "バイブレーション",
                    checked = state.vibrationEnabled,
                    onCheckedChange = { viewModel.update { copy(vibrationEnabled = it) } }
                )
            }

            Spacer(Modifier.height(80.dp))
        }
    }
}

@Composable
private fun outlinedTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = AccentGold,
    unfocusedBorderColor = TextSecondary.copy(alpha = 0.4f),
    focusedTextColor = OnSurfaceDark,
    unfocusedTextColor = OnSurfaceDark,
    cursorColor = AccentGold
)

@Composable
private fun SectionCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                title,
                fontSize = 11.sp,
                color = AccentGold,
                letterSpacing = 1.sp,
                modifier = Modifier.padding(bottom = 12.dp)
            )
            content()
        }
    }
}

@Composable
private fun TimePickerRow(
    hour: Int, minute: Int,
    onHourChange: (Int) -> Unit, onMinuteChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        NumberPicker(value = hour, range = 0..23, label = "時", onValueChange = onHourChange)
        Text(":", fontSize = 52.sp, color = AccentGold, modifier = Modifier.padding(horizontal = 12.dp))
        NumberPicker(value = minute, range = 0..59, label = "分", onValueChange = onMinuteChange)
    }
}

@Composable
private fun NumberPicker(value: Int, range: IntRange, label: String, onValueChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = { onValueChange(if (value >= range.last) range.first else value + 1) }) {
            Text("▲", fontSize = 18.sp, color = AccentGold)
        }
        Text(String.format("%02d", value), fontSize = 52.sp, color = AccentGold, fontWeight = FontWeight.Thin)
        IconButton(onClick = { onValueChange(if (value <= range.first) range.last else value - 1) }) {
            Text("▼", fontSize = 18.sp, color = AccentGold)
        }
        Text(label, fontSize = 11.sp, color = TextSecondary)
    }
}


@Composable
private fun RepeatDaysSelector(selectedDays: Set<Int>, onToggle: (Int) -> Unit) {
    val dayLabels = listOf(1 to "月", 2 to "火", 3 to "水", 4 to "木", 5 to "金", 6 to "土", 7 to "日")
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        dayLabels.forEach { (day, label) ->
            FilterChip(
                selected = day in selectedDays,
                onClick = { onToggle(day) },
                label = { Text(label, fontSize = 13.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = AccentGold,
                    selectedLabelColor = DeepNavy,
                    containerColor = SurfaceDark,
                    labelColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun SliderRow(
    label: String, value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    displayValue: String, steps: Int = 0
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.width(48.dp), fontSize = 13.sp, color = OnSurfaceDark)
        Slider(
            value = value, onValueChange = onValueChange, valueRange = range, steps = steps,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = AccentGold, activeTrackColor = AccentGold)
        )
        Text(displayValue, modifier = Modifier.width(44.dp), fontSize = 13.sp, color = AccentGold)
    }
}

@Composable
private fun SwitchRow(label: String, description: String = "", checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, fontSize = 14.sp, color = OnSurfaceDark)
            if (description.isNotBlank()) Text(description, fontSize = 11.sp, color = TextSecondary)
        }
        Switch(
            checked = checked, onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DeepNavy, checkedTrackColor = AccentGold
            )
        )
    }
}

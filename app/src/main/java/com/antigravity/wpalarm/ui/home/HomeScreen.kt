package com.antigravity.wpalarm.ui.home

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.antigravity.wpalarm.data.Alarm
import com.antigravity.wpalarm.ui.theme.*

@Composable
fun HomeScreen(
    onAddAlarm: () -> Unit,
    onEditAlarm: (Int) -> Unit,
    viewModel: HomeViewModel = viewModel()
) {
    val alarms by viewModel.alarms.collectAsStateWithLifecycle()
    val nextAlarmText by viewModel.nextAlarmText.collectAsStateWithLifecycle()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddAlarm,
                containerColor = AccentGold,
                contentColor = DeepNavy
            ) {
                Icon(Icons.Default.Add, contentDescription = "アラームを追加")
            }
        },
        containerColor = DeepNavy
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 次のアラームまでのカウントダウン
            NextAlarmBanner(text = nextAlarmText)

            if (alarms.isEmpty()) {
                EmptyState(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 8.dp)
                ) {
                    items(alarms, key = { it.id }) { alarm ->
                        SwipeToDeleteAlarmItem(
                            alarm = alarm,
                            onToggle = { viewModel.toggleAlarm(alarm, it) },
                            onEdit = { onEditAlarm(alarm.id) },
                            onDelete = { viewModel.deleteAlarm(alarm) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NextAlarmBanner(text: String?) {
    AnimatedVisibility(
        visible = text != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            AccentGold.copy(alpha = 0.15f),
                            AccentGold.copy(alpha = 0.05f)
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⏰", fontSize = 16.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = text ?: "",
                    fontSize = 14.sp,
                    color = AccentGold,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteAlarmItem(
    alarm: Alarm,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                onDelete()
                true
            } else false
        }
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val color by animateColorAsState(
                targetValue = if (dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart)
                    ErrorRed else Color.Transparent,
                label = "swipeBg"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .background(color, shape = MaterialTheme.shapes.medium),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    modifier = Modifier.padding(end = 20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Delete, "削除", tint = Color.White)
                    Spacer(Modifier.width(4.dp))
                    Text("削除", color = Color.White, fontSize = 13.sp)
                }
            }
        }
    ) {
        AlarmCard(
            alarm = alarm,
            onToggle = onToggle,
            onEdit = onEdit
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmCard(
    alarm: Alarm,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit
) {
    val cardAlpha = if (alarm.isEnabled) 1f else 0.45f

    Card(
        onClick = onEdit,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .alpha(cardAlpha),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                // 時刻（大）
                Text(
                    text = alarm.timeString(),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Thin,
                    color = if (alarm.isEnabled) AccentGold else TextSecondary,
                    letterSpacing = (-1).sp,
                    lineHeight = 48.sp
                )

                Spacer(Modifier.height(3.dp))

                // ラベル + 曜日
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (alarm.label.isNotBlank()) {
                        Text(alarm.label, fontSize = 13.sp, color = OnSurfaceDark)
                    }
                    Text(
                        alarm.repeatDaysLabel(),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }

                // メッセージプレビュー
                if (alarm.message.isNotBlank()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = "「${alarm.message.take(35)}${if (alarm.message.length > 35) "…" else ""}」",
                        fontSize = 11.sp,
                        color = AccentGold.copy(alpha = 0.5f),
                        lineHeight = 15.sp
                    )
                }

                // バッジ群
                if (alarm.requireConfirmation || alarm.forcedListening || alarm.snoozeEnabled) {
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (alarm.requireConfirmation) AlarmBadge("やります！")
                        if (alarm.forcedListening) AlarmBadge("強制聴取")
                        if (alarm.snoozeEnabled) AlarmBadge("スヌーズ${alarm.snoozeIntervalMinutes}分")
                    }
                }
            }

            // ON/OFF スイッチ
            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = DeepNavy,
                    checkedTrackColor = AccentGold,
                    uncheckedTrackColor = SurfaceDark,
                    uncheckedBorderColor = TextSecondary
                )
            )
        }
    }
}

@Composable
private fun AlarmBadge(text: String) {
    Surface(
        color = AccentGold.copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.extraSmall
    ) {
        Text(
            text = text,
            fontSize = 10.sp,
            color = AccentGold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("😴", fontSize = 48.sp)
            Text("アラームがありません", color = OnSurfaceDark, fontSize = 16.sp)
            Text(
                "＋ボタンで昨夜の決意をセット",
                color = TextSecondary,
                fontSize = 13.sp
            )
        }
    }
}

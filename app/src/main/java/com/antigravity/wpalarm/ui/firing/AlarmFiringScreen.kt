package com.antigravity.wpalarm.ui.firing

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.wpalarm.data.Alarm
import com.antigravity.wpalarm.ui.theme.*
import java.util.Calendar

@Composable
fun AlarmFiringScreen(
    uiState: FiringUiState,
    onStopAlarm: () -> Unit,
    onConfirm: () -> Unit
) {
    val alarm = uiState.alarm

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF111827), DeepNavy),
                    radius = 1400f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 28.dp)
        ) {
            Spacer(Modifier.height(48.dp))

            // 現在時刻（大）
            LiveClock()

            // ラベル
            if (alarm?.label?.isNotBlank() == true) {
                Spacer(Modifier.height(8.dp))
                Text(
                    alarm.label,
                    fontSize = 16.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 2.sp
                )
            }

            Spacer(Modifier.height(48.dp))

            // フェーズ別コンテンツ
            AnimatedContent(
                targetState = uiState.phase,
                transitionSpec = {
                    (fadeIn(tween(500)) + slideInVertically { it / 4 })
                        .togetherWith(fadeOut(tween(300)))
                },
                label = "phase",
                modifier = Modifier.fillMaxWidth()
            ) { phase ->
                when (phase) {
                    FiringPhase.RINGING -> RingingContent(onStop = onStopAlarm)
                    FiringPhase.TTS_PLAYING -> TtsPlayingContent(alarm = alarm)
                    FiringPhase.CONFIRM -> ConfirmContent(
                        alarm = alarm,
                        countdown = uiState.confirmCountdown,
                        onConfirm = onConfirm
                    )
                    FiringPhase.DONE -> Box(Modifier.height(200.dp))
                }
            }
        }
    }
}

@Composable
private fun LiveClock() {
    var timeStr by remember { mutableStateOf(nowTimeString()) }
    LaunchedEffect(Unit) {
        while (true) {
            timeStr = nowTimeString()
            kotlinx.coroutines.delay(1000L)
        }
    }
    Text(
        text = timeStr,
        fontSize = 88.sp,
        fontWeight = FontWeight.Thin,
        color = AccentGold,
        letterSpacing = (-3).sp,
        lineHeight = 88.sp
    )
}

@Composable
private fun RingingContent(onStop: () -> Unit) {
    val inf = rememberInfiniteTransition(label = "pulse")
    val scale by inf.animateFloat(
        initialValue = 0.93f, targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(900, easing = EaseInOut), RepeatMode.Reverse),
        label = "scale"
    )
    val glow by inf.animateFloat(
        initialValue = 0.6f, targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900, easing = EaseInOut), RepeatMode.Reverse),
        label = "glow"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text("アラームが鳴っています", fontSize = 15.sp, color = TextSecondary)

        Box(contentAlignment = Alignment.Center) {
            // 光輪エフェクト
            Box(
                modifier = Modifier
                    .size(180.dp)
                    .scale(scale * 1.15f)
                    .background(AccentGold.copy(alpha = glow * 0.08f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(170.dp)
                    .scale(scale * 1.05f)
                    .background(AccentGold.copy(alpha = glow * 0.05f), CircleShape)
            )

            // メインボタン
            Button(
                onClick = onStop,
                modifier = Modifier.size(150.dp).scale(scale),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AccentGold,
                    contentColor = DeepNavy
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp)
            ) {
                Text("止める", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }

        Text("タップしてメッセージを聴く", fontSize = 12.sp, color = TextSecondary.copy(alpha = 0.6f))
    }
}

@Composable
private fun TtsPlayingContent(alarm: Alarm?) {
    val inf = rememberInfiniteTransition(label = "wave")

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        // 音声波形アニメーション
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(48.dp)
        ) {
            val barHeights = listOf(20, 36, 28, 44, 32, 40, 24)
            barHeights.forEachIndexed { i, baseHeight ->
                val h by rememberInfiniteTransition(label = "b$i").animateFloat(
                    initialValue = baseHeight * 0.4f,
                    targetValue = baseHeight.toFloat(),
                    animationSpec = infiniteRepeatable(
                        tween(400 + i * 80, easing = EaseInOut),
                        RepeatMode.Reverse
                    ), label = "bh$i"
                )
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .height(h.dp)
                        .background(AccentGold, MaterialTheme.shapes.extraSmall)
                )
            }
        }

        Text(
            "昨夜の決意を読み上げています…",
            fontSize = 14.sp,
            color = TextSecondary
        )

        if (alarm?.message?.isNotBlank() == true) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = alarm.message,
                    modifier = Modifier.padding(18.dp),
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )
            }
        }
    }
}

@Composable
private fun ConfirmContent(alarm: Alarm?, countdown: Int, onConfirm: () -> Unit) {
    val progress = countdown / 30f

    // ボタンの拡大アニメーション（初回のみ）
    val scale = remember { Animatable(0.6f) }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        if (alarm?.message?.isNotBlank() == true) {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.06f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = alarm.message,
                    modifier = Modifier.padding(18.dp),
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.88f),
                    textAlign = TextAlign.Center,
                    lineHeight = 24.sp
                )
            }
        }

        Text("さあ、始めよう！", fontSize = 20.sp, color = Color.White, fontWeight = FontWeight.Medium)

        // 円形カウントダウン + ボタン
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(180.dp)
        ) {
            // 円形プログレス
            Canvas(modifier = Modifier.size(180.dp)) {
                val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                val sweep = progress * 360f
                drawArc(
                    color = SuccessGreen.copy(alpha = 0.2f),
                    startAngle = -90f, sweepAngle = 360f,
                    useCenter = false, style = stroke,
                    topLeft = Offset(stroke.width / 2, stroke.width / 2),
                    size = Size(size.width - stroke.width, size.height - stroke.width)
                )
                drawArc(
                    color = SuccessGreen,
                    startAngle = -90f, sweepAngle = sweep,
                    useCenter = false, style = stroke,
                    topLeft = Offset(stroke.width / 2, stroke.width / 2),
                    size = Size(size.width - stroke.width, size.height - stroke.width)
                )
            }

            // やります！ボタン
            Button(
                onClick = onConfirm,
                modifier = Modifier.size(150.dp).scale(scale.value),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SuccessGreen,
                    contentColor = Color.White
                )
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("やります！", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    if (alarm?.snoozeEnabled == true) {
                        Text("${countdown}秒", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                    }
                }
            }
        }

        if (alarm?.snoozeEnabled == true) {
            Text(
                "タップしなければスヌーズ${alarm.snoozeIntervalMinutes}分後",
                fontSize = 11.sp,
                color = TextSecondary.copy(alpha = 0.6f)
            )
        }
    }
}

private fun nowTimeString(): String {
    val c = Calendar.getInstance()
    return String.format("%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
}

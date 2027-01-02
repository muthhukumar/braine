package com.braine.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.braine.app.data.Settings
import com.braine.app.table.AskCard
import com.braine.app.table.Chip
import com.braine.app.table.CloseButton
import com.braine.app.table.Colors
import com.braine.app.table.LocalTick
import com.braine.app.table.Piece
import com.braine.app.table.Quiet
import com.braine.app.table.Type
import com.braine.app.table.Words
import kotlin.math.roundToInt

private val Felt = Color(0xFF4D0E18)
private val Hole = Color(0xFF360911)
private val FeltText = Color(0xFFE4B9B2)

/** The settings are the things in the game box. */
@Composable
fun BoxScreen(
    settings: Settings,
    versionName: String,
    onChange: ((Settings) -> Settings) -> Unit,
    onReminder: (Boolean) -> Unit,
    onStartOver: () -> Unit,
    onBack: () -> Unit,
    logsBusy: Boolean = false,
    onSaveLogs: () -> Unit = {},
) {
    var asking by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CloseButton("Back to the table", onBack, Modifier.align(Alignment.Start).padding(start = 10.dp, top = 4.dp))
            Column(
                Modifier
                    .weight(1f)
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp)
                    .drawBehind {
                        val r = CornerRadius(16.dp.toPx())
                        drawRoundRect(Color(0x59000000), Offset(0f, 8.dp.toPx()), size, r)
                        drawRoundRect(Colors.back, cornerRadius = r)
                        drawRoundRect(Colors.red, cornerRadius = r, style = Stroke(3.dp.toPx()))
                    }
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Compartment("Cards a day", "Dealt to you every morning", Modifier.weight(1f)) {
                    Row(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        for (n in 1..8) Slot(n, settings.dailyGoal) { onChange { it.copy(dailyGoal = n) } }
                    }
                }
                Row(Modifier.weight(1.25f), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Compartment("Buzz", if (settings.haptics) "On every touch" else "Off", Modifier.weight(1f)) {
                        Peg("Buzz", settings.haptics) { on -> onChange { it.copy(haptics = on) } }
                    }
                    Compartment("Reminder", if (settings.reminderEnabled) "On days you forget" else "Off", Modifier.weight(1f)) {
                        Peg("Reminder", settings.reminderEnabled, onReminder)
                    }
                }
                Compartment(
                    "Remind me at ${hour(settings.reminderHour)}",
                    if (settings.reminderEnabled) "Slide it from 6 AM to 11 PM" else "The reminder is off",
                    Modifier.weight(1f).graphicsLayer { alpha = if (settings.reminderEnabled) 1f else 0.5f },
                ) {
                    HourSlide(settings.reminderHour, settings.reminderEnabled) { h -> onChange { it.copy(reminderHour = h) } }
                }
                Piece(Modifier.fillMaxWidth().height(58.dp), onClick = { asking = true }) {
                    Words("Start over", Type.print(20f), color = Colors.back)
                }
            }
            Quiet(
                if (logsBusy) "Saving game logs…" else "Save game logs",
                onSaveLogs,
                color = if (logsBusy) Colors.pale else Colors.card,
                enabled = !logsBusy,
            )
            Words(
                "Braine $versionName · everything stays on this phone", Type.text(12.5f),
                Modifier.padding(bottom = 14.dp), color = Colors.pale,
            )
        }
        AskCard(
            visible = asking,
            title = "Start over?",
            text = "Your scores, levels, days in a row and game logs are deleted for good.",
            no = "Keep my cards",
            yes = "Delete everything",
            onNo = { asking = false },
            onYes = {
                asking = false
                onStartOver()
            },
        )
    }
}

@Composable
private fun Compartment(title: String, text: String, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Column(
        modifier.fillMaxSize().drawBehind {
            val r = CornerRadius(10.dp.toPx())
            drawRoundRect(Felt, cornerRadius = r)
            drawRoundRect(Brush.verticalGradient(0f to Color(0x80000000), 1f to Color.Transparent, endY = 12.dp.toPx()), cornerRadius = r)
        }.padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Words(title, Type.print(21f), maxLines = 1)
        Words(text, Type.text(12.5f), color = FeltText, maxLines = 1)
        Box(Modifier.weight(1f).fillMaxWidth(), content = content)
    }
}

/** A place for a chip. Tapping one fills every place up to it. */
@Composable
private fun Slot(n: Int, goal: Int, onClick: () -> Unit) {
    val tick = LocalTick.current
    Box(
        Modifier.size(36.dp, 48.dp).clickable(null, null, role = Role.Button) {
            tick()
            onClick()
        }.semantics(mergeDescendants = true) { contentDescription = if (n == 1) "1 card a day" else "$n cards a day" },
        contentAlignment = Alignment.Center,
    ) {
        if (n <= goal) Chip(Colors.red, size = 34.dp, text = if (n == goal) "$n" else null)
        else Canvas(Modifier.size(34.dp)) {
            drawCircle(Hole)
            drawCircle(Color(0x80000000), style = Stroke(1.5.dp.toPx()))
        }
    }
}

/** A brass ball in a track: up is on. */
@Composable
private fun BoxScope.Peg(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val y by animateDpAsState(if (on) 5.dp else 47.dp, tween(170), label = "peg")
    val tick = LocalTick.current
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .size(52.dp, 94.dp)
            .toggleable(on, null, null, role = Role.Switch) {
                tick()
                onChange(it)
            }
            .semantics { contentDescription = label }
            .drawBehind { drawRoundRect(Hole, cornerRadius = CornerRadius(26.dp.toPx())) },
    ) {
        Canvas(Modifier.offset(5.dp, y).size(42.dp)) {
            ball(if (on) Color(0xFFFFE9AD) else Color(0xFFD9D2C4), if (on) Colors.gold else Color(0xFF8F8878), if (on) Colors.goldEdge else Color(0xFF56503F))
        }
    }
}

private fun DrawScope.ball(light: Color, body: Color, edge: Color) {
    drawCircle(Color(0x80000000), center = center + Offset(0f, 4.dp.toPx()))
    drawCircle(Brush.radialGradient(0f to light, 0.55f to body, 1f to edge, center = Offset(size.width * 0.38f, size.height * 0.32f), radius = size.width * 0.75f))
}

/** The hour of the reminder, on a rail with a stop for every hour. */
@Composable
private fun BoxScope.HourSlide(hour: Int, enabled: Boolean, onHour: (Int) -> Unit) {
    val first = 6
    val last = 23
    val now by rememberUpdatedState(hour)
    val tick by rememberUpdatedState(LocalTick.current)
    Canvas(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                contentDescription = "Reminder time"
                stateDescription = hour(hour)
                progressBarRangeInfo = ProgressBarRangeInfo(hour.toFloat(), first.toFloat()..last.toFloat(), last - first - 1)
                setProgress { onHour(it.roundToInt().coerceIn(first, last)); true }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                val ball = 21.dp.toPx()
                fun move(x: Float) {
                    val h = (first + (x - ball) / (size.width - 2 * ball) * (last - first)).roundToInt().coerceIn(first, last)
                    if (h != now) {
                        onHour(h)
                        tick()
                    }
                }
                awaitEachGesture {
                    val down = awaitFirstDown()
                    move(down.position.x)
                    horizontalDrag(down.id) {
                        move(it.position.x)
                        it.consume()
                    }
                }
            },
    ) {
        val r = 21.dp.toPx()
        val rail = 12.dp.toPx()
        drawRoundRect(Hole, Offset(0f, center.y - rail / 2), Size(size.width, rail), CornerRadius(rail / 2))
        for (h in first..last) drawCircle(
            Color(0x40FFFFFF), 1.5.dp.toPx(), Offset(r + (size.width - 2 * r) * (h - first) / (last - first), center.y),
        )
        val x = r + (size.width - 2 * r) * (hour - first) / (last - first)
        val at = Offset(x, center.y)
        drawCircle(Color(0x80000000), r, at + Offset(0f, 4.dp.toPx()))
        drawCircle(Brush.radialGradient(0f to Color.White, 0.55f to Colors.card, 1f to Colors.cardEdge, center = at - Offset(r * 0.25f, r * 0.35f), radius = r * 1.5f), r, at)
    }
}

private fun hour(h: Int): String = when {
    h < 12 -> "$h AM"
    h == 12 -> "12 PM"
    else -> "${h - 12} PM"
}

package com.braine.app.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.braine.app.logic.Clash
import com.braine.app.logic.nextClash
import com.braine.app.table.Colors
import com.braine.app.table.Piece
import com.braine.app.table.Type
import com.braine.app.table.Words
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val REVIEW_MS = 1100L

private enum class Ink(val label: String, val color: Color) {
    RED("RED", Color(0xFFE5484D)),
    BLUE("BLUE", Color(0xFF5B9BF0)),
    GREEN("GREEN", Color(0xFF4FB36F)),
    YELLOW("YELLOW", Color(0xFFF2C438)),
    PURPLE("PURPLE", Color(0xFFA97BE0)),
    ORANGE("ORANGE", Color(0xFFF08A3C)),
}

/** Stroop test with a rule switch (ink vs. word) from level 5. */
@Composable
fun StroopGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var colours by remember { mutableIntStateOf(coloursAt(session.level)) }
    var clash by remember { mutableStateOf<Clash?>(null) }
    var picked by remember { mutableStateOf<Int?>(null) }
    var timeLeft by remember { mutableFloatStateOf(1f) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    var previousByWord by remember { mutableStateOf<Boolean?>(null) }
    var roundStartedAt by remember { mutableStateOf(0L) }
    var answerLogged by remember { mutableStateOf(false) }
    var ruleSwitchCount by remember { mutableIntStateOf(0) }
    val badgeScale = remember { Animatable(1f) }
    val badgeRot = remember { Animatable(0f) }
    val halo = remember { Animatable(1f) }

    LaunchedEffect(round) {
        if (round == 0) session.delayPlay(1300) // time to read the rule before the clock starts
        val level = session.level
        colours = coloursAt(level)
        val next = nextClash(colours, switches = level >= 5, previous = clash)
        val changed = previousByWord != null && previousByWord != next.byWord
        previousByWord = next.byWord
        clash = next
        picked = null
        result = null
        answerLogged = false
        if (changed) ruleSwitchCount++
        val limit = session.t((3600 - level * 140L).coerceAtLeast(1300))
        roundStartedAt = session.activeNow()
        session.event(
            "clash_start",
            mapOf(
                "colours" to colours, "word" to Ink.entries[next.word].label,
                "ink" to Ink.entries[next.ink].label, "byWord" to next.byWord,
                "ruleChanged" to changed, "limitMs" to limit,
            ),
        )
        while (result == null) {
            val elapsed = session.activeNow() - roundStartedAt
            timeLeft = 1f - elapsed.toFloat() / limit
            if (elapsed >= limit) {
                result = false
                if (!answerLogged) {
                    answerLogged = true
                    val targetLabel = clash?.let { Ink.entries[if (it.byWord) it.word else it.ink].label }
                    session.event(
                        "clash_answer",
                        mapOf(
                            "picked" to null, "expected" to targetLabel, "correct" to false,
                            "timedOut" to true, "byWord" to clash?.byWord,
                            "reactionMs" to elapsed,
                        ),
                    )
                }
                session.fail(REVIEW_MS)
                break
            }
            delay(if (session.paused) 100 else 30)
        }
    }

    // The rule badge pops and flashes a gold halo together when the rule switches, so it can't be missed.
    LaunchedEffect(ruleSwitchCount) {
        if (ruleSwitchCount == 0) return@LaunchedEffect
        launch {
            halo.snapTo(0f)
            halo.animateTo(1f, tween(300, easing = LinearEasing))
        }
        launch {
            badgeScale.snapTo(1f)
            badgeScale.animateTo(
                1f,
                keyframes {
                    durationMillis = 300
                    1f at 0
                    1.12f at 60
                    0.97f at 140
                    1.03f at 220
                    1f at 300
                },
            )
        }
        launch {
            badgeRot.snapTo(0f)
            badgeRot.animateTo(
                0f,
                keyframes {
                    durationMillis = 300
                    0f at 0
                    -2.5f at 60
                    2f at 140
                    -1f at 220
                    0f at 300
                },
            )
        }
    }

    LaunchedEffect(result) {
        if (result != null && !session.isOver) {
            session.delayPlay(if (result == true) 250 else REVIEW_MS)
            round++
        }
    }

    val now = clash
    val target = now?.let { if (it.byWord) it.word else it.ink }
    val failed = result == false
    val badgeSmall = if (failed) (if (picked == null) "Too slow" else "Not that one") else "Tap the"
    val badgeBig = when {
        failed -> "It was ${Ink.entries[target ?: 0].label}"
        now?.byWord == true -> "WORD"
        else -> "INK"
    }
    val badgeDetail = when {
        failed -> ""
        now?.byWord == true -> "What it says, this time"
        else -> "The colour it's printed in, not what it says"
    }
    val badgeSpoken = when {
        failed -> "$badgeSmall. $badgeBig"
        now?.byWord == true -> "Tap the word. What it says, this time"
        else -> "Tap the ink. The colour it's printed in, not what it says"
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compact = maxHeight < 520.dp
        val keyHeight = if (compact) 54.dp else 64.dp
        val keyGap = if (compact) 8.dp else 10.dp
        val cardGap = if (compact) 16.dp else 28.dp
        val bottomPad = if (compact) 6.dp else 14.dp
        Column(
            Modifier.fillMaxSize().padding(bottom = bottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(1f))
            Column(Modifier.width(300.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                RuleBadge(
                    small = badgeSmall,
                    big = badgeBig,
                    detail = badgeDetail,
                    tone = when {
                        failed -> BadgeTone.BAD
                        now?.byWord == true -> BadgeTone.WORD
                        else -> BadgeTone.INK
                    },
                    scale = badgeScale.value,
                    rotation = badgeRot.value,
                    halo = halo.value,
                    spoken = badgeSpoken,
                    modifier = Modifier.width(268.dp).zIndex(1f),
                )
                WordCard(now, timeLeft, Modifier.offset(y = (-2).dp))
            }
            // A touch more air between the word card and the keys, as picked in Decide.
            Spacer(Modifier.height(cardGap))
            Column(verticalArrangement = Arrangement.spacedBy(keyGap)) {
                Ink.entries.take(colours).chunked(2).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(keyGap)) {
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                        row.forEach { c ->
                            val over = result != null
                            Piece(
                                Modifier.weight(if (row.size == 1) 2f else 1f).height(keyHeight),
                                face = if (over && c.ordinal == picked && result == false) Color(0xFFE9B6B0) else Colors.card,
                                down = c.ordinal == picked,
                                ring = if (over && c.ordinal == target) Colors.gold else Color.Unspecified,
                                enabled = now != null && !over,
                                onClick = {
                                if (result == null) {
                                    picked = c.ordinal
                                    val ok = c.ordinal == target
                                    result = ok
                                    val activeClash = now
                                    if (activeClash != null && !answerLogged) {
                                        answerLogged = true
                                        session.event(
                                            "clash_answer",
                                            mapOf(
                                                "picked" to c.label,
                                                "expected" to Ink.entries[target!!].label,
                                                "correct" to ok, "timedOut" to false,
                                                "byWord" to activeClash.byWord,
                                                "reactionMs" to session.activeNow() - roundStartedAt,
                                            ),
                                        )
                                    }
                                    if (ok) session.success(points = 4, advanceAfter = 3) else session.fail(REVIEW_MS)
                                }
                            },
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Canvas(Modifier.size(20.dp)) {
                                    drawCircle(Color(0x59000000))
                                    drawCircle(c.color, size.width * 0.45f)
                                }
                                Words(c.label, Type.print(19f), color = Colors.ink, maxLines = 1)
                            }
                        }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}
}

private enum class BadgeTone { INK, WORD, BAD }

/** The rule lives on a tab stuck to the word card; a rule switch turns it gold and pops it. */
@Composable
private fun RuleBadge(
    small: String,
    big: String,
    detail: String,
    tone: BadgeTone,
    scale: Float,
    rotation: Float,
    halo: Float,
    spoken: String,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
    val bg = when (tone) {
        BadgeTone.INK -> Colors.card
        BadgeTone.WORD -> Colors.gold
        BadgeTone.BAD -> Colors.red
    }
    val ink = if (tone == BadgeTone.BAD) Colors.card else Colors.ink
    val haloColor = if (tone == BadgeTone.WORD) Colors.goldPale else Colors.gold
    val detailInk = when (tone) {
        BadgeTone.WORD -> Color(0xFF4A3510)
        BadgeTone.BAD -> Colors.card
        BadgeTone.INK -> Colors.inkSoft
    }
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = rotation
            }
            .shadow(6.dp, shape)
            .background(bg, shape)
            .clearAndSetSemantics {
                contentDescription = spoken
                liveRegion = LiveRegionMode.Polite
            }
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Words(small, Type.text(12f), color = ink.copy(alpha = 0.85f), maxLines = 1)
                Words(big, Type.print(26f), color = ink, maxLines = 1)
            }
            if (detail.isNotEmpty()) {
                Words(detail, Type.text(11.5f), color = detailInk, align = androidx.compose.ui.text.style.TextAlign.Center, maxLines = 1)
            }
        }
        if (halo < 1f) Box(
            Modifier.matchParentSize().graphicsLayer {
                alpha = 1f - halo
                scaleX = 1f + 0.12f * halo
                scaleY = 1f + 0.16f * halo
            }.border(3.dp, haloColor, RoundedCornerShape(17.dp)),
        )
    }
}

@Composable
private fun WordCard(word: Clash?, timeLeft: Float, modifier: Modifier = Modifier) {
    val spoken = if (word == null) "Word card"
    else "Word ${Ink.entries[word.word].label}, printed in ${Ink.entries[word.ink].label}"
    Box(
        modifier.size(300.dp, 150.dp).shadow(7.dp, RoundedCornerShape(16.dp))
            .background(Color(0xFF14110E), RoundedCornerShape(16.dp))
            .clearAndSetSemantics { contentDescription = spoken },
        contentAlignment = Alignment.Center,
    ) {
        if (word != null) {
            Words(
                Ink.entries[word.word].label, Type.print(54f),
                color = Ink.entries[word.ink].color, maxLines = 1,
            )
        }
        Canvas(
            Modifier.align(Alignment.BottomCenter).padding(start = 16.dp, end = 16.dp, bottom = 12.dp)
                .fillMaxWidth().height(6.dp),
        ) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(Color(0xFF2C2722), cornerRadius = r)
            val shown = timeLeft.coerceIn(0f, 1f)
            drawRoundRect(
                if (shown > 0.25f) Colors.gold else Color(0xFFD13A4B),
                size = Size(size.width * shown, size.height), cornerRadius = r,
            )
        }
    }
}

private fun coloursAt(level: Int) = when {
    level <= 2 -> 3
    level <= 5 -> 4
    level <= 8 -> 5
    else -> 6
}

package com.braine.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.braine.app.logic.Clash
import com.braine.app.logic.nextClash
import com.braine.app.table.Colors
import com.braine.app.table.Piece
import com.braine.app.table.Type
import com.braine.app.table.Words
import kotlinx.coroutines.delay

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

    LaunchedEffect(round) {
        if (round == 0) session.delayPlay(1300) // time to read the rule before the clock starts
        val level = session.level
        colours = coloursAt(level)
        clash = nextClash(colours, switches = level >= 5, previous = clash)
        picked = null
        result = null
        val limit = session.t((3600 - level * 140L).coerceAtLeast(1300))
        var elapsed = 0L
        var last = System.currentTimeMillis()
        while (result == null) {
            val now = System.currentTimeMillis()
            if (!session.paused) elapsed += now - last
            last = now
            timeLeft = 1f - elapsed.toFloat() / limit
            if (elapsed >= limit) {
                result = false
                session.fail(REVIEW_MS)
                break
            }
            delay(30)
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
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            now == null -> Say("Tap the ink", "The colour it's printed in, not what it says")
            result == false -> Say(if (picked == null) "Too slow" else "Not that one", "It was ${Ink.entries[target!!].label}", Tone.BAD)
            now.byWord -> Say("Tap the word", "What it says, this time", Tone.TURN)
            else -> Say("Tap the ink", "Not what it says")
        }
        TimerBar(timeLeft, Modifier.padding(horizontal = 8.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(300.dp, 150.dp).shadow(7.dp, RoundedCornerShape(16.dp))
                    .background(Color(0xFF14110E), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) { if (now != null) Words(Ink.entries[now.word].label, Type.print(54f), color = Ink.entries[now.ink].color, maxLines = 1) }
        }
        Column(Modifier.padding(bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Ink.entries.take(colours).chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                    row.forEach { c ->
                        val over = result != null
                        Piece(
                            Modifier.weight(if (row.size == 1) 2f else 1f).height(64.dp),
                            face = if (over && c.ordinal == picked && result == false) Color(0xFFE9B6B0) else Colors.card,
                            down = c.ordinal == picked,
                            ring = if (over && c.ordinal == target) Colors.gold else Color.Unspecified,
                            enabled = now != null && !over,
                            onClick = {
                                if (result == null) {
                                    picked = c.ordinal
                                    val ok = c.ordinal == target
                                    result = ok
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

private fun coloursAt(level: Int) = when {
    level <= 2 -> 3
    level <= 5 -> 4
    level <= 8 -> 5
    else -> 6
}

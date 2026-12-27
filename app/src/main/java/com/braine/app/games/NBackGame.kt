package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.braine.app.logic.N_BACK_SLIPS
import com.braine.app.logic.nBackBlock
import com.braine.app.table.BlankCard
import com.braine.app.table.Colors
import com.braine.app.table.Key
import com.braine.app.table.Type
import com.braine.app.table.Words

private const val REVIEW_MS = 2400L

/**
 * Position N-back in short blocks. Every answer is marked on the tile at once, and a block that is
 * lost stops there. Levels 1–3 are 1-back, 4–6 are 2-back, and so on, faster within each N.
 */
@Composable
fun NBackGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(NbPhase.INTRO) }
    var n by remember { mutableIntStateOf(1) }
    var positions by remember { mutableStateOf(listOf<Int>()) }
    var trial by remember { mutableIntStateOf(-1) }
    var lit by remember { mutableStateOf(false) }
    var mark by remember { mutableStateOf<TileState?>(null) }
    var answered by remember { mutableStateOf(false) }
    var hits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var falseTaps by remember { mutableIntStateOf(0) }
    val slipsLeft = N_BACK_SLIPS - misses - falseTaps
    val passed = slipsLeft >= 0

    fun isMatch(i: Int) = i >= n && positions[i] == positions[i - n]

    LaunchedEffect(round) {
        val level = session.level
        n = 1 + (level - 1) / 3
        val interval = session.t(longArrayOf(2400, 2100, 1800)[(level - 1) % 3])
        val on = minOf(600, interval / 2)
        positions = nBackBlock(n)
        hits = 0
        misses = 0
        falseTaps = 0
        trial = -1
        phase = NbPhase.INTRO
        session.delayPlay(if (round == 0) 2600 else 1500)
        phase = NbPhase.RUN
        for (i in positions.indices) {
            trial = i
            answered = false
            mark = null
            lit = true
            session.delayPlay(on)
            lit = false
            session.delayPlay(interval - on)
            if (isMatch(i) && !answered) {
                answered = true
                misses++
                mark = TileState.MISSED
                session.answer(right = false)
                session.delayPlay(450)
            }
            if (N_BACK_SLIPS - misses - falseTaps < 0) break
        }
        phase = NbPhase.SUMMARY
        if (N_BACK_SLIPS - misses - falseTaps >= 0) session.success(points = 10 + hits * 2) else session.fail(REVIEW_MS)
        if (!session.isOver) {
            session.delayPlay(if (N_BACK_SLIPS - misses - falseTaps >= 0) 1600 else REVIEW_MS)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (phase) {
            NbPhase.INTRO -> Say(
                "$n-back",
                if (n == 1) "Tap Match if it's the same tile as just before" else "Tap Match if it's the tile from $n steps ago",
            )
            NbPhase.RUN -> Say(
                if (trial < n) "Remember this one" else "Same as $n ago?",
                "${trial + 1} of ${positions.size} · " + when (slipsLeft) {
                    2 -> "2 slips left"
                    1 -> "1 slip left"
                    else -> "no slips left"
                },
                if (trial < n) Tone.PLAIN else Tone.TURN,
            )
            NbPhase.SUMMARY -> if (passed) Say("You take it", "Up to level ${session.level}", Tone.GOOD)
            else Say("Too many slips", "This one again", Tone.BAD)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (phase == NbPhase.SUMMARY) Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Tally("$hits", "Right", Colors.green)
                Tally("$misses", "Missed", Color(0xFF8A5A10))
                Tally("$falseTaps", "Not a match", Colors.red)
            } else TileGrid(
                size = 3,
                enabled = false,
                onTap = {},
                stateOf = { i ->
                    when {
                        phase != NbPhase.RUN || i != positions.getOrNull(trial) -> TileState.IDLE
                        mark != null -> mark!!
                        lit -> TileState.LIT
                        else -> TileState.IDLE
                    }
                },
            )
        }
        Key(
            "Match",
            onClick = {
                if (phase != NbPhase.RUN || answered) return@Key
                answered = true
                val right = isMatch(trial)
                if (right) hits++ else falseTaps++
                mark = if (right) TileState.LIT else TileState.WRONG
                session.answer(right)
            },
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).padding(horizontal = 8.dp),
            // The first tiles have nothing to match, so they can't be answered wrongly either.
            enabled = phase == NbPhase.RUN && trial >= n && !answered,
        )
    }
}

@Composable
private fun Tally(value: String, label: String, ink: Color) = BlankCard(98.dp, ink) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Words(value, Type.print(44f), color = ink)
        Words(label, Type.text(13f), color = Colors.inkSoft, align = TextAlign.Center)
    }
}

private enum class NbPhase { INTRO, RUN, SUMMARY }

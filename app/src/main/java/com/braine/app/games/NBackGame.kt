package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.text.style.TextAlign
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveText
import kotlin.random.Random

/**
 * Position N-back. Each round is a block of trials; pass the block (few errors) to level up.
 * Levels 1-3 are 1-back, 4-6 are 2-back, etc. Within each N the pace gets faster.
 */
@Composable
fun NBackGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(NbPhase.INTRO) }
    var n by remember { mutableIntStateOf(1) }
    var positions by remember { mutableStateOf(listOf<Int>()) }
    var trial by remember { mutableIntStateOf(-1) }
    var lit by remember { mutableStateOf<Int?>(null) }
    var responded by remember { mutableStateOf(setOf<Int>()) }
    var hits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var falseAlarms by remember { mutableIntStateOf(0) }
    var passed by remember { mutableStateOf(false) }

    fun isTarget(i: Int) = i >= n && positions[i] == positions[i - n]

    LaunchedEffect(round) {
        val level = session.level
        n = 1 + (level - 1) / 3
        val tier = (level - 1) % 3
        val interval = session.t(longArrayOf(3000, 2500, 2100)[tier])
        val total = 14 + n * 3
        positions = buildSequence(total, n)
        responded = emptySet()
        hits = 0; misses = 0; falseAlarms = 0
        trial = -1
        phase = NbPhase.INTRO
        session.delayPlay(2400)
        phase = NbPhase.RUN
        for (i in 0 until total) {
            session.waitWhilePaused()
            trial = i
            lit = positions[i]
            session.delayPlay(minOf(600, interval / 2))
            lit = null
            session.delayPlay(interval - minOf(600, interval / 2))
            if (isTarget(i) && i !in responded) {
                misses++
                responded = responded + i
                session.delayPlay(150)
            }
        }
        val errors = misses + falseAlarms
        passed = errors <= maxOf(2, total / 8)
        phase = NbPhase.SUMMARY
        if (passed) session.success(points = 10 + hits * 2) else session.fail()
        if (!session.isOver) {
            session.delayPlay(2600)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (phase) {
            NbPhase.INTRO -> {
                Spacer(Modifier.weight(1f))
                WeaveText("$n-BACK", style = Weave.type.numeral, color = Weave.colors.accentText)
                Spacer(Modifier.height(Weave.space.space3))
                WeaveText(
                    if (n == 1) "Tap MATCH when the square is in the\nSAME spot as the one just before it."
                    else "Tap MATCH when the square is in the\nsame spot as $n steps ago.",
                    style = Weave.type.body,
                    color = Weave.colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.weight(1f))
            }
            NbPhase.RUN, NbPhase.SUMMARY -> {
                PhaseLabel(
                    if (phase == NbPhase.RUN) "$n-back · ${trial + 1}/${positions.size}"
                    else if (passed) "Block passed!" else "Too many errors — try again",
                    color = when {
                        phase == NbPhase.SUMMARY && passed -> Weave.colors.successText
                        phase == NbPhase.SUMMARY -> Weave.colors.dangerText
                        else -> Weave.colors.textSecondary
                    },
                )
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (phase == NbPhase.RUN) {
                        TileGrid(
                            size = 3,
                            enabled = false,
                            onTap = {},
                            stateOf = { if (it == lit) TileState.LIT else TileState.IDLE },
                        )
                    } else {
                        Row(
                            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                        ) {
                            GameStatTile(
                                "Hits", "$hits", Weave.colors.successText, Weave.colors.successSubtle,
                                Modifier.weight(1f).fillMaxHeight(),
                            )
                            GameStatTile(
                                "Missed", "$misses", Weave.colors.warningText, Weave.colors.warningSubtle,
                                Modifier.weight(1f).fillMaxHeight(),
                            )
                            GameStatTile(
                                "False taps", "$falseAlarms", Weave.colors.dangerText, Weave.colors.dangerSubtle,
                                Modifier.weight(1f).fillMaxHeight(),
                            )
                        }
                    }
                }
            }
        }
        val active = phase == NbPhase.RUN
        WeaveButton(
            text = "MATCH",
            onClick = {
                responded = responded + trial
                if (isTarget(trial)) {
                    hits++
                } else {
                    falseAlarms++
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Weave.space.space6),
            enabled = active && trial >= 0 && trial !in responded,
            size = WeaveButtonSize.Large,
            fullWidth = true,
        )
    }
}

private enum class NbPhase { INTRO, RUN, SUMMARY }

/** ~30% targets; non-targets are forced to differ from the n-back position. */
private fun buildSequence(total: Int, n: Int): List<Int> {
    val out = mutableListOf<Int>()
    for (i in 0 until total) {
        if (i >= n && Random.nextFloat() < 0.3f) {
            out += out[i - n]
        } else {
            var p: Int
            do {
                p = Random.nextInt(9)
            } while ((i >= n && p == out[i - n]) || p == out.lastOrNull())
            out += p
        }
    }
    return out
}
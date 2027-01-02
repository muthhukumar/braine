package com.braine.app.games

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.braine.app.logic.patternSlips

private const val REVIEW_MS = 1800L

/** Flash a pattern of tiles, then the player recreates it. Big patterns forgive a wrong tile or two. */
@Composable
fun PatternGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var gridSize by remember { mutableIntStateOf(3) }
    var pattern by remember { mutableStateOf(setOf<Int>()) }
    var picked by remember { mutableStateOf(setOf<Int>()) }
    var wrong by remember { mutableStateOf(setOf<Int>()) }
    var phase by remember { mutableStateOf(PatPhase.READY) }
    var tapStartedAt by remember { mutableStateOf(0L) }
    val slips = patternSlips(pattern.size)
    val failed = wrong.size > slips

    LaunchedEffect(round) {
        val level = session.level
        gridSize = when {
            level <= 2 -> 3
            level <= 5 -> 4
            level <= 9 -> 5
            level <= 14 -> 6
            else -> 7
        }
        val count = (level + 2).coerceAtMost(gridSize * gridSize * 45 / 100)
        picked = emptySet()
        wrong = emptySet()
        val nextPattern = (0 until gridSize * gridSize).shuffled().take(count).toSet()
        pattern = nextPattern
        val showMs = session.t(900L + count * 110L)
        session.event(
            "pattern_start",
            mapOf(
                "gridSize" to gridSize, "count" to count, "showMs" to showMs,
                "slips" to patternSlips(nextPattern.size), "pattern" to nextPattern.sorted(),
            ),
        )
        phase = PatPhase.READY
        session.delayPlay(600)
        phase = PatPhase.SHOW
        session.delayPlay(showMs)
        tapStartedAt = session.activeNow()
        phase = PatPhase.RECALL
    }

    LaunchedEffect(phase) {
        if (phase == PatPhase.DONE && !session.isOver) {
            session.delayPlay(if (failed) REVIEW_MS else 800)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (phase) {
            PatPhase.READY, PatPhase.SHOW -> Say("Look at all of it", "${pattern.size} tiles")
            PatPhase.RECALL -> Say(
                "Which ones?",
                "${picked.size} of ${pattern.size}" + when (slips - wrong.size) {
                    0 -> if (slips > 0) " · no slips left" else ""
                    1 -> " · 1 slip left"
                    else -> " · ${slips - wrong.size} slips left"
                },
                Tone.TURN,
            )
            PatPhase.DONE -> when {
                failed -> Say("Not that one", "The ringed tiles were lit", Tone.BAD)
                wrong.isEmpty() -> Say("Not one wrong", "Up to level ${session.level}", Tone.GOOD)
                else -> Say("Got it", "Up to level ${session.level}", Tone.GOOD)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            TileGrid(
                size = gridSize,
                enabled = phase == PatPhase.RECALL,
                stateOf = { i ->
                    when {
                        phase == PatPhase.SHOW && i in pattern -> TileState.LIT
                        i in picked -> TileState.LIT
                        i in wrong -> TileState.WRONG
                        phase == PatPhase.DONE && i in pattern -> TileState.MISSED
                        else -> TileState.IDLE
                    }
                },
                onTap = { i ->
                    if (phase != PatPhase.RECALL || i in picked || i in wrong) return@TileGrid
                    val now = session.activeNow()
                    val hit = i in pattern
                    session.event(
                        "pattern_tap",
                        mapOf(
                            "tile" to i, "hit" to hit, "picked" to picked.size, "wrong" to wrong.size,
                            "slips" to slips, "reactionMs" to now - tapStartedAt,
                        ),
                    )
                    tapStartedAt = now
                    if (hit) {
                        picked = picked + i
                        if (picked.size == pattern.size) {
                            phase = PatPhase.DONE
                            session.success(points = if (wrong.isEmpty()) 10 else 8)
                        }
                    } else {
                        wrong = wrong + i
                        if (wrong.size > slips) {
                            phase = PatPhase.DONE
                            session.fail(REVIEW_MS)
                        } else session.answer(right = false)
                    }
                },
            )
        }
    }
}

private enum class PatPhase { READY, SHOW, RECALL, DONE }

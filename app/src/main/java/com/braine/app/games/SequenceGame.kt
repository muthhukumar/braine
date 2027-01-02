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
import kotlin.random.Random

private const val REVIEW_MS = 1500L

/** Corsi-style block tapping: repeat a growing sequence of flashed tiles. */
@Composable
fun SequenceGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var gridSize by remember { mutableIntStateOf(3) }
    var sequence by remember { mutableStateOf(listOf<Int>()) }
    var lit by remember { mutableStateOf<Int?>(null) }
    var progress by remember { mutableIntStateOf(0) }
    var wrongTile by remember { mutableStateOf<Int?>(null) }
    var phase by remember { mutableStateOf(SeqPhase.WATCH) }
    var tapStartedAt by remember { mutableStateOf(0L) }

    LaunchedEffect(round) {
        val level = session.level
        gridSize = when {
            level <= 4 -> 3
            level <= 9 -> 4
            else -> 5
        }
        val cells = gridSize * gridSize
        // No tile twice in a row.
        sequence = buildList {
            while (size < level + 2) Random.nextInt(cells).let { if (it != lastOrNull()) add(it) }
        }
        progress = 0
        wrongTile = null
        lit = null
        phase = SeqPhase.WATCH
        val on = session.t((650 - level * 12L).coerceAtLeast(380))
        val gap = session.t(220)
        session.event(
            "sequence_start",
            mapOf(
                "gridSize" to gridSize, "length" to sequence.size, "sequence" to sequence,
                "onMs" to on, "gapMs" to gap,
            ),
        )
        session.delayPlay(800)
        for (tile in sequence) {
            lit = tile
            session.delayPlay(on)
            lit = null
            session.delayPlay(gap)
        }
        tapStartedAt = session.activeNow()
        phase = SeqPhase.REPEAT
    }

    LaunchedEffect(phase) {
        if (phase == SeqPhase.DONE && !session.isOver) {
            session.delayPlay(if (wrongTile == null) 700 else REVIEW_MS)
            round++
        }
    }

    // A short flash of the tapped tile.
    LaunchedEffect(lit, phase) {
        if (phase != SeqPhase.WATCH && lit != null) {
            session.delayPlay(180)
            lit = null
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (phase) {
            SeqPhase.WATCH -> Say("Watch closely", "${sequence.size} tiles will drop")
            SeqPhase.REPEAT -> Say("Your turn", "$progress of ${sequence.size}", Tone.TURN)
            SeqPhase.DONE -> if (wrongTile == null) Say("You take it", "Up to level ${session.level}", Tone.GOOD)
            else Say("Not that tile", "The ringed one came next", Tone.BAD)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            TileGrid(
                size = gridSize,
                enabled = phase == SeqPhase.REPEAT,
                stateOf = { i ->
                    when {
                        i == wrongTile -> TileState.WRONG
                        wrongTile != null && i == sequence.getOrNull(progress) -> TileState.MISSED
                        i == lit -> TileState.LIT
                        else -> TileState.IDLE
                    }
                },
                onTap = { i ->
                    if (phase != SeqPhase.REPEAT) return@TileGrid
                    val now = session.activeNow()
                    val expectedTile = sequence[progress]
                    val correct = i == expectedTile
                    session.event(
                        "sequence_tap",
                        mapOf(
                            "tile" to i, "expected" to expectedTile, "correct" to correct,
                            "progress" to progress, "length" to sequence.size,
                            "reactionMs" to now - tapStartedAt,
                        ),
                    )
                    tapStartedAt = now
                    if (correct) {
                        progress++
                        lit = i
                        if (progress == sequence.size) {
                            phase = SeqPhase.DONE
                            session.success(points = 10)
                        }
                    } else {
                        wrongTile = i
                        phase = SeqPhase.DONE
                        session.fail(REVIEW_MS)
                    }
                },
            )
        }
    }
}

private enum class SeqPhase { WATCH, REPEAT, DONE }

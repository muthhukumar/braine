package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveSpinner
import com.muthukumar.weave.components.WeaveText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What a puzzle board is told about the round it's showing. */
class PuzzleRound(
    /** Show the answer instead of the player's work (after giving up). */
    val reveal: Boolean,
    /** Solved or revealed: the board stops taking input. */
    val locked: Boolean,
    /** Call once the player's board is a valid solution. */
    val onSolved: () -> Unit,
)

/**
 * Shared flow for the logic puzzles. Each level is one puzzle, built off the main thread by
 * [build]. Solving it levels up and scores more the faster it went (against [targetSeconds]);
 * giving up shows the answer and costs a life. "Clear" wipes the board.
 */
@Composable
fun <P : Any> PuzzleGame(
    session: GameSession,
    build: (level: Int) -> P,
    targetSeconds: (P) -> Int,
    hint: String,
    board: @Composable (puzzle: P, round: PuzzleRound) -> Unit,
) {
    var round by remember { mutableIntStateOf(0) }
    var clears by remember { mutableIntStateOf(0) }
    var solvedIn by remember { mutableStateOf<Int?>(null) }
    var pendingPoints by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var seconds by remember { mutableIntStateOf(0) }

    val puzzle by produceState<P?>(null, round) {
        value = null
        val level = session.level
        value = withContext(Dispatchers.Default) { build(level) }
    }

    LaunchedEffect(puzzle) {
        seconds = 0
        solvedIn = null
        revealed = false
        while (puzzle != null) {
            session.delayPlay(1000)
            if (!session.paused && solvedIn == null && !revealed) seconds++
        }
    }

    // Move on after a short look at the finished (or revealed) board.
    LaunchedEffect(solvedIn, revealed) {
        if ((solvedIn != null || revealed) && !session.isOver) {
            session.delayPlay(if (revealed) 2600 else 1400)
            if (solvedIn != null && !session.isOver) {
                // Award the solve as the next level opens, so the HUD does not show the new level over the old board.
                session.success(points = pendingPoints)
            }
            clears = 0
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        val p = puzzle
        PhaseLabel(
            when {
                p == null -> "Building a puzzle…"
                solvedIn != null -> "Solved in ${clock(solvedIn!!)}!"
                revealed -> "Here's the answer"
                else -> hint
            },
            color = when {
                solvedIn != null -> Weave.colors.successText
                revealed -> Weave.colors.dangerText
                else -> Weave.colors.textSecondary
            },
        )
        WeaveText(
            clock(seconds),
            style = Weave.type.mono,
            color = if (p != null && seconds > targetSeconds(p)) Weave.colors.warningText else Weave.colors.textSecondary,
        )
        Spacer(Modifier.height(Weave.space.space3))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (p == null) {
                WeaveSpinner(color = Weave.colors.accent, size = Weave.space.space8)
            } else key(round, clears, p) {
                board(
                    p,
                    PuzzleRound(
                        reveal = revealed,
                        locked = revealed || solvedIn != null,
                        onSolved = {
                            if (solvedIn == null && !revealed) {
                                solvedIn = seconds
                                val target = session.t(targetSeconds(p) * 1000L) / 1000f
                                pendingPoints = (30 - 20 * seconds / target).toInt().coerceIn(10, 30)
                            }
                        },
                    ),
                )
            }
        }
        val active = p != null && solvedIn == null && !revealed
        val giveUp = {
            revealed = true
            session.fail()
        }
        if (LocalDensity.current.fontScale >= 1.5f) {
            Column(
                Modifier.fillMaxWidth().padding(vertical = Weave.space.space4),
                verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                ClearButton(active, { clears++ }, Modifier.fillMaxWidth())
                GiveUpButton(active, giveUp, Modifier.fillMaxWidth())
            }
        } else {
            Row(
                Modifier.fillMaxWidth().padding(vertical = Weave.space.space4),
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
            ) {
                ClearButton(active, { clears++ }, Modifier.weight(1f))
                GiveUpButton(active, giveUp, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ClearButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    WeaveButton(
        text = "Clear",
        onClick = onClick,
        modifier = modifier,
        kind = WeaveButtonKind.Secondary,
        enabled = enabled,
    )
}

@Composable
private fun GiveUpButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    WeaveButton(
        text = "Give up (−1 ♥)",
        onClick = onClick,
        modifier = modifier,
        kind = WeaveButtonKind.Secondary,
        enabled = enabled,
    )
}

private fun clock(s: Int) = "%d:%02d".format(s / 60, s % 60)
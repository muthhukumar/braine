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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.braine.app.ui.theme.BrainColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
                solvedIn != null -> BrainColors.Green
                revealed -> BrainColors.Red
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Text(
            clock(seconds),
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.titleMedium,
            color = if (p != null && seconds > targetSeconds(p)) BrainColors.Amber else BrainColors.TextDim,
        )
        Spacer(Modifier.height(12.dp))
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (p == null) {
                CircularProgressIndicator(color = BrainColors.Violet)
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
                                val points = (30 - 20 * seconds / target).toInt().coerceIn(10, 30)
                                session.success(points = points)
                            }
                        },
                    ),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val active = p != null && solvedIn == null && !revealed
            OutlinedButton(onClick = { clears++ }, enabled = active, modifier = Modifier.weight(1f)) { Text("Clear") }
            OutlinedButton(
                onClick = {
                    revealed = true
                    session.fail()
                },
                enabled = active,
                modifier = Modifier.weight(1f),
            ) { Text("Give up  (−1 ♥)", color = if (active) BrainColors.Rose else Color.Unspecified) }
        }
    }
}

private fun clock(s: Int) = "%d:%02d".format(s / 60, s % 60)

/** Soft region colours for Queens, readable with dark text and distinct from each other. */
val RegionColors = listOf(
    Color(0xFFB9A7F5), Color(0xFFFFCC8A), Color(0xFF95C8F7), Color(0xFFA8DDB0), Color(0xFFF2A3A3),
    Color(0xFFE3EB9E), Color(0xFF8ED5CB), Color(0xFFF6BFD6), Color(0xFFC9B8AE),
)

val InkOnLight = Color(0xFF15161D)

package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.braine.app.logic.Moves
import com.braine.app.table.HEART
import com.braine.app.table.Key
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** What a puzzle board is told about the round it's showing. */
class PuzzleRound(
    /** The player's work. Boards change it, and [PuzzleGame] notices when it is a solution. */
    val moves: Moves,
    /** Show the answer instead of the player's work (after giving up). */
    val reveal: Boolean,
    /** Solved or revealed: the board stops taking input. */
    val locked: Boolean,
)

/**
 * Shared flow for the logic puzzles. Each level is one puzzle, built off the main thread by [build].
 * Solving it levels up and scores more the faster it went (against [targetSeconds]); giving up shows
 * the answer and costs a chip. After either, the player looks as long as they like and then goes on
 * or stops, because one puzzle is a whole game.
 */
@Composable
fun <P : Any> PuzzleGame(
    session: GameSession,
    build: (level: Int) -> P,
    targetSeconds: (P) -> Int,
    goal: String,
    rule: String,
    start: (P) -> List<Int>,
    solved: (P, List<Int>) -> Boolean,
    config: (P) -> Map<String, Any?> = { emptyMap() },
    board: @Composable (puzzle: P, round: PuzzleRound) -> Unit,
) {
    var round by remember { mutableIntStateOf(0) }
    var puzzle by remember(round) { mutableStateOf<P?>(null) }
    val moves = remember(puzzle) { puzzle?.let { Moves(start(it)) } }
    var done by remember(round) { mutableStateOf(false) }
    var revealed by remember(round) { mutableStateOf(false) }
    var sure by remember(round) { mutableStateOf(false) }
    var seconds by remember(round) { mutableIntStateOf(0) }
    var roundStartedAt by remember { mutableStateOf(0L) }
    var roundTargetSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(round) {
        val level = session.level
        val built = withContext(Dispatchers.Default) { build(level) }
        val target = targetSeconds(built)
        roundTargetSeconds = target
        val fields = LinkedHashMap<String, Any?>()
        fields["level"] = level
        fields["targetSeconds"] = target
        fields["targetMs"] = session.t(target * 1000L)
        fields.putAll(config(built))
        roundStartedAt = session.activeNow()
        session.event("puzzle_start", fields)
        puzzle = built
    }

    LaunchedEffect(moves, revealed) {
        val p = puzzle ?: return@LaunchedEffect
        if (moves == null || revealed) return@LaunchedEffect
        snapshotFlow { moves.cells }.first { solved(p, it) }
        done = true
        val target = session.t(targetSeconds(p) * 1000L) / 1000f
        val before = session.score
        val pts = (30 - 20 * seconds / target).toInt().coerceIn(10, 30)
        session.success(points = pts)
        session.event(
            "puzzle_end",
            mapOf(
                "outcome" to "solved", "elapsedMs" to session.activeNow() - roundStartedAt,
                "seconds" to seconds, "targetSeconds" to roundTargetSeconds,
                "edits" to (moves?.edits ?: 0), "undos" to (moves?.undos ?: 0),
                "clears" to (moves?.clears ?: 0), "gained" to (session.score - before),
                "points" to pts,
            ),
        )
    }

    LaunchedEffect(moves, done, revealed) {
        while (moves != null && !done && !revealed) {
            session.delayPlay(1000)
            seconds++
        }
    }

    // Asking twice: one stray tap must not cost a chip. The question goes away by itself.
    LaunchedEffect(sure) {
        if (sure) {
            delay(3000)
            sure = false
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        val p = puzzle
        when {
            p == null -> Say("Setting the board", rule)
            done -> Say("Solved in ${clock(seconds)}", "Up to level ${session.level}", Tone.GOOD)
            revealed -> Say("This was it", "Look as long as you like", Tone.BAD)
            else -> Say(goal, "${clock(seconds)} · $rule", spoken = rule)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (p == null || moves == null) Tray(Modifier.fillMaxWidth().aspectRatio(1f)) {}
            else board(p, PuzzleRound(moves, revealed, locked = done || revealed))
        }
        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                session.isOver -> Key("See the score", { session.looking = false }, Modifier.weight(1f))
                done || revealed -> {
                    Key("Stop here", { session.quit() }, Modifier.weight(1f), size = 19f)
                    Key("Next puzzle", {
                        session.looking = false
                        round++
                    }, Modifier.weight(1.3f), size = 19f)
                }
                else -> {
                    Key("Undo", { moves?.undo() }, Modifier.weight(1f), enabled = moves?.canUndo == true, size = 18f)
                    Key("Clear", { moves?.clear() }, Modifier.weight(1f), enabled = moves?.canClear == true, size = 18f)
                    Key(if (sure) "Sure? −$HEART" else "Give up", {
                        if (sure) {
                            revealed = true
                            session.looking = true
                            session.fail(reviewMs = 0)
                            session.event(
                                "puzzle_end",
                                mapOf(
                                    "outcome" to "revealed",
                                    "elapsedMs" to session.activeNow() - roundStartedAt,
                                    "seconds" to seconds, "targetSeconds" to roundTargetSeconds,
                                    "edits" to (moves?.edits ?: 0), "undos" to (moves?.undos ?: 0),
                                    "clears" to (moves?.clears ?: 0), "gained" to 0,
                                ),
                            )
                        } else sure = true
                    }, Modifier.weight(1.2f), enabled = p != null, size = 18f)
                }
            }
        }
    }
}

private fun clock(s: Int) = "%d:%02d".format(s / 60, s % 60)

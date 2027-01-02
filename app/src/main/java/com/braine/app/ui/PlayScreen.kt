package com.braine.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.data.GameLogs
import com.braine.app.games.BlindPathGame
import com.braine.app.games.CodeBreakerGame
import com.braine.app.games.DigitSpanGame
import com.braine.app.games.Feedback
import com.braine.app.games.GameFrame
import com.braine.app.games.GameSession
import com.braine.app.games.MentalMathGame
import com.braine.app.games.MiniSudokuGame
import com.braine.app.games.NBackGame
import com.braine.app.games.PairsGame
import com.braine.app.games.PatternGame
import com.braine.app.games.QueensGame
import com.braine.app.games.SequenceGame
import com.braine.app.games.StroopGame
import com.braine.app.games.TallyGame
import com.braine.app.games.TangoGame
import com.braine.app.games.WordRecallGame
import com.braine.app.games.ZipGame
import com.braine.app.table.AskCard
import kotlinx.coroutines.flow.first

@Composable
fun PlayScreen(
    game: GameId,
    difficulty: Difficulty,
    startLevel: Int,
    best: Int,
    haptics: Boolean,
    onFinished: (score: Int, level: Int, accuracy: Float) -> Unit,
    onAbandon: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val buzz by rememberUpdatedState(haptics)
    val context = LocalContext.current
    val logs = remember { GameLogs.get(context) }
    val session = remember(game, difficulty, startLevel) {
        GameSession(game, difficulty, startLevel, onHaptic = { feedback ->
            if (buzz) when (feedback) {
                Feedback.WRONG -> haptic.performHapticFeedback(HapticFeedbackType.Reject)
                Feedback.LEVEL_UP -> haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                Feedback.CORRECT -> Unit // the tap itself was felt
            }
        }, sink = logs.store)
    }
    LaunchedEffect(session) {
        session.event(
            "session_start",
            mapOf(
                "startLevel" to startLevel, "best" to best, "maxLives" to session.maxLives,
                "app" to logs.versionName,
            ),
        )
    }
    val finish by rememberUpdatedState(onFinished)
    val abandon by rememberUpdatedState(onAbandon)

    // A call or another app must not cost chips: the clocks stop and the game waits behind the pause card.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { if (!session.isOver) session.paused = true }

    LaunchedEffect(session.isOver) {
        if (!session.isOver) return@LaunchedEffect
        session.delayPlay(session.reviewMs)
        snapshotFlow { session.looking }.first { !it }
        val accuracy = session.correctCount.toFloat() / maxOf(1, session.attempts)
        // Leaving with nothing won is not a game played. Losing every chip is.
        val abandoned = session.score == 0 && session.lives > 0
        session.event(
            "session_end",
            mapOf(
                "reason" to when {
                    abandoned -> "abandon"
                    session.quitRequested -> "quit"
                    else -> "over"
                },
                "score" to session.score, "level" to session.highestLevel, "accuracy" to accuracy,
                "attempts" to session.attempts, "correct" to session.correctCount,
                "durationMs" to session.playDurationMs(), "pausedMs" to session.pausedMs(),
                "lives" to session.lives,
            ),
        )
        if (abandoned) abandon()
        else finish(session.score, session.highestLevel, accuracy)
    }

    BackHandler { session.paused = true }

    Box(Modifier.fillMaxSize()) {
        val onlyBoard = game == GameId.SEQUENCE || game == GameId.PATTERN
        GameFrame(session, best, card = onlyBoard, onClose = { session.paused = true }) {
            when (game) {
                GameId.N_BACK -> NBackGame(session)
                GameId.DIGIT_SPAN -> DigitSpanGame(session, reverse = false)
                GameId.REVERSE_SPAN -> DigitSpanGame(session, reverse = true)
                GameId.SEQUENCE -> SequenceGame(session)
                GameId.PATTERN -> PatternGame(session)
                GameId.WORD_RECALL -> WordRecallGame(session)
                GameId.MENTAL_MATH -> MentalMathGame(session)
                GameId.STROOP -> StroopGame(session)
                GameId.PAIRS -> PairsGame(session)
                GameId.BLIND_PATH -> BlindPathGame(session)
                GameId.TALLY -> TallyGame(session)
                GameId.CODE_BREAKER -> CodeBreakerGame(session)
                GameId.QUEENS -> QueensGame(session)
                GameId.TANGO -> TangoGame(session)
                GameId.ZIP -> ZipGame(session)
                GameId.MINI_SUDOKU -> MiniSudokuGame(session)
            }
        }
        AskCard(
            visible = session.paused,
            title = "Paused",
            text = if (session.score > 0) "If you stop now, you keep the ${session.score} chips you won, and today counts."
            else "You haven't won anything yet, so stopping now saves nothing.",
            no = "Keep playing",
            yes = "Stop the game",
            onNo = { session.paused = false },
            onYes = {
                session.paused = false
                session.quit()
            },
        )
    }
}

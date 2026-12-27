package com.braine.app.games

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

enum class Feedback { CORRECT, WRONG, LEVEL_UP }

/**
 * Shared state for one play-through. The level climbs as the player succeeds. Mistakes cost a
 * life; 3 lives per session.
 */
class GameSession(
    val game: GameId,
    val difficulty: Difficulty,
    private val startLevel: Int,
    val maxLives: Int = 3,
    private val onHaptic: (Feedback) -> Unit = {},
) {
    var level by mutableIntStateOf(startLevel)
        private set
    var lives by mutableIntStateOf(maxLives)
        private set
    var score by mutableIntStateOf(0)
        private set
    var highestLevel by mutableIntStateOf(startLevel)
        private set
    var isOver by mutableStateOf(false)
        private set

    /** Set while the pause dialog is open; timed games stop their clocks. */
    var paused by mutableStateOf(false)
    var feedback by mutableStateOf<Feedback?>(null)
        private set
    var feedbackId by mutableIntStateOf(0)
        private set
    var correctCount by mutableIntStateOf(0)
        private set
    var attempts by mutableIntStateOf(0)
        private set

    /** How long the last mistake stays on screen before the result, so its answer can be read. */
    var reviewMs = 0L
        private set

    /** True while the player is still looking at the last board. The result waits for them. */
    var looking by mutableStateOf(false)

    private var streakAtLevel = 0

    /** Scales a base duration by difficulty (Easy = slower, Hard = faster). */
    fun t(ms: Long): Long = (ms * difficulty.timeFactor).toLong()

    private fun worth(points: Int, level: Int) =
        (points * (1 + level * 0.5f) * difficulty.scoreMultiplier).roundToInt()

    /**
     * Mark a correct round. [advanceAfter] consecutive successes are needed to level up,
     * so quick-fire games (math, colour) ramp up smoothly.
     *
     * The first success also pays for the levels skipped at the start. Without that, only a session
     * from level 1 could ever reach a new best score.
     */
    fun success(points: Int = 10, advanceAfter: Int = 1) {
        if (isOver) return
        attempts++
        correctCount++
        if (correctCount == 1) score += (1 until startLevel).sumOf { worth(10, it) }
        score += worth(points, level)
        streakAtLevel++
        if (streakAtLevel >= advanceAfter) {
            streakAtLevel = 0
            level++
            highestLevel = maxOf(highestLevel, level)
            emit(Feedback.LEVEL_UP)
        } else {
            emit(Feedback.CORRECT)
        }
    }

    /** Mark a failed round, whose answer takes [reviewMs] to read. */
    fun fail(reviewMs: Long) {
        if (isOver) return
        attempts++
        streakAtLevel = 0
        lives--
        emit(Feedback.WRONG)
        if (lives <= 0) {
            this.reviewMs = reviewMs
            isOver = true
        }
    }

    /** Answers a tap inside a round at once, without ending the round. */
    fun answer(right: Boolean) = emit(if (right) Feedback.CORRECT else Feedback.WRONG)

    fun quit() {
        looking = false
        isOver = true
    }

    /** A delay whose clock stops while [paused]; keeps timed rounds fair when the pause dialog is open. */
    suspend fun delayPlay(ms: Long) {
        var left = ms
        while (left > 0) {
            if (paused) {
                delay(50)
                continue
            }
            val step = minOf(left, 50L)
            delay(step)
            if (!paused) left -= step
        }
    }

    private fun emit(f: Feedback) {
        feedback = f
        feedbackId++
        onHaptic(f)
    }
}

package com.braine.app

import com.braine.app.data.BrainState
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.data.GameStats
import com.braine.app.data.Settings
import com.braine.app.data.Skill
import com.braine.app.games.GameSession
import com.braine.app.logic.Clash
import com.braine.app.logic.Moves
import com.braine.app.logic.N_BACK_SLIPS
import com.braine.app.logic.WordDeck
import com.braine.app.logic.nBackBlock
import com.braine.app.logic.nextClash
import com.braine.app.ui.cardAfterDrag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RoundsTest {
    private fun session(level: Int) = GameSession(GameId.SEQUENCE, Difficulty.NORMAL, level)

    @Test
    fun startingHighCanBeatABestScoreMadeFromLevelOne() {
        val climbed = session(1).apply { repeat(8) { success() } }
        val resumed = session(GameStats(bestLevel = climbed.highestLevel).resumeLevel)
        while (resumed.highestLevel <= climbed.highestLevel) resumed.success()
        assertTrue(resumed.score > climbed.score)
    }

    @Test
    fun skippedLevelsPayNothingUntilARoundIsWon() {
        val s = session(6)
        repeat(3) { s.fail(1000) }
        assertEquals(0, s.score)
    }

    @Test
    fun onlyTheLastMistakeHoldsBackTheEnd() {
        val s = session(1)
        s.fail(1500)
        assertEquals(0L, s.reviewMs)
        s.fail(1500)
        s.fail(1500)
        assertTrue(s.isOver)
        assertEquals(1500L, s.reviewMs)
    }

    @Test
    fun stoppingDoesNotWaitForAnOpenAnswer() {
        val s = session(1).apply { looking = true }
        s.quit()
        assertTrue(s.isOver)
        assertFalse(s.looking)
        assertEquals(0L, s.reviewMs)
    }

    @Test
    fun anNBackBlockCannotBePassedByDoingNothing() {
        for (seed in 0 until 300) for (n in 1..5) {
            val block = nBackBlock(n, Random(seed))
            val matches = (n until block.size).count { block[it] == block[it - n] }
            assertTrue("n=$n seed=$seed matches=$matches", matches > N_BACK_SLIPS)
            assertEquals("n=$n seed=$seed", ((10 + 2 * n) * 0.35f).let { Math.round(it) }, matches)
        }
    }

    @Test
    fun noTileLightsThreeTimesInARow() {
        for (seed in 0 until 300) for (n in 1..12) {
            val block = nBackBlock(n, Random(seed))
            assertTrue("n=$n seed=$seed block=$block", block.windowed(3).none { it.distinct().size == 1 })
        }
    }

    @Test
    fun wordsOfTheLastRoundStayAway() {
        // Every size a round can ask for, on a list just big enough to run out often.
        val deck = WordDeck(List(60) { "w$it" }, Random(3))
        var before = emptySet<String>()
        repeat(200) { round ->
            val now = deck.deal(6 + round % 19)
            assertEquals(now.size, now.toSet().size)
            assertTrue("round $round", now.none { it in before })
            before = now.toSet()
        }
    }

    @Test
    fun colourClashNeverAsksTheSameTwice() {
        val rnd = Random(1)
        var last: Clash? = null
        repeat(2000) {
            val next = nextClash(3, switches = it % 2 == 0, previous = last, rnd = rnd)
            assertNotEquals(last, next)
            last = next
        }
    }

    @Test
    fun aDragIsUndoneAtOnceAndClearingCanBeUndone() {
        val moves = Moves(listOf(0, 0, 0, 0))
        moves.set(0, 1)
        moves.set(1, 2)
        moves.set(2, 2, join = true)
        moves.set(3, 2, join = true)
        moves.clear()
        assertFalse(moves.canClear)
        moves.undo()
        assertEquals(listOf(1, 2, 2, 2), moves.cells)
        moves.undo()
        assertEquals(listOf(1, 0, 0, 0), moves.cells)
        moves.undo()
        assertFalse(moves.canUndo)
        assertEquals(listOf(0, 0, 0, 0), moves.cells)
    }

    @Test
    fun theDealFollowsTheDailyGoal() {
        for (day in 20_000L until 20_400L) {
            val full = BrainState(settings = Settings(dailyGoal = 8)).dailyWorkout(day)
            assertEquals(8, full.toSet().size)
            assertTrue(full.take(3).any { it.skill == Skill.WORKING_MEMORY })
            for (goal in 1..8) {
                assertEquals(full.take(goal), BrainState(settings = Settings(dailyGoal = goal)).dailyWorkout(day))
            }
        }
    }

    @Test
    fun aDragThroughTheHandEndsOnACard() {
        assertEquals("a slow drag ends on the nearest card", 8, cardAfterDrag(from = 5, at = 8.3f, speed = 0f, last = 12))
        assertEquals("a short drag still turns to the next", 6, cardAfterDrag(from = 5, at = 5.3f, speed = 0f, last = 12))
        assertEquals("and to the one before", 4, cardAfterDrag(from = 5, at = 4.7f, speed = 0f, last = 12))
        assertEquals("a touch that barely moved stays", 5, cardAfterDrag(from = 5, at = 5.1f, speed = 0f, last = 12))
        assertEquals("a flick coasts on", 9, cardAfterDrag(from = 5, at = 6f, speed = 20f, last = 12))
        assertEquals("and stops at the last card", 12, cardAfterDrag(from = 10, at = 11f, speed = 60f, last = 12))
        assertEquals(0, cardAfterDrag(from = 0, at = 0f, speed = -30f, last = 12))
    }
}

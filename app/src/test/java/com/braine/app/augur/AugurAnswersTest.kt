package com.braine.app.augur

import com.braine.app.data.BrainState
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.data.GameStats
import com.braine.app.data.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AugurAnswersTest {
    private val today = 20_813L
    private fun answers() = AugurAnswers { today }
    private fun record(game: GameId, day: Long) = SessionRecord(game, Difficulty.NORMAL, 100, 2, day, 0L)

    @Test fun `game is the first of today's workout not played today`() {
        val workout = BrainState().dailyWorkout(today)
        val fresh = answers().game(BrainState())
        assertEquals(workout.first().name, fresh.id)
        assertEquals(workout.first().title, fresh.title)
        assertEquals(workout.first().tagline, fresh.line)
        assertFalse(fresh.played)

        val afterOne = answers().game(BrainState(sessions = listOf(record(workout[0], today))))
        assertEquals(workout[1].name, afterOne.id)
        assertTrue(afterOne.played)
    }

    @Test fun `played counts any game finished today and ignores earlier days`() {
        val workout = BrainState().dailyWorkout(today)
        val other = GameId.entries.first { it != workout[0] }

        val onlyYesterday = answers().game(BrainState(sessions = listOf(record(other, today - 1))))
        assertEquals(workout.first().name, onlyYesterday.id)
        assertFalse(onlyYesterday.played)

        val otherToday = answers().game(BrainState(sessions = listOf(record(other, today))))
        assertTrue(otherToday.played)
        val expected = workout.firstOrNull { it != other } ?: workout.first()
        assertEquals(expected.name, otherToday.id)
    }

    @Test fun `game stays on the first workout game once all three are played`() {
        val workout = BrainState().dailyWorkout(today)
        val answer = answers().game(BrainState(sessions = workout.map { record(it, today) }))
        assertEquals(workout.first().name, answer.id)
        assertTrue(answer.played)
    }

    @Test fun `play extra opens the intro for a game never played`() {
        val open = answers().playOpen(GameId.PAIRS.name, BrainState(), playing = false, lastDifficulty = null)
        assertEquals(PlayOpen.Intro(GameId.PAIRS), open)
    }

    @Test fun `play extra starts a played game at the continue level with the remembered difficulty`() {
        val state = BrainState(stats = mapOf(GameId.PAIRS to GameStats(plays = 2, bestLevel = 5)))
        val open = answers().playOpen(GameId.PAIRS.name, state, playing = false, lastDifficulty = Difficulty.HARD)
        assertEquals(PlayOpen.Play(GameId.PAIRS, Difficulty.HARD, 3), open)

        val justAhead = BrainState(stats = mapOf(GameId.PAIRS to GameStats(plays = 1, bestLevel = 4)))
        assertEquals(
            PlayOpen.Play(GameId.PAIRS, Difficulty.NORMAL, 2),
            answers().playOpen(GameId.PAIRS.name, justAhead, playing = false, lastDifficulty = null),
        )
    }

    @Test fun `play extra starts at level one when there is no continue level`() {
        for (best in listOf(0, 1, 2, 3)) {
            val state = BrainState(stats = mapOf(GameId.PAIRS to GameStats(plays = 1, bestLevel = best)))
            assertEquals(
                PlayOpen.Play(GameId.PAIRS, Difficulty.NORMAL, 1),
                answers().playOpen(GameId.PAIRS.name, state, playing = false, lastDifficulty = null),
            )
        }
    }

    @Test fun `play extra does nothing for unknown names or while a game is being played`() {
        val played = BrainState(stats = mapOf(GameId.PAIRS to GameStats(plays = 1, bestLevel = 4)))
        assertEquals(PlayOpen.None, answers().playOpen("NOT_A_GAME", BrainState(), playing = false, lastDifficulty = null))
        assertEquals(PlayOpen.None, answers().playOpen(null, played, playing = false, lastDifficulty = null))
        assertEquals(PlayOpen.None, answers().playOpen(GameId.PAIRS.name, played, playing = true, lastDifficulty = null))
        assertEquals(PlayOpen.None, answers().playOpen(GameId.N_BACK.name, BrainState(), playing = true, lastDifficulty = null))
    }
}

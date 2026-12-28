package com.braine.app.ascend

import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.data.SessionRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class AscendAnswersTest {
    @Test fun `it tells the rounds from that moment on, each under a key that stays`() {
        val sessions = listOf(1_000L, 2_000L, 3_000L).map { SessionRecord(GameId.N_BACK, Difficulty.NORMAL, 100, 6, 20_815, it) }
        val told = AscendAnswers.since(sessions, 2_000)
        assertEquals(listOf("round:2000", "round:3000"), told.map { it.key })
        assertEquals(mapOf("title" to "N-Back", "level" to 6), told.first().facts)
        assertEquals(told, AscendAnswers.since(sessions, 2_000))
    }
}

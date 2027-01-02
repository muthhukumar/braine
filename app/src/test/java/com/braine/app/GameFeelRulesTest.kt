package com.braine.app

import com.braine.app.logic.SpanCard
import com.braine.app.logic.SpanPhase
import com.braine.app.logic.nBackPace
import com.braine.app.logic.pieceHeld
import com.braine.app.logic.spanCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GameFeelRulesTest {
    @Test fun nBackGetsFasterWithinEachNButKeepsASteadyClock() {
        for (level in 1..30) for (factor in listOf(1.35f, 1f, 0.7f)) {
            val pace = nBackPace(level, factor)
            assertTrue("level=$level factor=$factor", pace.litMs > 0)
            assertTrue("level=$level factor=$factor", pace.litMs < pace.intervalMs)
            assertTrue("level=$level factor=$factor", pace.litMs <= pace.intervalMs / 2)
        }
        assertTrue(nBackPace(2, 1f).intervalMs < nBackPace(1, 1f).intervalMs)
        assertTrue(nBackPace(3, 1f).intervalMs < nBackPace(2, 1f).intervalMs)
        assertEquals(nBackPace(1, 1f), nBackPace(4, 1f))
        assertTrue(nBackPace(1, 0.7f).intervalMs < nBackPace(1, 1f).intervalMs)
        assertTrue(nBackPace(1, 1.35f).intervalMs > nBackPace(1, 1f).intervalMs)
    }

    @Test fun aHeldPieceStaysDownEvenWhenDisabled() {
        assertEquals(true, pieceHeld(down = true, pressed = false, enabled = false))
        assertEquals(true, pieceHeld(down = false, pressed = true, enabled = true))
        assertEquals(false, pieceHeld(down = false, pressed = true, enabled = false))
        assertEquals(false, pieceHeld(down = false, pressed = false, enabled = true))
    }

    @Test fun digitSpanKeepsOneFaceCardWhileShowingDigits() {
        assertEquals(SpanCard.BACK, spanCard(SpanPhase.READY))
        assertEquals(SpanCard.FACE, spanCard(SpanPhase.SHOW))
        assertEquals(SpanCard.SLOTS, spanCard(SpanPhase.INPUT))
        assertEquals(SpanCard.SLOTS, spanCard(SpanPhase.REVIEW))
    }
}

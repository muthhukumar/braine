package com.braine.app

import com.braine.app.logic.Zip
import com.braine.app.logic.ZipDrag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ZipDragTest {
    private val zip = Zip(3, numbers = mapOf(0 to 1, 8 to 2), walls = emptySet(), solution = emptyList())
    private val full = listOf(0, 1, 2, 5, 4, 3, 6, 7, 8)

    private fun filled(): ZipDrag {
        val drag = ZipDrag(zip)
        for (cell in full) drag.touch(cell)
        assertEquals(full, drag.cells)
        return drag
    }

    @Test fun movingBackToTheOriginalTipRestoresTheWholePath() {
        val drag = filled()
        drag.touch(0)
        assertEquals(listOf(0), drag.cells)
        drag.touch(8)
        assertEquals(full, drag.cells)
        assertTrue(drag.cutbacks >= 1)
        assertTrue(drag.restores >= 1)
    }

    @Test fun movingBackIntoTheTailRestoresUpToThatCell() {
        val drag = filled()
        drag.touch(0)
        drag.touch(2)
        assertEquals(listOf(0, 1, 2), drag.cells)
    }

    @Test fun furtherBackThenForwardStillRestores() {
        val drag = filled()
        drag.touch(4)
        assertEquals(listOf(0, 1, 2, 5, 4), drag.cells)
        drag.touch(1)
        assertEquals(listOf(0, 1), drag.cells)
        drag.touch(2)
        assertEquals(listOf(0, 1, 2), drag.cells)
        drag.touch(8)
        assertEquals(full, drag.cells)
    }

    @Test fun aNewBranchCommitsAndForgetsTheOldTail() {
        val zip4 = Zip(4, numbers = mapOf(0 to 1, 15 to 2), walls = emptySet(), solution = emptyList())
        val drag = ZipDrag(zip4)
        val original = listOf(0, 1, 2, 3)
        for (cell in original) drag.touch(cell)
        drag.touch(1)
        assertEquals(listOf(0, 1), drag.cells)
        drag.touch(5)
        assertEquals(listOf(0, 1, 5), drag.cells)
        drag.touch(3)
        assertNotEquals(original, drag.cells)
        assertEquals(0, drag.cells.first())
    }

    @Test fun endingTheGestureCommitsTheCut() {
        val drag = filled()
        drag.touch(4)
        drag.end()
        drag.touch(8)
        assertNotEquals(full, drag.cells)
    }

    @Test fun aWallStillBlocksANewBranchAfterARestore() {
        val walled = Zip(3, numbers = mapOf(0 to 1, 8 to 2), walls = setOf(0 to 3), solution = emptyList())
        val drag = ZipDrag(walled)
        drag.touch(0)
        assertTrue(drag.touch(3) == null)
        assertEquals(listOf(0), drag.cells)
    }

    @Test fun syncDiscardsStaleHistory() {
        val drag = filled()
        drag.touch(4)
        drag.sync(listOf(0, 3))
        drag.touch(8)
        assertNotEquals(full, drag.cells)
        drag.sync(emptyList())
        drag.touch(0)
        assertEquals(listOf(0), drag.cells)
    }
}

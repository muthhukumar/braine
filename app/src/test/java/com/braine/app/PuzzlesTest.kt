package com.braine.app

import com.braine.app.logic.BlindPath
import com.braine.app.logic.Queens
import com.braine.app.logic.Sudoku
import com.braine.app.logic.Tango
import com.braine.app.logic.Zip
import com.braine.app.logic.codeFeedback
import com.braine.app.logic.tallyStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PuzzlesTest {

    @Test fun queensAreUniqueAndFast() {
        for (n in 5..9) repeat(if (n >= 8) 5 else 10) { seed ->
            val start = System.currentTimeMillis()
            val q = Queens.generate(n, Random(seed * 31 + n))
            val ms = System.currentTimeMillis() - start
            assertTrue("n=$n took ${ms}ms", ms < 3000)
            assertEquals(n, q.region.distinct().size)
            assertEquals(1, Queens.solve(n, q.region))
            assertTrue(q.isSolved(q.solutionCells))
        }
    }

    @Test fun queensConflicts() {
        val q = Queens.generate(6, Random(1))
        val sol = q.solutionCells.toList()
        // Two queens in one row clash.
        val r0 = sol.first { it / 6 == 0 }
        val clash = 0 * 6 + (r0 % 6 + 3) % 6
        assertTrue(r0 in q.conflicts(setOf(r0, clash)))
        assertFalse(q.isSolved(sol.drop(1).toSet()))
    }

    @Test fun tangoIsUniqueAndValid() {
        for ((n, links, keep) in listOf(Triple(4, 2, 6), Triple(6, 5, 10), Triple(6, 7, 0))) repeat(10) { seed ->
            val t = Tango.generate(n, links, keep, Random(seed))
            assertTrue(t.isSolved(t.solution))
            assertEquals(1, Tango.count(n, t.givens.copyOf(), t.links, 2, null, null))
            t.givens.forEachIndexed { i, v -> if (v >= 0) assertEquals(t.solution[i], v) }
        }
    }

    @Test fun tangoSpotsTriples() {
        val t = Tango.generate(6, 4, 0, Random(3))
        val grid = IntArray(36) { -1 }
        grid[0] = 0; grid[1] = 0; grid[2] = 0
        assertEquals(setOf(0, 1, 2), t.conflicts(grid).intersect(setOf(0, 1, 2)))
    }

    @Test fun sudokuIsUnique() {
        for ((n, keep) in listOf(4 to 6, 6 to 14, 6 to 0)) repeat(10) { seed ->
            val s = Sudoku.generate(n, keep, Random(seed))
            assertTrue(s.isSolved(s.solution))
            assertEquals(1, Sudoku.count(n, s.boxRows, s.boxCols, s.givens.copyOf(), 2, null, null))
        }
    }

    @Test fun zipSolutionFollowsTheRules() {
        for (n in 4..7) repeat(10) { seed ->
            val z = Zip.generate(n, n + 1, n, Random(seed))
            val path = mutableListOf<Int>()
            for (cell in z.solution) {
                assertTrue(z.canExtend(path, cell))
                path += cell
            }
            assertTrue(z.isSolved(path))
            assertEquals(1, z.numbers[z.solution.first()])
        }
    }

    @Test fun zipRejectsOutOfOrderNumbers() {
        val z = Zip.generate(5, 4, 0, Random(2))
        val two = z.numbers.entries.first { it.value == 2 }.key
        assertFalse(z.canExtend(emptyList(), two))
    }

    @Test fun blindPathStaysOnTheGrid() {
        repeat(50) { seed ->
            val p = BlindPath.generate(4, 10, Random(seed))
            var r = p.start / 4
            var c = p.start % 4
            for (m in p.moves) {
                r += m.dr; c += m.dc
                assertTrue(r in 0..3 && c in 0..3)
            }
            assertEquals(r * 4 + c, p.end)
        }
    }

    @Test fun codeFeedbackCountsPegs() {
        assertEquals(4 to 0, codeFeedback(listOf(0, 1, 2, 3), listOf(0, 1, 2, 3)))
        assertEquals(0 to 4, codeFeedback(listOf(0, 1, 2, 3), listOf(3, 2, 1, 0)))
        assertEquals(1 to 1, codeFeedback(listOf(0, 0, 1, 1), listOf(0, 1, 2, 2)))
        assertEquals(1 to 0, codeFeedback(listOf(0, 1, 2, 3), listOf(0, 0, 0, 0)))
    }

    @Test fun tallyNeverGoesNegative() {
        repeat(50) { seed ->
            val counts = IntArray(4)
            tallyStream(4, 20, departures = true, Random(seed)).forEach {
                counts[it.kind] += it.delta
                assertTrue(counts[it.kind] >= 0)
            }
        }
    }
}

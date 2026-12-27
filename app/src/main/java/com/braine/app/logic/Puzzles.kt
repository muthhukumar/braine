package com.braine.app.logic

import kotlin.math.abs
import kotlin.random.Random

/*
 * Pure puzzle generators and checkers for the logic games. Nothing here touches Compose, so it
 * all runs on a background thread and is unit-tested. Cells are row-major indices (r * n + c).
 */

private fun neighbours(i: Int, n: Int): List<Int> {
    val r = i / n
    val c = i % n
    return buildList {
        if (r > 0) add(i - n)
        if (r < n - 1) add(i + n)
        if (c > 0) add(i - 1)
        if (c < n - 1) add(i + 1)
    }
}

// ---------------------------------------------------------------------------------- Queens

/**
 * LinkedIn-style Queens: one queen in every row, column and colour region, and no two queens
 * touching, not even diagonally. [region] maps each cell to its region; [solution] is the
 * column of the queen in each row. Always has exactly one solution.
 */
class Queens(val n: Int, val region: IntArray, val solution: IntArray) {

    /** Cells that break a rule, given the cells holding a queen. */
    fun conflicts(queens: Set<Int>): Set<Int> {
        val bad = mutableSetOf<Int>()
        val list = queens.toList()
        for (a in list.indices) for (b in a + 1 until list.size) {
            val p = list[a]
            val q = list[b]
            val sameRow = p / n == q / n
            val sameCol = p % n == q % n
            val sameRegion = region[p] == region[q]
            val touching = abs(p / n - q / n) <= 1 && abs(p % n - q % n) <= 1
            if (sameRow || sameCol || sameRegion || touching) { bad += p; bad += q }
        }
        return bad
    }

    fun isSolved(queens: Set<Int>) = queens.size == n && conflicts(queens).isEmpty()

    val solutionCells: Set<Int> get() = solution.indices.map { it * n + solution[it] }.toSet()

    companion object {
        fun generate(n: Int, rnd: Random = Random): Queens {
            while (true) {
                val sol = queenPlacement(n, rnd) ?: continue
                val region = growRegions(n, sol, rnd)
                if (makeUnique(n, region, sol, rnd)) return Queens(n, region, sol)
            }
        }

        /** Counts solutions up to [limit]; fills [first] with one that differs from [avoid], if any. */
        fun solve(n: Int, region: IntArray, limit: Int = 2, avoid: IntArray? = null, first: IntArray? = null): Int {
            val cols = BooleanArray(n)
            val regions = BooleanArray(n)
            val pick = IntArray(n)
            var count = 0
            fun go(r: Int) {
                if (count >= limit) return
                if (r == n) {
                    count++
                    if (first != null && (avoid == null || !pick.contentEquals(avoid))) pick.copyInto(first)
                    return
                }
                for (c in 0 until n) {
                    val g = region[r * n + c]
                    if (cols[c] || regions[g]) continue
                    if (r > 0 && abs(pick[r - 1] - c) <= 1) continue
                    cols[c] = true; regions[g] = true; pick[r] = c
                    go(r + 1)
                    cols[c] = false; regions[g] = false
                }
            }
            go(0)
            return count
        }

        private fun queenPlacement(n: Int, rnd: Random): IntArray? {
            val pick = IntArray(n)
            val used = BooleanArray(n)
            fun go(r: Int): Boolean {
                if (r == n) return true
                for (c in (0 until n).shuffled(rnd)) {
                    if (used[c] || (r > 0 && abs(pick[r - 1] - c) <= 1)) continue
                    used[c] = true; pick[r] = c
                    if (go(r + 1)) return true
                    used[c] = false
                }
                return false
            }
            return if (go(0)) pick else null
        }

        /** Grows one region from each queen by random flood fill. */
        private fun growRegions(n: Int, sol: IntArray, rnd: Random): IntArray {
            val region = IntArray(n * n) { -1 }
            for (r in 0 until n) region[r * n + sol[r]] = r
            var left = n * n - n
            while (left > 0) {
                val g = rnd.nextInt(n)
                val frontier = (0 until n * n).filter { region[it] == -1 && neighbours(it, n).any { nb -> region[nb] == g } }
                if (frontier.isEmpty()) continue
                region[frontier.random(rnd)] = g
                left--
            }
            return region
        }

        /**
         * Nudges region borders until only [sol] fits: whenever another solution exists, one of
         * its queens' cells is handed to a neighbouring region, which breaks that solution.
         */
        private fun makeUnique(n: Int, region: IntArray, sol: IntArray, rnd: Random): Boolean {
            val queenCells = sol.indices.map { it * n + sol[it] }.toSet()
            val other = IntArray(n)
            repeat(n * n * 3) {
                if (solve(n, region, 2, sol, other) == 1) return true
                val candidates = other.indices.map { it * n + other[it] }.filter { it !in queenCells }.shuffled(rnd)
                var moved = false
                for (cell in candidates) {
                    val targets = neighbours(cell, n).map { region[it] }.filter { it != region[cell] }.distinct().shuffled(rnd)
                    for (t in targets) {
                        val old = region[cell]
                        region[cell] = t
                        if (connected(n, region, old)) { moved = true; break }
                        region[cell] = old
                    }
                    if (moved) break
                }
                if (!moved) return false
            }
            return false
        }

        private fun connected(n: Int, region: IntArray, g: Int): Boolean {
            val cells = region.indices.filter { region[it] == g }
            if (cells.isEmpty()) return false
            val seen = mutableSetOf(cells[0])
            val stack = ArrayDeque(listOf(cells[0]))
            while (stack.isNotEmpty()) {
                val c = stack.removeLast()
                for (nb in neighbours(c, n)) if (region[nb] == g && seen.add(nb)) stack.addLast(nb)
            }
            return seen.size == cells.size
        }
    }
}

// ----------------------------------------------------------------------------------- Tango

/** A "=" or "×" sign between two side-by-side cells. [b] is right of or below [a]. */
data class Link(val a: Int, val b: Int, val same: Boolean)

/**
 * LinkedIn-style Tango: fill every cell with a sun (0) or moon (1). No more than two of a kind
 * next to each other in a row or column, every row and column has as many suns as moons, "="
 * cells match and "×" cells differ. [givens] holds the fixed cells (-1 = empty).
 */
class Tango(val n: Int, val givens: IntArray, val links: List<Link>, val solution: IntArray) {

    /** Cells taking part in a broken rule. [grid] uses -1 for empty. */
    fun conflicts(grid: IntArray): Set<Int> {
        val bad = mutableSetOf<Int>()
        for (line in lines(n)) {
            for (k in 0..line.size - 3) {
                val v = grid[line[k]]
                if (v >= 0 && grid[line[k + 1]] == v && grid[line[k + 2]] == v) bad += line.subList(k, k + 3)
            }
            for (v in 0..1) if (line.count { grid[it] == v } > n / 2) bad += line.filter { grid[it] == v }
        }
        for (l in links) {
            val x = grid[l.a]
            val y = grid[l.b]
            if (x >= 0 && y >= 0 && (x == y) != l.same) { bad += l.a; bad += l.b }
        }
        return bad
    }

    fun isSolved(grid: IntArray) = grid.none { it < 0 } && conflicts(grid).isEmpty()

    companion object {
        fun generate(n: Int, linkCount: Int, keepGivens: Int, rnd: Random = Random): Tango {
            val sol = IntArray(n * n)
            check(count(n, IntArray(n * n) { -1 }, emptyList(), 1, rnd, sol) == 1)
            val pairs = (0 until n * n).flatMap { i ->
                buildList {
                    if (i % n < n - 1) add(i to i + 1)
                    if (i / n < n - 1) add(i to i + n)
                }
            }.shuffled(rnd)
            val links = pairs.take(linkCount).map { (a, b) -> Link(a, b, sol[a] == sol[b]) }
            val givens = sol.copyOf()
            for (cell in (0 until n * n).shuffled(rnd)) {
                if (givens.count { it >= 0 } <= keepGivens) break
                val v = givens[cell]
                givens[cell] = -1
                if (count(n, givens.copyOf(), links, 2, null, null) != 1) givens[cell] = v
            }
            return Tango(n, givens, links, sol)
        }

        private fun lines(n: Int): List<List<Int>> =
            (0 until n).map { r -> (0 until n).map { r * n + it } } +
                (0 until n).map { c -> (0 until n).map { it * n + c } }

        /** Backtracking count of completions of [grid] up to [limit]; copies the first into [out]. */
        fun count(n: Int, grid: IntArray, links: List<Link>, limit: Int, rnd: Random?, out: IntArray?): Int {
            val byCell = HashMap<Int, MutableList<Link>>()
            links.forEach { byCell.getOrPut(it.a) { mutableListOf() } += it; byCell.getOrPut(it.b) { mutableListOf() } += it }
            val fixed = grid.map { it >= 0 }
            var found = 0
            fun ok(i: Int): Boolean {
                val r = i / n
                val c = i % n
                val v = grid[i]
                var rowCount = 0
                var colCount = 0
                for (k in 0 until n) {
                    if (grid[r * n + k] == v) rowCount++
                    if (grid[k * n + c] == v) colCount++
                }
                if (rowCount > n / 2 || colCount > n / 2) return false
                fun at(rr: Int, cc: Int) = if (rr in 0 until n && cc in 0 until n) grid[rr * n + cc] else -2
                for (d in -2..0) {
                    if ((0..2).all { at(r, c + d + it) == v }) return false
                    if ((0..2).all { at(r + d + it, c) == v }) return false
                }
                for (l in byCell[i].orEmpty()) {
                    val o = if (l.a == i) grid[l.b] else grid[l.a]
                    if (o >= 0 && (o == v) != l.same) return false
                }
                return true
            }
            fun go(i: Int) {
                if (found >= limit) return
                if (i == n * n) {
                    found++
                    if (out != null && found == 1) grid.copyInto(out)
                    return
                }
                if (fixed[i]) {
                    if (ok(i)) go(i + 1)
                    return
                }
                val order = if (rnd != null && rnd.nextBoolean()) intArrayOf(1, 0) else intArrayOf(0, 1)
                for (v in order) {
                    grid[i] = v
                    if (ok(i)) go(i + 1)
                    grid[i] = -1
                }
            }
            go(0)
            return found
        }
    }
}

// ------------------------------------------------------------------------------ Mini Sudoku

/**
 * An n×n Sudoku with [boxRows]×[boxCols] boxes (4×4 with 2×2, 6×6 with 2×3). [givens] uses 0
 * for empty. Always has exactly one solution.
 */
class Sudoku(val n: Int, val boxRows: Int, val boxCols: Int, val givens: IntArray, val solution: IntArray) {

    private fun box(i: Int) = (i / n / boxRows) * (n / boxCols) + (i % n / boxCols)

    fun conflicts(grid: IntArray): Set<Int> {
        val bad = mutableSetOf<Int>()
        for (a in grid.indices) {
            if (grid[a] == 0) continue
            for (b in a + 1 until grid.size) {
                if (grid[b] != grid[a]) continue
                if (a / n == b / n || a % n == b % n || box(a) == box(b)) { bad += a; bad += b }
            }
        }
        return bad
    }

    fun isSolved(grid: IntArray) = grid.none { it == 0 } && conflicts(grid).isEmpty()

    companion object {
        fun generate(n: Int, keepGivens: Int, rnd: Random = Random): Sudoku {
            val (br, bc) = if (n == 4) 2 to 2 else 2 to 3
            val sol = IntArray(n * n)
            check(count(n, br, bc, IntArray(n * n), 1, rnd, sol) == 1)
            val givens = sol.copyOf()
            for (cell in (0 until n * n).shuffled(rnd)) {
                if (givens.count { it > 0 } <= keepGivens) break
                val v = givens[cell]
                givens[cell] = 0
                if (count(n, br, bc, givens.copyOf(), 2, null, null) != 1) givens[cell] = v
            }
            return Sudoku(n, br, bc, givens, sol)
        }

        fun count(n: Int, br: Int, bc: Int, grid: IntArray, limit: Int, rnd: Random?, out: IntArray?): Int {
            var found = 0
            fun fits(i: Int, v: Int): Boolean {
                val r = i / n
                val c = i % n
                for (k in 0 until n) if (grid[r * n + k] == v || grid[k * n + c] == v) return false
                val r0 = r / br * br
                val c0 = c / bc * bc
                for (rr in r0 until r0 + br) for (cc in c0 until c0 + bc) if (grid[rr * n + cc] == v) return false
                return true
            }
            fun go(i: Int) {
                if (found >= limit) return
                if (i == n * n) {
                    found++
                    if (out != null && found == 1) grid.copyInto(out)
                    return
                }
                if (grid[i] != 0) return go(i + 1)
                val values = (1..n).toList().let { if (rnd != null) it.shuffled(rnd) else it }
                for (v in values) {
                    if (!fits(i, v)) continue
                    grid[i] = v
                    go(i + 1)
                    grid[i] = 0
                }
            }
            go(0)
            return found
        }
    }
}

// ------------------------------------------------------------------------------------- Zip

/**
 * LinkedIn-style Zip: draw one line through every cell, passing the numbered cells in order
 * and never crossing a wall. [numbers] maps a cell to its number (1…k); [walls] holds blocked
 * edges as sorted cell pairs. Any path that follows the rules wins, not only [solution].
 */
class Zip(val n: Int, val numbers: Map<Int, Int>, val walls: Set<Pair<Int, Int>>, val solution: List<Int>) {

    val last: Int = numbers.values.max()

    fun blocked(a: Int, b: Int) = (minOf(a, b) to maxOf(a, b)) in walls

    /** Whether the line may step from its end onto [next]. */
    fun canExtend(path: List<Int>, next: Int): Boolean {
        val end = path.lastOrNull() ?: return numbers[next] == 1
        if (next in path || next !in neighbours(end, n) || blocked(end, next)) return false
        if (numbers[end] == last) return false
        val want = path.mapNotNull { numbers[it] }.maxOrNull()?.plus(1) ?: 1
        val num = numbers[next]
        return num == null || num == want
    }

    fun isSolved(path: List<Int>) = path.size == n * n && numbers[path.last()] == last

    companion object {
        fun generate(n: Int, count: Int, wallCount: Int, rnd: Random = Random): Zip {
            val path = hamiltonian(n, rnd)
            val inner = (1 until path.size - 1).shuffled(rnd).take((count - 2).coerceAtLeast(0)).sorted()
            val stops = listOf(0) + inner + listOf(path.size - 1)
            val numbers = stops.withIndex().associate { (k, idx) -> path[idx] to k + 1 }
            val used = path.zipWithNext().map { (a, b) -> minOf(a, b) to maxOf(a, b) }.toSet()
            val free = (0 until n * n).flatMap { i -> neighbours(i, n).filter { it > i }.map { i to it } }
                .filter { it !in used }.shuffled(rnd)
            return Zip(n, numbers, free.take(wallCount).toSet(), path)
        }

        /** A random path through every cell (randomised Warnsdorff walk with backtracking). */
        private fun hamiltonian(n: Int, rnd: Random): List<Int> {
            while (true) {
                val seen = BooleanArray(n * n)
                val path = mutableListOf<Int>()
                var budget = 20_000
                fun go(cell: Int): Boolean {
                    if (--budget < 0) return false
                    seen[cell] = true
                    path += cell
                    if (path.size == n * n) return true
                    val next = neighbours(cell, n).filter { !seen[it] }.shuffled(rnd)
                        .sortedBy { nb -> neighbours(nb, n).count { !seen[it] } }
                    for (nb in next) if (go(nb)) return true
                    seen[cell] = false
                    path.removeAt(path.lastIndex)
                    return false
                }
                if (go(rnd.nextInt(n * n))) return path
            }
        }
    }
}

// --------------------------------------------------------------------------- Working memory

enum class Dir(val dr: Int, val dc: Int, val arrow: String) {
    UP(-1, 0, "↑"), DOWN(1, 0, "↓"), LEFT(0, -1, "←"), RIGHT(0, 1, "→"),
}

/** Blind Path: start somewhere on a grid, follow [moves] in your head, tap where you end up. */
class BlindPath(val n: Int, val start: Int, val moves: List<Dir>) {
    /** Every cell of the walk, from [start] to [end]. */
    val cells: List<Int> = moves.runningFold(start) { at, d -> (at / n + d.dr) * n + (at % n + d.dc) }
    val end: Int = cells.last()

    companion object {
        fun generate(n: Int, steps: Int, rnd: Random = Random): BlindPath {
            val start = rnd.nextInt(n * n)
            val moves = mutableListOf<Dir>()
            var r = start / n
            var c = start % n
            repeat(steps) {
                val options = Dir.entries.filter { d ->
                    r + d.dr in 0 until n && c + d.dc in 0 until n &&
                        // Going straight back is too easy to cancel out; allow it only rarely.
                        (moves.isEmpty() || d.dr != -moves.last().dr || d.dc != -moves.last().dc || rnd.nextInt(6) == 0)
                }
                val d = options.random(rnd)
                moves += d
                r += d.dr
                c += d.dc
            }
            return BlindPath(n, start, moves)
        }
    }
}

/** Mastermind feedback: pegs of the right colour in the right place, and right colour elsewhere. */
fun codeFeedback(code: List<Int>, guess: List<Int>): Pair<Int, Int> {
    val exact = code.indices.count { code[it] == guess[it] }
    val common = code.groupingBy { it }.eachCount().entries.sumOf { (colour, k) -> minOf(k, guess.count { it == colour }) }
    return exact to common - exact
}

fun secretCode(length: Int, colours: Int, repeats: Boolean, rnd: Random = Random): List<Int> =
    if (repeats) List(length) { rnd.nextInt(colours) } else (0 until colours).shuffled(rnd).take(length)

/** One item in a Tally stream: a [kind] arriving (+1) or leaving (-1). */
data class TallyItem(val kind: Int, val delta: Int)

/** A stream of arrivals and departures; never lets a count drop below zero. */
fun tallyStream(kinds: Int, length: Int, departures: Boolean, rnd: Random = Random): List<TallyItem> {
    val counts = IntArray(kinds)
    return List(length) {
        val kind = rnd.nextInt(kinds)
        val leave = departures && counts[kind] > 0 && rnd.nextInt(4) == 0
        counts[kind] += if (leave) -1 else 1
        TallyItem(kind, if (leave) -1 else 1)
    }
}

package com.braine.app.logic

import kotlin.math.abs

/**
 * Pure editor for one Zip stroke. The UI feeds touched cells and writes the returned path into
 * [Moves]; it keeps all path rules out of Compose.
 *
 * A touch on a cell already in the line trims the line back to it, but remembers the trimmed tail
 * while the finger stays down. Moving back into that tail restores the old route up to the cell
 * touched, so an accidental visit to the start or middle does not wipe the whole path. Lifting the
 * finger or branching into a new cell commits the trim.
 */
class ZipDrag(private val zip: Zip) {
    var cells: List<Int> = emptyList()
        private set
    var cutbacks: Int = 0
        private set
    var restores: Int = 0
        private set

    /** The intact path just before the first trim in this gesture, while a trim can still be undone. */
    private var uncut: List<Int>? = null

    /** The path after touching [cell], or null when the touch changes nothing. */
    fun touch(cell: Int): List<Int>? {
        val before = cells
        val path = cells.toMutableList()

        val at = path.indexOf(cell)
        if (at >= 0) {
            if (at == path.lastIndex) return null
            if (uncut == null) uncut = path.toList()
            path.subList(at + 1, path.size).clear()
            cutbacks++
            cells = path
            return if (cells != before) cells else null
        }

        val saved = uncut
        if (saved != null && path == saved.subList(0, path.size)) {
            val idx = saved.indexOf(cell)
            if (idx > path.lastIndex) {
                while (path.size <= idx) path += saved[path.size]
                restores++
                cells = path
                return if (cells != before) cells else null
            }
            if (idx in 0 until path.lastIndex) {
                path.subList(idx + 1, path.size).clear()
                cutbacks++
                cells = path
                return if (cells != before) cells else null
            }
        }

        if (path.isEmpty()) {
            if (!zip.canExtend(path, cell)) return null
            cells = listOf(cell)
            return cells
        }

        var restored = false
        while (path.last() != cell) {
            val end = path.last()
            val dr = cell / zip.n - end / zip.n
            val dc = cell % zip.n - end % zip.n
            val next = if (abs(dr) >= abs(dc)) end + zip.n * Integer.signum(dr) else end + Integer.signum(dc)
            val tail = uncut
            if (tail != null && path == tail.subList(0, path.size)) {
                val idx = tail.indexOf(next)
                if (idx > path.lastIndex) {
                    while (path.size <= idx) path += tail[path.size]
                    restored = true
                    continue
                }
            }
            if (!zip.canExtend(path, next)) break
            if (tail != null && next !in tail) uncut = null
            path += next
        }
        cells = path
        if (cells != before) {
            if (restored) restores++
            return cells
        }
        return null
    }

    /** Lifts the finger: a trim that was not restored becomes the new path. */
    fun end() {
        uncut = null
    }

    /** Keeps the editor in step when an outside action (undo/clear) changed the board. */
    fun sync(current: List<Int>) {
        if (current != cells) {
            cells = current
            uncut = null
        }
    }
}

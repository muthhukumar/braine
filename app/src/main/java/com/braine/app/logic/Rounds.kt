package com.braine.app.logic

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import kotlin.random.Random

/*
 * The rules that decide what a round of the quick games asks, apart from how it looks.
 */

// -------------------------------------------------------------------------------- N-Back

/** Mistakes a block forgives. */
const val N_BACK_SLIPS = 2

/**
 * One N-back block: positions on a 3×3 grid. The number of matches is fixed, and always more than
 * [N_BACK_SLIPS], so a block can't be passed by never answering.
 */
fun nBackBlock(n: Int, rnd: Random = Random): List<Int> {
    val total = 10 + 2 * n
    val matches = (n until total).shuffled(rnd).take((total * 0.35f).roundToInt()).toSet()
    val out = mutableListOf<Int>()
    for (i in 0 until total) {
        out += if (i in matches) out[i - n]
        else (0 until 9).filter { (i < n || it != out[i - n]) && it != out.lastOrNull() }.random(rnd)
    }
    return out
}

// ------------------------------------------------------------------------------ Pattern Grid

/** Wrong tiles a pattern of [tiles] forgives: none while it's small, then one for every five. */
fun patternSlips(tiles: Int) = tiles / 5

// ------------------------------------------------------------------------------- Word Recall

/**
 * Deals words so that none comes back in the next round. A word seen a minute ago would otherwise
 * turn up as a wrong answer, and "I did see that one" would cost a life.
 */
class WordDeck(private val words: List<String>, private val rnd: Random = Random) {
    private val left = ArrayDeque<String>()
    private var last = emptySet<String>()

    fun deal(count: Int): List<String> {
        if (left.size < count) left += (words - left.toSet() - last).shuffled(rnd)
        return List(count) { left.removeFirst() }.also { last = it.toSet() }
    }
}

// ------------------------------------------------------------------------------- Color Clash

/** A word written in an ink, both as an index into the colours in play. [byWord] asks for the word. */
data class Clash(val word: Int, val ink: Int, val byWord: Boolean)

/** The next question. Never the same as [previous]: the screen wouldn't change, only the clock. */
fun nextClash(colours: Int, switches: Boolean, previous: Clash?, rnd: Random = Random): Clash {
    while (true) {
        val word = rnd.nextInt(colours)
        val ink = if (rnd.nextFloat() < 0.75f) (word + 1 + rnd.nextInt(colours - 1)) % colours else word
        val next = Clash(word, ink, byWord = switches && rnd.nextFloat() < 0.3f)
        if (next != previous) return next
    }
}

// ------------------------------------------------------------------------------ Logic puzzles

/** The player's work on a puzzle board, one number per cell, with every earlier state kept for undo. */
class Moves(private val start: List<Int>) {
    private val past = mutableStateListOf<List<Int>>()

    var cells by mutableStateOf(start)
        private set
    val canUndo get() = past.isNotEmpty()
    val canClear get() = cells != start

    /** Changes the board. [join] adds to the move before, so a whole drag is undone at once. */
    fun play(next: List<Int>, join: Boolean = false) {
        if (next == cells) return
        if (!join) past += cells
        cells = next
    }

    /** Sets one cell. */
    fun set(cell: Int, value: Int, join: Boolean = false) =
        play(cells.toMutableList().also { it[cell] = value }, join)

    /** Empties the board. It is a move like any other, so it can be undone. */
    fun clear() = play(start)

    fun undo() {
        if (past.isNotEmpty()) cells = past.removeAt(past.lastIndex)
    }
}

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

/** Mistakes a block forgives. */
const val N_BACK_SLIPS = 2

/** How fast one N-back trial runs: the fixed gap between tile onsets and how long the tile is lit. */
data class NBackPace(val intervalMs: Long, val litMs: Long)

/**
 * One pace for each level inside its N: steadily faster to look at and respond to. The interval
 * never depends on when the player taps, so the rhythm stays steady. [timeFactor] is the
 * difficulty's clock scale (Easy > 1, Hard < 1).
 */
fun nBackPace(level: Int, timeFactor: Float): NBackPace {
    val base = longArrayOf(1900L, 1650L, 1450L)[(level - 1).coerceAtLeast(0) % 3]
    val interval = (base * timeFactor).toLong()
    val lit = minOf((550L * timeFactor).toLong(), interval / 2).coerceAtLeast(1L)
    return NBackPace(interval, lit)
}

/**
 * One N-back block: positions on a 3×3 grid. The number of matches is fixed, and always more than
 * [N_BACK_SLIPS], so a block can't be passed by never answering.
 */
fun nBackBlock(n: Int, rnd: Random = Random): List<Int> {
    val total = 10 + 2 * n
    val slots = total - n
    // Space matches apart: back-to-back matches copy from close together and can light the
    // same tile three times in a row, which reads as the game skipping or sticking.
    val count = minOf((total * 0.35f).roundToInt(), (slots + 1) / 2)
    val starts = (0 until slots - count + 1).shuffled(rnd).take(count).sorted()
    val matches = starts.mapIndexed { t, p -> n + p + t }.toSet()
    val out = mutableListOf<Int>()
    for (i in 0 until total) {
        out += if (i in matches) out[i - n]
        else (0 until 9).filter { (i < n || it != out[i - n]) && it != out.lastOrNull() }.random(rnd)
    }
    return out
}

/** Wrong tiles a pattern of [tiles] forgives: none while it's small, then one for every five. */
fun patternSlips(tiles: Int) = tiles / 5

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

/** The player's work on a puzzle board, one number per cell, with every earlier state kept for undo. */
class Moves(private val start: List<Int>) {
    private val past = mutableStateListOf<List<Int>>()

    var cells by mutableStateOf(start)
        private set
    val canUndo get() = past.isNotEmpty()
    val canClear get() = cells != start

    /** Activity counters for tuning; they never change what the board accepts. */
    var edits = 0
        private set
    var undos = 0
        private set
    var clears = 0
        private set

    /** Changes the board. [join] adds to the move before, so a whole drag is undone at once. */
    fun play(next: List<Int>, join: Boolean = false) {
        if (next == cells) return
        edits++
        if (!join) past += cells
        cells = next
    }

    fun set(cell: Int, value: Int, join: Boolean = false) =
        play(cells.toMutableList().also { it[cell] = value }, join)

    /** Empties the board. It is a move like any other, so it can be undone. */
    fun clear() {
        if (cells == start) return
        clears++
        play(start)
    }

    fun undo() {
        if (past.isNotEmpty()) {
            cells = past.removeAt(past.lastIndex)
            undos++
        }
    }
}

/** Whether a piece should be shown held down: a sticky state stays down even when disabled; a finger only presses an enabled piece. */
fun pieceHeld(down: Boolean, pressed: Boolean, enabled: Boolean) = down || (enabled && pressed)

/** What sits in the middle of a digit span round. Digits change on one face card, never on a card back between them. */
enum class SpanPhase { READY, SHOW, INPUT, REVIEW }

enum class SpanCard { BACK, FACE, SLOTS }

fun spanCard(phase: SpanPhase): SpanCard = when (phase) {
    SpanPhase.READY -> SpanCard.BACK
    SpanPhase.SHOW -> SpanCard.FACE
    SpanPhase.INPUT, SpanPhase.REVIEW -> SpanCard.SLOTS
}

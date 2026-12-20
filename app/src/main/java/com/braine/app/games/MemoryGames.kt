package com.braine.app.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.braine.app.logic.BlindPath
import com.braine.app.logic.TallyItem
import com.braine.app.logic.codeFeedback
import com.braine.app.logic.secretCode
import com.braine.app.logic.tallyStream
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveKeypad
import com.muthukumar.weave.components.WeaveText

// ------------------------------------------------------------------------------ Blind Path

private enum class PathPhase { READY, MOVES, ANSWER, DONE }

/** Remember a start square, follow arrows in your head, tap where you end up. */
@Composable
fun BlindPathGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var puzzle by remember { mutableStateOf(BlindPath.generate(4, 3)) }
    var phase by remember { mutableStateOf(PathPhase.READY) }
    var step by remember { mutableIntStateOf(-1) }
    var tapped by remember { mutableStateOf<Int?>(null) }
    // From level 6 the start square disappears once the arrows begin.
    val hideStart = session.level >= 6

    LaunchedEffect(round) {
        val level = session.level
        puzzle = BlindPath.generate(if (level <= 4) 4 else 5, 2 + level)
        tapped = null
        step = -1
        phase = PathPhase.READY
        session.delayPlay(session.t(1400))
        phase = PathPhase.MOVES
        val on = session.t((850 - level * 25L).coerceAtLeast(450))
        for (i in puzzle.moves.indices) {
            step = i
            session.delayPlay(on)
            step = -1
            session.delayPlay(session.t(220))
        }
        phase = PathPhase.ANSWER
    }

    LaunchedEffect(phase) {
        if (phase == PathPhase.DONE && !session.isOver) {
            session.delayPlay(if (tapped == puzzle.end) 800 else 1900)
            round++
        }
    }

    val arrowTransition = Weave.motion.fadeThrough()
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PhaseLabel(
            when (phase) {
                PathPhase.READY -> "Remember the start"
                PathPhase.MOVES -> "Move in your head…"
                PathPhase.ANSWER -> "Where did you end up?"
                PathPhase.DONE -> if (tapped == puzzle.end) "Spot on!" else "You'd have ended here"
            },
            color = when {
                phase == PathPhase.DONE && tapped != puzzle.end -> Weave.colors.dangerText
                phase == PathPhase.DONE -> Weave.colors.successText
                phase == PathPhase.ANSWER -> Weave.colors.paletteColor(1)
                else -> Weave.colors.textSecondary
            },
        )
        Box(
            Modifier.fillMaxWidth().height(Weave.space.space18 + Weave.space.space10),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(
                targetState = step,
                transitionSpec = { arrowTransition },
                label = "arrow",
            ) { s ->
                if (s >= 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        WeaveText(puzzle.moves[s].arrow, style = Weave.type.numeral, color = Weave.colors.warning)
                        WeaveText(
                            "${s + 1} / ${puzzle.moves.size}",
                            style = Weave.type.caption,
                            color = Weave.colors.textSecondary,
                        )
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            TileGrid(
                size = puzzle.n,
                enabled = phase == PathPhase.ANSWER,
                litColor = Weave.colors.warning,
                stateOf = { i ->
                    when (phase) {
                        PathPhase.READY -> if (i == puzzle.start) TileState.LIT else TileState.IDLE
                        PathPhase.MOVES -> if (i == puzzle.start && !hideStart) TileState.LIT else TileState.IDLE
                        PathPhase.ANSWER -> TileState.IDLE
                        PathPhase.DONE -> when (i) {
                            puzzle.end -> if (tapped == i) TileState.CORRECT else TileState.MISSED
                            tapped -> TileState.WRONG
                            puzzle.start -> TileState.SELECTED
                            else -> TileState.IDLE
                        }
                    }
                },
                onTap = { i ->
                    tapped = i
                    phase = PathPhase.DONE
                    if (i == puzzle.end) session.success(points = 10) else session.fail()
                },
            )
        }
        Spacer(Modifier.height(Weave.space.space4))
    }
}

// ----------------------------------------------------------------------------- Code Breaker

private data class Guess(val pegs: List<Int>, val exact: Int, val near: Int)

/** Mastermind. From level 5 older guesses are covered, so their clues must be remembered. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CodeBreakerGame(session: GameSession) {
    val haptics = Weave.haptics
    val codeColors = listOf(
        Weave.colors.paletteColor(2),
        Weave.colors.paletteColor(1),
        Weave.colors.warning,
        Weave.colors.paletteColor(3),
        Weave.colors.paletteColor(0),
        Weave.colors.paletteColor(5),
        Weave.colors.paletteColor(6),
    )
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { session.level }
    val length = if (level <= 2) 3 else if (level <= 6) 4 else 5
    val colours = (3 + (level + 1) / 2).coerceAtMost(codeColors.size).coerceAtLeast(length + 1)
    val maxGuesses = if (length == 5) 9 else 8
    val visible = if (level >= 5) 2 else Int.MAX_VALUE
    val code = remember(round) { secretCode(length, colours, repeats = level >= 6) }
    val guesses = remember(round) { mutableStateListOf<Guess>() }
    val current = remember(round) { mutableStateListOf<Int?>(*arrayOfNulls(length)) }
    var outcome by remember(round) { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(outcome) {
        if (outcome != null && !session.isOver) {
            session.delayPlay(if (outcome == true) 1400 else 2600)
            round++
        }
    }

    fun check() {
        val pegs = current.map { it!! }
        val (exact, near) = codeFeedback(code, pegs)
        guesses += Guess(pegs, exact, near)
        for (i in current.indices) current[i] = null
        when {
            exact == length -> {
                outcome = true
                session.success(points = 10 + (maxGuesses - guesses.size) * 3)
            }
            guesses.size >= maxGuesses -> {
                outcome = false
                session.fail()
            }
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PhaseLabel(
            when (outcome) {
                true -> "Cracked in ${guesses.size}!"
                false -> "Out of guesses — the code was"
                null -> "Guess ${guesses.size + 1} of $maxGuesses · $length pegs" + if (level >= 6) " · repeats allowed" else ""
            },
            color = when (outcome) {
                true -> Weave.colors.successText
                false -> Weave.colors.dangerText
                null -> Weave.colors.textSecondary
            },
        )
        if (outcome != null) {
            PegRow(code, size = Weave.size.iconXl, colors = codeColors)
            Spacer(Modifier.height(Weave.space.space3))
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WeaveText("● right colour, right spot", style = Weave.type.callout, color = Weave.colors.textSecondary)
                WeaveText("○ right colour, wrong spot", style = Weave.type.callout, color = Weave.colors.textSecondary)
            }
        }
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space1, Alignment.Bottom),
        ) {
            guesses.forEachIndexed { k, g ->
                val hidden = outcome == null && guesses.size - k > visible
                WeaveSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Weave.shapes.control,
                    ground = Weave.colors.surface,
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3, vertical = Weave.space.space1),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WeaveText(
                            "${k + 1}",
                            modifier = Modifier.width(Weave.space.space6),
                            style = Weave.type.caption,
                            color = Weave.colors.textTertiary,
                        )
                        if (hidden) {
                            WeaveText(
                                "remember it?",
                                modifier = Modifier.weight(1f),
                                style = Weave.type.callout,
                                color = Weave.colors.textTertiary,
                            )
                        } else {
                            Box(Modifier.weight(1f)) { PegRow(g.pegs, size = Weave.space.space6, colors = codeColors) }
                            Clues(g.exact, g.near, length)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(Weave.space.space3))
        // The guess being built: tap a slot to empty it.
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
            current.forEachIndexed { i, c ->
                WeaveSurface(
                    action = WeaveAction.Click(
                        onClick = {
                            haptics.tick()
                            current[i] = null
                        },
                        label = "Empty slot ${i + 1}",
                    ),
                    indication = WeaveIndication.PressScale,
                    enabled = outcome == null,
                    modifier = Modifier
                        .size(Weave.size.touchMin)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "Slot ${i + 1}, " + if (c == null) "empty" else "colour ${c + 1}"
                        },
                    shape = Weave.shapes.round,
                    ground = Color.Transparent,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveSurface(
                        modifier = Modifier.size(Weave.space.space10),
                        shape = Weave.shapes.round,
                        ground = c?.let { codeColors[it] } ?: Weave.colors.surfaceRaised,
                        border = Weave.colors.borderStrong,
                        borderWidth = Weave.stroke.emphasis,
                    ) {}
                }
            }
        }
        Spacer(Modifier.height(Weave.space.space2))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            for (c in 0 until colours) {
                WeaveSurface(
                    action = WeaveAction.Click(
                        onClick = {
                            haptics.tick()
                            val slot = current.indexOfFirst { it == null }
                            if (slot >= 0) current[slot] = c
                        },
                        label = "Colour ${c + 1}",
                    ),
                    indication = WeaveIndication.PressScale,
                    enabled = outcome == null,
                    modifier = Modifier
                        .size(Weave.size.touchMin)
                        .semantics(mergeDescendants = true) { contentDescription = "Colour ${c + 1}" },
                    shape = Weave.shapes.round,
                    ground = Color.Transparent,
                    contentAlignment = Alignment.Center,
                ) {
                    WeaveSurface(
                        modifier = Modifier.size(Weave.space.space8),
                        shape = Weave.shapes.round,
                        ground = codeColors[c],
                    ) {}
                }
            }
        }
        Spacer(Modifier.height(Weave.space.space3))
        WeaveButton(
            text = "Check",
            onClick = ::check,
            modifier = Modifier.fillMaxWidth(),
            enabled = outcome == null && current.none { it == null },
            size = WeaveButtonSize.Large,
            fullWidth = true,
        )
        Spacer(Modifier.height(Weave.space.space4))
    }
}

@Composable
private fun PegRow(pegs: List<Int>, size: Dp, colors: List<Color>) {
    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
        pegs.forEach { WeaveSurface(Modifier.size(size), shape = Weave.shapes.round, ground = colors[it]) {} }
    }
}

/** ● right colour, right place; ○ right colour, wrong place. */
@Composable
private fun Clues(exact: Int, near: Int, length: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space1), verticalAlignment = Alignment.CenterVertically) {
        repeat(length) { i ->
            val size = Weave.space.space3
            when {
                i < exact -> WeaveSurface(Modifier.size(size), shape = Weave.shapes.round, ground = Weave.colors.text) {}
                i < exact + near -> WeaveSurface(
                    Modifier.size(size),
                    shape = Weave.shapes.round,
                    ground = Color.Transparent,
                    border = Weave.colors.text,
                    borderWidth = Weave.stroke.emphasis,
                ) {}
                else -> WeaveSurface(Modifier.size(size), shape = Weave.shapes.round, ground = Weave.colors.textDisabled) {}
            }
        }
    }
}

// ------------------------------------------------------------------------------------ Tally

private val TallyNames = listOf("teal circles", "pink squares", "amber triangles", "blue diamonds")

private enum class TallyPhase { READY, SHOW, ANSWER, DONE }

/** Keep a running count of several kinds at once; later some of them leave again. */
@Composable
fun TallyGame(session: GameSession) {
    val tallyColors = listOf(
        Weave.colors.paletteColor(1),
        Weave.colors.paletteColor(3),
        Weave.colors.paletteColor(4),
        Weave.colors.paletteColor(0),
    )
    var round by remember { mutableIntStateOf(0) }
    var stream by remember { mutableStateOf(listOf<TallyItem>()) }
    var kinds by remember { mutableIntStateOf(2) }
    var asked by remember { mutableIntStateOf(0) }
    var showing by remember { mutableStateOf<Pair<Int, TallyItem>?>(null) }
    var phase by remember { mutableStateOf(TallyPhase.READY) }
    var input by remember { mutableStateOf("") }
    val answer = stream.filter { it.kind == asked }.sumOf { it.delta }

    LaunchedEffect(round) {
        val level = session.level
        kinds = if (level <= 2) 2 else if (level <= 5) 3 else 4
        stream = tallyStream(kinds, (4 + level).coerceAtMost(18), departures = level >= 4)
        asked = (0 until kinds).random()
        input = ""
        phase = TallyPhase.READY
        session.delayPlay(800)
        phase = TallyPhase.SHOW
        val on = session.t((900 - level * 20L).coerceAtLeast(550))
        for ((i, item) in stream.withIndex()) {
            showing = i to item
            session.delayPlay(on)
            showing = null
            session.delayPlay(session.t(220))
        }
        phase = TallyPhase.ANSWER
    }

    LaunchedEffect(phase) {
        if (phase == TallyPhase.DONE && !session.isOver) {
            session.delayPlay(if (input.toIntOrNull() == answer) 800 else 1900)
            round++
        }
    }

    fun submit() {
        if (input.isEmpty() || phase != TallyPhase.ANSWER) return
        phase = TallyPhase.DONE
        if (input.toIntOrNull() == answer) session.success(points = 10) else session.fail()
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PhaseLabel(
            when (phase) {
                TallyPhase.READY -> "Count every kind…"
                TallyPhase.SHOW -> "Keep counting  (${(showing?.first ?: 0) + 1}/${stream.size})"
                TallyPhase.ANSWER -> "How many ${TallyNames[asked]}?"
                TallyPhase.DONE -> if (input.toIntOrNull() == answer) "Correct!" else "There were $answer"
            },
            color = when {
                phase == TallyPhase.DONE && input.toIntOrNull() != answer -> Weave.colors.dangerText
                phase == TallyPhase.DONE -> Weave.colors.successText
                phase == TallyPhase.ANSWER -> tallyColors[asked]
                else -> Weave.colors.textSecondary
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            for (k in 0 until kinds) {
                TallyShape(
                    k,
                    Weave.space.space5,
                    tallyColors[k].copy(alpha = if (phase == TallyPhase.ANSWER && k != asked) 0.3f else 1f),
                )
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val s = showing
            if (phase == TallyPhase.SHOW && s != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TallyShape(
                        s.second.kind,
                        Weave.space.space18 + Weave.space.space10,
                        tallyColors[s.second.kind].copy(alpha = if (s.second.delta < 0) 0.35f else 1f),
                    )
                    Spacer(Modifier.height(Weave.space.space3))
                    WeaveText(
                        if (s.second.delta < 0) "− leaves" else "+ arrives",
                        style = Weave.type.titleSmall,
                        color = if (s.second.delta < 0) Weave.colors.dangerText else Weave.colors.successText,
                    )
                }
            } else if (phase == TallyPhase.ANSWER || phase == TallyPhase.DONE) {
                WeaveText(
                    input.ifEmpty { "?" },
                    style = Weave.type.numeral,
                    color = when {
                        phase == TallyPhase.DONE && input.toIntOrNull() == answer -> Weave.colors.successText
                        phase == TallyPhase.DONE -> Weave.colors.dangerText
                        input.isEmpty() -> Weave.colors.borderStrong
                        else -> Weave.colors.text
                    },
                )
            }
        }
        WeaveKeypad(
            enabled = phase == TallyPhase.ANSWER,
            modifier = Modifier.fillMaxWidth(),
            onDigit = { if (input.length < 2) input += it },
            onBackspace = { input = input.dropLast(1) },
        )
        Spacer(Modifier.height(Weave.space.space2))
        WeaveButton(
            text = "OK",
            onClick = ::submit,
            modifier = Modifier.fillMaxWidth(),
            enabled = phase == TallyPhase.ANSWER && input.isNotEmpty(),
            size = WeaveButtonSize.Large,
            fullWidth = true,
        )
        Spacer(Modifier.height(Weave.space.space4))
    }
}

/** Each kind has its own colour and shape, so it reads without relying on colour alone. */
@Composable
private fun TallyShape(kind: Int, size: Dp, color: Color) {
    Canvas(Modifier.size(size)) { drawTallyShape(kind, color) }
}

private fun DrawScope.drawTallyShape(kind: Int, color: Color) {
    val w = size.width
    when (kind) {
        0 -> drawCircle(color)
        1 -> drawRoundRect(color, Offset(w * 0.06f, w * 0.06f), Size(w * 0.88f, w * 0.88f), CornerRadius(w * 0.14f))
        2 -> drawPath(Path().apply { moveTo(w / 2, w * 0.04f); lineTo(w * 0.98f, w * 0.92f); lineTo(w * 0.02f, w * 0.92f); close() }, color)
        else -> drawPath(Path().apply { moveTo(w / 2, 0f); lineTo(w, w / 2); lineTo(w / 2, w); lineTo(0f, w / 2); close() }, color)
    }
}
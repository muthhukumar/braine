package com.braine.app.games

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braine.app.logic.BlindPath
import com.braine.app.logic.TallyItem
import com.braine.app.logic.codeFeedback
import com.braine.app.logic.secretCode
import com.braine.app.logic.tallyStream
import com.braine.app.ui.theme.BrainColors
import kotlinx.coroutines.delay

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

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PhaseLabel(
            when (phase) {
                PathPhase.READY -> "Remember the start"
                PathPhase.MOVES -> "Move in your head…"
                PathPhase.ANSWER -> "Where did you end up?"
                PathPhase.DONE -> if (tapped == puzzle.end) "Spot on!" else "You'd have ended here"
            },
            color = when {
                phase == PathPhase.DONE && tapped != puzzle.end -> BrainColors.Red
                phase == PathPhase.DONE -> BrainColors.Green
                phase == PathPhase.ANSWER -> BrainColors.Teal
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Box(Modifier.fillMaxWidth().height(110.dp), contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = step,
                transitionSpec = { (scaleIn(initialScale = 0.6f) + fadeIn()) togetherWith fadeOut() },
                label = "arrow",
            ) { s ->
                if (s >= 0) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(puzzle.moves[s].arrow, fontSize = 72.sp, color = BrainColors.Amber, fontWeight = FontWeight.Bold)
                        Text("${s + 1} / ${puzzle.moves.size}", color = BrainColors.TextDim, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            TileGrid(
                size = puzzle.n,
                enabled = phase == PathPhase.ANSWER,
                litColor = BrainColors.Amber,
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
        Spacer(Modifier.height(16.dp))
    }
}

// ----------------------------------------------------------------------------- Code Breaker

private val CodeColors = listOf(
    BrainColors.Violet, BrainColors.Teal, BrainColors.Amber, BrainColors.Rose,
    BrainColors.Sky, BrainColors.Green, BrainColors.Flame,
)

private data class Guess(val pegs: List<Int>, val exact: Int, val near: Int)

/** Mastermind. From level 5 older guesses are covered, so their clues must be remembered. */
@Composable
fun CodeBreakerGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { session.level }
    val length = if (level <= 2) 3 else if (level <= 6) 4 else 5
    val colours = (3 + (level + 1) / 2).coerceAtMost(CodeColors.size).coerceAtLeast(length + 1)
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
                true -> BrainColors.Green
                false -> BrainColors.Red
                null -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (outcome != null) {
            PegRow(code, size = 34.dp)
            Spacer(Modifier.height(12.dp))
        } else {
            Text(
                "●  right colour, right spot      ○  right colour, wrong spot",
                color = BrainColors.TextDim,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
        ) {
            guesses.forEachIndexed { k, g ->
                val hidden = outcome == null && guesses.size - k > visible
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(BrainColors.Surface)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${k + 1}", Modifier.width(22.dp), color = BrainColors.TextDim, style = MaterialTheme.typography.bodySmall)
                    if (hidden) {
                        Text("remember it?", Modifier.weight(1f), color = BrainColors.TextDim, style = MaterialTheme.typography.bodyMedium)
                    } else {
                        Box(Modifier.weight(1f)) { PegRow(g.pegs, size = 24.dp) }
                        Clues(g.exact, g.near, length)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        // The guess being built: tap a slot to empty it.
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            current.forEachIndexed { i, c ->
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(c?.let { CodeColors[it] } ?: BrainColors.SurfaceHigh)
                        .border(1.dp, BrainColors.OutlineStrong, CircleShape)
                        .clickable(enabled = outcome == null) { current[i] = null },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for (c in 0 until colours) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CodeColors[c])
                        .clickable(enabled = outcome == null) {
                            val slot = current.indexOfFirst { it == null }
                            if (slot >= 0) current[slot] = c
                        },
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        BigButton("Check", onClick = ::check, enabled = outcome == null && current.none { it == null })
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun PegRow(pegs: List<Int>, size: Dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        pegs.forEach { Box(Modifier.size(size).clip(CircleShape).background(CodeColors[it])) }
    }
}

/** ● right colour, right place; ○ right colour, wrong place. */
@Composable
private fun Clues(exact: Int, near: Int, length: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(length) { i ->
            val m = Modifier.size(12.dp).clip(CircleShape)
            when {
                i < exact -> Box(m.background(BrainColors.Text))
                i < exact + near -> Box(m.border(2.dp, BrainColors.Text, CircleShape))
                else -> Box(m.background(BrainColors.SurfaceHighest))
            }
        }
    }
}

// ------------------------------------------------------------------------------------ Tally

private val TallyColors = listOf(BrainColors.Teal, BrainColors.Rose, BrainColors.Amber, BrainColors.Sky)
private val TallyNames = listOf("teal circles", "pink squares", "amber triangles", "blue diamonds")

private enum class TallyPhase { READY, SHOW, ANSWER, DONE }

/** Keep a running count of several kinds at once; later some of them leave again. */
@Composable
fun TallyGame(session: GameSession) {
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
                phase == TallyPhase.DONE && input.toIntOrNull() != answer -> BrainColors.Red
                phase == TallyPhase.DONE -> BrainColors.Green
                phase == TallyPhase.ANSWER -> TallyColors[asked]
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            for (k in 0 until kinds) TallyShape(k, 22.dp, alpha = if (phase == TallyPhase.ANSWER && k != asked) 0.3f else 1f)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            val s = showing
            if (phase == TallyPhase.SHOW && s != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    TallyShape(s.second.kind, 120.dp, alpha = if (s.second.delta < 0) 0.35f else 1f)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (s.second.delta < 0) "− leaves" else "+ arrives",
                        color = if (s.second.delta < 0) BrainColors.Red else BrainColors.Green,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    )
                }
            } else if (phase == TallyPhase.ANSWER || phase == TallyPhase.DONE) {
                Text(
                    input.ifEmpty { "?" },
                    fontSize = 72.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        phase == TallyPhase.DONE && input.toIntOrNull() == answer -> BrainColors.Green
                        phase == TallyPhase.DONE -> BrainColors.Red
                        input.isEmpty() -> BrainColors.Outline
                        else -> BrainColors.Text
                    },
                )
            }
        }
        NumberPad(
            enabled = phase == TallyPhase.ANSWER,
            onDigit = { if (input.length < 2) input += it },
            onBackspace = { input = input.dropLast(1) },
        )
        Spacer(Modifier.height(10.dp))
        BigButton("OK", onClick = ::submit, enabled = phase == TallyPhase.ANSWER && input.isNotEmpty())
        Spacer(Modifier.height(16.dp))
    }
}

/** Each kind has its own colour and shape, so it reads without relying on colour alone. */
@Composable
private fun TallyShape(kind: Int, size: Dp, alpha: Float = 1f) {
    val color = TallyColors[kind].copy(alpha = alpha)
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

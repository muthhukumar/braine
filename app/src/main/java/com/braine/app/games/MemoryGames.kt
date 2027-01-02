package com.braine.app.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.braine.app.logic.BlindPath
import com.braine.app.logic.Dir
import com.braine.app.logic.TallyItem
import com.braine.app.logic.codeFeedback
import com.braine.app.logic.secretCode
import com.braine.app.logic.tallyStream
import com.braine.app.table.BlankCard
import com.braine.app.table.CardBack
import com.braine.app.table.Colors
import com.braine.app.table.Key
import com.braine.app.table.LocalTick
import com.braine.app.table.NumberPad
import com.braine.app.table.Piece
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.arrow
import com.braine.app.table.suit
import com.braine.app.table.vector

private enum class PathPhase { READY, MOVES, ANSWER, DONE }

private const val WALK_STEP_MS = 230L
private const val WALK_END_MS = 1100L

private val Dir.degrees: Float
    get() = when (this) {
        Dir.RIGHT -> 0f
        Dir.DOWN -> 90f
        Dir.LEFT -> 180f
        Dir.UP -> 270f
    }

/** Remember a start square, follow arrows in your head, tap where you end up. */
@Composable
fun BlindPathGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var puzzle by remember { mutableStateOf(BlindPath.generate(4, 3)) }
    var phase by remember { mutableStateOf(PathPhase.READY) }
    var step by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf(false) } // the arrow card is face up
    var tapped by remember { mutableStateOf<Int?>(null) }
    var hideStart by remember { mutableStateOf(false) }
    // After a miss the real walk is shown, one tile and arrow at a time.
    var walked by remember { mutableIntStateOf(-1) }
    var answerStartedAt by remember { mutableStateOf(0L) }
    val right = tapped == puzzle.end

    LaunchedEffect(round) {
        val level = session.level
        tapped = null
        open = false
        walked = -1
        hideStart = level >= 6 // the start square disappears once the arrows begin
        phase = PathPhase.READY
        puzzle = BlindPath.generate(if (level <= 4) 4 else 5, 2 + level)
        val on = session.t((850 - level * 25L).coerceAtLeast(450))
        val gap = session.t(220)
        session.event(
            "path_start",
            mapOf(
                "gridSize" to puzzle.n, "start" to puzzle.start,
                "moves" to puzzle.moves.map { it.name }, "steps" to puzzle.moves.size,
                "onMs" to on, "gapMs" to gap, "hideStart" to hideStart,
            ),
        )
        session.delayPlay(session.t(1400))
        phase = PathPhase.MOVES
        for (i in puzzle.moves.indices) {
            step = i
            open = true
            session.delayPlay(on)
            open = false
            session.delayPlay(gap)
        }
        answerStartedAt = session.activeNow()
        phase = PathPhase.ANSWER
    }

    LaunchedEffect(phase) {
        if (phase != PathPhase.DONE) return@LaunchedEffect
        if (right) session.delayPlay(800)
        else {
            for (k in puzzle.cells.indices) {
                walked = k
                session.delayPlay(WALK_STEP_MS)
            }
            session.delayPlay(WALK_END_MS)
        }
        if (!session.isOver) round++
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (phase) {
            PathPhase.READY -> Say("Start on this tile", "${puzzle.moves.size} moves to follow")
            PathPhase.MOVES -> Say("Move in your head", "${step + 1} of ${puzzle.moves.size}")
            PathPhase.ANSWER -> Say("Where are you now?", "Tap the tile", Tone.TURN)
            PathPhase.DONE -> if (right) Say("Spot on", "Up to level ${session.level}", Tone.GOOD)
            else Say("Not there", "This was the way", Tone.BAD)
        }
        val shown = if (phase == PathPhase.DONE && !right) walked - 1 else if (open) step else -1
        val dir = puzzle.moves.getOrNull(shown)
        if (dir == null) CardBack(88.dp) else BlankCard(88.dp, session.game.skill.suit.ink) {
            Canvas(Modifier.size(52.dp).semantics { contentDescription = dir.name.lowercase() }) {
                arrow(Colors.navy, dir.degrees)
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp), contentAlignment = Alignment.Center) {
            TileGrid(
                size = puzzle.n,
                enabled = phase == PathPhase.ANSWER,
                stateOf = { i ->
                    when (phase) {
                        PathPhase.READY -> if (i == puzzle.start) TileState.LIT else TileState.IDLE
                        PathPhase.MOVES -> if (i == puzzle.start && !hideStart) TileState.LIT else TileState.IDLE
                        PathPhase.ANSWER -> TileState.IDLE
                        PathPhase.DONE -> when {
                            right -> if (i == puzzle.end) TileState.LIT else TileState.IDLE
                            i == puzzle.cells.getOrNull(walked) -> TileState.LIT
                            i == tapped -> TileState.WRONG
                            walked >= 0 && i in puzzle.cells.subList(0, walked + 1) -> TileState.TRACE
                            else -> TileState.IDLE
                        }
                    }
                },
                onTap = { i ->
                    if (phase != PathPhase.ANSWER) return@TileGrid
                    tapped = i
                    phase = PathPhase.DONE
                    val correct = i == puzzle.end
                    session.event(
                        "path_answer",
                        mapOf(
                            "tapped" to i, "end" to puzzle.end, "correct" to correct,
                            "gridSize" to puzzle.n, "steps" to puzzle.moves.size,
                            "reactionMs" to session.activeNow() - answerStartedAt,
                        ),
                    )
                    if (correct) session.success(points = 10)
                    else session.fail(puzzle.cells.size * WALK_STEP_MS + WALK_END_MS)
                },
            )
        }
    }
}

private data class Guess(val pegs: List<Int>, val exact: Int, val near: Int)

private enum class Peg(val label: String, val color: Color) {
    RED("Red", Color(0xFFC9303F)),
    BLUE("Blue", Color(0xFF4A7FD0)),
    GOLD("Gold", Color(0xFFE0AD3C)),
    GREEN("Green", Color(0xFF4FA86B)),
    WHITE("White", Color(0xFFF3EAD6)),
    ORANGE("Orange", Color(0xFFDB7A2A)),
    BLACK("Black", Color(0xFF14110E)),
}

/** Mastermind. From level 5 older guesses are covered, so their clues must be remembered. */
@Composable
fun CodeBreakerGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    val level = remember(round) { session.level }
    val length = if (level <= 2) 3 else if (level <= 6) 4 else 5
    val colours = (3 + (level + 1) / 2).coerceAtMost(Peg.entries.size).coerceAtLeast(length + 1)
    val maxGuesses = if (length == 5) 9 else 8
    val visible = if (level >= 5) 2 else Int.MAX_VALUE
    val code = remember(round) { secretCode(length, colours, repeats = level >= 6) }
    val guesses = remember(round) { mutableStateListOf<Guess>() }
    val current = remember(round) { mutableStateListOf<Int?>(*arrayOfNulls(length)) }
    var outcome by remember(round) { mutableStateOf<Boolean?>(null) }
    var guessStartedAt by remember { mutableStateOf(0L) }
    val list = rememberScrollState()

    LaunchedEffect(round) {
        session.event(
            "code_start",
            mapOf(
                "length" to length, "colours" to colours, "repeats" to (level >= 6),
                "maxGuesses" to maxGuesses,
                "visibleHistory" to if (visible == Int.MAX_VALUE) -1 else visible,
                "code" to code,
            ),
        )
        guessStartedAt = session.activeNow()
    }

    LaunchedEffect(outcome) {
        if (outcome != null && !session.isOver) {
            session.delayPlay(if (outcome == true) 1400 else CODE_REVIEW_MS)
            round++
        }
    }
    LaunchedEffect(guesses.size, list.maxValue) { list.animateScrollTo(list.maxValue) }

    fun check() {
        val pegs = current.map { it!! }
        val (exact, near) = codeFeedback(code, pegs)
        val now = session.activeNow()
        session.event(
            "code_guess",
            mapOf(
                "number" to guesses.size + 1, "pegs" to pegs.map { Peg.entries[it].label },
                "exact" to exact, "near" to near, "length" to length,
                "reactionMs" to now - guessStartedAt,
            ),
        )
        guessStartedAt = now
        guesses += Guess(pegs, exact, near)
        current.indices.forEach { current[it] = null }
        when {
            exact == length -> {
                outcome = true
                session.success(points = 10 + (maxGuesses - guesses.size) * 3)
            }
            guesses.size >= maxGuesses -> {
                outcome = false
                session.fail(CODE_REVIEW_MS)
            }
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (outcome) {
            true -> Say("Cracked in ${guesses.size}", "Up to level ${session.level}", Tone.GOOD)
            false -> Say("Out of guesses", "This was the code", Tone.BAD)
            null -> Say(
                "Crack the code",
                "Guess ${guesses.size + 1} of $maxGuesses" + if (level >= 6) " · a colour can repeat" else " · no colour repeats",
                Tone.TURN,
            )
        }
        Tray(Modifier.weight(1f).fillMaxWidth(), 10.dp) {
            Column(
                Modifier.fillMaxSize().verticalScroll(list),
                verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.Bottom),
            ) {
                if (guesses.isEmpty()) {
                    ClueLine(1, 0, "right colour, right place")
                    ClueLine(0, 1, "right colour, wrong place")
                }
                guesses.forEachIndexed { k, g ->
                    val hidden = outcome == null && guesses.size - k > visible
                    GuessRow(k + 1, g, length, hidden) { g.pegs.forEachIndexed { i, c -> current[i] = c } }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        // The guess being built, and in the end the code itself. Tap a place to empty it.
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (i in 0 until length) {
                val c = if (outcome != null) code[i] else current[i]
                PegButton(
                    c, 46.dp, enabled = outcome == null && c != null,
                    label = "Place ${i + 1}, " + if (c == null) "empty" else Peg.entries[c].label,
                ) { current[i] = null }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (c in 0 until colours) PegButton(c, 38.dp, enabled = outcome == null, label = Peg.entries[c].label) {
                val place = current.indexOfFirst { it == null }
                if (place >= 0) current[place] = c
            }
        }
        Key(
            "Check", ::check, Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 14.dp).padding(horizontal = 8.dp),
            enabled = outcome == null && current.none { it == null },
        )
    }
}

private const val CODE_REVIEW_MS = 2800L

@Composable
private fun GuessRow(number: Int, guess: Guess, length: Int, hidden: Boolean, onUse: () -> Unit) {
    val tick = LocalTick.current
    Row(
        Modifier
            .fillMaxWidth()
            .height(36.dp)
            .drawBehind { drawRoundRect(Colors.slot, cornerRadius = CornerRadius(9.dp.toPx())) }
            .clickable(null, null, enabled = !hidden, onClickLabel = "Start from this guess", role = Role.Button) {
                tick()
                onUse()
            }
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Words("$number", Type.print(16f), Modifier.width(26.dp), color = Colors.pale)
        if (hidden) Words("covered", Type.text(14f), color = Colors.pale)
        else {
            Row(
                Modifier.weight(1f).semantics(mergeDescendants = true) {
                    contentDescription = guess.pegs.joinToString { Peg.entries[it].label } +
                        ". ${guess.exact} in the right place, ${guess.near} in the wrong place"
                },
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) { guess.pegs.forEach { c -> Canvas(Modifier.size(24.dp)) { peg(Peg.entries[c].color) } } }
            Clues(guess.exact, guess.near, length)
        }
    }
}

@Composable
private fun ClueLine(exact: Int, near: Int, text: String) = Row(
    Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 3.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
) {
    Clues(exact, near, 1)
    Words(text, Type.text(14f), color = Colors.pale)
}

@Composable
private fun PegButton(peg: Int?, size: Dp, enabled: Boolean, label: String, onClick: () -> Unit) {
    val tick = LocalTick.current
    Box(
        Modifier.size(48.dp).clickable(null, null, enabled, role = Role.Button) {
            tick()
            onClick()
        }.semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            if (peg == null) {
                drawCircle(Colors.tray)
                drawCircle(Color(0x33FFFFFF), style = Stroke(1.5.dp.toPx()))
            } else peg(Peg.entries[peg].color)
        }
    }
}

private fun DrawScope.peg(color: Color) {
    val r = size.minDimension / 2
    drawCircle(lerp(color, Color.Black, 0.45f), r * 0.94f, center + Offset(0f, r * 0.12f))
    drawCircle(color, r * 0.94f, center - Offset(0f, r * 0.04f))
    drawCircle(Color(0x59FFFFFF), r * 0.66f, center - Offset(0f, r * 0.04f), style = Stroke(r * 0.07f))
}

/** A full dot: right colour, right place. A ring: right colour, wrong place. */
@Composable
private fun Clues(exact: Int, near: Int, length: Int) = Canvas(Modifier.size((length * 16).dp, 12.dp)) {
    val r = 5.dp.toPx()
    for (i in 0 until length) {
        val at = Offset(i * 16.dp.toPx() + r + 1.dp.toPx(), center.y)
        when {
            i < exact -> drawCircle(Colors.gold, r, at)
            i < exact + near -> drawCircle(Colors.gold, r - 1.dp.toPx(), at, style = Stroke(2.dp.toPx()))
            else -> drawCircle(Color(0x40FFFFFF), 2.dp.toPx(), at)
        }
    }
}

/** What comes to the table. Each kind has its own shape, so it reads without relying on colour. */
private enum class Kind(val label: String, val color: Color) {
    CIRCLE("red circles", Colors.red),
    SQUARE("blue squares", Colors.navy),
    TRIANGLE("gold triangles", Color(0xFFC2912B)),
    DIAMOND("green diamonds", Color(0xFF2F7D4C)),
}

private enum class TallyPhase { READY, SHOW, ANSWER, DONE }

private const val TALLY_REVIEW_MS = 2000L

/** Keep a running count of several kinds at once; later some of them leave again. */
@Composable
fun TallyGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var stream by remember { mutableStateOf(listOf<TallyItem>()) }
    var kinds by remember { mutableIntStateOf(2) }
    var asked by remember { mutableIntStateOf(0) }
    var showing by remember { mutableIntStateOf(0) }
    var onTable by remember { mutableStateOf(false) }
    var phase by remember { mutableStateOf(TallyPhase.READY) }
    var input by remember { mutableStateOf("") }
    var answerStartedAt by remember { mutableStateOf(0L) }
    val answer = stream.filter { it.kind == asked }.sumOf { it.delta }
    val right = input.toIntOrNull() == answer
    val card = remember { Animatable(0f) } // -1 left of the table, 0 on it, 1 gone to the right

    LaunchedEffect(round) {
        val level = session.level
        kinds = if (level <= 2) 2 else if (level <= 5) 3 else 4
        stream = tallyStream(kinds, (4 + level).coerceAtMost(18), departures = level >= 4)
        asked = (0 until kinds).random()
        input = ""
        showing = 0
        onTable = false
        phase = TallyPhase.READY
        val on = session.t((900 - level * 20L).coerceAtLeast(550))
        val wantAnswer = stream.filter { it.kind == asked }.sumOf { it.delta }
        session.event(
            "tally_start",
            mapOf(
                "kinds" to kinds, "length" to stream.size, "departures" to (level >= 4),
                "asked" to Kind.entries[asked].label, "answer" to wantAnswer, "onMs" to on,
                "stream" to stream.map { "${it.kind}:${it.delta}" },
            ),
        )
        session.delayPlay(900)
        phase = TallyPhase.SHOW
        for ((i, item) in stream.withIndex()) {
            // One that arrives slides in and stays; one that leaves is there first and slides out.
            val move = (on / 3).toInt()
            card.snapTo(if (item.delta > 0) -1f else 0f)
            showing = i
            onTable = true
            if (item.delta > 0) card.animateTo(0f, tween(move, easing = FastOutSlowInEasing))
            session.delayPlay(on - move)
            if (item.delta < 0) card.animateTo(1f, tween(move, easing = FastOutSlowInEasing))
            onTable = false
            session.delayPlay(session.t(220))
        }
        answerStartedAt = session.activeNow()
        phase = TallyPhase.ANSWER
    }

    LaunchedEffect(phase) {
        if (phase == TallyPhase.DONE && !session.isOver) {
            session.delayPlay(if (right) 800 else TALLY_REVIEW_MS)
            round++
        }
    }

    fun submit() {
        if (input.isEmpty() || phase != TallyPhase.ANSWER) return
        val given = input
        val correct = given.toIntOrNull() == answer
        phase = TallyPhase.DONE
        session.event(
            "tally_answer",
            mapOf(
                "given" to given, "answer" to answer, "correct" to correct,
                "asked" to Kind.entries[asked].label,
                "reactionMs" to session.activeNow() - answerStartedAt,
            ),
        )
        if (correct) session.success(points = 10) else session.fail(TALLY_REVIEW_MS)
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        val item = stream.getOrNull(showing)
        when (phase) {
            TallyPhase.READY -> Say("Count every kind", "You'll be asked about one of them")
            TallyPhase.SHOW -> Say(
                if (item == null || item.delta > 0) "One comes" else "One leaves",
                "${showing + 1} of ${stream.size}",
                if (item != null && item.delta < 0) Tone.BAD else Tone.PLAIN,
            )
            TallyPhase.ANSWER -> Say("How many are left?", Kind.entries[asked].label, Tone.TURN)
            TallyPhase.DONE -> if (right) Say("You take it", "Up to level ${session.level}", Tone.GOOD)
            else Say("There were $answer", Kind.entries[asked].label, Tone.BAD)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (phase) {
                TallyPhase.READY -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (k in 0 until kinds) KindCard(k, 78.dp)
                }
                TallyPhase.SHOW -> if (item != null && onTable) KindCard(
                    item.kind, 122.dp,
                    Modifier.graphicsLayer {
                        translationX = card.value * 280.dp.toPx()
                        rotationZ = card.value * 12f
                    },
                )
                else -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    KindCard(asked, 96.dp)
                    Words(
                        input.ifEmpty { "?" }, Type.print(76f), Modifier.width(100.dp),
                        color = if (phase == TallyPhase.DONE) (if (right) Colors.gold else Colors.alarm)
                        else if (input.isEmpty()) Colors.pale else Colors.card,
                        maxLines = 1,
                    )
                }
            }
        }
        NumberPad(
            enabled = phase == TallyPhase.ANSWER,
            onDigit = { if (phase == TallyPhase.ANSWER && input.length < 2) input += it },
            onBackspace = { input = input.dropLast(1) },
            modifier = Modifier.padding(bottom = 14.dp),
            corner = { m ->
                val on = phase == TallyPhase.ANSWER && input.isNotEmpty()
                Piece(
                    m, if (on) Colors.gold else Colors.slot, if (on) Colors.goldEdge else Colors.clothDeep,
                    label = "Answer", enabled = on, onClick = ::submit,
                ) { Words("OK", Type.print(20f), color = if (on) Colors.ink else Colors.pale) }
            },
        )
    }
}

@Composable
private fun KindCard(kind: Int, width: Dp, modifier: Modifier = Modifier) {
    val k = Kind.entries[kind]
    BlankCard(width, k.color, modifier.semantics { contentDescription = k.label.dropLast(1) }) {
        Canvas(Modifier.size(width * 0.52f)) {
            val w = size.width
            when (k) {
                Kind.CIRCLE -> drawCircle(k.color)
                Kind.SQUARE -> drawRoundRect(k.color, Offset(w * 0.06f, w * 0.06f), Size(w * 0.88f, w * 0.88f), CornerRadius(w * 0.12f))
                Kind.TRIANGLE -> scaled { drawPath(vector("M24 2L47 44H1z"), k.color) }
                Kind.DIAMOND -> scaled { drawPath(vector("M24 0L46 24L24 48L2 24z"), k.color) }
            }
        }
    }
}

private fun DrawScope.scaled(draw: DrawScope.() -> Unit) {
    val s = size.minDimension / 48f
    drawContext.canvas.save()
    drawContext.canvas.scale(s, s)
    draw()
    drawContext.canvas.restore()
}

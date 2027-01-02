package com.braine.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.braine.app.data.GameId
import com.braine.app.logic.Queens
import com.braine.app.logic.Sudoku
import com.braine.app.logic.Tango
import com.braine.app.logic.Zip
import com.braine.app.logic.ZipDrag
import com.braine.app.table.Colors
import com.braine.app.table.LocalTick
import com.braine.app.table.Piece
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.cross
import com.braine.app.table.moon
import com.braine.app.table.sun
import com.braine.app.table.symbol
import kotlin.math.abs

private val CLASH = Color(0xFFD13A4B)

/** One felt for each region. Nine, because the biggest board has nine. */
private val FELTS = listOf(
    Color(0xFFB4303F), Color(0xFF3B66AE), Color(0xFFD9A63A), Color(0xFF3F8F5B), Color(0xFFD8CBAA),
    Color(0xFFC96F2C), Color(0xFF7FB2D9), Color(0xFF6E3042), Color(0xFF7C8579),
)

private const val EMPTY = 0
private const val NOTE = 1
private const val QUEEN = 2

@Composable
fun QueensGame(session: GameSession) = PuzzleGame(
    session,
    build = { level ->
        Queens.generate(
            when {
                level <= 1 -> 5
                level <= 3 -> 6
                level <= 6 -> 7
                level <= 10 -> 8
                else -> 9
            },
        )
    },
    targetSeconds = { it.n * it.n * 3 },
    goal = "A crown for every colour",
    rule = "one in each row and column",
    start = { List(it.n * it.n) { EMPTY } },
    solved = { q, cells -> q.isSolved(queens(cells)) },
    config = { q -> mapOf("n" to q.n) },
) { q, round -> QueensBoard(q, round) }

private fun queens(cells: List<Int>) = cells.indices.filter { cells[it] == QUEEN }.toSet()

@Composable
private fun QueensBoard(q: Queens, round: PuzzleRound) {
    val n = q.n
    val moves = round.moves
    val cells = moves.cells
    val crowned = if (round.reveal) q.solutionCells else queens(cells)
    val bad = if (round.reveal) emptySet() else q.conflicts(crowned)
    val tick = LocalTick.current
    val locked by rememberUpdatedState(round.locked)

    Tray(Modifier.fillMaxWidth().aspectRatio(1f), 7.dp) {
        Column(
            Modifier.fillMaxSize().pointerInput(q) {
                // Dragging across empty cells marks them all. The whole stroke is one move.
                var first = true
                fun mark(at: Offset) {
                    val c = (at.x / size.width * n).toInt()
                    val r = (at.y / size.height * n).toInt()
                    if (locked || at.x < 0 || at.y < 0 || c >= n || r >= n || moves.cells[r * n + c] != EMPTY) return
                    moves.set(r * n + c, NOTE, join = !first)
                    first = false
                    tick()
                }
                detectDragGestures(onDragStart = { first = true; mark(it) }) { change, _ -> mark(change.position) }
            },
        ) {
            for (r in 0 until n) Row(Modifier.weight(1f)) {
                for (c in 0 until n) {
                    val i = r * n + c
                    val g = q.region[i]
                    fun edge(inside: Boolean, other: Int) = !inside || q.region[other] != g
                    val top = edge(r > 0, i - n)
                    val bottom = edge(r < n - 1, i + n)
                    val left = edge(c > 0, i - 1)
                    val right = edge(c < n - 1, i + 1)
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(null, null, enabled = !round.locked, role = Role.Button) {
                                tick()
                                moves.set(i, (moves.cells[i] + 1) % 3)
                            }
                            .semantics {
                                contentDescription = "Row ${r + 1}, column ${c + 1}, colour ${g + 1}" +
                                    when {
                                        i in crowned -> ", crown"
                                        cells[i] == NOTE -> ", crossed out"
                                        else -> ", empty"
                                    } + if (i in bad) ", breaks a rule" else ""
                            }
                            .drawBehind {
                                val wide = 2.2.dp.toPx()
                                val thin = 0.5.dp.toPx()
                                val l = if (left) wide else thin
                                val t = if (top) wide else thin
                                drawRect(
                                    FELTS[g], Offset(l, t),
                                    Size(size.width - l - (if (right) wide else thin), size.height - t - (if (bottom) wide else thin)),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            i in crowned -> Canvas(Modifier.fillMaxSize(0.8f)) {
                                val radius = size.minDimension / 2
                                drawCircle(Color(0x66000000), radius, center + Offset(0f, radius * 0.16f))
                                drawCircle(if (i in bad) CLASH else Colors.card, radius)
                                val side = radius * 1.24f
                                symbol(
                                    GameId.QUEENS, if (i in bad) Colors.card else Colors.ink,
                                    if (i in bad) Colors.card else Colors.red, at = center - Offset(side / 2, side / 2), side = side,
                                )
                            }
                            cells[i] == NOTE && !round.reveal -> Canvas(Modifier.fillMaxSize(0.26f)) {
                                cross(Color(0xA6100E0C), 2.4.dp.toPx())
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TangoGame(session: GameSession) = PuzzleGame(
    session,
    build = { level ->
        if (level <= 2) Tango.generate(4, linkCount = 2, keepGivens = 7 - level * 2)
        else Tango.generate(6, linkCount = 6, keepGivens = (16 - level).coerceAtLeast(4))
    },
    targetSeconds = { if (it.n == 4) 40 else 120 },
    goal = "As many suns as moons",
    rule = "never three in a row",
    start = { it.givens.toList() },
    solved = { t, cells -> t.isSolved(cells.toIntArray()) },
    config = { t -> mapOf("n" to t.n, "links" to t.links.size, "givens" to t.givens.count { it >= 0 }) },
) { t, round -> TangoBoard(t, round) }

@Composable
private fun TangoBoard(t: Tango, round: PuzzleRound) {
    val n = t.n
    val shown = if (round.reveal) t.solution.toList() else round.moves.cells
    val bad = if (round.reveal) emptySet() else t.conflicts(shown.toIntArray())

    Tray(Modifier.fillMaxWidth().aspectRatio(1f), 9.dp) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cell = maxWidth / n
            Column(Modifier.fillMaxSize()) {
                for (r in 0 until n) Row(Modifier.weight(1f)) {
                    for (c in 0 until n) {
                        val i = r * n + c
                        val given = t.givens[i] >= 0
                        Piece(
                            Modifier.weight(1f).fillMaxHeight().padding(3.dp),
                            // Printed cells lie flat and darker: they can't be changed.
                            face = if (given) Colors.cardShade else Colors.card,
                            edge = if (given) Colors.cardShade else Colors.cardEdge,
                            corner = 9.dp,
                            thick = 5.dp,
                            down = given,
                            ring = if (i in bad) CLASH else Color.Unspecified,
                            label = "Row ${r + 1}, column ${c + 1}, " + when (shown[i]) {
                                0 -> "sun"
                                1 -> "moon"
                                else -> "empty"
                            } + (if (given) ", printed" else "") + if (i in bad) ", breaks a rule" else "",
                            enabled = !round.locked && !given,
                            onClick = {
                                round.moves.set(i, when (round.moves.cells[i]) { -1 -> 0; 0 -> 1; else -> -1 })
                            },
                        ) {
                            Canvas(Modifier.size(cell * 0.6f)) { if (shown[i] == 0) sun() else if (shown[i] == 1) moon() }
                        }
                    }
                }
            }
            for (l in t.links) {
                val beside = l.b == l.a + 1
                val x = if (beside) cell * (l.a % n + 1) else cell * (l.a % n + 0.5f)
                val y = if (beside) cell * (l.a / n + 0.5f) else cell * (l.a / n + 1)
                val badge = 22.dp
                Canvas(Modifier.offset(x - badge / 2, y - badge / 2 - 2.dp).size(badge)) {
                    drawCircle(Colors.ink)
                    drawCircle(Colors.gold, size.minDimension / 2 - 1.5.dp.toPx())
                    val w = 2.4.dp.toPx()
                    val a = size.width * 0.32f
                    val b = size.width * 0.68f
                    if (l.same) for (f in listOf(0.41f, 0.6f)) {
                        drawLine(Colors.ink, Offset(a, size.height * f), Offset(b, size.height * f), w, StrokeCap.Round)
                    } else {
                        drawLine(Colors.ink, Offset(a, a), Offset(b, b), w, StrokeCap.Round)
                        drawLine(Colors.ink, Offset(b, a), Offset(a, b), w, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

@Composable
fun MiniSudokuGame(session: GameSession) = PuzzleGame(
    session,
    build = { level ->
        if (level <= 2) Sudoku.generate(4, keepGivens = 9 - level * 2)
        else Sudoku.generate(6, keepGivens = (21 - level).coerceAtLeast(8))
    },
    targetSeconds = { if (it.n == 4) 45 else 150 },
    goal = "Every number once",
    rule = "in each row, column and box",
    start = { it.givens.toList() },
    solved = { s, cells -> s.isSolved(cells.toIntArray()) },
    config = { s -> mapOf("n" to s.n, "boxRows" to s.boxRows, "boxCols" to s.boxCols, "givens" to s.givens.count { it > 0 }) },
) { s, round -> SudokuBoard(s, round) }

@Composable
private fun SudokuBoard(s: Sudoku, round: PuzzleRound) {
    val n = s.n
    var selected by remember(s) { mutableIntStateOf(s.givens.indexOfFirst { it == 0 }) }
    val shown = if (round.reveal) s.solution.toList() else round.moves.cells
    val bad = if (round.reveal) emptySet() else s.conflicts(shown.toIntArray())
    val chosen = shown[selected]
    val tick = LocalTick.current
    val fixed = s.givens[selected] != 0

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Tray(Modifier.aspectRatio(1f), 8.dp) {
                Column(Modifier.fillMaxSize()) {
                    for (r in 0 until n) Row(Modifier.weight(1f)) {
                        for (c in 0 until n) {
                            val i = r * n + c
                            val given = s.givens[i] != 0
                            val face = when {
                                !round.locked && i == selected -> Colors.gold
                                !round.locked && chosen != 0 && shown[i] == chosen -> Color(0xFFF3D489)
                                given -> Colors.cardShade
                                else -> Colors.card
                            }
                            Box(
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clickable(null, null, enabled = !round.locked, role = Role.Button) {
                                        tick()
                                        selected = i
                                    }
                                    .semantics {
                                        contentDescription = "Row ${r + 1}, column ${c + 1}, " +
                                            (if (shown[i] == 0) "empty" else "${shown[i]}") +
                                            (if (given) ", printed" else "") + if (i == selected) ", selected" else ""
                                    }
                                    .drawBehind {
                                        // A wider gap where a box ends.
                                        val wide = 3.5.dp.toPx()
                                        val thin = 1.dp.toPx()
                                        val l = if (c % s.boxCols == 0) wide else thin
                                        val t = if (r % s.boxRows == 0) wide else thin
                                        val e = if ((c + 1) % s.boxCols == 0) wide else thin
                                        val b = if ((r + 1) % s.boxRows == 0) wide else thin
                                        drawRoundRect(
                                            face, Offset(l, t), Size(size.width - l - e, size.height - t - b), CornerRadius(5.dp.toPx()),
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (shown[i] != 0) Words(
                                    "${shown[i]}", Type.print(if (n <= 4) 38f else 27f),
                                    color = if (i in bad && !given) CLASH else if (given) Colors.ink else Colors.navy,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            for (v in 1..n) Piece(
                Modifier.weight(1f).height(56.dp), corner = 10.dp, enabled = !round.locked && !fixed,
                onClick = { round.moves.set(selected, v) },
            ) { Words("$v", Type.print(25f), color = if (fixed || round.locked) Color(0x66100E0C) else Colors.ink) }
            Piece(
                Modifier.weight(1f).height(56.dp), Colors.slot, Colors.clothDeep, corner = 10.dp, label = "Erase",
                enabled = !round.locked && !fixed, onClick = { round.moves.set(selected, 0) },
            ) { Canvas(Modifier.size(14.dp)) { cross(Colors.card, 3.dp.toPx()) } }
        }
    }
}

@Composable
fun ZipGame(session: GameSession) = PuzzleGame(
    session,
    build = { level ->
        val n = when {
            level <= 1 -> 4
            level <= 3 -> 5
            level <= 6 -> 6
            else -> 7
        }
        Zip.generate(n, count = n + 2, wallCount = if (level < 3) 0 else n)
    },
    targetSeconds = { it.n * it.n * 2 },
    goal = "One line, every tile",
    rule = "drag from 1, numbers in order",
    start = { emptyList() },
    solved = { z, path -> z.isSolved(path) },
    config = { z -> mapOf("n" to z.n, "numbers" to z.numbers.size, "walls" to z.walls.size) },
) { z, round -> ZipBoard(session, z, round) }

@Composable
private fun ZipBoard(session: GameSession, z: Zip, round: PuzzleRound) {
    val n = z.n
    val moves = round.moves
    val shown = if (round.reveal) z.solution else moves.cells
    val solved = round.locked && !round.reveal
    val locked by rememberUpdatedState(round.locked)
    val tick by rememberUpdatedState(LocalTick.current)

    Tray(Modifier.fillMaxWidth().aspectRatio(1f), 8.dp) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cellPx = with(LocalDensity.current) { (maxWidth / n).toPx() }

            fun cellAt(o: Offset): Int? {
                val c = (o.x / cellPx).toInt()
                val r = (o.y / cellPx).toInt()
                return if (o.x >= 0 && o.y >= 0 && c < n && r < n) r * n + c else null
            }

            val drag = remember(z) { ZipDrag(z) }

            fun touch(at: Offset, join: Boolean): Boolean {
                if (locked) return false
                drag.sync(moves.cells)
                val next = drag.touch(cellAt(at) ?: return false) ?: return false
                moves.play(next, join)
                tick()
                return true
            }

            Canvas(
                Modifier
                    .fillMaxSize()
                    .semantics { contentDescription = "Board, ${shown.size} of ${n * n} tiles covered" }
                    .pointerInput(z) {
                        var changed = false // a whole stroke is undone at once
                        var cutBefore = 0
                        var restoreBefore = 0
                        var strokeStart = 0L
                        detectDragGestures(
                            onDragStart = {
                                cutBefore = drag.cutbacks
                                restoreBefore = drag.restores
                                strokeStart = session.activeNow()
                                changed = touch(it, join = false)
                            },
                            onDragEnd = {
                                drag.end()
                                if (changed) {
                                    session.event(
                                        "zip_drag",
                                        mapOf(
                                            "length" to moves.cells.size,
                                            "cutbacks" to drag.cutbacks - cutBefore,
                                            "restores" to drag.restores - restoreBefore,
                                            "durationMs" to session.activeNow() - strokeStart,
                                        ),
                                    )
                                }
                                changed = false
                            },
                            onDragCancel = {
                                drag.end()
                                changed = false
                            },
                        ) { change, _ ->
                            if (touch(change.position, join = changed)) changed = true
                        }
                    }
                    .pointerInput(z) {
                        detectTapGestures {
                            touch(it, join = false)
                            drag.end()
                        }
                    },
            ) {
                val gap = 2.dp.toPx()
                val on = shown.toSet()
                for (i in 0 until n * n) drawRoundRect(
                    if (i in on) Color(0xFF2D6A4A) else Colors.slot,
                    Offset(i % n * cellPx + gap, i / n * cellPx + gap),
                    Size(cellPx - 2 * gap, cellPx - 2 * gap), CornerRadius(8.dp.toPx()),
                )
                fun centre(cell: Int) = Offset((cell % n + 0.5f) * cellPx, (cell / n + 0.5f) * cellPx)
                if (shown.isNotEmpty()) {
                    val line = Path()
                    shown.forEachIndexed { k, cell -> centre(cell).let { if (k == 0) line.moveTo(it.x, it.y) else line.lineTo(it.x, it.y) } }
                    fun rope(color: Color, width: Float) =
                        drawPath(line, color, style = Stroke(cellPx * width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    rope(Colors.goldEdge, 0.4f)
                    rope(if (solved) Color(0xFFF6CF6C) else Colors.gold, 0.31f)
                }
                for ((a, b) in z.walls) {
                    val x = a % n * cellPx
                    val y = a / n * cellPx
                    val (from, to) = if (b == a + 1) Offset(x + cellPx, y + gap) to Offset(x + cellPx, y + cellPx - gap)
                    else Offset(x + gap, y + cellPx) to Offset(x + cellPx - gap, y + cellPx)
                    drawLine(Colors.redEdge, from, to, 9.dp.toPx(), StrokeCap.Round)
                    drawLine(CLASH, from, to, 6.dp.toPx(), StrokeCap.Round)
                }
            }
            val cell = maxWidth / n
            val side = cell * 0.58f
            for ((i, number) in z.numbers) Box(
                Modifier
                    .offset(cell * (i % n) + (cell - side) / 2, cell * (i / n) + (cell - side) / 2)
                    .size(side)
                    .drawBehind {
                        drawCircle(Color(0x66000000), center = center + Offset(0f, 2.dp.toPx()))
                        drawCircle(Colors.card)
                        if (i in shown) drawCircle(Colors.goldEdge, size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
                    },
                contentAlignment = Alignment.Center,
            ) { Words("$number", Type.print(side.value * 0.52f), color = Colors.ink) }
        }
    }
}

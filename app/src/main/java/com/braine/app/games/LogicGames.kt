package com.braine.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braine.app.logic.Queens
import com.braine.app.logic.Sudoku
import com.braine.app.logic.Tango
import com.braine.app.logic.Zip
import com.braine.app.ui.theme.BrainColors

// ---------------------------------------------------------------------------------- Queens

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
    hint = "One 👑 per row, column and colour",
) { q, round -> QueensBoard(q, round) }

@Composable
private fun QueensBoard(q: Queens, round: PuzzleRound) {
    val n = q.n
    // 0 empty, 1 ✕ note, 2 queen.
    val marks = remember(q) { mutableStateListOf(*Array(n * n) { 0 }) }
    val queens = if (round.reveal) q.solutionCells else marks.indices.filter { marks[it] == 2 }.toSet()
    val bad = if (round.reveal) emptySet() else q.conflicts(queens)

    Column(
        Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(10.dp))
            .background(InkOnLight)
            .padding(2.dp),
    ) {
        for (r in 0 until n) Row(Modifier.weight(1f)) {
            for (c in 0 until n) {
                val i = r * n + c
                val g = q.region[i]
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(RegionColors[g % RegionColors.size])
                        .borders(
                            thick = 1.5.dp,
                            top = r > 0 && q.region[i - n] != g,
                            bottom = r < n - 1 && q.region[i + n] != g,
                            left = c > 0 && q.region[i - 1] != g,
                            right = c < n - 1 && q.region[i + 1] != g,
                        )
                        .then(if (i in bad) Modifier.background(BrainColors.Red.copy(alpha = 0.55f)) else Modifier)
                        .clickable(enabled = !round.locked) {
                            marks[i] = (marks[i] + 1) % 3
                            if (q.isSolved(marks.indices.filter { marks[it] == 2 }.toSet())) round.onSolved()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        i in queens -> Text("👑", fontSize = (220 / n).sp)
                        marks[i] == 1 -> Text("✕", color = InkOnLight.copy(alpha = 0.45f), fontSize = (130 / n).sp)
                    }
                }
            }
        }
    }
}

/** Thin grid lines everywhere, thick dark lines on the sides flagged as a boundary. */
private fun Modifier.borders(thick: Dp, top: Boolean, bottom: Boolean, left: Boolean, right: Boolean) = drawBehind {
    val t = thick.toPx()
    val thin = 0.5.dp.toPx()
    val faint = InkOnLight.copy(alpha = 0.25f)
    fun side(on: Boolean, start: Offset, end: Offset, inward: Offset) {
        val w = if (on) t else thin
        drawLine(
            if (on) InkOnLight else faint,
            start + inward * (w / 2), end + inward * (w / 2), strokeWidth = w,
        )
    }
    side(top, Offset(0f, 0f), Offset(size.width, 0f), Offset(0f, 1f))
    side(bottom, Offset(0f, size.height), Offset(size.width, size.height), Offset(0f, -1f))
    side(left, Offset(0f, 0f), Offset(0f, size.height), Offset(1f, 0f))
    side(right, Offset(size.width, 0f), Offset(size.width, size.height), Offset(-1f, 0f))
}

// ----------------------------------------------------------------------------------- Tango

@Composable
fun TangoGame(session: GameSession) = PuzzleGame(
    session,
    build = { level ->
        if (level <= 2) Tango.generate(4, linkCount = 2, keepGivens = 7 - level * 2)
        else Tango.generate(6, linkCount = 6, keepGivens = (16 - level).coerceAtLeast(4))
    },
    targetSeconds = { if (it.n == 4) 40 else 120 },
    hint = "Balance the ☀️ and 🌙",
) { t, round -> TangoBoard(t, round) }

@Composable
private fun TangoBoard(t: Tango, round: PuzzleRound) {
    val n = t.n
    val grid = remember(t) { mutableStateListOf(*t.givens.toTypedArray()) }
    val shown = if (round.reveal) t.solution.toList() else grid.toList()
    val bad = if (round.reveal) emptySet() else t.conflicts(shown.toIntArray())

    BoxWithConstraints(Modifier.aspectRatio(1f)) {
        val cell = maxWidth / n
        Column(Modifier.fillMaxSize()) {
            for (r in 0 until n) Row(Modifier.weight(1f)) {
                for (c in 0 until n) {
                    val i = r * n + c
                    val given = t.givens[i] >= 0
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(3.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (given) BrainColors.SurfaceHighest else BrainColors.SurfaceHigh)
                            .then(if (i in bad) Modifier.border(2.dp, BrainColors.Red, RoundedCornerShape(10.dp)) else Modifier)
                            .clickable(enabled = !round.locked && !given) {
                                grid[i] = when (grid[i]) { -1 -> 0; 0 -> 1; else -> -1 }
                                if (t.isSolved(grid.toIntArray())) round.onSolved()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        when (shown[i]) {
                            0 -> Text("☀️", fontSize = (cell.value * 0.42f).sp)
                            1 -> Text("🌙", fontSize = (cell.value * 0.42f).sp)
                        }
                    }
                }
            }
        }
        for (l in t.links) {
            val horizontal = l.b == l.a + 1
            val x = if (horizontal) cell * (l.a % n + 1) else cell * (l.a % n + 0.5f)
            val y = if (horizontal) cell * (l.a / n + 0.5f) else cell * (l.a / n + 1)
            Box(
                Modifier
                    .offset(x - 10.dp, y - 10.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(BrainColors.Bg)
                    .border(1.dp, BrainColors.Amber, CircleShape),
            ) {
                // Drawn rather than typed: font glyphs for = and × sit off-centre in a small badge.
                Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                    val w = 1.6.dp.toPx()
                    if (l.same) {
                        drawLine(BrainColors.Amber, Offset(0f, size.height * 0.3f), Offset(size.width, size.height * 0.3f), w, StrokeCap.Round)
                        drawLine(BrainColors.Amber, Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.7f), w, StrokeCap.Round)
                    } else {
                        drawLine(BrainColors.Amber, Offset(0f, 0f), Offset(size.width, size.height), w, StrokeCap.Round)
                        drawLine(BrainColors.Amber, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------ Mini Sudoku

@Composable
fun MiniSudokuGame(session: GameSession) = PuzzleGame(
    session,
    build = { level ->
        if (level <= 2) Sudoku.generate(4, keepGivens = 9 - level * 2)
        else Sudoku.generate(6, keepGivens = (21 - level).coerceAtLeast(8))
    },
    targetSeconds = { if (it.n == 4) 45 else 150 },
    hint = "Each number once per row, column, box",
) { s, round -> SudokuBoard(s, round) }

@Composable
private fun SudokuBoard(s: Sudoku, round: PuzzleRound) {
    val n = s.n
    val grid = remember(s) { mutableStateListOf(*s.givens.toTypedArray()) }
    var selected by remember(s) { mutableIntStateOf(s.givens.indexOfFirst { it == 0 }) }
    val shown = if (round.reveal) s.solution.toList() else grid.toList()
    val bad = if (round.reveal) emptySet() else s.conflicts(shown.toIntArray())
    val selValue = shown.getOrNull(selected) ?: 0

    fun put(v: Int) {
        if (round.locked || selected < 0 || s.givens[selected] != 0) return
        grid[selected] = v
        if (s.isSolved(grid.toIntArray())) round.onSolved()
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(
                Modifier
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrainColors.OutlineStrong)
                    .padding(2.dp),
            ) {
                for (r in 0 until n) Row(Modifier.weight(1f)) {
                    for (c in 0 until n) {
                        val i = r * n + c
                        val given = s.givens[i] != 0
                        val related = selected >= 0 && (selected / n == r || selected % n == c ||
                            (selected / n / s.boxRows == r / s.boxRows && selected % n / s.boxCols == c / s.boxCols))
                        val bg = when {
                            i == selected -> BrainColors.Violet.copy(alpha = 0.45f)
                            selValue != 0 && shown[i] == selValue -> BrainColors.Violet.copy(alpha = 0.22f)
                            related -> BrainColors.SurfaceHighest
                            else -> BrainColors.SurfaceHigh
                        }
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bg)
                                .borders(
                                    thick = 1.5.dp,
                                    top = r > 0 && r % s.boxRows == 0,
                                    bottom = r < n - 1 && (r + 1) % s.boxRows == 0,
                                    left = c > 0 && c % s.boxCols == 0,
                                    right = c < n - 1 && (c + 1) % s.boxCols == 0,
                                )
                                .clickable(enabled = !round.locked) { selected = i },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (shown[i] != 0) Text(
                                "${shown[i]}",
                                fontSize = (180 / n).sp,
                                fontWeight = if (given) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    i in bad && !given -> BrainColors.Red
                                    given -> BrainColors.Text
                                    else -> BrainColors.Sky
                                },
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (v in 1..n) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(BrainColors.SurfaceHigh)
                        .clickable(enabled = !round.locked) { put(v) },
                    contentAlignment = Alignment.Center,
                ) { Text("$v", fontSize = 22.sp) }
            }
            Box(
                Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(BrainColors.SurfaceHigh)
                    .clickable(enabled = !round.locked) { put(0) },
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.AutoMirrored.Filled.Backspace, "Erase") }
        }
    }
}

// ------------------------------------------------------------------------------------- Zip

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
    hint = "Drag from 1 through every cell",
) { z, round -> ZipBoard(z, round) }

@Composable
private fun ZipBoard(z: Zip, round: PuzzleRound) {
    val n = z.n
    val path = remember(z) { mutableStateListOf<Int>() }
    val shown = if (round.reveal) z.solution else path.toList()
    val solved = !round.reveal && round.locked
    val lineColor = if (solved) BrainColors.Green else BrainColors.Violet
    val r by rememberUpdatedState(round)

    BoxWithConstraints(Modifier.aspectRatio(1f)) {
        val cellPx = with(LocalDensity.current) { (maxWidth / n).toPx() }

        /** Moves the line's end toward [cell], one step at a time, or cuts it back if [cell] is on it. */
        fun touch(cell: Int) {
            if (r.locked) return
            val at = path.indexOf(cell)
            if (at >= 0) {
                while (path.size > at + 1) path.removeAt(path.lastIndex)
                return
            }
            if (path.isEmpty()) {
                if (z.canExtend(path, cell)) path += cell
                return
            }
            while (path.last() != cell) {
                val end = path.last()
                val dr = cell / n - end / n
                val dc = cell % n - end % n
                val next = if (kotlin.math.abs(dr) >= kotlin.math.abs(dc)) end + n * Integer.signum(dr) else end + Integer.signum(dc)
                if (!z.canExtend(path, next)) break
                path += next
            }
            if (z.isSolved(path)) r.onSolved()
        }

        fun cellAt(o: Offset): Int? {
            val c = (o.x / cellPx).toInt()
            val rr = (o.y / cellPx).toInt()
            return if (o.x >= 0 && o.y >= 0 && c < n && rr < n) rr * n + c else null
        }

        Canvas(
            Modifier
                .fillMaxSize()
                .pointerInput(z) {
                    detectDragGestures(
                        onDragStart = { o -> cellAt(o)?.let(::touch) },
                        onDrag = { change, _ -> cellAt(change.position)?.let(::touch) },
                    )
                }
                .pointerInput(z) { detectTapGestures { o -> cellAt(o)?.let(::touch) } },
        ) {
            val gap = 3.dp.toPx()
            val onPath = shown.toSet()
            for (i in 0 until n * n) {
                drawRoundRect(
                    if (i in onPath) lineColor.copy(alpha = 0.22f) else BrainColors.SurfaceHigh,
                    Offset(i % n * cellPx + gap, i / n * cellPx + gap),
                    Size(cellPx - 2 * gap, cellPx - 2 * gap),
                    CornerRadius(8.dp.toPx()),
                )
            }
            if (shown.isNotEmpty()) {
                val line = Path()
                shown.forEachIndexed { k, cell ->
                    val p = centre(cell, n, cellPx)
                    if (k == 0) line.moveTo(p.x, p.y) else line.lineTo(p.x, p.y)
                }
                drawPath(line, lineColor, style = Stroke(cellPx * 0.34f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            drawWalls(z, cellPx)
        }
        // Numbered checkpoints on top of the line.
        val cell = maxWidth / n
        for ((i, num) in z.numbers) {
            Box(
                Modifier
                    .offset(cell * (i % n) + cell * 0.2f, cell * (i / n) + cell * 0.2f)
                    .size(cell * 0.6f)
                    .clip(CircleShape)
                    .background(if (i in shown.toSet()) BrainColors.Text else BrainColors.TextDim),
                contentAlignment = Alignment.Center,
            ) {
                Text("$num", color = InkOnLight, fontWeight = FontWeight.Bold, fontSize = (cell.value * 0.3f).sp)
            }
        }
    }
}

private fun centre(cell: Int, n: Int, size: Float) = Offset((cell % n + 0.5f) * size, (cell / n + 0.5f) * size)

private fun DrawScope.drawWalls(z: Zip, cellPx: Float) {
    val n = z.n
    for ((a, b) in z.walls) {
        val horizontalNeighbours = b == a + 1
        val start: Offset
        val end: Offset
        if (horizontalNeighbours) {
            val x = (a % n + 1) * cellPx
            start = Offset(x, a / n * cellPx)
            end = Offset(x, (a / n + 1) * cellPx)
        } else {
            val y = (a / n + 1) * cellPx
            start = Offset(a % n * cellPx, y)
            end = Offset((a % n + 1) * cellPx, y)
        }
        drawLine(BrainColors.Amber, start, end, strokeWidth = 5.dp.toPx(), cap = StrokeCap.Round)
    }
}

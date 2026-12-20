package com.braine.app.games

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import com.braine.app.logic.Queens
import com.braine.app.logic.Sudoku
import com.braine.app.logic.Tango
import com.braine.app.logic.Zip
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveText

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
    val line = Weave.colors.text
    val glyphStyle = if (n <= 6) Weave.type.title else Weave.type.caption
    val haptics = Weave.haptics

    WeaveSurface(
        modifier = Modifier.aspectRatio(1f),
        shape = Weave.shapes.control,
        ground = Weave.colors.surface,
        border = Weave.colors.border,
    ) {
        Column(Modifier.fillMaxSize().padding(Weave.space.space05)) {
            for (r in 0 until n) Row(Modifier.weight(1f)) {
                for (c in 0 until n) {
                    val i = r * n + c
                    val g = q.region[i]
                    val ground = if (i in bad) Weave.colors.danger.copy(alpha = 0.55f)
                    else Weave.colors.paletteColor(g % 8).copy(alpha = 0.42f)
                    WeaveSurface(
                        action = WeaveAction.Click(
                            onClick = {
                                haptics.tick()
                                marks[i] = (marks[i] + 1) % 3
                                if (q.isSolved(marks.indices.filter { marks[it] == 2 }.toSet())) round.onSolved()
                            },
                            label = "Row ${r + 1} column ${c + 1}",
                        ),
                        indication = WeaveIndication.PressScale,
                        enabled = !round.locked,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Row ${r + 1}, column ${c + 1}" +
                                    when (marks[i]) {
                                        2 -> ", queen"
                                        1 -> ", cross"
                                        else -> ", empty"
                                    } + if (i in bad) ", conflict" else ""
                            }
                            .cellBorders(
                                thick = Weave.stroke.emphasis,
                                top = r > 0 && q.region[i - n] != g,
                                bottom = r < n - 1 && q.region[i + n] != g,
                                left = c > 0 && q.region[i - 1] != g,
                                right = c < n - 1 && q.region[i + 1] != g,
                                line = line,
                            ),
                        ground = ground,
                        contentAlignment = Alignment.Center,
                    ) {
                        when {
                            i in queens -> WeaveText("👑", style = glyphStyle)
                            marks[i] == 1 -> WeaveText("✕", style = glyphStyle, color = line.copy(alpha = 0.55f))
                        }
                    }
                }
            }
        }
    }
}

/** Thin grid lines everywhere, thick lines on the sides flagged as a boundary. */
private fun Modifier.cellBorders(
    thick: Dp,
    top: Boolean,
    bottom: Boolean,
    left: Boolean,
    right: Boolean,
    line: Color,
) = drawWithContent {
    drawContent()
    val t = thick.toPx()
    val thin = t / 3f
    val faint = line.copy(alpha = 0.25f)
    fun side(on: Boolean, start: Offset, end: Offset, inward: Offset) {
        val w = if (on) t else thin
        drawLine(
            if (on) line else faint,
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
    val linkColor = Weave.colors.warning
    val strokeDp = Weave.stroke.emphasis
    val haptics = Weave.haptics

    BoxWithConstraints(Modifier.aspectRatio(1f)) {
        val cell = maxWidth / n
        Column(Modifier.fillMaxSize()) {
            for (r in 0 until n) Row(Modifier.weight(1f)) {
                for (c in 0 until n) {
                    val i = r * n + c
                    val given = t.givens[i] >= 0
                    WeaveSurface(
                        action = WeaveAction.Click(
                            onClick = {
                                haptics.tick()
                                grid[i] = when (grid[i]) { -1 -> 0; 0 -> 1; else -> -1 }
                                if (t.isSolved(grid.toIntArray())) round.onSolved()
                            },
                            label = "Row ${r + 1} column ${c + 1}",
                        ),
                        indication = WeaveIndication.PressScale,
                        enabled = !round.locked && !given,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(Weave.space.space05)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Row ${r + 1}, column ${c + 1}, " + when (shown[i]) {
                                    0 -> "sun"
                                    1 -> "moon"
                                    else -> "empty"
                                } + if (given) ", given" else "" + if (i in bad) ", conflict" else ""
                            },
                        shape = Weave.shapes.control,
                        ground = if (given) Weave.colors.surfaceOverlay else Weave.colors.surfaceRaised,
                        border = if (i in bad) Weave.colors.danger else Color.Unspecified,
                        borderWidth = Weave.stroke.emphasis,
                        contentAlignment = Alignment.Center,
                    ) {
                        when (shown[i]) {
                            0 -> WeaveText("☀️", style = Weave.type.title)
                            1 -> WeaveText("🌙", style = Weave.type.title)
                        }
                    }
                }
            }
        }
        for (l in t.links) {
            val horizontal = l.b == l.a + 1
            val x = if (horizontal) cell * (l.a % n + 1) else cell * (l.a % n + 0.5f)
            val y = if (horizontal) cell * (l.a / n + 0.5f) else cell * (l.a / n + 1)
            val badge = Weave.space.space5
            WeaveSurface(
                modifier = Modifier
                    .offset(x - badge / 2, y - badge / 2)
                    .size(badge),
                shape = Weave.shapes.round,
                ground = Weave.colors.background,
                border = linkColor,
                borderWidth = Weave.stroke.emphasis,
            ) {
                // Drawn rather than typed: font glyphs for = and × sit off-centre in a small badge.
                Canvas(Modifier.fillMaxSize().padding(Weave.space.space1)) {
                    val w = strokeDp.toPx()
                    if (l.same) {
                        drawLine(linkColor, Offset(0f, size.height * 0.3f), Offset(size.width, size.height * 0.3f), w, StrokeCap.Round)
                        drawLine(linkColor, Offset(0f, size.height * 0.7f), Offset(size.width, size.height * 0.7f), w, StrokeCap.Round)
                    } else {
                        drawLine(linkColor, Offset(0f, 0f), Offset(size.width, size.height), w, StrokeCap.Round)
                        drawLine(linkColor, Offset(size.width, 0f), Offset(0f, size.height), w, StrokeCap.Round)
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SudokuBoard(s: Sudoku, round: PuzzleRound) {
    val n = s.n
    val grid = remember(s) { mutableStateListOf(*s.givens.toTypedArray()) }
    var selected by remember(s) { mutableIntStateOf(s.givens.indexOfFirst { it == 0 }) }
    val shown = if (round.reveal) s.solution.toList() else grid.toList()
    val bad = if (round.reveal) emptySet() else s.conflicts(shown.toIntArray())
    val selValue = shown.getOrNull(selected) ?: 0
    val line = Weave.colors.text
    val haptics = Weave.haptics

    fun put(v: Int) {
        if (round.locked || selected < 0 || s.givens[selected] != 0) return
        grid[selected] = v
        if (s.isSolved(grid.toIntArray())) round.onSolved()
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            WeaveSurface(
                modifier = Modifier.aspectRatio(1f),
                shape = Weave.shapes.control,
                ground = Weave.colors.borderStrong,
            ) {
                Column(Modifier.fillMaxSize().padding(Weave.space.space05)) {
                    for (r in 0 until n) Row(Modifier.weight(1f)) {
                        for (c in 0 until n) {
                            val i = r * n + c
                            val given = s.givens[i] != 0
                            val related = selected >= 0 && (selected / n == r || selected % n == c ||
                                (selected / n / s.boxRows == r / s.boxRows && selected % n / s.boxCols == c / s.boxCols))
                            val bg = when {
                                round.locked -> Weave.colors.surfaceRaised
                                i == selected -> Weave.colors.accent.copy(alpha = 0.34f)
                                selValue != 0 && shown[i] == selValue -> Weave.colors.info.copy(alpha = 0.18f)
                                related -> Weave.colors.surfaceOverlay
                                else -> Weave.colors.surfaceRaised
                            }
                            WeaveSurface(
                                action = WeaveAction.Click(
                                    onClick = {
                                        haptics.tick()
                                        selected = i
                                    },
                                    label = "Row ${r + 1} column ${c + 1}",
                                ),
                                indication = WeaveIndication.PressScale,
                                enabled = !round.locked,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "Row ${r + 1}, column ${c + 1}, " +
                                            if (shown[i] == 0) "empty" else "${shown[i]}" +
                                            if (given) ", given" else "" + if (i == selected) ", selected" else ""
                                    }
                                    .cellBorders(
                                        thick = Weave.stroke.emphasis,
                                        top = r > 0 && r % s.boxRows == 0,
                                        bottom = r < n - 1 && (r + 1) % s.boxRows == 0,
                                        left = c > 0 && c % s.boxCols == 0,
                                        right = c < n - 1 && (c + 1) % s.boxCols == 0,
                                        line = line,
                                    ),
                                ground = bg,
                                contentAlignment = Alignment.Center,
                            ) {
                                if (shown[i] != 0) {
                                    WeaveText(
                                        "${shown[i]}",
                                        style = if (n <= 4) Weave.type.headline else Weave.type.title,
                                        color = when {
                                            i in bad && !given -> Weave.colors.dangerText
                                            given -> Weave.colors.text
                                            else -> Weave.colors.paletteColor(0)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(Weave.space.space3))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            for (v in 1..n) {
                WeaveButton(
                    text = "$v",
                    onClick = { put(v) },
                    kind = WeaveButtonKind.Secondary,
                    enabled = !round.locked,
                )
            }
            WeaveButton(
                text = "Erase",
                onClick = { put(0) },
                icon = Weave.icons.backspace,
                kind = WeaveButtonKind.Secondary,
                enabled = !round.locked,
            )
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
    val cellGround = Weave.colors.surfaceRaised
    val lineColor = if (solved) Weave.colors.success else Weave.colors.accent
    val wallColor = Weave.colors.warning
    val gapDp = Weave.space.space05
    val cornerDp = Weave.space.space2
    val wallStroke = Weave.space.space1 + Weave.space.space05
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
            val gap = gapDp.toPx()
            val corner = cornerDp.toPx()
            val onPath = shown.toSet()
            for (i in 0 until n * n) {
                drawRoundRect(
                    if (i in onPath) lineColor.copy(alpha = 0.22f) else cellGround,
                    Offset(i % n * cellPx + gap, i / n * cellPx + gap),
                    Size(cellPx - 2 * gap, cellPx - 2 * gap),
                    androidx.compose.ui.geometry.CornerRadius(corner),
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
            drawWalls(z, cellPx, wallColor, wallStroke)
        }
        // Numbered checkpoints on top of the line.
        val cell = maxWidth / n
        val shownSet = shown.toSet()
        for ((i, num) in z.numbers) {
            WeaveSurface(
                modifier = Modifier
                    .offset(cell * (i % n) + cell * 0.2f, cell * (i / n) + cell * 0.2f)
                    .size(cell * 0.6f),
                shape = Weave.shapes.round,
                ground = if (i in shownSet) Weave.colors.text else Weave.colors.textSecondary,
                contentAlignment = Alignment.Center,
            ) {
                WeaveText(
                    "$num",
                    style = Weave.type.titleSmall,
                    color = Weave.colors.background,
                )
            }
        }
    }
}

private fun centre(cell: Int, n: Int, size: Float) = Offset((cell % n + 0.5f) * size, (cell / n + 0.5f) * size)

private fun DrawScope.drawWalls(z: Zip, cellPx: Float, color: Color, stroke: Dp) {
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
        drawLine(color, start, end, strokeWidth = stroke.toPx(), cap = StrokeCap.Round)
    }
}

private fun DrawScope.dpToPx(): Float = 5f * density
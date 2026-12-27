package com.braine.app.table

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import com.braine.app.data.GameId
import com.braine.app.data.Skill

/** The two inks a game's card is printed in. Each skill is a suit. */
enum class Suit(val ink: Color, val second: Color) {
    BLUE(Colors.navy, Color(0xFFC2912B)),
    GREEN(Colors.green, Color(0xFFC2912B)),
    RED(Colors.red, Colors.gold),
    BRONZE(Color(0xFF8A5A10), Colors.red),
    BLACK(Colors.ink, Colors.red),
    WINE(Color(0xFF5A1A2C), Color(0xFFC2912B)),
}

val Skill.suit: Suit
    get() = when (this) {
        Skill.WORKING_MEMORY -> Suit.BLUE
        Skill.SHORT_TERM -> Suit.GREEN
        Skill.VISUAL -> Suit.RED
        Skill.ATTENTION -> Suit.BRONZE
        Skill.PROCESSING -> Suit.BLACK
        Skill.LOGIC -> Suit.WINE
    }

private val paths = HashMap<String, Path>()

/** SVG path data as a path, parsed once. Only for the main thread, where drawing happens. */
fun vector(data: String): Path = paths.getOrPut(data) { PathParser().parsePathString(data).toPath() }

/** Draws on a 48×48 sheet with a main ink, a second one, and the colour of the paper. */
private class Pen(private val d: DrawScope, val a: Color, val b: Color, val paper: Color) {
    fun box(x: Float, y: Float, w: Float, h: Float, r: Float, c: Color, alpha: Float = 1f) =
        d.drawRoundRect(c, Offset(x, y), Size(w, h), CornerRadius(r), alpha = alpha)

    fun dot(x: Float, y: Float, r: Float, c: Color, alpha: Float = 1f) = d.drawCircle(c, r, Offset(x, y), alpha)
    fun fill(data: String, c: Color, alpha: Float = 1f) = d.drawPath(vector(data), c, alpha)
    fun line(data: String, c: Color, w: Float, alpha: Float = 1f) =
        d.drawPath(vector(data), c, alpha, Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))

    fun turned(degrees: Float, x: Float, y: Float, draw: Pen.() -> Unit) = d.rotate(degrees, Offset(x, y)) { draw() }
}

fun DrawScope.symbol(
    game: GameId,
    ink: Color = game.skill.suit.ink,
    second: Color = game.skill.suit.second,
    paper: Color = Colors.card,
    at: Offset = Offset.Zero,
    side: Float = size.minDimension,
) = withTransform({
    translate(at.x, at.y)
    scale(side / 48f, side / 48f, Offset.Zero)
}) { Pen(this, ink, second, paper).print(game) }

@Composable
fun Symbol(game: GameId, size: Dp, modifier: Modifier = Modifier) =
    Canvas(modifier.size(size)) { symbol(game) }

private fun Pen.print(game: GameId) {
    when (game) {
        GameId.N_BACK -> {
            box(5f, 5f, 23f, 23f, 4f, b, 0.4f)
            box(12.5f, 12.5f, 23f, 23f, 4f, b, 0.75f)
            box(20f, 20f, 23f, 23f, 4f, a)
        }
        GameId.DIGIT_SPAN -> {
            box(3f, 9f, 20f, 30f, 4f, a)
            box(25f, 9f, 20f, 30f, 4f, a)
            line("M8.5 16h9l-6 7c4-1 7 1 7 4.500c0 5-6 6.500-10.500 3.500M30.500 16h9.500l-5.500 16.500", paper, 3f)
            line("M3 24h20M25 24h20", paper, 1f, 0.35f)
        }
        GameId.REVERSE_SPAN -> {
            fill("M12 8h24v4c0 8-9 8.500-9 12s9 4 9 12v4H12v-4c0-8 9-8.500 9-12s-9-4-9-12z", b, 0.55f)
            fill("M16 14h16c-1.500 4.500-6 5-8 8c-2-3-6.500-3.500-8-8zM14 40c0-6 5-8.500 10-8.500S34 34 34 40zM23.300 21h1.400v12h-1.400z", a)
            box(8f, 4f, 32f, 5f, 2f, a)
            box(8f, 39f, 32f, 5f, 2f, a)
        }
        GameId.SEQUENCE -> {
            line("M8 37L17 15l14 15l9-19", b, 2.6f)
            dot(8f, 37f, 4.5f, a)
            dot(17f, 15f, 4.5f, a)
            dot(31f, 30f, 4.5f, a)
            fill("M40 2l2.500 6.500L49 11l-6.500 2.500L40 20l-2.500-6.500L31 11l6.500-2.500z", a)
        }
        GameId.PATTERN -> for (i in 0 until 9) {
            val on = i == 0 || i == 4 || i == 5 || i == 7
            box(5f + i % 3 * 13.5f, 5f + i / 3 * 13.5f, 11.5f, 11.5f, 2.5f, if (on) a else b, if (on) 1f else 0.45f)
        }
        GameId.WORD_RECALL -> {
            fill("M24 13C18.500 9 11 8 4 9v28c7-1 14.500 0 20 4c5.500-4 13-5 20-4V9c-7-1-14.500 0-20 4z", a)
            line("M24 13v28M9 16c4-0.300 7.500 0.300 10.500 2M9 23c4-0.300 7.500 0.300 10.500 2M39 16c-4-0.300-7.500 0.300-10.500 2M39 23c-4-0.300-7.500 0.300-10.500 2", paper, 2f, 0.7f)
        }
        GameId.MENTAL_MATH -> {
            box(4f, 6f, 40f, 36f, 6f, a)
            dot(24f, 15f, 3.4f, paper)
            box(13f, 22f, 22f, 4.4f, 2.2f, paper)
            dot(24f, 33.5f, 3.4f, paper)
        }
        GameId.STROOP -> {
            dot(17.5f, 27f, 14f, a)
            dot(31f, 20f, 14f, b, 0.85f)
            fill("M19.500 13.200a14 14 0 0 1 10.700 20.700a14 14 0 0 1-10.700-20.700z", paper, 0.75f)
        }
        GameId.PAIRS -> {
            turned(-12f, 16f, 24f) { box(6f, 9f, 21f, 30f, 4f, b) }
            turned(9f, 30f, 23f) { box(20f, 8f, 21f, 30f, 4f, a) }
            fill("M31 15l5 8l-5.500 8l-5-8z", paper)
        }
        GameId.BLIND_PATH -> {
            dot(24f, 24f, 20f, a)
            line("M24 9a15 15 0 1 0 0.010 0z", paper, 1f, 0.3f)
            fill("M33 13l-5 14.500l-7.500-7.500z", paper)
            fill("M15 35l5-14.500l7.500 7.500z", b)
        }
        GameId.TALLY -> {
            for (x in listOf(8f, 17f, 26f, 35f)) box(x, 7f, 5f, 34f, 2.5f, a)
            line("M4 35L44 13", b, 5f)
        }
        GameId.CODE_BREAKER -> {
            line("M14 22v-6a10 10 0 0 1 20 0v6", b, 5f)
            box(7f, 20f, 34f, 24f, 6f, a)
            fill("M24 26.500a4 4 0 0 1 2 7.400V38h-4v-4.100a4 4 0 0 1 2-7.400z", paper)
        }
        GameId.QUEENS -> crown()
        GameId.TANGO -> {
            fill("M24 5a19 19 0 0 0 0 38z", a)
            fill("M24 5a19 19 0 0 1 0 38z", b)
            fill("M24 14a10 10 0 0 0 0 20zM24 14a10 10 0 0 1 0 20a13 13 0 0 0 0-20z", paper, 0.8f)
        }
        GameId.ZIP -> {
            line("M9 10h21a7 7 0 0 1 0 14H18a7 7 0 0 0 0 14h21", a, 7f)
            dot(9f, 10f, 6f, b)
            dot(39f, 38f, 6f, b)
        }
        GameId.MINI_SUDOKU -> {
            box(5f, 5f, 38f, 38f, 5f, a)
            line("M24 5v38M5 24h38", paper, 2.5f)
            line("M12.500 11.500L15 10v9.500M30 11.500c5-3.500 7.500 1.500 0 8h6.500M11.500 30h6l-4 4c5 0 4.500 5-2 4", paper, 2.2f)
        }
    }
}

private fun Pen.crown() {
    fill("M7 35L5 14l10.500 9L24 8l8.500 15L43 14l-2 21z", a)
    box(7f, 37.5f, 34f, 5f, 2f, a)
    dot(5f, 12.5f, 3f, b)
    dot(24f, 6.5f, 3f, b)
    dot(43f, 12.5f, 3f, b)
}

/** What each game's symbol is called, for a player who can't see it. */
val GameId.symbolName: String
    get() = when (this) {
        GameId.N_BACK -> "squares"
        GameId.DIGIT_SPAN -> "numbers"
        GameId.REVERSE_SPAN -> "hourglass"
        GameId.SEQUENCE -> "star"
        GameId.PATTERN -> "mosaic"
        GameId.WORD_RECALL -> "book"
        GameId.MENTAL_MATH -> "slate"
        GameId.STROOP -> "circles"
        GameId.PAIRS -> "cards"
        GameId.BLIND_PATH -> "compass"
        GameId.TALLY -> "tally"
        GameId.CODE_BREAKER -> "padlock"
        GameId.QUEENS -> "crown"
        GameId.TANGO -> "eclipse"
        GameId.ZIP -> "rope"
        GameId.MINI_SUDOKU -> "grid"
    }

// -------------------------------------------------------------------------- Pieces of the boards

fun DrawScope.sun(side: Float = size.minDimension, at: Offset = Offset.Zero) = withTransform({
    translate(at.x, at.y)
    scale(side / 48f, side / 48f, Offset.Zero)
}) {
    for (i in 0 until 8) rotate(i * 45f, Offset(24f, 24f)) {
        drawRoundRect(Colors.goldEdge, Offset(21.8f, 3f), Size(4.4f, 8f), CornerRadius(2.2f))
    }
    drawCircle(Colors.goldEdge, 12.5f, Offset(24f, 24f))
    drawCircle(Colors.gold, 10.5f, Offset(24f, 24f))
}

fun DrawScope.moon(side: Float = size.minDimension, at: Offset = Offset.Zero) = withTransform({
    translate(at.x, at.y)
    scale(side / 48f, side / 48f, Offset.Zero)
}) { drawPath(vector("M31 6A19 19 0 1 0 42 31A16 16 0 0 1 31 6z"), Colors.navy) }

/** Points right; turn it with [degrees]. */
fun DrawScope.arrow(color: Color, degrees: Float) = rotate(degrees) {
    withTransform({ scale(size.minDimension / 48f, size.minDimension / 48f, Offset.Zero) }) {
        drawPath(vector("M4 19h21V7l19 17l-19 17V29H4z"), color)
    }
}

package com.braine.app.table

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.braine.app.data.GameId

/** A card is always this much taller than it is wide. */
const val CARD_RATIO = 164f / 112f

/** An empty card [width] wide with a printed border in [border]. */
@Composable
fun BlankCard(
    width: Dp,
    border: Color,
    modifier: Modifier = Modifier,
    height: Dp = width * CARD_RATIO,
    content: @Composable BoxScope.() -> Unit = {},
) {
    // A big card has the same thin border as a small one, not a bigger copy of it.
    val unit = minOf(width, 150.dp)
    val shape = RoundedCornerShape(unit * 0.116f)
    Box(
        modifier
            .size(width, height)
            .shadow(7.dp, shape)
            .drawBehind {
                val u = unit.toPx()
                drawRoundRect(Colors.card, cornerRadius = CornerRadius(u * 0.116f))
                val inset = u * 0.0625f
                drawRoundRect(
                    border, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
                    CornerRadius(u * 0.07f), Stroke(u * 0.013f),
                )
            },
        contentAlignment = Alignment.Center,
        content = content,
    )
}

/** A game's card, face up. The number in the corner is the best [level], and a dash before the first game. */
@Composable
fun GameCard(
    game: GameId,
    level: Int,
    width: Dp,
    modifier: Modifier = Modifier,
    named: Boolean = true,
    rank: @Composable BoxScope.() -> Unit = { Rank(game, level, width) },
) {
    BlankCard(width, game.skill.suit.ink, modifier) {
        rank()
        Symbol(game, width * 0.5f)
        if (named) Words(
            game.title, Type.print(width.value * 0.128f),
            Modifier.align(Alignment.BottomCenter).padding(bottom = width * 0.105f, start = 4.dp, end = 4.dp),
            color = Colors.ink, align = TextAlign.Center, maxLines = 1,
        )
    }
}

@Composable
fun BoxScope.Rank(game: GameId, level: Int, width: Dp, modifier: Modifier = Modifier, color: Color = game.skill.suit.ink) =
    Words(
        if (level > 0) "$level" else "–", Type.print(width.value * 0.24f),
        modifier.align(Alignment.TopStart).padding(start = width * 0.11f, top = width * 0.07f), color = color,
    )

/** A card, face down. [sealed] marks it as played today. */
@Composable
fun CardBack(width: Dp, modifier: Modifier = Modifier, sealed: Boolean = false) {
    val shape = RoundedCornerShape(width * 0.116f)
    Box(
        modifier
            .size(width, width * CARD_RATIO)
            .shadow(7.dp, shape)
            .cardBack(),
        contentAlignment = Alignment.Center,
    ) {
        if (sealed) Seal(width * 0.46f)
    }
}

@Composable
private fun Seal(size: Dp) = Box(
    Modifier.size(size).shadow(3.dp, CircleShape).drawBehind {
        drawCircle(Colors.gold)
        drawCircle(Colors.back, this.size.minDimension * 0.44f, style = Stroke(this.size.minDimension * 0.035f))
        val s = this.size.minDimension
        val tick = Path().apply {
            moveTo(s * 0.33f, s * 0.52f)
            lineTo(s * 0.45f, s * 0.64f)
            lineTo(s * 0.68f, s * 0.37f)
        }
        drawPath(tick, Colors.ink, style = Stroke(s * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    },
)

/** The pattern printed on every back: red diamonds inside a gold line. */
fun Modifier.cardBack() = drawWithCache {
    val w = size.width
    val side = (w * 0.13f).toInt().coerceAtLeast(4)
    val tile = ImageBitmap(side, side)
    Canvas(tile).apply {
        val s = side.toFloat()
        val paint = Paint().apply { color = Colors.red }
        drawRect(0f, 0f, s, s, paint)
        paint.color = Color(0xFF8D1A28)
        drawPath(
            Path().apply {
                moveTo(0f, 0f); lineTo(s / 2, s / 2); lineTo(0f, s); close()
                moveTo(s, 0f); lineTo(s / 2, s / 2); lineTo(s, s); close()
            },
            paint,
        )
    }
    val diamonds = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
    val inset = w * 0.07f
    val inner = Size(w - 2 * inset, size.height - 2 * inset)
    onDrawBehind {
        drawRoundRect(Colors.back, cornerRadius = CornerRadius(w * 0.116f))
        drawRoundRect(diamonds, Offset(inset, inset), inner, CornerRadius(w * 0.06f))
        drawRoundRect(Colors.gold, Offset(inset, inset), inner, CornerRadius(w * 0.06f), Stroke(w * 0.013f))
    }
}

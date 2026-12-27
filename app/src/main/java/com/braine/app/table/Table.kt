package com.braine.app.table

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braine.app.R

/** What the table is made of. Braine has one look, by day and by night. */
object Colors {
    val clothLight = Color(0xFF1D4A33)
    val cloth = Color(0xFF133524)
    val clothDeep = Color(0xFF0B2217)
    val tray = Color(0xFF0C2518)
    val slot = Color(0xFF1A4430)

    val card = Color(0xFFF3EAD6)
    val cardEdge = Color(0xFFB9A77F)
    val cardShade = Color(0xFFD8CAA6)
    val ink = Color(0xFF1C1A17)
    val inkSoft = Color(0xFF6B6253)

    val gold = Color(0xFFE0AD3C)
    val goldEdge = Color(0xFF94691A)
    val goldPale = Color(0xFFFFF3CF)
    val red = Color(0xFFA51D2D)
    val redEdge = Color(0xFF5D0F19)
    val back = Color(0xFF7C1825)
    val navy = Color(0xFF1F3F78)
    val green = Color(0xFF23603A)
    val right = Color(0xFF3F9A5F)

    /** Quiet words on the cloth. */
    val pale = Color(0xFFB9CDBD)

    /** Bad news on the cloth. */
    val alarm = Color(0xFFFFA79C)
}

object Type {
    private val abril = FontFamily(Font(R.font.abril_fatface))
    private val figtree = FontFamily(
        listOf(FontWeight.W500, FontWeight.W600, FontWeight.W700).map {
            Font(R.font.figtree, it, variationSettings = FontVariation.Settings(FontVariation.weight(it.weight)))
        },
    )

    /** Names, numbers and anything printed on a card. */
    fun print(size: Float) = TextStyle(fontFamily = abril, fontSize = size.sp, lineHeight = (size * 1.18f).sp)

    /** Everything that is read. */
    fun text(size: Float, weight: FontWeight = FontWeight.W600) =
        TextStyle(fontFamily = figtree, fontSize = size.sp, fontWeight = weight, lineHeight = (size * 1.42f).sp)
}

@Composable
fun Words(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Colors.card,
    align: TextAlign = TextAlign.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
) = BasicText(
    text,
    modifier,
    style.copy(color = color, textAlign = align),
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
)

/**
 * The table every screen lies on. It is drawn for a phone of 390×780 and scaled as a whole to the
 * real screen, like a board, so a small phone shows the same table smaller instead of a cut one.
 */
@Composable
fun Stage(content: @Composable BoxScope.() -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize().cloth(), contentAlignment = Alignment.TopCenter) {
        val unit = minOf(maxWidth / 390.dp, maxHeight / 780.dp)
        CompositionLocalProvider(LocalDensity provides Density(LocalDensity.current.density * unit, 1f)) {
            Box(Modifier.fillMaxHeight().widthIn(max = 460.dp).fillMaxWidth(), content = content)
        }
    }
}

/** Green cloth: lighter where the lamp hangs, with a fine weave. */
private fun Modifier.cloth() = drawWithCache {
    val lamp = Brush.radialGradient(
        0f to Colors.clothLight, 0.62f to Colors.cloth, 1f to Colors.clothDeep,
        center = Offset(size.width / 2, size.height * 0.38f),
        radius = size.height * 0.8f,
    )
    val side = (4 * density).toInt().coerceAtLeast(4)
    val tile = ImageBitmap(side, side)
    Canvas(tile).apply {
        val thread = Paint().apply { strokeWidth = density * 0.8f }
        val s = side.toFloat()
        thread.color = Color(0x14000000)
        drawLine(Offset(0f, 0f), Offset(s, s), thread)
        thread.color = Color(0x08FFFFFF)
        drawLine(Offset(s, 0f), Offset(0f, s), thread)
    }
    val weave = ShaderBrush(ImageShader(tile, TileMode.Repeated, TileMode.Repeated))
    onDrawBehind {
        drawRect(lamp)
        drawRect(weave)
    }
}

package com.braine.app.table

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.braine.app.logic.pieceHeld

/** The small buzz of touching a piece. Silent when the house rules say so. */
val LocalTick = staticCompositionLocalOf<() -> Unit> { {} }

/**
 * A thick piece lying on the cloth: a face, the edge under it and a short shadow. It sinks while it
 * is pressed, and stays down when [down].
 */
@Composable
fun Piece(
    modifier: Modifier = Modifier,
    face: Color = Colors.card,
    edge: Color = Colors.cardEdge,
    corner: Dp = 12.dp,
    thick: Dp = 5.dp,
    down: Boolean = false,
    ring: Color = Color.Unspecified,
    label: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val held = pieceHeld(down, pressed, enabled)
    // Press snaps down quickly; lifting lets the piece settle back calmly. The same channel is
    // kept when a tap turns into a held state, so it never dips or restarts mid-tap.
    val sink by animateFloatAsState(
        targetValue = if (held) 1f else 0f,
        animationSpec = if (held) tween(60, easing = FastOutSlowInEasing) else tween(150, easing = FastOutSlowInEasing),
        label = "sink",
    )
    val scale by animateFloatAsState(
        targetValue = if (enabled && pressed) 0.985f else 1f,
        animationSpec = if (enabled && pressed) tween(60, easing = FastOutSlowInEasing) else tween(150, easing = FastOutSlowInEasing),
        label = "pressScale",
    )
    val faceNow by animateColorAsState(face, tween(110), label = "face")
    val edgeNow by animateColorAsState(edge, tween(110), label = "edge")
    val tick = LocalTick.current
    Box(
        modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (onClick == null) Modifier
                else Modifier.clickable(touch, null, enabled, role = Role.Button) {
                    tick()
                    onClick()
                },
            )
            .then(if (label == null) Modifier else Modifier.semantics { contentDescription = label })
            .drawBehind {
                val t = thick.toPx()
                val r = CornerRadius(corner.toPx())
                val body = Size(size.width, size.height - t)
                val drop = sink * 0.75f * t
                drawRoundRect(Color(0x59000000), Offset(0f, t + 3.dp.toPx()), body, r)
                drawRoundRect(edgeNow, Offset(0f, t), body, r)
                drawRoundRect(faceNow, Offset(0f, drop), body, r)
                if (ring.isSpecified) {
                    val w = 4.dp.toPx()
                    drawRoundRect(
                        ring, Offset(w / 2, drop + w / 2), Size(body.width - w, body.height - w),
                        CornerRadius(r.x - w / 2), Stroke(w),
                    )
                }
            }
            .padding(bottom = thick),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.graphicsLayer { translationY = sink * 0.75f * thick.toPx() }, Alignment.Center, content = content)
    }
}

/** The main thing to do on a screen. */
@Composable
fun Key(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, size: Float = 22f) {
    Piece(
        modifier.height(58.dp),
        face = if (enabled) Colors.card else lerp(Colors.card, Colors.cloth, 0.62f),
        edge = if (enabled) Colors.cardEdge else lerp(Colors.cardEdge, Colors.cloth, 0.62f),
        enabled = enabled,
        onClick = onClick,
    ) {
        Words(
            text, Type.print(size), Modifier.padding(horizontal = 6.dp),
            color = if (enabled) Colors.ink else Colors.ink.copy(alpha = 0.55f), align = TextAlign.Center, maxLines = 1,
        )
    }
}

/** The other thing to do: only words, but a full-size target. */
@Composable
fun Quiet(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Colors.card,
    enabled: Boolean = true,
) {
    val tick = LocalTick.current
    Box(
        modifier.height(48.dp).clickable(null, null, enabled, role = Role.Button) {
            tick()
            onClick()
        }.padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Words(text, Type.text(15f), color = color, maxLines = 1) }
}

@Composable
fun CloseButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Colors.card) {
    Box(
        modifier.size(48.dp).clickable(null, null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Canvas(Modifier.size(15.dp)) { cross(color, 3.dp.toPx()) } }
}

fun DrawScope.cross(color: Color, stroke: Float) {
    drawLine(color, Offset.Zero, Offset(size.width, size.height), stroke, StrokeCap.Round)
    drawLine(color, Offset(size.width, 0f), Offset(0f, size.height), stroke, StrokeCap.Round)
}

/** What a mistake costs. The second character asks for a printed heart; without it Android draws a red emoji. */
const val HEART = "♥\uFE0E"

/** A chip seen from above, with its edge and shadow below it. */
fun DrawScope.chip(color: Color, center: Offset = this.center, radius: Float = size.minDimension / 2) {
    val r = radius
    val box = Offset(center.x - r, center.y - r)
    drawCircle(Color(0x66000000), r, center + Offset(0f, r * 0.26f))
    drawCircle(lerp(color, Color.Black, 0.45f), r, center + Offset(0f, r * 0.13f))
    drawCircle(color, r, center)
    repeat(6) { drawArc(Colors.card, -102f + it * 60, 24f, useCenter = true, box, Size(2 * r, 2 * r)) }
    drawCircle(color, r * 0.73f, center)
    drawCircle(Color(0x55FFFFFF), r * 0.69f, center, style = Stroke(r * 0.06f))
}

@Composable
fun Chip(color: Color, modifier: Modifier = Modifier, size: Dp = 44.dp, text: String? = null) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { chip(color) }
        if (text != null) Words(text, Type.print(size.value * 0.32f), maxLines = 1)
    }
}

/** Chips piled up, seen from the side. [colorOf] gives each one its colour, from the bottom. */
fun DrawScope.chipStack(count: Int, step: Float, thick: Float, colorOf: (Int) -> Color) {
    val w = size.width
    val r = CornerRadius(w * 0.16f, thick / 2)
    for (i in 0 until count) {
        val y = size.height - thick - i * step
        val c = colorOf(i)
        drawRoundRect(Color(0x66000000), Offset(0f, y + thick * 0.12f), Size(w, thick), r)
        drawRoundRect(c, Offset(0f, y), Size(w, thick), r)
        // The pale marks on the rim.
        for (k in 0..3) drawRect(Colors.card, Offset(w * (0.05f + k * 0.26f), y + thick * 0.12f), Size(w * 0.11f, thick * 0.76f))
    }
    if (count > 0) {
        val top = size.height - thick - (count - 1) * step
        drawOval(Colors.card, Offset(0f, top - thick * 0.45f), Size(w, thick * 1.05f))
        drawOval(colorOf(count - 1), Offset(w * 0.06f, top - thick * 0.32f), Size(w * 0.88f, thick * 0.78f))
    }
}

/** Digits as pieces. [corner] is the bottom left key, where a game can put something of its own. */
@Composable
fun NumberPad(
    enabled: Boolean,
    onDigit: (Char) -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    corner: (@Composable (Modifier) -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        for (row in listOf("123", "456", "789")) Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            for (d in row) Digit(d, enabled, onDigit, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            if (corner == null) Spacer(Modifier.weight(1f)) else corner(Modifier.weight(1f).height(PAD_KEY))
            Digit('0', enabled, onDigit, Modifier.weight(1f))
            Piece(
                Modifier.weight(1f).height(PAD_KEY), Colors.slot, Colors.clothDeep,
                label = "Delete", enabled = enabled, onClick = onBackspace,
            ) {
                Canvas(Modifier.size(26.dp, 20.dp)) {
                    scale(size.width / 26f, size.width / 26f, Offset.Zero) {
                        drawPath(vector("M8 1h15a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H8L1 10z"), Colors.card, style = Stroke(2.2f))
                        drawPath(vector("M12 6l7 8M19 6l-7 8"), Colors.card, style = Stroke(2.2f, cap = StrokeCap.Round))
                    }
                }
            }
        }
    }
}

private val PAD_KEY = 54.dp

@Composable
private fun Digit(d: Char, enabled: Boolean, onDigit: (Char) -> Unit, modifier: Modifier) {
    Piece(
        modifier.height(PAD_KEY),
        face = if (enabled) Colors.card else lerp(Colors.card, Colors.cloth, 0.55f),
        edge = if (enabled) Colors.cardEdge else lerp(Colors.cardEdge, Colors.cloth, 0.55f),
        enabled = enabled,
        onClick = { onDigit(d) },
    ) { Words("$d", Type.print(25f), color = Colors.ink) }
}

/** A card laid over the table that needs an answer first. Back and a tap beside it mean [onNo]. */
@Composable
fun AskCard(
    visible: Boolean,
    title: String,
    text: String,
    no: String,
    yes: String,
    onNo: () -> Unit,
    onYes: () -> Unit,
) {
    BackHandler(visible, onNo)
    AnimatedVisibility(visible, enter = fadeIn(tween(160)), exit = fadeOut(tween(110))) {
        Box(
            Modifier.fillMaxSize().background(Color(0xC2061009)).clickable(null, null, onClick = onNo),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .animateEnterExit(
                        enter = androidx.compose.animation.slideInVertically(tween(200)) { it / 5 },
                        exit = androidx.compose.animation.ExitTransition.None,
                    )
                    .padding(horizontal = 30.dp)
                    .shadow(14.dp, RoundedCornerShape(18.dp))
                    .background(Colors.card, RoundedCornerShape(18.dp))
                    .clickable(null, null) {}
                    .drawBehind {
                        val inset = 9.dp.toPx()
                        drawRoundRect(
                            Colors.red, Offset(inset, inset), Size(size.width - 2 * inset, size.height - 2 * inset),
                            CornerRadius(11.dp.toPx()), Stroke(1.5.dp.toPx()),
                        )
                    }
                    .padding(start = 28.dp, end = 28.dp, top = 30.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Words(title, Type.print(30f), color = Colors.ink, align = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Words(text, Type.text(15.5f), color = Colors.inkSoft, align = TextAlign.Center)
                Spacer(Modifier.height(20.dp))
                Piece(Modifier.fillMaxWidth().height(56.dp), Colors.red, Colors.redEdge, onClick = onNo) {
                    Words(no, Type.print(20f))
                }
                Spacer(Modifier.height(4.dp))
                Quiet(yes, onYes, color = Colors.ink)
            }
        }
    }
}

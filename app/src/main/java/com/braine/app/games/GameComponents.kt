package com.braine.app.games

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.braine.app.data.Difficulty
import com.braine.app.table.Chip
import com.braine.app.table.CloseButton
import com.braine.app.table.Colors
import com.braine.app.table.GameCard
import com.braine.app.table.HEART
import com.braine.app.table.Piece
import com.braine.app.table.Type
import com.braine.app.table.Words

/** The stake a game is played for. */
val Difficulty.chip: Color
    get() = when (this) {
        Difficulty.EASY -> Colors.green
        Difficulty.NORMAL -> Colors.navy
        Difficulty.HARD -> Colors.red
    }

/**
 * The table around every game: three chips to lose, the level, and the chips won. With [card], the
 * card being played lies below the board.
 */
@Composable
fun GameFrame(
    session: GameSession,
    best: Int,
    card: Boolean,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    var banked by remember { mutableIntStateOf(0) }
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(top = 4.dp)) {
            Box(Modifier.fillMaxWidth().height(48.dp)) {
                CloseButton("Pause", onClose, Modifier.padding(start = 10.dp))
                Row(
                    Modifier.align(Alignment.Center).semantics(mergeDescendants = true) {
                        contentDescription = "${session.lives} of ${session.maxLives} chips left"
                    },
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) { repeat(session.maxLives) { LifeChip(lost = it >= session.lives) } }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Figure("Level", "${session.level}")
                Spacer(Modifier.weight(1f))
                Figure("Chips won", "$banked", Alignment.End)
            }
            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp)) { content() }
            if (card) GameCard(
                session.game, best, 74.dp,
                Modifier.align(Alignment.CenterHorizontally).padding(bottom = 12.dp), named = false,
            )
        }
        Winnings(session, onBanked = { banked = it }, banked)
    }
}

@Composable
private fun Figure(label: String, value: String, side: Alignment.Horizontal = Alignment.Start) = Column(horizontalAlignment = side) {
    Words(label, Type.text(12f), color = Colors.pale)
    Words(value, Type.print(33f), maxLines = 1)
}

/** One of the chips you can lose. A mistake sends it off the table. */
@Composable
private fun LifeChip(lost: Boolean) {
    val away by animateFloatAsState(if (lost) 1f else 0f, tween(550, easing = FastOutSlowInEasing), label = "away")
    Chip(
        Colors.red,
        Modifier.graphicsLayer {
            translationX = away * 150.dp.toPx()
            translationY = away * -120.dp.toPx()
            rotationZ = away * 160f
            alpha = 1f - ((away - 0.55f) / 0.45f).coerceIn(0f, 1f)
        },
        text = HEART,
    )
}

/** The chips a round won, moving from the board to the count. The count changes when they arrive. */
@Composable
private fun BoxScope.Winnings(session: GameSession, onBanked: (Int) -> Unit, banked: Int) {
    val time = remember { Animatable(1f) }
    var won by remember { mutableIntStateOf(0) }
    LaunchedEffect(session.score) {
        won = session.score - banked
        if (won <= 0) return@LaunchedEffect
        time.snapTo(0f)
        time.animateTo(1f, tween(640, easing = LinearEasing))
        onBanked(session.score)
    }
    if (won > 0 && session.score != banked) {
        for (k in 3 downTo 0) Chip(
            session.difficulty.chip,
            Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val p = FastOutSlowInEasing.transform(((time.value * 640 - k * 70) / 420).coerceIn(0f, 1f))
                    translationX = p * 148.dp.toPx()
                    translationY = 20.dp.toPx() + k * 5.dp.toPx() - p * 300.dp.toPx()
                    scaleX = 1f - 0.4f * p
                    scaleY = scaleX
                    alpha = if (p < 1f) 1f else 0f
                },
            size = 48.dp,
            text = if (k == 0) "+$won" else null,
        )
    }
}

enum class Tone(val color: Color) { PLAIN(Colors.card), TURN(Colors.gold), GOOD(Colors.gold), BAD(Colors.alarm) }

/**
 * What is going on, above the board: a few printed words, and the detail under them. A screen reader says it
 * whenever it changes, so a [detail] with a running clock needs a [spoken] one without it.
 */
@Composable
fun Say(title: String, detail: String = "", tone: Tone = Tone.PLAIN, spoken: String = detail) {
    Column(
        Modifier.fillMaxWidth().height(74.dp).clearAndSetSemantics {
            contentDescription = if (spoken.isEmpty()) title else "$title. $spoken"
            liveRegion = LiveRegionMode.Polite
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Words(title, Type.print(26f), color = tone.color, align = TextAlign.Center, maxLines = 1)
        Words(detail, Type.text(14f), color = Colors.pale, align = TextAlign.Center, maxLines = 1)
    }
}

/** The sunken tray the pieces of a board lie in. */
@Composable
fun Tray(modifier: Modifier = Modifier, padding: Dp = 14.dp, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier
            .drawBehind {
                val r = CornerRadius(20.dp.toPx())
                drawRoundRect(Color(0x1CFFFFFF), Offset(0f, 1.dp.toPx()), size, r)
                drawRoundRect(Colors.tray, cornerRadius = r)
                drawRoundRect(
                    Brush.verticalGradient(0f to Color(0x80000000), 1f to Color.Transparent, endY = 14.dp.toPx()),
                    size = Size(size.width, size.height), cornerRadius = r,
                )
            }
            .padding(padding),
        content = content,
    )
}

enum class TileState { IDLE, LIT, TRACE, WRONG, MISSED }

/** A square board of thick tiles. */
@Composable
fun TileGrid(
    size: Int,
    stateOf: (Int) -> TileState,
    enabled: Boolean,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val small = size >= 6
    val gap = if (small) 6.dp else 10.dp
    Tray(modifier.aspectRatio(1f), if (small) 10.dp else 14.dp) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
            for (r in 0 until size) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (c in 0 until size) {
                    val i = r * size + c
                    val state = stateOf(i)
                    Piece(
                        Modifier.weight(1f).fillMaxSize(),
                        face = when (state) {
                            TileState.LIT -> Colors.gold
                            TileState.WRONG -> Colors.red
                            TileState.TRACE -> Colors.navy
                            else -> Colors.card
                        },
                        edge = when (state) {
                            TileState.LIT, TileState.MISSED -> Colors.goldEdge
                            TileState.WRONG -> Colors.redEdge
                            TileState.TRACE -> Color(0xFF0F2145)
                            else -> Colors.cardEdge
                        },
                        corner = if (small) 8.dp else 12.dp,
                        thick = if (small) 4.dp else 6.dp,
                        down = state != TileState.IDLE && state != TileState.MISSED,
                        ring = if (state == TileState.MISSED) Colors.gold else Color.Unspecified,
                        label = "Tile ${i + 1}" + when (state) {
                            TileState.IDLE -> ""
                            TileState.LIT -> ", lit"
                            TileState.TRACE -> ", on the way"
                            TileState.WRONG -> ", wrong"
                            TileState.MISSED -> ", missed"
                        },
                        enabled = enabled,
                        onClick = { onTap(i) },
                    ) { TileDot(state, if (small) 13.dp else 26.dp) }
                }
            }
        }
    }
}

@Composable
private fun TileDot(state: TileState, size: Dp) = Canvas(Modifier.size(size)) {
    if (state == TileState.LIT) drawCircle(Colors.goldPale)
    else drawCircle(if (state == TileState.IDLE || state == TileState.MISSED) Colors.cardShade else Color(0x80FFFFFF), style = Stroke(this.size.width * 0.09f))
}

/** Time running out. It turns red for the last quarter. */
@Composable
fun TimerBar(left: Float, modifier: Modifier = Modifier) {
    val shown = left.coerceIn(0f, 1f)
    Box(
        modifier.fillMaxWidth().height(12.dp).background(Colors.tray, RoundedCornerShape(6.dp)).drawBehind {
            val inset = 2.dp.toPx()
            val r = CornerRadius(size.height / 2)
            drawRoundRect(
                if (shown > 0.25f) Colors.gold else Color(0xFFD13A4B),
                Offset(inset, inset), Size((size.width - 2 * inset) * shown, size.height - 2 * inset), r,
            )
        },
    )
}

/** Places for the digits of an answer, filled as they are typed. */
@Composable
fun Slots(count: Int, input: String, right: String?) {
    val width = minOf(46.dp, (350.dp - 6.dp * (count - 1)) / count)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (i in 0 until count) {
            val digit = input.getOrNull(i)
            val wrong = right != null && digit != right[i]
            Box(
                Modifier.size(width, width * 1.3f).drawBehind {
                    drawRoundRect(if (digit == null) Colors.tray else Colors.card, cornerRadius = CornerRadius(size.width * 0.18f))
                    if (right != null) drawRoundRect(
                        if (wrong) Color(0xFFD13A4B) else Colors.right,
                        cornerRadius = CornerRadius(size.width * 0.18f), style = Stroke(3.dp.toPx()),
                    )
                },
                contentAlignment = Alignment.Center,
            ) { if (digit != null) Words("$digit", Type.print(width.value * 0.62f), color = if (wrong) Colors.red else Colors.ink) }
        }
    }
}

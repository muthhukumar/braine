package com.braine.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.braine.app.data.BrainState
import com.braine.app.data.GameId
import com.braine.app.table.CARD_RATIO
import com.braine.app.table.CardBack
import com.braine.app.table.Colors
import com.braine.app.table.GameCard
import com.braine.app.table.LocalTick
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.chipStack
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign

/** The table: today's cards dealt in the middle, and the rest of the deck in your hand. */
@Composable
fun HomeScreen(
    state: BrainState,
    hand: MutableFloatState,
    onOpen: (GameId) -> Unit,
    onAllCards: () -> Unit,
    onBox: () -> Unit,
) {
    val today = LocalDate.now().toEpochDay()
    val played = remember(state.sessions, today) { state.sessionsOn(today).map { it.game }.toSet() }
    val dealt = remember(today, state.settings.dailyGoal) { state.dailyWorkout(today) }
    val rest = remember(dealt) { GameId.entries - dealt.toSet() }
    val done = dealt.count { it in played }

    Column(Modifier.fillMaxSize().statusBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 12.dp, top = 6.dp)) {
            Streak(state.currentStreak, Modifier.weight(1f))
            Thing("All cards", onAllCards) { fan() }
            Thing("Settings", onBox) { gameBox() }
        }
        Spacer(Modifier.weight(0.7f))
        Words("Today’s cards", Type.text(14f), color = Colors.pale)
        Deal(state, dealt, played, onOpen)
        Words(
            when {
                done == dealt.size -> "All played. Take another from your hand"
                done > 0 -> "$done of ${dealt.size} played"
                dealt.size == 1 -> "One to play today"
                else -> "${dealt.size} to play today"
            },
            Type.text(14f), color = Colors.pale,
        )
        Spacer(Modifier.weight(1f))
        Words("Your hand", Type.text(14f), color = Colors.pale)
        Hand(state, rest, hand, onOpen)
    }
}

/** One chip for every day in a row, up to twelve. */
@Composable
private fun Streak(days: Int, modifier: Modifier) = Row(
    modifier.height(88.dp).semantics(mergeDescendants = true) {},
    verticalAlignment = Alignment.Bottom,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
) {
    if (days > 0) Canvas(Modifier.size(44.dp, 84.dp)) {
        chipStack(minOf(days, 12), 6.dp.toPx(), 13.dp.toPx()) { if (it % 5 == 4) Colors.navy else Colors.red }
    }
    Column {
        Words(if (days > 0) "$days" else "Welcome", Type.print(34f), maxLines = 1)
        Words(if (days > 0) daysInARow(days) else "Pick any card to begin", Type.text(13f), color = Colors.pale)
    }
}

@Composable
private fun Thing(label: String, onClick: () -> Unit, draw: DrawScope.() -> Unit) {
    val tick = LocalTick.current
    Column(
        Modifier.width(64.dp).clickable(null, null, role = Role.Button) {
            tick()
            onClick()
        }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Canvas(Modifier.size(36.dp)) { draw() }
        Words(label, Type.text(12f), color = Colors.card, maxLines = 1)
    }
}

private fun DrawScope.fan() {
    val w = size.width * 0.46f
    val h = w * CARD_RATIO
    val at = Offset(center.x - w / 2, size.height * 0.14f)
    listOf(-20f to Colors.navy, 20f to Colors.red, 0f to Colors.card).forEach { (turn, color) ->
        rotate(turn, Offset(center.x, size.height * 1.15f)) {
            drawRoundRect(color, at, Size(w, h), CornerRadius(w * 0.16f))
            if (turn == 0f) drawCircle(Colors.red, w * 0.2f, Offset(center.x, at.y + h / 2))
        }
    }
}

private fun DrawScope.gameBox() {
    val w = size.width
    drawRoundRect(Colors.back, Offset(w * 0.08f, w * 0.36f), Size(w * 0.84f, w * 0.52f), CornerRadius(w * 0.08f))
    drawRoundRect(Colors.red, Offset(w * 0.02f, w * 0.2f), Size(w * 0.96f, w * 0.24f), CornerRadius(w * 0.08f))
    drawCircle(Colors.gold, w * 0.09f, Offset(w / 2, w * 0.6f))
}

// ------------------------------------------------------------------------------ The deal

/** Today's cards side by side, the next one to play in the middle and on top. Played ones are face down. */
@Composable
private fun Deal(state: BrainState, dealt: List<GameId>, played: Set<GameId>, onOpen: (GameId) -> Unit) {
    val next = dealt.firstOrNull { it !in played } ?: dealt.first()
    val middle = dealt.size / 2
    val laid = (dealt - next).toMutableList().apply { add(middle, next) }
    val step = if (dealt.size < 2) 0f else minOf(121f, 246f / (dealt.size - 1))
    // Cards are only seen being dealt when the app opens, not on every way back to the table.
    var landed by rememberSaveable { mutableStateOf(false) }
    val tick = LocalTick.current
    Box(Modifier.fillMaxWidth().height(196.dp), contentAlignment = Alignment.Center) {
        laid.forEachIndexed { i, game ->
            val off = i - (dealt.size - 1) / 2f
            val fly = remember { Animatable(if (landed) 1f else 0f) }
            LaunchedEffect(Unit) {
                if (fly.value < 1f) {
                    delay(120L + i * 90L)
                    fly.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
                }
                landed = true
            }
            val sealed = game in played
            val name = "${game.title}, " + if (sealed) "played today" else if (game == next) "next to play" else "to play today"
            Box(
                Modifier
                    .zIndex(20f - abs(i - middle))
                    .graphicsLayer {
                        val away = 1f - fly.value
                        translationX = (off * step + away * 230f) * density
                        translationY = ((if (game == next) -6f else 4f + abs(off) * 2f) - away * 420f) * density
                        rotationZ = off * minOf(4f, 10f / dealt.size) + away * 50f
                        scaleX = if (game == next) 1.08f else 1f
                        scaleY = scaleX
                    }
                    .clickable(null, null, role = Role.Button) {
                        tick()
                        onOpen(game)
                    }
                    .semantics { contentDescription = name },
            ) {
                if (sealed) CardBack(112.dp, sealed = true)
                else GameCard(game, state.statsFor(game).bestLevel, 112.dp)
            }
        }
    }
}

// ------------------------------------------------------------------------------ The hand

/** The rest of the deck, held as a fan. Drag through it; tap the raised card to take it. */
@Composable
private fun Hand(state: BrainState, cards: List<GameId>, place: MutableFloatState, onOpen: (GameId) -> Unit) {
    if (cards.isEmpty()) return
    val last = cards.lastIndex.toFloat()
    val at = remember(cards) { mutableFloatStateOf(place.floatValue.roundToInt().toFloat().coerceIn(0f, last)) }
    val front by remember(cards) { derivedStateOf { at.floatValue.roundToInt() } }
    var from by remember(cards) { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()
    val pitch = with(LocalDensity.current) { 46.dp.toPx() }
    val tick = LocalTick.current
    // The finger moves the cards itself, in the same frame. Anything queued here would arrive after the
    // finger is up and stop the glide between two cards.
    val drag = rememberDraggableState { dx -> at.floatValue = (at.floatValue - dx / pitch).coerceIn(0f, last) }

    /** Glides to a card, starting at the [speed] the hand already has. A finger takes over at any moment. */
    suspend fun glide(to: Int, speed: Float, stiffness: Float) = drag.drag {
        place.floatValue = to.toFloat()
        animate(at.floatValue, to.toFloat(), speed, spring(Spring.DampingRatioNoBouncy, stiffness)) { value, _ ->
            at.floatValue = value.coerceIn(0f, last)
        }
    }

    Box(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .height(232.dp)
            .draggable(
                drag,
                Orientation.Horizontal,
                onDragStarted = { from = front },
                onDragStopped = { velocity ->
                    val speed = -velocity / pitch
                    glide(cardAfterDrag(from, at.floatValue, speed, cards.lastIndex), speed, Spring.StiffnessLow)
                },
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        cards.forEachIndexed { i, game ->
            Box(
                Modifier
                    // Read while placing, so passing a card only reorders them and composes nothing.
                    .layout { card, limits ->
                        val placed = card.measure(limits)
                        layout(placed.width, placed.height) { placed.place(0, 0, zIndex = 40f - abs(i - front)) }
                    }
                    .padding(top = 44.dp)
                    .graphicsLayer {
                        val d = i - at.floatValue
                        val near = (1f - abs(d)).coerceAtLeast(0f)
                        transformOrigin = TransformOrigin(0.5f, 420f / 164f)
                        rotationZ = d * 7.4f + sign(d) * minOf(1f, abs(d)) * 5f
                        translationY = -near * 6.dp.toPx()
                        scaleX = 1f + near * 0.07f
                        scaleY = scaleX
                        alpha = if (abs(d) > 8f) 0f else 1f
                    }
                    .clickable(null, null, role = Role.Button) {
                        tick()
                        if (i == front) onOpen(game) else scope.launch { glide(i, 0f, Spring.StiffnessMediumLow) }
                    }
                    .semantics { contentDescription = game.title },
            ) { GameCard(game, state.statsFor(game).bestLevel, 112.dp) }
        }
    }
}

/**
 * The card a drag ends on: the one nearest to where the hand would coast to. A short drag that wouldn't
 * reach the next card still turns to it, so it never feels ignored.
 */
internal fun cardAfterDrag(from: Int, at: Float, speed: Float, last: Int): Int {
    val coast = at + speed * 0.16f
    val nearest = coast.roundToInt()
    val card = if (nearest == from && abs(coast - from) > 0.2f) from + sign(coast - from).toInt() else nearest
    return card.coerceIn(0, last)
}

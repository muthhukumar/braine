package com.braine.app.games

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.braine.app.data.GameId
import com.braine.app.table.BlankCard
import com.braine.app.table.CARD_RATIO
import com.braine.app.table.CardBack
import com.braine.app.table.Colors
import com.braine.app.table.LocalTick
import com.braine.app.table.Symbol
import com.braine.app.table.suit
import com.braine.app.table.symbolName

private const val REVIEW_MS = 2600L

/** Concentration with a short preview. Finish within the miss budget to pass. */
@Composable
fun PairsGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var cards by remember { mutableStateOf(listOf<GameId>()) }
    var matched by remember { mutableStateOf(setOf<Int>()) }
    var open by remember { mutableStateOf(listOf<Int>()) }
    var preview by remember { mutableStateOf(true) }
    var misses by remember { mutableIntStateOf(0) }
    var budget by remember { mutableIntStateOf(3) }
    var done by remember { mutableStateOf<Boolean?>(null) }
    var firstTapAt by remember { mutableStateOf(0L) }

    LaunchedEffect(round) {
        val level = session.level
        val pairs = (level + 2).coerceAtMost(12)
        cards = GameId.entries.shuffled().take(pairs).flatMap { listOf(it, it) }.shuffled()
        matched = emptySet()
        open = emptyList()
        misses = 0
        budget = maxOf(2, pairs - level / 3)
        done = null
        preview = true
        val previewMs = session.t(900L + pairs * 300L)
        session.event(
            "pairs_start",
            mapOf(
                "pairs" to pairs, "previewMs" to previewMs, "missBudget" to budget,
                "cards" to cards.map { it.name },
            ),
        )
        session.delayPlay(previewMs)
        preview = false
    }

    LaunchedEffect(done) {
        if (done != null && !session.isOver) {
            session.delayPlay(if (done == true) 900 else REVIEW_MS)
            round++
        }
    }

    // A wrong pair turns back by itself, or at once when the next card is tapped.
    LaunchedEffect(open, done) {
        if (open.size == 2 && done == null) {
            session.delayPlay(900)
            open = emptyList()
        }
    }

    fun turn(i: Int) {
        if (preview || done != null || i in matched || i in open) return
        val now = session.activeNow()
        if (open.isEmpty() || open.size == 2) firstTapAt = now
        open = if (open.size == 2) listOf(i) else open + i
        if (open.size < 2) return
        val (a, b) = open
        val match = cards[a] == cards[b]
        session.event(
            "pairs_turn",
            mapOf(
                "first" to cards[a].name, "second" to cards[b].name, "match" to match,
                "reactionMs" to now - firstTapAt, "misses" to misses, "matched" to matched.size / 2,
            ),
        )
        if (match) {
            matched = matched + a + b
            open = emptyList()
            if (matched.size == cards.size) {
                done = true
                session.success(points = 10 + (budget - misses) * 3)
            }
        } else {
            misses++
            if (misses > budget) {
                done = false
                session.fail(REVIEW_MS)
            }
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            done == true -> Say("Every pair", "Up to level ${session.level}", Tone.GOOD)
            done == false -> Say("Out of misses", "This is where they were", Tone.BAD)
            preview -> Say("Remember them", "${cards.size / 2} pairs")
            else -> Say(
                "Find the pairs",
                "${matched.size / 2} of ${cards.size / 2} · " + when (val left = budget - misses) {
                    0 -> "no misses left"
                    1 -> "1 miss left"
                    else -> "$left misses left"
                },
                Tone.TURN,
            )
        }
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (cards.isEmpty()) return@BoxWithConstraints
            val cols = if (cards.size <= 6) 3 else if (cards.size <= 16) 4 else 5
            val rows = (cards.size + cols - 1) / cols
            val gap = 9.dp
            val width = minOf(
                (maxWidth - gap * (cols - 1)) / cols,
                (maxHeight - 14.dp - gap * (rows - 1)) / rows / CARD_RATIO,
                104.dp,
            )
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                cards.indices.chunked(cols).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { i ->
                            PairCard(
                                cards[i], width,
                                faceUp = preview || i in matched || i in open || done == false,
                                matched = i in matched,
                                onClick = { turn(i) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PairCard(card: GameId, width: Dp, faceUp: Boolean, matched: Boolean, onClick: () -> Unit) {
    val turned by animateFloatAsState(if (faceUp) 180f else 0f, tween(220, easing = FastOutSlowInEasing), label = "turn")
    val showsFace by remember { derivedStateOf { turned > 90f } }
    val rest by animateFloatAsState(if (matched) 0.55f else 1f, tween(260), label = "rest")
    val tick = LocalTick.current
    Box(
        Modifier
            .clickable(null, null, enabled = !faceUp, role = Role.Button) {
                tick()
                onClick()
            }
            .semantics { contentDescription = if (faceUp) card.symbolName else "Face-down card" }
            .graphicsLayer {
                rotationY = turned
                cameraDistance = 14 * density
                alpha = rest
            },
    ) {
        if (showsFace) BlankCard(
            width, if (matched) Colors.goldEdge else card.skill.suit.ink, Modifier.graphicsLayer { rotationY = 180f },
        ) { Symbol(card, width * 0.6f) }
        else CardBack(width)
    }
}

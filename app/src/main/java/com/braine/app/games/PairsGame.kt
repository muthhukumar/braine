package com.braine.app.games

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveText
import kotlinx.coroutines.launch

private val SYMBOLS = listOf("🍎", "🚀", "🎸", "🐙", "🌵", "⚽", "🎲", "🦊", "🍩", "🌙", "🔑", "🐢", "🎈", "🍄", "⚓")

/** Concentration with a short preview. Finish within the miss budget to pass. */
@Composable
fun PairsGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var cards by remember { mutableStateOf(listOf<String>()) }
    var matched by remember { mutableStateOf(setOf<Int>()) }
    var open by remember { mutableStateOf(listOf<Int>()) }
    var preview by remember { mutableStateOf(true) }
    var misses by remember { mutableIntStateOf(0) }
    var budget by remember { mutableIntStateOf(3) }
    var done by remember { mutableStateOf<Boolean?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(round) {
        val level = session.level
        val pairs = (level + 2).coerceAtMost(12)
        cards = SYMBOLS.shuffled().take(pairs).flatMap { listOf(it, it) }.shuffled()
        matched = emptySet()
        open = emptyList()
        misses = 0
        budget = maxOf(2, pairs - level / 3)
        done = null
        preview = true
        session.delayPlay(session.t(900L + pairs * 300L))
        preview = false
    }

    LaunchedEffect(done) {
        if (done != null && !session.isOver) {
            session.delayPlay(if (done == true) 800 else 1800)
            round++
        }
    }

    val cols = if (cards.size <= 16) 4 else 5

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PhaseLabel(
            when {
                done == true -> "All pairs found!"
                done == false -> "Out of misses"
                preview -> "Memorise the cards…"
                else -> "Misses left: ${budget - misses}"
            },
            color = when {
                done == true -> Weave.colors.successText
                done == false -> Weave.colors.dangerText
                !preview && budget - misses <= 1 -> Weave.colors.warningText
                else -> Weave.colors.textSecondary
            },
        )
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space2, Alignment.CenterVertically),
        ) {
            cards.indices.chunked(cols).forEach { rowIdx ->
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    rowIdx.forEach { i ->
                        val faceUp = preview || i in matched || i in open || done == false
                        Card(
                            symbol = cards[i],
                            faceUp = faceUp,
                            matched = i in matched,
                            modifier = Modifier.weight(1f),
                            onClick = click@{
                                if (preview || busy || done != null || faceUp) return@click
                                open = open + i
                                if (open.size == 2) {
                                    val (a, b) = open
                                    if (cards[a] == cards[b]) {
                                        matched = matched + a + b
                                        open = emptyList()
                                        if (matched.size == cards.size) {
                                            done = true
                                            session.success(points = 10 + (budget - misses) * 3)
                                        }
                                    } else {
                                        busy = true
                                        misses++
                                        scope.launch {
                                            session.delayPlay(650)
                                            open = emptyList()
                                            busy = false
                                            if (misses > budget && done == null) {
                                                done = false
                                                session.fail()
                                            }
                                        }
                                    }
                                }
                            },
                        )
                    }
                    repeat(cols - rowIdx.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Card(symbol: String, faceUp: Boolean, matched: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val progress by animateFloatAsState(if (faceUp) 1f else 0f, Weave.motion.flip(), label = "flip")
    val backTint = Weave.colors.paletteColor(2).copy(alpha = 0.55f)
    val ground = when {
        matched -> Weave.colors.success.copy(alpha = 0.22f)
        progress > 0.5f -> Weave.colors.surfaceRaised
        else -> backTint
    }
    WeaveSurface(
        action = WeaveAction.Click(onClick = onClick, label = if (faceUp) symbol else "Face-down card"),
        indication = WeaveIndication.PressScale,
        enabled = true,
        modifier = modifier
            .aspectRatio(0.8f)
            .semantics(mergeDescendants = true) {
                contentDescription = when {
                    matched -> "Matched ${symbol}"
                    progress > 0.5f -> "Card ${symbol}"
                    else -> "Face-down card"
                }
            }
            .graphicsLayer {
                rotationY = progress * 180f
                cameraDistance = 12 * density
            },
        shape = Weave.shapes.control,
        ground = ground,
        contentAlignment = Alignment.Center,
    ) {
        if (progress > 0.5f) {
            WeaveText(
                symbol,
                style = Weave.type.headline,
                modifier = Modifier.graphicsLayer { rotationY = 180f },
            )
        } else {
            WeaveSurface(
                modifier = Modifier.fillMaxSize(0.4f),
                shape = Weave.shapes.round,
                ground = Weave.colors.paletteColor(2).copy(alpha = 0.6f),
            ) {}
        }
    }
}
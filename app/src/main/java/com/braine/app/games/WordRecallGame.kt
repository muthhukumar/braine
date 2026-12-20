package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveBadge
import com.muthukumar.weave.components.WeaveChip
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone

/** Show a list of words one at a time, then pick them out from a mix with distractors. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordRecallGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var words by remember { mutableStateOf(listOf<String>()) }
    var options by remember { mutableStateOf(listOf<String>()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var current by remember { mutableStateOf<String?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(WrPhase.READY) }
    var passed by remember { mutableStateOf(false) }

    LaunchedEffect(round) {
        val level = session.level
        val count = (level + 2).coerceAtMost(16)
        val pool = WORDS.shuffled()
        words = pool.take(count)
        val distractors = pool.drop(count).take(count.coerceAtLeast(4))
        options = (words + distractors).shuffled()
        selected = emptySet()
        phase = WrPhase.READY
        session.delayPlay(700)
        phase = WrPhase.SHOW
        val on = session.t((1300 - level * 25L).coerceAtLeast(800))
        for ((i, w) in words.withIndex()) {
            index = i
            current = w
            session.delayPlay(on)
            current = null
            session.delayPlay(session.t(200))
        }
        phase = WrPhase.PICK
    }

    fun finish() {
        val missed = words.count { it !in selected }
        val wrong = selected.count { it !in words }
        val allowed = session.level / 6
        passed = missed + wrong <= allowed
        phase = WrPhase.REVIEW
        if (passed) session.success(points = 10 + words.size) else session.fail()
    }

    LaunchedEffect(phase) {
        if (phase == WrPhase.REVIEW && !session.isOver) {
            session.delayPlay(if (passed) 1200 else 2800)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PhaseLabel(
            when (phase) {
                WrPhase.READY -> "Remember ${words.size} words"
                WrPhase.SHOW -> "Word ${index + 1} of ${words.size}"
                WrPhase.PICK -> "Select the words you saw · ${selected.size} picked"
                WrPhase.REVIEW -> if (passed) "Great recall!" else "Not quite — see the marked words"
            },
            color = when {
                phase == WrPhase.REVIEW && passed -> Weave.colors.successText
                phase == WrPhase.REVIEW -> Weave.colors.dangerText
                phase == WrPhase.PICK -> Weave.colors.paletteColor(1)
                else -> Weave.colors.textSecondary
            },
        )
        if (phase == WrPhase.READY || phase == WrPhase.SHOW) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                WeaveText(
                    current ?: "",
                    style = Weave.type.numeral,
                    color = Weave.colors.paletteColor(1),
                )
            }
        } else {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                FlowRow(
                    Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space2, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                ) {
                    if (phase == WrPhase.REVIEW) {
                        options.forEach { w ->
                            key(w) {
                                val isSel = w in selected
                                val seen = w in words
                                val (label, tone) = when {
                                    isSel && seen -> "✓ $w" to WeaveTone.Success
                                    isSel -> "✗ $w" to WeaveTone.Danger
                                    seen -> "! $w" to WeaveTone.Warning
                                    else -> w to WeaveTone.Neutral
                                }
                                WeaveBadge(label, tone = tone)
                            }
                        }
                    } else {
                        options.forEach { w ->
                            key(w) {
                                val isSel = w in selected
                                WeaveChip(
                                    text = w,
                                    selected = isSel,
                                    onClick = { selected = if (isSel) selected - w else selected + w },
                                    enabled = phase == WrPhase.PICK,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(Weave.space.space3))
        WeaveButton(
            text = "Done",
            onClick = { finish() },
            modifier = Modifier.fillMaxWidth(),
            enabled = phase == WrPhase.PICK && selected.isNotEmpty(),
            size = WeaveButtonSize.Large,
            fullWidth = true,
        )
        Spacer(Modifier.height(Weave.space.space6))
    }
}

private enum class WrPhase { READY, SHOW, PICK, REVIEW }

private val WORDS = listOf(
    "apple", "river", "candle", "tiger", "window", "pencil", "garden", "rocket", "mirror", "bottle",
    "castle", "violin", "forest", "hammer", "pillow", "planet", "bridge", "carpet", "anchor", "basket",
    "jacket", "ladder", "lemon", "magnet", "needle", "orange", "parrot", "rabbit", "saddle", "teapot",
    "tunnel", "wallet", "zebra", "button", "camera", "desert", "engine", "feather", "guitar", "helmet",
    "island", "jungle", "kettle", "lizard", "marble", "napkin", "ocean", "puzzle", "quilt", "ribbon",
    "shovel", "ticket", "umbrella", "vase", "wagon", "yogurt", "blanket", "cactus", "dolphin", "eagle",
    "fountain", "glove", "honey", "igloo", "jewel", "kite", "lantern", "mango", "nest", "onion",
    "peanut", "rainbow", "sandal", "tomato", "unicorn", "volcano", "walrus", "bread", "cheese", "drum",
    "eraser", "fork", "grapes", "harbor", "iron", "jar", "key", "lamp", "mask", "notebook",
    "owl", "piano", "radio", "spoon", "tent", "violet", "whistle", "brush", "cloud", "diamond",
    "elbow", "flag", "goat", "horse", "ink", "juice", "koala", "leaf", "moon", "nail",
    "olive", "pearl", "queen", "robot", "snake", "train", "vest", "wheel", "yacht", "zipper",
    "bench", "chair", "doctor", "farmer", "globe", "hat", "insect", "jeans", "king", "lion",
    "mouse", "nurse", "pilot", "rose", "shark", "ladle", "valley", "whale", "anchovy", "bucket",
    "coffee", "dragon", "envelope", "fence", "ghost", "hill", "icicle", "jet", "kitten", "laptop",
    "medal", "north", "oyster", "pepper", "quartz", "roof", "salt", "tower", "uncle", "village",
    "wizard", "banana", "cookie", "dust", "falcon", "gate", "hotel", "ivy", "jelly", "knot",
)
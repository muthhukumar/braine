package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.braine.app.logic.WordDeck
import com.braine.app.table.BlankCard
import com.braine.app.table.Colors
import com.braine.app.table.Key
import com.braine.app.table.Piece
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.suit

private const val REVIEW_MS = 3000L

/** Show a list of words one at a time, then pick them out from a mix with distractors. */
@Composable
fun WordRecallGame(session: GameSession) {
    val deck = remember { WordDeck(WORDS) }
    var round by remember { mutableIntStateOf(0) }
    var words by remember { mutableStateOf(listOf<String>()) }
    var options by remember { mutableStateOf(listOf<String>()) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var current by remember { mutableStateOf<String?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var phase by remember { mutableStateOf(WrPhase.READY) }
    var passed by remember { mutableStateOf(false) }
    var pickStartedAt by remember { mutableStateOf(0L) }

    LaunchedEffect(round) {
        val level = session.level
        val count = (level + 2).coerceAtMost(16)
        val dealt = deck.deal(count + count.coerceAtLeast(4))
        words = dealt.take(count)
        options = dealt.shuffled()
        selected = emptySet()
        val on = session.t((1300 - level * 25L).coerceAtLeast(800))
        val gap = session.t(200)
        session.event(
            "word_start",
            mapOf(
                "count" to count, "words" to words, "options" to options.size,
                "onMs" to on, "gapMs" to gap,
            ),
        )
        phase = WrPhase.READY
        session.delayPlay(700)
        phase = WrPhase.SHOW
        for ((i, w) in words.withIndex()) {
            index = i
            current = w
            session.delayPlay(on)
            current = null
            session.delayPlay(gap)
        }
        pickStartedAt = session.activeNow()
        phase = WrPhase.PICK
    }

    fun finish() {
        val missed = words.count { it !in selected }
        val wrong = selected.count { it !in words }
        passed = missed + wrong <= session.level / 6
        phase = WrPhase.REVIEW
        session.event(
            "word_finish",
            mapOf(
                "words" to words, "selected" to selected.toList(), "missed" to missed, "wrong" to wrong,
                "passed" to passed, "pickMs" to session.activeNow() - pickStartedAt,
            ),
        )
        if (passed) session.success(points = 10 + words.size) else session.fail(REVIEW_MS)
    }

    LaunchedEffect(phase) {
        if (phase == WrPhase.REVIEW && !session.isOver) {
            session.delayPlay(if (passed) 1100 else REVIEW_MS)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (phase) {
            WrPhase.READY -> Say("Remember these", "${words.size} words")
            WrPhase.SHOW -> Say("Remember these", "${index + 1} of ${words.size}")
            WrPhase.PICK -> Say("Which did you see?", "${selected.size} of ${words.size}", Tone.TURN)
            WrPhase.REVIEW -> if (passed) Say("You take it", "Up to level ${session.level}", Tone.GOOD)
            else Say("Not quite", "Ringed: missed. Red: never shown", Tone.BAD)
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (phase == WrPhase.READY || phase == WrPhase.SHOW) {
                BlankCard(290.dp, session.game.skill.suit.ink, height = 168.dp) {
                    Words(current.orEmpty(), Type.print(48f), color = session.game.skill.suit.ink, maxLines = 1)
                }
            } else FlowRow(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                val review = phase == WrPhase.REVIEW
                options.forEach { w ->
                    key(w) {
                        val on = w in selected
                        val seen = w in words
                        val wrong = review && on && !seen
                        Piece(
                            Modifier.height(48.dp),
                            face = if (wrong) Colors.red else if (on) Colors.gold else Colors.card,
                            edge = if (wrong) Colors.redEdge else if (on) Colors.goldEdge else Colors.cardEdge,
                            corner = 10.dp,
                            thick = 4.dp,
                            down = on,
                            ring = if (review && seen && !on) Colors.gold else Color.Unspecified,
                            label = when {
                                wrong -> "$w, never shown"
                                review && seen && !on -> "$w, missed"
                                on -> "$w, picked"
                                else -> w
                            },
                            enabled = !review,
                            onClick = { selected = if (on) selected - w else selected + w },
                        ) {
                            Words(w, Type.text(16f), Modifier.padding(horizontal = 14.dp), color = if (wrong) Colors.card else Colors.ink)
                        }
                    }
                }
            }
        }
        Key(
            "That's all of them",
            onClick = ::finish,
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).padding(horizontal = 8.dp),
            enabled = phase == WrPhase.PICK && selected.isNotEmpty(),
        )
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

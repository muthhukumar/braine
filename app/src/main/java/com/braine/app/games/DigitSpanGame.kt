package com.braine.app.games

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.braine.app.logic.SpanCard
import com.braine.app.logic.SpanPhase
import com.braine.app.logic.spanCard
import com.braine.app.table.BlankCard
import com.braine.app.table.CardBack
import com.braine.app.table.NumberPad
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.suit
import kotlin.random.Random

private const val REVIEW_MS = 2000L

/** Digit span, forward or reversed. One digit more on every level. */
@Composable
fun DigitSpanGame(session: GameSession, reverse: Boolean) {
    var round by remember { mutableIntStateOf(0) }
    var digits by remember { mutableStateOf(listOf<Int>()) }
    var showing by remember { mutableStateOf<Int?>(null) }
    var phase by remember { mutableStateOf(SpanPhase.READY) }
    var input by remember { mutableStateOf("") }
    var shownIndex by remember { mutableIntStateOf(0) }
    var inputStartedAt by remember { mutableStateOf(0L) }
    var firstKeyAt by remember { mutableStateOf(-1L) }
    var backspaces by remember { mutableIntStateOf(0) }

    val expected = (if (reverse) digits.reversed() else digits).joinToString("")
    val right = input == expected

    LaunchedEffect(round) {
        digits = digitsToShow(if (reverse) 1 + session.level else 2 + session.level)
        input = ""
        backspaces = 0
        phase = SpanPhase.READY
        session.delayPlay(700)
        phase = SpanPhase.SHOW
        // Speed up slightly at higher levels so it keeps getting harder beyond length alone.
        val onMs = session.t((950 - session.level * 15L).coerceAtLeast(650))
        val gapMs = session.t(250)
        session.event(
            "span_start",
            mapOf(
                "length" to digits.size, "reverse" to reverse,
                "shown" to digits.joinToString(""),
                "expected" to (if (reverse) digits.reversed().joinToString("") else digits.joinToString("")),
                "onMs" to onMs, "gapMs" to gapMs,
            ),
        )
        for ((i, d) in digits.withIndex()) {
            shownIndex = i
            showing = d
            session.delayPlay(onMs)
            showing = null
            session.delayPlay(gapMs)
        }
        inputStartedAt = session.activeNow()
        firstKeyAt = -1L
        phase = SpanPhase.INPUT
    }

    LaunchedEffect(phase) {
        if (phase == SpanPhase.REVIEW && !session.isOver) {
            session.delayPlay(if (right) 700 else REVIEW_MS)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (phase) {
            SpanPhase.READY -> Say("Remember these", "${digits.size} digits")
            SpanPhase.SHOW -> Say("Remember these", "${shownIndex + 1} of ${digits.size}")
            SpanPhase.INPUT -> Say(if (reverse) "Now backwards" else "Now in order", if (reverse) "Start with the last one" else "Start with the first one", Tone.TURN)
            SpanPhase.REVIEW -> if (right) Say("You take it", "Up to level ${session.level}", Tone.GOOD)
            else Say(
                "It was " + if (expected.length <= 9) expected.toList().joinToString(" ") else expected.chunked(3).joinToString(" "), if (reverse) "Backwards, from the last one" else "", Tone.BAD,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when (spanCard(phase)) {
                SpanCard.BACK -> CardBack(142.dp)
                // One card face stays in place; digits change on it instead of flipping a card back between them.
                SpanCard.FACE -> BlankCard(142.dp, session.game.skill.suit.ink) {
                    val digit = showing
                    if (digit != null) Words("$digit", Type.print(104f), color = session.game.skill.suit.ink)
                }
                SpanCard.SLOTS -> Slots(expected.length, input, expected.takeIf { phase == SpanPhase.REVIEW })
            }
        }
        NumberPad(
            enabled = phase == SpanPhase.INPUT,
            onDigit = {
                if (phase == SpanPhase.INPUT) {
                    val now = session.activeNow()
                    if (firstKeyAt < 0) firstKeyAt = now
                    input += it
                    if (input.length == expected.length) {
                        val given = input
                        val correct = given == expected
                        phase = SpanPhase.REVIEW
                        session.event(
                            "span_answer",
                            mapOf(
                                "given" to given, "expected" to expected, "correct" to correct,
                                "length" to expected.length, "reverse" to reverse,
                                "reactionMs" to now - inputStartedAt,
                                "firstKeyMs" to if (firstKeyAt >= 0) firstKeyAt - inputStartedAt else -1L,
                                "backspaces" to backspaces,
                            ),
                        )
                        if (correct) session.success(points = 10) else session.fail(REVIEW_MS)
                    }
                }
            },
            onBackspace = {
                if (phase == SpanPhase.INPUT && input.isNotEmpty()) {
                    input = input.dropLast(1)
                    backspaces++
                }
            },
            modifier = Modifier.padding(bottom = 14.dp),
        )
    }
}


private fun digitsToShow(length: Int): List<Int> = buildList {
    // Immediate repeats read as one digit and feel unfair.
    while (size < length) Random.nextInt(10).let { if (it != lastOrNull()) add(it) }
}

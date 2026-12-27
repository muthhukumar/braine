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
    var phase by remember { mutableStateOf(Phase.READY) }
    var input by remember { mutableStateOf("") }
    var shownIndex by remember { mutableIntStateOf(0) }

    val expected = (if (reverse) digits.reversed() else digits).joinToString("")
    val right = input == expected

    LaunchedEffect(round) {
        digits = digitsToShow(if (reverse) 1 + session.level else 2 + session.level)
        input = ""
        phase = Phase.READY
        session.delayPlay(700)
        phase = Phase.SHOW
        // Speed up slightly at higher levels so it keeps getting harder beyond length alone.
        val onMs = session.t((950 - session.level * 15L).coerceAtLeast(650))
        for ((i, d) in digits.withIndex()) {
            shownIndex = i
            showing = d
            session.delayPlay(onMs)
            showing = null
            session.delayPlay(session.t(250))
        }
        phase = Phase.INPUT
    }

    LaunchedEffect(phase) {
        if (phase == Phase.REVIEW && !session.isOver) {
            session.delayPlay(if (right) 700 else REVIEW_MS)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when (phase) {
            Phase.READY -> Say("Remember these", "${digits.size} digits")
            Phase.SHOW -> Say("Remember these", "${shownIndex + 1} of ${digits.size}")
            Phase.INPUT -> Say(if (reverse) "Now backwards" else "Now in order", if (reverse) "Start with the last one" else "Start with the first one", Tone.TURN)
            Phase.REVIEW -> if (right) Say("You take it", "Up to level ${session.level}", Tone.GOOD)
            else Say(
                "It was " + if (expected.length <= 9) expected.toList().joinToString(" ") else expected.chunked(3).joinToString(" "), if (reverse) "Backwards, from the last one" else "", Tone.BAD,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (phase == Phase.READY || phase == Phase.SHOW) {
                // Each digit is a card turned over, and turned back before the next.
                val digit = showing
                if (digit == null) CardBack(142.dp)
                else BlankCard(142.dp, session.game.skill.suit.ink) {
                    Words("$digit", Type.print(104f), color = session.game.skill.suit.ink)
                }
            } else Slots(expected.length, input, expected.takeIf { phase == Phase.REVIEW })
        }
        NumberPad(
            enabled = phase == Phase.INPUT,
            onDigit = {
                if (phase == Phase.INPUT) {
                    input += it
                    if (input.length == expected.length) {
                        phase = Phase.REVIEW
                        if (input == expected) session.success(points = 10) else session.fail(REVIEW_MS)
                    }
                }
            },
            onBackspace = { input = input.dropLast(1) },
            modifier = Modifier.padding(bottom = 14.dp),
        )
    }
}

private enum class Phase { READY, SHOW, INPUT, REVIEW }

private fun digitsToShow(length: Int): List<Int> = buildList {
    // Immediate repeats read as one digit and feel unfair.
    while (size < length) Random.nextInt(10).let { if (it != lastOrNull()) add(it) }
}

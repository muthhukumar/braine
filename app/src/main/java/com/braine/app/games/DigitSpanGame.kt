package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveKeypad
import com.muthukumar.weave.components.WeaveText
import kotlin.random.Random

/** Digit span, forward or reversed. Length grows by one digit per level. */
@Composable
fun DigitSpanGame(session: GameSession, reverse: Boolean) {
    var round by remember { mutableIntStateOf(0) }
    var digits by remember { mutableStateOf(listOf<Int>()) }
    var showing by remember { mutableStateOf<Int?>(null) }
    var phase by remember { mutableStateOf(Phase.READY) }
    var input by remember { mutableStateOf("") }
    var shownIndex by remember { mutableIntStateOf(0) }

    val expected = if (reverse) digits.reversed() else digits

    LaunchedEffect(round) {
        val length = if (reverse) 1 + session.level else 2 + session.level
        digits = generateDigits(length)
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

    fun submit() {
        val ok = input == expected.joinToString("")
        phase = Phase.REVIEW
        if (ok) session.success(points = 10) else session.fail()
    }

    LaunchedEffect(phase) {
        if (phase == Phase.REVIEW && !session.isOver) {
            session.delayPlay(if (input == expected.joinToString("")) 700 else 1800)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        PhaseLabel(
            when (phase) {
                Phase.READY -> "Get ready… ${digits.size} digits"
                Phase.SHOW -> "Memorise  (${shownIndex + 1}/${digits.size})"
                Phase.INPUT -> if (reverse) "Type them BACKWARDS" else "Type them in order"
                Phase.REVIEW -> if (input == expected.joinToString("")) "Correct!" else "Answer: ${expected.joinToString(" ")}"
            },
            color = when {
                phase == Phase.INPUT && reverse -> Weave.colors.warningText
                phase == Phase.REVIEW && input != expected.joinToString("") -> Weave.colors.dangerText
                phase == Phase.REVIEW -> Weave.colors.successText
                else -> Weave.colors.textSecondary
            },
        )
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            if (phase == Phase.SHOW || phase == Phase.READY) {
                WeaveText(
                    showing?.toString() ?: "",
                    style = Weave.type.numeral,
                    color = Weave.colors.paletteColor(1),
                    modifier = Modifier.graphicsLayer {
                        scaleX = 2.2f
                        scaleY = 2.2f
                    },
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    for (i in expected.indices) {
                        val ch = input.getOrNull(i)
                        val color = when {
                            phase == Phase.REVIEW && ch != null && ch.digitToInt() != expected[i] -> Weave.colors.dangerText
                            phase == Phase.REVIEW -> Weave.colors.successText
                            ch == null -> Weave.colors.borderStrong
                            else -> Weave.colors.text
                        }
                        WeaveText(
                            ch?.toString() ?: "_",
                            style = if (expected.size > 9) Weave.type.title else Weave.type.numeral,
                            color = color,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
        WeaveKeypad(
            enabled = phase == Phase.INPUT,
            modifier = Modifier.fillMaxWidth(),
            onDigit = {
                if (input.length < expected.size) {
                    input += it
                    if (input.length == expected.size) submit()
                }
            },
            onBackspace = { input = input.dropLast(1) },
        )
        Spacer(Modifier.height(Weave.space.space6))
    }
}

private enum class Phase { READY, SHOW, INPUT, REVIEW }

private fun generateDigits(length: Int): List<Int> {
    val out = mutableListOf<Int>()
    while (out.size < length) {
        val d = Random.nextInt(10)
        // Avoid immediate repeats — they read as one digit and feel unfair.
        if (out.lastOrNull() != d) out += d
    }
    return out
}
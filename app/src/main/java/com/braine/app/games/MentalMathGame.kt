package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.braine.app.table.BlankCard
import com.braine.app.table.Colors
import com.braine.app.table.HEART
import com.braine.app.table.NumberPad
import com.braine.app.table.Piece
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.suit
import kotlinx.coroutines.delay
import kotlin.random.Random

private const val REVIEW_MS = 1700L

/**
 * Timed arithmetic. The right answer counts the moment it is typed; a wrong one of the same length
 * is wiped, and only costs the time. From level 6 the problem vanishes after a moment.
 */
@Composable
fun MentalMathGame(session: GameSession) {
    var round by remember { mutableIntStateOf(0) }
    var problem by remember { mutableStateOf(Problem("", 0)) }
    var input by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    var hidden by remember { mutableStateOf(false) }
    var wiped by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableFloatStateOf(1f) }
    var result by remember { mutableStateOf<Boolean?>(null) }
    var roundStartedAt by remember { mutableStateOf(0L) }
    var answered by remember { mutableStateOf(false) }
    var wipes by remember { mutableIntStateOf(0) }

    LaunchedEffect(round) {
        if (round == 0) session.delayPlay(1100) // time to find the keys before the clock starts
        val level = session.level
        var next = makeProblem(level)
        while (next.text == problem.text) next = makeProblem(level)
        problem = next
        input = ""
        hidden = false
        wiped = false
        result = null
        answered = false
        wipes = 0
        val limit = session.t((12000 - level * 450L).coerceAtLeast(5500))
        val hideAfter = if (level >= 6) session.t((3200 - (level - 6) * 150L).coerceAtLeast(1500)) else Long.MAX_VALUE
        roundStartedAt = session.activeNow()
        session.event(
            "math_start",
            mapOf(
                "problem" to next.text, "answer" to next.answer, "limitMs" to limit,
                "hideAfterMs" to if (hideAfter == Long.MAX_VALUE) -1L else hideAfter,
            ),
        )
        ready = true
        while (result == null) {
            val elapsed = session.activeNow() - roundStartedAt
            timeLeft = 1f - elapsed.toFloat() / limit
            if (elapsed >= hideAfter) hidden = true
            if (elapsed >= limit) {
                result = false
                if (!answered) {
                    answered = true
                    session.event(
                        "math_answer",
                        mapOf(
                            "typed" to input, "correct" to false, "timeout" to true, "skipped" to false,
                            "hidden" to hidden, "wipes" to wipes,
                            "reactionMs" to elapsed,
                        ),
                    )
                }
                session.fail(REVIEW_MS)
                break
            }
            delay(if (session.paused) 100 else 50)
        }
    }

    LaunchedEffect(result) {
        if (result != null && !session.isOver) {
            session.delayPlay(if (result == true) 420 else REVIEW_MS)
            round++
        }
    }

    fun type(digit: Char) {
        if (!ready || result != null) return
        wiped = false
        input += digit
        val answer = "${problem.answer}"
        when {
            input == answer -> {
                result = true
                if (!answered) {
                    answered = true
                    session.event(
                        "math_answer",
                        mapOf(
                            "typed" to input, "correct" to true, "timeout" to false, "skipped" to false,
                            "hidden" to hidden, "wipes" to wipes,
                            "reactionMs" to session.activeNow() - roundStartedAt,
                        ),
                    )
                }
                session.success(points = 6, advanceAfter = 2)
            }
            input.length >= answer.length -> {
                wipes++
                session.event(
                    "math_wrong_entry",
                    mapOf("typed" to input, "hidden" to hidden, "reactionMs" to session.activeNow() - roundStartedAt),
                )
                input = ""
                wiped = true
                session.answer(right = false)
            }
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        when {
            !ready -> Say("Get ready", "It counts the moment it's right")
            result == true -> Say("Right", "", Tone.GOOD)
            result == false -> Say("It was ${problem.answer}", "", Tone.BAD)
            wiped -> Say("Not that", "Try again, the clock is running", Tone.BAD)
            hidden -> Say("Hold it in mind", "", Tone.TURN)
            else -> Say("Work it out", "", Tone.TURN)
        }
        TimerBar(timeLeft, Modifier.padding(horizontal = 8.dp))
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BlankCard(300.dp, session.game.skill.suit.ink, height = 104.dp) {
                Words(
                    when {
                        !ready -> ""
                        hidden && result == null -> "?"
                        else -> problem.text
                    },
                    Type.print(if (problem.text.length > 13) 32f else 42f),
                    color = if (result == false) Colors.red else Colors.ink, align = TextAlign.Center, maxLines = 1,
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.height(48.dp), contentAlignment = Alignment.Center) {
                Words(input, Type.print(40f), color = Colors.gold)
            }
        }
        NumberPad(
            enabled = ready && result == null,
            onDigit = ::type,
            onBackspace = { input = input.dropLast(1) },
            modifier = Modifier.padding(bottom = 14.dp),
            corner = { m ->
                Piece(m, Colors.slot, Colors.clothDeep, enabled = ready && result == null, onClick = {
                    if (result == null) {
                        result = false
                        if (!answered) {
                            answered = true
                            session.event(
                                "math_answer",
                                mapOf(
                                    "typed" to input, "correct" to false, "timeout" to false, "skipped" to true,
                                    "hidden" to hidden, "wipes" to wipes,
                                    "reactionMs" to session.activeNow() - roundStartedAt,
                                ),
                            )
                        }
                        session.fail(REVIEW_MS)
                    }
                }) { Words("Skip −$HEART", Type.text(15f)) }
            },
        )
    }
}

private data class Problem(val text: String, val answer: Int)

private fun r(a: Int, b: Int) = Random.nextInt(a, b + 1)

private fun makeProblem(level: Int): Problem {
    val tier = level.coerceAtMost(10)
    return when (tier) {
        1 -> { val a = r(1, 9); val b = r(1, 9); Problem("$a + $b", a + b) }
        2 -> if (Random.nextBoolean()) { val a = r(10, 30); val b = r(2, 9); Problem("$a + $b", a + b) }
             else { val a = r(10, 30); val b = r(2, 9); Problem("$a − $b", a - b) }
        3 -> { val a = r(12, 60); val b = r(11, 39); if (Random.nextBoolean()) Problem("$a + $b", a + b) else Problem("${a + b} − $b", a) }
        4 -> if (Random.nextBoolean()) { val a = r(2, 9); val b = r(3, 9); Problem("$a × $b", a * b) }
             else { val a = r(25, 99); val b = r(12, 49); Problem("$a + $b", a + b) }
        5 -> { val a = r(5, 25); val b = r(3, 15); val c = r(2, a + b - 1); Problem("$a + $b − $c", a + b - c) }
        6 -> { val a = r(3, 9); val b = r(3, 9); val c = r(2, 20); Problem("$a × $b + $c", a * b + c) }
        7 -> { val a = r(12, 25); val b = r(3, 9); Problem("$a × $b", a * b) }
        8 -> { val a = r(20, 70); val b = r(15, 45); val c = r(5, 30); Problem("$a + $b − $c", a + b - c) }
        9 -> { val a = r(4, 12); val b = r(4, 12); val c = r(3, 9); Problem("$a × $b − $c", a * b - c) }
        else -> {
            val a = r(12, 30); val b = r(3, 9); val c = r(10, 60); val d = r(2, 20)
            Problem("$a × $b + $c − $d", a * b + c - d)
        }
    }
}

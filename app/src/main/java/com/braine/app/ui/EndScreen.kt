package com.braine.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.braine.app.data.BrainState
import com.braine.app.data.GameId
import com.braine.app.table.BlankCard
import com.braine.app.table.CardBack
import com.braine.app.table.Colors
import com.braine.app.table.GameCard
import com.braine.app.table.Key
import com.braine.app.table.Quiet
import com.braine.app.table.Rank
import com.braine.app.table.Symbol
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.suit
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.roundToInt

/** The card comes back. If the game went further than ever, its number is stamped over with the new one. */
@Composable
fun EndScreen(
    game: GameId,
    score: Int,
    level: Int,
    accuracy: Float,
    oldLevel: Int,
    oldScore: Int,
    state: BrainState,
    onAgain: () -> Unit,
    onTable: () -> Unit,
) {
    val counted = remember { Animatable(0f) }
    val stamp = remember { Animatable(0f) }
    var turned by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        launch { counted.animateTo(1f, tween(700, delayMillis = 250, easing = FastOutSlowInEasing)) }
        stamp.animateTo(1f, tween(280, delayMillis = 950, easing = FastOutSlowInEasing))
        turned = true
    }
    val today = LocalDate.now().toEpochDay()
    val played = state.sessionsOn(today).map { it.game }.toSet()
    val dealt = remember { state.dailyWorkout(today) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(0.4f))
        GameCard(game, level, 172.dp, Modifier.semantics(mergeDescendants = true) {}, rank = {
            if (level <= oldLevel) Rank(game, oldLevel, 172.dp)
            else {
                Rank(game, oldLevel, 172.dp, Modifier.graphicsLayer { alpha = 1f - stamp.value })
                Rank(
                    game, level, 172.dp,
                    Modifier.graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                        scaleX = 2.2f - 1.2f * stamp.value
                        scaleY = scaleX
                        alpha = stamp.value
                    },
                    color = Colors.goldEdge,
                )
            }
        })
        Spacer(Modifier.height(18.dp))
        Words(
            "${(score * counted.value).roundToInt()}", Type.print(70f),
            Modifier.semantics { contentDescription = "$score points" }, maxLines = 1,
        )
        Words(
            when {
                oldScore == 0 -> "Your first score with it"
                score > oldScore -> "The most you have won with it"
                score == oldScore -> "Exactly your best again"
                else -> "Your best is still $oldScore"
            },
            Type.print(21f), align = TextAlign.Center,
        )
        Words(
            "Level $level · ${(accuracy * 100).roundToInt()}% right · ${state.currentStreak} ${daysInARow(state.currentStreak)}",
            Type.text(14f), Modifier.padding(top = 4.dp), color = Colors.pale, maxLines = 1,
        )
        Spacer(Modifier.weight(0.5f))
        // Today's cards. The one just played is turned face down.
        val width = minOf(54.dp, (334.dp - 10.dp * (dealt.size - 1)) / dealt.size)
        Row(
            Modifier.semantics(mergeDescendants = true) {
                contentDescription = "${dealt.count { it in played }} of ${dealt.size} of today's cards played"
            },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            dealt.forEach {
                if (it in played && (it != game || turned)) CardBack(width)
                else BlankCard(width, it.skill.suit.ink) { Symbol(it, width * 0.5f) }
            }
        }
        Spacer(Modifier.weight(0.6f))
        val from = state.statsFor(game).resumeLevel
        Key(if (from > 1) "Deal again from level $from" else "Deal again", onAgain, Modifier.fillMaxWidth())
        Box(Modifier.padding(vertical = 2.dp)) { Quiet("Back to the table", onTable) }
    }
}

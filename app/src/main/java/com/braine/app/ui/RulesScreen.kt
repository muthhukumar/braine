package com.braine.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.data.GameStats
import com.braine.app.games.chip
import com.braine.app.table.BlankCard
import com.braine.app.table.Chip
import com.braine.app.table.CloseButton
import com.braine.app.table.Colors
import com.braine.app.table.Key
import com.braine.app.table.LocalTick
import com.braine.app.table.Quiet
import com.braine.app.table.Symbol
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.suit

/** The card picked up and turned over: how it is played, how you did, and what to play it for. */
@Composable
fun RulesScreen(
    game: GameId,
    stats: GameStats,
    stake: Difficulty,
    onStake: (Difficulty) -> Unit,
    onDeal: (level: Int) -> Unit,
    onBack: () -> Unit,
) {
    val turn = remember { Animatable(0f) }
    LaunchedEffect(Unit) { turn.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) }
    val suit = game.skill.suit

    Column(
        Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        Box(
            Modifier.weight(1f, fill = false).padding(bottom = 10.dp).graphicsLayer {
                val left = 1f - turn.value
                rotationY = left * 80f
                scaleX = 1f - left * 0.5f
                scaleY = scaleX
                translationY = left * 80.dp.toPx()
                cameraDistance = 14 * density
            },
        ) {
            BlankCard(334.dp, suit.ink, height = 456.dp) {
                Column(
                    Modifier.fillMaxSize().padding(horizontal = 34.dp).padding(top = 40.dp, bottom = 34.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Symbol(game, 98.dp)
                    Spacer(Modifier.height(12.dp))
                    Words(game.title, Type.print(36f), color = Colors.ink, maxLines = 1)
                    // The longest rules get smaller letters before they get cut.
                    Box(Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                        BasicText(
                            game.howTo,
                            style = Type.text(16.5f, FontWeight.W500).copy(color = Colors.ink, textAlign = TextAlign.Center, lineHeight = 1.38.em),
                            autoSize = TextAutoSize.StepBased(12.sp, 16.5.sp, 0.5.sp),
                        )
                    }
                    if (stats.plays == 0) Words("A new card. Not played yet", Type.text(14f), color = Colors.inkSoft)
                    else Row(Modifier.fillMaxWidth()) {
                        Past("${stats.bestLevel}", "best level", game, Modifier.weight(1f))
                        Past(formatScore(stats.bestScore.toLong()), "best score", game, Modifier.weight(1f))
                        Past("${stats.plays}", "played", game, Modifier.weight(1f))
                    }
                }
            }
            CloseButton("Put it back", onBack, Modifier.offset(12.dp, 12.dp), Colors.inkSoft)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Difficulty.entries.forEach { d -> Stake(d, d == stake) { onStake(d) } }
            }
            Words(stake.blurb, Type.text(13f), Modifier.padding(top = 2.dp), color = Colors.pale)
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val from = stats.resumeLevel
            if (from > 1) Words(
                "Your first win also pays for level" + if (from == 2) " 1" else "s 1 to ${from - 1}",
                Type.text(13f), Modifier.padding(bottom = 10.dp), color = Colors.pale,
            )
            Key("Deal from level $from", { onDeal(from) }, Modifier.fillMaxWidth())
            if (from > 1) Quiet("Start at level 1", { onDeal(1) })
        }
    }
}

@Composable
private fun Past(value: String, label: String, game: GameId, modifier: Modifier) =
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Words(value, Type.print(27f), color = game.skill.suit.ink, maxLines = 1)
        Words(label, Type.text(12f), color = Colors.inkSoft, maxLines = 1)
    }

/** Difficulty as a chip to play for: a harder game pays more. */
@Composable
private fun Stake(difficulty: Difficulty, on: Boolean, onClick: () -> Unit) {
    val lift by animateFloatAsState(if (on) 1f else 0f, tween(150), label = "lift")
    val tick = LocalTick.current
    val times = "×" + difficulty.scoreMultiplier.toString().removeSuffix(".0")
    Column(
        Modifier
            .width(88.dp)
            .clickable(null, null, role = Role.RadioButton) {
                tick()
                onClick()
            }
            .semantics(mergeDescendants = true) {
                selected = on
                contentDescription = "${difficulty.label}, $times points"
            }
            .padding(top = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.graphicsLayer {
                translationY = -lift * 6.dp.toPx()
                alpha = 0.55f + 0.45f * lift
            },
            contentAlignment = Alignment.Center,
        ) {
            Chip(difficulty.chip, size = 56.dp, text = times)
            if (on) Canvas(Modifier.matchParentSize()) {
                drawCircle(Colors.gold, size.minDimension / 2 + 3.dp.toPx(), style = Stroke(2.5.dp.toPx()))
            }
        }
        Words(difficulty.label, Type.text(13.5f), color = if (on) Colors.card else Colors.pale)
    }
}

private val Double.em get() = androidx.compose.ui.unit.TextUnit(toFloat(), androidx.compose.ui.unit.TextUnitType.Em)

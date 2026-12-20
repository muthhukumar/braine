package com.braine.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.braine.app.data.BrainState
import com.braine.app.data.GameId
import com.braine.app.data.color
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveBadge
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveStat
import com.muthukumar.weave.components.WeaveStatRow
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTone
import java.time.LocalDate

@Composable
fun ResultScreen(
    game: GameId,
    score: Int,
    level: Int,
    accuracy: Float,
    newBest: Boolean,
    state: BrainState,
    onPlayAgain: () -> Unit,
    onHome: () -> Unit,
) {
    val todayCount = state.sessionsOn(LocalDate.now().toEpochDay()).size
    val goal = state.settings.dailyGoal
    val goalReached = todayCount >= goal

    WeaveScaffold {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Weave.space.screenGutter,
                end = Weave.space.screenGutter,
                top = Weave.space.space4,
                bottom = Weave.space.space6,
            ),
            verticalArrangement = Arrangement.spacedBy(Weave.space.space3, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                WeaveCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        EmojiTile(
                            game.emoji,
                            game.skill.color(),
                            size = Weave.space.space18 + Weave.space.space4,
                            style = Weave.type.headline,
                        )
                        Spacer(Modifier.height(Weave.space.space3))
                        WeaveText(
                            "${game.title} complete",
                            style = Weave.type.title,
                            textAlign = TextAlign.Center,
                        )
                        if (newBest) {
                            Spacer(Modifier.height(Weave.space.space2))
                            WeaveBadge("★ NEW BEST", tone = WeaveTone.Accent, solid = true)
                        }
                        Spacer(Modifier.height(Weave.space.space2))
                        WeaveText(
                            "$score",
                            style = Weave.type.numeral,
                            color = if (newBest) Weave.colors.accentText else Weave.colors.text,
                        )
                        WeaveText("points", style = Weave.type.callout, color = Weave.colors.textSecondary)
                    }
                }
            }
            item {
                WeaveStatRow(
                    listOf(
                        WeaveStat("Level reached", "$level"),
                        WeaveStat("Accuracy", "${(accuracy * 100).toInt()}%"),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    WeaveText(
                        if (goalReached && todayCount > goal) "Daily goal complete — $todayCount games today!"
                        else if (goalReached) "Daily goal complete ($todayCount/$goal) — nice!"
                        else "Daily goal: $todayCount/$goal games",
                        style = Weave.type.callout,
                        color = if (goalReached) Weave.colors.successText else Weave.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(Weave.space.space1))
                    WeaveText(
                        "🔥 ${state.currentStreak}-day streak",
                        style = Weave.type.callout,
                        color = Weave.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            item {
                WeaveButton(
                    text = "Play again",
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Weave.space.space2),
                    size = WeaveButtonSize.Large,
                    fullWidth = true,
                )
            }
            item {
                WeaveButton(
                    text = "Back to home",
                    onClick = onHome,
                    modifier = Modifier.fillMaxWidth(),
                    kind = WeaveButtonKind.Secondary,
                    size = WeaveButtonSize.Large,
                    fullWidth = true,
                )
            }
        }
    }
}
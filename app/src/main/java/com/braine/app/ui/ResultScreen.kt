package com.braine.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.braine.app.data.BrainState
import com.braine.app.data.GameId
import com.braine.app.data.color
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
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
                        Spacer(Modifier.height(Weave.space.space2))
                        WeaveText(
                            "${game.title} complete",
                            style = Weave.type.title,
                            textAlign = TextAlign.Center,
                        )
                        if (newBest) {
                            Spacer(Modifier.height(Weave.space.space2))
                            NewBestMark()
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
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                ) {
                    ResultStatTile(
                        "Level reached", "$level", Weave.icons.layers,
                        Modifier.weight(1f).fillMaxHeight(),
                    )
                    ResultStatTile(
                        "Accuracy", "${(accuracy * 100).toInt()}%", Weave.icons.target,
                        Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
            item {
                WeaveSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = Weave.shapes.container,
                    ground = Weave.colors.surface,
                    lift = WeaveLift.Raised,
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Weave.space.space4, vertical = Weave.space.space3),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WeaveIcon(
                            Weave.icons.flame,
                            contentDescription = null,
                            tint = Weave.colors.warningText,
                            size = Weave.size.iconMd,
                        )
                        Spacer(Modifier.width(Weave.space.space3))
                        Column(Modifier.weight(1f)) {
                            WeaveText(
                                if (state.currentStreak == 1) "1-day streak" else "${state.currentStreak}-day streak",
                                style = Weave.type.titleSmall,
                            )
                            WeaveText(
                                when {
                                    goalReached && todayCount > goal -> "Daily goal complete — $todayCount games today"
                                    goalReached -> "Daily goal complete ($todayCount/$goal)"
                                    else -> "Daily goal: $todayCount/$goal games"
                                },
                                style = Weave.type.callout,
                                color = if (goalReached) Weave.colors.successText else Weave.colors.textSecondary,
                            )
                        }
                        if (goalReached) {
                            WeaveIcon(
                                Weave.icons.check,
                                contentDescription = "Daily goal complete",
                                tint = Weave.colors.success,
                                size = Weave.size.iconMd,
                            )
                        }
                    }
                }
            }
            item {
                WeaveButton(
                    text = "Play again",
                    onClick = onPlayAgain,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = Weave.space.space1),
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

/** A personal-best marker shaped as a small accent tag. */
@Composable
private fun NewBestMark() {
    WeaveSurface(
        shape = Weave.shapes.pill,
        ground = Weave.colors.accentSubtle,
        contentColor = Weave.colors.accentText,
    ) {
        Row(
            Modifier.padding(horizontal = Weave.space.space3, vertical = Weave.space.space1),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveIcon(
                Weave.icons.starFilled,
                contentDescription = null,
                tint = Weave.colors.accentText,
                size = Weave.size.iconSm,
            )
            WeaveText("New personal best", style = Weave.type.label)
        }
    }
}

/** One of the round's summary tiles: big figure, icon and label. */
@Composable
private fun ResultStatTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
) {
    WeaveSurface(
        modifier = modifier,
        shape = Weave.shapes.container,
        ground = Weave.colors.surface,
        lift = WeaveLift.Raised,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Weave.space.space3, vertical = Weave.space.space4),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WeaveIcon(icon, contentDescription = null, tint = Weave.colors.accentText, size = Weave.size.iconMd)
            Spacer(Modifier.height(Weave.space.space1))
            WeaveText(value, style = Weave.type.figure, maxLines = 1)
            Spacer(Modifier.height(Weave.space.space05))
            WeaveText(
                label,
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}
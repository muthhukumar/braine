package com.braine.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.braine.app.data.BrainState
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.data.color
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSegmented
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveTopBar

@Composable
fun GameIntroScreen(
    game: GameId,
    state: BrainState,
    difficulty: Difficulty,
    onDifficulty: (Difficulty) -> Unit,
    onStart: (startLevel: Int) -> Unit,
    onBack: () -> Unit,
) {
    val st = state.statsFor(game)
    val skipLevel = (st.bestLevel - 2).coerceAtLeast(1)

    WeaveScaffold(topBar = { WeaveTopBar(game.title, onBack = onBack) }) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Weave.space.screenGutter)
                .padding(top = Weave.space.space2, bottom = Weave.space.space6),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            EmojiTile(
                game.emoji,
                game.skill.color(),
                size = Weave.space.space18 + Weave.space.space6,
                style = Weave.type.display,
            )
            Spacer(Modifier.height(Weave.space.space3))
            WeaveText(game.skill.label, style = Weave.type.overline, color = game.skill.color())
            Spacer(Modifier.height(Weave.space.space1))
            WeaveText(game.title, style = Weave.type.display, textAlign = TextAlign.Center)
            Spacer(Modifier.height(Weave.space.space2))
            WeaveText(
                game.tagline,
                style = Weave.type.callout,
                color = Weave.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Weave.space.space4))

            WeaveCard(Modifier.fillMaxWidth()) {
                WeaveText("How to play", style = Weave.type.title)
                Spacer(Modifier.height(Weave.space.space2))
                WeaveText(game.howTo, style = Weave.type.body, color = Weave.colors.textSecondary)
                Spacer(Modifier.height(Weave.space.space2))
                WeaveText(
                    "Starts easy and gets harder every time you succeed. 3 lives per session.",
                    style = Weave.type.caption,
                    color = Weave.colors.accentText,
                )
            }
            Spacer(Modifier.height(Weave.space.space4))
            WeaveCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth()) {
                    RecordCell(
                        "Best score", formatScore(st.bestScore.toLong()), Modifier.weight(1f),
                        icon = Weave.icons.target, tint = Weave.colors.accentText,
                    )
                    RecordCell(
                        "Best level", if (st.bestLevel == 0) "–" else "${st.bestLevel}", Modifier.weight(1f),
                        icon = Weave.icons.layers, tint = Weave.colors.accentText,
                    )
                    RecordCell(
                        "Played", "${st.plays}", Modifier.weight(1f),
                        icon = Weave.icons.history, tint = Weave.colors.accentText,
                    )
                }
            }

            WeaveSectionHeader("Difficulty", modifier = Modifier.fillMaxWidth())
            WeaveSegmented(
                options = Difficulty.entries,
                selected = difficulty,
                onSelect = onDifficulty,
                label = { it.label },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Weave.space.space3))
            WeaveText(
                "×${difficulty.scoreMultiplier} points · ${difficulty.blurb}",
                style = Weave.type.callout,
                color = Weave.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(Weave.space.space6))

            WeaveButton(
                text = "Start at Level 1",
                onClick = { onStart(1) },
                modifier = Modifier.fillMaxWidth(),
                size = WeaveButtonSize.Large,
                fullWidth = true,
            )
            if (skipLevel > 1) {
                Spacer(Modifier.height(Weave.space.space2))
                WeaveButton(
                    text = "Skip ahead to Level $skipLevel",
                    onClick = { onStart(skipLevel) },
                    modifier = Modifier.fillMaxWidth(),
                    kind = WeaveButtonKind.Secondary,
                    size = WeaveButtonSize.Large,
                    fullWidth = true,
                )
            }
        }
    }
}
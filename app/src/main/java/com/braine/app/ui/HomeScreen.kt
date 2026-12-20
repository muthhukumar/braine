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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.braine.app.data.BrainState
import com.braine.app.data.GameId
import com.braine.app.data.SessionRecord
import com.braine.app.data.color
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonSize
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveProgressRing
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.weaveGroup
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun HomeScreen(state: BrainState, onOpenGame: (GameId) -> Unit) {
    val today = LocalDate.now().toEpochDay()
    val todaySessions = state.sessionsOn(today)
    val playedToday = todaySessions.map { it.game }.toSet()
    val workout = state.dailyWorkout(today)
    val remaining = GameId.entries.filter { it !in workout }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Weave.space.screenGutter,
            end = Weave.space.screenGutter,
            top = Weave.space.space2,
            bottom = Weave.space.space6,
        ),
    ) {
        item(key = "today") {
            TodayCard(state, todaySessions, workout, playedToday, onOpenGame)
        }
        item(key = "workout-header") {
            WeaveSectionHeader(
                "Today's workout",
                trailing = {
                    WeaveText(
                        "${workout.count { it in playedToday }}/${workout.size} done",
                        style = Weave.type.caption,
                        color = Weave.colors.textSecondary,
                    )
                },
            )
        }
        weaveGroup(key = "workout", items = workout, itemKey = { it.name }) { g ->
            GameRow(g, state, done = g in playedToday, onClick = { onOpenGame(g) })
        }
        item(key = "all-header") {
            WeaveSectionHeader(
                "All games",
                trailing = {
                    WeaveText(
                        "${remaining.size} games",
                        style = Weave.type.caption,
                        color = Weave.colors.textSecondary,
                    )
                },
            )
        }
        weaveGroup(key = "all", items = remaining, itemKey = { it.name }) { g ->
            GameRow(g, state, done = false, onClick = { onOpenGame(g) })
        }
    }
}

fun greeting(): String {
    val h = LocalTime.now().hour
    return when {
        h < 5 -> "Late night training"
        h < 12 -> "Good morning"
        h < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

@Composable
private fun TodayCard(
    state: BrainState,
    todaySessions: List<SessionRecord>,
    workout: List<GameId>,
    playedToday: Set<GameId>,
    onOpenGame: (GameId) -> Unit,
) {
    val goal = state.settings.dailyGoal
    val playedCount = todaySessions.size
    val progress = (playedCount.toFloat() / goal).coerceAtMost(1f)
    val complete = progress >= 1f
    val streak = state.currentStreak
    val next = workout.firstOrNull { it !in playedToday } ?: workout.first()
    val ringSize = Weave.space.space18 + Weave.space.space4

    WeaveCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeaveProgressRing(
                progress = progress,
                size = ringSize,
                color = if (complete) Weave.colors.success else Weave.colors.accent,
                center = { WeaveText("${minOf(playedCount, goal)}/$goal", style = Weave.type.title) },
            )
            Spacer(Modifier.width(Weave.space.space4))
            Column(Modifier.weight(1f)) {
                WeaveText(
                    when {
                        complete -> "Daily goal complete!"
                        playedCount > 0 -> "Keep going"
                        else -> "Daily goal"
                    },
                    style = Weave.type.title,
                )
                Spacer(Modifier.height(Weave.space.space05))
                WeaveText(
                    when {
                        complete -> "Great work. Extra sessions still add to your score."
                        state.playedToday -> "Streak secured for today. ${goal - playedCount} more to hit your goal."
                        streak > 0 -> "Play one game to keep your $streak-day streak alive."
                        else -> "Play $goal games today. Short, daily practice works best."
                    },
                    style = Weave.type.callout,
                    color = Weave.colors.textSecondary,
                )
            }
        }
        Spacer(Modifier.height(Weave.space.space4))
        Row(
            Modifier.fillMaxWidth().height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            MetricTile(
                "Streak",
                if (streak == 1) "1 day" else "$streak days",
                modifier = Modifier.weight(1f).fillMaxHeight(),
                icon = Weave.icons.flame,
                tint = Weave.colors.warningText,
            )
            MetricTile(
                "Points today",
                formatScore(todaySessions.sumOf { it.score }.toLong()),
                modifier = Modifier.weight(1f).fillMaxHeight(),
                icon = Weave.icons.sparkles,
                tint = Weave.colors.accentText,
            )
        }
        Spacer(Modifier.height(Weave.space.space4))
        WeaveButton(
            text = if (next in playedToday) "Play ${next.title} again" else "Start today's workout",
            onClick = { onOpenGame(next) },
            modifier = Modifier.fillMaxWidth(),
            size = WeaveButtonSize.Large,
            fullWidth = true,
        )
    }
}

@Composable
private fun GameRow(game: GameId, state: BrainState, done: Boolean, onClick: () -> Unit) {
    val st = state.statsFor(game)
    val tint = game.skill.color()
    WeaveListRow(
        title = game.title,
        subtitle = game.tagline,
        meta = {
            WeaveText(
                game.skill.label + if (st.plays > 0) " · Best Lv ${st.bestLevel}" else "",
                style = Weave.type.caption,
                color = tint,
            )
        },
        leading = { EmojiTile(game.emoji, tint, size = Weave.size.avatarMd) },
        trailing = if (done) {
            { WeaveIcon(Weave.icons.check, contentDescription = "Done today", tint = Weave.colors.success) }
        } else null,
        chevron = !done,
        onClick = onClick,
    )
}
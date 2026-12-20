package com.braine.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import com.braine.app.data.BrainState
import com.braine.app.data.GameId
import com.braine.app.data.Skill
import com.braine.app.data.color
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveBarChart
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveHeatmap
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveProgressBar
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSparkline
import com.muthukumar.weave.components.WeaveStat
import com.muthukumar.weave.components.WeaveStatRow
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.weaveGroup
import java.time.LocalDate
import java.time.format.TextStyle

@Composable
fun StatsScreen(state: BrainState) {
    val today = LocalDate.now().toEpochDay()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Weave.space.screenGutter,
            end = Weave.space.screenGutter,
            top = Weave.space.space2,
            bottom = Weave.space.space6,
        ),
    ) {
        item(key = "streaks") {
            WeaveStatRow(
                listOf(
                    WeaveStat("Current streak", "${state.currentStreak}"),
                    WeaveStat("Longest streak", "${state.longestStreak}"),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        item(key = "totals") {
            WeaveStatRow(
                listOf(
                    WeaveStat("Total points", formatScore(state.totalScore)),
                    WeaveStat("Sessions", "${state.sessions.size}"),
                ),
                modifier = Modifier.fillMaxWidth().padding(top = Weave.space.space2),
            )
        }
        item(key = "daily-header") { WeaveSectionHeader("Last 14 days") }
        item(key = "daily") { DailyChart(state, today) }
        item(key = "activity-header") { WeaveSectionHeader("Activity · last 10 weeks") }
        item(key = "activity") { ActivityHeatmap(state, today) }
        item(key = "skills-header") { WeaveSectionHeader("Skills") }
        weaveGroup(key = "skills", items = Skill.entries, itemKey = { it.name }) { skill ->
            val level = GameId.entries.filter { it.skill == skill }.maxOf { state.statsFor(it).bestLevel }
            WeaveListRow(
                title = skill.label,
                value = "Lv $level",
                control = {
                    WeaveProgressBar(
                        progress = (level / 15f).coerceIn(0f, 1f),
                        color = skill.color(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
            )
        }
        item(key = "games-header") { WeaveSectionHeader("Games") }
        weaveGroup(key = "games", items = GameId.entries, itemKey = { it.name }) { game ->
            val st = state.statsFor(game)
            val recent = state.sessions.filter { it.game == game }.takeLast(10).map { it.score.toFloat() }
            val tint = game.skill.color()
            WeaveListRow(
                title = game.title,
                subtitle = if (st.plays == 0) "Not played yet"
                else "Best ${formatScore(st.bestScore.toLong())} · Lv ${st.bestLevel} · ${st.plays} plays",
                leading = { EmojiTile(game.emoji, tint, size = Weave.size.avatarMd) },
                trailing = if (recent.size >= 2) {
                    {
                        WeaveSparkline(
                            values = recent,
                            modifier = Modifier.width(Weave.space.space14).height(Weave.space.space6),
                            color = tint,
                            contentDescription = "${game.title} recent scores",
                        )
                    }
                } else null,
            )
        }
    }
}

@Composable
private fun DailyChart(state: BrainState, today: Long) {
    val days = (13 downTo 0).map { today - it }
    val totals = days.map { d -> state.sessionsOn(d).sumOf { it.score } }
    val locale = LocalLocale.current.platformLocale
    val labels = days.map { LocalDate.ofEpochDay(it).dayOfWeek.getDisplayName(TextStyle.NARROW, locale) }
    WeaveCard(Modifier.fillMaxWidth()) {
        if (totals.all { it == 0 }) {
            WeaveText("Play a game to start your chart.", style = Weave.type.callout, color = Weave.colors.textSecondary)
        } else {
            WeaveBarChart(
                values = totals.map { it.toFloat() },
                labels = labels,
                modifier = Modifier.fillMaxWidth(),
                height = Weave.space.space14 * 2,
                color = Weave.colors.accent,
                contentDescription = "Points earned over the last 14 days",
            )
        }
    }
}

@Composable
private fun ActivityHeatmap(state: BrainState, today: Long) {
    val goal = state.settings.dailyGoal
    val counts = state.sessions.groupingBy { it.epochDay }.eachCount()
    val weeks = 10
    // Row = weekday, column = week, with today at the bottom-right corner.
    val values = buildList {
        for (d in 0 until 7) {
            for (w in 0 until weeks) {
                val day = today - (weeks - 1 - w) * 7L - (6 - d)
                val c = counts[day] ?: 0
                add(if (c == 0) 0f else (c.toFloat() / goal).coerceIn(0.2f, 1f))
            }
        }
    }
    WeaveCard(Modifier.fillMaxWidth()) {
        WeaveHeatmap(
            values = values,
            columns = weeks,
            modifier = Modifier.fillMaxWidth(),
            color = Weave.colors.accent,
            contentDescription = "Activity over the last 10 weeks",
        )
        Spacer(Modifier.height(Weave.space.space2))
        WeaveText(
            "Each square is a day · brighter means closer to your daily goal.",
            style = Weave.type.caption,
            color = Weave.colors.textTertiary,
        )
    }
}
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
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.braine.app.data.BrainState
import com.braine.app.data.GameId
import com.braine.app.data.Skill
import com.braine.app.data.color
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveBarChart
import com.muthukumar.weave.components.WeaveCard
import com.muthukumar.weave.components.WeaveDivider
import com.muthukumar.weave.components.WeaveHeatmap
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSparkline
import com.muthukumar.weave.components.WeaveText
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
        item(key = "record") { RecordCard(state) }
        item(key = "daily-header") { WeaveSectionHeader("Last 14 days") }
        item(key = "daily") { DailyChart(state, today) }
        item(key = "activity-header") { WeaveSectionHeader("Activity · last 10 weeks") }
        item(key = "activity") { ActivityHeatmap(state, today) }
        item(key = "skills-header") { WeaveSectionHeader("Skills") }
        item(key = "skills") { SkillsCard(state) }
        item(key = "games-header") { WeaveSectionHeader("Games") }
        items(GameId.entries.chunked(2), key = { it.first().name }) { pair ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(bottom = Weave.space.space2),
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                pair.forEach { game ->
                    GameStatCard(game, state, Modifier.weight(1f).fillMaxHeight())
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RecordCard(state: BrainState) {
    WeaveCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            RecordCell(
                "Current streak", "${state.currentStreak}", Modifier.weight(1f),
                icon = Weave.icons.flame, tint = Weave.colors.warningText,
            )
            RecordCell(
                "Longest streak", "${state.longestStreak}", Modifier.weight(1f),
                icon = Weave.icons.award, tint = Weave.colors.warningText,
            )
        }
        WeaveDivider()
        Row(Modifier.fillMaxWidth()) {
            RecordCell(
                "Total points", formatScore(state.totalScore), Modifier.weight(1f),
                icon = Weave.icons.sparkles, tint = Weave.colors.accentText,
            )
            RecordCell(
                "Sessions", "${state.sessions.size}", Modifier.weight(1f),
                icon = Weave.icons.history, tint = Weave.colors.accentText,
            )
        }
    }
}

@Composable
private fun SkillsCard(state: BrainState) {
    WeaveCard(Modifier.fillMaxWidth()) {
        Skill.entries.forEachIndexed { index, skill ->
            if (index > 0) WeaveDivider()
            val level = GameId.entries.filter { it.skill == skill }.maxOf { state.statsFor(it).bestLevel }
            SkillMeter(skill, level)
        }
    }
}

@Composable
private fun SkillMeter(skill: Skill, level: Int) {
    val tint = skill.color()
    val filled = level.coerceIn(0, 15)
    Column(
        Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "${skill.label}, level $level of 15"
            },
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            WeaveText(skill.label, style = Weave.type.bodyStrong, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(Weave.space.space2))
            WeaveText("Lv $level", style = Weave.type.label, color = tint)
        }
        Spacer(Modifier.height(Weave.space.space2))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space05),
        ) {
            repeat(15) { i ->
                WeaveSurface(
                    modifier = Modifier.weight(1f).height(Weave.space.space1 + Weave.space.space05),
                    shape = Weave.shapes.pill,
                    ground = if (i < filled) tint else Weave.colors.surfaceRaised,
                ) {}
            }
        }
    }
}

@Composable
private fun GameStatCard(game: GameId, state: BrainState, modifier: Modifier = Modifier) {
    val st = state.statsFor(game)
    val tint = game.skill.color()
    val recent = state.sessions.filter { it.game == game }.takeLast(12).map { it.score.toFloat() }
    WeaveSurface(
        modifier = modifier,
        shape = Weave.shapes.container,
        ground = Weave.colors.surface,
        lift = WeaveLift.Raised,
    ) {
        Column(Modifier.fillMaxWidth().padding(Weave.space.space3)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                EmojiTile(game.emoji, tint, size = Weave.size.avatarSm)
                Spacer(Modifier.width(Weave.space.space2))
                Column(Modifier.weight(1f)) {
                    WeaveText(
                        game.title,
                        style = Weave.type.bodyStrong,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    WeaveText(
                        game.skill.label,
                        style = Weave.type.caption,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.height(Weave.space.space3))
            WeaveText(
                if (st.plays == 0) "Not played yet" else "Best ${formatScore(st.bestScore.toLong())}",
                style = Weave.type.titleSmall,
                color = if (st.plays == 0) Weave.colors.textTertiary else Weave.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            WeaveText(
                if (st.plays == 0) "Level – · 0 plays" else "Lv ${st.bestLevel} · ${st.plays} plays",
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
            )
            if (recent.size >= 2) {
                Spacer(Modifier.height(Weave.space.space2))
                WeaveSparkline(
                    values = recent,
                    modifier = Modifier.fillMaxWidth().height(Weave.space.space6),
                    color = tint,
                    contentDescription = "${game.title} recent scores",
                )
            }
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
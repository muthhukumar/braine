package com.braine.app.ui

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.braine.app.data.BrainState
import com.braine.app.data.GameId
import com.braine.app.data.Skill
import com.braine.app.table.BlankCard
import com.braine.app.table.CARD_RATIO
import com.braine.app.table.CloseButton
import com.braine.app.table.Colors
import com.braine.app.table.LocalTick
import com.braine.app.table.Rank
import com.braine.app.table.Type
import com.braine.app.table.Words
import com.braine.app.table.suit
import com.braine.app.table.symbol

/** The whole deck laid out in suits. A card never played is only its place on the cloth. */
@Composable
fun AllCardsScreen(state: BrainState, onOpen: (GameId) -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        CloseButton("Back to the table", onBack, Modifier.padding(start = 10.dp, top = 4.dp))
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Sum("${state.currentStreak}", daysInARow(state.currentStreak))
                Sum("${state.longestStreak}", "longest")
                Sum(formatScore(state.totalScore), "points")
                Sum("${state.sessions.size}", if (state.sessions.size == 1) "game" else "games")
            }
            Skill.entries.forEach { skill ->
                Words(
                    skill.label, Type.text(14f),
                    Modifier.padding(start = 20.dp, top = 14.dp, bottom = 8.dp), color = Colors.pale,
                )
                Row(Modifier.padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GameId.entries.filter { it.skill == skill }.forEach { Laid(it, state, onOpen) }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun Sum(value: String, label: String) = Column {
    Words(value, Type.print(30f), maxLines = 1)
    Words(label, Type.text(12.5f), color = Colors.pale, maxLines = 1)
}

@Composable
private fun Laid(game: GameId, state: BrainState, onOpen: (GameId) -> Unit) {
    val stats = state.statsFor(game)
    val new = stats.plays == 0
    val width = 66.dp
    val tick = LocalTick.current
    val open = Modifier.clickable(null, null, role = Role.Button) {
        tick()
        onOpen(game)
    }.semantics(mergeDescendants = true) {
        contentDescription = game.title + if (new) ", not played yet" else ", best level ${stats.bestLevel}, best score ${stats.bestScore}"
    }
    if (new) Box(
        open.size(width, width * CARD_RATIO).drawBehind {
            drawRoundRect(
                Color(0x33FFFFFF), Offset(1f, 1f), Size(size.width - 2f, size.height - 2f),
                CornerRadius(8.dp.toPx()), Stroke(1.5.dp.toPx()),
            )
        },
        contentAlignment = Alignment.Center,
    ) { Print(game, Colors.pale, faint = true) }
    else BlankCard(width, game.skill.suit.ink, open) {
        Rank(game, stats.bestLevel, 78.dp)
        Print(game, Colors.ink, faint = false)
    }
}

@Composable
private fun Print(game: GameId, ink: Color, faint: Boolean) = Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
    Canvas(Modifier.padding(bottom = 6.dp).size(29.dp)) {
        if (faint) symbol(game, Color(0x40FFFFFF), Color(0x40FFFFFF), Colors.cloth) else symbol(game)
    }
    // Two short lines read better on a small card than one that touches its border.
    Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp).height(25.dp), contentAlignment = Alignment.Center) {
        Words(
            game.title.replace(' ', '\n'), Type.text(10.5f).copy(lineHeight = 12.sp), color = ink,
            align = TextAlign.Center, maxLines = 2,
        )
    }
}

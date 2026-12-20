package com.braine.app.games

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveText
import kotlinx.coroutines.delay
import kotlin.random.Random

private data class InkColor(val name: String, val color: Color)

/** Stroop test with a rule switch (ink vs. word) from level 5. */
@Composable
fun StroopGame(session: GameSession) {
    val inks = listOf(
        InkColor("RED", Weave.colors.paletteColor(6)),
        InkColor("BLUE", Weave.colors.paletteColor(0)),
        InkColor("GREEN", Weave.colors.paletteColor(5)),
        InkColor("YELLOW", Weave.colors.paletteColor(4)),
        InkColor("PURPLE", Weave.colors.paletteColor(2)),
        InkColor("ORANGE", lerp(Weave.colors.paletteColor(4), Weave.colors.paletteColor(6), 0.5f)),
    )
    var round by remember { mutableIntStateOf(0) }
    var palette by remember { mutableStateOf(inks.take(3)) }
    var word by remember { mutableStateOf(inks[0]) }
    var ink by remember { mutableStateOf(inks[1]) }
    var ruleWord by remember { mutableStateOf(false) }
    var timeLeft by remember { mutableFloatStateOf(1f) }
    var result by remember { mutableStateOf<Boolean?>(null) }

    LaunchedEffect(round) {
        val level = session.level
        val count = when {
            level <= 2 -> 3
            level <= 5 -> 4
            level <= 8 -> 5
            else -> 6
        }
        palette = inks.take(count)
        word = palette.random()
        ink = if (Random.nextFloat() < 0.75f) palette.filter { it != word }.random() else word
        ruleWord = level >= 5 && Random.nextFloat() < 0.3f
        result = null
        val limit = session.t((3600 - level * 140L).coerceAtLeast(1300))
        var elapsed = 0L
        var last = System.currentTimeMillis()
        while (result == null) {
            val now = System.currentTimeMillis()
            if (!session.paused) elapsed += now - last
            last = now
            timeLeft = 1f - elapsed.toFloat() / limit
            if (elapsed >= limit) {
                result = false
                session.fail()
                break
            }
            delay(30)
        }
    }

    LaunchedEffect(result) {
        if (result != null && !session.isOver) {
            session.delayPlay(if (result == true) 250 else 900)
            round++
        }
    }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(Weave.space.space2))
        TimerBar(timeLeft)
        PhaseLabel(
            if (ruleWord) "Tap what the WORD says" else "Tap the INK colour",
            color = if (ruleWord) Weave.colors.warningText else Weave.colors.textSecondary,
        )
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                WeaveText(
                    word.name,
                    style = Weave.type.numeral,
                    color = ink.color,
                )
                Spacer(Modifier.height(Weave.space.space3))
                Box(Modifier.height(Weave.size.iconXl), contentAlignment = Alignment.Center) {
                    if (result != null) {
                        WeaveIcon(
                            if (result == true) Weave.icons.check else Weave.icons.close,
                            contentDescription = if (result == true) "Correct" else "Wrong",
                            tint = if (result == true) Weave.colors.success else Weave.colors.danger,
                            size = Weave.size.iconXl,
                        )
                    }
                }
            }
        }
        val active = result == null
        palette.chunked(2).forEach { row ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = Weave.space.space1),
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
            ) {
                if (row.size == 1) Spacer(Modifier.weight(1f))
                row.forEach { c ->
                    WeaveButton(
                        text = c.name,
                        onClick = {
                            val target = if (ruleWord) word else ink
                            val ok = c == target
                            result = ok
                            if (ok) session.success(points = 4, advanceAfter = 3) else session.fail()
                        },
                        modifier = Modifier.weight(if (row.size == 1) 2f else 1f),
                        kind = WeaveButtonKind.Secondary,
                        enabled = active,
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(Weave.space.space6))
    }
}
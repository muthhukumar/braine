package com.braine.app.games

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveDivider
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveProgressBar
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText

/** Top HUD + feedback flash that wraps every game. The HUD is built for Braine's games, not a generic top bar. */
@Composable
fun GameFrame(
    session: GameSession,
    onClose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val motion = Weave.motion
    val flash = remember { Animatable(0f) }
    LaunchedEffect(session.feedbackId) {
        if (session.feedbackId > 0) {
            flash.snapTo(1f)
            flash.animateTo(0f, motion.color())
        }
    }
    val flashColor = when (session.feedback) {
        Feedback.WRONG -> Weave.colors.danger
        Feedback.LEVEL_UP -> Weave.colors.warning
        else -> Weave.colors.success
    }
    val flashWidth = Weave.space.space1

    Box(Modifier.fillMaxSize()) {
        WeaveScaffold(topBar = { GameHud(session, onClose) }) {
            Box(Modifier.fillMaxSize().padding(horizontal = Weave.space.screenGutter)) { content() }
        }
        Canvas(Modifier.fillMaxSize()) {
            val a = flash.value
            if (a > 0f) {
                drawRect(
                    color = flashColor,
                    style = Stroke(width = flashWidth.toPx()),
                    alpha = a,
                )
            }
        }
    }
}

/**
 * In-game HUD: close, game + level, lives and score. A game HUD carries different information from a
 * screen title, so it gets its own compact layout instead of being squeezed into top-bar actions.
 */
@Composable
private fun GameHud(session: GameSession, onClose: () -> Unit) {
    val colors = Weave.colors
    WeaveSurface(modifier = Modifier.fillMaxWidth(), ground = colors.background) {
        Column(
            Modifier
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(start = Weave.space.screenGutter, end = Weave.space.screenGutter, top = Weave.space.space1),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.close, "Quit", onClick = onClose)
                Spacer(Modifier.width(Weave.space.space2))
                Column(Modifier.weight(1f)) {
                    WeaveText(
                        session.game.title,
                        style = Weave.type.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    WeaveText(
                        "Level ${session.level} · ${session.difficulty.label}",
                        style = Weave.type.caption,
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(Weave.space.space2))
                Column(horizontalAlignment = Alignment.End) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.semantics(mergeDescendants = true) {
                            contentDescription = "${session.lives} of ${session.maxLives} lives"
                        },
                    ) {
                        repeat(session.maxLives) { i ->
                            WeaveIcon(
                                Weave.icons.heart,
                                contentDescription = null,
                                tint = if (i < session.lives) colors.danger else colors.borderStrong,
                                size = Weave.size.iconSm,
                            )
                        }
                    }
                    Spacer(Modifier.height(Weave.space.space05))
                    WeaveText(
                        "${session.score} pts",
                        style = Weave.type.label,
                        color = colors.accentText,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.height(Weave.space.space2))
            WeaveDivider(color = colors.divider)
            Spacer(Modifier.height(Weave.space.space2))
        }
    }
}

/** Prompt text shown above the play area ("Watch…", "Your turn"). */
@Composable
fun PhaseLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Weave.colors.textSecondary,
) {
    WeaveText(
        text,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = Weave.space.space3),
        style = Weave.type.titleSmall,
        color = color,
        textAlign = TextAlign.Center,
    )
}

/** A game round's result figure (hits, misses, false taps) shown on its own tinted tile. */
@Composable
fun GameStatTile(
    label: String,
    value: String,
    valueColor: Color,
    ground: Color,
    modifier: Modifier = Modifier,
) {
    WeaveSurface(
        modifier = modifier,
        shape = Weave.shapes.control,
        ground = ground,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Weave.space.space2, vertical = Weave.space.space3),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            WeaveText(value, style = Weave.type.title, color = valueColor, maxLines = 1)
            WeaveText(
                label,
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
    }
}

enum class TileState { IDLE, LIT, SELECTED, CORRECT, WRONG, MISSED }

@Composable
fun TileGrid(
    size: Int,
    stateOf: (Int) -> TileState,
    enabled: Boolean,
    onTap: (Int) -> Unit,
    modifier: Modifier = Modifier,
    litColor: Color? = null,
) {
    val gap = if (size >= 6) Weave.space.space1 else Weave.space.space2
    val lit = litColor ?: Weave.colors.paletteColor(2)
    val haptics = Weave.haptics
    Column(
        modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        verticalArrangement = Arrangement.spacedBy(gap),
    ) {
        for (r in 0 until size) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(gap)) {
                for (c in 0 until size) {
                    val idx = r * size + c
                    val state = stateOf(idx)
                    val target = when (state) {
                        TileState.IDLE -> Weave.colors.surfaceRaised
                        TileState.LIT -> lit
                        TileState.SELECTED -> Weave.colors.info
                        TileState.CORRECT -> Weave.colors.success
                        TileState.WRONG -> Weave.colors.danger
                        TileState.MISSED -> Weave.colors.warning.copy(alpha = 0.6f)
                    }
                    val cellModifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .semantics(mergeDescendants = true) { contentDescription = "Tile ${idx + 1}" }
                    if (enabled) {
                        WeaveSurface(
                            action = WeaveAction.Click(
                                onClick = {
                                    haptics.tick()
                                    onTap(idx)
                                },
                                label = "Tile ${idx + 1}",
                            ),
                            indication = WeaveIndication.PressScale,
                            shape = Weave.shapes.control,
                            ground = target,
                            modifier = cellModifier,
                        ) {}
                    } else {
                        WeaveSurface(
                            shape = Weave.shapes.control,
                            ground = target,
                            modifier = cellModifier,
                        ) {}
                    }
                }
            }
        }
    }
}

@Composable
fun TimerBar(progress: Float, modifier: Modifier = Modifier) {
    val color = when {
        progress > 0.5f -> Weave.colors.info
        progress > 0.25f -> Weave.colors.warning
        else -> Weave.colors.danger
    }
    WeaveProgressBar(
        progress = progress.coerceIn(0f, 1f),
        modifier = modifier.fillMaxWidth(),
        color = color,
    )
}
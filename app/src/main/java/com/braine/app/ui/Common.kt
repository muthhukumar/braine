package com.braine.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveText

/** An emoji on a soft rounded tile tinted with the game's skill colour. */
@Composable
fun EmojiTile(
    emoji: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = Weave.size.avatarMd,
    style: TextStyle? = null,
) {
    val fontScale = LocalDensity.current.fontScale
    val resolvedStyle = style ?: when {
        size >= Weave.size.avatarLg -> Weave.type.headline
        fontScale >= 1.6f -> Weave.type.caption
        fontScale >= 1.25f -> Weave.type.callout
        else -> Weave.type.title
    }
    WeaveSurface(
        modifier = modifier.size(size),
        shape = Weave.shapes.control,
        ground = tint.copy(alpha = 0.18f),
        contentAlignment = Alignment.Center,
    ) {
        WeaveText(emoji, style = resolvedStyle, maxLines = 1)
    }
}

fun formatScore(n: Long): String = when {
    n >= 1_000_000 -> String.format(java.util.Locale.getDefault(), "%.1fM", n / 1_000_000f)
    n >= 10_000 -> String.format(java.util.Locale.getDefault(), "%.1fk", n / 1000f)
    else -> n.toString()
}

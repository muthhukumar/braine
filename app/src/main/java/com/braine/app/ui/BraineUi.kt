package com.braine.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveText

/**
 * Braine's own small figures: training progress reads as compact tinted tiles and record cells
 * (streak, points, level) rather than a generic stat row.
 */
@Composable
fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = Weave.colors.accentText,
    ground: Color = Weave.colors.surfaceRaised,
) {
    WeaveSurface(
        modifier = modifier,
        shape = Weave.shapes.control,
        ground = ground,
        contentAlignment = Alignment.CenterStart,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Weave.space.space3, vertical = Weave.space.space3),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
            ) {
                if (icon != null) {
                    WeaveIcon(icon, contentDescription = null, tint = tint, size = Weave.size.iconSm)
                }
                WeaveText(label, style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
            Spacer(Modifier.height(Weave.space.space05))
            WeaveText(value, style = Weave.type.title, color = Weave.colors.text)
        }
    }
}

/** A labelled record value (current streak, best score, games played) for a card row. */
@Composable
fun RecordCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = Weave.colors.accentText,
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            if (icon != null) {
                WeaveIcon(icon, contentDescription = null, tint = tint, size = Weave.size.iconSm)
            }
            WeaveText(
                label,
                style = Weave.type.caption,
                color = Weave.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        Spacer(Modifier.height(Weave.space.space1))
        WeaveText(value, style = Weave.type.title, textAlign = TextAlign.Center)
    }
}
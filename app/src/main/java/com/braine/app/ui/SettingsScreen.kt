package com.braine.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.braine.app.data.Settings
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveDialog
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveSectionHeader
import com.muthukumar.weave.components.WeaveSlider
import com.muthukumar.weave.components.WeaveStepper
import com.muthukumar.weave.components.WeaveSwitch

@Composable
fun SettingsScreen(
    settings: Settings,
    versionName: String,
    onChange: ((Settings) -> Settings) -> Unit,
    onReminderToggle: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Weave.space.screenGutter)
            .padding(top = Weave.space.space2, bottom = Weave.space.space6),
    ) {
        WeaveSectionHeader("Training", topSpace = Weave.space.space0)
        WeaveGroup {
            item {
                WeaveListRow(
                    title = "Daily goal",
                    subtitle = "Games each day",
                    leading = { WeaveIconTile(Weave.icons.target) },
                    trailing = {
                        WeaveStepper(
                            value = settings.dailyGoal,
                            onValueChange = { v -> onChange { it.copy(dailyGoal = v) } },
                            range = 1..8,
                        )
                    },
                )
            }
            item {
                WeaveListRow(
                    title = "Vibration feedback",
                    subtitle = "Buzz on answers and controls",
                    leading = { WeaveIconTile(Weave.icons.sparkles) },
                    trailing = {
                        WeaveSwitch(
                            checked = settings.haptics,
                            onCheckedChange = { v -> onChange { it.copy(haptics = v) } },
                        )
                    },
                )
            }
        }

        WeaveSectionHeader("Reminder")
        WeaveGroup {
            item {
                WeaveListRow(
                    title = "Daily reminder",
                    subtitle = "A nudge if you miss a day",
                    leading = { WeaveIconTile(Weave.icons.bell) },
                    trailing = {
                        WeaveSwitch(
                            checked = settings.reminderEnabled,
                            onCheckedChange = onReminderToggle,
                        )
                    },
                )
            }
            animatedItem(settings.reminderEnabled, "reminder-time") {
                WeaveListRow(
                    title = "Remind me at",
                    value = formatHour(settings.reminderHour),
                    leading = { WeaveIconTile(Weave.icons.clock) },
                    control = {
                        WeaveSlider(
                            value = settings.reminderHour.toFloat(),
                            onValueChange = { v -> onChange { it.copy(reminderHour = v.toInt()) } },
                            valueRange = 6f..23f,
                            steps = 16,
                        )
                    },
                )
            }
        }

        WeaveSectionHeader("Data")
        WeaveGroup {
            item {
                WeaveListRow(
                    title = "Reset all progress",
                    subtitle = "Delete scores, levels and streak",
                    leading = { WeaveIconTile(Weave.icons.delete, tint = Weave.colors.danger) },
                    onClick = { confirmReset = true },
                )
            }
        }
        WeaveFootnote("All progress is stored only on this device.")
        WeaveFootnote(
            "Braine v$versionName",
            Modifier
                .fillMaxWidth()
                .padding(top = Weave.space.space6),
        )
    }

    WeaveDialog(
        visible = confirmReset,
        onDismiss = { confirmReset = false },
        title = "Reset all progress?",
        text = "This permanently deletes your scores, levels and streak. Your settings stay.",
        confirmText = "Reset",
        onConfirm = {
            confirmReset = false
            onReset()
        },
        dismissText = "Cancel",
        danger = true,
        icon = Weave.icons.warning,
    )
}

private fun formatHour(h: Int): String = when {
    h == 0 -> "12 AM"
    h < 12 -> "$h AM"
    h == 12 -> "12 PM"
    else -> "${h - 12} PM"
}
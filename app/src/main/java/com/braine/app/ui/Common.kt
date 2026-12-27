package com.braine.app.ui

import java.util.Locale

fun formatScore(n: Long): String = when {
    n >= 1_000_000 -> String.format(Locale.getDefault(), "%.1fM", n / 1_000_000f)
    n >= 10_000 -> String.format(Locale.getDefault(), "%.1fk", n / 1000f)
    else -> n.toString()
}

fun daysInARow(n: Int) = if (n == 1) "day in a row" else "days in a row"

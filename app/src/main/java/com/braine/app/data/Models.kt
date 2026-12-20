package com.braine.app.data

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.muthukumar.weave.Weave

enum class Skill(val label: String, val paletteIndex: Int) {
    WORKING_MEMORY("Working Memory", 2),
    SHORT_TERM("Short-term Memory", 1),
    VISUAL("Visual Memory", 0),
    ATTENTION("Attention", 4),
    PROCESSING("Processing", 3),
    LOGIC("Logic", 5),
}

/** The skill's categorical colour from the Braine theme's palette. */
@Composable
fun Skill.color(): Color = Weave.colors.paletteColor(paletteIndex)

enum class GameId(
    val title: String,
    val tagline: String,
    val howTo: String,
    val skill: Skill,
    val emoji: String,
) {
    N_BACK(
        "N-Back",
        "The gold standard working-memory drill",
        "Squares light up one at a time. Tap MATCH when the current square is in the same spot as the one N steps back. Level up to raise N and speed.",
        Skill.WORKING_MEMORY, "🔁",
    ),
    DIGIT_SPAN(
        "Digit Span",
        "Hold a string of numbers in mind",
        "Digits appear one by one. When they're gone, type them back in the same order. Each success adds a digit.",
        Skill.SHORT_TERM, "🔢",
    ),
    REVERSE_SPAN(
        "Reverse Span",
        "Hold it AND flip it",
        "Digits appear one by one. Type them back in REVERSE order. This trains manipulating information, not just storing it.",
        Skill.WORKING_MEMORY, "🔃",
    ),
    SEQUENCE(
        "Sequence",
        "Remember the path of lights",
        "Tiles flash in a sequence. Repeat the sequence by tapping the tiles in the same order. It gets longer and the grid grows.",
        Skill.VISUAL, "✨",
    ),
    PATTERN(
        "Pattern Grid",
        "Snapshot memory for layouts",
        "A pattern of tiles lights up briefly. Tap all the tiles that were lit. More tiles and bigger grids as you progress.",
        Skill.VISUAL, "🟪",
    ),
    WORD_RECALL(
        "Word Recall",
        "Remember lists — like groceries",
        "Words appear one after another. Then pick every word you saw from a mixed list. Lists grow longer as you improve.",
        Skill.SHORT_TERM, "📝",
    ),
    MENTAL_MATH(
        "Mental Math",
        "Process numbers in your head",
        "Solve each problem before time runs out. Later levels hide the problem after a moment — you must hold it in mind.",
        Skill.PROCESSING, "➗",
    ),
    STROOP(
        "Color Clash",
        "Focus and ignore distractions",
        "Tap the INK colour of the word, not what it says. At higher levels the rule switches — watch the instruction!",
        Skill.ATTENTION, "🎨",
    ),
    PAIRS(
        "Pairs",
        "Classic card-matching memory",
        "Flip two cards at a time to find matching pairs. Finish within the allowed misses. More pairs every level.",
        Skill.VISUAL, "🃏",
    ),
    BLIND_PATH(
        "Blind Path",
        "Walk the grid in your head",
        "Note the glowing start square. Arrows appear one at a time: move in your head without touching anything, then tap the square you'd end up on. Later the start square hides once the arrows begin.",
        Skill.WORKING_MEMORY, "🧭",
    ),
    TALLY(
        "Tally",
        "Keep several counts at once",
        "Shapes appear one at a time. Keep a running count of every kind, because you'll only be asked about one of them at the end. From level 4 some shapes leave again (−).",
        Skill.WORKING_MEMORY, "🧮",
    ),
    CODE_BREAKER(
        "Code Breaker",
        "Crack the secret colour code",
        "Guess the hidden colours. ● means a right colour in the right spot, ○ a right colour in the wrong spot. From level 5 older guesses get covered, so you have to remember their clues.",
        Skill.WORKING_MEMORY, "🔐",
    ),
    QUEENS(
        "Queens",
        "One crown per row, column and colour",
        "Place one 👑 in every row, every column and every colour region. Queens can't touch, not even diagonally. Tap once for ✕ (a note to yourself), twice for a queen, again to clear.",
        Skill.LOGIC, "👑",
    ),
    TANGO(
        "Tango",
        "Balance the suns and moons",
        "Fill every cell with ☀️ or 🌙. No more than two of the same side by side, and each row and column has as many suns as moons. = means the two cells match, × means they're opposite.",
        Skill.LOGIC, "☀️",
    ),
    ZIP(
        "Zip",
        "One line through every cell",
        "Drag from 1 to draw a single line that passes the numbers in order and fills every cell. It can't cross the amber walls. Drag back over the line to undo.",
        Skill.LOGIC, "➰",
    ),
    MINI_SUDOKU(
        "Mini Sudoku",
        "Sudoku, bite-sized",
        "Fill the grid so every row, column and box has each number exactly once. Starts at 4×4, then 6×6 with fewer clues as you level up.",
        Skill.LOGIC, "🧩",
    ),
}

enum class Difficulty(val label: String, val timeFactor: Float, val scoreMultiplier: Float, val blurb: String) {
    EASY("Easy", 1.35f, 1.0f, "More time to look and answer"),
    NORMAL("Normal", 1.0f, 1.5f, "Balanced challenge"),
    HARD("Hard", 0.7f, 2.0f, "Faster and less forgiving"),
}

data class SessionRecord(
    val game: GameId,
    val difficulty: Difficulty,
    val score: Int,
    val level: Int,
    val epochDay: Long,
    val timestamp: Long,
)

data class GameStats(
    val bestScore: Int = 0,
    val bestLevel: Int = 0,
    val plays: Int = 0,
)

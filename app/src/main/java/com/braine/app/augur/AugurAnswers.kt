package com.braine.app.augur

import com.braine.app.data.BrainState
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import java.time.LocalDate

/** Today's game as Augur shows it on the home screen. */
data class GameAnswer(
    val id: String,
    val title: String,
    val line: String,
    val played: Boolean,
)

/** What an incoming `play` extra should open. */
sealed interface PlayOpen {
    /** The game's intro, for a game that has never been played. */
    data class Intro(val game: GameId) : PlayOpen

    /** Straight into a session at [level] with [difficulty]. */
    data class Play(val game: GameId, val difficulty: Difficulty, val level: Int) : PlayOpen

    /** Do nothing: an unknown game, or a game is already being played. */
    data object None : PlayOpen
}

/** The choosing behind the Augur door and the `play` extra, with no Android types so it can be tested on the JVM. */
class AugurAnswers(
    private val today: () -> Long = { LocalDate.now().toEpochDay() },
) {
    /** Today's game: the first of the daily workout not played today, and whether any game was finished today. */
    fun game(state: BrainState): GameAnswer {
        val day = today()
        val sessions = state.sessionsOn(day)
        val playedToday = sessions.map { it.game }.toSet()
        val workout = state.dailyWorkout(day)
        val game = workout.firstOrNull { it !in playedToday } ?: workout.first()
        return GameAnswer(
            id = game.name,
            title = game.title,
            line = game.tagline,
            played = sessions.isNotEmpty(),
        )
    }

    /**
     * What a `play` extra naming [name] opens given the saved [state], whether a game is already [playing],
     * and the difficulty last used in the app ([lastDifficulty], null when that isn't remembered).
     */
    fun playOpen(name: String?, state: BrainState, playing: Boolean, lastDifficulty: Difficulty?): PlayOpen {
        val game = GameId.entries.firstOrNull { it.name == name } ?: return PlayOpen.None
        if (playing) return PlayOpen.None
        val stats = state.statsFor(game)
        if (stats.plays == 0) return PlayOpen.Intro(game)
        return PlayOpen.Play(game, lastDifficulty ?: Difficulty.NORMAL, level = (stats.bestLevel - 2).coerceAtLeast(1))
    }
}

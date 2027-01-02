package com.braine.app

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import android.widget.Toast
import com.braine.app.data.GameLogs
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.braine.app.augur.AugurAnswers
import com.braine.app.augur.PlayOpen
import com.braine.app.data.BrainRepository
import com.braine.app.data.BrainState
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.reminder.Reminder
import com.braine.app.table.LocalTick
import com.braine.app.table.Stage
import com.braine.app.ui.AllCardsScreen
import com.braine.app.ui.BoxScreen
import com.braine.app.ui.EndScreen
import com.braine.app.ui.HomeScreen
import com.braine.app.ui.PlayScreen
import com.braine.app.ui.RulesScreen
import kotlinx.coroutines.CancellationException

/** Everything the app can show. The table is always at the bottom of the stack. */
sealed interface Route : java.io.Serializable {
    data object Table : Route
    data object AllCards : Route
    data object Box : Route
    data class Rules(val game: GameId) : Route
    data class Play(val game: GameId, val difficulty: Difficulty, val startLevel: Int, val nonce: Long = System.nanoTime()) : Route
    data class End(
        val game: GameId, val difficulty: Difficulty, val score: Int, val level: Int, val accuracy: Float,
        val oldLevel: Int, val oldScore: Int,
    ) : Route
}

class MainActivity : ComponentActivity() {
    private var playRequest by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // The cloth is dark by day and by night, so the system's icons are always light.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        // A saved state means this is a recreation: only a request not yet consumed comes back, never the intent.
        playRequest = if (savedInstanceState == null) intent?.getStringExtra(EXTRA_PLAY)
        else savedInstanceState.getString(STATE_PLAY)
        setContent {
            BraineApp(playRequest, onPlayRequestHandled = { playRequest = null })
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        playRequest = intent.getStringExtra(EXTRA_PLAY) ?: return
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        playRequest?.let { outState.putString(STATE_PLAY, it) }
    }

    companion object {
        private const val EXTRA_PLAY = "play"
        private const val STATE_PLAY = "augur_play"
    }
}

@Composable
fun BraineApp(playRequest: String? = null, onPlayRequestHandled: () -> Unit = {}) {
    val context = LocalContext.current
    val repo = remember { BrainRepository.get(context) }
    val state by repo.state.collectAsStateWithLifecycle()
    val haptic = LocalHapticFeedback.current
    val buzz = state.settings.haptics
    val tick = remember(haptic, buzz) { { if (buzz) haptic.performHapticFeedback(HapticFeedbackType.VirtualKey) } }
    CompositionLocalProvider(LocalTick provides tick) {
        Stage { Screens(context, repo, state, playRequest, onPlayRequestHandled) }
    }
}

@Composable
private fun Screens(
    context: Context,
    repo: BrainRepository,
    state: BrainState,
    playRequest: String?,
    onPlayRequestHandled: () -> Unit,
) {
    val stack = rememberSaveable(saver = listSaver(save = { it.toList() }, restore = { it.toMutableStateList() })) {
        listOf<Route>(Route.Table).toMutableStateList()
    }
    val hand = rememberSaveable { mutableFloatStateOf(6f) }
    val logs = remember { GameLogs.get(context) }
    var savingLogs by remember { mutableStateOf(false) }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        repo.updateSettings { it.copy(reminderEnabled = granted) }
        Reminder.sync(context)
    }

    fun back() {
        if (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun backToTable() {
        while (stack.size > 1) stack.removeAt(stack.lastIndex)
    }

    fun replaceTop(route: Route) {
        stack[stack.lastIndex] = route
    }

    // A `play` extra from Augur is consumed once per intent; rotation and returning later don't replay it.
    LaunchedEffect(playRequest) {
        val name = playRequest ?: return@LaunchedEffect
        onPlayRequestHandled()
        val route = when (
            val open = AugurAnswers().playOpen(name, state, stack.last() is Route.Play, state.settings.difficulty)
        ) {
            PlayOpen.None -> return@LaunchedEffect
            is PlayOpen.Intro -> Route.Rules(open.game)
            is PlayOpen.Play -> Route.Play(open.game, open.difficulty, open.level)
        }
        backToTable()
        stack += route
    }

    // Swiping back pushes the page away under the finger. A game asks first instead.
    val away = remember { Animatable(0f) }
    PredictiveBackHandler(stack.size > 1 && stack.last() !is Route.Play) { progress ->
        try {
            progress.collect { away.snapTo(it.progress) }
            back()
            away.snapTo(0f)
        } catch (_: CancellationException) {
            away.snapTo(0f)
        }
    }

    AnimatedContent(
        stack.last(),
        Modifier.fillMaxSize().graphicsLayer {
            scaleX = 1f - 0.08f * away.value
            scaleY = scaleX
            alpha = 1f - 0.4f * away.value
        },
        transitionSpec = { fadeIn(tween(170, delayMillis = 60)) togetherWith fadeOut(tween(110)) },
        label = "screen",
    ) { route ->
        when (route) {
            Route.Table -> HomeScreen(
                state, hand,
                onOpen = { stack += Route.Rules(it) },
                onAllCards = { stack += Route.AllCards },
                onBox = { stack += Route.Box },
            )

            Route.AllCards -> AllCardsScreen(state, onOpen = { stack += Route.Rules(it) }, onBack = ::back)

            Route.Box -> BoxScreen(
                settings = state.settings,
                versionName = versionName,
                onChange = { change ->
                    repo.updateSettings(change)
                    Reminder.sync(context)
                },
                onReminder = { on ->
                    if (on && Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else {
                        repo.updateSettings { it.copy(reminderEnabled = on) }
                        Reminder.sync(context)
                    }
                },
                onStartOver = {
                    repo.resetProgress()
                    logs.clear()
                },
                onBack = ::back,
                logsBusy = savingLogs,
                onSaveLogs = {
                    if (!savingLogs) {
                        savingLogs = true
                        logs.export { uri ->
                            savingLogs = false
                            if (uri != null) context.startActivity(logs.shareIntent(uri))
                            else Toast.makeText(context, "Could not save the game logs", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )

            is Route.Rules -> RulesScreen(
                game = route.game,
                stats = state.statsFor(route.game),
                stake = state.settings.difficulty,
                onStake = { d -> repo.updateSettings { it.copy(difficulty = d) } },
                onDeal = { level -> replaceTop(Route.Play(route.game, state.settings.difficulty, level)) },
                onBack = ::back,
            )

            is Route.Play -> PlayScreen(
                game = route.game,
                difficulty = route.difficulty,
                startLevel = route.startLevel,
                best = state.statsFor(route.game).bestLevel,
                haptics = state.settings.haptics,
                onFinished = { score, level, accuracy ->
                    val old = state.statsFor(route.game)
                    repo.recordSession(route.game, route.difficulty, score, level)
                    replaceTop(Route.End(route.game, route.difficulty, score, level, accuracy, old.bestLevel, old.bestScore))
                },
                onAbandon = ::backToTable,
            )

            is Route.End -> EndScreen(
                game = route.game,
                score = route.score,
                level = route.level,
                accuracy = route.accuracy,
                oldLevel = route.oldLevel,
                oldScore = route.oldScore,
                state = state,
                onAgain = {
                    replaceTop(Route.Play(route.game, route.difficulty, state.statsFor(route.game).resumeLevel))
                },
                onTable = ::backToTable,
            )
        }
    }
}

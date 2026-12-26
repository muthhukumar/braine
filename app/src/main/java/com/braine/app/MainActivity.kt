package com.braine.app

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.braine.app.augur.AugurAnswers
import com.braine.app.augur.PlayOpen
import com.braine.app.data.BrainRepository
import com.braine.app.data.BrainState
import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.reminder.Reminder
import com.braine.app.ui.GameIntroScreen
import com.braine.app.ui.HomeScreen
import com.braine.app.ui.PlayScreen
import com.braine.app.ui.ResultScreen
import com.braine.app.ui.SettingsScreen
import com.braine.app.ui.StatsScreen
import com.braine.app.ui.greeting
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.WeaveNavBar
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveTabScreens
import com.muthukumar.weave.components.WeaveTopBar
import com.muthukumar.weave.components.rememberWeaveScreensState
import com.muthukumar.weave.components.WeaveScreens
import com.muthukumar.weave.theme.braine.BraineTheme

/** Everything the app can show; the stack keeps tabs at the root and pushes one task on top. */
sealed interface BraineRoute : java.io.Serializable {
    data object Tabs : BraineRoute
    data class Intro(val game: GameId) : BraineRoute
    data class Play(val game: GameId, val difficulty: Difficulty, val startLevel: Int, val nonce: Long = System.nanoTime()) : BraineRoute
    data class Result(
        val game: GameId, val difficulty: Difficulty, val startLevel: Int,
        val score: Int, val level: Int, val accuracy: Float, val newBest: Boolean,
    ) : BraineRoute
}

enum class Tab { HOME, STATS, SETTINGS }

class MainActivity : ComponentActivity() {
    private var playRequest by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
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
        offerPlay(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        playRequest?.let { outState.putString(STATE_PLAY, it) }
    }

    private fun offerPlay(intent: Intent?) {
        val game = intent?.getStringExtra(EXTRA_PLAY) ?: return
        playRequest = game
    }

    companion object {
        private const val EXTRA_PLAY = "play"
        private const val STATE_PLAY = "augur_play"
    }
}

@Composable
private fun SystemBarsFollowMode() {
    val dark = Weave.mode.isDark
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(dark) {
        val window = (view.context as? Activity)?.window
        window?.let { WindowCompat.getInsetsController(it, view) }?.apply {
            isAppearanceLightStatusBars = !dark
            isAppearanceLightNavigationBars = !dark
        }
        onDispose {}
    }
}

@Composable
fun BraineApp(playRequest: String? = null, onPlayRequestHandled: () -> Unit = {}) {
    val context = LocalContext.current
    val repo = remember { BrainRepository.get(context) }
    val state by repo.state.collectAsStateWithLifecycle()
    BraineTheme(hapticsEnabled = state.settings.haptics) {
        SystemBarsFollowMode()
        BraineContent(context, repo, state, playRequest, onPlayRequestHandled)
    }
}

@Composable
private fun BraineContent(
    context: Context,
    repo: BrainRepository,
    state: BrainState,
    playRequest: String?,
    onPlayRequestHandled: () -> Unit,
) {
    val screens = rememberWeaveScreensState<BraineRoute>(BraineRoute.Tabs)
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var difficulty by rememberSaveable { mutableStateOf(state.settings.difficulty) }
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    }

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        repo.updateSettings { it.copy(reminderEnabled = granted) }
        Reminder.sync(context)
    }

    fun replaceTop(route: BraineRoute) {
        screens.pop()
        screens.push(route)
    }

    fun openFromTabs(route: BraineRoute) {
        if (screens.current != BraineRoute.Tabs) screens.reset(BraineRoute.Tabs)
        screens.push(route)
    }

    // A `play` extra from Augur is consumed once per intent; rotation and returning later don't replay it.
    LaunchedEffect(playRequest) {
        val name = playRequest ?: return@LaunchedEffect
        onPlayRequestHandled()
        val open = AugurAnswers().playOpen(
            name = name,
            state = state,
            playing = screens.current is BraineRoute.Play,
            lastDifficulty = state.settings.difficulty,
        )
        when (open) {
            PlayOpen.None -> Unit
            is PlayOpen.Intro -> openFromTabs(BraineRoute.Intro(open.game))
            is PlayOpen.Play -> openFromTabs(BraineRoute.Play(open.game, open.difficulty, open.level))
        }
    }

    WeaveScreens(screens) { route ->
        when (route) {
            BraineRoute.Tabs -> WeaveScaffold(
                topBar = {
                    // One top bar instance across tabs: the title and one-line subtitle keep the bar the
                    // same height on every tab, so switching tabs never shifts or re-lays out the page.
                    val title = when (tab) {
                        Tab.HOME -> "Braine"
                        Tab.STATS -> "Progress"
                        Tab.SETTINGS -> "Settings"
                    }
                    val subtitle = when (tab) {
                        Tab.HOME -> greeting()
                        Tab.STATS -> "Training at a glance"
                        Tab.SETTINGS -> "App preferences"
                    }
                    WeaveTopBar(title, subtitle = subtitle, largeTitle = true)
                },
                bottomBar = {
                    WeaveNavBar(
                        items = listOf(
                            WeaveNavItem(Tab.HOME, "Train", Weave.icons.sparkles),
                            WeaveNavItem(Tab.STATS, "Progress", Weave.icons.chartBar),
                            WeaveNavItem(Tab.SETTINGS, "Settings", Weave.icons.settings),
                        ),
                        selected = tab,
                        onSelect = { tab = it },
                    )
                },
            ) {
                WeaveTabScreens(tab) { selectedTab ->
                    when (selectedTab) {
                        Tab.HOME -> HomeScreen(state, onOpenGame = { screens.push(BraineRoute.Intro(it)) })
                        Tab.STATS -> StatsScreen(state)
                        Tab.SETTINGS -> SettingsScreen(
                            settings = state.settings,
                            versionName = versionName,
                            onChange = { f -> repo.updateSettings(f); Reminder.sync(context) },
                            onReminderToggle = { on ->
                                if (on && Build.VERSION.SDK_INT >= 33) {
                                    notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    repo.updateSettings { it.copy(reminderEnabled = on) }
                                    Reminder.sync(context)
                                }
                            },
                            onReset = { repo.resetProgress() },
                        )
                    }
                }
            }

            is BraineRoute.Intro -> GameIntroScreen(
                game = route.game,
                state = state,
                difficulty = difficulty,
                onDifficulty = { difficulty = it },
                onStart = { lvl ->
                    if (state.settings.difficulty != difficulty) {
                        repo.updateSettings { it.copy(difficulty = difficulty) }
                    }
                    replaceTop(BraineRoute.Play(route.game, difficulty, lvl))
                },
                onBack = { screens.pop() },
            )

            is BraineRoute.Play -> PlayScreen(
                game = route.game,
                difficulty = route.difficulty,
                startLevel = route.startLevel,
                haptics = state.settings.haptics,
                onFinished = { score, level, acc ->
                    val best = repo.recordSession(route.game, route.difficulty, score, level)
                    replaceTop(
                        BraineRoute.Result(route.game, route.difficulty, route.startLevel, score, level, acc, best)
                    )
                },
                onAbandon = { screens.pop() },
            )

            is BraineRoute.Result -> ResultScreen(
                game = route.game,
                score = route.score,
                level = route.level,
                accuracy = route.accuracy,
                newBest = route.newBest,
                state = state,
                onPlayAgain = { replaceTop(BraineRoute.Play(route.game, route.difficulty, route.startLevel)) },
                onHome = { screens.pop() },
            )
        }
    }
}

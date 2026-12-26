package com.braine.app.augur

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import com.braine.app.data.BrainRepository
import com.braine.app.data.BrainState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.LocalDate
import java.time.ZoneId

/**
 * The door Augur uses: one content provider behind [PERMISSION], with everything going through [call].
 * The answers themselves are chosen by [AugurAnswers]; this only waits for the saved state and makes Bundles.
 */
class AugurDoor : ContentProvider() {
    override fun onCreate(): Boolean {
        // Cheap on the main thread: watch() only launches; the repository reads prefs on a worker.
        context?.let { watch(it) }
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle? {
        // Android checks the provider permission for the usual four verbs, but not for call().
        if (context?.checkCallingPermission(PERMISSION) != PackageManager.PERMISSION_GRANTED) return notReady()
        return try {
            when (method) {
                "game" -> {
                    val state = state() ?: return notReady()
                    gameBundle(AugurAnswers().game(state))
                }
                else -> null
            }
        } catch (e: Exception) {
            notReady()
        }
    }

    /** The saved state, fetched off the main thread and waited for at most four seconds. */
    private fun state(): BrainState? {
        val app = context?.applicationContext ?: return null
        return runCatching {
            runBlocking {
                withTimeoutOrNull(4_000L) {
                    withContext(Dispatchers.IO) { BrainRepository.get(app).state.value }
                }
            }
        }.getOrNull()
    }

    private fun gameBundle(answer: GameAnswer): Bundle = Bundle().apply {
        putBoolean("ready", true)
        putString("id", answer.id)
        putString("title", answer.title)
        putString("line", answer.line)
        putBoolean("played", answer.played)
    }

    private fun notReady(): Bundle = Bundle().apply { putBoolean("ready", false) }

    companion object {
        const val PERMISSION = "com.braine.app.permission.AUGUR"
        private const val AUTHORITY = "com.braine.app.augur"
        private val GAME: Uri = Uri.parse("content://$AUTHORITY/game")
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        /** Tells watchers when today's game answer changes; runs in the process scope for as long as Braine runs. */
        private fun watch(context: Context) {
            scope.launch {
                val app = context.applicationContext
                val resolver = app.contentResolver
                val answers = AugurAnswers()
                var last: GameAnswer? = null
                var published = false
                combine(BrainRepository.get(app).state, dayTicks()) { state, _ -> answers.game(state) }
                    .collect { answer ->
                        if (published && answer != last) runCatching { resolver.notifyChange(GAME, null) }
                        last = answer
                        published = true
                    }
            }
        }

        /** Emits now and at each midnight rollover, so `played` and the workout change even with no new session. */
        private fun dayTicks(): Flow<Unit> = flow {
            while (true) {
                emit(Unit)
                val now = System.currentTimeMillis()
                val zone = ZoneId.systemDefault()
                val next = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                delay((next - now).coerceAtLeast(1_000L))
            }
        }
    }
}

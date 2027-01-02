package com.braine.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

/** App wiring for the local game log: no-backup storage, export to a shareable file. */
class GameLogs private constructor(context: Context) {
    private val app = context.applicationContext
    val store = GameLogStore(File(app.noBackupFilesDir, "game-logs"))
    val versionName: String = runCatching {
        app.packageManager.getPackageInfo(app.packageName, 0).versionName
    }.getOrNull().orEmpty()

    /** Writes a copy of the current log to one cache file and hands back a shareable URI on the main thread. */
    fun export(onDone: (Uri?) -> Unit) {
        val out = File(File(app.cacheDir, "logs"), "braine-logs.jsonl")
        store.exportTo(out) { ok ->
            if (!ok) {
                android.os.Handler(android.os.Looper.getMainLooper()).post { onDone(null) }
                return@exportTo
            }
            val uri = runCatching {
                FileProvider.getUriForFile(app, app.packageName + ".logs", out)
            }.getOrNull()
            android.os.Handler(android.os.Looper.getMainLooper()).post { onDone(uri) }
        }
    }

    fun shareIntent(uri: Uri): Intent {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Save game logs")
    }

    fun clear(onDone: (() -> Unit)? = null) {
        store.clear {
            try {
                File(app.cacheDir, "logs").listFiles()?.forEach { it.delete() }
            } catch (_: Throwable) {
            }
            if (onDone != null) android.os.Handler(android.os.Looper.getMainLooper()).post(onDone)
        }
    }

    companion object {
        @Volatile private var instance: GameLogs? = null
        fun get(context: Context): GameLogs =
            instance ?: synchronized(this) { instance ?: GameLogs(context).also { instance = it } }
    }
}

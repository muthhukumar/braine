package com.braine.app.data

import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit

/** One line of the local game log. Fields are simple JSON values. */
data class LogEvent(
    val sid: String,
    val ts: Long,
    val t: Long,
    val game: String,
    val diff: String,
    val ev: String,
    val fields: Map<String, Any?> = emptyMap(),
    val v: Int = 1,
)

/** Where finished events go. The [com.braine.app.data.GameLogStore] writes them off the main thread. */
fun interface LogSink {
    fun accept(event: LogEvent)
}

/** Minimal JSON writer, kept pure so it can be tested on the JVM and run for every event. */
object LogJson {
    fun encode(event: LogEvent): String {
        val root = LinkedHashMap<String, Any?>()
        root["v"] = event.v
        root["sid"] = event.sid
        root["ts"] = event.ts
        root["t"] = event.t
        root["game"] = event.game
        root["diff"] = event.diff
        root["ev"] = event.ev
        event.fields.forEach { (k, value) -> if (k !in root) root[k] = value }
        return value(root)
    }

    fun value(value: Any?): String = when (value) {
        null -> "null"
        is Boolean -> value.toString()
        is Int, is Long -> value.toString()
        is Float -> if (value.isFinite()) value.toString() else "null"
        is Double -> if (value.isFinite()) value.toString() else "null"
        is Number -> value.toString()
        is String -> string(value)
        is CharSequence -> string(value.toString())
        is Iterable<*> -> value.joinToString(",", "[", "]") { this.value(it) }
        is Array<*> -> value.joinToString(",", "[", "]") { this.value(it) }
        is Map<*, *> -> value.entries.joinToString(",", "{", "}") { (k, v) -> string(k.toString()) + ":" + this.value(v) }
        else -> string(value.toString())
    }

    private fun string(s: String): String = buildString(s.length + 8) {
        append('"')
        for (c in s) {
            when (c) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (c < ' ') append("\\u" + c.code.toString(16).padStart(4, '0')) else append(c)
            }
        }
        append('"')
    }
}

/**
 * Appends events to a JSONL file off the main thread, rotating at [maxBytes] so the log stays
 * small. Writes are bounded: if storage falls behind, the oldest queued events are dropped rather
 * than blocking a game. A partial trailing line from a killed process is closed with a newline so
 * the next record stays readable.
 */
class GameLogStore(
    private val dir: File,
    private val maxBytes: Long = 2L * 1024 * 1024,
    maxQueue: Int = 2048,
    private val post: (() -> Unit) -> Unit = { it() },
) : LogSink {
    private val currentFile = File(dir, CURRENT)
    private val backupFile = File(dir, BACKUP)
    private val executor: ExecutorService = ThreadPoolExecutor(
        1, 1, 0L, TimeUnit.MILLISECONDS, ArrayBlockingQueue(maxQueue),
        object : ThreadFactory {
            override fun newThread(r: Runnable): Thread = Thread(r, "braine-log").apply { isDaemon = true }
        },
        ThreadPoolExecutor.DiscardOldestPolicy(),
    )

    override fun accept(event: LogEvent) {
        val line = try {
            LogJson.encode(event)
        } catch (_: Throwable) {
            return
        }
        try {
            executor.execute {
                try {
                    append(line)
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    private fun append(line: String) {
        if (!dir.exists()) dir.mkdirs()
        val bytes = (line + "\n").toByteArray(Charsets.UTF_8)
        if (currentFile.exists() && currentFile.length() + bytes.size > maxBytes) rotate()
        val partial = currentFile.exists() && currentFile.length() > 0 && !endsWithNewline()
        FileOutputStream(currentFile, true).use { out ->
            if (partial) out.write('\n'.code)
            out.write(bytes)
        }
    }

    private fun endsWithNewline(): Boolean = RandomAccessFile(currentFile, "r").use { file ->
        file.seek(file.length() - 1)
        file.read() == '\n'.code
    }

    private fun rotate() {
        if (!currentFile.exists()) return
        if (backupFile.exists()) backupFile.delete()
        if (currentFile.renameTo(backupFile)) return
        // Some file systems refuse a rename across the same folder; copy and truncate instead.
        try {
            backupFile.writeText(currentFile.readText(Charsets.UTF_8), Charsets.UTF_8)
            currentFile.writeText("", Charsets.UTF_8)
        } catch (_: Throwable) {
        }
    }

    /** Complete records in order (older backup first, then current). A crashed partial line is left out. */
    fun readAll(): String = buildString {
        for (file in listOf(backupFile, currentFile)) {
            if (!file.exists()) continue
            val text = try {
                file.readText(Charsets.UTF_8)
            } catch (_: Throwable) {
                ""
            }
            for (line in text.split('\n')) {
                if (line.length >= 2 && line.startsWith("{") && line.endsWith("}")) append(line).append('\n')
            }
        }
    }

    fun clear(onDone: (() -> Unit)? = null) {
        try {
            executor.execute {
                try {
                    currentFile.delete()
                    backupFile.delete()
                } catch (_: Throwable) {
                }
                if (onDone != null) post(onDone)
            }
        } catch (_: Throwable) {
            if (onDone != null) post(onDone)
        }
    }

    fun exportTo(out: File, onDone: (Boolean) -> Unit) {
        try {
            executor.execute {
                val ok = try {
                    out.parentFile?.mkdirs()
                    out.writeText(readAll(), Charsets.UTF_8)
                    true
                } catch (_: Throwable) {
                    false
                }
                post { onDone(ok) }
            }
        } catch (_: Throwable) {
            post { onDone(false) }
        }
    }

    /** Waits for queued writes to finish. For tests and orderly shutdown. */
    fun flush() {
        try {
            executor.submit {}.get()
        } catch (_: Throwable) {
        }
    }

    fun close() {
        executor.shutdown()
    }

    companion object {
        private const val CURRENT = "game-log.jsonl"
        private const val BACKUP = "game-log.1.jsonl"
    }
}

/** Builds the per-session events that identify a game and when they happened. */
class SessionLog(
    val sessionId: String,
    val game: GameId,
    val difficulty: Difficulty,
    val startedAt: Long,
    val sink: LogSink?,
    private val wallClock: () -> Long = { System.currentTimeMillis() },
) {
    private var startMono = 0L
    private var pausedAt = 0L
    private var pausedTotal = 0L
    private var endedAt: Long? = null
    private var paused = false

    fun start(monoNow: Long) {
        startMono = monoNow
    }

    fun activeNow(monoNow: Long): Long = (monoNow - startMono - pausedTotal - (if (paused) monoNow - pausedAt else 0L)).coerceAtLeast(0L)

    fun setPaused(value: Boolean, monoNow: Long): Boolean {
        if (value == paused) return false
        if (value) {
            paused = true
            pausedAt = monoNow
        } else {
            pausedTotal += (monoNow - pausedAt).coerceAtLeast(0L)
            paused = false
        }
        return true
    }

    fun pauseSpanMs(monoNow: Long): Long = pausedTotal + if (paused) (monoNow - pausedAt).coerceAtLeast(0L) else 0L

    fun markEnded(monoNow: Long) {
        if (endedAt == null) endedAt = activeNow(monoNow)
    }

    fun durationMs(monoNow: Long): Long = endedAt ?: activeNow(monoNow)

    fun emit(type: String, fields: Map<String, Any?>, level: Int, monoNow: Long) {
        val target = sink ?: return
        val all = LinkedHashMap<String, Any?>()
        all["lvl"] = level
        all.putAll(fields)
        try {
            target.accept(
                LogEvent(
                    sid = sessionId,
                    ts = wallClock(),
                    t = activeNow(monoNow),
                    game = game.name,
                    diff = difficulty.name,
                    ev = type,
                    fields = all,
                ),
            )
        } catch (_: Throwable) {
        }
    }
}

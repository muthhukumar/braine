package com.braine.app

import com.braine.app.data.Difficulty
import com.braine.app.data.GameId
import com.braine.app.data.GameLogStore
import com.braine.app.data.LogEvent
import com.braine.app.data.LogJson
import com.braine.app.data.LogSink
import com.braine.app.games.GameSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class LogTest {
    private fun tempDir(): File = Files.createTempDirectory("braine-log").toFile().apply { deleteOnExit() }

    @Test fun jsonEscapesStringsAndKeepsNumbersFinite() {
        val line = LogJson.encode(
            LogEvent(
                sid = "s1", ts = 10, t = 5, game = "N_BACK", diff = "NORMAL", ev = "trial",
                fields = mapOf(
                    "text" to "a\"b\\c\n\u0001é",
                    "junk" to Double.NaN, "list" to listOf(1, true, null, "x"),
                    "map" to mapOf("k" to 2L), "ev" to "cannot replace the event name",
                ),
            ),
        )
        assertTrue(line.contains("\"text\":\"a\\\"b\\\\c\\n\\u0001é\""))
        assertTrue(line.contains("\"junk\":null"))
        assertTrue(line.contains("\"list\":[1,true,null,\"x\"]"))
        assertTrue(line.contains("\"ev\":\"trial\""))
        assertFalse(line.contains("cannot replace"))
        assertFalse(line.contains('\n'))
    }

    @Test fun storeAppendsRotatesRecoversPartialLineAndExports() {
        val dir = tempDir()
        val store = GameLogStore(dir, maxBytes = 400, maxQueue = 16)
        fun event(i: Int) = LogEvent("s", i.toLong(), i.toLong(), "STROOP", "NORMAL", "clash_answer", mapOf("i" to i, "pad" to "x".repeat(20)))
        store.accept(event(1))
        store.accept(event(2))
        store.flush()
        val plain = File(dir, "game-log.jsonl")
        assertTrue(plain.exists())
        assertTrue(plain.readText().lines().filter { it.isNotBlank() }.size == 2)
        repeat(12) { store.accept(event(it + 3)) }
        store.flush()
        assertTrue(File(dir, "game-log.1.jsonl").exists())
        assertTrue(plain.length() <= 400)
        // A process killed mid-line leaves a trailing partial line; the next write must not glue to it.
        plain.writeText("{\"v\":1,\"broken\":")
        store.accept(event(99))
        store.flush()
        val lines = plain.readText().split('\n').filter { it.isNotEmpty() }
        assertTrue(lines.first().startsWith("{\"v\":1,\"broken\":"))
        assertTrue(lines.last().startsWith("{\"v\":1,\"sid\":\"s\""))
        val out = File(dir, "out.jsonl")
        var exported: Boolean? = null
        store.exportTo(out) { exported = it }
        store.flush()
        assertEquals(true, exported)
        assertTrue(out.readText().contains("\"ev\":\"clash_answer\""))
        var cleared = false
        store.clear { cleared = true }
        store.flush()
        assertTrue(cleared)
        assertFalse(plain.exists())
        store.close()
    }

    @Test fun gameSessionLogsWithoutChangingPlay() {
        val events = mutableListOf<LogEvent>()
        var now = 1_000L
        val logged = GameSession(
            GameId.STROOP, Difficulty.NORMAL, 1, sink = { events += it },
            sessionId = "fixed", clock = { now }, wallClock = { 500L },
        )
        val plain = GameSession(GameId.STROOP, Difficulty.NORMAL, 1, sessionId = "plain", clock = { now }, wallClock = { 500L })
        logged.paused = true
        now = 1_500L
        logged.paused = false
        now = 1_800L
        assertEquals(300L, logged.activeNow())
        logged.success(points = 10, advanceAfter = 2)
        logged.fail(1500L)
        plain.success(points = 10, advanceAfter = 2)
        plain.fail(1500L)
        assertEquals(plain.score, logged.score)
        assertEquals(plain.lives, logged.lives)
        assertEquals(plain.level, logged.level)
        assertEquals(plain.attempts, logged.attempts)
        assertEquals(plain.highestLevel, logged.highestLevel)
        val names = events.map { it.ev }
        assertTrue(names.containsAll(listOf("pause", "resume", "round_pass", "round_fail")))
        val resume = events.first { it.ev == "resume" }
        assertEquals(0L, resume.t)
        assertTrue(events.all { it.sid == "fixed" && it.game == "STROOP" && it.diff == "NORMAL" })
        // A second quit after the game is already over is ignored.
        val before = events.size
        logged.quit()
        logged.quit()
        assertEquals(before + 1, events.size)
    }

    @Test fun stoppingWhileLookingAtTheLastBoardStillMovesOn() {
        val events = mutableListOf<LogEvent>()
        val s = GameSession(GameId.QUEENS, Difficulty.NORMAL, 1, sink = { events += it }, sessionId = "q", clock = { 10L })
        s.fail(0)
        s.fail(0)
        s.looking = true
        s.fail(0)
        assertTrue(s.isOver)
        s.quit()
        assertFalse(s.looking)
        assertTrue(s.quitRequested)
        assertEquals(1, events.count { it.ev == "quit" })
    }

    @Test fun exportDropsAPartialRotatedFileAndKeepsCompleteLines() {
        val dir = tempDir()
        val store = GameLogStore(dir, maxBytes = 200, maxQueue = 16)
        fun event(i: Int, pad: Int = 20) = LogEvent("s", i.toLong(), i.toLong(), "STROOP", "NORMAL", "clash_answer", mapOf("i" to i, "pad" to "x".repeat(pad)))
        val plain = File(dir, "game-log.jsonl")
        plain.writeText("{\"v\":1,\"broken\":")
        // This event is large enough to rotate the partial file into the backup slot.
        store.accept(event(2, pad = 200))
        store.flush()
        assertTrue(File(dir, "game-log.1.jsonl").exists())
        val out = File(dir, "out.jsonl")
        var ok: Boolean? = null
        store.exportTo(out) { ok = it }
        store.flush()
        assertEquals(true, ok)
        val lines = out.readText().split('\n').filter { it.isNotEmpty() }
        assertEquals(1, lines.size)
        assertTrue(lines[0].startsWith("{\"v\":1,\"sid\":\"s\"") && lines[0].endsWith("}"))
        store.close()
    }

    @Test fun aFailingSinkNeverBreaksTheGame() {
        val bomb = LogSink { throw IllegalStateException("disk full") }
        val s = GameSession(GameId.DIGIT_SPAN, Difficulty.NORMAL, 1, sink = bomb, clock = { 0L })
        s.event("anything", mapOf("a" to 1))
        s.success()
        s.fail(500)
        assertTrue(s.score > 0)
        assertEquals(2, s.attempts)
        assertEquals(2, s.lives)
        s.quit()
        assertTrue(s.isOver)
    }
}

package com.braine.app.ascend

import com.braine.app.data.SessionRecord

/** One thing that was done. [key] never changes, so that telling it twice counts once; [facts] say what it was, not what it is worth. */
data class Done(val key: String, val kind: String, val at: Long, val facts: Map<String, Any>)

/** What [AscendDoor] tells: every round played since a moment. */
object AscendAnswers {
    fun since(sessions: List<SessionRecord>, since: Long): List<Done> = sessions.filter { it.timestamp >= since }.map {
        Done("round:${it.timestamp}", "round", it.timestamp, mapOf("title" to it.game.title, "level" to it.level))
    }
}

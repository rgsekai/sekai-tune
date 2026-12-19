package moe.rgsekai.sekaitune.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PollCheckerTest {
    @Test
    fun `parsePollResponse returns active non-expired poll`() {
        val json = """
            {
              "poll": {
                "id": "poll-1",
                "enabled": true,
                "title": "Feature Poll",
                "question": "Which feature next?",
                "options": ["Lyrics Sync", "Equalizer", "Sleep Timer"],
                "createdAt": 1000,
                "expiresAt": 5000
              },
              "counts": [4, 2, 1],
              "totalVotes": 7
            }
        """.trimIndent()

        val poll = PollChecker.parsePollResponse(json, nowMs = 2000L)
        assertNotNull(poll)
        assertEquals("poll-1", poll?.id)
        assertEquals("Feature Poll", poll?.title)
        assertEquals(listOf("Lyrics Sync", "Equalizer", "Sleep Timer"), poll?.options)
        assertEquals(listOf(4, 2, 1), poll?.counts)
        assertEquals(7, poll?.totalVotes)
    }

    @Test
    fun `parsePollResponse returns null when expired or under 2 options`() {
        val expiredJson = """
            {
              "poll": {
                "id": "poll-1",
                "enabled": true,
                "question": "Q?",
                "options": ["A", "B"],
                "expiresAt": 2000
              }
            }
        """.trimIndent()
        assertNull(PollChecker.parsePollResponse(expiredJson, nowMs = 2000L))

        val singleOptJson = """
            {
              "poll": {
                "id": "poll-1",
                "enabled": true,
                "question": "Q?",
                "options": ["Only One"]
              }
            }
        """.trimIndent()
        assertNull(PollChecker.parsePollResponse(singleOptJson, nowMs = 1000L))
    }
}

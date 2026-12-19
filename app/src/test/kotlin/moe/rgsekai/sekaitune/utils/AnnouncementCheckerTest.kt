package moe.rgsekai.sekaitune.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AnnouncementCheckerTest {
    @Test
    fun `parseAnnouncement returns active non-expired announcement`() {
        val now = 1_000_000L
        val json = """
            {
              "id": "msg-1",
              "enabled": true,
              "title": "Notice",
              "message": "Playback is fixed!",
              "dismissText": "Got it",
              "actionText": "Changelog",
              "actionUrl": "https://sekaitune.vercel.app",
              "createdAt": 900000,
              "expiresAt": 2000000
            }
        """.trimIndent()

        val result = AnnouncementChecker.parseAnnouncement(json, nowMs = now)
        assertNotNull(result)
        assertEquals("msg-1", result?.id)
        assertEquals("Notice", result?.title)
        assertEquals("Playback is fixed!", result?.message)
        assertEquals("Got it", result?.dismissText)
        assertEquals("Changelog", result?.actionText)
        assertEquals("https://sekaitune.vercel.app", result?.actionUrl)
    }

    @Test
    fun `parseAnnouncement returns null when expired`() {
        val now = 2_000_000L
        val json = """
            {
              "id": "msg-1",
              "enabled": true,
              "title": "Notice",
              "message": "Old notice",
              "expiresAt": 2000000
            }
        """.trimIndent()

        assertNull(AnnouncementChecker.parseAnnouncement(json, nowMs = now))
    }

    @Test
    fun `parseAnnouncement returns null when disabled or blank`() {
        assertNull(
            AnnouncementChecker.parseAnnouncement(
                """{"id":"msg-1","enabled":false,"message":"Hidden"}""",
                nowMs = 1000L,
            ),
        )
        assertNull(
            AnnouncementChecker.parseAnnouncement(
                """{"id":"","enabled":true,"message":"No id"}""",
                nowMs = 1000L,
            ),
        )
        assertNull(
            AnnouncementChecker.parseAnnouncement(
                """{"id":"msg-1","enabled":true,"message":""}""",
                nowMs = 1000L,
            ),
        )
    }
}

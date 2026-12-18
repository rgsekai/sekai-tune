/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.github

import org.junit.Assert.assertEquals
import org.junit.Test

class GitHubNowPlayingClientTest {

    @Test
    fun `normalizeBaseUrl accepts http and https and trims trailing slashes`() {
        assertEquals(
            "https://my-relay.onrender.com",
            GitHubNowPlayingClient.normalizeBaseUrl("  https://my-relay.onrender.com///  "),
        )
        assertEquals(
            "http://localhost:3000",
            GitHubNowPlayingClient.normalizeBaseUrl("http://localhost:3000/"),
        )
    }

    @Test
    fun `normalizeBaseUrl rejects invalid schemes`() {
        assertEquals("", GitHubNowPlayingClient.normalizeBaseUrl("ftp://example.com"))
        assertEquals("", GitHubNowPlayingClient.normalizeBaseUrl("my-relay.onrender.com"))
        assertEquals("", GitHubNowPlayingClient.normalizeBaseUrl("   "))
    }
}

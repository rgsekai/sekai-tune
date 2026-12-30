/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.discord

import android.content.Context
import android.os.Build
import android.util.Base64
import android.webkit.WebSettings
import org.json.JSONObject
import java.util.Locale

/**
 * Browser fingerprint matching the in-app WebView session used to sign in on discord.com.
 */
object SuperProperties {
    private const val CLIENT_BUILD_NUMBER = 352675
    const val OS = "Android"
    const val BROWSER = "Android Chrome"

    private lateinit var appContext: Context

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    val userAgent: String by lazy {
        val raw = if (::appContext.isInitialized) {
            runCatching { WebSettings.getDefaultUserAgent(appContext) }.getOrNull()
        } else {
            null
        }
        browserUserAgent(raw)
    }

    val superProperties: JSONObject by lazy {
        JSONObject().apply {
            put("os", OS)
            put("browser", BROWSER)
            put("device", "")
            put("system_locale", Locale.getDefault().toLanguageTag())
            put("browser_user_agent", userAgent)
            put("browser_version", Regex("""Chrome/([\d.]+)""").find(userAgent)?.groupValues?.get(1).orEmpty())
            put("os_version", Build.VERSION.RELEASE)
            put("referrer", "")
            put("referring_domain", "")
            put("release_channel", "stable")
            put("client_build_number", CLIENT_BUILD_NUMBER)
            put("client_event_source", JSONObject.NULL)
        }
    }

    val superPropertiesBase64: String by lazy {
        Base64.encodeToString(
            superProperties.toString().toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP,
        )
    }
}

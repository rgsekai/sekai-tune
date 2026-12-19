/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 */

package moe.rgsekai.sekaitune.innertube

import okhttp3.Dns
import okhttp3.Interceptor
import java.net.ConnectException
import java.net.Inet4Address
import java.net.InetAddress
import java.net.NoRouteToHostException
import java.util.concurrent.ConcurrentHashMap

/**
 * Per-network IPv4 pinning for YouTube and GoogleVideo hosts.
 *
 * On dual-stack (IPv4 + IPv6) mobile networks, the InnerTube `player` request
 * and the `googlevideo.com` media fetch can leave over different address
 * families, causing `googlevideo.com` to reject stream URLs with HTTP 403.
 *
 * When a stream is refused with 403, [beginTrial] temporarily pins YouTube
 * hosts to IPv4 on the active network and drops idle connections so the next
 * retry uses IPv4 for both `player` and `googlevideo`. If playback succeeds,
 * [endTrial] persists the network; if it still fails, IPv4 is unpinned and
 * cooled down for [TRIAL_COOLDOWN_MS].
 */
object YouTubeAddressFamily {

    interface Store {
        fun read(): String?
        fun write(value: String)
    }

    const val UNKNOWN_NETWORK = "unknown"
    private const val TRIAL_COOLDOWN_MS = 30 * 60 * 1000L
    private const val MAX_REMEMBERED = 16

    private val YOUTUBE_DOMAINS = listOf(
        "googlevideo.com",
        "youtube.com",
        "youtubei.googleapis.com",
        "youtube-nocookie.com",
        "ytimg.com",
    )

    @Volatile
    var networkKey: () -> String = { UNKNOWN_NETWORK }

    @Volatile
    var onEvictConnections: () -> Unit = {}

    @Volatile
    private var store: Store? = null

    private val ipv4Networks = LinkedHashSet<String>()
    private val trials = HashSet<String>()
    private val noHelpAt = ConcurrentHashMap<String, Long>()

    fun install(store: Store) {
        this.store = store
        val saved = runCatching { store.read() }.getOrNull().orEmpty()
            .lineSequence().map(String::trim).filter(String::isNotEmpty).toList()
        synchronized(this) {
            ipv4Networks.addAll(saved)
        }
    }

    fun ipv4Only(): Boolean {
        val key = networkKey()
        return synchronized(this) { key in ipv4Networks }
    }

    fun isYouTubeHost(host: String): Boolean {
        val h = host.lowercase()
        return YOUTUBE_DOMAINS.any { h == it || h.endsWith(".$it") }
    }

    fun addressesFor(host: String, all: List<InetAddress>): List<InetAddress> {
        if (!isYouTubeHost(host) || !ipv4Only()) return all
        return all.filter { it is Inet4Address }.ifEmpty { all }
    }

    fun wrapDns(baseDns: Dns): Dns = Dns { host ->
        addressesFor(host, baseDns.lookup(host))
    }

    val connectGuard = Interceptor { chain ->
        try {
            chain.proceed(chain.request())
        } catch (e: ConnectException) {
            onConnectFailed(chain.request().url.host)
            throw e
        } catch (e: NoRouteToHostException) {
            onConnectFailed(chain.request().url.host)
            throw e
        }
    }

    fun beginTrial(): String? {
        val key = networkKey()
        val now = System.nanoTime() / 1_000_000L
        noHelpAt[key]?.let { if (now - it < TRIAL_COOLDOWN_MS) return null }
        synchronized(this) {
            if (key in ipv4Networks) return null
            ipv4Networks += key
            trials += key
        }
        runCatching { onEvictConnections() }
        return key
    }

    fun endTrial(key: String, played: Boolean) {
        if (played) {
            val saved = synchronized(this) {
                if (!trials.remove(key)) return
                confirmed()
            }
            persist(saved)
        } else {
            synchronized(this) {
                if (!trials.remove(key)) return
                ipv4Networks -= key
            }
            noHelpAt[key] = System.nanoTime() / 1_000_000L
            runCatching { onEvictConnections() }
        }
    }

    private fun onConnectFailed(host: String) {
        if (!isYouTubeHost(host)) return
        val key = networkKey()
        val saved = synchronized(this) {
            if (key !in ipv4Networks) return
            ipv4Networks -= key
            trials -= key
            confirmed()
        }
        persist(saved)
        noHelpAt[key] = System.nanoTime() / 1_000_000L
    }

    private fun confirmed(): String = (ipv4Networks - trials - UNKNOWN_NETWORK).joinToString("\n")

    private fun persist(joined: String) {
        val kept = joined.lines().filter(String::isNotEmpty).takeLast(MAX_REMEMBERED)
        runCatching { store?.write(kept.joinToString("\n")) }
    }
}

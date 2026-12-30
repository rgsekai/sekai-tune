/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.lyrics

import android.content.Context
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.utils.GlobalLog
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream

/**
 * Reads embedded lyrics from local audio files (MP4/M4A, FLAC, Matroska/WebM, MP3 ID3v2)
 * as well as sidecar `.lrc` / `lyrics.lrc` files for local URIs.
 */
object EmbeddedLyrics {
    private const val TAG = "EmbeddedLyrics"
    private const val MAX_TAG_BYTES = 8 * 1024 * 1024

    suspend fun forUri(
        context: Context,
        uriString: String,
    ): String? =
        withContext(Dispatchers.IO) {
            val raw =
                runCatching { read(context, Uri.parse(uriString)) }
                    .onFailure { GlobalLog.append(Log.DEBUG, TAG, "No embedded lyrics in $uriString: ${it.message}") }
                    .getOrNull()
                    ?: return@withContext null
            normalizeRaw(raw)
        }

    fun isSynced(raw: String): Boolean = LyricsUtils.TIME_REGEX.containsMatchIn(raw)

    private fun normalizeRaw(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (isSynced(trimmed)) return trimmed

        val plainLines =
            trimmed
                .lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && !LRC_ID_TAG.matches(it) }
                .toList()
        return plainLines.takeIf { it.isNotEmpty() }?.joinToString("\n")
    }

    private fun read(
        context: Context,
        uri: Uri,
    ): String? =
        sidecar(uri.path.takeIf { uri.scheme == "file" })
            ?: open(context, uri)?.use { fromBytes(it.readAtMost(MAX_TAG_BYTES)) }

    internal fun sidecar(path: String?): String? {
        val file = path?.let(::File) ?: return null
        val candidates =
            buildList {
                if (file.name.endsWith(".m3u8", ignoreCase = true)) {
                    file.parentFile?.let { add(File(it, "lyrics.lrc")) }
                } else {
                    val base = file.nameWithoutExtension
                    file.parentFile?.let { parent ->
                        if (base.isNotEmpty()) add(File(parent, "$base.lrc"))
                    }
                }
            }
        for (candidate in candidates) {
            if (candidate.isFile && candidate.length() in 1..MAX_TAG_BYTES.toLong()) {
                val text =
                    runCatching { candidate.readText() }
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                if (text != null) return text
            }
        }
        return null
    }

    internal fun fromBytes(head: ByteArray): String? {
        val found =
            when {
                head.startsWith(FLAC_MAGIC) -> flac(head)
                head.startsWith(MATROSKA_MAGIC) -> matroska(head)
                head.isMp4() -> mp4(head)
                head.startsWith(ID3_MAGIC) -> id3(head)
                else -> null
            }
        return found?.takeIf { it.isNotBlank() }
    }

    private fun open(
        context: Context,
        uri: Uri,
    ): InputStream? =
        if (uri.scheme == "file") {
            uri.path?.let { File(it).takeIf(File::exists)?.inputStream() }
        } else {
            context.contentResolver.openInputStream(uri)
        }

    // ---- MP4 / M4A ----------------------------------------------------------

    private fun mp4(bytes: ByteArray): String? {
        val moov = topLevelBox(bytes, "moov") ?: return null
        val end = moov.last + 1
        for (field in WORD_LYRICS_FIELDS) {
            ilstText(bytes, moov.first, end, freeformMarker = field)?.let { return it }
        }
        return ilstText(bytes, moov.first, end, freeformMarker = null)
    }

    private fun topLevelBox(
        bytes: ByteArray,
        type: String,
    ): IntRange? {
        var pos = 0
        while (pos + 8 <= bytes.size) {
            val declared = readU32(bytes, pos)
            var headerLen = 8
            var size = declared
            if (declared == 1L) {
                if (pos + 16 > bytes.size) return null
                size = readU64(bytes, pos + 8)
                headerLen = 16
            } else if (declared == 0L) {
                size = (bytes.size - pos).toLong()
            }
            if (size < headerLen || size > Int.MAX_VALUE) return null
            val end = (pos + size).toInt().coerceAtMost(bytes.size)
            if (String(bytes, pos + 4, 4, Charsets.ISO_8859_1) == type) return pos until end
            pos += size.toInt()
        }
        return null
    }

    private fun ilstText(
        bytes: ByteArray,
        from: Int,
        endExclusive: Int,
        freeformMarker: String?,
    ): String? {
        val marker = freeformMarker?.toByteArray(Charsets.UTF_8) ?: LYR_ATOM
        var at = from
        while (true) {
            val found = bytes.indexOf(marker, at, endExclusive) ?: return null
            val data = bytes.indexOf(DATA_ATOM, found, endExclusive) ?: return null
            dataText(bytes, data, endExclusive)?.let { return it }
            at = found + marker.size
        }
    }

    private fun dataText(
        bytes: ByteArray,
        dataAt: Int,
        endExclusive: Int,
    ): String? {
        val start = dataAt - 4
        if (start < 0 || dataAt + 12 > endExclusive) return null
        val size = readU32(bytes, start).toInt()
        if (size <= 16 || start + size > endExclusive) return null
        if (readU32(bytes, dataAt + 4).toInt() != 1) return null
        return String(bytes, dataAt + 12, start + size - (dataAt + 12), Charsets.UTF_8)
    }

    // ---- FLAC ---------------------------------------------------------------

    private fun flac(bytes: ByteArray): String? {
        var pos = FLAC_MAGIC.size
        while (pos + 4 <= bytes.size) {
            val flags = bytes[pos].toInt() and 0xFF
            val length =
                ((bytes[pos + 1].toInt() and 0xFF) shl 16) or
                    ((bytes[pos + 2].toInt() and 0xFF) shl 8) or
                    (bytes[pos + 3].toInt() and 0xFF)
            val start = pos + 4
            if (start + length > bytes.size) return null
            if (flags and 0x7F == FLAC_VORBIS_COMMENT) {
                return vorbisComment(bytes, start, start + length)
            }
            if (flags and 0x80 != 0) return null
            pos = start + length
        }
        return null
    }

    private fun vorbisComment(
        bytes: ByteArray,
        start: Int,
        end: Int,
    ): String? {
        var pos = start

        fun u32(): Int? {
            if (pos + 4 > end) return null
            val v =
                (bytes[pos].toInt() and 0xFF) or
                    ((bytes[pos + 1].toInt() and 0xFF) shl 8) or
                    ((bytes[pos + 2].toInt() and 0xFF) shl 16) or
                    ((bytes[pos + 3].toInt() and 0xFF) shl 24)
            pos += 4
            return v
        }

        val vendor = u32() ?: return null
        pos += vendor
        val count = u32() ?: return null
        var plain: String? = null
        repeat(count.coerceAtMost(4_096)) {
            val length = u32() ?: return plain
            if (length < 0 || pos + length > end) return plain
            val entry = String(bytes, pos, length, Charsets.UTF_8)
            pos += length
            val name = entry.substringBefore('=').uppercase()
            val value = entry.substringAfter('=', "")
            if (name in WORD_LYRICS_FIELDS && value.isNotBlank()) return value
            if (name == "LYRICS" && plain == null && value.isNotBlank()) plain = value
        }
        return plain
    }

    // ---- Matroska / WebM ----------------------------------------------------

    private fun matroska(bytes: ByteArray): String? {
        var plain: String? = null
        for (name in WORD_LYRICS_FIELDS + "LYRICS") {
            val needle = name.toByteArray(Charsets.US_ASCII)
            var from = 0
            while (true) {
                val at = bytes.indexOf(needle, from, bytes.size) ?: break
                from = at + needle.size
                if (at < 3 || bytes[at - 3] != ID_TAGNAME[0] || bytes[at - 2] != ID_TAGNAME[1]) continue
                if ((bytes[at - 1].toInt() and 0x7F) != needle.size) continue
                val string = bytes.indexOf(ID_TAGSTRING, from, bytes.size) ?: continue
                val size = readVint(bytes, string + 2) ?: continue
                val valueAt = string + 2 + size.width
                if (size.value <= 0 || valueAt + size.value > bytes.size) continue
                val value = String(bytes, valueAt, size.value.toInt(), Charsets.UTF_8)
                if (value.isBlank()) continue
                if (name in WORD_LYRICS_FIELDS) return value
                if (plain == null) plain = value
            }
        }
        return plain
    }

    private class Vint(val value: Long, val width: Int)

    private fun readVint(
        bytes: ByteArray,
        offset: Int,
    ): Vint? {
        if (offset >= bytes.size) return null
        val first = bytes[offset].toInt() and 0xFF
        if (first == 0) return null
        var width = 1
        var mask = 0x80
        while (first and mask == 0) {
            mask = mask shr 1
            width++
        }
        if (offset + width > bytes.size) return null
        var value = (first and mask.inv() and 0xFF).toLong()
        for (i in 1 until width) value = (value shl 8) or (bytes[offset + i].toLong() and 0xFF)
        return Vint(value, width)
    }

    // ---- Bytes --------------------------------------------------------------

    private fun InputStream.readAtMost(max: Int): ByteArray {
        val out = ByteArrayOutputStream(minOf(max, 1 shl 16))
        val buffer = ByteArray(1 shl 16)
        var total = 0
        while (total < max) {
            val read = read(buffer, 0, minOf(buffer.size, max - total))
            if (read <= 0) break
            out.write(buffer, 0, read)
            total += read
        }
        return out.toByteArray()
    }

    // ---- MP3 (ID3v2) --------------------------------------------------------

    private fun id3(head: ByteArray): String? {
        if (head.size < 10) return null
        val major = head[3].toInt()
        if (major !in 2..4) return null
        val flags = head[5].toInt()
        val tagEnd = minOf(head.size, 10 + syncsafe(head, 6))
        val bytes =
            if (flags and 0x80 != 0 && major < 4) {
                deUnsync(head, 10, tagEnd)
            } else {
                head.copyOfRange(10, tagEnd)
            }
        var at = 0
        if (flags and 0x40 != 0 && major >= 3 && bytes.size >= 4) {
            at += if (major == 4) syncsafe(bytes, 0) else readU32(bytes, 0).toInt() + 4
        }
        val idLength = if (major == 2) 3 else 4
        val headerLength = if (major == 2) 6 else 10
        val wanted = if (major == 2) "ULT" else "USLT"
        while (at in 0..bytes.size - headerLength) {
            if (bytes[at] == 0.toByte()) break
            val id = String(bytes, at, idLength, Charsets.ISO_8859_1)
            val size =
                when (major) {
                    2 ->
                        ((bytes[at + 3].toInt() and 0xFF) shl 16) or
                            ((bytes[at + 4].toInt() and 0xFF) shl 8) or
                            (bytes[at + 5].toInt() and 0xFF)
                    4 -> syncsafe(bytes, at + 4)
                    else -> readU32(bytes, at + 4).toInt()
                }
            val body = at + headerLength
            if (size <= 0 || body + size > bytes.size) break
            if (id == wanted) usltText(bytes, body, body + size)?.let { return it }
            at = body + size
        }
        return null
    }

    private fun usltText(
        bytes: ByteArray,
        from: Int,
        until: Int,
    ): String? {
        if (until - from < 5) return null
        val charset =
            when (bytes[from].toInt()) {
                0 -> Charsets.ISO_8859_1
                1 -> Charsets.UTF_16
                2 -> Charsets.UTF_16BE
                3 -> Charsets.UTF_8
                else -> return null
            }
        val wide = charset == Charsets.UTF_16 || charset == Charsets.UTF_16BE
        var at = from + 4
        while (at < until) {
            if (!wide && bytes[at] == 0.toByte()) {
                at += 1
                break
            }
            if (wide && at + 1 < until && bytes[at] == 0.toByte() && bytes[at + 1] == 0.toByte()) {
                at += 2
                break
            }
            at += if (wide) 2 else 1
        }
        if (at >= until) return null
        return String(bytes, at, until - at, charset).trimEnd('\u0000').takeIf { it.isNotBlank() }
    }

    private fun syncsafe(
        b: ByteArray,
        off: Int,
    ): Int =
        ((b[off].toInt() and 0x7F) shl 21) or
            ((b[off + 1].toInt() and 0x7F) shl 14) or
            ((b[off + 2].toInt() and 0x7F) shl 7) or
            (b[off + 3].toInt() and 0x7F)

    private fun deUnsync(
        b: ByteArray,
        from: Int,
        until: Int,
    ): ByteArray {
        val out = ByteArrayOutputStream(until - from)
        var i = from
        while (i < until) {
            out.write(b[i].toInt())
            i += if (b[i] == 0xFF.toByte() && i + 1 < until && b[i + 1] == 0.toByte()) 2 else 1
        }
        return out.toByteArray()
    }

    private fun ByteArray.startsWith(prefix: ByteArray): Boolean {
        if (size < prefix.size) return false
        return prefix.indices.all { this[it] == prefix[it] }
    }

    private fun ByteArray.isMp4(): Boolean =
        size > 12 &&
            this[4] == 'f'.code.toByte() &&
            this[5] == 't'.code.toByte() &&
            this[6] == 'y'.code.toByte() &&
            this[7] == 'p'.code.toByte()

    private fun ByteArray.indexOf(
        needle: ByteArray,
        from: Int,
        until: Int,
    ): Int? {
        if (needle.isEmpty()) return null
        val last = minOf(until, size) - needle.size
        var i = from.coerceAtLeast(0)
        outer@ while (i <= last) {
            for (j in needle.indices) {
                if (this[i + j] != needle[j]) {
                    i++
                    continue@outer
                }
            }
            return i
        }
        return null
    }

    private fun readU32(
        b: ByteArray,
        off: Int,
    ): Long =
        ((b[off].toLong() and 0xFF) shl 24) or
            ((b[off + 1].toLong() and 0xFF) shl 16) or
            ((b[off + 2].toLong() and 0xFF) shl 8) or
            (b[off + 3].toLong() and 0xFF)

    private fun readU64(
        b: ByteArray,
        off: Int,
    ): Long {
        var v = 0L
        for (i in 0 until 8) v = (v shl 8) or (b[off + i].toLong() and 0xFF)
        return v
    }

    private const val FLAC_VORBIS_COMMENT = 4
    private val WORD_LYRICS_FIELDS = listOf("SEKAITUNE_LYRICS", "BITCHORD_LYRICS")
    private val FLAC_MAGIC = "fLaC".toByteArray(Charsets.US_ASCII)
    private val ID3_MAGIC = "ID3".toByteArray(Charsets.US_ASCII)
    private val LRC_ID_TAG = Regex("""\[[A-Za-z#]+:[^\]]*]""")
    private val MATROSKA_MAGIC = byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte())
    private val DATA_ATOM = "data".toByteArray(Charsets.ISO_8859_1)
    private val LYR_ATOM = byteArrayOf(0xA9.toByte()) + "lyr".toByteArray(Charsets.ISO_8859_1)
    private val ID_TAGNAME = byteArrayOf(0x45, 0xA3.toByte())
    private val ID_TAGSTRING = byteArrayOf(0x44, 0x87.toByte())
}

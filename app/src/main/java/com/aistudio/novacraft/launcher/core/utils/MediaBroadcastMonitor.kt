package com.aistudio.novacraft.launcher.core.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.LruCache
import androidx.core.content.ContextCompat
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

data class LyricLine(
    val timeMs: Long,
    val text: String
)

data class NowPlayingTrack(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isPlaying: Boolean = false,
    val sourcePackage: String = "",
    val updatedAtMs: Long = 0L,
    val plainLyrics: String = "",
    val syncedLyrics: List<LyricLine> = emptyList(),
    val lyricsLoading: Boolean = false
) {
    val hasTrack: Boolean get() = title.isNotBlank()

    fun currentLyricLine(nowMs: Long = System.currentTimeMillis()): String {
        if (syncedLyrics.isNotEmpty()) {
            val elapsed = if (isPlaying && updatedAtMs > 0L) {
                (positionMs + (nowMs - updatedAtMs).coerceAtLeast(0L)).coerceAtLeast(0L)
            } else {
                positionMs.coerceAtLeast(0L)
            }
            var best = syncedLyrics.first().text
            for (line in syncedLyrics) {
                if (line.timeMs <= elapsed) {
                    if (line.text.isNotBlank()) best = line.text
                } else {
                    break
                }
            }
            if (best.isNotBlank()) return best
        }
        return plainLyrics
            .lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
    }
}

/**
 * Zero-permission music broadcast monitor (Spotify Device Broadcast Status,
 * standard Android com.android.music, Samsung Music, Amazon Music).
 * Does NOT use BIND_NOTIFICATION_LISTENER_SERVICE and never reads notifications.
 * Optionally fetches lyrics from https://lrclib.net/api/get when enabled.
 */
object MediaBroadcastMonitor {
    private val ACTIONS = listOf(
        "com.spotify.music.metadatachanged",
        "com.spotify.music.playbackstatechanged",
        "com.android.music.metachanged",
        "com.android.music.playstatechanged",
        "com.sec.android.app.music.metachanged",
        "com.sec.android.app.music.playstatechanged",
        "com.amazon.mp3.metachanged",
        "com.amazon.mp3.playstatechanged"
    )

    private val _track = MutableStateFlow(NowPlayingTrack())
    val track: StateFlow<NowPlayingTrack> = _track.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val cache = LruCache<String, Pair<String, List<LyricLine>>>(24)

    @Volatile
    private var receiver: BroadcastReceiver? = null

    @Volatile
    private var refCount = 0

    @Volatile
    private var fetchLyricsEnabled = false

    private val lock = Any()

    fun setFetchLyricsEnabled(enabled: Boolean) {
        fetchLyricsEnabled = enabled
        val current = _track.value
        if (enabled && current.hasTrack && current.plainLyrics.isBlank() && current.syncedLyrics.isEmpty() && !current.lyricsLoading) {
            fetchLyricsAsync(current.title, current.artist, current.album, current.durationMs)
        }
    }

    fun acquire(context: Context, fetchLyrics: Boolean = fetchLyricsEnabled) {
        fetchLyricsEnabled = fetchLyrics
        val appContext = context.applicationContext
        synchronized(lock) {
            refCount++
            if (receiver != null) return
            val filter = IntentFilter().apply {
                ACTIONS.forEach { addAction(it) }
            }
            val r = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    if (intent == null) return
                    handleBroadcast(intent)
                }
            }
            val registered = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.registerReceiver(
                        appContext,
                        r,
                        filter,
                        ContextCompat.RECEIVER_EXPORTED
                    )
                } else {
                    @Suppress("DEPRECATION")
                    appContext.registerReceiver(r, filter)
                }
                true
            }.getOrDefault(false)
            if (registered) {
                receiver = r
            }
        }
    }

    fun release(context: Context) {
        val appContext = context.applicationContext
        synchronized(lock) {
            refCount = (refCount - 1).coerceAtLeast(0)
            if (refCount > 0) return
            val r = receiver ?: return
            receiver = null
            runCatching { appContext.unregisterReceiver(r) }
        }
    }

    private fun handleBroadcast(intent: Intent) {
        val action = intent.action.orEmpty()
        val prev = _track.value

        val rawTitle = intent.getStringExtra("track")?.trim().orEmpty()
        val rawArtist = intent.getStringExtra("artist")?.trim().orEmpty()
        val rawAlbum = intent.getStringExtra("album")?.trim().orEmpty()
        val playing = when {
            intent.hasExtra("playing") -> intent.getBooleanExtra("playing", prev.isPlaying)
            intent.hasExtra("playstate") -> intent.getBooleanExtra("playstate", prev.isPlaying)
            else -> prev.isPlaying
        }
        val posMs = when {
            intent.hasExtra("playbackPosition") -> intent.getLongExtra("playbackPosition", prev.positionMs)
            intent.hasExtra("position") -> intent.getLongExtra("position", prev.positionMs)
            else -> prev.positionMs
        }.coerceAtLeast(0L)
        val durMs = when {
            intent.hasExtra("length") -> intent.getIntExtra("length", 0).toLong().takeIf { it > 0L }
                ?: intent.getLongExtra("length", prev.durationMs)
            intent.hasExtra("duration") -> intent.getLongExtra("duration", prev.durationMs)
            else -> prev.durationMs
        }.coerceAtLeast(0L)

        val title = rawTitle.ifBlank { prev.title }
        val artist = if (rawTitle.isNotBlank()) rawArtist else rawArtist.ifBlank { prev.artist }
        val album = if (rawTitle.isNotBlank()) rawAlbum else rawAlbum.ifBlank { prev.album }
        val trackChanged = title.isNotBlank() &&
            (!title.equals(prev.title, ignoreCase = true) || !artist.equals(prev.artist, ignoreCase = true))

        val source = when {
            action.contains("spotify") -> "Spotify"
            action.contains("sec.android") -> "Samsung Music"
            action.contains("amazon") -> "Amazon Music"
            else -> "Android Music"
        }

        val updated = prev.copy(
            title = title,
            artist = artist,
            album = album,
            positionMs = posMs,
            durationMs = durMs,
            isPlaying = playing,
            sourcePackage = source,
            updatedAtMs = System.currentTimeMillis(),
            plainLyrics = if (trackChanged) "" else prev.plainLyrics,
            syncedLyrics = if (trackChanged) emptyList() else prev.syncedLyrics,
            lyricsLoading = if (trackChanged) false else prev.lyricsLoading
        )
        _track.value = updated

        if (fetchLyricsEnabled && title.isNotBlank() && (trackChanged || (updated.plainLyrics.isBlank() && updated.syncedLyrics.isEmpty()))) {
            fetchLyricsAsync(title, artist, album, durMs)
        }
    }

    private fun fetchLyricsAsync(title: String, artist: String, album: String, durationMs: Long) {
        val key = "${title.lowercase(Locale.ROOT)}|${artist.lowercase(Locale.ROOT)}"
        cache.get(key)?.let { (plain, synced) ->
            val cur = _track.value
            if (cur.title.equals(title, ignoreCase = true) && cur.artist.equals(artist, ignoreCase = true)) {
                _track.value = cur.copy(plainLyrics = plain, syncedLyrics = synced, lyricsLoading = false)
            }
            return
        }

        val cur0 = _track.value
        if (cur0.lyricsLoading && cur0.title.equals(title, ignoreCase = true)) return
        _track.value = cur0.copy(lyricsLoading = true)

        scope.launch {
            val result = runCatching { queryLrcLib(title, artist, album, durationMs) }.getOrNull()
            if (result != null) {
                cache.put(key, result)
            }
            val latest = _track.value
            if (latest.title.equals(title, ignoreCase = true) && latest.artist.equals(artist, ignoreCase = true)) {
                _track.value = latest.copy(
                    plainLyrics = result?.first.orEmpty(),
                    syncedLyrics = result?.second.orEmpty(),
                    lyricsLoading = false
                )
            }
        }
    }

    private fun queryLrcLib(
        title: String,
        artist: String,
        album: String,
        durationMs: Long
    ): Pair<String, List<LyricLine>>? {
        val enc = { s: String -> URLEncoder.encode(s, "UTF-8") }
        val sb = StringBuilder("https://lrclib.net/api/get?track_name=")
            .append(enc(title))
            .append("&artist_name=")
            .append(enc(artist))
        if (album.isNotBlank()) {
            sb.append("&album_name=").append(enc(album))
        }
        val durationSec = durationMs / 1000L
        if (durationSec in 10L..7200L) {
            sb.append("&duration=").append(durationSec)
        }

        val conn = (URL(sb.toString()).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 6_000
            setRequestProperty("User-Agent", "AmberLauncher/1.0 (https://lrclib.net)")
            setRequestProperty("Accept", "application/json")
        }
        return try {
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val body = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8)).use { it.readText() }
            val json = JSONObject(body)
            val plain = json.optString("plainLyrics", "").trim()
            val syncedRaw = json.optString("syncedLyrics", "").trim()
            val synced = if (syncedRaw.isNotBlank()) parseLrc(syncedRaw) else emptyList()
            if (plain.isBlank() && synced.isEmpty()) null else plain to synced
        } finally {
            conn.disconnect()
        }
    }

    private val lrcRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")

    private fun parseLrc(raw: String): List<LyricLine> {
        val lines = mutableListOf<LyricLine>()
        for (line in raw.lineSequence()) {
            val match = lrcRegex.matchEntire(line.trim()) ?: continue
            val min = match.groupValues[1].toLongOrNull() ?: continue
            val sec = match.groupValues[2].toLongOrNull() ?: continue
            val fracStr = match.groupValues[3]
            val fracMs = when (fracStr.length) {
                0 -> 0L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                else -> fracStr.take(3).toLongOrNull() ?: 0L
            }
            val text = match.groupValues[4].trim()
            val timeMs = (min * 60_000L) + (sec * 1_000L) + fracMs
            if (text.isNotBlank()) {
                lines.add(LyricLine(timeMs, text))
            }
        }
        return lines.sortedBy { it.timeMs }
    }
}

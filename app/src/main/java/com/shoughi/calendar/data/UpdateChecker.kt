package com.shoughi.calendar.data

import android.content.Context
import com.shoughi.calendar.domain.UpdateVersion
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Asks GitHub what the newest release is, and fetches its APK when he says update.
 *
 * One request per app open, on a background thread, never a loop and never a schedule: a calendar
 * has no reason to spend his battery on a check he did not open. The three answers the server can
 * give are kept apart, because "I could not look" must never be shown as "you are up to date".
 */
object UpdateChecker {

    const val ENDPOINT = "https://api.github.com/repos/alymuhammad1995/SH-Calendar-App/releases/latest"
    const val RELEASES_PAGE = "https://github.com/alymuhammad1995/SH-Calendar-App/releases"

    /** The server answered. */
    const val REACHED = 0

    /** No answer at all: no network, or the request never finished. */
    const val UNREACHABLE = 1

    /** The server refused this request for now: too many from this address. */
    const val RATE_LIMITED = 2

    /**
     * When the last request went out. A screen that rebuilds itself, or a resume a second after the
     * last one, must not ask twice; anything longer is a fresh open, and a fresh open always asks.
     */
    @Volatile private var lastAskedAt = 0L
    private const val ASK_AGAIN_MS = 30_000L

    data class Answer(val release: UpdateVersion.Release?, val status: Int)

    fun versionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    }.getOrDefault("")

    /**
     * The check an ordinary app start makes.
     *
     * Every open asks; nothing is throttled to a day. The only thing not repeated is a second
     * request within half a minute, which is one open redrawing its own screen.
     */
    suspend fun onOpen(context: Context, current: String): Answer {
        val now = System.currentTimeMillis()
        if (now - lastAskedAt < ASK_AGAIN_MS) return Answer(null, REACHED)
        lastAskedAt = now
        return check(current)
    }

    /** Asks now, whatever this open has already asked: the row in settings. */
    suspend fun check(current: String): Answer = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "SH-Calendar")
            }
            val code = connection.responseCode
            val remaining = connection.getHeaderField("X-RateLimit-Remaining")
            if (code == 403 || code == 429 || remaining == "0") return@withContext Answer(null, RATE_LIMITED)
            if (code !in 200..299) return@withContext Answer(null, UNREACHABLE)
            val body = connection.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
            val release = UpdateVersion.parseRelease(body)
            if (release == null || !UpdateVersion.isNewer(release.version, current)) {
                Answer(null, REACHED)
            } else {
                Answer(release, REACHED)
            }
        } catch (_: Throwable) {
            Answer(null, UNREACHABLE)
        } finally {
            connection?.disconnect()
        }
    }

    /** Where a downloaded update is kept: the app's own cache, gone if he never installs it. */
    fun apkFile(context: Context, version: String): File =
        File(context.cacheDir, "update/SH-Calendar-$version.apk").apply { parentFile?.mkdirs() }

    /**
     * Downloads the release's APK into the cache, reporting how far it has got.
     *
     * The bytes are checked before anything is handed to the installer: the size the release
     * published, and the digest it published when it published one. An APK that does not match is
     * deleted rather than installed, because a half-downloaded or swapped file is exactly the case
     * where an installer's own signature check is too late to be useful to him.
     */
    suspend fun download(
        context: Context,
        release: UpdateVersion.Release,
        onProgress: (Int) -> Unit
    ): File? = withContext(Dispatchers.IO) {
        val url = release.apkUrl ?: return@withContext null
        val target = apkFile(context, release.version)
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 15000
                readTimeout = 20000
                instanceFollowRedirects = true
            }
            if (connection.responseCode !in 200..299) return@withContext null
            val total = connection.contentLengthLong.takeIf { it > 0 } ?: release.apkSize
            val digest = MessageDigest.getInstance("SHA-256")
            var read = 0L
            connection.inputStream.use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count <= 0) break
                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)
                        read += count
                        if (total > 0) onProgress(((read * 100) / total).toInt().coerceIn(0, 100))
                    }
                }
            }
            if (total > 0 && read != total) {
                target.delete()
                return@withContext null
            }
            val published = release.apkDigest?.substringAfter(':')?.lowercase()
            if (published != null) {
                val actual = digest.digest().joinToString("") { "%02x".format(it) }
                if (actual != published) {
                    target.delete()
                    return@withContext null
                }
            }
            onProgress(100)
            target
        } catch (_: Throwable) {
            target.delete()
            null
        } finally {
            connection?.disconnect()
        }
    }
}

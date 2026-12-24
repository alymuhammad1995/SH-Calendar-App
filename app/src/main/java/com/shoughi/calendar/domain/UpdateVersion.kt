package com.shoughi.calendar.domain

/**
 * Which of two versions is newer, and what a release says about itself.
 *
 * A version here is the one the package reports: 1.0.1. Comparing them as text would say 1.0.10 is
 * older than 1.0.9, so the parts are compared as numbers, and a part that is not a number (a "beta"
 * suffix, a build stamp) simply ends the comparison.
 */
object UpdateVersion {

    /** The numbers of a version, left to right, ignoring anything that is not one. */
    fun parts(version: String): List<Int> =
        version.trim().removePrefix("v").split('.', '-', '+')
            .map { piece -> piece.takeWhile { it.isDigit() }.toIntOrNull() ?: -1 }
            .filter { it >= 0 }

    /**
     * True when [candidate] is a version he does not have yet.
     *
     * Equal is not newer: a release re-published under the same tag must not offer itself for ever.
     */
    fun isNewer(candidate: String, current: String): Boolean {
        val a = parts(candidate)
        val b = parts(current)
        if (a.isEmpty() || b.isEmpty()) return false
        for (index in 0 until maxOf(a.size, b.size)) {
            val left = a.getOrElse(index) { 0 }
            val right = b.getOrElse(index) { 0 }
            if (left != right) return left > right
        }
        return false
    }

    /** What a release told us: the version, the page, and the APK it carries if it carries one. */
    data class Release(
        val version: String,
        val page: String,
        val apkUrl: String?,
        /** The digest GitHub publishes for the asset, "sha256:…", when it does. */
        val apkDigest: String?,
        val apkSize: Long
    )

    /**
     * Reads GitHub's `releases/latest` answer.
     *
     * The APK is picked by name rather than by being the first file: a release may carry notes, a
     * source archive, or a second file for another purpose, and installing the wrong one is worse
     * than offering the page instead.
     */
    fun parseRelease(document: String): Release? = runCatching {
        val json = org.json.JSONObject(document)
        val tag = json.optString("tag_name").ifBlank { json.optString("name") }
        val page = json.optString("html_url")
        val assets = json.optJSONArray("assets")
        var apkUrl: String? = null
        var digest: String? = null
        var size = 0L
        if (assets != null) {
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val name = asset.optString("name")
                if (!name.endsWith(".apk", ignoreCase = true)) continue
                apkUrl = asset.optString("browser_download_url").ifBlank { null }
                digest = asset.optString("digest").ifBlank { null }
                size = asset.optLong("size", 0L)
                break
            }
        }
        if (tag.isBlank()) return null
        Release(version = tag.removePrefix("v"), page = page, apkUrl = apkUrl, apkDigest = digest, apkSize = size)
    }.getOrNull()
}

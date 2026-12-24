package com.shoughi.calendar.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What counts as a newer version, and what a release is allowed to tell the app.
 *
 * The comparison is the part that decides whether he sees a window at all, so it is worth pinning:
 * text comparison says 1.0.10 is older than 1.0.9, and a release re-published under the same tag
 * must not offer itself for ever.
 */
class UpdateVersionTest {

    @Test
    fun aBiggerNumberIsNewerWhereverItSits() {
        assertTrue(UpdateVersion.isNewer("1.0.1", "1.0.0"))
        assertTrue(UpdateVersion.isNewer("1.1", "1.0.9"))
        assertTrue(UpdateVersion.isNewer("1.0.10", "1.0.9"))
        assertTrue(UpdateVersion.isNewer("2.0", "1.99.99"))
        assertTrue(UpdateVersion.isNewer("v1.0.2", "1.0.1"))
    }

    @Test
    fun theSameVersionIsNotNewer() {
        assertFalse(UpdateVersion.isNewer("1.0.1", "1.0.1"))
        assertFalse(UpdateVersion.isNewer("v1.0.1", "1.0.1"))
        assertFalse(UpdateVersion.isNewer("1.0", "1.0.0"))
    }

    @Test
    fun anOlderVersionIsNotNewer() {
        assertFalse(UpdateVersion.isNewer("1.0.0", "1.0.1"))
        assertFalse(UpdateVersion.isNewer("0.9.9", "1.0"))
    }

    @Test
    fun aReleaseIsReadForItsVersionItsPageAndItsApk() {
        val document = """
            {"tag_name":"v1.0.2","html_url":"https://github.com/x/y/releases/tag/v1.0.2",
             "assets":[{"name":"notes.txt","browser_download_url":"https://example.com/notes.txt","size":10},
                       {"name":"SH-Calendar-1.0.2.apk","browser_download_url":"https://example.com/a.apk",
                        "size":15925709,"digest":"sha256:abc123"}]}
        """.trimIndent()
        val release = UpdateVersion.parseRelease(document)!!
        assertEquals("1.0.2", release.version)
        assertEquals("https://github.com/x/y/releases/tag/v1.0.2", release.page)
        assertEquals("https://example.com/a.apk", release.apkUrl)
        assertEquals("sha256:abc123", release.apkDigest)
        assertEquals(15925709L, release.apkSize)
    }

    @Test
    fun aReleaseWithNoApkStillReportsItsVersion() {
        val document = """{"tag_name":"v2.0","html_url":"https://example.com/r","assets":[]}"""
        val release = UpdateVersion.parseRelease(document)!!
        assertEquals("2.0", release.version)
        assertNull(release.apkUrl)
    }

    @Test
    fun nonsenseIsNotARelease() {
        assertNull(UpdateVersion.parseRelease("<html>rate limited</html>"))
        assertNull(UpdateVersion.parseRelease("""{"html_url":"https://example.com"}"""))
    }
}

package com.gungun.music.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class UpdaterTest {
    @Test
    fun parsesKmpReleaseArtifact() {
        val response =
            """
            {
              "tag_name": "v1.2.3",
              "body": null,
              "published_at": "2026-09-05T12:00:00Z",
              "assets": [{
                "name": "Gungun.apk",
                "browser_download_url": "https://example.com/Gungun.apk",
                "size": 42
              }]
            }
            """.trimIndent()
        val release = checkNotNull(Updater.parseKmpRelease(response))

        assertEquals("1.2.3", release.versionName)
        assertEquals("", release.description)
        assertEquals("https://example.com/Gungun.apk", release.assets.single().downloadUrl)
        assertNull(Updater.parseKmpRelease(response.replace("Gungun.apk", "Gungun-with-Google-Cast.apk")))
    }

    @Test
    fun comparesVersionTagsProperly() {
        assertEquals(1, Updater.compareVersions("v2026.11.3", "2026.11.2"))
        assertEquals(0, Updater.compareVersions("v2026.11.2", "2026.11.2"))
        assertEquals(-1, Updater.compareVersions("2026.11.1", "v2026.11.2"))
        assertEquals(true, Updater.isUpdateAvailable("2026.11.2", "v2026.11.3"))
        assertEquals(false, Updater.isUpdateAvailable("2026.11.3", "v2026.11.3"))
    }
}

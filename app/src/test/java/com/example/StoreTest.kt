package com.example

import com.example.data.AvatarConfig
import com.example.data.EssntUiState
import com.example.data.UpdateCheckOutcome
import com.example.data.UpdateManifest
import com.example.data.UpdaterApi
import com.example.data.YouTubeApi
import com.example.ui.components.AvatarCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreTest {
    @Test
    fun freshUiState_startsCleanWithoutPreconfiguredAccountOrEmail() {
        val state = EssntUiState()
        assertFalse(state.onboardingCompleted)
        assertNull(state.currentAccount)
        assertTrue(state.accounts.isEmpty())
        assertFalse(state.isSignedInWithGoogle)
        assertFalse(state.isYouTubeConnected)
        assertTrue(state.liked.isEmpty())
        assertTrue(state.ytLiked.isEmpty())
        assertTrue(state.ytHistory.isEmpty())
        assertTrue(state.playlists.isEmpty())
        assertEquals("Tu perfil", state.displayUserName)
    }

    @Test
    fun avatarInitials_buildsCleanMonogramFromFirstAndLastName() {
        assertEquals("SM", AvatarCatalog.initialsFor("Sofía", "Martínez"))
        assertEquals("L", AvatarCatalog.initialsFor("Lucas", ""))
        assertEquals("E", AvatarCatalog.initialsFor("", ""))
        val cfg = AvatarConfig(style = "vinyl", gradientIndex = 2, iconKey = "bolt")
        assertEquals("vinyl", cfg.style)
        assertEquals(2, cfg.gradientIndex)
    }

    @Test
    fun updater_detectsGitHubReposAndComparesVersionsCorrectly() {
        val repo1 = UpdaterApi.extractGitHubRepo("https://api.github.com/repos/valverdemobile112-blip/essnt-music-experience/releases/latest")
        val repo2 = UpdaterApi.extractGitHubRepo("https://github.com/valverdemobile112-blip/essnt-music-experience/releases")
        assertEquals("valverdemobile112-blip", repo1?.owner)
        assertEquals("essnt-music-experience", repo1?.repo)
        assertEquals(repo1, repo2)

        assertTrue(UpdaterApi.isNewerVersion("3.4.0", "3.3.0"))
        assertFalse(UpdaterApi.isNewerVersion("3.4.0", "3.4.0"))
        assertFalse(UpdaterApi.isNewerVersion("2.1.0", "3.4.0"))

        assertEquals("3.4.0", UpdaterApi.extractSemverVersion("v3.4.0", null))
        assertEquals("3.4.0", UpdaterApi.extractSemverVersion("main", "ESSNT MUSIC v3.4.0"))
        assertNull(UpdaterApi.extractSemverVersion("main", null))

        val sameRelease = UpdateManifest(
            version = "3.4.0",
            versionCode = 0,
            runtimeVersion = "3.4.0",
            releaseChannel = "Estable (GitHub Releases)",
            releaseDate = "2026-12-27",
            sizeLabel = "21 MB",
            summary = "ESSNT MUSIC v3.4.0",
            changelog = listOf("Notas"),
            apkUrl = "https://github.com/valverdemobile112-blip/essnt-music-experience/releases/download/v3.4.0/ESSNT-MUSIC-v3.4.0.apk"
        )
        val sameOutcome = UpdaterApi.evaluateManifestVersion(sameRelease, "3.4.0", 340)
        assertTrue(sameOutcome is UpdateCheckOutcome.UpToDate)

        val newerRelease = sameRelease.copy(version = "3.5.0")
        val newerOutcome = UpdaterApi.evaluateManifestVersion(newerRelease, "3.4.0", 340)
        assertTrue(newerOutcome is UpdateCheckOutcome.UpdateAvailable)
    }

    @Test
    fun updater_picksHighestNonDraftReleaseAndHandlesPrivateApiAssets() {
        val rawReleasesJson = """
            [
              {
                "tag_name": "v9.9.0",
                "draft": true,
                "assets": []
              },
              {
                "tag_name": "v3.3.0",
                "name": "ESSNT MUSIC v3.3.0",
                "draft": false,
                "assets": [
                  {
                    "name": "ESSNT-MUSIC-v3.3.0.apk",
                    "url": "https://api.github.com/repos/owner/repo/releases/assets/101",
                    "browser_download_url": "https://github.com/owner/repo/releases/download/v3.3.0/ESSNT-MUSIC-v3.3.0.apk",
                    "size": 21000000
                  }
                ]
              },
              {
                "tag_name": "v3.4.0",
                "name": "ESSNT MUSIC v3.4.0",
                "draft": false,
                "assets": [
                  {
                    "name": "ESSNT-MUSIC-v3.4.0.apk",
                    "url": "https://api.github.com/repos/owner/repo/releases/assets/202",
                    "browser_download_url": "https://github.com/owner/repo/releases/download/v3.4.0/ESSNT-MUSIC-v3.4.0.apk",
                    "size": 22000000
                  }
                ]
              }
            ]
        """.trimIndent()

        val publicBest = UpdaterApi.parseHighestGitHubReleaseFromJson(rawReleasesJson, hasAuthToken = false)
        assertEquals("3.4.0", publicBest?.version)
        assertEquals("https://github.com/owner/repo/releases/download/v3.4.0/ESSNT-MUSIC-v3.4.0.apk", publicBest?.apkUrl)

        val privateBest = UpdaterApi.parseHighestGitHubReleaseFromJson(rawReleasesJson, hasAuthToken = true)
        assertEquals("3.4.0", privateBest?.version)
        assertEquals("https://api.github.com/repos/owner/repo/releases/assets/202", privateBest?.apkUrl)
    }

    @Test
    fun youtubeApi_usesVerifiedTracksAndParsesInitialDataHtml() {
        val legacyBroken = YouTubeApi.LEGACY_BROKEN_VIDEO_IDS
        assertTrue(YouTubeApi.DEFAULT_LICENSED_TRACKS.none { it.videoId in legacyBroken })

        val sampleHtml = """
            <html><script>var ytInitialData = {"contents":{"twoColumnSearchResultsRenderer":{"primaryContents":{"sectionListRenderer":{"contents":[{"itemSectionRenderer":{"contents":[{"videoRenderer":{"videoId":"QlZNGcVfeF0","title":{"runs":[{"text":"Columbia - Quevedo"}]},"ownerText":{"runs":[{"text":"Quevedo"}]}}}]}}]}}}}};</script></html>
        """.trimIndent()
        val parsed = YouTubeApi.parseYtInitialDataFromHtml(sampleHtml, maxResults = 5)
        assertEquals(1, parsed.size)
        assertEquals("QlZNGcVfeF0", parsed.first().videoId)
        assertEquals("Columbia - Quevedo", parsed.first().title)
        assertEquals("https://i.ytimg.com/vi/QlZNGcVfeF0/hqdefault.jpg", parsed.first().thumbnailUrl)
    }
}

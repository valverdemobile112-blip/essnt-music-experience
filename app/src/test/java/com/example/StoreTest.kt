package com.example

import com.example.data.EssntStore
import com.example.data.EssntUiState
import com.example.data.UpdateCheckOutcome
import com.example.data.UpdateManifest
import com.example.data.UpdaterApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoreTest {
    @Test
    fun defaultConstants_areNonNull() {
        assertNotNull(EssntStore.DEFAULT_USER_ACCOUNT)
        assertEquals("umbertonicolas4@gmail.com", EssntStore.DEFAULT_USER_ACCOUNT.email)
        assertNotNull(EssntStore.DEFAULT_YOUTUBE_PROFILE)
        assertEquals("Nicolás Umberto", EssntStore.DEFAULT_YOUTUBE_PROFILE.title)
        assertTrue(EssntStore.DEFAULT_YOUTUBE_PLAYLISTS.isNotEmpty())
    }

    @Test
    fun uiState_initializesWithDefaults() {
        val state = EssntUiState(
            accounts = listOf(EssntStore.DEFAULT_USER_ACCOUNT),
            currentAccountId = EssntStore.DEFAULT_USER_ACCOUNT.id,
            ytProfile = EssntStore.DEFAULT_YOUTUBE_PROFILE,
            ytUserPlaylists = EssntStore.DEFAULT_YOUTUBE_PLAYLISTS
        )
        assertEquals("umbertonicolas4@gmail.com", state.currentAccount?.email)
        assertTrue(state.isYouTubeConnected)
        assertEquals(3, state.ytUserPlaylists.size)
    }

    @Test
    fun updater_detectsGitHubReposAndComparesVersionsCorrectly() {
        val repo1 = UpdaterApi.extractGitHubRepo("https://api.github.com/repos/valverdemobile112-blip/essnt-music-experience/releases/latest")
        val repo2 = UpdaterApi.extractGitHubRepo("https://github.com/valverdemobile112-blip/essnt-music-experience/releases")
        assertEquals("valverdemobile112-blip", repo1?.owner)
        assertEquals("essnt-music-experience", repo1?.repo)
        assertEquals(repo1, repo2)

        assertTrue(UpdaterApi.isNewerVersion("3.2.0", "3.1.0"))
        assertFalse(UpdaterApi.isNewerVersion("3.2.0", "3.2.0"))
        assertFalse(UpdaterApi.isNewerVersion("2.1.0", "3.2.0"))

        assertEquals("3.2.0", UpdaterApi.extractSemverVersion("v3.2.0", null))
        assertEquals("3.2.0", UpdaterApi.extractSemverVersion("main", "ESSNT MUSIC v3.2.0"))
        assertNull(UpdaterApi.extractSemverVersion("main", null))

        val sameRelease = UpdateManifest(
            version = "3.2.0",
            versionCode = 0,
            runtimeVersion = "3.2.0",
            releaseChannel = "Estable (GitHub Releases)",
            releaseDate = "2026-12-27",
            sizeLabel = "21 MB",
            summary = "ESSNT MUSIC v3.2.0",
            changelog = listOf("Notas"),
            apkUrl = "https://github.com/valverdemobile112-blip/essnt-music-experience/releases/download/v3.2.0/ESSNT-MUSIC-v3.2.0.apk"
        )
        val sameOutcome = UpdaterApi.evaluateManifestVersion(sameRelease, "3.2.0", 320)
        assertTrue(sameOutcome is UpdateCheckOutcome.UpToDate)

        val newerRelease = sameRelease.copy(version = "3.3.0")
        val newerOutcome = UpdaterApi.evaluateManifestVersion(newerRelease, "3.2.0", 320)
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
                "tag_name": "v3.1.0",
                "name": "ESSNT MUSIC v3.1.0",
                "draft": false,
                "assets": [
                  {
                    "name": "ESSNT-MUSIC-v3.1.0.apk",
                    "url": "https://api.github.com/repos/owner/repo/releases/assets/101",
                    "browser_download_url": "https://github.com/owner/repo/releases/download/v3.1.0/ESSNT-MUSIC-v3.1.0.apk",
                    "size": 21000000
                  }
                ]
              },
              {
                "tag_name": "v3.2.0",
                "name": "ESSNT MUSIC v3.2.0",
                "draft": false,
                "assets": [
                  {
                    "name": "ESSNT-MUSIC-v3.2.0.apk",
                    "url": "https://api.github.com/repos/owner/repo/releases/assets/202",
                    "browser_download_url": "https://github.com/owner/repo/releases/download/v3.2.0/ESSNT-MUSIC-v3.2.0.apk",
                    "size": 22000000
                  }
                ]
              }
            ]
        """.trimIndent()

        val publicBest = UpdaterApi.parseHighestGitHubReleaseFromJson(rawReleasesJson, hasAuthToken = false)
        assertEquals("3.2.0", publicBest?.version)
        assertEquals("https://github.com/owner/repo/releases/download/v3.2.0/ESSNT-MUSIC-v3.2.0.apk", publicBest?.apkUrl)

        val privateBest = UpdaterApi.parseHighestGitHubReleaseFromJson(rawReleasesJson, hasAuthToken = true)
        assertEquals("3.2.0", privateBest?.version)
        assertEquals("https://api.github.com/repos/owner/repo/releases/assets/202", privateBest?.apkUrl)
    }
}

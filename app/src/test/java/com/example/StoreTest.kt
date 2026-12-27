package com.example

import com.example.data.EssntStore
import com.example.data.EssntUiState
import com.example.data.UpdateCheckOutcome
import com.example.data.UpdateManifest
import com.example.data.UpdaterApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

        assertTrue(UpdaterApi.isNewerVersion("3.1.0", "3.0.0"))
        assertFalse(UpdaterApi.isNewerVersion("3.0.0", "3.0.0"))
        assertFalse(UpdaterApi.isNewerVersion("2.1.0", "3.0.0"))

        val sameRelease = UpdateManifest(
            version = "3.0.0",
            versionCode = 0,
            runtimeVersion = "3.0.0",
            releaseChannel = "Estable (GitHub Releases)",
            releaseDate = "2026-12-27",
            sizeLabel = "21 MB",
            summary = "ESSNT MUSIC v3.0.0",
            changelog = listOf("Notas"),
            apkUrl = "https://github.com/valverdemobile112-blip/essnt-music-experience/releases/download/v3.0.0/ESSNT-MUSIC-v3.0.0.apk"
        )
        val sameOutcome = UpdaterApi.evaluateManifestVersion(sameRelease, "3.0.0", 300)
        assertTrue(sameOutcome is UpdateCheckOutcome.UpToDate)

        val newerRelease = sameRelease.copy(version = "3.1.0")
        val newerOutcome = UpdaterApi.evaluateManifestVersion(newerRelease, "3.0.0", 300)
        assertTrue(newerOutcome is UpdateCheckOutcome.UpdateAvailable)
    }
}

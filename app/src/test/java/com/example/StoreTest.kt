package com.example

import com.example.data.EssntStore
import com.example.data.EssntUiState
import org.junit.Assert.assertEquals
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
}

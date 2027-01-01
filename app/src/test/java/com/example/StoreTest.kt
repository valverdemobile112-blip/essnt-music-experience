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

    @Test
    fun updater_filtersPrereleaseByChannelAndVerifiesSha256() {
        val releasesJson = """
            [
              {
                "tag_name": "v4.1.0-beta.1",
                "name": "ESSNT MUSIC v4.1.0-beta.1",
                "draft": false,
                "prerelease": true,
                "body": "versionCode: 410\nSHA-256: aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa",
                "assets": [
                  {
                    "name": "ESSNT-MUSIC-v4.1.0-beta.1.apk",
                    "browser_download_url": "https://github.com/owner/repo/releases/download/v4.1.0-beta.1/ESSNT-MUSIC-v4.1.0-beta.1.apk",
                    "size": 25000000
                  }
                ]
              },
              {
                "tag_name": "v4.0.0",
                "name": "ESSNT MUSIC v4.0.0",
                "draft": false,
                "prerelease": false,
                "body": "versionCode: 400",
                "assets": [
                  {
                    "name": "ESSNT-MUSIC-v4.0.0.apk",
                    "digest": "sha256:bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb",
                    "browser_download_url": "https://github.com/owner/repo/releases/download/v4.0.0/ESSNT-MUSIC-v4.0.0.apk",
                    "size": 24000000
                  }
                ]
              }
            ]
        """.trimIndent()

        val stable = UpdaterApi.parseHighestGitHubReleaseFromJson(releasesJson, channel = com.example.data.UpdateChannel.STABLE)
        val beta = UpdaterApi.parseHighestGitHubReleaseFromJson(releasesJson, channel = com.example.data.UpdateChannel.BETA)

        assertEquals("4.0.0", stable?.version)
        assertEquals(400, stable?.versionCode)
        assertEquals("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", stable?.sha256)
        assertEquals("4.1.0", beta?.version)
        assertTrue(beta?.isPrerelease == true)
        assertTrue(UpdaterApi.verifyFileSha256("bbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbbb", stable?.sha256))
        assertFalse(UpdaterApi.verifyFileSha256("cccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccccc", stable?.sha256))
    }

    @Test
    fun modules_enforcesCompatibilityAndIsolatesFailures() {
        val resolved = com.example.core.EssntModuleRegistry.resolveModules("4.0.0", setOf("essnt.stats"))
        val stats = resolved.first { it.id == "essnt.stats" }
        val flow = resolved.first { it.id == "essnt.flow" }
        assertEquals(com.example.core.ModuleStatus.DISABLED, stats.status)
        assertEquals(com.example.core.ModuleStatus.ACTIVE, flow.status)

        val oldCompat = com.example.core.EssntModuleRegistry.resolveModules("3.0.0", emptySet())
        val backupOld = oldCompat.first { it.id == "essnt.backup" }
        assertEquals(com.example.core.ModuleStatus.INCOMPATIBLE, backupOld.status)

        val recovered = com.example.core.EssntModuleRegistry.runSafely(
            com.example.core.EssntModuleId.FLOW,
            fallback = "ok"
        ) {
            error("simulated isolated crash")
        }
        assertEquals("ok", recovered)
    }

    @Test
    fun smartLibrary_detectsDuplicatesAndIncompleteMetadata() {
        val local = listOf(
            com.example.data.Track("1", "Mi Canción", emptyList(), "local", 180, localArtist = "Artista A", localAlbum = "Álbum 1"),
            com.example.data.Track("2", "Mi Canción (Live)", emptyList(), "local", 180, localArtist = "Artista A", localAlbum = "Música local")
        )
        val report = com.example.core.SmartLibraryAnalyzer.analyze(local, emptyList())
        assertEquals(1, report.duplicateLocalCount)
        assertEquals(1, report.incompleteCount)

        val (cleaned, removed) = com.example.core.SmartLibraryAnalyzer.removeDuplicateLocalTracks(local)
        assertEquals(1, cleaned.size)
        assertEquals(1, removed)
    }

    @Test
    fun backup_stripsSensitiveTokensAndRoundTripsFlowSessions() {
        val state = EssntUiState(
            userFirstName = "Sofía",
            githubUpdateToken = "ghp_should_never_export",
            settings = mapOf(
                "apariencia.tema" to "dark",
                "custom.api_token" to "secret_should_never_export"
            ),
            flowSessions = listOf(
                com.example.data.FlowSession(id = "f1", name = "Noche", mood = "Relax", localTrackIds = listOf("t1"))
            )
        )
        val json = com.example.core.EssntBackupManager.exportJson(state)
        assertFalse(json.contains("ghp_should_never_export"))
        assertFalse(json.contains("secret_should_never_export"))
        val restored = com.example.core.EssntBackupManager.parseBackup(json).getOrThrow()
        assertEquals("Sofía", restored.firstName)
        assertEquals("dark", restored.settings["apariencia.tema"])
        assertEquals(1, restored.flowSessions.size)
        assertEquals("Noche", restored.flowSessions.first().name)
    }

    @Test
    fun updater_detectsSameMajorMinorAndPatchVersions() {
        assertTrue(com.example.data.UpdaterApi.isNewerVersion("4.0.1", "4.0.0"))
        assertTrue(com.example.data.UpdaterApi.isNewerVersion("4.1", "4.0.0"))
        assertTrue(com.example.data.UpdaterApi.isNewerVersion("4.1.0", "4.0.0"))
        assertTrue(com.example.data.UpdaterApi.isNewerVersion("4.1.1", "4.0.0"))
        assertTrue(com.example.data.UpdaterApi.isNewerVersion("4.1.1", "4.1"))
        assertTrue(com.example.data.UpdaterApi.isNewerVersion("4.1.1", "4.1.0"))
        assertTrue(com.example.data.UpdaterApi.isNewerVersion("v4.1", "4.0.9"))
        assertFalse(com.example.data.UpdaterApi.isNewerVersion("4.1", "4.1.0"))
        assertFalse(com.example.data.UpdaterApi.isNewerVersion("4.1.1", "4.1.1"))
        assertFalse(com.example.data.UpdaterApi.isNewerVersion("4.0.9", "4.1.1"))
        assertEquals(0, com.example.data.UpdaterApi.compareVersions("v4.1", "4.1.0"))
    }

    @Test
    fun gesturesAndUltraAudioSettings_areConfiguredInSchema() {
        val state = EssntUiState()
        assertEquals(15, com.example.data.SettingsSchema.sections.size)
        val gestos = com.example.data.SettingsSchema.getSection("gestos")
        assertTrue(gestos != null)
        assertTrue(state.getSettingBool("gestos", "deslizarSiguiente"))
        assertTrue(state.getSettingBool("gestos", "deslizarEliminar"))
        assertTrue(state.getSettingBool("gestos", "deslizarReproductor"))
        assertTrue(state.getSettingBool("gestos", "hapticaGestos"))

        val wifiChoice = com.example.data.SettingsSchema.getItem("calidad", "wifi") as com.example.data.SettingItem.Choice
        assertTrue(wifiChoice.options.any { it.value == "ultra" })
        assertEquals("ultra", state.getSettingString("calidad", "wifi"))
        assertTrue(state.getSettingBool("calidad", "ultraDsp"))
        assertEquals("alto", state.getSettingString("calidad", "refuerzoVolumen"))
    }

    @Test
    fun dashboardApiOverride_preservesBuiltInKeyAndPlaylistSupportsYtTracks() {
        val originalBuiltIn = YouTubeApi.builtInApiKey
        try {
            YouTubeApi.setDashboardApiKeyOverride("AIzaCustomDashboardTestKey12345")
            assertEquals(originalBuiltIn, YouTubeApi.builtInApiKey)
            assertTrue(YouTubeApi.isConfigured)
        } finally {
            YouTubeApi.setDashboardApiKeyOverride(null)
            assertEquals(originalBuiltIn, YouTubeApi.builtInApiKey)
        }

        val ytTrack = com.example.data.YouTubeTrack(
            videoId = "QlZNGcVfeF0",
            title = "Columbia",
            channelTitle = "Quevedo",
            url = "https://www.youtube.com/watch?v=QlZNGcVfeF0"
        )
        val playlist = com.example.data.Playlist(
            id = "pl-custom",
            title = "Favoritas",
            description = "",
            owner = "Tú",
            trackIds = emptyList(),
            ytTracks = listOf(ytTrack)
        )
        assertEquals(1, playlist.ytTracks.size)
        assertEquals("QlZNGcVfeF0", playlist.ytTracks.first().videoId)

        val conn = com.example.data.DashboardApiConnection(
            id = "conn-1",
            provider = com.example.data.ApiProviderType.SPOTIFY,
            name = "Spotify",
            apiKeyOrToken = "client_id",
            connected = true,
            statusDetail = "Conectado"
        )
        assertEquals(com.example.data.ApiProviderType.SPOTIFY, conn.provider)
        assertTrue(conn.connected)
    }

    @Test
    fun ultraAudioActiveFlag_andVersionProgression_areConsistent() {
        val defaults = EssntUiState()
        assertTrue(defaults.isUltraAudioActive)

        val normalOnly = EssntUiState(
            settings = mapOf(
                "calidad.wifi" to "high",
                "calidad.datos" to "normal",
                "calidad.ultraDsp" to "false",
                "calidad.refuerzoVolumen" to "off"
            )
        )
        assertFalse(normalOnly.isUltraAudioActive)

        val boostOnly = normalOnly.copy(
            settings = normalOnly.settings + ("calidad.refuerzoVolumen" to "ultra")
        )
        assertTrue(boostOnly.isUltraAudioActive)
        assertTrue(UpdaterApi.isNewerVersion("7.0.0", "6.2.0"))
        assertFalse(UpdaterApi.isNewerVersion("7.0.0", "7.0.0"))
        assertEquals(0, defaults.activeYtDeck)
        assertNull(defaults.outgoingYouTubeTrack)
    }

    @Test
    fun replayStats_enforcesSingleArtistSingleSongSingleGenreAndPersonality() {
        assertEquals("Quevedo", com.example.data.ReplayStats.primaryArtistName("Quevedo feat. Mora - Columbia", "Quevedo - Topic"))
        assertEquals("Quevedo", com.example.data.ReplayStats.primaryArtistName("Columbia", "Quevedo & Mora - Topic"))
        assertEquals("Bad Bunny", com.example.data.ReplayStats.primaryArtistName("Tití Me Preguntó", "Bad BunnyVEVO"))
        assertEquals("Columbia", com.example.data.ReplayStats.cleanSongTitle("Quevedo - Columbia (Official Video)", "Quevedo"))
        assertEquals("Reggaetón", com.example.data.ReplayStats.singleGenreName("reggaeton"))

        val now = 1766918400000L // 2025-12-28
        val year = com.example.data.ReplayStats.yearAt(now)
        val t1 = com.example.data.YouTubeTrack("v1", "Quevedo - Columbia (Video Oficial)", "Quevedo - Topic", url = "https://youtu.be/v1")
        val t1Duplicate = com.example.data.YouTubeTrack("v1b", "Columbia (Audio)", "Quevedo & Mora", url = "https://youtu.be/v1b")
        val t2 = com.example.data.YouTubeTrack("v2", "Feid - Luna", "FeidVEVO", url = "https://youtu.be/v2")

        var plays = emptyList<com.example.data.ReplayPlay>()
        plays = com.example.data.ReplayStats.record(plays, t1, now, "reggaeton", enabled = true)
        plays = com.example.data.ReplayStats.record(plays, t1, now + 1000L, "reggaeton", enabled = true)
        plays = com.example.data.ReplayStats.record(plays, t1Duplicate, now + 2000L, "reggaeton", enabled = true)
        plays = com.example.data.ReplayStats.record(plays, t2, now + 3000L, "urbano", enabled = true)
        plays = com.example.data.ReplayStats.addListeningProgress(plays, "v1", year, deltaSec = 180L, durationSec = 180, markCompleted = true, enabled = true)

        val summary = com.example.data.ReplayStats.summarize(plays, year)
        assertEquals(2, summary.songs.size)
        assertEquals("Columbia", summary.songs.first().name)
        assertEquals("Quevedo", summary.songs.first().subtitle)
        assertEquals(3, summary.songs.first().count)
        assertEquals("Quevedo", summary.artists.first().name)
        assertEquals("Feid", summary.artists[1].name)
        assertFalse(summary.artists.any { it.name.contains("&") || it.name.contains("feat", ignoreCase = true) })
        assertTrue(summary.genres.isNotEmpty())
        assertEquals(3, summary.estimatedMinutes)
        assertEquals(3, summary.trackedMinutes)
        assertEquals("Oyente versátil", summary.personality.archetype)
        assertTrue(summary.personality.traits.contains("Pulso Urbano"))
    }

    @Test
    fun youtubeApi_progressiveQueriesDoNotForceOfficialAudioFirst() {
        val queries = YouTubeApi.buildProgressiveQueries("Milo J - Rara Vez")
        assertTrue(queries.isNotEmpty())
        assertEquals("Milo J - Rara Vez", queries.first())
        assertFalse(queries.first().contains("official audio", ignoreCase = true))
        val accented = YouTubeApi.buildProgressiveQueries("Canción de José")
        assertTrue(accented.any { it.equals("Cancion de Jose", ignoreCase = true) })
    }

    @Test
    fun youtubeApi_rankAndDeduplicateKeepsDistinctVariantsAndFiltersNoise() {
        val cands = listOf(
            com.example.data.CandidateTrack(
                track = com.example.data.YouTubeTrack("v1", "Bad Bunny - Tití Me Preguntó (Official Audio)", "Bad Bunny - Topic", url = "https://youtu.be/v1"),
                durationSec = 243
            ),
            com.example.data.CandidateTrack(
                track = com.example.data.YouTubeTrack("v2", "Bad Bunny - Titi Me Pregunto", "Random Uploader", url = "https://youtu.be/v2"),
                durationSec = 243
            ),
            com.example.data.CandidateTrack(
                track = com.example.data.YouTubeTrack("v3", "Bad Bunny - Tití Me Preguntó (Live at Coachella)", "Bad Bunny", url = "https://youtu.be/v3"),
                durationSec = 250
            ),
            com.example.data.CandidateTrack(
                track = com.example.data.YouTubeTrack("v4", "[Deleted video]", "Unknown", url = "https://youtu.be/v4"),
                durationSec = 0
            ),
            com.example.data.CandidateTrack(
                track = com.example.data.YouTubeTrack("v5", "Bad Bunny - Tití Me Preguntó 1 hour loop", "LoopChannel", url = "https://youtu.be/v5"),
                durationSec = 3600
            )
        )
        val ranked = YouTubeApi.rankAndDeduplicate(cands, "Tití Me Preguntó Bad Bunny", limit = 10)
        assertFalse(ranked.any { it.videoId == "v4" })
        assertEquals("v1", ranked.first().videoId)
        // Duplicate exact version collapsed, distinct live variant preserved
        assertTrue(ranked.any { it.videoId == "v3" })
        assertFalse(ranked.any { it.videoId == "v2" })
        // 1 hour loop ranked below real track or filtered
        if (ranked.any { it.videoId == "v5" }) {
            assertTrue(ranked.indexOfFirst { it.videoId == "v5" } > ranked.indexOfFirst { it.videoId == "v3" })
        }
    }

    @Test
    fun replayStats_tracksRealListeningTimeAndTop10AndCrossfadeRange() {
        val now = 1766918400000L
        val year = com.example.data.ReplayStats.yearAt(now)
        val tracks = (1..12).map { i ->
            com.example.data.YouTubeTrack("t$i", "Artista $i - Tema $i", "Artista $i", url = "https://youtu.be/t$i")
        }
        var plays = emptyList<com.example.data.ReplayPlay>()
        tracks.forEachIndexed { idx, t ->
            repeat(idx + 1) {
                plays = com.example.data.ReplayStats.record(plays, t, now + (idx * 3600_000L), "pop", enabled = true)
            }
            plays = com.example.data.ReplayStats.addListeningProgress(
                current = plays,
                videoId = t.videoId,
                year = year,
                deltaSec = 180L,
                durationSec = 200,
                markCompleted = true,
                enabled = true
            )
        }
        val summary = com.example.data.ReplayStats.summarize(plays, year)
        assertEquals(10, summary.top10Songs.size)
        assertEquals(10, summary.top10Artists.size)
        assertEquals(5, summary.songs.size)
        assertTrue(summary.usesTrackedDuration)
        assertEquals(36, summary.trackedMinutes)
        assertEquals(12, summary.completedPlays)
        assertTrue(summary.top10Albums.isEmpty()) // Never invents fake albums

        val crossfadeOption = com.example.data.SettingsSchema.sections
            .first { it.id == "reproduccion" }
            .groups
            .flatMap { it.items }
            .first { it.key == "crossfade" } as com.example.data.SettingItem.Choice
        assertEquals((0..12).map { it.toString() }, crossfadeOption.options.map { it.value })
    }

    @Test
    fun replayStats_largeHistorySummarizesQuicklyWithoutNestedSlowdown() {
        val now = 1766918400000L
        val year = com.example.data.ReplayStats.yearAt(now)
        val entries = (1..500).map { i ->
            val timestamps = (0 until 20).map { k -> now - (k * 86_400_000L) - (i * 1000L) }
            com.example.data.ReplayPlay(
                track = com.example.data.YouTubeTrack("v$i", "Artista ${i % 120} - Canción $i (Official Audio)", "Artista ${i % 120} - Topic", url = "https://youtu.be/v$i"),
                count = (i % 15) + 1,
                lastAt = now,
                genreId = if (i % 2 == 0) "pop" else "urbano",
                year = year,
                firstAt = timestamps.last(),
                playTimestamps = timestamps,
                totalListeningSec = 240L
            )
        }
        val t0 = System.nanoTime()
        val summary = com.example.data.ReplayStats.summarize(entries, year)
        val elapsedMs = (System.nanoTime() - t0) / 1_000_000L
        assertEquals(10, summary.top10Songs.size)
        assertEquals(10, summary.top10Artists.size)
        assertTrue("Expected summarize to be fast (< 1500ms) but took ${elapsedMs}ms", elapsedMs < 1500L)
    }

    @Test
    fun volumeLevels_support8ExtremeTiers() {
        val levels = listOf("indigencia", "aburrido", "bajo", "medio", "alto", "agresivo", "rompe_oido", "destroza_timpanos")
        levels.forEach { level ->
            val state = EssntUiState(
                settings = mapOf("calidad.refuerzoVolumen" to level)
            )
            assertEquals(level, state.getSettingString("calidad", "refuerzoVolumen"))
        }
    }

    @Test
    fun v10Features_storageFormattingAndPersistedMigrationWork() {
        assertEquals("0 MB", com.example.data.formatStorageBytes(0L))
        assertEquals("512 B", com.example.data.formatStorageBytes(512L))
        assertEquals("2 KB", com.example.data.formatStorageBytes(1536L))
        assertEquals("2.5 MB", com.example.data.formatStorageBytes(2_621_440L))

        val defaults = EssntUiState()
        assertNull(com.example.data.SettingsSchema.getItem("apariencia", "portadaAnimada"))
        assertTrue(defaults.getSettingBool("apariencia", "fondo"))
        assertTrue(defaults.downloadedPlaylists.isEmpty())
        assertEquals(0L, defaults.storageStats.totalBytes)

        val legacyPersistedJson = """{"onboardingCompleted":true,"liked":["t1"]}"""
        val jsonCodec = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
        val migrated = jsonCodec.decodeFromString<com.example.data.PersistedState>(legacyPersistedJson)
        assertTrue(migrated.onboardingCompleted)
        assertEquals(listOf("t1"), migrated.liked)
        assertTrue(migrated.downloadedPlaylists.isEmpty())
    }

    @Test
    fun audioFocusOwnership_andMediaSessionBridge_isolateYouTubeWebView() {
        assertFalse(com.example.data.shouldStoreManageAudioFocus(hasActiveYouTubeTrack = true))
        assertTrue(com.example.data.shouldStoreManageAudioFocus(hasActiveYouTubeTrack = false))

        var events = mutableListOf<String>()
        com.example.service.PlaybackServiceBridge.onPlay = { events.add("play") }
        com.example.service.PlaybackServiceBridge.onPause = { events.add("pause") }
        try {
            com.example.service.PlaybackServiceBridge.onPlay?.invoke()
            com.example.service.PlaybackServiceBridge.onPause?.invoke()
            assertEquals(listOf("play", "pause"), events)
        } finally {
            com.example.service.PlaybackServiceBridge.onPlay = null
            com.example.service.PlaybackServiceBridge.onPause = null
        }
    }
}

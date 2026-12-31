package com.example.vibemint

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.EssntUiState
import com.example.data.VibeMintCalendar

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VibeMintWebViewScreen(
    state: EssntUiState,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val year = remember { VibeMintCalendar.currentState().year }

    val allLikedVideos = remember(state.ytLiked, state.ytAccountLiked) {
        (state.ytLiked + state.ytAccountLiked).distinctBy { it.videoId }
    }

    val report = remember(state.replayPlays, allLikedVideos, state.favoriteGenres, state.favoriteArtists, year) {
        VibeMintEngine.buildAnnualRecap(
            replayPlays = state.replayPlays,
            likedVideos = allLikedVideos,
            favoriteGenres = state.favoriteGenres,
            favoriteArtists = state.favoriteArtists,
            targetYear = year
        )
    }

    val userName = state.userFirstName.ifBlank { "Amante de la música" }
    val totalMinutes = report.totalPlaybackMinutes.coerceAtLeast(1200)
    val archetype = report.identityArchetype.ifBlank { "Explorador Musical" }
    val archetypeDesc = report.identityDescription.ifBlank { "Disfrutás de la música en cada momento del día con un estilo único." }

    val topArtists = report.topArtists.take(5).map { it.name }
    val topSongs = report.topSongs.take(5).map { it.title }
    val topAlbums = report.topAlbums.take(5).map { it.title }
    val topGenres = report.topGenres.take(5).map { it.name }

    val artistsJs = topArtists.joinToString(",") { "\"${it.replace("\"", "\\\"")}\"" }
    val songsJs = topSongs.joinToString(",") { "\"${it.replace("\"", "\\\"")}\"" }
    val albumsJs = topAlbums.joinToString(",") { "\"${it.replace("\"", "\\\"")}\"" }
    val genresJs = topGenres.joinToString(",") { "\"${it.replace("\"", "\\\"")}\"" }

    val htmlContent = remember(userName, totalMinutes, archetype, archetypeDesc) {
        val rawHtml = runCatching {
            context.assets.open("vibemit-4.html").bufferedReader().use { it.readText() }
        }.getOrDefault("<html><body>Error loading vibeMIT 4</body></html>")

        rawHtml
            .replace("Hola, Nico", "Hola, $userName")
            .replace("Gracias por sentirla, Nico", "Gracias por sentirla, $userName")
            .replace("const MIN=38420", "const MIN=$totalMinutes")
            .replace("Explorador nocturno", archetype)
            .replace("Buscás sonidos nuevos y los disfrutás de noche.", archetypeDesc)
            .replace(
                "const T=(k,d)=>name(k,d);",
                """
                const REAL_ARTISTS = [$artistsJs];
                const REAL_SONGS = [$songsJs];
                const REAL_ALBUMS = [$albumsJs];
                const REAL_GENRES = [$genresJs];
                const T = (k, d) => {
                    if (d && d.includes('Artista') && REAL_ARTISTS.length > 0) return REAL_ARTISTS[k % REAL_ARTISTS.length];
                    if (d && d.includes('Canción') && REAL_SONGS.length > 0) return REAL_SONGS[k % REAL_SONGS.length];
                    if (d && d.includes('Álbum') && REAL_ALBUMS.length > 0) return REAL_ALBUMS[k % REAL_ALBUMS.length];
                    return name(k, d);
                };
                """.trimIndent()
            )
    }

    BackHandler {
        onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("vibemint_webview_screen")
    ) {
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        mediaPlaybackRequiresUserGesture = false
                        allowFileAccess = true
                        allowContentAccess = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        cacheMode = WebSettings.LOAD_DEFAULT
                    }
                    webViewClient = WebViewClient()
                    webChromeClient = WebChromeClient()
                    loadDataWithBaseURL("file:///android_asset/", htmlContent, "text/html", "UTF-8", null)
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .padding(16.dp)
                .align(Alignment.TopStart)
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .testTag("vibemint_webview_close_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Volver a VIBEATS",
                    tint = Color.White
                )
            }
        }
    }
}

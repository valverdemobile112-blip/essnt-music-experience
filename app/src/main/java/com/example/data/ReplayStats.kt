package com.example.data

import java.util.Calendar
import java.util.Locale

data class ReplayRank(
    val name: String,
    val subtitle: String = "",
    val count: Int,
    val track: YouTubeTrack
)

data class ReplayPersonality(
    val archetype: String,
    val headline: String,
    val description: String,
    val traits: List<String>
)

data class ReplaySummary(
    val songs: List<ReplayRank>,
    val artists: List<ReplayRank>,
    val albums: List<ReplayRank>,
    val genres: List<ReplayRank>,
    val total: Int,
    val unique: Int,
    val estimatedMinutes: Int,
    val personality: ReplayPersonality
)

/** Rankings count playback starts recorded by ESSNT, not YouTube's account history. */
object ReplayStats {
    const val MAX_ENTRIES = 2000
    fun yearAt(at: Long): Int = Calendar.getInstance().apply { timeInMillis = at }.get(Calendar.YEAR)
    fun entryYear(entry: ReplayPlay): Int = if (entry.year > 0) entry.year else yearAt(entry.lastAt)

    /** Extracts strictly ONE clean primary artist name (never multi-artist strings). */
    fun primaryArtistName(rawTitle: String, rawChannel: String): String {
        val (extractedArtist, _) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val cleaned = extractedArtist
            .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*(Official|Oficial|Music|Canal Oficial)$""", RegexOption.IGNORE_CASE), "")
            .trim()
        val firstOnly = cleaned
            .split(Regex("""\s*(?:,|&|\+|/|\by\b|\bfeat\.?\b|\bft\.?\b|\bwith\b|\bx\b|\bvs\.?\b)\s*""", RegexOption.IGNORE_CASE))
            .firstOrNull { it.isNotBlank() }
            ?.trim()
            .orEmpty()
        return firstOnly.ifBlank {
            rawChannel
                .replace(Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE), "")
                .replace(Regex("""VEVO$""", RegexOption.IGNORE_CASE), "")
                .trim()
        }
    }

    /** Extracts strictly ONE clean song title without noisy video tags or multiple variants. */
    fun cleanSongTitle(rawTitle: String, rawChannel: String): String {
        val (_, extractedTitle) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val base = extractedTitle.ifBlank { rawTitle }
        return base
            .replace(Regex("""\s*[\(\[](official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|mv|en vivo|live|clip|remastered|versión|version)[^)\]]*[\)\]]""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*\|\|.*$"""), "")
            .replace(Regex("""\s*[\|•].*$"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifBlank { rawTitle.trim() }
    }

    /** Ensures strictly ONE clean single genre name. */
    fun singleGenreName(genreId: String?): String? {
        val raw = Catalog.getGenre(genreId)?.name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return raw.split(",", "/", "&", "|").firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun record(
        current: List<ReplayPlay>,
        track: YouTubeTrack,
        at: Long,
        genreId: String?,
        enabled: Boolean
    ): List<ReplayPlay> {
        if (!enabled) return current
        val year = yearAt(at)
        val previous = current.firstOrNull { it.track.videoId == track.videoId && entryYear(it) == year }
        val next = ReplayPlay(
            track = track,
            count = (previous?.count ?: 0) + 1,
            lastAt = at,
            genreId = genreId ?: previous?.genreId,
            year = year,
            albumName = previous?.albumName
        )
        return (listOf(next) + current.filterNot {
            it.track.videoId == track.videoId && entryYear(it) == year
        }).take(MAX_ENTRIES)
    }

    fun computePersonality(
        total: Int,
        unique: Int,
        topArtist: ReplayRank?,
        topGenre: ReplayRank?
    ): ReplayPersonality {
        if (total == 0) {
            return ReplayPersonality(
                archetype = "Alma en Sintonía",
                headline = "Tu historia musical está por comenzar",
                description = "Cada canción que escuches en VIBEATS moldeará tu huella sonora única, tus artistas favoritos y el ritmo que te define.",
                traits = listOf("Inicio limpio", "Sin límites", "Descubrimiento")
            )
        }
        val varietyRatio = unique.toFloat() / total.coerceAtLeast(1).toFloat()
        val genreKey = topGenre?.name?.lowercase(Locale.ROOT).orEmpty()
        val (archetype, vibeTrait) = when {
            "reggaet" in genreKey || "urbano" in genreKey -> "Pulso Urbano" to "Energía imparable"
            "trap" in genreKey || "hip" in genreKey -> "Frecuencia Libre" to "Ritmo y actitud"
            "pop" in genreKey -> "Luminosidad Pop" to "Estribillos eternos"
            "electr" in genreKey -> "Voltaje Nocturno" to "Beats envolventes"
            "rock" in genreKey || "indie" in genreKey || "alternativa" in genreKey -> "Espíritu Auténtico" to "Guitarras y matices"
            "r&b" in genreKey || "latina" in genreKey -> "Melodía Cálida" to "Sentimiento profundo"
            "folk" in genreKey || "instrumental" in genreKey -> "Arquitecto Sereno" to "Escucha contemplativa"
            else -> "Selector Épico" to "Gusto versátil"
        }
        val loyaltyTrait = when {
            varietyRatio < 0.45f -> "Fiel a tus himnos"
            varietyRatio > 0.78f -> "Explorador incansable"
            else -> "Equilibrio perfecto"
        }
        val artistPart = topArtist?.let { " con ${it.name} liderando tu banda sonora" }.orEmpty()
        val genrePart = topGenre?.let { " dentro del universo ${it.name}" }.orEmpty()
        return ReplayPersonality(
            archetype = archetype,
            headline = "Tu música habla de pasión, ritmo e identidad propia",
            description = "Con $total reproducciones en $unique canciones distintas$genrePart$artistPart, tu forma de escuchar combina emoción directa y un sello personal inconfundible.",
            traits = listOf(vibeTrait, loyaltyTrait, "${unique} temas únicos")
        )
    }

    fun summarize(entries: List<ReplayPlay>, year: Int): ReplaySummary {
        val plays = entries.filter { entryYear(it) == year && it.count > 0 }

        // Top 5 Songs: strictly 1 distinct clean song per slot
        val songs = plays
            .map { p ->
                val cleanTitle = cleanSongTitle(p.track.title, p.track.channelTitle)
                val primaryArtist = primaryArtistName(p.track.title, p.track.channelTitle)
                val normKey = "${cleanTitle.lowercase(Locale.ROOT)}::${primaryArtist.lowercase(Locale.ROOT)}"
                Triple(normKey, cleanTitle to primaryArtist, p)
            }
            .groupBy { it.first }
            .values
            .map { group ->
                val representative = group.maxBy { it.third.count }
                val (cleanTitle, primaryArtist) = representative.second
                ReplayRank(
                    name = cleanTitle,
                    subtitle = primaryArtist,
                    count = group.sumOf { it.third.count },
                    track = representative.third.track
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })
            .take(5)

        // Top 5 Artists: strictly 1 primary artist per slot
        val artists = plays
            .mapNotNull { p ->
                val singleArtist = primaryArtistName(p.track.title, p.track.channelTitle)
                    .trim()
                    .takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                singleArtist to p
            }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values
            .map { group ->
                val representative = group.maxBy { it.second.count }
                ReplayRank(
                    name = representative.first,
                    subtitle = "Artista destacado",
                    count = group.sumOf { it.second.count },
                    track = representative.second.track
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })
            .take(5)

        // Top 5 Albums
        val albums = plays
            .mapNotNull { p ->
                p.albumName?.trim()?.takeIf { it.isNotEmpty() }?.let { album ->
                    album to p
                }
            }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values
            .map { group ->
                val representative = group.maxBy { it.second.count }
                val artist = primaryArtistName(representative.second.track.title, representative.second.track.channelTitle)
                ReplayRank(
                    name = representative.first,
                    subtitle = artist,
                    count = group.sumOf { it.second.count },
                    track = representative.second.track
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })
            .take(5)

        // Top 5 Genres: strictly 1 single genre per slot
        val genres = plays
            .mapNotNull { p ->
                singleGenreName(p.genreId)?.let { it to p }
            }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values
            .map { group ->
                val representative = group.maxBy { it.second.count }
                ReplayRank(
                    name = representative.first,
                    subtitle = "Género principal",
                    count = group.sumOf { it.second.count },
                    track = representative.second.track
                )
            }
            .sortedWith(compareByDescending<ReplayRank> { it.count }.thenBy { it.name })
            .take(5)

        val total = plays.sumOf { it.count }
        val unique = plays.map { it.track.videoId }.distinct().size
        val estimatedMinutes = (total * 3.3f).toInt()
        val personality = computePersonality(total, unique, artists.firstOrNull(), genres.firstOrNull())

        return ReplaySummary(
            songs = songs,
            artists = artists,
            albums = albums,
            genres = genres,
            total = total,
            unique = unique,
            estimatedMinutes = estimatedMinutes,
            personality = personality
        )
    }
}

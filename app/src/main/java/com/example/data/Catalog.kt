package com.example.data

import com.example.R
import java.util.Calendar
import kotlin.math.abs

object Catalog {
    val avatarRes: Int = R.drawable.cover_avatar

    val artists: List<Artist> = listOf(
        Artist("lia", "Lía Morán", "pop", "2,4 M", "Cantautora de la costa. Escribe canciones lentas sobre el mar, la niebla y las cosas que vuelven con la marea.", "marea"),
        Artist("kairo", "KAIRO", "urbano", "8,1 M", "Productor y voz del sur de la ciudad. Bajos pesados, luces de neón y estribillos que se quedan.", "neon"),
        Artist("onda", "Onda Norte", "indie", "640 K", "Trío de guitarras limpias y baterías secas, grabado casi siempre en una sola toma.", "grafito", emerging = true),
        Artist("vento", "Vento", "hiphop", "3,3 M", "Rimas de barrio sobre bases frías. Empezó grabando en la cancha donde todavía juega.", "calle"),
        Artist("sol", "Sol Ibarra", "folk", "910 K", "Voz y guitarra del desierto. Sus discos suenan a carretera larga y atardecer.", "ambar", emerging = true),
        Artist("novak", "NOVA K", "electronica", "5,7 M", "Electrónica de club con texturas de cristal. Sus sets duran hasta que amanece.", "vidrio"),
        Artist("altos", "Los Altos", "rock", "1,2 M", "Rock de montaña: amplificadores viejos, coros grandes y mucho frío.", "tierra", emerging = true),
        Artist("mila", "Mila Duarte", "rnb", "4,0 M", "R&B de terciopelo. Canta bajito y aun así llena el teatro.", "rojo")
    )

    val albums: List<Album> = listOf(
        Album("marea", "Marea Baja", "lia", 2026, "Álbum", R.drawable.cover_marea, "#1b4650"),
        Album("neon", "Neón Sur", "kairo", 2026, "Sencillo", R.drawable.cover_neon, "#7a1c4d"),
        Album("grafito", "Grafito", "onda", 2025, "Álbum", R.drawable.cover_grafito, "#4b4b50"),
        Album("calle", "Calle 9", "vento", 2026, "EP", R.drawable.cover_calle, "#1c3f80"),
        Album("ambar", "Ámbar", "sol", 2024, "Álbum", R.drawable.cover_ambar, "#7a3a12"),
        Album("vidrio", "Vidrio", "novak", 2026, "Álbum", R.drawable.cover_vidrio, "#3f2870"),
        Album("tierra", "Tierra Fría", "altos", 2025, "Álbum", R.drawable.cover_tierra, "#2f4a3a"),
        Album("rojo", "Rojo Lento", "mila", 2026, "EP", R.drawable.cover_rojo, "#6a1d14")
    )

    val tracks: List<Track> = listOf(
        Track("marea-1", "Faro", listOf("lia"), "marea", 218),
        Track("marea-2", "Sal en las manos", listOf("lia"), "marea", 201),
        Track("marea-3", "Vuelve la niebla", listOf("lia", "sol"), "marea", 247),
        Track("neon-1", "Neón Sur", listOf("kairo"), "neon", 176, explicit = true),
        Track("neon-2", "Luces de más", listOf("kairo", "mila"), "neon", 192, explicit = true),
        Track("neon-3", "Semáforo", listOf("kairo"), "neon", 164),
        Track("grafito-1", "Línea gris", listOf("onda"), "grafito", 233),
        Track("grafito-2", "Papel carbón", listOf("onda"), "grafito", 209),
        Track("grafito-3", "De espaldas", listOf("onda"), "grafito", 256),
        Track("calle-1", "Calle 9", listOf("vento"), "calle", 187, explicit = true),
        Track("calle-2", "Tablero", listOf("vento", "kairo"), "calle", 171, explicit = true),
        Track("calle-3", "Hora azul", listOf("vento"), "calle", 198),
        Track("ambar-1", "Duna", listOf("sol"), "ambar", 241),
        Track("ambar-2", "Ámbar", listOf("sol"), "ambar", 226),
        Track("ambar-3", "Kilómetro cero", listOf("sol", "altos"), "ambar", 263),
        Track("vidrio-1", "Astillas", listOf("novak"), "vidrio", 284),
        Track("vidrio-2", "Prisma", listOf("novak"), "vidrio", 312),
        Track("vidrio-3", "Cristal líquido", listOf("novak", "lia"), "vidrio", 297),
        Track("tierra-1", "Camino de tierra", listOf("altos"), "tierra", 229),
        Track("tierra-2", "Pinos", listOf("altos"), "tierra", 215),
        Track("tierra-3", "Tierra fría", listOf("altos"), "tierra", 274),
        Track("rojo-1", "Rojo lento", listOf("mila"), "rojo", 203),
        Track("rojo-2", "Telón", listOf("mila"), "rojo", 189, explicit = true),
        Track("rojo-3", "Silla vacía", listOf("mila", "onda"), "rojo", 236)
    )

    val genres: List<Genre> = listOf(
        Genre("trap", "Trap", "#5B1E49"),
        Genre("reggaeton", "Reggaetón", "#8C2B32"),
        Genre("hiphop", "Hip-hop", "#1C3F80"),
        Genre("rnb", "R&B", "#6A1D14"),
        Genre("pop", "Pop", "#1B4650"),
        Genre("electronica", "Electrónica", "#3F2870"),
        Genre("latina", "Música latina", "#9E4614"),
        Genre("alternativa", "Alternativa", "#3A4048"),
        Genre("instrumental", "Instrumental", "#2D3B3E"),
        Genre("urbano", "Urbano", "#7A1C4D"),
        Genre("rock", "Rock", "#2F4A3A"),
        Genre("folk", "Folk", "#7A3A12"),
        Genre("indie", "Indie", "#4B4B50")
    )

    val editorial: List<Playlist> = listOf(
        Playlist("ed-madrugada", "Madrugada", "Para cuando la ciudad ya se apagó.", "ESSNT MUSIC", listOf("marea-1", "vidrio-2", "rojo-1", "grafito-3", "calle-3", "marea-3", "rojo-3"), editorial = true),
        Playlist("ed-pulso", "Pulso urbano", "Lo que suena en la calle esta semana.", "ESSNT MUSIC", listOf("neon-1", "calle-1", "calle-2", "neon-2", "rojo-2", "neon-3"), editorial = true),
        Playlist("ed-ruta", "Carretera larga", "Guitarras, polvo y horizonte.", "ESSNT MUSIC", listOf("ambar-1", "tierra-1", "ambar-3", "tierra-3", "grafito-1", "ambar-2"), editorial = true),
        Playlist("ed-cristal", "Cristal", "Electrónica para concentrarse.", "ESSNT MUSIC", listOf("vidrio-1", "vidrio-3", "vidrio-2", "marea-2", "grafito-2"), editorial = true)
    )

    val radioStations: List<RadioStation> = listOf(
        RadioStation("rad-essnt-1", "ESSNT 1", "Selección continua editorial · 24/7", "Emisora", "#1C1C22", listOf("neon-1", "marea-1", "vidrio-2", "rojo-1", "calle-2", "ambar-1"), coverRes = R.drawable.cover_neon),
        RadioStation("rad-nocturna", "Frecuencia Nocturna", "R&B, electrónica suave y atmósferas", "Emisora", "#2A1F47", listOf("vidrio-3", "rojo-1", "marea-3", "grafito-3", "rojo-3"), coverRes = R.drawable.cover_vidrio),
        RadioStation("rad-pulso", "Pulso Calle", "Trap, hip-hop y urbano en rotación", "Género", "#6D1B44", listOf("neon-1", "calle-1", "calle-2", "neon-2", "neon-3"), coverRes = R.drawable.cover_calle),
        RadioStation("rad-costa", "Pop Costero", "Melodías claras y aire salado", "Género", "#1B4650", listOf("marea-1", "marea-2", "marea-3", "ambar-2"), coverRes = R.drawable.cover_marea),
        RadioStation("rad-horizonte", "Indie & Rock", "Guitarras secas y carretera abierta", "Género", "#2F4A3A", listOf("grafito-1", "tierra-1", "tierra-2", "ambar-3", "grafito-2"), coverRes = R.drawable.cover_tierra),
        RadioStation("rad-lia", "Radio de Lía Morán", "Canciones inspiradas en Marea Baja", "Artista", "#163940", listOf("marea-1", "marea-2", "vidrio-3", "rojo-1", "ambar-1"), artistId = "lia", coverRes = R.drawable.cover_marea),
        RadioStation("rad-kairo", "Radio de KAIRO", "Bajos profundos y luces de neón", "Artista", "#7A1C4D", listOf("neon-1", "neon-2", "calle-2", "rojo-2", "neon-3"), artistId = "kairo", coverRes = R.drawable.cover_neon),
        RadioStation("rad-novak", "Radio de NOVA K", "Cristal líquido y texturas de club", "Artista", "#3F2870", listOf("vidrio-1", "vidrio-2", "vidrio-3", "grafito-3"), artistId = "novak", coverRes = R.drawable.cover_vidrio)
    )

    val trendingIds: List<String> = listOf("neon-1", "calle-1", "vidrio-2", "rojo-1", "marea-1", "calle-2")

    private val sampleLyricsMap: Map<String, List<String>> = mapOf(
        "marea-1" to listOf(
            "Hay una luz que gira lejos",
            "y no me nombra todavía",
            "Yo cuento olas con los dedos",
            "tú cuentas noches en la orilla",
            "Faro, no me dejes sola",
            "que la niebla ya me sabe el nombre",
            "Faro, gira una vez más",
            "y dime dónde queda el norte",
            "Vuelve el agua, vuelve lenta",
            "vuelve todo lo que se llevó"
        ),
        "neon-1" to listOf(
            "Bajo la lluvia la calle es un espejo",
            "rosa en los charcos, humo en el reflejo",
            "Todo el sur encendido esta noche",
            "nadie pregunta, nadie reprocha",
            "Neón, neón, quédate prendido",
            "que si te apagas me quedo perdido",
            "Sube el bajo, tiembla la vereda",
            "lo que pasó en el sur, en el sur se queda",
            "Neón, neón, hasta que amanezca"
        ),
        "rojo-1" to listOf(
            "Se abre el telón despacio",
            "como quien no quiere despertar",
            "Hay una silla en el escenario",
            "y una canción a medio empezar",
            "Rojo lento, rojo lento",
            "así se quema lo que siento",
            "Baja la luz, quédate cerca",
            "que esta función no tiene vuelta",
            "Rojo lento, hasta el final"
        )
    )

    val defaultPlaylists: List<Playlist> = listOf(
        Playlist("pl-gustos", "Mis gustos", "Lo que más repito.", "nico.h", listOf("neon-2", "calle-2", "rojo-2", "vidrio-1", "marea-3", "ambar-1", "tierra-1", "grafito-1", "neon-3", "calle-3")),
        Playlist("pl-ruta", "Ruta nocturna", "Para manejar de noche.", "nico.h", listOf("vidrio-3", "marea-1", "rojo-3", "calle-1", "neon-1"))
    )

    fun defaultHistory(now: Long = System.currentTimeMillis()): List<HistoryEntry> {
        val hour = 3_600_000L
        return listOf(
            HistoryEntry("neon-1", now - (0.4 * hour).toLong()),
            HistoryEntry("calle-2", now - (1.1 * hour).toLong()),
            HistoryEntry("marea-1", now - 3 * hour),
            HistoryEntry("vidrio-2", now - 5 * hour),
            HistoryEntry("rojo-1", now - 22 * hour),
            HistoryEntry("ambar-1", now - 26 * hour),
            HistoryEntry("grafito-1", now - 49 * hour),
            HistoryEntry("tierra-3", now - 74 * hour)
        )
    }

    private val artistById = artists.associateBy { it.id }
    private val albumById = albums.associateBy { it.id }
    private val trackById = tracks.associateBy { it.id }
    private val genreById = genres.associateBy { it.id }

    fun getArtist(id: String?): Artist? = id?.let { artistById[it] }
    fun getAlbum(id: String?): Album? = id?.let { albumById[it] }
    fun getGenre(id: String?): Genre? = id?.let { genreById[it] }
    fun getTrack(id: String?, localTracks: List<Track> = emptyList()): Track? {
        if (id == null) return null
        return trackById[id] ?: localTracks.firstOrNull { it.id == id }
    }

    fun albumOf(track: Track): Album? = albumById[track.albumId]
    fun coverResOf(track: Track): Int = albumById[track.albumId]?.coverRes ?: R.drawable.cover_grafito
    fun tintOf(track: Track): String = albumById[track.albumId]?.tintHex ?: "#2B2B30"
    fun artistNames(track: Track): String {
        if (track.localArtist != null) return track.localArtist
        return track.artistIds.mapNotNull { artistById[it]?.name }.joinToString(", ").ifEmpty { "Artista local" }
    }

    fun albumTracks(albumId: String): List<Track> = tracks.filter { it.albumId == albumId }
    fun artistTracks(artistId: String): List<Track> = tracks.filter { artistId in it.artistIds }
    fun artistAlbums(artistId: String): List<Album> = albums.filter { it.artistId == artistId }
    fun genreTracks(genreId: String): List<Track> {
        val mapped = when (genreId) {
            "trap", "reggaeton", "latina" -> "urbano"
            "alternativa" -> "indie"
            "instrumental" -> "electronica"
            else -> genreId
        }
        return tracks.filter { track ->
            artistById[track.artistIds.firstOrNull()]?.genre == mapped
        }
    }

    fun sampleLyricsFor(trackId: String): LyricsResult? {
        val lines = sampleLyricsMap[trackId] ?: return null
        val track = trackById[trackId] ?: return null
        val step = (track.duration - 16).coerceAtLeast(10).toFloat() / lines.size.toFloat()
        val synced = lines.mapIndexed { i, text ->
            LyricLine(at = (8f + i * step), text = text)
        }
        return LyricsResult(synced = synced, plain = lines.joinToString("\n"), source = "Muestra ESSNT")
    }

    fun formatTime(seconds: Int): String {
        val s = seconds.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }

    fun totalLabel(ids: List<String>, localTracks: List<Track> = emptyList()): String {
        val total = ids.sumOf { getTrack(it, localTracks)?.duration ?: 0 }
        val h = total / 3600
        val m = ((total % 3600) / 60.0).toInt()
        return if (h > 0) "$h h $m min" else "$m min"
    }

    fun search(query: String, localTracks: List<Track> = emptyList(), userPlaylists: List<Playlist> = emptyList()): SearchResults {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return SearchResults()
        val allTracks = tracks + localTracks
        return SearchResults(
            tracks = allTracks.filter { it.title.lowercase().contains(q) || artistNames(it).lowercase().contains(q) },
            albums = albums.filter { it.title.lowercase().contains(q) },
            artists = artists.filter { it.name.lowercase().contains(q) || it.genre.lowercase().contains(q) },
            playlists = (editorial + userPlaylists).filter { it.title.lowercase().contains(q) || it.description.lowercase().contains(q) },
            genres = genres.filter { it.name.lowercase().contains(q) }
        )
    }

    fun formatMiles(n: Long): String {
        return abs(n).toString().reversed().chunked(3).joinToString(".").reversed()
    }

    fun timeAgo(at: Long, now: Long = System.currentTimeMillis()): String {
        val min = ((now - at) / 60_000L).coerceAtLeast(0L)
        if (min < 1L) return "ahora"
        if (min < 60L) return "hace $min min"
        val h = min / 60L
        if (h < 24L) return "hace $h h"
        val d = h / 24L
        return if (d == 1L) "ayer" else "hace $d días"
    }

    /** Replay annual edition is officially open Dec 1 – Jan 1. */
    fun isReplaySeasonActive(): Boolean {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) // 0 = Jan, 11 = Dec
        val day = cal.get(Calendar.DAY_OF_MONTH)
        return month == Calendar.DECEMBER || (month == Calendar.JANUARY && day == 1)
    }

    fun replaySeasonLabel(): String {
        return if (isReplaySeasonActive()) {
            "REPLAY 2026 disponible hasta el 1 de enero"
        } else {
            "Edición anterior · Nueva temporada disponible el 1 de diciembre"
        }
    }
}

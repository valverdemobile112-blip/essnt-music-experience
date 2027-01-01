package com.example.data

import java.util.Calendar
import java.util.Locale

data class ReplayRank(
    val name: String,
    val subtitle: String = "",
    val count: Int,
    val track: YouTubeTrack,
    val listeningSeconds: Long = 0L,
    val sharePercent: Int = 0
)

data class ReplayPersonality(
    val archetype: String,
    val headline: String,
    val description: String,
    val traits: List<String>
)

data class MonthlyReplayStat(
    val monthIndex: Int, // 0..11
    val label: String,
    val plays: Int,
    val minutes: Int,
    val topArtist: String?,
    val topGenre: String?,
    val topSong: String?
)

data class ReplayEvolution(
    val earlyLabel: String,
    val lateLabel: String,
    val earlyGenre: String?,
    val lateGenre: String?,
    val earlyArtist: String?,
    val lateArtist: String?,
    val summary: String,
    val hasShift: Boolean
)

data class ReplayRecords(
    val activeDays: Int,
    val longestStreakDays: Int,
    val peakDayLabel: String?,
    val peakDayPlays: Int,
    val peakMonthLabel: String?,
    val peakMonthPlays: Int,
    val mostRepeatedSong: ReplayRank?,
    val maxUniqueArtistsInMonth: Int,
    val uniqueArtistsCount: Int
)

data class ReplaySummary(
    val songs: List<ReplayRank>,
    val artists: List<ReplayRank>,
    val albums: List<ReplayRank>,
    val genres: List<ReplayRank>,
    val total: Int,
    val unique: Int,
    val estimatedMinutes: Int,
    val personality: ReplayPersonality,
    // VibeMint 2.0 extended 100% real-data analytics
    val top10Songs: List<ReplayRank> = songs,
    val top10Artists: List<ReplayRank> = artists,
    val top10Albums: List<ReplayRank> = albums,
    val trackedMinutes: Int = 0,
    val usesTrackedDuration: Boolean = false,
    val totalHours: Float = estimatedMinutes / 60f,
    val activeDays: Int = 0,
    val completedPlays: Int = 0,
    val firstSong: ReplayRank? = null,
    val newlyDiscoveredArtists: List<ReplayRank> = emptyList(),
    val returningArtists: List<ReplayRank> = emptyList(),
    val monthlyStats: List<MonthlyReplayStat> = emptyList(),
    val hourBuckets: List<Int> = List(24) { 0 },
    val dayPartCounts: Map<String, Int> = emptyMap(),
    val peakDayPart: String? = null,
    val evolution: ReplayEvolution? = null,
    val records: ReplayRecords? = null,
    val hasDetailedTimestamps: Boolean = false
)

/**
 * Rankings and VibeMint 2.0 insights strictly derived from real playbacks recorded by VIBEATS.
 * Never fabricates albums, timestamps, listening hours, or rankings.
 */
object ReplayStats {
    const val MAX_ENTRIES = 2000
    private const val MAX_TIMESTAMPS_PER_ENTRY = 24
    private val MonthShortLabels = listOf(
        "Ene", "Feb", "Mar", "Abr", "May", "Jun",
        "Jul", "Ago", "Sep", "Oct", "Nov", "Dic"
    )
    private val MonthFullLabels = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )

    private val TOPIC_SUFFIX_REGEX = Regex("""\s*-\s*Topic$""", RegexOption.IGNORE_CASE)
    private val VEVO_SUFFIX_REGEX = Regex("""VEVO$""", RegexOption.IGNORE_CASE)
    private val CHANNEL_NOISE_REGEX = Regex("""\s*(Official|Oficial|Music|Canal Oficial|Records|Entertainment|TV)$""", RegexOption.IGNORE_CASE)
    private val GENERIC_UPLOADER_WORDS = setOf(
        "lyrics", "letras", "letra", "lyric", "subtitulada", "subtitulado", "audio", "hits",
        "music", "musica", "música", "oficial", "official", "video", "videos", "clips",
        "hd", "4k", "karaoke", "remix", "nightcore", "slowed", "trending", "top", "radio",
        "playlist", "mix", "canal", "channel", "records", "entertainment", "tv", "vevo",
        "topic", "various artists", "varios artistas", "unknown", "desconocido", "youtube"
    )
    private val INVALID_ALBUM_NAMES = setOf(
        "single", "sencillo", "ep", "album", "álbum", "unknown", "desconocido",
        "greatest hits", "varios", "various", "audio", "video", "official audio"
    )
    private val ARTIST_SPLIT_REGEX = Regex("""\s*(?:,|&|\+|/|\by\b|\bfeat\.?\b|\bft\.?\b|\bwith\b|\bx\b|\bvs\.?\b)\s*""", RegexOption.IGNORE_CASE)
    private val SONG_NOISE_REGEX = Regex(
        """\s*[\(\[](official|oficial|audio|video|lyric|lyrics|letra|visualizer|hd|4k|video oficial|mv|en vivo|live|clip|remastered|versión|version|sub\.?\s*español|subtitulad[ao])[^)\]]*[\)\]]""",
        RegexOption.IGNORE_CASE
    )
    private val SONG_DOUBLE_PIPE_REGEX = Regex("""\s*\|\|.*$""")
    private val SONG_PIPE_BULLET_REGEX = Regex("""\s*[\|•].*$""")
    private val MULTI_SPACE_REGEX = Regex("""\s+""")

    fun yearAt(at: Long): Int = Calendar.getInstance().apply { timeInMillis = at }.get(Calendar.YEAR)
    fun entryYear(entry: ReplayPlay): Int = if (entry.year > 0) entry.year else yearAt(entry.lastAt)

    private fun entryYearFast(entry: ReplayPlay, cal: Calendar): Int {
        if (entry.year > 0) return entry.year
        cal.timeInMillis = entry.lastAt
        return cal.get(Calendar.YEAR)
    }

    /** Formats exact real listening time without simulated inflation. */
    fun formatListeningDuration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        if (safe < 60L) return "${safe} s"
        val totalMin = safe / 60L
        val remSec = safe % 60L
        if (totalMin < 60L) {
            return if (remSec == 0L) "$totalMin min" else "$totalMin min ${remSec} s"
        }
        val hours = totalMin / 60L
        val remMin = totalMin % 60L
        return if (remMin == 0L) "$hours h" else "$hours h $remMin min"
    }

    private fun isGenericUploader(name: String): Boolean {
        val clean = name.trim().lowercase(Locale.ROOT)
        if (clean.length < 2) return true
        if (clean in GENERIC_UPLOADER_WORDS) return true
        val tokens = clean.split(Regex("""\s+""")).filter { it.isNotBlank() }
        return tokens.isNotEmpty() && tokens.all { it in GENERIC_UPLOADER_WORDS }
    }

    /** Extracts strictly ONE clean official primary artist name (skips generic uploaders like Lyrics/VEVO/Topic). */
    fun primaryArtistName(rawTitle: String, rawChannel: String): String {
        val (extractedArtist, _) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val cleaned = extractedArtist
            .replace(TOPIC_SUFFIX_REGEX, "")
            .replace(VEVO_SUFFIX_REGEX, "")
            .replace(CHANNEL_NOISE_REGEX, "")
            .trim()
        val firstOnly = cleaned
            .split(ARTIST_SPLIT_REGEX)
            .firstOrNull { it.isNotBlank() && !isGenericUploader(it) }
            ?.trim()
            .orEmpty()
        if (firstOnly.isNotBlank() && !isGenericUploader(firstOnly)) return firstOnly

        val channelFallback = rawChannel
            .replace(TOPIC_SUFFIX_REGEX, "")
            .replace(VEVO_SUFFIX_REGEX, "")
            .replace(CHANNEL_NOISE_REGEX, "")
            .trim()
        return if (channelFallback.isNotBlank() && !isGenericUploader(channelFallback)) {
            channelFallback
        } else {
            cleaned.ifBlank { channelFallback }
        }
    }

    /** Extracts strictly ONE clean official song title without noisy video tags or multiple variants. */
    fun cleanSongTitle(rawTitle: String, rawChannel: String): String {
        val (_, extractedTitle) = YouTubeApi.extractArtistAndTitle(rawTitle, rawChannel)
        val base = extractedTitle.ifBlank { rawTitle }
        return base
            .replace(SONG_NOISE_REGEX, "")
            .replace(SONG_DOUBLE_PIPE_REGEX, "")
            .replace(SONG_PIPE_BULLET_REGEX, "")
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
            .ifBlank { rawTitle.trim() }
    }

    /** True only when albumName looks like a real album rather than a single/placeholder duplicating the song title. */
    fun isValidOfficialAlbum(albumName: String?, cleanSongTitle: String): Boolean {
        val cleanAlbum = albumName?.trim()?.takeIf { it.length >= 2 } ?: return false
        val low = cleanAlbum.lowercase(Locale.ROOT)
        if (low in INVALID_ALBUM_NAMES) return false
        if (low.endsWith("- single") || low.endsWith("(single)") || low.endsWith("[single]")) return false
        val normalizedAlbum = low.replace(Regex("""[^\p{L}\p{N}]"""), "")
        val normalizedSong = cleanSongTitle.trim().lowercase(Locale.ROOT).replace(Regex("""[^\p{L}\p{N}]"""), "")
        if (normalizedAlbum.isEmpty()) return false
        if (normalizedSong.isNotEmpty() && normalizedAlbum == normalizedSong) return false
        return true
    }

    /** Ensures strictly ONE clean single genre name. */
    fun singleGenreName(genreId: String?): String? {
        val raw = Catalog.getGenre(genreId)?.name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return raw.split(",", "/", "&", "|").firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    }

    /** Smart genre classifier that accurately separates Reggaetón vs Pop and Trap vs Hip-Hop. */
    fun classifyGenre(artist: String, title: String, fallbackGenreId: String? = null): String? {
        val a = artist.lowercase(Locale.ROOT)
        val t = title.lowercase(Locale.ROOT)
        val combined = "$a $t"

        // 1. Explicit strong style keywords in title/channel
        when {
            Regex("""\b(reggaet[oó]n|perreo|dembow|neoperreo)\b""").containsMatchIn(combined) -> return "Reggaetón"
            Regex("""\b(trap|drill|plug|rage)\b""").containsMatchIn(combined) -> return "Trap"
            Regex("""\b(hip[\s-]?hop|boom[\s-]?bap|rap\b|freestyle|cypher)\b""").containsMatchIn(combined) -> return "Hip-Hop"
            Regex("""\b(cumbia|cuarteto|ranchera|chicha)\b""").containsMatchIn(combined) -> return "Cumbia"
            Regex("""\b(salsa|bachata|merengue|bolero|corrido|tumbado|banda|norte[nñ]o)\b""").containsMatchIn(combined) -> return "Música latina"
            Regex("""\b(techno|house|edm|trance|dubstep|electro|phonk|synthwave|dnb|drum\s*&\s*bass)\b""").containsMatchIn(combined) -> return "Electrónica"
            Regex("""\b(metal|punk|grunge|hardcore|rock)\b""").containsMatchIn(combined) -> return "Rock"
            Regex("""\b(r&b|rnb|neo[\s-]?soul|soul)\b""").containsMatchIn(combined) -> return "R&B"
            Regex("""\b(lo[\s-]?fi|instrumental|soundtrack|ost|piano\s*solo|ambient|cl[aá]sica)\b""").containsMatchIn(combined) -> return "Instrumental"
            Regex("""\b(indie|shoegaze|dream\s*pop)\b""").containsMatchIn(combined) -> return "Indie"
            Regex("""\b(folk|ac[uú]stic[ao]|trova|chacarera|zamba)\b""").containsMatchIn(combined) -> return "Folk"
        }

        // 2. High-precision artist dictionaries (prevents confusing Reggaetón↔Pop and Trap↔Hip-Hop)
        val reggaetonArtists = setOf(
            "bad bunny", "daddy yankee", "don omar", "j balvin", "karol g", "feid", "ferxxo",
            "rauw alejandro", "ozuna", "maluma", "nicky jam", "wisin", "yandel", "wisin & yandel",
            "plan b", "tego calderón", "tego calderon", "chencho corleone", "sech", "myke towers",
            "mora", "ryan castro", "blessd", "jhayco", "jhay cortez", "arcángel", "arcangel",
            "zion", "lennox", "farruko", "ivy queen", "el alfa", "manuel turizo", "young miko",
            "tokischa", "yailin", "ñengo flow", "nengo flow", "de la ghetto", "jowell", "randy",
            "tito el bambino", "alexis", "fido", "hector el father", "baby rasta", "dalex",
            "justin quiles", "lenny tavárez", "lenny tavarez", "alvaro diaz", "álvaro díaz",
            "floyymenor", "cris mj", "pablo chill-e", "standly", "beele", "beéle", "maria becerra",
            "maría becerra", "becky g", "natti natasha", "anitta", "kapo", "saiko", "quevedo"
        )
        val trapArtists = setOf(
            "duki", "khea", "cazzu", "neo pistea", "ysy a", "lit killah", "tiago pzk",
            "eladio carrión", "eladio carrion", "bryant myers", "luar la l", "hades66",
            "anuel aa", "anuel", "travis scott", "playboi carti", "lil uzi vert", "future",
            "21 savage", "metro boomin", "yeat", "gunna", "lil baby", "migos", "young thug",
            "kodak black", "juice wrld", "xxxtentacion", "polo g", "lil durk", "pop smoke",
            "don toliver", "ken carson", "destroy lonely", "chief keef", "gucci mane",
            "nle choppa", "central cee", "milo j", "bhavi", "seven kayne", "cro", "c.r.o",
            "nicki nicole", "dei v", "omar courtz", "rojuu", "kidd keo", "yung beef",
            "bad gyal", "morad", "beny jr", "eladio", "darelli", "noriel", "almighty"
        )
        val hipHopArtists = setOf(
            "kendrick lamar", "j. cole", "j cole", "drake", "eminem", "kanye west", "ye",
            "jay-z", "jay z", "nas", "2pac", "tupac", "notorious b.i.g.", "biggie", "snoop dogg",
            "dr. dre", "50 cent", "tyler, the creator", "tyler the creator", "a\$ap rocky",
            "asap rocky", "kid cudi", "mac miller", "outkast", "lil wayne", "nicki minaj",
            "residente", "calle 13", "canserbero", "trueno", "wos", "acru", "kase.o", "kase o",
            "nach", "sfdk", "toteking", "santa fe klan", "aleman", "alemán", "gera mx",
            "busta rhymes", "wu-tang clan", "mf doom", "joey badass", "denzel curry",
            "baby keem", "vince staples", "freddie gibbs", "schoolboy q", "logic", "nf"
        )
        val popArtists = setOf(
            "taylor swift", "dua lipa", "ariana grande", "billie eilish", "olivia rodrigo",
            "harry styles", "justin bieber", "bruno mars", "ed sheeran", "katy perry",
            "lady gaga", "miley cyrus", "sabrina carpenter", "chappell roan", "shawn mendes",
            "camila cabello", "tini", "emilia", "lali", "aitana", "sebastián yatra",
            "sebastian yatra", "camilo", "morat", "shakira", "michael jackson", "madonna",
            "britney spears", "rihanna", "beyoncé", "beyonce", "adele", "sia", "charli xcx",
            "gracie abrams", "tate mcrae", "benson boone", "doja cat", "selena gomez",
            "demi lovato", "sam smith", "halsey", "lorde", "troye sivan", "carly rae jepsen"
        )
        val rnbArtists = setOf(
            "the weeknd", "sza", "frank ocean", "daniel caesar", "brent faiyaz", "summer walker",
            "h.e.r.", "bryson tiller", "usher", "alicia keys", "chris brown", "khalid",
            "giveon", "kehlani", "steve lacy", "joji", "anderson .paak", "kali uchis",
            "partynextdoor", "tory lanez", "miguel", "erykah badu", "d'angelo", "solange"
        )
        val electronicArtists = setOf(
            "daft punk", "calvin harris", "david guetta", "avicii", "skrillex", "marshmello",
            "tiësto", "tiesto", "martin garrix", "kygo", "fisher", "fred again..", "fred again",
            "zedd", "alan walker", "diplo", "peggy gou", "disclosure", "deadmau5",
            "armin van buuren", "swedish house mafia", "alesso", "illenium", "flume", "rufus du sol",
            "rüfüs du sol", "kaytranada", "boris brejcha", "charlotte de witte", "anyma"
        )
        val rockArtists = setOf(
            "queen", "nirvana", "metallica", "pink floyd", "led zeppelin", "ac/dc", "guns n' roses",
            "foo fighters", "red hot chili peppers", "linkin park", "green day", "coldplay",
            "soda stereo", "gustavo cerati", "patricio rey", "los redondos", "andrés calamaro",
            "andres calamaro", "charly garcía", "charly garcia", "fito páez", "fito paez",
            "spinetta", "babasónicos", "babasonicos", "enjambre", "zoé", "zoe", "maná", "mana",
            "héroes del silencio", "extremoduro", "arctic monkeys", "the strokes", "radiohead",
            "muse", "paramore", "my chemical romance", "blink-182", "the beatles", "rolling stones",
            "system of a down", "slipknot", "korn", "deftones", "oasis", "blur", "u2",
            "la renga", "divididos", "los piojos", "intoxicados", "viejas locas", "callejeros"
        )
        val cumbiaArtists = setOf(
            "los ángeles azules", "los angeles azules", "ráfaga", "rafaga", "damas gratis",
            "grupo frontera", "ke personajes", "la delio valdez", "los palmeras", "gilda",
            "luck ra", "la k'onga", "la konga", "ulises bueno", "euge quevedo", "q' lokura",
            "valentino merlo", "marama", "rombai", "cumbia ninja", "mala fama", "la joaqui",
            "l-gante", "amar azul", "karina", "yerba brava", "pibes chorros"
        )
        val latinArtists = setOf(
            "romeo santos", "aventura", "prince royce", "marc anthony", "héctor lavoe",
            "hector lavoe", "rubén blades", "frankie ruiz", "juan luis guerra", "carlos vives",
            "luis miguel", "josé josé", "jose jose", "juan gabriel", "christian nodal",
            "peso pluma", "junior h", "natanael cano", "fuerza regida", "eslabon armado",
            "carin león", "carin leon", "luis r conriquez", "banda ms", "grupo firme",
            "xavi", "gabito ballesteros", "oscar maydon", "tito double p", "neton vega"
        )
        val indieArtists = setOf(
            "tame impala", "lana del rey", "cigarettes after sex", "mac demarco", "clairo",
            "mitski", "rex orange county", "gorillaz", "twenty one pilots", "imagine dragons",
            "kevin kaarl", "ed maverick", "natalia lafourcade", "mon laferte", "conociendo rusia",
            "el mató a un policía motorizado", "cuarteto de nos", "phoebe bridgers", "the 1975",
            "vampire weekend", "wallows", "cuco", "the neighbourhood", "boy pablo", "humbe"
        )

        fun matchesAny(set: Set<String>): Boolean = set.any { key ->
            a == key || a.contains(key) || (key.length >= 5 && t.contains(key))
        }

        return when {
            matchesAny(trapArtists) -> "Trap"
            matchesAny(reggaetonArtists) -> "Reggaetón"
            matchesAny(hipHopArtists) -> "Hip-Hop"
            matchesAny(rnbArtists) -> "R&B"
            matchesAny(cumbiaArtists) -> "Cumbia"
            matchesAny(latinArtists) -> "Música latina"
            matchesAny(electronicArtists) -> "Electrónica"
            matchesAny(rockArtists) -> "Rock"
            matchesAny(indieArtists) -> "Indie"
            matchesAny(popArtists) -> "Pop"
            "bizarrap" in combined || "bzrp" in combined -> "Trap"
            else -> singleGenreName(fallbackGenreId)
        }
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
        val baseFirst = previous?.firstAt?.takeIf { it > 0L } ?: previous?.lastAt?.takeIf { it > 0L } ?: at
        val mergedTimestamps = buildList {
            if (previous != null) addAll(previous.playTimestamps)
            add(at)
        }.filter { it > 0L }.distinct().takeLast(MAX_TIMESTAMPS_PER_ENTRY)

        val next = ReplayPlay(
            track = track,
            count = (previous?.count ?: 0) + 1,
            lastAt = at,
            genreId = genreId ?: previous?.genreId,
            year = year,
            albumName = previous?.albumName,
            firstAt = minOf(baseFirst, at),
            playTimestamps = mergedTimestamps,
            totalListeningSec = previous?.totalListeningSec ?: 0L,
            durationSec = previous?.durationSec ?: 0,
            completedCount = previous?.completedCount ?: 0
        )
        return (listOf(next) + current.filterNot {
            it.track.videoId == track.videoId && entryYear(it) == year
        }).take(MAX_ENTRIES)
    }

    /** Adds real accumulated listening seconds and optional completion mark for the currently playing song. */
    fun addListeningProgress(
        current: List<ReplayPlay>,
        videoId: String,
        year: Int,
        deltaSec: Long,
        durationSec: Int,
        markCompleted: Boolean,
        enabled: Boolean
    ): List<ReplayPlay> {
        if (!enabled || (deltaSec <= 0L && !markCompleted && durationSec <= 0)) return current
        val idx = current.indexOfFirst { it.track.videoId == videoId && entryYear(it) == year }
        if (idx < 0) return current
        val prev = current[idx]
        val updated = prev.copy(
            totalListeningSec = prev.totalListeningSec + deltaSec.coerceAtLeast(0L),
            durationSec = if (durationSec > 0) durationSec else prev.durationSec,
            completedCount = if (markCompleted) prev.completedCount + 1 else prev.completedCount
        )
        return current.toMutableList().apply { set(idx, updated) }
    }

    fun computePersonality(
        total: Int,
        unique: Int,
        topArtist: ReplayRank?,
        topGenre: ReplayRank?,
        peakDayPart: String? = null,
        uniqueArtists: Int = 0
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
        val artistShare = if (topArtist != null) topArtist.count.toFloat() / total.coerceAtLeast(1).toFloat() else 0f
        val genreKey = topGenre?.name?.lowercase(Locale.ROOT).orEmpty()
        val behaviorArchetype = when {
            peakDayPart == "Madrugada" && total >= 5 -> "Melómano nocturno"
            varietyRatio < 0.36f && total >= 6 -> "Repetidor profesional"
            artistShare >= 0.42f && total >= 5 -> "Fan incondicional"
            varietyRatio > 0.78f && unique >= 5 -> "Explorador musical"
            uniqueArtists >= 10 -> "Descubridor de artistas"
            else -> "Oyente versátil"
        }
        val vibeTrait = when {
            "reggaet" in genreKey || "urbano" in genreKey -> "Pulso Urbano"
            "trap" in genreKey || "hip" in genreKey -> "Frecuencia Libre"
            "pop" in genreKey -> "Energía Pop"
            "electr" in genreKey -> "Voltaje Nocturno"
            "rock" in genreKey || "indie" in genreKey || "alternativa" in genreKey -> "Espíritu Auténtico"
            "r&b" in genreKey || "latina" in genreKey -> "Melodía Cálida"
            "folk" in genreKey || "instrumental" in genreKey -> "Escucha Serena"
            else -> "Gusto Abierto"
        }
        val loyaltyTrait = when {
            varietyRatio < 0.45f -> "Fiel a tus himnos"
            varietyRatio > 0.78f -> "Cazador de novedades"
            else -> "Equilibrio perfecto"
        }
        val artistPart = topArtist?.let { " con ${it.name} liderando tu banda sonora" }.orEmpty()
        val genrePart = topGenre?.let { " dentro del universo ${it.name}" }.orEmpty()
        return ReplayPersonality(
            archetype = behaviorArchetype,
            headline = "Tu música revela tu ritmo, constancia e identidad",
            description = "Con $total reproducciones en $unique canciones distintas$genrePart$artistPart, tu perfil refleja cómo escuchas música de verdad.",
            traits = listOfNotNull(
                vibeTrait,
                loyaltyTrait,
                peakDayPart?.let { "Horario: $it" },
                "$unique temas únicos"
            ).take(4)
        )
    }

    private fun dayPartOf(hour: Int): String = when (hour) {
        in 0..5 -> "Madrugada"
        in 6..11 -> "Mañana"
        in 12..18 -> "Tarde"
        else -> "Noche"
    }

    private fun dayKey(ts: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.DAY_OF_YEAR)}"
    }

    private fun formatDayLabel(ts: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = ts }
        val day = c.get(Calendar.DAY_OF_MONTH)
        val mon = MonthShortLabels.getOrElse(c.get(Calendar.MONTH)) { "" }
        return "$day $mon"
    }

    private fun computeLongestStreak(dayNumbers: List<Int>): Int {
        if (dayNumbers.isEmpty()) return 0
        val sorted = dayNumbers.distinct().sorted()
        var best = 1
        var cur = 1
        for (i in 1 until sorted.size) {
            if (sorted[i] == sorted[i - 1] + 1) {
                cur++
                if (cur > best) best = cur
            } else {
                cur = 1
            }
        }
        return best
    }

    fun summarize(entries: List<ReplayPlay>, year: Int): ReplaySummary {
        val cal = Calendar.getInstance()
        val priorYearArtists = HashSet<String>()
        val yearPlays = mutableListOf<ReplayPlay>()

        for (entry in entries) {
            if (entry.count <= 0) continue
            val ey = entryYearFast(entry, cal)
            if (ey == year) {
                yearPlays.add(entry)
            } else if (ey < year) {
                val a = primaryArtistName(entry.track.title, entry.track.channelTitle).lowercase(Locale.ROOT)
                if (a.isNotBlank()) priorYearArtists.add(a)
            }
        }

        // Single-pass parse for every play in the target year (eliminates repeated regex parsing)
        data class ParsedPlay(
            val play: ReplayPlay,
            val cleanTitle: String,
            val artist: String,
            val artistKey: String,
            val genre: String?
        )

        val parsed = yearPlays.map { p ->
            val cleanTitle = cleanSongTitle(p.track.title, p.track.channelTitle)
            val artist = primaryArtistName(p.track.title, p.track.channelTitle)
            val artistKey = artist.lowercase(Locale.ROOT)
            val genre = classifyGenre(artist, cleanTitle, p.genreId)
            ParsedPlay(p, cleanTitle, artist, artistKey, genre)
        }

        val total = yearPlays.sumOf { it.count }
        val unique = yearPlays.map { it.track.videoId }.distinct().size
        val completedPlays = yearPlays.sumOf { it.completedCount }
        val totalTrackedSec = yearPlays.sumOf { it.totalListeningSec }
        val trackedMinutes = (totalTrackedSec / 60L).toInt()
        val estimatedMinutes = trackedMinutes
        val usesTrackedDuration = true

        // Top 10 & Top 5 Songs: ranked strictly by real listeningSeconds (count as tie-breaker)
        val allSongs = parsed
            .groupBy { "${it.cleanTitle.lowercase(Locale.ROOT)}::${it.artistKey}" }
            .values
            .map { group ->
                val representative = group.maxBy { it.play.totalListeningSec * 1000L + it.play.count }
                val sumCount = group.sumOf { it.play.count }
                val sumSec = group.sumOf { it.play.totalListeningSec }
                val share = if (totalTrackedSec > 0L) {
                    ((sumSec.toFloat() / totalTrackedSec.toFloat()) * 100f).toInt().coerceIn(0, 100)
                } else {
                    ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                }
                ReplayRank(
                    name = representative.cleanTitle,
                    subtitle = representative.artist,
                    count = sumCount,
                    track = representative.play.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(
                compareByDescending<ReplayRank> { it.listeningSeconds }
                    .thenByDescending { it.count }
                    .thenBy { it.name }
            )

        val songsTop10 = allSongs.take(10)
        val songsTop5 = allSongs.take(5)

        // Top 10 & Top 5 Artists: official primary artist ranked by real listeningSeconds
        val allArtists = parsed
            .filter { it.artistKey.isNotEmpty() }
            .groupBy { it.artistKey }
            .values
            .map { group ->
                val representative = group.maxBy { it.play.totalListeningSec * 1000L + it.play.count }
                val sumCount = group.sumOf { it.play.count }
                val sumSec = group.sumOf { it.play.totalListeningSec }
                val share = if (totalTrackedSec > 0L) {
                    ((sumSec.toFloat() / totalTrackedSec.toFloat()) * 100f).toInt().coerceIn(0, 100)
                } else {
                    ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                }
                ReplayRank(
                    name = representative.artist,
                    subtitle = "Artista oficial",
                    count = sumCount,
                    track = representative.play.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(
                compareByDescending<ReplayRank> { it.listeningSeconds }
                    .thenByDescending { it.count }
                    .thenBy { it.name }
            )

        val artistsTop10 = allArtists.take(10)
        val artistsTop5 = allArtists.take(5)

        // Top 10 & Top 5 Official Albums ONLY (never singles or song-name duplicates)
        val allAlbums = parsed
            .mapNotNull { pp ->
                val album = pp.play.albumName?.trim()
                if (isValidOfficialAlbum(album, pp.cleanTitle)) album!! to pp else null
            }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values
            .map { group ->
                val representative = group.maxBy { it.second.play.totalListeningSec * 1000L + it.second.play.count }
                val sumCount = group.sumOf { it.second.play.count }
                val sumSec = group.sumOf { it.second.play.totalListeningSec }
                val share = if (totalTrackedSec > 0L) {
                    ((sumSec.toFloat() / totalTrackedSec.toFloat()) * 100f).toInt().coerceIn(0, 100)
                } else {
                    ((sumCount.toFloat() / total.coerceAtLeast(1)) * 100f).toInt().coerceIn(0, 100)
                }
                ReplayRank(
                    name = representative.first,
                    subtitle = representative.second.artist,
                    count = sumCount,
                    track = representative.second.play.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(
                compareByDescending<ReplayRank> { it.listeningSeconds }
                    .thenByDescending { it.count }
                    .thenBy { it.name }
            )

        val albumsTop10 = allAlbums.take(10)
        val albumsTop5 = allAlbums.take(5)

        // Top 5 Genres: smart classified single genre ranked by real listeningSeconds
        val genresSecTotal = parsed.filter { it.genre != null }.sumOf { it.play.totalListeningSec }
        val genresCountTotal = parsed.filter { it.genre != null }.sumOf { it.play.count }.coerceAtLeast(1)
        val genres = parsed
            .mapNotNull { pp -> pp.genre?.let { it to pp.play } }
            .groupBy { it.first.lowercase(Locale.ROOT) }
            .values
            .map { group ->
                val representative = group.maxBy { it.second.totalListeningSec * 1000L + it.second.count }
                val sumCount = group.sumOf { it.second.count }
                val sumSec = group.sumOf { it.second.totalListeningSec }
                val share = if (genresSecTotal > 0L) {
                    ((sumSec.toFloat() / genresSecTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)
                } else {
                    ((sumCount.toFloat() / genresCountTotal.toFloat()) * 100f).toInt().coerceIn(0, 100)
                }
                ReplayRank(
                    name = representative.first,
                    subtitle = "Género principal",
                    count = sumCount,
                    track = representative.second.track,
                    listeningSeconds = sumSec,
                    sharePercent = share
                )
            }
            .sortedWith(
                compareByDescending<ReplayRank> { it.listeningSeconds }
                    .thenByDescending { it.count }
                    .thenBy { it.name }
            )
            .take(5)

        // Real timestamp events using reused Calendar instance and single-pass maps
        val hours = MutableList(24) { 0 }
        val dayPartMap = linkedMapOf(
            "Madrugada" to 0,
            "Mañana" to 0,
            "Tarde" to 0,
            "Noche" to 0
        )
        val dayCounts = mutableMapOf<Int, Pair<Int, Long>>() // doy -> (count, sampleTs)
        val dayOfYears = mutableListOf<Int>()
        val monthPlays = IntArray(12)
        val monthSeconds = LongArray(12)
        val monthArtists = Array(12) { mutableMapOf<String, Int>() }
        val monthGenres = Array(12) { mutableMapOf<String, Int>() }
        val monthSongs = Array(12) { mutableMapOf<String, Int>() }
        val monthArtistSet = Array(12) { HashSet<String>() }
        val artistMonthsMap = mutableMapOf<String, HashSet<Int>>()
        val earliestTsByArtist = mutableMapOf<String, Long>()
        var hasDetailedTimestamps = false

        var firstParsed: ParsedPlay? = null
        var firstParsedTs = Long.MAX_VALUE

        for (pp in parsed) {
            val entry = pp.play
            val entryEarliest = if (entry.firstAt > 0L) entry.firstAt else entry.lastAt
            if (entryEarliest > 0L && entryEarliest < firstParsedTs) {
                firstParsedTs = entryEarliest
                firstParsed = pp
            }
            if (entryEarliest > 0L && pp.artistKey.isNotEmpty()) {
                val prevEarliest = earliestTsByArtist[pp.artistKey]
                if (prevEarliest == null || entryEarliest < prevEarliest) {
                    earliestTsByArtist[pp.artistKey] = entryEarliest
                }
            }

            if (entry.playTimestamps.isNotEmpty()) {
                hasDetailedTimestamps = true
                val validTs = entry.playTimestamps.filter { ts ->
                    if (ts <= 0L) false else {
                        cal.timeInMillis = ts
                        cal.get(Calendar.YEAR) == year
                    }
                }
                val perTsSec = if (validTs.isNotEmpty()) entry.totalListeningSec / validTs.size else 0L
                for (ts in validTs) {
                    cal.timeInMillis = ts
                    val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                    val month = cal.get(Calendar.MONTH).coerceIn(0, 11)
                    val doy = cal.get(Calendar.DAY_OF_YEAR)
                    hours[hour] = hours[hour] + 1
                    val dp = dayPartOf(hour)
                    dayPartMap[dp] = (dayPartMap[dp] ?: 0) + 1
                    val prevDay = dayCounts[doy]
                    dayCounts[doy] = (prevDay?.first ?: 0) + 1 to (prevDay?.second ?: ts)
                    dayOfYears.add(doy)
                    monthPlays[month]++
                    monthSeconds[month] += perTsSec
                    monthArtists[month][pp.artist] = (monthArtists[month][pp.artist] ?: 0) + 1
                    pp.genre?.let { g -> monthGenres[month][g] = (monthGenres[month][g] ?: 0) + 1 }
                    monthSongs[month][pp.cleanTitle] = (monthSongs[month][pp.cleanTitle] ?: 0) + 1
                    if (pp.artistKey.isNotEmpty()) {
                        monthArtistSet[month].add(pp.artistKey)
                        artistMonthsMap.getOrPut(pp.artistKey) { HashSet() }.add(month)
                    }
                }
            } else if (entry.lastAt > 0L) {
                cal.timeInMillis = entry.lastAt
                if (cal.get(Calendar.YEAR) == year) {
                    hasDetailedTimestamps = true
                    val ts = entry.lastAt
                    val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
                    val month = cal.get(Calendar.MONTH).coerceIn(0, 11)
                    val doy = cal.get(Calendar.DAY_OF_YEAR)
                    hours[hour] = hours[hour] + 1
                    val dp = dayPartOf(hour)
                    dayPartMap[dp] = (dayPartMap[dp] ?: 0) + 1
                    val prevDay = dayCounts[doy]
                    dayCounts[doy] = (prevDay?.first ?: 0) + 1 to (prevDay?.second ?: ts)
                    dayOfYears.add(doy)
                    monthPlays[month]++
                    monthSeconds[month] += entry.totalListeningSec
                    monthArtists[month][pp.artist] = (monthArtists[month][pp.artist] ?: 0) + 1
                    pp.genre?.let { g -> monthGenres[month][g] = (monthGenres[month][g] ?: 0) + 1 }
                    monthSongs[month][pp.cleanTitle] = (monthSongs[month][pp.cleanTitle] ?: 0) + 1
                    if (pp.artistKey.isNotEmpty()) {
                        monthArtistSet[month].add(pp.artistKey)
                        artistMonthsMap.getOrPut(pp.artistKey) { HashSet() }.add(month)
                    }
                }
            }
        }

        val monthlyStats = (0..11).map { m ->
            val pCount = monthPlays[m]
            val topA = monthArtists[m].maxByOrNull { it.value }?.key
            val topG = monthGenres[m].maxByOrNull { it.value }?.key
            val topS = monthSongs[m].maxByOrNull { it.value }?.key
            val mins = (monthSeconds[m] / 60L).toInt()
            MonthlyReplayStat(
                monthIndex = m,
                label = MonthShortLabels[m],
                plays = pCount,
                minutes = mins,
                topArtist = topA,
                topGenre = topG,
                topSong = topS
            )
        }

        val activeMonths = monthlyStats.filter { it.plays > 0 }
        val peakMonth = activeMonths.maxByOrNull { it.plays }
        val peakDay = dayCounts.values.maxByOrNull { it.first }
        val activeDays = dayCounts.size
        val longestStreak = computeLongestStreak(dayOfYears)
        val maxArtistsInMonth = (0..11).maxOfOrNull { m -> monthArtistSet[m].size } ?: 0
        val peakDayPart = dayPartMap.entries.maxByOrNull { it.value }?.takeIf { it.value > 0 }?.key

        val firstSong = firstParsed?.let {
            ReplayRank(
                name = it.cleanTitle,
                subtitle = it.artist,
                count = it.play.count,
                track = it.play.track,
                listeningSeconds = it.play.totalListeningSec
            )
        }

        val returningArtists = allArtists.filter { rank ->
            val key = rank.name.lowercase(Locale.ROOT)
            key in priorYearArtists || (artistMonthsMap[key]?.size ?: 0) >= 2
        }.take(6)

        val newlyDiscoveredArtists = allArtists
            .filter { rank -> rank.name.lowercase(Locale.ROOT) !in priorYearArtists }
            .sortedByDescending { rank -> earliestTsByArtist[rank.name.lowercase(Locale.ROOT)] ?: 0L }
            .take(6)

        val evolution = if (activeMonths.size >= 2) {
            val early = activeMonths.first()
            val late = activeMonths.last()
            val genreShift = early.topGenre != null && late.topGenre != null && early.topGenre != late.topGenre
            val artistShift = early.topArtist != null && late.topArtist != null && early.topArtist != late.topArtist
            val text = when {
                genreShift && artistShift -> "Empezaste en ${MonthFullLabels[early.monthIndex]} vibrando con ${early.topGenre} (${early.topArtist}) y evolucionaste hacia ${late.topGenre} (${late.topArtist}) en ${MonthFullLabels[late.monthIndex]}."
                genreShift -> "Tu sonido pasó de ${early.topGenre} en ${MonthFullLabels[early.monthIndex]} a ${late.topGenre} en ${MonthFullLabels[late.monthIndex]}."
                artistShift -> "Pasaste de escuchar más a ${early.topArtist} (${MonthFullLabels[early.monthIndex]}) a coronar a ${late.topArtist} (${MonthFullLabels[late.monthIndex]})."
                else -> "Mantuviste un gusto fiel de ${MonthFullLabels[early.monthIndex]} a ${MonthFullLabels[late.monthIndex]}${late.topArtist?.let { " con $it al frente" }.orEmpty()}."
            }
            ReplayEvolution(
                earlyLabel = MonthFullLabels[early.monthIndex],
                lateLabel = MonthFullLabels[late.monthIndex],
                earlyGenre = early.topGenre,
                lateGenre = late.topGenre,
                earlyArtist = early.topArtist,
                lateArtist = late.topArtist,
                summary = text,
                hasShift = genreShift || artistShift
            )
        } else {
            null
        }

        val records = ReplayRecords(
            activeDays = activeDays,
            longestStreakDays = longestStreak,
            peakDayLabel = peakDay?.let { formatDayLabel(it.second) },
            peakDayPlays = peakDay?.first ?: 0,
            peakMonthLabel = peakMonth?.let { MonthFullLabels[it.monthIndex] },
            peakMonthPlays = peakMonth?.plays ?: 0,
            mostRepeatedSong = allSongs.firstOrNull(),
            maxUniqueArtistsInMonth = maxArtistsInMonth,
            uniqueArtistsCount = allArtists.size
        )

        val personality = computePersonality(
            total = total,
            unique = unique,
            topArtist = artistsTop5.firstOrNull(),
            topGenre = genres.firstOrNull(),
            peakDayPart = peakDayPart,
            uniqueArtists = allArtists.size
        )

        return ReplaySummary(
            songs = songsTop5,
            artists = artistsTop5,
            albums = albumsTop5,
            genres = genres,
            total = total,
            unique = unique,
            estimatedMinutes = estimatedMinutes,
            personality = personality,
            top10Songs = songsTop10,
            top10Artists = artistsTop10,
            top10Albums = albumsTop10,
            trackedMinutes = trackedMinutes,
            usesTrackedDuration = usesTrackedDuration,
            totalHours = estimatedMinutes / 60f,
            activeDays = activeDays,
            completedPlays = completedPlays,
            firstSong = firstSong,
            newlyDiscoveredArtists = newlyDiscoveredArtists,
            returningArtists = returningArtists,
            monthlyStats = monthlyStats,
            hourBuckets = hours,
            dayPartCounts = dayPartMap,
            peakDayPart = peakDayPart,
            evolution = evolution,
            records = records,
            hasDetailedTimestamps = hasDetailedTimestamps
        )
    }
}

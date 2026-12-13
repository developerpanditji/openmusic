package com.openbeat.app.data

import android.content.Context
import android.util.Log
import com.openbeat.app.extractor.YouTubeMusic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

// How it works: a few songs you play or like are the "seeds". YouTube gives a list of similar
// songs for each. A song that turns up for more of your seeds is ranked higher.

/** The songs to base recommendations on: your most played, newest likes and latest plays. */
fun pickSeeds(history: List<PlayedSong>, liked: List<Song>, max: Int = 6): List<Song> =
    (topSongs(history) + liked.take(2) + recentSongs(history, 3)).distinctBy { it.id }.take(max)

private val NOISE = Regex("\\(.*?\\)|\\[.*?]|\\|.*$|\\b(official|lyrical|lyrics|video|audio|full|song)\\b")
private val NOT_TEXT = Regex("[^\\p{L}\\p{M}\\p{N}]")

/** The same song is often uploaded several times. This is what they have in common. */
fun titleKey(title: String): String = title.lowercase().replace(NOISE, "").replace(NOT_TEXT, "")

/** Very short clips and hours-long compilations are not songs. */
fun isSongLength(song: Song): Boolean = song.durationSeconds in 60..3600

/**
 * Merges the similar-song lists. Songs in [known] (already played or liked) are left out, so are
 * ones you keep skipping, and one artist can't take over.
 */
fun rankRecommendations(
    mixes: List<List<Song>>,
    known: List<Song>,
    limit: Int = 30,
    perArtist: Int = 3,
    skips: Skips = Skips(),
): List<Song> {
    val knownIds = known.mapTo(HashSet()) { it.id }
    val knownTitles = known.mapTo(HashSet()) { titleKey(it.title) }

    class Found(val song: Song) {
        var lists = 0
        var best = Int.MAX_VALUE
    }

    val found = LinkedHashMap<String, Found>()
    for (mix in mixes) {
        val counted = HashSet<String>()
        mix.forEachIndexed { position, song ->
            val key = titleKey(song.title).ifEmpty { song.id }
            val unwanted = song.id in knownIds || key in knownTitles || skips.ofSong(song) >= 2
            if (unwanted || !isSongLength(song)) return@forEachIndexed
            val entry = found.getOrPut(key) { Found(song) }
            if (counted.add(key)) entry.lists++
            entry.best = minOf(entry.best, position)
        }
    }

    // A skipped song, or an artist you often skip, counts as if fewer lists had it.
    fun score(it: Found) =
        it.lists - skips.ofSong(it.song) - if (skips.ofArtist(it.song) >= 3) 1 else 0

    val used = HashMap<String, Int>()
    return found.values
        .sortedWith(compareByDescending<Found> { score(it) }.thenBy { it.best })
        .map { it.song }
        .filter { used.merge(it.artist.lowercase(), 1, Int::plus)!! <= perArtist }
        .take(limit)
}

/** A row of songs on Home with its own heading. */
data class Shelf(val title: String, val songs: List<Song>)

private val DEVOTIONAL = Regex(
    "bhajan|aarti|arti\\b|chalisa|mantra|stotra|amritwani|amritvaani|kirtan|\\bram\\b|krishna|shiv|hanuman|" +
        "ganesh|durga|ambe|radhe|govind|भजन|आरती|चालीसा|मंत्र|राम|कृष्ण|शिव|हनुमान|गणेश|राधे",
)

fun isDevotional(song: Song): Boolean = DEVOTIONAL.containsMatchIn(song.title.lowercase())

/** The part of a video title that names the song, for a heading. */
fun shortTitle(title: String): String =
    title.substringBefore('(').substringBefore('|').substringBefore(" - ").trim().ifEmpty { title }.take(32).trim()

/**
 * The rows under "Recommended for you": a bhajan mix if you listen to any, then
 * "Because you played" for up to three songs. Rows with hardly anything in them are left out.
 */
fun buildShelves(
    seeds: List<Song>,
    mixes: Map<String, List<Song>>,
    known: List<Song>,
    skips: Skips = Skips(),
): List<Shelf> {
    fun rank(lists: List<List<Song>>) = rankRecommendations(lists, known, limit = 15, skips = skips)

    val devotional = seeds.filter(::isDevotional).mapNotNull { mixes[it.id] }
    val bhajans = Shelf("Your bhajan mix", rank(devotional).filter(::isDevotional))
    val because = seeds.filter { it.id in mixes }.take(3).map {
        Shelf("Because you played ${shortTitle(it.title)}", rank(listOf(mixes.getValue(it.id))))
    }
    return (listOf(bhajans) + because).filter { it.songs.size >= 3 }
}

private fun Shelf.toJson(): JSONObject = JSONObject()
    .put("title", title)
    .put("songs", JSONArray().also { array -> songs.forEach { array.put(it.toJson()) } })

private fun shelfFromJson(json: JSONObject) =
    Shelf(json.getString("title"), readList(json.getJSONArray("songs").toString(), ::songFromJson))

private const val FRESH_MILLIS = 6 * 60 * 60 * 1000L

/** The recommendations, saved so Home can show them at once. */
class RecommendationStore(context: Context, private val skipStore: SkipStore) {
    private val prefs = context.getSharedPreferences("recommendations", Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _songs = MutableStateFlow(readList(prefs.getString(SONGS, null), ::songFromJson))
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _shelves = MutableStateFlow(readList(prefs.getString(SHELVES, null), ::shelfFromJson))
    val shelves: StateFlow<List<Shelf>> = _shelves.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    /** Makes new lists if the saved ones are old, or if [force] is true. */
    fun refresh(history: List<PlayedSong>, liked: List<Song>, force: Boolean) {
        val fresh = System.currentTimeMillis() - prefs.getLong(WHEN, 0) < FRESH_MILLIS
        if (_loading.value || (!force && fresh && _songs.value.isNotEmpty())) return
        val skips = skipStore.skips
        val known = history.map { it.song } + liked
        // Songs you skip are no guide to what you like.
        val usual = pickSeeds(history, liked).filter { skips.ofSong(it) == 0 }
        val seeds = (usual + known.filter { isDevotional(it) && skips.ofSong(it) == 0 }.take(2)).distinctBy { it.id }
        if (seeds.isEmpty()) {
            save(emptyList(), emptyList())
            return
        }
        _loading.value = true
        scope.launch {
            val mixes = LinkedHashMap<String, List<Song>>()
            for (seed in seeds) {
                runCatching { YouTubeMusic.similar(seed.id) }
                    .onFailure { Log.w("OpenBeat", "No similar songs for ${seed.id}: ${it.message}") }
                    .onSuccess { mixes[seed.id] = it }
            }
            val ranked = rankRecommendations(mixes.values.toList(), known, skips = skips)
            // With no internet, keep the old lists.
            if (ranked.isNotEmpty()) save(ranked, buildShelves(seeds, mixes, known, skips))
            _loading.value = false
        }
    }

    fun clear() = save(emptyList(), emptyList())

    private fun save(songs: List<Song>, shelves: List<Shelf>) {
        _songs.value = songs
        _shelves.value = shelves
        val list = JSONArray()
        songs.forEach { list.put(it.toJson()) }
        val rows = JSONArray()
        shelves.forEach { rows.put(it.toJson()) }
        prefs.edit()
            .putString(SONGS, list.toString())
            .putString(SHELVES, rows.toString())
            .putLong(WHEN, System.currentTimeMillis())
            .apply()
    }

    private companion object {
        const val SONGS = "songs"
        const val SHELVES = "shelves"
        const val WHEN = "shelves_made_at"
    }
}

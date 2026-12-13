package com.openbeat.app.ui

import android.content.Context
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.os.Build
import android.Manifest
import android.content.Intent
import com.openbeat.app.data.CrashReport
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import android.widget.Toast
import androidx.compose.material3.Text
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openbeat.app.OpenBeatApp
import com.openbeat.app.data.Playlist
import com.openbeat.app.data.Song
import com.openbeat.app.data.ThemeChoice
import com.openbeat.app.ui.theme.LocalPalette
import com.openbeat.app.ui.theme.OpenBeatTheme
import com.openbeat.app.ui.theme.isDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = (application as OpenBeatApp).settingsStore
        setContent {
            val choice by settings.theme.collectAsStateWithLifecycle()
            val dark = isDark(choice)
            // Status and navigation bar icons must contrast with the mode in use.
            LaunchedEffect(dark) {
                val transparent = android.graphics.Color.TRANSPARENT
                val bars = if (dark) {
                    SystemBarStyle.dark(transparent)
                } else {
                    SystemBarStyle.light(transparent, transparent)
                }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
            }
            OpenBeatTheme(dark) { AppScreen() }
        }
    }
}

@Composable
private fun AppScreen(
    player: PlayerViewModel = viewModel(),
    search: SearchViewModel = viewModel(),
) {
    val state by player.state.collectAsStateWithLifecycle()
    val liked by player.likedSongs.collectAsStateWithLifecycle()
    val history by player.history.collectAsStateWithLifecycle()
    val theme by player.theme.collectAsStateWithLifecycle()
    val quality by player.audioQuality.collectAsStateWithLifecycle()
    val skipSilence by player.skipSilence.collectAsStateWithLifecycle()
    val playlists by player.playlists.collectAsStateWithLifecycle()
    val equalizer by player.equalizer.collectAsStateWithLifecycle()
    val autoplay by player.autoplay.collectAsStateWithLifecycle()
    val update by player.update.collectAsStateWithLifecycle()
    val updateAlerts by player.updateAlerts.collectAsStateWithLifecycle()
    val recommended by player.recommended.collectAsStateWithLifecycle()
    val recommending by player.recommending.collectAsStateWithLifecycle()
    val shelves by player.shelves.collectAsStateWithLifecycle()
    val searches by player.searches.collectAsStateWithLifecycle()
    // Once at start, and again after your very first song.
    LaunchedEffect(history.isEmpty()) { player.refreshRecommendations(false) }
    val downloads by player.downloads.collectAsStateWithLifecycle()
    val downloading by player.downloading.collectAsStateWithLifecycle()
    val unavailable by player.unavailable.collectAsStateWithLifecycle()
    // Android 13+ asks before showing notifications. Downloads work even if you say no.
    val askToNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    // Ask once, so new versions can be announced, and look for one now.
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 && player.firstTimeAskingToNotify()) {
            askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        player.checkForUpdate(force = true)
    }
    fun download(songs: List<Song>, again: Boolean = false) {
        if (Build.VERSION.SDK_INT >= 33) askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        player.download(songs, again)
    }
    val importing by player.importing.collectAsStateWithLifecycle()
    // Which Library page is open: null is the overview, otherwise liked songs or a playlist's id.
    var libraryView by rememberSaveable { mutableStateOf<String?>(null) }
    // The song being put into a playlist, and whether we are asking for a new playlist's name.
    var addTo by remember { mutableStateOf<Song?>(null) }
    var namingFor by remember { mutableStateOf<Song?>(null) }
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var playerOpen by rememberSaveable { mutableStateOf(false) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    // English greeting, then Hindi, then the mantras until the app is closed.
    var topLine by rememberSaveable { mutableStateOf(TopLine.ENGLISH) }
    LaunchedEffect(Unit) {
        if (topLine == TopLine.ENGLISH) {
            delay(Mantras.ENGLISH_MILLIS)
            topLine = TopLine.HINDI
        }
        if (topLine == TopLine.HINDI) {
            delay(Mantras.HINDI_MILLIS)
            topLine = TopLine.MANTRAS
        }
    }
    val context = LocalContext.current
    // The browser downloads the APK; Android then asks before installing it.
    val openUpdate = {
        update?.let { context.openLink(it.url) }
        Unit
    }
    val song = state.song
    // Remembers each tab's scroll position while you are on another one.
    val tabStates = rememberSaveableStateHolder()
    // The song whose menu is open.
    var menu by remember { mutableStateOf<MenuTarget?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val openMenu = { songs: List<Song>, index: Int -> menu = MenuTarget(songs, index) }

    fun searchSource() = "From search: ${search.state.value.text}"

    fun tell(message: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(message)
        }
    }

    LaunchedEffect(Unit) { player.downloadMessages.collect { tell(it) } }

    var crash by remember { mutableStateOf(CrashReport.read(context)) }
    // A new version: ask once each time the app opens. "Later" keeps the banner on Home.
    var updateAsked by rememberSaveable { mutableStateOf(false) }
    val pending = update
    if (pending != null && !updateAsked && crash == null) {
        AlertDialog(
            onDismissRequest = { updateAsked = true },
            title = { Text("New version ${pending.version} is ready") },
            text = { Text("Update now to get the latest fixes and features. Your songs and playlists stay.") },
            confirmButton = {
                TextButton(onClick = {
                    updateAsked = true
                    openUpdate()
                }) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { updateAsked = true }) { Text("Later") } },
        )
    }

    // If the app crashed last time, say so and offer to share what happened.
    crash?.let { report ->
        val close = {
            CrashReport.clear(context)
            crash = null
        }
        AlertDialog(
            onDismissRequest = close,
            title = { Text("OpenMusic closed unexpectedly") },
            text = { Text("Sorry about that. Sharing the report helps fix it. It says what went wrong and which phone, nothing else.") },
            confirmButton = {
                TextButton(onClick = {
                    context.share(report)
                    close()
                }) { Text("Share report") }
            },
            dismissButton = { TextButton(onClick = close) { Text("Not now") } },
        )
    }

    BackHandler(enabled = tab != Tab.HOME) { tab = Tab.HOME }
    BackHandler(enabled = tab == Tab.LIBRARY && libraryView != null) { libraryView = null }

    // The left and right edges taken by a camera cutout or a sideways navigation bar.
    val sides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            // Fades the list out behind the floating bars, so text doesn't peek between them.
            val background = LocalPalette.current.background
            val fade = Brush.verticalGradient(
                0f to background.copy(alpha = 0f),
                0.45f to background.copy(alpha = 0.92f),
                1f to background,
            )
            Column(
                Modifier
                    .background(fade)
                    // Swallows taps in the gaps, so they don't play a song hidden behind.
                    .pointerInput(Unit) { detectTapGestures { } }
                    .navigationBarsPadding()
                    .windowInsetsPadding(sides),
            ) {
                if (song != null) {
                    MiniPlayer(
                        song = song,
                        state = state,
                        onOpen = { playerOpen = true },
                        onPlayPause = player::togglePlayPause,
                        onNext = player::next,
                        onRetry = player::retry,
                    )
                }
                FloatingNavBar(tab, onSelect = { tab = it }, onSettings = { settingsOpen = true })
            }
        },
    ) { padding ->
        // Lists scroll behind the floating bars, with room to scroll their end above them.
        val modifier = Modifier
            .padding(top = padding.calculateTopPadding())
            .windowInsetsPadding(sides)
            .consumeWindowInsets(padding)
        val bottom = PaddingValues(bottom = padding.calculateBottomPadding())
        tabStates.SaveableStateProvider(tab) {
            when (tab) {
                Tab.HOME -> HomeScreen(
                    history = history,
                    topLine = topLine,
                    newVersion = update?.version,
                    onUpdate = openUpdate,
                    recommended = recommended,
                    recommending = recommending,
                    shelves = shelves,
                    searches = searches,
                    onRefresh = { player.refreshRecommendations(true) },
                    currentSongId = song?.id,
                    onSearch = {
                        tab = Tab.SEARCH
                        search.search(it)
                    },
                    onOpenLibrary = { tab = Tab.LIBRARY },
                    onPlay = player::play,
                    onMore = { songs, index, source -> menu = MenuTarget(songs, index, source) },
                    contentPadding = bottom,
                    modifier = modifier,
                )
                Tab.SEARCH -> SearchScreen(
                    viewModel = search,
                    currentSongId = song?.id,
                    onPlay = { songs, index -> player.play(songs, index, searchSource()) },
                    onMore = { songs, index ->
                        menu = MenuTarget(songs, index, searchSource())
                    },
                    contentPadding = bottom,
                    modifier = modifier,
                )
                Tab.LIBRARY ->
                    LibraryScreen(
                        liked = liked,
                        playlists = playlists,
                        view = libraryView,
                        onView = { libraryView = it },
                        currentSongId = song?.id,
                        onPlay = player::play,
                        onMore = { songs, index, playlistId ->
                            menu = MenuTarget(songs, index, playlistId = playlistId)
                        },
                        onCreate = { player.createPlaylist(it) },
                        onRename = player::renamePlaylist,
                        onDelete = player::deletePlaylist,
                        downloads = downloads,
                        downloading = downloading,
                        unavailable = unavailable,
                        onDownload = { download(it) },
                        importing = importing,
                        onImport = { link ->
                            player.importPlaylist(link) { tell(it) }
                        },
                        contentPadding = bottom,
                        modifier = modifier,
                    )
            }
        }
    }

    // The full player covers everything else.
    if (playerOpen && song != null) {
        BackHandler { playerOpen = false }
        PlayerScreen(
            song = song,
            state = state,
            isLiked = liked.any { it.id == song.id },
            onClose = { playerOpen = false },
            onPlayPause = player::togglePlayPause,
            onPrevious = player::previous,
            onNext = player::next,
            onSeek = player::seekTo,
            onRetry = player::retry,
            onToggleLike = { player.toggleLike(song) },
            onMore = {
                menu = MenuTarget(listOf(song), 0, isCurrentSong = true)
            },
            onShare = { context.share(shareText(song)) },
            onJump = player::jumpTo,
            onMove = player::moveInQueue,
            onRemove = {
                // Removing the only song leaves nothing for the player to show.
                if (state.queue.size <= 1) playerOpen = false
                player.removeFromQueue(it)
            },
            onSleep = player::setSleep,
        )
    }

    if (settingsOpen) {
        BackHandler { settingsOpen = false }
        SettingsScreen(
            theme = theme,
            onTheme = player::setTheme,
            quality = quality,
            onQuality = player::setAudioQuality,
            skipSilence = skipSilence,
            onSkipSilence = player::setSkipSilence,
            autoplay = autoplay,
            onAutoplay = player::setAutoplay,
            equalizer = equalizer,
            onEqualizer = player::setEqualizer,
            onClearSearches = {
                player.clearSearches()
                tell("Search history cleared")
            },
            onClearPlays = {
                player.clearPlays()
                tell("Play history cleared")
            },
            updateAlerts = updateAlerts,
            onUpdateAlerts = player::setUpdateAlerts,
            newVersion = update?.version,
            onUpdate = openUpdate,
            onCheckUpdate = { player.checkForUpdate(force = true) { tell(it) } },
            onClose = { settingsOpen = false },
        )
    }

    menu?.let { target ->
        val chosen = target.songs[target.index]
        SongMenuSheet(
            song = chosen,
            isLiked = liked.any { it.id == chosen.id },
            actions = SongActions(
                playNow = if (target.isCurrentSong) {
                    null
                } else {
                    { player.play(target.songs, target.index, target.source) }
                },
                playNext = if (target.isCurrentSong) {
                    null
                } else {
                    {
                        player.playNext(chosen)
                        tell("Plays next")
                    }
                },
                addToQueue = {
                    player.addToQueue(chosen)
                    tell("Added to queue")
                },
                toggleLike = { player.toggleLike(chosen) },
                startRadio = {
                    tell("Starting radio…")
                    player.startRadio(chosen) { tell("Couldn't start radio. Are you online?") }
                },
                addToPlaylist = { addTo = chosen },
                download = if (downloads.any { it.id == chosen.id } || chosen.id in downloading) {
                    null
                } else {
                    {
                        download(listOf(chosen), again = true)
                        tell("Downloading…")
                    }
                },
                removeDownload = if (downloads.any { it.id == chosen.id }) {
                    {
                        player.deleteDownload(chosen.id)
                        tell("Download removed")
                    }
                } else {
                    null
                },
                removeFromPlaylist = target.playlistId?.let { id ->
                    {
                        player.removeFromPlaylist(id, chosen.id)
                        tell("Removed from playlist")
                    }
                },
                moreByArtist = chosen.artist.takeIf { it.isNotBlank() }?.let { artist ->
                    {
                        playerOpen = false
                        tab = Tab.SEARCH
                        search.search(artist)
                    }
                },
            ),
            onDismiss = { menu = null },
        )
    }

    PlaylistSheets(
        addTo = addTo,
        namingFor = namingFor,
        playlists = playlists,
        onPick = { playlist, song ->
            player.addToPlaylist(playlist.id, song)
            tell(if (playlist.songs.any { it.id == song.id }) "Already in ${playlist.name}" else "Added to ${playlist.name}")
        },
        onNew = { namingFor = it },
        onCreate = { name, song ->
            player.createPlaylist(name, song)
            tell("Added to a new playlist")
        },
        onDismissAdd = { addTo = null },
        onDismissName = { namingFor = null },
    )
}

@Composable
private fun PlaylistSheets(
    addTo: Song?,
    namingFor: Song?,
    playlists: List<Playlist>,
    onPick: (Playlist, Song) -> Unit,
    onNew: (Song) -> Unit,
    onCreate: (String, Song) -> Unit,
    onDismissAdd: () -> Unit,
    onDismissName: () -> Unit,
) {
    addTo?.let { song ->
        AddToPlaylistSheet(song, playlists, onPick = { onPick(it, song) }, onNew = { onNew(song) }, onDismiss = onDismissAdd)
    }
    namingFor?.let { song ->
        NameDialog("New playlist", "", "Create", onDismiss = onDismissName) { onCreate(it, song) }
    }
}

/** The list a menu was opened from, so "Play now" can queue the rest of it. */
private class MenuTarget(
    val songs: List<Song>,
    val index: Int,
    val source: String? = null,
    val isCurrentSong: Boolean = false,
    /** Set when the menu was opened from inside one of your playlists. */
    val playlistId: String? = null,
)

/** Opens the phone's share sheet. */
fun Context.share(text: String) {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, text)
    runCatching { startActivity(Intent.createChooser(send, null)) }
}

/** Opens a web address. A phone with no browser shows a message instead of crashing. */
fun Context.openLink(url: String) {
    runCatching { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
        .onFailure { Toast.makeText(this, "No app on this phone can open the link", Toast.LENGTH_LONG).show() }
}

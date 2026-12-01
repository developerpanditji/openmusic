package com.openbeat.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openbeat.app.OpenBeatApp
import com.openbeat.app.ui.theme.OpenBeatTheme
import com.openbeat.app.ui.theme.isDark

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
    var tab by rememberSaveable { mutableStateOf(Tab.HOME) }
    var playerOpen by rememberSaveable { mutableStateOf(false) }
    val song = state.song
    // Remembers each tab's scroll position while you are on another one.
    val tabStates = rememberSaveableStateHolder()

    BackHandler(enabled = tab != Tab.HOME) { tab = Tab.HOME }

    Scaffold(
        bottomBar = {
            Column(Modifier.navigationBarsPadding()) {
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
                FloatingNavBar(tab) { tab = it }
            }
        },
    ) { padding ->
        // Lists scroll behind the floating bars, with room to scroll their end above them.
        val modifier = Modifier
            .padding(top = padding.calculateTopPadding())
            .consumeWindowInsets(padding)
        val bottom = PaddingValues(bottom = padding.calculateBottomPadding())
        tabStates.SaveableStateProvider(tab) {
            when (tab) {
                Tab.HOME -> CenteredMessage("Home is coming next.", modifier)
                Tab.SEARCH -> SearchScreen(search, song?.id, player::play, bottom, modifier)
                Tab.LIBRARY -> LibraryScreen(liked, song?.id, player::play, bottom, modifier)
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
        )
    }
}

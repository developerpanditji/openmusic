package com.openbeat.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.openbeat.app.OpenBeatApp
import com.openbeat.app.R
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

private const val SEARCH_TAB = 0
private const val LIKED_TAB = 1

@Composable
private fun AppScreen(
    player: PlayerViewModel = viewModel(),
    search: SearchViewModel = viewModel(),
) {
    val state by player.state.collectAsStateWithLifecycle()
    val liked by player.likedSongs.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(SEARCH_TAB) }
    var playerOpen by rememberSaveable { mutableStateOf(false) }
    val song = state.song

    Scaffold(
        bottomBar = {
            Column {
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
                NavigationBar {
                    Tab(R.drawable.ic_search, "Search", tab == SEARCH_TAB) { tab = SEARCH_TAB }
                    Tab(R.drawable.ic_heart, "Liked songs", tab == LIKED_TAB) { tab = LIKED_TAB }
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding).consumeWindowInsets(padding)
        if (tab == SEARCH_TAB) {
            SearchScreen(search, song?.id, player::play, modifier)
        } else {
            LikedScreen(liked, song?.id, player::play, modifier)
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

@Composable
private fun androidx.compose.foundation.layout.RowScope.Tab(
    @DrawableRes icon: Int,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    NavigationBarItem(
        selected = selected,
        onClick = onClick,
        icon = { Icon(painterResource(icon), contentDescription = null) },
        label = { Text(label) },
    )
}

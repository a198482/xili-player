package com.xili.player.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.xili.player.data.HistoryEntry
import com.xili.player.data.Site
import com.xili.player.data.XiliConfig
import com.xili.player.ui.screens.HomeScreen
import com.xili.player.ui.screens.LiveScreen
import com.xili.player.ui.screens.PlayerScreen
import com.xili.player.ui.screens.SearchScreen
import com.xili.player.ui.screens.SettingsScreen
import com.xili.player.ui.screens.VodDetailScreen
import com.xili.player.ui.screens.VodListScreen

sealed interface Screen {
    data object Home : Screen
    data class VodList(val site: Site) : Screen
    data class VodDetail(val site: Site, val vodId: String) : Screen
    data class Player(
        val title: String,
        val rawUrl: String,
        val site: Site? = null,
        val history: HistoryEntry? = null,
        val resumeMs: Long = 0L,
    ) : Screen
    data class Live(val startGroup: Int = 0, val startChannel: Int = 0) : Screen
    data object Search : Screen
    data object Settings : Screen
}

class AppState(var config: XiliConfig = XiliConfig()) {
    var current by mutableStateOf<Screen>(Screen.Home)

    fun back() {
        current = when (current) {
            is Screen.Home -> current
            else -> Screen.Home
        }
    }

    fun go(screen: Screen) { current = screen }
}

@Composable
fun XiliApp() {
    val state = remember { AppState() }
    var configTick by remember { mutableStateOf(0) }

    when (val s = state.current) {
        is Screen.Home -> HomeScreen(
            state = state,
            onConfigChanged = { newConfig -> state.config = newConfig },
            configTick = configTick
        )
        is Screen.VodList -> VodListScreen(site = s.site, state = state)
        is Screen.VodDetail -> VodDetailScreen(site = s.site, vodId = s.vodId, state = state)
        is Screen.Player -> PlayerScreen(
            title = s.title,
            rawUrl = s.rawUrl,
            site = s.site,
            history = s.history,
            resumeMs = s.resumeMs,
            onBack = { state.back() }
        )
        is Screen.Live -> LiveScreen(
            state = state,
            startGroup = s.startGroup,
            startChannel = s.startChannel
        )
        is Screen.Search -> SearchScreen(state = state)
        is Screen.Settings -> SettingsScreen(state = state, onSaved = { configTick++ })
    }
}

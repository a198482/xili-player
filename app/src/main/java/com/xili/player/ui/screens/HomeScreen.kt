package com.xili.player.ui.screens

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xili.player.data.HistoryEntry
import com.xili.player.data.HistoryStore
import com.xili.player.data.LiveGroup
import com.xili.player.data.Repository
import com.xili.player.data.XiliConfig
import com.xili.player.ui.AppState
import com.xili.player.ui.Screen
import com.xili.player.ui.components.BrandLogo
import com.xili.player.ui.components.EmptyHint
import com.xili.player.ui.components.FocusSurface
import com.xili.player.ui.components.LoadingBox
import com.xili.player.ui.components.NavRailItem
import com.xili.player.ui.components.PosterCard
import com.xili.player.ui.components.SectionTitle
import com.xili.player.ui.theme.TextSecondary

private const val NAV_VOD = 0
private const val NAV_LIVE = 1
private const val NAV_SEARCH = 2
private const val NAV_SETTINGS = 3

@Composable
fun HomeScreen(
    state: AppState,
    onConfigChanged: (XiliConfig) -> Unit,
    configTick: Int,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var loading by remember { mutableStateOf(true) }
    var liveGroups by remember { mutableStateOf<List<LiveGroup>>(emptyList()) }
    var nav by remember { mutableIntStateOf(NAV_VOD) }
    var backPressedAt by remember { mutableLongStateOf(0L) }
    val history = remember { HistoryStore.load(context) }

    LaunchedEffect(configTick) {
        loading = true
        val config = Repository.loadConfig(context)
        state.config = config
        onConfigChanged(config)
        liveGroups = Repository.loadLiveGroups(context, config)
        loading = false
    }

    BackHandler {
        val now = System.currentTimeMillis()
        if (now - backPressedAt <= 2000L) {
            activity?.finish()
        } else {
            backPressedAt = now
            Toast.makeText(context, "再按一次返回键退出喜力播放器", Toast.LENGTH_SHORT).show()
        }
    }

    if (loading) {
        LoadingBox("正在加载配置…")
        return
    }

    Row(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .width(210.dp)
                .fillMaxHeight()
                .padding(vertical = 28.dp, horizontal = 16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            BrandLogo()
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                NavRailItem("点播", { Icon(Icons.Default.Movie, null, tint = Color.White) }, nav == NAV_VOD) { nav = NAV_VOD }
                NavRailItem("直播", { Icon(Icons.Default.LiveTv, null, tint = Color.White) }, nav == NAV_LIVE) { nav = NAV_LIVE }
                NavRailItem("搜索", { Icon(Icons.Default.Search, null, tint = Color.White) }, nav == NAV_SEARCH) {
                    state.go(Screen.Search)
                }
                NavRailItem("设置", { Icon(Icons.Default.Settings, null, tint = Color.White) }, nav == NAV_SETTINGS) {
                    state.go(Screen.Settings)
                }
                NavRailItem("退出", { Icon(Icons.Default.ExitToApp, null, tint = Color.White) }, false) {
                    activity?.finish()
                }
            }
            Text("v1.0.0", color = TextSecondary, fontSize = 12.sp)
        }

        Box(Modifier.fillMaxSize().padding(top = 28.dp, end = 40.dp, bottom = 24.dp)) {
            when (nav) {
                NAV_VOD -> VodHomeContent(state, history)
                NAV_LIVE -> LiveHomeContent(state, liveGroups)
            }
        }
    }
}

@Composable
private fun VodHomeContent(state: AppState, history: List<HistoryEntry>) {
    val sites = state.config.sites
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        if (history.isNotEmpty()) {
            SectionTitle("继续观看")
            Spacer(Modifier.height(12.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                itemsIndexed(history) { _, h ->
                    val site = state.config.sites.firstOrNull { it.key == h.siteKey }
                    PosterCard(
                        title = h.name,
                        pic = h.pic,
                        remark = "第 ${h.episodeIndex + 1} 集",
                        onClick = {
                            if (site != null) state.go(Screen.VodDetail(site, h.vodId))
                        }
                    )
                }
            }
            Spacer(Modifier.height(30.dp))
        }

        SectionTitle("点播源 · ${sites.size} 个")
        Spacer(Modifier.height(12.dp))
        if (sites.isEmpty()) {
            Text(
                "尚未配置点播接口，请到「设置」中填写 TVBox 配置地址",
                color = TextSecondary, fontSize = 15.sp
            )
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                itemsIndexed(sites) { _, site ->
                    FocusSurface(
                        onClick = { state.go(Screen.VodList(site)) },
                        corner = 14.dp
                    ) {
                        Column(
                            Modifier
                                .width(200.dp)
                                .padding(18.dp)
                        ) {
                            Text(site.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "类型 ${site.type} · ${if (site.searchable) "可搜索" else "仅浏览"}",
                                color = TextSecondary, fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(40.dp))
    }
}

@Composable
private fun LiveHomeContent(state: AppState, groups: List<LiveGroup>) {
    Column(Modifier.fillMaxSize()) {
        SectionTitle("直播分组 · ${groups.size} 组")
        Spacer(Modifier.height(16.dp))
        if (groups.isEmpty()) {
            EmptyHint("未找到直播源，请到「设置」中填写 M3U / TXT 直播源地址")
        } else {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                itemsIndexed(groups) { gi, g ->
                    FocusSurface(onClick = { state.go(Screen.Live(gi, 0)) }, corner = 14.dp) {
                        Column(Modifier.width(220.dp).padding(18.dp)) {
                            Text(g.name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Text("${g.channels.size} 个频道", color = TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

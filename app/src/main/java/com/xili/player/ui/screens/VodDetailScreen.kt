package com.xili.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.xili.player.data.*
import com.xili.player.ui.AppState
import com.xili.player.ui.Screen
import com.xili.player.ui.components.*
import com.xili.player.ui.theme.Background
import com.xili.player.ui.theme.TextPrimary
import com.xili.player.ui.theme.TextSecondary

@Composable
fun VodDetailScreen(site: Site, vodId: String, state: AppState) {
    BackHandler { state.back() }
    var detail by remember { mutableStateOf<VodDetail?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var srcIdx by remember { mutableIntStateOf(0) }

    LaunchedEffect(vodId) {
        detail = Repository.fetchVodDetail(site, vodId)
        loaded = true
    }
    val d = detail
    if (d == null) {
        if (loaded) {
            Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Text("详情读取失败或接口暂不可用", color = TextSecondary, fontSize = 16.sp)
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("返回") { state.back() }
                }
            }
        } else LoadingBox()
        return
    }

    fun play(epIdx: Int) {
        val ep = d.sources.getOrNull(srcIdx)?.episodes?.getOrNull(epIdx) ?: return
        state.go(
            Screen.Player(
                title = "${d.name} · ${ep.title}",
                rawUrl = ep.url,
                site = site,
                history = HistoryEntry(site.key, d.vodId, d.name, d.pic, srcIdx, epIdx, 0L)
            )
        )
    }

    Box(Modifier.fillMaxSize().background(Background)) {
        AsyncImage(
            model = d.pic, contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(320.dp)
        )
        Box(
            Modifier.fillMaxWidth().height(320.dp).background(
                Brush.verticalGradient(listOf(Color.Transparent, Background))
            )
        )
        Column(Modifier.fillMaxSize().padding(36.dp).verticalScroll(rememberScrollState())) {
            Spacer(Modifier.height(180.dp))
            TvChip("← 返回", false) { state.back() }
            Spacer(Modifier.height(12.dp))
            Text(d.name, color = TextPrimary, fontSize = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Text(
                "${d.typeName} · ${d.year} · ${d.area} · ${d.remarks}",
                color = TextSecondary, fontSize = 14.sp
            )
            Spacer(Modifier.height(8.dp))
            Text("导演：${d.director}　主演：${d.actor}", color = TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.height(10.dp))
            Text(d.content, color = TextSecondary, fontSize = 14.sp, maxLines = 3)
            Spacer(Modifier.height(18.dp))
            if (d.sources.isNotEmpty()) {
                PrimaryButton("▶ 立即播放") { play(0) }
            } else {
                Text("暂无可播放线路", color = TextSecondary, fontSize = 15.sp)
            }
            Spacer(Modifier.height(20.dp))
            SectionTitle("线路")
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(d.sources) { i, s ->
                    TvChip(s.name, i == srcIdx) { srcIdx = i }
                }
            }
            Spacer(Modifier.height(16.dp))
            val eps = d.sources.getOrNull(srcIdx)?.episodes ?: emptyList()
            SectionTitle("选集 · ${eps.size} 集")
            Spacer(Modifier.height(10.dp))
            if (eps.isNotEmpty()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(92.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(240.dp)
                ) {
                    itemsIndexed(eps) { i, ep ->
                        TvChip(ep.title, false) { play(i) }
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

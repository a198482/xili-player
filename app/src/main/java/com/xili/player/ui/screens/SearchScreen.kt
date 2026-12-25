package com.xili.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xili.player.data.*
import com.xili.player.ui.AppState
import com.xili.player.ui.Screen
import com.xili.player.ui.components.*
import com.xili.player.ui.theme.SurfaceCard
import com.xili.player.ui.theme.TextPrimary
import com.xili.player.ui.theme.TextSecondary
import kotlinx.coroutines.launch

@Composable
fun SearchScreen(state: AppState) {
    BackHandler { state.back() }
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Pair<Site, VodItem>>>(emptyList()) }
    var searched by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }

    fun doSearch() {
        if (text.isBlank()) return
        loading = true; searched = true; results = emptyList()
        scope.launch {
            val found = mutableListOf<Pair<Site, VodItem>>()
            state.config.sites.filter { it.searchable }.forEach { s ->
                Repository.search(s, text).forEach { found.add(s to it) }
            }
            results = found
            loading = false
        }
    }

    Row(Modifier.fillMaxSize().padding(28.dp)) {
        Column(Modifier.width(430.dp)) {
            BrandLogo()
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(SurfaceCard)
                    .border(1.5.dp, Color(0xFF2E3833), RoundedCornerShape(10.dp)).padding(16.dp)
            ) {
                Text(
                    if (text.isEmpty()) "输入影片名称…" else text,
                    color = if (text.isEmpty()) TextSecondary else TextPrimary, fontSize = 17.sp
                )
            }
            Spacer(Modifier.height(16.dp))
            TvKeyboard(onKey = { k ->
                when (k) {
                    is KeyAction.Char -> text += k.c
                    KeyAction.Delete -> text = text.dropLast(1)
                    KeyAction.Clear -> text = ""
                    KeyAction.Space -> text += " "
                    KeyAction.Confirm -> doSearch()
                }
            })
        }
        Spacer(Modifier.width(30.dp))
        Box(Modifier.weight(1f)) {
            when {
                loading -> LoadingBox("正在全部站源搜索…")
                results.isNotEmpty() -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(140.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    itemsIndexed(results) { _, pair ->
                        PosterCard(pair.second.name, pair.second.pic, pair.first.name) {
                            state.go(Screen.VodDetail(pair.first, pair.second.vodId))
                        }
                    }
                }
                searched -> EmptyHint("未找到相关影片")
                else -> EmptyHint("使用左侧键盘输入片名，点「确定」搜索")
            }
        }
    }
}

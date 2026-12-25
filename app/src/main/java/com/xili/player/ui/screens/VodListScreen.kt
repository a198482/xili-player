package com.xili.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.xili.player.data.*
import com.xili.player.ui.AppState
import com.xili.player.ui.Screen
import com.xili.player.ui.components.*
import kotlinx.coroutines.launch

@Composable
fun VodListScreen(site: Site, state: AppState) {
    BackHandler { state.back() }
    val scope = rememberCoroutineScope()
    var classes by remember { mutableStateOf<List<VodClass>>(emptyList()) }
    var classSel by remember { mutableIntStateOf(0) }
    var items by remember { mutableStateOf<List<VodItem>>(emptyList()) }
    var page by remember { mutableIntStateOf(1) }
    var totalPages by remember { mutableIntStateOf(1) }
    var loading by remember { mutableStateOf(true) }

    fun load(typeId: String, pg: Int, append: Boolean) {
        loading = true
        scope.launch {
            val (list, pages) = Repository.fetchVodList(site, typeId, pg)
            items = if (append) items + list else list
            totalPages = pages
            page = pg
            loading = false
        }
    }

    LaunchedEffect(site) {
        classes = Repository.fetchVodClass(site)
        if (classes.isNotEmpty()) load(classes[0].typeId, 1, false) else load("", 1, false)
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrandLogo()
            Spacer(Modifier.width(16.dp))
            TvChip("← 返回", false) { state.back() }
            Spacer(Modifier.width(12.dp))
            TvChip(site.name, true) {}
        }
        Spacer(Modifier.height(16.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(classes) { i, c ->
                TvChip(c.typeName, i == classSel) {
                    classSel = i
                    load(c.typeId, 1, false)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        when {
            items.isEmpty() && loading -> LoadingBox()
            items.isEmpty() -> EmptyHint("该分类暂无内容")
            else -> LazyVerticalGrid(
                columns = GridCells.Adaptive(140.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.weight(1f)
            ) {
                itemsIndexed(items) { _, v ->
                    PosterCard(v.name, v.pic, v.remarks) {
                        state.go(Screen.VodDetail(site, v.vodId))
                    }
                }
                if (page < totalPages) item(span = { GridItemSpan(maxLineSpan) }) {
                    TvChip("加载更多（第 $page / $totalPages 页）", false) {
                        classes.getOrNull(classSel)?.let { load(it.typeId, page + 1, true) }
                    }
                }
            }
        }
    }
}

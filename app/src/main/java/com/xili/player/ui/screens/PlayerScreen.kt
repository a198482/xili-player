package com.xili.player.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.xili.player.data.HistoryEntry
import com.xili.player.data.HistoryStore
import com.xili.player.data.Repository
import com.xili.player.data.Site
import com.xili.player.ui.components.EmptyHint
import com.xili.player.ui.components.LoadingBox
import com.xili.player.ui.theme.XiliGreenLight
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(
    title: String,
    rawUrl: String,
    site: Site?,
    history: HistoryEntry?,
    resumeMs: Long,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var resolvedUrl by remember { mutableStateOf<String?>(null) }
    var resolvedHeaders by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var failed by remember { mutableStateOf(false) }

    LaunchedEffect(rawUrl) {
        runCatching {
            val result = if (site != null) Repository.resolvePlayUrl(site, rawUrl)
            else rawUrl to emptyMap<String, String>()
            resolvedHeaders = result.second
            resolvedUrl = result.first
        }.onFailure { failed = true }
    }

    if (failed) {
        EmptyHint("播放地址解析失败，请更换线路或稍后重试")
        BackHandler { onBack() }
        return
    }

    val player = remember { ExoPlayer.Builder(context).build() }
    var showCtl by remember { mutableStateOf(true) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var buffering by remember { mutableStateOf(false) }

    LaunchedEffect(resolvedUrl) {
        val u = resolvedUrl ?: return@LaunchedEffect
        if (u.isBlank()) {
            failed = true
            return@LaunchedEffect
        }
        val ds = DefaultHttpDataSource.Factory()
        if (resolvedHeaders.isNotEmpty()) ds.setDefaultRequestProperties(resolvedHeaders)
        player.setMediaSource(DefaultMediaSourceFactory(ds).createMediaSource(MediaItem.fromUri(u)))
        player.prepare()
        if (resumeMs > 0) player.seekTo(resumeMs)
        player.playWhenReady = true
    }
    LaunchedEffect(player) {
        while (true) {
            pos = player.currentPosition.coerceAtLeast(0)
            dur = player.duration.coerceAtLeast(0)
            buffering = player.playbackState == Player.STATE_BUFFERING
            delay(500)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            history?.let { HistoryStore.save(context, it.copy(positionMs = player.currentPosition)) }
            player.release()
        }
    }
    LaunchedEffect(showCtl) { if (showCtl) { delay(4500); showCtl = false } }

    Box(
        Modifier.fillMaxSize().background(Color.Black).onKeyEvent { ev ->
            val nativeEvent = ev.nativeKeyEvent
            if (nativeEvent.action != KeyEvent.ACTION_DOWN) return@onKeyEvent false
            showCtl = true
            when (nativeEvent.keyCode) {
                KeyEvent.KEYCODE_DPAD_LEFT -> { player.seekBack(); true }
                KeyEvent.KEYCODE_DPAD_RIGHT -> { player.seekForward(); true }
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                    if (player.isPlaying) player.pause() else player.play()
                    true
                }
                else -> false
            }
        }
    ) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = false } },
            modifier = Modifier.fillMaxSize()
        )
        if (resolvedUrl == null) LoadingBox("解析播放地址…")
        if (buffering) CircularProgressIndicator(Modifier.align(Alignment.Center), color = XiliGreenLight)
        if (showCtl && resolvedUrl != null) {
            Box(
                Modifier.fillMaxWidth().align(Alignment.TopStart).background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.7f), Color.Transparent))
                ).padding(20.dp)
            ) {
                Text(title, color = Color.White, fontSize = 18.sp)
            }
            val frac = if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f
            Box(
                Modifier.fillMaxWidth().align(Alignment.BottomStart).background(
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f)))
                ).padding(20.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(fmt(pos), color = Color.White, fontSize = 13.sp)
                    Spacer(Modifier.width(12.dp))
                    Box(Modifier.weight(1f).height(4.dp).background(Color.White.copy(alpha = 0.25f))) {
                        Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(XiliGreenLight))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(fmt(dur), color = Color.White, fontSize = 13.sp)
                }
            }
        }
    }
    BackHandler { if (showCtl) showCtl = false else onBack() }
}

private fun fmt(ms: Long): String {
    if (ms <= 0) return "00:00"
    val s = ms / 1000
    return "%02d:%02d".format(s / 60, s % 60)
}

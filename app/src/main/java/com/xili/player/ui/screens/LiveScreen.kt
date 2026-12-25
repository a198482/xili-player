package com.xili.player.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.xili.player.data.LiveGroup
import com.xili.player.data.Repository
import com.xili.player.ui.AppState
import com.xili.player.ui.components.EmptyHint
import com.xili.player.ui.components.LoadingBox
import com.xili.player.ui.components.TvChip
import com.xili.player.ui.theme.XiliGreenLight
import kotlinx.coroutines.delay

@Composable
fun LiveScreen(state: AppState, startGroup: Int, startChannel: Int) {
    val context = LocalContext.current
    var groups by remember { mutableStateOf<List<LiveGroup>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    var gi by remember { mutableIntStateOf(startGroup.coerceAtLeast(0)) }
    var ci by remember { mutableIntStateOf(startChannel.coerceAtLeast(0)) }
    var urlIdx by remember { mutableIntStateOf(0) }
    var showList by remember { mutableStateOf(false) }
    var numBuf by remember { mutableStateOf("") }
    var err by remember { mutableStateOf(false) }
    var buffering by remember { mutableStateOf(false) }

    val player = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) { onDispose { player.release() } }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                val ch = groups.getOrElse(gi) { LiveGroup("", emptyList()) }.channels.getOrNull(ci) ?: return
                if (urlIdx + 1 < ch.urls.size) urlIdx += 1 else err = true
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(Unit) {
        groups = Repository.loadLiveGroups(context, state.config)
        loaded = true
    }
    LaunchedEffect(player) {
        while (true) {
            buffering = player.playbackState == Player.STATE_BUFFERING
            delay(400)
        }
    }

    val channels = groups.getOrElse(gi) { LiveGroup("", emptyList()) }.channels
    val channel = channels.getOrNull(ci)

    LaunchedEffect(channel, urlIdx) {
        val ch = channel ?: return@LaunchedEffect
        val url = ch.urls.getOrNull(urlIdx) ?: ch.urls.firstOrNull() ?: return@LaunchedEffect
        err = false
        player.setMediaItem(MediaItem.fromUri(url))
        player.prepare()
        player.playWhenReady = true
    }

    fun jump(idx: Int) {
        if (channels.isEmpty()) return
        ci = idx.coerceIn(0, channels.size - 1)
        urlIdx = 0
    }

    if (!loaded) { LoadingBox("正在加载直播源…"); return }
    if (groups.isEmpty()) {
        EmptyHint("没有可用直播源，请到「设置」中配置")
        BackHandler { state.back() }
        return
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black).onKeyEvent { ev ->
            val nativeEvent = ev.nativeKeyEvent
            if (nativeEvent.action != KeyEvent.ACTION_DOWN) return@onKeyEvent false
            when (nativeEvent.keyCode) {
                KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_CHANNEL_UP ->
                    if (!showList) { jump(ci + 1); true } else false
                KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_CHANNEL_DOWN ->
                    if (!showList) { jump(ci - 1); true } else false
                KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
                KeyEvent.KEYCODE_MENU -> { showList = !showList; true }
                else -> {
                    val d = digitOf(nativeEvent.keyCode)
                    if (d >= 0 && !showList) {
                        numBuf = (numBuf + d).take(3)
                        if (numBuf.length >= 3) { jump(numBuf.toInt() - 1); numBuf = "" }
                        true
                    } else false
                }
            }
        }
    ) {
        AndroidView(
            factory = { ctx -> PlayerView(ctx).apply { this.player = player; useController = false } },
            modifier = Modifier.fillMaxSize()
        )
        Row(Modifier.align(Alignment.TopStart).padding(20.dp)) {
            Text(
                "【%03d】".format(ci + 1), color = XiliGreenLight,
                fontSize = 20.sp, fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.width(10.dp))
            Text(
                channel?.name ?: "", color = Color.White,
                fontSize = 20.sp, fontWeight = FontWeight.Bold
            )
        }
        if (numBuf.isNotEmpty()) {
            Text(
                numBuf.padStart(3, '-'), color = XiliGreenLight, fontSize = 48.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        if (err && !buffering) {
            Text(
                "播放失败，按上下键换台", color = Color.White, fontSize = 16.sp,
                modifier = Modifier.align(Alignment.Center)
            )
        }
        if (buffering) {
            CircularProgressIndicator(Modifier.align(Alignment.Center), color = XiliGreenLight)
        }
        if (showList) {
            Column(
                Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(340.dp)
                    .background(Color.Black.copy(alpha = 0.88f)).padding(14.dp)
            ) {
                LazyRow {
                    itemsIndexed(groups) { i, g ->
                        TvChip(g.name, i == gi) {
                            gi = i; ci = 0; urlIdx = 0
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn {
                    itemsIndexed(channels) { i, ch ->
                        val sel = i == ci
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                            Text(
                                if (sel) "▶ " else "   ",
                                color = if (sel) XiliGreenLight else Color.White, fontSize = 15.sp
                            )
                            Text(
                                ch.name,
                                color = if (sel) XiliGreenLight else Color.White, fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }
    BackHandler { if (showList) showList = false else state.back() }
}

private fun digitOf(code: Int): Int = when (code) {
    in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> code - KeyEvent.KEYCODE_0
    in KeyEvent.KEYCODE_NUMPAD_0..KeyEvent.KEYCODE_NUMPAD_9 -> code - KeyEvent.KEYCODE_NUMPAD_0
    else -> -1
}

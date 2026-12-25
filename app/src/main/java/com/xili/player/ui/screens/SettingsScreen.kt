package com.xili.player.ui.screens

import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xili.player.data.Settings
import com.xili.player.ui.AppState
import com.xili.player.ui.components.*
import com.xili.player.ui.theme.SurfaceCard
import com.xili.player.ui.theme.TextPrimary
import com.xili.player.ui.theme.TextSecondary
import com.xili.player.ui.theme.XiliGreenLight

@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun SettingsScreen(state: AppState, onSaved: () -> Unit) {
    val context = LocalContext.current
    val keyboard = LocalSoftwareKeyboardController.current
    val vodFocus = remember { FocusRequester() }
    val liveFocus = remember { FocusRequester() }
    var vodUrl by remember { mutableStateOf(Settings.vodConfigUrl(context)) }
    var liveUrl by remember { mutableStateOf(Settings.liveUrl(context)) }
    var savedHint by remember { mutableStateOf("") }

    fun persist() {
        Settings.saveVodConfigUrl(context, vodUrl.trim())
        Settings.saveLiveUrl(context, liveUrl.trim())
        onSaved()
    }

    BackHandler {
        keyboard?.hide()
        persist()
        state.back()
    }
    LaunchedEffect(Unit) { vodFocus.requestFocus() }

    Row(Modifier.fillMaxSize().padding(32.dp)) {
        Column(Modifier.weight(1f)) {
            BrandLogo()
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("播放配置", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                PrimaryButton("保存配置") {
                    keyboard?.hide()
                    persist()
                    savedHint = "配置已保存，可以直接返回点播"
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "选中地址框后按确认键输入；完成或返回时都会自动保存。",
                color = TextSecondary, fontSize = 14.sp
            )
            if (savedHint.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("✓ $savedHint", color = XiliGreenLight, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(18.dp))
            UrlInputField(
                label = "点播配置地址（TVBox JSON）",
                value = vodUrl,
                onValueChange = { vodUrl = it },
                placeholder = "请输入或粘贴点播配置地址",
                focusRequester = vodFocus,
                imeAction = ImeAction.Next,
                onNext = {
                    persist()
                    savedHint = "点播地址已自动保存"
                    liveFocus.requestFocus()
                },
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TvChip("清空点播地址", selected = false) {
                    vodUrl = ""
                    persist()
                    savedHint = "点播地址已清空并保存"
                }
            }
            Spacer(Modifier.height(14.dp))
            UrlInputField(
                label = "直播源地址（M3U / TXT，可留空）",
                value = liveUrl,
                onValueChange = { liveUrl = it },
                placeholder = "请输入或粘贴直播源地址",
                focusRequester = liveFocus,
                imeAction = ImeAction.Done,
                onDone = {
                    keyboard?.hide()
                    persist()
                    savedHint = "配置已自动保存，可以直接返回点播"
                },
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TvChip("清空直播地址", selected = false) {
                    liveUrl = ""
                    persist()
                    savedHint = "直播地址已清空并保存"
                }
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton("保存并返回") {
                keyboard?.hide()
                persist()
                state.back()
            }
        }
        Spacer(Modifier.width(30.dp))
        Column(
            Modifier.width(286.dp).clip(RoundedCornerShape(14.dp)).background(SurfaceCard)
                .border(1.dp, Color(0xFF2E3833), RoundedCornerShape(14.dp)).padding(20.dp)
        ) {
            Text("遥控器操作", color = TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))
            Text("方向键", color = XiliGreenLight, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("在地址框、清空和保存按钮之间移动", color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(12.dp))
            Text("确认键 / OK", color = XiliGreenLight, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("唤起电视系统输入法；可粘贴完整地址", color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(12.dp))
            Text("自动保存", color = XiliGreenLight, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("输入法完成、点保存按钮或返回点播，都会保存地址", color = TextSecondary, fontSize = 13.sp, lineHeight = 20.sp)
            Spacer(Modifier.height(16.dp))
            Text(
                "点播兼容 TVBox 配置；直播支持 M3U 和 TXT（#genre#）格式。",
                color = TextSecondary, fontSize = 12.sp, lineHeight = 19.sp
            )
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun UrlInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    focusRequester: FocusRequester,
    imeAction: ImeAction,
    onNext: (() -> Unit)? = null,
    onDone: (() -> Unit)? = null,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var focused by remember { mutableStateOf(false) }

    Column {
        Text(label, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = TextPrimary, fontSize = 15.sp),
            cursorBrush = SolidColor(XiliGreenLight),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onNext = { onNext?.invoke() },
                onDone = { onDone?.invoke() },
            ),
            modifier = Modifier.fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { focused = it.isFocused }
                .onKeyEvent { event ->
                    val nativeEvent = event.nativeKeyEvent
                    if (nativeEvent.action == KeyEvent.ACTION_DOWN &&
                        (nativeEvent.keyCode == KeyEvent.KEYCODE_DPAD_CENTER ||
                            nativeEvent.keyCode == KeyEvent.KEYCODE_ENTER)
                    ) {
                        focusRequester.requestFocus()
                        keyboard?.show()
                        true
                    } else false
                }
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF151C18))
                .border(
                    if (focused) 2.dp else 1.dp,
                    if (focused) XiliGreenLight else Color(0xFF2E3833),
                    RoundedCornerShape(10.dp),
                ),
            decorationBox = { innerTextField ->
                Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp)) {
                    if (value.isEmpty()) {
                        Text(placeholder, color = TextSecondary, fontSize = 15.sp)
                    }
                    innerTextField()
                }
            },
        )
        Spacer(Modifier.height(5.dp))
        Text(
            if (focused) "按确认键打开电视输入法；完成时自动保存" else "遥控器选中后可编辑",
            color = if (focused) XiliGreenLight else TextSecondary,
            fontSize = 11.sp,
        )
    }
}

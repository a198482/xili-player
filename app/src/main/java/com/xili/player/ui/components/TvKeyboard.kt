package com.xili.player.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.xili.player.ui.theme.TextPrimary
import com.xili.player.ui.theme.XiliGreen
import com.xili.player.ui.theme.XiliGreenLight

sealed interface KeyAction {
    data class Char(val c: String) : KeyAction
    data object Delete : KeyAction
    data object Clear : KeyAction
    data object Space : KeyAction
    data object Confirm : KeyAction
}

@Composable
fun TvKeyboard(onKey: (KeyAction) -> Unit, modifier: Modifier = Modifier) {
    val rows = listOf(
        listOf("1","2","3","4","5","6","7","8","9","0"),
        listOf("Q","W","E","R","T","Y","U","I","O","P"),
        listOf("A","S","D","F","G","H","J","K","L","."),
        listOf("Z","X","C","V","B","N","M",":","/","-"),
    )
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k -> KeyCap(k) { onKey(KeyAction.Char(k)) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            KeyCap("清空", 1.55f) { onKey(KeyAction.Clear) }
            KeyCap("删除", 1.55f) { onKey(KeyAction.Delete) }
            KeyCap("空格", 1.55f) { onKey(KeyAction.Space) }
            KeyCap("确定", 3.2f, accent = true) { onKey(KeyAction.Confirm) }
        }
    }
}

@Composable
private fun RowScope.KeyCap(label: String, weight: Float = 1f, accent: Boolean = false, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val bg = when {
        accent && focused -> XiliGreenLight
        accent -> XiliGreen
        focused -> Color(0xFF2A3B31)
        else -> Color(0xFF1A2320)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .weight(weight)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                1.5.dp,
                if (focused) XiliGreenLight else Color(0xFF2E3833),
                RoundedCornerShape(8.dp)
            )
            .focusable(interactionSource = interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (accent || focused) Color.White else TextPrimary,
            fontSize = 15.sp,
            fontWeight = if (accent) FontWeight.Bold else FontWeight.Normal
        )
    }
}

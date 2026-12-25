package com.xili.player.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.xili.player.ui.theme.SurfaceCard
import com.xili.player.ui.theme.TextPrimary
import com.xili.player.ui.theme.TextSecondary
import com.xili.player.ui.theme.XiliGreen
import com.xili.player.ui.theme.XiliGreenLight

@Composable
fun FocusSurface(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    corner: Dp = 12.dp,
    glowColor: Color = XiliGreenLight,
    content: @Composable () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (focused) 1.06f else 1f, tween(180), label = "scale")
    val alpha by animateFloatAsState(if (focused) 0.95f else 0f, tween(180), label = "glow")

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(corner))
            .background(SurfaceCard)
            .border(
                width = 2.dp,
                brush = Brush.verticalGradient(listOf(glowColor.copy(alpha = alpha), glowColor.copy(alpha = alpha * 0.6f))),
                shape = RoundedCornerShape(corner)
            )
            .focusable(interactionSource = interaction)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            )
    ) { content() }
}

@Composable
fun PosterCard(
    title: String,
    pic: String,
    remark: String,
    modifier: Modifier = Modifier,
    width: Dp = 132.dp,
    onClick: () -> Unit,
) {
    Column(modifier = modifier.width(width)) {
        FocusSurface(onClick = onClick, corner = 12.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(width * 1.42f)
                    .background(Color(0xFF101613))
            ) {
                if (pic.isNotEmpty()) {
                    AsyncImage(
                        model = pic,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text(
                        text = title.take(2),
                        color = TextSecondary,
                        fontSize = 22.sp,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                if (remark.isNotEmpty()) {
                    Text(
                        text = remark,
                        color = Color.White,
                        fontSize = 11.sp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(XiliGreen.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            color = TextPrimary,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun TvChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = if (selected) XiliGreen else Color(0xFF222A26)
    val fg = if (selected) Color.White else TextPrimary
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .then(
                if (selected) Modifier.border(2.dp, XiliGreenLight, RoundedCornerShape(20.dp))
                else Modifier.border(1.dp, Color(0xFF2E3833), RoundedCornerShape(20.dp))
            )
            .focusable()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp)
    ) {
        Text(text = text, color = fg, fontSize = 14.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val scale by animateFloatAsState(if (focused) 1.05f else 1f, tween(160), label = "b")
    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .background(if (focused) XiliGreenLight else XiliGreen)
            .border(1.dp, if (focused) Color.White else Color.Transparent, RoundedCornerShape(10.dp))
            .focusable(interactionSource = interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 30.dp, vertical = 12.dp)
    ) {
        Text(text, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun NavRailItem(
    label: String,
    icon: @Composable () -> Unit,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val bg = when {
        selected && focused -> XiliGreen
        selected -> Color(0xFF1D2A22)
        focused -> Color(0xFF26332B)
        else -> Color.Transparent
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .width(176.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                1.5.dp,
                if (focused) XiliGreenLight else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .focusable(interactionSource = interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        icon()
        Spacer(Modifier.width(12.dp))
        Text(label, color = if (selected) Color.White else TextPrimary, fontSize = 15.sp)
    }
}

@Composable
fun SectionTitle(title: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Box(Modifier.size(width = 4.dp, height = 18.dp).background(XiliGreenLight, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(10.dp))
        Text(title, color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LoadingBox(text: String = "加载中…") {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(color = XiliGreenLight)
        Spacer(Modifier.height(16.dp))
        Text(text, color = TextSecondary, fontSize = 14.sp)
    }
}

@Composable
fun EmptyHint(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = TextSecondary, fontSize = 16.sp)
    }
}

@Composable
fun BrandLogo() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(XiliGreen),
            contentAlignment = Alignment.Center
        ) {
            Text("▶", color = Color.White, fontSize = 15.sp)
        }
        Spacer(Modifier.width(10.dp))
        Text("喜力播放器", color = TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
    }
}

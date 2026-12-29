package com.lightmeter.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightmeter.app.R

internal val Ink = Color(0xff294b2d)
internal val Paper = Color(0xfffffaed)
internal val Strawberry = Color(0xffee4938)
internal val Butter = Color(0xffffe488)
private val LabelShape = RoundedCornerShape(22.dp, 17.dp, 24.dp, 15.dp)

@Composable
internal fun Notebook(instant: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < .5f
    val base = when {
        dark -> if (instant) Color(0xff382729) else Color(0xff1b3027)
        instant -> Color(0xffffe6df)
        else -> Color(0xffe2f3df)
    }
    Column(
        Modifier.fillMaxSize().background(base).drawBehind {
            val pitch = 26.dp.toPx()
            val stripe = Color.White.copy(alpha = if (dark) .038f else .22f)
            var x = 0f
            while (x < size.width + pitch) {
                drawLine(stripe, Offset(x, 0f), Offset(x, size.height), pitch / 2)
                x += pitch
            }
            var y = 0f
            while (y < size.height + pitch) {
                drawLine(stripe, Offset(0f, y), Offset(size.width, y), pitch / 2)
                y += pitch
            }
        }.systemBarsPadding().padding(horizontal = 14.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        content = content,
    )
}

@Composable
internal fun Washi(modifier: Modifier = Modifier) {
    Canvas(modifier.size(90.dp, 20.dp).clip(RoundedCornerShape(2.dp)).background(Color(0xfff9aa91))) {
        var x = 0f
        while (x < size.width + size.height) {
            drawLine(Color(0xffffd6b9), Offset(x, 0f), Offset(x - size.height, size.height), 5.dp.toPx())
            x += 14.dp.toPx()
        }
    }
}

@Composable
internal fun Bunny(good: Boolean, modifier: Modifier = Modifier) {
    val progress = remember(good) { Animatable(0f) }
    LaunchedEffect(progress) { progress.animateTo(1f, spring(.52f, 240f)) }
    Image(
        painterResource(if (good) R.drawable.roll_bunny else R.drawable.roll_camera),
        null,
        modifier.graphicsLayer {
            rotationZ = (1 - progress.value) * -14
            scaleX = .76f + progress.value * .24f
            scaleY = scaleX
        },
    )
}

@Composable
internal fun StickerTitle(text: String) {
    Box(Modifier.rotate(-3f).background(Paper, LabelShape).padding(horizontal = 16.dp, vertical = 3.dp)) {
        Text(text, color = Ink, fontSize = 25.sp, fontWeight = FontWeight.Black, maxLines = 1,
            modifier = Modifier.drawBehind {
                drawLine(Color(0xffffc539), Offset(0f, size.height), Offset(size.width, size.height - 3.dp.toPx()),
                    4.dp.toPx(), StrokeCap.Round)
            })
        Text("✦", color = Strawberry, fontSize = 20.sp,
            modifier = Modifier.align(Alignment.TopEnd).offset(17.dp, (-10).dp))
    }
}

@Composable
internal fun PaperIcon(icon: ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick, Modifier.size(48.dp)) {
        Icon(icon, label, Modifier.size(41.dp).shadow(2.dp, LabelShape).background(Paper).padding(8.dp), tint = Ink)
    }
}

@Composable
internal fun NotebookHeader(title: String, onBack: () -> Unit, onAction: () -> Unit, info: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(bottom = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        PaperIcon(Icons.AutoMirrored.Rounded.ArrowBack, "返回", onBack)
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { StickerTitle(title) }
        PaperIcon(if (info) Icons.Rounded.Info else Icons.Rounded.Settings, if (info) "试拍详情" else "设置", onAction)
    }
}

@Composable
internal fun LiveStrip(text: String) {
    Row(Modifier.fillMaxWidth().height(58.dp), horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f, fill = false).rotate(-3f).background(Butter, RoundedCornerShape(9.dp))
            .padding(horizontal = 13.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.WbSunny, null, tint = Ink, modifier = Modifier.size(19.dp))
            Text(text, Modifier.padding(start = 6.dp), color = Ink, fontSize = 16.sp,
                fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Bunny(false, Modifier.size(58.dp))
    }
}

@Composable
internal fun DeviceArt(resource: Int, modifier: Modifier) {
    // Keep the selector's product photos, but use illustrated stickers on the controls.
    val image = when (resource) {
        R.drawable.preset_power_flash -> R.drawable.sticker_camera
        R.drawable.film_iso800 -> R.drawable.sticker_roll
        else -> resource
    }
    Image(painterResource(image), null, modifier)
}

@Composable
private fun DeviceSticker(resource: Int, label: String, description: String, tilt: Float, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val rotation by animateFloatAsState(if (pressed) -tilt else tilt, label = "贴纸翘起")
    Column(
        Modifier.widthIn(max = 104.dp).rotate(rotation).shadow(2.dp, LabelShape)
            .background(Paper).clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }.padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DeviceArt(resource, Modifier.size(72.dp, 43.dp))
        Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Ink, maxLines = 1,
            overflow = TextOverflow.Ellipsis)
    }
}

@Composable
internal fun ShutterRow(
    camera: Int, cameraLabel: String, film: Int, filmLabel: String, enabled: Boolean,
    onCamera: () -> Unit, onFilm: () -> Unit, onCapture: () -> Unit,
) {
    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            DeviceSticker(camera, cameraLabel, "选择机型", -7f, onCamera)
        }
        val interactions = remember { MutableInteractionSource() }
        val pressed by interactions.collectIsPressedAsState()
        val scale by animateFloatAsState(if (pressed) .78f else 1f, spring(.47f, 540f), label = "快门回弹")
        Box(Modifier.size(83.dp).alpha(if (enabled) 1f else .52f).shadow(5.dp, CircleShape)
            .background(Paper).clickable(interactions, indication = null, enabled = enabled,
                role = Role.Button, onClick = onCapture)
            .semantics { contentDescription = "试拍" }.padding(4.dp)
            .border(4.dp, Strawberry, CircleShape).padding(6.dp).scale(scale)
            .background(Strawberry, CircleShape))
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            DeviceSticker(film, filmLabel, "选择耗材", 7f, onFilm)
        }
    }
}

@Composable
internal fun AdviceBubble(title: String, detail: String, good: Boolean, onClick: () -> Unit) {
    val pop = remember { Animatable(.8f) }
    LaunchedEffect(Unit) { pop.animateTo(1f, spring(.58f, 340f)) }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).scale(pop.value),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        Bunny(good, Modifier.size(74.dp))
        Row(Modifier.weight(1f, fill = false).shadow(2.dp, LabelShape).background(Paper)
            .border(1.dp, Ink, LabelShape).clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f, fill = false)) {
                Text(title, fontSize = 18.sp, color = Ink, fontWeight = FontWeight.Black, maxLines = 2)
                Text(detail, fontSize = 13.sp, color = Ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.Rounded.ChevronRight, "查看详情", tint = Ink)
        }
    }
}

@Composable
internal fun PrintActions(saving: Boolean, onRetry: () -> Unit, onSave: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 5.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(onRetry, Modifier.weight(1f).heightIn(min = 48.dp), enabled = !saving,
            colors = ButtonDefaults.buttonColors(containerColor = Paper, contentColor = Ink), shape = LabelShape,
            contentPadding = PaddingValues(6.dp)) {
            Icon(Icons.Rounded.Refresh, null)
            Text("重拍", fontWeight = FontWeight.Bold)
        }
        Button(onSave, Modifier.weight(1.6f).heightIn(min = 48.dp), enabled = !saving,
            colors = ButtonDefaults.buttonColors(containerColor = Ink, contentColor = Paper),
            contentPadding = PaddingValues(6.dp), shape = LabelShape) {
            if (saving) CircularProgressIndicator(Modifier.size(20.dp), color = Paper, strokeWidth = 2.dp)
            else Icon(Icons.Rounded.Download, null)
            Text(if (saving) " 保存中…" else " 保存模拟图", fontWeight = FontWeight.Bold)
        }
    }
}

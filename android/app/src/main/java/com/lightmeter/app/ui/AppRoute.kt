package com.lightmeter.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightmeter.app.BuildConfig
import com.lightmeter.app.R
import com.lightmeter.app.filmpreview.FilmPreviewRoute
import com.lightmeter.app.instantpreview.InstantPreviewRoute
import com.lightmeter.app.settings.SharedPreferencesAppSettingsStore
import com.lightmeter.app.ui.theme.AppThemeStyle

private enum class AppDestination {
    MODE_SELECTION,
    FILM_PREVIEW,
    INSTANT_CAMERA,
    PROFESSIONAL_METERING,
}

@Composable
fun AppRoute(
    themeStyle: AppThemeStyle,
    onThemeStyleChanged: (AppThemeStyle) -> Unit,
) {
    val context = LocalContext.current
    val settingsStore = remember(context) {
        SharedPreferencesAppSettingsStore(context.applicationContext)
    }
    var destination by rememberSaveable {
        mutableStateOf(AppDestination.MODE_SELECTION)
    }
    val appSettings = remember(settingsStore, destination) {
        settingsStore.load()
    }
    when (destination) {
        AppDestination.MODE_SELECTION -> ModeSelectionScreen(
            onFilmPreviewSelected = { destination = AppDestination.FILM_PREVIEW },
            onInstantCameraSelected = { destination = AppDestination.INSTANT_CAMERA },
            themeStyle = themeStyle,
            onThemeStyleChanged = onThemeStyleChanged,
            onProfessionalMeteringSelected = if (BuildConfig.DEBUG) {
                { destination = AppDestination.PROFESSIONAL_METERING }
            } else {
                null
            },
        )

        AppDestination.FILM_PREVIEW -> FilmPreviewRoute(
            onExit = { destination = AppDestination.MODE_SELECTION },
            calibrationOffset = appSettings.calibrationOffset,
            themeStyle = themeStyle,
            onThemeStyleChanged = onThemeStyleChanged,
        )

        AppDestination.INSTANT_CAMERA -> {
            InstantPreviewRoute(
                themeStyle = themeStyle,
                onThemeStyleChanged = onThemeStyleChanged,
                onExit = { destination = AppDestination.MODE_SELECTION },
            )
        }

        AppDestination.PROFESSIONAL_METERING -> MeteringRoute(
            calibrationOffset = appSettings.calibrationOffset,
            onExit = { destination = AppDestination.MODE_SELECTION },
            themeStyle = themeStyle,
            onThemeStyleChanged = onThemeStyleChanged,
        )
    }
}

@Composable
private fun ModeSelectionScreen(
    onFilmPreviewSelected: () -> Unit,
    onInstantCameraSelected: () -> Unit,
    themeStyle: AppThemeStyle,
    onThemeStyleChanged: (AppThemeStyle) -> Unit,
    onProfessionalMeteringSelected: (() -> Unit)?,
) {
    var showsSettings by rememberSaveable { mutableStateOf(false) }
    Notebook {
        Column(
            Modifier.widthIn(max = 470.dp).fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                StickerTitle("一拍即合")
                Box(Modifier.align(Alignment.CenterEnd)) {
                    PaperIcon(Icons.Outlined.Settings, "设置") { showsSettings = true }
                }
            }
            Text("Click & Click", color = MaterialTheme.colorScheme.onBackground,
                fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Bunny(false, Modifier.size(105.dp))
                Text("今天想拍点什么？", Modifier.rotate(3f)
                    .background(Butter, RoundedCornerShape(14.dp)).padding(10.dp),
                    color = Ink, fontWeight = FontWeight.Bold)
            }
            HomeFeatureCard(R.drawable.preset_power_flash, "一次性胶片相机",
                "试拍一张，看看曝光和色彩", -2.5f, onFilmPreviewSelected)
            HomeFeatureCard(R.drawable.home_instant_camera, "拍立得",
                "挑张相纸，预览构图", 2.5f, onInstantCameraSelected)
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showsSettings) {
        HomeSettingsDialog(
            themeStyle = themeStyle,
            onThemeStyleChanged = onThemeStyleChanged,
            onProfessionalMeteringSelected = onProfessionalMeteringSelected,
            onDismiss = { showsSettings = false },
        )
    }
}

@Composable
private fun HomeFeatureCard(
    imageResource: Int, title: String, description: String, tilt: Float, onClick: () -> Unit,
) {
    Box(Modifier.fillMaxWidth().padding(vertical = 8.dp).rotate(tilt)) {
        Row(Modifier.fillMaxWidth().shadow(5.dp, RoundedCornerShape(7.dp)).background(Paper)
            .clickable(onClick = onClick).padding(13.dp),
            verticalAlignment = Alignment.CenterVertically) {
            DeviceArt(imageResource, Modifier.weight(.39f).height(127.dp).rotate(-7f))
            Column(Modifier.weight(.61f).padding(start = 10.dp)) {
                Text(title, color = Ink, fontWeight = FontWeight.Black, fontSize = 20.sp)
                Text(description, color = Ink, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = Paper,
                    modifier = Modifier.align(Alignment.End).size(37.dp).background(Ink, CircleShape).padding(7.dp))
            }
        }
        Washi(Modifier.align(Alignment.TopCenter).offset(y = (-9).dp).rotate(-tilt * 2))
        Text("✦", Modifier.offset((-8).dp, (-11).dp), color = Strawberry, fontSize = 28.sp)
    }
}

@Composable
internal fun HomeSettingsDialog(
    themeStyle: AppThemeStyle,
    onThemeStyleChanged: (AppThemeStyle) -> Unit,
    onProfessionalMeteringSelected: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("设置") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "界面主题",
                    style = MaterialTheme.typography.labelLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppThemeStyle.entries
                        .filter(AppThemeStyle::available)
                        .forEach { style ->
                            FilterChip(
                                selected = themeStyle == style,
                                onClick = { onThemeStyleChanged(style) },
                                label = { Text(style.displayName) },
                            )
                        }
                }
                onProfessionalMeteringSelected?.let { onSelected ->
                    HorizontalDivider()
                    TextButton(
                        onClick = {
                            onDismiss()
                            onSelected()
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("专业测光")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成")
            }
        },
    )
}

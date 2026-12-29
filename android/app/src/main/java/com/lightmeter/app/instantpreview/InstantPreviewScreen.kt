package com.lightmeter.app.instantpreview

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.lightmeter.app.R
import com.lightmeter.app.filmpreview.FilmPhotoSaver
import com.lightmeter.app.metering.MeteringConfig
import com.lightmeter.app.metering.MeteringMode
import com.lightmeter.app.ui.*
import com.lightmeter.app.ui.theme.AppThemeStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class InstantSelector {
    CAMERA,
    FILM,
}

private data class InstantCameraOption(
    val id: String,
    val name: String,
    val imageResource: Int,
)

private data class InstantFilmOption(
    val id: String,
    val name: String,
    val iso: Int,
    val imageResource: Int,
    val frameResource: Int,
)

private val cameraOptions = listOf(
    InstantCameraOption(
        id = "fujifilm-instax-mini-12",
        name = "Fujifilm instax mini 12",
        imageResource = R.drawable.preset_instax_mini_12,
    ),
)

private val filmOptions = listOf(
    InstantFilmOption(
        id = "instax-mini-white",
        name = "instax mini 白框相纸",
        iso = 800,
        imageResource = R.drawable.instant_film_white,
        frameResource = R.drawable.instant_frame_white,
    ),
    InstantFilmOption(
        id = "instax-mini-black",
        name = "instax mini 黑框相纸",
        iso = 800,
        imageResource = R.drawable.instant_film_black,
        frameResource = R.drawable.instant_frame_black,
    ),
)

@Composable
fun InstantPreviewRoute(
    onExit: () -> Unit, themeStyle: AppThemeStyle, onThemeStyleChanged: (AppThemeStyle) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasPermission by remember { mutableStateOf(context.hasCameraPermission()) }
    var requested by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        hasPermission = it
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasPermission = context.hasCameraPermission()
    }
    var selector by rememberSaveable { mutableStateOf<InstantSelector?>(null) }
    var selectedCameraId by rememberSaveable { mutableStateOf(cameraOptions.first().id) }
    var selectedFilmId by rememberSaveable { mutableStateOf(filmOptions.first().id) }
    val camera = cameraOptions.first { it.id == selectedCameraId }
    val film = filmOptions.first { it.id == selectedFilmId }
    var settings by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(false) }
    var request by remember { mutableStateOf(0) }
    var capturing by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var ready by remember(hasPermission) { mutableStateOf(false) }
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    val result = photo

    fun back() {
        when {
            saving -> Unit
            selector != null -> selector = null
            capturing -> capturing = false
            photo != null -> photo = null
            else -> onExit()
        }
    }
    BackHandler { back() }
    fun save() {
        val image = photo ?: return
        if (saving) return
        saving = true
        scope.launch {
            val saved = withContext(Dispatchers.IO) {
                FilmPhotoSaver.save(context.applicationContext, image).isSuccess
            }
            saving = false
            Toast.makeText(context, if (saved) "已保存到相册" else "保存失败，请重试", Toast.LENGTH_SHORT).show()
        }
    }
    val storage = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) save() else Toast.makeText(context, "需要存储权限才能保存", Toast.LENGTH_SHORT).show()
    }
    fun fail() {
        capturing = false
        Toast.makeText(context, "试拍失败，请重试", Toast.LENGTH_SHORT).show()
    }
    val tilt by animateFloatAsState(if (result == null) 0f else 2f, tween(370), label = "相纸显影")
    Box(Modifier.fillMaxSize()) {
        Notebook(instant = true) {
            NotebookHeader(if (result == null) "拍立得" else "试拍小记", ::back,
                { if (result == null) settings = true else details = true }, result != null)
            Box(Modifier.fillMaxWidth().weight(1f).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.aspectRatio(PREVIEW_ASPECT_RATIO).rotate(tilt)) {
                    BoxWithConstraints(Modifier.fillMaxSize().shadow(5.dp, RoundedCornerShape(5.dp))
                        .background(Color.Black)) {
                        val w = maxWidth * IMAGE_WIDTH_FRACTION
                        val h = maxHeight * IMAGE_HEIGHT_FRACTION
                        val top = maxHeight * IMAGE_TOP_FRACTION
                        Box(Modifier.align(Alignment.TopCenter).offset(y = top).size(w, h).clip(RoundedCornerShape(2.dp))) {
                            if (hasPermission) {
                                CameraPreviewView(
                                    meteringConfig = MeteringConfig(mode = MeteringMode.AVERAGE,
                                        previewAspectRatio = IMAGE_ASPECT_RATIO.toDouble()),
                                    targetZoomRatio = 1f, freezeRequestId = request,
                                    shouldCaptureFrame = capturing, enableHighResolutionCapture = true,
                                    onMeteringResult = { ready = it.ev100.isFinite() },
                                    onFrameCaptured = { frame ->
                                        if (frame == null || frame.requestId != request) {
                                            fail()
                                        } else {
                                            val id = request
                                            scope.launch {
                                                val output = withContext(Dispatchers.Default) {
                                                    try {
                                                        runCatching {
                                                            composeInstantPrint(context, frame.bitmap, film.frameResource)
                                                        }.getOrNull()
                                                    } finally {
                                                        frame.bitmap.recycle()
                                                    }
                                                }
                                                if (id == request && capturing) {
                                                    if (output == null) fail() else photo = output
                                                    capturing = false
                                                }
                                            }
                                        }
                                    },
                                    onOpticsAvailable = {}, onZoomStateChanged = {}, onReady = {},
                                    onError = { ready = false; fail() }, modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                CameraPermissionPlaceholder({
                                    if (requested) {
                                        context.startActivity(android.content.Intent(
                                            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            android.net.Uri.parse("package:" + context.packageName)))
                                    } else {
                                        requested = true
                                        permissionLauncher.launch(Manifest.permission.CAMERA)
                                    }
                                }, Modifier.fillMaxSize())
                            }
                        }
                        if (result == null) {
                            Image(painterResource(film.frameResource), null, Modifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds)
                        } else {
                            Image(result.asImageBitmap(), "拍立得相纸预览", Modifier.fillMaxSize(),
                                contentScale = ContentScale.FillBounds)
                        }
                    }
                    Washi(Modifier.align(Alignment.TopCenter).offset(y = (-9).dp).rotate(-5f))
                }
            }
            if (result == null) {
                LiveStrip(when {
                    !hasPermission -> "请先开启相机权限"
                    capturing -> "正在装裱相纸…"
                    !ready -> "相机准备中…"
                    else -> "看看相纸里的构图吧"
                })
                ShutterRow(camera.imageResource, "mini 12", film.imageResource, film.name.removePrefix("instax mini "),
                    hasPermission && ready && !capturing,
                    { if (!capturing) selector = InstantSelector.CAMERA },
                    { if (!capturing) selector = InstantSelector.FILM },
                    { request++; capturing = true })
            } else {
                AdviceBubble("相纸预览", "看看主体有没有被边框裁掉", false) { details = true }
                PrintActions(saving, { photo = null }) {
                    if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(
                            context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                        storage.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else save()
                }
            }
        }
        selector?.let {
            InstantSelectorSheet(it, selectedCameraId, selectedFilmId, { selector = null },
                { id -> selectedCameraId = id; selector = null },
                { id -> selectedFilmId = id; selector = null })
        }
    }
    if (settings) HomeSettingsDialog(themeStyle, onThemeStyleChanged, null) { settings = false }
    if (details) AlertDialog(
        onDismissRequest = { details = false }, title = { Text(camera.name) },
        text = { Text(film.name + " · ISO " + film.iso +
            "\n\n仅预览手机照片的裁切和相纸边框，未模拟拍立得自动曝光或闪光效果。") },
        confirmButton = { TextButton({ details = false }) { Text("知道了") } },
    )
}

// Preserve the same central crop and 46 × 62 opening as the live mini viewfinder.
private fun composeInstantPrint(context: Context, source: Bitmap, frameId: Int): Bitmap {
    val scale = minOf(source.width / 46, source.height / 62, 36).coerceAtLeast(1)
    val print = Bitmap.createBitmap(54 * scale, 86 * scale, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(print)
    val crop = instantCrop(source.width, source.height)
    val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(source, Rect(crop.left, crop.top, crop.right, crop.bottom),
        Rect(4 * scale, 7 * scale, 50 * scale, 69 * scale), paint)
    val border = BitmapFactory.decodeResource(context.resources, frameId)
    canvas.drawBitmap(border, null, Rect(0, 0, print.width, print.height), paint)
    border.recycle()
    return print
}

internal data class InstantCrop(val left: Int, val top: Int, val right: Int, val bottom: Int)

internal fun instantCrop(width: Int, height: Int): InstantCrop {
    val w = minOf(width, (height * IMAGE_ASPECT_RATIO).toInt())
    val h = minOf(height, (width / IMAGE_ASPECT_RATIO).toInt())
    val left = (width - w) / 2
    val top = (height - h) / 2
    return InstantCrop(left, top, left + w, top + h)
}

@Composable
private fun CameraPermissionPlaceholder(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Button(onClick = onRequestPermission) {
            Text("授予相机权限")
        }
    }
}

@Composable
private fun InstantSelectorSheet(
    selector: InstantSelector,
    selectedCameraId: String,
    selectedFilmId: String,
    onDismiss: () -> Unit,
    onCameraSelected: (String) -> Unit,
    onFilmSelected: (String) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.36f))
            .clickable(onClick = onDismiss),
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .clickable(onClick = {}),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding().padding(top = 12.dp, bottom = 22.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 36.dp, height = 4.dp)
                        .background(
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(2.dp),
                        ),
                )
                Text(
                    text = if (selector == InstantSelector.CAMERA) {
                        "选择机型"
                    } else {
                        "选择相纸"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(
                        start = 22.dp,
                        top = 16.dp,
                        bottom = 12.dp,
                    ),
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (selector == InstantSelector.CAMERA) {
                        items(cameraOptions, key = { it.id }) { option ->
                            InstantSelectorOption(
                                name = option.name,
                                imageResource = option.imageResource,
                                detail = null,
                                selected = option.id == selectedCameraId,
                                onClick = { onCameraSelected(option.id) },
                            )
                        }
                    } else {
                        items(filmOptions, key = { it.id }) { option ->
                            InstantSelectorOption(
                                name = option.name,
                                imageResource = option.imageResource,
                                detail = "ISO ${option.iso}",
                                selected = option.id == selectedFilmId,
                                onClick = { onFilmSelected(option.id) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstantSelectorOption(
    name: String,
    imageResource: Int,
    detail: String?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .size(width = 144.dp, height = 142.dp)
            .clickable(onClick = onClick),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Image(
                painter = painterResource(imageResource),
                contentDescription = name,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(78.dp),
            )
            Text(
                text = name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            detail?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun Context.hasCameraPermission(): Boolean {
    return ContextCompat.checkSelfPermission(
        this,
        Manifest.permission.CAMERA,
    ) == PackageManager.PERMISSION_GRANTED
}

private const val PREVIEW_ASPECT_RATIO = 54f / 86f
private const val IMAGE_ASPECT_RATIO = 46f / 62f
private const val IMAGE_WIDTH_FRACTION = 46f / 54f
private const val IMAGE_HEIGHT_FRACTION = 62f / 86f
private const val IMAGE_TOP_FRACTION = 7f / 86f

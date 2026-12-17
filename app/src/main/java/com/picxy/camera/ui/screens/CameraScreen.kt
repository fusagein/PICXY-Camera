package com.picxy.camera.ui.screens

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaActionSound
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import com.picxy.camera.R
import com.picxy.camera.data.AspectMode
import com.picxy.camera.data.CameraSettings
import com.picxy.camera.data.FlashOption
import com.picxy.camera.data.VideoQualityOption
import com.picxy.camera.ui.components.CamIconButton
import com.picxy.camera.ui.components.FocusReticleOverlay
import com.picxy.camera.ui.components.HorizonLevelOverlay
import com.picxy.camera.ui.components.LocalCamHaptics
import com.picxy.camera.ui.components.TablerIcon
import com.picxy.camera.ui.components.ViewfinderGridOverlay
import com.picxy.camera.ui.theme.PicxyColors
import com.picxy.camera.util.CameraMath
import com.picxy.camera.util.rememberHorizonRollDegrees
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class CaptureMode(val label: String) {
    PHOTO("PHOTO"),
    VIDEO("VIDEO")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraScreen(
    settings: CameraSettings,
    hasCameraPerm: Boolean,
    hasMicPerm: Boolean,
    onRequestPermissions: () -> Unit,
    onUpdateSettings: (CameraSettings) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalCamHaptics.current

    var captureMode by remember { mutableStateOf(CaptureMode.PHOTO) }
    var useFrontCamera by remember { mutableStateOf(false) }
    var torchOn by remember { mutableStateOf(false) }
    var hasFlashUnit by remember { mutableStateOf(true) }

    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCapture by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }
    var isVideoPaused by remember { mutableStateOf(false) }
    var videoElapsedSec by remember { mutableLongStateOf(0L) }

    var zoomRatio by remember { mutableFloatStateOf(1f) }
    var minZoom by remember { mutableFloatStateOf(1f) }
    var maxZoom by remember { mutableFloatStateOf(4f) }

    var showExposureBar by remember { mutableStateOf(false) }
    var exposureIndex by remember { mutableIntStateOf(0) }
    var exposureMin by remember { mutableIntStateOf(-6) }
    var exposureMax by remember { mutableIntStateOf(6) }
    var exposureStep by remember { mutableFloatStateOf(0.33f) }

    var focusPoint by remember { mutableStateOf<Offset?>(null) }
    var shutterFlash by remember { mutableStateOf(false) }
    var countdownSec by remember { mutableIntStateOf(0) }
    var lastMediaUri by remember { mutableStateOf<Uri?>(null) }
    var lastThumb by remember { mutableStateOf<Bitmap?>(null) }
    var lastMediaIsVideo by remember { mutableStateOf(false) }
    var showPreviewSheet by remember { mutableStateOf(false) }
    var toastMsg by remember { mutableStateOf<String?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    val actionSound = remember { runCatching { MediaActionSound() }.getOrNull() }
    val rollDegrees by rememberHorizonRollDegrees(enabled = settings.showHorizonLevel && hasCameraPerm)

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecording?.stop() }
            runCatching { actionSound?.release() }
        }
    }

    // Clear focus reticle cleanly after 1.1s
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1100L)
            focusPoint = null
        }
    }

    // Clear subtle toast after 2s
    LaunchedEffect(toastMsg) {
        if (toastMsg != null) {
            delay(2000L)
            toastMsg = null
        }
    }

    // Video recording clock
    LaunchedEffect(activeRecording, isVideoPaused) {
        while (activeRecording != null) {
            delay(1000L)
            if (!isVideoPaused) videoElapsedSec++
        }
    }

    // Load thumbnail whenever lastMediaUri changes
    LaunchedEffect(lastMediaUri, lastMediaIsVideo) {
        val uri = lastMediaUri ?: return@LaunchedEffect
        lastThumb = withContext(Dispatchers.IO) {
            if (!lastMediaIsVideo) {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                        BitmapFactory.decodeStream(input, null, opts)
                    }
                }.getOrNull()
            } else null
        }
    }

    // Bind CameraX whenever lens, mode, or quality config changes
    LaunchedEffect(hasCameraPerm, useFrontCamera, captureMode, settings.maxQualityCapture, settings.jpegQuality, settings.videoQuality) {
        if (!hasCameraPerm) return@LaunchedEffect
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener(
            {
                runCatching {
                    val provider = providerFuture.get()
                    provider.unbindAll()

                    val selector = if (useFrontCamera) CameraSelector.DEFAULT_FRONT_CAMERA else CameraSelector.DEFAULT_BACK_CAMERA
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }

                    val flashMode = when (if (hasFlashUnit) settings.flashOption else FlashOption.OFF) {
                        FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
                        FlashOption.ON -> ImageCapture.FLASH_MODE_ON
                        FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
                    }
                    val imgCap = ImageCapture.Builder()
                        .setCaptureMode(
                            if (settings.maxQualityCapture) ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                            else ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                        )
                        .setJpegQuality(settings.jpegQuality.coerceIn(70, 100))
                        .setFlashMode(flashMode)
                        .build()

                    val preferredQuality = when (settings.videoQuality) {
                        VideoQualityOption.HD -> Quality.HD
                        VideoQualityOption.FHD -> Quality.FHD
                        VideoQualityOption.UHD -> Quality.UHD
                    }
                    val recorder = Recorder.Builder()
                        .setQualitySelector(QualitySelector.from(preferredQuality, FallbackStrategy.lowerQualityOrHigherThan(Quality.HD)))
                        .build()
                    val vidCap = VideoCapture.withOutput(recorder)

                    val camera = if (captureMode == CaptureMode.PHOTO) {
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCap)
                    } else {
                        provider.bindToLifecycle(lifecycleOwner, selector, preview, vidCap)
                    }

                    boundCamera = camera
                    imageCapture = imgCap
                    videoCapture = vidCap
                    torchOn = false
                    hasFlashUnit = camera.cameraInfo.hasFlashUnit()
                    if (!hasFlashUnit) {
                        imageCapture?.flashMode = ImageCapture.FLASH_MODE_OFF
                    }

                    val z = camera.cameraInfo.zoomState.value
                    minZoom = z?.minZoomRatio ?: 1f
                    maxZoom = z?.maxZoomRatio ?: 4f
                    zoomRatio = z?.zoomRatio ?: 1f

                    val exp = camera.cameraInfo.exposureState
                    exposureMin = exp.exposureCompensationRange.lower
                    exposureMax = exp.exposureCompensationRange.upper
                    exposureStep = exp.exposureCompensationStep.toFloat()
                    exposureIndex = exp.exposureCompensationIndex
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    // Update flash mode live without rebinding camera (no-flash hardware ⇒ always OFF)
    LaunchedEffect(settings.flashOption, imageCapture, hasFlashUnit) {
        imageCapture?.flashMode = when (if (hasFlashUnit) settings.flashOption else FlashOption.OFF) {
            FlashOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashOption.ON -> ImageCapture.FLASH_MODE_ON
            FlashOption.OFF -> ImageCapture.FLASH_MODE_OFF
        }
        if (!hasFlashUnit) torchOn = false
    }

    fun executePhotoCapture() {
        val cap = imageCapture ?: return
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "PICXY_$stamp.jpg")
            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "DCIM/PICXY")
            }
        }
        val meta = ImageCapture.Metadata().apply {
            isReversedHorizontal = useFrontCamera && settings.mirrorFrontCamera
        }
        val outputOptions = ImageCapture.OutputFileOptions.Builder(
            context.contentResolver,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ).setMetadata(meta).build()

        if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (settings.shutterSound) runCatching { actionSound?.play(MediaActionSound.SHUTTER_CLICK) }

        scope.launch {
            shutterFlash = true
            delay(90L)
            shutterFlash = false
        }

        cap.takePicture(
            outputOptions,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    lastMediaUri = output.savedUri
                    lastMediaIsVideo = false
                    toastMsg = "Saved to DCIM/PICXY"
                }

                override fun onError(exception: ImageCaptureException) {
                    toastMsg = "Capture failed"
                }
            }
        )
    }

    @SuppressLint("MissingPermission")
    fun toggleVideoRecording() {
        val existing = activeRecording
        if (existing != null) {
            existing.stop()
            activeRecording = null
            isVideoPaused = false
            return
        }
        val vidCap = videoCapture ?: return
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "PICXY_VID_$stamp.mp4")
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/PICXY")
            }
        }
        val outputOptions = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(values).build()

        videoElapsedSec = 0L
        isVideoPaused = false
        val pending = vidCap.output.prepareRecording(context, outputOptions).apply {
            if (hasMicPerm && ContextCompat.checkSelfPermission(context, android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                withAudioEnabled()
            }
        }
        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            if (event is VideoRecordEvent.Finalize) {
                activeRecording = null
                isVideoPaused = false
                if (!event.hasError()) {
                    lastMediaUri = event.outputResults.outputUri
                    lastMediaIsVideo = true
                    toastMsg = "Video saved to Movies/PICXY"
                } else {
                    toastMsg = "Video recording failed"
                }
            }
        }
    }

    fun triggerShutter() {
        if (captureMode == CaptureMode.VIDEO) {
            toggleVideoRecording()
            return
        }
        if (countdownSec > 0) return
        if (settings.timerSeconds > 0) {
            scope.launch {
                for (t in settings.timerSeconds downTo 1) {
                    countdownSec = t
                    if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    delay(1000L)
                }
                countdownSec = 0
                executePhotoCapture()
            }
        } else {
            executePhotoCapture()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val glassBackdrop = rememberLayerBackdrop {
            drawRect(PicxyColors.PureBlack)
            drawContent()
        }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .layerBackdrop(glassBackdrop)
            .background(PicxyColors.PureBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        if (!hasCameraPerm) {
            Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(PicxyColors.SurfaceDark)
                        .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(24.dp))
                        .padding(26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TablerIcon(R.drawable.ic_tabler_camera, tint = PicxyColors.PureWhite, size = 34.dp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Camera Access Required", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Grant Camera & Microphone permissions to shoot high-resolution photos and videos into DCIM/PICXY.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PicxyColors.TextSecondary
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(CircleShape)
                            .background(PicxyColors.PureWhite)
                            .clickable { onRequestPermissions() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Allow Camera & Mic", style = MaterialTheme.typography.labelLarge, color = PicxyColors.PureBlack)
                    }
                }
            }
            return@Column
        }

        // Top Minimalist Pro Controls Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Flash / Torch button — hidden entirely on devices without a flash unit
            if (hasFlashUnit) {
                CamIconButton(
                    onClick = {
                        if (captureMode == CaptureMode.VIDEO) {
                            torchOn = !torchOn
                            boundCamera?.cameraControl?.enableTorch(torchOn)
                        } else {
                            val nextIdx = (settings.flashOption.ordinal + 1) % FlashOption.entries.size
                            onUpdateSettings(settings.copy(flashOption = FlashOption.entries[nextIdx]))
                        }
                    },
                    filled = (captureMode == CaptureMode.VIDEO && torchOn) ||
                        (captureMode == CaptureMode.PHOTO && settings.flashOption == FlashOption.ON),
                    size = 38.dp
                ) { tint ->
                    TablerIcon(
                        resId = if (captureMode == CaptureMode.PHOTO && settings.flashOption == FlashOption.OFF) R.drawable.ic_tabler_bolt_off else R.drawable.ic_tabler_bolt,
                        tint = tint,
                        size = 18.dp
                    )
                }
            }

            // Timer Cycle Pill (Photo mode) or Live Video Recording Clock
            if (activeRecording != null) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PicxyColors.PureWhite)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(PicxyColors.PureBlack))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = CameraMath.formatVideoDuration(videoElapsedSec),
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = PicxyColors.PureBlack
                    )
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Aspect Ratio Chip
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(PicxyColors.SurfaceElevated)
                            .border(1.dp, PicxyColors.Hairline, CircleShape)
                            .clickable {
                                val nextIdx = (settings.aspectMode.ordinal + 1) % AspectMode.entries.size
                                onUpdateSettings(settings.copy(aspectMode = AspectMode.entries[nextIdx]))
                            }
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                    ) {
                        Text(settings.aspectMode.label, style = MaterialTheme.typography.labelSmall, color = PicxyColors.PureWhite)
                    }

                    // Timer Chip
                    if (captureMode == CaptureMode.PHOTO) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (settings.timerSeconds > 0) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
                                .border(1.dp, PicxyColors.Hairline, CircleShape)
                                .clickable {
                                    val next = when (settings.timerSeconds) {
                                        0 -> 3
                                        3 -> 10
                                        else -> 0
                                    }
                                    onUpdateSettings(settings.copy(timerSeconds = next))
                                }
                                .padding(horizontal = 11.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = if (settings.timerSeconds == 0) "Off" else "${settings.timerSeconds}s",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (settings.timerSeconds > 0) PicxyColors.PureBlack else PicxyColors.OffWhite
                            )
                        }
                    }

                    // Exposure EV Toggle
                    CamIconButton(onClick = { showExposureBar = !showExposureBar }, filled = showExposureBar, size = 36.dp) { tint ->
                        TablerIcon(R.drawable.ic_tabler_sun, tint = tint, size = 17.dp)
                    }
                }
            }

            CamIconButton(onClick = onOpenSettings, size = 38.dp) { tint ->
                TablerIcon(R.drawable.ic_tabler_settings, tint = tint, size = 18.dp)
            }
        }

        // Viewfinder Frame
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(settings.aspectMode.ratio, matchHeightConstraintsFirst = false)
                    .clip(RoundedCornerShape(24.dp))
                    .border(1.dp, PicxyColors.Hairline, RoundedCornerShape(24.dp))
                    .pointerInput(boundCamera) {
                        detectTransformGestures { _, _, zoom, _ ->
                            val next = (zoomRatio * zoom).coerceIn(minZoom, maxZoom)
                            zoomRatio = next
                            boundCamera?.cameraControl?.setZoomRatio(next)
                        }
                    }
                    .pointerInput(boundCamera) {
                        detectTapGestures { offset ->
                            focusPoint = offset
                            val factory = previewView.meteringPointFactory
                            val pt = factory.createPoint(offset.x, offset.y)
                            val action = FocusMeteringAction.Builder(pt)
                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                .build()
                            boundCamera?.cameraControl?.startFocusAndMetering(action)
                        }
                    }
            ) {
                AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

                ViewfinderGridOverlay(gridMode = settings.gridMode)

                if (settings.showHorizonLevel) {
                    HorizonLevelOverlay(rollDegrees = rollDegrees)
                }

                FocusReticleOverlay(point = focusPoint)

                // Shutter flash animation
                androidx.compose.animation.AnimatedVisibility(visible = shutterFlash, enter = fadeIn(tween(30)), exit = fadeOut(tween(110))) {
                    Box(modifier = Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.65f)))
                }

                // Self-Timer Countdown Overlay
                if (countdownSec > 0) {
                    Box(
                        modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("$countdownSec", style = MaterialTheme.typography.displayLarge, color = PicxyColors.PureWhite)
                    }
                }

                // Subtle Saved Toast inside viewfinder top
                androidx.compose.animation.AnimatedVisibility(
                    visible = toastMsg != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.72f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(toastMsg ?: "", style = MaterialTheme.typography.labelSmall, color = PicxyColors.PureWhite)
                    }
                }

                // Zoom Presets Pill Dock at bottom of viewfinder
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.62f))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val zoomStops = buildList {
                        if (minZoom < 0.85f) add(minZoom)
                        add(1f)
                        if (maxZoom >= 2f) add(2f)
                        if (maxZoom >= 5f) add(5f)
                    }
                    zoomStops.forEach { stop ->
                        val active = kotlin.math.abs(zoomRatio - stop) < 0.15f
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) PicxyColors.PureWhite else Color.Transparent)
                                .clickable {
                                    zoomRatio = stop
                                    boundCamera?.cameraControl?.setZoomRatio(stop)
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = CameraMath.formatZoom(stop),
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = if (active) PicxyColors.PureBlack else PicxyColors.PureWhite
                            )
                        }
                    }
                }
            }
        }

        // Optional Exposure Compensation Slider Strip
        AnimatedVisibility(visible = showExposureBar && exposureMax > exposureMin) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = CameraMath.formatExposureEv(exposureIndex, exposureStep),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = PicxyColors.PureWhite,
                    modifier = Modifier.width(62.dp)
                )
                Slider(
                    value = exposureIndex.toFloat(),
                    onValueChange = {
                        val idx = it.toInt().coerceIn(exposureMin, exposureMax)
                        exposureIndex = idx
                        boundCamera?.cameraControl?.setExposureCompensationIndex(idx)
                    },
                    valueRange = exposureMin.toFloat()..exposureMax.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = PicxyColors.PureWhite,
                        activeTrackColor = PicxyColors.PureWhite,
                        inactiveTrackColor = PicxyColors.Hairline
                    ),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Mode Switcher (PHOTO | VIDEO)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            CaptureMode.entries.forEach { mode ->
                val active = mode == captureMode
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (active) PicxyColors.PureWhite else PicxyColors.SurfaceDark)
                        .border(1.dp, if (active) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
                        .clickable(enabled = activeRecording == null) { captureMode = mode }
                        .padding(horizontal = 18.dp, vertical = 7.dp)
                ) {
                    Text(mode.label, style = MaterialTheme.typography.labelSmall, color = if (active) PicxyColors.PureBlack else PicxyColors.TextSecondary)
                }
            }
        }

    }
        // Bottom Shutter Row: Last Media Thumbnail | Shutter Button | Lens Switch (or Video Pause)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .drawBackdrop(
                    backdrop = glassBackdrop,
                    shape = { RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp) },
                    effects = {
                        vibrancy()
                        blur(6f.dp.toPx())
                        lens(14f.dp.toPx(), 28f.dp.toPx())
                    },
                    onDrawSurface = { drawRect(PicxyColors.PureBlack.copy(alpha = 0.5f)) }
                )
                .padding(horizontal = 32.dp)
                .padding(bottom = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Last Captured Thumbnail
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(PicxyColors.SurfaceElevated)
                    .border(1.dp, PicxyColors.SubtleBorder, CircleShape)
                    .clickable(enabled = lastMediaUri != null) { showPreviewSheet = true },
                contentAlignment = Alignment.Center
            ) {
                val bmp = lastThumb
                if (bmp != null) {
                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "Last capture", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    TablerIcon(
                        if (lastMediaIsVideo) R.drawable.ic_tabler_video else R.drawable.ic_tabler_photo,
                        tint = PicxyColors.TextSecondary,
                        size = 20.dp
                    )
                }
            }

            // Iconic Pure White Monochrome Shutter Ring
            val innerCorner by animateDpAsState(
                targetValue = if (activeRecording != null) 12.dp else 32.dp,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 450f),
                label = "shutter_morph"
            )
            val innerSize by animateDpAsState(
                targetValue = if (activeRecording != null) 30.dp else 62.dp,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 450f),
                label = "shutter_sz"
            )
            Box(
                modifier = Modifier
                    .size(78.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, PicxyColors.PureWhite, CircleShape)
                    .clickable { triggerShutter() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(innerSize)
                        .clip(RoundedCornerShape(innerCorner))
                        .background(PicxyColors.PureWhite)
                )
            }

            // Right Action: Video Pause/Resume when recording, else Camera Flip
            if (activeRecording != null) {
                CamIconButton(
                    onClick = {
                        if (isVideoPaused) {
                            activeRecording?.resume()
                            isVideoPaused = false
                        } else {
                            activeRecording?.pause()
                            isVideoPaused = true
                        }
                    },
                    filled = isVideoPaused,
                    size = 50.dp
                ) { tint ->
                    TablerIcon(
                        if (isVideoPaused) R.drawable.ic_tabler_player_play else R.drawable.ic_tabler_player_pause,
                        tint = tint,
                        size = 20.dp
                    )
                }
            } else {
                CamIconButton(onClick = { useFrontCamera = !useFrontCamera }, size = 50.dp) { tint ->
                    TablerIcon(R.drawable.ic_tabler_camera_rotate, tint = tint, size = 21.dp)
                }
            }
        }
    }

    // Instant Captured Media Preview Bottom Sheet
    if (showPreviewSheet && lastMediaUri != null) {
        val uri = lastMediaUri!!
        ModalBottomSheet(
            onDismissRequest = { showPreviewSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = PicxyColors.SurfaceDark,
            contentColor = PicxyColors.PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(if (lastMediaIsVideo) "Latest Video" else "Latest Photo", style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
                Spacer(modifier = Modifier.height(14.dp))
                val bmp = lastThumb
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(PicxyColors.PureBlack)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    PreviewActionBtn(R.drawable.ic_tabler_share, "Share", primary = false, modifier = Modifier.weight(1f)) {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = if (lastMediaIsVideo) "video/*" else "image/*"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(send, "Share Capture"))
                    }
                    PreviewActionBtn(R.drawable.ic_tabler_external_link, "Open Gallery", primary = true, modifier = Modifier.weight(1f)) {
                        val view = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, if (lastMediaIsVideo) "video/*" else "image/*")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        runCatching { context.startActivity(view) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewActionBtn(iconRes: Int, label: String, primary: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(CircleShape)
            .background(if (primary) PicxyColors.PureWhite else PicxyColors.SurfaceElevated)
            .border(1.dp, if (primary) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
            .clickable { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        TablerIcon(iconRes, tint = if (primary) PicxyColors.PureBlack else PicxyColors.PureWhite, size = 17.dp)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (primary) PicxyColors.PureBlack else PicxyColors.PureWhite)
    }
}

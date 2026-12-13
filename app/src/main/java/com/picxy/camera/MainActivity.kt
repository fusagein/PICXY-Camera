package com.picxy.camera

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.picxy.camera.data.CameraSettings
import com.picxy.camera.data.CameraSettingsStorage
import com.picxy.camera.ui.components.ProvideCamHaptics
import com.picxy.camera.ui.screens.CameraScreen
import com.picxy.camera.ui.screens.CameraSettingsScreen
import com.picxy.camera.ui.theme.PicxyCameraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            PicxyCameraTheme {
                PicxyCameraApp(activity = this)
            }
        }
    }
}

@Composable
private fun PicxyCameraApp(activity: ComponentActivity) {
    val context = LocalContext.current
    val storage = remember { CameraSettingsStorage(context) }

    var settings by remember { mutableStateOf(storage.load()) }
    var showSettings by remember { mutableStateOf(false) }

    fun hasCamera(): Boolean = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    fun hasMic(): Boolean = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    var cameraGranted by remember { mutableStateOf(hasCamera()) }
    var micGranted by remember { mutableStateOf(hasMic()) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        cameraGranted = hasCamera()
        micGranted = hasMic()
    }

    DisposableEffect(settings.keepScreenOn) {
        if (settings.keepScreenOn) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { activity.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    val permsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        cameraGranted = hasCamera()
        micGranted = hasMic()
    }

    fun requestAllPerms() {
        val list = buildList {
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.RECORD_AUDIO)
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
                add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        permsLauncher.launch(list.toTypedArray())
    }

    fun updateSettings(updated: CameraSettings) {
        settings = updated
        storage.save(updated)
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    ProvideCamHaptics(enabled = settings.hapticsEnabled) {
        AnimatedContent(
            targetState = showSettings,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "cam_nav"
        ) { inSettings ->
            if (inSettings) {
                CameraSettingsScreen(
                    settings = settings,
                    hasCameraPerm = cameraGranted,
                    hasMicPerm = micGranted,
                    onRequestPerms = { requestAllPerms() },
                    onUpdateSettings = { updateSettings(it) },
                    onBack = { showSettings = false }
                )
            } else {
                CameraScreen(
                    settings = settings,
                    hasCameraPerm = cameraGranted,
                    hasMicPerm = micGranted,
                    onRequestPermissions = { requestAllPerms() },
                    onUpdateSettings = { updateSettings(it) },
                    onOpenSettings = { showSettings = true }
                )
            }
        }
    }
}

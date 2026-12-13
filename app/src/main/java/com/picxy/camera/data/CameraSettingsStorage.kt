package com.picxy.camera.data

import android.content.Context

enum class GridMode(val label: String) {
    OFF("Off"),
    THIRDS("3×3"),
    GOLDEN("Golden"),
    CROSSHAIR("Cross")
}

enum class AspectMode(val label: String, val ratio: Float) {
    RATIO_4_3("4:3", 3f / 4f),
    RATIO_16_9("16:9", 9f / 16f),
    RATIO_1_1("1:1", 1f)
}

enum class VideoQualityOption(val label: String) {
    HD("720p"),
    FHD("1080p"),
    UHD("4K")
}

enum class FlashOption(val label: String) {
    AUTO("Auto"),
    ON("On"),
    OFF("Off")
}

data class CameraSettings(
    val gridMode: GridMode = GridMode.THIRDS,
    val showHorizonLevel: Boolean = true,
    val aspectMode: AspectMode = AspectMode.RATIO_4_3,
    val timerSeconds: Int = 0, // 0, 3, 10
    val flashOption: FlashOption = FlashOption.AUTO,
    val maxQualityCapture: Boolean = true,
    val jpegQuality: Int = 95,
    val videoQuality: VideoQualityOption = VideoQualityOption.FHD,
    val mirrorFrontCamera: Boolean = true,
    val shutterSound: Boolean = true,
    val keepScreenOn: Boolean = true,
    val hapticsEnabled: Boolean = true
)

class CameraSettingsStorage(context: Context) {
    private val prefs = context.getSharedPreferences("picxy_camera_prefs", Context.MODE_PRIVATE)

    fun load(): CameraSettings {
        return CameraSettings(
            gridMode = runCatching { GridMode.valueOf(prefs.getString("grid", GridMode.THIRDS.name)!!) }.getOrDefault(GridMode.THIRDS),
            showHorizonLevel = prefs.getBoolean("horizon", true),
            aspectMode = runCatching { AspectMode.valueOf(prefs.getString("aspect", AspectMode.RATIO_4_3.name)!!) }.getOrDefault(AspectMode.RATIO_4_3),
            timerSeconds = prefs.getInt("timer_sec", 0),
            flashOption = runCatching { FlashOption.valueOf(prefs.getString("flash", FlashOption.AUTO.name)!!) }.getOrDefault(FlashOption.AUTO),
            maxQualityCapture = prefs.getBoolean("max_quality", true),
            jpegQuality = prefs.getInt("jpeg_q", 95),
            videoQuality = runCatching { VideoQualityOption.valueOf(prefs.getString("vid_q", VideoQualityOption.FHD.name)!!) }.getOrDefault(VideoQualityOption.FHD),
            mirrorFrontCamera = prefs.getBoolean("mirror_front", true),
            shutterSound = prefs.getBoolean("shutter_sound", true),
            keepScreenOn = prefs.getBoolean("keep_screen_on", true),
            hapticsEnabled = prefs.getBoolean("haptics", true)
        )
    }

    fun save(s: CameraSettings) {
        prefs.edit()
            .putString("grid", s.gridMode.name)
            .putBoolean("horizon", s.showHorizonLevel)
            .putString("aspect", s.aspectMode.name)
            .putInt("timer_sec", s.timerSeconds)
            .putString("flash", s.flashOption.name)
            .putBoolean("max_quality", s.maxQualityCapture)
            .putInt("jpeg_q", s.jpegQuality)
            .putString("vid_q", s.videoQuality.name)
            .putBoolean("mirror_front", s.mirrorFrontCamera)
            .putBoolean("shutter_sound", s.shutterSound)
            .putBoolean("keep_screen_on", s.keepScreenOn)
            .putBoolean("haptics", s.hapticsEnabled)
            .apply()
    }
}

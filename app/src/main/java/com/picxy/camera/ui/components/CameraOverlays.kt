package com.picxy.camera.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.picxy.camera.data.GridMode
import com.picxy.camera.ui.theme.PicxyColors
import com.picxy.camera.util.CameraMath
import kotlin.math.roundToInt

val LocalCamHaptics = compositionLocalOf { true }

@Composable
fun ProvideCamHaptics(enabled: Boolean, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCamHaptics provides enabled, content = content)
}

@Composable
fun TablerIcon(
    @DrawableRes resId: Int,
    tint: Color = PicxyColors.PureWhite,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painterResource(resId),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun CamIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    filled: Boolean = false,
    translucent: Boolean = false,
    content: @Composable (Color) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalCamHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
        label = "c_btn_s"
    )
    val bg = when {
        filled -> PicxyColors.PureWhite
        translucent -> Color.Black.copy(alpha = 0.55f)
        else -> PicxyColors.SurfaceElevated
    }
    val tint = if (filled) PicxyColors.PureBlack else PicxyColors.PureWhite

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (filled) PicxyColors.PureWhite else Color.White.copy(alpha = 0.18f), CircleShape)
            .clickable(interactionSource = interaction, indication = null) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        content(tint)
    }
}

@Composable
fun CamToggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalCamHaptics.current
    val track by animateColorAsState(if (checked) PicxyColors.PureWhite else PicxyColors.SurfaceElevated, tween(200), label = "ct")
    val thumb by animateColorAsState(if (checked) PicxyColors.PureBlack else PicxyColors.TextSecondary, tween(200), label = "cth")
    val off by animateDpAsState(if (checked) 22.dp else 3.dp, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), label = "co")

    Box(
        modifier = Modifier
            .size(48.dp, 28.dp)
            .clip(CircleShape)
            .background(track)
            .border(1.dp, if (checked) PicxyColors.PureWhite else PicxyColors.SubtleBorder, CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(modifier = Modifier.offset(x = off).size(22.dp).clip(CircleShape).background(thumb))
    }
}

@Composable
fun ViewfinderGridOverlay(gridMode: GridMode, modifier: Modifier = Modifier) {
    if (gridMode == GridMode.OFF) return
    Canvas(modifier = modifier.fillMaxSize()) {
        val color = Color.White.copy(alpha = 0.32f)
        val stroke = 0.8.dp.toPx()
        when (gridMode) {
            GridMode.THIRDS -> {
                val w3 = size.width / 3f
                val h3 = size.height / 3f
                drawLine(color, Offset(w3, 0f), Offset(w3, size.height), stroke)
                drawLine(color, Offset(w3 * 2f, 0f), Offset(w3 * 2f, size.height), stroke)
                drawLine(color, Offset(0f, h3), Offset(size.width, h3), stroke)
                drawLine(color, Offset(0f, h3 * 2f), Offset(size.width, h3 * 2f), stroke)
            }
            GridMode.GOLDEN -> {
                val g1 = 0.382f
                val g2 = 0.618f
                drawLine(color, Offset(size.width * g1, 0f), Offset(size.width * g1, size.height), stroke)
                drawLine(color, Offset(size.width * g2, 0f), Offset(size.width * g2, size.height), stroke)
                drawLine(color, Offset(0f, size.height * g1), Offset(size.width, size.height * g1), stroke)
                drawLine(color, Offset(0f, size.height * g2), Offset(size.width, size.height * g2), stroke)
            }
            GridMode.CROSSHAIR -> {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val arm = 18.dp.toPx()
                drawLine(color, Offset(cx - arm, cy), Offset(cx + arm, cy), stroke, cap = StrokeCap.Round)
                drawLine(color, Offset(cx, cy - arm), Offset(cx, cy + arm), stroke, cap = StrokeCap.Round)
            }
            GridMode.OFF -> Unit
        }
    }
}

@Composable
fun HorizonLevelOverlay(rollDegrees: Float, modifier: Modifier = Modifier) {
    val leveled = CameraMath.isLevel(rollDegrees)
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val refGap = 36.dp.toPx()
        val refLen = 14.dp.toPx()
        val lineColor = if (leveled) Color.White else Color.White.copy(alpha = 0.45f)
        val stroke = if (leveled) 1.8.dp.toPx() else 1.0.dp.toPx()

        // Static horizontal reference ticks
        drawLine(lineColor, Offset(cx - refGap - refLen, cy), Offset(cx - refGap, cy), stroke, cap = StrokeCap.Round)
        drawLine(lineColor, Offset(cx + refGap, cy), Offset(cx + refGap + refLen, cy), stroke, cap = StrokeCap.Round)

        // Dynamic horizon bar rotating with device roll
        rotate(degrees = -rollDegrees, pivot = Offset(cx, cy)) {
            val barHalf = 28.dp.toPx()
            drawLine(lineColor, Offset(cx - barHalf, cy), Offset(cx + barHalf, cy), stroke, cap = StrokeCap.Round)
        }
    }
}

@Composable
fun FocusReticleOverlay(point: Offset?, modifier: Modifier = Modifier) {
    if (point == null) return
    val scale by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
        label = "focus_s"
    )
    Box(modifier = modifier.fillMaxSize()) {
        val boxPx = 68.dp
        Box(
            modifier = Modifier
                .offset { IntOffset((point.x - 34.dp.toPx()).roundToInt(), (point.y - 34.dp.toPx()).roundToInt()) }
                .size(boxPx)
                .scale(scale)
                .border(1.4.dp, Color.White)
        )
    }
}

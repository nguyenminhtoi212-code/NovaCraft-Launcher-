package com.aistudio.novacraft.launcher.ui.dialogs

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RotateLeft
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.SkinPaletteConfig
import com.aistudio.novacraft.launcher.core.account.SkinPaletteEngine
import com.aistudio.novacraft.launcher.core.store.SkinStoreItem
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.components.NuxButton
import com.aistudio.novacraft.launcher.ui.components.NuxDialog
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.NuxSizes
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

enum class SkinAnim3D {
    WALK,
    IDLE,
    BREATHE,
    LOOK_AROUND,
    HERO,
    FLOAT,
    RUN,
    WAVE
}

private enum class BoxFace {
    FRONT, BACK, LEFT, RIGHT, TOP, BOTTOM
}

private data class Vec3(val x: Float, val y: Float, val z: Float)

private data class UVRect(val x: Int, val y: Int, val w: Int, val h: Int)

private data class TexturedFace(
    val face: BoxFace,
    val bitmap: Bitmap,
    val mirrorX: Boolean = false
)

private data class RigBox(
    val name: String,
    val halfX: Float,
    val halfY: Float,
    val halfZ: Float,
    val centerOffsetX: Float,
    val centerOffsetY: Float,
    val centerOffsetZ: Float,
    val pivotX: Float,
    val pivotY: Float,
    val pivotZ: Float,
    val isOuterLayer: Boolean,
    val faces: List<TexturedFace>
)

private data class ProjectedQuad(
    val pts: FloatArray, // x0,y0, x1,y1, x2,y2, x3,y3
    val avgZ: Float,
    val bitmap: Bitmap,
    val shadeAlpha: Int,
    val mirrorX: Boolean,
    val isOuterLayer: Boolean
)

/**
 * Interactive 3D Minecraft character renderer powered by Jetpack Compose Canvas.
 * Includes proper drag-release tracking, smooth inertia damping, pinch-to-zoom,
 * auto-spin toggle/direction/speed controls, Classic (4px) and Slim (3px) arms,
 * outer layers (Hat/Jacket/Sleeves/Pants), and legacy 64x32 + HD 128x128+ support.
 */
@Composable
fun InteractiveSkin3DCanvas(
    skinBitmap: Bitmap?,
    isSlim: Boolean,
    capeBitmap: Bitmap? = null,
    showCape: Boolean = false,
    onShowCapeToggle: (() -> Unit)? = null,
    animation: SkinAnim3D = SkinAnim3D.WALK,
    autoRotate: Boolean = true,
    spinSpeed: Float = 1.0f,
    spinDirection: Int = 1,
    onAutoRotateToggle: (() -> Unit)? = null,
    onSpinSpeedChange: ((Float) -> Unit)? = null,
    onSpinDirectionToggle: (() -> Unit)? = null,
    onAnimationChange: ((SkinAnim3D) -> Unit)? = null,
    showControls: Boolean = true,
    modifier: Modifier = Modifier
) {
    var yaw by remember { mutableFloatStateOf(0.45f) }
    var pitch by remember { mutableFloatStateOf(0.14f) }
    var zoom by remember { mutableFloatStateOf(1.0f) }
    var yawVelocity by remember { mutableFloatStateOf(0f) }
    var animTime by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastInteractionMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(autoRotate, spinSpeed, spinDirection, animation) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { nanos ->
                if (lastNanos != 0L) {
                    val dt = ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    animTime += dt

                    if (!isDragging) {
                        // Apply smooth momentum after swipe release
                        if (abs(yawVelocity) > 0.02f) {
                            yaw += yawVelocity * dt
                            val damping = (1f - dt * 3.8f).coerceIn(0f, 1f)
                            yawVelocity *= damping
                        } else {
                            yawVelocity = 0f
                            val idleSinceDragMs = System.currentTimeMillis() - lastInteractionMs
                            if (autoRotate && (lastInteractionMs == 0L || idleSinceDragMs > 900L)) {
                                yaw += dt * 0.72f * spinSpeed * spinDirection
                            }
                        }
                    }
                }
                lastNanos = nanos
            }
        }
    }

    val rigBoxes = remember(skinBitmap, isSlim, capeBitmap, showCape) {
        if (skinBitmap != null && !skinBitmap.isRecycled) {
            val base = runCatching { buildCharacterRig(skinBitmap, isSlim) }.getOrDefault(emptyList())
            if (showCape && capeBitmap != null && !capeBitmap.isRecycled) {
                val capeBox = runCatching { buildCapeBox(capeBitmap) }.getOrNull()
                if (capeBox != null) base + capeBox else base
            } else {
                base
            }
        } else {
            emptyList()
        }
    }

    val paint = remember {
        Paint().apply {
            isFilterBitmap = false
            isAntiAlias = false
            isDither = false
        }
    }
    val shadePaint = remember {
        Paint().apply {
            isAntiAlias = false
            style = Paint.Style.FILL
        }
    }
    val drawMatrix = remember { Matrix() }
    val quadPath = remember { AndroidPath() }
    val srcPts = remember { FloatArray(8) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF1A2232),
                        Color(0xFF111622),
                        Color(0xFF0C1018)
                    )
                )
            )
            .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(12.dp))
    ) {
        if (showControls) {
            // Non-overlapping top bar: hint on left, evenly aligned camera/spin pills on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.28f))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f, fill = true)
                        .clip(RoundedCornerShape(6.dp))
                        .padding(vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(R.string.skin_store_3d_hint),
                        color = NuxColors.SageGreen,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onSpinSpeedChange != null) {
                        val speedLabel = when {
                            spinSpeed <= 0.6f -> "0.5×"
                            spinSpeed >= 1.8f -> "2×"
                            else -> "1×"
                        }
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 34.dp, minHeight = 30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(7.dp))
                                .clickable {
                                    val next = when {
                                        spinSpeed <= 0.6f -> 1.0f
                                        spinSpeed >= 1.8f -> 0.5f
                                        else -> 2.0f
                                    }
                                    onSpinSpeedChange(next)
                                }
                                .padding(horizontal = 6.dp)
                                .testTag("skin_3d_spin_speed_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = speedLabel,
                                color = NuxColors.Yellow,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }

                    if (onSpinDirectionToggle != null) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(7.dp))
                                .clickable(onClick = onSpinDirectionToggle)
                                .testTag("skin_3d_spin_reverse_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (spinDirection >= 0) Icons.Outlined.RotateRight else Icons.Outlined.RotateLeft,
                                contentDescription = stringResource(R.string.skin_3d_spin_reverse),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (onAutoRotateToggle != null) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (autoRotate) NuxColors.ForestGreen else Color.Black.copy(alpha = 0.55f))
                                .border(
                                    1.dp,
                                    if (autoRotate) NuxColors.ForestGreen else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(7.dp)
                                )
                                .clickable(onClick = onAutoRotateToggle)
                                .testTag("skin_3d_spin_toggle_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (autoRotate) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = stringResource(
                                    if (autoRotate) R.string.skin_3d_spin_pause else R.string.skin_3d_spin_play
                                ),
                                tint = if (autoRotate) NuxColors.Ink else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (onShowCapeToggle != null) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (showCape) Color(0xFFA855F7) else Color.Black.copy(alpha = 0.55f))
                                .border(
                                    1.dp,
                                    if (showCape) Color(0xFFC084FC) else Color.White.copy(alpha = 0.12f),
                                    RoundedCornerShape(7.dp)
                                )
                                .clickable(onClick = onShowCapeToggle)
                                .testTag("skin_3d_cape_toggle_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Checkroom,
                                contentDescription = stringResource(
                                    if (showCape) R.string.skin_3d_cape_off else R.string.skin_3d_cape_on
                                ),
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(7.dp))
                            .clickable {
                                yaw = 0.45f
                                pitch = 0.14f
                                zoom = 1.0f
                                yawVelocity = 0f
                                lastInteractionMs = 0L
                            }
                            .testTag("skin_3d_reset_cam_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CenterFocusStrong,
                            contentDescription = stringResource(R.string.wardrobe_reset_camera),
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }

        // Unobstructed 3D interactive canvas area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isDragging = true
                        yawVelocity = 0f
                        var lastDragNanos = System.nanoTime()

                        do {
                            val event = awaitPointerEvent()
                            val pan = event.calculatePan()
                            val gestureZoom = event.calculateZoom()
                            val nowNanos = System.nanoTime()
                            val dtSec = ((nowNanos - lastDragNanos) / 1_000_000_000f).coerceIn(0.008f, 0.1f)
                            lastDragNanos = nowNanos

                            if (pan != Offset.Zero) {
                                val dYaw = pan.x * 0.0115f
                                yaw += dYaw
                                pitch = (pitch - pan.y * 0.009f).coerceIn(-0.98f, 0.98f)
                                yawVelocity = (dYaw / dtSec).coerceIn(-8f, 8f)
                                lastInteractionMs = System.currentTimeMillis()
                                event.changes.forEach { it.consume() }
                            }
                            if (gestureZoom != 1f && gestureZoom.isFinite()) {
                                zoom = (zoom * gestureZoom).coerceIn(0.65f, 1.9f)
                                lastInteractionMs = System.currentTimeMillis()
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })

                        isDragging = false
                        lastInteractionMs = System.currentTimeMillis()
                    }
                }
        ) {
        if (rigBoxes.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                AmberSpinner(
                    modifier = Modifier.size(22.dp),
                    color = NuxColors.ForestGreen,
                    strokeWidth = 2.5.dp
                )
            }
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                if (w <= 4f || h <= 4f) return@Canvas
                val cx = w * 0.5f
                val cy = h * 0.50f
                val baseScale = (minOf(w, h) / 36f) * zoom
                val camDist = 82f

                // Ground shadow ellipse
                val shadowW = 13.5f * baseScale * 0.88f
                val shadowH = shadowW * 0.22f
                val shadowY = cy + 16.4f * baseScale
                drawOval(
                    color = Color.Black.copy(alpha = 0.36f),
                    topLeft = Offset(cx - shadowW * 0.5f, shadowY - shadowH * 0.5f),
                    size = Size(shadowW, shadowH)
                )

                val headBobY: Float
                val torsoLeanX: Float
                val rightArmX: Float
                val rightArmZ: Float
                val leftArmX: Float
                val leftArmZ: Float
                val rightLegX: Float
                val leftLegX: Float
                val rightLegZ: Float
                val leftLegZ: Float
                val headYaw: Float
                val headPitch: Float
                val headRoll: Float
                val capeRotX: Float
                val capeRotZ: Float

                when (animation) {
                    SkinAnim3D.IDLE -> {
                        headBobY = sin(animTime * 2.0f) * 0.12f
                        torsoLeanX = 0f
                        rightArmX = sin(animTime * 1.4f) * 0.05f
                        rightArmZ = 0.05f + sin(animTime * 1.6f) * 0.03f
                        leftArmX = -sin(animTime * 1.4f) * 0.05f
                        leftArmZ = -0.05f - sin(animTime * 1.6f) * 0.03f
                        rightLegX = 0f
                        leftLegX = 0f
                        rightLegZ = 0f
                        leftLegZ = 0f
                        headYaw = sin(animTime * 0.9f) * 0.09f
                        headPitch = 0f
                        headRoll = 0f
                        capeRotX = -0.14f - sin(animTime * 1.9f) * 0.05f
                        capeRotZ = sin(animTime * 1.2f) * 0.03f
                    }
                    SkinAnim3D.BREATHE -> {
                        val b = sin(animTime * 2.2f)
                        val bSlow = sin(animTime * 1.1f)
                        headBobY = b * 0.24f
                        torsoLeanX = b * 0.035f
                        rightArmX = b * 0.06f
                        rightArmZ = 0.09f + b * 0.06f
                        leftArmX = b * 0.06f
                        leftArmZ = -0.09f - b * 0.06f
                        rightLegX = 0.02f
                        leftLegX = -0.02f
                        rightLegZ = 0.02f
                        leftLegZ = -0.02f
                        headYaw = bSlow * 0.06f
                        headPitch = -b * 0.045f
                        headRoll = 0f
                        capeRotX = -0.16f - abs(b) * 0.08f
                        capeRotZ = bSlow * 0.03f
                    }
                    SkinAnim3D.LOOK_AROUND -> {
                        val glance = sin(animTime * 1.35f) + 0.35f * sin(animTime * 2.7f)
                        headBobY = sin(animTime * 1.9f) * 0.1f
                        torsoLeanX = sin(animTime * 0.85f) * 0.03f
                        rightArmX = -sin(animTime * 1.1f) * 0.08f
                        rightArmZ = 0.07f + sin(animTime * 1.7f) * 0.03f
                        leftArmX = sin(animTime * 1.1f) * 0.08f
                        leftArmZ = -0.07f - sin(animTime * 1.7f) * 0.03f
                        rightLegX = 0.03f
                        leftLegX = -0.03f
                        rightLegZ = 0f
                        leftLegZ = 0f
                        headYaw = (glance * 0.36f).coerceIn(-0.55f, 0.55f)
                        headPitch = sin(animTime * 1.05f) * 0.14f
                        headRoll = sin(animTime * 0.9f) * 0.07f
                        capeRotX = -0.18f - sin(animTime * 2.3f) * 0.06f
                        capeRotZ = -glance * 0.04f
                    }
                    SkinAnim3D.HERO -> {
                        val pulse = sin(animTime * 2.4f)
                        val wind = sin(animTime * 4.2f)
                        headBobY = pulse * 0.16f
                        torsoLeanX = -0.05f
                        rightArmX = -0.22f + pulse * 0.04f
                        rightArmZ = 0.34f + pulse * 0.04f
                        leftArmX = -0.22f - pulse * 0.04f
                        leftArmZ = -0.34f - pulse * 0.04f
                        rightLegX = -0.12f
                        leftLegX = 0.12f
                        rightLegZ = 0.08f
                        leftLegZ = -0.08f
                        headYaw = sin(animTime * 0.7f) * 0.12f
                        headPitch = -0.09f
                        headRoll = 0f
                        capeRotX = -0.44f - wind * 0.16f
                        capeRotZ = sin(animTime * 2.6f) * 0.06f
                    }
                    SkinAnim3D.FLOAT -> {
                        val hover = sin(animTime * 2.1f)
                        val sway = cos(animTime * 1.6f)
                        headBobY = 1.65f + hover * 0.95f
                        torsoLeanX = 0.08f + hover * 0.05f
                        rightArmX = -0.18f + hover * 0.18f
                        rightArmZ = 0.28f + sway * 0.12f
                        leftArmX = -0.18f - hover * 0.18f
                        leftArmZ = -0.28f - sway * 0.12f
                        rightLegX = 0.22f + hover * 0.12f
                        leftLegX = 0.08f - hover * 0.1f
                        rightLegZ = 0.04f
                        leftLegZ = -0.04f
                        headYaw = sway * 0.16f
                        headPitch = 0.08f - hover * 0.06f
                        headRoll = sway * 0.05f
                        capeRotX = -0.52f - sin(animTime * 3.2f) * 0.18f
                        capeRotZ = sway * 0.09f
                    }
                    SkinAnim3D.WALK -> {
                        val t = animTime * 4.4f
                        val swing = sin(t)
                        headBobY = abs(cos(t)) * 0.28f
                        torsoLeanX = 0f
                        rightArmX = swing * 0.58f
                        rightArmZ = 0.04f
                        leftArmX = -swing * 0.58f
                        leftArmZ = -0.04f
                        rightLegX = -swing * 0.56f
                        leftLegX = swing * 0.56f
                        rightLegZ = 0f
                        leftLegZ = 0f
                        headYaw = 0f
                        headPitch = 0f
                        headRoll = 0f
                        capeRotX = -0.28f - abs(swing) * 0.22f
                        capeRotZ = swing * 0.04f
                    }
                    SkinAnim3D.RUN -> {
                        val t = animTime * 8.2f
                        val swing = sin(t)
                        headBobY = abs(cos(t)) * 0.55f
                        torsoLeanX = 0.14f
                        rightArmX = swing * 1.05f
                        rightArmZ = 0.07f
                        leftArmX = -swing * 1.05f
                        leftArmZ = -0.07f
                        rightLegX = -swing * 0.95f
                        leftLegX = swing * 0.95f
                        rightLegZ = 0f
                        leftLegZ = 0f
                        headYaw = 0f
                        headPitch = -0.08f
                        headRoll = 0f
                        capeRotX = -0.68f - abs(swing) * 0.28f
                        capeRotZ = swing * 0.06f
                    }
                    SkinAnim3D.WAVE -> {
                        headBobY = sin(animTime * 2.4f) * 0.15f
                        torsoLeanX = 0f
                        rightArmX = -2.45f
                        rightArmZ = 0.35f + sin(animTime * 7.5f) * 0.38f
                        leftArmX = sin(animTime * 1.5f) * 0.05f
                        leftArmZ = -0.06f
                        rightLegX = 0f
                        leftLegX = 0f
                        rightLegZ = 0f
                        leftLegZ = 0f
                        headYaw = sin(animTime * 2.0f) * 0.12f
                        headPitch = -0.04f
                        headRoll = sin(animTime * 2.4f) * 0.04f
                        capeRotX = -0.18f - sin(animTime * 3.0f) * 0.06f
                        capeRotZ = sin(animTime * 2.5f) * 0.05f
                    }
                }

                val cosYaw = cos(yaw)
                val sinYaw = sin(yaw)
                val cosPitch = cos(pitch)
                val sinPitch = sin(pitch)

                val lightDir = Vec3(0.32f, -0.58f, 0.75f)
                val quads = ArrayList<ProjectedQuad>(80)

                for (box in rigBoxes) {
                    var partRotX = 0f
                    var partRotY = 0f
                    var partRotZ = 0f
                    when (box.name) {
                        "head", "hat" -> {
                            partRotY = headYaw
                            partRotX = headPitch + torsoLeanX * 0.4f
                            partRotZ = headRoll
                        }
                        "torso", "jacket" -> partRotX = torsoLeanX
                        "rarm", "rsleeve" -> {
                            partRotX = rightArmX
                            partRotZ = rightArmZ
                        }
                        "larm", "lsleeve" -> {
                            partRotX = leftArmX
                            partRotZ = leftArmZ
                        }
                        "rleg", "rpant" -> {
                            partRotX = rightLegX
                            partRotZ = rightLegZ
                        }
                        "lleg", "lpant" -> {
                            partRotX = leftLegX
                            partRotZ = leftLegZ
                        }
                        "cape" -> {
                            partRotX = capeRotX + torsoLeanX
                            partRotZ = capeRotZ
                        }
                    }

                    val cpX = cos(partRotX)
                    val spX = sin(partRotX)
                    val cpY = cos(partRotY)
                    val spY = sin(partRotY)
                    val cpZ = cos(partRotZ)
                    val spZ = sin(partRotZ)

                    val hx = box.halfX
                    val hy = box.halfY
                    val hz = box.halfZ
                    val localCorners = arrayOf(
                        Vec3(-hx, -hy, hz),
                        Vec3(hx, -hy, hz),
                        Vec3(hx, hy, hz),
                        Vec3(-hx, hy, hz),
                        Vec3(-hx, -hy, -hz),
                        Vec3(hx, -hy, -hz),
                        Vec3(hx, hy, -hz),
                        Vec3(-hx, hy, -hz)
                    )

                    val camCorners = Array(8) { i ->
                        val c = localCorners[i]
                        var px = c.x + box.centerOffsetX
                        var py = c.y + box.centerOffsetY
                        var pz = c.z + box.centerOffsetZ

                        val rzX = px * cpZ - py * spZ
                        val rzY = px * spZ + py * cpZ
                        px = rzX; py = rzY

                        val rxY = py * cpX - pz * spX
                        val rxZ = py * spX + pz * cpX
                        py = rxY; pz = rxZ

                        val ryX = px * cpY + pz * spY
                        val ryZ = -px * spY + pz * cpY
                        px = ryX; pz = ryZ

                        val wx = px + box.pivotX
                        val wy = py + box.pivotY - headBobY
                        val wz = pz + box.pivotZ

                        val yx = wx * cosYaw + wz * sinYaw
                        val yz = -wx * sinYaw + wz * cosYaw
                        val wy2 = wy * cosPitch - yz * sinPitch
                        val wz2 = wy * sinPitch + yz * cosPitch

                        Vec3(yx, wy2, wz2)
                    }

                    for (tf in box.faces) {
                        if (tf.bitmap.isRecycled) continue
                        val idx = when (tf.face) {
                            BoxFace.FRONT -> intArrayOf(0, 1, 2, 3)
                            BoxFace.BACK -> intArrayOf(5, 4, 7, 6)
                            BoxFace.RIGHT -> intArrayOf(4, 0, 3, 7)
                            BoxFace.LEFT -> intArrayOf(1, 5, 6, 2)
                            BoxFace.TOP -> intArrayOf(4, 5, 1, 0)
                            BoxFace.BOTTOM -> intArrayOf(3, 2, 6, 7)
                        }

                        val v0 = camCorners[idx[0]]
                        val v1 = camCorners[idx[1]]
                        val v3 = camCorners[idx[3]]

                        val ax = v1.x - v0.x
                        val ay = v1.y - v0.y
                        val az = v1.z - v0.z
                        val bx = v3.x - v0.x
                        val by = v3.y - v0.y
                        val bz = v3.z - v0.z
                        val nx = ay * bz - az * by
                        val ny = az * bx - ax * bz
                        val nz = ax * by - ay * bx

                        if (!box.isOuterLayer && nz <= 0.001f) continue
                        if (box.isOuterLayer && nz <= 0.001f && box.name != "hat") continue

                        val nLen = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-4f)
                        val dot = ((nx / nLen) * lightDir.x + (ny / nLen) * lightDir.y + (nz / nLen) * lightDir.z)
                            .coerceIn(-1f, 1f)
                        val shadeFactor = (1f - ((dot + 1f) * 0.5f)).coerceIn(0f, 1f)
                        val shadeAlpha = (shadeFactor * 82f).toInt().coerceIn(0, 95)

                        val pts = FloatArray(8)
                        var sumZ = 0f
                        var allFinite = true
                        for (k in 0..3) {
                            val v = camCorners[idx[k]]
                            val denom = (camDist - v.z).coerceAtLeast(16f)
                            val persp = camDist / denom
                            val sx = cx + v.x * baseScale * persp
                            val sy = cy + v.y * baseScale * persp
                            if (!sx.isFinite() || !sy.isFinite()) {
                                allFinite = false
                                break
                            }
                            pts[k * 2] = sx
                            pts[k * 2 + 1] = sy
                            sumZ += v.z
                        }
                        if (!allFinite) continue

                        // Skip degenerate/sliver quads so polyToPoly never creates stretched artifacts
                        val quadArea2 = abs(
                            (pts[2] - pts[0]) * (pts[5] - pts[1]) - (pts[4] - pts[0]) * (pts[3] - pts[1])
                        ) + abs(
                            (pts[4] - pts[0]) * (pts[7] - pts[1]) - (pts[6] - pts[0]) * (pts[5] - pts[1])
                        )
                        if (quadArea2 < 2.0f) continue

                        // Back-facing hat walls sort behind the inner head to prevent inside-out distortion
                        val bias = when {
                            box.isOuterLayer && nz > 0.001f -> 0.35f
                            box.isOuterLayer -> -0.35f
                            else -> 0f
                        }
                        quads.add(
                            ProjectedQuad(
                                pts = pts,
                                avgZ = (sumZ * 0.25f) + bias,
                                bitmap = tf.bitmap,
                                shadeAlpha = shadeAlpha,
                                mirrorX = tf.mirrorX,
                                isOuterLayer = box.isOuterLayer
                            )
                        )
                    }
                }

                quads.sortWith(compareBy<ProjectedQuad> { it.avgZ }.thenBy { if (it.isOuterLayer) 1 else 0 })

                val nc = drawContext.canvas.nativeCanvas
                for (q in quads) {
                    val bmp = q.bitmap
                    if (bmp.isRecycled) continue
                    val bw = bmp.width.toFloat()
                    val bh = bmp.height.toFloat()

                    if (q.mirrorX) {
                        srcPts[0] = bw; srcPts[1] = 0f
                        srcPts[2] = 0f; srcPts[3] = 0f
                        srcPts[4] = 0f; srcPts[5] = bh
                        srcPts[6] = bw; srcPts[7] = bh
                    } else {
                        srcPts[0] = 0f; srcPts[1] = 0f
                        srcPts[2] = bw; srcPts[3] = 0f
                        srcPts[4] = bw; srcPts[5] = bh
                        srcPts[6] = 0f; srcPts[7] = bh
                    }

                    val mapped = runCatching { drawMatrix.setPolyToPoly(srcPts, 0, q.pts, 0, 4) }.getOrDefault(false)
                    if (mapped) {
                        nc.drawBitmap(bmp, drawMatrix, paint)
                        if (!q.isOuterLayer && q.shadeAlpha > 6) {
                            quadPath.rewind()
                            quadPath.moveTo(q.pts[0], q.pts[1])
                            quadPath.lineTo(q.pts[2], q.pts[3])
                            quadPath.lineTo(q.pts[4], q.pts[5])
                            quadPath.lineTo(q.pts[6], q.pts[7])
                            quadPath.close()
                            shadePaint.color = AndroidColor.argb(q.shadeAlpha, 0, 0, 0)
                            nc.drawPath(quadPath, shadePaint)
                        }
                    }
                }
            }
        }
        }

        // Non-overlapping bottom animation pose bar (centered, horizontally scrollable)
        if (showControls && onAnimationChange != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.34f))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        SkinAnim3D.IDLE to R.string.wardrobe_anim_idle,
                        SkinAnim3D.BREATHE to R.string.wardrobe_anim_breathe,
                        SkinAnim3D.LOOK_AROUND to R.string.wardrobe_anim_look,
                        SkinAnim3D.HERO to R.string.wardrobe_anim_hero,
                        SkinAnim3D.FLOAT to R.string.wardrobe_anim_float,
                        SkinAnim3D.WALK to R.string.wardrobe_anim_walk,
                        SkinAnim3D.RUN to R.string.wardrobe_anim_run,
                        SkinAnim3D.WAVE to R.string.wardrobe_anim_wave
                    ).forEach { (pose, labelRes) ->
                        val active = animation == pose
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) NuxColors.ForestGreen else Color.White.copy(alpha = 0.08f))
                                .clickable { onAnimationChange(pose) }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                .testTag("skin_3d_anim_${pose.name.lowercase()}")
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                color = if (active) NuxColors.Ink else Color.White.copy(alpha = 0.88f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SkinStore3DPreviewDialog(
    item: SkinStoreItem,
    skinBitmap: Bitmap?,
    capeBitmap: Bitmap? = null,
    initialShowCape: Boolean = capeBitmap != null,
    isLoadingBitmap: Boolean,
    isApplying: Boolean,
    onDismiss: () -> Unit,
    onApply: () -> Unit,
    onApplyCustomBitmap: ((Bitmap) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var autoRotate by remember { mutableStateOf(true) }
    var spinSpeed by remember { mutableFloatStateOf(1.0f) }
    var spinDirection by remember { mutableIntStateOf(1) }
    var anim by remember { mutableStateOf(SkinAnim3D.HERO) }
    var showCape by remember(capeBitmap, initialShowCape) { mutableStateOf(initialShowCape && capeBitmap != null) }
    var showPalette by remember { mutableStateOf(false) }
    var paletteConfig by remember(item.id) { mutableStateOf(SkinPaletteConfig()) }
    var isExporting by remember { mutableStateOf(false) }

    val editedBitmap = remember(skinBitmap, paletteConfig, item.isSlim) {
        if (skinBitmap != null && !skinBitmap.isRecycled && paletteConfig.hasEdits) {
            SkinPaletteEngine.applyPalette(skinBitmap, paletteConfig, item.isSlim)
        } else {
            skinBitmap
        }
    }

    val safeExportName = remember(item.name) {
        item.name
            .lowercase()
            .replace(Regex("[^a-z0-9_-]+"), "_")
            .trim('_')
            .take(36)
            .ifEmpty { "novacraft_skin" }
    }

    val launchExportPng: (Bitmap) -> Unit = { targetBmp ->
        com.aistudio.novacraft.launcher.MainActivity.launchCreateDocument(
            context = context,
            mimeType = "image/png",
            fileName = "${safeExportName}_skin.png"
        ) { uri ->
            if (uri == null || targetBmp.isRecycled) return@launchCreateDocument
            scope.launch {
                isExporting = true
                SkinPaletteEngine.exportSkinPngToUri(context, targetBmp, uri).fold(
                    onSuccess = {
                        Toast.makeText(
                            context,
                            context.getString(R.string.skin_palette_export_success),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onFailure = { err ->
                        val fallback = context.getString(R.string.skin_palette_export_failed)
                        Toast.makeText(context, err.message ?: fallback, Toast.LENGTH_SHORT).show()
                    }
                )
                isExporting = false
            }
        }
    }

    val resolutionLabel = remember(skinBitmap) {
        if (skinBitmap != null && !skinBitmap.isRecycled) {
            val base = "${skinBitmap.width}×${skinBitmap.height}"
            if (skinBitmap.width > 64) "$base HD" else base
        } else null
    }

    val hasValidBitmap = editedBitmap != null && !editedBitmap.isRecycled
    val willApplyCustom = paletteConfig.hasEdits && onApplyCustomBitmap != null && hasValidBitmap

    NuxDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .widthIn(max = 820.dp),
        fillMaxHeight = true,
        compact = true
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            val isWide = maxWidth >= 520.dp
            val viewportContent: @Composable (Modifier) -> Unit = { vpModifier ->
                Box(modifier = vpModifier) {
                    if (isLoadingBitmap && skinBitmap == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF111622))
                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AmberSpinner(
                                    modifier = Modifier.size(24.dp),
                                    color = NuxColors.ForestGreen,
                                    strokeWidth = 2.5.dp
                                )
                                Text(
                                    text = stringResource(R.string.skin_store_3d_loading),
                                    color = AmberUi.TextDim,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    } else if (editedBitmap == null || editedBitmap.isRecycled) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF111622))
                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.skin_store_3d_failed),
                                color = AmberUi.Danger,
                                fontSize = 11.sp
                            )
                        }
                    } else {
                        InteractiveSkin3DCanvas(
                            skinBitmap = editedBitmap,
                            isSlim = item.isSlim,
                            capeBitmap = capeBitmap,
                            showCape = showCape,
                            onShowCapeToggle = if (capeBitmap != null) {
                                { showCape = !showCape }
                            } else null,
                            animation = anim,
                            autoRotate = autoRotate,
                            spinSpeed = spinSpeed,
                            spinDirection = spinDirection,
                            onAutoRotateToggle = { autoRotate = !autoRotate },
                            onSpinSpeedChange = { spinSpeed = it },
                            onSpinDirectionToggle = { spinDirection = -spinDirection },
                            onAnimationChange = { anim = it },
                            showControls = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            color = AmberUi.Text,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.providerName,
                                color = NuxColors.SkyBlueDark,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = "• " + if (item.isSlim) {
                                    stringResource(R.string.skin_store_slim)
                                } else {
                                    stringResource(R.string.skin_store_classic)
                                },
                                color = NuxColors.SageGreen,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            resolutionLabel?.let { res ->
                                Text(
                                    text = "• $res",
                                    color = if (res.contains("HD")) NuxColors.Yellow else AmberUi.TextDim,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            if (paletteConfig.hasEdits) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(AmberUi.Accent.copy(alpha = 0.25f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.skin_palette_edited_badge),
                                        color = AmberUi.AccentSoft,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                            if (item.views > 0L) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Visibility,
                                        contentDescription = null,
                                        tint = AmberUi.TextDim,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.skin_store_views, item.views.toString()),
                                        color = AmberUi.TextDim,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        showPalette -> AmberUi.Accent.copy(alpha = 0.25f)
                                        paletteConfig.hasEdits -> AmberUi.Accent.copy(alpha = 0.14f)
                                        else -> AmberUi.Surface
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (showPalette || paletteConfig.hasEdits) AmberUi.Accent else AmberUi.Border,
                                    shape = CircleShape
                                )
                                .clickable(enabled = skinBitmap != null && !skinBitmap.isRecycled) {
                                    showPalette = !showPalette
                                }
                                .testTag("skin_3d_palette_toggle_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = stringResource(R.string.skin_palette_toggle),
                                tint = if (showPalette || paletteConfig.hasEdits) AmberUi.AccentSoft else AmberUi.TextDim,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(AmberUi.Surface)
                                .border(1.dp, AmberUi.Border, CircleShape)
                                .clickable(onClick = onDismiss)
                                .testTag("skin_3d_preview_close_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.common_close),
                                tint = AmberUi.TextDim,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Body: side-by-side in landscape when editing palette, stacked cleanly in portrait
                if (isWide && showPalette && skinBitmap != null && !skinBitmap.isRecycled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        viewportContent(
                            Modifier
                                .weight(1.05f)
                                .fillMaxHeight()
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Top
                        ) {
                            SkinPaletteToolPanel(
                                config = paletteConfig,
                                onConfigChange = { paletteConfig = it }
                            )
                        }
                    }
                } else if (showPalette && skinBitmap != null && !skinBitmap.isRecycled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        viewportContent(
                            Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                        )
                        SkinPaletteToolPanel(
                            config = paletteConfig,
                            onConfigChange = { paletteConfig = it }
                        )
                    }
                } else {
                    viewportContent(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }

                // Bottom actions bar (balanced widths so Vietnamese labels never squash or clip)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isWide) {
                        NuxButton(
                            onClick = onDismiss,
                            backgroundColor = AmberUi.Surface,
                            contentColor = AmberUi.Text,
                            cornerRadius = 12.dp,
                            modifier = Modifier
                                .weight(0.8f)
                                .defaultMinSize(minHeight = 46.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.common_close),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    NuxButton(
                        onClick = {
                            val bmp = editedBitmap
                            if (bmp != null && !bmp.isRecycled) launchExportPng(bmp)
                        },
                        backgroundColor = AmberUi.SurfaceRaised,
                        contentColor = AmberUi.Text,
                        cornerRadius = 12.dp,
                        enabled = !isExporting && hasValidBitmap,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 46.dp)
                            .testTag("skin_3d_export_png_btn")
                    ) {
                        if (isExporting) {
                            AmberSpinner(
                                modifier = Modifier.size(14.dp),
                                color = AmberUi.Text,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.skin_palette_export_png),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    NuxButton(
                        onClick = {
                            if (willApplyCustom && editedBitmap != null) {
                                onApplyCustomBitmap?.invoke(editedBitmap)
                            } else {
                                onApply()
                            }
                        },
                        backgroundColor = NuxColors.ForestGreen,
                        contentColor = NuxColors.DarkGray,
                        cornerRadius = 12.dp,
                        enabled = !isApplying && hasValidBitmap,
                        modifier = Modifier
                            .weight(1.25f)
                            .defaultMinSize(minHeight = 46.dp)
                            .testTag("skin_3d_preview_apply_btn")
                    ) {
                        if (isApplying) {
                            AmberSpinner(
                                modifier = Modifier.size(15.dp),
                                color = NuxColors.Ink,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (willApplyCustom) R.string.skin_palette_apply_custom
                                else R.string.skin_store_3d_apply_btn
                            ),
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun cropFace(src: Bitmap, scale: Int, rect: UVRect): Bitmap? {
    if (src.isRecycled) return null
    val x = (rect.x * scale).coerceIn(0, (src.width - 1).coerceAtLeast(0))
    val y = (rect.y * scale).coerceIn(0, (src.height - 1).coerceAtLeast(0))
    val w = (rect.w * scale).coerceIn(1, max(1, src.width - x))
    val h = (rect.h * scale).coerceIn(1, max(1, src.height - y))
    return runCatching { Bitmap.createBitmap(src, x, y, w, h) }.getOrNull()
}

private fun hasAnyVisiblePixel(bmp: Bitmap): Boolean {
    if (bmp.isRecycled) return false
    val stepX = (bmp.width / 8).coerceAtLeast(1)
    val stepY = (bmp.height / 8).coerceAtLeast(1)
    var y = 0
    while (y < bmp.height) {
        var x = 0
        while (x < bmp.width) {
            if ((bmp.getPixel(x, y) ushr 24) > 10) return true
            x += stepX
        }
        y += stepY
    }
    return false
}

private fun boxFaces(
    src: Bitmap,
    scale: Int,
    front: UVRect,
    back: UVRect,
    right: UVRect,
    left: UVRect,
    top: UVRect,
    bottom: UVRect,
    mirrorX: Boolean = false,
    skipEmpty: Boolean = false
): List<TexturedFace> {
    val mapping = listOf(
        BoxFace.FRONT to front,
        BoxFace.BACK to back,
        BoxFace.RIGHT to right,
        BoxFace.LEFT to left,
        BoxFace.TOP to top,
        BoxFace.BOTTOM to bottom
    )
    val out = ArrayList<TexturedFace>(6)
    for ((face, uv) in mapping) {
        val bmp = cropFace(src, scale, uv) ?: continue
        if (skipEmpty && !hasAnyVisiblePixel(bmp)) {
            continue
        }
        out.add(TexturedFace(face, bmp, mirrorX))
    }
    return out
}

private fun buildCharacterRig(src: Bitmap, isSlim: Boolean): List<RigBox> {
    val scale = (src.width / 64).coerceAtLeast(1)
    val isModern64x64 = src.height * 10 >= src.width * 9
    val armW = if (isSlim) 3 else 4
    val armHalfX = armW * 0.5f
    val armPivotX = 4f + armHalfX

    val boxes = ArrayList<RigBox>(12)

    boxes.add(
        RigBox(
            name = "head",
            halfX = 4f, halfY = 4f, halfZ = 4f,
            centerOffsetX = 0f, centerOffsetY = -4f, centerOffsetZ = 0f,
            pivotX = 0f, pivotY = -8f, pivotZ = 0f,
            isOuterLayer = false,
            faces = boxFaces(
                src, scale,
                front = UVRect(8, 8, 8, 8),
                back = UVRect(24, 8, 8, 8),
                right = UVRect(0, 8, 8, 8),
                left = UVRect(16, 8, 8, 8),
                top = UVRect(8, 0, 8, 8),
                bottom = UVRect(16, 0, 8, 8)
            )
        )
    )
    val hatFaces = boxFaces(
        src, scale,
        front = UVRect(40, 8, 8, 8),
        back = UVRect(56, 8, 8, 8),
        right = UVRect(32, 8, 8, 8),
        left = UVRect(48, 8, 8, 8),
        top = UVRect(40, 0, 8, 8),
        bottom = UVRect(48, 0, 8, 8),
        skipEmpty = true
    )
    if (hatFaces.isNotEmpty()) {
        boxes.add(
            RigBox(
                name = "hat",
                halfX = 4.45f, halfY = 4.45f, halfZ = 4.45f,
                centerOffsetX = 0f, centerOffsetY = -4f, centerOffsetZ = 0f,
                pivotX = 0f, pivotY = -8f, pivotZ = 0f,
                isOuterLayer = true,
                faces = hatFaces
            )
        )
    }

    boxes.add(
        RigBox(
            name = "torso",
            halfX = 4f, halfY = 6f, halfZ = 2f,
            centerOffsetX = 0f, centerOffsetY = 6f, centerOffsetZ = 0f,
            pivotX = 0f, pivotY = -8f, pivotZ = 0f,
            isOuterLayer = false,
            faces = boxFaces(
                src, scale,
                front = UVRect(20, 20, 8, 12),
                back = UVRect(32, 20, 8, 12),
                right = UVRect(16, 20, 4, 12),
                left = UVRect(28, 20, 4, 12),
                top = UVRect(20, 16, 8, 4),
                bottom = UVRect(28, 16, 8, 4)
            )
        )
    )
    if (isModern64x64) {
        val jacketFaces = boxFaces(
            src, scale,
            front = UVRect(20, 36, 8, 12),
            back = UVRect(32, 36, 8, 12),
            right = UVRect(16, 36, 4, 12),
            left = UVRect(28, 36, 4, 12),
            top = UVRect(20, 32, 8, 4),
            bottom = UVRect(28, 32, 8, 4),
            skipEmpty = true
        )
        if (jacketFaces.isNotEmpty()) {
            boxes.add(
                RigBox(
                    name = "jacket",
                    halfX = 4.25f, halfY = 6.25f, halfZ = 2.25f,
                    centerOffsetX = 0f, centerOffsetY = 6f, centerOffsetZ = 0f,
                    pivotX = 0f, pivotY = -8f, pivotZ = 0f,
                    isOuterLayer = true,
                    faces = jacketFaces
                )
            )
        }
    }

    boxes.add(
        RigBox(
            name = "rarm",
            halfX = armHalfX, halfY = 6f, halfZ = 2f,
            centerOffsetX = 0f, centerOffsetY = 4.5f, centerOffsetZ = 0f,
            pivotX = -armPivotX, pivotY = -6.5f, pivotZ = 0f,
            isOuterLayer = false,
            faces = boxFaces(
                src, scale,
                front = UVRect(44, 20, armW, 12),
                back = UVRect(48 + armW, 20, armW, 12),
                right = UVRect(40, 20, 4, 12),
                left = UVRect(44 + armW, 20, 4, 12),
                top = UVRect(44, 16, armW, 4),
                bottom = UVRect(44 + armW, 16, armW, 4)
            )
        )
    )

    val leftArmFaces = if (isModern64x64) {
        boxFaces(
            src, scale,
            front = UVRect(36, 52, armW, 12),
            back = UVRect(40 + armW, 52, armW, 12),
            right = UVRect(32, 52, 4, 12),
            left = UVRect(36 + armW, 52, 4, 12),
            top = UVRect(36, 48, armW, 4),
            bottom = UVRect(36 + armW, 48, armW, 4)
        )
    } else {
        boxFaces(
            src, scale,
            front = UVRect(44, 20, armW, 12),
            back = UVRect(48 + armW, 20, armW, 12),
            right = UVRect(44 + armW, 20, 4, 12),
            left = UVRect(40, 20, 4, 12),
            top = UVRect(44, 16, armW, 4),
            bottom = UVRect(44 + armW, 16, armW, 4),
            mirrorX = true
        )
    }
    boxes.add(
        RigBox(
            name = "larm",
            halfX = armHalfX, halfY = 6f, halfZ = 2f,
            centerOffsetX = 0f, centerOffsetY = 4.5f, centerOffsetZ = 0f,
            pivotX = armPivotX, pivotY = -6.5f, pivotZ = 0f,
            isOuterLayer = false,
            faces = leftArmFaces
        )
    )

    if (isModern64x64) {
        val rSleeveFaces = boxFaces(
            src, scale,
            front = UVRect(44, 36, armW, 12),
            back = UVRect(48 + armW, 36, armW, 12),
            right = UVRect(40, 36, 4, 12),
            left = UVRect(44 + armW, 36, 4, 12),
            top = UVRect(44, 32, armW, 4),
            bottom = UVRect(44 + armW, 32, armW, 4),
            skipEmpty = true
        )
        if (rSleeveFaces.isNotEmpty()) {
            boxes.add(
                RigBox(
                    name = "rsleeve",
                    halfX = armHalfX + 0.25f, halfY = 6.25f, halfZ = 2.25f,
                    centerOffsetX = 0f, centerOffsetY = 4.5f, centerOffsetZ = 0f,
                    pivotX = -armPivotX, pivotY = -6.5f, pivotZ = 0f,
                    isOuterLayer = true,
                    faces = rSleeveFaces
                )
            )
        }
        val lSleeveFaces = boxFaces(
            src, scale,
            front = UVRect(52, 52, armW, 12),
            back = UVRect(56 + armW, 52, armW, 12),
            right = UVRect(48, 52, 4, 12),
            left = UVRect(52 + armW, 52, 4, 12),
            top = UVRect(52, 48, armW, 4),
            bottom = UVRect(52 + armW, 48, armW, 4),
            skipEmpty = true
        )
        if (lSleeveFaces.isNotEmpty()) {
            boxes.add(
                RigBox(
                    name = "lsleeve",
                    halfX = armHalfX + 0.25f, halfY = 6.25f, halfZ = 2.25f,
                    centerOffsetX = 0f, centerOffsetY = 4.5f, centerOffsetZ = 0f,
                    pivotX = armPivotX, pivotY = -6.5f, pivotZ = 0f,
                    isOuterLayer = true,
                    faces = lSleeveFaces
                )
            )
        }
    }

    boxes.add(
        RigBox(
            name = "rleg",
            halfX = 2f, halfY = 6f, halfZ = 2f,
            centerOffsetX = 0f, centerOffsetY = 6f, centerOffsetZ = 0f,
            pivotX = -2f, pivotY = 4f, pivotZ = 0f,
            isOuterLayer = false,
            faces = boxFaces(
                src, scale,
                front = UVRect(4, 20, 4, 12),
                back = UVRect(12, 20, 4, 12),
                right = UVRect(0, 20, 4, 12),
                left = UVRect(8, 20, 4, 12),
                top = UVRect(4, 16, 4, 4),
                bottom = UVRect(8, 16, 4, 4)
            )
        )
    )

    val leftLegFaces = if (isModern64x64) {
        boxFaces(
            src, scale,
            front = UVRect(20, 52, 4, 12),
            back = UVRect(28, 52, 4, 12),
            right = UVRect(16, 52, 4, 12),
            left = UVRect(24, 52, 4, 12),
            top = UVRect(20, 48, 4, 4),
            bottom = UVRect(24, 48, 4, 4)
        )
    } else {
        boxFaces(
            src, scale,
            front = UVRect(4, 20, 4, 12),
            back = UVRect(12, 20, 4, 12),
            right = UVRect(8, 20, 4, 12),
            left = UVRect(0, 20, 4, 12),
            top = UVRect(4, 16, 4, 4),
            bottom = UVRect(8, 16, 4, 4),
            mirrorX = true
        )
    }
    boxes.add(
        RigBox(
            name = "lleg",
            halfX = 2f, halfY = 6f, halfZ = 2f,
            centerOffsetX = 0f, centerOffsetY = 6f, centerOffsetZ = 0f,
            pivotX = 2f, pivotY = 4f, pivotZ = 0f,
            isOuterLayer = false,
            faces = leftLegFaces
        )
    )

    if (isModern64x64) {
        val rPantFaces = boxFaces(
            src, scale,
            front = UVRect(4, 36, 4, 12),
            back = UVRect(12, 36, 4, 12),
            right = UVRect(0, 36, 4, 12),
            left = UVRect(8, 36, 4, 12),
            top = UVRect(4, 32, 4, 4),
            bottom = UVRect(8, 32, 4, 4),
            skipEmpty = true
        )
        if (rPantFaces.isNotEmpty()) {
            boxes.add(
                RigBox(
                    name = "rpant",
                    halfX = 2.25f, halfY = 6.25f, halfZ = 2.25f,
                    centerOffsetX = 0f, centerOffsetY = 6f, centerOffsetZ = 0f,
                    pivotX = -2f, pivotY = 4f, pivotZ = 0f,
                    isOuterLayer = true,
                    faces = rPantFaces
                )
            )
        }
        val lPantFaces = boxFaces(
            src, scale,
            front = UVRect(4, 52, 4, 12),
            back = UVRect(12, 52, 4, 12),
            right = UVRect(0, 52, 4, 12),
            left = UVRect(8, 52, 4, 12),
            top = UVRect(4, 48, 4, 4),
            bottom = UVRect(8, 48, 4, 4),
            skipEmpty = true
        )
        if (lPantFaces.isNotEmpty()) {
            boxes.add(
                RigBox(
                    name = "lpant",
                    halfX = 2.25f, halfY = 6.25f, halfZ = 2.25f,
                    centerOffsetX = 0f, centerOffsetY = 6f, centerOffsetZ = 0f,
                    pivotX = 2f, pivotY = 4f, pivotZ = 0f,
                    isOuterLayer = true,
                    faces = lPantFaces
                )
            )
        }
    }

    return boxes
}

private fun buildCapeBox(capeBitmap: Bitmap): RigBox? {
    if (capeBitmap.isRecycled || capeBitmap.width < 16 || capeBitmap.height < 16) return null
    val scale = (capeBitmap.width / 64).coerceAtLeast(1)
    // Minecraft cape outer pattern (seen when orbiting behind the player) sits at UV (1,1,10,16)
    val faces = boxFaces(
        src = capeBitmap,
        scale = scale,
        front = UVRect(12, 1, 10, 16),
        back = UVRect(1, 1, 10, 16),
        right = UVRect(0, 1, 1, 16),
        left = UVRect(11, 1, 1, 16),
        top = UVRect(1, 0, 10, 1),
        bottom = UVRect(11, 0, 10, 1)
    )
    if (faces.isEmpty()) return null
    return RigBox(
        name = "cape",
        halfX = 5f,
        halfY = 8f,
        halfZ = 0.5f,
        centerOffsetX = 0f,
        centerOffsetY = 8f,
        centerOffsetZ = -0.5f,
        pivotX = 0f,
        pivotY = -7.6f,
        pivotZ = -2.15f,
        isOuterLayer = false,
        faces = faces
    )
}


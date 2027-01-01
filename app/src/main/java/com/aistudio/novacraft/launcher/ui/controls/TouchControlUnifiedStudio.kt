package com.aistudio.novacraft.launcher.ui.controls

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Redo
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Opacity
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SportsMma
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.controls.ControlLayoutIO
import com.aistudio.novacraft.launcher.core.controls.ControlLayoutManager
import com.aistudio.novacraft.launcher.core.controls.CustomControlButton
import com.aistudio.novacraft.launcher.core.controls.SnapGuideAxis
import com.aistudio.novacraft.launcher.core.controls.SnapGuideKind
import com.aistudio.novacraft.launcher.core.controls.SnapGuideLine
import com.aistudio.novacraft.launcher.core.controls.TouchGridSnapEngine
import com.aistudio.novacraft.launcher.core.controls.TouchProfilePreset
import com.aistudio.novacraft.launcher.core.controls.TouchProfilePresets
import com.aistudio.novacraft.launcher.core.utils.HapticHelper
import com.aistudio.novacraft.launcher.core.utils.LauncherSettings
import com.aistudio.novacraft.launcher.core.utils.SettingsManager
import com.aistudio.novacraft.launcher.ui.components.NuxDialog
import com.aistudio.novacraft.launcher.ui.screens.AmberPillButton
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

// ============================================================================
// Shared helpers: preset icons, tactile spring scale, alignment guide canvas
// ============================================================================

fun presetIconFor(presetId: String): ImageVector = when (presetId) {
    "survival" -> Icons.Outlined.Explore
    "building" -> Icons.Outlined.Construction
    "fps_shooter" -> Icons.Outlined.GpsFixed
    "pvp_combat" -> Icons.Outlined.SportsMma
    "modded_create" -> Icons.Outlined.Engineering
    "modded_rpg" -> Icons.Outlined.AutoAwesome
    "skyblock_utility" -> Icons.Outlined.Speed
    else -> Icons.Outlined.SportsEsports
}

@Composable
fun rememberTactilePressScale(
    pressed: Boolean,
    pressedScale: Float = 0.94f
): Float {
    val animateEnabled = SettingsManager.settings.value.animButtonEffects
    val scale by animateFloatAsState(
        targetValue = if (pressed && animateEnabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tactile_press_scale"
    )
    return scale
}

/**
 * Shared canvas overlay drawing grid dots/lines and glowing magnetic alignment
 * guidelines for both TouchControlConfigScreen and CustomGuiEditorScreen.
 */
@Composable
fun TouchSnapGuidelinesOverlay(
    gridStepPercent: Float,
    activeGuides: List<SnapGuideLine>,
    showIdleCenterLines: Boolean = true,
    modifier: Modifier = Modifier
) {
    val accent = AmberUi.AccentSoft
    val centerGold = Color(0xFFFBBF24)
    val buttonCyan = Color(0xFF38BDF8)

    Canvas(modifier = modifier.fillMaxSize()) {
        // Grid overlay when snap step is enabled
        if (gridStepPercent > 0f) {
            val lineColor = accent.copy(alpha = 0.10f)
            val dotColor = accent.copy(alpha = 0.24f)
            val stepCount = (100f / gridStepPercent).roundToInt().coerceAtMost(40)
            for (i in 1 until stepCount) {
                val p = (i * gridStepPercent) / 100f
                val isMajor = ((i * gridStepPercent) % 20f == 0f) || ((i * gridStepPercent) == 50f)
                if (isMajor) {
                    drawLine(lineColor, Offset(size.width * p, 0f), Offset(size.width * p, size.height), strokeWidth = 1f)
                    drawLine(lineColor, Offset(0f, size.height * p), Offset(size.width, size.height * p), strokeWidth = 1f)
                }
                if (stepCount <= 25) {
                    for (j in 1 until stepCount) {
                        val py = (j * gridStepPercent) / 100f
                        drawCircle(dotColor, radius = if (isMajor) 2f else 1.2f, center = Offset(size.width * p, size.height * py))
                    }
                }
            }
        }

        if (showIdleCenterLines) {
            val midX = size.width / 2f
            val midY = size.height / 2f
            val idleColor = Color.White.copy(alpha = 0.11f)
            drawLine(idleColor, Offset(midX, 0f), Offset(midX, size.height), strokeWidth = 1f)
            drawLine(idleColor, Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1f)
        }

        // Active glowing snap guidelines
        val dashed = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
        activeGuides.forEach { guide ->
            val color = when (guide.kind) {
                SnapGuideKind.SCREEN_CENTER -> centerGold
                SnapGuideKind.BUTTON_CENTER -> buttonCyan
                SnapGuideKind.RULE_OF_THIRDS -> accent.copy(alpha = 0.9f)
                SnapGuideKind.GRID -> accent.copy(alpha = 0.45f)
            }
            val glowAlpha = if (guide.kind == SnapGuideKind.GRID) 0.16f else 0.34f
            val strokePx = if (guide.kind == SnapGuideKind.GRID) 1.dp.toPx() else 1.5.dp.toPx()
            val effect = if (guide.kind == SnapGuideKind.RULE_OF_THIRDS || guide.kind == SnapGuideKind.GRID) dashed else null

            if (guide.axis == SnapGuideAxis.VERTICAL) {
                val x = size.width * (guide.positionPercent / 100f)
                drawLine(color.copy(alpha = glowAlpha), Offset(x, 0f), Offset(x, size.height), strokeWidth = strokePx * 4f)
                drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = strokePx, pathEffect = effect)
            } else {
                val y = size.height * (guide.positionPercent / 100f)
                drawLine(color.copy(alpha = glowAlpha), Offset(0f, y), Offset(size.width, y), strokeWidth = strokePx * 4f)
                drawLine(color, Offset(0f, y), Offset(size.width, y), strokeWidth = strokePx, pathEffect = effect)
            }
        }
    }
}

// ============================================================================
// Inline Preset Selector Rows & Modal Picker Dialog (shared across Settings & Editor)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TouchPresetSelectorRows(
    activePresetId: String,
    onSelectPreset: (TouchProfilePreset) -> Unit
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TouchProfilePresets.all.forEach { preset ->
            val isActive = activePresetId == preset.id
            val title = stringResource(preset.titleRes)
            val desc = stringResource(preset.descRes)
            val icon = presetIconFor(preset.id)
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val scale = rememberTactilePressScale(pressed = isPressed, pressedScale = 0.97f)
            val shape = RoundedCornerShape(14.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .defaultMinSize(minHeight = 64.dp)
                    .clip(shape)
                    .background(
                        if (isActive) AmberUi.Accent.copy(alpha = 0.20f)
                        else Color.White.copy(alpha = 0.05f),
                        shape
                    )
                    .border(
                        1.dp,
                        if (isActive) AmberUi.AccentEdge else AmberUi.Border,
                        shape
                    )
                    .clickable(
                        interactionSource = interactionSource,
                        indication = LocalIndication.current,
                        role = Role.Button
                    ) {
                        HapticHelper.triggerButton(context)
                        ControlLayoutManager.saveButtons(context, preset.buildButtons())
                        onSelectPreset(preset)
                        Toast.makeText(
                            context,
                            context.getString(R.string.touch_preset_applied_toast, title),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .testTag("touch_preset_${preset.id}")
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isActive) AmberUi.Accent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.07f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (isActive) AmberUi.AccentSoft else AmberUi.TextDim,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            color = AmberUi.Text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = preset.badge,
                            color = AmberUi.AccentSoft,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(AmberUi.Accent.copy(alpha = 0.16f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                    Text(
                        text = desc,
                        color = AmberUi.TextDim,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        preset.keyTags.forEach { tag ->
                            Text(
                                text = tag,
                                color = AmberUi.Text.copy(alpha = 0.85f),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(CircleShape)
                        .background(if (isActive) AmberUi.Accent else Color.White.copy(alpha = 0.10f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isActive) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            if (isActive) R.string.touch_preset_active_badge
                            else R.string.touch_preset_apply_btn
                        ),
                        color = if (isActive) Color.White else AmberUi.Text,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TouchPresetPickerDialog(
    activePresetId: String,
    onApplyPreset: (TouchProfilePreset) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedId by remember(activePresetId) {
        mutableStateOf(
            TouchProfilePresets.findById(activePresetId)?.id
                ?: TouchProfilePresets.all.first().id
        )
    }
    val selectedPreset = remember(selectedId) {
        TouchProfilePresets.findById(selectedId) ?: TouchProfilePresets.all.first()
    }
    val previewButtonsMap = remember {
        TouchProfilePresets.all.associate { it.id to it.buildButtons() }
    }

    NuxDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberUi.Accent.copy(alpha = 0.22f))
                        .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.6f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tune,
                        contentDescription = null,
                        tint = AmberUi.AccentSoft,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.touch_preset_picker_title),
                        color = AmberUi.Text,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.touch_preset_picker_subtitle),
                        color = AmberUi.TextDim,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("preset_dialog_close")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.common_cancel),
                        tint = AmberUi.TextDim
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TouchProfilePresets.all.forEach { preset ->
                    val isSelected = selectedId == preset.id
                    val isCurrentActive = activePresetId == preset.id
                    val previewBtns = previewButtonsMap[preset.id].orEmpty()
                    val interactionSource = remember { MutableInteractionSource() }
                    val isPressed by interactionSource.collectIsPressedAsState()
                    val pressScale = rememberTactilePressScale(pressed = isPressed, pressedScale = 0.97f)
                    val cardShape = RoundedCornerShape(14.dp)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                scaleX = pressScale
                                scaleY = pressScale
                            }
                            .defaultMinSize(minHeight = 68.dp)
                            .clip(cardShape)
                            .background(
                                if (isSelected) AmberUi.Accent.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = 0.04f),
                                cardShape
                            )
                            .border(
                                if (isSelected) 1.5.dp else 1.dp,
                                if (isSelected) AmberUi.AccentEdge else AmberUi.Border,
                                cardShape
                            )
                            .clickable(
                                interactionSource = interactionSource,
                                indication = LocalIndication.current,
                                role = Role.RadioButton
                            ) {
                                HapticHelper.triggerButton(context)
                                selectedId = preset.id
                            }
                            .padding(10.dp)
                            .testTag("preset_dialog_item_${preset.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PresetMiniCanvas(
                            buttons = previewBtns,
                            highlighted = isSelected,
                            modifier = Modifier
                                .width(84.dp)
                                .height(48.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = presetIconFor(preset.id),
                                    contentDescription = null,
                                    tint = if (isSelected) AmberUi.AccentSoft else AmberUi.TextDim,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(preset.titleRes),
                                    color = AmberUi.Text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = stringResource(preset.descRes),
                                color = AmberUi.TextDim,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = stringResource(R.string.touch_preset_btn_count, previewBtns.size),
                                    color = AmberUi.TextDim.copy(alpha = 0.85f),
                                    fontSize = 9.5.sp
                                )
                                if (isCurrentActive) {
                                    Text(
                                        text = stringResource(R.string.touch_preset_active_badge),
                                        color = AmberUi.AccentSoft,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AmberPillButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = onDismiss,
                    filled = false
                )
                Spacer(modifier = Modifier.width(8.dp))
                AmberPillButton(
                    text = stringResource(R.string.touch_preset_picker_apply),
                    icon = Icons.Outlined.Check,
                    onClick = {
                        HapticHelper.triggerButton(context)
                        val buttons = selectedPreset.buildButtons()
                        ControlLayoutManager.saveButtons(context, buttons)
                        onApplyPreset(selectedPreset)
                        val title = context.getString(selectedPreset.titleRes)
                        Toast.makeText(
                            context,
                            context.getString(R.string.touch_preset_applied_toast, title),
                            Toast.LENGTH_SHORT
                        ).show()
                        onDismiss()
                    },
                    filled = true,
                    modifier = Modifier.testTag("preset_dialog_apply_button")
                )
            }
        }
    }
}

@Composable
private fun PresetMiniCanvas(
    buttons: List<CustomControlButton>,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF0A0F17), Color(0xFF151E2E))))
            .border(
                1.dp,
                if (highlighted) AmberUi.AccentEdge.copy(alpha = 0.72f) else AmberUi.Border,
                shape
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val midX = size.width / 2f
            val midY = size.height / 2f
            drawLine(Color.White.copy(alpha = 0.05f), Offset(midX, 0f), Offset(midX, size.height), strokeWidth = 1f)
            drawLine(Color.White.copy(alpha = 0.05f), Offset(0f, midY), Offset(size.width, midY), strokeWidth = 1f)
            buttons.forEach { b ->
                val cx = size.width * (b.xPercent / 100f)
                val cy = size.height * (b.yPercent / 100f)
                if (b.isJoystick) {
                    val r = (b.widthDp * 0.095f).dp.toPx().coerceIn(5.dp.toPx(), 12.dp.toPx())
                    drawCircle(AmberUi.Accent.copy(alpha = 0.28f), r, Offset(cx, cy))
                    drawCircle(AmberUi.AccentSoft.copy(alpha = 0.85f), r, Offset(cx, cy), style = Stroke(width = 1.dp.toPx()))
                    drawCircle(Color.White.copy(alpha = 0.8f), r * 0.35f, Offset(cx, cy))
                } else {
                    val bw = (b.widthDp * 0.13f).dp.toPx().coerceIn(4.dp.toPx(), 12.dp.toPx())
                    val bh = (b.heightDp * 0.13f).dp.toPx().coerceIn(4.dp.toPx(), 10.dp.toPx())
                    val fill = if (b.isSystem) Color.White.copy(alpha = 0.22f)
                    else AmberUi.AccentSoft.copy(alpha = if (highlighted) 0.56f else 0.40f)
                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(cx - bw / 2f, cy - bh / 2f),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(2.5.dp.toPx())
                    )
                }
            }
        }
    }
}

// ============================================================================
// Dedicated Full-Screen Touch Control Studio Screen
// ============================================================================

@Composable
fun TouchControlConfigScreen(
    onNavigateBack: () -> Unit,
    onOpenGuiEditor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (ControlLayoutManager.buttons.value.isEmpty()) {
            withContext(Dispatchers.IO) { ControlLayoutManager.init(context) }
        }
    }

    val settings by SettingsManager.settings.collectAsState()
    val savedButtons by ControlLayoutManager.buttons.collectAsState()

    var editableButtons by remember {
        mutableStateOf(savedButtons.ifEmpty { ControlLayoutManager.getDefaultButtons() })
    }
    LaunchedEffect(savedButtons) {
        if (savedButtons.isNotEmpty()) {
            editableButtons = savedButtons
        }
    }

    // Undo / Redo stacks for drag, resize, and preset swaps
    val undoStack = remember { mutableStateListOf<List<CustomControlButton>>() }
    val redoStack = remember { mutableStateListOf<List<CustomControlButton>>() }

    var selectedButtonId by remember { mutableStateOf<String?>(null) }
    var gridStepPercent by remember { mutableFloatStateOf(5f) }
    var smartGuidesEnabled by remember { mutableStateOf(true) }
    var activeTab by remember { mutableIntStateOf(0) }
    var showResetDialog by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<ControlLayoutIO.ImportResult.Ok?>(null) }

    BackHandler {
        if (selectedButtonId != null) {
            selectedButtonId = null
        } else {
            onNavigateBack()
        }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        SettingsManager.updateSettings(context, transform(SettingsManager.settings.value))
    }

    fun pushHistory(previous: List<CustomControlButton>) {
        if (undoStack.size >= 25) undoStack.removeAt(0)
        undoStack.add(previous)
        redoStack.clear()
    }

    fun commitButtons(next: List<CustomControlButton>) {
        editableButtons = next
        ControlLayoutManager.saveButtons(context, next)
    }

    fun applyPreset(preset: TouchProfilePreset) {
        HapticHelper.triggerButton(context)
        pushHistory(editableButtons)
        val built = preset.buildButtons()
        selectedButtonId = null
        commitButtons(built)
        updateSettings { it.copy(activeTouchPresetId = preset.id) }
        Toast.makeText(
            context,
            context.getString(R.string.touch_cfg_preset_applied, context.getString(preset.titleRes)),
            Toast.LENGTH_SHORT
        ).show()
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        HapticHelper.triggerButton(context)
        redoStack.add(editableButtons)
        val prev = undoStack.removeAt(undoStack.lastIndex)
        commitButtons(prev)
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        HapticHelper.triggerButton(context)
        undoStack.add(editableButtons)
        val next = redoStack.removeAt(redoStack.lastIndex)
        commitButtons(next)
    }

    val exportStamp = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }
    val exportLayout: () -> Unit = {
        val fileName = "novacraft-controls-$exportStamp.json"
        com.aistudio.novacraft.launcher.MainActivity.launchCreateDocument(
            context,
            "application/json",
            fileName
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val ok = withContext(Dispatchers.IO) { ControlLayoutManager.exportTo(context, uri) }
                    Toast.makeText(
                        context,
                        if (ok) context.getString(R.string.touch_cfg_export_ok)
                        else context.getString(R.string.touch_cfg_export_fail),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val importLayout: () -> Unit = {
        com.aistudio.novacraft.launcher.MainActivity.launchOpenDocument(
            context,
            arrayOf("application/json", "text/plain", "*/*")
        ) { uri ->
            if (uri != null) {
                scope.launch {
                    val result = withContext(Dispatchers.IO) { ControlLayoutManager.readImport(context, uri) }
                    when (result) {
                        is ControlLayoutIO.ImportResult.Ok -> pendingImport = result
                        is ControlLayoutIO.ImportResult.Failed -> {
                            val errRes = when (result.reason) {
                                ControlLayoutIO.Reason.TOO_LARGE -> R.string.touch_cfg_import_err_too_large
                                ControlLayoutIO.Reason.NO_BUTTONS -> R.string.touch_cfg_import_err_no_buttons
                                ControlLayoutIO.Reason.NOT_LAYOUT -> R.string.touch_cfg_import_err_not_layout
                            }
                            Toast.makeText(context, context.getString(errRes), Toast.LENGTH_LONG).show()
                        }
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        NuxDialog(onDismissRequest = { showResetDialog = false }) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.touch_cfg_reset_confirm_title),
                    color = AmberUi.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.touch_cfg_reset_confirm_body),
                    color = AmberUi.TextDim,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AmberPillButton(
                        text = stringResource(android.R.string.cancel),
                        filled = false,
                        onClick = { showResetDialog = false },
                        modifier = Modifier.testTag("touch_cfg_reset_cancel")
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AmberPillButton(
                        text = stringResource(R.string.touch_cfg_action_reset),
                        filled = true,
                        onClick = {
                            HapticHelper.triggerButton(context)
                            pushHistory(editableButtons)
                            selectedButtonId = null
                            val defaults = ControlLayoutManager.getDefaultButtons()
                            commitButtons(defaults)
                            updateSettings {
                                it.copy(
                                    activeTouchPresetId = "balanced",
                                    controlButtonOpacityPercent = 100,
                                    controlButtonWidthPercent = 100,
                                    virtualMouseSizePercent = 100,
                                    captureSensitivity = 125,
                                    cursorSensitivity = 100,
                                    controllerDeadzonePercent = 100,
                                    longPressDelayMs = 300,
                                    mouseControlMode = "SLIDE",
                                    uppercaseButtonLabels = true,
                                    buttonLookDrag = false,
                                    touchAttackEnabled = false,
                                    hotbarTouchEnabled = true,
                                    hideMouseInClickMode = true,
                                    disableDoubleTapOffhand = false
                                )
                            }
                            showResetDialog = false
                            Toast.makeText(
                                context,
                                context.getString(R.string.touch_cfg_reset_done),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("touch_cfg_reset_confirm")
                    )
                }
            }
        }
    }

    pendingImport?.let { imported ->
        NuxDialog(onDismissRequest = { pendingImport = null }) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.touch_cfg_import_confirm_title),
                    color = AmberUi.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.touch_cfg_import_confirm_body, imported.buttons.size),
                    color = AmberUi.TextDim,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    AmberPillButton(
                        text = stringResource(android.R.string.cancel),
                        filled = false,
                        onClick = { pendingImport = null }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    AmberPillButton(
                        text = stringResource(R.string.ctrl_studio_action_import),
                        filled = true,
                        onClick = {
                            HapticHelper.triggerButton(context)
                            pushHistory(editableButtons)
                            selectedButtonId = null
                            commitButtons(imported.buttons)
                            pendingImport = null
                            Toast.makeText(
                                context,
                                context.getString(R.string.touch_cfg_import_ok, imported.buttons.size),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        modifier = Modifier.testTag("touch_cfg_import_confirm")
                    )
                }
            }
        }
    }

    val selectedButton = remember(editableButtons, selectedButtonId) {
        editableButtons.firstOrNull { it.id == selectedButtonId }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AmberUi.ObsidianDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TouchConfigTopBar(
                onNavigateBack = onNavigateBack,
                onOpenGuiEditor = onOpenGuiEditor
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            ) {
                val isWide = maxWidth >= 680.dp

                val previewSection: @Composable (Int) -> Unit = { heightDp ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickPresetStrip(
                            activePresetId = settings.activeTouchPresetId,
                            onSelectPreset = ::applyPreset
                        )
                        InteractiveSnapPreviewCard(
                            buttons = editableButtons,
                            selectedButtonId = selectedButtonId,
                            opacityPercent = settings.controlButtonOpacityPercent,
                            widthPercent = settings.controlButtonWidthPercent,
                            uppercaseLabels = settings.uppercaseButtonLabels,
                            gridStepPercent = gridStepPercent,
                            smartGuidesEnabled = smartGuidesEnabled,
                            canUndo = undoStack.isNotEmpty(),
                            canRedo = redoStack.isNotEmpty(),
                            previewHeightDp = heightDp,
                            onSelectButton = { selectedButtonId = it },
                            onCycleGridStep = {
                                HapticHelper.triggerButton(context)
                                val idx = TouchGridSnapEngine.GRID_STEPS.indexOf(gridStepPercent)
                                gridStepPercent = TouchGridSnapEngine.GRID_STEPS[(idx + 1) % TouchGridSnapEngine.GRID_STEPS.size]
                            },
                            onToggleSmartGuides = {
                                HapticHelper.triggerButton(context)
                                smartGuidesEnabled = !smartGuidesEnabled
                            },
                            onUndo = ::performUndo,
                            onRedo = ::performRedo,
                            onDragStarted = { pushHistory(editableButtons) },
                            onButtonsLiveChange = { editableButtons = it },
                            onButtonsCommit = { commitButtons(it) }
                        )
                        AnimatedVisibility(
                            visible = selectedButton != null,
                            enter = expandVertically(tween(180)) + fadeIn(tween(180)),
                            exit = shrinkVertically(tween(140)) + fadeOut(tween(140))
                        ) {
                            selectedButton?.let { btn ->
                                SelectedButtonResizeCard(
                                    button = btn,
                                    allButtons = editableButtons,
                                    snapEnabled = gridStepPercent > 0f,
                                    smartGuidesEnabled = smartGuidesEnabled,
                                    onResizeStart = { pushHistory(editableButtons) },
                                    onResizeCommit = { newW, newH ->
                                        val next = editableButtons.map {
                                            if (it.id == btn.id) {
                                                it.copy(
                                                    widthDp = newW,
                                                    heightDp = newH,
                                                    cornerRadiusDp = if (it.isJoystick) newW / 2 else it.cornerRadiusDp
                                                )
                                            } else it
                                        }
                                        commitButtons(next)
                                    },
                                    onDismiss = { selectedButtonId = null }
                                )
                            }
                        }
                    }
                }

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            previewSection(248)
                            CameraSensitivityTestPad(sensitivityPercent = settings.captureSensitivity)
                            SavedLiveHintBanner()
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        Column(
                            modifier = Modifier
                                .weight(0.50f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TouchConfigTabRow(
                                activeTab = activeTab,
                                onSelectTab = {
                                    HapticHelper.triggerButton(context)
                                    activeTab = it
                                }
                            )
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                TouchConfigTabContent(
                                    activeTab = activeTab,
                                    settings = settings,
                                    currentButtonCount = editableButtons.size,
                                    onUpdateSettings = ::updateSettings,
                                    onApplyPreset = ::applyPreset,
                                    onOpenGuiEditor = onOpenGuiEditor,
                                    onExportLayout = exportLayout,
                                    onImportLayout = importLayout,
                                    onResetClick = { showResetDialog = true }
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        previewSection(200)
                        TouchConfigTabRow(
                            activeTab = activeTab,
                            onSelectTab = {
                                HapticHelper.triggerButton(context)
                                activeTab = it
                            }
                        )
                        TouchConfigTabContent(
                            activeTab = activeTab,
                            settings = settings,
                            currentButtonCount = editableButtons.size,
                            onUpdateSettings = ::updateSettings,
                            onApplyPreset = ::applyPreset,
                            onOpenGuiEditor = onOpenGuiEditor,
                            onExportLayout = exportLayout,
                            onImportLayout = importLayout,
                            onResetClick = { showResetDialog = true }
                        )
                        if (activeTab == 2) {
                            CameraSensitivityTestPad(sensitivityPercent = settings.captureSensitivity)
                        }
                        SavedLiveHintBanner()
                        Spacer(modifier = Modifier.height(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickPresetStrip(
    activePresetId: String,
    onSelectPreset: (TouchProfilePreset) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(
            text = stringResource(R.string.touch_cfg_quick_presets_label),
            color = AmberUi.TextDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            TouchProfilePresets.all.forEach { preset ->
                val selected = activePresetId == preset.id
                val interaction = remember { MutableInteractionSource() }
                val pressed by interaction.collectIsPressedAsState()
                val scale = rememberTactilePressScale(pressed = pressed, pressedScale = 0.94f)
                val bg by animateColorAsState(
                    targetValue = if (selected) AmberUi.Accent else AmberUi.SurfaceRaised,
                    animationSpec = tween(160),
                    label = "quickPresetBg"
                )
                val border by animateColorAsState(
                    targetValue = if (selected) AmberUi.AccentEdge else AmberUi.BorderStrong,
                    animationSpec = tween(160),
                    label = "quickPresetBorder"
                )
                Row(
                    modifier = Modifier
                        .graphicsLayer { scaleX = scale; scaleY = scale }
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .border(1.dp, border, RoundedCornerShape(12.dp))
                        .clickable(
                            interactionSource = interaction,
                            indication = LocalIndication.current,
                            role = Role.Button
                        ) { onSelectPreset(preset) }
                        .padding(horizontal = 11.dp, vertical = 6.dp)
                        .testTag("touch_cfg_quick_preset_${preset.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = presetIconFor(preset.id),
                        contentDescription = null,
                        tint = if (selected) Color.White else AmberUi.AccentSoft,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(preset.titleRes),
                        color = if (selected) Color.White else AmberUi.Text,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveSnapPreviewCard(
    buttons: List<CustomControlButton>,
    selectedButtonId: String?,
    opacityPercent: Int,
    widthPercent: Int,
    uppercaseLabels: Boolean,
    gridStepPercent: Float,
    smartGuidesEnabled: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    previewHeightDp: Int,
    onSelectButton: (String?) -> Unit,
    onCycleGridStep: () -> Unit,
    onToggleSmartGuides: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDragStarted: () -> Unit,
    onButtonsLiveChange: (List<CustomControlButton>) -> Unit,
    onButtonsCommit: (List<CustomControlButton>) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scaleFactor = (widthPercent / 100f).coerceIn(0.5f, 2.0f)
    val opacityFactor = (opacityPercent / 100f).coerceIn(0.1f, 1.0f)
    val cardShape = RoundedCornerShape(18.dp)

    var draggingId by remember { mutableStateOf<String?>(null) }
    var activeGuides by remember { mutableStateOf<List<SnapGuideLine>>(emptyList()) }
    var snapBadgeText by remember { mutableStateOf<String?>(null) }
    var lastSnapSignature by remember { mutableStateOf("") }
    val latestButtons by rememberUpdatedState(buttons)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(AmberUi.SurfaceRaised)
            .border(1.dp, AmberUi.BorderStrong, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.touch_cfg_preview_title),
                color = AmberUi.Text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (snapBadgeText != null) {
                    Text(
                        text = snapBadgeText!!,
                        color = Color(0xFF0A0F17),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFFFBBF24))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                PreviewStatPill(stringResource(R.string.touch_cfg_preview_badge_buttons, buttons.size))
                PreviewStatPill(stringResource(R.string.touch_cfg_preview_badge_opacity, opacityPercent))
            }
        }

        // Interactive Drag & Snap Canvas
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(previewHeightDp.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF0A1019), Color(0xFF141E2E), Color(0xFF0D1420))))
                .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.42f), RoundedCornerShape(14.dp))
                .pointerInput(Unit) {
                    detectTapGestures { onSelectButton(null) }
                }
                .testTag("touch_cfg_live_preview_canvas")
        ) {
            val canvasW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val canvasH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

            // Shared snap-to-grid & glowing alignment guides layer
            TouchSnapGuidelinesOverlay(
                gridStepPercent = gridStepPercent,
                activeGuides = activeGuides,
                showIdleCenterLines = true
            )

            // Subtle Minecraft crosshair + hotbar silhouette for orientation
            Canvas(modifier = Modifier.fillMaxSize()) {
                val midX = size.width / 2f
                val midY = size.height / 2f
                drawLine(Color.White.copy(alpha = 0.22f), Offset(midX - 7.dp.toPx(), midY), Offset(midX + 7.dp.toPx(), midY), strokeWidth = 1.2.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.22f), Offset(midX, midY - 7.dp.toPx()), Offset(midX, midY + 7.dp.toPx()), strokeWidth = 1.2.dp.toPx())
                val hotbarW = size.width * 0.34f
                val hotbarH = 11.dp.toPx()
                drawRoundRect(
                    color = Color.Black.copy(alpha = 0.45f),
                    topLeft = Offset(midX - hotbarW / 2f, size.height - hotbarH - 5.dp.toPx()),
                    size = Size(hotbarW, hotbarH),
                    cornerRadius = CornerRadius(3.dp.toPx())
                )
            }

            val centerBadgeLabel = stringResource(R.string.touch_cfg_snap_center_badge)
            val alignedBadgeLabel = stringResource(R.string.touch_cfg_snap_aligned_badge)

            // Animated draggable buttons
            buttons.forEach { btn ->
                key(btn.id) {
                    val isSelected = btn.id == selectedButtonId
                    val isDragging = btn.id == draggingId

                    val targetW = if (btn.isJoystick) {
                        (btn.widthDp * 0.34f * scaleFactor).coerceIn(26f, 64f)
                    } else {
                        (btn.widthDp * 0.44f * scaleFactor).coerceIn(20f, 68f)
                    }
                    val targetH = if (btn.isJoystick) {
                        targetW
                    } else {
                        (btn.heightDp * 0.44f * scaleFactor).coerceIn(18f, 52f)
                    }

                    // Smooth spring motion when switching presets or snapping, instant response when dragging
                    val animX by animateFloatAsState(
                        targetValue = btn.xPercent,
                        animationSpec = spring(
                            dampingRatio = if (isDragging) Spring.DampingRatioNoBouncy else 0.78f,
                            stiffness = if (isDragging) 1800f else Spring.StiffnessMediumLow
                        ),
                        label = "btnX"
                    )
                    val animY by animateFloatAsState(
                        targetValue = btn.yPercent,
                        animationSpec = spring(
                            dampingRatio = if (isDragging) Spring.DampingRatioNoBouncy else 0.78f,
                            stiffness = if (isDragging) 1800f else Spring.StiffnessMediumLow
                        ),
                        label = "btnY"
                    )
                    val animW by animateFloatAsState(
                        targetValue = targetW,
                        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
                        label = "btnW"
                    )
                    val animH by animateFloatAsState(
                        targetValue = targetH,
                        animationSpec = spring(dampingRatio = 0.76f, stiffness = Spring.StiffnessMedium),
                        label = "btnH"
                    )
                    val dragScale by animateFloatAsState(
                        targetValue = if (isDragging) 1.09f else if (isSelected) 1.04f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
                        label = "btnScale"
                    )

                    val wPx = with(density) { animW.dp.toPx() }
                    val hPx = with(density) { animH.dp.toPx() }
                    val leftPx = (canvasW * (animX / 100f) - wPx / 2f).coerceIn(0f, (canvasW - wPx).coerceAtLeast(0f))
                    val topPx = (canvasH * (animY / 100f) - hPx / 2f).coerceIn(0f, (canvasH - hPx).coerceAtLeast(0f))

                    val btnAlpha = (btn.opacity * opacityFactor).coerceIn(0.12f, 1f)
                    val fillColor = when {
                        isSelected -> AmberUi.Accent.copy(alpha = 0.45f)
                        btn.isSystem -> Color.White.copy(alpha = 0.20f * btnAlpha)
                        else -> AmberUi.AccentSoft.copy(alpha = 0.34f * btnAlpha)
                    }
                    val borderColor = when {
                        isSelected -> Color(0xFFFBBF24)
                        btn.isSystem -> Color.White.copy(alpha = 0.50f * btnAlpha)
                        else -> AmberUi.AccentSoft.copy(alpha = 0.88f * btnAlpha)
                    }
                    val shape = if (btn.isJoystick) CircleShape else RoundedCornerShape(6.dp)

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(leftPx.roundToInt(), topPx.roundToInt()) }
                            .size(width = animW.dp, height = animH.dp)
                            .graphicsLayer {
                                scaleX = dragScale
                                scaleY = dragScale
                            }
                            .clip(shape)
                            .background(fillColor)
                            .border(if (isSelected) 1.8.dp else 1.dp, borderColor, shape)
                            .pointerInput(btn.id) {
                                detectTapGestures {
                                    HapticHelper.triggerButton(context)
                                    onSelectButton(if (selectedButtonId == btn.id) null else btn.id)
                                }
                            }
                            .pointerInput(btn.id, canvasW, canvasH, gridStepPercent, smartGuidesEnabled) {
                                var rawX = btn.xPercent
                                var rawY = btn.yPercent
                                detectDragGestures(
                                    onDragStart = {
                                        onDragStarted()
                                        draggingId = btn.id
                                        onSelectButton(btn.id)
                                        val current = buttons.firstOrNull { it.id == btn.id } ?: btn
                                        rawX = current.xPercent
                                        rawY = current.yPercent
                                    },
                                    onDragEnd = {
                                        draggingId = null
                                        activeGuides = emptyList()
                                        snapBadgeText = null
                                        lastSnapSignature = ""
                                        onButtonsCommit(latestButtons)
                                    },
                                    onDragCancel = {
                                        draggingId = null
                                        activeGuides = emptyList()
                                        snapBadgeText = null
                                        lastSnapSignature = ""
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        rawX = (rawX + (dragAmount.x / canvasW) * 100f).coerceIn(3f, 97f)
                                        rawY = (rawY + (dragAmount.y / canvasH) * 100f).coerceIn(6f, 94f)
                                        val snapped = TouchGridSnapEngine.snapPosition(
                                            rawXPercent = rawX,
                                            rawYPercent = rawY,
                                            movingButtonId = btn.id,
                                            allButtons = latestButtons,
                                            gridStepPercent = gridStepPercent,
                                            smartGuidesEnabled = smartGuidesEnabled,
                                            minXPercent = 4f,
                                            maxXPercent = 96f,
                                            minYPercent = 7f,
                                            maxYPercent = 93f
                                        )
                                        activeGuides = snapped.guides
                                        snapBadgeText = when {
                                            snapped.snappedToCenter -> centerBadgeLabel
                                            snapped.snappedToButton -> alignedBadgeLabel
                                            else -> null
                                        }
                                        val sig = snapped.guides.joinToString(",") { "${it.axis}:${it.kind}:${it.positionPercent.roundToInt()}" }
                                        if (sig != lastSnapSignature && (snapped.snappedToCenter || snapped.snappedToButton)) {
                                            HapticHelper.triggerButton(context)
                                        }
                                        lastSnapSignature = sig

                                        val next = latestButtons.map {
                                            if (it.id == btn.id) it.copy(xPercent = snapped.xPercent, yPercent = snapped.yPercent)
                                            else it
                                        }
                                        onButtonsLiveChange(next)
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val rawLabel = if (btn.isJoystick) "◎" else btn.name.take(3)
                        Text(
                            text = if (uppercaseLabels) rawLabel.uppercase(Locale.US) else rawLabel,
                            color = Color.White.copy(alpha = (0.9f * btnAlpha).coerceIn(0.35f, 1f)),
                            fontSize = if (btn.isJoystick) 12.sp else 7.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Compact Snap / Guides / Undo / Redo toolbar directly under the canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val gridText = if (gridStepPercent <= 0f) {
                stringResource(R.string.touch_cfg_snap_off)
            } else {
                val formatted = if (gridStepPercent % 1f == 0f) gridStepPercent.toInt().toString() else gridStepPercent.toString()
                stringResource(R.string.touch_cfg_snap_step, formatted)
            }
            StudioMiniToggleChip(
                icon = Icons.Outlined.GridOn,
                label = "${stringResource(R.string.touch_cfg_snap_label)}: $gridText",
                active = gridStepPercent > 0f,
                tag = "touch_cfg_grid_snap_btn",
                onClick = onCycleGridStep
            )
            StudioMiniToggleChip(
                icon = Icons.Outlined.Straighten,
                label = stringResource(R.string.touch_cfg_guides_label),
                active = smartGuidesEnabled,
                tag = "touch_cfg_smart_guides_btn",
                onClick = onToggleSmartGuides
            )
            StudioMiniToggleChip(
                icon = Icons.AutoMirrored.Outlined.Undo,
                label = stringResource(R.string.touch_cfg_undo),
                active = false,
                enabled = canUndo,
                tag = "touch_cfg_undo_btn",
                onClick = onUndo
            )
            StudioMiniToggleChip(
                icon = Icons.AutoMirrored.Outlined.Redo,
                label = stringResource(R.string.touch_cfg_redo),
                active = false,
                enabled = canRedo,
                tag = "touch_cfg_redo_btn",
                onClick = onRedo
            )
        }

        val selected = buttons.firstOrNull { it.id == selectedButtonId }
        Text(
            text = if (selected != null) {
                stringResource(
                    R.string.touch_cfg_selected_hint,
                    "${selected.name} (${selected.xPercent.roundToInt()}%, ${selected.yPercent.roundToInt()}% · ${selected.widthDp}×${selected.heightDp}dp)"
                )
            } else {
                stringResource(R.string.touch_cfg_selected_none)
            },
            color = AmberUi.TextDim,
            fontSize = 11.sp,
            fontFamily = if (selected != null) FontFamily.Monospace else FontFamily.Default,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StudioMiniToggleChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    enabled: Boolean = true,
    tag: String,
    onClick: () -> Unit
) {
    val bg = when {
        !enabled -> AmberUi.Surface.copy(alpha = 0.45f)
        active -> AmberUi.Accent.copy(alpha = 0.24f)
        else -> AmberUi.Surface
    }
    val fg = when {
        !enabled -> AmberUi.TextDim.copy(alpha = 0.4f)
        active -> AmberUi.AccentSoft
        else -> AmberUi.TextDim
    }
    val edge = when {
        active && enabled -> AmberUi.AccentEdge.copy(alpha = 0.7f)
        else -> AmberUi.Border
    }
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(bg)
            .border(1.dp, edge, RoundedCornerShape(11.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
        Text(text = label, color = fg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun SelectedButtonResizeCard(
    button: CustomControlButton,
    allButtons: List<CustomControlButton>,
    snapEnabled: Boolean,
    smartGuidesEnabled: Boolean,
    onResizeStart: () -> Unit,
    onResizeCommit: (Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var liveW by remember(button.id, button.widthDp) { mutableFloatStateOf(button.widthDp.toFloat()) }
    var liveH by remember(button.id, button.heightDp) { mutableFloatStateOf(button.heightDp.toFloat()) }
    var matchedBadge by remember { mutableStateOf(false) }
    var resizePushedUndo by remember(button.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(AmberUi.SurfaceRaised)
            .border(1.dp, Color(0xFFFBBF24).copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = button.name,
                    color = AmberUi.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${liveW.roundToInt()}×${liveH.roundToInt()} dp",
                    color = AmberUi.AccentSoft,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                )
                if (matchedBadge) {
                    Text(
                        text = stringResource(R.string.touch_cfg_match_size_badge),
                        color = Color(0xFF0A0F17),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF38BDF8))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.common_cancel),
                    tint = AmberUi.TextDim,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Width slider with magnetic snap
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.touch_cfg_resize_width),
                color = AmberUi.TextDim,
                fontSize = 11.5.sp,
                modifier = Modifier.width(48.dp)
            )
            Slider(
                value = liveW.coerceIn(26f, 156f),
                onValueChange = { raw ->
                    if (!resizePushedUndo) {
                        onResizeStart()
                        resizePushedUndo = true
                    }
                    val snapped = TouchGridSnapEngine.snapSize(
                        rawWidthDp = raw,
                        rawHeightDp = if (button.isJoystick) raw else liveH,
                        resizingButtonId = button.id,
                        isJoystick = button.isJoystick,
                        allButtons = allButtons,
                        snapEnabled = snapEnabled,
                        smartGuidesEnabled = smartGuidesEnabled
                    )
                    if (snapped.matchedWidth && !matchedBadge) HapticHelper.triggerButton(context)
                    matchedBadge = snapped.matchedWidth || snapped.matchedHeight
                    liveW = snapped.widthDp.toFloat()
                    liveH = snapped.heightDp.toFloat()
                    onResizeCommit(snapped.widthDp, snapped.heightDp)
                },
                onValueChangeFinished = {
                    resizePushedUndo = false
                    matchedBadge = false
                },
                valueRange = 26f..156f,
                colors = SliderDefaults.colors(
                    thumbColor = Color(0xFFFBBF24),
                    activeTrackColor = AmberUi.Accent,
                    inactiveTrackColor = AmberUi.BorderStrong
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("touch_cfg_selected_width_slider")
            )
        }

        if (!button.isJoystick) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.touch_cfg_resize_height),
                    color = AmberUi.TextDim,
                    fontSize = 11.5.sp,
                    modifier = Modifier.width(48.dp)
                )
                Slider(
                    value = liveH.coerceIn(26f, 156f),
                    onValueChange = { raw ->
                        if (!resizePushedUndo) {
                            onResizeStart()
                            resizePushedUndo = true
                        }
                        val snapped = TouchGridSnapEngine.snapSize(
                            rawWidthDp = liveW,
                            rawHeightDp = raw,
                            resizingButtonId = button.id,
                            isJoystick = false,
                            allButtons = allButtons,
                            snapEnabled = snapEnabled,
                            smartGuidesEnabled = smartGuidesEnabled
                        )
                        if (snapped.matchedHeight && !matchedBadge) HapticHelper.triggerButton(context)
                        matchedBadge = snapped.matchedWidth || snapped.matchedHeight
                        liveW = snapped.widthDp.toFloat()
                        liveH = snapped.heightDp.toFloat()
                        onResizeCommit(snapped.widthDp, snapped.heightDp)
                    },
                    onValueChangeFinished = {
                        resizePushedUndo = false
                        matchedBadge = false
                    },
                    valueRange = 26f..156f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color(0xFFFBBF24),
                        activeTrackColor = AmberUi.Accent,
                        inactiveTrackColor = AmberUi.BorderStrong
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("touch_cfg_selected_height_slider")
                )
            }
        }
    }
}

@Composable
private fun TouchConfigTopBar(
    onNavigateBack: () -> Unit,
    onOpenGuiEditor: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(AmberUi.SurfaceRaised)
                .border(1.dp, AmberUi.Border, CircleShape)
                .testTag("touch_cfg_back_btn")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(android.R.string.cancel),
                tint = AmberUi.Text,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.touch_cfg_title),
                color = AmberUi.Text,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.touch_cfg_subtitle),
                color = AmberUi.TextDim,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        AmberPillButton(
            text = stringResource(R.string.touch_cfg_preview_open_editor),
            icon = Icons.Outlined.Edit,
            filled = true,
            onClick = onOpenGuiEditor,
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .testTag("touch_cfg_topbar_editor_btn")
        )
    }
}

@Composable
private fun TouchConfigTabRow(
    activeTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val tabs = listOf(
        Triple(0, stringResource(R.string.touch_cfg_tab_layout), Icons.Outlined.GridView),
        Triple(1, stringResource(R.string.touch_cfg_tab_appearance), Icons.Outlined.Opacity),
        Triple(2, stringResource(R.string.touch_cfg_tab_sensitivity), Icons.Outlined.Speed),
        Triple(3, stringResource(R.string.touch_cfg_tab_gameplay), Icons.Outlined.Gamepad)
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        tabs.forEach { (index, label, icon) ->
            val selected = activeTab == index
            val bg by animateColorAsState(if (selected) AmberUi.Accent else AmberUi.SurfaceRaised, tween(160), label = "tabBg")
            val borderColor by animateColorAsState(if (selected) AmberUi.AccentEdge else AmberUi.BorderStrong, tween(160), label = "tabBorder")
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bg)
                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
                    .clickable(role = Role.Tab) { onSelectTab(index) }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("touch_cfg_tab_$index"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = if (selected) Color.White else AmberUi.TextDim, modifier = Modifier.size(16.dp))
                Text(label, color = if (selected) Color.White else AmberUi.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun TouchConfigTabContent(
    activeTab: Int,
    settings: LauncherSettings,
    currentButtonCount: Int,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onApplyPreset: (TouchProfilePreset) -> Unit,
    onOpenGuiEditor: () -> Unit,
    onExportLayout: () -> Unit,
    onImportLayout: () -> Unit,
    onResetClick: () -> Unit
) {
    AnimatedContent(
        targetState = activeTab,
        transitionSpec = { fadeIn(tween(170)) togetherWith fadeOut(tween(120)) },
        label = "touchConfigTab"
    ) { tab ->
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (tab) {
                0 -> LayoutTabSection(
                    activePresetId = settings.activeTouchPresetId,
                    currentButtonCount = currentButtonCount,
                    onApplyPreset = onApplyPreset,
                    onOpenGuiEditor = onOpenGuiEditor,
                    onExportLayout = onExportLayout,
                    onImportLayout = onImportLayout,
                    onResetClick = onResetClick
                )
                1 -> AppearanceTabSection(settings = settings, onUpdateSettings = onUpdateSettings)
                2 -> SensitivityTabSection(settings = settings, onUpdateSettings = onUpdateSettings)
                else -> GameplayAndGyroTabSection(settings = settings, onUpdateSettings = onUpdateSettings)
            }
        }
    }
}

@Composable
private fun PreviewStatPill(text: String) {
    Text(
        text = text,
        color = AmberUi.AccentSoft,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .clip(CircleShape)
            .background(AmberUi.Accent.copy(alpha = 0.16f))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        maxLines = 1
    )
}

@Composable
private fun CameraSensitivityTestPad(sensitivityPercent: Int) {
    var crosshairOffsetX by remember { mutableFloatStateOf(0f) }
    var crosshairOffsetY by remember { mutableFloatStateOf(0f) }
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(AmberUi.SurfaceRaised)
            .border(1.dp, AmberUi.BorderStrong, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.MyLocation, contentDescription = null, tint = AmberUi.AccentSoft, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.touch_cfg_test_pad_title), color = AmberUi.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.touch_cfg_test_pad_readout, crosshairOffsetX, crosshairOffsetY),
                    color = AmberUi.TextDim,
                    fontSize = 10.5.sp,
                    fontFamily = FontFamily.Monospace
                )
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
                        .clickable { crosshairOffsetX = 0f; crosshairOffsetY = 0f }
                        .padding(horizontal = 6.dp)
                        .testTag("touch_cfg_test_pad_reset"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(stringResource(R.string.touch_cfg_test_pad_reset), color = AmberUi.AccentSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        val gain = (sensitivityPercent / 100f).coerceIn(0.5f, 3.0f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0A1019))
                .border(1.dp, AmberUi.Border, RoundedCornerShape(14.dp))
                .pointerInput(gain) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val maxX = size.width * 0.44f
                        val maxY = size.height * 0.42f
                        crosshairOffsetX = (crosshairOffsetX + dragAmount.x * gain).coerceIn(-maxX, maxX)
                        crosshairOffsetY = (crosshairOffsetY + dragAmount.y * gain).coerceIn(-maxY, maxY)
                    }
                }
                .testTag("touch_cfg_test_pad_surface")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val target = Offset(
                    (center.x + crosshairOffsetX).coerceIn(12f, size.width - 12f),
                    (center.y + crosshairOffsetY).coerceIn(12f, size.height - 12f)
                )
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, center.y), Offset(size.width, center.y), strokeWidth = 1f)
                drawLine(Color.White.copy(alpha = 0.08f), Offset(center.x, 0f), Offset(center.x, size.height), strokeWidth = 1f)
                drawLine(AmberUi.AccentSoft.copy(alpha = 0.45f), center, target, strokeWidth = 1.6.dp.toPx())
                drawCircle(AmberUi.Accent.copy(alpha = 0.25f), 16.dp.toPx(), target)
                drawCircle(AmberUi.AccentSoft, 6.dp.toPx(), target)
            }
            Text(
                text = stringResource(R.string.touch_cfg_preview_drag_hint, sensitivityPercent),
                color = AmberUi.TextDim.copy(alpha = 0.85f),
                fontSize = 10.5.sp,
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun SavedLiveHintBanner() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AmberUi.Accent.copy(alpha = 0.12f))
            .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = AmberUi.AccentSoft, modifier = Modifier.size(16.dp))
        Text(stringResource(R.string.touch_cfg_saved_live), color = AmberUi.Text, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LayoutTabSection(
    activePresetId: String,
    currentButtonCount: Int,
    onApplyPreset: (TouchProfilePreset) -> Unit,
    onOpenGuiEditor: () -> Unit,
    onExportLayout: () -> Unit,
    onImportLayout: () -> Unit,
    onResetClick: () -> Unit
) {
    TouchConfigSectionCard(
        title = stringResource(R.string.touch_cfg_layout_tools_header),
        desc = stringResource(R.string.touch_cfg_preview_badge_buttons, currentButtonCount)
    ) {
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LayoutToolChip(stringResource(R.string.touch_cfg_action_visual_editor), Icons.Outlined.Edit, "touch_cfg_tool_editor", primary = true, onClick = onOpenGuiEditor)
            LayoutToolChip(stringResource(R.string.touch_cfg_action_export), Icons.Outlined.FileUpload, "touch_cfg_tool_export", onClick = onExportLayout)
            LayoutToolChip(stringResource(R.string.touch_cfg_action_import), Icons.Outlined.FileDownload, "touch_cfg_tool_import", onClick = onImportLayout)
            LayoutToolChip(stringResource(R.string.touch_cfg_action_reset), Icons.Outlined.DeleteOutline, "touch_cfg_tool_reset", danger = true, onClick = onResetClick)
        }
    }

    TouchConfigSectionCard(
        title = stringResource(R.string.touch_cfg_presets_header),
        desc = stringResource(R.string.touch_cfg_presets_desc)
    ) {
        TouchPresetSelectorRows(
            activePresetId = activePresetId,
            onSelectPreset = onApplyPreset
        )
    }
}

@Composable
private fun LayoutToolChip(
    label: String,
    icon: ImageVector,
    tag: String,
    primary: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val bg = when {
        primary -> AmberUi.Accent
        danger -> AmberUi.Danger.copy(alpha = 0.14f)
        else -> AmberUi.Surface
    }
    val fg = when {
        primary -> Color.White
        danger -> AmberUi.Danger
        else -> AmberUi.Text
    }
    val edge = when {
        primary -> AmberUi.AccentEdge
        danger -> AmberUi.Danger.copy(alpha = 0.45f)
        else -> AmberUi.BorderStrong
    }
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(1.dp, edge, RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
        Text(label, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun AppearanceTabSection(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    TouchConfigSectionCard(
        title = stringResource(R.string.touch_cfg_tab_appearance),
        desc = stringResource(R.string.touch_cfg_opacity_desc)
    ) {
        TouchConfigSliderBlock(
            title = stringResource(R.string.touch_cfg_opacity_title),
            desc = stringResource(R.string.touch_cfg_opacity_desc),
            valueText = "${settings.controlButtonOpacityPercent}%",
            value = settings.controlButtonOpacityPercent.toFloat(),
            valueRange = 10f..100f,
            steps = 17,
            quickValues = listOf(35 to "35%", 60 to "60%", 80 to "80%", 100 to "100%"),
            selectedValue = settings.controlButtonOpacityPercent,
            tag = "touch_cfg_opacity_slider",
            onValueChange = { raw -> onUpdateSettings { it.copy(controlButtonOpacityPercent = ((raw / 5f).roundToInt() * 5).coerceIn(10, 100)) } },
            onQuickSelect = { preset -> onUpdateSettings { it.copy(controlButtonOpacityPercent = preset) } }
        )
        TouchConfigDivider()
        TouchConfigSliderBlock(
            title = stringResource(R.string.touch_cfg_scale_title),
            desc = stringResource(R.string.touch_cfg_scale_desc),
            valueText = "${settings.controlButtonWidthPercent}%",
            value = settings.controlButtonWidthPercent.toFloat(),
            valueRange = 50f..200f,
            steps = 29,
            quickValues = listOf(75 to "75%", 100 to "100%", 125 to "125%", 150 to "150%"),
            selectedValue = settings.controlButtonWidthPercent,
            tag = "touch_cfg_scale_slider",
            onValueChange = { raw -> onUpdateSettings { it.copy(controlButtonWidthPercent = ((raw / 5f).roundToInt() * 5).coerceIn(50, 200)) } },
            onQuickSelect = { preset -> onUpdateSettings { it.copy(controlButtonWidthPercent = preset) } }
        )
        TouchConfigDivider()
        TouchConfigSliderBlock(
            title = stringResource(R.string.touch_cfg_mouse_size_title),
            desc = stringResource(R.string.touch_cfg_mouse_size_desc),
            valueText = "${settings.virtualMouseSizePercent}%",
            value = settings.virtualMouseSizePercent.toFloat(),
            valueRange = 50f..200f,
            steps = 29,
            quickValues = listOf(75 to "75%", 100 to "100%", 125 to "125%", 150 to "150%"),
            selectedValue = settings.virtualMouseSizePercent,
            tag = "touch_cfg_cursor_size_slider",
            onValueChange = { raw -> onUpdateSettings { it.copy(virtualMouseSizePercent = ((raw / 5f).roundToInt() * 5).coerceIn(50, 200)) } },
            onQuickSelect = { preset -> onUpdateSettings { it.copy(virtualMouseSizePercent = preset) } }
        )
        TouchConfigDivider()
        TouchConfigToggleRow(
            title = stringResource(R.string.touch_cfg_uppercase_title),
            desc = stringResource(R.string.touch_cfg_uppercase_desc),
            checked = settings.uppercaseButtonLabels,
            tag = "touch_cfg_uppercase_toggle",
            onCheckedChange = { checked -> onUpdateSettings { it.copy(uppercaseButtonLabels = checked) } }
        )
    }
}

@Composable
private fun SensitivityTabSection(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    TouchConfigSectionCard(
        title = stringResource(R.string.touch_cfg_tab_sensitivity),
        desc = stringResource(R.string.touch_cfg_camera_sens_desc)
    ) {
        TouchConfigSliderBlock(
            title = stringResource(R.string.touch_cfg_camera_sens_title),
            desc = stringResource(R.string.touch_cfg_camera_sens_desc),
            valueText = "${settings.captureSensitivity}%",
            value = settings.captureSensitivity.toFloat(),
            valueRange = 50f..300f,
            steps = 49,
            quickValues = listOf(75 to "75%", 125 to "125%", 175 to "175%", 250 to "250%"),
            selectedValue = settings.captureSensitivity,
            tag = "touch_cfg_camera_sens_slider",
            onValueChange = { raw -> onUpdateSettings { it.copy(captureSensitivity = ((raw / 5f).roundToInt() * 5).coerceIn(50, 300)) } },
            onQuickSelect = { preset -> onUpdateSettings { it.copy(captureSensitivity = preset) } }
        )
        TouchConfigDivider()
        TouchConfigSliderBlock(
            title = stringResource(R.string.touch_cfg_cursor_sens_title),
            desc = stringResource(R.string.touch_cfg_cursor_sens_desc),
            valueText = "${settings.cursorSensitivity}%",
            value = settings.cursorSensitivity.toFloat(),
            valueRange = 50f..300f,
            steps = 49,
            quickValues = listOf(75 to "75%", 100 to "100%", 150 to "150%", 200 to "200%"),
            selectedValue = settings.cursorSensitivity,
            tag = "touch_cfg_cursor_sens_slider",
            onValueChange = { raw -> onUpdateSettings { it.copy(cursorSensitivity = ((raw / 5f).roundToInt() * 5).coerceIn(50, 300)) } },
            onQuickSelect = { preset -> onUpdateSettings { it.copy(cursorSensitivity = preset) } }
        )
        TouchConfigDivider()
        TouchConfigSliderBlock(
            title = stringResource(R.string.touch_cfg_deadzone_title),
            desc = stringResource(R.string.touch_cfg_deadzone_desc),
            valueText = "${settings.controllerDeadzonePercent}%",
            value = settings.controllerDeadzonePercent.toFloat(),
            valueRange = 50f..200f,
            steps = 29,
            quickValues = listOf(70 to "70%", 100 to "100%", 130 to "130%", 160 to "160%"),
            selectedValue = settings.controllerDeadzonePercent,
            tag = "touch_cfg_deadzone_slider",
            onValueChange = { raw -> onUpdateSettings { it.copy(controllerDeadzonePercent = ((raw / 5f).roundToInt() * 5).coerceIn(50, 200)) } },
            onQuickSelect = { preset -> onUpdateSettings { it.copy(controllerDeadzonePercent = preset) } }
        )
        TouchConfigDivider()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.touch_cfg_mouse_mode_title), color = AmberUi.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(stringResource(R.string.touch_cfg_mouse_mode_desc), color = AmberUi.TextDim, fontSize = 11.sp)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "SLIDE" to stringResource(R.string.touch_cfg_mouse_mode_slide),
                    "CLICK" to stringResource(R.string.touch_cfg_mouse_mode_click)
                ).forEach { (modeId, label) ->
                    val selected = settings.mouseControlMode.equals(modeId, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AmberUi.Accent else AmberUi.Surface)
                            .border(1.dp, if (selected) AmberUi.AccentEdge else AmberUi.BorderStrong, RoundedCornerShape(12.dp))
                            .clickable { onUpdateSettings { it.copy(mouseControlMode = modeId) } }
                            .testTag("touch_cfg_mouse_mode_${modeId.lowercase(Locale.US)}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (selected) Color.White else AmberUi.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        TouchConfigDivider()
        TouchConfigSliderBlock(
            title = stringResource(R.string.touch_cfg_long_press_title),
            desc = stringResource(R.string.touch_cfg_long_press_desc),
            valueText = stringResource(R.string.touch_cfg_ms_unit, settings.longPressDelayMs),
            value = settings.longPressDelayMs.toFloat(),
            valueRange = 100f..1000f,
            steps = 17,
            quickValues = listOf(200 to "200ms", 300 to "300ms", 450 to "450ms", 600 to "600ms"),
            selectedValue = settings.longPressDelayMs,
            tag = "touch_cfg_long_press_slider",
            onValueChange = { raw -> onUpdateSettings { it.copy(longPressDelayMs = ((raw / 50f).roundToInt() * 50).coerceIn(100, 1000)) } },
            onQuickSelect = { preset -> onUpdateSettings { it.copy(longPressDelayMs = preset) } }
        )
    }
}

@Composable
private fun GameplayAndGyroTabSection(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    TouchConfigSectionCard(title = stringResource(R.string.touch_cfg_tab_gameplay), desc = null) {
        TouchConfigToggleRow(stringResource(R.string.touch_cfg_btn_look_drag_title), stringResource(R.string.touch_cfg_btn_look_drag_desc), settings.buttonLookDrag, "touch_cfg_toggle_btn_look_drag") { v -> onUpdateSettings { it.copy(buttonLookDrag = v) } }
        TouchConfigDivider()
        TouchConfigToggleRow(stringResource(R.string.touch_cfg_touch_attack_title), stringResource(R.string.touch_cfg_touch_attack_desc), settings.touchAttackEnabled, "touch_cfg_toggle_touch_attack") { v -> onUpdateSettings { it.copy(touchAttackEnabled = v) } }
        TouchConfigDivider()
        TouchConfigToggleRow(stringResource(R.string.touch_cfg_hotbar_touch_title), stringResource(R.string.touch_cfg_hotbar_touch_desc), settings.hotbarTouchEnabled, "touch_cfg_toggle_hotbar_touch") { v -> onUpdateSettings { it.copy(hotbarTouchEnabled = v) } }
        TouchConfigDivider()
        TouchConfigToggleRow(stringResource(R.string.touch_cfg_hide_mouse_click_title), stringResource(R.string.touch_cfg_hide_mouse_click_desc), settings.hideMouseInClickMode, "touch_cfg_toggle_hide_mouse_click") { v -> onUpdateSettings { it.copy(hideMouseInClickMode = v) } }
        TouchConfigDivider()
        TouchConfigToggleRow(stringResource(R.string.touch_cfg_disable_double_offhand_title), stringResource(R.string.touch_cfg_disable_double_offhand_desc), settings.disableDoubleTapOffhand, "touch_cfg_toggle_disable_double_offhand") { v -> onUpdateSettings { it.copy(disableDoubleTapOffhand = v) } }
    }

    TouchConfigSectionCard(title = stringResource(R.string.touch_cfg_gyro_header), desc = null, icon = Icons.Outlined.ScreenRotation) {
        TouchConfigToggleRow(stringResource(R.string.touch_cfg_gyro_enable_title), stringResource(R.string.touch_cfg_gyro_enable_desc), settings.gyroEnabled, "touch_cfg_toggle_gyro") { v -> onUpdateSettings { it.copy(gyroEnabled = v) } }
        AnimatedVisibility(
            visible = settings.gyroEnabled,
            enter = expandVertically(tween(180)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(140))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TouchConfigDivider()
                TouchConfigSliderBlock(
                    title = stringResource(R.string.touch_cfg_gyro_sens_title), desc = null,
                    valueText = "${settings.gyroSensitivityPercent}%",
                    value = settings.gyroSensitivityPercent.toFloat(), valueRange = 20f..300f, steps = 27,
                    quickValues = listOf(60 to "60%", 100 to "100%", 160 to "160%", 220 to "220%"),
                    selectedValue = settings.gyroSensitivityPercent, tag = "touch_cfg_gyro_sens_slider",
                    onValueChange = { raw -> onUpdateSettings { it.copy(gyroSensitivityPercent = ((raw / 10f).roundToInt() * 10).coerceIn(20, 300)) } },
                    onQuickSelect = { preset -> onUpdateSettings { it.copy(gyroSensitivityPercent = preset) } }
                )
                TouchConfigDivider()
                TouchConfigSliderBlock(
                    title = stringResource(R.string.touch_cfg_gyro_smoothing_title), desc = null,
                    valueText = "${settings.gyroSmoothingPercent}%",
                    value = settings.gyroSmoothingPercent.toFloat(), valueRange = 0f..100f, steps = 19,
                    quickValues = listOf(0 to "0%", 25 to "25%", 50 to "50%", 80 to "80%"),
                    selectedValue = settings.gyroSmoothingPercent, tag = "touch_cfg_gyro_smooth_slider",
                    onValueChange = { raw -> onUpdateSettings { it.copy(gyroSmoothingPercent = ((raw / 5f).roundToInt() * 5).coerceIn(0, 100)) } },
                    onQuickSelect = { preset -> onUpdateSettings { it.copy(gyroSmoothingPercent = preset) } }
                )
                TouchConfigDivider()
                TouchConfigToggleRow(stringResource(R.string.touch_cfg_gyro_invert_title), stringResource(R.string.touch_cfg_gyro_invert_desc), settings.gyroInvertY, "touch_cfg_toggle_gyro_invert") { v -> onUpdateSettings { it.copy(gyroInvertY = v) } }
            }
        }
    }

    TouchConfigSectionCard(title = stringResource(R.string.touch_cfg_haptic_header), desc = null, icon = Icons.Outlined.Vibration) {
        TouchConfigToggleRow(stringResource(R.string.touch_cfg_haptic_enable_title), stringResource(R.string.touch_cfg_haptic_enable_desc), settings.hapticEnabled, "touch_cfg_toggle_haptic") { v -> onUpdateSettings { it.copy(hapticEnabled = v) } }
        val currentStrength = (settings.hapticStrength ?: 60).coerceIn(0, 100)
        AnimatedVisibility(
            visible = settings.hapticEnabled,
            enter = expandVertically(tween(180)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(140))
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TouchConfigDivider()
                TouchConfigSliderBlock(
                    title = stringResource(R.string.touch_cfg_haptic_strength_title), desc = null,
                    valueText = "$currentStrength%",
                    value = currentStrength.toFloat(), valueRange = 0f..100f, steps = 19,
                    quickValues = listOf(25 to "25%", 50 to "50%", 75 to "75%", 100 to "100%"),
                    selectedValue = currentStrength, tag = "touch_cfg_haptic_strength_slider",
                    onValueChange = { raw -> onUpdateSettings { it.copy(hapticStrength = ((raw / 5f).roundToInt() * 5).coerceIn(0, 100)) } },
                    onQuickSelect = { preset -> onUpdateSettings { it.copy(hapticStrength = preset) } }
                )
            }
        }
    }
}

@Composable
private fun TouchConfigSectionCard(
    title: String,
    desc: String?,
    icon: ImageVector? = null,
    content: @Composable () -> Unit
) {
    val cardShape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(AmberUi.SurfaceRaised)
            .border(1.dp, AmberUi.BorderStrong, cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = AmberUi.AccentSoft, modifier = Modifier.size(16.dp))
                }
                Text(title, color = AmberUi.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
            if (!desc.isNullOrBlank()) {
                Text(desc, color = AmberUi.TextDim, fontSize = 11.5.sp, lineHeight = 15.sp)
            }
        }
        content()
    }
}

@Composable
private fun TouchConfigSliderBlock(
    title: String,
    desc: String?,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    quickValues: List<Pair<Int, String>>,
    selectedValue: Int,
    tag: String,
    onValueChange: (Float) -> Unit,
    onQuickSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = AmberUi.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                if (!desc.isNullOrBlank()) {
                    Text(desc, color = AmberUi.TextDim, fontSize = 11.sp, lineHeight = 14.sp)
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = valueText,
                color = AmberUi.AccentSoft,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmberUi.Accent.copy(alpha = 0.16f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = AmberUi.AccentSoft,
                activeTrackColor = AmberUi.Accent,
                inactiveTrackColor = AmberUi.BorderStrong
            ),
            modifier = Modifier.fillMaxWidth().testTag(tag)
        )
        Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            quickValues.forEach { (preset, label) ->
                val isPicked = selectedValue == preset
                Box(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp, minWidth = 54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isPicked) AmberUi.Accent.copy(alpha = 0.22f) else AmberUi.Surface)
                        .border(1.dp, if (isPicked) AmberUi.AccentEdge else AmberUi.Border, RoundedCornerShape(10.dp))
                        .clickable { onQuickSelect(preset) }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, color = if (isPicked) AmberUi.AccentSoft else AmberUi.TextDim, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun TouchConfigToggleRow(
    title: String,
    desc: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 2.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = AmberUi.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(desc, color = AmberUi.TextDim, fontSize = 11.sp, lineHeight = 14.5.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = AmberUi.Accent,
                uncheckedThumbColor = AmberUi.TextDim,
                uncheckedTrackColor = AmberUi.Surface
            )
        )
    }
}

@Composable
private fun TouchConfigDivider() {
    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(AmberUi.Border.copy(alpha = 0.7f)))
}

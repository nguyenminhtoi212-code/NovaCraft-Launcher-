package com.aistudio.novacraft.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.utils.HapticHelper
import com.aistudio.novacraft.launcher.ui.screens.AmberPillButton
import com.aistudio.novacraft.launcher.ui.theme.AmberSurfaceTheme
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import kotlin.math.roundToInt

/**
 * Circular surface theme color swatches matching the Settings -> Appearance -> Colors & Style layout:
 * Black, Gray, Navy, Green, Purple, plus a rainbow "+" button for picking a custom surface tint.
 */
@Composable
fun SurfaceThemeSwatchesRow(
    selectedId: String,
    customColorHex: Int,
    onSelectPreset: (AmberSurfaceTheme) -> Unit,
    onOpenCustomPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentTheme = AmberSurfaceTheme.fromId(selectedId)
    val rainbowBrush = remember {
        Brush.sweepGradient(
            listOf(
                Color(0xFFFF3B30),
                Color(0xFFFFCC00),
                Color(0xFF34C759),
                Color(0xFF00C7BE),
                Color(0xFF007AFF),
                Color(0xFFAF52DE),
                Color(0xFFFF2D55),
                Color(0xFFFF3B30)
            )
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AmberSurfaceTheme.PRESETS.forEach { preset ->
                val picked = currentTheme == preset
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            HapticHelper.triggerButton(context)
                            onSelectPreset(preset)
                        }
                        .testTag("surface_swatch_${preset.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(preset.swatch, CircleShape)
                            .border(
                                width = if (picked) 2.5.dp else 1.dp,
                                color = if (picked) Color.White else AmberUi.BorderStrong,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (picked) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = stringResource(preset.labelRes),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Custom rainbow "+" swatch
            val customPicked = currentTheme == AmberSurfaceTheme.CUSTOM
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        HapticHelper.triggerButton(context)
                        onOpenCustomPicker()
                    }
                    .testTag("surface_swatch_custom"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(rainbowBrush, CircleShape)
                        .border(
                            width = if (customPicked) 2.5.dp else 1.dp,
                            color = if (customPicked) Color.White else AmberUi.BorderStrong,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.surface_color_custom),
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        val labelText = if (currentTheme == AmberSurfaceTheme.CUSTOM) {
            val hex = String.format("#%06X", customColorHex and 0xFFFFFF)
            "${stringResource(R.string.surface_color_custom)} ($hex)"
        } else {
            stringResource(currentTheme.labelRes)
        }
        Text(
            text = labelText,
            color = AmberUi.TextDim,
            fontSize = 12.sp,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/**
 * Simple HSV picker dialog for selecting a custom dark/tinted interface surface color.
 */
@Composable
fun CustomSurfaceColorDialog(
    initialColorHex: Int,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHsv = remember(initialColorHex) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(initialColorHex, arr)
        arr
    }
    var hue by remember(initialColorHex) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initialColorHex) { mutableFloatStateOf(initialHsv[1].coerceIn(0f, 1f)) }
    var value by remember(initialColorHex) { mutableFloatStateOf(initialHsv[2].coerceIn(0.06f, 0.72f)) }

    val previewColor = remember(hue, sat, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    val hexText = remember(previewColor) {
        String.format("#%06X", previewColor.toArgb() and 0xFFFFFF)
    }
    val hueBrush = remember {
        Brush.horizontalGradient(
            listOf(
                Color(0xFFFF0000),
                Color(0xFFFFFF00),
                Color(0xFF00FF00),
                Color(0xFF00FFFF),
                Color(0xFF0000FF),
                Color(0xFFFF00FF),
                Color(0xFFFF0000)
            )
        )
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.surface_picker_title),
                    color = AmberUi.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.common_cancel),
                        tint = AmberUi.Text
                    )
                }
            }

            // Live preview card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(previewColor.copy(alpha = 0.92f))
                    .border(1.5.dp, AmberUi.BorderStrong, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(previewColor, CircleShape)
                        .border(1.dp, Color.White, CircleShape)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.surface_picker_preview),
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = hexText,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 12.sp
                    )
                }
            }

            // Hue slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.surface_picker_hue), color = AmberUi.Text, fontSize = 13.sp)
                    Text("${hue.roundToInt()}°", color = AmberUi.TextDim, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(hueBrush, CircleShape)
                )
                Slider(
                    value = hue,
                    onValueChange = { hue = it.coerceIn(0f, 360f) },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier.testTag("surface_picker_hue_slider")
                )
            }

            // Saturation slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.surface_picker_sat), color = AmberUi.Text, fontSize = 13.sp)
                    Text("${(sat * 100f).roundToInt()}%", color = AmberUi.TextDim, fontSize = 12.sp)
                }
                Slider(
                    value = sat,
                    onValueChange = { sat = it.coerceIn(0f, 1f) },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = AmberUi.AccentSoft,
                        activeTrackColor = AmberUi.Accent,
                        inactiveTrackColor = AmberUi.BorderStrong
                    ),
                    modifier = Modifier.testTag("surface_picker_sat_slider")
                )
            }

            // Brightness slider (capped to keep white text readable)
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.surface_picker_val), color = AmberUi.Text, fontSize = 13.sp)
                    Text("${(value * 100f).roundToInt()}%", color = AmberUi.TextDim, fontSize = 12.sp)
                }
                Slider(
                    value = value,
                    onValueChange = { value = it.coerceIn(0.06f, 0.72f) },
                    valueRange = 0.06f..0.72f,
                    colors = SliderDefaults.colors(
                        thumbColor = AmberUi.AccentSoft,
                        activeTrackColor = AmberUi.Accent,
                        inactiveTrackColor = AmberUi.BorderStrong
                    ),
                    modifier = Modifier.testTag("surface_picker_val_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                AmberPillButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = onDismiss,
                    filled = false
                )
                AmberPillButton(
                    text = stringResource(R.string.surface_picker_apply),
                    onClick = { onApply(previewColor.toArgb()) },
                    filled = true,
                    modifier = Modifier.testTag("surface_picker_apply_button")
                )
            }
        }
    }
}

private val QUICK_ACCENT_SWATCHES = listOf(
    0xFF0891B2.toInt(), // Nova Cyan
    0xFF3B82F6.toInt(), // Electric Blue
    0xFF10B981.toInt(), // Emerald
    0xFF84CC16.toInt(), // Lime Neon
    0xFFF59E0B.toInt(), // Solar Gold
    0xFFF97316.toInt(), // Blaze Orange
    0xFFE11D48.toInt(), // Crimson Rose
    0xFFA855F7.toInt()  // Violet Pulse
)

/**
 * Interactive HSV + Hex + Quick Swatch picker dialog for choosing a custom launcher accent color.
 */
@Composable
fun CustomAccentColorDialog(
    initialColorHex: Int,
    onApply: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val initialHsv = remember(initialColorHex) {
        val arr = FloatArray(3)
        android.graphics.Color.colorToHSV(initialColorHex, arr)
        arr
    }
    var hue by remember(initialColorHex) { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember(initialColorHex) { mutableFloatStateOf(initialHsv[1].coerceIn(0.08f, 1f)) }
    var value by remember(initialColorHex) { mutableFloatStateOf(initialHsv[2].coerceIn(0.32f, 1f)) }
    var hexInput by remember(initialColorHex) {
        mutableStateOf(String.format("#%06X", initialColorHex and 0xFFFFFF))
    }

    val previewColor = remember(hue, sat, value) {
        Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }
    val hexFormatted = remember(previewColor) {
        String.format("#%06X", previewColor.toArgb() and 0xFFFFFF)
    }
    val onPreviewColor = remember(previewColor) {
        val r = previewColor.red
        val g = previewColor.green
        val b = previewColor.blue
        val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
        if (lum > 0.56f) Color(0xFF0F172A) else Color.White
    }
    val hueBrush = remember {
        Brush.horizontalGradient(
            listOf(
                Color(0xFFFF0000),
                Color(0xFFFFFF00),
                Color(0xFF00FF00),
                Color(0xFF00FFFF),
                Color(0xFF0000FF),
                Color(0xFFFF00FF),
                Color(0xFFFF0000)
            )
        )
    }

    fun applyHex(hex: Int) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(hex, hsv)
        hue = hsv[0]
        sat = hsv[1].coerceIn(0.08f, 1f)
        value = hsv[2].coerceIn(0.32f, 1f)
        hexInput = String.format("#%06X", hex and 0xFFFFFF)
    }

    NuxDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.accent_picker_title),
                    color = AmberUi.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.common_cancel),
                        tint = AmberUi.Text
                    )
                }
            }

            // Live button & badge preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AmberUi.SurfaceRaised)
                    .border(1.dp, previewColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(previewColor)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.accent_picker_preview),
                        color = onPreviewColor,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hexFormatted,
                        color = AmberUi.Text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    androidx.compose.foundation.text.BasicTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            val clean = raw.uppercase().filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }.take(7)
                            hexInput = clean
                            val digits = clean.removePrefix("#")
                            if (digits.length == 6) {
                                runCatching { android.graphics.Color.parseColor("#$digits") }.getOrNull()?.let { parsed ->
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(parsed, hsv)
                                    hue = hsv[0]
                                    sat = hsv[1].coerceIn(0.08f, 1f)
                                    value = hsv[2].coerceIn(0.32f, 1f)
                                }
                            }
                        },
                        singleLine = true,
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(previewColor),
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = AmberUi.AccentSoft,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        decorationBox = { inner ->
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AmberUi.ObsidianSlate)
                                    .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                if (hexInput.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.accent_picker_hex_hint),
                                        color = AmberUi.TextDim,
                                        fontSize = 12.sp
                                    )
                                }
                                inner()
                            }
                        },
                        modifier = Modifier.testTag("accent_picker_hex_input")
                    )
                }
            }

            // Quick swatches
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(R.string.accent_picker_quick),
                    color = AmberUi.TextDim,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_ACCENT_SWATCHES.forEach { swatchHex ->
                        val sw = Color(swatchHex)
                        val selected = (previewColor.toArgb() and 0xFFFFFF) == (swatchHex and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(sw, CircleShape)
                                .border(
                                    if (selected) 2.5.dp else 1.dp,
                                    if (selected) AmberUi.Text else AmberUi.BorderStrong,
                                    CircleShape
                                )
                                .clickable { applyHex(swatchHex) }
                        )
                    }
                }
            }

            // Hue slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.surface_picker_hue), color = AmberUi.Text, fontSize = 12.5.sp)
                    Text("${hue.roundToInt()}°", color = AmberUi.TextDim, fontSize = 12.sp)
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(hueBrush, CircleShape)
                )
                Slider(
                    value = hue,
                    onValueChange = {
                        hue = it.coerceIn(0f, 360f)
                        hexInput = String.format("#%06X", android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)) and 0xFFFFFF)
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.Transparent,
                        inactiveTrackColor = Color.Transparent
                    ),
                    modifier = Modifier.testTag("accent_picker_hue_slider")
                )
            }

            // Saturation slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.surface_picker_sat), color = AmberUi.Text, fontSize = 12.5.sp)
                    Text("${(sat * 100f).roundToInt()}%", color = AmberUi.TextDim, fontSize = 12.sp)
                }
                Slider(
                    value = sat,
                    onValueChange = {
                        sat = it.coerceIn(0.08f, 1f)
                        hexInput = String.format("#%06X", android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)) and 0xFFFFFF)
                    },
                    valueRange = 0.08f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = previewColor,
                        activeTrackColor = previewColor,
                        inactiveTrackColor = AmberUi.BorderStrong
                    ),
                    modifier = Modifier.testTag("accent_picker_sat_slider")
                )
            }

            // Brightness slider
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.surface_picker_val), color = AmberUi.Text, fontSize = 12.5.sp)
                    Text("${(value * 100f).roundToInt()}%", color = AmberUi.TextDim, fontSize = 12.sp)
                }
                Slider(
                    value = value,
                    onValueChange = {
                        value = it.coerceIn(0.32f, 1f)
                        hexInput = String.format("#%06X", android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)) and 0xFFFFFF)
                    },
                    valueRange = 0.32f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = previewColor,
                        activeTrackColor = previewColor,
                        inactiveTrackColor = AmberUi.BorderStrong
                    ),
                    modifier = Modifier.testTag("accent_picker_val_slider")
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                AmberPillButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = onDismiss,
                    filled = false
                )
                AmberPillButton(
                    text = stringResource(R.string.surface_picker_apply),
                    onClick = { onApply(previewColor.toArgb()) },
                    filled = true,
                    modifier = Modifier.testTag("accent_picker_apply_button")
                )
            }
        }
    }
}


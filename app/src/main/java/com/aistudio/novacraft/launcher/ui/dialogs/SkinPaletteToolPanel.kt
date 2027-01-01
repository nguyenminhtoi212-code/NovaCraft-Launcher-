package com.aistudio.novacraft.launcher.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.SkinLayerTarget
import com.aistudio.novacraft.launcher.core.account.SkinPaletteConfig
import com.aistudio.novacraft.launcher.core.account.SkinPaletteEngine
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import kotlin.math.roundToInt

@Composable
fun SkinPaletteToolPanel(
    config: SkinPaletteConfig,
    onConfigChange: (SkinPaletteConfig) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedLayer by remember { mutableStateOf(SkinLayerTarget.ALL) }
    val activeTint = config.tintFor(selectedLayer)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AmberUi.Surface)
            .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
            .padding(10.dp)
            .testTag("skin_palette_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Palette,
                    contentDescription = null,
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.skin_palette_title),
                    color = AmberUi.Text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (config.hasEdits) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AmberUi.Accent.copy(alpha = 0.24f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.skin_palette_edited_badge),
                            color = AmberUi.AccentSoft,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }

            if (activeTint.isModified || config.hasEdits) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (activeTint.isModified) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AmberUi.SurfaceRaised)
                                .border(1.dp, AmberUi.Border, RoundedCornerShape(8.dp))
                                .clickable { onConfigChange(config.resetLayer(selectedLayer)) }
                                .defaultMinSize(minHeight = 32.dp)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("skin_palette_reset_layer_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.skin_palette_reset_layer),
                                color = AmberUi.TextDim,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    if (config.hasEdits) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(AmberUi.Danger.copy(alpha = 0.16f))
                                .border(1.dp, AmberUi.Danger.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                                .clickable { onConfigChange(config.resetAll()) }
                                .defaultMinSize(minHeight = 32.dp)
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                                .testTag("skin_palette_reset_all_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Refresh,
                                    contentDescription = stringResource(R.string.skin_palette_reset_all),
                                    tint = AmberUi.Danger,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.skin_palette_reset_all),
                                    color = AmberUi.Danger,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Layer selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            listOf(
                SkinLayerTarget.ALL to R.string.skin_palette_layer_all,
                SkinLayerTarget.HEAD to R.string.skin_palette_layer_head,
                SkinLayerTarget.TORSO to R.string.skin_palette_layer_torso,
                SkinLayerTarget.ARMS to R.string.skin_palette_layer_arms,
                SkinLayerTarget.LEGS to R.string.skin_palette_layer_legs,
                SkinLayerTarget.OUTER to R.string.skin_palette_layer_outer
            ).forEach { (layer, labelRes) ->
                val isSelected = selectedLayer == layer
                val layerTint = config.tintFor(layer)
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 32.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) AmberUi.Accent.copy(alpha = 0.26f) else AmberUi.SurfaceRaised
                        )
                        .border(
                            1.dp,
                            if (isSelected) AmberUi.AccentEdge else AmberUi.Border,
                            CircleShape
                        )
                        .clickable { selectedLayer = layer }
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                        .testTag("skin_palette_layer_${layer.name.lowercase()}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (layerTint.isModified) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(layerTint.colorArgb?.let { Color(it) } ?: NuxColors.SageGreen)
                        )
                    }
                    Text(
                        text = stringResource(labelRes),
                        color = if (isSelected) AmberUi.Text else AmberUi.TextDim,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        // Swatch color picker row (uniform centered circles inside clean tap cells)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Clear color / original swatch
            val clearSelected = activeTint.colorArgb == null
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable {
                        onConfigChange(
                            config.withLayerTint(
                                selectedLayer,
                                activeTint.copy(colorArgb = null, strength = 0f)
                            )
                        )
                    }
                    .testTag("skin_palette_swatch_clear"),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(AmberUi.SurfaceRaised)
                        .border(
                            width = if (clearSelected) 2.dp else 1.dp,
                            color = if (clearSelected) AmberUi.AccentSoft else AmberUi.Border,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Block,
                        contentDescription = stringResource(R.string.skin_palette_clear_swatch),
                        tint = AmberUi.TextDim,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            SkinPaletteEngine.SWATCH_COLORS.forEachIndexed { idx, argb ->
                val isSelected = activeTint.colorArgb == argb && activeTint.strength > 0.005f
                val swatchColor = Color(argb)
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .clickable {
                            val nextStrength = if (activeTint.strength < 0.05f) 0.55f else activeTint.strength
                            onConfigChange(
                                config.withLayerTint(
                                    selectedLayer,
                                    activeTint.copy(colorArgb = argb, strength = nextStrength)
                                )
                            )
                        }
                        .testTag("skin_palette_swatch_$idx"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) Color.White else Color.Black.copy(alpha = 0.35f),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            val lum = (0.299f * swatchColor.red + 0.587f * swatchColor.green + 0.114f * swatchColor.blue)
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = if (lum > 0.6f) Color.Black else Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Compact sliders: Tint Strength, Hue Shift, Brightness
        PaletteSliderRow(
            label = stringResource(R.string.skin_palette_strength),
            valueLabel = "${(activeTint.strength * 100f).roundToInt()}%",
            value = activeTint.strength,
            valueRange = 0f..1f,
            accent = activeTint.colorArgb?.let { Color(it) } ?: AmberUi.AccentSoft,
            enabled = activeTint.colorArgb != null,
            onValueChange = { next ->
                onConfigChange(
                    config.withLayerTint(selectedLayer, activeTint.copy(strength = next))
                )
            },
            modifier = Modifier.testTag("skin_palette_strength_slider")
        )
        PaletteSliderRow(
            label = stringResource(R.string.skin_palette_hue),
            valueLabel = "${activeTint.hueShiftDeg.roundToInt()}°",
            value = activeTint.hueShiftDeg,
            valueRange = -180f..180f,
            accent = NuxColors.SkyBlueDark,
            enabled = true,
            onValueChange = { next ->
                onConfigChange(
                    config.withLayerTint(selectedLayer, activeTint.copy(hueShiftDeg = next))
                )
            },
            modifier = Modifier.testTag("skin_palette_hue_slider")
        )
        PaletteSliderRow(
            label = stringResource(R.string.skin_palette_brightness),
            valueLabel = "${if (activeTint.brightness >= 0f) "+" else ""}${(activeTint.brightness * 100f).roundToInt()}%",
            value = activeTint.brightness,
            valueRange = -0.5f..0.5f,
            accent = NuxColors.Yellow,
            enabled = true,
            onValueChange = { next ->
                onConfigChange(
                    config.withLayerTint(selectedLayer, activeTint.copy(brightness = next))
                )
            },
            modifier = Modifier.testTag("skin_palette_brightness_slider")
        )
    }
}

@Composable
private fun PaletteSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    accent: Color,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = if (enabled) AmberUi.TextDim else AmberUi.TextDim.copy(alpha = 0.45f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = valueLabel,
                color = if (enabled) accent else AmberUi.TextDim.copy(alpha = 0.45f),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            valueRange = valueRange,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = AmberUi.Border
            ),
            modifier = modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 36.dp)
        )
    }
}

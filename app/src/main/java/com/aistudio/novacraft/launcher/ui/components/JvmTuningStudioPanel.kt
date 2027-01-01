package com.aistudio.novacraft.launcher.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.utils.DeviceProfiles
import com.aistudio.novacraft.launcher.core.utils.HapticHelper
import com.aistudio.novacraft.launcher.core.utils.JvmPresetEngine
import com.aistudio.novacraft.launcher.core.utils.LauncherSettings
import com.aistudio.novacraft.launcher.core.utils.SettingsManager
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import kotlin.math.roundToInt

private val JvmWarnColor = Color(0xFFF59E0B)

private val QUICK_JVM_FLAGS = listOf(
    "-XX:+ParallelRefProcEnabled" to "+ParallelRefProc",
    "-XX:MaxGCPauseMillis=35" to "MaxPause=35",
    "-XX:+AlwaysPreTouch" to "+PreTouch",
    "-XX:ReservedCodeCacheSize=48M" to "CodeCache 48M",
    "-XX:+UseStringDeduplication" to "+StringDedup",
    "-XX:InitiatingHeapOccupancyPercent=15" to "IHOP=15"
)

private enum class JvmArgWarning {
    HEAP_OVERRIDE,
    GC_OVERRIDE,
    MULTI_GC,
    MALFORMED_TOKEN
}

private fun inspectJvmArgs(args: String): List<JvmArgWarning> {
    val tokens = args.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (tokens.isEmpty()) return emptyList()
    val warnings = mutableListOf<JvmArgWarning>()
    if (tokens.any { it.startsWith("-Xmx") || it.startsWith("-Xms") }) {
        warnings += JvmArgWarning.HEAP_OVERRIDE
    }
    val gcTokens = tokens.filter { it.startsWith("-XX:+Use") && it.endsWith("GC") }
    if (gcTokens.size > 1) {
        warnings += JvmArgWarning.MULTI_GC
    } else if (gcTokens.size == 1) {
        warnings += JvmArgWarning.GC_OVERRIDE
    }
    if (tokens.any { !it.startsWith("-") }) {
        warnings += JvmArgWarning.MALFORMED_TOKEN
    }
    return warnings
}

/**
 * Advanced JVM memory allocation and custom arguments panel for Settings > Performance.
 * Provides live device RAM telemetry, Low-End / Balanced / High-End / Custom presets,
 * dual -Xmx / -Xms controls, GC selector, quick-insert flags, conflict validation, and
 * resolved launch flags preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun JvmTuningStudioPanel(
    totalRamMb: Int,
    maxAllocatableRam: Int,
    jvmPreset: String,
    ramMb: Int,
    initialHeapMb: Int,
    generalGcMode: String,
    customJvmArgs: String,
    onPresetApplied: (LauncherSettings, String) -> Unit,
    onRamChanged: (Int) -> Unit,
    onInitialHeapChanged: (Int) -> Unit,
    onGcModeChanged: (String) -> Unit,
    onCustomArgsChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val effectiveXms = remember(initialHeapMb, ramMb) {
        DeviceProfiles.autoInitialHeapMb(initialHeapMb, ramMb)
    }
    val ramRatio = (ramMb.toFloat() / totalRamMb.coerceAtLeast(1024).toFloat()).coerceIn(0f, 1f)
    val xmsRatio = (effectiveXms.toFloat() / totalRamMb.coerceAtLeast(1024).toFloat()).coerceIn(0f, ramRatio)
    val safetyScore = remember(ramMb, maxAllocatableRam, totalRamMb) {
        com.aistudio.novacraft.launcher.core.utils.RustMemoryBridge.jvmHeapSafetyScore(
            ramMb = ramMb,
            maxAllocMb = maxAllocatableRam,
            totalRamMb = totalRamMb
        )
    }
    val ramTooBig = safetyScore < 75 || ramMb > (totalRamMb * 0.5f)
    val ramCritical = safetyScore < 45 || ramMb >= (maxAllocatableRam * 0.94f)
    val recommendedBalanced = remember(totalRamMb) {
        JvmPresetEngine.recommendedRamMb(JvmPresetEngine.PRESET_BALANCED, totalRamMb)
    }
    val argWarnings = remember(customJvmArgs) { inspectJvmArgs(customJvmArgs) }
    val resolvedFlags = remember(jvmPreset, totalRamMb, customJvmArgs, generalGcMode, ramMb, effectiveXms) {
        val gcFlags = JvmPresetEngine.flagsForPreset(
            presetId = jvmPreset,
            totalRamMb = totalRamMb,
            isJava8 = false,
            userArgs = customJvmArgs,
            gcMode = generalGcMode
        )
        buildList {
            add("-Xms${effectiveXms}M")
            add("-Xmx${ramMb}M")
            addAll(gcFlags)
            if (customJvmArgs.isNotBlank()) {
                add(customJvmArgs.trim())
            }
        }.joinToString(" ")
    }

    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Studio Header + Live RAM Allocation Visualizer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(AmberUi.SurfaceRaised)
                .border(1.dp, AmberUi.BorderStrong, cardShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(AmberUi.Accent.copy(alpha = 0.18f))
                            .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.45f), RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = null,
                            tint = AmberUi.AccentSoft,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Column {
                        Text(
                            text = stringResource(R.string.jvm_studio_header),
                            color = AmberUi.Text,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.jvm_studio_subtitle),
                            color = AmberUi.TextDim,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }
                }
                if (jvmPreset == JvmPresetEngine.PRESET_CUSTOM) {
                    Text(
                        text = stringResource(R.string.jvm_studio_preset_custom_title),
                        color = AmberUi.AccentSoft,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AmberUi.Accent.copy(alpha = 0.18f))
                            .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.5f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }

            // Segmented Memory Allocation Bar
            val animXmx by animateFloatAsState(
                targetValue = ramRatio,
                animationSpec = tween(260),
                label = "xmxFraction"
            )
            val animXms by animateFloatAsState(
                targetValue = xmsRatio,
                animationSpec = tween(260),
                label = "xmsFraction"
            )
            val barColor by animateColorAsState(
                targetValue = when {
                    ramCritical -> AmberUi.Danger
                    ramTooBig -> JvmWarnColor
                    else -> AmberUi.Accent
                },
                animationSpec = tween(220),
                label = "barColor"
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.jvm_studio_device_ram, totalRamMb),
                        color = AmberUi.Text,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = stringResource(R.string.jvm_studio_safe_cap, maxAllocatableRam),
                        color = AmberUi.TextDim,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(AmberUi.Surface)
                        .border(1.dp, AmberUi.Border, CircleShape)
                ) {
                    if (animXmx > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animXmx.coerceIn(0.02f, 1f))
                                .clip(CircleShape)
                                .background(barColor.copy(alpha = 0.55f))
                        )
                    }
                    if (animXms > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animXms.coerceIn(0.02f, 1f))
                                .clip(CircleShape)
                                .background(barColor)
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    RamLegendDot(
                        color = barColor,
                        label = "${stringResource(R.string.jvm_studio_legend_xms)}: ${effectiveXms} MB"
                    )
                    RamLegendDot(
                        color = barColor.copy(alpha = 0.55f),
                        label = "${stringResource(R.string.jvm_studio_legend_xmx)}: ${ramMb} MB"
                    )
                    RamLegendDot(
                        color = AmberUi.BorderStrong,
                        label = "${stringResource(R.string.jvm_studio_legend_os)}: ${(totalRamMb - ramMb).coerceAtLeast(0)} MB"
                    )
                }

                // Health status line
                val statusColor = when {
                    ramCritical -> AmberUi.Danger
                    ramTooBig -> JvmWarnColor
                    else -> AmberUi.AccentSoft
                }
                val statusText = stringResource(
                    when {
                        ramCritical -> R.string.jvm_studio_status_critical
                        ramTooBig -> R.string.jvm_studio_status_caution
                        else -> R.string.jvm_studio_status_optimal
                    }
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (ramTooBig || ramCritical) Icons.Outlined.WarningAmber else Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = statusText,
                        color = AmberUi.Text,
                        fontSize = 11.sp,
                        lineHeight = 14.sp
                    )
                }
            }
        }

        // 2. Device Profile Presets Card
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(AmberUi.SurfaceRaised)
                .border(1.dp, AmberUi.BorderStrong, cardShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stringResource(R.string.jvm_studio_presets_title),
                color = AmberUi.Text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )

            data class PresetSpec(
                val id: String,
                val title: String,
                val tag: String,
                val desc: String,
                val icon: ImageVector
            )

            val presetList = listOf(
                PresetSpec(
                    id = JvmPresetEngine.PRESET_LOW_END,
                    title = stringResource(R.string.jvm_studio_preset_low_title),
                    tag = stringResource(R.string.jvm_studio_preset_low_tag),
                    desc = stringResource(R.string.jvm_studio_preset_low_desc),
                    icon = Icons.Outlined.BatteryChargingFull
                ),
                PresetSpec(
                    id = JvmPresetEngine.PRESET_BALANCED,
                    title = stringResource(R.string.jvm_studio_preset_bal_title),
                    tag = stringResource(R.string.jvm_studio_preset_bal_tag),
                    desc = stringResource(R.string.jvm_studio_preset_bal_desc),
                    icon = Icons.Outlined.Tune
                ),
                PresetSpec(
                    id = JvmPresetEngine.PRESET_HIGH_PERFORMANCE,
                    title = stringResource(R.string.jvm_studio_preset_high_title),
                    tag = stringResource(R.string.jvm_studio_preset_high_tag),
                    desc = stringResource(R.string.jvm_studio_preset_high_desc),
                    icon = Icons.Outlined.Speed
                )
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val wide = maxWidth >= 560.dp
                if (wide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presetList.forEach { spec ->
                            JvmPresetCard(
                                title = spec.title,
                                tag = spec.tag,
                                desc = spec.desc,
                                icon = spec.icon,
                                selected = jvmPreset == spec.id,
                                testTag = "perf_preset_${spec.id}",
                                onClick = {
                                    HapticHelper.triggerButton(context)
                                    val next = JvmPresetEngine.applyPresetToSettings(
                                        SettingsManager.settings.value,
                                        spec.id,
                                        totalRamMb
                                    )
                                    onPresetApplied(next, spec.title)
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        presetList.forEach { spec ->
                            JvmPresetCard(
                                title = spec.title,
                                tag = spec.tag,
                                desc = spec.desc,
                                icon = spec.icon,
                                selected = jvmPreset == spec.id,
                                testTag = "perf_preset_${spec.id}",
                                onClick = {
                                    HapticHelper.triggerButton(context)
                                    val next = JvmPresetEngine.applyPresetToSettings(
                                        SettingsManager.settings.value,
                                        spec.id,
                                        totalRamMb
                                    )
                                    onPresetApplied(next, spec.title)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // 3. Dual Heap Sliders (-Xmx & -Xms) + Garbage Collector Selector
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(AmberUi.SurfaceRaised)
                .border(1.dp, AmberUi.BorderStrong, cardShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Max Heap (-Xmx)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.jvm_studio_max_heap_title),
                            color = AmberUi.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.jvm_studio_max_heap_desc),
                            color = AmberUi.TextDim,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "$ramMb MB",
                        color = if (ramCritical) AmberUi.Danger else if (ramTooBig) JvmWarnColor else AmberUi.AccentSoft,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberUi.Surface)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Slider(
                    value = ramMb.toFloat().coerceIn(512f, maxAllocatableRam.toFloat()),
                    onValueChange = { raw ->
                        val next = ((raw / 128f).roundToInt() * 128).coerceIn(512, maxAllocatableRam)
                        onRamChanged(next)
                    },
                    valueRange = 512f..maxAllocatableRam.toFloat(),
                    steps = ((maxAllocatableRam - 512) / 128 - 1).coerceAtLeast(0),
                    colors = SliderDefaults.colors(
                        thumbColor = AmberUi.AccentSoft,
                        activeTrackColor = if (ramTooBig) JvmWarnColor else AmberUi.Accent,
                        inactiveTrackColor = AmberUi.BorderStrong
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jvm_studio_xmx_slider")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val chips = listOf(1024, 1536, 2048, 3072, 4096, 6144).filter { it <= maxAllocatableRam }
                    chips.forEach { presetMb ->
                        val selected = ramMb == presetMb
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) AmberUi.Accent.copy(alpha = 0.22f) else AmberUi.Surface)
                                .border(
                                    1.dp,
                                    if (selected) AmberUi.AccentEdge else AmberUi.Border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable { onRamChanged(presetMb) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$presetMb MB",
                                color = if (selected) AmberUi.AccentSoft else AmberUi.TextDim,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(AmberUi.Accent.copy(alpha = 0.14f))
                            .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                            .clickable {
                                onRamChanged(recommendedBalanced)
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.jvm_studio_recommended_applied, recommendedBalanced),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .padding(horizontal = 10.dp)
                            .testTag("jvm_studio_recommended_ram_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Restore,
                                contentDescription = null,
                                tint = AmberUi.AccentSoft,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.jvm_studio_reset_recommended),
                                color = AmberUi.AccentSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(AmberUi.Border.copy(alpha = 0.7f))
            )

            // Initial Heap (-Xms)
            val initMax = maxOf(256, ramMb)
            val clampedInit = initialHeapMb.coerceIn(256, initMax)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.jvm_studio_init_heap_title),
                            color = AmberUi.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = stringResource(R.string.jvm_studio_init_heap_desc),
                            color = AmberUi.TextDim,
                            fontSize = 11.sp,
                            lineHeight = 14.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (clampedInit <= 256) {
                            stringResource(R.string.jvm_studio_init_heap_auto, effectiveXms)
                        } else {
                            "$clampedInit MB"
                        },
                        color = AmberUi.AccentSoft,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberUi.Surface)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Slider(
                    value = clampedInit.toFloat(),
                    onValueChange = { raw ->
                        val next = ((raw / 128f).roundToInt() * 128).coerceIn(256, initMax)
                        onInitialHeapChanged(next)
                    },
                    valueRange = 256f..initMax.toFloat(),
                    steps = ((initMax - 256) / 128 - 1).coerceAtLeast(0),
                    enabled = initMax > 256,
                    colors = SliderDefaults.colors(
                        thumbColor = AmberUi.AccentSoft,
                        activeTrackColor = AmberUi.Accent,
                        inactiveTrackColor = AmberUi.BorderStrong
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("jvm_studio_xms_slider")
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(AmberUi.Border.copy(alpha = 0.7f))
            )

            // Garbage Collector Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.jvm_studio_gc_title),
                        color = AmberUi.Text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.jvm_studio_gc_desc),
                        color = AmberUi.TextDim,
                        fontSize = 11.sp
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val gcOptions = listOf(
                        DeviceProfiles.GC_AUTO to stringResource(R.string.jvm_studio_gc_auto),
                        DeviceProfiles.GC_SERIAL to stringResource(R.string.jvm_studio_gc_serial),
                        DeviceProfiles.GC_DEFAULT to stringResource(R.string.jvm_studio_gc_default)
                    )
                    gcOptions.forEach { (id, label) ->
                        val selected = DeviceProfiles.normalizeGeneralGcMode(generalGcMode) == id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) AmberUi.Accent else AmberUi.Surface)
                                .border(
                                    1.dp,
                                    if (selected) AmberUi.AccentEdge else AmberUi.BorderStrong,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable {
                                    HapticHelper.triggerButton(context)
                                    onGcModeChanged(id)
                                }
                                .padding(horizontal = 6.dp)
                                .testTag("jvm_studio_gc_$id"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color.White else AmberUi.Text,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4. Custom JVM Arguments Editor + Quick-insert + Conflict Validation + Resolved Preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(cardShape)
                .background(AmberUi.SurfaceRaised)
                .border(1.dp, AmberUi.BorderStrong, cardShape)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = null,
                        tint = AmberUi.AccentSoft,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.jvm_studio_args_title),
                        color = AmberUi.Text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (customJvmArgs.isNotBlank()) {
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable { onCustomArgsChanged("") }
                            .padding(horizontal = 8.dp)
                            .testTag("jvm_studio_clear_args_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            tint = AmberUi.TextDim,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.jvm_studio_reset_args),
                            color = AmberUi.TextDim,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.jvm_studio_args_desc),
                color = AmberUi.TextDim,
                fontSize = 11.sp,
                lineHeight = 14.5.sp
            )

            NuxTextField(
                value = customJvmArgs,
                onValueChange = onCustomArgsChanged,
                placeholder = stringResource(R.string.jvm_studio_args_hint),
                textStyle = TextStyle(
                    color = AmberUi.Text,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium
                ),
                trailingContent = if (customJvmArgs.isNotEmpty()) {
                    {
                        IconButton(
                            onClick = { onCustomArgsChanged("") },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.common_clear_text),
                                tint = AmberUi.TextDim,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else null
            )

            // Quick-insert flag chips
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.jvm_studio_quick_flags),
                    color = AmberUi.TextDim,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUICK_JVM_FLAGS.forEach { (flag, label) ->
                        val active = customJvmArgs.contains(flag)
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AmberUi.Accent.copy(alpha = 0.22f) else AmberUi.Surface)
                                .border(
                                    1.dp,
                                    if (active) AmberUi.AccentEdge else AmberUi.Border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    HapticHelper.triggerButton(context)
                                    val tokens = customJvmArgs
                                        .trim()
                                        .split(Regex("\\s+"))
                                        .filter { it.isNotEmpty() }
                                        .toMutableList()
                                    if (tokens.contains(flag)) {
                                        tokens.remove(flag)
                                    } else {
                                        tokens.add(flag)
                                    }
                                    onCustomArgsChanged(tokens.joinToString(" "))
                                }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (active) AmberUi.AccentSoft else AmberUi.TextDim,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }

            // Inline Conflict Validation Warnings
            argWarnings.forEach { warning ->
                val msg = stringResource(
                    when (warning) {
                        JvmArgWarning.HEAP_OVERRIDE -> R.string.jvm_studio_warn_heap_override
                        JvmArgWarning.GC_OVERRIDE -> R.string.jvm_studio_warn_gc_override
                        JvmArgWarning.MULTI_GC -> R.string.jvm_studio_warn_multi_gc
                        JvmArgWarning.MALFORMED_TOKEN -> R.string.jvm_studio_warn_bad_token
                    }
                )
                val warnColor = if (warning == JvmArgWarning.MULTI_GC) AmberUi.Danger else JvmWarnColor
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(warnColor.copy(alpha = 0.14f))
                        .border(1.dp, warnColor.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = warnColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = msg,
                        color = AmberUi.Text,
                        fontSize = 11.sp,
                        lineHeight = 14.5.sp
                    )
                }
            }

            // Live Resolved Launch Flags Preview
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberUi.Surface)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.jvm_studio_preview_title),
                        color = AmberUi.TextDim,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("JVM Flags", resolvedFlags))
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.jvm_studio_preview_copied),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                            .padding(horizontal = 8.dp)
                            .testTag("jvm_studio_copy_flags_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            tint = AmberUi.AccentSoft,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.jvm_studio_preview_copy),
                            color = AmberUi.AccentSoft,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = resolvedFlags,
                    color = AmberUi.Text,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun RamLegendDot(
    color: Color,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = AmberUi.TextDim,
            fontSize = 10.5.sp,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun JvmPresetCard(
    title: String,
    tag: String,
    desc: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 64.dp)
            .clip(shape)
            .background(if (selected) AmberUi.Accent.copy(alpha = 0.20f) else AmberUi.Surface)
            .border(
                1.dp,
                if (selected) AmberUi.AccentEdge else AmberUi.Border,
                shape
            )
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) AmberUi.AccentSoft else AmberUi.TextDim,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp)
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    color = AmberUi.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selected) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = title,
                        tint = AmberUi.AccentSoft,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            Text(
                text = tag,
                color = AmberUi.AccentSoft,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = desc,
                color = AmberUi.TextDim,
                fontSize = 11.sp,
                lineHeight = 14.5.sp
            )
        }
    }
}

package com.aistudio.novacraft.launcher.ui.screens

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ExitToApp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.utils.Instance
import com.aistudio.novacraft.launcher.core.utils.NowPlayingTrack
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.amberGlass
import java.util.Locale
import org.json.JSONArray

internal enum class DesktopGraphTheme(
    val id: String,
    @StringRes val labelRes: Int,
    val ramOverride: Color?,
    val batteryColor: Color
) {
    ACCENT("accent", R.string.desktop_graph_theme_accent, null, Color(0xFF4ADE80)),
    EMERALD("emerald", R.string.desktop_graph_theme_emerald, Color(0xFF10B981), Color(0xFF34D399)),
    OCEAN("ocean", R.string.desktop_graph_theme_ocean, Color(0xFF38BDF8), Color(0xFF22D3EE)),
    SUNSET("sunset", R.string.desktop_graph_theme_sunset, Color(0xFFF97316), Color(0xFFFACC15)),
    VIOLET("violet", R.string.desktop_graph_theme_violet, Color(0xFFA78BFA), Color(0xFFF472B6)),
    CRIMSON("crimson", R.string.desktop_graph_theme_crimson, Color(0xFFFB7185), Color(0xFFFBBF24));

    fun resolveRamColor(accentFallback: Color): Color = ramOverride ?: accentFallback

    companion object {
        fun fromId(id: String): DesktopGraphTheme = entries.firstOrNull { it.id == id } ?: ACCENT
    }
}

internal data class DesktopTelemetrySnapshot(
    val usedRamGb: Double = 0.0,
    val totalRamGb: Double = 1.0,
    val availRamGb: Double = 0.0,
    val cpuCores: Int = 1,
    val batteryPct: Int = 100,
    val isCharging: Boolean = false
) {
    val ramRatio: Float
        get() = (usedRamGb / totalRamGb.coerceAtLeast(0.1)).toFloat()
            .takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f

    val batteryRatio: Float
        get() = (batteryPct / 100f).takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 1f

    val availRamLabel: String
        get() = String.format(Locale.getDefault(), "%.1f GB", availRamGb.coerceAtLeast(0.0))
}

internal fun appendHistorySample(history: List<Float>, sample: Float, maxSamples: Int = 24): List<Float> {
    val safe = if (sample.isFinite()) sample.coerceIn(0f, 1f) else 0f
    return if (history.isEmpty()) {
        List(4) { safe }
    } else {
        (history + safe).takeLast(maxSamples.coerceAtLeast(2))
    }
}

@Composable
internal fun PerformanceSparkline(
    samples: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier,
    strokeWidthDp: Float = 2f
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f || samples.isEmpty()) return@Canvas

        // Subtle baseline grid line
        drawLine(
            color = Color.White.copy(alpha = 0.09f),
            start = Offset(0f, h * 0.5f),
            end = Offset(w, h * 0.5f),
            strokeWidth = 1f
        )

        val count = samples.size
        val stepX = if (count <= 1) w else w / (count - 1).toFloat()
        val pad = strokeWidthDp.dp.toPx() * 0.9f
        val usableH = (h - pad * 2f).coerceAtLeast(1f)

        val linePath = Path()
        val fillPath = Path()
        var lastX = 0f
        var lastY = h * 0.5f

        samples.forEachIndexed { idx, raw ->
            val v = if (raw.isFinite()) raw.coerceIn(0f, 1f) else 0f
            val x = idx * stepX
            val y = pad + (1f - v) * usableH
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
            lastX = x
            lastY = y
        }
        fillPath.lineTo(lastX, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.34f), lineColor.copy(alpha = 0.02f))
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(
                width = strokeWidthDp.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
        drawCircle(
            color = Color.White,
            radius = strokeWidthDp.dp.toPx() * 1.1f,
            center = Offset(lastX, lastY)
        )
        drawCircle(
            color = lineColor,
            radius = strokeWidthDp.dp.toPx() * 1.65f,
            center = Offset(lastX, lastY),
            style = Stroke(width = 1.2.dp.toPx())
        )
    }
}

@Composable
internal fun GraphThemeSwatchesRow(
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DesktopGraphTheme.entries.forEach { theme ->
            val selected = theme.id == selectedThemeId
            val primary = theme.resolveRamColor(AmberUi.Accent)
            val secondary = theme.batteryColor
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) primary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.07f)
                    )
                    .border(
                        1.dp,
                        if (selected) primary else AmberUi.Border,
                        CircleShape
                    )
                    .clickable { onSelectTheme(theme.id) }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
                    .testTag("desktop_graph_theme_${theme.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(primary)
                )
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(secondary)
                )
                Text(
                    text = stringResource(theme.labelRes),
                    color = if (selected) AmberUi.Text else AmberUi.TextDim,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}

internal fun readDesktopTelemetrySnapshot(context: Context): DesktopTelemetrySnapshot {
    val am = runCatching {
        context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    }.getOrNull()
    val mi = ActivityManager.MemoryInfo()
    runCatching { am?.getMemoryInfo(mi) }
    val gb = 1024.0 * 1024.0 * 1024.0
    val total = (mi.totalMem / gb).coerceAtLeast(0.1)
    val avail = (mi.availMem / gb).coerceAtLeast(0.0)
    val used = (total - avail).coerceAtLeast(0.0)
    val cores = runCatching { Runtime.getRuntime().availableProcessors().coerceAtLeast(1) }.getOrDefault(1)

    val batteryIntent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val pct = if (level >= 0 && scale > 0) ((level * 100) / scale).coerceIn(0, 100) else 100
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    return DesktopTelemetrySnapshot(
        usedRamGb = used,
        totalRamGb = total,
        availRamGb = avail,
        cpuCores = cores,
        batteryPct = pct,
        isCharging = charging
    )
}

internal fun freeDesktopRamMb(context: Context): Int {
    val before = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        mi.availMem
    }.getOrDefault(0L)
    val rt = Runtime.getRuntime()
    val heapBefore = rt.totalMemory() - rt.freeMemory()
    runCatching { System.gc() }
    runCatching { System.runFinalization() }
    val heapAfter = rt.totalMemory() - rt.freeMemory()
    val after = runCatching {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        mi.availMem
    }.getOrDefault(before)
    val heapDeltaMb = ((heapBefore - heapAfter) / (1024L * 1024L)).toInt().coerceAtLeast(0)
    val sysDeltaMb = ((after - before) / (1024L * 1024L)).toInt().coerceAtLeast(0)
    return maxOf(heapDeltaMb, sysDeltaMb)
}

internal object DesktopPinnedStore {
    fun decode(json: String): List<String> = runCatching {
        val arr = JSONArray(json)
        buildList {
            for (i in 0 until arr.length()) {
                val id = arr.optString(i).trim()
                if (id.isNotEmpty() && id !in this) add(id)
            }
        }
    }.getOrDefault(emptyList())

    fun encode(ids: List<String>): String {
        val arr = JSONArray()
        ids.distinct().take(6).forEach { arr.put(it) }
        return arr.toString()
    }
}

internal fun instanceLoaderColor(inst: Instance): Color {
    val isRust = inst.loader.equals("rust", ignoreCase = true) ||
        inst.name.contains("rust", ignoreCase = true) ||
        inst.name.contains("horizon", ignoreCase = true)
    return when {
        isRust -> Color(0xFFD9643A)
        inst.loader.equals("fabric", ignoreCase = true) -> Color(0xFF4F8CC9)
        inst.loader.equals("neoforge", ignoreCase = true) ||
            inst.loader.equals("forge", ignoreCase = true) -> Color(0xFFD98B38)
        else -> Color(0xFF5CA347)
    }
}

@Composable
internal fun DesktopWidgetPanel(
    clockText: String,
    dateText: String,
    telemetry: DesktopTelemetrySnapshot,
    ramHistory: List<Float>,
    batteryHistory: List<Float>,
    graphThemeId: String,
    track: NowPlayingTrack,
    stickyNote: String,
    onSelectGraphTheme: (String) -> Unit,
    onCleanRam: () -> Unit,
    onEditNote: () -> Unit,
    modifier: Modifier = Modifier
) {
    val graphTheme = remember(graphThemeId) { DesktopGraphTheme.fromId(graphThemeId) }
    val ramColor = graphTheme.resolveRamColor(AmberUi.Accent)
    val batColor = graphTheme.batteryColor

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Clock & Date widget
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .amberGlass(RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            Text(
                text = clockText.ifBlank { "--:--" },
                color = AmberUi.Text,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Text(
                text = dateText,
                color = AmberUi.TextDim,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // 2. Real System Monitor widget with live RAM & Battery graphs + theme picker
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .amberGlass(RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Memory,
                        contentDescription = null,
                        tint = ramColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.desktop_widget_sysmon),
                        color = AmberUi.Text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.desktop_cpu_cores, telemetry.cpuCores),
                    color = AmberUi.TextDim,
                    fontSize = 10.sp,
                    maxLines = 1
                )
            }

            // Live RAM graph
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.desktop_graph_ram),
                    color = ramColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = stringResource(
                        R.string.desktop_ram_usage,
                        telemetry.usedRamGb,
                        telemetry.totalRamGb
                    ),
                    color = AmberUi.TextDim,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            PerformanceSparkline(
                samples = ramHistory,
                lineColor = ramColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )

            // Live Battery graph
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (telemetry.isCharging) Icons.Outlined.BatteryChargingFull
                        else Icons.Outlined.BatteryStd,
                        contentDescription = null,
                        tint = batColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.desktop_graph_battery),
                        color = batColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (telemetry.isCharging) {
                        stringResource(R.string.desktop_battery_charging, telemetry.batteryPct)
                    } else {
                        stringResource(R.string.desktop_battery_level, telemetry.batteryPct)
                    },
                    color = AmberUi.TextDim,
                    fontSize = 10.sp
                )
            }
            PerformanceSparkline(
                samples = batteryHistory,
                lineColor = batColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.24f))
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )

            GraphThemeSwatchesRow(
                selectedThemeId = graphThemeId,
                onSelectTheme = onSelectGraphTheme
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ramColor.copy(alpha = 0.20f))
                    .border(1.dp, ramColor.copy(alpha = 0.50f), RoundedCornerShape(10.dp))
                    .clickable(onClick = onCleanRam)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("desktop_widget_clean_ram"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.CleaningServices,
                    contentDescription = null,
                    tint = ramColor,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.desktop_clean_ram),
                    color = AmberUi.Text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // 3. Now Playing & Lyrics widget (zero-permission broadcast)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .amberGlass(RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.MusicNote,
                    contentDescription = null,
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (track.hasTrack && track.sourcePackage.isNotBlank()) {
                        track.sourcePackage
                    } else {
                        stringResource(R.string.desktop_widget_music)
                    },
                    color = AmberUi.Text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (track.hasTrack) {
                Text(
                    text = track.title,
                    color = AmberUi.Text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (track.artist.isNotBlank()) {
                    Text(
                        text = track.artist,
                        color = AmberUi.TextDim,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val lyricLine = track.currentLyricLine()
                if (lyricLine.isNotBlank()) {
                    Text(
                        text = "“$lyricLine”",
                        color = AmberUi.AccentSoft,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Text(
                    text = stringResource(R.string.desktop_widget_music_hint),
                    color = AmberUi.TextDim,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 4. Sticky Note widget (persisted)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .amberGlass(RoundedCornerShape(16.dp))
                .clickable(onClick = onEditNote)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("desktop_widget_note"),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EditNote,
                    contentDescription = null,
                    tint = Color(0xFFFACC15),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.desktop_widget_note),
                    color = AmberUi.Text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = stickyNote.ifBlank { stringResource(R.string.desktop_widget_note_hint) },
                color = if (stickyNote.isBlank()) AmberUi.TextDim else AmberUi.Text,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun DesktopStartMenuFlyout(
    instances: List<Instance>,
    telemetry: DesktopTelemetrySnapshot,
    onLaunchInstance: (Instance) -> Unit,
    onCreateInstance: () -> Unit,
    onOpenMods: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onExitDesktop: () -> Unit,
    onDismiss: () -> Unit,
    maxWidth: Dp = 360.dp,
    maxHeight: Dp = 440.dp,
    modifier: Modifier = Modifier
) {
    var search by remember { mutableStateOf("") }
    val q = search.trim()
    val filtered = remember(instances, q) {
        if (q.isEmpty()) instances
        else instances.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.mcVersion.contains(q, ignoreCase = true) ||
                it.loader.contains(q, ignoreCase = true)
        }
    }
    val flyoutShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .widthIn(min = 240.dp.coerceAtMost(maxWidth), max = maxWidth.coerceAtMost(360.dp))
            .heightIn(max = maxHeight)
            .clip(flyoutShape)
            .amberGlass(flyoutShape)
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
            .testTag("desktop_start_menu"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = AmberUi.TextDim,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (search.isEmpty()) {
                    Text(
                        text = stringResource(R.string.desktop_search_hint),
                        color = AmberUi.TextDim,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = search,
                    onValueChange = { search = it },
                    singleLine = true,
                    textStyle = TextStyle(color = AmberUi.Text, fontSize = 13.sp),
                    cursorBrush = SolidColor(AmberUi.AccentSoft),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (search.isNotEmpty()) {
                IconButton(
                    onClick = { search = "" },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        tint = AmberUi.TextDim,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.desktop_quick_apps),
            color = AmberUi.TextDim,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StartQuickTile(Icons.Outlined.Add, stringResource(R.string.desktop_create_action), Modifier.weight(1f)) {
                onDismiss(); onCreateInstance()
            }
            StartQuickTile(Icons.Outlined.Extension, stringResource(R.string.desktop_manage_action), Modifier.weight(1f)) {
                onDismiss(); onOpenMods()
            }
            StartQuickTile(Icons.Outlined.PersonOutline, stringResource(R.string.settings_group_account_session), Modifier.weight(1f)) {
                onDismiss(); onOpenAccounts()
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StartQuickTile(Icons.Outlined.Palette, stringResource(R.string.desktop_theme_action), Modifier.weight(1f)) {
                onDismiss(); onOpenTheme()
            }
            StartQuickTile(Icons.Outlined.Settings, stringResource(R.string.settings_title), Modifier.weight(1f)) {
                onDismiss(); onOpenSettings()
            }
            StartQuickTile(Icons.Outlined.Info, stringResource(R.string.desktop_about_action), Modifier.weight(1f)) {
                onDismiss(); onOpenAbout()
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (filtered.isEmpty()) {
                Text(
                    text = stringResource(R.string.desktop_no_results),
                    color = AmberUi.TextDim,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                filtered.take(24).forEach { inst ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable {
                                onDismiss()
                                onLaunchInstance(inst)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(instanceLoaderColor(inst).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ViewInAr,
                                contentDescription = null,
                                tint = instanceLoaderColor(inst),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = inst.name,
                                color = AmberUi.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${inst.loader} · ${inst.mcVersion}",
                                color = AmberUi.TextDim,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.PlayArrow,
                            contentDescription = stringResource(R.string.desktop_play_action),
                            tint = AmberUi.AccentSoft,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(0.5.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${telemetry.availRamLabel} · ${telemetry.cpuCores} CPU",
                color = AmberUi.TextDim,
                fontSize = 11.sp
            )
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFEF4444).copy(alpha = 0.18f))
                    .clickable {
                        onDismiss()
                        onExitDesktop()
                    }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("desktop_exit_mode_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ExitToApp,
                    contentDescription = null,
                    tint = Color(0xFFFCA5A5),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(R.string.desktop_exit_mode),
                    color = Color(0xFFFCA5A5),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun StartQuickTile(
    icon: ImageVector,
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(0.6.dp, AmberUi.Border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = AmberUi.AccentSoft,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = AmberUi.Text,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun DesktopControlCenterFlyout(
    telemetry: DesktopTelemetrySnapshot,
    ramHistory: List<Float>,
    batteryHistory: List<Float>,
    graphThemeId: String,
    showWidgets: Boolean,
    seasonalEffects: Boolean,
    batterySaver: Boolean,
    showPerformanceHud: Boolean,
    onSelectGraphTheme: (String) -> Unit,
    onToggleWidgets: (Boolean) -> Unit,
    onToggleFestive: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onTogglePerfHud: (Boolean) -> Unit,
    onCleanRam: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    maxWidth: Dp = 340.dp,
    maxHeight: Dp = 440.dp,
    modifier: Modifier = Modifier
) {
    val graphTheme = remember(graphThemeId) { DesktopGraphTheme.fromId(graphThemeId) }
    val ramColor = graphTheme.resolveRamColor(AmberUi.Accent)
    val batColor = graphTheme.batteryColor
    val flyoutShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .widthIn(min = 240.dp.coerceAtMost(maxWidth), max = maxWidth.coerceAtMost(340.dp))
            .heightIn(max = maxHeight)
            .clip(flyoutShape)
            .amberGlass(flyoutShape)
            .verticalScroll(rememberScrollState())
            .padding(14.dp)
            .testTag("desktop_control_center"),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.desktop_control_center),
                color = AmberUi.Text,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (telemetry.isCharging) {
                    stringResource(R.string.desktop_battery_charging, telemetry.batteryPct)
                } else {
                    stringResource(R.string.desktop_battery_level, telemetry.batteryPct)
                },
                color = batColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        // Real-time RAM & Battery sparklines side-by-side
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.desktop_graph_ram), color = ramColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(telemetry.availRamLabel, color = AmberUi.TextDim, fontSize = 10.sp)
                }
                PerformanceSparkline(
                    samples = ramHistory,
                    lineColor = ramColor,
                    modifier = Modifier.fillMaxWidth().height(30.dp)
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.25f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(stringResource(R.string.desktop_graph_battery), color = batColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("${telemetry.batteryPct}%", color = AmberUi.TextDim, fontSize = 10.sp)
                }
                PerformanceSparkline(
                    samples = batteryHistory,
                    lineColor = batColor,
                    modifier = Modifier.fillMaxWidth().height(30.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.desktop_graph_theme_title),
                color = AmberUi.TextDim,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = stringResource(R.string.desktop_clean_ram),
                color = ramColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onCleanRam)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
        GraphThemeSwatchesRow(
            selectedThemeId = graphThemeId,
            onSelectTheme = onSelectGraphTheme
        )

        ControlSwitchLine(Icons.Outlined.Widgets, stringResource(R.string.desktop_toggle_widgets), showWidgets, onToggleWidgets)
        ControlSwitchLine(Icons.Outlined.Celebration, stringResource(R.string.desktop_toggle_festive), seasonalEffects, onToggleFestive)
        ControlSwitchLine(Icons.Outlined.BatterySaver, stringResource(R.string.desktop_toggle_battery_saver), batterySaver, onToggleBatterySaver)
        ControlSwitchLine(Icons.Outlined.Speed, stringResource(R.string.desktop_toggle_perf_hud), showPerformanceHud, onTogglePerfHud)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StartQuickTile(Icons.Outlined.Palette, stringResource(R.string.desktop_theme_action), Modifier.weight(1f)) {
                onDismiss(); onOpenTheme()
            }
            StartQuickTile(Icons.Outlined.Settings, stringResource(R.string.settings_title), Modifier.weight(1f)) {
                onDismiss(); onOpenSettings()
            }
        }
    }
}

@Composable
private fun ControlSwitchLine(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 42.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) AmberUi.AccentSoft else AmberUi.TextDim,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            color = AmberUi.Text,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
internal fun DesktopNoteEditorDialog(
    initialNote: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember(initialNote) { mutableStateOf(initialNote) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.desktop_widget_note)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it.take(300) },
                placeholder = { Text(stringResource(R.string.desktop_widget_note_hint)) },
                minLines = 3,
                maxLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text.trim()) }) {
                Text(stringResource(R.string.desktop_widget_note_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(android.R.string.cancel))
            }
        }
    )
}

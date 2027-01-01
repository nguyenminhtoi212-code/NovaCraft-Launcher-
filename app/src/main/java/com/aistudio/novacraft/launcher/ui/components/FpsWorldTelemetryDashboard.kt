package com.aistudio.novacraft.launcher.ui.components

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.utils.DeviceProfiles
import com.aistudio.novacraft.launcher.core.utils.HapticHelper
import com.aistudio.novacraft.launcher.core.utils.MCOptions
import com.aistudio.novacraft.launcher.core.utils.RustMemoryBridge
import com.aistudio.novacraft.launcher.core.utils.SettingsManager
import com.aistudio.novacraft.launcher.ui.theme.Tr
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

private const val FPS_HISTORY_CAPACITY = 24
private val SPAWN_PCT_REGEX = Regex("([0-9]{1,3})%")

/** Dynamic performance health bands driving color coding across the dashboard. */
enum class PerfThreshold {
    OPTIMAL, MODERATE, CRITICAL, IDLE
}

@Immutable
data class WorldChunkSnapshot(
    val renderDistance: Int = 0,
    val simulationDistance: Int = 0,
    val maxGridChunks: Int = 0,
    val phaseLabel: String = "",
    val inWorld: Boolean = false
)

@Immutable
data class EngineThreadSnapshot(
    val total: Int = 0,
    val running: Int = 0,
    val sleeping: Int = 0,
    val ioWait: Int = 0,
    val other: Int = 0,
    val renderState: String = "",
    val serverActive: Boolean = false,
    val soundActive: Boolean = false,
    val gcActive: Boolean = false
)

@Immutable
data class FpsWorldTelemetrySnapshot(
    val fps: Int = 0,
    val avgFps: Int = 0,
    val minFps: Int = 0,
    val maxFps: Int = 0,
    val onePercentLow: Int = 0,
    val frameTimeMs: Float = 0f,
    val cpuPercent: Int = 0,
    val pssRamMb: Int = 0,
    val heapUsedMb: Int = 0,
    val heapMaxMb: Int = 0,
    val availRamMb: Int = 0,
    val totalRamMb: Int = 0,
    val ramPressurePct: Int = 0,
    val isLowMemory: Boolean = false,
    val isThermalWarn: Boolean = false,
    val thermalLabel: String = "",
    val refreshRateLabel: String = "",
    val world: WorldChunkSnapshot = WorldChunkSnapshot(),
    val threads: EngineThreadSnapshot = EngineThreadSnapshot(),
    val history: List<Int> = emptyList()
)

private val ChamferShape = GenericShape { size, _ ->
    val cut = size.minDimension.coerceAtMost(32f) * 0.24f
    moveTo(cut, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width, size.height - cut)
    lineTo(size.width - cut, size.height)
    lineTo(0f, size.height)
    lineTo(0f, cut)
    close()
}

private val BgObsidian = Color(0xDE080E17)
private val BgObsidianDeep = Color(0xF0050910)
private val ColorOptimal = Color(0xFF22E58B)
private val ColorModerate = Color(0xFFFBBF24)
private val ColorCritical = Color(0xFFFB7185)
private val ColorIdle = Color(0xFF94A3B8)
private val ColorCyan = Color(0xFF38BDF8)
private val ColorViolet = Color(0xFFA78BFA)

private fun fpsThresholdOf(fps: Int): PerfThreshold = when {
    fps <= 0 -> PerfThreshold.IDLE
    fps >= 50 -> PerfThreshold.OPTIMAL
    fps >= 28 -> PerfThreshold.MODERATE
    else -> PerfThreshold.CRITICAL
}

private fun thresholdColor(level: PerfThreshold): Color = when (level) {
    PerfThreshold.OPTIMAL -> ColorOptimal
    PerfThreshold.MODERATE -> ColorModerate
    PerfThreshold.CRITICAL -> ColorCritical
    PerfThreshold.IDLE -> ColorIdle
}

private fun cpuColorOf(pct: Int): Color = when {
    pct >= 85 -> ColorCritical
    pct >= 60 -> ColorModerate
    else -> ColorCyan
}

private fun ramColorOf(pressurePct: Int, lowMem: Boolean): Color = when {
    lowMem || pressurePct >= 85 -> ColorCritical
    pressurePct >= 70 -> ColorModerate
    else -> ColorViolet
}

/**
 * Off-main-thread collector uniting FPS history, memory pressure, real chunk config/log phase,
 * and Linux `/proc/self/task` thread state telemetry. Zero fake/simulated metrics.
 */
class FpsWorldTelemetryCollector(context: Context) {
    private val appContext = context.applicationContext
    private val coreCount = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    private val pids = intArrayOf(Process.myPid())
    private val ring = IntArray(FPS_HISTORY_CAPACITY)
    private var ringIdx = 0
    private var ringCount = 0
    private var tick = 0
    private var prevCpuMs = Process.getElapsedCpuTime()
    private var prevWallMs = SystemClock.elapsedRealtime()

    private var pssMb = 0
    private var availMb = 0
    private var totalMb = 0
    private var lowMem = false
    private var pressurePct = 0
    private var thermalWarn = false
    private var thermalLabel = ""
    private var hzLabel = ""
    private var cachedThreads = EngineThreadSnapshot()

    fun sample(rawFps: Int, inWorld: Boolean, recentLogs: List<String>): FpsWorldTelemetrySnapshot {
        val safeFps = rawFps.coerceIn(0, 240)
        val nowCpuMs = Process.getElapsedCpuTime()
        val nowWallMs = SystemClock.elapsedRealtime()
        val dWall = (nowWallMs - prevWallMs).coerceAtLeast(1L)
        val dCpu = (nowCpuMs - prevCpuMs).coerceAtLeast(0L)
        prevCpuMs = nowCpuMs
        prevWallMs = nowWallMs
        val cpuPct = ((dCpu * 100f) / (dWall * coreCount)).roundToInt().coerceIn(0, 100)

        if (tick % 2 == 0 || pssMb <= 0) {
            runCatching {
                val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                if (am != null) {
                    val mi = ActivityManager.MemoryInfo()
                    am.getMemoryInfo(mi)
                    availMb = (mi.availMem / 1_048_576L).toInt().coerceAtLeast(0)
                    totalMb = (mi.totalMem / 1_048_576L).toInt().coerceAtLeast(0)
                    lowMem = mi.lowMemory || availMb in 1..450
                    pressurePct = RustMemoryBridge.computePressurePercent(totalMb, availMb)
                    val pmi = am.getProcessMemoryInfo(pids)
                    if (pmi.isNotEmpty()) {
                        pssMb = (pmi[0].totalPss / 1024).coerceAtLeast(1)
                    }
                }
            }
        }
        val rt = Runtime.getRuntime()
        val heapUsedMb = ((rt.totalMemory() - rt.freeMemory()) / 1_048_576L).toInt().coerceAtLeast(1)
        val heapMaxMb = (rt.maxMemory() / 1_048_576L).toInt().coerceAtLeast(heapUsedMb)
        if (pssMb <= 0) pssMb = heapUsedMb

        if (tick % 3 == 0 || hzLabel.isEmpty()) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                runCatching {
                    val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
                    val status = pm?.currentThermalStatus ?: PowerManager.THERMAL_STATUS_NONE
                    thermalWarn = status >= PowerManager.THERMAL_STATUS_MODERATE
                    thermalLabel = if (thermalWarn) Tr.get(R.string.perf_hot) else ""
                }
            }
            runCatching {
                hzLabel = DeviceProfiles.refreshRateLabel(appContext, SettingsManager.settings.value.lockRefresh60)
            }
        }

        if (tick % 2 == 0 || cachedThreads.total == 0) {
            cachedThreads = scanEngineThreads()
        }

        val samples = pushSample(safeFps)
        val stats = computeFpsStats(samples)
        val world = readWorldChunkStatus(inWorld, recentLogs)
        tick++

        return FpsWorldTelemetrySnapshot(
            fps = safeFps,
            avgFps = stats[0],
            minFps = stats[1],
            maxFps = stats[2],
            onePercentLow = stats[3],
            frameTimeMs = if (safeFps > 0) 1000f / safeFps.toFloat() else 0f,
            cpuPercent = cpuPct,
            pssRamMb = pssMb,
            heapUsedMb = heapUsedMb,
            heapMaxMb = heapMaxMb,
            availRamMb = availMb,
            totalRamMb = totalMb,
            ramPressurePct = pressurePct,
            isLowMemory = lowMem,
            isThermalWarn = thermalWarn,
            thermalLabel = thermalLabel,
            refreshRateLabel = hzLabel,
            world = world,
            threads = cachedThreads,
            history = samples
        )
    }

    private fun pushSample(value: Int): List<Int> {
        ring[ringIdx] = value
        ringIdx = (ringIdx + 1) % FPS_HISTORY_CAPACITY
        if (ringCount < FPS_HISTORY_CAPACITY) ringCount++
        val out = ArrayList<Int>(ringCount)
        val start = if (ringCount < FPS_HISTORY_CAPACITY) 0 else ringIdx
        for (i in 0 until ringCount) out.add(ring[(start + i) % FPS_HISTORY_CAPACITY])
        return out
    }

    private fun computeFpsStats(samples: List<Int>): IntArray {
        val positive = ArrayList<Int>(samples.size)
        var sum = 0
        var low = Int.MAX_VALUE
        var high = 0
        for (v in samples) {
            if (v > 0) {
                positive.add(v)
                sum += v
                if (v < low) low = v
                if (v > high) high = v
            }
        }
        if (positive.isEmpty()) return intArrayOf(0, 0, 0, 0)
        positive.sort()
        val avg = sum / positive.size
        val pIndex = ((positive.size * 0.05f).toInt()).coerceIn(0, positive.lastIndex)
        return intArrayOf(avg, low, high, positive[pIndex])
    }

    private fun readWorldChunkStatus(inWorld: Boolean, recentLogs: List<String>): WorldChunkSnapshot {
        val rd = MCOptions.get("renderDistance")?.toIntOrNull()?.coerceIn(2, 64) ?: 0
        val sd = MCOptions.get("simulationDistance")?.toIntOrNull()?.coerceIn(2, 64) ?: 0
        val maxGrid = if (rd > 0) (2 * rd + 1) * (2 * rd + 1) else 0
        var phase = if (inWorld) Tr.get(R.string.fps_dash_phase_active) else Tr.get(R.string.fps_dash_phase_standby)
        val tail = if (recentLogs.size > 40) recentLogs.subList(recentLogs.size - 40, recentLogs.size) else recentLogs
        for (i in tail.lastIndex downTo 0) {
            val line = tail[i]
            when {
                line.contains("Preparing spawn area", ignoreCase = true) -> {
                    val pct = SPAWN_PCT_REGEX.find(line)?.groupValues?.getOrNull(1)
                    phase = if (pct != null) "${Tr.get(R.string.fps_dash_phase_spawn)} $pct%" else Tr.get(R.string.fps_dash_phase_spawn)
                    break
                }
                line.contains("Saving chunks", ignoreCase = true) -> {
                    phase = Tr.get(R.string.fps_dash_phase_saving)
                    break
                }
                line.contains("Loading terrain", ignoreCase = true) || line.contains("Building terrain", ignoreCase = true) -> {
                    phase = Tr.get(R.string.fps_dash_phase_terrain)
                    break
                }
                line.contains("joined the game", ignoreCase = true) || line.contains("Loaded ", ignoreCase = true) -> {
                    if (inWorld) phase = Tr.get(R.string.fps_dash_phase_active)
                    break
                }
            }
        }
        return WorldChunkSnapshot(rd, sd, maxGrid, phase, inWorld)
    }

    private fun scanEngineThreads(): EngineThreadSnapshot {
        var total = 0
        var running = 0
        var sleeping = 0
        var ioWait = 0
        var other = 0
        var renderState = ""
        var serverActive = false
        var soundActive = false
        var gcActive = false

        val taskDirs = runCatching { File("/proc/self/task").listFiles() }.getOrNull()
        if (taskDirs != null && taskDirs.isNotEmpty()) {
            for (dir in taskDirs) {
                total++
                val name = readFirstLine(File(dir, "comm")).orEmpty()
                val stateChar = readTaskStateChar(File(dir, "stat"))
                when (stateChar) {
                    'R' -> running++
                    'S' -> sleeping++
                    'D' -> ioWait++
                    else -> other++
                }
                when {
                    name.equals("Render thread", ignoreCase = true) || name.equals("Client thread", ignoreCase = true) ->
                        renderState = stateChar.toString()
                    name.startsWith("Server thread", ignoreCase = true) -> serverActive = true
                    name.contains("Sound", ignoreCase = true) || name.contains("OpenAL", ignoreCase = true) -> soundActive = true
                    name.contains("GC", ignoreCase = true) || name.startsWith("G1 ", ignoreCase = true) -> gcActive = true
                }
            }
        } else {
            total = runCatching { Thread.activeCount() }.getOrDefault(0)
            sleeping = total
        }
        return EngineThreadSnapshot(total, running, sleeping, ioWait, other, renderState, serverActive, soundActive, gcActive)
    }

    private fun readFirstLine(file: File): String? =
        runCatching { file.bufferedReader().use { it.readLine()?.trim() } }.getOrNull()

    private fun readTaskStateChar(statFile: File): Char {
        val line = readFirstLine(statFile) ?: return 'S'
        val close = line.lastIndexOf(')')
        return if (close in 0 until line.length - 2) line[close + 2] else 'S'
    }
}

/**
 * Single unified, inseparable **FPS & World Telemetry Dashboard** overlay.
 * Combines live FPS/frametime sparkline, memory pressure (PSS/JVM/Device), world chunk status,
 * and live engine thread states into one animated chamfered instrument with collapsible compact mode.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FpsWorldTelemetryDashboard(
    visible: Boolean,
    snapshot: FpsWorldTelemetrySnapshot,
    startExpanded: Boolean,
    onOpenMenu: () -> Unit,
    onOpenLog: () -> Unit,
    onHideFps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expanded by remember(startExpanded) { mutableStateOf(startExpanded) }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(
            initialOffsetY = { -it / 2 },
            animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
        ) + fadeIn(spring(stiffness = Spring.StiffnessMedium)),
        exit = slideOutVertically(
            targetOffsetY = { -it / 2 },
            animationSpec = spring(stiffness = Spring.StiffnessMedium)
        ) + fadeOut()
    ) {
        val perfLevel = fpsThresholdOf(snapshot.fps)
        val accent by animateColorAsState(
            targetValue = thresholdColor(perfLevel),
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "dash_accent"
        )
        val cpuColor = cpuColorOf(snapshot.cpuPercent)
        val ramColor = ramColorOf(snapshot.ramPressurePct, snapshot.isLowMemory)

        val borderBrush = remember(accent) {
            Brush.linearGradient(
                listOf(accent.copy(alpha = 0.72f), Color.White.copy(alpha = 0.16f), accent.copy(alpha = 0.24f))
            )
        }
        val bgBrush = remember { Brush.linearGradient(listOf(BgObsidian, BgObsidianDeep)) }
        val headerInteraction = remember { MutableInteractionSource() }

        Column(
            modifier = Modifier
                .widthIn(min = 232.dp, max = 356.dp)
                .animateContentSize(spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow))
                .clip(ChamferShape)
                .background(bgBrush, ChamferShape)
                .border(1.dp, borderBrush, ChamferShape)
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.30f))),
                        topLeft = Offset.Zero,
                        size = Size(3.dp.toPx(), size.height)
                    )
                }
                .testTag("fps_world_telemetry_dashboard")
        ) {
            // Compact collapsible header strip (>= 48dp accessible touch height)
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .combinedClickable(
                        interactionSource = headerInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            HapticHelper.triggerButton(context)
                            expanded = !expanded
                        },
                        onLongClick = {
                            HapticHelper.triggerButton(context)
                            onOpenMenu()
                        }
                    )
                    .padding(start = 10.dp, end = 8.dp, top = 5.dp, bottom = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = if (snapshot.fps > 0) snapshot.fps.toString() else "--",
                        color = accent,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1
                    )
                    Column(modifier = Modifier.padding(bottom = 1.dp)) {
                        Text(
                            text = stringResource(R.string.fps_unified_unit),
                            color = accent.copy(alpha = 0.88f),
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1
                        )
                        Text(
                            text = if (snapshot.frameTimeMs > 0f) String.format(Locale.US, "%.0fms", snapshot.frameTimeMs) else "--ms",
                            color = Color.White.copy(alpha = 0.56f),
                            fontSize = 7.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                    }
                }

                DashboardSparkline(
                    samples = snapshot.history,
                    accent = accent,
                    modifier = Modifier.width(42.dp).height(22.dp)
                )

                Box(modifier = Modifier.width(1.dp).height(24.dp).background(Color.White.copy(alpha = 0.14f)))

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .background(if (snapshot.world.inWorld) ColorOptimal else ColorIdle, CircleShape)
                        )
                        Text(
                            text = stringResource(
                                if (snapshot.world.inWorld) R.string.fps_unified_state_world else R.string.fps_unified_state_menu
                            ),
                            color = if (snapshot.world.inWorld) ColorOptimal else Color.White.copy(alpha = 0.72f),
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            maxLines = 1
                        )
                        if (snapshot.world.renderDistance > 0) {
                            Text(
                                text = "· ${snapshot.world.renderDistance}C",
                                color = Color.White.copy(alpha = 0.55f),
                                fontSize = 7.5.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                        }
                        if (snapshot.isThermalWarn) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = stringResource(R.string.fps_unified_thermal_warn),
                                tint = ColorModerate,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("C ${snapshot.cpuPercent}%", color = cpuColor, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1)
                        Text("R ${snapshot.pssRamMb}M", color = ramColor, fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1)
                        if (snapshot.threads.total > 0) {
                            Text("T ${snapshot.threads.total}", color = Color.White.copy(alpha = 0.65f), fontSize = 8.5.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1)
                        }
                    }
                }

                Icon(
                    imageVector = if (expanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = stringResource(if (expanded) R.string.fps_dash_collapse else R.string.fps_dash_expand),
                    tint = Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            }

            // Comprehensive expandable telemetry dashboard
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(spring(stiffness = Spring.StiffnessMedium)) + fadeOut()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 9.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.10f)))

                    // 1. Frame Rate & Threshold Band
                    DashSectionCard(
                        icon = Icons.Outlined.Speed,
                        title = stringResource(R.string.fps_dash_sec_frames),
                        badge = thresholdBadgeLabel(perfLevel),
                        badgeColor = accent
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DashboardSparkline(
                                samples = snapshot.history,
                                accent = accent,
                                showGuides = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color.Black.copy(alpha = 0.36f))
                                    .padding(horizontal = 4.dp, vertical = 3.dp)
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.End) {
                                StatLine(stringResource(R.string.fps_unified_avg), fmtVal(snapshot.avgFps), Color.White.copy(alpha = 0.90f))
                                StatLine(stringResource(R.string.fps_unified_min), fmtVal(snapshot.minFps), thresholdColor(fpsThresholdOf(snapshot.minFps)))
                                StatLine(stringResource(R.string.fps_dash_low1), fmtVal(snapshot.onePercentLow), thresholdColor(fpsThresholdOf(snapshot.onePercentLow)))
                            }
                        }
                    }

                    // 2. Memory Consumption
                    DashSectionCard(
                        icon = Icons.Outlined.Memory,
                        title = stringResource(R.string.fps_dash_sec_memory),
                        badge = if (snapshot.ramPressurePct > 0) "${snapshot.ramPressurePct}%" else "--",
                        badgeColor = ramColor
                    ) {
                        val heapFrac = if (snapshot.heapMaxMb > 0) (snapshot.heapUsedMb.toFloat() / snapshot.heapMaxMb.toFloat()).coerceIn(0f, 1f) else 0f
                        MeterBar(
                            label = "JVM",
                            value = "${snapshot.heapUsedMb}/${snapshot.heapMaxMb} MB",
                            fraction = heapFrac,
                            color = if (heapFrac >= 0.85f) ColorCritical else ColorCyan
                        )
                        val devFrac = (snapshot.ramPressurePct.coerceIn(0, 100)) / 100f
                        val devValue = if (snapshot.availRamMb > 0) {
                            "PSS ${snapshot.pssRamMb}M · ${snapshot.availRamMb}M ${stringResource(R.string.fps_unified_free)}"
                        } else {
                            "PSS ${snapshot.pssRamMb} MB"
                        }
                        MeterBar(label = "SYS", value = devValue, fraction = devFrac, color = ramColor)
                    }

                    // 3. World Chunk Status & 4. Engine Thread States side-by-side
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashSectionCard(
                            icon = Icons.Outlined.Layers,
                            title = stringResource(R.string.fps_dash_sec_chunks),
                            badge = if (snapshot.world.renderDistance > 0) "${snapshot.world.renderDistance}C" else "--",
                            badgeColor = if (snapshot.world.inWorld) ColorOptimal else ColorIdle,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = snapshot.world.phaseLabel.ifEmpty { stringResource(R.string.fps_dash_phase_standby) },
                                color = Color.White.copy(alpha = 0.88f),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val gridText = if (snapshot.world.maxGridChunks > 0) {
                                "${snapshot.world.maxGridChunks} max · S${snapshot.world.simulationDistance.takeIf { it > 0 } ?: "-"}"
                            } else {
                                stringResource(R.string.fps_dash_chunks_auto)
                            }
                            Text(text = gridText, color = Color.White.copy(alpha = 0.56f), fontSize = 7.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
                        }

                        DashSectionCard(
                            icon = Icons.Outlined.Memory,
                            title = stringResource(R.string.fps_dash_sec_threads),
                            badge = "${snapshot.threads.total}",
                            badgeColor = ColorCyan,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("R:${snapshot.threads.running}", color = ColorOptimal, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                                Text("S:${snapshot.threads.sleeping}", color = Color.White.copy(alpha = 0.68f), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                                Text("D:${snapshot.threads.ioWait}", color = if (snapshot.threads.ioWait > 0) ColorModerate else Color.White.copy(alpha = 0.45f), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            }
                            val tags = buildList {
                                if (snapshot.threads.renderState.isNotEmpty()) add("RND:${snapshot.threads.renderState}")
                                if (snapshot.threads.serverActive) add("SRV")
                                if (snapshot.threads.soundActive) add("SND")
                                if (snapshot.threads.gcActive) add("GC")
                            }.joinToString(" ").ifEmpty { stringResource(R.string.fps_dash_threads_ok) }
                            Text(text = tags, color = Color.White.copy(alpha = 0.58f), fontSize = 7.5.sp, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }

                    // Thermal + Refresh rate footer
                    val envLine = buildList {
                        add(snapshot.thermalLabel.ifEmpty { stringResource(R.string.fps_unified_thermal_ok) })
                        if (snapshot.refreshRateLabel.isNotEmpty()) add(snapshot.refreshRateLabel)
                        add("CPU ${snapshot.cpuPercent}%")
                    }.joinToString(" · ")
                    Text(
                        text = envLine,
                        color = if (snapshot.isThermalWarn) ColorModerate else Color.White.copy(alpha = 0.60f),
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Quick Action Strip (>= 48dp min accessible touch targets)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DashActionButton(Icons.Outlined.Tune, stringResource(R.string.fps_unified_action_menu), onOpenMenu, Modifier.weight(1f))
                        DashActionButton(Icons.Outlined.Terminal, stringResource(R.string.fps_unified_action_log), onOpenLog, Modifier.weight(1f))
                        DashActionButton(Icons.Outlined.VisibilityOff, stringResource(R.string.fps_unified_action_hide), onHideFps, Modifier.weight(1f), ColorCritical)
                    }
                }
            }
        }
    }
}

@Composable
private fun thresholdBadgeLabel(level: PerfThreshold): String = when (level) {
    PerfThreshold.OPTIMAL -> stringResource(R.string.fps_dash_band_optimal)
    PerfThreshold.MODERATE -> stringResource(R.string.fps_dash_band_moderate)
    PerfThreshold.CRITICAL -> stringResource(R.string.fps_dash_band_critical)
    PerfThreshold.IDLE -> stringResource(R.string.fps_dash_band_idle)
}

private fun fmtVal(v: Int): String = if (v > 0) v.toString() else "--"

@Composable
private fun DashSectionCard(
    icon: ImageVector,
    title: String,
    badge: String,
    badgeColor: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.045f))
            .border(0.75.dp, Color.White.copy(alpha = 0.10f), RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(imageVector = icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(11.dp))
                Text(text = title, color = Color.White.copy(alpha = 0.72f), fontSize = 8.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Text(text = badge, color = badgeColor, fontSize = 7.5.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, maxLines = 1)
        }
        content()
    }
}

@Composable
private fun DashboardSparkline(
    samples: List<Int>,
    accent: Color,
    showGuides: Boolean = false,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas
        if (showGuides) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
            drawLine(Color.White.copy(alpha = 0.14f), Offset(0f, h * 0.25f), Offset(w, h * 0.25f), 1f, pathEffect = dash)
            drawLine(Color.White.copy(alpha = 0.10f), Offset(0f, h * 0.625f), Offset(w, h * 0.625f), 1f, pathEffect = dash)
        }
        if (samples.isEmpty()) {
            drawLine(accent.copy(alpha = 0.35f), Offset(0f, h * 0.6f), Offset(w, h * 0.6f), 1.5.dp.toPx())
            return@Canvas
        }
        var maxVal = 60f
        for (v in samples) if (v > maxVal) maxVal = v.toFloat()
        val stepX = if (samples.size > 1) w / (samples.size - 1).toFloat() else w
        val line = Path()
        val fill = Path()
        for (i in samples.indices) {
            val x = if (samples.size > 1) i * stepX else w
            val norm = (samples[i].coerceAtLeast(0).toFloat() / maxVal).coerceIn(0f, 1f)
            val y = h - norm * (h - 4f) - 2f
            if (i == 0) {
                line.moveTo(x, y)
                fill.moveTo(x, h)
                fill.lineTo(x, y)
            } else {
                line.lineTo(x, y)
                fill.lineTo(x, y)
            }
        }
        if (samples.size == 1) {
            val norm = (samples[0].coerceAtLeast(0).toFloat() / maxVal).coerceIn(0f, 1f)
            val y = h - norm * (h - 4f) - 2f
            line.lineTo(0f, y)
            fill.lineTo(0f, y)
        }
        fill.lineTo(if (samples.size == 1) 0f else w, h)
        fill.close()
        drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.02f))))
        drawPath(line, accent, style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun StatLine(label: String, value: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Color.White.copy(alpha = 0.50f), fontSize = 7.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        Text(value, color = color, fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, fontFamily = FontFamily.Monospace, maxLines = 1)
    }
}

@Composable
private fun MeterBar(label: String, value: String, fraction: Float, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = Color.White.copy(alpha = 0.58f), fontSize = 7.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            Text(value, color = color, fontSize = 8.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace, maxLines = 1)
        }
        Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.10f))) {
            Box(modifier = Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(color, RoundedCornerShape(2.dp)))
        }
    }
}

@Composable
private fun DashActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = Color.White.copy(alpha = 0.90f)
) {
    val context = LocalContext.current
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
            .clickable(role = Role.Button) {
                HapticHelper.triggerButton(context)
                onClick()
            }
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = tint, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

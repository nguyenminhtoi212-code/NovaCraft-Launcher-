package com.aistudio.novacraft.launcher.ui.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.utils.ApkEngineConfig
import com.aistudio.novacraft.launcher.core.utils.RustLaunchWaitState
import com.aistudio.novacraft.launcher.core.utils.RustMemoryManager
import com.aistudio.novacraft.launcher.core.utils.RustMemoryTelemetry
import com.aistudio.novacraft.launcher.ui.theme.AmberGlassKind
import com.aistudio.novacraft.launcher.ui.theme.AmberStyle
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.amberGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

private data class UnifiedBootStage(
    val index: Int,
    @param:StringRes val titleRes: Int,
    @param:StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val progress: Float
)

private val UNIFIED_JAVA_STAGES = listOf(
    UnifiedBootStage(0, R.string.boot_stage_jvm_title, R.string.boot_stage_jvm_sub, Icons.Outlined.Memory, 0.24f),
    UnifiedBootStage(1, R.string.boot_stage_surface_title, R.string.boot_stage_surface_sub, Icons.Outlined.Layers, 0.48f),
    UnifiedBootStage(2, R.string.boot_stage_loader_title, R.string.boot_stage_loader_sub, Icons.Outlined.ViewInAr, 0.74f),
    UnifiedBootStage(3, R.string.boot_stage_assets_title, R.string.boot_stage_assets_sub, Icons.Outlined.Bolt, 0.93f)
)

private val UNIFIED_RUST_STAGES = listOf(
    UnifiedBootStage(0, R.string.boot_rust_stage_check, R.string.boot_rust_wait_subtitle, Icons.Outlined.Tune, 0.28f),
    UnifiedBootStage(1, R.string.boot_rust_stage_mem, R.string.boot_rust_wait_subtitle, Icons.Outlined.CleaningServices, 0.56f),
    UnifiedBootStage(2, R.string.boot_rust_stage_sync, R.string.boot_rust_wait_subtitle, Icons.Outlined.Layers, 0.80f),
    UnifiedBootStage(3, R.string.boot_rust_stage_handoff, R.string.boot_rust_wait_subtitle, Icons.Outlined.Speed, 0.96f)
)

private val UNIFIED_BOOT_TIPS = listOf(
    R.string.boot_tip_1,
    R.string.boot_tip_2,
    R.string.boot_tip_3,
    R.string.boot_tip_4,
    R.string.boot_tip_5
)

private data class WaitingTheme(
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val card: Color,
    val cardElevated: Color,
    val border: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentDeep: Color,
    val good: Color,
    val warn: Color,
    val danger: Color,
    val text: Color,
    val textMuted: Color,
    val grid: Color,
    val isLight: Boolean
)

@Composable
private fun rememberWaitingTheme(): WaitingTheme {
    val scheme = MaterialTheme.colorScheme
    val isDark = AmberUi.isDark
    val isAmoled = AmberUi.isAmoled
    val style = AmberUi.style
    val accent = AmberUi.Accent
    val accentSoft = AmberUi.AccentSoft
    val accentDeep = AmberUi.AccentDeep
    val baseBg = AmberUi.ObsidianDeep
    val baseSlate = AmberUi.ObsidianSlate

    val bgTop = if (isAmoled) Color.Black else if (isDark) lerp(baseBg, Color.Black, 0.28f) else lerp(baseBg, Color.White, 0.35f)
    val bgMid = if (isAmoled) Color.Black else if (isDark) baseSlate else baseBg
    val bgBottom = if (isAmoled) Color.Black else if (isDark) lerp(baseBg, Color.Black, 0.42f) else lerp(baseSlate, Color.White, 0.20f)

    val cardAlpha = when {
        isAmoled -> 0.94f
        style == AmberStyle.SIMPLE -> 0.78f
        ApkEngineConfig.disableBackdropBlurOnWait -> if (isDark) 0.88f else 0.94f
        style == AmberStyle.LIQUID -> if (isDark) 0.68f else 0.76f
        else -> if (isDark) 0.84f else 0.92f
    }
    val card = if (isAmoled) Color(0xFF060609).copy(alpha = cardAlpha) else AmberUi.MenuCard.copy(alpha = cardAlpha)
    val cardElevated = if (isAmoled) {
        Color(0xFF0D0D12).copy(alpha = 0.96f)
    } else if (isDark) {
        lerp(AmberUi.MenuCard, accent, 0.08f).copy(alpha = (cardAlpha + 0.06f).coerceAtMost(0.96f))
    } else {
        lerp(Color.White, accent, 0.05f).copy(alpha = (cardAlpha + 0.04f).coerceAtMost(0.98f))
    }
    val border = if (style == AmberStyle.SIMPLE) {
        accentSoft.copy(alpha = 0.50f)
    } else if (isAmoled) {
        Color(0x2EFFFFFF)
    } else {
        AmberUi.BorderStrong.copy(alpha = if (isDark) 0.62f else 0.46f)
    }

    return WaitingTheme(
        bgTop = bgTop,
        bgMid = bgMid,
        bgBottom = bgBottom,
        card = card,
        cardElevated = cardElevated,
        border = border,
        accent = accent,
        accentSoft = accentSoft,
        accentDeep = accentDeep,
        good = if (isDark) Color(0xFF34D399) else Color(0xFF059669),
        warn = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706),
        danger = scheme.error,
        text = AmberUi.Text,
        textMuted = AmberUi.TextDim,
        grid = border.copy(alpha = if (isDark) 0.20f else 0.16f),
        isLight = !isDark
    )
}

/**
 * Màn hình chờ trò chơi hợp nhất (Java & Rust/Horizon), đồng bộ theo toàn bộ giao diện
 * `AmberUi`/`AmberStyle` và tối ưu bộ nhớ theo cấu hình APK (`ApkEngineConfig`).
 */
@Composable
fun UnifiedGameWaitingScreen(
    visible: Boolean,
    instanceName: String,
    latestLog: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    showClose: Boolean = true,
    isRustEngine: Boolean = false,
    forcedStageIndex: Int? = null,
    forcedProgress: Float? = null,
    mcVersion: String = "",
    loader: String = "vanilla",
    loaderVersion: String? = null,
    runtimeName: String = "",
    rendererName: String = "",
    logs: List<String> = emptyList(),
    externalTelemetry: RustMemoryTelemetry? = null
) {
    if (!visible) return

    val context = LocalContext.current
    val launcherSettings by com.aistudio.novacraft.launcher.core.utils.SettingsManager.settings.collectAsState()
    val isJavaDesktopWindow = !isRustEngine && launcherSettings.desktopMode
    val theme = rememberWaitingTheme()
    val useGlassModifier = !ApkEngineConfig.disableBackdropBlurOnWait && AmberUi.style != AmberStyle.DEFAULT
    val internalTelemetry by RustMemoryManager.telemetry.collectAsStateWithLifecycle()
    val telemetry = externalTelemetry ?: internalTelemetry

    var step by remember { mutableIntStateOf(0) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var showLogConsole by remember { mutableIntStateOf(0) } // 0 = Stages, 1 = Live Log
    var maxStage by remember { mutableIntStateOf(0) }
    var trimming by remember { mutableStateOf(false) }

    val stages = if (isRustEngine) UNIFIED_RUST_STAGES else UNIFIED_JAVA_STAGES
    val detectedStage = remember(latestLog, isRustEngine, forcedStageIndex) {
        forcedStageIndex ?: if (isRustEngine) 1 else detectUnifiedBootStage(latestLog)
    }
    LaunchedEffect(detectedStage, stages.size) {
        val clamped = detectedStage.coerceIn(0, stages.lastIndex)
        if (clamped > maxStage) maxStage = clamped
    }
    val activeStageIndex = (forcedStageIndex ?: maxOf(maxStage, detectedStage)).coerceIn(0, stages.lastIndex)
    val activeStage = stages[activeStageIndex]
    val rawProgressFraction = remember(activeStageIndex, stages.size, elapsedSec, forcedProgress) {
        forcedProgress?.coerceIn(0.08f, 1f)
            ?: RustMemoryManager.computeWaitingProgress(activeStageIndex, stages.size, elapsedSec)
    }
    val progressFraction by animateFloatAsState(
        targetValue = rawProgressFraction,
        animationSpec = tween(
            durationMillis = 420,
            easing = FastOutSlowInEasing
        ),
        label = "unified_wait_progress"
    )
    val waitMotion = rememberInfiniteTransition(label = "wait_motion")
    val pulseScale by waitMotion.animateFloat(
        initialValue = 1f,
        targetValue = 2.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wait_pulse_scale"
    )
    val pulseAlpha by waitMotion.animateFloat(
        initialValue = 0.65f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wait_pulse_alpha"
    )
    val glowBreath by waitMotion.animateFloat(
        initialValue = 0.52f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wait_glow_breath"
    )
    val coreOrbit by waitMotion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wait_core_orbit"
    )

    // Nhịp tick tiết kiệm CPU/RAM được điều chỉnh qua cấu hình APK (`rust_waiting_tick_ms`)
    LaunchedEffect(visible) {
        val tickMs = ApkEngineConfig.waitingTickMs
        var accMs = 0L
        var memAccMs = 0L
        withContext(Dispatchers.IO) {
            RustMemoryManager.snapshot(context)
        }
        val memPollMs = ApkEngineConfig.memPollMs
        while (isActive) {
            delay(tickMs)
            step = (step + 1) % 16
            accMs += tickMs
            memAccMs += tickMs
            if (accMs >= 1000L) {
                elapsedSec += (accMs / 1000L).toInt()
                accMs %= 1000L
            }
            if (memAccMs >= memPollMs) {
                memAccMs = 0L
                withContext(Dispatchers.IO) {
                    val snap = RustMemoryManager.snapshot(context)
                    if (ApkEngineConfig.memorySaverEnabled && snap.lowMemory && !trimming) {
                        RustMemoryManager.reclaimNow(
                            context = context,
                            reason = "auto-wait",
                            allowGc = !ApkEngineConfig.skipSyncGcOnWait && ApkEngineConfig.gcOnCriticalTrim,
                            clearCaches = true
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(trimming) {
        if (!trimming) return@LaunchedEffect
        withContext(Dispatchers.IO) {
            RustMemoryManager.reclaimNow(
                context = context,
                reason = "manual-wait",
                allowGc = true,
                clearCaches = true
            )
        }
        trimming = false
    }

    val boundedLogs by remember(logs, ApkEngineConfig.waitingLogCap) {
        derivedStateOf {
            RustMemoryManager.capWaitingLogs(logs)
        }
    }
    val elapsedText = remember(elapsedSec) {
        "%02d:%02d".format(elapsedSec / 60, elapsedSec % 60)
    }
    val activeTip = stringResource(UNIFIED_BOOT_TIPS[(elapsedSec / 6) % UNIFIED_BOOT_TIPS.size])

    val cleanLoader = remember(loader, loaderVersion, isRustEngine) {
        if (isRustEngine) {
            "Rust · Horizon"
        } else {
            val base = when (loader.lowercase()) {
                "fabric" -> "Fabric"
                "forge" -> "Forge"
                "neoforge" -> "NeoForge"
                "quilt" -> "Quilt"
                "vanilla", "" -> "Vanilla"
                else -> loader.replaceFirstChar { it.uppercase() }
            }
            if (!loaderVersion.isNullOrBlank() && !loader.equals("vanilla", ignoreCase = true)) {
                "$base $loaderVersion"
            } else {
                base
            }
        }
    }

    val panelModifier: (RoundedCornerShape) -> Modifier = { shape ->
        if (useGlassModifier) {
            Modifier.amberGlass(shape, AmberGlassKind.Panel)
        } else {
            Modifier
                .clip(shape)
                .background(theme.cardElevated)
                .border(1.dp, theme.border, shape)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                    }
                }
            }
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        0f to theme.bgTop,
                        0.55f to theme.bgMid,
                        1f to theme.bgBottom
                    )
                )
                val gridStep = 40.dp.toPx()
                var gx = gridStep
                while (gx < size.width) {
                    drawLine(theme.grid, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                    gx += gridStep
                }
                var gy = gridStep
                while (gy < size.height) {
                    drawLine(theme.grid, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                    gy += gridStep
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(theme.accent.copy(alpha = if (theme.isLight) 0.14f else 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.22f),
                        radius = size.maxDimension * 0.50f
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.22f),
                    radius = size.maxDimension * 0.50f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(theme.good.copy(alpha = if (theme.isLight) 0.08f else 0.11f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.84f),
                        radius = size.maxDimension * 0.44f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.84f),
                    radius = size.maxDimension * 0.44f
                )
                // Subtle tactical HUD corner framing brackets
                val pad = 12.dp.toPx()
                val arm = 22.dp.toPx()
                val bColor = theme.accentSoft.copy(alpha = if (theme.isLight) 0.24f else 0.28f)
                val bWidth = 1.6.dp.toPx()
                drawLine(bColor, Offset(pad, pad), Offset(pad + arm, pad), bWidth)
                drawLine(bColor, Offset(pad, pad), Offset(pad, pad + arm), bWidth)
                drawLine(bColor, Offset(size.width - pad - arm, pad), Offset(size.width - pad, pad), bWidth)
                drawLine(bColor, Offset(size.width - pad, pad), Offset(size.width - pad, pad + arm), bWidth)
                drawLine(bColor, Offset(pad, size.height - pad), Offset(pad + arm, size.height - pad), bWidth)
                drawLine(bColor, Offset(pad, size.height - pad - arm), Offset(pad, size.height - pad), bWidth)
                drawLine(bColor, Offset(size.width - pad - arm, size.height - pad), Offset(size.width - pad, size.height - pad), bWidth)
                drawLine(bColor, Offset(size.width - pad, size.height - pad - arm), Offset(size.width - pad, size.height - pad), bWidth)
            }
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val availableWidth = maxWidth.coerceAtMost(if (isJavaDesktopWindow) 820.dp else 760.dp)
            val availableHeight = maxHeight
            val wideLayout = availableWidth >= 520.dp
            val compactHeight = availableHeight < 430.dp
            val veryCompactHeight = availableHeight < 330.dp

            val waitingBody: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .widthIn(max = if (isJavaDesktopWindow) 820.dp else 760.dp)
                    .fillMaxSize()
                    .then(if (isJavaDesktopWindow) Modifier.padding(12.dp) else Modifier),
                verticalArrangement = Arrangement.spacedBy(if (veryCompactHeight) 6.dp else 8.dp)
            ) {
                // 1. HEADER: Engine/APK Badges + Timer + Log Toggle + Cancel
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WaitingBadge(
                            text = if (isRustEngine) stringResource(R.string.boot_rust_badge) else "NOVACRAFT × JAVA",
                            accent = theme.accentSoft,
                            filled = true,
                            cardBg = theme.card
                        )
                        WaitingBadge(
                            text = ApkEngineConfig.compactBadgeLabel,
                            accent = if (ApkEngineConfig.memorySaverEnabled) theme.good else theme.textMuted,
                            cardBg = theme.card
                        )
                        if (!isRustEngine && ApkEngineConfig.javaFastBootEnabled) {
                            WaitingBadge(
                                text = "JAVA·FAST",
                                accent = theme.good,
                                cardBg = theme.card
                            )
                        }
                        if (mcVersion.isNotBlank() && mcVersion != "Unknown") {
                            WaitingBadge(
                                text = "MC $mcVersion",
                                accent = theme.warn,
                                cardBg = theme.card
                            )
                        }
                        if (wideLayout) {
                            WaitingBadge(
                                text = cleanLoader,
                                accent = theme.accent,
                                cardBg = theme.card
                            )
                        }
                        if (rendererName.isNotBlank() && availableWidth >= 680.dp && !isRustEngine) {
                            WaitingBadge(
                                text = rendererName,
                                accent = theme.textMuted,
                                cardBg = theme.card
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(theme.card)
                                .border(1.dp, theme.border, RoundedCornerShape(9.dp))
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = elapsedText,
                                color = theme.accentSoft,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                        }

                        if (!isRustEngine) {
                            val logOpen = showLogConsole == 1
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable { showLogConsole = if (logOpen) 0 else 1 }
                                    .testTag("game_loading_log_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(if (logOpen) theme.accent.copy(alpha = 0.22f) else theme.card)
                                        .border(
                                            1.dp,
                                            if (logOpen) theme.accentSoft.copy(alpha = 0.72f) else theme.border,
                                            RoundedCornerShape(9.dp)
                                        )
                                        .padding(horizontal = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Terminal,
                                        contentDescription = stringResource(R.string.boot_view_log_cd),
                                        tint = if (logOpen) theme.accentSoft else theme.textMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    if (wideLayout) {
                                        Text(
                                            text = if (logOpen) stringResource(R.string.boot_tab_stages) else stringResource(R.string.boot_tab_log),
                                            color = if (logOpen) theme.accentSoft else theme.text,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        if (showClose) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clickable(onClick = onClose)
                                    .testTag("game_loading_cancel_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(9.dp))
                                        .background(theme.danger.copy(alpha = 0.16f))
                                        .border(1.dp, theme.danger.copy(alpha = 0.50f), RoundedCornerShape(9.dp))
                                        .padding(horizontal = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.boot_cancel_exit_cd),
                                        tint = theme.danger,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    if (wideLayout) {
                                        Text(
                                            text = stringResource(R.string.common_cancel),
                                            color = theme.danger,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. MAIN WORKSPACE (Compact, centered, balanced wide / narrow)
                val panelShape = RoundedCornerShape(14.dp)
                val paneMaxHeight = (availableHeight - 104.dp).coerceAtLeast(140.dp).coerceAtMost(280.dp)
                if (wideLayout) {
                    val coreSize = when {
                        veryCompactHeight -> 52.dp
                        compactHeight || availableWidth < 660.dp -> 60.dp
                        else -> 68.dp
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(max = paneMaxHeight)
                                .then(panelModifier(panelShape))
                                .padding(horizontal = 12.dp, vertical = if (compactHeight) 8.dp else 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(if (compactHeight) 6.dp else 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    UnifiedVoxelCore(
                                        step = step,
                                        progress = progressFraction,
                                        orbitAngle = coreOrbit,
                                        glowBreath = glowBreath,
                                        theme = theme,
                                        modifier = Modifier.size(coreSize)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(
                                                if (isRustEngine) R.string.boot_rust_header else R.string.boot_loading_header
                                            ),
                                            color = theme.accentSoft,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 1.1.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = instanceName,
                                            color = theme.text,
                                            fontSize = if (compactHeight) 17.sp else 19.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = "${(progressFraction * 100).toInt()}%",
                                                color = theme.accentSoft,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.Black,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Text(
                                                text = stringResource(activeStage.subtitleRes),
                                                color = theme.textMuted,
                                                fontSize = 11.sp,
                                                lineHeight = 14.sp,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }

                                MemorySaverStrip(
                                    telemetry = telemetry,
                                    theme = theme,
                                    compact = true,
                                    trimming = trimming,
                                    onReclaimClick = { trimming = true }
                                )

                                if (!veryCompactHeight) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Bolt,
                                            contentDescription = null,
                                            tint = theme.warn,
                                            modifier = Modifier
                                                .padding(top = 1.dp)
                                                .size(13.dp)
                                        )
                                        Text(
                                            text = activeTip,
                                            color = theme.textMuted,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        if (!isRustEngine && showLogConsole == 1) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .heightIn(max = paneMaxHeight)
                                    .then(panelModifier(panelShape))
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                            ) {
                                UnifiedLogConsolePane(logs = boundedLogs, theme = theme)
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(max = paneMaxHeight)
                                    .then(panelModifier(panelShape))
                                    .padding(horizontal = 12.dp, vertical = if (compactHeight) 8.dp else 10.dp)
                            ) {
                                UnifiedStagePipeline(
                                    stages = stages,
                                    activeIndex = activeStageIndex,
                                    step = step,
                                    compact = compactHeight,
                                    theme = theme
                                )
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!isRustEngine && showLogConsole == 1) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .widthIn(max = 440.dp)
                                    .then(panelModifier(panelShape))
                                    .padding(10.dp)
                            ) {
                                UnifiedLogConsolePane(logs = boundedLogs, theme = theme)
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 440.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                UnifiedVoxelCore(
                                    step = step,
                                    progress = progressFraction,
                                    orbitAngle = coreOrbit,
                                    glowBreath = glowBreath,
                                    theme = theme,
                                    modifier = Modifier.size(if (compactHeight) 56.dp else 64.dp)
                                )
                                Text(
                                    text = instanceName,
                                    color = theme.text,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "${stringResource(activeStage.titleRes)} · ${(progressFraction * 100).toInt()}%",
                                    color = theme.accentSoft,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                MemorySaverStrip(
                                    telemetry = telemetry,
                                    theme = theme,
                                    compact = true,
                                    trimming = trimming,
                                    onReclaimClick = { trimming = true }
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .then(panelModifier(panelShape))
                                        .padding(10.dp)
                                ) {
                                    UnifiedStagePipeline(
                                        stages = stages,
                                        activeIndex = activeStageIndex,
                                        step = step,
                                        compact = true,
                                        theme = theme
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. BOTTOM PROGRESS & STATUS BAR
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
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
                            Box(
                                modifier = Modifier.size(14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawCircle(
                                        color = theme.accentSoft.copy(alpha = pulseAlpha),
                                        radius = (size.minDimension * 0.24f) * pulseScale
                                    )
                                    drawCircle(
                                        color = lerp(theme.accentSoft, theme.good, glowBreath * 0.5f),
                                        radius = size.minDimension * 0.23f
                                    )
                                }
                            }
                            val displayLog = sanitizeUnifiedBootLine(latestLog).ifBlank {
                                stringResource(
                                    if (isRustEngine) R.string.boot_rust_wait_subtitle
                                    else R.string.boot_preparing_default
                                )
                            }
                            AnimatedContent(
                                targetState = displayLog,
                                transitionSpec = {
                                    (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                                        (fadeOut(tween(160)) + slideOutVertically(tween(160)) { -it / 3 })
                                },
                                label = "wait_status_line",
                                modifier = Modifier.weight(1f)
                            ) { line ->
                                Text(
                                    text = line,
                                    color = theme.textMuted,
                                    fontSize = 10.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (telemetry.totalSavedMb > 0) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.boot_mem_reclaimed, telemetry.totalSavedMb),
                                color = theme.good,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        } else if (elapsedSec >= 25 && !isRustEngine) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (elapsedSec >= 60) {
                                    stringResource(R.string.boot_emergency_active)
                                } else {
                                    stringResource(R.string.boot_loading_assets)
                                },
                                color = theme.warn,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    UnifiedProgressBar(
                        progress = progressFraction,
                        glowBreath = glowBreath,
                        theme = theme,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                    )
                }
            }
            }

            if (isJavaDesktopWindow) {
                DesktopWindowFrame(
                    enabled = true,
                    title = stringResource(R.string.boot_java_desktop_window_title),
                    icon = Icons.Outlined.ViewInAr,
                    subtitle = "$instanceName · ${if (mcVersion.isNotBlank()) mcVersion else cleanLoader}",
                    statusText = "${(progressFraction * 100).toInt()}% · $cleanLoader · $elapsedText",
                    onClose = { if (showClose) onClose() },
                    modifier = Modifier
                        .widthIn(max = 860.dp)
                        .fillMaxSize()
                ) {
                    waitingBody()
                }
            } else {
                waitingBody()
            }
        }
    }
}

@Composable
fun RustLaunchWaitingOverlay(
    state: RustLaunchWaitState,
    onCancel: () -> Unit = { RustMemoryManager.clearLaunchWaitState() }
) {
    GameLoadingOverlay(
        visible = state.visible && ApkEngineConfig.rustWaitingScreenEnabled,
        instanceName = state.instanceName.ifBlank { "Minecraft Rust" },
        latestLog = state.statusText,
        onClose = onCancel,
        showClose = true,
        mcVersion = state.mcVersion,
        loader = "horizon",
        forcedStageIndex = state.stageIndex,
        forcedProgress = state.progress
    )
}

@Composable
private fun MemorySaverStrip(
    telemetry: RustMemoryTelemetry,
    theme: WaitingTheme,
    compact: Boolean,
    trimming: Boolean,
    onReclaimClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val saverColor = if (telemetry.saverActive) theme.good else theme.textMuted
    val pressureColor = when {
        telemetry.lowMemory -> theme.danger
        telemetry.devicePressureFraction > 0.78f -> theme.warn
        else -> theme.good
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.card)
            .border(1.dp, theme.border, shape)
            .padding(horizontal = 10.dp, vertical = if (compact) 4.dp else 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Memory,
                    contentDescription = null,
                    tint = saverColor,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(
                        if (telemetry.saverActive) R.string.boot_mem_saver_active else R.string.boot_mem_saver_off
                    ),
                    color = saverColor,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (telemetry.trimCount > 0) {
                    Text(
                        text = "• " + stringResource(R.string.boot_mem_trims_label, telemetry.trimCount),
                        color = theme.textMuted,
                        fontSize = 9.5.sp,
                        maxLines = 1
                    )
                }
                Text(
                    text = "• ${telemetry.backendLabel}",
                    color = if (telemetry.nativeLoaded) theme.good else theme.textMuted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(enabled = !trimming, onClick = onReclaimClick)
                    .testTag("waiting_free_ram_button"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(theme.accent.copy(alpha = 0.16f))
                        .border(1.dp, theme.accentSoft.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CleaningServices,
                        contentDescription = stringResource(R.string.boot_mem_free_ram_cd),
                        tint = theme.accentSoft,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.boot_mem_free_ram_btn),
                        color = theme.accentSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MemoryMetricChip(
                label = stringResource(R.string.boot_mem_heap_label),
                value = "${telemetry.appUsedMb}/${telemetry.appMaxMb} MB",
                accent = theme.accentSoft,
                mutedColor = theme.textMuted,
                modifier = Modifier.weight(1f)
            )
            MemoryMetricChip(
                label = stringResource(R.string.boot_mem_device_label),
                value = if (telemetry.deviceAvailMb > 0) "${telemetry.deviceAvailMb} MB" else "—",
                accent = pressureColor,
                mutedColor = theme.textMuted,
                modifier = Modifier.weight(1f)
            )
            MemoryMetricChip(
                label = stringResource(R.string.boot_mem_cache_label),
                value = if (telemetry.cacheBudgetMib > 0) "${telemetry.cacheBudgetMib} MiB" else "Auto",
                accent = theme.good,
                mutedColor = theme.textMuted,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MemoryMetricChip(
    label: String,
    value: String,
    accent: Color,
    mutedColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            color = mutedColor,
            fontSize = 9.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = accent,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun UnifiedVoxelCore(
    step: Int,
    progress: Float,
    orbitAngle: Float,
    glowBreath: Float,
    theme: WaitingTheme,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val ringRadius = minOf(w, h) * 0.43f

            // Ambient breathing glow aura behind the core
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(theme.accentSoft.copy(alpha = 0.22f * glowBreath), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = minOf(w, h) * 0.56f
                ),
                radius = minOf(w, h) * 0.56f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = theme.border.copy(alpha = 0.65f),
                radius = ringRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx())
            )
            drawArc(
                color = theme.accentSoft.copy(alpha = 0.24f * glowBreath),
                startAngle = -90f + orbitAngle,
                sweepAngle = (progress * 300f).coerceIn(50f, 320f),
                useCenter = false,
                topLeft = Offset(cx - ringRadius, cy - ringRadius),
                size = Size(ringRadius * 2f, ringRadius * 2f),
                style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(theme.accentDeep, theme.accent, theme.accentSoft, theme.accentDeep)
                ),
                startAngle = -90f + orbitAngle,
                sweepAngle = (progress * 300f).coerceIn(50f, 320f),
                useCenter = false,
                topLeft = Offset(cx - ringRadius, cy - ringRadius),
                size = Size(ringRadius * 2f, ringRadius * 2f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )
            val orbitAngleRad = Math.toRadians((-90.0 + orbitAngle))
            val orbCenter = Offset(
                cx + (ringRadius * cos(orbitAngleRad)).toFloat(),
                cy + (ringRadius * sin(orbitAngleRad)).toFloat()
            )
            drawCircle(
                color = theme.good.copy(alpha = 0.35f * glowBreath),
                radius = 6.dp.toPx(),
                center = orbCenter
            )
            drawCircle(
                color = theme.good,
                radius = 3.dp.toPx(),
                center = orbCenter
            )

            val r = minOf(w, h) * 0.24f
            val dx = r * 0.866f
            val dy = r * 0.5f

            val topCenter = Offset(cx, cy - r)
            val topRight = Offset(cx + dx, cy - dy)
            val centerPt = Offset(cx, cy)
            val topLeft = Offset(cx - dx, cy - dy)
            val botLeft = Offset(cx - dx, cy + dy)
            val botCenter = Offset(cx, cy + r)
            val botRight = Offset(cx + dx, cy + dy)

            val topFace = Path().apply {
                moveTo(topCenter.x, topCenter.y); lineTo(topRight.x, topRight.y)
                lineTo(centerPt.x, centerPt.y); lineTo(topLeft.x, topLeft.y); close()
            }
            val leftFace = Path().apply {
                moveTo(topLeft.x, topLeft.y); lineTo(centerPt.x, centerPt.y)
                lineTo(botCenter.x, botCenter.y); lineTo(botLeft.x, botLeft.y); close()
            }
            val rightFace = Path().apply {
                moveTo(centerPt.x, centerPt.y); lineTo(topRight.x, topRight.y)
                lineTo(botRight.x, botRight.y); lineTo(botCenter.x, botCenter.y); close()
            }

            drawPath(topFace, brush = Brush.linearGradient(listOf(theme.accent.copy(alpha = 0.72f), theme.accentDeep.copy(alpha = 0.82f))))
            drawPath(leftFace, color = theme.bgMid.copy(alpha = 0.90f))
            drawPath(rightFace, color = theme.bgBottom.copy(alpha = 0.95f))

            val wireStroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            drawPath(topFace, color = theme.accentSoft, style = wireStroke)
            drawPath(leftFace, color = theme.accent.copy(alpha = 0.72f), style = wireStroke)
            drawPath(rightFace, color = theme.accent.copy(alpha = 0.50f), style = wireStroke)
        }
    }
}

@Composable
private fun UnifiedStagePipeline(
    stages: List<UnifiedBootStage>,
    activeIndex: Int,
    step: Int,
    compact: Boolean,
    theme: WaitingTheme
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 6.dp)
    ) {
        Text(
            text = stringResource(R.string.boot_pipeline_header),
            color = theme.accentSoft,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.1.sp
        )
        Column(verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp)) {
            val pulseTransition = rememberInfiniteTransition(label = "pipeline_pulse")
            val stagePulseScale by pulseTransition.animateFloat(
                initialValue = 1f,
                targetValue = 1.65f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "stage_pulse_scale"
            )
            val stagePulseAlpha by pulseTransition.animateFloat(
                initialValue = 0.55f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1150, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "stage_pulse_alpha"
            )
            stages.forEach { stage ->
                val done = stage.index < activeIndex
                val active = stage.index == activeIndex
                val rowBg by animateColorAsState(
                    targetValue = when {
                        active -> theme.accent.copy(alpha = 0.16f)
                        done -> theme.good.copy(alpha = 0.10f)
                        else -> Color.Transparent
                    },
                    animationSpec = tween(280),
                    label = "stage_bg_${stage.index}"
                )
                val rowBorder by animateColorAsState(
                    targetValue = when {
                        active -> theme.accentSoft.copy(alpha = 0.68f)
                        done -> theme.good.copy(alpha = 0.42f)
                        else -> theme.border.copy(alpha = 0.45f)
                    },
                    animationSpec = tween(280),
                    label = "stage_border_${stage.index}"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(rowBg)
                        .border(1.dp, rowBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier.size(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (active) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawCircle(
                                    color = theme.accentSoft.copy(alpha = stagePulseAlpha),
                                    radius = (size.minDimension * 0.34f) * stagePulseScale
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        done -> theme.good.copy(alpha = 0.22f)
                                        active -> theme.accent.copy(alpha = 0.24f)
                                        else -> theme.card
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (done) Icons.Outlined.Check else stage.icon,
                                contentDescription = null,
                                tint = when {
                                    done -> theme.good
                                    active -> theme.accentSoft
                                    else -> theme.textMuted.copy(alpha = 0.65f)
                                },
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(stage.titleRes),
                            color = when {
                                done -> theme.good
                                active -> theme.text
                                else -> theme.textMuted.copy(alpha = 0.72f)
                            },
                            fontSize = if (compact) 11.sp else 11.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!compact && active) {
                            Text(
                                text = stringResource(stage.subtitleRes),
                                color = theme.textMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = when {
                            done -> "OK"
                            active -> when (step % 3) {
                                0 -> "•"
                                1 -> "••"
                                else -> "•••"
                            }
                            else -> ""
                        },
                        color = if (done) theme.good else theme.accentSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.End,
                        modifier = Modifier.widthIn(min = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun UnifiedLogConsolePane(
    logs: List<String>,
    theme: WaitingTheme
) {
    val safeLogs by remember(logs) {
        derivedStateOf {
            try {
                if (logs.isEmpty()) emptyList()
                else java.util.Collections.unmodifiableList(ArrayList(logs))
            } catch (_: ConcurrentModificationException) {
                emptyList()
            } catch (_: IndexOutOfBoundsException) {
                emptyList()
            }
        }
    }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var autoScrollEnabled by remember { mutableStateOf(true) }
    var pendingNewCount by remember { mutableIntStateOf(0) }
    var prevSize by remember { mutableIntStateOf(0) }
    var prevTail by remember { mutableStateOf<String?>(null) }
    var pulseTrigger by remember { mutableIntStateOf(0) }
    var newBatchCount by remember { mutableIntStateOf(0) }

    val isAtBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val total = info.totalItemsCount
            if (total == 0) {
                true
            } else {
                val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: 0
                lastVisible >= total - 2
            }
        }
    }

    // Pause auto-scroll if the user scrolls upward; resume automatically at the bottom.
    LaunchedEffect(listState.isScrollInProgress, isAtBottom) {
        if (listState.isScrollInProgress && !isAtBottom) {
            autoScrollEnabled = false
        } else if (isAtBottom && !autoScrollEnabled) {
            autoScrollEnabled = true
            pendingNewCount = 0
        }
    }

    // Track incoming entries, pulse indicator, and auto-scroll smoothly when following the tail.
    LaunchedEffect(safeLogs) {
        val size = safeLogs.size
        val tail = safeLogs.lastOrNull()
        if (size == 0) {
            prevSize = 0
            prevTail = null
            pendingNewCount = 0
            newBatchCount = 0
            return@LaunchedEffect
        }

        val added = when {
            prevSize == 0 -> 0
            size > prevSize -> size - prevSize
            tail != prevTail -> {
                val prevIdx = prevTail?.let { old ->
                    var found = -1
                    val scanStart = (size - 40).coerceAtLeast(0)
                    for (i in size - 1 downTo scanStart) {
                        if (safeLogs[i] == old) {
                            found = i
                            break
                        }
                    }
                    found
                } ?: -1
                if (prevIdx >= 0 && prevIdx < size - 1) size - 1 - prevIdx else 1
            }
            else -> 0
        }

        val isInitial = prevSize == 0
        prevSize = size
        prevTail = tail

        if (isInitial) {
            listState.scrollToItem(size - 1)
            return@LaunchedEffect
        }

        if (added > 0) {
            newBatchCount = added.coerceAtMost(size)
            pulseTrigger++
            if (autoScrollEnabled) {
                pendingNewCount = 0
                val lastIndex = size - 1
                if (added <= 6) {
                    listState.animateScrollToItem(lastIndex)
                } else {
                    listState.scrollToItem(lastIndex)
                }
            } else {
                pendingNewCount = (pendingNewCount + added).coerceAtMost(999)
            }
        }
    }

    val indicatorPulse = remember { Animatable(0f) }
    LaunchedEffect(pulseTrigger) {
        if (pulseTrigger > 0) {
            indicatorPulse.snapTo(1f)
            indicatorPulse.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing)
            )
        }
    }

    val statusColor by animateColorAsState(
        targetValue = if (autoScrollEnabled) theme.good else theme.warn,
        animationSpec = tween(220),
        label = "console_autoscroll_color"
    )
    val jumpCd = stringResource(R.string.boot_console_jump_latest_cd)

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.boot_console_header),
                color = theme.accentSoft,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.1.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(statusColor.copy(alpha = 0.14f + 0.16f * indicatorPulse.value))
                        .border(0.8.dp, statusColor.copy(alpha = 0.45f + 0.40f * indicatorPulse.value), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .graphicsLayer {
                                val s = 1f + 0.55f * indicatorPulse.value
                                scaleX = s
                                scaleY = s
                            }
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = stringResource(
                            if (autoScrollEnabled) R.string.boot_console_auto_on
                            else R.string.boot_console_auto_paused
                        ),
                        color = statusColor,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        maxLines = 1
                    )
                }
                Text(
                    text = stringResource(R.string.boot_console_lines, safeLogs.size),
                    color = theme.textMuted,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        if (safeLogs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(R.string.boot_waiting_java),
                    color = theme.textMuted,
                    fontSize = 11.sp
                )
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    itemsIndexed(
                        items = safeLogs,
                        contentType = { _, _ -> "log_line" }
                    ) { index, line ->
                        val isNewTail = newBatchCount > 0 && index >= (safeLogs.size - newBatchCount)
                        val isWarn = line.contains("warn", ignoreCase = true) ||
                            line.contains("error", ignoreCase = true) ||
                            line.contains("gagal", ignoreCase = true)
                        AnimatedLogLineRow(
                            line = line,
                            isWarn = isWarn,
                            animateKey = if (isNewTail) pulseTrigger else 0,
                            theme = theme
                        )
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = !autoScrollEnabled && safeLogs.isNotEmpty(),
                    enter = fadeIn(tween(180)) + slideInVertically(tween(200)) { it / 2 },
                    exit = fadeOut(tween(160)) + slideOutVertically(tween(180)) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = jumpCd }
                            .clickable {
                                autoScrollEnabled = true
                                pendingNewCount = 0
                                val target = safeLogs.lastIndex
                                if (target >= 0) {
                                    scope.launch {
                                        listState.animateScrollToItem(target)
                                    }
                                }
                            }
                            .testTag("boot_console_autoscroll_btn"),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(theme.cardElevated.copy(alpha = 0.96f))
                                .border(
                                    1.dp,
                                    if (pendingNewCount > 0) theme.accentSoft.copy(alpha = 0.85f) else theme.border,
                                    RoundedCornerShape(999.dp)
                                )
                                .padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.KeyboardArrowDown,
                                contentDescription = null,
                                tint = if (pendingNewCount > 0) theme.accentSoft else theme.text,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (pendingNewCount > 0) {
                                    stringResource(R.string.boot_console_jump_latest_count, pendingNewCount)
                                } else {
                                    stringResource(R.string.boot_console_jump_latest)
                                },
                                color = if (pendingNewCount > 0) theme.accentSoft else theme.text,
                                fontSize = 10.sp,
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
private fun AnimatedLogLineRow(
    line: String,
    isWarn: Boolean,
    animateKey: Int,
    theme: WaitingTheme
) {
    val reveal = remember(line, animateKey) {
        Animatable(if (animateKey > 0) 0f else 1f)
    }
    LaunchedEffect(reveal) {
        if (reveal.value < 1f) {
            reveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing)
            )
        }
    }
    val highlightAlpha = (1f - reveal.value).coerceIn(0f, 1f) * if (isWarn) 0.16f else 0.12f
    val highlightColor = if (isWarn) theme.warn else theme.accentSoft

    Text(
        text = line,
        color = if (isWarn) theme.warn else theme.textMuted,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = reveal.value
                translationY = (1f - reveal.value) * 6.dp.toPx()
            }
            .drawBehind {
                if (highlightAlpha > 0.005f) {
                    drawRoundRect(
                        color = highlightColor.copy(alpha = highlightAlpha),
                        cornerRadius = CornerRadius(3.dp.toPx())
                    )
                }
            }
            .padding(horizontal = 2.dp)
    )
}

@Composable
private fun WaitingBadge(
    text: String,
    accent: Color,
    cardBg: Color,
    filled: Boolean = false
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (filled) accent.copy(alpha = 0.20f) else cardBg)
            .border(1.dp, accent.copy(alpha = if (filled) 0.65f else 0.35f), RoundedCornerShape(8.dp))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = accent,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.4.sp,
            maxLines = 1
        )
    }
}

@Composable
private fun UnifiedProgressBar(
    progress: Float,
    glowBreath: Float,
    theme: WaitingTheme,
    modifier: Modifier = Modifier
) {
    val clamped = progress.coerceIn(0.05f, 1f)
    val transition = rememberInfiniteTransition(label = "wait_bar")
    val sheen by transition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1450, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wait_bar_sheen"
    )
    Box(
        modifier = modifier
            .drawBehind {
                val trackH = (size.height * 0.68f).coerceAtLeast(6.dp.toPx())
                val trackTop = (size.height - trackH) / 2f
                val corner = CornerRadius(trackH / 2f)
                val fillW = (size.width * clamped).coerceAtLeast(trackH)

                // Soft glowing outer aura halo beneath progress fill
                drawRoundRect(
                    color = theme.accentSoft.copy(alpha = 0.28f * glowBreath),
                    topLeft = Offset(0f, trackTop - 2.dp.toPx()),
                    size = Size(fillW, trackH + 4.dp.toPx()),
                    cornerRadius = CornerRadius((trackH + 4.dp.toPx()) / 2f)
                )

                // Crisp recessed track
                drawRoundRect(
                    color = theme.card,
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width, trackH),
                    cornerRadius = corner
                )
                drawRoundRect(
                    color = theme.border,
                    topLeft = Offset(0f, trackTop),
                    size = Size(size.width, trackH),
                    cornerRadius = corner,
                    style = Stroke(width = 1.dp.toPx())
                )

                // Glowing gradient fill
                drawRoundRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(theme.accentDeep, theme.accent, theme.accentSoft),
                        startX = 0f,
                        endX = fillW
                    ),
                    topLeft = Offset(0f, trackTop),
                    size = Size(fillW, trackH),
                    cornerRadius = corner
                )

                // Smooth sweeping shimmer highlight
                val pulseW = (fillW * 0.30f).coerceAtLeast(20.dp.toPx())
                if (fillW > 8.dp.toPx()) {
                    val startX = (fillW + pulseW) * sheen - pulseW
                    val drawStart = startX.coerceAtLeast(0f)
                    val drawEnd = (startX + pulseW).coerceAtMost(fillW)
                    if (drawEnd > drawStart) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.48f), Color.Transparent),
                                startX = startX,
                                endX = startX + pulseW
                            ),
                            topLeft = Offset(drawStart, trackTop),
                            size = Size(drawEnd - drawStart, trackH),
                            cornerRadius = corner
                        )
                    }
                }

                // Bright pulsing leading-edge spark orb
                val sparkX = fillW.coerceIn(trackH / 2f, size.width - trackH / 2f)
                val sparkY = size.height / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.85f * glowBreath), theme.accentSoft.copy(alpha = 0.35f * glowBreath), Color.Transparent),
                        center = Offset(sparkX, sparkY),
                        radius = trackH * 1.45f
                    ),
                    radius = trackH * 1.45f,
                    center = Offset(sparkX, sparkY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.92f),
                    radius = trackH * 0.28f,
                    center = Offset(sparkX, sparkY)
                )
            }
    )
}

private fun detectUnifiedBootStage(rawLog: String): Int {
    if (rawLog.isBlank()) return 0
    val l = rawLog.lowercase()
    return when {
        l.contains("first graphical") ||
            l.contains("reloading resourcemanager") ||
            l.contains("openal initialized") ||
            l.contains("sound engine started") ||
            l.contains("created:") ||
            l.contains("narrator") ||
            l.contains("backend library: lwjgl") -> 3

        l.contains("vmlauncher") ||
            l.contains("launchjvm") ||
            l.contains("touchcontroller") ||
            l.contains("fabricloader") ||
            l.contains("modlauncher") ||
            l.contains("neoforge") ||
            l.contains("minecraftforge") ||
            l.contains("mixin") ||
            l.contains("setting user") ||
            l.contains("lwjgl") -> 2

        l.contains("render bridge") ||
            l.contains("pre-dlopen") ||
            l.contains("plugin") ||
            l.contains("renderer") ||
            l.contains("surfacechanged") ||
            l.contains("opengl") ||
            l.contains("vulkan") ||
            l.contains("zink") -> 1

        else -> 0
    }
}

private fun sanitizeUnifiedBootLine(line: String): String =
    line.trim()
        .removePrefix("▷")
        .replace(Regex("""^\[\d{2}:\d{2}:\d{2}\]\s*\[[^\]]+\]:\s*"""), "")
        .replace(Regex("""\s+"""), " ")
        .trim()
        .take(78)

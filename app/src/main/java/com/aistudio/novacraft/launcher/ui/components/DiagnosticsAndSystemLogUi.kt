package com.aistudio.novacraft.launcher.ui.components

import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.launch.ForgeFlavor
import com.aistudio.novacraft.launcher.core.utils.CrashAdvisor
import com.aistudio.novacraft.launcher.core.utils.CrashSource
import com.aistudio.novacraft.launcher.core.utils.GameCrashInfo
import com.aistudio.novacraft.launcher.core.utils.LauncherLog
import com.aistudio.novacraft.launcher.core.utils.RecoveryAction
import com.aistudio.novacraft.launcher.core.utils.RecoveryOption
import com.aistudio.novacraft.launcher.ui.theme.Amber
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Collections

private enum class SysLogSource { APP_EVENTS, LOGCAT }
private enum class SysLogLevel { ALL, INFO, WARN, ERROR }

private fun classifyLogLine(line: String): SysLogLevel = when {
    line.contains(" E/") || line.contains("ERROR", ignoreCase = true) ||
        line.contains("Exception") || line.contains("FATAL", ignoreCase = true) ||
        line.contains("Caused by:") -> SysLogLevel.ERROR
    line.contains(" W/") || line.contains("WARN", ignoreCase = true) -> SysLogLevel.WARN
    line.contains(" I/") || line.contains("INFO", ignoreCase = true) -> SysLogLevel.INFO
    else -> SysLogLevel.ALL
}

private fun safeCopyClipboard(context: Context, label: String, text: String) {
    try {
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cb.setPrimaryClip(ClipData.newPlainText(label, text))
    } catch (_: Throwable) {
    }
}

private fun readAvailableRamMb(context: Context): String {
    return try {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val avail = info.availMem / (1024L * 1024L)
        val total = info.totalMem / (1024L * 1024L)
        "$avail / $total MB"
    } catch (_: Throwable) {
        "—"
    }
}

/**
 * Collapsible, scrollable System Log Viewer integrated directly inside Settings.
 */
@Composable
fun SystemLogViewerCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var expanded by remember { mutableStateOf(false) }
    var source by remember { mutableStateOf(SysLogSource.APP_EVENTS) }
    var levelFilter by remember { mutableStateOf(SysLogLevel.ALL) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(false) }
    var rawLines by remember { mutableStateOf<List<String>>(emptyList()) }
    var confirmClear by remember { mutableStateOf(false) }

    LaunchedEffect(expanded, source, reloadTick) {
        if (!expanded) return@LaunchedEffect
        loading = true
        val loaded = withContext(Dispatchers.IO) {
            val text = when (source) {
                SysLogSource.APP_EVENTS -> LauncherLog.recentText(context, sinceMillis = 0L, maxBytes = 128L * 1024L)
                SysLogSource.LOGCAT -> LauncherLog.logcatWarnings(240)
            }
            if (text.isBlank()) {
                emptyList()
            } else {
                Collections.unmodifiableList(text.lineSequence().filter { it.isNotBlank() }.toList().takeLast(260))
            }
        }
        rawLines = loaded
        loading = false
    }

    val filteredLines = remember(rawLines, levelFilter) {
        val result = when (levelFilter) {
            SysLogLevel.ALL -> rawLines
            SysLogLevel.INFO -> rawLines.filter { classifyLogLine(it) == SysLogLevel.INFO }
            SysLogLevel.WARN -> rawLines.filter { classifyLogLine(it) == SysLogLevel.WARN }
            SysLogLevel.ERROR -> rawLines.filter { classifyLogLine(it) == SysLogLevel.ERROR }
        }
        Collections.unmodifiableList(ArrayList(result))
    }

    val listState = rememberLazyListState()
    LaunchedEffect(filteredLines.size, expanded) {
        if (expanded && filteredLines.isNotEmpty()) {
            listState.scrollToItem(filteredLines.lastIndex)
        }
    }

    val cardShape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(AmberUi.Surface, cardShape)
            .border(1.dp, if (expanded) AmberUi.AccentEdge.copy(alpha = 0.55f) else Amber.Line, cardShape)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("settings_syslog_card")
    ) {
        // Header row with expand/collapse pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .clickable { expanded = !expanded }
                .testTag("settings_syslog_toggle"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(AmberUi.Accent.copy(alpha = 0.16f))
                    .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Terminal,
                    contentDescription = null,
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.syslog_card_title),
                    color = Amber.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.syslog_card_subtitle),
                    color = Amber.TextDim,
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(AmberUi.Accent.copy(alpha = if (expanded) 0.24f else 0.14f))
                    .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = stringResource(if (expanded) R.string.syslog_hide_btn else R.string.syslog_show_btn),
                    color = AmberUi.AccentSoft,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Source switcher + action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SysLogChip(
                            label = stringResource(R.string.syslog_source_app),
                            selected = source == SysLogSource.APP_EVENTS,
                            onClick = { source = SysLogSource.APP_EVENTS }
                        )
                        SysLogChip(
                            label = stringResource(R.string.syslog_source_logcat),
                            selected = source == SysLogSource.LOGCAT,
                            onClick = { source = SysLogSource.LOGCAT }
                        )
                    }
                    IconButton(
                        onClick = { reloadTick++ },
                        modifier = Modifier.testTag("settings_syslog_refresh")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.syslog_refresh_cd),
                            tint = Amber.TextDim,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = {
                            if (filteredLines.isNotEmpty()) {
                                safeCopyClipboard(
                                    context,
                                    context.getString(R.string.syslog_card_title),
                                    filteredLines.joinToString("\n")
                                )
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.syslog_copied_toast, filteredLines.size),
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.testTag("settings_syslog_copy")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.syslog_copy_cd),
                            tint = Amber.TextDim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (source == SysLogSource.APP_EVENTS) {
                        IconButton(
                            onClick = { confirmClear = true },
                            modifier = Modifier.testTag("settings_syslog_clear")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = stringResource(R.string.syslog_clear_cd),
                                tint = Amber.DangerSoft,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Severity filter pills + line count
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        SysLogFilterPill(stringResource(R.string.syslog_filter_all), levelFilter == SysLogLevel.ALL, AmberUi.AccentSoft) {
                            levelFilter = SysLogLevel.ALL
                        }
                        SysLogFilterPill(stringResource(R.string.syslog_filter_info), levelFilter == SysLogLevel.INFO, Color(0xFF38BDF8)) {
                            levelFilter = SysLogLevel.INFO
                        }
                        SysLogFilterPill(stringResource(R.string.syslog_filter_warn), levelFilter == SysLogLevel.WARN, Amber.Yellow) {
                            levelFilter = SysLogLevel.WARN
                        }
                        SysLogFilterPill(stringResource(R.string.syslog_filter_error), levelFilter == SysLogLevel.ERROR, Amber.DangerSoft) {
                            levelFilter = SysLogLevel.ERROR
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.syslog_lines_count, filteredLines.size),
                        color = Amber.TextFaint,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }

                // Scrollable dark monospace viewport
                val viewportShape = RoundedCornerShape(12.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 144.dp, max = 248.dp)
                        .clip(viewportShape)
                        .background(Color(0xFF060A14), viewportShape)
                        .border(1.dp, Amber.LineStrong.copy(alpha = 0.7f), viewportShape)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    when {
                        loading -> {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = AmberUi.AccentSoft
                                )
                                Text(
                                    text = stringResource(R.string.syslog_loading),
                                    color = Amber.TextDim,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                        filteredLines.isEmpty() -> {
                            Text(
                                text = stringResource(R.string.syslog_empty),
                                color = Amber.TextFaint,
                                fontSize = 11.5.sp,
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(16.dp)
                            )
                        }
                        else -> {
                            val horizScroll = rememberScrollState()
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(220.dp)
                                    .horizontalScroll(horizScroll),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                itemsIndexed(
                                    items = filteredLines,
                                    contentType = { _, _ -> "syslog_line" }
                                ) { _, line ->
                                    val color = when (classifyLogLine(line)) {
                                        SysLogLevel.ERROR -> Amber.DangerSoft
                                        SysLogLevel.WARN -> Amber.Yellow
                                        SysLogLevel.INFO -> Color(0xFF7DD3FC)
                                        SysLogLevel.ALL -> Amber.TextDim
                                    }
                                    Text(
                                        text = line,
                                        color = color,
                                        fontSize = 10.sp,
                                        lineHeight = 14.sp,
                                        fontFamily = FontFamily.Monospace,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = AmberUi.MenuCard,
            title = {
                Text(
                    text = stringResource(R.string.syslog_clear_confirm_title),
                    color = Amber.Text,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.syslog_clear_confirm_desc),
                    color = Amber.TextDim,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        scope.launch {
                            withContext(Dispatchers.IO) { LauncherLog.clear(context) }
                            Toast.makeText(
                                context,
                                context.getString(R.string.syslog_cleared_toast),
                                Toast.LENGTH_SHORT
                            ).show()
                            reloadTick++
                        }
                    }
                ) {
                    Text(stringResource(R.string.syslog_clear_btn), color = Amber.DangerSoft, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }) {
                    Text(stringResource(R.string.common_cancel), color = Amber.TextDim)
                }
            }
        )
    }
}

@Composable
private fun SysLogChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) AmberUi.Accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.05f),
        animationSpec = tween(180),
        label = "syslog_chip_bg"
    )
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(9.dp))
                .background(bg, RoundedCornerShape(9.dp))
                .border(
                    1.dp,
                    if (selected) AmberUi.AccentEdge.copy(alpha = 0.7f) else Amber.Line,
                    RoundedCornerShape(9.dp)
                )
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Amber.Text else Amber.TextDim,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SysLogFilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(if (selected) accent.copy(alpha = 0.20f) else Color.Transparent, CircleShape)
                .border(1.dp, if (selected) accent.copy(alpha = 0.7f) else Amber.Line, CircleShape)
                .padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (selected) 1f else 0.45f))
            )
            Text(
                text = label,
                color = if (selected) accent else Amber.TextDim,
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

// =================================================================================================
// Redesigned Incident Diagnostics / Error Report UI (replaces legacy AmberCrashPanel layout)
// =================================================================================================

@Composable
internal fun DiagnosticsIncidentScreen(
    info: GameCrashInfo,
    logText: String,
    logFile: File,
    recovery: List<RecoveryOption>,
    recovered: Set<RecoveryAction>,
    onRecover: (RecoveryOption) -> Unit,
    onCopyLog: () -> Unit,
    onShareFile: () -> Unit,
    onClose: () -> Unit,
    onBackToLauncher: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val launcherCrash = info.isLauncherCrash
    val source = remember(info) { CrashAdvisor.sourceOf(info) }
    val severityColor = when (source) {
        CrashSource.LAUNCHER -> Amber.DangerSoft
        CrashSource.MEMORY -> Amber.Yellow
        CrashSource.GRAPHICS -> AmberUi.AccentSoft
        CrashSource.GAME_OR_MODS -> Color(0xFFF59E0B)
        CrashSource.UNKNOWN -> Amber.DangerSoft
    }
    val severityIcon = when (source) {
        CrashSource.LAUNCHER -> Icons.Outlined.BugReport
        CrashSource.MEMORY -> Icons.Outlined.Memory
        CrashSource.GRAPHICS -> Icons.Outlined.Tune
        CrashSource.GAME_OR_MODS -> Icons.Outlined.Extension
        CrashSource.UNKNOWN -> Icons.Outlined.HelpOutline
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0=Overview, 1=Stack Trace, 2=System
    var recentEvents by remember { mutableStateOf<List<String>>(emptyList()) }
    var ramLabel by remember { mutableStateOf("—") }
    LaunchedEffect(activeTab) {
        if (activeTab == 2 && recentEvents.isEmpty()) {
            val loaded = withContext(Dispatchers.IO) {
                ramLabel = readAvailableRamMb(context)
                val raw = try {
                    LauncherLog.recentText(context, 0L, 24L * 1024L)
                } catch (_: Throwable) {
                    ""
                }
                if (raw.isBlank()) emptyList()
                else Collections.unmodifiableList(raw.lineSequence().filter { it.isNotBlank() }.toList().takeLast(60))
            }
            recentEvents = loaded
        }
    }

    val beaconTransition = rememberInfiniteTransition(label = "incident_beacon")
    val beaconAlpha by beaconTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "beacon_alpha"
    )

    val traceLines = remember(logText) {
        val trimmed = if (logText.length > 16_000) logText.takeLast(16_000) else logText
        Collections.unmodifiableList(trimmed.lineSequence().toList())
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        0f to Color(0xFF0A0D16),
                        0.45f to Color(0xFF070A11),
                        1f to Color(0xFF04060B)
                    )
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(severityColor.copy(alpha = 0.16f), Color.Transparent),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.maxDimension * 0.48f
                    ),
                    center = Offset(size.width * 0.5f, 0f),
                    radius = size.maxDimension * 0.48f
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Refreshed Frosted Incident Header Card with Severity Medallion
        val headerShape = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(severityColor.copy(alpha = 0.14f), Color(0xCC0F1624))
                    ),
                    headerShape
                )
                .border(1.dp, severityColor.copy(alpha = 0.34f), headerShape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (onBackToLauncher != null) {
                IconButton(
                    onClick = onBackToLauncher,
                    modifier = Modifier.testTag("crash_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.crash_back_to_launcher),
                        tint = Amber.Text,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(severityColor.copy(alpha = 0.18f))
                        .border(1.dp, severityColor.copy(alpha = 0.58f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = severityIcon,
                        contentDescription = null,
                        tint = severityColor.copy(alpha = beaconAlpha.coerceAtLeast(0.72f)),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(severityColor.copy(alpha = beaconAlpha))
                        )
                        Text(
                            text = stringResource(R.string.crash_v2_eyebrow),
                            color = severityColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            maxLines = 1
                        )
                    }
                    Text(
                        text = if (launcherCrash) {
                            stringResource(R.string.crash_banner_launcher_title)
                        } else {
                            "${info.instanceName} · MC ${info.mcVersion}"
                        },
                        color = Amber.Text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(severityColor.copy(alpha = 0.18f), CircleShape)
                    .border(1.dp, severityColor.copy(alpha = 0.55f), CircleShape)
                    .padding(horizontal = 9.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (launcherCrash) {
                        stringResource(R.string.crash_banner_badge_app)
                    } else {
                        stringResource(R.string.crash_banner_badge_exit, info.exitCode)
                    },
                    color = severityColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier.testTag("crash_close_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.crash_close_report_cd),
                    tint = Amber.Text,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 2. Adaptive Workspace (Two-column on wide/landscape, stacked tabs on portrait)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val isWide = maxWidth >= 620.dp

            val heroCard: @Composable () -> Unit = {
                IncidentHeroCard(
                    info = info,
                    source = source,
                    severityColor = severityColor,
                    severityIcon = severityIcon
                )
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.92f)
                            .fillMaxHeight()
                            .clipToBounds()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        heroCard()
                        IncidentRecoveryList(
                            launcherCrash = launcherCrash,
                            recovery = recovery,
                            recovered = recovered,
                            onRecover = onRecover
                        )
                    }
                    Column(
                        modifier = Modifier
                            .weight(1.08f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IncidentSegmentedTabs(
                            activeTab = activeTab,
                            includeOverview = false,
                            onSelect = { activeTab = it }
                        )
                        val rightTab = if (activeTab == 2) 2 else 1
                        AnimatedContent(
                            targetState = rightTab,
                            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                            modifier = Modifier.weight(1f),
                            label = "incident_right_tab"
                        ) { tab ->
                            if (tab == 2) {
                                IncidentSystemPanel(
                                    ramLabel = ramLabel,
                                    recentEvents = recentEvents
                                )
                            } else {
                                IncidentTraceConsole(
                                    lines = traceLines,
                                    logFile = logFile
                                )
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    heroCard()
                    IncidentSegmentedTabs(
                        activeTab = activeTab,
                        includeOverview = true,
                        onSelect = { activeTab = it }
                    )
                    AnimatedContent(
                        targetState = activeTab,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        label = "incident_tab_body"
                    ) { tab ->
                        when (tab) {
                            1 -> IncidentTraceConsole(lines = traceLines, logFile = logFile)
                            2 -> IncidentSystemPanel(ramLabel = ramLabel, recentEvents = recentEvents)
                            else -> Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IncidentRecoveryList(
                                    launcherCrash = launcherCrash,
                                    recovery = recovery,
                                    recovered = recovered,
                                    onRecover = onRecover
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Pinned Action Footer Dock (always visible, never buried)
        val dockShape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(dockShape)
                .background(Color(0xFF0E1422), dockShape)
                .border(1.dp, Amber.LineStrong.copy(alpha = 0.7f), dockShape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IncidentFooterButton(
                label = stringResource(R.string.crash_share_file),
                icon = Icons.Outlined.Share,
                primary = true,
                accent = severityColor,
                onClick = onShareFile,
                modifier = Modifier
                    .weight(1f)
                    .testTag("crash_share_file_button")
            )
            IncidentFooterButton(
                label = stringResource(R.string.crash_copy_log),
                icon = Icons.Outlined.ContentCopy,
                primary = false,
                accent = Amber.Text,
                onClick = onCopyLog,
                modifier = Modifier
                    .weight(1f)
                    .testTag("crash_copy_log_button")
            )
        }
    }
}

@Composable
private fun IncidentHeroCard(
    info: GameCrashInfo,
    source: CrashSource,
    severityColor: Color,
    severityIcon: ImageVector
) {
    val shape = RoundedCornerShape(18.dp)
    val launcherCrash = info.isLauncherCrash
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(severityColor.copy(alpha = 0.14f), Color(0xFF0C1220))
                ),
                shape
            )
            .border(1.dp, severityColor.copy(alpha = 0.38f), shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(severityColor.copy(alpha = 0.18f))
                    .border(1.5.dp, severityColor.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = severityIcon,
                    contentDescription = null,
                    tint = severityColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = incidentSourceLabel(source),
                    color = Amber.Text,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = incidentSourceDetail(source),
                    color = Amber.TextDim,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Compact Telemetry Readout Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TelemetryBadge(
                label = stringResource(R.string.crash_v2_chip_type),
                value = stringResource(if (launcherCrash) R.string.crash_v2_type_app else R.string.crash_v2_type_game),
                accent = severityColor
            )
            if (!launcherCrash) {
                TelemetryBadge(
                    label = stringResource(R.string.crash_v2_chip_version),
                    value = info.mcVersion,
                    accent = AmberUi.AccentSoft
                )
                TelemetryBadge(
                    label = stringResource(R.string.crash_v2_chip_exit),
                    value = info.exitCode.toString(),
                    accent = severityColor
                )
                if (!info.loader.equals("vanilla", ignoreCase = true)) {
                    val loaderName = ForgeFlavor.label(info.loader)
                    TelemetryBadge(
                        label = stringResource(R.string.crash_v2_chip_loader),
                        value = "$loaderName ${info.loaderVersion.orEmpty()}".trim(),
                        accent = Color(0xFF38BDF8)
                    )
                }
                if (info.installedMods.isNotEmpty()) {
                    TelemetryBadge(
                        label = stringResource(R.string.crash_v2_chip_mods),
                        value = info.installedMods.size.toString(),
                        accent = Amber.Yellow
                    )
                }
                if (!info.graphicsInfo.isNullOrBlank()) {
                    TelemetryBadge(
                        label = stringResource(R.string.crash_v2_chip_graphics),
                        value = info.graphicsInfo,
                        accent = Amber.Good
                    )
                }
            }
        }
    }
}

@Composable
private fun TelemetryBadge(label: String, value: String, accent: Color) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = Modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.30f), shape)
            .border(1.dp, accent.copy(alpha = 0.28f), shape)
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = Amber.TextFaint,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
        Text(
            text = value,
            color = Amber.Text,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}

@Composable
private fun IncidentSegmentedTabs(
    activeTab: Int,
    includeOverview: Boolean,
    onSelect: (Int) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF0C111E), shape)
            .border(1.dp, Amber.Line, shape)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (includeOverview) {
            IncidentTabItem(
                label = stringResource(R.string.crash_v2_tab_overview),
                icon = Icons.Outlined.WarningAmber,
                selected = activeTab == 0,
                onClick = { onSelect(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("crash_tab_explain")
            )
        }
        IncidentTabItem(
            label = stringResource(R.string.crash_v2_tab_trace),
            icon = Icons.Outlined.Terminal,
            selected = if (includeOverview) activeTab == 1 else activeTab != 2,
            onClick = { onSelect(1) },
            modifier = Modifier
                .weight(1f)
                .testTag("crash_tab_log")
        )
        IncidentTabItem(
            label = stringResource(R.string.crash_v2_tab_system),
            icon = Icons.Outlined.Description,
            selected = activeTab == 2,
            onClick = { onSelect(2) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun IncidentTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .background(if (selected) AmberUi.Accent else Color.Transparent, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color.White else Amber.TextDim,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            color = if (selected) Color.White else Amber.TextDim,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IncidentRecoveryList(
    launcherCrash: Boolean,
    recovery: List<RecoveryOption>,
    recovered: Set<RecoveryAction>,
    onRecover: (RecoveryOption) -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AmberUi.Surface, shape)
            .border(1.dp, Amber.Line, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.crash_v2_quick_actions),
            color = AmberUi.AccentSoft,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.sp
        )
        if (launcherCrash || recovery.isEmpty()) {
            Text(
                text = stringResource(R.string.crash_v2_no_recovery),
                color = Amber.TextDim,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        } else {
            recovery.forEachIndexed { index, option ->
                val done = option.action in recovered
                val stepShape = RoundedCornerShape(12.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(stepShape)
                        .background(
                            if (done) Amber.Good.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.04f),
                            stepShape
                        )
                        .border(
                            1.dp,
                            if (done) Amber.Good.copy(alpha = 0.48f) else Amber.Line,
                            stepShape
                        )
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (done) Amber.Good.copy(alpha = 0.22f) else AmberUi.Accent.copy(alpha = 0.20f)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.crash_v2_step_label, index + 1),
                                color = if (done) Amber.Good else AmberUi.AccentSoft,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = option.detail,
                            color = Amber.TextDim,
                            fontSize = 11.5.sp,
                            lineHeight = 15.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    AmberButton(
                        text = if (done) stringResource(R.string.crash_recovery_applied) else option.label,
                        onClick = { onRecover(option) },
                        style = if (index == 0 && !done) AmberButtonStyle.Primary else AmberButtonStyle.Ghost,
                        enabled = !done,
                        height = 38.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("crash_recovery_${option.action.name}")
                    )
                }
            }
            if (recovered.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = Amber.Good,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = stringResource(R.string.crash_recovery_done),
                        color = Amber.Good,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun IncidentTraceConsole(
    lines: List<String>,
    logFile: File
) {
    var errorsOnly by remember { mutableStateOf(false) }
    val shownLines = remember(lines, errorsOnly) {
        val list = if (errorsOnly) {
            lines.filter { classifyLogLine(it) == SysLogLevel.ERROR || classifyLogLine(it) == SysLogLevel.WARN }
        } else {
            lines
        }
        Collections.unmodifiableList(ArrayList(list))
    }
    val shape = RoundedCornerShape(16.dp)
    val fileName = remember(logFile) {
        if (logFile.name.isNotBlank() && logFile.exists()) logFile.name else "latestlog.txt"
    }
    val horizScroll = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(shape)
            .background(Color(0xFF04070E), shape)
            .border(1.dp, Amber.LineStrong, shape)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0C1220))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Terminal,
                    contentDescription = null,
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = fileName,
                    color = Amber.Text,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.crash_v2_lines_badge, shownLines.size),
                    color = Amber.TextFaint,
                    fontSize = 9.5.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SysLogFilterPill(
                    label = stringResource(R.string.crash_v2_filter_full),
                    selected = !errorsOnly,
                    accent = AmberUi.AccentSoft
                ) { errorsOnly = false }
                SysLogFilterPill(
                    label = stringResource(R.string.crash_v2_filter_errors),
                    selected = errorsOnly,
                    accent = Amber.DangerSoft
                ) { errorsOnly = true }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Amber.Line)
        )
        if (shownLines.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.crash_v2_no_error_lines),
                    color = Amber.TextFaint,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(horizScroll)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(
                    items = shownLines,
                    contentType = { _, _ -> "trace_line" }
                ) { idx, line ->
                    val lvl = classifyLogLine(line)
                    val color = when (lvl) {
                        SysLogLevel.ERROR -> Amber.DangerSoft
                        SysLogLevel.WARN -> Amber.Yellow
                        SysLogLevel.INFO -> Color(0xFF93C5FD)
                        SysLogLevel.ALL -> Amber.TextDim
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "%3d".format(idx + 1),
                            color = Amber.TextFaint.copy(alpha = 0.65f),
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = line,
                            color = color,
                            fontSize = 10.5.sp,
                            lineHeight = 14.5.sp,
                            fontFamily = FontFamily.Monospace,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IncidentSystemPanel(
    ramLabel: String,
    recentEvents: List<String>
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(AmberUi.Surface, shape)
                .border(1.dp, Amber.Line, shape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IncidentSpecRow(stringResource(R.string.crash_v2_system_device), "${Build.MANUFACTURER} ${Build.MODEL}")
            IncidentSpecRow(stringResource(R.string.crash_v2_system_android), "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
            IncidentSpecRow(stringResource(R.string.crash_v2_system_arch), Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "—" })
            IncidentSpecRow(stringResource(R.string.crash_v2_system_memory), ramLabel)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xFF060A14), shape)
                .border(1.dp, Amber.Line, shape)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = stringResource(R.string.crash_v2_events_header),
                color = AmberUi.AccentSoft,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp
            )
            if (recentEvents.isEmpty()) {
                Text(
                    text = stringResource(R.string.crash_v2_events_empty),
                    color = Amber.TextFaint,
                    fontSize = 11.sp
                )
            } else {
                val horizScroll = rememberScrollState()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(horizScroll),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    recentEvents.forEach { line ->
                        val color = when (classifyLogLine(line)) {
                            SysLogLevel.ERROR -> Amber.DangerSoft
                            SysLogLevel.WARN -> Amber.Yellow
                            else -> Amber.TextDim
                        }
                        Text(
                            text = line,
                            color = color,
                            fontSize = 9.5.sp,
                            lineHeight = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IncidentSpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = Amber.TextFaint, fontSize = 11.5.sp)
        Text(
            text = value,
            color = Amber.Text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun IncidentFooterButton(
    label: String,
    icon: ImageVector,
    primary: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(shape)
                .background(if (primary) accent else Color.White.copy(alpha = 0.06f), shape)
                .border(
                    1.dp,
                    if (primary) accent else Amber.LineStrong,
                    shape
                )
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (primary) Color(0xFF0A0D16) else Amber.Text,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = if (primary) Color(0xFF0A0D16) else Amber.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun incidentSourceLabel(source: CrashSource): String = when (source) {
    CrashSource.LAUNCHER -> stringResource(R.string.crash_source_launcher_label)
    CrashSource.MEMORY -> stringResource(R.string.crash_source_memory_label)
    CrashSource.GRAPHICS -> stringResource(R.string.crash_source_graphics_label)
    CrashSource.GAME_OR_MODS -> stringResource(R.string.crash_source_mods_label)
    CrashSource.UNKNOWN -> stringResource(R.string.crash_source_unknown_label)
}

@Composable
private fun incidentSourceDetail(source: CrashSource): String = when (source) {
    CrashSource.LAUNCHER -> stringResource(R.string.crash_source_launcher_detail)
    CrashSource.MEMORY -> stringResource(R.string.crash_source_memory_detail)
    CrashSource.GRAPHICS -> stringResource(R.string.crash_source_graphics_detail)
    CrashSource.GAME_OR_MODS -> stringResource(R.string.crash_source_mods_detail)
    CrashSource.UNKNOWN -> stringResource(R.string.crash_source_unknown_detail)
}

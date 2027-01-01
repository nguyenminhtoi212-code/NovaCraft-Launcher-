package com.aistudio.novacraft.launcher.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Launch
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Celebration
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.mods.RustSettingsStore
import com.aistudio.novacraft.launcher.core.utils.Instance
import com.aistudio.novacraft.launcher.core.utils.LauncherSettings
import com.aistudio.novacraft.launcher.core.utils.MediaBroadcastMonitor
import com.aistudio.novacraft.launcher.ui.components.DesktopResizableDivider
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlinx.coroutines.delay

/**
 * Full Desktop Mode home environment:
 * - Resizable & sortable instance shortcut grid with marquee selection, double-tap launch, and context menus.
 * - Blank-desktop long-press context menu (create instance, sort, icon size, widgets, festive FX, theme, settings).
 * - Toggleable translucent widgets (live Clock/Date, real RAM/CPU/Battery System Monitor, zero-permission Now Playing/Lyrics, Sticky Note).
 * - Searchable Start Menu flyout, taskbar pinned instances, and interactive System Tray Control Center.
 * - Optional seasonal festive overlay (paused automatically under Battery Saver).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopHomeScreen(
    instances: List<Instance>,
    selectedInstance: Instance?,
    seasonalEffects: Boolean,
    batterySaver: Boolean,
    showWidgets: Boolean = true,
    iconSize: String = "medium",
    sortMode: String = "name",
    pinnedIdsJson: String = "[]",
    stickyNote: String = "",
    graphThemeId: String = "accent",
    widgetPanelWidthDp: Int = 240,
    showPerformanceHud: Boolean = true,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit = {},
    onSelectInstance: (Instance) -> Unit,
    onLaunchInstance: (Instance) -> Unit,
    onCreateInstance: () -> Unit,
    onOpenMods: () -> Unit,
    onOpenContent: (Instance) -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit = {},
    startInset: Dp,
    endInset: Dp,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val rustSettings by RustSettingsStore.settings.collectAsState()
    val nowPlaying by MediaBroadcastMonitor.track.collectAsState()

    var localWidgetWidthDp by remember(widgetPanelWidthDp) {
        mutableFloatStateOf(widgetPanelWidthDp.toFloat().coerceIn(196f, 340f))
    }

    var selectedIds by remember { mutableStateOf(selectedInstance?.id?.let { setOf(it) } ?: emptySet()) }
    var startMenuOpen by remember { mutableStateOf(false) }
    var controlCenterOpen by remember { mutableStateOf(false) }
    var contextMenuForId by remember { mutableStateOf<String?>(null) }
    var desktopContextOpen by remember { mutableStateOf(false) }
    var showNoteEditor by remember { mutableStateOf(false) }

    // Marquee selection state (in root coordinates so grid padding/scroll never shifts hit-boxes)
    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    var workspaceRootOrigin by remember { mutableStateOf(Offset.Zero) }
    val itemBounds = remember { mutableMapOf<String, Rect>() }

    // Real system clock, RAM, CPU, battery telemetry & rolling graph history
    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var telemetry by remember { mutableStateOf(readDesktopTelemetrySnapshot(context)) }
    var ramHistory by remember { mutableStateOf(List(4) { telemetry.ramRatio }) }
    var batteryHistory by remember { mutableStateOf(List(4) { telemetry.batteryRatio }) }
    var snowPhase by remember { mutableFloatStateOf(0f) }

    // Acquire zero-permission music broadcast monitor only while Desktop widgets are visible
    DisposableEffect(context, showWidgets, rustSettings.lyricsEnabled) {
        if (showWidgets) {
            MediaBroadcastMonitor.acquire(context, fetchLyrics = rustSettings.lyricsEnabled)
        }
        onDispose {
            if (showWidgets) {
                MediaBroadcastMonitor.release(context)
            }
        }
    }

    val sampleIntervalMs = if (batterySaver) 10_000L else 2_500L
    LaunchedEffect(sampleIntervalMs) {
        val clockFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("EEE, dd/MM/yyyy", Locale.getDefault())
        while (true) {
            val now = Date()
            clockText = clockFmt.format(now)
            dateText = dateFmt.format(now)
            val snap = readDesktopTelemetrySnapshot(context)
            telemetry = snap
            ramHistory = appendHistorySample(ramHistory, snap.ramRatio)
            batteryHistory = appendHistorySample(batteryHistory, snap.batteryRatio)
            delay(sampleIntervalMs)
        }
    }

    val showFestive = seasonalEffects && !batterySaver
    LaunchedEffect(showFestive) {
        if (!showFestive) return@LaunchedEffect
        while (true) {
            snowPhase = (snowPhase + 0.015f) % 1f
            delay(60L)
        }
    }

    val pinnedIds = remember(pinnedIdsJson) { DesktopPinnedStore.decode(pinnedIdsJson) }
    val pinnedInstances = remember(instances, pinnedIds) {
        pinnedIds.mapNotNull { id -> instances.firstOrNull { it.id == id } }
    }
    val sortedInstances = remember(instances, sortMode) {
        when (sortMode) {
            "recent" -> instances.sortedByDescending { it.createdTime }
            else -> instances.sortedBy { it.name.lowercase(Locale.getDefault()) }
        }
    }

    val iconBoxDp = when (iconSize) {
        "small" -> 44.dp
        "large" -> 66.dp
        else -> 54.dp
    }
    val iconGlyphDp = when (iconSize) {
        "small" -> 24.dp
        "large" -> 36.dp
        else -> 30.dp
    }

    val graphTheme = remember(graphThemeId) { DesktopGraphTheme.fromId(graphThemeId) }
    val ramGraphColor = graphTheme.resolveRamColor(AmberUi.Accent)
    val batGraphColor = graphTheme.batteryColor

    val handleCleanRam: () -> Unit = {
        val freedMb = freeDesktopRamMb(context)
        val snap = readDesktopTelemetrySnapshot(context)
        telemetry = snap
        ramHistory = appendHistorySample(ramHistory, snap.ramRatio)
        Toast.makeText(
            context,
            context.getString(R.string.desktop_ram_cleaned_toast, freedMb),
            Toast.LENGTH_SHORT
        ).show()
    }

    val togglePinInstance: (String) -> Unit = { id ->
        val next = if (id in pinnedIds) pinnedIds - id else (pinnedIds + id).take(6)
        onUpdateSettings { it.copy(desktopPinnedIdsJson = DesktopPinnedStore.encode(next)) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(
                WindowInsets.displayCutout.only(WindowInsetsSides.Vertical)
                    .union(WindowInsets.statusBars.only(WindowInsetsSides.Top))
                    .union(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
            )
    ) {
        val rootMaxWidth = maxWidth
        val rootMaxHeight = maxHeight
        val maxFlyoutHeight = (rootMaxHeight - 72.dp).coerceAtLeast(180.dp)
        val maxFlyoutWidth = (rootMaxWidth - startInset - endInset - 20.dp).coerceAtLeast(240.dp)

        // 1. Main desktop workspace (icons + optional side widgets)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = startInset, end = endInset, bottom = 54.dp)
                .onGloballyPositioned { coords ->
                    workspaceRootOrigin = coords.positionInRoot()
                }
                .pointerInput(sortedInstances) {
                    detectDragGestures(
                        onDragStart = { start ->
                            startMenuOpen = false
                            controlCenterOpen = false
                            dragStart = start
                            dragCurrent = start
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val cur = change.position
                            dragCurrent = cur
                            val s = dragStart ?: return@detectDragGestures
                            val rootMarquee = Rect(
                                left = workspaceRootOrigin.x + min(s.x, cur.x),
                                top = workspaceRootOrigin.y + min(s.y, cur.y),
                                right = workspaceRootOrigin.x + max(s.x, cur.x),
                                bottom = workspaceRootOrigin.y + max(s.y, cur.y)
                            )
                            selectedIds = itemBounds.entries
                                .filter { (_, r) -> r.overlaps(rootMarquee) }
                                .map { it.key }
                                .toSet()
                        },
                        onDragEnd = {
                            dragStart = null
                            dragCurrent = null
                        },
                        onDragCancel = {
                            dragStart = null
                            dragCurrent = null
                        }
                    )
                }
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        selectedIds = emptySet()
                        startMenuOpen = false
                        controlCenterOpen = false
                    },
                    onLongClick = {
                        startMenuOpen = false
                        controlCenterOpen = false
                        desktopContextOpen = true
                    }
                )
        ) {
            val wideEnoughForSideWidgets = showWidgets && maxWidth >= 640.dp
            val maxAllowedWidgetDp = (maxWidth.value - 320f).coerceIn(196f, 340f)
            val widgetColumnWidth = localWidgetWidthDp.coerceIn(196f, maxAllowedWidgetDp).dp
            val iconAreaWidth = if (wideEnoughForSideWidgets) maxWidth - widgetColumnWidth - 20.dp else maxWidth
            val minCellWidth = when (iconSize) {
                "small" -> 76.dp
                "large" -> 112.dp
                else -> 92.dp
            }
            val columns = (iconAreaWidth / minCellWidth).toInt().coerceIn(3, 8)

            Row(modifier = Modifier.fillMaxSize()) {
                // Instance shortcuts grid
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    if (sortedInstances.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp))
                                .padding(horizontal = 24.dp, vertical = 18.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.desktop_no_instances),
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    textAlign = TextAlign.Center
                                )
                                AmberPillButton(
                                    text = stringResource(R.string.desktop_create_action),
                                    icon = Icons.Outlined.Add,
                                    onClick = onCreateInstance,
                                    filled = true
                                )
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(columns),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(sortedInstances, key = { it.id }) { inst ->
                                val isSelected = inst.id in selectedIds
                                val isPinned = inst.id in pinnedIds
                                val blockColor = instanceLoaderColor(inst)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(iconBoxDp + 52.dp)
                                        .onGloballyPositioned { coords ->
                                            itemBounds[inst.id] = coords.boundsInRoot()
                                        }
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(
                                            if (isSelected) AmberUi.Accent.copy(alpha = 0.34f)
                                            else Color.Transparent,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) AmberUi.AccentEdge.copy(alpha = 0.85f)
                                            else Color.Transparent,
                                            RoundedCornerShape(12.dp)
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                selectedIds = setOf(inst.id)
                                                startMenuOpen = false
                                                controlCenterOpen = false
                                                onSelectInstance(inst)
                                            },
                                            onDoubleClick = {
                                                selectedIds = setOf(inst.id)
                                                onSelectInstance(inst)
                                                onLaunchInstance(inst)
                                            },
                                            onLongClick = {
                                                selectedIds = setOf(inst.id)
                                                onSelectInstance(inst)
                                                contextMenuForId = inst.id
                                            }
                                        )
                                        .testTag("desktop_icon_${inst.id}")
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(modifier = Modifier.size(iconBoxDp)) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(Color(0xFF1F242D).copy(alpha = 0.9f))
                                                    .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.ViewInAr,
                                                    contentDescription = inst.name,
                                                    tint = blockColor,
                                                    modifier = Modifier.size(iconGlyphDp)
                                                )
                                            }
                                            // Shortcut arrow badge
                                            Box(
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .align(Alignment.BottomStart)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color.White)
                                                    .border(0.8.dp, Color(0xFF1F2937), RoundedCornerShape(4.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Outlined.Launch,
                                                    contentDescription = null,
                                                    tint = Color(0xFF2563EB),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                            if (isPinned) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .align(Alignment.TopEnd)
                                                        .clip(CircleShape)
                                                        .background(AmberUi.Accent),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.PushPin,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(10.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = inst.name,
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                            lineHeight = 14.sp,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = contextMenuForId == inst.id,
                                        onDismissRequest = { contextMenuForId = null }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.desktop_play_action)) },
                                            leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                                            onClick = {
                                                contextMenuForId = null
                                                onLaunchInstance(inst)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.desktop_manage_action)) },
                                            leadingIcon = { Icon(Icons.Outlined.Extension, contentDescription = null) },
                                            onClick = {
                                                contextMenuForId = null
                                                onOpenContent(inst)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    stringResource(
                                                        if (isPinned) R.string.desktop_unpin_taskbar
                                                        else R.string.desktop_pin_taskbar
                                                    )
                                                )
                                            },
                                            leadingIcon = { Icon(Icons.Outlined.PushPin, contentDescription = null) },
                                            onClick = {
                                                contextMenuForId = null
                                                togglePinInstance(inst.id)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text(stringResource(R.string.desktop_set_default)) },
                                            leadingIcon = { Icon(Icons.Outlined.Check, contentDescription = null) },
                                            onClick = {
                                                contextMenuForId = null
                                                onSelectInstance(inst)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Right-side resizable translucent Desktop Widgets column on wide/landscape displays
                if (wideEnoughForSideWidgets) {
                    DesktopResizableDivider(
                        onDragDeltaPx = { dxPx ->
                            val dxDp = with(density) { dxPx.toDp().value }
                            localWidgetWidthDp = (localWidgetWidthDp - dxDp).coerceIn(196f, maxAllowedWidgetDp)
                        },
                        onDragEnd = {
                            val committed = localWidgetWidthDp.toInt().coerceIn(196, 340)
                            onUpdateSettings { it.copy(desktopWidgetPanelWidthDp = committed) }
                        },
                        onReset = {
                            localWidgetWidthDp = 240f
                            onUpdateSettings { it.copy(desktopWidgetPanelWidthDp = 240) }
                        },
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 18.dp)
                    )
                    DesktopWidgetPanel(
                        clockText = clockText,
                        dateText = dateText,
                        telemetry = telemetry,
                        ramHistory = ramHistory,
                        batteryHistory = batteryHistory,
                        graphThemeId = graphThemeId,
                        track = nowPlaying,
                        stickyNote = stickyNote,
                        onSelectGraphTheme = { themeId ->
                            onUpdateSettings { it.copy(desktopGraphTheme = themeId) }
                        },
                        onCleanRam = handleCleanRam,
                        onEditNote = { showNoteEditor = true },
                        modifier = Modifier
                            .width(widgetColumnWidth)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 14.dp, end = 12.dp, bottom = 12.dp)
                    )
                }
            }

            // Blank desktop long-press context menu
            DropdownMenu(
                expanded = desktopContextOpen,
                onDismissRequest = { desktopContextOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.desktop_create_action)) },
                    leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    onClick = { desktopContextOpen = false; onCreateInstance() }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (sortMode == "recent") R.string.desktop_sort_name
                                else R.string.desktop_sort_recent
                            )
                        )
                    },
                    leadingIcon = { Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = null) },
                    onClick = {
                        desktopContextOpen = false
                        val next = if (sortMode == "recent") "name" else "recent"
                        onUpdateSettings { it.copy(desktopSortMode = next) }
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                when (iconSize) {
                                    "small" -> R.string.desktop_icon_size_medium
                                    "medium" -> R.string.desktop_icon_size_large
                                    else -> R.string.desktop_icon_size_small
                                }
                            )
                        )
                    },
                    leadingIcon = { Icon(Icons.Outlined.GridView, contentDescription = null) },
                    onClick = {
                        desktopContextOpen = false
                        val next = when (iconSize) {
                            "small" -> "medium"
                            "medium" -> "large"
                            else -> "small"
                        }
                        onUpdateSettings { it.copy(desktopIconSize = next) }
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.desktop_toggle_widgets)) },
                    leadingIcon = { Icon(Icons.Outlined.Widgets, contentDescription = null) },
                    onClick = {
                        desktopContextOpen = false
                        onUpdateSettings { it.copy(desktopShowWidgets = !it.desktopShowWidgets) }
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.desktop_toggle_festive)) },
                    leadingIcon = { Icon(Icons.Outlined.Celebration, contentDescription = null) },
                    onClick = {
                        desktopContextOpen = false
                        onUpdateSettings { it.copy(desktopSeasonalEffects = !it.desktopSeasonalEffects) }
                    }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.desktop_theme_action)) },
                    leadingIcon = { Icon(Icons.Outlined.Palette, contentDescription = null) },
                    onClick = { desktopContextOpen = false; onOpenTheme() }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.settings_title)) },
                    leadingIcon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    onClick = { desktopContextOpen = false; onOpenSettings() }
                )
            }

            // Marquee rectangle
            val s = dragStart
            val c = dragCurrent
            if (s != null && c != null && (abs(c.x - s.x) > 6f || abs(c.y - s.y) > 6f)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = min(s.x, c.x)
                    val top = min(s.y, c.y)
                    val w = abs(c.x - s.x)
                    val h = abs(c.y - s.y)
                    drawRect(
                        color = AmberUi.Accent.copy(alpha = 0.22f),
                        topLeft = Offset(left, top),
                        size = Size(w, h)
                    )
                    drawRect(
                        color = AmberUi.AccentEdge.copy(alpha = 0.78f),
                        topLeft = Offset(left, top),
                        size = Size(w, h),
                        style = Stroke(width = 2f)
                    )
                }
            }
        }

        // 2. Festive string lights & gentle snow overlay (optional, disabled under battery saver)
        if (showFestive) {
            FestiveDesktopOverlay(
                phase = snowPhase,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 3. Start Menu Flyout (above bottom-left of taskbar)
        if (startMenuOpen) {
            DesktopStartMenuFlyout(
                instances = sortedInstances,
                telemetry = telemetry,
                onLaunchInstance = onLaunchInstance,
                onCreateInstance = onCreateInstance,
                onOpenMods = onOpenMods,
                onOpenAccounts = onOpenAccounts,
                onOpenTheme = onOpenTheme,
                onOpenSettings = onOpenSettings,
                onOpenAbout = onOpenAbout,
                onExitDesktop = { onUpdateSettings { it.copy(desktopMode = false) } },
                onDismiss = { startMenuOpen = false },
                maxWidth = maxFlyoutWidth,
                maxHeight = maxFlyoutHeight,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = startInset + 10.dp, bottom = 60.dp)
            )
        }

        // 4. Control Center Flyout (above bottom-right System Tray)
        if (controlCenterOpen) {
            DesktopControlCenterFlyout(
                telemetry = telemetry,
                ramHistory = ramHistory,
                batteryHistory = batteryHistory,
                graphThemeId = graphThemeId,
                showWidgets = showWidgets,
                seasonalEffects = seasonalEffects,
                batterySaver = batterySaver,
                showPerformanceHud = showPerformanceHud,
                onSelectGraphTheme = { themeId ->
                    onUpdateSettings { it.copy(desktopGraphTheme = themeId) }
                },
                onToggleWidgets = { on -> onUpdateSettings { it.copy(desktopShowWidgets = on) } },
                onToggleFestive = { on -> onUpdateSettings { it.copy(desktopSeasonalEffects = on) } },
                onToggleBatterySaver = { on -> onUpdateSettings { it.copy(launcherBatterySaver = on) } },
                onTogglePerfHud = { on -> onUpdateSettings { it.copy(showPerformanceHud = on) } },
                onCleanRam = handleCleanRam,
                onOpenTheme = onOpenTheme,
                onOpenSettings = onOpenSettings,
                onDismiss = { controlCenterOpen = false },
                maxWidth = maxFlyoutWidth,
                maxHeight = maxFlyoutHeight,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = endInset + 10.dp, bottom = 60.dp)
            )
        }

        // 5. Bottom taskbar
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            if (showFestive) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                ) {
                    val path = Path().apply {
                        moveTo(0f, size.height)
                        val segments = 24
                        val step = size.width / segments
                        for (i in 0..segments) {
                            val x = i * step
                            val y = size.height * 0.45f + sin(i * 1.35f) * size.height * 0.28f
                            lineTo(x, y)
                        }
                        lineTo(size.width, size.height)
                        close()
                    }
                    drawPath(path, color = Color.White.copy(alpha = 0.92f))
                }
            }
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                AmberUi.SurfaceRaised.copy(alpha = 0.90f),
                                AmberUi.Surface.copy(alpha = 0.96f)
                            )
                        )
                    )
                    .border(0.6.dp, AmberUi.Border)
            ) {
                val barAvailableWidth = maxWidth - startInset - endInset
                val isCompactBar = barAvailableWidth < 560.dp
                val isWideBar = barAvailableWidth >= 820.dp
                val maxPinnedChips = when {
                    isCompactBar -> 1
                    isWideBar -> 3
                    else -> 2
                }
                val chipMaxWidth = when {
                    isCompactBar -> 96.dp
                    isWideBar -> 132.dp
                    else -> 108.dp
                }

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = startInset + 4.dp, end = endInset + 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompactBar) 0.dp else 2.dp)
                ) {
                    // Start button
                    IconButton(
                        onClick = {
                            controlCenterOpen = false
                            startMenuOpen = !startMenuOpen
                        },
                        modifier = Modifier.testTag("desktop_start_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewInAr,
                            contentDescription = stringResource(R.string.desktop_start_title),
                            tint = if (startMenuOpen) AmberUi.AccentSoft else Color(0xFF60A5FA),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    // Quick search trigger
                    IconButton(
                        onClick = {
                            controlCenterOpen = false
                            startMenuOpen = !startMenuOpen
                        },
                        modifier = Modifier.testTag("desktop_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = stringResource(R.string.desktop_command_palette),
                            tint = AmberUi.Text.copy(alpha = 0.88f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (!isCompactBar) {
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(22.dp)
                                .background(AmberUi.Border)
                        )
                        IconButton(onClick = onOpenMods) {
                            Icon(
                                imageVector = Icons.Outlined.Extension,
                                contentDescription = stringResource(R.string.desktop_manage_action),
                                tint = AmberUi.Text.copy(alpha = 0.88f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(onClick = onOpenAccounts) {
                            Icon(
                                imageVector = Icons.Outlined.PersonOutline,
                                contentDescription = stringResource(R.string.settings_group_account_session),
                                tint = AmberUi.Text.copy(alpha = 0.88f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Pinned instance chips on taskbar (capped cleanly so they never push tray off-screen)
                    val taskbarChips = if (pinnedInstances.isNotEmpty()) {
                        pinnedInstances.take(maxPinnedChips)
                    } else {
                        listOfNotNull(selectedInstance)
                    }
                    taskbarChips.forEach { inst ->
                        val active = selectedInstance?.id == inst.id
                        Row(
                            modifier = Modifier
                                .widthIn(max = chipMaxWidth)
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (active) AmberUi.Accent.copy(alpha = 0.28f)
                                    else Color.White.copy(alpha = 0.08f)
                                )
                                .border(
                                    1.dp,
                                    if (active) AmberUi.AccentEdge.copy(alpha = 0.65f) else AmberUi.Border,
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    onSelectInstance(inst)
                                    onLaunchInstance(inst)
                                }
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(instanceLoaderColor(inst))
                            )
                            Text(
                                text = inst.name,
                                color = AmberUi.Text,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (isWideBar) {
                        IconButton(onClick = onOpenTheme) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = stringResource(R.string.settings_tab_appearance),
                                tint = AmberUi.Text.copy(alpha = 0.88f),
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("desktop_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.settings_title),
                            tint = AmberUi.Text.copy(alpha = 0.88f),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Interactive System Tray cluster (RAM + live graph + Battery + live graph + Clock)
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (controlCenterOpen) ramGraphColor.copy(alpha = 0.24f)
                                else Color.White.copy(alpha = 0.05f)
                            )
                            .clickable {
                                startMenuOpen = false
                                controlCenterOpen = !controlCenterOpen
                            }
                            .padding(horizontal = if (isCompactBar) 6.dp else 8.dp, vertical = 4.dp)
                            .testTag("desktop_system_tray"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactBar) 4.dp else 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Memory,
                            contentDescription = null,
                            tint = ramGraphColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = telemetry.availRamLabel,
                                color = AmberUi.Text,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            if (!isCompactBar) {
                                PerformanceSparkline(
                                    samples = ramHistory,
                                    lineColor = ramGraphColor,
                                    strokeWidthDp = 1.4f,
                                    modifier = Modifier
                                        .width(30.dp)
                                        .height(11.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = if (telemetry.isCharging) Icons.Outlined.BatteryChargingFull
                            else Icons.Outlined.BatteryStd,
                            contentDescription = null,
                            tint = batGraphColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            Text(
                                text = "${telemetry.batteryPct}%",
                                color = AmberUi.Text,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            if (!isCompactBar) {
                                PerformanceSparkline(
                                    samples = batteryHistory,
                                    lineColor = batGraphColor,
                                    strokeWidthDp = 1.4f,
                                    modifier = Modifier
                                        .width(26.dp)
                                        .height(11.dp)
                                )
                            }
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = clockText,
                                color = AmberUi.Text,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            if (isWideBar) {
                                Text(
                                    text = dateText.substringAfter(", ", dateText),
                                    color = AmberUi.TextDim,
                                    fontSize = 9.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNoteEditor) {
        DesktopNoteEditorDialog(
            initialNote = stickyNote,
            onSave = { nextNote ->
                onUpdateSettings { it.copy(desktopStickyNote = nextNote) }
                showNoteEditor = false
            },
            onDismiss = { showNoteEditor = false }
        )
    }
}

@Composable
private fun FestiveDesktopOverlay(phase: Float, modifier: Modifier = Modifier) {
    val bulbColors = remember {
        listOf(
            Color(0xFFEF4444), Color(0xFF22C55E), Color(0xFF3B82F6),
            Color(0xFFFACC15), Color(0xFFEC4899), Color(0xFF22D3EE)
        )
    }
    Canvas(modifier = modifier) {
        val bulbCount = 18
        val wirePath = Path()
        for (i in 0..bulbCount) {
            val x = (size.width / bulbCount) * i
            val sag = if (i % 2 == 0) 6f else 18f
            if (i == 0) wirePath.moveTo(x, sag) else wirePath.lineTo(x, sag)
        }
        drawPath(wirePath, color = Color.White.copy(alpha = 0.25f), style = Stroke(width = 2f))
        for (i in 1 until bulbCount) {
            val x = (size.width / bulbCount) * i
            val y = if (i % 2 == 0) 10f else 22f
            val c = bulbColors[i % bulbColors.size]
            drawCircle(color = c.copy(alpha = 0.28f), radius = 11f, center = Offset(x, y))
            drawCircle(color = c.copy(alpha = 0.92f), radius = 4.5f, center = Offset(x, y))
        }

        val flakeCount = 20
        for (i in 0 until flakeCount) {
            val seedX = ((i * 97) % 100) / 100f
            val seedY = ((i * 53) % 100) / 100f
            val x = size.width * seedX + sin((phase + seedY) * 6.28f) * 14f
            val y = size.height * ((seedY + phase * (0.4f + (i % 3) * 0.15f)) % 0.92f)
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = 2f + (i % 3) * 1.1f,
                center = Offset(x, y)
            )
        }

        val treeX = size.width * 0.89f
        val treeBaseY = size.height - 54.dp.toPx()
        val tree = Path().apply {
            moveTo(treeX, treeBaseY - 46f)
            lineTo(treeX - 20f, treeBaseY - 6f)
            lineTo(treeX + 20f, treeBaseY - 6f)
            close()
        }
        drawPath(tree, color = Color(0xFF15803D))
        drawRect(
            color = Color(0xFF78350F),
            topLeft = Offset(treeX - 4f, treeBaseY - 6f),
            size = Size(8f, 8f)
        )
        drawCircle(color = Color(0xFFFACC15), radius = 4.5f, center = Offset(treeX, treeBaseY - 48f))
        drawCircle(color = Color(0xFFEF4444), radius = 3f, center = Offset(treeX - 7f, treeBaseY - 22f))
        drawCircle(color = Color(0xFF38BDF8), radius = 3f, center = Offset(treeX + 6f, treeBaseY - 14f))
    }
}

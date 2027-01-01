package com.aistudio.novacraft.launcher.ui.dialogs

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text as RawText
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.aistudio.novacraft.launcher.FpsMode
import com.aistudio.novacraft.launcher.MainActivity
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.AccountManager
import com.aistudio.novacraft.launcher.core.account.CapePreset
import com.aistudio.novacraft.launcher.core.account.MicrosoftAuthService
import com.aistudio.novacraft.launcher.core.account.MicrosoftCape
import com.aistudio.novacraft.launcher.core.account.MicrosoftWardrobeService
import com.aistudio.novacraft.launcher.core.account.SkinUtils
import com.aistudio.novacraft.launcher.core.controls.KeyCap
import com.aistudio.novacraft.launcher.core.controls.KeyOption
import com.aistudio.novacraft.launcher.core.controls.KeyboardLayout
import com.aistudio.novacraft.launcher.core.controls.KeycodeCatalog
import com.aistudio.novacraft.launcher.core.utils.GameCrashInfo
import com.aistudio.novacraft.launcher.core.utils.HapticHelper
import com.aistudio.novacraft.launcher.core.utils.InstanceBackupManager
import com.aistudio.novacraft.launcher.core.utils.JvmPresetEngine
import com.aistudio.novacraft.launcher.core.utils.LauncherLog
import com.aistudio.novacraft.launcher.core.utils.SettingsManager
import com.aistudio.novacraft.launcher.core.launch.FabricService
import com.aistudio.novacraft.launcher.core.launch.ForgeFlavor
import com.aistudio.novacraft.launcher.core.launch.ForgeService
import com.aistudio.novacraft.launcher.core.launch.InstanceManager
import com.aistudio.novacraft.launcher.core.launch.JavaRuntimeManager
import com.aistudio.novacraft.launcher.core.launch.MojangManifestService
import com.aistudio.novacraft.launcher.core.mods.HorizonEngine
import com.aistudio.novacraft.launcher.core.mods.NovaUnifiedFileImportEngine
import com.aistudio.novacraft.launcher.core.mods.NuxModManager
import com.aistudio.novacraft.launcher.core.mods.PendingAddonImport
import com.aistudio.novacraft.launcher.core.launch.EnvSettingUnit
import com.aistudio.novacraft.launcher.core.launch.MCNewsFeed
import com.aistudio.novacraft.launcher.core.launch.MCNewsItem
import com.aistudio.novacraft.launcher.core.launch.MCNewsService
import com.aistudio.novacraft.launcher.core.launch.NewsKind
import com.aistudio.novacraft.launcher.core.launch.NuxRendererInfo
import com.aistudio.novacraft.launcher.core.launch.NuxRendererV2Manager
import com.aistudio.novacraft.launcher.core.launch.PatchNoteBlock
import com.aistudio.novacraft.launcher.core.launch.PatchNoteDetail
import com.aistudio.novacraft.launcher.core.launch.RendererV2Data
import com.aistudio.novacraft.launcher.core.launch.ScreenRecorder
import com.aistudio.novacraft.launcher.core.utils.InstalledModItem
import com.aistudio.novacraft.launcher.core.utils.Instance
import com.aistudio.novacraft.launcher.core.utils.UserAccount
import com.aistudio.novacraft.launcher.core.utils.VersionItem
import com.aistudio.novacraft.launcher.ui.components.AmberActionPill
import com.aistudio.novacraft.launcher.ui.components.AmberAlert
import com.aistudio.novacraft.launcher.ui.components.AmberButton
import com.aistudio.novacraft.launcher.ui.components.AmberButtonStyle
import com.aistudio.novacraft.launcher.ui.components.AmberChoicePill
import com.aistudio.novacraft.launcher.ui.components.AmberCrashPanel
import com.aistudio.novacraft.launcher.ui.components.AmberField
import com.aistudio.novacraft.launcher.ui.components.AmberIcon
import com.aistudio.novacraft.launcher.ui.components.AmberInfoBox
import com.aistudio.novacraft.launcher.ui.components.AmberPage
import com.aistudio.novacraft.launcher.ui.components.AmberPageLabel
import com.aistudio.novacraft.launcher.ui.components.AmberSegmented
import com.aistudio.novacraft.launcher.ui.components.AmberSlider
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.components.AmberToggle
import com.aistudio.novacraft.launcher.ui.components.AmberWaitBar
import com.aistudio.novacraft.launcher.ui.components.FpsReadout
import com.aistudio.novacraft.launcher.ui.components.GamepadWindowHook
import com.aistudio.novacraft.launcher.ui.components.ModIcon
import com.aistudio.novacraft.launcher.ui.components.NoWindowAnimationHook
import com.aistudio.novacraft.launcher.ui.components.NuxButton
import com.aistudio.novacraft.launcher.ui.components.NuxCard
import com.aistudio.novacraft.launcher.ui.components.NuxDialog
import com.aistudio.novacraft.launcher.ui.components.NuxIconButton
import com.aistudio.novacraft.launcher.ui.components.NuxNetworkImage
import com.aistudio.novacraft.launcher.ui.components.NuxWindowDialog
import com.aistudio.novacraft.launcher.ui.components.PlayerSkin
import com.aistudio.novacraft.launcher.ui.components.SettingChip
import com.aistudio.novacraft.launcher.ui.components.amberTap
import com.aistudio.novacraft.launcher.ui.components.MouseControlMode
import com.aistudio.novacraft.launcher.ui.screens.AmberPillButton
import com.aistudio.novacraft.launcher.ui.theme.Amber
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.NuxReadable
import com.aistudio.novacraft.launcher.ui.theme.NuxSizes
import com.aistudio.novacraft.launcher.ui.theme.Text
import com.aistudio.novacraft.launcher.ui.theme.Toast
import com.aistudio.novacraft.launcher.ui.theme.Tr
import com.aistudio.novacraft.launcher.ui.theme.amberGlass
import com.movtery.inputmap.keycodes.LwjglGlfwKeycode
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// ----------------------------------------------------------------------------
// Section: ui/dialogs/GameMenuSheet.kt
// ----------------------------------------------------------------------------

/**
 * Redesigned compact, centered floating Command Hub in-game menu.
 * Replaces the old tall right-edge drawer with a balanced, fixed-proportion card
 * featuring category rail/tabs, safe one-tap World Menu (ESC) + Exit Game footer dock,
 * explicit MATCH_PARENT/CENTER dialog window layout (no skew/distortion/zoom),
 * and spring tactile feedback.
 */
private enum class GameHubTab(val labelRes: Int, val icon: ImageVector) {
    QUICK(R.string.game_menu_tab_quick, Icons.Outlined.GridView),
    DISPLAY(R.string.game_menu_tab_display, Icons.Outlined.Monitor),
    CONTROLS(R.string.game_menu_tab_controls, Icons.Outlined.TouchApp),
    RECORD(R.string.game_menu_tab_record, Icons.Outlined.Videocam)
}

@Composable
private fun rememberMenuPressScale(pressed: Boolean, pressedScale: Float = 0.94f): Float {
    val enabled = SettingsManager.settings.value.animButtonEffects
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "menu_press_scale"
    )
    return scale
}

@Composable
fun GameMenuSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    fps: () -> Int,
    instanceName: String,
    mcVersion: String,
    currentResolutionRatio: Int,
    onResolutionChange: (Int) -> Unit,
    fpsMode: FpsMode,
    onFpsModeChange: (FpsMode) -> Unit,
    onOpenConsoleLog: () -> Unit,
    cursorSensitivity: Int,
    onCursorSensitivityChange: (Int) -> Unit,
    captureSensitivity: Int,
    onCaptureSensitivityChange: (Int) -> Unit,
    mouseControlMode: MouseControlMode,
    onMouseControlModeChange: (MouseControlMode) -> Unit,
    buttonLookDrag: Boolean = false,
    onButtonLookDragChange: (Boolean) -> Unit = {},
    isControlVisible: Boolean,
    onToggleControlVisibility: () -> Unit,
    onRequestKeyboard: () -> Unit,
    onSendKeycode: (Int) -> Unit,
    onExitRequest: () -> Unit,
    onOpenCustomGui: () -> Unit,
    onToggleRecord: () -> Unit = {},
    recordWithControls: Boolean = false,
    onRecordWithControlsChange: (Boolean) -> Unit = {},
    showPerformanceHud: Boolean = true,
    onShowPerformanceHudChange: (Boolean) -> Unit = {},
    ignoreNotch: Boolean = true,
    onIgnoreNotchChange: (Boolean) -> Unit = {},
    virtualMouseInWorld: Boolean = false,
    onVirtualMouseInWorldChange: (Boolean) -> Unit = {},
    streamerMode: Boolean = false,
    onStreamerModeChange: (Boolean) -> Unit = {}
) {
    DisposableEffect(visible) {
        if (visible) ScreenRecorder.hold(ScreenRecorder.Hold.MENU)
        onDispose {
            if (visible) ScreenRecorder.release(ScreenRecorder.Hold.MENU, delayMs = 350L)
        }
    }
    if (!visible) return

    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(GameHubTab.QUICK) }
    var actionDispatched by remember(visible) { mutableStateOf(false) }
    val recState by ScreenRecorder.state.collectAsState()
    var recSeconds by remember { mutableLongStateOf(0L) }

    LaunchedEffect(recState.recording, recState.paused) {
        if (!recState.recording) {
            recSeconds = 0L
            return@LaunchedEffect
        }
        while (recState.recording) {
            recSeconds = (recState.elapsedMs(SystemClock.elapsedRealtime()) / 1000L).coerceAtLeast(0L)
            if (recState.paused) break
            delay(1000L)
        }
    }

    fun runOnceAndClose(action: () -> Unit) {
        if (actionDispatched) return
        actionDispatched = true
        HapticHelper.triggerButton(context)
        onDismissRequest()
        action()
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        GamepadWindowHook()
        val dialogView = LocalView.current
        SideEffect {
            val win = (dialogView.parent as? DialogWindowProvider)?.window
            if (win != null) {
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                win.setGravity(Gravity.CENTER)
                win.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                val attrs = win.attributes
                var changed = false
                if (attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) {
                    attrs.flags = attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv()
                    changed = true
                }
                if (attrs.windowAnimations != 0) {
                    attrs.windowAnimations = 0
                    changed = true
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val desiredCutout = if (ignoreNotch) {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                    } else {
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
                    }
                    if (attrs.layoutInDisplayCutoutMode != desiredCutout) {
                        attrs.layoutInDisplayCutoutMode = desiredCutout
                        changed = true
                    }
                }
                if (changed) win.attributes = attrs
            }
        }

        val dismiss by rememberUpdatedState(onDismissRequest)
        val hubShape = RoundedCornerShape(22.dp)
        val hubBorder = remember {
            Brush.linearGradient(
                listOf(
                    AmberUi.AccentSoft.copy(alpha = 0.44f),
                    Color.White.copy(alpha = 0.16f),
                    Amber.LineStrong.copy(alpha = 0.28f)
                )
            )
        }
        val hubBg = remember {
            Brush.verticalGradient(
                listOf(Color(0xFC0D1524), Color(0xFE090F1A))
            )
        }

        NuxReadable(scale = 0.90f, boost = 1f) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .pointerInput(Unit) { detectTapGestures { dismiss() } }
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                // Balanced, spacious tactical command hub centered cleanly across notches & bars
                val useRail = maxWidth >= 460.dp
                val hubWidth = if (useRail) minOf(maxWidth, 520.dp) else minOf(maxWidth, 356.dp)
                val hubHeight = minOf(maxHeight, if (useRail) 356.dp else 460.dp)

                Column(
                    modifier = Modifier
                        .width(hubWidth)
                        .height(hubHeight)
                        .clip(hubShape)
                        .background(hubBg, hubShape)
                        .border(1.dp, hubBorder, hubShape)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .testTag("game_menu_hub")
                ) {
                    // 1. Refreshed Balanced Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = 0.03f))
                            .padding(start = 14.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(AmberUi.AccentSoft.copy(alpha = 0.30f), AmberUi.Accent.copy(alpha = 0.22f))
                                    )
                                )
                                .border(1.dp, AmberUi.AccentSoft.copy(alpha = 0.68f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SportsEsports,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = instanceName.ifBlank { stringResource(R.string.game_menu_title) },
                                color = Amber.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${stringResource(R.string.game_menu_title)} \u00B7 $mcVersion",
                                color = Amber.TextDim,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        // Slim FPS readout chip
                        Box(
                            modifier = Modifier
                                .height(26.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.06f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            FpsReadout(fps)
                        }
                        // Slim Record Pill inside 48dp touch area
                        HeaderRecordPill(
                            recording = recState.recording,
                            seconds = recSeconds,
                            onClick = { runOnceAndClose(onToggleRecord) }
                        )
                        // Slim Close Circle inside 48dp touch area
                        val closeInteraction = remember { MutableInteractionSource() }
                        val closePressed by closeInteraction.collectIsPressedAsState()
                        val closeScale = rememberMenuPressScale(closePressed, 0.88f)
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .clickable(
                                    interactionSource = closeInteraction,
                                    indication = null,
                                    role = Role.Button
                                ) {
                                    HapticHelper.triggerButton(context)
                                    onDismissRequest()
                                }
                                .testTag("game_menu_close_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .graphicsLayer {
                                        scaleX = closeScale
                                        scaleY = closeScale
                                    }
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.07f), CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.game_menu_close),
                                    tint = Amber.Text,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    HubDivider()

                    // 2. Main Split Body (Scrollable Rail + Content on wide/landscape, Top Tabs + Content on narrow portrait)
                    if (useRail) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(104.dp)
                                    .fillMaxHeight()
                                    .background(Color.Black.copy(alpha = 0.22f))
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                GameHubTab.entries.forEach { tab ->
                                    HubRailItem(
                                        tab = tab,
                                        selected = activeTab == tab,
                                        showRecDot = tab == GameHubTab.RECORD && recState.recording,
                                        onClick = {
                                            HapticHelper.triggerButton(context)
                                            activeTab = tab
                                        }
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .width(1.dp)
                                    .background(Color.White.copy(alpha = 0.08f))
                            )
                            HubTabContent(
                                activeTab = activeTab,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clipToBounds()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 13.dp, vertical = 10.dp),
                                currentResolutionRatio = currentResolutionRatio,
                                onResolutionChange = onResolutionChange,
                                fpsMode = fpsMode,
                                onFpsModeChange = onFpsModeChange,
                                showPerformanceHud = showPerformanceHud,
                                onShowPerformanceHudChange = onShowPerformanceHudChange,
                                ignoreNotch = ignoreNotch,
                                onIgnoreNotchChange = onIgnoreNotchChange,
                                cursorSensitivity = cursorSensitivity,
                                onCursorSensitivityChange = onCursorSensitivityChange,
                                captureSensitivity = captureSensitivity,
                                onCaptureSensitivityChange = onCaptureSensitivityChange,
                                mouseControlMode = mouseControlMode,
                                onMouseControlModeChange = onMouseControlModeChange,
                                virtualMouseInWorld = virtualMouseInWorld,
                                onVirtualMouseInWorldChange = onVirtualMouseInWorldChange,
                                buttonLookDrag = buttonLookDrag,
                                onButtonLookDragChange = onButtonLookDragChange,
                                isControlVisible = isControlVisible,
                                onToggleControlVisibility = {
                                    HapticHelper.triggerButton(context)
                                    onToggleControlVisibility()
                                },
                                onRequestKeyboard = { runOnceAndClose(onRequestKeyboard) },
                                onOpenCustomGui = { runOnceAndClose(onOpenCustomGui) },
                                onOpenConsoleLog = { runOnceAndClose(onOpenConsoleLog) },
                                onSendKeycode = { code ->
                                    HapticHelper.triggerButton(context)
                                    onSendKeycode(code)
                                },
                                recRecording = recState.recording,
                                recSeconds = recSeconds,
                                onToggleRecord = { runOnceAndClose(onToggleRecord) },
                                recordWithControls = recordWithControls,
                                onRecordWithControlsChange = onRecordWithControlsChange,
                                streamerMode = streamerMode,
                                onStreamerModeChange = onStreamerModeChange
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.20f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            GameHubTab.entries.forEach { tab ->
                                HubTopTabChip(
                                    tab = tab,
                                    selected = activeTab == tab,
                                    showRecDot = tab == GameHubTab.RECORD && recState.recording,
                                    onClick = {
                                        HapticHelper.triggerButton(context)
                                        activeTab = tab
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        HubDivider()
                        HubTabContent(
                            activeTab = activeTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clipToBounds()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 13.dp, vertical = 10.dp),
                            currentResolutionRatio = currentResolutionRatio,
                            onResolutionChange = onResolutionChange,
                            fpsMode = fpsMode,
                            onFpsModeChange = onFpsModeChange,
                            showPerformanceHud = showPerformanceHud,
                            onShowPerformanceHudChange = onShowPerformanceHudChange,
                            ignoreNotch = ignoreNotch,
                            onIgnoreNotchChange = onIgnoreNotchChange,
                            cursorSensitivity = cursorSensitivity,
                            onCursorSensitivityChange = onCursorSensitivityChange,
                            captureSensitivity = captureSensitivity,
                            onCaptureSensitivityChange = onCaptureSensitivityChange,
                            mouseControlMode = mouseControlMode,
                            onMouseControlModeChange = onMouseControlModeChange,
                            virtualMouseInWorld = virtualMouseInWorld,
                            onVirtualMouseInWorldChange = onVirtualMouseInWorldChange,
                            buttonLookDrag = buttonLookDrag,
                            onButtonLookDragChange = onButtonLookDragChange,
                            isControlVisible = isControlVisible,
                            onToggleControlVisibility = {
                                HapticHelper.triggerButton(context)
                                onToggleControlVisibility()
                            },
                            onRequestKeyboard = { runOnceAndClose(onRequestKeyboard) },
                            onOpenCustomGui = { runOnceAndClose(onOpenCustomGui) },
                            onOpenConsoleLog = { runOnceAndClose(onOpenConsoleLog) },
                            onSendKeycode = { code ->
                                HapticHelper.triggerButton(context)
                                onSendKeycode(code)
                            },
                            recRecording = recState.recording,
                            recSeconds = recSeconds,
                            onToggleRecord = { runOnceAndClose(onToggleRecord) },
                            recordWithControls = recordWithControls,
                            onRecordWithControlsChange = onRecordWithControlsChange,
                            streamerMode = streamerMode,
                            onStreamerModeChange = onStreamerModeChange
                        )
                    }

                    HubDivider()

                    // 3. Slim Pinned Easy-Exit Footer Dock
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.28f))
                            .padding(horizontal = 10.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HubFooterButton(
                            label = stringResource(R.string.game_menu_world_exit_btn),
                            icon = Icons.Outlined.PauseCircle,
                            danger = false,
                            onClick = { runOnceAndClose { onSendKeycode(LwjglGlfwKeycode.GLFW_KEY_ESCAPE) } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("game_menu_world_exit_btn")
                        )
                        HubFooterButton(
                            label = stringResource(R.string.game_menu_exit),
                            icon = Icons.Outlined.PowerSettingsNew,
                            danger = true,
                            onClick = { runOnceAndClose(onExitRequest) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("game_menu_exit_btn")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HubDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.08f))
    )
}

@Composable
private fun HubRailItem(
    tab: GameHubTab,
    selected: Boolean,
    showRecDot: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.94f)
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .testTag("game_menu_tab_${tab.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(
                    if (selected) AmberUi.Accent.copy(alpha = 0.24f) else Color.Transparent,
                    shape
                )
                .border(
                    1.dp,
                    if (selected) AmberUi.AccentEdge.copy(alpha = 0.72f) else Color.Transparent,
                    shape
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = tab.icon,
                contentDescription = null,
                tint = if (selected) AmberUi.AccentSoft else Amber.TextDim,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = stringResource(tab.labelRes),
                color = if (selected) Amber.Text else Amber.TextDim,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showRecDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(Amber.Danger, CircleShape)
                )
            }
        }
    }
}

@Composable
private fun HubTopTabChip(
    tab: GameHubTab,
    selected: Boolean,
    showRecDot: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.94f)
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .testTag("game_menu_tab_${tab.name.lowercase()}"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(
                    if (selected) AmberUi.Accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.04f),
                    shape
                )
                .border(
                    1.dp,
                    if (selected) AmberUi.AccentEdge.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.08f),
                    shape
                )
                .padding(horizontal = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = null,
                    tint = if (selected) AmberUi.AccentSoft else Amber.TextDim,
                    modifier = Modifier.size(15.dp)
                )
                if (showRecDot) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .align(Alignment.TopEnd)
                            .background(Amber.Danger, CircleShape)
                    )
                }
            }
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = stringResource(tab.labelRes),
                color = if (selected) Amber.Text else Amber.TextDim,
                fontSize = 9.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HeaderRecordPill(
    recording: Boolean,
    seconds: Long,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.90f)
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
            .testTag("game_menu_header_record_btn"),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .height(26.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(
                    if (recording) Amber.Danger.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.06f),
                    CircleShape
                )
                .border(
                    1.dp,
                    if (recording) Amber.Danger.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.14f),
                    CircleShape
                )
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (recording) Icons.Outlined.Stop else Icons.Outlined.FiberManualRecord,
                contentDescription = null,
                tint = if (recording) Amber.DangerSoft else Amber.Danger,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = if (recording) "%02d:%02d".format(seconds / 60L, seconds % 60L)
                else stringResource(R.string.game_menu_rec_short),
                color = if (recording) Amber.DangerSoft else Amber.Text,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HubTabContent(
    activeTab: GameHubTab,
    modifier: Modifier,
    currentResolutionRatio: Int,
    onResolutionChange: (Int) -> Unit,
    fpsMode: FpsMode,
    onFpsModeChange: (FpsMode) -> Unit,
    showPerformanceHud: Boolean,
    onShowPerformanceHudChange: (Boolean) -> Unit,
    ignoreNotch: Boolean,
    onIgnoreNotchChange: (Boolean) -> Unit,
    cursorSensitivity: Int,
    onCursorSensitivityChange: (Int) -> Unit,
    captureSensitivity: Int,
    onCaptureSensitivityChange: (Int) -> Unit,
    mouseControlMode: MouseControlMode,
    onMouseControlModeChange: (MouseControlMode) -> Unit,
    virtualMouseInWorld: Boolean,
    onVirtualMouseInWorldChange: (Boolean) -> Unit,
    buttonLookDrag: Boolean,
    onButtonLookDragChange: (Boolean) -> Unit,
    isControlVisible: Boolean,
    onToggleControlVisibility: () -> Unit,
    onRequestKeyboard: () -> Unit,
    onOpenCustomGui: () -> Unit,
    onOpenConsoleLog: () -> Unit,
    onSendKeycode: (Int) -> Unit,
    recRecording: Boolean,
    recSeconds: Long,
    onToggleRecord: () -> Unit,
    recordWithControls: Boolean,
    onRecordWithControlsChange: (Boolean) -> Unit,
    streamerMode: Boolean,
    onStreamerModeChange: (Boolean) -> Unit
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when (activeTab) {
            GameHubTab.QUICK -> {
                HubSectionLabel(stringResource(R.string.game_menu_quick_actions))
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HubActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Keyboard,
                            label = stringResource(R.string.game_menu_keyboard),
                            onClick = onRequestKeyboard
                        )
                        HubActionTile(
                            modifier = Modifier.weight(1f),
                            icon = if (isControlVisible) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                            label = stringResource(R.string.game_menu_controls),
                            active = isControlVisible,
                            onClick = onToggleControlVisibility
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        HubActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Tune,
                            label = stringResource(R.string.game_menu_edit_controls),
                            onClick = onOpenCustomGui
                        )
                        HubActionTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Outlined.Terminal,
                            label = stringResource(R.string.game_menu_log),
                            onClick = onOpenConsoleLog
                        )
                    }
                }

                HubSectionLabel(stringResource(R.string.game_menu_section_shortcuts))
                val keys = listOf(
                    Triple("F3", stringResource(R.string.game_menu_shortcut_debug), LwjglGlfwKeycode.GLFW_KEY_F3),
                    Triple("F5", stringResource(R.string.game_menu_shortcut_camera), LwjglGlfwKeycode.GLFW_KEY_F5),
                    Triple("ESC", stringResource(R.string.game_menu_shortcut_pause), LwjglGlfwKeycode.GLFW_KEY_ESCAPE),
                    Triple("T", stringResource(R.string.game_menu_shortcut_chat), LwjglGlfwKeycode.GLFW_KEY_T),
                    Triple("TAB", stringResource(R.string.game_menu_shortcut_players), LwjglGlfwKeycode.GLFW_KEY_TAB),
                    Triple("F1", stringResource(R.string.game_menu_shortcut_hide_hud), LwjglGlfwKeycode.GLFW_KEY_F1)
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        keys.take(3).forEach { (label, desc, code) ->
                            KeyChip(Modifier.weight(1f), label, desc) { onSendKeycode(code) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        keys.drop(3).forEach { (label, desc, code) ->
                            KeyChip(Modifier.weight(1f), label, desc) { onSendKeycode(code) }
                        }
                    }
                }
            }

            GameHubTab.DISPLAY -> {
                HubCard {
                    SliderRow(
                        label = stringResource(R.string.game_menu_render_resolution),
                        value = currentResolutionRatio,
                        min = 40,
                        max = 125,
                        step = 5,
                        onCommit = onResolutionChange
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    HubSegmentedBar(
                        options = listOf(
                            stringResource(R.string.game_menu_res_short_50),
                            stringResource(R.string.game_menu_res_short_75),
                            stringResource(R.string.game_menu_res_short_100)
                        ),
                        selected = when (currentResolutionRatio) {
                            50 -> 0
                            75 -> 1
                            100 -> 2
                            else -> -1
                        },
                        onSelect = { index -> onResolutionChange(intArrayOf(50, 75, 100)[index]) }
                    )
                }
                HubCard {
                    ToggleRow(
                        title = stringResource(R.string.fps_unified_title),
                        subtitle = stringResource(R.string.fps_unified_desc),
                        checked = showPerformanceHud,
                        onChange = { on ->
                            onShowPerformanceHudChange(on)
                            onFpsModeChange(if (on) FpsMode.PINNED else FpsMode.NORMAL)
                        }
                    )
                    HubCardDivider()
                    ToggleRow(
                        title = stringResource(R.string.settings_ignore_notch_title),
                        subtitle = stringResource(R.string.settings_ignore_notch_desc),
                        checked = ignoreNotch,
                        onChange = onIgnoreNotchChange
                    )
                }
            }

            GameHubTab.CONTROLS -> {
                HubCard {
                    SliderRow(
                        label = stringResource(R.string.game_menu_camera_speed),
                        value = captureSensitivity,
                        min = 25,
                        max = 250,
                        step = 5,
                        onCommit = onCaptureSensitivityChange
                    )
                    HubCardDivider()
                    SliderRow(
                        label = stringResource(R.string.game_menu_cursor_speed),
                        value = cursorSensitivity,
                        min = 25,
                        max = 250,
                        step = 5,
                        onCommit = onCursorSensitivityChange
                    )
                }
                HubCard {
                    Text(
                        text = stringResource(R.string.game_menu_touch_mode),
                        color = Amber.Text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    HubSegmentedBar(
                        options = listOf(
                            stringResource(R.string.game_menu_touch_slide),
                            stringResource(R.string.game_menu_touch_tap)
                        ),
                        selected = if (mouseControlMode == MouseControlMode.SLIDE) 0 else 1,
                        onSelect = { index ->
                            onMouseControlModeChange(
                                if (index == 0) MouseControlMode.SLIDE else MouseControlMode.CLICK
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.game_menu_touch_hint),
                        color = Amber.TextFaint,
                        fontSize = 10.sp,
                        lineHeight = 13.5.sp
                    )
                }
                HubCard {
                    ToggleRow(
                        title = stringResource(R.string.game_menu_virtual_mouse_title),
                        subtitle = stringResource(R.string.game_menu_virtual_mouse_desc),
                        checked = virtualMouseInWorld,
                        onChange = onVirtualMouseInWorldChange
                    )
                    HubCardDivider()
                    ToggleRow(
                        title = stringResource(R.string.game_menu_button_look_drag),
                        subtitle = stringResource(R.string.game_menu_button_look_drag_desc),
                        checked = buttonLookDrag,
                        onChange = onButtonLookDragChange
                    )
                }
            }

            GameHubTab.RECORD -> {
                RecordBar(
                    recording = recRecording,
                    seconds = recSeconds,
                    onClick = onToggleRecord
                )
                HubCard {
                    RecordModeRow(
                        withControls = recordWithControls,
                        onWithControlsChange = onRecordWithControlsChange
                    )
                }
                HubCard {
                    ToggleRow(
                        title = stringResource(R.string.streamer_quick_toggle_title),
                        subtitle = stringResource(R.string.streamer_quick_toggle_desc),
                        checked = streamerMode,
                        onChange = onStreamerModeChange
                    )
                }
                HubCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Save,
                            contentDescription = null,
                            tint = AmberUi.AccentSoft,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.game_menu_world_exit_title),
                                color = Amber.Text,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.game_menu_world_exit_desc),
                                color = Amber.TextDim,
                                fontSize = 10.sp,
                                lineHeight = 13.5.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HubSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = AmberUi.AccentSoft,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun HubCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(13.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.045f), shape)
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        content = content
    )
}

@Composable
private fun HubCardDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.07f))
    )
}

@Composable
private fun HubActionTile(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.93f)
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(
                    if (active) AmberUi.Accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.055f),
                    shape
                )
                .border(
                    1.dp,
                    if (active) AmberUi.AccentEdge.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.11f),
                    shape
                )
                .padding(horizontal = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) AmberUi.AccentSoft else Amber.Text,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                color = if (active) Amber.Text else Amber.TextDim,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun HubSegmentedBar(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    val outer = RoundedCornerShape(10.dp)
    val inner = RoundedCornerShape(7.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(outer)
            .background(Color.Black.copy(alpha = 0.34f), outer)
            .border(1.dp, Color.White.copy(alpha = 0.10f), outer)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        options.forEachIndexed { index, label ->
            val on = index == selected
            val interaction = remember { MutableInteractionSource() }
            val pressed by interaction.collectIsPressedAsState()
            val scale = rememberMenuPressScale(pressed, 0.94f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(inner)
                    .background(
                        if (on) AmberUi.Accent.copy(alpha = 0.85f) else Color.Transparent,
                        inner
                    )
                    .border(
                        1.dp,
                        if (on) AmberUi.AccentEdge.copy(alpha = 0.72f) else Color.Transparent,
                        inner
                    )
                    .clickable(
                        interactionSource = interaction,
                        indication = LocalIndication.current,
                        role = Role.RadioButton
                    ) { onSelect(index) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (on) Color.White else Amber.TextDim,
                    fontSize = 11.sp,
                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HubFooterButton(
    label: String,
    icon: ImageVector,
    danger: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.95f)
    val shape = RoundedCornerShape(10.dp)
    val bg = if (danger) Amber.Danger else Color.White.copy(alpha = 0.08f)
    val borderColor = if (danger) Amber.DangerSoft.copy(alpha = 0.55f) else AmberUi.AccentEdge.copy(alpha = 0.45f)
    val contentColor = if (danger) Amber.Ink else Amber.Text
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(bg, shape)
                .border(1.dp, borderColor, shape)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SliderRow(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    step: Int,
    onCommit: (Int) -> Unit
) {
    var live by remember(value) { mutableFloatStateOf(value.toFloat()) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = Amber.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${live.roundToInt()}%",
                color = AmberUi.AccentSoft,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
        AmberSlider(
            value = { live },
            range = min.toFloat()..max.toFloat(),
            step = step.toFloat(),
            onChange = { live = it },
            onFinished = { onCommit(live.roundToInt()) }
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Amber.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = Amber.TextDim,
                fontSize = 10.sp,
                lineHeight = 13.5.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        AmberToggle(checked = checked, onChange = onChange)
    }
}

@Composable
private fun RecordBar(
    recording: Boolean,
    seconds: Long,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.96f)
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(if (recording) Amber.DangerTint else AmberUi.Accent.copy(alpha = 0.14f), shape)
                .border(1.dp, if (recording) Amber.Danger else AmberUi.AccentEdge.copy(alpha = 0.45f), shape)
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (recording) Icons.Outlined.Stop else Icons.Outlined.FiberManualRecord,
                contentDescription = null,
                tint = if (recording) Amber.DangerSoft else Amber.Danger,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (recording) stringResource(R.string.game_menu_record_stop)
                else stringResource(R.string.game_menu_record_start),
                color = if (recording) Amber.DangerSoft else Amber.Text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = if (recording) "%02d:%02d".format(seconds / 60L, seconds % 60L)
                else stringResource(R.string.game_menu_record_tap_start),
                color = if (recording) Amber.DangerSoft else Amber.TextDim,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RecordModeRow(
    withControls: Boolean,
    onWithControlsChange: (Boolean) -> Unit
) {
    val st by ScreenRecorder.state.collectAsState()
    HubSegmentedBar(
        options = listOf(
            stringResource(R.string.game_menu_record_game_only),
            stringResource(R.string.game_menu_record_with_controls)
        ),
        selected = if (withControls) 1 else 0,
        onSelect = { onWithControlsChange(it == 1) }
    )
    Text(
        text = when {
            st.recording -> stringResource(R.string.game_menu_record_paused_note)
            withControls -> stringResource(R.string.game_menu_record_controls_shown)
            else -> stringResource(R.string.game_menu_record_controls_hidden)
        },
        color = Amber.TextDim,
        fontSize = 10.sp,
        lineHeight = 13.5.sp,
        modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
    )
}

@Composable
private fun KeyChip(
    modifier: Modifier,
    label: String,
    desc: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.91f)
    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(Color.White.copy(alpha = 0.05f), shape)
                .border(1.dp, Color.White.copy(alpha = 0.11f), shape)
                .padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = label,
                color = Amber.Text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
            Text(
                text = desc,
                color = Amber.TextDim,
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/MCNewsDialog.kt
// ----------------------------------------------------------------------------

private enum class NewsFilter(val labelRes: Int) {
    ALL(R.string.news_filter_all),
    RELEASE(R.string.news_filter_release),
    SNAPSHOT(R.string.news_filter_snapshot),
    NEWS(R.string.news_filter_news)
}

private fun openExternalUrl(context: Context, url: String) {
    if (url.isBlank()) return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
    }
}

@Composable
fun MCNewsDialog(
    initialVersion: String? = null,
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var feed by remember { mutableStateOf(MCNewsService.getCachedFeed()?.copy(isCached = true)) }
    var loading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var reloadTick by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(NewsFilter.ALL) }
    var searchQuery by remember(initialVersion) { mutableStateOf(initialVersion.orEmpty()) }
    var handledInitialVersion by remember(initialVersion) { mutableStateOf(false) }

    var activeItem by remember { mutableStateOf<MCNewsItem?>(null) }
    var detail by remember { mutableStateOf<PatchNoteDetail?>(null) }
    var detailLoading by remember { mutableStateOf(false) }
    var detailError by remember { mutableStateOf<String?>(null) }
    var detailReloadTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadTick) {
        loading = true
        errorMessage = null
        val force = reloadTick > 0 || feed == null || feed?.isCached == true
        val result = MCNewsService.fetchFeed(forceRefresh = force)
        result.fold(
            onSuccess = { loaded ->
                feed = loaded
                errorMessage = null
                val targetVersion = initialVersion?.trim().orEmpty()
                if (targetVersion.isNotEmpty() && !handledInitialVersion) {
                    handledInitialVersion = true
                    MCNewsService.findItemForVersion(loaded, targetVersion)?.let { matched ->
                        activeItem = matched
                    }
                }
            },
            onFailure = { err ->
                errorMessage = err.message ?: context.getString(R.string.news_load_failed)
                if (feed == null) {
                    feed = MCNewsService.getCachedFeed()?.copy(isCached = true)
                }
            }
        )
        loading = false
    }

    LaunchedEffect(activeItem?.id, detailReloadTick) {
        val current = activeItem ?: return@LaunchedEffect
        if (current.contentPath.isBlank()) {
            detail = null
            detailLoading = false
            detailError = null
            return@LaunchedEffect
        }
        detail = null
        detailLoading = true
        detailError = null
        MCNewsService.fetchPatchNoteDetail(
            contentPath = current.contentPath,
            forceRefresh = detailReloadTick > 0
        ).fold(
            onSuccess = { loaded -> detail = loaded },
            onFailure = { err -> detailError = err.message ?: context.getString(R.string.news_changelog_load_failed) }
        )
        detailLoading = false
    }

    if (activeItem != null) {
        BackHandler {
            activeItem = null
        }
    }

    val dark = AmberUi.isDark
    val dialogEdge = remember(dark) {
        if (dark) {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.42f),
                    Color.White.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.22f)
                )
            )
        } else {
            Brush.linearGradient(
                listOf(
                    Color(0xFF94A3B8).copy(alpha = 0.55f),
                    Color(0xFFCBD5E1).copy(alpha = 0.35f),
                    Color(0xFF94A3B8).copy(alpha = 0.55f)
                )
            )
        }
    }

    NuxWindowDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (dark) 0.62f else 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismissRequest
                )
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            // Ukuran kompak & proporsional: tidak memenuhi layar atau melar di tablet/lanskap.
            val availableW = maxWidth
            val availableH = maxHeight
            val dialogWidth = minOf(availableW * 0.84f, 540.dp)
                .coerceAtLeast(minOf(availableW, 300.dp))
            val dialogHeight = minOf(availableH * 0.88f, 430.dp)
                .coerceAtLeast(minOf(availableH, 260.dp))

            NuxCard(
                modifier = Modifier
                    .width(dialogWidth)
                    .height(dialogHeight)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                backgroundColor = NuxColors.Panel,
                borderBrush = dialogEdge,
                cornerRadius = 20.dp,
                fillMaxHeight = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    val selected = activeItem
                    if (selected != null) {
                        PatchDetailView(
                            item = selected,
                            detail = detail,
                            loading = detailLoading,
                            error = detailError,
                            onBack = { activeItem = null },
                            onRetry = { detailReloadTick++ },
                            onOpenExternal = { url -> openExternalUrl(context, url) },
                            onClose = onDismissRequest
                        )
                    } else {
                        NewsFeedHeader(
                            feed = feed,
                            loading = loading,
                            onRefresh = { reloadTick++ },
                            onClose = onDismissRequest
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        when {
                            loading && feed == null -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AmberSpinner(
                                            modifier = Modifier.size(26.dp),
                                            color = AmberUi.AccentSoft,
                                            strokeWidth = 2.5.dp
                                        )
                                        Text(
                                            text = stringResource(R.string.news_fetching),
                                            color = NuxColors.GrayNeutral,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }

                            errorMessage != null && feed == null -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.CloudOff,
                                            contentDescription = null,
                                            tint = NuxColors.AmberDark,
                                            modifier = Modifier.size(30.dp)
                                        )
                                        Text(
                                            text = stringResource(R.string.news_realtime_error),
                                            color = NuxColors.DarkGray,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.5.sp
                                        )
                                        RawText(
                                            text = errorMessage.orEmpty(),
                                            color = NuxColors.GrayNeutral,
                                            fontSize = 12.sp
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        AmberButton(
                                            text = stringResource(R.string.common_retry),
                                            onClick = { reloadTick++ },
                                            modifier = Modifier.testTag("news_retry_button"),
                                            style = AmberButtonStyle.Primary
                                        )
                                    }
                                }
                            }

                            else -> {
                                val currentFeed = feed
                                if (currentFeed != null) {
                                    if (errorMessage != null || currentFeed.isCached) {
                                        StaleCacheBanner(
                                            hasError = errorMessage != null,
                                            loading = loading,
                                            onRetry = { reloadTick++ }
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }

                                    NewsSearchBar(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        placeholder = stringResource(R.string.news_search_placeholder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("news_search_input")
                                    )

                                    Spacer(modifier = Modifier.height(6.dp))

                                    val trimmedQuery = searchQuery.trim()
                                    val queryFiltered = remember(currentFeed.items, trimmedQuery) {
                                        if (trimmedQuery.isEmpty()) currentFeed.items
                                        else currentFeed.items.filter { item ->
                                            item.version.contains(trimmedQuery, ignoreCase = true) ||
                                                item.title.contains(trimmedQuery, ignoreCase = true) ||
                                                item.summary.contains(trimmedQuery, ignoreCase = true) ||
                                                item.category.contains(trimmedQuery, ignoreCase = true)
                                        }
                                    }
                                    val releaseCount = remember(queryFiltered) {
                                        queryFiltered.count { it.kind == NewsKind.RELEASE }
                                    }
                                    val snapshotCount = remember(queryFiltered) {
                                        queryFiltered.count { it.kind == NewsKind.SNAPSHOT }
                                    }
                                    val newsCount = remember(queryFiltered) {
                                        queryFiltered.count { it.kind == NewsKind.NEWS }
                                    }
                                    val shownItems = remember(queryFiltered, filter) {
                                        when (filter) {
                                            NewsFilter.ALL -> queryFiltered
                                            NewsFilter.RELEASE -> queryFiltered.filter { it.kind == NewsKind.RELEASE }
                                            NewsFilter.SNAPSHOT -> queryFiltered.filter { it.kind == NewsKind.SNAPSHOT }
                                            NewsFilter.NEWS -> queryFiltered.filter { it.kind == NewsKind.NEWS }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        NewsFilter.values().forEachIndexed { index, option ->
                                            val count = when (option) {
                                                NewsFilter.ALL -> queryFiltered.size
                                                NewsFilter.RELEASE -> releaseCount
                                                NewsFilter.SNAPSHOT -> snapshotCount
                                                NewsFilter.NEWS -> newsCount
                                            }
                                            FilterChipPill(
                                                label = stringResource(option.labelRes),
                                                count = count,
                                                selected = filter == option,
                                                modifier = Modifier.testTag("news_filter_$index"),
                                                onClick = { filter = option }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    val showLiveStrip = trimmedQuery.isEmpty() &&
                                        (currentFeed.latestRelease != null || currentFeed.latestSnapshot != null)

                                    if (shownItems.isEmpty() && !showLiveStrip) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = if (trimmedQuery.isNotEmpty()) {
                                                        stringResource(R.string.news_empty_search)
                                                    } else {
                                                        stringResource(R.string.news_empty_category)
                                                    },
                                                    color = NuxColors.GrayNeutral,
                                                    fontSize = 13.sp
                                                )
                                                if (trimmedQuery.isNotEmpty()) {
                                                    AmberButton(
                                                        text = stringResource(R.string.news_reset_search),
                                                        onClick = { searchQuery = "" },
                                                        style = AmberButtonStyle.Ghost
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        LazyColumn(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxWidth(),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                            contentPadding = PaddingValues(bottom = 4.dp)
                                        ) {
                                            if (showLiveStrip) {
                                                item(key = "live_versions_strip") {
                                                    LiveVersionsStrip(
                                                        release = currentFeed.latestRelease,
                                                        snapshot = currentFeed.latestSnapshot,
                                                        onClickVersion = { versionId ->
                                                            val matched = MCNewsService.findItemForVersion(currentFeed, versionId)
                                                            if (matched != null) {
                                                                activeItem = matched
                                                            } else {
                                                                searchQuery = versionId
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                            if (shownItems.isEmpty()) {
                                                item(key = "empty_filtered") {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(vertical = 20.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = stringResource(R.string.news_empty_category),
                                                            color = NuxColors.GrayNeutral,
                                                            fontSize = 13.sp
                                                        )
                                                    }
                                                }
                                            } else {
                                                items(shownItems, key = { it.id }) { item ->
                                                    val isLatestBadge = item.version.isNotBlank() && (
                                                        item.version == currentFeed.latestRelease?.id ||
                                                            item.version == currentFeed.latestSnapshot?.id
                                                        )
                                                    NewsCard(
                                                        item = item,
                                                        isLatest = isLatestBadge,
                                                        onClick = { activeItem = item }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactCircleIconButton(
    onClick: () -> Unit,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(NuxColors.SurfaceElevated, CircleShape)
                .border(NuxSizes.GlassBorder, NuxColors.CardBorder, CircleShape),
            contentAlignment = Alignment.Center,
            content = content
        )
    }
}

@Composable
private fun StaleCacheBanner(
    hasError: Boolean,
    loading: Boolean,
    onRetry: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NuxColors.Amber.copy(alpha = 0.12f), shape)
            .border(1.dp, NuxColors.Amber.copy(alpha = 0.38f), shape)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = NuxColors.AmberDark,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = if (hasError) {
                stringResource(R.string.news_cache_error)
            } else {
                stringResource(R.string.news_cache_syncing)
            },
            color = NuxColors.DarkGray,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!loading && hasError) {
            Spacer(modifier = Modifier.width(6.dp))
            RawText(
                text = stringResource(R.string.common_retry),
                color = NuxColors.AmberDark,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onRetry() }
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun NewsSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 38.dp)
            .clip(shape)
            .background(NuxColors.SurfaceInput, shape)
            .border(1.dp, NuxColors.CardBorder, shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.Search,
            contentDescription = null,
            tint = NuxColors.GrayNeutral,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                RawText(
                    text = placeholder,
                    color = NuxColors.GrayNeutral.copy(alpha = 0.8f),
                    fontSize = 12.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    color = NuxColors.DarkGray,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(AmberUi.Accent),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.common_clear_text),
                    tint = NuxColors.GrayNeutral,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@Composable
private fun NewsFeedHeader(
    feed: MCNewsFeed?,
    loading: Boolean,
    onRefresh: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .background(AmberUi.Accent.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Newspaper,
                contentDescription = null,
                tint = AmberUi.AccentSoft,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.news_header_title),
                color = NuxColors.DarkGray,
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val subtitle = if (feed != null) {
                val clock = remember(feed.fetchedAtMillis) {
                    MCNewsService.formatClock(feed.fetchedAtMillis)
                }
                stringResource(R.string.news_header_live_clock, clock)
            } else {
                stringResource(R.string.news_header_live_desc)
            }
            Text(
                text = subtitle,
                color = NuxColors.GrayNeutral,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        CompactCircleIconButton(
            onClick = onRefresh,
            enabled = !loading,
            modifier = Modifier.testTag("news_refresh_button")
        ) {
            if (loading) {
                AmberSpinner(
                    modifier = Modifier.size(15.dp),
                    color = AmberUi.AccentSoft,
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.common_refresh),
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        CompactCircleIconButton(
            onClick = onClose,
            modifier = Modifier.testTag("news_close_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.common_close),
                tint = NuxColors.GrayNeutral,
                modifier = Modifier.size(17.dp)
            )
        }
    }
}

@Composable
private fun LiveVersionsStrip(
    release: VersionItem?,
    snapshot: VersionItem?,
    onClickVersion: (String) -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val stackVertically = maxWidth < 330.dp && release != null && snapshot != null
        if (stackVertically && release != null && snapshot != null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LiveVersionChipCard(
                    label = stringResource(R.string.news_latest_release),
                    version = release.id,
                    date = MCNewsService.formatIsoDate(release.releaseTime),
                    accent = NuxColors.SuccessGreen,
                    icon = Icons.Outlined.NewReleases,
                    onClick = { onClickVersion(release.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("news_live_release_card")
                )
                LiveVersionChipCard(
                    label = stringResource(R.string.news_latest_snapshot),
                    version = snapshot.id,
                    date = MCNewsService.formatIsoDate(snapshot.releaseTime),
                    accent = NuxColors.AmberDark,
                    icon = Icons.Outlined.Science,
                    onClick = { onClickVersion(snapshot.id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("news_live_snapshot_card")
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (release != null) {
                    LiveVersionChipCard(
                        label = stringResource(R.string.news_latest_release),
                        version = release.id,
                        date = MCNewsService.formatIsoDate(release.releaseTime),
                        accent = NuxColors.SuccessGreen,
                        icon = Icons.Outlined.NewReleases,
                        onClick = { onClickVersion(release.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("news_live_release_card")
                    )
                }
                if (snapshot != null) {
                    LiveVersionChipCard(
                        label = stringResource(R.string.news_latest_snapshot),
                        version = snapshot.id,
                        date = MCNewsService.formatIsoDate(snapshot.releaseTime),
                        accent = NuxColors.AmberDark,
                        icon = Icons.Outlined.Science,
                        onClick = { onClickVersion(snapshot.id) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("news_live_snapshot_card")
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveVersionChipCard(
    label: String,
    version: String,
    date: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(shape)
            .background(accent.copy(alpha = 0.10f), shape)
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(accent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                color = accent,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                RawText(
                    text = version,
                    color = NuxColors.DarkGray,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (date.isNotBlank()) {
                    RawText(
                        text = date,
                        color = NuxColors.GrayNeutral,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = stringResource(R.string.news_view_changelog),
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    count: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = CircleShape
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 32.dp)
            .clip(shape)
            .background(
                if (selected) AmberUi.Accent else NuxColors.SurfaceElevated,
                shape
            )
            .border(
                1.dp,
                if (selected) AmberUi.AccentEdge else NuxColors.CardBorder,
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else NuxColors.DarkGray,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            maxLines = 1
        )
        RawText(
            text = count.toString(),
            color = if (selected) Color.White.copy(alpha = 0.85f) else NuxColors.GrayNeutral,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NewsCard(
    item: MCNewsItem,
    isLatest: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    val accent = when (item.kind) {
        NewsKind.RELEASE -> NuxColors.SuccessGreen
        NewsKind.SNAPSHOT -> NuxColors.AmberDark
        NewsKind.NEWS -> AmberUi.AccentSoft
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val thumbWidth = if (maxWidth < 340.dp) 68.dp else 84.dp
        val thumbGap = if (maxWidth < 340.dp) 8.dp else 10.dp
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(NuxColors.SurfaceInput, shape)
                .border(1.dp, NuxColors.CardBorder, shape)
                .clickable { onClick() }
                .padding(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            if (item.imageUrl.isNotBlank()) {
                NuxNetworkImage(
                    model = item.imageUrl,
                    contentDescription = item.title,
                    fallbackInitials = item.version.ifBlank { "MC" },
                    shape = RoundedCornerShape(9.dp),
                    contentScale = ContentScale.Crop,
                    maxSidePx = 320,
                    modifier = Modifier
                        .width(thumbWidth)
                        .aspectRatio(16f / 10f)
                        .border(1.dp, NuxColors.CardBorder, RoundedCornerShape(9.dp))
                )
                Spacer(modifier = Modifier.width(thumbGap))
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(accent.copy(alpha = 0.16f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            RawText(
                                text = item.category.uppercase(),
                                color = accent,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        if (isLatest) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(AmberUi.Accent.copy(alpha = 0.18f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.news_badge_latest),
                                    color = AmberUi.Accent,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                        }
                        if (item.version.isNotBlank()) {
                            RawText(
                                text = item.version,
                                color = NuxColors.DarkGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (item.displayDate.isNotBlank()) {
                        RawText(
                            text = item.displayDate,
                            color = NuxColors.GrayNeutral,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                RawText(
                    text = item.title,
                    color = NuxColors.DarkGray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.summary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    RawText(
                        text = item.summary,
                        color = NuxColors.GrayNeutral,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (item.contentPath.isNotBlank()) {
                            stringResource(R.string.news_view_changelog)
                        } else {
                            stringResource(R.string.news_read_more)
                        },
                        color = accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (item.contentPath.isBlank()) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.PatchDetailView(
    item: MCNewsItem,
    detail: PatchNoteDetail?,
    loading: Boolean,
    error: String?,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenExternal: (String) -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val versionMeta = remember(item.version) {
        if (item.version.isNotBlank()) MCNewsService.findManifestVersion(item.version) else null
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactCircleIconButton(
            onClick = onBack,
            modifier = Modifier.testTag("news_detail_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.common_back),
                tint = NuxColors.DarkGray,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Column(modifier = Modifier.weight(1f)) {
            RawText(
                text = detail?.title?.ifBlank { item.title } ?: item.title,
                color = NuxColors.DarkGray,
                fontWeight = FontWeight.Black,
                fontSize = 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            RawText(
                text = listOfNotNull(
                    item.version.takeIf { it.isNotBlank() },
                    item.category.takeIf { it.isNotBlank() },
                    item.displayDate.takeIf { it.isNotBlank() }
                ).joinToString(" · "),
                color = NuxColors.GrayNeutral,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        CompactCircleIconButton(
            onClick = {
                clipboard.setText(AnnotatedString(MCNewsService.toPlainText(item, detail)))
                Toast.makeText(context, context.getString(R.string.common_copied_clipboard), Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.testTag("news_detail_copy_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = stringResource(R.string.news_copy_notes),
                tint = NuxColors.DarkGray,
                modifier = Modifier.size(16.dp)
            )
        }
        CompactCircleIconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.common_close),
                tint = NuxColors.GrayNeutral,
                modifier = Modifier.size(17.dp)
            )
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    when {
        loading -> {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AmberSpinner(
                        modifier = Modifier.size(24.dp),
                        color = AmberUi.AccentSoft,
                        strokeWidth = 2.5.dp
                    )
                    Text(
                        text = stringResource(R.string.news_loading_changelog),
                        color = NuxColors.GrayNeutral,
                        fontSize = 12.sp
                    )
                }
            }
        }

        error != null -> {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    RawText(
                        text = error,
                        color = NuxColors.GrayNeutral,
                        fontSize = 12.sp
                    )
                    AmberButton(
                        text = stringResource(R.string.common_retry),
                        onClick = onRetry,
                        style = AmberButtonStyle.Primary
                    )
                }
            }
        }

        else -> {
            val loaded = detail
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val heroUrl = loaded?.imageUrl?.ifBlank { item.imageUrl } ?: item.imageUrl
                if (heroUrl.isNotBlank()) {
                    NuxNetworkImage(
                        model = heroUrl,
                        contentDescription = item.title,
                        fallbackInitials = item.version.ifBlank { "MC" },
                        shape = RoundedCornerShape(12.dp),
                        contentScale = ContentScale.Crop,
                        maxSidePx = 640,
                        showSpinner = true,
                        modifier = Modifier
                            .widthIn(max = 320.dp)
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .align(Alignment.CenterHorizontally)
                            .border(1.dp, NuxColors.CardBorder, RoundedCornerShape(12.dp))
                    )
                }

                if (versionMeta != null || item.manifestSha1.isNotBlank()) {
                    val sha = item.manifestSha1.ifBlank { versionMeta?.sha1.orEmpty() }
                    val metaShape = RoundedCornerShape(10.dp)
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(metaShape)
                            .background(NuxColors.SurfaceInput, metaShape)
                            .border(1.dp, NuxColors.CardBorder, metaShape)
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.version.isNotBlank()) {
                            MetaInfoChip(label = stringResource(R.string.news_meta_version), value = item.version)
                        }
                        if (versionMeta != null) {
                            MetaInfoChip(label = stringResource(R.string.news_meta_type), value = versionMeta.type.uppercase())
                        }
                        if (sha.isNotBlank()) {
                            MetaInfoChip(label = "SHA-1", value = sha.take(10))
                        }
                    }
                }

                if (loaded != null && loaded.blocks.isNotEmpty()) {
                    for (block in loaded.blocks) {
                        when (block) {
                            is PatchNoteBlock.Heading -> {
                                Spacer(modifier = Modifier.height(2.dp))
                                RawText(
                                    text = block.text,
                                    color = if (block.level == 1) AmberUi.Accent else NuxColors.DarkGray,
                                    fontSize = when (block.level) {
                                        1 -> 14.5.sp
                                        2 -> 13.5.sp
                                        else -> 12.5.sp
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            is PatchNoteBlock.Paragraph -> {
                                RawText(
                                    text = block.text,
                                    color = NuxColors.GrayNeutral,
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp
                                )
                            }
                            is PatchNoteBlock.Bullet -> {
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp)
                                            .size(4.5.dp)
                                            .background(AmberUi.AccentSoft, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    RawText(
                                        text = block.text,
                                        color = NuxColors.DarkGray.copy(alpha = 0.9f),
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            is PatchNoteBlock.Quote -> {
                                val quoteShape = RoundedCornerShape(10.dp)
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(quoteShape)
                                        .background(AmberUi.Accent.copy(alpha = 0.12f), quoteShape)
                                        .border(1.dp, AmberUi.AccentSoft.copy(alpha = 0.35f), quoteShape)
                                        .padding(10.dp)
                                ) {
                                    RawText(
                                        text = block.text,
                                        color = NuxColors.DarkGray,
                                        fontSize = 11.5.sp,
                                        fontStyle = FontStyle.Italic,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                            is PatchNoteBlock.Image -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    NuxNetworkImage(
                                        model = block.url,
                                        contentDescription = block.alt.ifBlank { item.title },
                                        fallbackInitials = "MC",
                                        shape = RoundedCornerShape(10.dp),
                                        contentScale = ContentScale.Crop,
                                        maxSidePx = 560,
                                        showSpinner = true,
                                        modifier = Modifier
                                            .widthIn(max = 320.dp)
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .border(1.dp, NuxColors.CardBorder, RoundedCornerShape(10.dp))
                                    )
                                    if (block.alt.isNotBlank()) {
                                        RawText(
                                            text = block.alt,
                                            color = NuxColors.GrayNeutral,
                                            fontSize = 10.5.sp,
                                            fontStyle = FontStyle.Italic
                                        )
                                    }
                                }
                            }
                            PatchNoteBlock.Divider -> {
                                HorizontalDivider(
                                    modifier = Modifier.padding(vertical = 3.dp),
                                    color = NuxColors.CardBorder
                                )
                            }
                        }
                    }
                } else if (item.summary.isNotBlank()) {
                    RawText(
                        text = item.summary,
                        color = NuxColors.GrayNeutral,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }

                val links = loaded?.links.orEmpty()
                if (links.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.news_related_links),
                        color = NuxColors.DarkGray,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        links.forEach { link ->
                            val chipShape = RoundedCornerShape(8.dp)
                            Row(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 32.dp)
                                    .clip(chipShape)
                                    .background(NuxColors.SurfaceElevated, chipShape)
                                    .border(1.dp, NuxColors.CardBorder, chipShape)
                                    .clickable { onOpenExternal(link.url) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Link,
                                    contentDescription = null,
                                    tint = AmberUi.Accent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                RawText(
                                    text = link.label,
                                    color = NuxColors.DarkGray,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                if (item.readMoreUrl.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    AmberButton(
                        text = stringResource(R.string.common_open_browser),
                        onClick = { onOpenExternal(item.readMoreUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("news_open_web_button"),
                        style = AmberButtonStyle.Ghost,
                        icon = "external"
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaInfoChip(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = "$label:",
            color = NuxColors.GrayNeutral,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.width(4.dp))
        RawText(
            text = value,
            color = NuxColors.DarkGray,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NovaGameAndDownloadDialogs.kt
// ----------------------------------------------------------------------------

/**
 * NovaCraft unified Game & Download Dialogs:
 * - ExitConfirmDialog
 * - GameConsolePanel
 * - NuxDownloadProgressDialog
 */

@Composable
fun ExitConfirmDialog(
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val context = LocalContext.current
    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        GamepadWindowHook()
        NoWindowAnimationHook()
        val dialogView = LocalView.current
        SideEffect {
            val win = (dialogView.parent as? DialogWindowProvider)?.window
            if (win != null) {
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                win.setGravity(Gravity.CENTER)
                win.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
            }
        }
        val shape = RoundedCornerShape(18.dp)
        NuxReadable(scale = 0.90f, boost = 1f) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .pointerInput(Unit) { detectTapGestures { onCancel() } }
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                val dialogWidth = minOf(maxWidth, 332.dp)
                Column(
                    modifier = Modifier
                        .width(dialogWidth)
                        .clip(shape)
                        .background(
                            Brush.verticalGradient(listOf(Color(0xF50E1626), Color(0xF7090F1A))),
                            shape
                        )
                        .border(1.dp, Amber.LineStrong.copy(alpha = 0.45f), shape)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Amber.DangerTint)
                                .border(1.dp, Amber.Danger.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = Amber.DangerSoft,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.exit_confirm_title),
                            color = Amber.Text,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.exit_confirm_body),
                        color = Amber.TextDim,
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PillButton(
                            label = stringResource(R.string.common_cancel),
                            filled = false,
                            onClick = {
                                HapticHelper.triggerButton(context)
                                onCancel()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PillButton(
                            label = stringResource(R.string.common_exit),
                            filled = true,
                            onClick = {
                                HapticHelper.triggerButton(context)
                                onConfirm()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PillButton(
    label: String,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.94f)
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 40.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (filled) Amber.Danger else Color.White.copy(alpha = 0.08f), shape)
            .border(1.dp, if (filled) Amber.DangerSoft.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.16f), shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (filled) Amber.Ink else Amber.Text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private enum class ConsoleLogFilter { ALL, WARN, ERROR }

private fun isConsoleError(line: String): Boolean =
    line.contains("error", ignoreCase = true) ||
        line.contains("exception", ignoreCase = true) ||
        line.contains("fatal", ignoreCase = true)

private fun isConsoleWarn(line: String): Boolean =
    !isConsoleError(line) && (
        line.contains("warn", ignoreCase = true) ||
            line.contains("warning", ignoreCase = true)
        )

/**
 * Compact floating Debug Log terminal HUD:
 * - Cutout-safe, non-zooming (NuxReadable 0.88f), fixed compact dimensions
 * - Live All / Warn / Error filter pills with counts
 * - One-tap Copy visible log, expand/collapse, and safe close
 */
@Composable
fun GameConsolePanel(
    modifier: Modifier,
    fps: () -> Int,
    logs: List<String>,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onFpsClick: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    var filter by remember { mutableStateOf(ConsoleLogFilter.ALL) }
    val safeLogs by remember(logs) {
        androidx.compose.runtime.derivedStateOf {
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
    val warnCount = remember(safeLogs) { safeLogs.count { isConsoleWarn(it) } }
    val errorCount = remember(safeLogs) { safeLogs.count { isConsoleError(it) } }
    val filteredLogs = remember(safeLogs, filter) {
        when (filter) {
            ConsoleLogFilter.ALL -> safeLogs
            ConsoleLogFilter.WARN -> java.util.Collections.unmodifiableList(safeLogs.filter { isConsoleWarn(it) })
            ConsoleLogFilter.ERROR -> java.util.Collections.unmodifiableList(safeLogs.filter { isConsoleError(it) })
        }
    }

    val shape = RoundedCornerShape(16.dp)
    val bgBrush = remember {
        Brush.verticalGradient(listOf(Color(0xF20D1524), Color(0xF6080D17)))
    }
    val borderBrush = remember {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.24f),
                Amber.LineStrong.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.12f)
            )
        )
    }

    NuxReadable(scale = 0.88f, boost = 1f) {
        Column(
            modifier = modifier
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top + WindowInsetsSides.Start + WindowInsetsSides.End))
                .widthIn(max = if (expanded) 396.dp else 264.dp)
                .fillMaxWidth(if (expanded) 0.88f else 0.68f)
                .clip(shape)
                .background(bgBrush, shape)
                .border(1.dp, borderBrush, shape)
                .testTag("game_console_panel")
        ) {
            // Compact header bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.26f))
                    .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AmberUi.Accent.copy(alpha = 0.22f))
                        .border(0.8.dp, AmberUi.AccentEdge.copy(alpha = 0.6f), RoundedCornerShape(6.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Terminal,
                        contentDescription = null,
                        tint = AmberUi.AccentSoft,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.console_title),
                    color = Amber.Text,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // Compact clickable FPS chip
                val fpsInteraction = remember { MutableInteractionSource() }
                val fpsPressed by fpsInteraction.collectIsPressedAsState()
                val fpsScale = rememberMenuPressScale(fpsPressed, 0.92f)
                Box(
                    modifier = Modifier
                        .graphicsLayer {
                            scaleX = fpsScale
                            scaleY = fpsScale
                        }
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.06f), CircleShape)
                        .border(0.8.dp, Color.White.copy(alpha = 0.12f), CircleShape)
                        .clickable(
                            interactionSource = fpsInteraction,
                            indication = LocalIndication.current,
                            role = Role.Button
                        ) {
                            HapticHelper.triggerButton(context)
                            onFpsClick()
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    FpsReadout(fps)
                }
                Spacer(modifier = Modifier.weight(1f))
                if (expanded) {
                    PanelIconButton(
                        icon = Icons.Outlined.ContentCopy,
                        contentDesc = stringResource(R.string.about_copy_info)
                    ) {
                        val payload = filteredLogs.takeLast(250).joinToString("\n")
                        if (payload.isNotEmpty()) {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cm?.setPrimaryClip(ClipData.newPlainText("NovaCraft Debug Log", payload))
                            Toast.makeText(context, context.getString(R.string.console_copied_toast), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                PanelIconButton(
                    icon = if (expanded) Icons.Outlined.UnfoldLess else Icons.Outlined.UnfoldMore,
                    contentDesc = stringResource(R.string.console_title),
                    onClick = onToggleExpanded
                )
                PanelIconButton(
                    icon = Icons.Outlined.Close,
                    contentDesc = stringResource(R.string.common_close),
                    onClick = onClose
                )
            }

            HubDivider()

            if (expanded) {
                // Filter pills row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.18f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ConsoleFilterChip(
                        label = "${stringResource(R.string.console_filter_all)} (${logs.size})",
                        selected = filter == ConsoleLogFilter.ALL,
                        accent = AmberUi.AccentSoft,
                        onClick = {
                            HapticHelper.triggerButton(context)
                            filter = ConsoleLogFilter.ALL
                        }
                    )
                    ConsoleFilterChip(
                        label = "${stringResource(R.string.console_filter_warn)} ($warnCount)",
                        selected = filter == ConsoleLogFilter.WARN,
                        accent = Color(0xFFFBBF24),
                        onClick = {
                            HapticHelper.triggerButton(context)
                            filter = ConsoleLogFilter.WARN
                        }
                    )
                    ConsoleFilterChip(
                        label = "${stringResource(R.string.console_filter_error)} ($errorCount)",
                        selected = filter == ConsoleLogFilter.ERROR,
                        accent = Amber.DangerSoft,
                        onClick = {
                            HapticHelper.triggerButton(context)
                            filter = ConsoleLogFilter.ERROR
                        }
                    )
                }

                val listState = rememberLazyListState()
                LaunchedEffect(filteredLogs.size, filteredLogs.lastOrNull()) {
                    if (filteredLogs.isNotEmpty()) {
                        listState.scrollToItem(filteredLogs.size - 1)
                    }
                }
                if (filteredLogs.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp)
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.console_empty),
                            color = Amber.TextFaint,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(158.dp)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        items(filteredLogs) { line -> LogLine(line, maxLines = 3) }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val tail = safeLogs.takeLast(3)
                    if (tail.isEmpty()) {
                        Text(
                            text = stringResource(R.string.console_empty),
                            color = Amber.TextFaint,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        tail.forEach { line -> LogLine(line, maxLines = 1) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsoleFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.92f)
    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(if (selected) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.05f), CircleShape)
            .border(1.dp, if (selected) accent.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.10f), CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.RadioButton,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = if (selected) accent else Amber.TextDim,
            fontSize = 9.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun PanelIconButton(
    icon: ImageVector,
    contentDesc: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.88f)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(28.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.06f), CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button
            ) {
                HapticHelper.triggerButton(context)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = Amber.TextDim,
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun LogLine(text: String, maxLines: Int) {
    val color = when {
        isConsoleError(text) -> Amber.DangerSoft
        isConsoleWarn(text) -> Color(0xFFFCD34D)
        text.startsWith("[Amber") || text.startsWith("[Nova") -> AmberUi.AccentSoft
        else -> Color(0xFFD8E0EC)
    }
    Text(
        text = text,
        color = color,
        fontFamily = FontFamily.Monospace,
        fontSize = 9.5.sp,
        lineHeight = 12.5.sp,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis
    )
}

private fun cleanDownloadStatus(context: Context, rawMessage: String, progress: Float): String {
    if (progress >= 0.97f) return context.getString(R.string.download_stage_finishing)
    val normalized = rawMessage.replace(Regex("\\s+"), " ").trim()
    if (normalized.isEmpty()) return context.getString(R.string.download_preparing_files)
    val lower = normalized.lowercase()
    val ratio = Regex("""(\d+\s*/\s*\d+)""").find(normalized)?.value?.replace(" ", "")
    val fileCount = Regex("""\((\d+)\s*(?:file|files|tệp)\)""", RegexOption.IGNORE_CASE)
        .find(normalized)?.groupValues?.getOrNull(1)
    return when {
        lower.contains("mengekstrak") || lower.contains("extract") || lower.contains("giải nén") ->
            if (fileCount != null) context.getString(R.string.download_stage_extract_count, fileCount)
            else context.getString(R.string.download_stage_extract)
        lower.contains("runtime") || lower.contains("jre-") || lower.contains("openjdk") ->
            context.getString(R.string.download_stage_runtime)
        lower.contains("library") || lower.contains("libraries") || lower.contains("thư viện") || lower.contains("pustaka") ->
            if (ratio != null) context.getString(R.string.download_stage_libs_count, ratio)
            else context.getString(R.string.download_stage_libs)
        lower.contains("asset") || lower.contains("tài nguyên") || lower.contains("sound") || lower.contains("âm thanh") ->
            if (ratio != null) context.getString(R.string.download_stage_assets_count, ratio)
            else context.getString(R.string.download_stage_assets)
        lower.contains("fabric") || lower.contains("neoforge") || lower.contains("quilt") ||
            lower.contains("forge") || lower.contains("loader") || lower.contains("trình nạp") ->
            context.getString(R.string.download_stage_loader)
        lower.contains("verif") || lower.contains("kiểm tra") || lower.contains("memeriksa") || lower.contains("sha") ->
            context.getString(R.string.download_stage_verify)
        lower.contains("client") || lower.contains("bản game") || lower.contains("klien") ->
            context.getString(R.string.download_stage_client)
        else -> {
            val cleaned = normalized.substringBefore(": ")
                .replace(Regex("""[A-Za-z0-9_.\-]+\.(?:properties|src|json|jar|so|zip|tar|gz|xz)\b"""), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleaned.length in 3..46 && !cleaned.contains('/')) cleaned
            else context.getString(R.string.download_preparing_files)
        }
    }
}

@Composable
fun NuxDownloadProgressDialog(
    instanceName: String,
    progress: Float,
    message: String,
    onDismissRequest: () -> Unit = {},
    onCancel: (() -> Unit)? = null
) {
    val context = LocalContext.current
    var minimized by remember { mutableStateOf(false) }
    val fraction = progress.coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = 380,
            easing = androidx.compose.animation.core.FastOutSlowInEasing
        ),
        label = "dl_progress_ring"
    )
    val percent = kotlin.math.round(animatedFraction * 100f).toInt().coerceIn(0, 100)

    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "dl_infinite")
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 1450,
                easing = androidx.compose.animation.core.LinearEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "dl_shimmer"
    )
    val orbitAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 2100,
                easing = androidx.compose.animation.core.LinearEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "dl_orbit"
    )
    val livePulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(
                durationMillis = 900,
                easing = androidx.compose.animation.core.FastOutSlowInEasing
            ),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "dl_live_pulse"
    )

    val dark = AmberUi.isDark
    val panelBg = if (dark) Color(0xF0131922) else Color(0xF7F8FAFC)
    val trackColor = if (dark) Color.White.copy(alpha = 0.11f) else Color.Black.copy(alpha = 0.10f)
    val accent = AmberUi.AccentSoft
    val borderColor = if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.12f)
    val statusText = remember(context, message, fraction) {
        cleanDownloadStatus(context, message, fraction)
    }
    val expandLabel = stringResource(R.string.download_expand)
    val minimizeLabel = stringResource(R.string.download_minimize)
    val liveBadgeLabel = stringResource(R.string.download_live_badge)

    val cancelInteraction = remember { MutableInteractionSource() }
    val cancelPressed by cancelInteraction.collectIsPressedAsState()
    val cancelScale = rememberMenuPressScale(cancelPressed)

    val toggleInteraction = remember { MutableInteractionSource() }
    val togglePressed by toggleInteraction.collectIsPressedAsState()
    val toggleScale = rememberMenuPressScale(togglePressed)

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = onCancel != null,
            dismissOnClickOutside = false
        )
    ) {
        val dialogWindow = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            dialogWindow?.let { w ->
                w.setLayout(
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                    android.view.ViewGroup.LayoutParams.MATCH_PARENT
                )
                w.setGravity(android.view.Gravity.CENTER)
                w.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                w.setWindowAnimations(0)
            }
        }
        GamepadWindowHook()
        NuxReadable(scale = 0.88f, boost = 1f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (minimized) Color.Transparent
                        else Color.Black.copy(alpha = if (dark) 0.44f else 0.28f)
                    )
                    .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Vertical))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = if (minimized) Alignment.BottomCenter else Alignment.Center
            ) {
                Box(
                    modifier = Modifier.animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioLowBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                ) {
                    if (minimized) {
                        // Ultra-compact docked mini pill so user can see the screen clearly
                        Row(
                            modifier = Modifier
                                .widthIn(min = 204.dp, max = 282.dp)
                                .clip(CircleShape)
                                .background(panelBg, CircleShape)
                                .border(1.dp, borderColor, CircleShape)
                                .graphicsLayer {
                                    scaleX = toggleScale
                                    scaleY = toggleScale
                                }
                                .clickable(
                                    interactionSource = toggleInteraction,
                                    indication = LocalIndication.current
                                ) {
                                    HapticHelper.triggerButton(context)
                                    minimized = false
                                }
                                .padding(start = 8.dp, end = 6.dp, top = 5.dp, bottom = 5.dp)
                                .testTag("download_mini_pill"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 2.6.dp.toPx()
                                    drawArc(
                                        color = trackColor,
                                        startAngle = 0f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
                                    )
                                    if (animatedFraction < 0.04f) {
                                        drawArc(
                                            color = accent,
                                            startAngle = -90f + orbitAngle,
                                            sweepAngle = 90f,
                                            useCenter = false,
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                width = stroke,
                                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                                            )
                                        )
                                    } else {
                                        drawArc(
                                            color = accent,
                                            startAngle = -90f,
                                            sweepAngle = (animatedFraction * 360f).coerceAtLeast(10f),
                                            useCenter = false,
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                width = stroke,
                                                cap = androidx.compose.ui.graphics.StrokeCap.Round
                                            )
                                        )
                                    }
                                }
                                Text(
                                    text = "$percent",
                                    color = Amber.Text,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = instanceName,
                                    color = Amber.Text,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = statusText,
                                    color = Amber.TextDim,
                                    fontSize = 9.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.UnfoldMore,
                                contentDescription = expandLabel,
                                tint = accent,
                                modifier = Modifier.size(16.dp)
                            )
                            if (onCancel != null) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(if (dark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f))
                                        .clickable {
                                            HapticHelper.triggerButton(context)
                                            onCancel()
                                        }
                                        .testTag("download_mini_cancel"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.common_cancel),
                                        tint = Amber.TextDim,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        // Compact centered floating card (fixed narrow width, never bloated or stretched)
                        val cardShape = RoundedCornerShape(18.dp)
                        Column(
                            modifier = Modifier
                                .widthIn(max = 268.dp)
                                .fillMaxWidth()
                                .clip(cardShape)
                                .background(panelBg, cardShape)
                                .border(1.dp, borderColor, cardShape)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .testTag("download_progress_card"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Circular progress gauge with smooth easing & indeterminate start orbit
                                Box(
                                    modifier = Modifier.size(52.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                        val stroke = 4.4.dp.toPx()
                                        drawArc(
                                            color = trackColor,
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = stroke)
                                        )
                                        if (animatedFraction < 0.04f) {
                                            drawArc(
                                                brush = Brush.sweepGradient(
                                                    listOf(Color.Transparent, accent, AmberUi.Accent)
                                                ),
                                                startAngle = -90f + orbitAngle,
                                                sweepAngle = 110f,
                                                useCenter = false,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = stroke,
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                                )
                                            )
                                        } else {
                                            val sweep = (animatedFraction * 360f).coerceAtLeast(12f)
                                            drawArc(
                                                color = accent.copy(alpha = 0.18f * livePulseAlpha),
                                                startAngle = -90f,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = stroke + 3.dp.toPx(),
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                                )
                                            )
                                            drawArc(
                                                brush = Brush.sweepGradient(
                                                    listOf(AmberUi.Accent, accent, AmberUi.Accent)
                                                ),
                                                startAngle = -90f,
                                                sweepAngle = sweep,
                                                useCenter = false,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(
                                                    width = stroke,
                                                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                                                )
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$percent%",
                                        color = Amber.Text,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = livePulseAlpha))
                                        )
                                        Text(
                                            text = stringResource(R.string.download_dialog_title),
                                            color = Amber.Text,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(accent.copy(alpha = 0.16f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = liveBadgeLabel,
                                                color = accent,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.5.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Text(
                                        text = instanceName,
                                        color = accent,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    androidx.compose.animation.AnimatedContent(
                                        targetState = statusText,
                                        transitionSpec = {
                                            (androidx.compose.animation.fadeIn(
                                                androidx.compose.animation.core.tween(220)
                                            ) + androidx.compose.animation.slideInVertically(
                                                androidx.compose.animation.core.tween(220)
                                            ) { it / 3 }) togetherWith
                                                (androidx.compose.animation.fadeOut(
                                                    androidx.compose.animation.core.tween(160)
                                                ) + androidx.compose.animation.slideOutVertically(
                                                    androidx.compose.animation.core.tween(160)
                                                ) { -it / 3 })
                                        },
                                        label = "dl_status_text"
                                    ) { currentStatus ->
                                        Text(
                                            text = currentStatus,
                                            color = Amber.TextDim,
                                            fontSize = 10.5.sp,
                                            lineHeight = 14.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // Thin accent micro-bar with smooth sweeping shimmer highlight
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(5.dp)
                                    .clip(CircleShape)
                                    .drawBehind {
                                        drawRect(trackColor)
                                        val isIndeterminate = animatedFraction < 0.04f
                                        if (isIndeterminate) {
                                            val segW = size.width * 0.34f
                                            val segX = (size.width + segW) * shimmerShift - segW
                                            drawRoundRect(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        AmberUi.Accent,
                                                        accent,
                                                        Color.Transparent
                                                    ),
                                                    startX = segX,
                                                    endX = segX + segW
                                                ),
                                                topLeft = Offset(segX, 0f),
                                                size = Size(segW, size.height),
                                                cornerRadius = CornerRadius(size.height / 2f)
                                            )
                                        } else {
                                            val w = (size.width * animatedFraction).coerceAtLeast(size.height)
                                            drawRoundRect(
                                                brush = Brush.horizontalGradient(listOf(AmberUi.Accent, accent)),
                                                size = Size(w, size.height),
                                                cornerRadius = CornerRadius(size.height / 2f)
                                            )
                                            val sheenW = (w * 0.32f).coerceAtLeast(20.dp.toPx())
                                            val sheenX = (w + sheenW) * shimmerShift - sheenW
                                            drawRoundRect(
                                                brush = Brush.horizontalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        Color.White.copy(alpha = 0.42f),
                                                        Color.Transparent
                                                    ),
                                                    startX = sheenX,
                                                    endX = sheenX + sheenW
                                                ),
                                                topLeft = Offset(sheenX.coerceIn(0f, w), 0f),
                                                size = Size(
                                                    (sheenX + sheenW).coerceAtMost(w) - sheenX.coerceAtLeast(0f),
                                                    size.height
                                                ).let { s -> Size(s.width.coerceAtLeast(0f), s.height) },
                                                cornerRadius = CornerRadius(size.height / 2f)
                                            )
                                        }
                                    }
                            )

                            // Compact footer: Minimize + Cancel side by side
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .graphicsLayer {
                                            scaleX = toggleScale
                                            scaleY = toggleScale
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (dark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f), RoundedCornerShape(8.dp))
                                        .border(1.dp, borderColor, RoundedCornerShape(8.dp))
                                        .clickable(
                                            interactionSource = toggleInteraction,
                                            indication = LocalIndication.current
                                        ) {
                                            HapticHelper.triggerButton(context)
                                            minimized = true
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("download_minimize_button"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.UnfoldLess,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = minimizeLabel,
                                            color = Amber.TextDim,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (onCancel != null) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .graphicsLayer {
                                                scaleX = cancelScale
                                                scaleY = cancelScale
                                            }
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(NuxColors.ErrorRed.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                            .border(1.dp, NuxColors.ErrorRed.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                                            .clickable(
                                                interactionSource = cancelInteraction,
                                                indication = LocalIndication.current
                                            ) {
                                                HapticHelper.triggerButton(context)
                                                onCancel()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 6.dp)
                                            .testTag("download_cancel_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.common_cancel),
                                            color = Amber.Text,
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
            }
        }
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NovaUtilityDialogs.kt
// ----------------------------------------------------------------------------

// ============================================================================
// NovaCraft Unified Utility Dialogs (Crash, Storage, Import Layout, Renderer Warning, Delete Instance)
// ============================================================================

@Composable
fun NuxCrashDialog(
    crashInfo: GameCrashInfo,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val logFile = remember(crashInfo.fullLogPath) {
        if (crashInfo.fullLogPath.isNotBlank()) File(crashInfo.fullLogPath)
        else File(context.filesDir, "latestlog.txt")
    }

    NuxDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 900.dp),
        fillMaxHeight = true,
        compact = true
    ) {
        AmberCrashPanel(
            info = crashInfo,
            logText = crashInfo.logSnippet,
            logFile = logFile,
            onClose = onDismiss
        )
    }
}

@Composable
fun AmberStorageIntro(
    initiallyVisible: Boolean,
    onOpenSettings: () -> Unit,
    onFinished: () -> Unit
) {
    var visible by remember { mutableStateOf(initiallyVisible) }

    if (visible) {
        AmberAlert(
            onDismissRequest = {
                visible = false
                onFinished()
            },
            title = stringResource(R.string.storage_intro_title),
            icon = "gear",
            accent = Amber.Yellow,
            actions = {
                AmberButton(
                    text = stringResource(R.string.common_later),
                    onClick = {
                        visible = false
                        onFinished()
                    },
                    modifier = Modifier.weight(1f),
                    style = AmberButtonStyle.Ghost
                )
                AmberButton(
                    text = stringResource(R.string.storage_intro_open_settings),
                    onClick = {
                        visible = false
                        onOpenSettings()
                    },
                    modifier = Modifier.weight(1f),
                    style = AmberButtonStyle.Primary
                )
            }
        ) {
            Text(
                text = stringResource(R.string.storage_intro_body1),
                color = Amber.Text,
                fontSize = 14.sp,
                lineHeight = 21.sp
            )
            Text(
                text = stringResource(R.string.storage_intro_body2),
                color = Amber.TextDim,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
fun NuxImportLayoutDialog(
    buttonCount: Int,
    macroCommands: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    sourceName: String = "",
    skipped: Int = 0
) {
    AmberAlert(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.import_layout_title),
        icon = "warning",
        accent = Amber.Yellow,
        actions = {
            AmberButton(
                text = stringResource(R.string.common_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                style = AmberButtonStyle.Ghost
            )
            AmberButton(
                text = stringResource(R.string.import_layout_replace),
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                style = AmberButtonStyle.Primary,
                icon = "download"
            )
        }
    ) {
        Text(
            text = stringResource(R.string.import_layout_body, buttonCount),
            color = Amber.TextDim,
            fontSize = 14.sp,
            lineHeight = 21.sp
        )
        if (sourceName.isNotEmpty()) {
            val note = if (skipped > 0) {
                stringResource(R.string.import_layout_skipped, skipped)
            } else {
                stringResource(R.string.import_layout_all_converted)
            }
            Text(
                text = stringResource(R.string.import_layout_origin, sourceName, note),
                color = Amber.TextDim,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
        if (macroCommands > 0) {
            Text(
                text = stringResource(R.string.import_layout_macros, macroCommands),
                color = Amber.TextDim,
                fontSize = 14.sp,
                lineHeight = 21.sp,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
fun NuxRendererWarningDialog(
    renderer: NuxRendererInfo,
    mcVersion: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AmberAlert(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.renderer_warning_title),
        icon = "warning",
        accent = Amber.Yellow,
        actions = {
            AmberButton(
                text = stringResource(R.string.common_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                style = AmberButtonStyle.Ghost
            )
            AmberButton(
                text = stringResource(R.string.renderer_warning_proceed),
                onClick = onConfirm,
                modifier = Modifier.weight(1.3f),
                style = AmberButtonStyle.Primary
            )
        }
    ) {
        AmberInfoBox {
            Text(
                text = renderer.displayName,
                color = Amber.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = stringResource(R.string.renderer_warning_mc_version, mcVersion),
                color = Amber.TextDim,
                fontSize = 13.sp,
                maxLines = 1
            )
        }
        Text(
            text = stringResource(R.string.renderer_warning_body, mcVersion),
            color = Amber.TextDim,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            modifier = Modifier.padding(top = 12.dp)
        )
        if (renderer.compatibility.isNotBlank()) {
            Text(
                text = stringResource(R.string.renderer_warning_official_support, renderer.compatibility),
                color = Amber.Yellow,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 19.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun NuxDeleteInstanceDialog(
    instance: Instance,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val loaderLine = buildString {
        append("Minecraft ")
        append(instance.mcVersion)
        append("  \u00B7  ")
        append(instance.loader.uppercase())
        if (instance.loaderVersion.isNotBlank()) {
            append(" ")
            append(instance.loaderVersion)
        }
    }

    AmberAlert(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.delete_instance_title),
        icon = "trash",
        accent = Amber.Danger,
        actions = {
            AmberButton(
                text = stringResource(R.string.common_cancel),
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                style = AmberButtonStyle.Ghost
            )
            AmberButton(
                text = stringResource(R.string.common_delete),
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                style = AmberButtonStyle.Danger,
                icon = "trash"
            )
        }
    ) {
        AmberInfoBox {
            Text(
                text = instance.name,
                color = Amber.Text,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = loaderLine,
                color = Amber.TextDim,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = stringResource(R.string.delete_instance_warning),
            color = Amber.TextDim,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxAboutDialog.kt
// ----------------------------------------------------------------------------

private const val COPY = "Copyright \u00A9"
private const val GPL_URL = "https://www.gnu.org/licenses/gpl-3.0.html"
private const val CO_DEVELOPER_NAME = "MinhToi"

private data class AboutProject(
    val title: String = "",
    val titleRes: Int = 0,
    val copyright: String,
    val license: String,
    val descRes: Int,
    val url: String
)

private data class OpenSourceLibrary(
    val name: String,
    val copyright: String,
    val license: String,
    val roleRes: Int,
    val url: String
)

private val PROJECTS = listOf(
    AboutProject(
        title = "NovaCraft",
        copyright = "$COPY 2026 ItsVynzzzz & Contributors",
        license = "GNU General Public License v3.0 (GPL-3.0)",
        descRes = R.string.about_project_novacraft_desc,
        url = "https://github.com/ItsVynzzzz/AmberLauncher"
    ),
    AboutProject(
        title = "Zalith Launcher 2",
        copyright = "$COPY 2024-2026 MovTery & Contributors",
        license = "GNU General Public License v3.0 (GPL-3.0)",
        descRes = R.string.about_project_zalith_desc,
        url = "https://github.com/ZalithLauncher/ZalithLauncher2"
    ),
    AboutProject(
        title = "PojavLauncher",
        copyright = "$COPY 2020-present PojavLauncherTeam & Contributors",
        license = "GNU Lesser General Public License v3.0 (LGPL-3.0)",
        descRes = R.string.about_project_pojav_desc,
        url = "https://github.com/PojavLauncherTeam/PojavLauncher"
    ),
    AboutProject(
        titleRes = R.string.about_project_nux_title,
        copyright = "$COPY 2026 IsraaDeveloper & Contributors",
        license = "GNU General Public License v3.0 (GPL-3.0)",
        descRes = R.string.about_project_nux_desc,
        url = "https://github.com/IsraaDeveloper/nuxlabs"
    )
)

private val LIBRARIES = listOf(
    OpenSourceLibrary(
        name = "Zalith Launcher 2",
        copyright = "$COPY 2024-2026 MovTery & Contributors",
        license = "GPL-3.0 License",
        roleRes = R.string.about_lib_zalith_role,
        url = "https://github.com/ZalithLauncher/ZalithLauncher2"
    ),
    OpenSourceLibrary(
        name = "PojavLauncher",
        copyright = "$COPY 2020-present PojavLauncherTeam & Contributors",
        license = "LGPL-3.0 License",
        roleRes = R.string.about_lib_pojav_role,
        url = "https://github.com/PojavLauncherTeam/PojavLauncher"
    ),
    OpenSourceLibrary(
        name = "Horizon (Android port)",
        copyright = "$COPY 2026 Ludovic Marie, Vasysik & Contributors",
        license = "MIT License",
        roleRes = R.string.about_lib_horizon_role,
        url = ""
    ),
    OpenSourceLibrary(
        name = "MobileGlues",
        copyright = "$COPY 2023-2026 MobileGlues Team",
        license = "LGPL-2.1 License",
        roleRes = R.string.about_lib_mobileglues_role,
        url = "https://github.com/FCL-Team/MobileGlues"
    ),
    OpenSourceLibrary(
        name = "LWJGL - Lightweight Java Game Library",
        copyright = "$COPY 2012-present LWJGL All rights reserved",
        license = "BSD 3-Clause License",
        roleRes = R.string.about_lib_lwjgl_role,
        url = "https://github.com/LWJGL/lwjgl3"
    ),
    OpenSourceLibrary(
        name = "SDL3 & sdl2-compat",
        copyright = "$COPY 1997-2026 Sam Lantinga",
        license = "Zlib License",
        roleRes = R.string.about_lib_sdl3_role,
        url = "https://github.com/libsdl-org/SDL"
    ),
    OpenSourceLibrary(
        name = "Mesa 3D (Zink / Turnip / VirGL)",
        copyright = "$COPY The Mesa Authors",
        license = "MIT License",
        roleRes = R.string.about_lib_mesa_role,
        url = "https://mesa3d.org/"
    ),
    OpenSourceLibrary(
        name = "ANGLE",
        copyright = "$COPY 2018 The ANGLE Project Authors",
        license = "BSD 3-Clause License",
        roleRes = R.string.about_lib_angle_role,
        url = "https://angleproject.org/"
    ),
    OpenSourceLibrary(
        name = "ByteHook",
        copyright = "$COPY 2020-2024 ByteDance, Inc.",
        license = "MIT License",
        roleRes = R.string.about_lib_bytehook_role,
        url = "https://github.com/bytedance/bhook"
    ),
    OpenSourceLibrary(
        name = "TouchController (proxy client)",
        copyright = "$COPY fifth_light",
        license = "LGPL-3.0",
        roleRes = R.string.about_lib_touchcontroller_role,
        url = "https://github.com/TouchController/TouchController"
    ),
    OpenSourceLibrary(
        name = "Jetpack Compose & Material 3",
        copyright = "$COPY The Android Open Source Project",
        license = "Apache 2.0",
        roleRes = R.string.about_lib_compose_role,
        url = "https://developer.android.com/jetpack/compose"
    ),
    OpenSourceLibrary(
        name = "Modrinth API",
        copyright = "$COPY Rinth, Inc. & Community",
        license = "Open API / AGPL",
        roleRes = R.string.about_lib_modrinth_role,
        url = "https://modrinth.com"
    ),
    OpenSourceLibrary(
        name = "sora-editor",
        copyright = "Copyright (C) 2020-2026 Rosemoe",
        license = "LGPL-2.1 License",
        roleRes = R.string.about_lib_sora_role,
        url = "https://github.com/Rosemoe/sora-editor"
    ),
    OpenSourceLibrary(
        name = "skinview3d",
        copyright = "$COPY Kent Rasmussen & contributors",
        license = "MIT License",
        roleRes = R.string.about_lib_skinview3d_role,
        url = "https://github.com/bs-community/skinview3d"
    ),
    OpenSourceLibrary(
        name = "OkHttp & Okio",
        copyright = "$COPY Square, Inc.",
        license = "Apache 2.0",
        roleRes = R.string.about_lib_okhttp_role,
        url = "https://github.com/square/okhttp"
    )
)

private fun openLink(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (e: Exception) {
        // Tidak ada peramban: tidak ada yang bisa dilakukan, biarkan dialog tetap terbuka.
    }
}

private fun appVersionName(context: Context): String {
    return try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: ""
    } catch (e: Exception) {
        ""
    }
}

/**
 * Compact, centered floating About Hub matching the redesigned GameMenuSheet Command Hub.
 * Explicit MATCH_PARENT/CENTER dialog window layout prevents enlargement, distortion, or skew.
 */
@Composable
fun NuxAboutDialog(
    onDismissRequest: () -> Unit
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    val scroll = rememberScrollState()
    LaunchedEffect(tab) { scroll.scrollTo(0) }

    val version = remember(context) { appVersionName(context) }
    val onOpen: (String) -> Unit = remember(context) { { url: String -> openLink(context, url) } }
    val tabs = listOf(
        Triple(stringResource(R.string.about_tab_overview), Icons.Outlined.Info, 0),
        Triple(stringResource(R.string.about_tab_libraries, LIBRARIES.size), Icons.Outlined.Extension, 1),
        Triple("GPL-3.0", Icons.Outlined.Gavel, 2)
    )

    val appLabel = stringResource(R.string.app_name)
    fun copyAppInfo() {
        HapticHelper.triggerButton(context)
        val info = buildString {
            append(appLabel)
            if (version.isNotBlank()) append(" v").append(version)
            append("\nAndroid ").append(Build.VERSION.RELEASE)
            append(" (API ").append(Build.VERSION.SDK_INT).append(")")
            append("\nDevice: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL)
        }
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText(appLabel, info))
        Toast.makeText(context, context.getString(R.string.about_info_copied), Toast.LENGTH_SHORT).show()
    }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        GamepadWindowHook()
        val dialogView = LocalView.current
        SideEffect {
            val win = (dialogView.parent as? DialogWindowProvider)?.window
            if (win != null) {
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                win.setGravity(Gravity.CENTER)
                win.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                val attrs = win.attributes
                var changed = false
                if (attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) {
                    attrs.flags = attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv()
                    changed = true
                }
                if (attrs.windowAnimations != 0) {
                    attrs.windowAnimations = 0
                    changed = true
                }
                if (changed) win.attributes = attrs
            }
        }

        val hubShape = RoundedCornerShape(20.dp)
        val hubBg = remember {
            Brush.verticalGradient(listOf(Color(0xFC0D1524), Color(0xFE090F1A)))
        }
        val hubBorder = remember {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.24f),
                    Amber.LineStrong.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.12f)
                )
            )
        }

        NuxReadable(scale = 0.90f, boost = 1f) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .pointerInput(Unit) { detectTapGestures { onDismissRequest() } }
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                val useRail = maxWidth >= 460.dp
                val hubWidth = if (useRail) minOf(maxWidth, 620.dp) else minOf(maxWidth, 380.dp)
                val hubHeight = minOf(maxHeight, if (useRail) 430.dp else 560.dp)

                Column(
                    modifier = Modifier
                        .width(hubWidth)
                        .height(hubHeight)
                        .clip(hubShape)
                        .background(hubBg, hubShape)
                        .border(1.dp, hubBorder, hubShape)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .testTag("about_hub_dialog")
                ) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Brand(version, modifier = Modifier.weight(1f))
                        val copyInteraction = remember { MutableInteractionSource() }
                        val copyPressed by copyInteraction.collectIsPressedAsState()
                        val copyScale = rememberMenuPressScale(copyPressed, 0.92f)
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .graphicsLayer {
                                    scaleX = copyScale
                                    scaleY = copyScale
                                }
                                .clip(CircleShape)
                                .background(AmberUi.Accent.copy(alpha = 0.16f), CircleShape)
                                .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.50f), CircleShape)
                                .clickable(
                                    interactionSource = copyInteraction,
                                    indication = LocalIndication.current,
                                    role = Role.Button,
                                    onClick = ::copyAppInfo
                                )
                                .padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = null,
                                tint = AmberUi.AccentSoft,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = stringResource(R.string.about_copy_info),
                                color = Amber.Text,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        val closeInteraction = remember { MutableInteractionSource() }
                        val closePressed by closeInteraction.collectIsPressedAsState()
                        val closeScale = rememberMenuPressScale(closePressed, 0.88f)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .graphicsLayer {
                                    scaleX = closeScale
                                    scaleY = closeScale
                                }
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.07f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable(
                                    interactionSource = closeInteraction,
                                    indication = LocalIndication.current,
                                    role = Role.Button
                                ) {
                                    HapticHelper.triggerButton(context)
                                    onDismissRequest()
                                }
                                .testTag("about_close_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.common_close),
                                tint = Amber.Text,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    HubDivider()

                    if (useRail) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(142.dp)
                                    .fillMaxHeight()
                                    .background(Color.Black.copy(alpha = 0.24f))
                                    .padding(horizontal = 10.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                tabs.forEach { (label, icon, index) ->
                                    RailTab(
                                        label = label,
                                        icon = icon,
                                        selected = index == tab,
                                        modifier = Modifier.testTag("about_tab_$index")
                                    ) {
                                        HapticHelper.triggerButton(context)
                                        tab = index
                                    }
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                CloseButton(
                                    onClick = {
                                        HapticHelper.triggerButton(context)
                                        onDismissRequest()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .fillMaxHeight()
                                    .background(Color.White.copy(alpha = 0.08f))
                            )
                            AboutContent(
                                tab = tab,
                                onOpen = onOpen,
                                scroll = scroll,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.Black.copy(alpha = 0.20f))
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            tabs.forEach { (label, icon, index) ->
                                val selected = index == tab
                                val interaction = remember { MutableInteractionSource() }
                                val pressed by interaction.collectIsPressedAsState()
                                val scale = rememberMenuPressScale(pressed, 0.94f)
                                val shape = RoundedCornerShape(10.dp)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .graphicsLayer {
                                            scaleX = scale
                                            scaleY = scale
                                        }
                                        .clip(shape)
                                        .background(
                                            if (selected) AmberUi.Accent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.04f),
                                            shape
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) AmberUi.AccentEdge.copy(alpha = 0.72f) else Color.White.copy(alpha = 0.08f),
                                            shape
                                        )
                                        .clickable(
                                            interactionSource = interaction,
                                            indication = LocalIndication.current,
                                            role = Role.Tab
                                        ) {
                                            HapticHelper.triggerButton(context)
                                            tab = index
                                        }
                                        .testTag("about_tab_$index")
                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (selected) AmberUi.AccentSoft else Amber.TextDim,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        color = if (selected) Amber.Text else Amber.TextDim,
                                        fontSize = 10.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        HubDivider()
                        AboutContent(
                            tab = tab,
                            onOpen = onOpen,
                            scroll = scroll,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutContent(
    tab: Int,
    onOpen: (String) -> Unit,
    scroll: ScrollState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clipToBounds()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (tab) {
            0 -> OverviewTab(onOpen)
            1 -> LibrariesTab(onOpen)
            else -> LicenseTab(onOpen)
        }
    }
}

@Composable
private fun OverviewTab(onOpen: (String) -> Unit) {
    AboutTitle(
        title = stringResource(R.string.about_overview_title),
        subtitle = stringResource(R.string.about_overview_subtitle)
    )
    Notice(
        title = stringResource(R.string.about_unofficial_notice_title),
        body = stringResource(R.string.about_unofficial_notice_body),
        highlight = true
    )
    SubHeading(stringResource(R.string.about_section_dev_team))
    CoDeveloperCard(
        name = CO_DEVELOPER_NAME,
        role = stringResource(R.string.about_co_dev_role),
        description = stringResource(R.string.about_co_dev_desc)
    )
    SubHeading(stringResource(R.string.about_section_special_thanks))
    ThanksCard(
        icon = Icons.Outlined.AutoAwesome,
        title = stringResource(R.string.about_thanks_authors_title),
        body = stringResource(R.string.about_thanks_authors_body)
    )
    ThanksCard(
        icon = Icons.Outlined.Groups,
        title = stringResource(R.string.about_thanks_community_title),
        body = stringResource(R.string.about_thanks_community_body)
    )
    SubHeading(stringResource(R.string.about_section_projects))
    for (project in PROJECTS) {
        ProjectRow(project, onOpen)
    }
    Notice(
        title = stringResource(R.string.about_mc_disclaimer_title),
        body = stringResource(R.string.about_mc_disclaimer_body),
        highlight = false
    )
}

@Composable
private fun LibrariesTab(onOpen: (String) -> Unit) {
    AboutTitle(
        title = stringResource(R.string.about_libraries_title),
        subtitle = stringResource(R.string.about_libraries_subtitle)
    )
    for (lib in LIBRARIES) {
        LibraryRow(lib, onOpen)
    }
}

@Composable
private fun LicenseTab(onOpen: (String) -> Unit) {
    AboutTitle(
        title = stringResource(R.string.about_license_title),
        subtitle = stringResource(R.string.about_license_subtitle)
    )
    Body(stringResource(R.string.about_license_body))
    SubHeading(stringResource(R.string.about_license_freedoms_title))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Numbered(1, stringResource(R.string.about_license_freedom_1))
        Numbered(2, stringResource(R.string.about_license_freedom_2))
        Numbered(3, stringResource(R.string.about_license_freedom_3))
        Numbered(4, stringResource(R.string.about_license_freedom_4))
    }
    SubHeading(stringResource(R.string.about_license_sec7_title))
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Bullet(stringResource(R.string.about_license_sec7_1))
        Bullet(stringResource(R.string.about_license_sec7_2))
        Bullet(stringResource(R.string.about_license_sec7_3))
    }
    Spacer(modifier = Modifier.height(2.dp))
    AmberButton(
        text = stringResource(R.string.about_license_read_full),
        onClick = { onOpen(GPL_URL) },
        modifier = Modifier.fillMaxWidth(),
        style = AmberButtonStyle.Ghost,
        icon = "external"
    )
}

// ---------------------------------------------------------------------------------------------
// Compact About Hub components
// ---------------------------------------------------------------------------------------------

@Composable
private fun Brand(version: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.novacraft_block_icon_1795684587034),
            contentDescription = stringResource(R.string.about_logo_cd),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(9.dp))
                .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.app_name),
                    color = Amber.Text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (version.isNotBlank()) {
                    Text(
                        text = "v$version",
                        color = AmberUi.AccentSoft,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AmberUi.Accent.copy(alpha = 0.18f))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                }
            }
            Text(
                text = stringResource(R.string.about_unofficial_notice_title),
                color = Amber.TextDim,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RailTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.94f)
    val shape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .heightIn(min = 38.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(if (selected) AmberUi.Accent.copy(alpha = 0.24f) else Color.Transparent, shape)
            .border(1.dp, if (selected) AmberUi.AccentEdge.copy(alpha = 0.72f) else Color.Transparent, shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) AmberUi.AccentSoft else Amber.TextDim,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = label,
            color = if (selected) Amber.Text else Amber.TextDim,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CloseButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.94f)
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(Color.White.copy(alpha = 0.06f), shape)
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.common_close),
            color = Amber.Text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun CoDeveloperCard(
    name: String,
    role: String,
    description: String
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.045f))
            .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.42f), shape)
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(AmberUi.Accent.copy(alpha = 0.20f))
                .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.PersonOutline,
                contentDescription = role,
                tint = AmberUi.AccentSoft,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = name,
                    color = Amber.Text,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Chip(stringResource(R.string.about_co_dev_badge))
            }
            Text(
                text = role,
                color = AmberUi.AccentSoft,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = description,
                color = Amber.TextDim,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun ThanksCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color.White.copy(alpha = 0.04f))
            .border(1.dp, Color.White.copy(alpha = 0.09f), shape)
            .padding(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(AmberUi.Accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = AmberUi.AccentSoft,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    color = Amber.Text,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = Icons.Outlined.FavoriteBorder,
                    contentDescription = null,
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(13.dp)
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                color = Amber.TextDim,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun AboutTitle(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            color = Amber.Text,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = subtitle,
            color = Amber.TextDim,
            fontSize = 11.sp,
            lineHeight = 15.sp
        )
    }
}

@Composable
private fun SubHeading(text: String) {
    Text(
        text = text.uppercase(),
        color = AmberUi.AccentSoft,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier.padding(top = 4.dp)
    )
}

@Composable
private fun Body(text: String) {
    Text(
        text = text,
        color = Amber.TextDim,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    )
}

@Composable
private fun Notice(title: String, body: String, highlight: Boolean) {
    val shape = RoundedCornerShape(12.dp)
    val fill = if (highlight) AmberUi.Accent.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.04f)
    val line = if (highlight) AmberUi.AccentEdge.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.09f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(fill)
            .border(1.dp, line, shape)
            .padding(10.dp)
    ) {
        Text(
            text = title,
            color = if (highlight) AmberUi.AccentSoft else Amber.Text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = body,
            color = Amber.TextDim,
            fontSize = 10.5.sp,
            lineHeight = 14.5.sp
        )
    }
}

@Composable
private fun ProjectRow(project: AboutProject, onOpen: (String) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val hasUrl = project.url.isNotBlank()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Amber.Fill)
            .border(1.dp, Amber.Line, shape)
            .then(if (hasUrl) Modifier.amberTap { onOpen(project.url) } else Modifier)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (project.titleRes != 0) stringResource(project.titleRes) else project.title,
                color = Amber.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (hasUrl) {
                Spacer(modifier = Modifier.width(8.dp))
                AmberIcon("external", 16.dp, Amber.TextDim)
            }
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = project.copyright,
            color = Amber.TextFaint,
            fontSize = 12.sp
        )
        Text(
            text = project.license,
            color = Amber.TextFaint,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(project.descRes),
            color = Amber.TextDim,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun LibraryRow(lib: OpenSourceLibrary, onOpen: (String) -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    val hasUrl = lib.url.isNotBlank()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Amber.Fill)
            .border(1.dp, Amber.Line, shape)
            .then(if (hasUrl) Modifier.amberTap { onOpen(lib.url) } else Modifier)
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = lib.name,
                color = Amber.Text,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Chip(lib.license.removeSuffix(" License"))
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = lib.copyright,
            color = Amber.TextFaint,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(lib.roleRes),
            color = Amber.TextDim,
            fontSize = 13.sp,
            lineHeight = 19.sp
        )
    }
}

@Composable
private fun Chip(text: String) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Amber.YellowTint)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = text,
            color = Amber.Yellow,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun Numbered(number: Int, text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(Amber.YellowTint, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number.toString(),
                color = Amber.Yellow,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            color = Amber.TextDim,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun Bullet(text: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .padding(top = 7.dp, start = 7.dp)
                .size(6.dp)
                .background(Amber.Yellow, CircleShape)
        )
        Spacer(modifier = Modifier.width(13.dp))
        Text(
            text = text,
            color = Amber.TextDim,
            fontSize = 14.sp,
            lineHeight = 21.sp,
            modifier = Modifier.weight(1f)
        )
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxAddonImportDialog.kt
// ----------------------------------------------------------------------------

private data class AddonTypeOption(val id: String, val labelRes: Int, val icon: String)

private val ADDON_TYPES = listOf(
    AddonTypeOption("mods", R.string.addon_type_mods, "🧩"),
    AddonTypeOption("worlds", R.string.addon_type_worlds, "🌍"),
    AddonTypeOption("horizon_mods", R.string.addon_type_horizon_mods, "⚡"),
    AddonTypeOption("modpacks", R.string.addon_type_modpacks, "📦"),
    AddonTypeOption("resourcepacks", R.string.addon_type_resourcepacks, "🎨"),
    AddonTypeOption("shaderpacks", R.string.addon_type_shaderpacks, "✨"),
    AddonTypeOption("horizon_shaders", R.string.addon_type_horizon_shaders, "🌟")
)

@Composable
fun NuxAddonImportDialog(
    pendingImport: PendingAddonImport,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val instances by InstanceManager.instances.collectAsState()
    val activeInstance by InstanceManager.selectedInstance.collectAsState()

    var selectedType by remember {
        mutableStateOf(
            if (ADDON_TYPES.any { it.id == pendingImport.suggestedType }) {
                pendingImport.suggestedType
            } else {
                "mods"
            }
        )
    }

    val isHorizonAddon = selectedType == "horizon_mods" || selectedType == "horizon_shaders"

    var selectedInstance by remember {
        mutableStateOf<Instance?>(
            when {
                isHorizonAddon -> {
                    activeInstance?.takeIf { com.aistudio.novacraft.launcher.core.mods.HorizonEngine.isEngine(it.loader) }
                        ?: instances.firstOrNull { com.aistudio.novacraft.launcher.core.mods.HorizonEngine.isEngine(it.loader) }
                        ?: activeInstance ?: instances.firstOrNull()
                }
                selectedType == "mods" || selectedType == "modpacks" -> {
                    activeInstance?.takeIf { !com.aistudio.novacraft.launcher.core.mods.HorizonEngine.isEngine(it.loader) }
                        ?: instances.firstOrNull { !com.aistudio.novacraft.launcher.core.mods.HorizonEngine.isEngine(it.loader) }
                        ?: activeInstance ?: instances.firstOrNull()
                }
                else -> activeInstance ?: instances.firstOrNull()
            }
        )
    }

    var isImporting by remember { mutableStateOf(false) }
    var importStatusText by remember { mutableStateOf("") }
    var importCurrent by remember { mutableStateOf(0) }
    var importTotal by remember { mutableStateOf(0) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    NuxWindowDialog(
        onDismissRequest = {
            if (!isImporting) {
                NovaUnifiedFileImportEngine.clearPendingImport()
                onDismiss()
            }
        },
        properties = DialogProperties(
            dismissOnBackPress = !isImporting,
            dismissOnClickOutside = !isImporting,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            NuxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .fillMaxHeight(0.92f),
                backgroundColor = NuxColors.Panel,
                borderColor = NuxColors.CardBorder,
                cornerRadius = NuxSizes.CornerRadiusLarge,
                fillMaxHeight = false
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NuxColors.YellowPale)
                                    .border(1.dp, NuxColors.CardBorder, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "📥", fontSize = 16.sp)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.addon_installer_title),
                                    color = NuxColors.DarkGray,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.sp,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = stringResource(R.string.addon_installer_subtitle),
                                    color = NuxColors.SageGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (!isImporting) {
                            val closeShape = RoundedCornerShape(8.dp)
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(closeShape)
                                    .background(NuxColors.SurfaceInput, closeShape)
                                    .border(NuxSizes.BorderWidth, NuxColors.CardBorder, closeShape)
                                    .clickable {
                                        NovaUnifiedFileImportEngine.clearPendingImport()
                                        onDismiss()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✕",
                                    color = NuxColors.DarkGray,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scrollable Dialog Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // File Info Box
                        val fileCardShape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(fileCardShape)
                                .background(NuxColors.SurfaceWhite, fileCardShape)
                                .border(1.dp, NuxColors.DarkGray.copy(alpha = 0.27f), fileCardShape)
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(NuxColors.SurfaceElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val icon = when (selectedType) {
                                        "mods" -> "🧩"
                                        "worlds" -> "🌍"
                                        "horizon_mods" -> "⚡"
                                        "modpacks" -> "📦"
                                        "resourcepacks" -> "🎨"
                                        "shaderpacks" -> "✨"
                                        "horizon_shaders" -> "🌟"
                                        else -> "📄"
                                    }
                                    Text(text = icon, fontSize = 20.sp)
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pendingImport.fileName,
                                        color = NuxColors.DarkGray,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = stringResource(R.string.addon_file_info, selectedType.uppercase()),
                                        color = NuxColors.GrayNeutral,
                                        fontSize = 10.5.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Type Selector Chips
                        Text(
                            text = stringResource(R.string.addon_category_label),
                            color = NuxColors.GrayNeutral,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(ADDON_TYPES) { option ->
                                val isSelected = selectedType == option.id
                                val chipShape = RoundedCornerShape(8.dp)
                                Box(
                                    modifier = Modifier
                                        .clip(chipShape)
                                        .background(
                                            if (isSelected) NuxColors.YellowPale else NuxColors.SurfaceElevated,
                                            chipShape
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) NuxColors.ForestGreen else NuxColors.DarkGray.copy(alpha = 0.19f),
                                            shape = chipShape
                                        )
                                        .clickable(enabled = !isImporting) {
                                            selectedType = option.id
                                            val wantsRust = option.id == "horizon_mods" || option.id == "horizon_shaders"
                                            val wantsJava = option.id == "mods" || option.id == "modpacks"
                                            if (wantsRust && (selectedInstance == null || !com.aistudio.novacraft.launcher.core.mods.HorizonEngine.isEngine(selectedInstance?.loader))) {
                                                instances.firstOrNull { com.aistudio.novacraft.launcher.core.mods.HorizonEngine.isEngine(it.loader) }?.let {
                                                    selectedInstance = it
                                                }
                                            } else if (wantsJava && selectedInstance != null && com.aistudio.novacraft.launcher.core.mods.HorizonEngine.isEngine(selectedInstance?.loader)) {
                                                instances.firstOrNull { !com.aistudio.novacraft.launcher.core.mods.HorizonEngine.isEngine(it.loader) }?.let {
                                                    selectedInstance = it
                                                }
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(text = option.icon, fontSize = 12.sp)
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = stringResource(option.labelRes),
                                            color = if (isSelected) NuxColors.DarkGray else NuxColors.GrayNeutral,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Instance Selector
                        Text(
                            text = stringResource(R.string.addon_target_instance_label),
                            color = NuxColors.GrayNeutral,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        if (instances.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NuxColors.ErrorRed.copy(alpha = 0.12f))
                                    .border(1.dp, NuxColors.ErrorRed.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.addon_no_instance_warning),
                                    color = NuxColors.ErrorRed,
                                    fontSize = 11.sp
                                )
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(instances) { inst ->
                                    val isSelected = selectedInstance?.id == inst.id
                                    val cardShape = RoundedCornerShape(8.dp)
                                    Box(
                                        modifier = Modifier
                                            .clip(cardShape)
                                            .background(
                                            if (isSelected) NuxColors.YellowPale else NuxColors.SurfaceElevated,
                                                cardShape
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = if (isSelected) NuxColors.ForestGreen else NuxColors.DarkGray.copy(alpha = 0.19f),
                                                shape = cardShape
                                            )
                                            .clickable(enabled = !isImporting) {
                                                selectedInstance = inst
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Column {
                                                Text(
                                                    text = inst.name,
                                                    color = NuxColors.DarkGray,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = "v${inst.mcVersion} · ${inst.loader.uppercase()}",
                                                    color = if (isSelected) NuxColors.SageGreen else NuxColors.GrayNeutral,
                                                    fontSize = 10.sp
                                                )
                                            }
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .background(NuxColors.ForestGreen, CircleShape),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    androidx.compose.material3.Icon(
                                                        imageVector = androidx.compose.material.icons.Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = Color.Black,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Progress Section
                        if (isImporting) {
                            Spacer(modifier = Modifier.height(14.dp))
                            val progressShape = RoundedCornerShape(8.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(progressShape)
                                    .background(NuxColors.SoftLime, progressShape)
                                    .border(1.dp, NuxColors.CardBorder, progressShape)
                                    .padding(12.dp)
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (importStatusText.isNotBlank()) importStatusText else stringResource(R.string.addon_installing_default),
                                            color = NuxColors.SageGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        if (importTotal > 0) {
                                            Text(
                                                text = "$importCurrent / $importTotal",
                                                color = NuxColors.DarkGray,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    if (importTotal > 0) {
                                        LinearProgressIndicator(
                                            progress = { (importCurrent.toFloat() / importTotal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = NuxColors.SageGreen,
                                            trackColor = NuxColors.SoftLime
                                        )
                                    } else {
                                        AmberWaitBar(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = NuxColors.SageGreen,
                                            trackColor = NuxColors.SoftLime
                                        )
                                    }
                                }
                            }
                        }

                        // Error message
                        errorMessage?.let { err ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NuxColors.ErrorRed.copy(alpha = 0.12f))
                                    .border(1.dp, NuxColors.ErrorRed.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.addon_error_prefix, err),
                                    color = NuxColors.ErrorRed,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Action Buttons (Sticky at bottom, always visible)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!isImporting) {
                            Box(
                                modifier = Modifier
                                    .defaultMinSize(minHeight = 40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        NovaUnifiedFileImportEngine.clearPendingImport()
                                        onDismiss()
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.common_cancel_upper),
                                    color = NuxColors.GrayNeutral,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                        }

                        val canInstall = selectedInstance != null && !isImporting
                        NuxButton(
                            onClick = {
                                val target = selectedInstance ?: return@NuxButton
                                isImporting = true
                                errorMessage = null
                                importStatusText = context.getString(R.string.addon_preparing)
                                importCurrent = 0
                                importTotal = 0

                                scope.launch {
                                    val result = NovaUnifiedFileImportEngine.importLocalFile(
                                        context = context,
                                        instance = target,
                                        itemType = selectedType,
                                        uri = pendingImport.uri,
                                        onProgress = { status, current, total ->
                                            importStatusText = status
                                            importCurrent = current
                                            importTotal = total
                                        }
                                    )

                                    isImporting = false
                                    if (result.isSuccess) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.addon_install_success, pendingImport.fileName, target.name),
                                            Toast.LENGTH_LONG
                                        ).show()
                                        NovaUnifiedFileImportEngine.clearPendingImport()
                                        onDismiss()
                                    } else {
                                        val err = result.exceptionOrNull()?.message ?: context.getString(R.string.addon_unknown_error)
                                        errorMessage = err
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.addon_install_failed_toast, err),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            },
                            enabled = canInstall,
                            backgroundColor = NuxColors.ForestGreen,
                            contentColor = NuxColors.DarkGray,
                            cornerRadius = 8.dp,
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        ) {
                            if (isImporting) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AmberSpinner(
                                        modifier = Modifier.size(16.dp),
                                        color = NuxColors.Ink,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(R.string.addon_installing_upper),
                                        color = NuxColors.Ink,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.addon_install_now_upper),
                                    color = NuxColors.Ink,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxEditInstanceDialog.kt
// ----------------------------------------------------------------------------

/**
 * Halaman "Ubah instance" (tombol pensil di Home): nama, versi Java, aksi (Mod & konten, Buka
 * folder), dan Hapus.
 *
 * Bentuknya halaman kaca layar penuh seperti layar Mod/Akun/Pengaturan, bukan kotak di tengah:
 * bar atas melayang berisi panah kembali, judul, dan tombol Simpan; di bawahnya dua kolom (kiri
 * isian, kanan aksi berbentuk pil). Tidak ada tombol di dasar layar, jadi tidak bisa tertutup bar
 * sistem atau taskbar tablet. Di layar sempit (HP portrait) menjadi satu kolom yang bisa digulir.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NuxEditInstanceDialog(
    instance: Instance,
    onDismiss: () -> Unit,
    onInstanceUpdated: (Instance) -> Unit,
    onInstanceDeleted: (Instance) -> Unit,
    onOpenContent: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isRustEngine = remember(instance.loader) { HorizonEngine.isEngine(instance.loader) }
    var editName by remember { mutableStateOf(instance.name) }
    var editIcon by remember { mutableStateOf(instance.icon.ifBlank { "crafting_table" }) }
    var selectedJavaRuntime by remember { mutableStateOf(instance.javaRuntime) }
    var selectedJvmPreset by remember { mutableStateOf(instance.jvmPreset ?: "") }
    val totalRamMb = remember { SettingsManager.getTotalDeviceMemoryMb(context) }
    val maxAllocatableRam = remember(totalRamMb) { (totalRamMb * 0.6f).toInt().coerceAtLeast(1024) }
    var useCustomRam by remember { mutableStateOf(instance.customRamMb != null) }
    var customRamMb by remember {
        mutableIntStateOf((instance.customRamMb ?: SettingsManager.settings.value.ramMb).coerceIn(512, maxAllocatableRam))
    }
    var useCustomRes by remember { mutableStateOf(instance.customResolutionRatio != null) }
    var customResRatio by remember {
        mutableIntStateOf((instance.customResolutionRatio ?: SettingsManager.settings.value.resolutionRatio).coerceIn(40, 125))
    }
    var customJvmArgs by remember { mutableStateOf(instance.customJvmArgs ?: "") }

    var backupIncludeWorlds by remember { mutableStateOf(true) }
    var backupIncludeConfigs by remember { mutableStateOf(true) }
    var backupBusy by remember { mutableStateOf(false) }

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var modCount by remember { mutableStateOf<Int?>(null) }

    val autoRecommendedRuntime = remember(instance.mcVersion) {
        JavaRuntimeManager.getRecommendedRuntime(instance.mcVersion)
    }

    val iconChoices = listOf("crafting_table", "fabric", "quilt", "forge", "neoforge", "grass_block", "diamond_sword", "chest")

    // Jumlah mod hanya dihitung dari nama file (cepat), tanpa membuka isi jar.
    LaunchedEffect(instance.id) {
        modCount = withContext(Dispatchers.IO) {
            val files = NuxModManager.getTargetDir(context, instance, "mods").listFiles()
            files?.count { f ->
                f.isFile && (f.name.endsWith(".jar", true) || f.name.endsWith(".jar.disabled", true))
            } ?: 0
        }
    }

    val runtimeOptions = listOf(
        "auto" to stringResource(R.string.edit_instance_java_auto, autoRecommendedRuntime.replace("jre-", "Java ")),
        "jre-8" to "Java 8",
        "jre-17" to "Java 17",
        "jre-21" to "Java 21",
        "jre-25" to "Java 25"
    )

    val presetOptions = listOf(
        "" to stringResource(R.string.instance_follow_global),
        JvmPresetEngine.PRESET_LOW_END to stringResource(R.string.perf_preset_low_end),
        JvmPresetEngine.PRESET_BALANCED to stringResource(R.string.perf_preset_balanced),
        JvmPresetEngine.PRESET_HIGH_PERFORMANCE to stringResource(R.string.perf_preset_high)
    )

    val subtitle = "MC ${instance.mcVersion} · ${instance.loader.uppercase()}" +
        if (instance.loaderVersion.isNotBlank()) " · ${instance.loaderVersion}" else ""

    val save: () -> Unit = {
        val trimmed = editName.trim()
        if (trimmed.isBlank()) {
            Toast.makeText(context, context.getString(R.string.edit_instance_name_empty), Toast.LENGTH_SHORT).show()
        } else {
            val updated = instance.copy(
                name = trimmed,
                icon = editIcon,
                javaRuntime = selectedJavaRuntime,
                customRamMb = if (!isRustEngine && useCustomRam) customRamMb else null,
                customJvmArgs = if (!isRustEngine) customJvmArgs.trim().ifBlank { null } else null,
                customResolutionRatio = if (!isRustEngine && useCustomRes) customResRatio else null,
                jvmPreset = if (!isRustEngine) selectedJvmPreset.ifBlank { null } else null
            )
            onInstanceUpdated(updated)
            Toast.makeText(context, context.getString(R.string.edit_instance_updated), Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }

    // Isi kartu kiri: nama, ikon, versi Java, dan pengaturan pra-peluncuran Java Edition
    val identity: @Composable () -> Unit = {
        AmberPageLabel(stringResource(R.string.edit_instance_name_label))
        AmberField(
            value = editName,
            onValueChange = { editName = it },
            placeholder = stringResource(R.string.edit_instance_name_placeholder),
            icon = Icons.Outlined.Edit
        )
        Spacer(modifier = Modifier.height(14.dp))
        AmberPageLabel("Biểu tượng phiên bản")
        Spacer(modifier = Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            iconChoices.forEach { iconKey ->
                AmberChoicePill(
                    text = iconKey.replace('_', ' ').replaceFirstChar { it.uppercase() },
                    selected = editIcon == iconKey,
                    onClick = { editIcon = iconKey }
                )
            }
        }
        if (!isRustEngine) {
            Spacer(modifier = Modifier.height(16.dp))
            AmberPageLabel(stringResource(R.string.edit_instance_java_label))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                runtimeOptions.forEach { (key, label) ->
                    AmberChoicePill(
                        text = label,
                        selected = selectedJavaRuntime == key,
                        onClick = { selectedJavaRuntime = key }
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            AmberPageLabel(stringResource(R.string.instance_prelaunch_title))
            Text(
                text = stringResource(R.string.instance_prelaunch_desc),
                color = AmberUi.TextDim,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetOptions.forEach { (key, label) ->
                    AmberChoicePill(
                        text = label,
                        selected = selectedJvmPreset == key,
                        onClick = { selectedJvmPreset = key }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.instance_custom_ram_title),
                        color = AmberUi.Text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (useCustomRam) "$customRamMb MB" else stringResource(R.string.instance_follow_global),
                        color = if (useCustomRam) AmberUi.AccentSoft else AmberUi.TextDim,
                        fontSize = 11.5.sp
                    )
                }
                AmberToggle(
                    checked = useCustomRam,
                    onChange = { useCustomRam = it }
                )
            }
            if (useCustomRam) {
                var liveRam by remember(customRamMb) { mutableFloatStateOf(customRamMb.toFloat()) }
                AmberSlider(
                    value = { liveRam },
                    range = 512f..maxAllocatableRam.toFloat(),
                    step = 128f,
                    onChange = { liveRam = it },
                    onFinished = {
                        customRamMb = ((liveRam / 128f).roundToInt() * 128).coerceIn(512, maxAllocatableRam)
                    }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.instance_custom_res_title),
                        color = AmberUi.Text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (useCustomRes) "$customResRatio%" else stringResource(R.string.instance_follow_global),
                        color = if (useCustomRes) AmberUi.AccentSoft else AmberUi.TextDim,
                        fontSize = 11.5.sp
                    )
                }
                AmberToggle(
                    checked = useCustomRes,
                    onChange = { useCustomRes = it }
                )
            }
            if (useCustomRes) {
                var liveRes by remember(customResRatio) { mutableFloatStateOf(customResRatio.toFloat()) }
                AmberSlider(
                    value = { liveRes },
                    range = 40f..125f,
                    step = 5f,
                    onChange = { liveRes = it },
                    onFinished = {
                        customResRatio = ((liveRes / 5f).roundToInt() * 5).coerceIn(40, 125)
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            AmberPageLabel(stringResource(R.string.instance_custom_jvm_title))
            AmberField(
                value = customJvmArgs,
                onValueChange = { customJvmArgs = it },
                placeholder = stringResource(R.string.settings_jvm_args_hint),
                icon = Icons.Outlined.Tune
            )
        }
    }

    // Kolom kanan: aksi cepat, backup/restore .zip world & config, serta hapus instance
    val actions: @Composable () -> Unit = {
        AmberActionPill(
            icon = Icons.Outlined.Extension,
            label = stringResource(R.string.edit_instance_content_label),
            trailing = modCount?.let { stringResource(R.string.edit_instance_mod_count, it) },
            showChevron = true,
            onClick = onOpenContent
        )
        AmberActionPill(
            icon = Icons.Outlined.Folder,
            label = stringResource(R.string.edit_instance_open_folder),
            showChevron = true,
            onClick = {
                Toast.makeText(context, context.getString(R.string.edit_instance_opening_folder), Toast.LENGTH_SHORT).show()
                InstanceManager.openInstanceFolder(context, instance)
            }
        )

        EditCard {
            AmberPageLabel(stringResource(R.string.instance_backup_group))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !backupBusy) { backupIncludeWorlds = !backupIncludeWorlds },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = backupIncludeWorlds,
                    onCheckedChange = { if (!backupBusy) backupIncludeWorlds = it },
                    colors = CheckboxDefaults.colors(checkedColor = AmberUi.Accent)
                )
                Text(
                    text = stringResource(R.string.instance_backup_include_worlds),
                    color = AmberUi.Text,
                    fontSize = 12.5.sp
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = !backupBusy) { backupIncludeConfigs = !backupIncludeConfigs },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = backupIncludeConfigs,
                    onCheckedChange = { if (!backupBusy) backupIncludeConfigs = it },
                    colors = CheckboxDefaults.colors(checkedColor = AmberUi.Accent)
                )
                Text(
                    text = stringResource(R.string.instance_backup_include_configs),
                    color = AmberUi.Text,
                    fontSize = 12.5.sp
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val safeName = instance.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "instance" }
                AmberPillButton(
                    text = if (backupBusy) stringResource(R.string.instance_backup_working) else stringResource(R.string.instance_backup_create_btn),
                    icon = Icons.Outlined.Archive,
                    onClick = {
                        if (backupBusy) return@AmberPillButton
                        if (!backupIncludeWorlds && !backupIncludeConfigs) {
                            Toast.makeText(context, context.getString(R.string.instance_backup_select_one), Toast.LENGTH_SHORT).show()
                            return@AmberPillButton
                        }
                        MainActivity.launchCreateDocument(context, "application/zip", "${safeName}_backup.zip") { uri ->
                            if (uri != null) {
                                backupBusy = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        InstanceBackupManager.backupToZip(
                                            context = context,
                                            instance = instance,
                                            destUri = uri,
                                            includeWorlds = backupIncludeWorlds,
                                            includeConfigs = backupIncludeConfigs
                                        )
                                    }
                                    backupBusy = false
                                    res.onSuccess { summary ->
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.instance_backup_success, summary.worldCount, summary.configFileCount),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.localizedMessage ?: "Backup failed",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }
                    },
                    filled = true,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("instance_backup_zip_btn")
                )
                AmberPillButton(
                    text = stringResource(R.string.instance_backup_restore_btn),
                    icon = Icons.Outlined.Restore,
                    onClick = {
                        if (backupBusy) return@AmberPillButton
                        if (!backupIncludeWorlds && !backupIncludeConfigs) {
                            Toast.makeText(context, context.getString(R.string.instance_backup_select_one), Toast.LENGTH_SHORT).show()
                            return@AmberPillButton
                        }
                        MainActivity.launchOpenDocument(context, arrayOf("application/zip", "*/*")) { uri ->
                            if (uri != null) {
                                backupBusy = true
                                scope.launch {
                                    val res = withContext(Dispatchers.IO) {
                                        InstanceBackupManager.restoreFromZip(
                                            context = context,
                                            instance = instance,
                                            srcUri = uri,
                                            restoreWorlds = backupIncludeWorlds,
                                            restoreConfigs = backupIncludeConfigs
                                        )
                                    }
                                    backupBusy = false
                                    res.onSuccess { summary ->
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.instance_restore_success, summary.worldCount, summary.configFileCount),
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }.onFailure { err ->
                                        Toast.makeText(
                                            context,
                                            err.localizedMessage ?: "Restore failed",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                }
                            }
                        }
                    },
                    filled = false,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("instance_restore_zip_btn")
                )
            }
        }

        if (!showDeleteConfirm) {
            AmberActionPill(
                icon = Icons.Outlined.DeleteOutline,
                label = stringResource(R.string.edit_instance_delete),
                danger = true,
                onClick = { showDeleteConfirm = true }
            )
        } else {
            DeleteConfirmCard(
                name = instance.name,
                onCancel = { showDeleteConfirm = false },
                onConfirm = {
                    onInstanceDeleted(instance)
                    onDismiss()
                }
            )
        }
    }

    AmberPage(
        onDismiss = onDismiss,
        title = stringResource(R.string.edit_instance_title),
        icon = Icons.Outlined.Tune,
        subtitle = subtitle,
        actions = {
            AmberPillButton(
                text = stringResource(R.string.common_save),
                onClick = save,
                icon = Icons.Outlined.Check
            )
        }
    ) { info ->
        if (info.narrow) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                EditCard { identity() }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) { actions() }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    EditCard { identity() }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    actions()
                }
            }
        }
    }
}

/** Kartu kaca bersudut besar untuk satu kelompok isian. */
@Composable
private fun EditCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .amberGlass(shape)
            .padding(16.dp)
    ) {
        content()
    }
}

/** Konfirmasi hapus di tempat (menggantikan pil Hapus): pesan, lalu Batal dan Ya, hapus. */
@Composable
private fun DeleteConfirmCard(
    name: String,
    onCancel: () -> Unit,
    onConfirm: () -> Unit
) {
    val shape = RoundedCornerShape(26.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AmberUi.Danger.copy(alpha = 0.10f), shape)
            .border(1.dp, AmberUi.Danger.copy(alpha = 0.55f), shape)
            .padding(14.dp)
    ) {
        Text(
            text = stringResource(R.string.edit_instance_delete_confirm_title, name),
            color = AmberUi.Danger,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.edit_instance_delete_confirm_body),
            color = AmberUi.TextDim,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            modifier = Modifier.padding(top = 2.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AmberPillButton(
                text = stringResource(R.string.common_cancel),
                onClick = onCancel,
                filled = false,
                modifier = Modifier.weight(1f)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(CircleShape)
                    .background(AmberUi.Danger, CircleShape)
                    .clickable { onConfirm() },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.common_confirm_delete),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1
                )
            }
        }
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxInstalledModsDialog.kt
// ----------------------------------------------------------------------------

/**
 * "Lihat mod": tampilan bersih isi satu instance. Kotak-kotak kecil dengan gambar, nama, dan versi
 * tiap mod (dibaca dari filenya, tanpa internet). Hanya untuk dilihat; memasang dan menghapus tetap
 * lewat menu Mod di sidebar.
 */
@Composable
fun NuxInstalledModsDialog(
    instance: Instance,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf("mods") }
    var loaded by remember { mutableStateOf<Map<String, List<InstalledModItem>>>(emptyMap()) }

    LaunchedEffect(instance.id, type) {
        if (!loaded.containsKey(type)) {
            val result = NuxModManager.getInstalledItems(context, instance, type)
            loaded = loaded + (type to result)
        }
    }

    val tabs = listOf(
        "mods" to stringResource(R.string.installed_tab_mods),
        "worlds" to stringResource(R.string.installed_tab_worlds),
        "resourcepacks" to stringResource(R.string.installed_tab_resources),
        "shaderpacks" to stringResource(R.string.installed_tab_shaders)
    )
    val shown = loaded[type]

    NuxDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 700.dp),
        fillMaxHeight = true,
        compact = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            // Judul + tutup
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.installed_mods_title),
                        color = NuxColors.DarkGray,
                        fontWeight = FontWeight.Black,
                        fontSize = 17.sp,
                        letterSpacing = (-0.2).sp
                    )
                    Text(
                        text = "${instance.name} · ${instance.mcVersion} · ${instance.loader.uppercase()}",
                        color = NuxColors.GrayNeutral,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                NuxIconButton(
                    icon = Icons.Outlined.Close,
                    description = stringResource(R.string.common_close),
                    onClick = onDismiss
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Jenis: Mod / Resource / Shader
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                tabs.forEach { (id, label) ->
                    val count = loaded[id]?.size
                    SettingChip(
                        text = if (count != null) "$label $count" else label,
                        selected = type == id,
                        onClick = { type = id }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (shown == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        AmberSpinner(
                            color = NuxColors.Yellow,
                            modifier = Modifier.size(26.dp),
                            strokeWidth = 2.5.dp
                        )
                    }
                } else if (shown.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Extension,
                            contentDescription = null,
                            tint = NuxColors.GrayNeutral,
                            modifier = Modifier.size(32.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when (type) {
                                "worlds" -> stringResource(R.string.installed_empty_worlds)
                                "resourcepacks" -> stringResource(R.string.installed_empty_resources)
                                "shaderpacks" -> stringResource(R.string.installed_empty_shaders)
                                else -> stringResource(R.string.installed_empty_mods)
                            },
                            color = NuxColors.DarkGray,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = stringResource(R.string.installed_install_hint),
                            color = NuxColors.GrayNeutral,
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 190.dp),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        gridItems(shown, key = { it.originalFilename }) { item ->
                            InstalledModTile(item)
                        }
                    }
                }
            }
        }
    }
}

/** Satu kotak mod: gambar di kiri, nama di atas dan versi di bawahnya. */
@Composable
private fun InstalledModTile(item: InstalledModItem) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(NuxColors.SurfaceWhite, shape)
            .border(NuxSizes.GlassBorder, NuxColors.CardBorder, shape)
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModIcon(
            item = item,
            size = 40.dp,
            dimmed = !item.isEnabled
        )
        Spacer(modifier = Modifier.size(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                color = if (item.isEnabled) NuxColors.DarkGray else NuxColors.GrayNeutral,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = if (item.isEnabled) item.version else stringResource(R.string.installed_disabled_version, item.version),
                color = NuxColors.GrayNeutral,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxInstancePickerDialog.kt
// ----------------------------------------------------------------------------

/**
 * Pemilih instance berbentuk rak kartu (seperti perpustakaan game), bukan daftar di dalam kotak.
 *
 * Tiap instance adalah kartu kaca: label loader, nama, versi, dan tiga tombol bulat (buka folder,
 * ubah, hapus). Yang aktif diberi isian aksen dan centang. Kartu putus-putus di ujung untuk menambah
 * instance, dan tombol + di bar atas supaya tetap terjangkau saat instance banyak.
 *
 * Rak hanya setinggi kartu dan digulir ke samping, jadi tinggi layar sekecil apa pun tidak memotong
 * isinya, dan tidak ada tombol di dasar layar yang bisa tertutup bar sistem. Ketuk area gelap di
 * luar rak untuk menutup.
 */
@Composable
fun NuxUnifiedInstanceManagerDialog(
    instances: List<Instance>,
    selectedId: String?,
    onSelect: (Instance) -> Unit,
    onInstanceUpdated: (Instance) -> Unit,
    onInstanceDeleted: (Instance) -> Unit,
    onAdd: () -> Unit,
    onOpenVersionDownloader: (() -> Unit)? = null,
    onOpenContent: ((Instance) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentSelectedId by remember(selectedId, instances) {
        mutableStateOf(selectedId ?: instances.firstOrNull()?.id)
    }
    val currentInstance = remember(instances, currentSelectedId) {
        instances.find { it.id == currentSelectedId } ?: instances.firstOrNull()
    }

    val listState = rememberLazyListState()
    LaunchedEffect(currentSelectedId) {
        val index = instances.indexOfFirst { it.id == currentSelectedId }
        if (index >= 0) {
            runCatching { listState.animateScrollToItem(index) }
        }
    }

    var editName by remember(currentInstance?.id) { mutableStateOf(currentInstance?.name ?: "") }
    var editIcon by remember(currentInstance?.id) { mutableStateOf(currentInstance?.icon?.ifBlank { "crafting_table" } ?: "crafting_table") }
    var selectedJavaRuntime by remember(currentInstance?.id) { mutableStateOf(currentInstance?.javaRuntime ?: "auto") }
    var selectedJvmPreset by remember(currentInstance?.id) { mutableStateOf(currentInstance?.jvmPreset ?: "") }
    val totalRamMb = remember { SettingsManager.getTotalDeviceMemoryMb(context) }
    val maxAllocatableRam = remember(totalRamMb) { (totalRamMb * 0.6f).toInt().coerceAtLeast(1024) }
    var useCustomRam by remember(currentInstance?.id) { mutableStateOf(currentInstance?.customRamMb != null) }
    var customRamMb by remember(currentInstance?.id) {
        mutableIntStateOf((currentInstance?.customRamMb ?: SettingsManager.settings.value.ramMb).coerceIn(512, maxAllocatableRam))
    }
    var useCustomRes by remember(currentInstance?.id) { mutableStateOf(currentInstance?.customResolutionRatio != null) }
    var customResRatio by remember(currentInstance?.id) {
        mutableIntStateOf((currentInstance?.customResolutionRatio ?: SettingsManager.settings.value.resolutionRatio).coerceIn(40, 125))
    }
    var customJvmArgs by remember(currentInstance?.id) { mutableStateOf(currentInstance?.customJvmArgs ?: "") }

    var backupIncludeWorlds by remember { mutableStateOf(true) }
    var backupIncludeConfigs by remember { mutableStateOf(true) }
    var backupBusy by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var modCount by remember { mutableStateOf<Int?>(null) }

    val isRustEngine = remember(currentInstance?.loader) { HorizonEngine.isEngine(currentInstance?.loader ?: "") }
    val autoRecommendedRuntime = remember(currentInstance?.mcVersion) {
        JavaRuntimeManager.getRecommendedRuntime(currentInstance?.mcVersion ?: "1.20.1")
    }
    val iconChoices = listOf("crafting_table", "fabric", "quilt", "forge", "neoforge", "grass_block", "diamond_sword", "chest")

    LaunchedEffect(currentInstance?.id) {
        if (currentInstance != null) {
            modCount = withContext(Dispatchers.IO) {
                val files = NuxModManager.getTargetDir(context, currentInstance, "mods").listFiles()
                files?.count { f ->
                    f.isFile && (f.name.endsWith(".jar", true) || f.name.endsWith(".jar.disabled", true))
                } ?: 0
            }
        }
    }

    val runtimeOptions = listOf(
        "auto" to stringResource(R.string.edit_instance_java_auto, autoRecommendedRuntime.replace("jre-", "Java ")),
        "jre-8" to "Java 8",
        "jre-17" to "Java 17",
        "jre-21" to "Java 21",
        "jre-25" to "Java 25"
    )

    val presetOptions = listOf(
        "" to stringResource(R.string.instance_follow_global),
        JvmPresetEngine.PRESET_LOW_END to stringResource(R.string.perf_preset_low_end),
        JvmPresetEngine.PRESET_BALANCED to stringResource(R.string.perf_preset_balanced),
        JvmPresetEngine.PRESET_HIGH_PERFORMANCE to stringResource(R.string.perf_preset_high)
    )

    val saveCurrent: () -> Unit = {
        val inst = currentInstance
        if (inst != null) {
            val trimmed = editName.trim()
            if (trimmed.isBlank()) {
                Toast.makeText(context, context.getString(R.string.edit_instance_name_empty), Toast.LENGTH_SHORT).show()
            } else {
                val updated = inst.copy(
                    name = trimmed,
                    icon = editIcon,
                    javaRuntime = selectedJavaRuntime,
                    customRamMb = if (!isRustEngine && useCustomRam) customRamMb else null,
                    customJvmArgs = if (!isRustEngine) customJvmArgs.trim().ifBlank { null } else null,
                    customResolutionRatio = if (!isRustEngine && useCustomRes) customResRatio else null,
                    jvmPreset = if (!isRustEngine) selectedJvmPreset.ifBlank { null } else null
                )
                onInstanceUpdated(updated)
                Toast.makeText(context, context.getString(R.string.edit_instance_updated), Toast.LENGTH_SHORT).show()
            }
        }
    }

    AmberPage(
        onDismiss = onDismiss,
        title = "Quản lý & Tùy chọn Phiên bản",
        icon = Icons.Outlined.Folder,
        subtitle = currentInstance?.let { "MC ${it.mcVersion} · ${it.loader.uppercase()}" },
        dismissOnScrimTap = true,
        scrimAlpha = 0.74f,
        actions = {
            if (currentInstance != null) {
                AmberPillButton(
                    text = stringResource(R.string.common_save),
                    icon = Icons.Outlined.Check,
                    onClick = saveCurrent,
                    filled = true
                )
            }
            if (onOpenVersionDownloader != null) {
                AmberPillButton(
                    text = stringResource(R.string.version_dl_btn),
                    icon = Icons.Outlined.CloudDownload,
                    onClick = onOpenVersionDownloader,
                    filled = false
                )
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(AmberUi.Accent, CircleShape)
                    .border(1.dp, AmberUi.AccentEdge, CircleShape)
                    .clickable { onAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.picker_add_instance),
                    tint = AmberUi.Text,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) { info ->
        if (instances.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.pointerInput(Unit) { detectTapGestures { } },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = stringResource(R.string.picker_empty),
                        color = AmberUi.TextDim,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    AddInstanceCard(onClick = onAdd)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                LazyRow(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) { detectTapGestures { } },
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(instances, key = { it.id }) { inst ->
                        InstanceShelfCard(
                            inst = inst,
                            selected = inst.id == currentSelectedId,
                            onSelect = { currentSelectedId = inst.id },
                            onOpenFolder = { InstanceManager.openInstanceFolder(context, inst) },
                            onEdit = { currentSelectedId = inst.id },
                            onDelete = { onInstanceDeleted(inst) }
                        )
                    }
                    item(key = "__add_card__") {
                        AddInstanceCard(onClick = onAdd)
                    }
                }

                if (currentInstance != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    if (info.narrow) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EditCard {
                                AmberPageLabel(stringResource(R.string.edit_instance_name_label))
                                AmberField(
                                    value = editName,
                                    onValueChange = { editName = it },
                                    placeholder = stringResource(R.string.edit_instance_name_placeholder),
                                    icon = Icons.Outlined.Edit
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                AmberPageLabel("Biểu tượng phiên bản")
                                Spacer(modifier = Modifier.height(6.dp))
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    iconChoices.forEach { iconKey ->
                                        AmberChoicePill(
                                            text = iconKey.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                            selected = editIcon == iconKey,
                                            onClick = { editIcon = iconKey }
                                        )
                                    }
                                }
                                if (!isRustEngine) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    AmberPageLabel(stringResource(R.string.edit_instance_java_label))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        runtimeOptions.forEach { (key, label) ->
                                            AmberChoicePill(
                                                text = label,
                                                selected = selectedJavaRuntime == key,
                                                onClick = { selectedJavaRuntime = key }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(18.dp))
                                    AmberPageLabel(stringResource(R.string.instance_prelaunch_title))
                                    Text(
                                        text = stringResource(R.string.instance_prelaunch_desc),
                                        color = AmberUi.TextDim,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        presetOptions.forEach { (key, label) ->
                                            AmberChoicePill(
                                                text = label,
                                                selected = selectedJvmPreset == key,
                                                onClick = { selectedJvmPreset = key }
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.instance_custom_ram_title),
                                                color = AmberUi.Text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (useCustomRam) "$customRamMb MB" else stringResource(R.string.instance_follow_global),
                                                color = if (useCustomRam) AmberUi.AccentSoft else AmberUi.TextDim,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        AmberToggle(
                                            checked = useCustomRam,
                                            onChange = { useCustomRam = it }
                                        )
                                    }
                                    if (useCustomRam) {
                                        var liveRam by remember(customRamMb) { mutableFloatStateOf(customRamMb.toFloat()) }
                                        AmberSlider(
                                            value = { liveRam },
                                            range = 512f..maxAllocatableRam.toFloat(),
                                            step = 128f,
                                            onChange = { liveRam = it },
                                            onFinished = {
                                                customRamMb = ((liveRam / 128f).roundToInt() * 128).coerceIn(512, maxAllocatableRam)
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = stringResource(R.string.instance_custom_res_title),
                                                color = AmberUi.Text,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                text = if (useCustomRes) "$customResRatio%" else stringResource(R.string.instance_follow_global),
                                                color = if (useCustomRes) AmberUi.AccentSoft else AmberUi.TextDim,
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        AmberToggle(
                                            checked = useCustomRes,
                                            onChange = { useCustomRes = it }
                                        )
                                    }
                                    if (useCustomRes) {
                                        var liveRes by remember(customResRatio) { mutableFloatStateOf(customResRatio.toFloat()) }
                                        AmberSlider(
                                            value = { liveRes },
                                            range = 40f..125f,
                                            step = 5f,
                                            onChange = { liveRes = it },
                                            onFinished = {
                                                customResRatio = ((liveRes / 5f).roundToInt() * 5).coerceIn(40, 125)
                                            }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    AmberPageLabel(stringResource(R.string.instance_custom_jvm_title))
                                    AmberField(
                                        value = customJvmArgs,
                                        onValueChange = { customJvmArgs = it },
                                        placeholder = stringResource(R.string.settings_jvm_args_hint),
                                        icon = Icons.Outlined.Tune
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AmberActionPill(
                                    icon = Icons.Outlined.PlayArrow,
                                    label = "Chọn phiên bản này để chơi",
                                    onClick = {
                                        onSelect(currentInstance)
                                        onDismiss()
                                    }
                                )
                                AmberActionPill(
                                    icon = Icons.Outlined.Extension,
                                    label = stringResource(R.string.edit_instance_content_label),
                                    trailing = modCount?.let { stringResource(R.string.edit_instance_mod_count, it) },
                                    showChevron = true,
                                    onClick = { onOpenContent?.invoke(currentInstance) }
                                )
                                AmberActionPill(
                                    icon = Icons.Outlined.Folder,
                                    label = stringResource(R.string.edit_instance_open_folder),
                                    showChevron = true,
                                    onClick = {
                                        Toast.makeText(context, context.getString(R.string.edit_instance_opening_folder), Toast.LENGTH_SHORT).show()
                                        InstanceManager.openInstanceFolder(context, currentInstance)
                                    }
                                )

                                EditCard {
                                    AmberPageLabel(stringResource(R.string.instance_backup_group))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !backupBusy) { backupIncludeWorlds = !backupIncludeWorlds },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = backupIncludeWorlds,
                                            onCheckedChange = { if (!backupBusy) backupIncludeWorlds = it },
                                            colors = CheckboxDefaults.colors(checkedColor = AmberUi.Accent)
                                        )
                                        Text(
                                            text = stringResource(R.string.instance_backup_include_worlds),
                                            color = AmberUi.Text,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !backupBusy) { backupIncludeConfigs = !backupIncludeConfigs },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = backupIncludeConfigs,
                                            onCheckedChange = { if (!backupBusy) backupIncludeConfigs = it },
                                            colors = CheckboxDefaults.colors(checkedColor = AmberUi.Accent)
                                        )
                                        Text(
                                            text = stringResource(R.string.instance_backup_include_configs),
                                            color = AmberUi.Text,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val safeName = currentInstance.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "instance" }
                                        AmberPillButton(
                                            text = if (backupBusy) stringResource(R.string.instance_backup_working) else stringResource(R.string.instance_backup_create_btn),
                                            icon = Icons.Outlined.Archive,
                                            onClick = {
                                                if (backupBusy) return@AmberPillButton
                                                if (!backupIncludeWorlds && !backupIncludeConfigs) {
                                                    Toast.makeText(context, context.getString(R.string.instance_backup_select_one), Toast.LENGTH_SHORT).show()
                                                    return@AmberPillButton
                                                }
                                                MainActivity.launchCreateDocument(context, "application/zip", "${safeName}_backup.zip") { uri ->
                                                    if (uri != null) {
                                                        backupBusy = true
                                                        scope.launch {
                                                            val res = withContext(Dispatchers.IO) {
                                                                InstanceBackupManager.backupToZip(
                                                                    context = context,
                                                                    instance = currentInstance,
                                                                    destUri = uri,
                                                                    includeWorlds = backupIncludeWorlds,
                                                                    includeConfigs = backupIncludeConfigs
                                                                )
                                                            }
                                                            backupBusy = false
                                                            res.onSuccess { summary ->
                                                                Toast.makeText(
                                                                    context,
                                                                    context.getString(R.string.instance_backup_success, summary.worldCount, summary.configFileCount),
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }.onFailure { err ->
                                                                Toast.makeText(
                                                                    context,
                                                                    err.localizedMessage ?: "Backup failed",
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            filled = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        )
                                        AmberPillButton(
                                            text = stringResource(R.string.instance_backup_restore_btn),
                                            icon = Icons.Outlined.Restore,
                                            onClick = {
                                                if (backupBusy) return@AmberPillButton
                                                if (!backupIncludeWorlds && !backupIncludeConfigs) {
                                                    Toast.makeText(context, context.getString(R.string.instance_backup_select_one), Toast.LENGTH_SHORT).show()
                                                    return@AmberPillButton
                                                }
                                                MainActivity.launchOpenDocument(context, arrayOf("application/zip", "*/*")) { uri ->
                                                    if (uri != null) {
                                                        backupBusy = true
                                                        scope.launch {
                                                            val res = withContext(Dispatchers.IO) {
                                                                InstanceBackupManager.restoreFromZip(
                                                                    context = context,
                                                                    instance = currentInstance,
                                                                    srcUri = uri,
                                                                    restoreWorlds = backupIncludeWorlds,
                                                                    restoreConfigs = backupIncludeConfigs
                                                                )
                                                            }
                                                            backupBusy = false
                                                            res.onSuccess { summary ->
                                                                Toast.makeText(
                                                                    context,
                                                                    context.getString(R.string.instance_restore_success, summary.worldCount, summary.configFileCount),
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }.onFailure { err ->
                                                                Toast.makeText(
                                                                    context,
                                                                    err.localizedMessage ?: "Restore failed",
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            filled = false,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }

                                if (!showDeleteConfirm) {
                                    AmberActionPill(
                                        icon = Icons.Outlined.DeleteOutline,
                                        label = stringResource(R.string.edit_instance_delete),
                                        danger = true,
                                        onClick = { showDeleteConfirm = true }
                                    )
                                } else {
                                    DeleteConfirmCard(
                                        name = currentInstance.name,
                                        onCancel = { showDeleteConfirm = false },
                                        onConfirm = {
                                            onInstanceDeleted(currentInstance)
                                            showDeleteConfirm = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                EditCard {
                                    AmberPageLabel(stringResource(R.string.edit_instance_name_label))
                                    AmberField(
                                        value = editName,
                                        onValueChange = { editName = it },
                                        placeholder = stringResource(R.string.edit_instance_name_placeholder),
                                        icon = Icons.Outlined.Edit
                                    )
                                    Spacer(modifier = Modifier.height(14.dp))
                                    AmberPageLabel("Biểu tượng phiên bản")
                                    Spacer(modifier = Modifier.height(6.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        iconChoices.forEach { iconKey ->
                                            AmberChoicePill(
                                                text = iconKey.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                                selected = editIcon == iconKey,
                                                onClick = { editIcon = iconKey }
                                            )
                                        }
                                    }
                                    if (!isRustEngine) {
                                        Spacer(modifier = Modifier.height(16.dp))
                                        AmberPageLabel(stringResource(R.string.edit_instance_java_label))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            runtimeOptions.forEach { (key, label) ->
                                                AmberChoicePill(
                                                    text = label,
                                                    selected = selectedJavaRuntime == key,
                                                    onClick = { selectedJavaRuntime = key }
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(18.dp))
                                        AmberPageLabel(stringResource(R.string.instance_prelaunch_title))
                                        Text(
                                            text = stringResource(R.string.instance_prelaunch_desc),
                                            color = AmberUi.TextDim,
                                            fontSize = 11.5.sp,
                                            lineHeight = 16.sp
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            presetOptions.forEach { (key, label) ->
                                                AmberChoicePill(
                                                    text = label,
                                                    selected = selectedJvmPreset == key,
                                                    onClick = { selectedJvmPreset = key }
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.instance_custom_ram_title),
                                                    color = AmberUi.Text,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (useCustomRam) "$customRamMb MB" else stringResource(R.string.instance_follow_global),
                                                    color = if (useCustomRam) AmberUi.AccentSoft else AmberUi.TextDim,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            AmberToggle(
                                                checked = useCustomRam,
                                                onChange = { useCustomRam = it }
                                            )
                                        }
                                        if (useCustomRam) {
                                            var liveRam by remember(customRamMb) { mutableFloatStateOf(customRamMb.toFloat()) }
                                            AmberSlider(
                                                value = { liveRam },
                                                range = 512f..maxAllocatableRam.toFloat(),
                                                step = 128f,
                                                onChange = { liveRam = it },
                                                onFinished = {
                                                    customRamMb = ((liveRam / 128f).roundToInt() * 128).coerceIn(512, maxAllocatableRam)
                                                }
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = stringResource(R.string.instance_custom_res_title),
                                                    color = AmberUi.Text,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (useCustomRes) "$customResRatio%" else stringResource(R.string.instance_follow_global),
                                                    color = if (useCustomRes) AmberUi.AccentSoft else AmberUi.TextDim,
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            AmberToggle(
                                                checked = useCustomRes,
                                                onChange = { useCustomRes = it }
                                            )
                                        }
                                        if (useCustomRes) {
                                            var liveRes by remember(customResRatio) { mutableFloatStateOf(customResRatio.toFloat()) }
                                            AmberSlider(
                                                value = { liveRes },
                                                range = 40f..125f,
                                                step = 5f,
                                                onChange = { liveRes = it },
                                                onFinished = {
                                                    customResRatio = ((liveRes / 5f).roundToInt() * 5).coerceIn(40, 125)
                                                }
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        AmberPageLabel(stringResource(R.string.instance_custom_jvm_title))
                                        AmberField(
                                            value = customJvmArgs,
                                            onValueChange = { customJvmArgs = it },
                                            placeholder = stringResource(R.string.settings_jvm_args_hint),
                                            icon = Icons.Outlined.Tune
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                AmberActionPill(
                                    icon = Icons.Outlined.PlayArrow,
                                    label = "Chọn phiên bản này để chơi",
                                    onClick = {
                                        onSelect(currentInstance)
                                        onDismiss()
                                    }
                                )
                                AmberActionPill(
                                    icon = Icons.Outlined.Extension,
                                    label = stringResource(R.string.edit_instance_content_label),
                                    trailing = modCount?.let { stringResource(R.string.edit_instance_mod_count, it) },
                                    showChevron = true,
                                    onClick = { onOpenContent?.invoke(currentInstance) }
                                )
                                AmberActionPill(
                                    icon = Icons.Outlined.Folder,
                                    label = stringResource(R.string.edit_instance_open_folder),
                                    showChevron = true,
                                    onClick = {
                                        Toast.makeText(context, context.getString(R.string.edit_instance_opening_folder), Toast.LENGTH_SHORT).show()
                                        InstanceManager.openInstanceFolder(context, currentInstance)
                                    }
                                )

                                EditCard {
                                    AmberPageLabel(stringResource(R.string.instance_backup_group))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !backupBusy) { backupIncludeWorlds = !backupIncludeWorlds },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = backupIncludeWorlds,
                                            onCheckedChange = { if (!backupBusy) backupIncludeWorlds = it },
                                            colors = CheckboxDefaults.colors(checkedColor = AmberUi.Accent)
                                        )
                                        Text(
                                            text = stringResource(R.string.instance_backup_include_worlds),
                                            color = AmberUi.Text,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !backupBusy) { backupIncludeConfigs = !backupIncludeConfigs },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = backupIncludeConfigs,
                                            onCheckedChange = { if (!backupBusy) backupIncludeConfigs = it },
                                            colors = CheckboxDefaults.colors(checkedColor = AmberUi.Accent)
                                        )
                                        Text(
                                            text = stringResource(R.string.instance_backup_include_configs),
                                            color = AmberUi.Text,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        val safeName = currentInstance.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "instance" }
                                        AmberPillButton(
                                            text = if (backupBusy) stringResource(R.string.instance_backup_working) else stringResource(R.string.instance_backup_create_btn),
                                            icon = Icons.Outlined.Archive,
                                            onClick = {
                                                if (backupBusy) return@AmberPillButton
                                                if (!backupIncludeWorlds && !backupIncludeConfigs) {
                                                    Toast.makeText(context, context.getString(R.string.instance_backup_select_one), Toast.LENGTH_SHORT).show()
                                                    return@AmberPillButton
                                                }
                                                MainActivity.launchCreateDocument(context, "application/zip", "${safeName}_backup.zip") { uri ->
                                                    if (uri != null) {
                                                        backupBusy = true
                                                        scope.launch {
                                                            val res = withContext(Dispatchers.IO) {
                                                                InstanceBackupManager.backupToZip(
                                                                    context = context,
                                                                    instance = currentInstance,
                                                                    destUri = uri,
                                                                    includeWorlds = backupIncludeWorlds,
                                                                    includeConfigs = backupIncludeConfigs
                                                                )
                                                            }
                                                            backupBusy = false
                                                            res.onSuccess { summary ->
                                                                Toast.makeText(
                                                                    context,
                                                                    context.getString(R.string.instance_backup_success, summary.worldCount, summary.configFileCount),
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }.onFailure { err ->
                                                                Toast.makeText(
                                                                    context,
                                                                    err.localizedMessage ?: "Backup failed",
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            filled = true,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        )
                                        AmberPillButton(
                                            text = stringResource(R.string.instance_backup_restore_btn),
                                            icon = Icons.Outlined.Restore,
                                            onClick = {
                                                if (backupBusy) return@AmberPillButton
                                                if (!backupIncludeWorlds && !backupIncludeConfigs) {
                                                    Toast.makeText(context, context.getString(R.string.instance_backup_select_one), Toast.LENGTH_SHORT).show()
                                                    return@AmberPillButton
                                                }
                                                MainActivity.launchOpenDocument(context, arrayOf("application/zip", "*/*")) { uri ->
                                                    if (uri != null) {
                                                        backupBusy = true
                                                        scope.launch {
                                                            val res = withContext(Dispatchers.IO) {
                                                                InstanceBackupManager.restoreFromZip(
                                                                    context = context,
                                                                    instance = currentInstance,
                                                                    srcUri = uri,
                                                                    restoreWorlds = backupIncludeWorlds,
                                                                    restoreConfigs = backupIncludeConfigs
                                                                )
                                                            }
                                                            backupBusy = false
                                                            res.onSuccess { summary ->
                                                                Toast.makeText(
                                                                    context,
                                                                    context.getString(R.string.instance_restore_success, summary.worldCount, summary.configFileCount),
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }.onFailure { err ->
                                                                Toast.makeText(
                                                                    context,
                                                                    err.localizedMessage ?: "Restore failed",
                                                                    Toast.LENGTH_LONG
                                                                ).show()
                                                            }
                                                        }
                                                    }
                                                }
                                            },
                                            filled = false,
                                            modifier = Modifier
                                                .weight(1f)
                                                .defaultMinSize(minHeight = 48.dp)
                                        )
                                    }
                                }

                                if (!showDeleteConfirm) {
                                    AmberActionPill(
                                        icon = Icons.Outlined.DeleteOutline,
                                        label = stringResource(R.string.edit_instance_delete),
                                        danger = true,
                                        onClick = { showDeleteConfirm = true }
                                    )
                                } else {
                                    DeleteConfirmCard(
                                        name = currentInstance.name,
                                        onCancel = { showDeleteConfirm = false },
                                        onConfirm = {
                                            onInstanceDeleted(currentInstance)
                                            showDeleteConfirm = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private val ShelfCardShape = RoundedCornerShape(26.dp)

/** Satu kartu instance. Tinggi tetap supaya semua kartu rata walau nama panjang. */
@Composable
private fun InstanceShelfCard(
    inst: Instance,
    selected: Boolean,
    onSelect: () -> Unit,
    onOpenFolder: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(184.dp)
            .height(176.dp)
            .clip(ShelfCardShape)
            .then(
                if (selected) {
                    Modifier
                        .background(AmberUi.Accent.copy(alpha = 0.62f), ShelfCardShape)
                        .border(1.5.dp, AmberUi.AccentEdge, ShelfCardShape)
                } else {
                    Modifier.amberGlass(ShelfCardShape)
                }
            )
            .clickable { onSelect() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                // Label loader (ruang di kanan disisakan untuk tanda centang)
                Box(
                    modifier = Modifier
                        .padding(end = 24.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = ForgeFlavor.label(inst.loader).uppercase(),
                        color = AmberUi.AccentSoft,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = inst.name,
                    color = AmberUi.Text,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    lineHeight = 21.sp,
                    minLines = 2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = inst.mcVersion,
                    color = AmberUi.TextDim,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelfRoundButton(Icons.Outlined.Folder, stringResource(R.string.picker_action_folder), AmberUi.Text, onOpenFolder)
                ShelfRoundButton(Icons.Outlined.Tune, stringResource(R.string.edit_instance_title), AmberUi.Text, onEdit)
                ShelfRoundButton(Icons.Outlined.DeleteOutline, stringResource(R.string.edit_instance_delete), AmberUi.Danger, onDelete)
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                tint = AmberUi.Text,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 12.dp, end = 12.dp)
                    .size(20.dp)
            )
        }
    }
}

/** Tombol bulat kecil di dasar kartu. */
@Composable
private fun ShelfRoundButton(
    icon: ImageVector,
    description: String,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** Kartu putus-putus di ujung rak untuk menambah instance. */
@Composable
private fun AddInstanceCard(onClick: () -> Unit) {
    val dash = AmberUi.BorderStrong
    Column(
        modifier = Modifier
            .width(150.dp)
            .height(176.dp)
            .clip(ShelfCardShape)
            .clickable { onClick() }
            .drawBehind {
                val stroke = 1.5.dp.toPx()
                drawRoundRect(
                    color = dash,
                    topLeft = Offset(stroke / 2f, stroke / 2f),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(26.dp.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))
                    )
                )
            }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(AmberUi.Accent, CircleShape)
                .border(1.dp, AmberUi.AccentEdge, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null,
                tint = AmberUi.Text,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = stringResource(R.string.picker_add_instance),
            color = AmberUi.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.4.sp,
            textAlign = TextAlign.Center,
            maxLines = 2
        )
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxKeyPickerDialog.kt
// ----------------------------------------------------------------------------

private val KEY_SHAPE = RoundedCornerShape(10.dp)
private val TAB_NUMBERS = arrayOf("①", "②", "③")

/** "W (Maju)" -> ("W", "Maju"); tanpa kurung -> (nama, ""). */
private fun splitLabel(name: String): Pair<String, String> {
    val open = name.indexOf(" (")
    if (open < 0 || !name.endsWith(")")) return name to ""
    val main = name.substring(0, open).trim()
    val sub = name.substring(open + 2, name.length - 1).trim()
    return main to sub
}

private fun List<List<KeyCap>>.hasCurrent(isCurrent: (KeyOption) -> Boolean): Boolean =
    any { row -> row.any { cap -> cap.option?.let(isCurrent) == true } }

/**
 * Pemilih tombol berbentuk keyboard. Halaman 1 = keyboard utama (Esc, F1-F12, angka, huruf,
 * modifier, Space); halaman 2 = navigasi, panah, dan numpad; halaman 3 = mouse dan scroll (tidak ada
 * di mode kombinasi). Tinggi tiap baris dan lebar tiap tombol ikut ukuran dialog, jadi muat di layar
 * pendek tanpa menggulir.
 *
 * Susunan tombol berupa data statis ([KeyboardLayout]) dan digambar dengan Row/Column biasa tanpa
 * daftar lazy atau state per tombol, jadi membuka dialog ringan dan tidak ada yang berubah saat idle.
 *
 * @param comboMode true = memilih tombol kedua untuk kombinasi (tanpa mouse/scroll).
 * @param isCurrent menandai pilihan yang sedang dipakai tombol; halamannya dibuka lebih dulu.
 */
/**
 * Compact, centered Virtual Keyboard / Key Picker hub.
 * Explicit MATCH_PARENT/CENTER dialog layout and fixed keyboard aspect bounds
 * prevent stretching, distortion, misalignment, or zooming on any display.
 */
@Composable
fun NuxKeyPickerDialog(
    comboMode: Boolean,
    onPick: (KeyOption) -> Unit,
    onDismiss: () -> Unit,
    isCurrent: (KeyOption) -> Boolean = { false }
) {
    val context = LocalContext.current
    val mouseKeys = remember(comboMode) {
        if (comboMode) emptyList() else KeycodeCatalog.ALL_KEYS.filter { it.isMouseButton || it.isScroll }
    }
    val tabTitles = if (comboMode) {
        listOf(stringResource(R.string.key_tab_main), stringResource(R.string.key_tab_nav_numpad))
    } else {
        listOf(
            stringResource(R.string.key_tab_main),
            stringResource(R.string.key_tab_nav_numpad),
            stringResource(R.string.key_tab_mouse)
        )
    }
    var tab by remember {
        mutableIntStateOf(
            when {
                mouseKeys.any(isCurrent) -> 2
                KeyboardLayout.NAV.hasCurrent(isCurrent) -> 1
                else -> 0
            }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        GamepadWindowHook()
        val dialogView = LocalView.current
        SideEffect {
            val win = (dialogView.parent as? DialogWindowProvider)?.window
            if (win != null) {
                win.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                win.setGravity(Gravity.CENTER)
                win.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                val attrs = win.attributes
                var changed = false
                if (attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND != 0) {
                    attrs.flags = attrs.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv()
                    changed = true
                }
                if (attrs.windowAnimations != 0) {
                    attrs.windowAnimations = 0
                    changed = true
                }
                if (changed) win.attributes = attrs
            }
        }

        val hubShape = RoundedCornerShape(18.dp)
        val hubBg = remember {
            Brush.verticalGradient(listOf(Color(0xF50D1524), Color(0xF7080D17)))
        }
        val hubBorder = remember {
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.24f),
                    Amber.LineStrong.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.12f)
                )
            )
        }

        NuxReadable(scale = 0.88f, boost = 1f) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.36f))
                    .pointerInput(Unit) { detectTapGestures { onDismiss() } }
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                val wide = maxWidth >= 500.dp
                val hubWidth = minOf(maxWidth, 610.dp)
                val hubHeight = minOf(maxHeight, if (wide) 316.dp else 356.dp)

                Column(
                    modifier = Modifier
                        .width(hubWidth)
                        .height(hubHeight)
                        .clip(hubShape)
                        .background(hubBg, hubShape)
                        .border(1.dp, hubBorder, hubShape)
                        .pointerInput(Unit) { detectTapGestures { } }
                        .testTag("key_picker_hub")
                ) {
                    // Compact Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AmberUi.Accent.copy(alpha = 0.22f))
                                .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.6f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Keyboard,
                                contentDescription = null,
                                tint = AmberUi.AccentSoft,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (comboMode) stringResource(R.string.key_picker_combo_title)
                                else stringResource(R.string.key_picker_title),
                                color = Amber.Text,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (comboMode) stringResource(R.string.key_picker_combo_subtitle)
                                else stringResource(R.string.key_picker_subtitle),
                                color = Amber.TextDim,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val closeInteraction = remember { MutableInteractionSource() }
                        val closePressed by closeInteraction.collectIsPressedAsState()
                        val closeScale = rememberMenuPressScale(closePressed, 0.88f)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(32.dp)
                                .graphicsLayer {
                                    scaleX = closeScale
                                    scaleY = closeScale
                                }
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.07f), CircleShape)
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable(
                                    interactionSource = closeInteraction,
                                    indication = LocalIndication.current,
                                    role = Role.Button
                                ) {
                                    HapticHelper.triggerButton(context)
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.common_close),
                                tint = Amber.Text,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    HubDivider()

                    // Compact Segmented Pill Tabs
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.20f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        HubSegmentedBar(
                            options = tabTitles,
                            selected = tab,
                            onSelect = { idx ->
                                HapticHelper.triggerButton(context)
                                tab = idx
                            }
                        )
                    }

                    HubDivider()

                    // Key Grid Body
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    ) {
                        when (tab) {
                            0 -> KeyboardPage(KeyboardLayout.MAIN, isCurrent, onPick)
                            1 -> KeyboardPage(KeyboardLayout.NAV, isCurrent, onPick)
                            else -> MousePage(mouseKeys, isCurrent, onPick)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardPage(
    rows: List<List<KeyCap>>,
    isCurrent: (KeyOption) -> Boolean,
    onPick: (KeyOption) -> Unit
) {
    val context = LocalContext.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isNarrowKeyboard = maxWidth < 490.dp
        Column(modifier = Modifier.fillMaxSize()) {
            val boardModifier = if (isNarrowKeyboard) {
                Modifier
                    .width(520.dp)
                    .fillMaxHeight()
            } else {
                Modifier.fillMaxSize()
            }
            val containerModifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (isNarrowKeyboard) Modifier.horizontalScroll(rememberScrollState()) else Modifier)

            Box(modifier = containerModifier) {
                Column(modifier = boardModifier) {
                    for (row in rows) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        ) {
                            for (cap in row) {
                                val option = cap.option
                                if (option == null) {
                                    Spacer(
                                        modifier = Modifier
                                            .weight(cap.w)
                                            .fillMaxHeight()
                                    )
                                } else {
                                    KeyCapTile(
                                        label = cap.label,
                                        current = isCurrent(option),
                                        onClick = {
                                            HapticHelper.triggerButton(context)
                                            onPick(option)
                                        },
                                        modifier = Modifier
                                            .weight(cap.w)
                                            .fillMaxHeight()
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (isNarrowKeyboard) {
                Text(
                    text = stringResource(R.string.key_picker_scroll_hint),
                    color = Amber.TextFaint,
                    fontSize = 9.5.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun KeyCapTile(
    label: String,
    current: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.90f)
    val keyShape = RoundedCornerShape(7.dp)
    Box(modifier = modifier.padding(2.dp)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(keyShape)
                .background(
                    if (current) AmberUi.Accent.copy(alpha = 0.88f)
                    else Color(0xFF172033),
                    keyShape
                )
                .border(
                    width = 1.dp,
                    color = if (current) AmberUi.AccentEdge else Color.White.copy(alpha = 0.14f),
                    shape = keyShape
                )
                .clickable(
                    interactionSource = interaction,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            androidx.compose.material3.Text(
                text = label,
                color = if (current) Color.White else Amber.Text,
                fontSize = when {
                    label.length >= 6 -> 8.5.sp
                    label.length >= 4 -> 9.5.sp
                    label.length == 3 -> 10.5.sp
                    else -> 12.sp
                },
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun MousePage(
    keys: List<KeyOption>,
    isCurrent: (KeyOption) -> Boolean,
    onPick: (KeyOption) -> Unit
) {
    val context = LocalContext.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = if (maxWidth < 380.dp) 2 else 3
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (row in keys.chunked(columns)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (option in row) {
                        MouseTile(
                            option = option,
                            current = isCurrent(option),
                            onClick = {
                                HapticHelper.triggerButton(context)
                                onPick(option)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 56.dp)
                        )
                    }
                    repeat(columns - row.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MouseTile(
    option: KeyOption,
    current: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = rememberMenuPressScale(pressed, 0.93f)
    val labelText = if (option.displayNameRes != 0) stringResource(option.displayNameRes) else Tr.t(option.displayName)
    val (main, sub) = remember(labelText) { splitLabel(labelText) }
    val shape = RoundedCornerShape(10.dp)
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(
                if (current) AmberUi.Accent.copy(alpha = 0.85f) else Color(0xFF172033),
                shape
            )
            .border(
                1.dp,
                if (current) AmberUi.AccentEdge else Color.White.copy(alpha = 0.14f),
                shape
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Outlined.Mouse,
            contentDescription = null,
            tint = if (current) Color.White else AmberUi.AccentSoft,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = main,
            color = if (current) Color.White else Amber.Text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (sub.isNotEmpty()) {
            Text(
                text = sub,
                color = if (current) Color.White.copy(alpha = 0.82f) else Amber.TextDim,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxMicrosoftAuthDialog.kt
// ----------------------------------------------------------------------------

/**
 * Minecraft Version Selector & Downloader modal utilizing MojangManifestService,
 * FabricService / ForgeService, and MinecraftDownloader (via onDownloadVersion).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NuxVersionDownloaderDialog(
    instances: List<Instance>,
    onDismiss: () -> Unit,
    onDownloadVersion: (Instance, Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var versions by remember { mutableStateOf<List<VersionItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("release") } // "all", "release", "snapshot", "old"
    var selectedVersion by remember { mutableStateOf<VersionItem?>(null) }
    var selectedLoader by remember { mutableStateOf("vanilla") }
    var loaderVersion by remember { mutableStateOf("") }
    var loaderBusy by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }

    fun fetchManifest(forceRefresh: Boolean) {
        isLoading = true
        loadError = null
        scope.launch {
            val res = MojangManifestService.getVersionManifest(forceRefresh = forceRefresh)
            isLoading = false
            res.onSuccess { manifest ->
                versions = manifest.versions
                if (selectedVersion == null) {
                    val latestRel = manifest.latest.release
                    selectedVersion = manifest.versions.firstOrNull { it.id == latestRel }
                        ?: manifest.versions.firstOrNull()
                }
            }.onFailure { err ->
                loadError = err.localizedMessage ?: "Failed to load version manifest"
            }
        }
    }

    LaunchedEffect(Unit) {
        fetchManifest(forceRefresh = false)
    }

    LaunchedEffect(selectedVersion?.id, selectedLoader) {
        val ver = selectedVersion ?: return@LaunchedEffect
        val loaderTag = if (selectedLoader == "vanilla") "Minecraft" else ForgeFlavor.label(selectedLoader)
        customName = "$loaderTag ${ver.id}"
        loaderVersion = ""
        if (selectedLoader == "vanilla") {
            loaderBusy = false
            return@LaunchedEffect
        }
        loaderBusy = true
        when (selectedLoader) {
            "fabric" -> {
                val res = FabricService.getFabricLoaders(ver.id)
                loaderVersion = res.getOrNull()?.firstOrNull() ?: ""
            }
            "forge" -> {
                val res = ForgeService.getBuilds(ver.id, ForgeFlavor.FORGE)
                loaderVersion = res.getOrNull()?.let { ForgeService.pickDefault(it)?.version } ?: ""
            }
            "neoforge" -> {
                val res = ForgeService.getBuilds(ver.id, ForgeFlavor.NEOFORGE)
                loaderVersion = res.getOrNull()?.let { ForgeService.pickDefault(it)?.version } ?: ""
            }
        }
        loaderBusy = false
    }

    val filteredVersions = remember(versions, searchQuery, typeFilter) {
        val q = searchQuery.trim()
        versions.filter { v ->
            val typeOk = when (typeFilter) {
                "release" -> v.type == "release"
                "snapshot" -> v.type == "snapshot"
                "old" -> v.type == "old_beta" || v.type == "old_alpha"
                else -> true
            }
            val queryOk = q.isEmpty() || v.id.contains(q, ignoreCase = true)
            typeOk && queryOk
        }.take(200)
    }

    val installedVersionsMap = remember(instances, instances.size) {
        instances.groupBy { it.mcVersion }
    }

    val listPanel: @Composable (Modifier) -> Unit = { mod ->
        Column(
            modifier = mod,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AmberField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = stringResource(R.string.version_dl_search_hint),
                icon = Icons.Outlined.Search
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "release" to stringResource(R.string.version_dl_filter_release),
                    "snapshot" to stringResource(R.string.version_dl_filter_snapshot),
                    "old" to stringResource(R.string.version_dl_filter_old),
                    "all" to stringResource(R.string.version_dl_filter_all)
                ).forEach { (id, label) ->
                    AmberChoicePill(
                        text = label,
                        selected = typeFilter == id,
                        onClick = { typeFilter = id }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            AmberSpinner(color = AmberUi.AccentSoft, modifier = Modifier.size(28.dp))
                        }
                    }
                    loadError != null -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = loadError ?: "",
                                color = AmberUi.Danger,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            AmberPillButton(
                                text = stringResource(R.string.common_refresh),
                                icon = Icons.Outlined.Refresh,
                                onClick = { fetchManifest(forceRefresh = true) },
                                filled = true
                            )
                        }
                    }
                    filteredVersions.isEmpty() -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "—",
                                color = AmberUi.TextDim,
                                fontSize = 14.sp
                            )
                        }
                    }
                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(filteredVersions, key = { it.id }) { ver ->
                                val isSelected = selectedVersion?.id == ver.id
                                val isInstalled = installedVersionsMap[ver.id]
                                    ?.any { it.isDownloaded && InstanceManager.isInstanceDownloaded(context, it) } == true
                                val rowShape = RoundedCornerShape(14.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(rowShape)
                                        .background(
                                            if (isSelected) AmberUi.Accent.copy(alpha = 0.24f) else AmberUi.SurfaceRaised,
                                            rowShape
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) AmberUi.AccentEdge else AmberUi.Border,
                                            rowShape
                                        )
                                        .clickable { selectedVersion = ver }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = ver.id,
                                            color = AmberUi.Text,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${ver.type.replace('_', ' ')} · ${ver.releaseTime.take(10)}",
                                            color = AmberUi.TextDim,
                                            fontSize = 11.sp,
                                            maxLines = 1
                                        )
                                    }
                                    if (isInstalled) {
                                        Box(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .background(NuxColors.SuccessGreen.copy(alpha = 0.18f))
                                                .border(1.dp, NuxColors.SuccessGreen.copy(alpha = 0.45f), CircleShape)
                                                .padding(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.version_dl_installed_badge),
                                                color = NuxColors.SuccessGreen,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val detailPanel: @Composable () -> Unit = {
        val ver = selectedVersion
        EditCard {
            if (ver == null) {
                Text(
                    text = stringResource(R.string.version_dl_select_hint),
                    color = AmberUi.TextDim,
                    fontSize = 13.sp
                )
            } else {
                val matchingExisting = instances.firstOrNull {
                    it.mcVersion == ver.id && it.loader.equals(selectedLoader, ignoreCase = true)
                }
                val alreadyInstalled = matchingExisting != null &&
                    matchingExisting.isDownloaded &&
                    InstanceManager.isInstanceDownloaded(context, matchingExisting)
                val recommendedJava = remember(ver.id) {
                    JavaRuntimeManager.getRecommendedRuntime(ver.id)
                }

                Text(
                    text = "Minecraft ${ver.id}",
                    color = AmberUi.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "${ver.type.replace('_', ' ')} · ${ver.releaseTime.take(10)} · ${recommendedJava.replace("jre-", "Java ")}",
                    color = AmberUi.TextDim,
                    fontSize = 11.5.sp
                )

                Spacer(modifier = Modifier.height(14.dp))
                AmberPageLabel("Loader")
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("vanilla", "fabric", "forge", "neoforge").forEach { loaderId ->
                        AmberChoicePill(
                            text = ForgeFlavor.label(loaderId),
                            selected = selectedLoader == loaderId,
                            onClick = { selectedLoader = loaderId }
                        )
                    }
                }

                if (selectedLoader != "vanilla") {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when {
                            loaderBusy -> stringResource(R.string.common_loading)
                            loaderVersion.isNotBlank() -> "${ForgeFlavor.label(selectedLoader)}: $loaderVersion"
                            else -> "${ForgeFlavor.label(selectedLoader)}: Unavailable for ${ver.id}"
                        },
                        color = if (loaderVersion.isNotBlank() || loaderBusy) AmberUi.AccentSoft else AmberUi.Danger,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (matchingExisting == null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    AmberPageLabel(stringResource(R.string.edit_instance_name_label))
                    AmberField(
                        value = customName,
                        onValueChange = { customName = it },
                        placeholder = "Minecraft ${ver.id}",
                        icon = Icons.Outlined.Edit
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                val canDownload = selectedLoader == "vanilla" || (!loaderBusy && loaderVersion.isNotBlank())
                AmberPillButton(
                    text = if (alreadyInstalled) stringResource(R.string.version_dl_redownload_btn) else stringResource(R.string.version_dl_download_btn),
                    icon = Icons.Outlined.CloudDownload,
                    onClick = {
                        if (!canDownload) return@AmberPillButton
                        val target = matchingExisting ?: Instance(
                            id = "inst_${System.currentTimeMillis()}",
                            name = customName.trim().ifBlank { "Minecraft ${ver.id}" },
                            mcVersion = ver.id,
                            loader = selectedLoader,
                            loaderVersion = loaderVersion,
                            javaRuntime = "auto",
                            isDownloaded = false
                        )
                        onDownloadVersion(target, matchingExisting != null)
                    },
                    filled = canDownload,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("version_dl_download_btn")
                )
            }
        }
    }

    AmberPage(
        onDismiss = onDismiss,
        title = stringResource(R.string.version_dl_title),
        subtitle = stringResource(R.string.version_dl_subtitle),
        icon = Icons.Outlined.CloudDownload,
        actions = {
            AmberPillButton(
                text = stringResource(R.string.common_refresh),
                icon = Icons.Outlined.Refresh,
                onClick = { fetchManifest(forceRefresh = true) },
                filled = false,
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("version_dl_refresh_btn")
            )
        }
    ) { info ->
        if (info.narrow) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                listPanel(Modifier.weight(1f).fillMaxWidth())
                detailPanel()
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                listPanel(Modifier.weight(1.1f).fillMaxHeight())
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                ) {
                    detailPanel()
                }
            }
        }
    }
}

// Legacy Microsoft remoteconnect/device-code dialog removed; replaced by MicrosoftOAuthDialog.

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxRendererV2ConfigDialog.kt
// ----------------------------------------------------------------------------

@Composable
fun NuxRendererV2ConfigDialog(
    rendererInfo: NuxRendererInfo?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val targetPkg = rendererInfo?.pluginPackageName ?: "top.mobilegl.plugin"
    val v2Data: RendererV2Data? = remember(targetPkg, rendererInfo) {
        NuxRendererV2Manager.getPluginData(targetPkg)
            ?: (rendererInfo?.id?.let { NuxRendererV2Manager.getPluginData(it) })
            ?: (rendererInfo?.displayName?.let { NuxRendererV2Manager.getPluginData(it) })
            ?: NuxRendererV2Manager.getPluginData("top.mobilegl.plugin")
            ?: NuxRendererV2Manager.getAllV2Plugins().firstOrNull()
    }

    val activePkg = v2Data?.packageName ?: rendererInfo?.pluginPackageName ?: "top.mobilegl.plugin"
    val isAppInstalled = remember(activePkg) {
        try {
            context.packageManager.getPackageInfo(activePkg, 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    NuxWindowDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.82f))
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            NuxCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .fillMaxHeight(0.94f),
                backgroundColor = NuxColors.Panel,
                borderColor = NuxColors.CardBorder,
                cornerRadius = NuxSizes.CornerRadiusLarge,
                fillMaxHeight = false
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(NuxColors.YellowPale)
                                    .border(1.dp, NuxColors.CardBorder, RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Settings,
                                    contentDescription = null,
                                    tint = NuxColors.SageGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.renderer_v2_title),
                                    color = NuxColors.DarkGray,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 14.sp,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    text = v2Data?.config?.displayName ?: rendererInfo?.displayName ?: "MobileGlues Engine",
                                    color = NuxColors.SageGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        // Close button
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NuxColors.SurfaceInput)
                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(8.dp))
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✕",
                                color = NuxColors.DarkGray,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Scrollable Config Items Body
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        // Shortcut ke Aplikasi Plugin (jika terpasang)
                        if (isAppInstalled) {
                            val cardShape = RoundedCornerShape(10.dp)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(cardShape)
                                    .background(NuxColors.SurfaceElevated, cardShape)
                                    .border(1.dp, NuxColors.CardBorder, cardShape)
                                    .clickable {
                                        try {
                                            val launchIntent = context.packageManager.getLaunchIntentForPackage(activePkg)
                                            if (launchIntent != null) {
                                                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                context.startActivity(launchIntent)
                                            } else {
                                                Toast.makeText(context, context.getString(R.string.renderer_v2_open_failed), Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, context.getString(R.string.common_error_prefix, e.message.orEmpty()), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(NuxColors.YellowPale),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = androidx.compose.material.icons.Icons.Default.OpenInNew,
                                                contentDescription = null,
                                                tint = NuxColors.SageGreen,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = stringResource(
                                                    R.string.renderer_v2_open_app,
                                                    v2Data?.config?.displayName ?: rendererInfo?.displayName ?: "MobileGL"
                                                ),
                                                color = NuxColors.DarkGray,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = stringResource(R.string.renderer_v2_open_app_desc),
                                                color = NuxColors.GrayNeutral,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Default.OpenInNew,
                                        contentDescription = null,
                                        tint = NuxColors.SageGreen,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }

                        // Daftar Environment Variables Dinamis (Selectable / Toggleable / Customizable)
                        val units = v2Data?.units ?: emptyList()
                        if (units.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = stringResource(R.string.renderer_v2_no_env_vars),
                                    color = NuxColors.GrayNeutral,
                                    fontSize = 11.sp
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(R.string.renderer_v2_env_header),
                                color = NuxColors.GrayNeutral,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            units.forEach { unit ->
                                when (unit) {
                                    is EnvSettingUnit.Selectable -> {
                                        SelectableEnvItemCard(unit)
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    is EnvSettingUnit.Toggleable -> {
                                        ToggleableEnvItemCard(unit)
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                    is EnvSettingUnit.Customizable -> {
                                        CustomizableEnvItemCard(unit)
                                        Spacer(modifier = Modifier.height(8.dp))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Sticky Footer Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tombol Reset ke Default
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    v2Data?.resetAll()
                                    Toast.makeText(context, context.getString(R.string.renderer_v2_reset_toast), Toast.LENGTH_SHORT).show()
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    tint = NuxColors.GrayNeutral,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.renderer_v2_reset_default),
                                    color = NuxColors.GrayNeutral,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        NuxButton(
                            onClick = onDismiss,
                            backgroundColor = NuxColors.ForestGreen,
                            contentColor = NuxColors.DarkGray,
                            cornerRadius = 8.dp,
                            modifier = Modifier.defaultMinSize(minHeight = 40.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.renderer_v2_save_close),
                                color = NuxColors.Ink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Komponen Kartu untuk Selectable Environment (Dropdown Picker)
 * Contoh: MOBILEGL_BACKEND_TYPE (DirectGLES, DirectVulkan)
 */
@Composable
private fun SelectableEnvItemCard(unit: EnvSettingUnit.Selectable) {
    var expanded by remember { mutableStateOf(false) }
    val cardShape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(NuxColors.SurfaceWhite, cardShape)
            .border(1.dp, if (unit.isEnabled) NuxColors.Yellow else NuxColors.DarkGray.copy(alpha = 0.19f), cardShape)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { if (unit.isEnabled) expanded = !expanded }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Checkbox aktif/tidak
                Checkbox(
                    checked = unit.isEnabled,
                    onCheckedChange = { checked ->
                        unit.saveCheck(checked)
                        if (!checked) expanded = false
                    },
                    colors = CheckboxDefaults.colors(
                        checkedColor = NuxColors.ForestGreen,
                        uncheckedColor = NuxColors.LightGray,
                        checkmarkColor = NuxColors.Ink
                    ),
                    modifier = Modifier.size(24.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = unit.key,
                        color = if (unit.isEnabled) NuxColors.DarkGray else NuxColors.GrayNeutral,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    if (!unit.summary.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = unit.summary,
                            color = NuxColors.GrayNeutral,
                            fontSize = 10.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.renderer_v2_active_value),
                            color = NuxColors.GrayNeutral,
                            fontSize = 10.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(NuxColors.YellowPale)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = unit.state,
                                color = NuxColors.SageGreen,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = if (unit.isEnabled) NuxColors.DarkGray else NuxColors.GrayNeutral,
                    modifier = Modifier
                        .size(22.dp)
                        .rotate(if (expanded) 180f else 0f)
                )
            }

            if (expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NuxColors.SurfaceInput)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    unit.values.forEach { option ->
                        val isSelected = unit.state == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (isSelected) NuxColors.YellowPale else Color.Transparent)
                                .clickable {
                                    unit.save(option)
                                    expanded = false
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = option,
                                color = if (isSelected) NuxColors.SageGreen else NuxColors.GrayNeutral,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 11.5.sp,
                                fontFamily = FontFamily.Monospace
                            )
                            if (isSelected) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = NuxColors.SageGreen,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Komponen Kartu untuk Toggleable Environment (Switch ON/OFF)
 * Contoh: MOBILEGL_DISABLE_TIMERQUERRY, MOBILEGL_MAGME_DISABLE_SUBGROUP
 */
@Composable
private fun ToggleableEnvItemCard(unit: EnvSettingUnit.Toggleable) {
    val cardShape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(NuxColors.SurfaceWhite, cardShape)
            .border(1.dp, if (unit.isEnabled) NuxColors.Yellow else NuxColors.DarkGray.copy(alpha = 0.19f), cardShape)
            .clickable { unit.setToggle(!unit.isEnabled) }
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = unit.key,
                    color = if (unit.isEnabled) NuxColors.DarkGray else NuxColors.GrayNeutral,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace
                )
                if (!unit.summary.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = unit.summary,
                        color = NuxColors.GrayNeutral,
                        fontSize = 10.sp
                    )
                }
            }

            Switch(
                checked = unit.isEnabled,
                onCheckedChange = { checked -> unit.setToggle(checked) },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = NuxColors.Ink,
                    checkedTrackColor = NuxColors.ForestGreen,
                    uncheckedThumbColor = NuxColors.LightGray,
                    uncheckedTrackColor = NuxColors.SurfaceElevated
                )
            )
        }
    }
}

/**
 * Komponen Kartu untuk Customizable Environment (Input Text)
 * Contoh: MOBILEGL_CUSTOM_FLAGS
 */
@Composable
private fun CustomizableEnvItemCard(unit: EnvSettingUnit.Customizable) {
    val cardShape = RoundedCornerShape(10.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(NuxColors.SurfaceWhite, cardShape)
            .border(1.dp, NuxColors.DarkGray.copy(alpha = 0.19f), cardShape)
            .padding(12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = unit.key,
                color = NuxColors.DarkGray,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace
            )
            if (!unit.summary.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = unit.summary,
                    color = NuxColors.GrayNeutral,
                    fontSize = 10.sp
                )
            }
            Spacer(modifier = Modifier.height(6.dp))

            OutlinedTextField(
                value = unit.state,
                onValueChange = { unit.save(it) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                textStyle = TextStyle(
                    color = NuxColors.DarkGray,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace
                ),
                placeholder = {
                    Text(text = stringResource(R.string.renderer_v2_optional_hint), color = NuxColors.GrayNeutral, fontSize = 11.sp)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NuxColors.ForestGreen,
                    unfocusedBorderColor = NuxColors.CardBorder,
                    focusedContainerColor = NuxColors.SurfaceInput,
                    unfocusedContainerColor = NuxColors.SurfaceInput,
                    cursorColor = NuxColors.Yellow
                ),
                shape = RoundedCornerShape(8.dp)
            )
        }
    }
}

// ----------------------------------------------------------------------------
// Section: ui/dialogs/NuxWardrobeDialog.kt
// ----------------------------------------------------------------------------

@Composable
fun NuxWardrobeDialog(
    account: UserAccount,
    onDismissRequest: () -> Unit,
    onSaved: (UserAccount) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val isMicrosoft = account.safeAccountType == "microsoft"
    val isElyBy = account.safeAccountType == "elyby"

    // 3D Engine Instance
    val playerSkin = remember { PlayerSkin(context) }
    var isWebViewReady by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            playerSkin.destroy()
        }
    }

    // Tab state: "skin" or "cape"
    var activeTab by remember { mutableStateOf("skin") }

    // Wardrobe editing state
    var selectedModel by remember { mutableStateOf(account.safeSkinModel) }
    var currentSkinFile by remember {
        mutableStateOf(account.getSkinFile())
    }
    var currentCapeFile by remember {
        mutableStateOf(account.getCapeFile())
    }
    var selectedPresetCapeId by remember { mutableStateOf<String?>(null) }
    var selectedStoreSkinId by remember { mutableStateOf<String?>(null) }
    var isAutoRotating by remember { mutableStateOf(true) }

    var activeAccount by remember { mutableStateOf(account) }

    // Microsoft cape list state
    var isLoadingMicrosoftCapes by remember { mutableStateOf(false) }
    var microsoftCapes by remember { mutableStateOf<List<MicrosoftCape>>(emptyList()) }
    var selectedMicrosoftCapeId by remember { mutableStateOf<String?>(null) }
    var isSkinFileChanged by remember { mutableStateOf(false) }
    var isCapeChanged by remember { mutableStateOf(false) }

    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var selectedAnim by remember { mutableStateOf("Walking") }

    // Load Microsoft Capes from Minecraft.net if Microsoft account
    LaunchedEffect(account.id) {
        if (isMicrosoft) {
            isLoadingMicrosoftCapes = true
            scope.launch {
                val profRes = MicrosoftWardrobeService.getProfile(context, activeAccount)
                profRes.onSuccess { (updatedAcc, prof) ->
                    activeAccount = updatedAcc
                    microsoftCapes = prof.capes
                    val activeCape = prof.capes.find { it.state.equals("ACTIVE", ignoreCase = true) }
                    selectedMicrosoftCapeId = activeCape?.id
                    if (activeCape != null) {
                        playerSkin.loadCapeUrl(activeCape.url)
                    }
                }
                profRes.onFailure { err ->
                    statusMessage = context.getString(R.string.wardrobe_load_cape_failed, err.message.orEmpty())
                }
                isLoadingMicrosoftCapes = false
            }
        }
    }

    val persistAccountChanges: (File?, File?, String) -> UserAccount = { skinFile, capeFile, model ->
        val updated = activeAccount.copy(
            skinModel = model,
            accessToken = activeAccount.safeAccessToken,
            refreshToken = activeAccount.safeRefreshToken,
            email = activeAccount.safeEmail,
            tier = activeAccount.safeTier,
            customSkinPath = skinFile?.absolutePath,
            customCapePath = capeFile?.absolutePath
        )
        SkinUtils.invalidateHeadCache(activeAccount.id)
        AccountManager.updateAccount(context, updated)
        AccountManager.selectAccount(updated)
        com.aistudio.novacraft.launcher.core.mods.HorizonSkinSync.syncAccountToHorizonAsync(
            context.applicationContext,
            updated,
            force = true
        )
        onSaved(updated)
        updated
    }

    // Pickers (Preview only - do not persist immediately)
    val launchSkinPicker: () -> Unit = {
        com.aistudio.novacraft.launcher.MainActivity.launchGetContent(context, "image/png") { uri ->
            if (uri != null) {
                scope.launch {
                    isProcessing = true
                    statusMessage = context.getString(R.string.wardrobe_validating_skin)
                    SkinUtils.importSkinFromUri(context, account.id, uri).fold(
                        onSuccess = { file ->
                            currentSkinFile = file
                            isSkinFileChanged = true
                            val isSlim = SkinUtils.isSlimModel(file)
                            selectedModel = if (isSlim) "slim" else "classic"
                            playerSkin.loadAccount(account, customSkinFile = file, customCapeFile = currentCapeFile)
                            playerSkin.loadSkin(file, selectedModel)
                            val modelLabel = if (isSlim) context.getString(R.string.wardrobe_model_slim) else context.getString(R.string.wardrobe_model_classic)
                            statusMessage = context.getString(R.string.wardrobe_skin_preview_loaded, modelLabel)
                        },
                        onFailure = { err ->
                            statusMessage = context.getString(R.string.addon_error_prefix, err.message.orEmpty())
                            Toast.makeText(context, err.message ?: context.getString(R.string.wardrobe_invalid_file), Toast.LENGTH_SHORT).show()
                        }
                    )
                    isProcessing = false
                }
            }
        }
    }

    val launchCapePicker: () -> Unit = {
        com.aistudio.novacraft.launcher.MainActivity.launchGetContent(context, "image/png") { uri ->
            if (uri != null) {
                scope.launch {
                    isProcessing = true
                    statusMessage = context.getString(R.string.wardrobe_validating_cape)
                    SkinUtils.importCapeFromUri(context, account.id, uri).fold(
                        onSuccess = { file ->
                            currentCapeFile = file
                            selectedPresetCapeId = null
                            playerSkin.loadAccount(account, customSkinFile = currentSkinFile, customCapeFile = file)
                            playerSkin.loadCape(file)
                            statusMessage = context.getString(R.string.wardrobe_cape_preview_loaded)
                        },
                        onFailure = { err ->
                            statusMessage = context.getString(R.string.addon_error_prefix, err.message.orEmpty())
                            Toast.makeText(context, err.message ?: context.getString(R.string.wardrobe_invalid_cape_file), Toast.LENGTH_SHORT).show()
                        }
                    )
                    isProcessing = false
                }
            }
        }
    }

    NuxDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier.widthIn(max = 920.dp),
        fillMaxHeight = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.wardrobe_title),
                            color = NuxColors.DarkGray,
                            fontWeight = FontWeight.Black,
                            fontSize = 14.5.sp,
                            letterSpacing = 0.6.sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .background(NuxColors.YellowPale, RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = account.username,
                                color = NuxColors.SageGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.wardrobe_subtitle),
                        color = NuxColors.GrayNeutral,
                        fontSize = 11.sp
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(NuxColors.SurfaceInput, CircleShape)
                        .border(NuxSizes.BorderWidth, NuxColors.CardBorder, CircleShape)
                        .clickable {
                            onDismissRequest()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.common_close),
                        tint = NuxColors.GrayNeutral,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val viewerPane: @Composable (Modifier) -> Unit = { viewerModifier ->
                // 3D SKIN VIEWER (Interactive)
                Box(
                    modifier = viewerModifier
                        .background(NuxColors.SurfaceInput, RoundedCornerShape(14.dp))
                        .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(14.dp))
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AndroidView(
                        factory = { ctx ->
                            playerSkin.loadWebView(ctx) {
                                isWebViewReady = true
                                playerSkin.loadAccount(account, currentSkinFile, currentCapeFile)
                                playerSkin.startAnim(selectedAnim, 0.8f)
                                playerSkin.setAutoRotate(isAutoRotating, 0.7f)
                                playerSkin.setCamera(0, 10, 52)
                            }
                        },
                        update = {
                            if (isWebViewReady) {
                                playerSkin.loadAccount(account, currentSkinFile, currentCapeFile)
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )

                    // Top Quick Controls (Orbit Info & Camera/Rotate controls like Windows)
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.wardrobe_3d_hint),
                                color = NuxColors.SageGreen,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            // Auto-rotate toggle
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(
                                        if (isAutoRotating) NuxColors.ForestGreen else Color.Black.copy(alpha = 0.65f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        isAutoRotating = !isAutoRotating
                                        playerSkin.setAutoRotate(isAutoRotating, 0.7f)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.RotateRight,
                                    contentDescription = stringResource(R.string.wardrobe_auto_rotate),
                                    tint = if (isAutoRotating) NuxColors.Ink else NuxColors.DarkGray,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            // Recenter Camera
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(Color.Black.copy(alpha = 0.65f), RoundedCornerShape(6.dp))
                                    .clickable {
                                        playerSkin.resetCamera()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CenterFocusStrong,
                                    contentDescription = stringResource(R.string.wardrobe_reset_camera),
                                    tint = NuxColors.DarkGray,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }

                    // Animation Switcher bar (Walking, Idle, Running, Wave)
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(8.dp)
                            .background(Color.Black.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(
                            "Walking" to stringResource(R.string.wardrobe_anim_walk),
                            "DefaultIdle" to stringResource(R.string.wardrobe_anim_idle),
                            "Running" to stringResource(R.string.wardrobe_anim_run),
                            "Wave" to stringResource(R.string.wardrobe_anim_wave)
                        ).forEach { (animKey, label) ->
                            val isSelected = selectedAnim == animKey
                            Box(
                                modifier = Modifier
                                    .background(
                                        if (isSelected) NuxColors.ForestGreen else Color.Transparent,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        selectedAnim = animKey
                                        playerSkin.startAnim(animKey, 0.8f)
                                    }
                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (isSelected) NuxColors.Ink else NuxColors.GrayNeutral,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            val controlsPane: @Composable (Modifier) -> Unit = { controlsModifier ->
                // TABS & CONTROLS
                Column(
                    modifier = controlsModifier,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Scrollable Controls Column
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Section Tabs: Skin vs Cape
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(NuxColors.SurfaceInput, RoundedCornerShape(8.dp))
                                .padding(2.5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // Tab Skin
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (activeTab == "skin") NuxColors.ForestGreen else Color.Transparent,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { activeTab = "skin" }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = if (activeTab == "skin") NuxColors.Ink else NuxColors.GrayNeutral,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.wardrobe_tab_skin),
                                        color = NuxColors.DarkGray,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }

                            // Tab Cape
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        if (activeTab == "cape") Color(0xFFA855F7) else Color.Transparent,
                                        RoundedCornerShape(6.dp)
                                    )
                                    .clickable { activeTab = "cape" }
                                    .padding(vertical = 5.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Shield,
                                        contentDescription = null,
                                        tint = if (activeTab == "cape") NuxColors.DarkGray else NuxColors.GrayNeutral,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = stringResource(R.string.wardrobe_tab_cape),
                                        color = NuxColors.DarkGray,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        // TAB CONTENT: SKIN
                        if (activeTab == "skin") {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (isElyBy) {
                                    // PANDUAN SKIN AKUN ELY.BY
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF8E24AA).copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                            .border(1.dp, Color(0xFF8E24AA).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = stringResource(R.string.wardrobe_ely_title),
                                                color = NuxColors.PurpleDark,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            )
                                            Text(
                                                text = stringResource(R.string.wardrobe_ely_skin_body),
                                                color = NuxColors.DarkGray,
                                                fontSize = 8.5.sp,
                                                lineHeight = 12.sp
                                            )
                                            NuxButton(
                                                onClick = {
                                                    try {
                                                        val intent = android.content.Intent(
                                                            android.content.Intent.ACTION_VIEW,
                                                            Uri.parse(
                                                                com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
                                                                    com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_ELY_ACCOUNT_BASE
                                                                )
                                                            )
                                                        )
                                                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        context.startActivity(intent)
                                                    } catch (_: Exception) {}
                                                },
                                                backgroundColor = Color(0xFF8E24AA),
                                                contentColor = NuxColors.DarkGray,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .defaultMinSize(minHeight = 36.dp)
                                            ) {
                                                Text(stringResource(R.string.wardrobe_ely_visit), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                } else {
                                    // Upload Button
                                    NuxButton(
                                        onClick = { launchSkinPicker() },
                                        backgroundColor = NuxColors.YellowPale,
                                        contentColor = NuxColors.SageGreen,
                                        cornerRadius = NuxSizes.CornerRadiusSmall,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.UploadFile,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.wardrobe_pick_skin_png),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp
                                        )
                                    }

                                // Arm Model Selection (Steve vs Alex)
                                Text(
                                    text = stringResource(R.string.wardrobe_arm_model_label),
                                    color = NuxColors.GrayNeutral,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    // Classic (Klasik - 4px)
                                    val isClassic = selectedModel == "classic"
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(
                                                if (isClassic) NuxColors.YellowPale else NuxColors.SurfaceInput,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .border(
                                                1.dp,
                                                if (isClassic) NuxColors.ForestGreen else NuxColors.CardBorder,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                selectedModel = "classic"
                                                playerSkin.loadSkin(currentSkinFile, "classic")
                                                statusMessage = context.getString(R.string.wardrobe_model_classic_selected)
                                            }
                                            .padding(vertical = 6.dp, horizontal = 8.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.wardrobe_model_classic),
                                                color = if (isClassic) NuxColors.SageGreen else NuxColors.DarkGray,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = stringResource(R.string.wardrobe_model_classic_desc),
                                                color = NuxColors.GrayNeutral,
                                                fontSize = 8.sp
                                            )
                                        }
                                    }

                                    // Slim (Slim - 3px)
                                    val isSlim = selectedModel == "slim"
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .background(
                                                if (isSlim) NuxColors.YellowPale else NuxColors.SurfaceInput,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .border(
                                                1.dp,
                                                if (isSlim) NuxColors.ForestGreen else NuxColors.CardBorder,
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                selectedModel = "slim"
                                                playerSkin.loadSkin(currentSkinFile, "slim")
                                                statusMessage = context.getString(R.string.wardrobe_model_slim_selected)
                                            }
                                            .padding(vertical = 6.dp, horizontal = 8.dp)
                                    ) {
                                        Column {
                                            Text(
                                                text = stringResource(R.string.wardrobe_model_slim),
                                                color = if (isSlim) NuxColors.SageGreen else NuxColors.DarkGray,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = stringResource(R.string.wardrobe_model_slim_desc),
                                                color = NuxColors.GrayNeutral,
                                                fontSize = 8.sp
                                            )
                                        }
                                    }
                                }

                                    // Reset Skin Button
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                currentSkinFile = null
                                                selectedStoreSkinId = null
                                                selectedModel = "classic"
                                                playerSkin.resetSkin()
                                                playerSkin.loadCape(currentCapeFile)
                                                statusMessage = context.getString(R.string.wardrobe_reset_skin_status)
                                            }
                                            .padding(vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.wardrobe_reset_skin_btn),
                                            color = NuxColors.GrayNeutral,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))

                                    // Real-time Global + Vietnam Recommended Skin Store
                                    SkinStoreSection(
                                        selectedSkinId = selectedStoreSkinId,
                                        isApplying = isProcessing,
                                        onSelectSkin = { skinItem ->
                                            scope.launch {
                                                isProcessing = true
                                                statusMessage = context.getString(R.string.skin_store_applying)
                                                com.aistudio.novacraft.launcher.core.store.SkinStoreService
                                                    .downloadSkinToAccount(context, account.id, skinItem)
                                                    .fold(
                                                        onSuccess = { (file, model) ->
                                                            selectedStoreSkinId = skinItem.id
                                                            currentSkinFile = file
                                                            selectedModel = model
                                                            isSkinFileChanged = true
                                                            playerSkin.loadAccount(
                                                                account,
                                                                customSkinFile = file,
                                                                customCapeFile = currentCapeFile
                                                            )
                                                            playerSkin.loadSkin(file, model)
                                                            val modelLabel = if (model == "slim") {
                                                                context.getString(R.string.wardrobe_model_slim)
                                                            } else {
                                                                context.getString(R.string.wardrobe_model_classic)
                                                            }
                                                            statusMessage = context.getString(
                                                                R.string.skin_store_apply_preview,
                                                                skinItem.name,
                                                                modelLabel
                                                            )
                                                        },
                                                        onFailure = { err ->
                                                            val msg = context.getString(R.string.skin_store_apply_failed)
                                                            statusMessage = err.message ?: msg
                                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                        }
                                                    )
                                                isProcessing = false
                                            }
                                        },
                                        onApplyCustomSkinBitmap = { skinItem, bmp ->
                                            scope.launch {
                                                isProcessing = true
                                                statusMessage = context.getString(R.string.skin_store_applying)
                                                com.aistudio.novacraft.launcher.core.account.SkinPaletteEngine
                                                    .saveSkinToAccountFile(context, account.id, bmp, skinItem.isSlim)
                                                    .fold(
                                                        onSuccess = { (file, model) ->
                                                            selectedStoreSkinId = skinItem.id
                                                            currentSkinFile = file
                                                            selectedModel = model
                                                            isSkinFileChanged = true
                                                            playerSkin.loadAccount(
                                                                account,
                                                                customSkinFile = file,
                                                                customCapeFile = currentCapeFile
                                                            )
                                                            playerSkin.loadSkin(file, model)
                                                            statusMessage = context.getString(R.string.skin_palette_saved_account)
                                                            Toast.makeText(
                                                                context,
                                                                context.getString(R.string.skin_palette_saved_account),
                                                                Toast.LENGTH_SHORT
                                                            ).show()
                                                        },
                                                        onFailure = { err ->
                                                            val msg = context.getString(R.string.skin_store_apply_failed)
                                                            statusMessage = err.message ?: msg
                                                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                                        }
                                                    )
                                                isProcessing = false
                                            }
                                        }
                                    )
                                }
                            }
                        } else {
                            // TAB CONTENT: CAPE
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                if (isMicrosoft) {
                                    // KHUSUS AKUN MICROSOFT: Hanya tampilkan jubah resmi milik pengguna di minecraft.net
                                    Text(
                                        text = stringResource(R.string.wardrobe_mc_official_capes),
                                        color = NuxColors.GrayNeutral,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    if (isLoadingMicrosoftCapes) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 12.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            AmberSpinner(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp,
                                                color = NuxColors.PurpleDark
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = stringResource(R.string.wardrobe_loading_mc_capes),
                                                color = NuxColors.GrayNeutral,
                                                fontSize = 9.5.sp
                                            )
                                        }
                                    } else if (microsoftCapes.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(NuxColors.SurfaceInput, RoundedCornerShape(8.dp))
                                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(8.dp))
                                                .padding(10.dp)
                                        ) {
                                            Text(
                                                text = stringResource(R.string.wardrobe_no_mc_capes),
                                                color = NuxColors.GrayNeutral,
                                                fontSize = 9.sp
                                            )
                                        }
                                    } else {
                                        // Opsi Lepas Cape (Tanpa Jubah)
                                        val isNoCapeSelected = selectedMicrosoftCapeId == null
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(
                                                    if (isNoCapeSelected) Color(0xFFA855F7).copy(alpha = 0.18f) else NuxColors.SurfaceInput,
                                                    RoundedCornerShape(7.dp)
                                                )
                                                .border(
                                                    1.dp,
                                                    if (isNoCapeSelected) Color(0xFFA855F7) else NuxColors.CardBorder,
                                                    RoundedCornerShape(7.dp)
                                                )
                                                .clickable {
                                                    selectedMicrosoftCapeId = null
                                                    isCapeChanged = true
                                                    playerSkin.loadCapeUrl(null)
                                                    statusMessage = context.getString(R.string.wardrobe_cape_removed_preview)
                                                }
                                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.wardrobe_no_cape_unequip),
                                                    color = if (isNoCapeSelected) NuxColors.PurpleDark else NuxColors.DarkGray,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (isNoCapeSelected) {
                                                    Text(stringResource(R.string.common_selected), color = NuxColors.PurpleDark, fontSize = 8.sp, fontWeight = FontWeight.Black)
                                                }
                                            }
                                        }

                                        // Daftar Jubah Resmi Milik User dari minecraft.net
                                        microsoftCapes.forEach { cape ->
                                            val isSelected = selectedMicrosoftCapeId == cape.id
                                            val isMojangActive = cape.state.equals("ACTIVE", ignoreCase = true)

                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (isSelected) Color(0xFFA855F7).copy(alpha = 0.18f) else NuxColors.SurfaceInput,
                                                        RoundedCornerShape(7.dp)
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (isSelected) Color(0xFFA855F7) else NuxColors.CardBorder,
                                                        RoundedCornerShape(7.dp)
                                                    )
                                                    .clickable {
                                                        selectedMicrosoftCapeId = cape.id
                                                        isCapeChanged = true
                                                        playerSkin.loadCapeUrl(cape.url)
                                                        val capeAlias = cape.alias ?: context.getString(R.string.wardrobe_mojang_default)
                                                        statusMessage = context.getString(R.string.wardrobe_cape_selected_preview, capeAlias)
                                                    }
                                                    .padding(horizontal = 9.dp, vertical = 6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .background(Color(0xFFA855F7), CircleShape)
                                                        )
                                                        Text(
                                                            text = MicrosoftWardrobeService.getCapeDisplayName(cape.alias),
                                                            color = if (isSelected) NuxColors.PurpleDark else NuxColors.DarkGray,
                                                            fontSize = 9.5.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }

                                                    if (isMojangActive) {
                                                        Box(
                                                            modifier = Modifier
                                                                .background(NuxColors.YellowPale, RoundedCornerShape(4.dp))
                                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                                        ) {
                                                            Text(
                                                                text = stringResource(R.string.wardrobe_active_on_mojang),
                                                                color = NuxColors.SageGreen,
                                                                fontSize = 7.5.sp,
                                                                fontWeight = FontWeight.Black
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else if (isElyBy) {
                                    // PANDUAN AKUN ELY.BY
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color(0xFF8E24AA).copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                                            .border(1.dp, Color(0xFF8E24AA).copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                            .padding(10.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = stringResource(R.string.wardrobe_ely_title),
                                                color = NuxColors.PurpleDark,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp
                                            )
                                            Text(
                                                text = stringResource(R.string.wardrobe_ely_cape_body),
                                                color = NuxColors.DarkGray,
                                                fontSize = 8.5.sp,
                                                lineHeight = 12.sp
                                            )
                                            NuxButton(
                                                onClick = {
                                                    try {
                                                        val intent = android.content.Intent(
                                                            android.content.Intent.ACTION_VIEW,
                                                            Uri.parse(
                                                                com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.url(
                                                                    com.aistudio.novacraft.launcher.core.utils.RustGatewayRegistry.GW_ELY_ACCOUNT_BASE
                                                                )
                                                            )
                                                        )
                                                        intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                                        context.startActivity(intent)
                                                    } catch (_: Exception) {}
                                                },
                                                backgroundColor = Color(0xFF8E24AA),
                                                contentColor = NuxColors.DarkGray,
                                                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 36.dp)
                                            ) {
                                                Text(stringResource(R.string.wardrobe_ely_open_site), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                            }
                                        }
                                    }
                                } else {
                                    // KHUSUS AKUN OFFLINE: Upload custom cape atau pilih preset
                                    NuxButton(
                                        onClick = { launchCapePicker() },
                                        backgroundColor = Color(0xFFA855F7).copy(alpha = 0.15f),
                                        contentColor = NuxColors.PurpleDark,
                                        cornerRadius = NuxSizes.CornerRadiusSmall,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 38.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.UploadFile,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.wardrobe_pick_cape_png),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 11.sp
                                        )
                                    }

                                    Text(
                                        text = stringResource(R.string.wardrobe_preset_capes_label),
                                        color = NuxColors.GrayNeutral,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )

                                    // Preset Capes Grid
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        SkinUtils.PRESET_CAPES.chunked(2).forEach { pair ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                pair.forEach { preset ->
                                                    val isPresetSelected = selectedPresetCapeId == preset.id || (preset.id == "none" && currentCapeFile == null)
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .background(
                                                                if (isPresetSelected) Color(preset.badgeColor).copy(alpha = 0.18f) else NuxColors.SurfaceInput,
                                                                RoundedCornerShape(7.dp)
                                                            )
                                                            .border(
                                                                1.dp,
                                                                if (isPresetSelected) Color(preset.badgeColor) else NuxColors.CardBorder,
                                                                RoundedCornerShape(7.dp)
                                                            )
                                                            .clickable {
                                                                selectedPresetCapeId = preset.id
                                                                scope.launch {
                                                                    val generatedCape = SkinUtils.applyPresetCape(context, account.id, preset.id)
                                                                    currentCapeFile = generatedCape
                                                                    playerSkin.loadCape(generatedCape)
                                                                    statusMessage = if (preset.id == "none") {
                                                                        context.getString(R.string.wardrobe_cape_removed_preview)
                                                                    } else {
                                                                        context.getString(R.string.wardrobe_preset_selected_preview, preset.name)
                                                                    }
                                                                }
                                                            }
                                                            .padding(horizontal = 7.dp, vertical = 5.dp)
                                                    ) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(7.dp)
                                                                    .background(Color(preset.badgeColor), CircleShape)
                                                            )
                                                            Text(
                                                                text = preset.name,
                                                                color = if (isPresetSelected) Color(preset.badgeColor) else NuxColors.DarkGray,
                                                                fontSize = 9.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                                if (pair.size == 1) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    // Bottom Action Bar (PINNED & ALWAYS VISIBLE)
                    Column(modifier = Modifier.fillMaxWidth()) {
                        statusMessage?.let { msg ->
                            Text(
                                text = msg,
                                color = NuxColors.SageGreen,
                                fontSize = 9.sp,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            NuxButton(
                                onClick = onDismissRequest,
                                backgroundColor = NuxColors.SurfaceElevated,
                                borderColor = NuxColors.DarkGray.copy(alpha = 0.40f),
                                contentColor = NuxColors.DarkGray,
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 38.dp)
                            ) {
                                Text(stringResource(R.string.common_cancel_upper), color = NuxColors.DarkGray, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }

                            if (isElyBy) {
                                NuxButton(
                                    onClick = onDismissRequest,
                                    backgroundColor = Color(0xFF8E24AA),
                                    contentColor = NuxColors.DarkGray,
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .defaultMinSize(minHeight = 38.dp)
                                ) {
                                    Text(stringResource(R.string.common_understood), fontWeight = FontWeight.Black, fontSize = 11.sp)
                                }
                            } else {
                                NuxButton(
                                    onClick = {
                                        if (isMicrosoft) {
                                            scope.launch {
                                                isProcessing = true
                                                statusMessage = context.getString(R.string.wardrobe_syncing_mojang)
                                                var errorMsg: String? = null

                                                val skinToUpload = currentSkinFile
                                                if (isSkinFileChanged && skinToUpload != null) {
                                                    val res = MicrosoftWardrobeService.uploadSkin(context, activeAccount, skinToUpload, selectedModel == "slim")
                                                    if (res.isFailure) {
                                                        errorMsg = res.exceptionOrNull()?.message
                                                    } else {
                                                        activeAccount = res.getOrThrow()
                                                    }
                                                }

                                                if (isCapeChanged) {
                                                    val res = MicrosoftWardrobeService.changeCape(context, activeAccount, selectedMicrosoftCapeId)
                                                    if (res.isFailure) {
                                                        val capeErr = res.exceptionOrNull()?.message
                                                        errorMsg = if (errorMsg != null) "$errorMsg | $capeErr" else capeErr
                                                    } else {
                                                        activeAccount = res.getOrThrow()
                                                        SkinUtils.rememberMojangCape(
                                                            activeAccount.id,
                                                            microsoftCapes.firstOrNull { it.id == selectedMicrosoftCapeId }
                                                                ?.takeIf { it.id != "mojang_active_cape" }
                                                                ?.url
                                                        )
                                                    }
                                                }

                                                isProcessing = false
                                                if (errorMsg != null) {
                                                    Toast.makeText(context, context.getString(R.string.wardrobe_mojang_update_failed, errorMsg), Toast.LENGTH_LONG).show()
                                                    statusMessage = context.getString(R.string.addon_error_prefix, errorMsg)
                                                } else {
                                                    persistAccountChanges(currentSkinFile, currentCapeFile, selectedModel)
                                                    Toast.makeText(context, context.getString(R.string.wardrobe_mojang_update_success), Toast.LENGTH_SHORT).show()
                                                    onDismissRequest()
                                                }
                                            }
                                        } else {
                                            persistAccountChanges(currentSkinFile, currentCapeFile, selectedModel)
                                            Toast.makeText(context, context.getString(R.string.wardrobe_saved_local), Toast.LENGTH_SHORT).show()
                                            onDismissRequest()
                                        }
                                    },
                                    backgroundColor = NuxColors.ForestGreen,
                                    contentColor = NuxColors.DarkGray,
                                    enabled = !isProcessing,
                                    modifier = Modifier
                                        .weight(1.5f)
                                        .defaultMinSize(minHeight = 38.dp)
                                ) {
                                    if (isProcessing) {
                                        AmberSpinner(modifier = Modifier.size(13.dp), color = NuxColors.Ink, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(5.dp))
                                    } else {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                    }
                                    Text(
                                        text = if (isMicrosoft) stringResource(R.string.wardrobe_save_mojang) else stringResource(R.string.wardrobe_save_changes),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.4.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (maxWidth < 560.dp) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        viewerPane(
                            Modifier
                                .fillMaxWidth()
                                .weight(0.42f)
                        )
                        controlsPane(
                            Modifier
                                .fillMaxWidth()
                                .weight(0.58f)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        viewerPane(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        controlsPane(
                            Modifier
                                .weight(1.3f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

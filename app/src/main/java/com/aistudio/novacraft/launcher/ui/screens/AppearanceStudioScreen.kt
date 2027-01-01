package com.aistudio.novacraft.launcher.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aistudio.novacraft.launcher.MainActivity
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.AccountManager
import com.aistudio.novacraft.launcher.core.store.CapeStoreItem
import com.aistudio.novacraft.launcher.core.store.CapeStoreService
import com.aistudio.novacraft.launcher.core.account.MicrosoftCape
import com.aistudio.novacraft.launcher.core.account.MicrosoftProfileResponse
import com.aistudio.novacraft.launcher.core.account.MicrosoftWardrobeService
import com.aistudio.novacraft.launcher.core.account.SkinLayerTarget
import com.aistudio.novacraft.launcher.core.account.SkinLayerTint
import com.aistudio.novacraft.launcher.core.account.SkinPaletteConfig
import com.aistudio.novacraft.launcher.core.account.SkinPaletteEngine
import com.aistudio.novacraft.launcher.core.account.SkinUtils
import com.aistudio.novacraft.launcher.core.store.ProviderCategory
import com.aistudio.novacraft.launcher.core.store.SkinStoreItem
import com.aistudio.novacraft.launcher.core.store.SkinStoreService
import com.aistudio.novacraft.launcher.core.store.UnifiedProviderRegistry
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.dialogs.InAppPortalTab
import com.aistudio.novacraft.launcher.ui.dialogs.InAppWebPortalDialog
import com.aistudio.novacraft.launcher.ui.dialogs.InteractiveSkin3DCanvas
import com.aistudio.novacraft.launcher.ui.dialogs.ProviderSyncDialog
import com.aistudio.novacraft.launcher.ui.dialogs.SkinAnim3D
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.amberGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class StudioControlTab {
    UPLOAD,
    PROFILES,
    PALETTE
}

@Composable
fun AppearanceStudioScreen(
    onNavigateBack: () -> Unit,
    onOpenSkinViewer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val accounts by AccountManager.accounts.collectAsStateWithLifecycle()
    val currentAccount by AccountManager.currentAccount.collectAsStateWithLifecycle()
    val liveProviders by UnifiedProviderRegistry.providers.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        UnifiedProviderRegistry.ensureLoaded(context)
    }

    var activeTab by remember { mutableStateOf(StudioControlTab.UPLOAD) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var isBusy by remember { mutableStateOf(false) }

    // 3D Stage State
    var autoRotate by remember { mutableStateOf(true) }
    var spinSpeed by remember { mutableFloatStateOf(1.0f) }
    var spinDirection by remember { mutableIntStateOf(1) }
    var anim3D by remember { mutableStateOf(SkinAnim3D.HERO) }
    var showCape3D by remember { mutableStateOf(true) }
    var previewSlimOverride by remember(currentAccount?.id) {
        mutableStateOf(currentAccount?.safeSkinModel.equals("slim", ignoreCase = true))
    }

    // Optional transient preview override (from Global API lookup)
    var previewSkinOverride by remember { mutableStateOf<Bitmap?>(null) }
    var previewCapeOverride by remember { mutableStateOf<Bitmap?>(null) }
    var previewLabel by remember { mutableStateOf<String?>(null) }

    // Palette State
    var paletteConfig by remember(currentAccount?.id, previewSkinOverride) { mutableStateOf(SkinPaletteConfig()) }
    var activePaletteLayer by remember { mutableStateOf(SkinLayerTarget.ALL) }

    // Global Profile API Search State
    var lookupQuery by remember { mutableStateOf("") }
    var lookupSearching by remember { mutableStateOf(false) }
    var lookupAttempted by remember { mutableStateOf(false) }
    var foundSkins by remember { mutableStateOf<List<SkinStoreItem>>(emptyList()) }
    var foundCapes by remember { mutableStateOf<List<CapeStoreItem>>(emptyList()) }

    // Live Online Capes Catalog (MineSkin v2 / Global APIs)
    var liveCapes by remember { mutableStateOf<List<CapeStoreItem>>(emptyList()) }
    var liveCapesLoading by remember { mutableStateOf(false) }
    var liveCapesNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(liveCapesNonce) {
        liveCapesLoading = true
        liveCapes = CapeStoreService.fetchLiveCapeCatalog().getOrDefault(emptyList())
        liveCapesLoading = false
    }

    // Microsoft Cloud Profile State
    var mojangProfile by remember(currentAccount?.id) { mutableStateOf<MicrosoftProfileResponse?>(null) }
    var mojangLoading by remember { mutableStateOf(false) }

    // Dialogs
    var showProviderSync by remember { mutableStateOf(false) }
    var activePortalTab by remember { mutableStateOf<InAppPortalTab?>(null) }

    BackHandler {
        when {
            activePortalTab != null -> activePortalTab = null
            showProviderSync -> showProviderSync = false
            else -> onNavigateBack()
        }
    }

    val isMicrosoft = currentAccount?.safeAccountType == "microsoft"

    val defaultSteveBitmap by produceState<Bitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("steve.png").use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }

    val localSkinBitmap by produceState<Bitmap?>(
        initialValue = null,
        currentAccount?.id,
        currentAccount?.customSkinPath,
        refreshTick
    ) {
        value = withContext(Dispatchers.IO) {
            val acc = currentAccount ?: return@withContext null
            val f = SkinUtils.resolveSkinFile(context, acc) ?: return@withContext null
            if (!f.exists() || f.length() <= 0L) return@withContext null
            runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
        }
    }

    val localCapeBitmap by produceState<Bitmap?>(
        initialValue = null,
        currentAccount?.id,
        currentAccount?.customCapePath,
        refreshTick
    ) {
        value = withContext(Dispatchers.IO) {
            val acc = currentAccount ?: return@withContext null
            val f = SkinUtils.resolveCapeFile(context, acc) ?: return@withContext null
            if (!f.exists() || f.length() <= 0L) return@withContext null
            runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
        }
    }

    val baseSkinBitmap = remember(previewSkinOverride, localSkinBitmap, defaultSteveBitmap) {
        previewSkinOverride?.takeIf { !it.isRecycled }
            ?: localSkinBitmap?.takeIf { !it.isRecycled }
            ?: defaultSteveBitmap?.takeIf { !it.isRecycled }
    }

    val effectiveSkinBitmap by produceState<Bitmap?>(
        initialValue = baseSkinBitmap,
        baseSkinBitmap,
        paletteConfig,
        previewSlimOverride
    ) {
        val src = baseSkinBitmap
        if (src == null || src.isRecycled || !paletteConfig.hasEdits) {
            value = src
        } else {
            value = withContext(Dispatchers.Default) {
                runCatching { SkinPaletteEngine.applyPalette(src, paletteConfig, previewSlimOverride) }
                    .getOrDefault(src)
            }
        }
    }

    val effectiveCapeBitmap = remember(previewCapeOverride, localCapeBitmap) {
        previewCapeOverride?.takeIf { !it.isRecycled }
            ?: localCapeBitmap?.takeIf { !it.isRecycled }
    }

    // Load Microsoft Cloud capes automatically when viewing Microsoft account
    val syncMojangProfile: () -> Unit = {
        val acc = currentAccount
        if (acc != null && acc.safeAccountType == "microsoft" && !mojangLoading) {
            scope.launch {
                mojangLoading = true
                MicrosoftWardrobeService.getProfile(context, acc).fold(
                    onSuccess = { (_, prof) -> mojangProfile = prof },
                    onFailure = { err ->
                        Toast.makeText(context, err.message ?: "Profile sync failed", Toast.LENGTH_SHORT).show()
                    }
                )
                mojangLoading = false
            }
        }
    }

    LaunchedEffect(currentAccount?.id) {
        val acc = currentAccount
        if (acc != null && acc.safeAccountType == "microsoft") {
            syncMojangProfile()
        }
    }

    // Safe SAF pickers via MainActivity (avoids ActivityResultRegistryOwner crashes)
    val launchImportSkin: () -> Unit = {
        val acc = currentAccount
        if (acc == null) {
            Toast.makeText(context, context.getString(R.string.appearance_studio_no_account), Toast.LENGTH_SHORT).show()
        } else {
            MainActivity.launchOpenDocument(context, arrayOf("image/png")) { uri ->
                if (uri != null) {
                    scope.launch {
                        isBusy = true
                        SkinUtils.importSkinFromUri(context, acc.id, uri).fold(
                            onSuccess = { file ->
                                val slim = SkinUtils.isSlimModel(file)
                                val updated = acc.copy(
                                    customSkinPath = file.absolutePath,
                                    skinModel = if (slim) "slim" else "classic"
                                )
                                AccountManager.updateAccount(context, updated)
                                previewSlimOverride = slim
                                previewSkinOverride = null
                                previewLabel = null
                                paletteConfig = SkinPaletteConfig()
                                SkinUtils.invalidateHeadCache(acc.id)
                                refreshTick++
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.appearance_studio_applied_skin, acc.username),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onFailure = { err ->
                                Toast.makeText(context, err.message ?: "Invalid skin PNG", Toast.LENGTH_SHORT).show()
                            }
                        )
                        isBusy = false
                    }
                }
            }
        }
    }

    val launchImportCape: () -> Unit = {
        val acc = currentAccount
        if (acc == null) {
            Toast.makeText(context, context.getString(R.string.appearance_studio_no_account), Toast.LENGTH_SHORT).show()
        } else {
            MainActivity.launchOpenDocument(context, arrayOf("image/png")) { uri ->
                if (uri != null) {
                    scope.launch {
                        isBusy = true
                        SkinUtils.importCapeFromUri(context, acc.id, uri).fold(
                            onSuccess = { file ->
                                AccountManager.updateAccount(context, acc.copy(customCapePath = file.absolutePath))
                                previewCapeOverride = null
                                showCape3D = true
                                refreshTick++
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.appearance_studio_applied_cape, acc.username),
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onFailure = { err ->
                                Toast.makeText(context, err.message ?: "Invalid cape PNG", Toast.LENGTH_SHORT).show()
                            }
                        )
                        isBusy = false
                    }
                }
            }
        }
    }

    val launchExportPng: () -> Unit = {
        val bmp = effectiveSkinBitmap
        if (bmp != null && !bmp.isRecycled) {
            val safeName = (currentAccount?.username ?: "novacraft")
                .replace(Regex("[^A-Za-z0-9_-]"), "_")
                .ifBlank { "skin" }
            MainActivity.launchCreateDocument(context, "image/png", "${safeName}_skin.png") { uri ->
                if (uri != null) {
                    scope.launch {
                        SkinPaletteEngine.exportSkinPngToUri(context, bmp, uri).fold(
                            onSuccess = {
                                Toast.makeText(context, context.getString(R.string.appearance_studio_exported), Toast.LENGTH_SHORT).show()
                            },
                            onFailure = { err ->
                                Toast.makeText(context, err.message ?: "Export failed", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }
        }
    }

    val uploadToMojangCloud: () -> Unit = {
        val acc = currentAccount
        val bmp = effectiveSkinBitmap
        if (acc == null || acc.safeAccountType != "microsoft") {
            Toast.makeText(context, context.getString(R.string.appearance_studio_mojang_hint), Toast.LENGTH_SHORT).show()
        } else if (bmp != null && !bmp.isRecycled) {
            scope.launch {
                isBusy = true
                // Save current effective skin (including any live palette edits) before uploading
                val saveRes = SkinPaletteEngine.saveSkinToAccountFile(context, acc.id, bmp, previewSlimOverride)
                val targetFile = saveRes.getOrNull()?.first ?: SkinUtils.resolveSkinFile(context, acc)
                if (targetFile != null && targetFile.exists()) {
                    MicrosoftWardrobeService.uploadSkin(context, acc, targetFile, previewSlimOverride).fold(
                        onSuccess = { updatedAcc ->
                            AccountManager.updateAccount(
                                context,
                                updatedAcc.copy(
                                    customSkinPath = targetFile.absolutePath,
                                    skinModel = if (previewSlimOverride) "slim" else "classic"
                                )
                            )
                            SkinUtils.invalidateHeadCache(acc.id)
                            previewSkinOverride = null
                            paletteConfig = SkinPaletteConfig()
                            refreshTick++
                            Toast.makeText(
                                context,
                                context.getString(R.string.appearance_studio_mojang_uploaded),
                                Toast.LENGTH_SHORT
                            ).show()
                        },
                        onFailure = { err ->
                            Toast.makeText(context, err.message ?: "Mojang upload failed", Toast.LENGTH_SHORT).show()
                        }
                    )
                } else {
                    Toast.makeText(context, "Save or import a skin PNG first", Toast.LENGTH_SHORT).show()
                }
                isBusy = false
            }
        }
    }

    val runGlobalLookup: () -> Unit = {
        val name = lookupQuery.trim().replace(Regex("[^A-Za-z0-9_]"), "")
        if (name.length >= 2 && !lookupSearching) {
            scope.launch {
                lookupSearching = true
                lookupAttempted = true
                coroutineScope {
                    val skinJob = async {
                        SkinStoreService.lookupPlayerAllProviders(name)
                    }
                    val capeJob = async {
                        CapeStoreService.lookupPlayerCapes(name).getOrDefault(emptyList())
                    }
                    foundSkins = skinJob.await().distinctBy { it.skinTextureUrl }
                    foundCapes = capeJob.await()
                }
                lookupSearching = false
            }
        }
    }

    val portalTabs = remember(liveProviders) {
        val skinTabs = SkinStoreService.allConnectedPortals().map {
            InAppPortalTab(it.id, it.name, it.url, it.badge)
        }
        val capeTabs = CapeStoreService.allConnectedPortals().map {
            InAppPortalTab(it.id, it.name, it.url, it.badge)
        }
        (skinTabs + capeTabs).distinctBy { it.url.lowercase() }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("appearance_studio_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top Header Bar
        val headerShape = RoundedCornerShape(13.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .amberGlass(headerShape)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("appearance_studio_back_btn")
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
                    text = stringResource(R.string.appearance_studio_title),
                    color = AmberUi.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.appearance_studio_subtitle),
                    color = AmberUi.TextDim,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isBusy) {
                AmberSpinner(modifier = Modifier.size(16.dp), color = AmberUi.AccentSoft, strokeWidth = 2.dp)
            }

            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(NuxColors.SkyBlueDark.copy(alpha = 0.22f))
                    .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .clickable { showProviderSync = true }
                    .padding(horizontal = 9.dp)
                    .testTag("appearance_studio_sync_apis_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudSync,
                    contentDescription = stringResource(R.string.provider_sync_btn),
                    tint = NuxColors.SkyBlueDark,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.provider_sync_btn),
                    color = AmberUi.Text,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            if (onOpenSkinViewer != null) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(NuxColors.ForestGreen.copy(alpha = 0.22f))
                        .border(1.dp, NuxColors.ForestGreen.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                        .clickable(onClick = onOpenSkinViewer)
                        .padding(horizontal = 9.dp)
                        .testTag("appearance_studio_open_viewer_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ViewInAr,
                        contentDescription = stringResource(R.string.skin_viewer_title),
                        tint = NuxColors.SageGreen,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.skin_viewer_open_btn),
                        color = AmberUi.Text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Responsive Stage + Control Workspace
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val wide = maxWidth >= 680.dp

            val previewStage: @Composable (Modifier) -> Unit = { mod ->
                val stageShape = RoundedCornerShape(14.dp)
                Column(
                    modifier = mod
                        .clip(stageShape)
                        .amberGlass(stageShape)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Resolution & Account Type badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val bmp = effectiveSkinBitmap
                        if (bmp != null && !bmp.isRecycled) {
                            val isHd = bmp.width > 64 || bmp.height > 64
                            StudioMiniBadge(
                                text = stringResource(
                                    if (isHd) R.string.appearance_studio_hd_badge else R.string.appearance_studio_std_badge,
                                    bmp.width,
                                    bmp.height
                                ),
                                color = if (isHd) Color(0xFFF59E0B) else NuxColors.ForestGreen
                            )
                        }
                        StudioMiniBadge(
                            text = if (previewSlimOverride) "SLIM" else "CLASSIC",
                            color = NuxColors.SkyBlueDark
                        )
                        if (previewLabel != null) {
                            StudioMiniBadge(text = previewLabel.orEmpty(), color = Color(0xFFA855F7))
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (previewSkinOverride != null || previewCapeOverride != null) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(26.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(AmberUi.Surface)
                                    .border(1.dp, AmberUi.Border, RoundedCornerShape(6.dp))
                                    .clickable {
                                        previewSkinOverride = null
                                        previewCapeOverride = null
                                        previewLabel = null
                                        paletteConfig = SkinPaletteConfig()
                                    }
                                    .padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = AmberUi.TextDim, modifier = Modifier.size(12.dp))
                                Text(text = stringResource(R.string.store_live_badge), color = AmberUi.TextDim, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Interactive 3D Preview Canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (wide) Modifier.weight(1f) else Modifier.height(250.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0E131B))
                            .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                    ) {
                        InteractiveSkin3DCanvas(
                            skinBitmap = effectiveSkinBitmap,
                            isSlim = previewSlimOverride,
                            capeBitmap = effectiveCapeBitmap,
                            showCape = showCape3D && effectiveCapeBitmap != null,
                            onShowCapeToggle = { showCape3D = !showCape3D },
                            animation = anim3D,
                            autoRotate = autoRotate,
                            spinSpeed = spinSpeed,
                            spinDirection = spinDirection,
                            onAutoRotateToggle = { autoRotate = !autoRotate },
                            onSpinSpeedChange = { spinSpeed = it },
                            onSpinDirectionToggle = { spinDirection = -spinDirection },
                            onAnimationChange = { anim3D = it },
                            showControls = true,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Quick stage action buttons
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StudioActionChip(
                            icon = Icons.Outlined.FileUpload,
                            label = stringResource(R.string.appearance_studio_upload_skin_local),
                            accent = NuxColors.ForestGreen,
                            enabled = !isBusy,
                            onClick = launchImportSkin,
                            modifier = Modifier.testTag("studio_import_skin_btn")
                        )
                        StudioActionChip(
                            icon = Icons.Outlined.Checkroom,
                            label = stringResource(R.string.appearance_studio_upload_cape_local),
                            accent = Color(0xFFA855F7),
                            enabled = !isBusy,
                            onClick = launchImportCape,
                            modifier = Modifier.testTag("studio_import_cape_btn")
                        )
                        StudioActionChip(
                            icon = Icons.Outlined.Download,
                            label = stringResource(R.string.appearance_studio_export_png),
                            accent = NuxColors.SkyBlueDark,
                            enabled = effectiveSkinBitmap != null,
                            onClick = launchExportPng,
                            modifier = Modifier.testTag("studio_export_png_btn")
                        )
                        if (isMicrosoft) {
                            StudioActionChip(
                                icon = Icons.Outlined.CloudUpload,
                                label = stringResource(R.string.appearance_studio_upload_mojang),
                                accent = Color(0xFF10B981),
                                enabled = !isBusy && effectiveSkinBitmap != null,
                                onClick = uploadToMojangCloud,
                                modifier = Modifier.testTag("studio_upload_mojang_btn")
                            )
                        }
                    }
                }
            }

            val controlPanel: @Composable (Modifier) -> Unit = { mod ->
                val panelShape = RoundedCornerShape(14.dp)
                Column(
                    modifier = mod
                        .clip(panelShape)
                        .amberGlass(panelShape)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Compact segmented tab switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            Triple(StudioControlTab.UPLOAD, R.string.appearance_studio_tab_upload, Icons.Outlined.CloudUpload),
                            Triple(StudioControlTab.PROFILES, R.string.appearance_studio_tab_profiles, Icons.Outlined.Public),
                            Triple(StudioControlTab.PALETTE, R.string.appearance_studio_tab_palette, Icons.Outlined.Palette)
                        ).forEach { (tab, labelRes, icon) ->
                            val selected = activeTab == tab
                            val accent = when (tab) {
                                StudioControlTab.UPLOAD -> NuxColors.ForestGreen
                                StudioControlTab.PROFILES -> NuxColors.SkyBlueDark
                                StudioControlTab.PALETTE -> Color(0xFFA855F7)
                            }
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) accent.copy(alpha = 0.24f) else AmberUi.Surface)
                                    .border(1.dp, if (selected) accent else AmberUi.Border, RoundedCornerShape(9.dp))
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 6.dp)
                                    .testTag("studio_tab_${tab.name.lowercase()}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) Color.White else AmberUi.TextDim, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = stringResource(labelRes),
                                    color = if (selected) AmberUi.Text else AmberUi.TextDim,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (wide) Modifier.weight(1f) else Modifier)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        when (activeTab) {
                            StudioControlTab.UPLOAD -> {
                                // Active Account Selector
                                Text(
                                    text = stringResource(R.string.appearance_studio_account_label),
                                    color = AmberUi.TextDim,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (accounts.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.appearance_studio_no_account),
                                        color = AmberUi.TextDim,
                                        fontSize = 11.sp
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        accounts.forEach { acc ->
                                            val sel = acc.id == currentAccount?.id
                                            val typeBadge = when (acc.safeAccountType) {
                                                "microsoft" -> "MS"
                                                "elyby" -> "ELY"
                                                else -> "OFF"
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .height(34.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(if (sel) NuxColors.ForestGreen.copy(alpha = 0.24f) else AmberUi.Surface)
                                                    .border(1.dp, if (sel) NuxColors.ForestGreen else AmberUi.Border, RoundedCornerShape(8.dp))
                                                    .clickable { AccountManager.selectAccount(context, acc) }
                                                    .padding(horizontal = 9.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                StudioMiniBadge(text = typeBadge, color = if (acc.safeAccountType == "microsoft") Color(0xFF10B981) else NuxColors.SkyBlueDark)
                                                Text(
                                                    text = acc.username,
                                                    color = AmberUi.Text,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }

                                // Model Variant Toggle (Classic / Slim)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(
                                        false to R.string.appearance_studio_model_classic,
                                        true to R.string.appearance_studio_model_slim
                                    ).forEach { (slim, labelRes) ->
                                        val selected = previewSlimOverride == slim
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .height(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) NuxColors.SkyBlueDark.copy(alpha = 0.24f) else AmberUi.Surface)
                                                .border(1.dp, if (selected) NuxColors.SkyBlueDark else AmberUi.Border, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    previewSlimOverride = slim
                                                    val acc = currentAccount
                                                    if (acc != null) {
                                                        AccountManager.updateAccount(
                                                            context,
                                                            acc.copy(skinModel = if (slim) "slim" else "classic")
                                                        )
                                                    }
                                                }
                                                .padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(
                                                imageVector = if (selected) Icons.Outlined.Check else Icons.Outlined.Face,
                                                contentDescription = null,
                                                tint = if (selected) NuxColors.SkyBlueDark else AmberUi.TextDim,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = stringResource(labelRes),
                                                color = AmberUi.Text,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                // Reset Skin / Remove Cape actions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StudioActionChip(
                                        icon = Icons.Outlined.RestartAlt,
                                        label = stringResource(R.string.appearance_studio_reset_skin),
                                        accent = Color(0xFFF59E0B),
                                        enabled = currentAccount != null && !isBusy,
                                        onClick = {
                                            val acc = currentAccount ?: return@StudioActionChip
                                            scope.launch {
                                                isBusy = true
                                                withContext(Dispatchers.IO) {
                                                    SkinUtils.getSkinFileForAccount(context, acc.id).delete()
                                                    SkinUtils.invalidateHeadCache(acc.id)
                                                }
                                                if (acc.safeAccountType == "microsoft") {
                                                    MicrosoftWardrobeService.resetCloudSkin(context, acc)
                                                }
                                                AccountManager.updateAccount(context, acc.copy(customSkinPath = null))
                                                previewSkinOverride = null
                                                previewLabel = null
                                                paletteConfig = SkinPaletteConfig()
                                                refreshTick++
                                                Toast.makeText(
                                                    context,
                                                    context.getString(
                                                        if (acc.safeAccountType == "microsoft") R.string.appearance_studio_mojang_reset
                                                        else R.string.appearance_studio_reset_local_skin
                                                    ),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                                isBusy = false
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    StudioActionChip(
                                        icon = Icons.Outlined.DeleteOutline,
                                        label = stringResource(R.string.appearance_studio_remove_cape),
                                        accent = Color(0xFFEF4444),
                                        enabled = currentAccount != null && !isBusy,
                                        onClick = {
                                            val acc = currentAccount ?: return@StudioActionChip
                                            scope.launch {
                                                isBusy = true
                                                withContext(Dispatchers.IO) {
                                                    SkinUtils.getCapeFileForAccount(context, acc.id).delete()
                                                }
                                                AccountManager.updateAccount(context, acc.copy(customCapePath = null))
                                                previewCapeOverride = null
                                                refreshTick++
                                                Toast.makeText(context, context.getString(R.string.appearance_studio_removed_cape), Toast.LENGTH_SHORT).show()
                                                isBusy = false
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                // Official Microsoft Mojang Cloud Capes section
                                if (isMicrosoft) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF10B981).copy(alpha = 0.08f))
                                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                            .padding(9.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = stringResource(R.string.appearance_studio_mojang_cloud_title),
                                                color = Color(0xFF4ADE80),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black
                                            )
                                            StudioActionChip(
                                                icon = Icons.Outlined.Refresh,
                                                label = stringResource(R.string.appearance_studio_mojang_sync_btn),
                                                accent = Color(0xFF10B981),
                                                enabled = !mojangLoading,
                                                onClick = syncMojangProfile
                                            )
                                        }
                                        val capes: List<MicrosoftCape> = mojangProfile?.capes.orEmpty()
                                        if (mojangLoading) {
                                            AmberSpinner(modifier = Modifier.size(16.dp), color = Color(0xFF4ADE80), strokeWidth = 2.dp)
                                        } else if (capes.isEmpty()) {
                                            Text(
                                                text = stringResource(R.string.appearance_studio_mojang_hint),
                                                color = AmberUi.TextDim,
                                                fontSize = 10.sp
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                StudioActionChip(
                                                    icon = Icons.Outlined.Visibility,
                                                    label = stringResource(R.string.appearance_studio_mojang_hide_cape),
                                                    accent = AmberUi.TextDim,
                                                    enabled = !isBusy,
                                                    onClick = {
                                                        val acc = currentAccount ?: return@StudioActionChip
                                                        scope.launch {
                                                            isBusy = true
                                                            MicrosoftWardrobeService.changeCape(context, acc, null).fold(
                                                                onSuccess = {
                                                                    Toast.makeText(context, context.getString(R.string.appearance_studio_mojang_cape_updated), Toast.LENGTH_SHORT).show()
                                                                    syncMojangProfile()
                                                                },
                                                                onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
                                                            )
                                                            isBusy = false
                                                        }
                                                    }
                                                )
                                                capes.forEach { cape ->
                                                    val active = cape.state.equals("ACTIVE", ignoreCase = true)
                                                    StudioActionChip(
                                                        icon = if (active) Icons.Outlined.Check else Icons.Outlined.Checkroom,
                                                        label = MicrosoftWardrobeService.getCapeDisplayName(cape.alias),
                                                        accent = if (active) Color(0xFF10B981) else Color(0xFFA855F7),
                                                        enabled = !isBusy,
                                                        onClick = {
                                                            val acc = currentAccount ?: return@StudioActionChip
                                                            scope.launch {
                                                                isBusy = true
                                                                MicrosoftWardrobeService.changeCape(context, acc, cape.id).fold(
                                                                    onSuccess = {
                                                                        Toast.makeText(context, context.getString(R.string.appearance_studio_mojang_cape_updated), Toast.LENGTH_SHORT).show()
                                                                        syncMojangProfile()
                                                                    },
                                                                    onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
                                                                )
                                                                isBusy = false
                                                            }
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Quick Preset Capes
                                Text(
                                    text = stringResource(R.string.appearance_studio_preset_capes),
                                    color = AmberUi.TextDim,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CapeStoreService.presetItems(context).forEach { preset ->
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .height(32.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color(preset.previewColorHex).copy(alpha = 0.2f))
                                                .border(1.dp, Color(preset.previewColorHex).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                                .clickable(enabled = !isBusy) {
                                                    val acc = currentAccount ?: run {
                                                        Toast.makeText(context, context.getString(R.string.appearance_studio_no_account), Toast.LENGTH_SHORT).show()
                                                        return@clickable
                                                    }
                                                    scope.launch {
                                                        isBusy = true
                                                        CapeStoreService.applyCapeToAccount(context, acc.id, preset).fold(
                                                            onSuccess = { file ->
                                                                AccountManager.updateAccount(context, acc.copy(customCapePath = file.absolutePath))
                                                                previewCapeOverride = null
                                                                showCape3D = true
                                                                refreshTick++
                                                                Toast.makeText(
                                                                    context,
                                                                    context.getString(R.string.appearance_studio_applied_cape, acc.username),
                                                                    Toast.LENGTH_SHORT
                                                                ).show()
                                                            },
                                                            onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
                                                        )
                                                        isBusy = false
                                                    }
                                                }
                                                .padding(horizontal = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(preset.previewColorHex)))
                                            Text(text = preset.name, color = AmberUi.Text, fontSize = 10.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }

                                // Connected Web Portals (open inside InAppWebPortalDialog)
                                Text(
                                    text = stringResource(R.string.appearance_studio_portals_title),
                                    color = AmberUi.TextDim,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    portalTabs.forEach { tab ->
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(AmberUi.Surface)
                                                .border(1.dp, AmberUi.Border, RoundedCornerShape(7.dp))
                                                .clickable { activePortalTab = tab }
                                                .padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Outlined.OpenInBrowser, contentDescription = null, tint = NuxColors.SkyBlueDark, modifier = Modifier.size(12.dp))
                                            Text(text = tab.name, color = AmberUi.Text, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                        }
                                    }
                                }
                            }

                            StudioControlTab.PROFILES -> {
                                // Global Profile API Lookup Bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AmberUi.Surface)
                                        .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Outlined.Search, contentDescription = null, tint = AmberUi.TextDim, modifier = Modifier.size(16.dp))
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (lookupQuery.isBlank()) {
                                            Text(
                                                text = stringResource(R.string.appearance_studio_profile_search_hint),
                                                color = AmberUi.TextDim,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        BasicTextField(
                                            value = lookupQuery,
                                            onValueChange = { lookupQuery = it },
                                            singleLine = true,
                                            textStyle = TextStyle(color = AmberUi.Text, fontSize = 11.5.sp),
                                            cursorBrush = SolidColor(AmberUi.AccentSoft),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                            keyboardActions = KeyboardActions(onSearch = { runGlobalLookup() }),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("studio_profile_search_input")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(NuxColors.SkyBlueDark.copy(alpha = 0.28f))
                                            .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                                            .clickable(enabled = !lookupSearching && lookupQuery.trim().length >= 2) { runGlobalLookup() }
                                            .padding(horizontal = 10.dp)
                                            .testTag("studio_profile_lookup_btn"),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (lookupSearching) {
                                            AmberSpinner(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 2.dp)
                                        }
                                        Text(
                                            text = stringResource(R.string.appearance_studio_profile_lookup_btn),
                                            color = AmberUi.Text,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (!lookupAttempted) {
                                    Text(
                                        text = stringResource(R.string.appearance_studio_profile_empty),
                                        color = AmberUi.TextDim,
                                        fontSize = 11.sp
                                    )
                                } else if (!lookupSearching && foundSkins.isEmpty() && foundCapes.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.appearance_studio_profile_none, lookupQuery.trim()),
                                        color = AmberUi.TextDim,
                                        fontSize = 11.sp
                                    )
                                } else {
                                    if (foundSkins.isNotEmpty()) {
                                        Text(
                                            text = "${stringResource(R.string.appearance_studio_profile_skins)} (${foundSkins.size})",
                                            color = NuxColors.SageGreen,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        foundSkins.forEach { item ->
                                            val thumb by produceState<Bitmap?>(initialValue = null, item.id) {
                                                value = SkinStoreService.loadFullSkinBitmap(item)?.let {
                                                    runCatching { SkinUtils.extractHeadFromSkin(it, 64) }.getOrNull()
                                                }
                                            }
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AmberUi.Surface)
                                                    .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(36.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(Color(0xFF1E293B)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val bmp = thumb
                                                    if (bmp != null && !bmp.isRecycled) {
                                                        Image(
                                                            bitmap = bmp.asImageBitmap(),
                                                            contentDescription = item.name,
                                                            contentScale = ContentScale.Crop,
                                                            filterQuality = FilterQuality.None,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    } else {
                                                        Icon(Icons.Outlined.Face, contentDescription = null, tint = AmberUi.TextDim, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(text = item.name, color = AmberUi.Text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        StudioMiniBadge(text = item.providerName, color = NuxColors.SkyBlueDark)
                                                        StudioMiniBadge(text = if (item.isSlim) "SLIM" else "CLASSIC", color = NuxColors.ForestGreen)
                                                    }
                                                }
                                                StudioActionChip(
                                                    icon = Icons.Outlined.Visibility,
                                                    label = stringResource(R.string.appearance_studio_preview),
                                                    accent = Color(0xFFA855F7),
                                                    enabled = true,
                                                    onClick = {
                                                        scope.launch {
                                                            SkinStoreService.loadFullSkinBitmap(item)?.let { bmp ->
                                                                previewSkinOverride = bmp
                                                                previewSlimOverride = item.isSlim
                                                                previewLabel = item.providerName
                                                                paletteConfig = SkinPaletteConfig()
                                                            }
                                                        }
                                                    }
                                                )
                                                StudioActionChip(
                                                    icon = Icons.Outlined.Check,
                                                    label = stringResource(R.string.appearance_studio_apply_skin),
                                                    accent = NuxColors.ForestGreen,
                                                    enabled = !isBusy,
                                                    onClick = {
                                                        val acc = currentAccount ?: run {
                                                            Toast.makeText(context, context.getString(R.string.appearance_studio_no_account), Toast.LENGTH_SHORT).show()
                                                            return@StudioActionChip
                                                        }
                                                        scope.launch {
                                                            isBusy = true
                                                            SkinStoreService.downloadSkinToAccount(context, acc.id, item).fold(
                                                                onSuccess = { (file, model) ->
                                                                    AccountManager.updateAccount(
                                                                        context,
                                                                        acc.copy(customSkinPath = file.absolutePath, skinModel = model)
                                                                    )
                                                                    previewSlimOverride = model == "slim"
                                                                    previewSkinOverride = null
                                                                    previewLabel = null
                                                                    paletteConfig = SkinPaletteConfig()
                                                                    refreshTick++
                                                                    Toast.makeText(context, context.getString(R.string.appearance_studio_applied_skin, acc.username), Toast.LENGTH_SHORT).show()
                                                                },
                                                                onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
                                                            )
                                                            isBusy = false
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    if (foundCapes.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = "${stringResource(R.string.appearance_studio_profile_capes)} (${foundCapes.size})",
                                            color = Color(0xFFD8B4FE),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        foundCapes.forEach { cape ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AmberUi.Surface)
                                                    .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                                                    .padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(32.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(Color(cape.previewColorHex).copy(alpha = 0.25f))
                                                        .border(1.dp, Color(cape.previewColorHex).copy(alpha = 0.6f), RoundedCornerShape(7.dp)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Outlined.Checkroom, contentDescription = null, tint = Color(cape.previewColorHex), modifier = Modifier.size(16.dp))
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(text = cape.name, color = AmberUi.Text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                                                    StudioMiniBadge(text = cape.source, color = Color(cape.previewColorHex))
                                                }
                                                StudioActionChip(
                                                    icon = Icons.Outlined.Visibility,
                                                    label = stringResource(R.string.appearance_studio_preview),
                                                    accent = Color(0xFFA855F7),
                                                    enabled = true,
                                                    onClick = {
                                                        scope.launch {
                                                            CapeStoreService.loadCapeBitmap(cape)?.let { bmp ->
                                                                previewCapeOverride = bmp
                                                                showCape3D = true
                                                            }
                                                        }
                                                    }
                                                )
                                                StudioActionChip(
                                                    icon = Icons.Outlined.Check,
                                                    label = stringResource(R.string.appearance_studio_apply_cape),
                                                    accent = NuxColors.ForestGreen,
                                                    enabled = !isBusy,
                                                    onClick = {
                                                        val acc = currentAccount ?: run {
                                                            Toast.makeText(context, context.getString(R.string.appearance_studio_no_account), Toast.LENGTH_SHORT).show()
                                                            return@StudioActionChip
                                                        }
                                                        scope.launch {
                                                            isBusy = true
                                                            CapeStoreService.applyCapeToAccount(context, acc.id, cape).fold(
                                                                onSuccess = { file ->
                                                                    AccountManager.updateAccount(context, acc.copy(customCapePath = file.absolutePath))
                                                                    previewCapeOverride = null
                                                                    showCape3D = true
                                                                    refreshTick++
                                                                    Toast.makeText(context, context.getString(R.string.appearance_studio_applied_cape, acc.username), Toast.LENGTH_SHORT).show()
                                                                },
                                                                onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
                                                            )
                                                            isBusy = false
                                                        }
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // Live Online Capes Catalog (MineSkin v2 / Global APIs)
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.cape_store_live_title),
                                        color = Color(0xFFD8B4FE),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (liveCapes.isNotEmpty()) {
                                        StudioMiniBadge(
                                            text = stringResource(R.string.cape_store_live_count, liveCapes.size),
                                            color = Color(0xFFA855F7)
                                        )
                                    }
                                    StudioActionChip(
                                        icon = Icons.Outlined.Refresh,
                                        label = stringResource(R.string.cape_store_live_refresh),
                                        accent = Color(0xFFA855F7),
                                        enabled = !liveCapesLoading,
                                        onClick = { liveCapesNonce++ }
                                    )
                                }
                                if (liveCapesLoading && liveCapes.isEmpty()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(vertical = 4.dp)
                                    ) {
                                        AmberSpinner(modifier = Modifier.size(14.dp), color = Color(0xFFD8B4FE), strokeWidth = 2.dp)
                                        Text(
                                            text = stringResource(R.string.cape_store_live_loading),
                                            color = AmberUi.TextDim,
                                            fontSize = 10.sp
                                        )
                                    }
                                } else if (liveCapes.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.cape_store_live_empty),
                                        color = AmberUi.TextDim,
                                        fontSize = 10.sp
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        liveCapes.forEach { cape ->
                                            val thumbState by produceState<Pair<Boolean, Bitmap?>>(
                                                initialValue = false to null,
                                                key1 = cape.id
                                            ) {
                                                val bmp = CapeStoreService.loadCapeBitmap(cape)
                                                    ?.let { runCatching { CapeStoreService.extractCapeFrontPreview(it) }.getOrNull() }
                                                value = true to bmp
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .width(126.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(AmberUi.Surface)
                                                    .border(1.dp, Color(cape.previewColorHex).copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                                    .padding(7.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 38.dp, height = 56.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(0xFF141822)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    val bmp = thumbState.second
                                                    when {
                                                        bmp != null && !bmp.isRecycled -> Image(
                                                            bitmap = bmp.asImageBitmap(),
                                                            contentDescription = cape.name,
                                                            contentScale = ContentScale.Fit,
                                                            filterQuality = FilterQuality.None,
                                                            modifier = Modifier.fillMaxSize().padding(2.dp)
                                                        )
                                                        !thumbState.first -> AmberSpinner(
                                                            modifier = Modifier.size(14.dp),
                                                            color = Color(cape.previewColorHex),
                                                            strokeWidth = 2.dp
                                                        )
                                                        else -> Icon(
                                                            imageVector = Icons.Outlined.Checkroom,
                                                            contentDescription = null,
                                                            tint = Color(cape.previewColorHex),
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = cape.name,
                                                    color = AmberUi.Text,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                StudioMiniBadge(text = cape.source, color = Color(cape.previewColorHex))
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(28.dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(Color(0xFFA855F7).copy(alpha = 0.22f))
                                                            .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.6f), RoundedCornerShape(7.dp))
                                                            .clickable {
                                                                scope.launch {
                                                                    CapeStoreService.loadCapeBitmap(cape)?.let { bmp ->
                                                                        previewCapeOverride = bmp
                                                                        showCape3D = true
                                                                    }
                                                                }
                                                            }
                                                            .testTag("studio_live_cape_preview_${cape.id}"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Outlined.Visibility, contentDescription = stringResource(R.string.appearance_studio_preview), tint = Color(0xFFD8B4FE), modifier = Modifier.size(13.dp))
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(28.dp)
                                                            .clip(RoundedCornerShape(7.dp))
                                                            .background(NuxColors.ForestGreen.copy(alpha = 0.25f))
                                                            .border(1.dp, NuxColors.ForestGreen, RoundedCornerShape(7.dp))
                                                            .clickable(enabled = !isBusy) {
                                                                val acc = currentAccount ?: run {
                                                                    Toast.makeText(context, context.getString(R.string.appearance_studio_no_account), Toast.LENGTH_SHORT).show()
                                                                    return@clickable
                                                                }
                                                                scope.launch {
                                                                    isBusy = true
                                                                    CapeStoreService.applyCapeToAccount(context, acc.id, cape).fold(
                                                                        onSuccess = { file ->
                                                                            AccountManager.updateAccount(context, acc.copy(customCapePath = file.absolutePath))
                                                                            previewCapeOverride = null
                                                                            showCape3D = true
                                                                            refreshTick++
                                                                            Toast.makeText(context, context.getString(R.string.appearance_studio_applied_cape, acc.username), Toast.LENGTH_SHORT).show()
                                                                        },
                                                                        onFailure = { Toast.makeText(context, it.message ?: "Failed", Toast.LENGTH_SHORT).show() }
                                                                    )
                                                                    isBusy = false
                                                                }
                                                            }
                                                            .testTag("studio_live_cape_apply_${cape.id}"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.appearance_studio_apply_cape), tint = NuxColors.SageGreen, modifier = Modifier.size(13.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            StudioControlTab.PALETTE -> {
                                Text(
                                    text = stringResource(R.string.appearance_studio_palette_hint),
                                    color = AmberUi.TextDim,
                                    fontSize = 10.5.sp
                                )

                                // Target Body Layer chips
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    SkinLayerTarget.entries.forEach { layer ->
                                        val selected = activePaletteLayer == layer
                                        val modified = paletteConfig.tintFor(layer).isModified
                                        Row(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .height(30.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (selected) Color(0xFFA855F7).copy(alpha = 0.25f) else AmberUi.Surface)
                                                .border(1.dp, if (selected) Color(0xFFA855F7) else AmberUi.Border, RoundedCornerShape(8.dp))
                                                .clickable { activePaletteLayer = layer }
                                                .padding(horizontal = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (modified) {
                                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                                            }
                                            Text(text = layer.name, color = AmberUi.Text, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                val currentTint = paletteConfig.tintFor(activePaletteLayer)

                                // Color Swatches
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    SkinPaletteEngine.SWATCH_COLORS.forEach { colorInt ->
                                        val isPicked = currentTint.colorArgb == colorInt
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color(colorInt))
                                                .border(if (isPicked) 2.5.dp else 1.dp, if (isPicked) Color.White else Color.Black.copy(alpha = 0.35f), CircleShape)
                                                .clickable {
                                                    val next = currentTint.copy(
                                                        colorArgb = colorInt,
                                                        strength = if (currentTint.strength < 0.05f) 0.45f else currentTint.strength
                                                    )
                                                    paletteConfig = paletteConfig.withLayerTint(activePaletteLayer, next)
                                                }
                                        )
                                    }
                                }

                                // Strength / Hue / Brightness Sliders
                                PaletteSliderRow(
                                    label = stringResource(R.string.appearance_studio_palette_strength),
                                    valueText = "${(currentTint.strength * 100).toInt()}%",
                                    value = currentTint.strength,
                                    range = 0f..1f,
                                    onChange = { v ->
                                        paletteConfig = paletteConfig.withLayerTint(
                                            activePaletteLayer,
                                            currentTint.copy(strength = v)
                                        )
                                    }
                                )
                                PaletteSliderRow(
                                    label = stringResource(R.string.appearance_studio_palette_hue),
                                    valueText = "${currentTint.hueShiftDeg.toInt()}°",
                                    value = currentTint.hueShiftDeg,
                                    range = -180f..180f,
                                    onChange = { v ->
                                        paletteConfig = paletteConfig.withLayerTint(
                                            activePaletteLayer,
                                            currentTint.copy(hueShiftDeg = v)
                                        )
                                    }
                                )
                                PaletteSliderRow(
                                    label = stringResource(R.string.appearance_studio_palette_brightness),
                                    valueText = "${(currentTint.brightness * 100).toInt()}%",
                                    value = currentTint.brightness,
                                    range = -0.5f..0.5f,
                                    onChange = { v ->
                                        paletteConfig = paletteConfig.withLayerTint(
                                            activePaletteLayer,
                                            currentTint.copy(brightness = v)
                                        )
                                    }
                                )

                                // Save / Reset / Upload buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    StudioActionChip(
                                        icon = Icons.Outlined.RestartAlt,
                                        label = stringResource(R.string.appearance_studio_palette_reset),
                                        accent = Color(0xFFF59E0B),
                                        enabled = paletteConfig.hasEdits,
                                        onClick = { paletteConfig = SkinPaletteConfig() },
                                        modifier = Modifier.weight(0.42f)
                                    )
                                    StudioActionChip(
                                        icon = Icons.Outlined.Check,
                                        label = stringResource(R.string.appearance_studio_palette_save),
                                        accent = NuxColors.ForestGreen,
                                        enabled = !isBusy && effectiveSkinBitmap != null,
                                        onClick = {
                                            val acc = currentAccount ?: run {
                                                Toast.makeText(context, context.getString(R.string.appearance_studio_no_account), Toast.LENGTH_SHORT).show()
                                                return@StudioActionChip
                                            }
                                            val bmp = effectiveSkinBitmap ?: return@StudioActionChip
                                            scope.launch {
                                                isBusy = true
                                                SkinPaletteEngine.saveSkinToAccountFile(context, acc.id, bmp, previewSlimOverride).fold(
                                                    onSuccess = { (file, model) ->
                                                        AccountManager.updateAccount(
                                                            context,
                                                            acc.copy(customSkinPath = file.absolutePath, skinModel = model)
                                                        )
                                                        previewSkinOverride = null
                                                        paletteConfig = SkinPaletteConfig()
                                                        refreshTick++
                                                        Toast.makeText(context, context.getString(R.string.appearance_studio_palette_saved, acc.username), Toast.LENGTH_SHORT).show()
                                                    },
                                                    onFailure = { Toast.makeText(context, it.message ?: "Save failed", Toast.LENGTH_SHORT).show() }
                                                )
                                                isBusy = false
                                            }
                                        },
                                        modifier = Modifier.weight(0.58f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    previewStage(Modifier.weight(0.43f).fillMaxHeight())
                    controlPanel(Modifier.weight(0.57f).fillMaxHeight())
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    previewStage(Modifier.fillMaxWidth())
                    controlPanel(Modifier.fillMaxWidth())
                }
            }
        }
    }

    if (showProviderSync) {
        ProviderSyncDialog(
            initialCategory = ProviderCategory.SKIN,
            onDismiss = { showProviderSync = false }
        )
    }

    activePortalTab?.let { tab ->
        InAppWebPortalDialog(
            initialPortal = tab,
            portalTabs = portalTabs,
            accentColor = NuxColors.SkyBlueDark,
            onDismiss = { activePortalTab = null }
        )
    }
}

@Composable
private fun StudioMiniBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = 0.2f))
            .border(0.75.dp, color.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}

@Composable
private fun StudioActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 32.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) accent.copy(alpha = 0.22f) else AmberUi.Surface)
            .border(1.dp, if (enabled) accent.copy(alpha = 0.65f) else AmberUi.Border, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) accent else AmberUi.TextDim,
            modifier = Modifier.size(13.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            color = if (enabled) AmberUi.Text else AmberUi.TextDim,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PaletteSliderRow(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = AmberUi.TextDim, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            Text(text = valueText, color = AmberUi.Text, fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = Color(0xFFA855F7),
                activeTrackColor = Color(0xFFA855F7),
                inactiveTrackColor = AmberUi.Border
            ),
            modifier = Modifier.height(26.dp)
        )
    }
}

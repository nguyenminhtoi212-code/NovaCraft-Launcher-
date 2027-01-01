package com.aistudio.novacraft.launcher.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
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
import com.aistudio.novacraft.launcher.core.account.SkinPaletteEngine
import com.aistudio.novacraft.launcher.core.account.SkinUtils
import com.aistudio.novacraft.launcher.core.store.CapeStoreItem
import com.aistudio.novacraft.launcher.core.store.CapeStoreService
import com.aistudio.novacraft.launcher.core.store.ProviderCategory
import com.aistudio.novacraft.launcher.core.store.SkinStoreService
import com.aistudio.novacraft.launcher.core.store.UnifiedProviderRegistry
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.dialogs.InAppPortalTab
import com.aistudio.novacraft.launcher.ui.dialogs.InAppWebPortalDialog
import com.aistudio.novacraft.launcher.ui.dialogs.InteractiveSkin3DCanvas
import com.aistudio.novacraft.launcher.ui.dialogs.ProviderSyncDialog
import com.aistudio.novacraft.launcher.ui.dialogs.SkinAnim3D
import com.aistudio.novacraft.launcher.ui.dialogs.SkinStoreSection
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.NuxSizes
import com.aistudio.novacraft.launcher.ui.theme.amberGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ModStoreWardrobePane(
    initialTab: String = "skins",
    onOpenStudio: (() -> Unit)? = null,
    onOpenSkinViewer: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentAccount by AccountManager.currentAccount.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        UnifiedProviderRegistry.ensureLoaded(context)
    }
    val allProviders by UnifiedProviderRegistry.providers.collectAsStateWithLifecycle()
    val enabledApiCount = remember(allProviders) { allProviders.count { it.enabled } }
    var showProviderSync by remember { mutableStateOf(false) }

    var activeSubTab by remember(initialTab) { mutableStateOf(if (initialTab == "capes") "capes" else "skins") }
    var isApplying by remember { mutableStateOf(false) }
    var selectedStoreSkinId by remember { mutableStateOf<String?>(null) }
    var selectedCapeId by remember { mutableStateOf<String?>(null) }
    var refreshBitmapTick by remember { mutableIntStateOf(0) }

    val activeSkinBitmap by produceState<Bitmap?>(initialValue = null, currentAccount?.id, currentAccount?.customSkinPath, refreshBitmapTick) {
        value = withContext(Dispatchers.IO) {
            val acc = currentAccount
            val file = acc?.let { SkinUtils.resolveSkinFile(context, it) }
            if (file != null && file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else {
                null
            }
        }
    }

    val activeCapeBitmap by produceState<Bitmap?>(initialValue = null, currentAccount?.id, currentAccount?.customCapePath, refreshBitmapTick) {
        value = withContext(Dispatchers.IO) {
            val acc = currentAccount
            val file = acc?.let { SkinUtils.resolveCapeFile(context, it) }
            if (file != null && file.exists()) {
                runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
            } else {
                null
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("mod_store_wardrobe_pane"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Responsive, decluttered Skin & Cape Store toolbar
        val headerShape = RoundedCornerShape(16.dp)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .amberGlass(headerShape)
                .border(1.dp, AmberUi.AccentSoft.copy(alpha = 0.24f), headerShape)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            val isWide = maxWidth >= 620.dp

            val tabSegmented: @Composable () -> Unit = {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberUi.Surface.copy(alpha = 0.90f))
                        .border(1.dp, AmberUi.BorderStrong.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(
                        Triple("skins", R.string.mods_tab_skins, Icons.Outlined.Face),
                        Triple("capes", R.string.mods_tab_capes, Icons.Outlined.Checkroom)
                    ).forEach { (tabId, labelRes, icon) ->
                        val selected = activeSubTab == tabId
                        val accent = if (tabId == "capes") Color(0xFFA855F7) else AmberUi.AccentSoft
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (selected) Brush.horizontalGradient(
                                        listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.18f))
                                    ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                )
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) accent.copy(alpha = 0.85f) else Color.Transparent,
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable { activeSubTab = tabId }
                                .padding(horizontal = 10.dp)
                                .testTag("mods_wardrobe_subtab_$tabId"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else AmberUi.TextDim,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = stringResource(labelRes),
                                color = if (selected) Color.White else AmberUi.TextDim,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            val utilityPills: @Composable (Modifier) -> Unit = { mod ->
                Row(
                    modifier = mod.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(32.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(NuxColors.SkyBlueDark.copy(alpha = 0.20f))
                            .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.50f), RoundedCornerShape(9.dp))
                            .clickable { showProviderSync = true }
                            .padding(horizontal = 10.dp)
                            .testTag("wardrobe_sync_providers_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudSync,
                            contentDescription = stringResource(R.string.provider_sync_btn),
                            tint = NuxColors.SkyBlueDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(R.string.provider_sync_count, enabledApiCount),
                            color = AmberUi.Text,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    if (onOpenSkinViewer != null) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(NuxColors.ForestGreen.copy(alpha = 0.20f))
                                .border(1.dp, NuxColors.ForestGreen.copy(alpha = 0.50f), RoundedCornerShape(9.dp))
                                .clickable(onClick = onOpenSkinViewer)
                                .padding(horizontal = 10.dp)
                                .testTag("wardrobe_open_viewer_btn"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    if (onOpenStudio != null) {
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFFA855F7).copy(alpha = 0.22f))
                                .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                                .clickable(onClick = onOpenStudio)
                                .padding(horizontal = 10.dp)
                                .testTag("wardrobe_open_studio_btn"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Face,
                                contentDescription = stringResource(R.string.appearance_studio_title),
                                tint = Color(0xFFD8B4FE),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = stringResource(R.string.appearance_studio_open_btn),
                                color = AmberUi.Text,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (activeSubTab == "capes") Color(0xFFA855F7).copy(alpha = 0.22f)
                                else NuxColors.ForestGreen.copy(alpha = 0.22f)
                            )
                            .border(
                                1.dp,
                                if (activeSubTab == "capes") Color(0xFFA855F7).copy(alpha = 0.5f)
                                else NuxColors.ForestGreen.copy(alpha = 0.5f),
                                RoundedCornerShape(9.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (activeSubTab == "capes") Icons.Outlined.Checkroom else Icons.Outlined.Face,
                            contentDescription = null,
                            tint = if (activeSubTab == "capes") Color(0xFFD8B4FE) else NuxColors.SageGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.mods_wardrobe_title),
                            color = AmberUi.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentAccount?.username ?: stringResource(R.string.mods_wardrobe_no_account),
                            color = AmberUi.TextDim,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    tabSegmented()
                    utilityPills(Modifier)
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (activeSubTab == "capes") Color(0xFFA855F7).copy(alpha = 0.22f)
                                    else NuxColors.ForestGreen.copy(alpha = 0.22f)
                                )
                                .border(
                                    1.dp,
                                    if (activeSubTab == "capes") Color(0xFFA855F7).copy(alpha = 0.5f)
                                    else NuxColors.ForestGreen.copy(alpha = 0.5f),
                                    RoundedCornerShape(9.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (activeSubTab == "capes") Icons.Outlined.Checkroom else Icons.Outlined.Face,
                                contentDescription = null,
                                tint = if (activeSubTab == "capes") Color(0xFFD8B4FE) else NuxColors.SageGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.mods_wardrobe_title),
                                color = AmberUi.Text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentAccount?.username ?: stringResource(R.string.mods_wardrobe_no_account),
                                color = AmberUi.TextDim,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        tabSegmented()
                    }
                    utilityPills(Modifier.fillMaxWidth())
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (activeSubTab == "skins") {
                SkinStoreSection(
                    selectedSkinId = selectedStoreSkinId,
                    isApplying = isApplying,
                    capeBitmap = activeCapeBitmap,
                    initialShowCape = activeCapeBitmap != null,
                    onSelectSkin = { skinItem ->
                        val acc = currentAccount
                        if (acc == null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.mods_wardrobe_no_account),
                                Toast.LENGTH_SHORT
                            ).show()
                            return@SkinStoreSection
                        }
                        scope.launch {
                            isApplying = true
                            SkinStoreService.downloadSkinToAccount(context, acc.id, skinItem).fold(
                                onSuccess = { (file, model) ->
                                    val updated = acc.copy(
                                        customSkinPath = file.absolutePath,
                                        skinModel = model
                                    )
                                    AccountManager.updateAccount(context, updated)
                                    AccountManager.selectAccount(updated)
                                    selectedStoreSkinId = skinItem.id
                                    refreshBitmapTick++
                                    val modelLabel = if (model == "slim") {
                                        context.getString(R.string.wardrobe_model_slim)
                                    } else {
                                        context.getString(R.string.wardrobe_model_classic)
                                    }
                                    Toast.makeText(
                                        context,
                                        context.getString(
                                            R.string.mods_wardrobe_applied_skin,
                                            skinItem.name,
                                            modelLabel,
                                            acc.username
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onFailure = { err ->
                                    Toast.makeText(
                                        context,
                                        err.message ?: context.getString(R.string.skin_store_apply_failed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            isApplying = false
                        }
                    },
                    onApplyCustomSkinBitmap = { skinItem, bmp ->
                        val acc = currentAccount
                        if (acc == null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.mods_wardrobe_no_account),
                                Toast.LENGTH_SHORT
                            ).show()
                            return@SkinStoreSection
                        }
                        scope.launch {
                            isApplying = true
                            SkinPaletteEngine.saveSkinToAccountFile(context, acc.id, bmp, skinItem.isSlim).fold(
                                onSuccess = { (file, model) ->
                                    val updated = acc.copy(
                                        customSkinPath = file.absolutePath,
                                        skinModel = model
                                    )
                                    AccountManager.updateAccount(context, updated)
                                    AccountManager.selectAccount(updated)
                                    selectedStoreSkinId = skinItem.id
                                    refreshBitmapTick++
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.skin_palette_saved_account),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onFailure = { err ->
                                    Toast.makeText(
                                        context,
                                        err.message ?: context.getString(R.string.skin_store_apply_failed),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            isApplying = false
                        }
                    }
                )
            } else {
                CapeStoreEmbeddedSection(
                    accountUsername = currentAccount?.username,
                    skinBitmap = activeSkinBitmap,
                    isSlim = currentAccount?.skinModel.equals("slim", ignoreCase = true),
                    activeCapeBitmap = activeCapeBitmap,
                    selectedCapeId = selectedCapeId,
                    isApplying = isApplying,
                    onApplyCape = { capeItem ->
                        val acc = currentAccount
                        if (acc == null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.mods_wardrobe_no_account),
                                Toast.LENGTH_SHORT
                            ).show()
                            return@CapeStoreEmbeddedSection
                        }
                        scope.launch {
                            isApplying = true
                            CapeStoreService.applyCapeToAccount(context, acc.id, capeItem).fold(
                                onSuccess = { file ->
                                    val updated = acc.copy(customCapePath = file.absolutePath)
                                    AccountManager.updateAccount(context, updated)
                                    AccountManager.selectAccount(updated)
                                    selectedCapeId = capeItem.id
                                    refreshBitmapTick++
                                    Toast.makeText(
                                        context,
                                        context.getString(
                                            R.string.mods_wardrobe_applied_cape,
                                            capeItem.name,
                                            acc.username
                                        ),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onFailure = { err ->
                                    Toast.makeText(
                                        context,
                                        err.message ?: context.getString(R.string.wardrobe_invalid_cape_file),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                            isApplying = false
                        }
                    },
                    onRemoveCape = {
                        val acc = currentAccount ?: return@CapeStoreEmbeddedSection
                        scope.launch {
                            isApplying = true
                            withContext(Dispatchers.IO) {
                                SkinUtils.applyPresetCape(context, acc.id, "none")
                            }
                            val updated = acc.copy(customCapePath = null)
                            AccountManager.updateAccount(context, updated)
                            AccountManager.selectAccount(updated)
                            selectedCapeId = null
                            refreshBitmapTick++
                            Toast.makeText(
                                context,
                                context.getString(R.string.mods_wardrobe_removed_cape, acc.username),
                                Toast.LENGTH_SHORT
                            ).show()
                            isApplying = false
                        }
                    },
                    onImportPng = {
                        val acc = currentAccount
                        if (acc == null) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.mods_wardrobe_no_account),
                                Toast.LENGTH_SHORT
                            ).show()
                            return@CapeStoreEmbeddedSection
                        }
                        MainActivity.launchOpenMultipleDocuments(context, arrayOf("image/png")) { uris ->
                            val first = uris?.firstOrNull() ?: return@launchOpenMultipleDocuments
                            scope.launch {
                                isApplying = true
                                SkinUtils.importCapeFromUri(context, acc.id, first).fold(
                                    onSuccess = { file ->
                                        val updated = acc.copy(customCapePath = file.absolutePath)
                                        AccountManager.updateAccount(context, updated)
                                        AccountManager.selectAccount(updated)
                                        selectedCapeId = "imported_custom"
                                        refreshBitmapTick++
                                        Toast.makeText(
                                            context,
                                            context.getString(
                                                R.string.mods_wardrobe_applied_cape,
                                                "PNG",
                                                acc.username
                                            ),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    onFailure = { err ->
                                        Toast.makeText(
                                            context,
                                            err.message ?: context.getString(R.string.wardrobe_invalid_cape_file),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                )
                                isApplying = false
                            }
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
        }
    }

    if (showProviderSync) {
        ProviderSyncDialog(
            initialCategory = if (activeSubTab == "capes") ProviderCategory.CAPE else ProviderCategory.SKIN,
            onDismiss = { showProviderSync = false }
        )
    }
}

@Composable
private fun CapeStoreEmbeddedSection(
    accountUsername: String?,
    skinBitmap: Bitmap?,
    isSlim: Boolean,
    activeCapeBitmap: Bitmap?,
    selectedCapeId: String?,
    isApplying: Boolean,
    onApplyCape: (CapeStoreItem) -> Unit,
    onRemoveCape: () -> Unit,
    onImportPng: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val presetItems = remember(context) { CapeStoreService.presetItems(context) }
    var previewItem by remember { mutableStateOf<CapeStoreItem?>(presetItems.firstOrNull()) }
    var previewCapeBmp by remember { mutableStateOf<Bitmap?>(activeCapeBitmap) }
    var showCape3D by remember { mutableStateOf(true) }
    var autoRotate by remember { mutableStateOf(true) }
    var spinSpeed by remember { mutableFloatStateOf(1.0f) }
    var spinDirection by remember { mutableIntStateOf(1) }
    var anim3D by remember { mutableStateOf(SkinAnim3D.HERO) }

    var searchName by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var playerCapes by remember { mutableStateOf<List<CapeStoreItem>>(emptyList()) }
    var searchedOnce by remember { mutableStateOf(false) }

    // Real-time online capes feed (MineSkin v2 + global profile failover)
    var liveCapes by remember { mutableStateOf<List<CapeStoreItem>>(emptyList()) }
    var liveCapesLoading by remember { mutableStateOf(false) }
    var liveCapesTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(liveCapesTick) {
        liveCapesLoading = true
        CapeStoreService.fetchLiveCapeCatalog().onSuccess { fetched ->
            if (fetched.isNotEmpty()) {
                liveCapes = fetched
            }
        }
        liveCapesLoading = false
    }

    var activeCapePortalTab by remember { mutableStateOf<InAppPortalTab?>(null) }
    val liveProviders by UnifiedProviderRegistry.providers.collectAsStateWithLifecycle()
    val capePortals = remember(liveProviders) { CapeStoreService.allConnectedPortals() }
    val capePortalTabs = remember(capePortals) {
        capePortals.map { p ->
            InAppPortalTab(id = p.id, name = p.name, url = p.url, badge = p.badge)
        }
    }

    LaunchedEffect(previewItem?.id) {
        val target = previewItem
        previewCapeBmp = if (target != null) {
            CapeStoreService.loadCapeBitmap(target)
        } else {
            activeCapeBitmap
        }
    }

    val performPlayerSearch: () -> Unit = {
        val trimmed = searchName.trim()
        if (trimmed.length >= 2) {
            scope.launch {
                isSearching = true
                searchedOnce = true
                CapeStoreService.lookupPlayerCapes(trimmed).fold(
                    onSuccess = { list ->
                        playerCapes = list
                        if (list.isNotEmpty()) {
                            previewItem = list.first()
                            showCape3D = true
                        }
                    },
                    onFailure = { playerCapes = emptyList() }
                )
                isSearching = false
            }
        }
    }

    val displaySkin = skinBitmap ?: remember { createFallbackSteveSkin() }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .background(NuxColors.SurfaceInput)
            .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(11.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Compact header + import/remove actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.cape_store_title),
                    color = AmberUi.Text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.cape_store_subtitle),
                    color = AmberUi.TextDim,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmberUi.Surface)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(8.dp))
                    .clickable(enabled = !isApplying, onClick = onImportPng)
                    .padding(horizontal = 9.dp)
                    .testTag("cape_store_import_png_btn"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileUpload,
                        contentDescription = null,
                        tint = AmberUi.Text,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.cape_store_import_png),
                        color = AmberUi.Text,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            if (activeCapeBitmap != null) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberUi.Danger.copy(alpha = 0.16f))
                        .border(1.dp, AmberUi.Danger.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .clickable(enabled = !isApplying, onClick = onRemoveCape)
                        .testTag("cape_store_remove_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.cape_store_remove_btn),
                        tint = AmberUi.Danger,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        val capePreviewBox: @Composable (Modifier) -> Unit = { boxMod ->
            InteractiveSkin3DCanvas(
                skinBitmap = displaySkin,
                isSlim = isSlim,
                capeBitmap = previewCapeBmp ?: activeCapeBitmap,
                showCape = showCape3D,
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
                modifier = boxMod.testTag("cape_store_3d_canvas")
            )
        }

        val capeRightControls: @Composable (Modifier, Int) -> Unit = { ctrlMod, gridCols ->
            Column(
                modifier = ctrlMod,
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Selected cape action strip
                previewItem?.let { current ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(9.dp))
                            .background(AmberUi.Surface)
                            .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(current.previewColorHex))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = current.name,
                                color = AmberUi.Text,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${current.source}${accountUsername?.let { " • $it" }.orEmpty()}",
                                color = AmberUi.TextDim,
                                fontSize = 9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(Color(0xFFA855F7))
                                .clickable(enabled = !isApplying) { onApplyCape(current) }
                                .padding(horizontal = 10.dp)
                                .testTag("cape_store_apply_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (isApplying) {
                                    AmberSpinner(
                                        modifier = Modifier.size(12.dp),
                                        color = Color.White,
                                        strokeWidth = 1.8.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                                Text(
                                    text = stringResource(R.string.cape_store_apply_btn),
                                    color = Color.White,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Live Player Cape Search (Mojang + Laby.net)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberUi.Surface)
                        .border(1.dp, AmberUi.Border, RoundedCornerShape(8.dp))
                        .padding(start = 8.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = AmberUi.TextDim,
                        modifier = Modifier.size(14.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchName.isEmpty()) {
                            Text(
                                text = stringResource(R.string.cape_store_search_hint),
                                color = AmberUi.TextDim,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchName,
                            onValueChange = { searchName = it },
                            singleLine = true,
                            textStyle = TextStyle(color = AmberUi.Text, fontSize = 11.sp),
                            cursorBrush = SolidColor(Color(0xFFA855F7)),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { performPlayerSearch() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cape_store_search_input")
                        )
                    }
                    if (searchName.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable { searchName = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.common_close),
                                tint = AmberUi.TextDim,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFA855F7))
                            .clickable(enabled = !isSearching && searchName.trim().length >= 2) { performPlayerSearch() }
                            .padding(horizontal = 9.dp)
                            .testTag("cape_store_search_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSearching) {
                            AmberSpinner(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 1.6.dp)
                        } else {
                            Text(
                                text = stringResource(R.string.cape_store_search_btn),
                                color = Color.White,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (searchedOnce) {
                    Text(
                        text = stringResource(R.string.cape_store_player_results),
                        color = AmberUi.TextDim,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (playerCapes.isEmpty() && !isSearching) {
                        Text(
                            text = stringResource(R.string.cape_store_not_found),
                            color = AmberUi.TextDim,
                            fontSize = 9.5.sp
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            playerCapes.forEach { cape ->
                                CapeStoreCard(
                                    item = cape,
                                    selected = previewItem?.id == cape.id,
                                    active = selectedCapeId == cape.id,
                                    onClick = {
                                        previewItem = cape
                                        showCape3D = true
                                    },
                                    modifier = Modifier.width(88.dp)
                                )
                            }
                        }
                    }
                }

                // Real-time Online Capes Feed (MineSkin v2 + global API failover)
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
                        Text(
                            text = stringResource(R.string.cape_store_live_title),
                            color = AmberUi.TextDim,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (liveCapes.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(Color(0xFF10B981).copy(alpha = 0.2f))
                                    .border(0.75.dp, Color(0xFF10B981).copy(alpha = 0.5f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.cape_store_live_count, liveCapes.size),
                                    color = Color(0xFF4ADE80),
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(AmberUi.Surface)
                            .border(1.dp, AmberUi.Border, RoundedCornerShape(6.dp))
                            .clickable(enabled = !liveCapesLoading) { liveCapesTick++ }
                            .padding(horizontal = 7.dp)
                            .testTag("cape_store_live_refresh_btn"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (liveCapesLoading) {
                            AmberSpinner(modifier = Modifier.size(10.dp), color = Color(0xFFD8B4FE), strokeWidth = 1.5.dp)
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.cape_store_live_refresh),
                                tint = Color(0xFFD8B4FE),
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = stringResource(R.string.cape_store_live_refresh),
                            color = AmberUi.Text,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                if (liveCapesLoading && liveCapes.isEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        AmberSpinner(modifier = Modifier.size(13.dp), color = Color(0xFFD8B4FE), strokeWidth = 1.8.dp)
                        Text(
                            text = stringResource(R.string.cape_store_live_loading),
                            color = AmberUi.TextDim,
                            fontSize = 9.5.sp
                        )
                    }
                } else if (liveCapes.isEmpty()) {
                    Text(
                        text = stringResource(R.string.cape_store_live_empty),
                        color = AmberUi.TextDim,
                        fontSize = 9.5.sp
                    )
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        liveCapes.forEach { cape ->
                            CapeStoreCard(
                                item = cape,
                                selected = previewItem?.id == cape.id,
                                active = selectedCapeId == cape.id,
                                onClick = {
                                    previewItem = cape
                                    showCape3D = true
                                },
                                modifier = Modifier.width(88.dp)
                            )
                        }
                    }
                }

                // Preset official-style capes grid (compact, balanced columns)
                Text(
                    text = stringResource(R.string.cape_store_presets_label),
                    color = AmberUi.TextDim,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presetItems.chunked(gridCols).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            row.forEach { cape ->
                                CapeStoreCard(
                                    item = cape,
                                    selected = previewItem?.id == cape.id,
                                    active = selectedCapeId == cape.id,
                                    onClick = {
                                        previewItem = cape
                                        showCape3D = true
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(gridCols - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableWidth = maxWidth
            if (availableWidth >= 500.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    capePreviewBox(
                        Modifier
                            .width(232.dp)
                            .height(254.dp)
                    )
                    capeRightControls(
                        Modifier.weight(1f),
                        if (availableWidth >= 720.dp) 4 else 3
                    )
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    capePreviewBox(
                        Modifier
                            .fillMaxWidth()
                            .height(205.dp)
                    )
                    capeRightControls(Modifier.fillMaxWidth(), 3)
                }
            }
        }

        // Connected Cape Web Stores
        Text(
            text = stringResource(R.string.cape_store_web_title),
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
            capePortals.forEach { portal ->
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberUi.Surface)
                        .border(1.dp, AmberUi.Border, RoundedCornerShape(8.dp))
                        .clickable {
                            activeCapePortalTab = InAppPortalTab(
                                id = portal.id,
                                name = portal.name,
                                url = portal.url,
                                badge = portal.badge
                            )
                        }
                        .padding(horizontal = 9.dp, vertical = 5.dp)
                        .testTag("cape_portal_${portal.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInBrowser,
                        contentDescription = null,
                        tint = Color(0xFFD8B4FE),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = portal.name,
                        color = AmberUi.Text,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Text(
                        text = portal.badge,
                        color = Color(0xFFD8B4FE),
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }

    activeCapePortalTab?.let { portal ->
        InAppWebPortalDialog(
            initialPortal = portal,
            portalTabs = capePortalTabs,
            accentColor = Color(0xFFA855F7),
            onDismiss = { activeCapePortalTab = null }
        )
    }
}

@Composable
private fun CapeStoreCard(
    item: CapeStoreItem,
    selected: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val thumbState by produceState<Pair<Boolean, Bitmap?>>(initialValue = false to null, item.id) {
        val raw = CapeStoreService.loadCapeBitmap(item)
        val preview = raw?.let { CapeStoreService.extractCapeFrontPreview(it) }
        value = true to preview
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) Color(0xFFA855F7).copy(alpha = 0.16f) else AmberUi.Surface)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Color(0xFFA855F7) else AmberUi.Border,
                shape = RoundedCornerShape(9.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("cape_card_${item.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(38.dp)
                .aspectRatio(10f / 16f)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(item.previewColorHex).copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            val (loadDone, loaded) = thumbState
            if (loaded != null && !loaded.isRecycled) {
                Image(
                    bitmap = loaded.asImageBitmap(),
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (!loadDone) {
                AmberSpinner(modifier = Modifier.size(14.dp), color = Color(0xFFD8B4FE), strokeWidth = 1.6.dp)
            } else {
                Icon(
                    imageVector = Icons.Outlined.Checkroom,
                    contentDescription = item.name,
                    tint = Color(item.previewColorHex),
                    modifier = Modifier.size(18.dp)
                )
            }
            if (active) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(NuxColors.ForestGreen)
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cape_store_active_badge),
                        color = Color.White,
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Text(
            text = item.name,
            color = AmberUi.Text,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = item.source,
            color = AmberUi.TextDim,
            fontSize = 8.sp,
            maxLines = 1
        )
    }
}

private fun createFallbackSteveSkin(): Bitmap {
    val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val p = android.graphics.Paint()
    // Head (skin tone + hair)
    p.color = android.graphics.Color.parseColor("#C68E68")
    c.drawRect(0f, 0f, 32f, 16f, p)
    p.color = android.graphics.Color.parseColor("#3B281E")
    c.drawRect(8f, 0f, 16f, 8f, p)
    c.drawRect(8f, 8f, 16f, 10f, p)
    c.drawRect(0f, 8f, 8f, 11f, p)
    c.drawRect(16f, 8f, 32f, 12f, p)
    // Eyes
    p.color = android.graphics.Color.WHITE
    c.drawRect(9f, 12f, 11f, 13f, p)
    c.drawRect(13f, 12f, 15f, 13f, p)
    p.color = android.graphics.Color.parseColor("#4B3F8C")
    c.drawRect(10f, 12f, 11f, 13f, p)
    c.drawRect(13f, 12f, 14f, 13f, p)
    // Shirt (cyan torso & upper arms)
    p.color = android.graphics.Color.parseColor("#00A7A7")
    c.drawRect(16f, 16f, 40f, 32f, p)
    c.drawRect(40f, 16f, 56f, 24f, p)
    c.drawRect(32f, 48f, 48f, 56f, p)
    // Arms lower skin
    p.color = android.graphics.Color.parseColor("#C68E68")
    c.drawRect(40f, 24f, 56f, 32f, p)
    c.drawRect(32f, 56f, 48f, 64f, p)
    // Trousers (indigo legs)
    p.color = android.graphics.Color.parseColor("#3C44AA")
    c.drawRect(0f, 16f, 16f, 30f, p)
    c.drawRect(16f, 48f, 32f, 62f, p)
    // Boots
    p.color = android.graphics.Color.parseColor("#545454")
    c.drawRect(0f, 30f, 16f, 32f, p)
    c.drawRect(16f, 62f, 32f, 64f, p)
    return bmp
}

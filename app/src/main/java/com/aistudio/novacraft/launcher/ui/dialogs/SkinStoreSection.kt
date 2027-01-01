package com.aistudio.novacraft.launcher.ui.dialogs

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.OpenInFull
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RotateLeft
import androidx.compose.material.icons.outlined.RotateRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.Visibility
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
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
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.SkinUtils
import com.aistudio.novacraft.launcher.core.store.ProviderCategory
import com.aistudio.novacraft.launcher.core.store.SkinHeadPreview
import com.aistudio.novacraft.launcher.core.store.SkinStoreCategory
import com.aistudio.novacraft.launcher.core.store.SkinStoreItem
import com.aistudio.novacraft.launcher.core.store.SkinStoreProvider
import com.aistudio.novacraft.launcher.core.store.SkinStoreRegion
import com.aistudio.novacraft.launcher.core.store.SkinStoreService
import com.aistudio.novacraft.launcher.core.store.SkinStoreSort
import com.aistudio.novacraft.launcher.core.store.UnifiedProviderRegistry
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.NuxSizes
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SkinStoreSection(
    selectedSkinId: String?,
    isApplying: Boolean,
    onSelectSkin: (SkinStoreItem) -> Unit,
    onApplyCustomSkinBitmap: ((SkinStoreItem, Bitmap) -> Unit)? = null,
    capeBitmap: Bitmap? = null,
    initialShowCape: Boolean = capeBitmap != null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var region by remember { mutableStateOf(SkinStoreRegion.GLOBAL) }
    var provider by remember { mutableStateOf(SkinStoreProvider.ALL) }
    var category by remember { mutableStateOf(SkinStoreCategory.ALL) }
    var sort by remember { mutableStateOf(SkinStoreSort.TRENDING) }
    var searchText by remember { mutableStateOf("") }
    var activeQuery by remember { mutableStateOf("") }
    var reloadNonce by remember { mutableIntStateOf(0) }

    var items by remember { mutableStateOf<List<SkinStoreItem>>(emptyList()) }
    var nextCursor by remember { mutableStateOf<String?>(null) }
    var activeProviderLabel by remember { mutableStateOf(SkinStoreProvider.ALL.displayName) }
    var usedFallback by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var isLoadingMore by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var filtersExpanded by remember { mutableStateOf(false) }

    val activeFilterCount = remember(region, sort, provider, category) {
        var count = 0
        if (region != SkinStoreRegion.GLOBAL) count++
        if (sort != SkinStoreSort.TRENDING) count++
        if (provider != SkinStoreProvider.ALL) count++
        if (category != SkinStoreCategory.ALL) count++
        count
    }
    val providerOptions = remember {
        listOf(
            SkinStoreProvider.ALL to R.string.skin_store_provider_all,
            SkinStoreProvider.MINESKIN_V2 to R.string.skin_store_provider_mineskin_v2,
            SkinStoreProvider.CRAFTY_GG to R.string.skin_store_provider_crafty,
            SkinStoreProvider.SKINMC to R.string.skin_store_provider_skinmc,
            SkinStoreProvider.MINESKIN_V1 to R.string.skin_store_provider_mineskin_v1,
            SkinStoreProvider.LABY to R.string.skin_store_provider_laby,
            SkinStoreProvider.MOJANG to R.string.skin_store_provider_mojang
        )
    }
    val categoryOptions = remember {
        listOf(
            SkinStoreCategory.ALL to (R.string.skin_store_cat_all to NuxColors.ForestGreen),
            SkinStoreCategory.HD to (R.string.skin_store_cat_hd to Color(0xFFF59E0B)),
            SkinStoreCategory.ANIME to (R.string.skin_store_cat_anime to Color(0xFFEC4899)),
            SkinStoreCategory.MONSTERS to (R.string.skin_store_cat_monsters to Color(0xFFEF4444)),
            SkinStoreCategory.HEROES to (R.string.skin_store_cat_heroes to Color(0xFF3B82F6)),
            SkinStoreCategory.CUTE to (R.string.skin_store_cat_cute to Color(0xFFA855F7)),
            SkinStoreCategory.GAMING to (R.string.skin_store_cat_gaming to Color(0xFF06B6D4))
        )
    }

    // Interactive 3D Canvas preview state for marketplace items
    var previewItem by remember { mutableStateOf<SkinStoreItem?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingPreview by remember { mutableStateOf(false) }
    var showFull3DDialog by remember { mutableStateOf(false) }
    var inlineAutoRotate by remember { mutableStateOf(true) }
    var inlineSpinSpeed by remember { mutableFloatStateOf(1.0f) }
    var inlineSpinDirection by remember { mutableIntStateOf(1) }
    var inlineAnim by remember { mutableStateOf(SkinAnim3D.HERO) }
    val previewCapeBitmap = remember(capeBitmap) {
        capeBitmap?.takeIf { !it.isRecycled } ?: SkinUtils.createPresetCape("anniversary_15")
    }
    var inlineShowCape by remember(capeBitmap, initialShowCape) { mutableStateOf(initialShowCape && previewCapeBitmap != null) }
    var activePortalTab by remember { mutableStateOf<InAppPortalTab?>(null) }
    LaunchedEffect(Unit) {
        UnifiedProviderRegistry.ensureLoaded(context)
    }
    val liveProviders by UnifiedProviderRegistry.providers.collectAsStateWithLifecycle()
    val skinPortals = remember(liveProviders) { SkinStoreService.allConnectedPortals() }
    val skinPortalTabs = remember(skinPortals) {
        skinPortals.map { p ->
            InAppPortalTab(id = p.id, name = p.name, url = p.url, badge = p.badge)
        }
    }
    var showSkinProviderSync by remember { mutableStateOf(false) }

    // Debounce live search query
    LaunchedEffect(searchText) {
        delay(450L)
        activeQuery = searchText.trim()
    }

    // Fetch live skins whenever region, provider, category, sort, query, or manual refresh changes
    LaunchedEffect(region, provider, category, sort, activeQuery, reloadNonce) {
        isLoading = true
        errorMessage = null
        val res = SkinStoreService.fetchSkins(
            region = region,
            provider = provider,
            category = category,
            query = activeQuery,
            sort = sort,
            afterCursor = null
        )
        res.fold(
            onSuccess = { page ->
                items = page.items
                nextCursor = page.nextCursor
                activeProviderLabel = page.activeProvider
                usedFallback = page.usedFallback
                errorMessage = null
                if (page.items.isNotEmpty() && (previewItem == null || page.items.none { it.id == previewItem?.id })) {
                    previewItem = page.items.first()
                }
            },
            onFailure = { err ->
                items = emptyList()
                nextCursor = null
                usedFallback = false
                errorMessage = err.message
            }
        )
        isLoading = false
    }

    // Fetch full skin texture bitmap whenever previewItem changes
    LaunchedEffect(previewItem?.skinTextureUrl) {
        val target = previewItem
        if (target == null) {
            previewBitmap = null
            return@LaunchedEffect
        }
        isLoadingPreview = true
        previewBitmap = SkinStoreService.loadFullSkinBitmap(target)
        isLoadingPreview = false
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(NuxColors.SurfaceInput)
            .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(10.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Row 1: Compact title + inline live connection indicator + accessible refresh button
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(NuxColors.ForestGreen.copy(alpha = 0.18f))
                        .border(0.8.dp, NuxColors.ForestGreen.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Public,
                        contentDescription = null,
                        tint = NuxColors.SageGreen,
                        modifier = Modifier.size(14.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.skin_store_title),
                    color = NuxColors.DarkGray,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusColor = when {
                    isLoading -> NuxColors.SkyBlueDark
                    usedFallback -> Color(0xFFD97706)
                    else -> NuxColors.ForestGreen
                }
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(statusColor.copy(alpha = 0.16f))
                        .border(0.75.dp, statusColor.copy(alpha = 0.48f), CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = if (!isLoading && items.isNotEmpty()) {
                            "$activeProviderLabel · ${items.size}"
                        } else {
                            stringResource(R.string.skin_store_live_badge)
                        },
                        color = if (usedFallback) Color(0xFFD97706) else NuxColors.SageGreen,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AmberUi.Surface)
                    .border(NuxSizes.BorderWidth, NuxColors.CardBorder, CircleShape)
                    .clickable(enabled = !isLoading) { reloadNonce++ }
                    .testTag("skin_store_refresh_btn"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.skin_store_refresh),
                    tint = NuxColors.SageGreen,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Row 2: Search input + collapsible Filters toggle button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(AmberUi.Surface.copy(alpha = 0.92f))
                    .border(1.dp, AmberUi.BorderStrong.copy(alpha = 0.55f), RoundedCornerShape(11.dp))
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = NuxColors.GrayNeutral,
                    modifier = Modifier.size(15.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchText.isEmpty()) {
                        Text(
                            text = stringResource(R.string.skin_store_search_hint),
                            color = NuxColors.GrayNeutral,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchText,
                        onValueChange = { searchText = it },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = NuxColors.DarkGray,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        cursorBrush = SolidColor(NuxColors.ForestGreen),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                activeQuery = searchText.trim()
                                reloadNonce++
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("skin_store_search_input")
                    )
                }
                if (searchText.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable {
                                searchText = ""
                                activeQuery = ""
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.common_close),
                            tint = NuxColors.GrayNeutral,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            val filterHighlighted = filtersExpanded || activeFilterCount > 0
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .height(40.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        if (filterHighlighted) NuxColors.ForestGreen.copy(alpha = 0.24f)
                        else AmberUi.Surface.copy(alpha = 0.92f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (filterHighlighted) NuxColors.ForestGreen else AmberUi.BorderStrong.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(11.dp)
                    )
                    .clickable { filtersExpanded = !filtersExpanded }
                    .padding(horizontal = 10.dp)
                    .testTag("skin_store_filters_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = if (filterHighlighted) NuxColors.SageGreen else NuxColors.GrayNeutral,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (activeFilterCount > 0) {
                        stringResource(R.string.skin_store_filters_active_count, activeFilterCount)
                    } else {
                        stringResource(R.string.skin_store_filters_btn)
                    },
                    color = if (filterHighlighted) NuxColors.SageGreen else NuxColors.DarkGray,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Icon(
                    imageVector = if (filtersExpanded) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (filterHighlighted) NuxColors.SageGreen else NuxColors.GrayNeutral,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Quick compact summary strip ONLY when filters are collapsed and non-default
        AnimatedVisibility(
            visible = !filtersExpanded && activeFilterCount > 0,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (region != SkinStoreRegion.GLOBAL) {
                    StoreCategoryPill(
                        label = stringResource(R.string.skin_store_vietnam),
                        selected = true,
                        accentColor = Color(0xFFDC2626),
                        onClick = { region = SkinStoreRegion.GLOBAL }
                    )
                }
                if (sort != SkinStoreSort.TRENDING) {
                    StoreCategoryPill(
                        label = stringResource(R.string.skin_store_newest),
                        selected = true,
                        accentColor = NuxColors.SkyBlueDark,
                        onClick = { sort = SkinStoreSort.TRENDING }
                    )
                }
                if (provider != SkinStoreProvider.ALL) {
                    val provLabel = providerOptions.firstOrNull { it.first == provider }?.second
                    if (provLabel != null) {
                        StoreCategoryPill(
                            label = stringResource(provLabel),
                            selected = true,
                            accentColor = NuxColors.SkyBlueDark,
                            onClick = { provider = SkinStoreProvider.ALL }
                        )
                    }
                }
                if (category != SkinStoreCategory.ALL) {
                    val catMeta = categoryOptions.firstOrNull { it.first == category }?.second
                    if (catMeta != null) {
                        StoreCategoryPill(
                            label = stringResource(catMeta.first),
                            selected = true,
                            accentColor = catMeta.second,
                            onClick = { category = SkinStoreCategory.ALL }
                        )
                    }
                }
                StoreCategoryPill(
                    label = stringResource(R.string.skin_store_filters_clear),
                    selected = false,
                    accentColor = Color(0xFFEF4444),
                    onClick = {
                        region = SkinStoreRegion.GLOBAL
                        sort = SkinStoreSort.TRENDING
                        provider = SkinStoreProvider.ALL
                        category = SkinStoreCategory.ALL
                    },
                    modifier = Modifier.testTag("skin_store_filters_quick_clear")
                )
            }
        }

        // Collapsible organized Filter Card (Region & Sort, Provider, Category, Player hint)
        AnimatedVisibility(
            visible = filtersExpanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(AmberUi.Surface.copy(alpha = 0.72f))
                    .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(9.dp))
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.skin_store_region_sort_label),
                        color = NuxColors.GrayNeutral,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (activeFilterCount > 0) {
                        Text(
                            text = stringResource(R.string.skin_store_filters_clear),
                            color = Color(0xFFEF4444),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .clickable {
                                    region = SkinStoreRegion.GLOBAL
                                    sort = SkinStoreSort.TRENDING
                                    provider = SkinStoreProvider.ALL
                                    category = SkinStoreCategory.ALL
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                .testTag("skin_store_filters_clear_btn")
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StoreFilterChip(
                        label = stringResource(R.string.skin_store_global),
                        selected = region == SkinStoreRegion.GLOBAL,
                        accentColor = NuxColors.ForestGreen,
                        onClick = { region = SkinStoreRegion.GLOBAL },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("skin_store_region_global")
                    )
                    StoreFilterChip(
                        label = stringResource(R.string.skin_store_vietnam),
                        selected = region == SkinStoreRegion.VIETNAM,
                        accentColor = Color(0xFFDC2626),
                        onClick = { region = SkinStoreRegion.VIETNAM },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("skin_store_region_vietnam")
                    )
                    StoreFilterChip(
                        label = stringResource(R.string.skin_store_trending),
                        selected = sort == SkinStoreSort.TRENDING,
                        accentColor = NuxColors.SkyBlueDark,
                        onClick = { sort = SkinStoreSort.TRENDING },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("skin_store_sort_trending")
                    )
                    StoreFilterChip(
                        label = stringResource(R.string.skin_store_newest),
                        selected = sort == SkinStoreSort.NEWEST,
                        accentColor = NuxColors.SkyBlueDark,
                        onClick = { sort = SkinStoreSort.NEWEST },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("skin_store_sort_newest")
                    )
                }

                // Multi-Provider Live API Selector
                Text(
                    text = stringResource(R.string.skin_store_provider_label),
                    color = NuxColors.GrayNeutral,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    providerOptions.forEach { (prov, labelRes) ->
                        StoreCategoryPill(
                            label = stringResource(labelRes),
                            selected = provider == prov,
                            accentColor = NuxColors.SkyBlueDark,
                            onClick = { provider = prov },
                            modifier = Modifier.testTag("skin_store_provider_${prov.name.lowercase()}")
                        )
                    }
                }

                // Scrollable Category Filter Bar
                Text(
                    text = stringResource(R.string.skin_store_category_label),
                    color = NuxColors.GrayNeutral,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    categoryOptions.forEach { (cat, meta) ->
                        val (labelRes, accent) = meta
                        StoreCategoryPill(
                            label = stringResource(labelRes),
                            selected = category == cat,
                            accentColor = accent,
                            onClick = { category = cat },
                            modifier = Modifier.testTag("skin_store_cat_${cat.name.lowercase()}")
                        )
                    }
                }

                if (provider == SkinStoreProvider.LABY || provider == SkinStoreProvider.MOJANG || provider == SkinStoreProvider.SKINMC) {
                    Text(
                        text = stringResource(R.string.skin_store_player_hint),
                        color = NuxColors.GrayNeutral,
                        fontSize = 8.sp,
                        lineHeight = 11.sp
                    )
                }
            }
        }

        // Inline Interactive 3D Canvas Preview for selected marketplace item
        previewItem?.let { current ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(AmberUi.Surface)
                    .border(1.dp, NuxColors.ForestGreen.copy(alpha = 0.45f), RoundedCornerShape(9.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InteractiveSkin3DCanvas(
                    skinBitmap = previewBitmap,
                    isSlim = current.isSlim,
                    capeBitmap = previewCapeBitmap,
                    showCape = inlineShowCape,
                    onShowCapeToggle = if (previewCapeBitmap != null) {
                        { inlineShowCape = !inlineShowCape }
                    } else null,
                    animation = inlineAnim,
                    autoRotate = inlineAutoRotate,
                    spinSpeed = inlineSpinSpeed,
                    spinDirection = inlineSpinDirection,
                    onAutoRotateToggle = { inlineAutoRotate = !inlineAutoRotate },
                    onSpinSpeedChange = { inlineSpinSpeed = it },
                    onSpinDirectionToggle = { inlineSpinDirection = -inlineSpinDirection },
                    onAnimationChange = { inlineAnim = it },
                    showControls = false,
                    modifier = Modifier
                        .width(96.dp)
                        .height(126.dp)
                        .testTag("skin_store_inline_3d_canvas")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ViewInAr,
                            contentDescription = null,
                            tint = NuxColors.SageGreen,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = stringResource(R.string.skin_store_3d_title),
                            color = NuxColors.SageGreen,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Text(
                        text = current.name,
                        color = NuxColors.DarkGray,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val resTag = previewBitmap?.let {
                            if (it.width > 64) "${it.width}×${it.height} HD" else "${it.width}×${it.height}"
                        }
                        if (resTag != null) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        if (resTag.contains("HD")) Color(0xFFF59E0B).copy(alpha = 0.2f)
                                        else NuxColors.SurfaceInput
                                    )
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = resTag,
                                    color = if (resTag.contains("HD")) Color(0xFFF59E0B) else NuxColors.GrayNeutral,
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = if (current.isSlim) {
                                stringResource(R.string.skin_store_slim)
                            } else {
                                stringResource(R.string.skin_store_classic)
                            },
                            color = NuxColors.GrayNeutral,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = stringResource(R.string.skin_store_3d_hint),
                        color = NuxColors.GrayNeutral,
                        fontSize = 8.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (inlineAutoRotate) NuxColors.ForestGreen.copy(alpha = 0.22f)
                                    else NuxColors.SurfaceInput
                                )
                                .border(
                                    width = if (inlineAutoRotate) 1.dp else NuxSizes.BorderWidth,
                                    color = if (inlineAutoRotate) NuxColors.ForestGreen else NuxColors.CardBorder,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { inlineAutoRotate = !inlineAutoRotate }
                                .testTag("skin_store_inline_spin_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (inlineAutoRotate) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = stringResource(
                                    if (inlineAutoRotate) R.string.skin_3d_spin_pause else R.string.skin_3d_spin_play
                                ),
                                tint = if (inlineAutoRotate) NuxColors.SageGreen else NuxColors.DarkGray,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NuxColors.SurfaceInput)
                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(8.dp))
                                .clickable { inlineSpinDirection = -inlineSpinDirection }
                                .testTag("skin_store_inline_spin_reverse"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (inlineSpinDirection > 0) Icons.Outlined.RotateRight else Icons.Outlined.RotateLeft,
                                contentDescription = stringResource(R.string.skin_3d_spin_reverse),
                                tint = NuxColors.DarkGray,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        val speedLabel = when {
                            inlineSpinSpeed < 0.75f -> "0.5×"
                            inlineSpinSpeed > 1.5f -> "2×"
                            else -> "1×"
                        }
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NuxColors.SurfaceInput)
                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    inlineSpinSpeed = when {
                                        inlineSpinSpeed < 0.75f -> 1.0f
                                        inlineSpinSpeed < 1.5f -> 2.0f
                                        else -> 0.5f
                                    }
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("skin_store_inline_spin_speed"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = speedLabel,
                                color = NuxColors.SageGreen,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }

                        if (previewCapeBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (inlineShowCape) Color(0xFFA855F7).copy(alpha = 0.28f)
                                        else NuxColors.SurfaceInput
                                    )
                                    .border(
                                        width = if (inlineShowCape) 1.dp else NuxSizes.BorderWidth,
                                        color = if (inlineShowCape) Color(0xFFA855F7) else NuxColors.CardBorder,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable { inlineShowCape = !inlineShowCape }
                                    .testTag("skin_store_inline_cape_toggle"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Checkroom,
                                    contentDescription = stringResource(
                                        if (inlineShowCape) R.string.skin_3d_cape_off else R.string.skin_3d_cape_on
                                    ),
                                    tint = if (inlineShowCape) Color(0xFFD8B4FE) else NuxColors.DarkGray,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        val animOrder = listOf(
                            SkinAnim3D.IDLE to R.string.wardrobe_anim_idle,
                            SkinAnim3D.BREATHE to R.string.wardrobe_anim_breathe,
                            SkinAnim3D.LOOK_AROUND to R.string.wardrobe_anim_look,
                            SkinAnim3D.HERO to R.string.wardrobe_anim_hero,
                            SkinAnim3D.FLOAT to R.string.wardrobe_anim_float,
                            SkinAnim3D.WALK to R.string.wardrobe_anim_walk,
                            SkinAnim3D.RUN to R.string.wardrobe_anim_run,
                            SkinAnim3D.WAVE to R.string.wardrobe_anim_wave
                        )
                        val activeAnimIdx = animOrder.indexOfFirst { it.first == inlineAnim }.coerceAtLeast(0)
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NuxColors.SurfaceInput)
                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(8.dp))
                                .clickable {
                                    inlineAnim = animOrder[(activeAnimIdx + 1) % animOrder.size].first
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("skin_store_inline_anim_cycle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(animOrder[activeAnimIdx].second),
                                color = NuxColors.DarkGray,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(NuxColors.ForestGreen)
                                .clickable(enabled = !isApplying && previewBitmap != null) {
                                    onSelectSkin(current)
                                }
                                .padding(horizontal = 8.dp)
                                .testTag("skin_store_inline_apply_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.skin_store_3d_apply_btn),
                                color = NuxColors.DarkGray,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(NuxColors.SurfaceInput)
                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(7.dp))
                                .clickable { showFull3DDialog = true }
                                .testTag("skin_store_expand_3d_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInFull,
                                contentDescription = stringResource(R.string.skin_store_3d_expand),
                                tint = NuxColors.DarkGray,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // Body state
        when {
            isLoading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AmberSpinner(
                        modifier = Modifier.size(16.dp),
                        color = NuxColors.ForestGreen,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.skin_store_loading),
                        color = NuxColors.GrayNeutral,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            errorMessage != null && items.isEmpty() -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.skin_store_error),
                        color = AmberUi.Danger,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(NuxColors.ForestGreen)
                            .clickable { reloadNonce++ }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag("skin_store_retry_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.skin_store_retry),
                            color = NuxColors.DarkGray,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            items.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.skin_store_empty),
                        color = NuxColors.GrayNeutral,
                        fontSize = 10.sp
                    )
                }
            }

            else -> {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val colCount = when {
                        maxWidth < 360.dp -> 3
                        maxWidth < 520.dp -> 4
                        maxWidth < 700.dp -> 5
                        else -> 6
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        items.chunked(colCount).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowItems.forEach { skin ->
                                    SkinStoreCard(
                                        item = skin,
                                        selected = selectedSkinId == skin.id || previewItem?.id == skin.id,
                                        enabled = !isApplying,
                                        onClick = {
                                            previewItem = skin
                                            showFull3DDialog = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(colCount - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }

                    if (nextCursor != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AmberUi.Surface)
                                .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(8.dp))
                                .clickable(enabled = !isLoadingMore) {
                                    val cursor = nextCursor ?: return@clickable
                                    scope.launch {
                                        isLoadingMore = true
                                        val res = SkinStoreService.fetchSkins(
                                            region = region,
                                            provider = provider,
                                            category = category,
                                            query = activeQuery,
                                            sort = sort,
                                            afterCursor = cursor
                                        )
                                        res.onSuccess { page ->
                                            items = (items + page.items).distinctBy { it.id }
                                            nextCursor = page.nextCursor
                                            activeProviderLabel = page.activeProvider
                                        }
                                        isLoadingMore = false
                                    }
                                }
                                .padding(vertical = 6.dp)
                                .testTag("skin_store_load_more_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isLoadingMore) {
                                AmberSpinner(
                                    modifier = Modifier.size(14.dp),
                                    color = NuxColors.ForestGreen,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.skin_store_load_more),
                                    color = NuxColors.SageGreen,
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

        // Connected Global & Vietnam Skin Websites bar
        Spacer(modifier = Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.skin_store_web_stores_title),
                color = NuxColors.GrayNeutral,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 28.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(NuxColors.SkyBlueDark.copy(alpha = 0.2f))
                    .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                    .clickable { showSkinProviderSync = true }
                    .padding(horizontal = 7.dp, vertical = 3.dp)
                    .testTag("skin_store_sync_providers_btn"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudSync,
                    contentDescription = stringResource(R.string.provider_sync_btn),
                    tint = NuxColors.SkyBlueDark,
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = stringResource(R.string.provider_sync_btn),
                    color = NuxColors.DarkGray,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            skinPortals.forEach { portal ->
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberUi.Surface)
                        .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(8.dp))
                        .clickable {
                            activePortalTab = InAppPortalTab(
                                id = portal.id,
                                name = portal.name,
                                url = portal.url,
                                badge = portal.badge
                            )
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                        .testTag("skin_portal_${portal.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInBrowser,
                        contentDescription = null,
                        tint = NuxColors.SkyBlueDark,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = portal.name,
                        color = NuxColors.DarkGray,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(NuxColors.SkyBlueDark.copy(alpha = 0.16f))
                            .padding(horizontal = 3.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = portal.badge,
                            color = NuxColors.SkyBlueDark,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }

    if (showFull3DDialog) {
        val current = previewItem
        if (current != null) {
            SkinStore3DPreviewDialog(
                item = current,
                skinBitmap = previewBitmap,
                capeBitmap = previewCapeBitmap,
                initialShowCape = inlineShowCape,
                isLoadingBitmap = isLoadingPreview,
                isApplying = isApplying,
                onDismiss = { showFull3DDialog = false },
                onApply = {
                    showFull3DDialog = false
                    onSelectSkin(current)
                },
                onApplyCustomBitmap = onApplyCustomSkinBitmap?.let { cb ->
                    { bmp ->
                        showFull3DDialog = false
                        cb(current, bmp)
                    }
                }
            )
        }
    }

    activePortalTab?.let { portal ->
        InAppWebPortalDialog(
            initialPortal = portal,
            portalTabs = skinPortalTabs,
            accentColor = NuxColors.SkyBlueDark,
            onDismiss = { activePortalTab = null }
        )
    }

    if (showSkinProviderSync) {
        ProviderSyncDialog(
            initialCategory = ProviderCategory.SKIN,
            onDismiss = { showSkinProviderSync = false }
        )
    }
}

@Composable
private fun StoreFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 30.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) accentColor.copy(alpha = 0.2f) else AmberUi.Surface)
            .border(
                width = if (selected) 1.dp else NuxSizes.BorderWidth,
                color = if (selected) accentColor else NuxColors.CardBorder,
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accentColor else NuxColors.GrayNeutral,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun StoreCategoryPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 28.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) accentColor.copy(alpha = 0.22f) else AmberUi.Surface)
            .border(
                width = if (selected) 1.dp else NuxSizes.BorderWidth,
                color = if (selected) accentColor else NuxColors.CardBorder,
                shape = RoundedCornerShape(20.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accentColor else NuxColors.DarkGray.copy(alpha = 0.85f),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun SkinStoreCard(
    item: SkinStoreItem,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val preview by produceState<SkinHeadPreview?>(initialValue = null, key1 = item.skinTextureUrl) {
        value = SkinStoreService.loadHeadPreview(item)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) NuxColors.YellowPale else AmberUi.Surface)
            .border(
                width = if (selected) 1.5.dp else NuxSizes.BorderWidth,
                color = if (selected) NuxColors.ForestGreen else NuxColors.CardBorder,
                shape = RoundedCornerShape(7.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(5.dp))
                .background(NuxColors.SurfaceInput),
            contentAlignment = Alignment.Center
        ) {
            val loaded = preview
            if (loaded != null) {
                Image(
                    bitmap = loaded.head,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.None,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AmberSpinner(
                    modifier = Modifier.size(14.dp),
                    color = NuxColors.GrayNeutral,
                    strokeWidth = 1.5.dp
                )
            }

            // HD badge (top-left) when texture resolution exceeds 64px
            if (loaded?.isHd == true) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(2.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFD97706))
                        .padding(horizontal = 3.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = stringResource(R.string.skin_store_hd_badge),
                        color = Color.White,
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }

            // Small variant badge (top-right)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            ) {
                Text(
                    text = if (item.isPlayerLookup) {
                        stringResource(R.string.skin_store_player_tag)
                    } else if (item.isSlim) {
                        stringResource(R.string.skin_store_slim)
                    } else {
                        stringResource(R.string.skin_store_classic)
                    },
                    color = Color.White,
                    fontSize = 6.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            // Subtle 3D cube badge (bottom-right)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f))
                    .padding(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ViewInAr,
                    contentDescription = stringResource(R.string.skin_store_3d_title),
                    tint = Color.White,
                    modifier = Modifier.size(9.dp)
                )
            }
        }

        Text(
            text = item.name,
            color = if (selected) NuxColors.SageGreen else NuxColors.DarkGray,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        if (item.views > 0L) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Visibility,
                    contentDescription = null,
                    tint = NuxColors.GrayNeutral,
                    modifier = Modifier.size(9.dp)
                )
                Text(
                    text = formatCompactViews(item.views),
                    color = NuxColors.GrayNeutral,
                    fontSize = 7.5.sp,
                    maxLines = 1
                )
            }
        } else {
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

private fun formatCompactViews(views: Long): String = when {
    views >= 1_000_000L -> String.format("%.1fM", views / 1_000_000f)
    views >= 1_000L -> String.format("%.1fK", views / 1_000f)
    else -> views.toString()
}

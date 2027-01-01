package com.aistudio.novacraft.launcher.ui.dialogs

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.aistudio.novacraft.launcher.core.store.ProviderCategory
import com.aistudio.novacraft.launcher.core.store.ProviderKind
import com.aistudio.novacraft.launcher.core.store.ProviderRegion
import com.aistudio.novacraft.launcher.core.store.UnifiedProviderEntry
import com.aistudio.novacraft.launcher.core.store.UnifiedProviderRegistry
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.components.NuxDialog
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import kotlinx.coroutines.launch

/**
 * In-app Global & Vietnam unlimited provider manager & real-time health sync dialog
 * for Skins, Capes, and Servers. All portals open directly inside [InAppWebPortalDialog].
 */
@Composable
fun ProviderSyncDialog(
    initialCategory: ProviderCategory? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        UnifiedProviderRegistry.ensureLoaded(context)
    }

    val allProviders by UnifiedProviderRegistry.providers.collectAsStateWithLifecycle()
    val healthMap by UnifiedProviderRegistry.healthMap.collectAsStateWithLifecycle()
    val savedFeedUrl by UnifiedProviderRegistry.lastFeedUrl.collectAsStateWithLifecycle()

    var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
    var isChecking by remember { mutableStateOf(false) }
    var isSyncingFeed by remember { mutableStateOf(false) }
    var showAddForm by remember { mutableStateOf(false) }

    var feedUrlInput by remember(savedFeedUrl) { mutableStateOf(savedFeedUrl) }

    var newName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var newCategory by remember(initialCategory) { mutableStateOf(initialCategory ?: ProviderCategory.SKIN) }
    var newKind by remember { mutableStateOf(ProviderKind.PORTAL) }
    var newRegion by remember { mutableStateOf(ProviderRegion.VIETNAM) }

    var activePortalTab by remember { mutableStateOf<InAppPortalTab?>(null) }

    val filteredProviders = remember(allProviders, selectedCategory) {
        if (selectedCategory == null) allProviders else allProviders.filter { it.category == selectedCategory }
    }

    val openPortalInApp: (UnifiedProviderEntry) -> Unit = { entry ->
        val safeProbe = entry.url
            .replace("{address}", "mc.hypixel.net")
            .replace("{username}", "Notch")
            .replace("{query}", "steve")
        activePortalTab = InAppPortalTab(
            id = entry.id,
            name = entry.name,
            url = safeProbe,
            badge = entry.badge.ifBlank { entry.region.id }
        )
    }

    val runCheckAll: () -> Unit = {
        if (!isChecking) {
            scope.launch {
                isChecking = true
                val summary = UnifiedProviderRegistry.syncAllHealth(context, selectedCategory)
                isChecking = false
                Toast.makeText(
                    context,
                    context.getString(
                        R.string.provider_sync_health_result,
                        summary.onlineCount,
                        summary.totalChecked
                    ),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val runFeedSync: () -> Unit = {
        val url = feedUrlInput.trim()
        if (!isSyncingFeed && url.isNotBlank()) {
            scope.launch {
                isSyncingFeed = true
                UnifiedProviderRegistry.syncRemoteFeed(context, url).fold(
                    onSuccess = { added ->
                        Toast.makeText(
                            context,
                            context.getString(R.string.provider_sync_feed_result, added),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onFailure = { err ->
                        Toast.makeText(
                            context,
                            err.message ?: "Failed to sync feed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
                isSyncingFeed = false
            }
        }
    }

    val saveCustomProvider: () -> Unit = {
        UnifiedProviderRegistry.addCustomProvider(
            context = context,
            name = newName,
            rawUrl = newUrl,
            category = newCategory,
            kind = newKind,
            region = newRegion
        ).fold(
            onSuccess = {
                Toast.makeText(
                    context,
                    context.getString(R.string.provider_sync_added),
                    Toast.LENGTH_SHORT
                ).show()
                newName = ""
                newUrl = ""
                showAddForm = false
            },
            onFailure = { err ->
                Toast.makeText(
                    context,
                    err.message ?: "Invalid provider URL",
                    Toast.LENGTH_SHORT
                ).show()
            }
        )
    }

    BackHandler {
        if (activePortalTab != null) activePortalTab = null else onDismiss()
    }

    NuxDialog(
        onDismissRequest = onDismiss,
        fillMaxHeight = true,
        compact = true,
        modifier = Modifier
            .widthIn(max = 780.dp)
            .testTag("provider_sync_dialog")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(NuxColors.SkyBlueDark.copy(alpha = 0.22f))
                        .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.5f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudSync,
                        contentDescription = null,
                        tint = NuxColors.SkyBlueDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.provider_sync_title),
                        color = AmberUi.Text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.provider_sync_subtitle),
                        color = AmberUi.TextDim,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Live Check All button
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(NuxColors.ForestGreen.copy(alpha = 0.24f))
                        .border(1.dp, NuxColors.ForestGreen.copy(alpha = 0.6f), RoundedCornerShape(9.dp))
                        .clickable(enabled = !isChecking) { runCheckAll() }
                        .padding(horizontal = 10.dp)
                        .testTag("provider_sync_check_all_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isChecking) {
                        AmberSpinner(modifier = Modifier.size(13.dp), color = NuxColors.SageGreen, strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            tint = NuxColors.SageGreen,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = stringResource(
                            if (isChecking) R.string.provider_sync_checking else R.string.provider_sync_check_all
                        ),
                        color = AmberUi.Text,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                // Toggle Add Provider button
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (showAddForm) AmberUi.AccentSoft.copy(alpha = 0.24f) else AmberUi.Surface)
                        .border(1.dp, if (showAddForm) AmberUi.AccentSoft else AmberUi.Border, RoundedCornerShape(9.dp))
                        .clickable { showAddForm = !showAddForm }
                        .padding(horizontal = 9.dp)
                        .testTag("provider_sync_add_toggle_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = if (showAddForm) Icons.Outlined.Close else Icons.Outlined.Add,
                        contentDescription = null,
                        tint = AmberUi.Text,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.provider_sync_add_toggle),
                        color = AmberUi.Text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("provider_sync_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(android.R.string.cancel),
                        tint = AmberUi.TextDim,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Remote HTTPS JSON Feed sync bar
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
                Icon(
                    imageVector = Icons.Outlined.Sync,
                    contentDescription = null,
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(15.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (feedUrlInput.isBlank()) {
                        Text(
                            text = stringResource(R.string.provider_sync_feed_hint),
                            color = AmberUi.TextDim,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = feedUrlInput,
                        onValueChange = { feedUrlInput = it },
                        singleLine = true,
                        textStyle = TextStyle(color = AmberUi.Text, fontSize = 11.sp),
                        cursorBrush = SolidColor(AmberUi.AccentSoft),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                        keyboardActions = KeyboardActions(onGo = { runFeedSync() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("provider_sync_feed_input")
                    )
                }
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(NuxColors.SkyBlueDark.copy(alpha = 0.28f))
                        .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.65f), RoundedCornerShape(7.dp))
                        .clickable(enabled = !isSyncingFeed && feedUrlInput.isNotBlank()) { runFeedSync() }
                        .padding(horizontal = 10.dp)
                        .testTag("provider_sync_feed_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (isSyncingFeed) {
                        AmberSpinner(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 2.dp)
                    }
                    Text(
                        text = stringResource(R.string.provider_sync_feed_btn),
                        color = AmberUi.Text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            // Collapsible Add Unlimited Custom Provider form
            AnimatedVisibility(visible = showAddForm) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(AmberUi.SurfaceRaised)
                        .border(1.dp, AmberUi.AccentSoft.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CompactFieldBox(
                            value = newName,
                            onValueChange = { newName = it },
                            placeholder = stringResource(R.string.provider_sync_name_hint),
                            modifier = Modifier
                                .weight(0.42f)
                                .testTag("provider_sync_new_name")
                        )
                        CompactFieldBox(
                            value = newUrl,
                            onValueChange = { newUrl = it },
                            placeholder = stringResource(R.string.provider_sync_url_hint),
                            modifier = Modifier
                                .weight(0.58f)
                                .testTag("provider_sync_new_url")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            ProviderCategory.SKIN to R.string.provider_sync_skins,
                            ProviderCategory.CAPE to R.string.provider_sync_capes,
                            ProviderCategory.SERVER to R.string.provider_sync_servers,
                            ProviderCategory.LOADER to R.string.provider_sync_loaders
                        ).forEach { (cat, res) ->
                            SyncChip(
                                label = stringResource(res),
                                selected = newCategory == cat,
                                accent = NuxColors.ForestGreen,
                                onClick = { newCategory = cat }
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        listOf(
                            ProviderKind.PORTAL to R.string.provider_sync_kind_portal,
                            ProviderKind.API to R.string.provider_sync_kind_api
                        ).forEach { (kind, res) ->
                            SyncChip(
                                label = stringResource(res),
                                selected = newKind == kind,
                                accent = NuxColors.SkyBlueDark,
                                onClick = { newKind = kind }
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        listOf(
                            ProviderRegion.VIETNAM to "VN",
                            ProviderRegion.GLOBAL to "GLOBAL"
                        ).forEach { (reg, label) ->
                            SyncChip(
                                label = label,
                                selected = newRegion == reg,
                                accent = if (reg == ProviderRegion.VIETNAM) Color(0xFFEF4444) else Color(0xFFA855F7),
                                onClick = { newRegion = reg }
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(NuxColors.ForestGreen)
                                .clickable { saveCustomProvider() }
                                .padding(horizontal = 12.dp)
                                .testTag("provider_sync_save_btn"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.provider_sync_save),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Category Filter Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabs: List<Triple<ProviderCategory?, Int, Int>> = listOf(
                    Triple(null, R.string.provider_sync_all, allProviders.size),
                    Triple(ProviderCategory.SKIN, R.string.provider_sync_skins, allProviders.count { it.category == ProviderCategory.SKIN }),
                    Triple(ProviderCategory.CAPE, R.string.provider_sync_capes, allProviders.count { it.category == ProviderCategory.CAPE }),
                    Triple(ProviderCategory.SERVER, R.string.provider_sync_servers, allProviders.count { it.category == ProviderCategory.SERVER }),
                    Triple(ProviderCategory.LOADER, R.string.provider_sync_loaders, allProviders.count { it.category == ProviderCategory.LOADER })
                )
                tabs.forEach { (cat, labelRes, count) ->
                    val selected = selectedCategory == cat
                    SyncChip(
                        label = "${stringResource(labelRes)} ($count)",
                        selected = selected,
                        accent = NuxColors.SkyBlueDark,
                        onClick = { selectedCategory = cat },
                        modifier = Modifier.testTag("provider_sync_tab_${cat?.id ?: "all"}")
                    )
                }
            }

            // Provider list
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(filteredProviders, key = { it.id }) { entry ->
                    val health = healthMap[entry.id]
                    val dotColor = when {
                        health == null -> AmberUi.TextDim.copy(alpha = 0.5f)
                        health.reachable -> Color(0xFF22C55E)
                        else -> Color(0xFFEF4444)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(AmberUi.Surface)
                            .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                            .padding(horizontal = 9.dp, vertical = 6.dp)
                            .testTag("provider_item_${entry.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = entry.name,
                                    color = if (entry.enabled) AmberUi.Text else AmberUi.TextDim,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                MiniTag(
                                    text = entry.region.id,
                                    color = if (entry.region == ProviderRegion.VIETNAM) Color(0xFFEF4444) else NuxColors.SkyBlueDark
                                )
                                MiniTag(
                                    text = if (entry.kind == ProviderKind.API) "API" else "Web",
                                    color = if (entry.kind == ProviderKind.API) Color(0xFFA855F7) else NuxColors.ForestGreen
                                )
                                if (health != null) {
                                    Text(
                                        text = if (health.reachable) "${health.latencyMs} ms"
                                        else stringResource(R.string.provider_sync_offline),
                                        color = if (health.reachable) Color(0xFF4ADE80) else Color(0xFFF87171),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                text = entry.url,
                                color = AmberUi.TextDim,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (entry.kind == ProviderKind.PORTAL) {
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(NuxColors.SkyBlueDark.copy(alpha = 0.2f))
                                    .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.5f), RoundedCornerShape(7.dp))
                                    .clickable { openPortalInApp(entry) }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.OpenInBrowser,
                                    contentDescription = null,
                                    tint = NuxColors.SkyBlueDark,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = stringResource(R.string.provider_sync_open),
                                    color = AmberUi.Text,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }

                        Switch(
                            checked = entry.enabled,
                            onCheckedChange = { checked ->
                                UnifiedProviderRegistry.toggleProvider(context, entry.id, checked)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = NuxColors.ForestGreen
                            )
                        )

                        if (!entry.builtIn) {
                            IconButton(
                                onClick = {
                                    UnifiedProviderRegistry.removeCustomProvider(context, entry.id)
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.provider_sync_delete),
                                    tint = Color(0xFFF87171),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val openTab = activePortalTab
    if (openTab != null) {
        val tabs = remember(allProviders, openTab.id) {
            val cat = allProviders.firstOrNull { it.id == openTab.id }?.category ?: ProviderCategory.SKIN
            allProviders
                .filter { it.category == cat && it.kind == ProviderKind.PORTAL && it.enabled }
                .map { InAppPortalTab(id = it.id, name = it.name, url = it.url, badge = it.badge.ifBlank { it.region.id }) }
        }
        InAppWebPortalDialog(
            initialPortal = openTab,
            portalTabs = tabs,
            accentColor = NuxColors.SkyBlueDark,
            onDismiss = { activePortalTab = null }
        )
    }
}

@Composable
private fun CompactFieldBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(AmberUi.Surface)
            .border(1.dp, AmberUi.Border, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        if (value.isBlank()) {
            Text(
                text = placeholder,
                color = AmberUi.TextDim,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            textStyle = TextStyle(color = AmberUi.Text, fontSize = 10.5.sp),
            cursorBrush = SolidColor(AmberUi.AccentSoft),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun SyncChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) accent.copy(alpha = 0.28f) else AmberUi.Surface)
            .border(1.dp, if (selected) accent else AmberUi.Border, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) AmberUi.Text else AmberUi.TextDim,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniTag(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(color.copy(alpha = 0.2f))
            .border(0.75.dp, color.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}

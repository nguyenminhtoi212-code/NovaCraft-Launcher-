package com.aistudio.novacraft.launcher.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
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
import com.aistudio.novacraft.launcher.core.store.AddServerResult
import com.aistudio.novacraft.launcher.core.store.ProviderCategory
import com.aistudio.novacraft.launcher.core.store.ServerCatalogEntry
import com.aistudio.novacraft.launcher.core.store.ServerCategory
import com.aistudio.novacraft.launcher.core.store.ServerLiveStatus
import com.aistudio.novacraft.launcher.core.store.ServerStoreProvider
import com.aistudio.novacraft.launcher.core.store.ServerStoreService
import com.aistudio.novacraft.launcher.core.store.UnifiedProviderRegistry
import com.aistudio.novacraft.launcher.core.utils.Instance
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.dialogs.InAppPortalTab
import com.aistudio.novacraft.launcher.ui.dialogs.InAppWebPortalDialog
import com.aistudio.novacraft.launcher.ui.dialogs.ProviderSyncDialog
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.amberGlass
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private enum class ServerFilterChip {
    ALL,
    ONLINE,
    SURVIVAL,
    MINIGAMES
}

@Composable
fun ModStoreServersPane(
    selectedInstance: Instance,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeStore by remember { mutableStateOf(ServerStoreProvider.GLOBAL_MCSRVSTAT) }
    var activeFilter by remember { mutableStateOf(ServerFilterChip.ALL) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }

    val statusMap = remember { mutableStateMapOf<String, ServerLiveStatus>() }
    var statusRevision by remember { mutableIntStateOf(0) }
    var liveDiscoveredServers by remember { mutableStateOf<List<ServerCatalogEntry>>(emptyList()) }
    var savedAddresses by remember(selectedInstance.id) { mutableStateOf<Set<String>>(emptySet()) }

    // Custom live server lookup
    var customHost by remember { mutableStateOf("") }
    var customChecking by remember { mutableStateOf(false) }
    var customResult by remember { mutableStateOf<ServerLiveStatus?>(null) }
    LaunchedEffect(Unit) {
        UnifiedProviderRegistry.ensureLoaded(context)
    }
    val allProviders by UnifiedProviderRegistry.providers.collectAsStateWithLifecycle()
    val enabledServerApiCount = remember(allProviders) {
        allProviders.count { it.enabled && it.category == ProviderCategory.SERVER }
    }
    var showProviderSync by remember { mutableStateOf(false) }

    var activeServerPortalTab by remember { mutableStateOf<InAppPortalTab?>(null) }
    val serverPortals = remember(allProviders) { ServerStoreService.allConnectedPortals() }
    val serverPortalTabs = remember(serverPortals) {
        serverPortals.map { p ->
            InAppPortalTab(id = p.id, name = p.name, url = p.url, badge = p.badge)
        }
    }

    val catalog = remember(activeStore, liveDiscoveredServers) {
        if (activeStore == ServerStoreProvider.GLOBAL_MCSRVSTAT) {
            (ServerStoreService.GLOBAL_SERVERS + liveDiscoveredServers)
                .distinctBy { it.address.lowercase() }
        } else {
            ServerStoreService.VIETNAM_SERVERS
        }
    }

    LaunchedEffect(selectedInstance.id) {
        savedAddresses = ServerStoreService.getSavedServerAddresses(context, selectedInstance)
    }

    LaunchedEffect(activeStore, refreshNonce) {
        isRefreshing = true
        val effectiveCatalog = if (activeStore == ServerStoreProvider.GLOBAL_MCSRVSTAT) {
            val discovered = ServerStoreService.fetchLiveTopServers().getOrDefault(emptyList())
            if (discovered.isNotEmpty()) {
                liveDiscoveredServers = discovered
            }
            (ServerStoreService.GLOBAL_SERVERS + liveDiscoveredServers)
                .distinctBy { it.address.lowercase() }
        } else {
            ServerStoreService.VIETNAM_SERVERS
        }
        coroutineScope {
            effectiveCatalog.map { entry ->
                async {
                    val live = ServerStoreService.fetchLiveStatus(entry.address, activeStore)
                    statusMap[entry.address.lowercase()] = live
                    statusRevision++
                }
            }.awaitAll()
        }
        isRefreshing = false
    }

    val filteredCatalog = remember(catalog, activeFilter, statusRevision, refreshNonce) {
        val base = when (activeFilter) {
            ServerFilterChip.ALL -> catalog
            ServerFilterChip.ONLINE -> catalog.filter { statusMap[it.address.lowercase()]?.online == true }
            ServerFilterChip.SURVIVAL -> catalog.filter { it.category == ServerCategory.SURVIVAL }
            ServerFilterChip.MINIGAMES -> catalog.filter { it.category == ServerCategory.MINIGAMES }
        }
        base.sortedWith(
            compareByDescending<ServerCatalogEntry> { statusMap[it.address.lowercase()]?.online == true }
                .thenByDescending { statusMap[it.address.lowercase()]?.playersOnline ?: -1 }
        )
    }

    val copyAddress: (String) -> Unit = { addr ->
        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cb?.setPrimaryClip(ClipData.newPlainText(context.getString(R.string.store_clip_server_ip), addr))
        Toast.makeText(
            context,
            context.getString(R.string.server_store_copied_toast, addr),
            Toast.LENGTH_SHORT
        ).show()
    }

    val addServer: (String, String) -> Unit = { name, addr ->
        scope.launch {
            ServerStoreService.addServerToInstance(context, selectedInstance, name, addr).fold(
                onSuccess = { res ->
                    savedAddresses = savedAddresses + addr.lowercase()
                    val msg = if (res == AddServerResult.ADDED) {
                        context.getString(R.string.server_store_added_toast, name, selectedInstance.name)
                    } else {
                        context.getString(R.string.server_store_exists_toast, name)
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onFailure = {
                    Toast.makeText(
                        context,
                        context.getString(R.string.server_store_add_failed),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            )
        }
    }

    val runCustomLookup: () -> Unit = {
        val host = customHost.trim()
        if (!ServerStoreService.isValidServerAddress(host)) {
            Toast.makeText(
                context,
                context.getString(R.string.server_store_invalid_host),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            scope.launch {
                customChecking = true
                customResult = ServerStoreService.fetchLiveStatus(host, activeStore)
                customChecking = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("mod_store_servers_pane"),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Compact single-row Header + Dual Server Store Switcher
        val headerShape = RoundedCornerShape(13.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .amberGlass(headerShape)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(NuxColors.SkyBlueDark.copy(alpha = 0.22f))
                    .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.5f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Dns,
                    contentDescription = null,
                    tint = NuxColors.SkyBlueDark,
                    modifier = Modifier.size(17.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.server_store_title),
                    color = AmberUi.Text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.server_store_subtitle),
                    color = AmberUi.TextDim,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Two independent Server Store tabs inline
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Triple(ServerStoreProvider.GLOBAL_MCSRVSTAT, R.string.server_store_tab_global, NuxColors.ForestGreen),
                    Triple(ServerStoreProvider.VIETNAM_MCSTATUS, R.string.server_store_tab_vn, Color(0xFFEF4444))
                ).forEach { (store, labelRes, accent) ->
                    val selected = activeStore == store
                    Row(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) accent.copy(alpha = 0.24f) else AmberUi.Surface)
                            .border(1.dp, if (selected) accent else AmberUi.Border, RoundedCornerShape(9.dp))
                            .clickable { activeStore = store }
                            .padding(horizontal = 9.dp)
                            .testTag("server_store_tab_${store.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = if (store == ServerStoreProvider.GLOBAL_MCSRVSTAT) Icons.Outlined.Public else Icons.Outlined.Dns,
                            contentDescription = null,
                            tint = if (selected) AmberUi.Text else AmberUi.TextDim,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(labelRes),
                            color = if (selected) AmberUi.Text else AmberUi.TextDim,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(NuxColors.SkyBlueDark.copy(alpha = 0.22f))
                    .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                    .clickable { showProviderSync = true }
                    .padding(horizontal = 8.dp)
                    .testTag("servers_sync_providers_btn"),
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
                    text = stringResource(R.string.provider_sync_count, enabledServerApiCount),
                    color = AmberUi.Text,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(AmberUi.Surface)
                    .border(1.dp, AmberUi.Border, CircleShape)
                    .clickable(enabled = !isRefreshing) { refreshNonce++ }
                    .testTag("server_store_refresh_btn"),
                contentAlignment = Alignment.Center
            ) {
                if (isRefreshing) {
                    AmberSpinner(modifier = Modifier.size(14.dp), color = AmberUi.AccentSoft, strokeWidth = 2.dp)
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.server_store_title),
                        tint = AmberUi.AccentSoft,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        val searchBox: @Composable (Modifier) -> Unit = { mod ->
            Row(
                modifier = mod
                    .height(36.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(AmberUi.Surface)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(9.dp))
                    .padding(start = 8.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = AmberUi.TextDim,
                    modifier = Modifier.size(14.dp)
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (customHost.isEmpty()) {
                        Text(
                            text = stringResource(R.string.server_store_custom_hint),
                            color = AmberUi.TextDim,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = customHost,
                        onValueChange = { customHost = it },
                        singleLine = true,
                        textStyle = TextStyle(color = AmberUi.Text, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                        cursorBrush = SolidColor(AmberUi.AccentSoft),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runCustomLookup() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("server_store_custom_input")
                    )
                }
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(AmberUi.Accent)
                        .clickable(enabled = !customChecking) { runCustomLookup() }
                        .padding(horizontal = 10.dp)
                        .testTag("server_store_custom_ping_btn"),
                    contentAlignment = Alignment.Center
                ) {
                    if (customChecking) {
                        AmberSpinner(modifier = Modifier.size(12.dp), color = Color.White, strokeWidth = 1.8.dp)
                    } else {
                        Text(
                            text = stringResource(R.string.server_store_ping_btn),
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        val filterRow: @Composable (Modifier) -> Unit = { mod ->
            Row(
                modifier = mod.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    ServerFilterChip.ALL to R.string.server_store_filter_all,
                    ServerFilterChip.ONLINE to R.string.server_store_filter_online,
                    ServerFilterChip.SURVIVAL to R.string.server_store_filter_survival,
                    ServerFilterChip.MINIGAMES to R.string.server_store_filter_minigames
                ).forEach { (chip, labelRes) ->
                    val selected = activeFilter == chip
                    Box(
                        modifier = Modifier
                            .height(32.dp)
                            .clip(CircleShape)
                            .background(if (selected) AmberUi.Accent.copy(alpha = 0.24f) else AmberUi.Surface)
                            .border(1.dp, if (selected) AmberUi.AccentEdge else AmberUi.Border, CircleShape)
                            .clickable { activeFilter = chip }
                            .padding(horizontal = 10.dp)
                            .testTag("server_store_filter_${chip.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(labelRes),
                            color = if (selected) AmberUi.Text else AmberUi.TextDim,
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
                if (activeStore == ServerStoreProvider.GLOBAL_MCSRVSTAT && liveDiscoveredServers.isNotEmpty()) {
                    val newCount = remember(liveDiscoveredServers) {
                        val curated = ServerStoreService.GLOBAL_SERVERS.map { it.address.lowercase() }.toSet()
                        liveDiscoveredServers.count { it.address.lowercase() !in curated }
                    }
                    if (newCount > 0) {
                        Box(
                            modifier = Modifier
                                .height(32.dp)
                                .clip(CircleShape)
                                .background(NuxColors.ForestGreen.copy(alpha = 0.2f))
                                .border(1.dp, NuxColors.ForestGreen.copy(alpha = 0.5f), CircleShape)
                                .padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.server_store_live_discovered, newCount),
                                color = NuxColors.SageGreen,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Combined compact toolbar row in landscape, stacked on narrow phones
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 540.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    searchBox(Modifier.weight(1f))
                    filterRow(Modifier)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    searchBox(Modifier.fillMaxWidth())
                    filterRow(Modifier.fillMaxWidth())
                }
            }
        }

        customResult?.let { result ->
            ServerStoreCard(
                name = result.address,
                address = result.address,
                summary = stringResource(R.string.server_store_custom_result),
                regionBadge = result.sourceApi.ifBlank { activeStore.id },
                status = result,
                isAdded = savedAddresses.contains(result.address.lowercase()),
                onAdd = { addServer(result.address, result.address) },
                onCopy = { copyAddress(result.address) }
            )
        }

        // Server Directory Grid (compact balanced columns)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val cols = when {
                maxWidth < 440.dp -> 1
                maxWidth < 740.dp -> 2
                else -> 3
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 8.dp)
            ) {
                items(filteredCatalog, key = { it.id }) { entry ->
                    ServerStoreCard(
                        name = entry.name,
                        address = entry.address,
                        summary = entry.summary,
                        regionBadge = entry.region,
                        status = statusMap[entry.address.lowercase()],
                        isAdded = savedAddresses.contains(entry.address.lowercase()),
                        onAdd = { addServer(entry.name, entry.address) },
                        onCopy = { copyAddress(entry.address) }
                    )
                }
            }
        }

        // Connected Server Web Directories (opened in-app)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.server_store_web_title) + ":",
                color = AmberUi.TextDim,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold
            )
            serverPortals.forEach { portal ->
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(AmberUi.Surface)
                        .border(1.dp, AmberUi.Border, RoundedCornerShape(7.dp))
                        .clickable {
                            activeServerPortalTab = InAppPortalTab(
                                id = portal.id,
                                name = portal.name,
                                url = portal.url,
                                badge = portal.badge
                            )
                        }
                        .padding(horizontal = 8.dp)
                        .testTag("server_portal_${portal.id}"),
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
                        color = AmberUi.Text,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = portal.badge,
                        color = NuxColors.SkyBlueDark,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }

    activeServerPortalTab?.let { portal ->
        InAppWebPortalDialog(
            initialPortal = portal,
            portalTabs = serverPortalTabs,
            accentColor = NuxColors.SkyBlueDark,
            onDismiss = { activeServerPortalTab = null }
        )
    }

    if (showProviderSync) {
        ProviderSyncDialog(
            initialCategory = ProviderCategory.SERVER,
            onDismiss = { showProviderSync = false }
        )
    }
}

@Composable
private fun ServerStoreCard(
    name: String,
    address: String,
    summary: String,
    regionBadge: String,
    status: ServerLiveStatus?,
    isAdded: Boolean,
    onAdd: () -> Unit,
    onCopy: () -> Unit
) {
    val shape = RoundedCornerShape(11.dp)
    val isOnline = status?.online == true

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AmberUi.Surface)
            .border(1.dp, if (isOnline) NuxColors.ForestGreen.copy(alpha = 0.45f) else AmberUi.Border, shape)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF141A24))
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                val icon = status?.iconBitmap
                if (icon != null && !icon.isRecycled) {
                    Image(
                        bitmap = icon.asImageBitmap(),
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.None,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Dns,
                        contentDescription = null,
                        tint = NuxColors.SkyBlueDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = name,
                        color = AmberUi.Text,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(NuxColors.SkyBlueDark.copy(alpha = 0.18f))
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = regionBadge,
                            color = NuxColors.SkyBlueDark,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
                Text(
                    text = address,
                    color = AmberUi.AccentSoft,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Live Online / Offline / Checking badge
            val badgeBg = when {
                status == null -> AmberUi.SurfaceRaised
                isOnline -> NuxColors.ForestGreen.copy(alpha = 0.22f)
                else -> AmberUi.Danger.copy(alpha = 0.18f)
            }
            val badgeColor = when {
                status == null -> AmberUi.TextDim
                isOnline -> NuxColors.SageGreen
                else -> AmberUi.Danger
            }
            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(badgeBg)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(badgeColor)
                )
                Text(
                    text = when {
                        status == null -> stringResource(R.string.server_store_checking)
                        isOnline -> stringResource(R.string.server_store_online)
                        else -> stringResource(R.string.server_store_offline)
                    },
                    color = badgeColor,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        val desc = status?.motd?.takeIf { it.isNotBlank() } ?: summary
        Text(
            text = desc,
            color = AmberUi.TextDim,
            fontSize = 10.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        if (status != null && isOnline) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.server_store_players, status.playersOnline, status.playersMax),
                    color = NuxColors.SageGreen,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (status.latencyMs > 0L) {
                    Text(
                        text = stringResource(R.string.server_store_latency_ms, status.latencyMs),
                        color = if (status.latencyMs <= 160L) NuxColors.SkyBlueDark else AmberUi.AccentSoft,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (status.versionName.isNotBlank()) {
                    Text(
                        text = status.versionName,
                        color = AmberUi.TextDim,
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                if (status.sourceApi.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(AmberUi.SurfaceRaised)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = status.sourceApi,
                            color = AmberUi.TextDim,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (isAdded) NuxColors.ForestGreen.copy(alpha = 0.24f) else AmberUi.Accent)
                    .border(
                        1.dp,
                        if (isAdded) NuxColors.ForestGreen else AmberUi.AccentEdge,
                        RoundedCornerShape(7.dp)
                    )
                    .clickable(onClick = onAdd)
                    .padding(horizontal = 8.dp)
                    .testTag("server_add_${address.replace('.', '_')}"),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (isAdded) Icons.Outlined.Check else Icons.Outlined.Add,
                        contentDescription = null,
                        tint = if (isAdded) NuxColors.SageGreen else Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(if (isAdded) R.string.server_store_added_btn else R.string.server_store_add_btn),
                        color = if (isAdded) NuxColors.SageGreen else Color.White,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(AmberUi.SurfaceRaised)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(7.dp))
                    .clickable(onClick = onCopy)
                    .testTag("server_copy_${address.replace('.', '_')}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.server_store_copy_ip),
                    tint = AmberUi.Text,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

package com.aistudio.novacraft.launcher.ui.dialogs

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.aistudio.novacraft.launcher.MainActivity
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.launch.InstanceManager
import com.aistudio.novacraft.launcher.core.launch.JavaRuntimeManager
import com.aistudio.novacraft.launcher.core.launch.MojangManifestService
import com.aistudio.novacraft.launcher.core.mods.HorizonEngine
import com.aistudio.novacraft.launcher.core.mods.NuxModManager
import com.aistudio.novacraft.launcher.core.utils.Instance
import com.aistudio.novacraft.launcher.core.utils.InstanceBackupManager
import com.aistudio.novacraft.launcher.core.utils.JvmPresetEngine
import com.aistudio.novacraft.launcher.core.utils.SettingsManager
import com.aistudio.novacraft.launcher.core.utils.VersionItem
import com.aistudio.novacraft.launcher.ui.components.AmberOverlay
import com.aistudio.novacraft.launcher.ui.components.AmberSlider
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.components.AmberToggle
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

private sealed interface UnifiedVersionSelection {
    data class Installed(val instanceId: String) : UnifiedVersionSelection
    data class Remote(val version: VersionItem) : UnifiedVersionSelection
}

private enum class InspectorTab { GENERAL, PERF, BACKUP }

/**
 * Single unified Minecraft Version & Profile Hub combining:
 * - Installed profiles mini-grid
 * - Expandable 2-column Minecraft Era Banner Cards with distinctive generated artwork
 * - All 6 loaders (Vanilla, Fabric, Quilt, Forge, NeoForge, Rust/Horizon), creation & editing
 * - Restored top-bar '+' button that selects the latest release inline (no separate screen!)
 * - Zero mode switchers, zero overlapping controls, compact landscape-first design.
 */
@Composable
fun NuxUnifiedVersionHubDialog(
    instances: List<Instance>,
    selectedId: String?,
    preferRemoteSelection: Boolean = false,
    onSelect: (Instance) -> Unit,
    onInstanceUpdated: (Instance) -> Unit,
    onInstanceDeleted: (Instance) -> Unit,
    onOpenContent: ((Instance) -> Unit)? = null,
    onDownloadVersion: (Instance, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val classicLabel = stringResource(R.string.vhub_era_older_title)

    var searchQuery by remember { mutableStateOf("") }
    var listFilter by remember { mutableStateOf("all") } // "all", "installed", "release", "snapshot", "old"
    var expandedEraKey by remember { mutableStateOf<String?>(null) }

    var versions by remember { mutableStateOf<List<VersionItem>>(emptyList()) }
    var latestReleaseId by remember { mutableStateOf<String?>(null) }
    var isManifestLoading by remember { mutableStateOf(true) }
    var manifestError by remember { mutableStateOf<String?>(null) }

    var selection by remember {
        mutableStateOf<UnifiedVersionSelection?>(
            if (preferRemoteSelection) null
            else (selectedId ?: instances.firstOrNull()?.id)?.let { UnifiedVersionSelection.Installed(it) }
        )
    }

    LaunchedEffect(instances) {
        val current = selection
        if (current is UnifiedVersionSelection.Installed && instances.none { it.id == current.instanceId }) {
            selection = instances.firstOrNull()?.id?.let { UnifiedVersionSelection.Installed(it) }
                ?: versions.firstOrNull { it.type == "release" }?.let { UnifiedVersionSelection.Remote(it) }
                ?: versions.firstOrNull()?.let { UnifiedVersionSelection.Remote(it) }
        } else if (current == null && !preferRemoteSelection && instances.isNotEmpty()) {
            selection = UnifiedVersionSelection.Installed(selectedId ?: instances.first().id)
        }
    }

    fun fetchManifest(forceRefresh: Boolean) {
        isManifestLoading = true
        manifestError = null
        scope.launch {
            val res = MojangManifestService.getVersionManifest(forceRefresh = forceRefresh)
            HorizonEngine.refreshLatestVersion(context, forceNetwork = forceRefresh)
            isManifestLoading = false
            res.onSuccess { manifest ->
                versions = manifest.versions
                latestReleaseId = manifest.latest.release
                if (selection == null) {
                    val latest = manifest.versions.firstOrNull { it.id == manifest.latest.release }
                        ?: manifest.versions.firstOrNull()
                    if (latest != null) {
                        selection = UnifiedVersionSelection.Remote(latest)
                        expandedEraKey = eraKeyForVersion(latest)
                    }
                }
            }.onFailure { err ->
                manifestError = err.localizedMessage ?: "Failed to load version manifest"
            }
        }
    }

    LaunchedEffect(Unit) {
        fetchManifest(forceRefresh = false)
    }

    val filteredInstalled = remember(instances, searchQuery, listFilter) {
        if (listFilter != "all" && listFilter != "installed") return@remember emptyList()
        val q = searchQuery.trim()
        instances.filter { inst ->
            q.isEmpty() ||
                inst.name.contains(q, ignoreCase = true) ||
                inst.mcVersion.contains(q, ignoreCase = true) ||
                inst.loader.contains(q, ignoreCase = true)
        }
    }

    val filteredRemote = remember(versions, searchQuery, listFilter) {
        if (listFilter == "installed") return@remember emptyList()
        val q = searchQuery.trim()
        versions.filter { v ->
            val typeOk = when (listFilter) {
                "all" -> if (q.isEmpty()) v.type == "release" else true
                "release" -> v.type == "release"
                "snapshot" -> v.type == "snapshot"
                "old" -> v.type == "old_beta" || v.type == "old_alpha"
                else -> true
            }
            val queryOk = q.isEmpty() || v.id.contains(q, ignoreCase = true)
            typeOk && queryOk
        }.take(240)
    }

    val eraGroups = remember(filteredRemote, classicLabel) {
        groupVersionsIntoEras(filteredRemote, classicLabel)
    }

    val installedByMc = remember(instances, instances.size) {
        instances.groupBy { it.mcVersion }
    }

    val listState = rememberLazyListState()

    val onQuickCreateClick: () -> Unit = {
        val target = versions.firstOrNull { it.id == latestReleaseId }
            ?: versions.firstOrNull { it.type == "release" }
            ?: versions.firstOrNull()
        if (listFilter == "installed") listFilter = "all"
        if (target != null) {
            selection = UnifiedVersionSelection.Remote(target)
            expandedEraKey = eraKeyForVersion(target)
        } else if (!isManifestLoading) {
            fetchManifest(forceRefresh = true)
        }
    }

    AmberOverlay(
        onDismiss = onDismiss,
        dismissOnScrimTap = true,
        scrimAlpha = 0.78f
    ) {
        val shellShape = RoundedCornerShape(18.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 1080.dp)
                    .clip(shellShape)
                    .background(AmberUi.Surface, shellShape)
                    .border(1.dp, AmberUi.BorderStrong, shellShape)
                    .pointerInput(Unit) { detectTapGestures { } }
            ) {
                // Sleek unified header bar with restored '+' quick-create button (zero mode toggle!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .background(AmberUi.ObsidianSlate)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("vhub_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.common_cancel),
                            tint = AmberUi.Text,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = stringResource(R.string.vhub_title),
                        color = AmberUi.Text,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(AmberUi.Accent.copy(alpha = 0.16f))
                            .border(1.dp, AmberUi.Accent.copy(alpha = 0.35f), CircleShape)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.vhub_sec_installed, instances.size),
                            color = AmberUi.AccentSoft,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    IconButton(
                        onClick = { fetchManifest(forceRefresh = true) },
                        modifier = Modifier.testTag("vhub_refresh_btn")
                    ) {
                        if (isManifestLoading) {
                            AmberSpinner(color = AmberUi.AccentSoft, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.common_refresh),
                                tint = AmberUi.Text,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Restored '+' button — opens inline creator for latest Mojang release inside this SAME screen
                    Box(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(AmberUi.Accent, CircleShape)
                            .clickable(onClick = onQuickCreateClick)
                            .testTag("vhub_add_plus_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(R.string.vhub_add_profile_cd),
                            tint = AmberUi.OnAccent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                HorizontalDivider(color = AmberUi.Border, thickness = 1.dp)

                // Clean single-row filter chips + compact pill search bar (never overlaps!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AmberUi.ObsidianSlate.copy(alpha = 0.6f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "all" to stringResource(R.string.vhub_filter_all),
                            "installed" to stringResource(R.string.vhub_filter_installed),
                            "release" to stringResource(R.string.vhub_filter_release),
                            "snapshot" to stringResource(R.string.vhub_filter_experimental),
                            "old" to stringResource(R.string.vhub_filter_classic)
                        ).forEach { (id, label) ->
                            HubFilterChip(
                                text = label,
                                selected = listFilter == id,
                                onClick = { listFilter = id },
                                modifier = Modifier.testTag("vhub_filter_$id")
                            )
                        }
                    }

                    HubCompactTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = stringResource(R.string.vhub_search_short),
                        icon = Icons.Outlined.Search,
                        trailing = if (searchQuery.isNotEmpty()) {
                            {
                                IconButton(
                                    onClick = { searchQuery = "" },
                                    modifier = Modifier.testTag("vhub_clear_search_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.common_cancel),
                                        tint = AmberUi.TextDim,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier
                            .width(156.dp)
                            .testTag("vhub_search_input")
                    )
                }

                HorizontalDivider(color = AmberUi.Border, thickness = 1.dp)

                // Left pane: Installed mini-grid + 2-column Minecraft Era Banner Cards
                val leftCatalogPane: @Composable (Modifier, Int) -> Unit = { mod, columns ->
                    val autoExpandSearch = searchQuery.isNotBlank()
                    val chunkedInstalled = remember(filteredInstalled, columns) {
                        filteredInstalled.chunked(columns)
                    }
                    val chunkedEras = remember(eraGroups, columns) {
                        eraGroups.chunked(columns)
                    }

                    LazyColumn(
                        state = listState,
                        modifier = mod
                            .background(AmberUi.ObsidianSlate.copy(alpha = 0.35f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Section 1: Installed profiles (neat 2-column mini-cards)
                        if (chunkedInstalled.isNotEmpty()) {
                            item(key = "__hdr_installed__") {
                                ListGroupHeader(stringResource(R.string.vhub_sec_installed, filteredInstalled.size))
                            }
                            items(chunkedInstalled, key = { row -> "irow_${row.joinToString("_") { it.id }}" }) { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    row.forEach { inst ->
                                        val isSelected = (selection as? UnifiedVersionSelection.Installed)?.instanceId == inst.id
                                        InstalledMiniCard(
                                            instance = inst,
                                            isSelected = isSelected,
                                            isActiveHome = inst.id == selectedId,
                                            onClick = { selection = UnifiedVersionSelection.Installed(inst.id) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(columns - row.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        } else if (listFilter == "installed") {
                            item(key = "__empty_installed__") {
                                Text(
                                    text = stringResource(R.string.vhub_empty_installed),
                                    color = AmberUi.TextDim,
                                    fontSize = 11.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 24.dp, horizontal = 8.dp)
                                )
                            }
                        }

                        // Section 2: Expandable Minecraft Era Banner Cards
                        if (listFilter != "installed") {
                            item(key = "__hdr_mojang__") {
                                ListGroupHeader(
                                    text = stringResource(R.string.vhub_sec_mojang),
                                    modifier = Modifier.padding(top = if (chunkedInstalled.isNotEmpty()) 4.dp else 0.dp)
                                )
                            }
                            when {
                                isManifestLoading && versions.isEmpty() -> {
                                    item(key = "__mojang_loading__") {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 28.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AmberSpinner(color = AmberUi.AccentSoft, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                                manifestError != null && versions.isEmpty() -> {
                                    item(key = "__mojang_error__") {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 16.dp, horizontal = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = manifestError ?: "",
                                                color = AmberUi.Danger,
                                                fontSize = 11.sp,
                                                textAlign = TextAlign.Center
                                            )
                                            HubTonalButton(
                                                text = stringResource(R.string.common_refresh),
                                                icon = Icons.Outlined.Refresh,
                                                onClick = { fetchManifest(forceRefresh = true) }
                                            )
                                        }
                                    }
                                }
                                chunkedEras.isEmpty() -> {
                                    item(key = "__mojang_empty__") {
                                        Text(
                                            text = stringResource(R.string.vhub_no_match),
                                            color = AmberUi.TextDim,
                                            fontSize = 12.sp,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 22.dp)
                                        )
                                    }
                                }
                                else -> {
                                    items(chunkedEras, key = { row -> "erow_${row.joinToString("_") { it.key }}" }) { row ->
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                row.forEach { era ->
                                                    val isExpanded = autoExpandSearch || expandedEraKey == era.key
                                                    val hasInstalledInEra = era.versions.any { v ->
                                                        installedByMc[v.id]?.any { it.isDownloaded } == true
                                                    }
                                                    EraBannerCard(
                                                        era = era,
                                                        expanded = isExpanded,
                                                        hasInstalled = hasInstalledInEra,
                                                        onClick = {
                                                            expandedEraKey = if (expandedEraKey == era.key) null else era.key
                                                        },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                                repeat(columns - row.size) {
                                                    Spacer(modifier = Modifier.weight(1f))
                                                }
                                            }

                                            // Expand sub-version pills neatly below whichever card in this row is open
                                            row.forEach { era ->
                                                val isExpanded = autoExpandSearch || expandedEraKey == era.key
                                                AnimatedVisibility(
                                                    visible = isExpanded,
                                                    enter = expandVertically(tween(180)) + fadeIn(tween(160)),
                                                    exit = shrinkVertically(tween(140)) + fadeOut(tween(120))
                                                ) {
                                                    EraVersionsTray(
                                                        era = era,
                                                        selectedVersionId = (selection as? UnifiedVersionSelection.Remote)?.version?.id,
                                                        installedByMc = installedByMc,
                                                        onPickVersion = { ver ->
                                                            selection = UnifiedVersionSelection.Remote(ver)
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

                // Right adaptive inspector pane (always visible & pinned footer)
                val inspectorPane: @Composable (Modifier) -> Unit = { mod ->
                    AnimatedContent(
                        targetState = selection,
                        transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(120))) },
                        label = "vhub_inspector_transition",
                        modifier = mod.fillMaxSize()
                    ) { activeSelection ->
                        when (activeSelection) {
                            is UnifiedVersionSelection.Installed -> {
                                val inst = instances.find { it.id == activeSelection.instanceId }
                                if (inst != null) {
                                    InstalledProfileInspector(
                                        instance = inst,
                                        isActiveHome = inst.id == selectedId,
                                        onPickForPlay = { picked ->
                                            onSelect(picked)
                                            onDismiss()
                                        },
                                        onInstanceUpdated = onInstanceUpdated,
                                        onInstanceDeleted = onInstanceDeleted,
                                        onOpenContent = onOpenContent
                                    )
                                } else {
                                    EmptyInspectorHint()
                                }
                            }
                            is UnifiedVersionSelection.Remote -> {
                                RemoteVersionInspector(
                                    version = activeSelection.version,
                                    instances = instances,
                                    onOpenExistingProfile = { existing ->
                                        selection = UnifiedVersionSelection.Installed(existing.id)
                                    },
                                    onDownloadVersion = onDownloadVersion
                                )
                            }
                            null -> EmptyInspectorHint()
                        }
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (maxWidth < 600.dp) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            leftCatalogPane(Modifier.weight(0.50f).fillMaxWidth(), 1)
                            HorizontalDivider(color = AmberUi.Border, thickness = 1.dp)
                            inspectorPane(Modifier.weight(0.50f).fillMaxWidth())
                        }
                    } else {
                        Row(modifier = Modifier.fillMaxSize()) {
                            leftCatalogPane(Modifier.weight(0.55f).fillMaxHeight(), 2)
                            VerticalDivider(color = AmberUi.Border, thickness = 1.dp)
                            inspectorPane(Modifier.weight(0.45f).fillMaxHeight())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InstalledMiniCard(
    instance: Instance,
    isSelected: Boolean,
    isActiveHome: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val loaderColor = hubLoaderColor(instance.loader)
    val shape = RoundedCornerShape(11.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 46.dp)
            .clip(shape)
            .background(
                if (isSelected) AmberUi.Accent.copy(alpha = 0.16f) else AmberUi.SurfaceRaised.copy(alpha = 0.72f),
                shape
            )
            .border(
                if (isSelected) 1.5.dp else 1.dp,
                if (isSelected) AmberUi.Accent else AmberUi.Border,
                shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(loaderColor.copy(alpha = 0.20f))
                .border(1.dp, loaderColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = hubLoaderShort(instance.loader),
                color = loaderColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = instance.name,
                color = AmberUi.Text,
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${instance.mcVersion} · ${instance.loader.uppercase()}",
                color = AmberUi.TextDim,
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isActiveHome) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(NuxColors.SuccessGreen)
            )
        }
    }
}

@Composable
private fun EraBannerCard(
    era: MinecraftEraGroup,
    expanded: Boolean,
    hasInstalled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(180),
        label = "era_chevron"
    )
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(era.bannerRes)
    } else {
        null
    }
    val countText = if (era.versions.size == 1) {
        stringResource(R.string.vhub_era_count_one)
    } else {
        stringResource(R.string.vhub_era_count, era.versions.size)
    }

    Box(
        modifier = modifier
            .height(82.dp)
            .clip(shape)
            .border(
                if (expanded) 1.5.dp else 1.dp,
                if (expanded) AmberUi.Accent else Color.White.copy(alpha = 0.14f),
                shape
            )
            .clickable(onClick = onClick)
            .testTag("vhub_era_${era.key}")
    ) {
        // Distinctive Minecraft Era Banner Artwork (loaded asynchronously via Coil 3)
        AsyncImage(
            model = era.bannerRes,
            contentDescription = "${era.title} ${era.subtitle}",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle unique era tint + crisp left-to-right readability scrim
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xFF0A0D12).copy(alpha = 0.84f),
                        0.55f to era.tintColor.copy(alpha = 0.28f),
                        1.0f to Color(0xFF0A0D12).copy(alpha = 0.38f)
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = era.title,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasInstalled) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(NuxColors.SuccessGreen)
                        )
                    }
                }
                Text(
                    text = era.subtitle,
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = countText,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }

            Icon(
                imageVector = Icons.Outlined.KeyboardArrowDown,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.92f),
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EraVersionsTray(
    era: MinecraftEraGroup,
    selectedVersionId: String?,
    installedByMc: Map<String, List<Instance>>,
    onPickVersion: (VersionItem) -> Unit
) {
    val trayShape = RoundedCornerShape(12.dp)
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(trayShape)
            .background(AmberUi.SurfaceRaised.copy(alpha = 0.85f), trayShape)
            .border(1.dp, AmberUi.BorderStrong, trayShape)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "${era.title} · ${era.subtitle}",
            color = AmberUi.TextDim,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            era.versions.forEach { ver ->
                val isSelected = selectedVersionId == ver.id
                val isInstalled = installedByMc[ver.id]
                    ?.any { it.isDownloaded && InstanceManager.isInstanceDownloaded(context, it) } == true
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) AmberUi.Accent else AmberUi.ObsidianSlate,
                            RoundedCornerShape(8.dp)
                        )
                        .border(
                            1.dp,
                            if (isSelected) AmberUi.Accent else AmberUi.Border,
                            RoundedCornerShape(8.dp)
                        )
                        .clickable { onPickVersion(ver) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = ver.id,
                        color = if (isSelected) AmberUi.OnAccent else AmberUi.Text,
                        fontSize = 11.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                    if (isInstalled) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = stringResource(R.string.version_dl_installed_badge),
                            tint = if (isSelected) AmberUi.OnAccent else NuxColors.SuccessGreen,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ListGroupHeader(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = AmberUi.TextDim,
        fontSize = 9.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.7.sp,
        maxLines = 1,
        modifier = modifier.padding(start = 2.dp, top = 2.dp, bottom = 1.dp)
    )
}

@Composable
private fun EmptyInspectorHint() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = stringResource(R.string.version_dl_select_hint),
            color = AmberUi.TextDim,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InstalledProfileInspector(
    instance: Instance,
    isActiveHome: Boolean,
    onPickForPlay: (Instance) -> Unit,
    onInstanceUpdated: (Instance) -> Unit,
    onInstanceDeleted: (Instance) -> Unit,
    onOpenContent: ((Instance) -> Unit)?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var subTab by remember { mutableStateOf(InspectorTab.GENERAL) }
    var showDeleteConfirm by remember(instance.id) { mutableStateOf(false) }

    var editName by remember(instance.id) { mutableStateOf(instance.name) }
    var editIcon by remember(instance.id) { mutableStateOf(instance.icon.ifBlank { "crafting_table" }) }
    var selectedJavaRuntime by remember(instance.id) { mutableStateOf(instance.javaRuntime) }
    var selectedJvmPreset by remember(instance.id) { mutableStateOf(instance.jvmPreset ?: "") }
    val totalRamMb = remember { SettingsManager.getTotalDeviceMemoryMb(context) }
    val maxAllocatableRam = remember(totalRamMb) { (totalRamMb * 0.6f).toInt().coerceAtLeast(1024) }
    var useCustomRam by remember(instance.id) { mutableStateOf(instance.customRamMb != null) }
    var customRamMb by remember(instance.id) {
        mutableIntStateOf((instance.customRamMb ?: SettingsManager.settings.value.ramMb).coerceIn(512, maxAllocatableRam))
    }
    var useCustomRes by remember(instance.id) { mutableStateOf(instance.customResolutionRatio != null) }
    var customResRatio by remember(instance.id) {
        mutableIntStateOf((instance.customResolutionRatio ?: SettingsManager.settings.value.resolutionRatio).coerceIn(40, 125))
    }
    var customJvmArgs by remember(instance.id) { mutableStateOf(instance.customJvmArgs ?: "") }

    var backupIncludeWorlds by remember { mutableStateOf(true) }
    var backupIncludeConfigs by remember { mutableStateOf(true) }
    var backupBusy by remember { mutableStateOf(false) }
    var modCount by remember(instance.id) { mutableStateOf<Int?>(null) }

    val isRustEngine = remember(instance.loader) { HorizonEngine.isEngine(instance.loader) }
    val autoRecommendedRuntime = remember(instance.mcVersion) {
        JavaRuntimeManager.getRecommendedRuntime(instance.mcVersion)
    }
    val loaderColor = hubLoaderColor(instance.loader)
    val isReady = remember(instance.id, instance.isDownloaded) {
        instance.isDownloaded && InstanceManager.isInstanceDownloaded(context, instance)
    }

    LaunchedEffect(instance.id) {
        modCount = withContext(Dispatchers.IO) {
            val files = NuxModManager.getTargetDir(context, instance, "mods").listFiles()
            files?.count { f ->
                f.isFile && (f.name.endsWith(".jar", true) || f.name.endsWith(".jar.disabled", true))
            } ?: 0
        }
    }

    val saveCurrent: () -> Unit = {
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
        }
    }

    val iconChoices = remember {
        listOf("crafting_table", "fabric", "quilt", "forge", "neoforge", "grass_block", "diamond_sword", "chest")
    }
    val runtimeOptions = remember(autoRecommendedRuntime) {
        listOf(
            "auto" to "Auto (${autoRecommendedRuntime.replace("jre-", "J")})",
            "jre-8" to "J8",
            "jre-17" to "J17",
            "jre-21" to "J21",
            "jre-25" to "J25"
        )
    }
    val presetOptions = listOf(
        "" to stringResource(R.string.instance_follow_global),
        JvmPresetEngine.PRESET_LOW_END to stringResource(R.string.perf_preset_low_end),
        JvmPresetEngine.PRESET_BALANCED to stringResource(R.string.perf_preset_balanced),
        JvmPresetEngine.PRESET_HIGH_PERFORMANCE to stringResource(R.string.perf_preset_high)
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(loaderColor.copy(alpha = 0.18f))
                    .border(1.dp, loaderColor.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = hubLoaderShort(instance.loader),
                    color = loaderColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = instance.name,
                    color = AmberUi.Text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MC ${instance.mcVersion} · ${instance.loader.uppercase()}",
                        color = AmberUi.TextDim,
                        fontSize = 10.5.sp,
                        maxLines = 1
                    )
                    Text(
                        text = if (isReady) "• ${stringResource(R.string.vhub_ready)}" else "• ${stringResource(R.string.vhub_not_downloaded)}",
                        color = if (isReady) NuxColors.SuccessGreen else AmberUi.AccentSoft,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HubFilterChip(
                text = stringResource(R.string.vhub_sub_general),
                selected = subTab == InspectorTab.GENERAL,
                onClick = { subTab = InspectorTab.GENERAL }
            )
            if (!isRustEngine) {
                HubFilterChip(
                    text = stringResource(R.string.vhub_sub_perf),
                    selected = subTab == InspectorTab.PERF,
                    onClick = { subTab = InspectorTab.PERF }
                )
            }
            HubFilterChip(
                text = stringResource(R.string.vhub_sub_backup),
                selected = subTab == InspectorTab.BACKUP,
                onClick = { subTab = InspectorTab.BACKUP }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = AmberUi.Border, thickness = 1.dp)

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            when (subTab) {
                InspectorTab.GENERAL -> {
                    VersionHubSectionLabel(stringResource(R.string.edit_instance_name_label))
                    HubCompactTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        placeholder = stringResource(R.string.edit_instance_name_placeholder),
                        icon = Icons.Outlined.Edit,
                        modifier = Modifier.testTag("vhub_name_input")
                    )

                    VersionHubSectionLabel(stringResource(R.string.vhub_icon_label))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        iconChoices.forEach { iconKey ->
                            HubFilterChip(
                                text = iconKey.replace('_', ' ').replaceFirstChar { it.uppercase() },
                                selected = editIcon == iconKey,
                                onClick = { editIcon = iconKey }
                            )
                        }
                    }

                    if (onOpenContent != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 42.dp)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmberUi.SurfaceRaised, RoundedCornerShape(10.dp))
                                .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                                .clickable { onOpenContent(instance) }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Extension,
                                contentDescription = null,
                                tint = AmberUi.AccentSoft,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = stringResource(R.string.vhub_mods_action),
                                color = AmberUi.Text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            modCount?.let { count ->
                                Text(
                                    text = stringResource(R.string.edit_instance_mod_count, count),
                                    color = AmberUi.TextDim,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }

                InspectorTab.PERF -> {
                    VersionHubSectionLabel(stringResource(R.string.edit_instance_java_label))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        runtimeOptions.forEach { (key, label) ->
                            HubFilterChip(
                                text = label,
                                selected = selectedJavaRuntime == key,
                                onClick = { selectedJavaRuntime = key }
                            )
                        }
                    }

                    VersionHubSectionLabel(stringResource(R.string.instance_prelaunch_title))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presetOptions.forEach { (key, label) ->
                            HubFilterChip(
                                text = label,
                                selected = selectedJvmPreset == key,
                                onClick = { selectedJvmPreset = key }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.instance_custom_ram_title),
                                color = AmberUi.Text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (useCustomRam) "$customRamMb MB" else stringResource(R.string.instance_follow_global),
                                color = if (useCustomRam) AmberUi.AccentSoft else AmberUi.TextDim,
                                fontSize = 10.5.sp
                            )
                        }
                        AmberToggle(checked = useCustomRam, onChange = { useCustomRam = it })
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.instance_custom_res_title),
                                color = AmberUi.Text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (useCustomRes) "$customResRatio%" else stringResource(R.string.instance_follow_global),
                                color = if (useCustomRes) AmberUi.AccentSoft else AmberUi.TextDim,
                                fontSize = 10.5.sp
                            )
                        }
                        AmberToggle(checked = useCustomRes, onChange = { useCustomRes = it })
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

                    VersionHubSectionLabel(stringResource(R.string.instance_custom_jvm_title))
                    HubCompactTextField(
                        value = customJvmArgs,
                        onValueChange = { customJvmArgs = it },
                        placeholder = stringResource(R.string.settings_jvm_args_hint),
                        icon = Icons.Outlined.Tune
                    )
                }

                InspectorTab.BACKUP -> {
                    VersionHubSectionLabel(stringResource(R.string.instance_backup_group))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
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
                                fontSize = 11.5.sp,
                                maxLines = 1
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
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
                                fontSize = 11.5.sp,
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val safeName = instance.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "instance" }
                        HubTonalButton(
                            text = if (backupBusy) stringResource(R.string.instance_backup_working) else stringResource(R.string.instance_backup_create_btn),
                            icon = Icons.Outlined.Archive,
                            onClick = {
                                if (backupBusy) return@HubTonalButton
                                if (!backupIncludeWorlds && !backupIncludeConfigs) {
                                    Toast.makeText(context, context.getString(R.string.instance_backup_select_one), Toast.LENGTH_SHORT).show()
                                    return@HubTonalButton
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
                                                Toast.makeText(context, err.localizedMessage ?: "Backup failed", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        HubTonalButton(
                            text = stringResource(R.string.instance_backup_restore_btn),
                            icon = Icons.Outlined.Restore,
                            onClick = {
                                if (backupBusy) return@HubTonalButton
                                if (!backupIncludeWorlds && !backupIncludeConfigs) {
                                    Toast.makeText(context, context.getString(R.string.instance_backup_select_one), Toast.LENGTH_SHORT).show()
                                    return@HubTonalButton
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
                                                Toast.makeText(context, err.localizedMessage ?: "Restore failed", Toast.LENGTH_LONG).show()
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Always-visible pinned footer bar
        HorizontalDivider(color = AmberUi.Border, thickness = 1.dp)
        if (showDeleteConfirm) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AmberUi.Danger.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(R.string.vhub_delete_confirm, instance.name),
                    color = AmberUi.Danger,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                HubTonalButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = { showDeleteConfirm = false }
                )
                HubPrimaryButton(
                    text = stringResource(R.string.edit_instance_delete),
                    onClick = {
                        onInstanceDeleted(instance)
                        showDeleteConfirm = false
                    },
                    color = AmberUi.Danger,
                    contentColor = Color.White
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AmberUi.ObsidianSlate.copy(alpha = 0.72f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        Toast.makeText(context, context.getString(R.string.edit_instance_opening_folder), Toast.LENGTH_SHORT).show()
                        InstanceManager.openInstanceFolder(context, instance)
                    },
                    modifier = Modifier.testTag("vhub_folder_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Folder,
                        contentDescription = stringResource(R.string.vhub_open_folder_short),
                        tint = AmberUi.TextDim,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("vhub_delete_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.edit_instance_delete),
                        tint = AmberUi.Danger,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                HubTonalButton(
                    text = stringResource(R.string.common_save),
                    icon = Icons.Outlined.Save,
                    onClick = saveCurrent,
                    modifier = Modifier.testTag("vhub_save_btn")
                )
                HubPrimaryButton(
                    text = if (isActiveHome) stringResource(R.string.vhub_selected) else stringResource(R.string.vhub_select_play),
                    icon = if (isActiveHome) Icons.Outlined.Check else Icons.Outlined.PlayArrow,
                    onClick = { onPickForPlay(instance) },
                    modifier = Modifier.testTag("vhub_select_play_btn")
                )
            }
        }
    }
}

/* ── Shared compact UI atoms for the Unified Version Hub ── */

internal fun hubLoaderColor(loader: String): Color = when (loader.lowercase()) {
    "fabric" -> Color(0xFF818CF8)
    "quilt" -> Color(0xFFC084FC)
    "forge" -> Color(0xFFF59E0B)
    "neoforge" -> Color(0xFFFB923C)
    "rust", "horizon" -> Color(0xFF22D3EE)
    else -> Color(0xFF34D399)
}

internal fun hubLoaderShort(loader: String): String = when (loader.lowercase()) {
    "fabric" -> "FB"
    "quilt" -> "QT"
    "forge" -> "FG"
    "neoforge" -> "NF"
    "rust", "horizon" -> "RS"
    else -> "MC"
}

@Composable
internal fun VersionHubSectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        color = AmberUi.TextDim,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp
    )
}

@Composable
internal fun HubFilterChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    accent: Color = AmberUi.Accent,
    modifier: Modifier = Modifier
) {
    val onAccent = if (accent == AmberUi.Accent) AmberUi.OnAccent else Color(0xFF0F172A)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (selected) accent else AmberUi.SurfaceRaised,
                RoundedCornerShape(8.dp)
            )
            .border(
                1.dp,
                if (selected) accent else AmberUi.Border,
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (selected) onAccent else AmberUi.TextDim,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
internal fun HubCompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(shape)
            .background(AmberUi.ObsidianSlate, shape)
            .border(1.dp, AmberUi.BorderStrong, shape)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = AmberUi.TextDim,
            modifier = Modifier.size(14.dp)
        )
        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    color = AmberUi.TextDim.copy(alpha = 0.72f),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                cursorBrush = SolidColor(AmberUi.Accent),
                textStyle = TextStyle(
                    color = AmberUi.Text,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }
        trailing?.invoke()
    }
}

@Composable
internal fun HubPrimaryButton(
    text: String,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    color: Color = AmberUi.Accent,
    contentColor: Color = AmberUi.OnAccent,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg = if (enabled) color else AmberUi.SurfaceRaised
    val fg = if (enabled) contentColor else AmberUi.TextDim
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg, RoundedCornerShape(9.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = text,
            color = fg,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
internal fun HubTonalButton(
    text: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(AmberUi.SurfaceRaised, RoundedCornerShape(9.dp))
            .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AmberUi.Text,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            text = text,
            color = AmberUi.Text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

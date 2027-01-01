package com.aistudio.novacraft.launcher.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.launch.FabricService
import com.aistudio.novacraft.launcher.core.launch.ForgeFlavor
import com.aistudio.novacraft.launcher.core.launch.ForgeService
import com.aistudio.novacraft.launcher.core.launch.InstanceManager
import com.aistudio.novacraft.launcher.core.launch.JavaRuntimeManager
import com.aistudio.novacraft.launcher.core.mods.HorizonEngine
import com.aistudio.novacraft.launcher.core.utils.Instance
import com.aistudio.novacraft.launcher.core.utils.VersionItem
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors

private data class HubLoaderBuild(val version: String, val badge: String)

private data class HubLoaderSpec(val id: String, val label: String)

private val HUB_ALL_LOADERS = listOf(
    HubLoaderSpec("vanilla", "Vanilla"),
    HubLoaderSpec("fabric", "Fabric"),
    HubLoaderSpec("quilt", "Quilt"),
    HubLoaderSpec("forge", "Forge"),
    HubLoaderSpec("neoforge", "NeoForge"),
    HubLoaderSpec(HorizonEngine.LOADER_ID, HorizonEngine.DISPLAY_NAME)
)

/**
 * Full-featured detail & installer inspector inside the single unified Version Hub.
 * Supports ALL loaders (Vanilla, Fabric, Quilt, Forge, NeoForge, Rust/Horizon),
 * selectable loader build versions, profile icon choice, and live Horizon availability checks.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun RemoteVersionInspector(
    version: VersionItem,
    instances: List<Instance>,
    onOpenExistingProfile: (Instance) -> Unit,
    onDownloadVersion: (Instance, Boolean) -> Unit
) {
    val context = LocalContext.current
    val horizonMcVersion by HorizonEngine.liveMcVersion.collectAsState()

    var selectedLoader by remember { mutableStateOf("vanilla") }
    var loaderBuilds by remember { mutableStateOf<List<HubLoaderBuild>>(emptyList()) }
    var selectedBuild by remember { mutableStateOf("") }
    var loaderBusy by remember { mutableStateOf(false) }
    var customName by remember(version.id) { mutableStateOf("Minecraft ${version.id}") }
    var selectedIcon by remember { mutableStateOf("crafting_table") }

    val isRust = selectedLoader == HorizonEngine.LOADER_ID
    val effectiveMcVersion = if (isRust) horizonMcVersion.ifBlank { version.id } else version.id
    val loaderLabel = HUB_ALL_LOADERS.firstOrNull { it.id == selectedLoader }?.label ?: "Vanilla"
    val lifecycleOwner = LocalLifecycleOwner.current
    var availabilityTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) availabilityTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val engineStatus = remember(isRust, availabilityTick) { if (isRust) HorizonEngine.availability(context) else null }
    val engineBlocked = engineStatus is HorizonEngine.Availability.Unavailable

    LaunchedEffect(version.id, selectedLoader, horizonMcVersion) {
        val targetMc = if (selectedLoader == HorizonEngine.LOADER_ID) horizonMcVersion.ifBlank { version.id } else version.id
        customName = when (selectedLoader) {
            "vanilla" -> "Minecraft $targetMc"
            HorizonEngine.LOADER_ID -> "$targetMc ${HorizonEngine.DISPLAY_NAME}"
            else -> "$targetMc $loaderLabel"
        }
        selectedIcon = when (selectedLoader) {
            "fabric" -> "fabric"
            "quilt" -> "quilt"
            "forge" -> "forge"
            "neoforge" -> "neoforge"
            else -> "crafting_table"
        }
        loaderBuilds = emptyList()
        selectedBuild = ""
        if (selectedLoader == "vanilla" || selectedLoader == HorizonEngine.LOADER_ID) {
            loaderBusy = false
            return@LaunchedEffect
        }
        loaderBusy = true
        when (selectedLoader) {
            "fabric", "quilt" -> {
                val loaders = FabricService.getFabricLoaders(targetMc).getOrNull() ?: emptyList()
                loaderBuilds = loaders.take(24).mapIndexed { i, v ->
                    HubLoaderBuild(v, if (i == 0) "latest" else "")
                }
                selectedBuild = loaders.firstOrNull() ?: ""
            }
            "forge" -> {
                val builds = ForgeService.getBuilds(targetMc, ForgeFlavor.FORGE).getOrNull() ?: emptyList()
                loaderBuilds = builds.take(24).map { b ->
                    HubLoaderBuild(
                        b.version,
                        when {
                            b.recommended -> "rec"
                            b.latest -> "latest"
                            else -> ""
                        }
                    )
                }
                selectedBuild = ForgeService.pickDefault(builds)?.version ?: ""
            }
            "neoforge" -> {
                val builds = ForgeService.getBuilds(targetMc, ForgeFlavor.NEOFORGE).getOrNull() ?: emptyList()
                loaderBuilds = builds.take(24).map { b ->
                    HubLoaderBuild(
                        b.version,
                        when {
                            b.recommended -> "rec"
                            b.latest -> "latest"
                            else -> ""
                        }
                    )
                }
                selectedBuild = ForgeService.pickDefault(builds)?.version ?: ""
            }
        }
        loaderBusy = false
    }

    val matchingExisting = instances.firstOrNull {
        it.mcVersion == effectiveMcVersion && it.loader.equals(selectedLoader, ignoreCase = true)
    }
    val alreadyInstalled = matchingExisting != null &&
        (isRust || (matchingExisting.isDownloaded && InstanceManager.isInstanceDownloaded(context, matchingExisting)))
    val recommendedJava = remember(effectiveMcVersion) {
        JavaRuntimeManager.getRecommendedRuntime(effectiveMcVersion)
    }
    val canDownload = when {
        isRust -> !engineBlocked
        selectedLoader == "vanilla" -> true
        else -> !loaderBusy && selectedBuild.isNotBlank()
    }
    val iconChoices = remember {
        listOf("crafting_table", "fabric", "quilt", "forge", "neoforge", "grass_block", "diamond_sword", "chest")
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Minecraft $effectiveMcVersion",
                    color = AmberUi.Text,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MiniMetaBadge(version.type.replace('_', ' ').uppercase(), AmberUi.TextDim)
                    if (version.releaseTime.isNotBlank()) {
                        MiniMetaBadge(version.releaseTime.take(10), AmberUi.TextDim)
                    }
                    MiniMetaBadge(
                        if (isRust) "RUST" else recommendedJava.replace("jre-", "Java "),
                        if (isRust) hubLoaderColor(HorizonEngine.LOADER_ID) else AmberUi.AccentSoft
                    )
                }
            }

            HorizontalDivider(color = AmberUi.Border, thickness = 1.dp)

            // All 6 loaders cleanly arranged in one horizontal scrollable row
            VersionHubSectionLabel("Loader")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                HUB_ALL_LOADERS.forEach { spec ->
                    val selected = selectedLoader == spec.id
                    val lc = hubLoaderColor(spec.id)
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (selected) lc.copy(alpha = 0.22f) else AmberUi.SurfaceRaised,
                                RoundedCornerShape(8.dp)
                            )
                            .border(
                                if (selected) 1.5.dp else 1.dp,
                                if (selected) lc else AmberUi.Border,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { selectedLoader = spec.id }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = spec.label,
                            color = if (selected) lc else AmberUi.TextDim,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            // Rust/Horizon availability notice
            if (isRust) {
                val warnColor = if (engineBlocked) AmberUi.Danger else NuxColors.SuccessGreen
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .background(warnColor.copy(alpha = 0.12f), RoundedCornerShape(9.dp))
                        .border(1.dp, warnColor.copy(alpha = 0.35f), RoundedCornerShape(9.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (engineBlocked) Icons.Outlined.WarningAmber else Icons.Outlined.ViewInAr,
                        contentDescription = null,
                        tint = warnColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = when (engineStatus) {
                            is HorizonEngine.Availability.Unavailable -> engineStatus.reason
                            is HorizonEngine.Availability.Ready -> if (engineStatus.lowRam) {
                                HorizonEngine.LOW_RAM_WARNING
                            } else {
                                stringResource(R.string.vhub_rust_ready)
                            }
                            null -> stringResource(R.string.vhub_rust_ready)
                        },
                        color = if (engineBlocked) AmberUi.Danger else AmberUi.Text,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else if (selectedLoader != "vanilla") {
                // Pickable loader build versions
                VersionHubSectionLabel(stringResource(R.string.vhub_loader_build))
                when {
                    loaderBusy -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            AmberSpinner(color = AmberUi.AccentSoft, modifier = Modifier.size(14.dp))
                            Text(
                                text = stringResource(R.string.common_loading),
                                color = AmberUi.AccentSoft,
                                fontSize = 11.sp
                            )
                        }
                    }
                    loaderBuilds.isEmpty() -> {
                        Text(
                            text = stringResource(R.string.vhub_loader_unavailable, loaderLabel, effectiveMcVersion),
                            color = AmberUi.Danger,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    else -> {
                        val recLabel = stringResource(R.string.vhub_tag_recommended)
                        val newLabel = stringResource(R.string.vhub_tag_latest)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            loaderBuilds.forEach { build ->
                                val tag = when (build.badge) {
                                    "rec" -> " · $recLabel"
                                    "latest" -> " · $newLabel"
                                    else -> ""
                                }
                                HubFilterChip(
                                    text = "${build.version}$tag",
                                    selected = selectedBuild == build.version,
                                    onClick = { selectedBuild = build.version },
                                    accent = hubLoaderColor(selectedLoader)
                                )
                            }
                        }
                    }
                }
            }

            if (matchingExisting == null) {
                VersionHubSectionLabel(stringResource(R.string.edit_instance_name_label))
                HubCompactTextField(
                    value = customName,
                    onValueChange = { customName = it.take(48) },
                    placeholder = "Minecraft $effectiveMcVersion",
                    icon = Icons.Outlined.Edit,
                    modifier = Modifier.testTag("vhub_dl_name_input")
                )

                VersionHubSectionLabel(stringResource(R.string.vhub_icon_label))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    iconChoices.forEach { iconKey ->
                        HubFilterChip(
                            text = iconKey.replace('_', ' ').replaceFirstChar { it.uppercase() },
                            selected = selectedIcon == iconKey,
                            onClick = { selectedIcon = iconKey }
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(NuxColors.SuccessGreen.copy(alpha = 0.12f), RoundedCornerShape(10.dp))
                        .border(1.dp, NuxColors.SuccessGreen.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = null,
                        tint = NuxColors.SuccessGreen,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.vhub_profile_exists),
                        color = AmberUi.Text,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        HorizontalDivider(color = AmberUi.Border, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AmberUi.ObsidianSlate.copy(alpha = 0.72f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (matchingExisting != null) {
                HubTonalButton(
                    text = stringResource(R.string.vhub_open_profile),
                    icon = Icons.Outlined.Layers,
                    onClick = { onOpenExistingProfile(matchingExisting) },
                    modifier = Modifier.testTag("vhub_open_existing_btn")
                )
            }
            HubPrimaryButton(
                text = when {
                    isRust && matchingExisting == null -> stringResource(R.string.vhub_create_rust_btn)
                    alreadyInstalled -> stringResource(R.string.version_dl_redownload_btn)
                    else -> stringResource(R.string.version_dl_download_btn)
                },
                icon = if (isRust) Icons.Outlined.ViewInAr else Icons.Outlined.CloudDownload,
                enabled = canDownload,
                onClick = {
                    if (!canDownload) return@HubPrimaryButton
                    val target = matchingExisting ?: Instance(
                        id = "inst_${System.currentTimeMillis()}",
                        name = customName.trim().ifBlank { "$effectiveMcVersion $loaderLabel" },
                        mcVersion = effectiveMcVersion,
                        loader = selectedLoader,
                        loaderVersion = if (selectedLoader == "vanilla" || isRust) "" else selectedBuild,
                        icon = selectedIcon,
                        javaRuntime = "auto",
                        isDownloaded = isRust
                    )
                    onDownloadVersion(target, matchingExisting != null)
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("version_dl_download_btn")
            )
        }
    }
}

@Composable
private fun MiniMetaBadge(text: String, tint: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AmberUi.SurfaceRaised, RoundedCornerShape(6.dp))
            .border(1.dp, AmberUi.Border, RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = tint,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

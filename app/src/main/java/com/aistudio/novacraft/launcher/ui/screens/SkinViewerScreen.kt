package com.aistudio.novacraft.launcher.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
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
import com.aistudio.novacraft.launcher.core.store.SkinAvatarProviderResult
import com.aistudio.novacraft.launcher.core.store.SkinRenderProvider
import com.aistudio.novacraft.launcher.core.store.SkinStoreService
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.dialogs.InteractiveSkin3DCanvas
import com.aistudio.novacraft.launcher.ui.dialogs.SkinAnim3D
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.amberGlass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val VIEWER_USERNAME_REGEX = Regex("^[A-Za-z0-9_]{3,16}$")

@Composable
fun SkinViewerScreen(
    onNavigateBack: () -> Unit,
    onOpenStudio: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val currentAccount by AccountManager.currentAccount.collectAsStateWithLifecycle()

    val initialPlayer = remember(currentAccount?.username) {
        val candidate = currentAccount?.username?.trim().orEmpty()
        if (candidate.matches(VIEWER_USERNAME_REGEX)) candidate else "Notch"
    }

    var inputQuery by remember { mutableStateOf(initialPlayer) }
    var activePlayer by remember { mutableStateOf(initialPlayer) }
    var fetchNonce by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(false) }
    var isApplying by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var results by remember { mutableStateOf<List<SkinAvatarProviderResult>>(emptyList()) }
    var selectedProvider by remember { mutableStateOf(SkinRenderProvider.MC_HEADS) }

    // 3D Stage State
    var autoRotate by remember { mutableStateOf(true) }
    var spinSpeed by remember { mutableFloatStateOf(1.0f) }
    var spinDirection by remember { mutableIntStateOf(1) }
    var anim3D by remember { mutableStateOf(SkinAnim3D.HERO) }
    var showCape3D by remember { mutableStateOf(true) }
    var slimOverride by remember { mutableStateOf<Boolean?>(null) }

    BackHandler(onBack = onNavigateBack)

    val fallbackSteve by produceState<Bitmap?>(initialValue = null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open("steve.png").use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }

    // Automatically cancels in-flight fetch when activePlayer or fetchNonce changes
    LaunchedEffect(activePlayer, fetchNonce) {
        val target = activePlayer.trim()
        if (!target.matches(VIEWER_USERNAME_REGEX)) return@LaunchedEffect
        isLoading = true
        validationError = null
        slimOverride = null
        val bundle = SkinStoreService.fetchSkinViewerBundle(target, avatarSize = 128)
        results = bundle.results
        val firstWithSkin = bundle.results.firstOrNull { it.hasSkin }
            ?: bundle.results.firstOrNull { it.hasAnyImage }
        if (firstWithSkin != null && bundle.results.none { it.provider == selectedProvider && it.hasSkin }) {
            selectedProvider = firstWithSkin.provider
        }
        isLoading = false
    }

    val submitLookup: (String) -> Unit = { raw ->
        val cleaned = raw.trim()
        if (!cleaned.matches(VIEWER_USERNAME_REGEX)) {
            validationError = context.getString(R.string.skin_viewer_invalid_username)
        } else {
            validationError = null
            inputQuery = cleaned
            if (cleaned.equals(activePlayer, ignoreCase = false)) {
                fetchNonce++
            } else {
                activePlayer = cleaned
            }
        }
    }

    val activeResult = remember(results, selectedProvider) {
        results.firstOrNull { it.provider == selectedProvider }
            ?: results.firstOrNull { it.hasSkin }
            ?: results.firstOrNull()
    }

    val elyCapeBitmap = remember(results) {
        results.firstOrNull { it.provider == SkinRenderProvider.ELY_BY }?.capeBitmap
            ?.takeIf { !it.isRecycled }
    }

    val stageSkinBitmap = remember(activeResult, fallbackSteve) {
        activeResult?.skinBitmap?.takeIf { !it.isRecycled }
            ?: fallbackSteve?.takeIf { !it.isRecycled }
    }

    val stageIsSlim = slimOverride ?: activeResult?.isSlim ?: false
    val onlineCount = remember(results) { results.count { it.hasAnyImage } }

    val quickPresets = remember(currentAccount?.username) {
        buildList {
            val accName = currentAccount?.username?.trim().orEmpty()
            if (accName.matches(VIEWER_USERNAME_REGEX)) add(accName)
            listOf("Notch", "Dream", "Technoblade", "Steve", "Alex").forEach { preset ->
                if (none { it.equals(preset, ignoreCase = true) }) add(preset)
            }
        }.take(6)
    }

    val applyProviderSkin: (SkinAvatarProviderResult) -> Unit = { res ->
        val acc = currentAccount
        if (acc == null) {
            Toast.makeText(context, context.getString(R.string.appearance_studio_no_account), Toast.LENGTH_SHORT).show()
        } else if (!res.hasSkin) {
            Toast.makeText(context, context.getString(R.string.skin_viewer_no_skin_texture), Toast.LENGTH_SHORT).show()
        } else {
            scope.launch {
                isApplying = true
                SkinStoreService.downloadSkinToAccount(context, acc.id, res.toSkinStoreItem()).fold(
                    onSuccess = { (file, model) ->
                        val updated = acc.copy(customSkinPath = file.absolutePath, skinModel = model)
                        AccountManager.updateAccount(context, updated)
                        AccountManager.selectAccount(context, updated)
                        SkinUtils.invalidateHeadCache(acc.id)
                        Toast.makeText(
                            context,
                            context.getString(R.string.skin_viewer_applied_toast, acc.username, res.provider.displayName),
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onFailure = { err ->
                        Toast.makeText(
                            context,
                            err.message ?: context.getString(R.string.skin_viewer_apply_failed),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                )
                isApplying = false
            }
        }
    }

    val exportProviderPng: (SkinAvatarProviderResult) -> Unit = { res ->
        val bmp = res.skinBitmap?.takeIf { !it.isRecycled }
        if (bmp == null) {
            Toast.makeText(context, context.getString(R.string.skin_viewer_no_skin_texture), Toast.LENGTH_SHORT).show()
        } else {
            val safeName = res.username.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "skin" }
            MainActivity.launchCreateDocument(context, "image/png", "${safeName}_${res.provider.id}.png") { uri ->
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("skin_viewer_screen"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header toolbar
        val headerShape = RoundedCornerShape(13.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .amberGlass(headerShape)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier.testTag("skin_viewer_back_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(android.R.string.cancel),
                    tint = AmberUi.Text,
                    modifier = Modifier.size(20.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(NuxColors.SkyBlueDark.copy(alpha = 0.22f))
                    .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.55f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ViewInAr,
                    contentDescription = null,
                    tint = NuxColors.SkyBlueDark,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.skin_viewer_title),
                    color = AmberUi.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.skin_viewer_subtitle, onlineCount, 3),
                    color = AmberUi.TextDim,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isLoading || isApplying) {
                AmberSpinner(modifier = Modifier.size(16.dp), color = AmberUi.AccentSoft, strokeWidth = 2.dp)
            }

            IconButton(
                onClick = { fetchNonce++ },
                modifier = Modifier.testTag("skin_viewer_refresh_btn")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = stringResource(R.string.skin_viewer_refresh),
                    tint = AmberUi.Text,
                    modifier = Modifier.size(19.dp)
                )
            }

            if (onOpenStudio != null) {
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFFA855F7).copy(alpha = 0.22f))
                        .border(1.dp, Color(0xFFA855F7).copy(alpha = 0.55f), RoundedCornerShape(9.dp))
                        .clickable(onClick = onOpenStudio)
                        .padding(horizontal = 9.dp)
                        .testTag("skin_viewer_open_studio_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = stringResource(R.string.appearance_studio_title),
                        tint = Color(0xFFD8B4FE),
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = stringResource(R.string.appearance_studio_open_btn),
                        color = AmberUi.Text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }

        // Player lookup bar + quick presets
        val searchShape = RoundedCornerShape(12.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(searchShape)
                .amberGlass(searchShape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xFF0E131B))
                        .border(
                            1.dp,
                            if (validationError != null) Color(0xFFEF4444) else AmberUi.Border,
                            RoundedCornerShape(9.dp)
                        )
                        .padding(horizontal = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonSearch,
                        contentDescription = null,
                        tint = AmberUi.TextDim,
                        modifier = Modifier.size(16.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (inputQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.skin_viewer_search_hint),
                                color = AmberUi.TextDim.copy(alpha = 0.7f),
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                        BasicTextField(
                            value = inputQuery,
                            onValueChange = {
                                inputQuery = it.take(16)
                                validationError = null
                            },
                            singleLine = true,
                            textStyle = TextStyle(color = AmberUi.Text, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(AmberUi.AccentSoft),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { submitLookup(inputQuery) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("skin_viewer_username_input")
                        )
                    }
                    if (inputQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                inputQuery = ""
                                validationError = null
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(android.R.string.cancel),
                                tint = AmberUi.TextDim,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(40.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(NuxColors.ForestGreen)
                        .clickable { submitLookup(inputQuery) }
                        .padding(horizontal = 13.dp)
                        .testTag("skin_viewer_lookup_btn"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Text(
                        text = stringResource(R.string.skin_viewer_load_btn),
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }

            AnimatedVisibility(visible = validationError != null, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(13.dp))
                    Text(
                        text = validationError.orEmpty(),
                        color = Color(0xFFFCA5A5),
                        fontSize = 10.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickPresets.forEach { preset ->
                    val active = activePlayer.equals(preset, ignoreCase = true)
                    ViewerChip(
                        label = preset,
                        selected = active,
                        accent = NuxColors.SkyBlueDark,
                        onClick = { submitLookup(preset) },
                        modifier = Modifier.testTag("skin_viewer_preset_${preset.lowercase()}")
                    )
                }
            }
        }

        // Responsive 3D Hero Stage + 3-API Comparison Workspace
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val wide = maxWidth >= 680.dp

            val heroStage: @Composable (Modifier) -> Unit = { mod ->
                val stageShape = RoundedCornerShape(14.dp)
                Column(
                    modifier = mod
                        .clip(stageShape)
                        .amberGlass(stageShape)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    // Provider pills switching 3D source live
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkinRenderProvider.entries.forEach { prov ->
                            val res = results.firstOrNull { it.provider == prov }
                            val selected = selectedProvider == prov
                            val ok = res?.hasSkin == true
                            val dotColor = when {
                                isLoading -> AmberUi.AccentSoft
                                ok -> Color(0xFF22C55E)
                                res?.hasAnyImage == true -> Color(0xFFF59E0B)
                                else -> Color(0xFFEF4444)
                            }
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) NuxColors.SkyBlueDark.copy(alpha = 0.28f) else AmberUi.Surface)
                                    .border(1.dp, if (selected) NuxColors.SkyBlueDark else AmberUi.Border, RoundedCornerShape(8.dp))
                                    .clickable {
                                        selectedProvider = prov
                                        slimOverride = null
                                    }
                                    .padding(horizontal = 8.dp)
                                    .testTag("skin_viewer_source_${prov.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                                Text(
                                    text = when (prov) {
                                        SkinRenderProvider.ELY_BY -> "Ely.by"
                                        SkinRenderProvider.MINOTAR -> "Minotar"
                                        SkinRenderProvider.MC_HEADS -> "MC-Heads"
                                    },
                                    color = if (selected) Color.White else AmberUi.TextDim,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // 3D Stage Canvas with radial spotlight backdrop
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (wide) Modifier.weight(1f) else Modifier.height(270.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .drawBehind {
                                drawRect(Color(0xFF0A0F17))
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color(0xFF1F3349).copy(alpha = 0.72f),
                                            Color(0xFF0A0F17).copy(alpha = 0.95f)
                                        ),
                                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                                        radius = size.maxDimension * 0.7f
                                    )
                                )
                            }
                            .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                    ) {
                        InteractiveSkin3DCanvas(
                            skinBitmap = stageSkinBitmap,
                            isSlim = stageIsSlim,
                            capeBitmap = elyCapeBitmap,
                            showCape = showCape3D && elyCapeBitmap != null,
                            onShowCapeToggle = if (elyCapeBitmap != null) ({ showCape3D = !showCape3D }) else null,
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

                        // Top-left live metadata badges
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            activeResult?.takeIf { it.hasSkin }?.let { r ->
                                ViewerBadge(
                                    text = if (r.isHd) "HD ${r.widthPx}×${r.heightPx}" else "${r.widthPx}×${r.heightPx}",
                                    color = if (r.isHd) Color(0xFFF59E0B) else NuxColors.ForestGreen
                                )
                                ViewerBadge(
                                    text = if (stageIsSlim) "SLIM" else "CLASSIC",
                                    color = NuxColors.SkyBlueDark
                                )
                            } ?: ViewerBadge(
                                text = stringResource(R.string.skin_viewer_fallback_preview),
                                color = AmberUi.TextDim
                            )
                        }

                        if (isLoading) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color.Black.copy(alpha = 0.65f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    AmberSpinner(modifier = Modifier.size(12.dp), color = AmberUi.AccentSoft, strokeWidth = 1.8.dp)
                                    Text(
                                        text = stringResource(R.string.skin_viewer_loading),
                                        color = AmberUi.Text,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Model toggle + quick actions for active 3D skin
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ViewerChip(
                            label = stringResource(if (stageIsSlim) R.string.skin_viewer_model_slim else R.string.skin_viewer_model_classic),
                            selected = stageIsSlim,
                            accent = Color(0xFFF59E0B),
                            onClick = { slimOverride = !stageIsSlim },
                            modifier = Modifier.testTag("skin_viewer_model_toggle")
                        )
                        if (activeResult?.hasSkin == true) {
                            ViewerActionPill(
                                icon = Icons.Outlined.Check,
                                label = stringResource(R.string.skin_viewer_apply_btn),
                                color = NuxColors.ForestGreen,
                                enabled = !isApplying,
                                onClick = { applyProviderSkin(activeResult) },
                                modifier = Modifier.testTag("skin_viewer_apply_active_btn")
                            )
                            ViewerActionPill(
                                icon = Icons.Outlined.Download,
                                label = stringResource(R.string.skin_viewer_export_btn),
                                color = NuxColors.SkyBlueDark,
                                enabled = true,
                                onClick = { exportProviderPng(activeResult) },
                                modifier = Modifier.testTag("skin_viewer_export_active_btn")
                            )
                        }
                    }
                }
            }

            val providersColumn: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (results.isEmpty() && isLoading) {
                        val cardShape = RoundedCornerShape(13.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(cardShape)
                                .amberGlass(cardShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AmberSpinner(modifier = Modifier.size(26.dp), color = AmberUi.AccentSoft, strokeWidth = 2.5.dp)
                                Text(
                                    text = stringResource(R.string.skin_viewer_fetching_apis, activePlayer),
                                    color = AmberUi.TextDim,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    } else if (results.isEmpty()) {
                        val cardShape = RoundedCornerShape(13.dp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(cardShape)
                                .amberGlass(cardShape)
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Outlined.Face, contentDescription = null, tint = AmberUi.TextDim, modifier = Modifier.size(28.dp))
                                Text(
                                    text = stringResource(R.string.skin_viewer_empty_hint),
                                    color = AmberUi.TextDim,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    } else {
                        results.forEach { res ->
                            SkinApiRenderCard(
                                result = res,
                                isSelected = selectedProvider == res.provider,
                                isApplying = isApplying,
                                onPreview3D = {
                                    selectedProvider = res.provider
                                    slimOverride = null
                                },
                                onApply = { applyProviderSkin(res) },
                                onExport = { exportProviderPng(res) },
                                onCopyUrl = {
                                    clipboard.setText(AnnotatedString(res.skinUrl))
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.skin_viewer_url_copied),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                }
            }

            if (wide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    heroStage(Modifier.weight(0.46f).fillMaxHeight())
                    Box(
                        modifier = Modifier
                            .weight(0.54f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                    ) {
                        providersColumn(Modifier.fillMaxWidth())
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    heroStage(Modifier.fillMaxWidth())
                    providersColumn(Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
private fun SkinApiRenderCard(
    result: SkinAvatarProviderResult,
    isSelected: Boolean,
    isApplying: Boolean,
    onPreview3D: () -> Unit,
    onApply: () -> Unit,
    onExport: () -> Unit,
    onCopyUrl: () -> Unit
) {
    val shape = RoundedCornerShape(13.dp)
    val statusColor = when {
        result.hasSkin -> Color(0xFF22C55E)
        result.hasAnyImage -> Color(0xFFF59E0B)
        else -> Color(0xFFEF4444)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .amberGlass(shape)
            .border(
                width = if (isSelected) 1.5.dp else 0.75.dp,
                color = if (isSelected) NuxColors.SkyBlueDark else AmberUi.Border,
                shape = shape
            )
            .padding(10.dp)
            .testTag("skin_viewer_card_${result.provider.id}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Card header: provider name, host, HTTP code, latency
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(statusColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = result.provider.displayName,
                    color = AmberUi.Text,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = result.provider.hostLabel,
                    color = AmberUi.TextDim,
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (result.httpCode > 0) {
                ViewerBadge(text = "HTTP ${result.httpCode}", color = statusColor)
            }
            if (result.latencyMs > 0L) {
                ViewerBadge(text = "${result.latencyMs}ms", color = AmberUi.TextDim)
            }
            ViewerBadge(text = result.provider.shortBadge, color = NuxColors.SkyBlueDark)
        }

        // Metadata badges row (dimensions, model, cloak)
        if (result.hasSkin) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ViewerBadge(
                    text = if (result.isHd) "HD ${result.widthPx}×${result.heightPx}" else "${result.widthPx}×${result.heightPx}",
                    color = if (result.isHd) Color(0xFFF59E0B) else NuxColors.ForestGreen
                )
                ViewerBadge(
                    text = if (result.isSlim) "SLIM" else "CLASSIC",
                    color = NuxColors.SkyBlueDark
                )
                if (result.capeBitmap != null) {
                    ViewerBadge(
                        text = stringResource(R.string.skin_viewer_cape_detected),
                        color = Color(0xFFA855F7)
                    )
                }
            }
        }

        // Avatar / Helm / Bust / Skin PNG preview gallery
        if (result.hasAnyImage) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                result.avatarBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                    RenderPreviewTile(
                        bitmap = bmp,
                        label = stringResource(R.string.skin_viewer_tile_avatar)
                    )
                }
                if (result.provider != SkinRenderProvider.ELY_BY) {
                    result.helmBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                        RenderPreviewTile(
                            bitmap = bmp,
                            label = stringResource(R.string.skin_viewer_tile_helm)
                        )
                    }
                    result.bustOrBodyBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                        RenderPreviewTile(
                            bitmap = bmp,
                            label = stringResource(
                                if (result.provider == SkinRenderProvider.MINOTAR) {
                                    R.string.skin_viewer_tile_bust
                                } else {
                                    R.string.skin_viewer_tile_body
                                }
                            )
                        )
                    }
                }
                result.skinBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                    RenderPreviewTile(
                        bitmap = bmp,
                        label = stringResource(R.string.skin_viewer_tile_sheet)
                    )
                }
                result.capeBitmap?.takeIf { !it.isRecycled }?.let { bmp ->
                    RenderPreviewTile(
                        bitmap = bmp,
                        label = stringResource(R.string.skin_viewer_tile_cape)
                    )
                }
            }
        } else {
            Text(
                text = result.errorMessage ?: stringResource(R.string.skin_viewer_provider_empty),
                color = Color(0xFFFCA5A5),
                fontSize = 10.5.sp
            )
        }

        // Card Actions Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (result.hasSkin) {
                ViewerActionPill(
                    icon = Icons.Outlined.Visibility,
                    label = stringResource(R.string.skin_viewer_preview_3d),
                    color = if (isSelected) NuxColors.SkyBlueDark else Color(0xFF64748B),
                    enabled = true,
                    onClick = onPreview3D,
                    modifier = Modifier.testTag("skin_viewer_preview_${result.provider.id}")
                )
                ViewerActionPill(
                    icon = Icons.Outlined.Check,
                    label = stringResource(R.string.skin_viewer_apply_btn),
                    color = NuxColors.ForestGreen,
                    enabled = !isApplying,
                    onClick = onApply,
                    modifier = Modifier.testTag("skin_viewer_apply_${result.provider.id}")
                )
                ViewerActionPill(
                    icon = Icons.Outlined.Download,
                    label = stringResource(R.string.skin_viewer_export_btn),
                    color = Color(0xFFA855F7),
                    enabled = true,
                    onClick = onExport,
                    modifier = Modifier.testTag("skin_viewer_export_${result.provider.id}")
                )
            }
            ViewerActionPill(
                icon = Icons.Outlined.ContentCopy,
                label = stringResource(R.string.skin_viewer_copy_url),
                color = Color(0xFF475569),
                enabled = true,
                onClick = onCopyUrl,
                modifier = Modifier.testTag("skin_viewer_copy_${result.provider.id}")
            )
        }
    }
}

@Composable
private fun RenderPreviewTile(
    bitmap: Bitmap,
    label: String
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF0E131B))
            .border(1.dp, AmberUi.Border, RoundedCornerShape(9.dp))
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = label,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = Modifier.size(60.dp)
        )
        Text(
            text = label,
            color = AmberUi.TextDim,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ViewerBadge(text: String, color: Color) {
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
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ViewerChip(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(28.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) accent.copy(alpha = 0.26f) else AmberUi.Surface)
            .border(1.dp, if (selected) accent else AmberUi.Border, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else AmberUi.TextDim,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ViewerActionPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (enabled) color.copy(alpha = 0.22f) else AmberUi.Surface.copy(alpha = 0.5f))
            .border(1.dp, if (enabled) color.copy(alpha = 0.65f) else AmberUi.Border, RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) color else AmberUi.TextDim,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            color = if (enabled) AmberUi.Text else AmberUi.TextDim,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

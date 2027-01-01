package com.aistudio.novacraft.launcher.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.NewReleases
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.launch.MCNewsFeed
import com.aistudio.novacraft.launcher.core.launch.MCNewsItem
import com.aistudio.novacraft.launcher.core.launch.MCNewsService
import com.aistudio.novacraft.launcher.core.launch.NewsKind
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.components.NuxNetworkImage
import com.aistudio.novacraft.launcher.ui.dialogs.MCNewsDialog
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.amberGlass

private enum class ModStoreEventFilter {
    ALL,
    NEWS,
    RELEASE,
    SNAPSHOT
}

@Composable
fun ModStoreEventsPane(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var feed by remember { mutableStateOf<MCNewsFeed?>(MCNewsService.getCachedFeed()?.copy(isCached = true)) }
    var isLoading by remember { mutableStateOf(feed == null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var activeFilter by remember { mutableStateOf(ModStoreEventFilter.ALL) }
    var query by remember { mutableStateOf("") }
    var readerInitialVersion by remember { mutableStateOf<String?>(null) }
    var showReaderDialog by remember { mutableStateOf(false) }

    LaunchedEffect(refreshNonce) {
        isLoading = true
        errorMessage = null
        val result = runCatching {
            MCNewsService.fetchFeed(forceRefresh = true)
        }.getOrElse { Result.failure(it) }
        result.fold(
            onSuccess = { loaded ->
                feed = loaded
                errorMessage = null
            },
            onFailure = { err ->
                if (feed == null) {
                    errorMessage = err.message ?: context.getString(R.string.mods_events_error)
                } else {
                    feed = feed?.copy(isCached = true)
                }
            }
        )
        isLoading = false
    }

    val filteredItems = remember(feed, activeFilter, query) {
        val raw = feed?.items.orEmpty()
        val byKind = when (activeFilter) {
            ModStoreEventFilter.ALL -> raw
            ModStoreEventFilter.NEWS -> raw.filter { it.kind == NewsKind.NEWS }
            ModStoreEventFilter.RELEASE -> raw.filter { it.kind == NewsKind.RELEASE }
            ModStoreEventFilter.SNAPSHOT -> raw.filter { it.kind == NewsKind.SNAPSHOT }
        }
        val trimmed = query.trim()
        if (trimmed.isBlank()) byKind
        else byKind.filter { item ->
            item.title.contains(trimmed, ignoreCase = true) ||
                item.summary.contains(trimmed, ignoreCase = true) ||
                item.version.contains(trimmed, ignoreCase = true) ||
                item.category.contains(trimmed, ignoreCase = true)
        }
    }

    val openExternalSafe: (String) -> Unit = { rawUrl ->
        val uri = runCatching { Uri.parse(rawUrl.trim()) }.getOrNull()
        if (uri != null && uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("mod_store_events_pane"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header Card
        val headerShape = RoundedCornerShape(16.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(headerShape)
                .amberGlass(headerShape)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(AmberUi.Accent.copy(alpha = 0.2f))
                    .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.5f), RoundedCornerShape(11.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Event,
                    contentDescription = null,
                    tint = AmberUi.AccentSoft,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.mods_events_title),
                    color = AmberUi.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = stringResource(R.string.mods_events_subtitle),
                    color = AmberUi.TextDim,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (feed?.isCached == true) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(NuxColors.Yellow.copy(alpha = 0.16f))
                        .border(1.dp, NuxColors.Yellow.copy(alpha = 0.45f), CircleShape)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = null,
                        tint = NuxColors.Yellow,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = stringResource(R.string.mods_events_cached),
                        color = NuxColors.Yellow,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(AmberUi.Surface)
                    .border(1.dp, AmberUi.Border, CircleShape)
                    .clickable(enabled = !isLoading) { refreshNonce++ }
                    .testTag("mods_events_refresh_btn"),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    AmberSpinner(
                        modifier = Modifier.size(16.dp),
                        color = AmberUi.AccentSoft,
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(R.string.mods_events_title),
                        tint = AmberUi.AccentSoft,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Filter Pills + Search Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    Triple(ModStoreEventFilter.ALL, R.string.mods_events_filter_all, Icons.Outlined.Event),
                    Triple(ModStoreEventFilter.NEWS, R.string.mods_events_filter_news, Icons.Outlined.Campaign),
                    Triple(ModStoreEventFilter.RELEASE, R.string.mods_events_filter_release, Icons.Outlined.NewReleases),
                    Triple(ModStoreEventFilter.SNAPSHOT, R.string.mods_events_filter_snapshot, Icons.Outlined.Science)
                ).forEach { (filter, labelRes, icon) ->
                    val selected = activeFilter == filter
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) AmberUi.Accent.copy(alpha = 0.24f) else AmberUi.Surface
                            )
                            .border(
                                1.dp,
                                if (selected) AmberUi.AccentEdge else AmberUi.Border,
                                CircleShape
                            )
                            .clickable { activeFilter = filter }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("mods_events_filter_${filter.name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) AmberUi.AccentSoft else AmberUi.TextDim,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = stringResource(labelRes),
                            color = if (selected) AmberUi.Text else AmberUi.TextDim,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Local search input
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AmberUi.Surface)
                .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = AmberUi.TextDim,
                modifier = Modifier.size(16.dp)
            )
            Box(modifier = Modifier.weight(1f)) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.mods_events_search_hint),
                        color = AmberUi.TextDim,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = AmberUi.Text,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    cursorBrush = SolidColor(AmberUi.AccentSoft),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mods_events_search_input")
                )
            }
            if (query.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable { query = "" },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.common_close),
                        tint = AmberUi.TextDim,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }

        // Main Content
        when {
            isLoading && feed == null -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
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
                            text = stringResource(R.string.mods_events_loading),
                            color = AmberUi.TextDim,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            errorMessage != null && filteredItems.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = AmberUi.Danger,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = errorMessage ?: stringResource(R.string.mods_events_error),
                            color = AmberUi.Text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmberUi.Accent)
                                .clickable { refreshNonce++ }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                .testTag("mods_events_retry_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.skin_store_retry),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            filteredItems.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.mods_events_empty),
                        color = AmberUi.TextDim,
                        fontSize = 12.5.sp
                    )
                }
            }

            else -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    val cols = when {
                        maxWidth < 520.dp -> 1
                        maxWidth < 860.dp -> 2
                        else -> 3
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(cols),
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 14.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            ModStoreEventCard(
                                item = item,
                                onOpenReader = {
                                    readerInitialVersion = item.version.ifBlank { null }
                                    showReaderDialog = true
                                },
                                onOpenWeb = {
                                    if (item.readMoreUrl.isNotBlank()) {
                                        openExternalSafe(item.readMoreUrl)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showReaderDialog) {
        MCNewsDialog(
            initialVersion = readerInitialVersion,
            onDismissRequest = { showReaderDialog = false }
        )
    }
}

@Composable
private fun ModStoreEventCard(
    item: MCNewsItem,
    onOpenReader: () -> Unit,
    onOpenWeb: () -> Unit
) {
    val badgeRes = when (item.kind) {
        NewsKind.RELEASE -> R.string.mods_events_badge_release
        NewsKind.SNAPSHOT -> R.string.mods_events_badge_snapshot
        NewsKind.NEWS -> R.string.mods_events_badge_event
    }
    val badgeColor = when (item.kind) {
        NewsKind.RELEASE -> AmberUi.ModrinthGreen
        NewsKind.SNAPSHOT -> NuxColors.Yellow
        NewsKind.NEWS -> AmberUi.AccentSoft
    }

    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AmberUi.Surface)
            .border(1.dp, AmberUi.Border, shape)
            .clickable(onClick = onOpenReader)
            .testTag("mods_event_card_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color(0xFF141A24))
        ) {
            if (item.imageUrl.isNotBlank()) {
                NuxNetworkImage(
                    model = item.imageUrl,
                    contentDescription = item.title,
                    fallbackInitials = item.version.ifBlank { "MC" },
                    shape = RoundedCornerShape(0.dp),
                    contentScale = ContentScale.Crop,
                    maxSidePx = 640,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.65f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(badgeColor.copy(alpha = 0.9f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(badgeRes),
                        color = Color.Black,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
                if (item.version.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.Black.copy(alpha = 0.72f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.version,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
            if (item.displayDate.isNotBlank()) {
                Text(
                    text = item.displayDate,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = item.title,
                color = AmberUi.Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (item.summary.isNotBlank()) {
                Text(
                    text = item.summary,
                    color = AmberUi.TextDim,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 36.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AmberUi.Accent.copy(alpha = 0.2f))
                        .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenReader)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.mods_events_open_reader),
                        color = AmberUi.AccentSoft,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (item.readMoreUrl.startsWith("https://", ignoreCase = true)) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberUi.SurfaceRaised)
                            .border(1.dp, AmberUi.Border, RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenWeb),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.OpenInBrowser,
                            contentDescription = stringResource(R.string.mods_events_read_more),
                            tint = AmberUi.Text,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

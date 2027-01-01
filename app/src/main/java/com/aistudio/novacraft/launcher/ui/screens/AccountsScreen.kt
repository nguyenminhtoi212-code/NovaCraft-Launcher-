package com.aistudio.novacraft.launcher.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Login
import androidx.compose.material.icons.outlined.NoEncryptionGmailerrorred
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.AccountManager
import com.aistudio.novacraft.launcher.core.account.MicrosoftAuthService
import com.aistudio.novacraft.launcher.core.utils.SettingsManager
import com.aistudio.novacraft.launcher.core.utils.UserAccount
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.components.AmberToggle
import com.aistudio.novacraft.launcher.ui.components.NuxButton
import com.aistudio.novacraft.launcher.ui.components.NuxDialog
import com.aistudio.novacraft.launcher.ui.dialogs.NuxWardrobeDialog
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import kotlinx.coroutines.launch

/**
 * Refreshed, compact, aligned Accounts screen:
 * - Centered max-width container so tablets/wide screens never stretch or zoom awkwardly.
 * - Compact horizontal profile card on phones (+ bounded 3D preview dialog) to prevent crowding.
 * - Balanced 2-column layout on wider screens with bounded, seam-free 3D preview stage.
 * - Strict 1:1 avatars, >= 48.dp touch targets, single-line ellipsized rows, full EN/VI parity.
 */
@Composable
fun AccountsScreen(
    onNavigateBack: () -> Unit,
    onOpenMods: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenAppearance: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val accounts by AccountManager.accounts.collectAsState()
    val currentAccount by AccountManager.currentAccount.collectAsState()
    val settings by SettingsManager.settings.collectAsState()

    var workspaceTab by remember { mutableIntStateOf(0) }
    var typeFilter by remember { mutableStateOf("all") }
    var accountToDelete by remember { mutableStateOf<UserAccount?>(null) }
    var accountForWardrobe by remember { mutableStateOf<UserAccount?>(null) }
    var show3dPreviewDialog by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }

    LaunchedEffect(accounts.isEmpty()) {
        if (accounts.isEmpty()) workspaceTab = 1
    }

    BackHandler(enabled = accounts.isNotEmpty() && workspaceTab == 1) {
        workspaceTab = 0
    }

    val openWardrobe: (UserAccount) -> Unit = { acc ->
        AccountManager.selectAccount(context, acc)
        if (onOpenAppearance != null) {
            onOpenAppearance()
        } else if (acc.safeAccountType == "microsoft") {
            Toast.makeText(
                context,
                context.getString(R.string.appearance_studio_mojang_hint),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            accountForWardrobe = acc
        }
    }

    val toggleOfflineMode: () -> Unit = {
        val nextOffline = !settings.offlineMode
        SettingsManager.updateSettings(context, settings.copy(offlineMode = nextOffline))
        Toast.makeText(
            context,
            context.getString(
                if (nextOffline) R.string.acct_mode_offline_toast else R.string.acct_mode_online_toast
            ),
            Toast.LENGTH_SHORT
        ).show()
    }

    val refreshMicrosoftAccount: (UserAccount) -> Unit = { acc ->
        if (acc.safeAccountType == "microsoft" && !refreshing) {
            coroutineScope.launch {
                refreshing = true
                MicrosoftAuthService.refreshMicrosoftAccount(acc)
                    .onSuccess { fresh ->
                        AccountManager.updateAccount(context, fresh)
                        Toast.makeText(
                            context,
                            context.getString(R.string.acct_refresh_ok),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                    .onFailure { e ->
                        Toast.makeText(
                            context,
                            e.message ?: context.getString(R.string.acct_refresh_fail),
                            Toast.LENGTH_LONG
                        ).show()
                    }
                refreshing = false
            }
        }
    }

    val updatePersistence: (Boolean) -> Unit = { enabled ->
        SettingsManager.updateSettings(context, settings.copy(persistAccountSession = enabled))
        AccountManager.setSessionPersistence(context, enabled)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 980.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val isCompact = maxWidth < 680.dp
            val isTightHeader = maxWidth < 500.dp

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // ── Top Header Bar ──
                AccountsHeaderBar(
                    isTightHeader = isTightHeader,
                    offlineMode = settings.offlineMode,
                    hasAccounts = accounts.isNotEmpty(),
                    showingLoginTab = workspaceTab == 1,
                    onNavigateBack = onNavigateBack,
                    onOpenMods = onOpenMods,
                    onOpenSettings = onOpenSettings,
                    onToggleMode = toggleOfflineMode,
                    onToggleAddTab = { workspaceTab = if (workspaceTab == 1) 0 else 1 }
                )

                // ── Main Content ──
                if (accounts.isEmpty()) {
                    AccountsEmptyOnboarding(
                        offlineMode = settings.offlineMode,
                        persistSession = settings.persistAccountSession,
                        onTogglePersist = updatePersistence,
                        onAccountLoggedIn = { newAcc, alreadyStored ->
                            if (!alreadyStored) {
                                AccountManager.addAccount(context, newAcc)
                            }
                            Toast.makeText(
                                context,
                                context.getString(R.string.acct_welcome_toast, newAcc.username),
                                Toast.LENGTH_SHORT
                            ).show()
                            workspaceTab = 0
                        },
                        useWideLayout = !isCompact,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                } else {
                    val activeAccount = currentAccount ?: accounts.first()
                    if (isCompact) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .widthIn(max = 580.dp)
                                .align(Alignment.CenterHorizontally)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CompactActiveProfileCard(
                                account = activeAccount,
                                offlineMode = settings.offlineMode,
                                persistSession = settings.persistAccountSession,
                                refreshing = refreshing,
                                onWardrobe = { openWardrobe(activeAccount) },
                                onRefresh = { refreshMicrosoftAccount(activeAccount) },
                                onOpen3dPreview = { show3dPreviewDialog = true },
                                onDelete = { accountToDelete = activeAccount },
                                modifier = Modifier.fillMaxWidth()
                            )
                            AccountWorkspaceCard(
                                accounts = accounts,
                                currentAccountId = activeAccount.id,
                                workspaceTab = workspaceTab,
                                onSelectTab = { workspaceTab = it },
                                typeFilter = typeFilter,
                                onSelectFilter = { typeFilter = it },
                                persistSession = settings.persistAccountSession,
                                onTogglePersist = updatePersistence,
                                onSelectAccount = { picked ->
                                    AccountManager.selectAccount(context, picked)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.acct_switched_toast, picked.username),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onWardrobeAccount = openWardrobe,
                                onDeleteAccount = { accountToDelete = it },
                                onAccountLoggedIn = { newAcc, alreadyStored ->
                                    if (!alreadyStored) {
                                        AccountManager.addAccount(context, newAcc)
                                    }
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.acct_added_toast, newAcc.username),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    workspaceTab = 0
                                },
                                scrollableList = false,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            WideActiveProfileCard(
                                account = activeAccount,
                                offlineMode = settings.offlineMode,
                                persistSession = settings.persistAccountSession,
                                refreshing = refreshing,
                                onWardrobe = { openWardrobe(activeAccount) },
                                onRefresh = { refreshMicrosoftAccount(activeAccount) },
                                onDelete = { accountToDelete = activeAccount },
                                modifier = Modifier
                                    .weight(0.42f)
                                    .fillMaxHeight()
                            )
                            AccountWorkspaceCard(
                                accounts = accounts,
                                currentAccountId = activeAccount.id,
                                workspaceTab = workspaceTab,
                                onSelectTab = { workspaceTab = it },
                                typeFilter = typeFilter,
                                onSelectFilter = { typeFilter = it },
                                persistSession = settings.persistAccountSession,
                                onTogglePersist = updatePersistence,
                                onSelectAccount = { picked ->
                                    AccountManager.selectAccount(context, picked)
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.acct_switched_toast, picked.username),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                },
                                onWardrobeAccount = openWardrobe,
                                onDeleteAccount = { accountToDelete = it },
                                onAccountLoggedIn = { newAcc, alreadyStored ->
                                    if (!alreadyStored) {
                                        AccountManager.addAccount(context, newAcc)
                                    }
                                    Toast.makeText(
                                        context,
                                        context.getString(R.string.acct_added_toast, newAcc.username),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    workspaceTab = 0
                                },
                                scrollableList = true,
                                modifier = Modifier
                                    .weight(0.58f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }
            }
        }
    }

    if (show3dPreviewDialog && accounts.isNotEmpty()) {
        val activeAccount = currentAccount ?: accounts.first()
        SkinPreviewDialog(
            account = activeAccount,
            onDismiss = { show3dPreviewDialog = false }
        )
    }

    accountForWardrobe?.let { wardrobeAccount ->
        NuxWardrobeDialog(
            account = wardrobeAccount,
            onDismissRequest = { accountForWardrobe = null },
            onSaved = { accountForWardrobe = null }
        )
    }

    accountToDelete?.let { deleteTarget ->
        DeleteAccountDialog(
            target = deleteTarget,
            onDismiss = { accountToDelete = null }
        )
    }
}

@Composable
private fun AccountsHeaderBar(
    isTightHeader: Boolean,
    offlineMode: Boolean,
    hasAccounts: Boolean,
    showingLoginTab: Boolean,
    onNavigateBack: () -> Unit,
    onOpenMods: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleMode: () -> Unit,
    onToggleAddTab: () -> Unit
) {
    val navLabel = stringResource(R.string.acct_nav_label)
    val toggleLabel = stringResource(if (showingLoginTab) R.string.acct_btn_profiles else R.string.acct_btn_add)
    val toggleIcon = if (showingLoginTab) Icons.Outlined.People else Icons.Outlined.PersonAdd

    if (isTightHeader) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
            ) {
                AmberNavPill(
                    active = "accounts",
                    activeLabel = navLabel,
                    onBack = onNavigateBack,
                    onMods = onOpenMods,
                    onAccounts = {},
                    onSettings = onOpenSettings
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ConnectionModePill(
                    offlineMode = offlineMode,
                    onClick = onToggleMode,
                    modifier = Modifier.weight(1f)
                )
                if (hasAccounts) {
                    AmberPillButton(
                        text = toggleLabel,
                        icon = toggleIcon,
                        filled = !showingLoginTab,
                        onClick = onToggleAddTab,
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("accounts_add_button")
                    )
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AmberNavPill(
                active = "accounts",
                activeLabel = navLabel,
                onBack = onNavigateBack,
                onMods = onOpenMods,
                onAccounts = {},
                onSettings = onOpenSettings
            )
            Spacer(modifier = Modifier.weight(1f))
            ConnectionModePill(
                offlineMode = offlineMode,
                onClick = onToggleMode
            )
            if (hasAccounts) {
                AmberPillButton(
                    text = toggleLabel,
                    icon = toggleIcon,
                    filled = !showingLoginTab,
                    onClick = onToggleAddTab,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("accounts_add_button")
                )
            }
        }
    }
}

@Composable
private fun ConnectionModePill(
    offlineMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (offlineMode) NuxColors.Yellow else AmberUi.ModrinthGreen
    val label = stringResource(if (offlineMode) R.string.acct_mode_offline else R.string.acct_mode_online)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .background(accent.copy(alpha = if (AmberUi.isDark) 0.14f else 0.11f), CircleShape)
            .border(1.dp, accent.copy(alpha = 0.55f), CircleShape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("accounts_mode_toggle_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = if (offlineMode) Icons.Outlined.WifiOff else Icons.Outlined.Wifi,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = AmberUi.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountsEmptyOnboarding(
    offlineMode: Boolean,
    persistSession: Boolean,
    onTogglePersist: (Boolean) -> Unit,
    onAccountLoggedIn: (UserAccount, Boolean) -> Unit,
    useWideLayout: Boolean,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier.verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .clip(cardShape)
                .background(AmberUi.Surface, cardShape)
                .border(1.dp, AmberUi.BorderStrong, cardShape)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberUi.Accent.copy(alpha = 0.16f))
                        .border(1.dp, AmberUi.AccentEdge.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = AmberUi.AccentSoft,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.acct_onboarding_title),
                        color = AmberUi.Text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.acct_onboarding_subtitle),
                        color = AmberUi.TextDim,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberUi.SurfaceRaised)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (offlineMode) Icons.Outlined.WifiOff else Icons.Outlined.Wifi,
                    contentDescription = null,
                    tint = if (offlineMode) NuxColors.Yellow else AmberUi.ModrinthGreen,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = stringResource(
                        if (offlineMode) R.string.acct_onboarding_mode_offline else R.string.acct_onboarding_mode_online
                    ),
                    color = AmberUi.TextDim,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(modifier = Modifier.testTag("accounts_session_persist_switch")) {
                    AmberToggle(checked = persistSession, onChange = onTogglePersist)
                }
            }

            UnifiedLoginComposer(
                verticalProviderRail = useWideLayout,
                onAccountLoggedIn = onAccountLoggedIn
            )
        }
    }
}

/**
 * Compact horizontal active profile summary card for phone/portrait screens.
 * Keeps avatar, badges, UUID, and action buttons tightly aligned with zero oversizing.
 */
@Composable
private fun CompactActiveProfileCard(
    account: UserAccount,
    offlineMode: Boolean,
    persistSession: Boolean,
    refreshing: Boolean,
    onWardrobe: () -> Unit,
    onRefresh: () -> Unit,
    onOpen3dPreview: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val type = account.safeAccountType
    val accent = acctAccent(type)
    val cardShape = RoundedCornerShape(18.dp)

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(AmberUi.Surface, cardShape)
            .border(1.dp, AmberUi.BorderStrong, cardShape)
            .padding(12.dp)
            .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow)),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AccountAvatarFrame(
                account = account,
                frameSize = 54.dp,
                cornerRadius = 14.dp,
                accent = accent,
                borderWidth = 1.5.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = account.username,
                    color = AmberUi.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AccountTypePill(type)
                    if (offlineMode && type != "offline") {
                        ProfileMiniBadge(
                            text = stringResource(R.string.acct_offline_session_badge),
                            color = NuxColors.Yellow
                        )
                    } else if (type == "microsoft") {
                        ProfileMiniBadge(
                            text = stringResource(R.string.acct_verified_badge),
                            color = AmberUi.ModrinthGreen
                        )
                    }
                }
            }
            AccountIconAction(
                icon = Icons.Outlined.ViewInAr,
                description = stringResource(R.string.acct_preview_3d_title),
                onClick = onOpen3dPreview,
                tint = AmberUi.AccentSoft,
                ring = true,
                modifier = Modifier.testTag("accounts_preview_3d_btn")
            )
        }

        ProfileMetaStrip(
            uuid = account.uuid,
            persistSession = persistSession
        )

        ProfileActionRow(
            type = type,
            refreshing = refreshing,
            onWardrobe = onWardrobe,
            onRefresh = onRefresh,
            onDelete = onDelete
        )
    }
}

/**
 * Balanced left-column active profile card for wide/landscape/tablet layouts.
 * Includes a strictly bounded, seam-free 3D skin preview frame.
 */
@Composable
private fun WideActiveProfileCard(
    account: UserAccount,
    offlineMode: Boolean,
    persistSession: Boolean,
    refreshing: Boolean,
    onWardrobe: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val type = account.safeAccountType
    val accent = acctAccent(type)
    val dark = AmberUi.isDark
    val cardShape = RoundedCornerShape(18.dp)
    val stageShape = RoundedCornerShape(14.dp)
    val stageBrush = remember(dark) {
        if (dark) {
            Brush.radialGradient(listOf(Color(0xFF152242), Color(0xFF0A1020)))
        } else {
            Brush.radialGradient(listOf(Color(0xFFF1F6FD), Color(0xFFDFE9F6)))
        }
    }
    var previewAngle by remember(account.id) { mutableFloatStateOf(0.45f) }

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(AmberUi.Surface, cardShape)
            .border(1.dp, AmberUi.BorderStrong, cardShape)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Identity Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            AccountAvatarFrame(
                account = account,
                frameSize = 48.dp,
                cornerRadius = 12.dp,
                accent = accent,
                borderWidth = 1.5.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = account.username,
                    color = AmberUi.Text,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AccountTypePill(type)
                    if (offlineMode && type != "offline") {
                        ProfileMiniBadge(
                            text = stringResource(R.string.acct_offline_session_badge),
                            color = NuxColors.Yellow
                        )
                    } else if (type == "microsoft") {
                        ProfileMiniBadge(
                            text = stringResource(R.string.acct_verified_badge),
                            color = AmberUi.ModrinthGreen
                        )
                    }
                }
            }
        }

        // Bounded 3D Preview Stage (never blows up or overflows)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = true)
                .heightIn(min = 152.dp, max = 236.dp)
                .clip(stageShape)
                .background(stageBrush, stageShape)
                .border(1.dp, AmberUi.Border, stageShape)
        ) {
            AccountSkinPreview(
                account = account,
                angleOverride = previewAngle,
                onAngleChange = { previewAngle = it },
                fallbackAvatarSize = 72.dp,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 10.dp, bottom = 28.dp)
            )

            val modelLabel = stringResource(
                if (account.safeSkinModel == "slim") R.string.acct_model_slim else R.string.acct_model_classic
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 7.dp)
                    .clip(CircleShape)
                    .background(AmberUi.Surface.copy(alpha = 0.88f), CircleShape)
                    .border(1.dp, AmberUi.Border, CircleShape)
                    .clickable { previewAngle = 0.45f }
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stringResource(R.string.acct_preview_hint, modelLabel),
                    color = AmberUi.TextDim,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        ProfileMetaStrip(
            uuid = account.uuid,
            persistSession = persistSession
        )

        ProfileActionRow(
            type = type,
            refreshing = refreshing,
            onWardrobe = onWardrobe,
            onRefresh = onRefresh,
            onDelete = onDelete
        )
    }
}

@Composable
private fun ProfileMetaStrip(
    uuid: String,
    persistSession: Boolean
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val shortUuid = remember(uuid) {
        if (uuid.length >= 12) "${uuid.take(8)}…${uuid.takeLast(4)}" else uuid.ifBlank { "—" }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AmberUi.SurfaceRaised)
                .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                .clickable(enabled = uuid.isNotBlank()) {
                    clipboard.setText(AnnotatedString(uuid))
                    Toast.makeText(
                        context,
                        context.getString(R.string.acct_uuid_copied),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Fingerprint,
                contentDescription = stringResource(R.string.acct_uuid_copy_cd),
                tint = AmberUi.TextDim,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = shortUuid,
                color = AmberUi.Text,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(AmberUi.SurfaceRaised)
                .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = if (persistSession) Icons.Outlined.Save else Icons.Outlined.Schedule,
                contentDescription = null,
                tint = if (persistSession) AmberUi.ModrinthGreen else AmberUi.TextDim,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = stringResource(
                    if (persistSession) R.string.acct_persist_on_short else R.string.acct_persist_off_short
                ),
                color = AmberUi.Text,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ProfileActionRow(
    type: String,
    refreshing: Boolean,
    onWardrobe: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompactActionButton(
            label = stringResource(R.string.acct_action_skin),
            icon = Icons.Outlined.Checkroom,
            accent = AmberUi.AccentSoft,
            onClick = onWardrobe,
            modifier = Modifier
                .weight(1f)
                .testTag("account_wardrobe_button")
        )
        if (type == "microsoft") {
            CompactActionButton(
                label = stringResource(
                    if (refreshing) R.string.acct_action_refreshing else R.string.acct_action_refresh
                ),
                icon = Icons.Outlined.Refresh,
                accent = NuxColors.SkyBlueDark,
                busy = refreshing,
                onClick = onRefresh,
                modifier = Modifier
                    .weight(1f)
                    .testTag("account_refresh_button")
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(AmberUi.Danger.copy(alpha = 0.13f))
                .border(1.dp, AmberUi.Danger.copy(alpha = 0.38f), RoundedCornerShape(11.dp))
                .clickable { onDelete() }
                .testTag("account_delete_button"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = stringResource(R.string.acct_action_delete_cd),
                tint = AmberUi.Danger,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}

@Composable
private fun ProfileMiniBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.36f), RoundedCornerShape(6.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CompactActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    busy: Boolean = false
) {
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(AmberUi.SurfaceRaised)
            .border(1.dp, AmberUi.Border, RoundedCornerShape(11.dp))
            .clickable(enabled = !busy) { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (busy) {
            AmberSpinner(
                modifier = Modifier.size(15.dp),
                color = accent,
                strokeWidth = 2.dp
            )
        } else {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = AmberUi.Text,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun AccountWorkspaceCard(
    accounts: List<UserAccount>,
    currentAccountId: String,
    workspaceTab: Int,
    onSelectTab: (Int) -> Unit,
    typeFilter: String,
    onSelectFilter: (String) -> Unit,
    persistSession: Boolean,
    onTogglePersist: (Boolean) -> Unit,
    onSelectAccount: (UserAccount) -> Unit,
    onWardrobeAccount: (UserAccount) -> Unit,
    onDeleteAccount: (UserAccount) -> Unit,
    onAccountLoggedIn: (UserAccount, Boolean) -> Unit,
    scrollableList: Boolean,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(18.dp)
    val filteredAccounts by remember(accounts, typeFilter) {
        derivedStateOf {
            if (typeFilter == "all") accounts else accounts.filter { it.safeAccountType == typeFilter }
        }
    }
    val hasMultipleTypes by remember(accounts) {
        derivedStateOf { accounts.map { it.safeAccountType }.distinct().size > 1 }
    }

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(AmberUi.Surface, cardShape)
            .border(1.dp, AmberUi.Border, cardShape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Segmented Tabs (48.dp guaranteed touch target)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(AmberUi.SurfaceRaised)
                .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            WorkspaceTabChip(
                label = stringResource(R.string.acct_tab_saved, accounts.size),
                icon = Icons.Outlined.Group,
                selected = workspaceTab == 0,
                onClick = { onSelectTab(0) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("accounts_tab_saved")
            )
            WorkspaceTabChip(
                label = stringResource(R.string.acct_tab_login),
                icon = Icons.Outlined.Login,
                selected = workspaceTab == 1,
                onClick = { onSelectTab(1) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("accounts_tab_login")
            )
        }

        if (workspaceTab == 0) {
            // Session Persistence Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberUi.SurfaceRaised)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            (if (persistSession) AmberUi.ModrinthGreen else AmberUi.TextDim).copy(alpha = 0.14f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (persistSession) Icons.Outlined.VerifiedUser else Icons.Outlined.NoEncryptionGmailerrorred,
                        contentDescription = null,
                        tint = if (persistSession) AmberUi.ModrinthGreen else AmberUi.TextDim,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.acct_persist_title),
                        color = AmberUi.Text,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(
                            if (persistSession) R.string.acct_persist_on_desc else R.string.acct_persist_off_desc
                        ),
                        color = AmberUi.TextDim,
                        fontSize = 11.sp,
                        lineHeight = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Box(modifier = Modifier.testTag("accounts_session_persist_switch")) {
                    AmberToggle(checked = persistSession, onChange = onTogglePersist)
                }
            }

            // Provider Filter Strip (only shown when user has multiple account types)
            if (hasMultipleTypes) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filterOptions = listOf(
                        "all" to stringResource(R.string.acct_filter_all),
                        "microsoft" to stringResource(R.string.acct_type_microsoft),
                        "elyby" to stringResource(R.string.acct_type_elyby),
                        "offline" to stringResource(R.string.acct_type_offline)
                    )
                    filterOptions.forEach { (key, label) ->
                        val selected = typeFilter == key
                        val chipAccent = if (key == "all") AmberUi.Accent else acctAccent(key)
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onSelectFilter(key) }
                                .testTag("accounts_filter_$key"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (selected) chipAccent.copy(alpha = 0.18f) else AmberUi.SurfaceRaised
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) chipAccent.copy(alpha = 0.7f) else AmberUi.Border,
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) AmberUi.Text else AmberUi.TextDim,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            if (filteredAccounts.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.acct_empty_filter),
                        color = AmberUi.TextDim,
                        fontSize = 12.sp
                    )
                }
            } else if (scrollableList) {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 4.dp)
                ) {
                    items(filteredAccounts, key = { it.id }) { acc ->
                        SavedAccountRow(
                            account = acc,
                            isCurrent = acc.id == currentAccountId,
                            onSelect = { onSelectAccount(acc) },
                            onWardrobe = { onWardrobeAccount(acc) },
                            onDelete = { onDeleteAccount(acc) }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    filteredAccounts.forEach { acc ->
                        SavedAccountRow(
                            account = acc,
                            isCurrent = acc.id == currentAccountId,
                            onSelect = { onSelectAccount(acc) },
                            onWardrobe = { onWardrobeAccount(acc) },
                            onDelete = { onDeleteAccount(acc) }
                        )
                    }
                }
            }
        } else {
            val loginContentMod = if (scrollableList) {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            } else {
                Modifier.fillMaxWidth()
            }
            Column(modifier = loginContentMod) {
                UnifiedLoginComposer(onAccountLoggedIn = onAccountLoggedIn)
            }
        }
    }
}

@Composable
private fun WorkspaceTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (selected) NuxColors.Yellow else Color.Transparent, shape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) NuxColors.Ink else AmberUi.TextDim,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = if (selected) NuxColors.Ink else AmberUi.Text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SavedAccountRow(
    account: UserAccount,
    isCurrent: Boolean,
    onSelect: () -> Unit,
    onWardrobe: () -> Unit,
    onDelete: () -> Unit
) {
    val type = account.safeAccountType
    val accent = acctAccent(type)
    val shape = RoundedCornerShape(13.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clip(shape)
            .background(
                if (isCurrent) accent.copy(alpha = if (AmberUi.isDark) 0.14f else 0.10f) else AmberUi.SurfaceRaised,
                shape
            )
            .border(
                if (isCurrent) 1.5.dp else 1.dp,
                if (isCurrent) accent.copy(alpha = 0.78f) else AmberUi.Border,
                shape
            )
            .clickable { onSelect() }
            .padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        AccountAvatarFrame(
            account = account,
            frameSize = 42.dp,
            cornerRadius = 11.dp,
            accent = accent
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = account.username,
                    color = AmberUi.Text,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isCurrent) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(NuxColors.Yellow)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.acct_active_badge),
                            color = NuxColors.Ink,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AccountTypePill(type)
                Text(
                    text = acctTypeDesc(type),
                    color = AmberUi.TextDim,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            if (type != "microsoft") {
                AccountIconAction(
                    icon = Icons.Outlined.Checkroom,
                    description = stringResource(R.string.acct_action_skin_cd, account.username),
                    onClick = onWardrobe,
                    tint = AmberUi.TextDim
                )
            }
            AccountIconAction(
                icon = Icons.Outlined.Delete,
                description = stringResource(R.string.acct_action_delete_user_cd, account.username),
                onClick = onDelete,
                tint = AmberUi.Danger.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
private fun SkinPreviewDialog(
    account: UserAccount,
    onDismiss: () -> Unit
) {
    var angle by remember(account.id) { mutableFloatStateOf(0.45f) }
    val dark = AmberUi.isDark
    val stageBrush = remember(dark) {
        if (dark) {
            Brush.radialGradient(listOf(Color(0xFF152242), Color(0xFF0A1020)))
        } else {
            Brush.radialGradient(listOf(Color(0xFFF1F6FD), Color(0xFFDFE9F6)))
        }
    }
    val modelLabel = stringResource(
        if (account.safeSkinModel == "slim") R.string.acct_model_slim else R.string.acct_model_classic
    )

    NuxDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(0.9f)
            .widthIn(max = 360.dp)
            .wrapContentHeight(),
        compact = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.username,
                        color = AmberUi.Text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = modelLabel,
                        color = AmberUi.TextDim,
                        fontSize = 11.sp
                    )
                }
                AccountIconAction(
                    icon = Icons.Outlined.Close,
                    description = stringResource(R.string.acct_close_cd),
                    ring = true,
                    onClick = onDismiss
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(228.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(stageBrush, RoundedCornerShape(14.dp))
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(14.dp))
            ) {
                AccountSkinPreview(
                    account = account,
                    angleOverride = angle,
                    onAngleChange = { angle = it },
                    fallbackAvatarSize = 84.dp,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 12.dp)
                )
            }

            NuxButton(
                onClick = { angle = 0.45f },
                backgroundColor = AmberUi.SurfaceRaised,
                contentColor = AmberUi.Text,
                cornerRadius = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.acct_preview_reset),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.5.sp
                )
            }
        }
    }
}

/** Delete confirmation dialog used by both AccountsScreen and Home quick menu. */
@Composable
internal fun DeleteAccountDialog(
    target: UserAccount,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val typeLabel = acctTypeLabel(target.safeAccountType)
    NuxDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(0.92f)
            .widthIn(max = 400.dp)
            .wrapContentHeight(),
        compact = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(AmberUi.Danger.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = AmberUi.Danger,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.acct_delete_title),
                color = AmberUi.Text,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.acct_delete_msg, target.username, typeLabel),
                color = AmberUi.TextDim,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                NuxButton(
                    onClick = onDismiss,
                    backgroundColor = AmberUi.SurfaceRaised,
                    contentColor = AmberUi.Text,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.common_cancel),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
                NuxButton(
                    onClick = {
                        AccountManager.removeAccount(context, target)
                        Toast.makeText(
                            context,
                            context.getString(R.string.acct_deleted_toast, target.username),
                            Toast.LENGTH_SHORT
                        ).show()
                        onDismiss()
                    },
                    backgroundColor = AmberUi.Danger,
                    contentColor = Color.White,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Text(
                        text = stringResource(R.string.acct_delete_confirm),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/** Add Account modal used by the Home quick switcher. */
@Composable
internal fun AddAccountModal(
    onDismiss: () -> Unit,
    onAccountAdded: (UserAccount) -> Unit
) {
    val context = LocalContext.current

    NuxDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(0.94f)
            .widthIn(max = 540.dp)
            .wrapContentHeight(),
        fillMaxHeight = false,
        compact = true
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            val useSideRail = maxWidth >= 480.dp
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.acct_modal_title),
                            color = AmberUi.Text,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.acct_modal_subtitle),
                            color = AmberUi.TextDim,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AccountIconAction(
                        icon = Icons.Outlined.Close,
                        description = stringResource(R.string.acct_close_cd),
                        ring = true,
                        onClick = onDismiss
                    )
                }

                HorizontalDivider(color = AmberUi.Border.copy(alpha = 0.7f))

                UnifiedLoginComposer(
                    verticalProviderRail = useSideRail,
                    onAccountLoggedIn = { acc, alreadyStored ->
                        if (alreadyStored) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.acct_added_toast, acc.username),
                                Toast.LENGTH_SHORT
                            ).show()
                            onDismiss()
                        } else {
                            onAccountAdded(acc)
                        }
                    }
                )
            }
        }
    }
}

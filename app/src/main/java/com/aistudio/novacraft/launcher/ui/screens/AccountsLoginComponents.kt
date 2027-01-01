package com.aistudio.novacraft.launcher.ui.screens

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.AccountManager
import com.aistudio.novacraft.launcher.core.account.ElyByAuthService
import com.aistudio.novacraft.launcher.core.account.ElyByLoginState
import com.aistudio.novacraft.launcher.core.account.MicrosoftAuthService
import com.aistudio.novacraft.launcher.core.account.MicrosoftLoginState
import com.aistudio.novacraft.launcher.core.account.SkinUtils
import com.aistudio.novacraft.launcher.core.utils.HapticHelper
import com.aistudio.novacraft.launcher.core.utils.UserAccount
import com.aistudio.novacraft.launcher.ui.components.AmberSpinner
import com.aistudio.novacraft.launcher.ui.components.NuxButton
import com.aistudio.novacraft.launcher.ui.components.NuxNetworkImage
import com.aistudio.novacraft.launcher.ui.components.NuxTextField
import com.aistudio.novacraft.launcher.ui.dialogs.MicrosoftOAuthDialog
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.NuxSizes
import java.util.concurrent.TimeUnit
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

private val skinPreviewHttpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
}

internal fun acctAccent(type: String): Color = when (type) {
    "microsoft" -> NuxColors.SkyBlueDark
    "elyby" -> NuxColors.PurpleDark
    else -> NuxColors.Yellow
}

@Composable
internal fun acctTypeLabel(type: String): String = when (type) {
    "microsoft" -> stringResource(R.string.acct_type_microsoft)
    "elyby" -> stringResource(R.string.acct_type_elyby)
    else -> stringResource(R.string.acct_type_offline)
}

@Composable
internal fun acctTypeDesc(type: String): String = when (type) {
    "microsoft" -> stringResource(R.string.acct_desc_microsoft)
    "elyby" -> stringResource(R.string.acct_desc_elyby)
    else -> stringResource(R.string.acct_desc_offline)
}

@Composable
internal fun AccountTypePill(
    type: String,
    modifier: Modifier = Modifier
) {
    val accent = acctAccent(type)
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(accent.copy(alpha = if (AmberUi.isDark) 0.16f else 0.13f), shape)
            .border(NuxSizes.GlassBorder, accent.copy(alpha = 0.44f), shape)
            .padding(horizontal = 7.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = acctTypeLabel(type),
            color = accent,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Strict 1:1 square avatar container so Minecraft head icons never stretch or warp.
 */
@Composable
internal fun AccountAvatarFrame(
    account: UserAccount,
    frameSize: Dp,
    cornerRadius: Dp,
    accent: Color,
    borderWidth: Dp = 1.dp,
    modifier: Modifier = Modifier
) {
    val innerRadius = (cornerRadius - 3.dp).coerceAtLeast(6.dp)
    Box(
        modifier = modifier
            .size(frameSize)
            .aspectRatio(1f)
            .clip(RoundedCornerShape(cornerRadius))
            .background(AmberUi.Surface)
            .border(borderWidth, accent.copy(alpha = 0.55f), RoundedCornerShape(cornerRadius))
            .padding(3.dp),
        contentAlignment = Alignment.Center
    ) {
        NuxAccountAvatar(
            account = account,
            modifier = Modifier
                .fillMaxSize()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(innerRadius))
        )
    }
}

/**
 * Guaranteed >= 48.dp touch target icon button with compact inner visual ring.
 */
@Composable
internal fun AccountIconAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = AmberUi.TextDim,
    ring: Boolean = false
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable {
                HapticHelper.triggerButton(context)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .then(
                    if (ring) {
                        Modifier
                            .background(AmberUi.SurfaceRaised, CircleShape)
                            .border(1.dp, AmberUi.Border, CircleShape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Shared login composer for Offline, Microsoft OAuth2, and Ely.by device-code flows.
 * Compact, evenly spaced, distortion-free provider selector and aligned controls.
 */
@Composable
internal fun UnifiedLoginComposer(
    onAccountLoggedIn: (UserAccount, Boolean) -> Unit,
    initialTab: String = "offline",
    verticalProviderRail: Boolean = false
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

    var selectedTab by remember(initialTab) {
        mutableStateOf(if (initialTab in listOf("offline", "microsoft", "elyby")) initialTab else "offline")
    }
    var offlineName by remember { mutableStateOf("") }
    var msErrorMsg by remember { mutableStateOf<String?>(null) }
    var showLiveOAuthDialog by remember { mutableStateOf(false) }

    val msLoginState by MicrosoftAuthService.loginState.collectAsState()
    val elyLoginState by ElyByAuthService.loginState.collectAsState()

    LaunchedEffect(msLoginState) {
        when (val state = msLoginState) {
            is MicrosoftLoginState.Success -> {
                MicrosoftAuthService.resetState()
                msErrorMsg = null
                onAccountLoggedIn(state.account, true)
            }
            is MicrosoftLoginState.Error -> {
                msErrorMsg = state.message
            }
            else -> Unit
        }
    }

    LaunchedEffect(elyLoginState) {
        val state = elyLoginState
        if (state is ElyByLoginState.Success) {
            ElyByAuthService.resetState()
            onAccountLoggedIn(state.account, true)
        }
    }

    val offlineLabel = stringResource(R.string.acct_type_offline)
    val offlineSub = stringResource(R.string.acct_provider_offline_sub)
    val msLabel = stringResource(R.string.acct_type_microsoft)
    val msSub = stringResource(R.string.acct_provider_ms_sub)
    val elyLabel = stringResource(R.string.acct_type_elyby)
    val elySub = stringResource(R.string.acct_provider_ely_sub)

    val providerBar: @Composable () -> Unit = {
        if (verticalProviderRail) {
            Column(
                modifier = Modifier.width(148.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProviderOptionTile(
                    title = offlineLabel,
                    subtitle = offlineSub,
                    icon = Icons.Outlined.Person,
                    accent = NuxColors.Yellow,
                    selected = selectedTab == "offline",
                    onClick = { selectedTab = "offline" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provider_offline")
                )
                ProviderOptionTile(
                    title = msLabel,
                    subtitle = msSub,
                    icon = Icons.Outlined.Language,
                    accent = NuxColors.SkyBlueDark,
                    selected = selectedTab == "microsoft",
                    onClick = { selectedTab = "microsoft" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provider_microsoft")
                )
                ProviderOptionTile(
                    title = elyLabel,
                    subtitle = elySub,
                    icon = Icons.Outlined.Public,
                    accent = NuxColors.PurpleDark,
                    selected = selectedTab == "elyby",
                    onClick = { selectedTab = "elyby" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("provider_elyby")
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(AmberUi.SurfaceRaised)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ProviderSegmentTab(
                    title = offlineLabel,
                    icon = Icons.Outlined.Person,
                    accent = NuxColors.Yellow,
                    selected = selectedTab == "offline",
                    onClick = { selectedTab = "offline" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("provider_offline")
                )
                ProviderSegmentTab(
                    title = msLabel,
                    icon = Icons.Outlined.Language,
                    accent = NuxColors.SkyBlueDark,
                    selected = selectedTab == "microsoft",
                    onClick = { selectedTab = "microsoft" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("provider_microsoft")
                )
                ProviderSegmentTab(
                    title = elyLabel,
                    icon = Icons.Outlined.Public,
                    accent = NuxColors.PurpleDark,
                    selected = selectedTab == "elyby",
                    onClick = { selectedTab = "elyby" },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("provider_elyby")
                )
            }
        }
    }

    val formBody: @Composable (Modifier) -> Unit = { bodyModifier ->
        Column(
            modifier = bodyModifier,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                "offline" -> {
                    val trimmed = offlineName.trim()
                    val validLength = trimmed.length in 1..16 && !trimmed.contains(' ')
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.acct_offline_title),
                            color = AmberUi.Text,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.acct_offline_desc),
                            color = AmberUi.TextDim,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(AmberUi.Surface)
                                .border(1.dp, AmberUi.Border, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (trimmed.isNotBlank()) {
                                NuxNetworkImage(
                                    model = "https://mc-heads.net/avatar/$trimmed/80",
                                    contentDescription = trimmed,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .aspectRatio(1f)
                                        .clip(RoundedCornerShape(8.dp)),
                                    fallbackInitials = trimmed.take(2).uppercase(),
                                    shape = RoundedCornerShape(8.dp),
                                    maxSidePx = 128
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    tint = AmberUi.TextDim,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            NuxTextField(
                                value = offlineName,
                                onValueChange = { offlineName = it },
                                placeholder = stringResource(R.string.acct_offline_placeholder)
                            )
                        }
                    }

                    if (trimmed.isNotEmpty() && !validLength) {
                        Text(
                            text = stringResource(R.string.acct_offline_hint),
                            color = NuxColors.Yellow,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }

                    NuxButton(
                        onClick = {
                            if (trimmed.isBlank()) {
                                Toast.makeText(
                                    context,
                                    context.getString(R.string.acct_offline_empty_err),
                                    Toast.LENGTH_SHORT
                                ).show()
                                return@NuxButton
                            }
                            val newAcc = AccountManager.createGuestAccount(trimmed)
                            offlineName = ""
                            onAccountLoggedIn(newAcc, false)
                        },
                        backgroundColor = NuxColors.Yellow,
                        enabled = trimmed.isNotBlank(),
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("login_offline_submit")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.acct_offline_submit),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                "microsoft" -> {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.acct_ms_title),
                            color = NuxColors.SkyBlueDark,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.auth_ms_oauth_subtitle),
                            color = AmberUi.TextDim,
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )
                    }

                    msErrorMsg?.let { errText ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(AmberUi.Danger.copy(alpha = 0.12f))
                                .border(1.dp, AmberUi.Danger.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = errText,
                                color = AmberUi.Danger,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                            NuxButton(
                                onClick = {
                                    if (!MicrosoftAuthService.openOfficialMinecraftStore(context)) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.auth_buy_minecraft_error),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                },
                                backgroundColor = NuxColors.ForestGreen,
                                contentColor = NuxColors.DarkGray,
                                cornerRadius = 10.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("ms_error_buy_minecraft_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.auth_buy_minecraft_btn),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    when (val state = msLoginState) {
                        is MicrosoftLoginState.Starting, is MicrosoftLoginState.Exchanging -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(AmberUi.Surface)
                                    .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AmberSpinner(
                                    modifier = Modifier.size(16.dp),
                                    color = NuxColors.SkyBlueDark,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = (state as? MicrosoftLoginState.Exchanging)?.statusMsg
                                        ?: stringResource(R.string.acct_ms_connecting),
                                    color = AmberUi.Text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        else -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NuxButton(
                                    onClick = {
                                        msErrorMsg = null
                                        MicrosoftAuthService.resetState()
                                        showLiveOAuthDialog = true
                                    },
                                    backgroundColor = NuxColors.Yellow,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("login_microsoft_submit")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.auth_ms_oauth_btn),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(NuxColors.ForestGreen.copy(alpha = 0.10f))
                                        .border(1.dp, NuxColors.ForestGreen.copy(alpha = 0.36f), RoundedCornerShape(12.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.auth_buy_minecraft_title),
                                        color = NuxColors.SageGreen,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = stringResource(R.string.auth_buy_minecraft_desc),
                                        color = AmberUi.TextDim,
                                        fontSize = 11.sp,
                                        lineHeight = 15.sp
                                    )
                                    NuxButton(
                                        onClick = {
                                            if (!MicrosoftAuthService.openOfficialMinecraftStore(context)) {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.auth_buy_minecraft_error),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        },
                                        backgroundColor = NuxColors.ForestGreen,
                                        contentColor = NuxColors.DarkGray,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("buy_official_minecraft_btn")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ShoppingCart,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(R.string.auth_buy_minecraft_btn),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (showLiveOAuthDialog) {
                        MicrosoftOAuthDialog(
                            onDismiss = { showLiveOAuthDialog = false },
                            onCodeReceived = { code ->
                                showLiveOAuthDialog = false
                                msErrorMsg = null
                                MicrosoftAuthService.startLiveCodeLogin(context, code)
                            },
                            onAuthError = { err ->
                                showLiveOAuthDialog = false
                                msErrorMsg = err
                                MicrosoftAuthService.reportError(err)
                            }
                        )
                    }
                }

                "elyby" -> {
                    when (val state = elyLoginState) {
                        is ElyByLoginState.WaitingForApproval -> {
                            val dc = state.deviceCode
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AmberSpinner(
                                    modifier = Modifier.size(16.dp),
                                    color = NuxColors.PurpleDark,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = state.statusMsg.ifBlank { stringResource(R.string.acct_ely_waiting) },
                                    color = AmberUi.Text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AmberUi.Surface)
                                        .border(1.dp, NuxColors.PurpleDark.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Text(
                                        text = dc.userCode,
                                        color = NuxColors.PurpleDark,
                                        fontSize = 16.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                NuxButton(
                                    onClick = {
                                        clipboardManager.setText(AnnotatedString(dc.userCode))
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.acct_code_copied),
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    },
                                    backgroundColor = AmberUi.Surface,
                                    contentColor = AmberUi.Text,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = stringResource(R.string.acct_copy_code_cd),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.acct_copy_code),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NuxButton(
                                    onClick = { ElyByAuthService.openBrowser(context, dc.verificationUrlWithCode) },
                                    backgroundColor = NuxColors.Yellow,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.common_open_browser),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                NuxButton(
                                    onClick = { ElyByAuthService.cancelLogin() },
                                    backgroundColor = AmberUi.Surface,
                                    contentColor = AmberUi.TextDim,
                                    cornerRadius = 12.dp,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.common_cancel),
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 12.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        else -> {
                            val isStarting = state is ElyByLoginState.Starting
                            val errMsg = (state as? ElyByLoginState.Error)?.message

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = stringResource(R.string.acct_ely_title),
                                    color = NuxColors.PurpleDark,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.acct_ely_desc),
                                    color = AmberUi.TextDim,
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }

                            if (errMsg != null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AmberUi.Danger.copy(alpha = 0.12f))
                                        .border(1.dp, AmberUi.Danger.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = errMsg,
                                        color = AmberUi.Danger,
                                        fontSize = 11.5.sp,
                                        lineHeight = 16.sp
                                    )
                                }
                            }

                            NuxButton(
                                onClick = { ElyByAuthService.startLogin(context) },
                                backgroundColor = NuxColors.Yellow,
                                enabled = !isStarting,
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("login_elyby_submit")
                            ) {
                                if (isStarting) {
                                    AmberSpinner(
                                        modifier = Modifier.size(16.dp),
                                        color = NuxColors.Ink,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.acct_ely_connecting),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInBrowser,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.acct_ely_open_btn),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(AmberUi.Surface.copy(alpha = 0.72f))
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = NuxColors.SuccessGreen,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = stringResource(R.string.auth_session_sticky_note),
                    color = AmberUi.TextDim,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (verticalProviderRail) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            providerBar()
            formBody(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AmberUi.SurfaceRaised)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            )
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            providerBar()
            formBody(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(AmberUi.SurfaceRaised)
                    .border(1.dp, AmberUi.Border, RoundedCornerShape(14.dp))
                    .padding(14.dp)
            )
        }
    }
}

@Composable
private fun ProviderSegmentTab(
    title: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = if (AmberUi.isDark) 0.18f else 0.15f) else Color.Transparent,
                shape
            )
            .border(
                if (selected) 1.dp else 0.dp,
                if (selected) accent.copy(alpha = 0.72f) else Color.Transparent,
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else AmberUi.TextDim,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = title,
            color = AmberUi.Text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProviderOptionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = if (AmberUi.isDark) 0.16f else 0.13f) else AmberUi.SurfaceRaised,
                shape
            )
            .border(
                if (selected) 1.5.dp else 1.dp,
                if (selected) accent else AmberUi.Border,
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) accent else AmberUi.TextDim,
            modifier = Modifier.size(17.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = AmberUi.Text,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = AmberUi.TextDim,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Bounded, distortion-free 3D Minecraft character renderer.
 * Uses contiguous edge rounding to eliminate pixel seams and strict clipping so nothing overflows.
 */
@Composable
internal fun AccountSkinPreview(
    account: UserAccount,
    modifier: Modifier = Modifier,
    initialAngle: Float = 0.45f,
    angleOverride: Float? = null,
    onAngleChange: ((Float) -> Unit)? = null,
    fallbackAvatarSize: Dp = 76.dp
) {
    val context = LocalContext.current
    val skinState = produceState<ImageBitmap?>(
        initialValue = null,
        account.id,
        account.customSkinPath,
        account.skinModel,
        account.safeAccountType
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val updated = SkinUtils.ensureSkinAndCapeCached(context, account)
                val local = SkinUtils.resolveSkinFile(context, updated)
                val bmp = if (local != null) {
                    BitmapFactory.decodeFile(local.absolutePath)
                } else if (account.safeAccountType == "microsoft" && account.uuid.isNotBlank()) {
                    val req = Request.Builder().url("https://mc-heads.net/skin/${account.uuid}").build()
                    skinPreviewHttpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            resp.body?.bytes()?.let { BitmapFactory.decodeByteArray(it, 0, it.size) }
                        } else null
                    }
                } else null
                if (bmp != null && !bmp.isRecycled && bmp.width >= 64 && bmp.height >= 32) {
                    bmp.asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
        }
    }
    val skin = skinState.value
    val slim = account.safeSkinModel == "slim"

    val capeRevision by SkinUtils.capeRevision.collectAsState()
    val capeState = produceState<ImageBitmap?>(
        initialValue = null,
        account.id,
        account.customCapePath,
        account.safeAccountType,
        capeRevision
    ) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = if (account.safeAccountType == "microsoft") {
                    SkinUtils.ensureMojangCape(context, account)
                } else {
                    SkinUtils.resolveCapeFile(context, account)
                }
                val bmp = file?.takeIf { it.length() > 0 }?.let { BitmapFactory.decodeFile(it.absolutePath) }
                if (bmp != null && !bmp.isRecycled && bmp.width >= 22 && bmp.height >= 17) {
                    bmp.asImageBitmap()
                } else {
                    null
                }
            }.getOrNull()
        }
    }
    val cape = capeState.value

    var internalAngle by remember(account.id, initialAngle) { mutableFloatStateOf(initialAngle) }
    val activeAngle = angleOverride ?: internalAngle

    if (skin == null) {
        Box(
            modifier = modifier.clipToBounds(),
            contentAlignment = Alignment.Center
        ) {
            AccountAvatarFrame(
                account = account,
                frameSize = fallbackAvatarSize,
                cornerRadius = 14.dp,
                accent = acctAccent(account.safeAccountType)
            )
        }
    } else {
        Canvas(
            modifier = modifier
                .clipToBounds()
                .pointerInput(account.id, onAngleChange != null) {
                    detectHorizontalDragGestures { _, dragX ->
                        val next = (angleOverride ?: internalAngle) + dragX * 0.012f
                        if (onAngleChange != null) {
                            onAngleChange(next)
                        } else {
                            internalAngle = next
                        }
                    }
                }
        ) {
            drawSkin3D(skin, cape, slim, activeAngle)
        }
    }
}

private class SkinBox(
    val cx: Float,
    val top: Float,
    val w: Int,
    val h: Int,
    val d: Int,
    val u: Int,
    val v: Int,
    val ou: Int,
    val ov: Int,
    val hasOverlay: Boolean
)

private fun DrawScope.drawSkin3D(img: ImageBitmap, cape: ImageBitmap?, slim: Boolean, angle: Float) {
    if (size.width <= 4f || size.height <= 4f) return
    val legacy = img.height < 64
    val armW = if (slim) 3 else 4
    // Generous margin prevents arms/cape from clipping or looking zoomed when rotating 360 degrees.
    val unit = minOf(size.width / 19f, size.height / 35f)
    if (unit <= 0f) return
    val ox = size.width / 2f
    val oy = (size.height - 32f * unit) / 2f
    val cosA = cos(angle)
    val sinA = sin(angle)

    drawOval(
        color = Color.Black.copy(alpha = 0.22f),
        topLeft = Offset(ox - 5.8f * unit, oy + 31.6f * unit),
        size = Size(11.6f * unit, unit * 1.4f)
    )

    val boxes = listOf(
        SkinBox(0f, 0f, 8, 8, 8, 0, 0, 32, 0, true),
        SkinBox(0f, 8f, 8, 12, 4, 16, 16, 16, 32, !legacy),
        SkinBox(-(4f + armW / 2f), 8f, armW, 12, 4, 40, 16, 40, 32, !legacy),
        SkinBox(
            4f + armW / 2f, 8f, armW, 12, 4,
            if (legacy) 40 else 32, if (legacy) 16 else 48, 48, 48, !legacy
        ),
        SkinBox(-2f, 20f, 4, 12, 4, 0, 16, 0, 32, !legacy),
        SkinBox(2f, 20f, 4, 12, 4, if (legacy) 0 else 16, if (legacy) 16 else 48, 0, 48, !legacy)
    )

    val capeBehind = cosA >= 0f
    if (cape != null && capeBehind) drawCape(cape, unit, ox, oy, cosA, sinA)

    // Back-to-front depth sort along rotated camera Z axis.
    for (b in boxes.sortedBy { it.cx * sinA }) {
        val hw = b.w / 2f
        val hd = b.d / 2f
        val topPx = (oy + b.top * unit).roundToInt()
        val bottomPx = (oy + (b.top + b.h) * unit).roundToInt()
        val dstH = (bottomPx - topPx).coerceAtLeast(1)

        fun face(u0: Int, v0: Int, srcW: Int, x1: Float, z1: Float, x2: Float, z2: Float) {
            val sx1 = (b.cx + x1) * cosA + z1 * sinA
            val sx2 = (b.cx + x2) * cosA + z2 * sinA
            if (sx2 - sx1 < 0.01f) return
            val x1Px = (ox + sx1 * unit).roundToInt()
            val x2Px = (ox + sx2 * unit).roundToInt()
            val dstW = (x2Px - x1Px).coerceAtLeast(1)
            if (u0 + srcW > img.width || v0 + b.h > img.height) return
            drawImage(
                image = img,
                srcOffset = IntOffset(u0, v0),
                srcSize = IntSize(srcW, b.h),
                dstOffset = IntOffset(x1Px, topPx),
                dstSize = IntSize(dstW, dstH),
                filterQuality = FilterQuality.None
            )
        }

        fun layer(u: Int, v: Int) {
            face(u + b.d, v + b.d, b.w, -hw, -hd, hw, -hd)
            face(u + 2 * b.d + b.w, v + b.d, b.w, hw, hd, -hw, hd)
            face(u, v + b.d, b.d, -hw, hd, -hw, -hd)
            face(u + b.d + b.w, v + b.d, b.d, hw, -hd, hw, hd)
        }

        layer(b.u, b.v)
        if (b.hasOverlay) layer(b.ou, b.ov)
    }

    if (cape != null && !capeBehind) drawCape(cape, unit, ox, oy, cosA, sinA)
}

private fun DrawScope.drawCape(
    cape: ImageBitmap,
    unit: Float,
    ox: Float,
    oy: Float,
    cosA: Float,
    sinA: Float
) {
    val s = when {
        cape.width >= 64 -> cape.width / 64
        cape.width >= 22 -> cape.width / 22
        else -> 1
    }
    if (cape.width < 22 * s || cape.height < 17 * s) return

    val topPx = (oy + 8f * unit).roundToInt()
    val bottomPx = (oy + 24f * unit).roundToInt()
    val dstH = (bottomPx - topPx).coerceAtLeast(1)
    val hw = 5f
    val zIn = 2f
    val zOut = 3f

    fun face(u0: Int, v0: Int, srcW: Int, x1: Float, z1: Float, x2: Float, z2: Float) {
        val sx1 = x1 * cosA + z1 * sinA
        val sx2 = x2 * cosA + z2 * sinA
        if (sx2 - sx1 < 0.01f) return
        val x1Px = (ox + sx1 * unit).roundToInt()
        val x2Px = (ox + sx2 * unit).roundToInt()
        val dstW = (x2Px - x1Px).coerceAtLeast(1)
        drawImage(
            image = cape,
            srcOffset = IntOffset(u0 * s, v0 * s),
            srcSize = IntSize(srcW * s, 16 * s),
            dstOffset = IntOffset(x1Px, topPx),
            dstSize = IntSize(dstW, dstH),
            filterQuality = FilterQuality.None
        )
    }

    face(1, 1, 10, hw, zOut, -hw, zOut)
    face(0, 1, 1, -hw, zOut, -hw, zIn)
    face(11, 1, 1, hw, zIn, hw, zOut)
}

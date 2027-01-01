package com.aistudio.novacraft.launcher.ui.dialogs

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.account.MicrosoftAuthService
import com.aistudio.novacraft.launcher.ui.components.NuxButton
import com.aistudio.novacraft.launcher.ui.components.NuxDialog
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.NuxSizes

private val ALLOWED_MS_AUTH_HOSTS = setOf(
    "login.live.com",
    "account.live.com",
    "signup.live.com",
    "login.microsoftonline.com",
    "login.microsoft.com",
    "account.microsoft.com",
    "sisu.xboxlive.com",
    "auth.xboxlive.com",
    "www.microsoft.com",
    "www.xbox.com",
    "xbox.com"
)

private fun isOAuthRedirectUri(uri: Uri?): Boolean {
    if (uri == null) return false
    return uri.scheme.equals("https", ignoreCase = true) &&
        uri.host.equals("login.live.com", ignoreCase = true) &&
        uri.path == "/oauth20_desktop.srf"
}

private fun isTrustedAuthHost(uri: Uri?): Boolean {
    if (uri == null) return false
    if (!uri.scheme.equals("https", ignoreCase = true)) return false
    val host = uri.host?.lowercase() ?: return false
    return host in ALLOWED_MS_AUTH_HOSTS || host.endsWith(".live.com") || host.endsWith(".microsoftonline.com")
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MicrosoftOAuthDialog(
    onDismiss: () -> Unit,
    onCodeReceived: (String) -> Unit,
    onAuthError: (String) -> Unit
) {
    val context = LocalContext.current
    var loadProgress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var codeHandled by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val handleRedirect: (Uri) -> Boolean = { uri ->
        if (!isOAuthRedirectUri(uri)) {
            false
        } else if (codeHandled) {
            true
        } else {
            val code = uri.getQueryParameter("code")
            val err = uri.getQueryParameter("error")
            val errDesc = uri.getQueryParameter("error_description")
            when {
                !code.isNullOrBlank() -> {
                    codeHandled = true
                    onCodeReceived(code)
                    true
                }
                !err.isNullOrBlank() -> {
                    codeHandled = true
                    val msg = if (!errDesc.isNullOrBlank()) {
                        errDesc
                    } else {
                        context.getString(R.string.auth_live_cancelled)
                    }
                    onAuthError(msg)
                    true
                }
                else -> false
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let { wv ->
                runCatching {
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    wv.destroy()
                }
            }
            webViewRef = null
        }
    }

    NuxDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(0.95f)
            .widthIn(max = 680.dp),
        fillMaxHeight = true,
        compact = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(NuxColors.SkyBlueDark.copy(alpha = 0.16f))
                            .border(1.dp, NuxColors.SkyBlueDark.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = null,
                            tint = NuxColors.SkyBlueDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.auth_live_title),
                            color = AmberUi.Text,
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = stringResource(R.string.auth_live_subtitle),
                            color = AmberUi.TextDim,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { webViewRef?.reload() }
                            .testTag("ms_oauth_reload_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.common_refresh),
                            tint = AmberUi.TextDim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable { onDismiss() }
                            .testTag("ms_oauth_close_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.common_close),
                            tint = AmberUi.TextDim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (isLoading && loadProgress in 1..99) {
                LinearProgressIndicator(
                    progress = { loadProgress / 100f },
                    color = NuxColors.SkyBlueDark,
                    trackColor = NuxColors.SurfaceInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }

            // Hardened Microsoft OAuth2 WebView
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NuxColors.SurfaceInput)
                    .border(NuxSizes.BorderWidth, NuxColors.CardBorder, RoundedCornerShape(12.dp))
            ) {
                AndroidView(
                    factory = { ctx ->
                        WebView(ctx).apply {
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                allowFileAccess = false
                                allowContentAccess = false
                                javaScriptCanOpenWindowsAutomatically = false
                                setSupportMultipleWindows(false)
                                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                                loadWithOverviewMode = true
                                useWideViewPort = true
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    loadProgress = newProgress
                                    isLoading = newProgress < 100
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return true
                                    if (handleRedirect(uri)) return true
                                    if (isTrustedAuthHost(uri)) return false
                                    // External HTTPS links open safely outside the login WebView
                                    if (uri.scheme.equals("https", ignoreCase = true)) {
                                        runCatching {
                                            ctx.startActivity(
                                                Intent(Intent.ACTION_VIEW, uri).apply {
                                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                }
                                            )
                                        }
                                    }
                                    return true
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    isLoading = true
                                    val parsed = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                    if (parsed != null && handleRedirect(parsed)) {
                                        view?.stopLoading()
                                    }
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    val parsed = url?.let { runCatching { Uri.parse(it) }.getOrNull() }
                                    if (parsed != null) {
                                        handleRedirect(parsed)
                                    }
                                }
                            }
                            webViewRef = this
                            loadUrl(MicrosoftAuthService.LIVE_OAUTH_AUTHORIZE_URL)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Footer: Buy Official Minecraft + Open External Browser
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .weight(1.3f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ms_oauth_buy_minecraft_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.auth_buy_minecraft_btn),
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                NuxButton(
                    onClick = {
                        runCatching {
                            val uri = Uri.parse(MicrosoftAuthService.LIVE_OAUTH_AUTHORIZE_URL)
                            if (uri.scheme == "https" && uri.host == "login.live.com") {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, uri).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        }
                    },
                    backgroundColor = AmberUi.Surface,
                    contentColor = AmberUi.Text,
                    cornerRadius = 12.dp,
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("ms_oauth_open_browser_btn")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInBrowser,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.auth_live_open_external),
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

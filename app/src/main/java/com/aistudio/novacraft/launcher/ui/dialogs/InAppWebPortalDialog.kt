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
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.viewinterop.AndroidView
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.ui.components.NuxDialog
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.NuxColors
import com.aistudio.novacraft.launcher.ui.theme.NuxSizes

data class InAppPortalTab(
    val id: String,
    val name: String,
    val url: String,
    val badge: String
)

/**
 * Hardened in-app HTTPS web browser dialog so connected Skin & Cape portals
 * stay directly inside the app without bouncing users out to an external browser.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun InAppWebPortalDialog(
    initialPortal: InAppPortalTab,
    portalTabs: List<InAppPortalTab>,
    accentColor: Color = NuxColors.SkyBlueDark,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activePortal by remember(initialPortal.id) { mutableStateOf(initialPortal) }
    var currentUrl by remember(initialPortal.url) { mutableStateOf(initialPortal.url) }
    var pageTitle by remember(initialPortal.name) { mutableStateOf(initialPortal.name) }
    var progress by remember { mutableIntStateOf(0) }
    var isLoading by remember { mutableStateOf(true) }
    var canGoBack by remember { mutableStateOf(false) }
    var canGoForward by remember { mutableStateOf(false) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val safeInitialUrl = remember(initialPortal.url) { sanitizeHttpsUrl(initialPortal.url) }
    if (safeInitialUrl == null) {
        LaunchedEffect(Unit) {
            Toast.makeText(
                context,
                context.getString(R.string.web_portal_blocked_url),
                Toast.LENGTH_SHORT
            ).show()
            onDismiss()
        }
        return
    }

    // Load selected quick-switch tab inside the existing WebView
    LaunchedEffect(activePortal.url, webViewRef) {
        val target = sanitizeHttpsUrl(activePortal.url) ?: return@LaunchedEffect
        val wv = webViewRef ?: return@LaunchedEffect
        if (wv.url != target) {
            currentUrl = target
            pageTitle = activePortal.name
            isLoading = true
            wv.loadUrl(target)
        }
    }

    BackHandler {
        val wv = webViewRef
        if (wv != null && wv.canGoBack()) {
            wv.goBack()
        } else {
            onDismiss()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
            }
            webViewRef = null
        }
    }

    NuxDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier
            .fillMaxWidth(0.96f)
            .widthIn(max = 960.dp),
        fillMaxHeight = true,
        compact = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .testTag("in_app_web_portal_dialog"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Navigation toolbar (2-row layout prevents button/title squeezing on narrow widths)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(accentColor.copy(alpha = 0.18f))
                            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = pageTitle.ifBlank { activePortal.name },
                            color = AmberUi.Text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentUrl,
                            color = AmberUi.TextDim,
                            fontSize = 9.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PortalToolbarIconBtn(
                            enabled = canGoBack,
                            onClick = { webViewRef?.goBack() },
                            contentDescription = stringResource(R.string.web_portal_back),
                            testTag = "web_portal_back_btn"
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.web_portal_back),
                                tint = if (canGoBack) AmberUi.Text else AmberUi.TextDim.copy(alpha = 0.4f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        PortalToolbarIconBtn(
                            enabled = canGoForward,
                            onClick = { webViewRef?.goForward() },
                            contentDescription = stringResource(R.string.web_portal_forward),
                            testTag = "web_portal_forward_btn"
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                                contentDescription = stringResource(R.string.web_portal_forward),
                                tint = if (canGoForward) AmberUi.Text else AmberUi.TextDim.copy(alpha = 0.4f),
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        PortalToolbarIconBtn(
                            enabled = true,
                            onClick = { webViewRef?.reload() },
                            contentDescription = stringResource(R.string.web_portal_reload),
                            testTag = "web_portal_reload_btn"
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.web_portal_reload),
                                tint = AmberUi.Text,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        PortalToolbarIconBtn(
                            enabled = true,
                            onClick = {
                                val safe = sanitizeHttpsUrl(currentUrl) ?: return@PortalToolbarIconBtn
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse(safe)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }
                            },
                            contentDescription = stringResource(R.string.web_portal_external),
                            testTag = "web_portal_external_btn"
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.OpenInBrowser,
                                contentDescription = stringResource(R.string.web_portal_external),
                                tint = AmberUi.TextDim,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        PortalToolbarIconBtn(
                            enabled = true,
                            onClick = onDismiss,
                            contentDescription = stringResource(R.string.common_close),
                            backgroundColor = AmberUi.SurfaceRaised,
                            testTag = "web_portal_close_btn"
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.common_close),
                                tint = AmberUi.Text,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }
            }

            // Quick switcher chips so user stays in-app across all connected portals
            if (portalTabs.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    portalTabs.forEach { tab ->
                        val selected = tab.id == activePortal.id
                        Row(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (selected) accentColor.copy(alpha = 0.22f) else AmberUi.Surface
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (selected) accentColor else AmberUi.Border,
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { activePortal = tab }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                                .testTag("web_portal_tab_${tab.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = tab.name,
                                color = if (selected) AmberUi.Text else AmberUi.TextDim,
                                fontSize = 10.sp,
                                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = tab.badge,
                                color = accentColor,
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            if (isLoading) {
                LinearProgressIndicator(
                    progress = { (progress / 100f).coerceIn(0.05f, 1f) },
                    color = accentColor,
                    trackColor = AmberUi.Border,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            } else {
                Spacer(modifier = Modifier.height(3.dp))
            }

            // Embedded hardened HTTPS WebView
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
                                setSupportZoom(true)
                                builtInZoomControls = true
                                displayZoomControls = false
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                    progress = newProgress
                                    isLoading = newProgress < 100
                                }

                                override fun onReceivedTitle(view: WebView?, title: String?) {
                                    if (!title.isNullOrBlank()) {
                                        pageTitle = title
                                    }
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val uri = request?.url ?: return true
                                    return !uri.scheme.equals("https", ignoreCase = true)
                                }

                                override fun onPageStarted(
                                    view: WebView?,
                                    url: String?,
                                    favicon: Bitmap?
                                ) {
                                    isLoading = true
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    isLoading = false
                                    if (!url.isNullOrBlank()) currentUrl = url
                                    canGoBack = view?.canGoBack() == true
                                    canGoForward = view?.canGoForward() == true
                                }
                            }
                            webViewRef = this
                            loadUrl(safeInitialUrl)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
private fun PortalToolbarIconBtn(
    enabled: Boolean,
    onClick: () -> Unit,
    contentDescription: String,
    backgroundColor: Color = AmberUi.Surface,
    testTag: String,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(34.dp)
            .clip(CircleShape)
            .background(backgroundColor)
            .border(1.dp, AmberUi.Border, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

private fun sanitizeHttpsUrl(raw: String): String? {
    val parsed = runCatching { Uri.parse(raw.trim()) }.getOrNull() ?: return null
    if (!parsed.scheme.equals("https", ignoreCase = true)) return null
    if (parsed.host.isNullOrBlank()) return null
    return parsed.toString()
}

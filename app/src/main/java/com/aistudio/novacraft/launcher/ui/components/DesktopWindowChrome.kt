package com.aistudio.novacraft.launcher.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.FilterNone
import androidx.compose.material.icons.outlined.Minimize
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.amberGlass

/**
 * Reusable Desktop OS-style window frame (title bar, icon, subtitle badge,
 * minimize / maximize-restore / close controls, and optional bottom status bar).
 * When [enabled] is false, renders [content] directly with zero chrome overhead.
 */
@Composable
fun DesktopWindowFrame(
    enabled: Boolean,
    title: String,
    icon: ImageVector,
    subtitle: String? = null,
    statusText: String? = null,
    onClose: () -> Unit,
    titleBarActions: @Composable RowScope.() -> Unit = {},
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    if (!enabled) {
        content()
        return
    }

    var maximized by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = modifier.fillMaxSize()
    ) {
        val isCompactWindow = maxWidth < 520.dp
        val isShortWindow = maxHeight < 420.dp
        val outerPadH = when {
            maximized -> 2.dp
            isCompactWindow -> 6.dp
            else -> 12.dp
        }
        val outerPadV = when {
            maximized -> 2.dp
            isShortWindow -> 4.dp
            else -> 8.dp
        }
        val windowShape = RoundedCornerShape(
            when {
                maximized -> 8.dp
                isCompactWindow -> 12.dp
                else -> 16.dp
            }
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = outerPadH, vertical = outerPadV)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(windowShape)
                    .amberGlass(windowShape)
                    .border(1.dp, AmberUi.BorderStrong.copy(alpha = 0.72f), windowShape)
                    .testTag("desktop_window_shell")
            ) {
                // Desktop Title Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    AmberUi.SurfaceRaised.copy(alpha = 0.96f),
                                    AmberUi.Surface.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .padding(start = 12.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(AmberUi.Accent.copy(alpha = 0.24f))
                            .border(0.8.dp, AmberUi.AccentEdge.copy(alpha = 0.55f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = AmberUi.AccentSoft,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = title,
                            color = AmberUi.Text,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!isCompactWindow && !subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                color = AmberUi.TextDim,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    titleBarActions()
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("desktop_win_minimize")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Minimize,
                            contentDescription = stringResource(R.string.desktop_win_minimize),
                            tint = AmberUi.TextDim,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { maximized = !maximized },
                        modifier = Modifier.testTag("desktop_win_maximize")
                    ) {
                        Icon(
                            imageVector = if (maximized) Icons.Outlined.FilterNone else Icons.Outlined.CropSquare,
                            contentDescription = stringResource(
                                if (maximized) R.string.desktop_win_restore else R.string.desktop_win_maximize
                            ),
                            tint = AmberUi.TextDim,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("desktop_win_close")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444).copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.desktop_win_close),
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }

                // Hairline separator
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(AmberUi.Border)
                )

                // Window Body
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    content()
                }

                // Optional Desktop Status Strip
                if (!statusText.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(0.8.dp)
                            .background(AmberUi.Border)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(AmberUi.Surface.copy(alpha = 0.80f))
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = statusText,
                            color = AmberUi.TextDim,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "Desktop",
                            color = AmberUi.AccentSoft,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Draggable vertical split handle for resizing Desktop side panels.
 * Double-tap resets to default width. Reserves a crisp visual pill inside an accessible touch zone.
 */
@Composable
fun DesktopResizableDivider(
    onDragDeltaPx: (Float) -> Unit,
    onDragEnd: () -> Unit = {},
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cd = stringResource(R.string.desktop_resize_panel_cd)
    var dragging by remember { mutableStateOf(false) }
    val handleColor = if (dragging) AmberUi.AccentSoft else Color.White.copy(alpha = 0.24f)
    Box(
        modifier = modifier
            .width(16.dp)
            .clip(RoundedCornerShape(8.dp))
            .semantics { contentDescription = cd }
            .pointerInput(onReset) {
                detectTapGestures(onDoubleTap = { onReset() })
            }
            .pointerInput(onDragDeltaPx, onDragEnd) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = {
                        dragging = false
                        onDragEnd()
                    },
                    onDragCancel = {
                        dragging = false
                        onDragEnd()
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        onDragDeltaPx(dragAmount)
                    }
                )
            }
            .testTag("desktop_resize_divider"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(if (dragging) 4.dp else 3.dp)
                .height(if (dragging) 56.dp else 36.dp)
                .clip(CircleShape)
                .background(handleColor)
        )
    }
}

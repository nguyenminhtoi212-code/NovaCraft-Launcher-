package com.aistudio.novacraft.launcher.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.ui.screens.AmberPillButton
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.Toast
import java.io.File
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject

data class StreamerOverlay(
    val id: String = UUID.randomUUID().toString(),
    val type: String = TYPE_TEXT,
    val label: String = "",
    val text: String = "",
    val url: String = "",
    val imagePath: String = "",
    val timerMode: String = TIMER_STOPWATCH,
    val timerMinutes: Int = 5,
    val posXPercent: Int = 4, // 0..90
    val posYPercent: Int = 8, // 0..85
    val scalePercent: Int = 100, // 60..160
    val opacityPercent: Int = 78, // 20..100
    val enabled: Boolean = true
) {
    companion object {
        const val MAX_OVERLAYS = 8
        const val TYPE_TEXT = "TEXT"
        const val TYPE_IMAGE = "IMAGE"
        const val TYPE_LINK_QR = "LINK_QR"
        const val TYPE_TIMER = "TIMER"
        const val TYPE_WEB = "WEB"

        const val TIMER_STOPWATCH = "STOPWATCH"
        const val TIMER_COUNTDOWN = "COUNTDOWN"
    }
}

object StreamerOverlayStore {
    fun normalizeType(raw: String): String = when (raw) {
        StreamerOverlay.TYPE_IMAGE -> StreamerOverlay.TYPE_IMAGE
        StreamerOverlay.TYPE_LINK_QR -> StreamerOverlay.TYPE_LINK_QR
        StreamerOverlay.TYPE_TIMER -> StreamerOverlay.TYPE_TIMER
        StreamerOverlay.TYPE_WEB -> StreamerOverlay.TYPE_WEB
        else -> StreamerOverlay.TYPE_TEXT
    }

    fun isValidHttpsUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("https://", ignoreCase = true)) return false
        return try {
            val uri = Uri.parse(trimmed)
            !uri.host.isNullOrBlank()
        } catch (_: Throwable) {
            false
        }
    }

    fun decode(rawJson: String?): List<StreamerOverlay> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            buildList(arr.length().coerceAtMost(StreamerOverlay.MAX_OVERLAYS)) {
                for (i in 0 until arr.length()) {
                    if (size >= StreamerOverlay.MAX_OVERLAYS) break
                    val obj = arr.optJSONObject(i) ?: continue
                    add(
                        StreamerOverlay(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            type = normalizeType(obj.optString("type", StreamerOverlay.TYPE_TEXT)),
                            label = obj.optString("label"),
                            text = obj.optString("text"),
                            url = obj.optString("url"),
                            imagePath = obj.optString("imagePath"),
                            timerMode = if (obj.optString("timerMode") == StreamerOverlay.TIMER_COUNTDOWN) {
                                StreamerOverlay.TIMER_COUNTDOWN
                            } else {
                                StreamerOverlay.TIMER_STOPWATCH
                            },
                            timerMinutes = obj.optInt("timerMinutes", 5).coerceIn(1, 240),
                            posXPercent = obj.optInt("posXPercent", 4).coerceIn(0, 90),
                            posYPercent = obj.optInt("posYPercent", 8).coerceIn(0, 85),
                            scalePercent = obj.optInt("scalePercent", 100).coerceIn(60, 160),
                            opacityPercent = obj.optInt("opacityPercent", 78).coerceIn(20, 100),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun encode(items: List<StreamerOverlay>): String {
        val arr = JSONArray()
        items.take(StreamerOverlay.MAX_OVERLAYS).forEach { o ->
            val obj = JSONObject()
            obj.put("id", o.id)
            obj.put("type", normalizeType(o.type))
            obj.put("label", o.label)
            obj.put("text", o.text)
            obj.put("url", o.url)
            obj.put("imagePath", o.imagePath)
            obj.put("timerMode", o.timerMode)
            obj.put("timerMinutes", o.timerMinutes.coerceIn(1, 240))
            obj.put("posXPercent", o.posXPercent.coerceIn(0, 90))
            obj.put("posYPercent", o.posYPercent.coerceIn(0, 85))
            obj.put("scalePercent", o.scalePercent.coerceIn(60, 160))
            obj.put("opacityPercent", o.opacityPercent.coerceIn(20, 100))
            obj.put("enabled", o.enabled)
            arr.put(obj)
        }
        return arr.toString()
    }

    fun copyPickedImage(context: Context, uri: Uri): String? = try {
        val dir = File(context.filesDir, "streamer_overlays").apply { mkdirs() }
        val target = File(dir, "overlay_${UUID.randomUUID()}.img")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        target.absolutePath
    } catch (_: Throwable) {
        null
    }
}

/**
 * Pure-Kotlin offline QR Code encoder (ISO/IEC 18004 Byte Mode, EC Level L, Versions 1..4).
 * Supports up to 78 UTF-8 bytes with zero external dependencies.
 */
object QrCodeEncoder {
    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataCodewords: Int,
        val ecCodewords: Int,
        val alignmentCenter: Int?
    )

    private val SPECS = listOf(
        VersionSpec(1, 21, 19, 7, null),
        VersionSpec(2, 25, 34, 10, 18),
        VersionSpec(3, 29, 55, 15, 22),
        VersionSpec(4, 33, 80, 20, 26)
    )

    private val GF_EXP = IntArray(512)
    private val GF_LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            GF_EXP[i] = x
            GF_LOG[x] = i
            x = x shl 1
            if (x >= 256) x = x xor 0x11D
        }
        for (i in 255 until 512) {
            GF_EXP[i] = GF_EXP[i - 255]
        }
    }

    private fun gfMul(a: Int, b: Int): Int {
        if (a == 0 || b == 0) return 0
        return GF_EXP[GF_LOG[a] + GF_LOG[b]]
    }

    private fun computeEc(data: ByteArray, ecCount: Int): ByteArray {
        var gen = intArrayOf(1)
        for (i in 0 until ecCount) {
            val next = IntArray(gen.size + 1)
            val root = GF_EXP[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }
        val msg = IntArray(data.size + ecCount)
        for (i in data.indices) msg[i] = data[i].toInt() and 0xFF
        for (i in data.indices) {
            val factor = msg[i]
            if (factor != 0) {
                for (j in 1 until gen.size) {
                    msg[i + j] = msg[i + j] xor gfMul(gen[j], factor)
                }
            }
        }
        return ByteArray(ecCount) { i -> msg[data.size + i].toByte() }
    }

    fun encode(text: String): Array<BooleanArray>? {
        val bytes = text.toByteArray(Charsets.UTF_8)
        val spec = SPECS.firstOrNull { bytes.size + 2 <= it.dataCodewords } ?: return null
        val bits = ArrayList<Int>(spec.dataCodewords * 8)
        fun pushBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add((value shr i) and 1)
        }
        // Byte mode (0100) + 8-bit length + UTF-8 payload
        pushBits(0b0100, 4)
        pushBits(bytes.size, 8)
        bytes.forEach { b -> pushBits(b.toInt() and 0xFF, 8) }
        val maxBits = spec.dataCodewords * 8
        repeat(minOf(4, maxBits - bits.size)) { bits.add(0) }
        while (bits.size % 8 != 0) bits.add(0)

        val data = ByteArray(spec.dataCodewords)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < data.size) {
            var v = 0
            for (j in 0 until 8) v = (v shl 1) or bits[i + j]
            data[byteIdx++] = v.toByte()
            i += 8
        }
        var pad = 0xEC
        while (byteIdx < data.size) {
            data[byteIdx++] = pad.toByte()
            pad = if (pad == 0xEC) 0x11 else 0xEC
        }

        val ec = computeEc(data, spec.ecCodewords)
        val all = ByteArray(data.size + ec.size)
        System.arraycopy(data, 0, all, 0, data.size)
        System.arraycopy(ec, 0, all, data.size, ec.size)

        val n = spec.size
        val baseModules = Array(n) { BooleanArray(n) }
        val reserved = Array(n) { BooleanArray(n) }

        fun placeFinder(r0: Int, c0: Int) {
            for (dr in -1..7) {
                for (dc in -1..7) {
                    val r = r0 + dr
                    val c = c0 + dc
                    if (r !in 0 until n || c !in 0 until n) continue
                    val inBox = dr in 0..6 && dc in 0..6
                    val dark = inBox && (
                        dr == 0 || dr == 6 || dc == 0 || dc == 6 ||
                            (dr in 2..4 && dc in 2..4)
                        )
                    baseModules[r][c] = dark
                    reserved[r][c] = true
                }
            }
        }
        placeFinder(0, 0)
        placeFinder(0, n - 7)
        placeFinder(n - 7, 0)

        spec.alignmentCenter?.let { center ->
            for (dr in -2..2) {
                for (dc in -2..2) {
                    val r = center + dr
                    val c = center + dc
                    if (reserved[r][c]) continue
                    val dark = maxOf(abs(dr), abs(dc)) != 1
                    baseModules[r][c] = dark
                    reserved[r][c] = true
                }
            }
        }

        for (k in 8 until n - 8) {
            if (!reserved[6][k]) {
                baseModules[6][k] = k % 2 == 0
                reserved[6][k] = true
            }
            if (!reserved[k][6]) {
                baseModules[k][6] = k % 2 == 0
                reserved[k][6] = true
            }
        }

        // Dark module
        baseModules[4 * spec.version + 9][8] = true
        reserved[4 * spec.version + 9][8] = true

        // Reserve format info cells
        for (c in 0..8) if (c != 6) reserved[8][c] = true
        for (r in 0..8) if (r != 6) reserved[r][8] = true
        for (r in n - 7 until n) reserved[r][8] = true
        for (c in n - 8 until n) reserved[8][c] = true

        // Place data bits in upward/downward zigzag
        var bitCursor = 0
        val totalDataBits = all.size * 8
        var col = n - 1
        var upward = true
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until n) {
                val r = if (upward) n - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (reserved[r][c]) continue
                    val dark = if (bitCursor < totalDataBits) {
                        ((all[bitCursor shr 3].toInt() and 0xFF) shr (7 - (bitCursor and 7))) and 1 == 1
                    } else {
                        false
                    }
                    baseModules[r][c] = dark
                    bitCursor++
                }
            }
            upward = !upward
            col -= 2
        }

        fun formatBits(mask: Int): Int {
            // EC Level L = 01
            val payload = (0b01 shl 3) or mask
            var bch = payload shl 10
            for (pos in 14 downTo 10) {
                if ((bch and (1 shl pos)) != 0) {
                    bch = bch xor (0x537 shl (pos - 10))
                }
            }
            return ((payload shl 10) or bch) xor 0x5412
        }

        fun applyMask(mask: Int): Array<BooleanArray> {
            val out = Array(n) { r -> baseModules[r].copyOf() }
            for (r in 0 until n) {
                for (c in 0 until n) {
                    if (reserved[r][c]) continue
                    val flip = when (mask) {
                        0 -> (r + c) % 2 == 0
                        1 -> r % 2 == 0
                        2 -> c % 3 == 0
                        3 -> (r + c) % 3 == 0
                        4 -> ((r / 2) + (c / 3)) % 2 == 0
                        5 -> (r * c) % 2 + (r * c) % 3 == 0
                        6 -> ((r * c) % 2 + (r * c) % 3) % 2 == 0
                        else -> ((r + c) % 2 + (r * c) % 3) % 2 == 0
                    }
                    if (flip) out[r][c] = !out[r][c]
                }
            }
            val fmt = formatBits(mask)
            val topLeft = listOf(
                8 to 0, 8 to 1, 8 to 2, 8 to 3, 8 to 4, 8 to 5, 8 to 7, 8 to 8,
                7 to 8, 5 to 8, 4 to 8, 3 to 8, 2 to 8, 1 to 8, 0 to 8
            )
            topLeft.forEachIndexed { idx, (r, c) ->
                out[r][c] = ((fmt shr (14 - idx)) and 1) == 1
            }
            for (idx in 0..6) {
                out[n - 1 - idx][8] = ((fmt shr idx) and 1) == 1
            }
            for (idx in 7..14) {
                out[8][n - 15 + idx] = ((fmt shr idx) and 1) == 1
            }
            return out
        }

        fun penalty(m: Array<BooleanArray>): Int {
            var score = 0
            for (r in 0 until n) {
                var run = 1
                for (c in 1 until n) {
                    if (m[r][c] == m[r][c - 1]) run++ else {
                        if (run >= 5) score += 3 + (run - 5)
                        run = 1
                    }
                }
                if (run >= 5) score += 3 + (run - 5)
            }
            for (c in 0 until n) {
                var run = 1
                for (r in 1 until n) {
                    if (m[r][c] == m[r - 1][c]) run++ else {
                        if (run >= 5) score += 3 + (run - 5)
                        run = 1
                    }
                }
                if (run >= 5) score += 3 + (run - 5)
            }
            for (r in 0 until n - 1) {
                for (c in 0 until n - 1) {
                    val v = m[r][c]
                    if (m[r][c + 1] == v && m[r + 1][c] == v && m[r + 1][c + 1] == v) score += 3
                }
            }
            return score
        }

        var best = applyMask(0)
        var bestScore = penalty(best)
        for (mask in 1..7) {
            val candidate = applyMask(mask)
            val s = penalty(candidate)
            if (s < bestScore) {
                bestScore = s
                best = candidate
            }
        }
        return best
    }
}

@Composable
fun QrCodeCanvas(
    content: String,
    modifier: Modifier = Modifier
) {
    val matrix = remember(content) { QrCodeEncoder.encode(content) } ?: return
    val quiet = 2
    val total = matrix.size + quiet * 2
    Canvas(modifier = modifier.background(Color.White, RoundedCornerShape(6.dp))) {
        val cellW = size.width / total.toFloat()
        val cellH = size.height / total.toFloat()
        for (r in matrix.indices) {
            for (c in matrix[r].indices) {
                if (matrix[r][c]) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset((c + quiet) * cellW, (r + quiet) * cellH),
                        size = Size(cellW + 0.5f, cellH + 0.5f)
                    )
                }
            }
        }
    }
}

private fun overlayTypeIcon(type: String): ImageVector = when (type) {
    StreamerOverlay.TYPE_IMAGE -> Icons.Outlined.Image
    StreamerOverlay.TYPE_LINK_QR -> Icons.Outlined.QrCode2
    StreamerOverlay.TYPE_TIMER -> Icons.Outlined.Timer
    StreamerOverlay.TYPE_WEB -> Icons.Outlined.Language
    else -> Icons.Outlined.TextFields
}

@Composable
private fun overlayTypeLabel(type: String): String = when (type) {
    StreamerOverlay.TYPE_IMAGE -> stringResource(R.string.streamer_type_image)
    StreamerOverlay.TYPE_LINK_QR -> stringResource(R.string.streamer_type_link_qr)
    StreamerOverlay.TYPE_TIMER -> stringResource(R.string.streamer_type_timer)
    StreamerOverlay.TYPE_WEB -> stringResource(R.string.streamer_type_web)
    else -> stringResource(R.string.streamer_type_text)
}

@Composable
fun StreamerOverlayListDialog(
    overlays: List<StreamerOverlay>,
    onSaveList: (List<StreamerOverlay>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var editing by remember { mutableStateOf<StreamerOverlay?>(null) }
    var isNew by remember { mutableStateOf(false) }

    val activeEdit = editing
    if (activeEdit != null) {
        StreamerOverlayEditorDialog(
            initial = activeEdit,
            isNew = isNew,
            onSave = { saved ->
                val next = if (isNew) {
                    (overlays + saved).take(StreamerOverlay.MAX_OVERLAYS)
                } else {
                    overlays.map { if (it.id == saved.id) saved else it }
                }
                onSaveList(next)
                editing = null
            },
            onDelete = if (!isNew) {
                {
                    onSaveList(overlays.filterNot { it.id == activeEdit.id })
                    editing = null
                }
            } else null,
            onDismiss = { editing = null }
        )
        return
    }

    NuxDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = stringResource(R.string.common_cancel),
                        tint = AmberUi.Text
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.streamer_dialog_title),
                        color = AmberUi.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.streamer_dialog_subtitle, overlays.size),
                        color = AmberUi.TextDim,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.common_cancel),
                        tint = AmberUi.Text
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(230.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (overlays.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(AmberUi.SurfaceRaised.copy(alpha = 0.6f))
                            .border(1.dp, AmberUi.Border, RoundedCornerShape(14.dp))
                            .padding(18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.streamer_dialog_empty),
                            color = AmberUi.TextDim,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                } else {
                    overlays.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AmberUi.SurfaceRaised.copy(alpha = 0.72f))
                                .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(14.dp))
                                .clickable {
                                    isNew = false
                                    editing = item
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = overlayTypeIcon(item.type),
                                contentDescription = null,
                                tint = AmberUi.AccentSoft,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.label.ifBlank { overlayTypeLabel(item.type) },
                                    color = AmberUi.Text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${overlayTypeLabel(item.type)} · ${item.posXPercent}%, ${item.posYPercent}%",
                                    color = AmberUi.TextDim,
                                    fontSize = 12.sp,
                                    maxLines = 1
                                )
                            }
                            Switch(
                                checked = item.enabled,
                                onCheckedChange = { checked ->
                                    onSaveList(
                                        overlays.map { if (it.id == item.id) it.copy(enabled = checked) else it }
                                    )
                                }
                            )
                            IconButton(
                                onClick = { onSaveList(overlays.filterNot { it.id == item.id }) }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.streamer_delete_btn),
                                    tint = AmberUi.Danger
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                AmberPillButton(
                    text = stringResource(R.string.streamer_add_btn),
                    icon = Icons.Outlined.Add,
                    onClick = {
                        if (overlays.size >= StreamerOverlay.MAX_OVERLAYS) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.streamer_max_reached),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            isNew = true
                            editing = StreamerOverlay()
                        }
                    },
                    filled = true,
                    modifier = Modifier.testTag("streamer_add_overlay_button")
                )
            }
        }
    }
}

@Composable
fun StreamerOverlayEditorDialog(
    initial: StreamerOverlay,
    isNew: Boolean,
    onSave: (StreamerOverlay) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var type by remember(initial.id) { mutableStateOf(StreamerOverlayStore.normalizeType(initial.type)) }
    var label by remember(initial.id) { mutableStateOf(initial.label) }
    var text by remember(initial.id) { mutableStateOf(initial.text) }
    var url by remember(initial.id) { mutableStateOf(initial.url) }
    var imagePath by remember(initial.id) { mutableStateOf(initial.imagePath) }
    var timerMode by remember(initial.id) { mutableStateOf(initial.timerMode) }
    var timerMinutes by remember(initial.id) { mutableIntStateOf(initial.timerMinutes.coerceIn(1, 240)) }
    var posX by remember(initial.id) { mutableFloatStateOf(initial.posXPercent.toFloat()) }
    var posY by remember(initial.id) { mutableFloatStateOf(initial.posYPercent.toFloat()) }
    var scale by remember(initial.id) { mutableFloatStateOf(initial.scalePercent.toFloat()) }
    var opacity by remember(initial.id) { mutableFloatStateOf(initial.opacityPercent.toFloat()) }
    var enabled by remember(initial.id) { mutableStateOf(initial.enabled) }

    NuxDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.streamer_edit_title),
                    color = AmberUi.Text,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.common_cancel),
                        tint = AmberUi.Text
                    )
                }
            }

            // Type picker row
            val types = listOf(
                StreamerOverlay.TYPE_TEXT,
                StreamerOverlay.TYPE_IMAGE,
                StreamerOverlay.TYPE_LINK_QR,
                StreamerOverlay.TYPE_TIMER,
                StreamerOverlay.TYPE_WEB
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                types.forEach { t ->
                    val selected = type == t
                    Row(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) AmberUi.Accent else AmberUi.SurfaceRaised)
                            .border(
                                1.dp,
                                if (selected) AmberUi.AccentEdge else AmberUi.BorderStrong,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { type = t }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = overlayTypeIcon(t),
                            contentDescription = null,
                            tint = if (selected) Color.White else AmberUi.AccentSoft,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = overlayTypeLabel(t),
                            color = if (selected) Color.White else AmberUi.Text,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it.take(40) },
                label = { Text(stringResource(R.string.streamer_label_field)) },
                placeholder = { Text(stringResource(R.string.streamer_label_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberUi.AccentEdge,
                    unfocusedBorderColor = AmberUi.BorderStrong,
                    focusedTextColor = AmberUi.Text,
                    unfocusedTextColor = AmberUi.Text
                )
            )

            when (type) {
                StreamerOverlay.TYPE_TEXT -> {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it.take(120) },
                        label = { Text(stringResource(R.string.streamer_text_field)) },
                        placeholder = { Text(stringResource(R.string.streamer_text_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AmberUi.AccentEdge,
                            unfocusedBorderColor = AmberUi.BorderStrong,
                            focusedTextColor = AmberUi.Text,
                            unfocusedTextColor = AmberUi.Text
                        )
                    )
                }

                StreamerOverlay.TYPE_IMAGE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AmberPillButton(
                            text = stringResource(R.string.streamer_pick_image_btn),
                            icon = Icons.Outlined.Image,
                            onClick = {
                                com.aistudio.novacraft.launcher.MainActivity.launchPickVisualMedia(
                                    context = context,
                                    imageOnly = true
                                ) { pickedUri ->
                                    if (pickedUri != null) {
                                        val savedPath = StreamerOverlayStore.copyPickedImage(context, pickedUri)
                                        if (savedPath != null) imagePath = savedPath
                                    }
                                }
                            },
                            filled = false
                        )
                        Text(
                            text = if (imagePath.isNotBlank()) {
                                stringResource(R.string.streamer_image_selected)
                            } else {
                                stringResource(R.string.streamer_image_none)
                            },
                            color = AmberUi.TextDim,
                            fontSize = 12.sp
                        )
                    }
                    if (imagePath.isNotBlank() && File(imagePath).exists()) {
                        SafeOverlayImage(
                            path = imagePath,
                            contentDescription = label.ifBlank { "Overlay preview" },
                            modifier = Modifier
                                .height(72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(10.dp))
                        )
                    }
                }

                StreamerOverlay.TYPE_LINK_QR, StreamerOverlay.TYPE_WEB -> {
                    OutlinedTextField(
                        value = url,
                        onValueChange = { url = it.take(180) },
                        label = { Text(stringResource(R.string.streamer_url_field)) },
                        placeholder = { Text(stringResource(R.string.streamer_url_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AmberUi.AccentEdge,
                            unfocusedBorderColor = AmberUi.BorderStrong,
                            focusedTextColor = AmberUi.Text,
                            unfocusedTextColor = AmberUi.Text
                        )
                    )
                    if (type == StreamerOverlay.TYPE_LINK_QR && StreamerOverlayStore.isValidHttpsUrl(url)) {
                        if (url.trim().toByteArray(Charsets.UTF_8).size <= 78) {
                            QrCodeCanvas(
                                content = url.trim(),
                                modifier = Modifier
                                    .size(92.dp)
                                    .padding(4.dp)
                            )
                        } else {
                            Text(
                                text = stringResource(R.string.streamer_qr_too_long),
                                color = AmberUi.AccentSoft,
                                fontSize = 12.sp
                            )
                        }
                    } else if (type == StreamerOverlay.TYPE_WEB) {
                        Text(
                            text = stringResource(R.string.streamer_web_note),
                            color = AmberUi.TextDim,
                            fontSize = 12.sp
                        )
                    }
                }

                StreamerOverlay.TYPE_TIMER -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingChip(
                            text = stringResource(R.string.streamer_timer_mode_stopwatch),
                            selected = timerMode == StreamerOverlay.TIMER_STOPWATCH,
                            onClick = { timerMode = StreamerOverlay.TIMER_STOPWATCH }
                        )
                        SettingChip(
                            text = stringResource(R.string.streamer_timer_mode_countdown),
                            selected = timerMode == StreamerOverlay.TIMER_COUNTDOWN,
                            onClick = { timerMode = StreamerOverlay.TIMER_COUNTDOWN }
                        )
                    }
                    if (timerMode == StreamerOverlay.TIMER_COUNTDOWN) {
                        OverlayMiniSlider(
                            title = stringResource(R.string.streamer_timer_minutes_label),
                            valueText = "${timerMinutes}m",
                            value = timerMinutes.toFloat(),
                            range = 1f..120f,
                            onValueChange = { timerMinutes = it.roundToInt().coerceIn(1, 120) }
                        )
                    }
                }
            }

            OverlayMiniSlider(
                title = stringResource(R.string.streamer_pos_x),
                valueText = "${posX.roundToInt()}%",
                value = posX,
                range = 0f..90f,
                onValueChange = { posX = it }
            )
            OverlayMiniSlider(
                title = stringResource(R.string.streamer_pos_y),
                valueText = "${posY.roundToInt()}%",
                value = posY,
                range = 0f..85f,
                onValueChange = { posY = it }
            )
            OverlayMiniSlider(
                title = stringResource(R.string.streamer_scale),
                valueText = "${scale.roundToInt()}%",
                value = scale,
                range = 60f..160f,
                onValueChange = { scale = it }
            )
            OverlayMiniSlider(
                title = stringResource(R.string.streamer_opacity),
                valueText = "${opacity.roundToInt()}%",
                value = opacity,
                range = 20f..100f,
                onValueChange = { opacity = it }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.streamer_enabled_label),
                    color = AmberUi.Text,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isNew && onDelete != null) {
                    AmberPillButton(
                        text = stringResource(R.string.streamer_delete_btn),
                        onClick = onDelete,
                        filled = false,
                        danger = true
                    )
                    Spacer(modifier = Modifier.weight(1f))
                }
                AmberPillButton(
                    text = stringResource(R.string.common_cancel),
                    onClick = onDismiss,
                    filled = false
                )
                AmberPillButton(
                    text = stringResource(R.string.streamer_save_btn),
                    onClick = {
                        val valid = when (type) {
                            StreamerOverlay.TYPE_TEXT -> text.isNotBlank()
                            StreamerOverlay.TYPE_IMAGE -> imagePath.isNotBlank()
                            StreamerOverlay.TYPE_LINK_QR, StreamerOverlay.TYPE_WEB ->
                                StreamerOverlayStore.isValidHttpsUrl(url)
                            StreamerOverlay.TYPE_TIMER -> true
                            else -> false
                        }
                        if (!valid) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.streamer_validation_error),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            onSave(
                                initial.copy(
                                    type = type,
                                    label = label.trim(),
                                    text = text.trim(),
                                    url = url.trim(),
                                    imagePath = imagePath,
                                    timerMode = timerMode,
                                    timerMinutes = timerMinutes.coerceIn(1, 240),
                                    posXPercent = posX.roundToInt().coerceIn(0, 90),
                                    posYPercent = posY.roundToInt().coerceIn(0, 85),
                                    scalePercent = scale.roundToInt().coerceIn(60, 160),
                                    opacityPercent = opacity.roundToInt().coerceIn(20, 100),
                                    enabled = enabled
                                )
                            )
                        }
                    },
                    filled = true,
                    modifier = Modifier.testTag("streamer_save_overlay_button")
                )
            }
        }
    }
}

@Composable
private fun OverlayMiniSlider(
    title: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(text = title, color = AmberUi.Text, fontSize = 12.5.sp)
            Text(text = valueText, color = AmberUi.TextDim, fontSize = 12.sp)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = AmberUi.AccentSoft,
                activeTrackColor = AmberUi.Accent,
                inactiveTrackColor = AmberUi.BorderStrong
            )
        )
    }
}

/**
 * Non-blocking in-game streamer overlay layer. Draws enabled overlays without intercepting touch input.
 */
@Composable
fun StreamerOverlayLayer(
    overlaysJson: String,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    if (!visible) return
    val overlays = remember(overlaysJson) {
        StreamerOverlayStore.decode(overlaysJson).filter { it.enabled }
    }
    if (overlays.isEmpty()) return

    var elapsedSeconds by remember(overlaysJson) { mutableLongStateOf(0L) }
    val hasTimer = remember(overlays) { overlays.any { it.type == StreamerOverlay.TYPE_TIMER } }
    LaunchedEffect(hasTimer, overlaysJson) {
        if (!hasTimer) return@LaunchedEffect
        while (true) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        overlays.forEach { item ->
            val xPx = (w * (item.posXPercent / 100f)).roundToInt()
            val yPx = (h * (item.posYPercent / 100f)).roundToInt()
            val scale = (item.scalePercent / 100f).coerceIn(0.6f, 1.6f)
            val bgAlpha = (item.opacityPercent / 100f).coerceIn(0.2f, 1f)
            val bgColor = AmberUi.ObsidianSlate.copy(alpha = bgAlpha)

            Box(
                modifier = Modifier
                    .offset { IntOffset(xPx, yPx) }
                    .clip(RoundedCornerShape(12.dp))
                    .background(bgColor)
                    .border(1.dp, AmberUi.BorderStrong.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(horizontal = (10f * scale).dp, vertical = (7f * scale).dp)
            ) {
                when (item.type) {
                    StreamerOverlay.TYPE_TEXT -> {
                        Column {
                            if (item.label.isNotBlank()) {
                                Text(
                                    text = item.label,
                                    color = AmberUi.AccentSoft,
                                    fontSize = (10f * scale).sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = item.text,
                                color = Color.White,
                                fontSize = (13f * scale).sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    StreamerOverlay.TYPE_IMAGE -> {
                        if (item.imagePath.isNotBlank()) {
                            SafeOverlayImage(
                                path = item.imagePath,
                                contentDescription = item.label.ifBlank { "Streamer image" },
                                modifier = Modifier.size((76f * scale).dp)
                            )
                        }
                    }

                    StreamerOverlay.TYPE_LINK_QR -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy((8f * scale).dp)
                        ) {
                            if (StreamerOverlayStore.isValidHttpsUrl(item.url) &&
                                item.url.trim().toByteArray(Charsets.UTF_8).size <= 78
                            ) {
                                QrCodeCanvas(
                                    content = item.url.trim(),
                                    modifier = Modifier.size((62f * scale).dp)
                                )
                            }
                            Column {
                                if (item.label.isNotBlank()) {
                                    Text(
                                        text = item.label,
                                        color = AmberUi.AccentSoft,
                                        fontSize = (11f * scale).sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = Uri.parse(item.url).host ?: item.url,
                                    color = Color.White,
                                    fontSize = (11.5f * scale).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    StreamerOverlay.TYPE_TIMER -> {
                        val displaySec = if (item.timerMode == StreamerOverlay.TIMER_COUNTDOWN) {
                            (item.timerMinutes * 60L - elapsedSeconds).coerceAtLeast(0L)
                        } else {
                            elapsedSeconds
                        }
                        val hrs = displaySec / 3600L
                        val mins = (displaySec % 3600L) / 60L
                        val secs = displaySec % 60L
                        val formatted = if (hrs > 0) {
                            String.format("%02d:%02d:%02d", hrs, mins, secs)
                        } else {
                            String.format("%02d:%02d", mins, secs)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = AmberUi.AccentSoft,
                                modifier = Modifier.size((16f * scale).dp)
                            )
                            Column {
                                if (item.label.isNotBlank()) {
                                    Text(
                                        text = item.label,
                                        color = AmberUi.TextDim,
                                        fontSize = (9.5f * scale).sp
                                    )
                                }
                                Text(
                                    text = formatted,
                                    color = Color.White,
                                    fontSize = (14f * scale).sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    StreamerOverlay.TYPE_WEB -> {
                        val host = remember(item.url) {
                            try {
                                Uri.parse(item.url).host ?: item.url
                            } catch (_: Throwable) {
                                item.url
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Language,
                                contentDescription = null,
                                tint = AmberUi.AccentSoft,
                                modifier = Modifier.size((16f * scale).dp)
                            )
                            Column {
                                if (item.label.isNotBlank()) {
                                    Text(
                                        text = item.label,
                                        color = AmberUi.AccentSoft,
                                        fontSize = (10f * scale).sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = host,
                                    color = Color.White,
                                    fontSize = (12f * scale).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SafeOverlayImage(
    path: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = path) {
        value = withContext(Dispatchers.IO) {
            try {
                val file = File(path)
                if (!file.exists()) return@withContext null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, bounds)
                var sample = 1
                val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                while (maxDim / sample > 512) sample *= 2
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
            } catch (_: Throwable) {
                null
            }
        }
    }
    val bmp = imageBitmap ?: return
    Image(
        bitmap = bmp,
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier
    )
}

package com.aistudio.novacraft.launcher.ui.components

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.novacraft.launcher.R
import com.aistudio.novacraft.launcher.core.utils.HapticHelper
import com.aistudio.novacraft.launcher.ui.screens.AmberPillButton
import com.aistudio.novacraft.launcher.ui.theme.AmberUi
import com.aistudio.novacraft.launcher.ui.theme.Toast
import com.movtery.inputmap.keycodes.LwjglGlfwKeycode
import java.util.UUID
import kotlin.math.roundToInt
import org.json.JSONArray
import org.json.JSONObject

/**
 * Macro chuột/bàn phím hợp lệ cho NovaCraft:
 * - `"CHAT"`: mở khung chat, gõ văn bản hoặc lệnh (vd `/gamemode c`, `/home`) rồi gửi.
 * - `"COMBO"`: nhấn tổ hợp phím tắt (vd `F3+G`, `Ctrl+Q`).
 * - `"TURBO"`: nhấp nhanh (CPS booster) trong lúc giữ nút chuột vật lý trong game (`40..500 ms` = `2..25 CPS`).
 */
data class InputMacro(
    val id: String = UUID.randomUUID().toString(),
    val triggerKey: String = "",
    val type: String = TYPE_CHAT,
    val chatText: String = "",
    val comboKeys: String = "",
    val turboIntervalMs: Long = DEFAULT_TURBO_MS
) {
    companion object {
        const val TYPE_CHAT = "CHAT"
        const val TYPE_COMBO = "COMBO"
        const val TYPE_TURBO = "TURBO"

        const val DEFAULT_TURBO_MS = 100L
        const val MIN_TURBO_MS = 40L
        const val MAX_TURBO_MS = 500L

        val QUICK_CHAT_PRESETS = listOf("/gamemode c", "/gamemode s", "/spawn", "/home")
        val QUICK_COMBO_PRESETS = listOf("F3+G", "F3+B", "F3+A", "F3+H", "Ctrl+Q", "Shift+Click")
        val QUICK_TURBO_PRESETS = listOf(50L, 80L, 100L, 150L, 200L)
        val TRIGGER_KEYS = listOf(
            "Chuột trái", "Chuột phải", "Chuột giữa",
            "F1", "F2", "F3", "F4", "F5", "F6", "F7", "F8", "F9", "F10", "F11", "F12",
            "R", "G", "V", "Z", "X", "C", "B", "Tab", "Caps Lock"
        )
    }
}

object InputMacroStore {
    @Volatile
    private var cachedRawJson: String? = null

    @Volatile
    private var cachedTurboMap: Map<Int, Long> = emptyMap()

    fun decode(rawJson: String?): List<InputMacro> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(rawJson)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val safeType = normalizeType(obj.optString("type", InputMacro.TYPE_CHAT))
                    val safeInterval = obj.optLong("turboIntervalMs", InputMacro.DEFAULT_TURBO_MS)
                        .coerceIn(InputMacro.MIN_TURBO_MS, InputMacro.MAX_TURBO_MS)
                    add(
                        InputMacro(
                            id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                            triggerKey = obj.optString("triggerKey").trim(),
                            type = safeType,
                            chatText = obj.optString("chatText"),
                            comboKeys = obj.optString("comboKeys"),
                            turboIntervalMs = safeInterval
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    fun encode(macros: List<InputMacro>): String {
        val arr = JSONArray()
        macros.forEach { m ->
            val obj = JSONObject()
            obj.put("id", m.id)
            obj.put("triggerKey", m.triggerKey.trim())
            obj.put("type", normalizeType(m.type))
            obj.put("chatText", m.chatText)
            obj.put("comboKeys", m.comboKeys)
            obj.put(
                "turboIntervalMs",
                m.turboIntervalMs.coerceIn(InputMacro.MIN_TURBO_MS, InputMacro.MAX_TURBO_MS)
            )
            arr.put(obj)
        }
        return arr.toString()
    }

    fun normalizeType(raw: String): String = when (raw) {
        InputMacro.TYPE_COMBO -> InputMacro.TYPE_COMBO
        InputMacro.TYPE_TURBO -> InputMacro.TYPE_TURBO
        else -> InputMacro.TYPE_CHAT
    }

    fun triggerKeyToGlfwMouseButton(triggerKey: String): Int? = when (triggerKey.trim().lowercase()) {
        "chuột trái", "left click", "mouse left" -> LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT
        "chuột phải", "right click", "mouse right" -> LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT
        "chuột giữa", "middle click", "mouse middle" -> LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_MIDDLE
        else -> null
    }

    fun turboIntervalForGlfwButton(rawJson: String?, glfwButton: Int): Long? {
        if (rawJson.isNullOrBlank()) return null
        val map = if (rawJson == cachedRawJson) {
            cachedTurboMap
        } else {
            val built = HashMap<Int, Long>()
            decode(rawJson).forEach { macro ->
                if (macro.type != InputMacro.TYPE_TURBO) return@forEach
                val button = triggerKeyToGlfwMouseButton(macro.triggerKey) ?: return@forEach
                built[button] = macro.turboIntervalMs.coerceIn(
                    InputMacro.MIN_TURBO_MS,
                    InputMacro.MAX_TURBO_MS
                )
            }
            cachedRawJson = rawJson
            cachedTurboMap = built
            built
        }
        return map[glfwButton]
    }
}

/**
 * Thanh tab phụ dạng viên thuốc (dùng chung cho Game, Rust, Điều khiển, Giao diện).
 */
@Composable
fun SettingsSubTabBar(
    tabs: List<Pair<String, ImageVector?>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabs.forEachIndexed { idx, (label, icon) ->
            val active = idx == selectedIndex
            val tabShape = RoundedCornerShape(13.dp)
            Row(
                modifier = Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(tabShape)
                    .background(
                        if (active) Brush.verticalGradient(
                            listOf(AmberUi.Accent, AmberUi.Accent.copy(alpha = 0.78f))
                        ) else Brush.verticalGradient(
                            listOf(
                                AmberUi.SurfaceRaised.copy(alpha = 0.80f),
                                AmberUi.Surface.copy(alpha = 0.68f)
                            )
                        ),
                        tabShape
                    )
                    .border(
                        1.dp,
                        if (active) AmberUi.AccentEdge else AmberUi.BorderStrong.copy(alpha = 0.72f),
                        tabShape
                    )
                    .clickable {
                        HapticHelper.triggerNavigation(context)
                        onSelect(idx)
                    }
                    .testTag("settings_subtab_$idx")
                    .padding(horizontal = 15.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (active) Color.White else AmberUi.AccentSoft.copy(alpha = 0.88f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    color = if (active) Color.White else AmberUi.Text,
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Thẻ mở cấu hình macro trong Điều khiển -> Bàn phím & chuột.
 */
@Composable
fun MacroEntryCard(
    macroCount: Int,
    onConfigure: () -> Unit,
    modifier: Modifier = Modifier
) {
    val title = stringResource(R.string.macro_entry_title)
    val desc = stringResource(R.string.macro_entry_desc) +
        if (macroCount > 0) " ($macroCount)" else ""
    SettingFrame(title, desc) {
        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingRowText(
                title = title,
                desc = desc,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(12.dp))
            AmberPillButton(
                text = stringResource(R.string.macro_entry_configure),
                onClick = onConfigure,
                filled = false,
                modifier = Modifier.testTag("macro_configure_button")
            )
        }
    }
}

@Composable
fun MacroListDialog(
    macros: List<InputMacro>,
    onSaveList: (List<InputMacro>) -> Unit,
    onDismiss: () -> Unit
) {
    var editingMacro by remember { mutableStateOf<InputMacro?>(null) }
    var isNewMacro by remember { mutableStateOf(false) }

    val activeEdit = editingMacro
    if (activeEdit != null) {
        MacroEditorDialog(
            initial = activeEdit,
            isNew = isNewMacro,
            onSave = { saved ->
                val next = if (isNewMacro) {
                    macros + saved
                } else {
                    macros.map { if (it.id == saved.id) saved else it }
                }
                onSaveList(next)
                editingMacro = null
            },
            onDelete = if (!isNewMacro) {
                {
                    onSaveList(macros.filterNot { it.id == activeEdit.id })
                    editingMacro = null
                }
            } else null,
            onDismiss = { editingMacro = null }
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
                        text = stringResource(R.string.macro_list_title),
                        color = AmberUi.Text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.macro_list_subtitle, macros.size),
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
                    .height(220.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (macros.isEmpty()) {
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
                            text = stringResource(R.string.macro_list_empty),
                            color = AmberUi.TextDim,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                } else {
                    macros.forEach { macro ->
                        val summary = when (macro.type) {
                            InputMacro.TYPE_COMBO -> macro.comboKeys.ifBlank { "-" }
                            InputMacro.TYPE_TURBO -> {
                                val interval = macro.turboIntervalMs.coerceIn(
                                    InputMacro.MIN_TURBO_MS,
                                    InputMacro.MAX_TURBO_MS
                                )
                                val cps = (1000.0 / interval).roundToInt()
                                stringResource(R.string.macro_turbo_summary, interval, cps)
                            }
                            else -> macro.chatText.ifBlank { "-" }
                        }
                        val icon = when (macro.type) {
                            InputMacro.TYPE_COMBO -> Icons.Outlined.Link
                            InputMacro.TYPE_TURBO -> Icons.Outlined.TouchApp
                            else -> Icons.Outlined.Keyboard
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(AmberUi.SurfaceRaised.copy(alpha = 0.72f))
                                .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(14.dp))
                                .clickable {
                                    isNewMacro = false
                                    editingMacro = macro
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = AmberUi.AccentSoft,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = macro.triggerKey.ifBlank { stringResource(R.string.macro_trigger_none) },
                                    color = AmberUi.Text,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = summary,
                                    color = AmberUi.TextDim,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { onSaveList(macros.filterNot { it.id == macro.id }) }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.macro_delete_btn),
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
                    text = stringResource(R.string.macro_add_btn),
                    icon = Icons.Outlined.Add,
                    onClick = {
                        isNewMacro = true
                        editingMacro = InputMacro()
                    },
                    filled = true,
                    modifier = Modifier.testTag("macro_add_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MacroEditorDialog(
    initial: InputMacro,
    isNew: Boolean,
    onSave: (InputMacro) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var triggerKey by remember(initial.id) { mutableStateOf(initial.triggerKey) }
    var macroType by remember(initial.id) { mutableStateOf(InputMacroStore.normalizeType(initial.type)) }
    var chatText by remember(initial.id) { mutableStateOf(initial.chatText) }
    var comboKeys by remember(initial.id) { mutableStateOf(initial.comboKeys) }
    var turboIntervalMs by remember(initial.id) {
        mutableLongStateOf(
            initial.turboIntervalMs.coerceIn(InputMacro.MIN_TURBO_MS, InputMacro.MAX_TURBO_MS)
        )
    }
    var showTriggerPicker by remember { mutableStateOf(false) }

    val highlightGold = Color(0xFFFACC15)
    val highlightAmberBorder = Color(0xFFF59E0B)

    if (showTriggerPicker) {
        NuxDialog(onDismissRequest = { showTriggerPicker = false }) {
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
                    Text(
                        text = stringResource(R.string.macro_trigger_picker_title),
                        color = AmberUi.Text,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { showTriggerPicker = false }) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.common_cancel),
                            tint = AmberUi.Text
                        )
                    }
                }
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    InputMacro.TRIGGER_KEYS.forEach { key ->
                        SettingChip(
                            text = key,
                            selected = triggerKey == key,
                            onClick = {
                                triggerKey = key
                                showTriggerPicker = false
                            }
                        )
                    }
                }
            }
        }
    }

    NuxDialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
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
                        text = stringResource(R.string.macro_edit_title),
                        color = AmberUi.Text,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.macro_edit_subtitle),
                        color = AmberUi.TextDim,
                        fontSize = 12.5.sp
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

            // Card: Phím kích hoạt
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AmberUi.SurfaceRaised.copy(alpha = 0.6f))
                    .border(1.5.dp, highlightAmberBorder, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.macro_trigger_label),
                    color = AmberUi.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(AmberUi.ObsidianSlate.copy(alpha = 0.85f))
                        .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(12.dp))
                        .clickable { showTriggerPicker = true }
                        .testTag("macro_trigger_selector")
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = triggerKey.ifBlank { stringResource(R.string.macro_trigger_none) },
                        color = highlightAmberBorder,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = stringResource(R.string.macro_trigger_change),
                        color = highlightGold,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = stringResource(R.string.macro_trigger_hint),
                    color = AmberUi.TextDim,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            // Card: Chọn loại macro
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AmberUi.SurfaceRaised.copy(alpha = 0.55f))
                    .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.macro_type_label),
                    color = AmberUi.Text,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MacroTypePill(
                        text = stringResource(R.string.macro_type_chat),
                        icon = Icons.Outlined.Keyboard,
                        selected = macroType == InputMacro.TYPE_CHAT,
                        activeColor = highlightGold,
                        onClick = { macroType = InputMacro.TYPE_CHAT },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("macro_type_chat")
                    )
                    MacroTypePill(
                        text = stringResource(R.string.macro_type_combo),
                        icon = Icons.Outlined.Link,
                        selected = macroType == InputMacro.TYPE_COMBO,
                        activeColor = highlightGold,
                        onClick = { macroType = InputMacro.TYPE_COMBO },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("macro_type_combo")
                    )
                    MacroTypePill(
                        text = stringResource(R.string.macro_type_turbo),
                        icon = Icons.Outlined.TouchApp,
                        selected = macroType == InputMacro.TYPE_TURBO,
                        activeColor = highlightGold,
                        onClick = {
                            macroType = InputMacro.TYPE_TURBO
                            if (triggerKey.isBlank()) {
                                triggerKey = InputMacro.TRIGGER_KEYS.first()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("macro_type_turbo")
                    )
                }
                Text(
                    text = when (macroType) {
                        InputMacro.TYPE_COMBO -> stringResource(R.string.macro_combo_explain)
                        InputMacro.TYPE_TURBO -> stringResource(R.string.macro_turbo_explain)
                        else -> stringResource(R.string.macro_chat_explain)
                    },
                    color = AmberUi.TextDim,
                    fontSize = 12.sp,
                    lineHeight = 16.sp
                )
            }

            // Card: Nội dung macro
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(AmberUi.SurfaceRaised.copy(alpha = 0.55f))
                    .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (macroType) {
                    InputMacro.TYPE_CHAT -> {
                        Text(
                            text = stringResource(R.string.macro_chat_label),
                            color = AmberUi.Text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = chatText,
                            onValueChange = { chatText = it.take(180) },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.macro_chat_hint),
                                    color = AmberUi.TextDim
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("macro_chat_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = highlightAmberBorder,
                                unfocusedBorderColor = AmberUi.BorderStrong,
                                focusedTextColor = AmberUi.Text,
                                unfocusedTextColor = AmberUi.Text,
                                cursorColor = highlightGold
                            )
                        )
                        Text(
                            text = stringResource(R.string.macro_quick_pick),
                            color = AmberUi.TextDim,
                            fontSize = 12.sp
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InputMacro.QUICK_CHAT_PRESETS.forEach { preset ->
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AmberUi.ObsidianSlate.copy(alpha = 0.9f))
                                        .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(10.dp))
                                        .clickable { chatText = preset }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset,
                                        color = highlightGold,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.macro_chat_note),
                            color = AmberUi.TextDim,
                            fontSize = 12.sp
                        )
                    }
                    InputMacro.TYPE_COMBO -> {
                        Text(
                            text = stringResource(R.string.macro_combo_label),
                            color = AmberUi.Text,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = comboKeys,
                            onValueChange = { comboKeys = it.take(64) },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.macro_combo_hint),
                                    color = AmberUi.TextDim
                                )
                            },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("macro_combo_input"),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = highlightAmberBorder,
                                unfocusedBorderColor = AmberUi.BorderStrong,
                                focusedTextColor = AmberUi.Text,
                                unfocusedTextColor = AmberUi.Text,
                                cursorColor = highlightGold
                            )
                        )
                        Text(
                            text = stringResource(R.string.macro_quick_pick),
                            color = AmberUi.TextDim,
                            fontSize = 12.sp
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InputMacro.QUICK_COMBO_PRESETS.forEach { preset ->
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(AmberUi.ObsidianSlate.copy(alpha = 0.9f))
                                        .border(1.dp, AmberUi.BorderStrong, RoundedCornerShape(10.dp))
                                        .clickable { comboKeys = preset }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = preset,
                                        color = highlightGold,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    else -> {
                        val cps = (1000.0 / turboIntervalMs).roundToInt()
                        val isMouseTrigger = InputMacroStore.triggerKeyToGlfwMouseButton(triggerKey) != null
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.macro_turbo_speed_label),
                                color = AmberUi.Text,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = stringResource(R.string.macro_turbo_cps_value, turboIntervalMs, cps),
                                color = highlightGold,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = turboIntervalMs.toFloat(),
                            onValueChange = { raw ->
                                val stepped = ((raw / 10f).roundToInt() * 10L)
                                    .coerceIn(InputMacro.MIN_TURBO_MS, InputMacro.MAX_TURBO_MS)
                                turboIntervalMs = stepped
                            },
                            valueRange = InputMacro.MIN_TURBO_MS.toFloat()..InputMacro.MAX_TURBO_MS.toFloat(),
                            steps = ((InputMacro.MAX_TURBO_MS - InputMacro.MIN_TURBO_MS) / 10L).toInt() - 1,
                            colors = SliderDefaults.colors(
                                thumbColor = highlightGold,
                                activeTrackColor = highlightAmberBorder,
                                inactiveTrackColor = AmberUi.BorderStrong
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("macro_turbo_slider")
                        )
                        Text(
                            text = stringResource(R.string.macro_quick_pick),
                            color = AmberUi.TextDim,
                            fontSize = 12.sp
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InputMacro.QUICK_TURBO_PRESETS.forEach { presetMs ->
                                val presetCps = (1000.0 / presetMs).roundToInt()
                                val selected = turboIntervalMs == presetMs
                                Box(
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (selected) highlightGold.copy(alpha = 0.2f)
                                            else AmberUi.ObsidianSlate.copy(alpha = 0.9f)
                                        )
                                        .border(
                                            1.dp,
                                            if (selected) highlightGold else AmberUi.BorderStrong,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { turboIntervalMs = presetMs }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.macro_turbo_preset_chip,
                                            presetMs,
                                            presetCps
                                        ),
                                        color = highlightGold,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        if (!isMouseTrigger && triggerKey.isNotBlank()) {
                            Text(
                                text = stringResource(R.string.macro_turbo_trigger_warning),
                                color = highlightAmberBorder,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                        Text(
                            text = stringResource(R.string.macro_turbo_note),
                            color = AmberUi.TextDim,
                            fontSize = 12.sp,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            // Action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isNew && onDelete != null) {
                    AmberPillButton(
                        text = stringResource(R.string.macro_delete_btn),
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
                    text = stringResource(R.string.macro_save_btn),
                    onClick = {
                        val contentOk = when (macroType) {
                            InputMacro.TYPE_CHAT -> chatText.isNotBlank()
                            InputMacro.TYPE_COMBO -> comboKeys.isNotBlank()
                            InputMacro.TYPE_TURBO -> InputMacroStore.triggerKeyToGlfwMouseButton(triggerKey) != null
                            else -> false
                        }
                        if (triggerKey.isBlank() || !contentOk) {
                            Toast.makeText(
                                context,
                                context.getString(R.string.macro_validation_error),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            onSave(
                                initial.copy(
                                    triggerKey = triggerKey.trim(),
                                    type = macroType,
                                    chatText = chatText.trim(),
                                    comboKeys = comboKeys.trim(),
                                    turboIntervalMs = turboIntervalMs.coerceIn(
                                        InputMacro.MIN_TURBO_MS,
                                        InputMacro.MAX_TURBO_MS
                                    )
                                )
                            )
                        }
                    },
                    filled = true,
                    modifier = Modifier.testTag("macro_save_button")
                )
            }
        }
    }
}

@Composable
private fun MacroTypePill(
    text: String,
    icon: ImageVector,
    selected: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(shape)
            .background(if (selected) activeColor else AmberUi.ObsidianSlate.copy(alpha = 0.85f), shape)
            .border(1.dp, if (selected) activeColor else AmberUi.BorderStrong, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (selected) Color(0xFF1A1604) else AmberUi.AccentSoft,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = text,
            color = if (selected) Color(0xFF1A1604) else AmberUi.Text,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

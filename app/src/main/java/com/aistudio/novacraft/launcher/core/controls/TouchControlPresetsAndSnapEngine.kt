package com.aistudio.novacraft.launcher.core.controls

import androidx.annotation.StringRes
import com.aistudio.novacraft.launcher.R
import com.movtery.inputmap.keycodes.LwjglGlfwKeycode
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Curated touch control profile descriptor shared across Settings, Preset Picker,
 * Visual GUI Editor, and Touch Control Studio.
 */
data class TouchProfilePreset(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val badge: String,
    val keyTags: List<String>,
    val buildButtons: () -> List<CustomControlButton>
)

/**
 * Ready-made ergonomic touch control layouts for PvP, Survival, Building, FPS,
 * Modded Tech/Create, RPG/Magic, Skyblock, and Standard Vanilla playstyles.
 */
object TouchProfilePresets {
    val all: List<TouchProfilePreset> = listOf(
        TouchProfilePreset(
            id = "balanced",
            titleRes = R.string.touch_preset_balanced_title,
            descRes = R.string.touch_preset_balanced_desc,
            badge = "STANDARD",
            keyTags = listOf("WASD", "SNEAK", "ATK", "USE", "JUMP"),
            buildButtons = { ControlLayoutManager.getDefaultButtons() }
        ),
        TouchProfilePreset(
            id = "survival",
            titleRes = R.string.touch_preset_survival_title,
            descRes = R.string.touch_preset_survival_desc,
            badge = "SURVIVAL",
            keyTags = listOf("ATK", "USE", "SNEAK", "SPRINT", "F", "Q"),
            buildButtons = { survivalAdventureButtons() }
        ),
        TouchProfilePreset(
            id = "building",
            titleRes = R.string.touch_preset_building_title,
            descRes = R.string.touch_preset_building_desc,
            badge = "BUILD · CREATIVE",
            keyTags = listOf("PLACE", "BREAK", "PICK", "FLY", "SNEAK", "F3"),
            buildButtons = { buildingCreativeButtons() }
        ),
        TouchProfilePreset(
            id = "pvp_combat",
            titleRes = R.string.touch_preset_pvp_title,
            descRes = R.string.touch_preset_pvp_desc,
            badge = "PVP · 1.8 / 1.21",
            keyTags = listOf("CTRL", "F", "Q", "TAB", "F5"),
            buildButtons = { pvpCombatButtons() }
        ),
        TouchProfilePreset(
            id = "fps_shooter",
            titleRes = R.string.touch_preset_fps_title,
            descRes = R.string.touch_preset_fps_desc,
            badge = "FPS",
            keyTags = listOf("FIRE", "ADS", "R", "CTRL", "SHIFT", "G"),
            buildButtons = { fpsShooterButtons() }
        ),
        TouchProfilePreset(
            id = "modded_rpg",
            titleRes = R.string.touch_preset_rpg_title,
            descRes = R.string.touch_preset_rpg_desc,
            badge = "RPG",
            keyTags = listOf("R", "F", "V", "M", "B", "C"),
            buildButtons = { moddedRpgButtons() }
        ),
        TouchProfilePreset(
            id = "modded_create",
            titleRes = R.string.touch_preset_create_title,
            descRes = R.string.touch_preset_create_desc,
            badge = "TECH · CREATE",
            keyTags = listOf("G", "R", "U", "C", "B", "F3"),
            buildButtons = { moddedCreateButtons() }
        ),
        TouchProfilePreset(
            id = "skyblock_utility",
            titleRes = R.string.touch_preset_skyblock_title,
            descRes = R.string.touch_preset_skyblock_desc,
            badge = "SKYBLOCK · RUN",
            keyTags = listOf("F3", "TAB", "F", "Q", "CTRL"),
            buildButtons = { skyblockUtilityButtons() }
        )
    )

    fun findById(id: String): TouchProfilePreset? = all.firstOrNull { it.id == id }

    private fun commonTopBar(): List<CustomControlButton> = listOf(
        CustomControlButton(
            id = "sys_fps", name = "FPS",
            xPercent = 11f, yPercent = 9f, widthDp = 84, heightDp = 26,
            opacity = 0.9f, cornerRadiusDp = 13,
            isSystem = true, systemAction = "FPS"
        ),
        CustomControlButton(
            id = "key_esc", name = "ESC", icon = "pause",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_ESCAPE,
            xPercent = 39f, yPercent = 9f, widthDp = 38, heightDp = 34,
            opacity = 0.9f, cornerRadiusDp = 12
        ),
        CustomControlButton(
            id = "key_t", name = "CHAT", icon = "chat",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_T,
            xPercent = 45.5f, yPercent = 9f, widthDp = 38, heightDp = 34,
            opacity = 0.9f, cornerRadiusDp = 12,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_inv", name = "INV", icon = "inventory",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_E,
            xPercent = 52f, yPercent = 9f, widthDp = 38, heightDp = 34,
            opacity = 0.9f, cornerRadiusDp = 12
        ),
        CustomControlButton(
            id = "key_f5", name = "F5",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_F5,
            xPercent = 58.5f, yPercent = 9f, widthDp = 38, heightDp = 34,
            opacity = 0.9f, cornerRadiusDp = 12,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "sys_keyboard", name = "KEYBOARD",
            xPercent = 87f, yPercent = 9f, widthDp = 32, heightDp = 32,
            opacity = 0.9f, cornerRadiusDp = 16,
            isSystem = true, systemAction = "KEYBOARD"
        ),
        CustomControlButton(
            id = "sys_hide_gui", name = "HIDE GUI",
            xPercent = 91.5f, yPercent = 9f, widthDp = 32, heightDp = 32,
            opacity = 0.9f, cornerRadiusDp = 16,
            isSystem = true, systemAction = "HIDE_GUI"
        ),
        CustomControlButton(
            id = "sys_close", name = "MENU",
            xPercent = 96f, yPercent = 9f, widthDp = 32, heightDp = 32,
            opacity = 0.9f, cornerRadiusDp = 16,
            isSystem = true, systemAction = "MENU"
        ),
        CustomControlButton(
            id = "key_shift_menu", name = "SHIFT",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT, isToggle = true,
            xPercent = 12f, yPercent = 80f, widthDp = 56, heightDp = 44,
            opacity = 0.9f, cornerRadiusDp = 14,
            showMode = ControlShowMode.MENU
        )
    )

    private fun gameKey(
        id: String,
        name: String,
        keyCode: Int,
        x: Float,
        y: Float,
        w: Int = 46,
        h: Int = 42,
        toggle: Boolean = false
    ) = CustomControlButton(
        id = id,
        name = name,
        keyCode = keyCode,
        isToggle = toggle,
        xPercent = x,
        yPercent = y,
        widthDp = w,
        heightDp = h,
        opacity = 0.88f,
        cornerRadiusDp = 14,
        showMode = ControlShowMode.GAME
    )

    private fun survivalAdventureButtons(): List<CustomControlButton> = commonTopBar() + listOf(
        CustomControlButton(
            id = "joy_move", name = "JOYSTICK", isJoystick = true,
            xPercent = 14.5f, yPercent = 72f, widthDp = 118, heightDp = 118,
            opacity = 0.86f, cornerRadiusDp = 59,
            showMode = ControlShowMode.GAME
        ),
        gameKey("surv_sprint", "SPRINT", LwjglGlfwKeycode.GLFW_KEY_LEFT_CONTROL, 14f, 44f, 54, 40, toggle = true),
        gameKey("surv_drop", "Q", LwjglGlfwKeycode.GLFW_KEY_Q, 28f, 64f, 44, 40),
        CustomControlButton(
            id = "key_sneak", name = "SNEAK", icon = "sneak",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT, isToggle = true,
            xPercent = 28f, yPercent = 83f, widthDp = 52, heightDp = 52,
            opacity = 0.9f, cornerRadiusDp = 26,
            showMode = ControlShowMode.GAME
        ),
        gameKey("surv_swap", "SWAP", LwjglGlfwKeycode.GLFW_KEY_F, 72.5f, 60f, 48, 40),
        CustomControlButton(
            id = "mouse_attack", name = "ATTACK", icon = "attack",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT,
            xPercent = 84f, yPercent = 60f, widthDp = 70, heightDp = 70,
            opacity = 0.9f, cornerRadiusDp = 35,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_use", name = "USE", icon = "use",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT,
            xPercent = 74.5f, yPercent = 82f, widthDp = 62, heightDp = 62,
            opacity = 0.9f, cornerRadiusDp = 31,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_jump", name = "JUMP", icon = "jump",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_SPACE,
            xPercent = 91.5f, yPercent = 80f, widthDp = 68, heightDp = 68,
            opacity = 0.9f, cornerRadiusDp = 34,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "widget_scroll", name = "HOTBAR", isScroll = true,
            xPercent = 96.5f, yPercent = 36f, widthDp = 40, heightDp = 92,
            opacity = 0.88f, cornerRadiusDp = 14,
            showMode = ControlShowMode.GAME
        )
    )

    private fun buildingCreativeButtons(): List<CustomControlButton> = commonTopBar() + listOf(
        gameKey("build_f3", "F3", LwjglGlfwKeycode.GLFW_KEY_F3, 65f, 9f, 42, 34),
        CustomControlButton(
            id = "joy_move", name = "JOYSTICK", isJoystick = true,
            xPercent = 13.5f, yPercent = 72f, widthDp = 112, heightDp = 112,
            opacity = 0.82f, cornerRadiusDp = 56,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_sneak", name = "DOWN", icon = "sneak",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT, isToggle = true,
            xPercent = 27.5f, yPercent = 82f, widthDp = 54, heightDp = 54,
            opacity = 0.88f, cornerRadiusDp = 27,
            showMode = ControlShowMode.GAME
        ),
        gameKey("build_sprint", "FLY+", LwjglGlfwKeycode.GLFW_KEY_LEFT_CONTROL, 13.5f, 46f, 52, 40, toggle = true),
        CustomControlButton(
            id = "build_pick", name = "PICK",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_MIDDLE,
            xPercent = 72f, yPercent = 60f, widthDp = 52, heightDp = 44,
            opacity = 0.88f, cornerRadiusDp = 14,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_use", name = "PLACE", icon = "use",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT,
            xPercent = 84f, yPercent = 58f, widthDp = 76, heightDp = 76,
            opacity = 0.9f, cornerRadiusDp = 38,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_attack", name = "BREAK", icon = "attack",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT,
            xPercent = 73.5f, yPercent = 82f, widthDp = 68, heightDp = 68,
            opacity = 0.9f, cornerRadiusDp = 34,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_jump", name = "FLY", icon = "jump",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_SPACE,
            xPercent = 91.5f, yPercent = 80f, widthDp = 70, heightDp = 70,
            opacity = 0.9f, cornerRadiusDp = 35,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "widget_scroll", name = "HOTBAR", isScroll = true,
            xPercent = 96.5f, yPercent = 35f, widthDp = 40, heightDp = 96,
            opacity = 0.86f, cornerRadiusDp = 14,
            showMode = ControlShowMode.GAME
        )
    )

    private fun fpsShooterButtons(): List<CustomControlButton> = commonTopBar() + listOf(
        gameKey("fps_tab", "TAB", LwjglGlfwKeycode.GLFW_KEY_TAB, 65f, 9f, 44, 34),
        CustomControlButton(
            id = "joy_move", name = "JOYSTICK", isJoystick = true,
            xPercent = 14.5f, yPercent = 71f, widthDp = 122, heightDp = 122,
            opacity = 0.9f, cornerRadiusDp = 61,
            showMode = ControlShowMode.GAME
        ),
        gameKey("fps_sprint", "SPRINT", LwjglGlfwKeycode.GLFW_KEY_LEFT_CONTROL, 13.5f, 41f, 54, 42, toggle = true),
        gameKey("fps_reload", "R", LwjglGlfwKeycode.GLFW_KEY_R, 27.5f, 61f, 48, 42),
        gameKey("fps_gadget", "G", LwjglGlfwKeycode.GLFW_KEY_G, 27.5f, 46f, 46, 40),
        CustomControlButton(
            id = "key_sneak", name = "CROUCH", icon = "sneak",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT, isToggle = true,
            xPercent = 29f, yPercent = 83f, widthDp = 52, heightDp = 52,
            opacity = 0.92f, cornerRadiusDp = 26,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_fire", name = "FIRE", icon = "attack",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT,
            xPercent = 85f, yPercent = 57f, widthDp = 82, heightDp = 82,
            opacity = 0.94f, cornerRadiusDp = 41,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_ads", name = "ADS", icon = "use",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT,
            xPercent = 72.5f, yPercent = 78f, widthDp = 66, heightDp = 66,
            opacity = 0.94f, cornerRadiusDp = 33,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_jump", name = "JUMP", icon = "jump",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_SPACE,
            xPercent = 91.5f, yPercent = 81f, widthDp = 68, heightDp = 68,
            opacity = 0.92f, cornerRadiusDp = 34,
            showMode = ControlShowMode.GAME
        ),
        gameKey("fps_swap", "SWAP", LwjglGlfwKeycode.GLFW_KEY_F, 72f, 52f, 46, 40),
        CustomControlButton(
            id = "widget_scroll", name = "HOTBAR", isScroll = true,
            xPercent = 96.5f, yPercent = 36f, widthDp = 40, heightDp = 92,
            opacity = 0.9f, cornerRadiusDp = 14,
            showMode = ControlShowMode.GAME
        )
    )

    private fun pvpCombatButtons(): List<CustomControlButton> = commonTopBar() + listOf(
        gameKey("pvp_tab", "TAB", LwjglGlfwKeycode.GLFW_KEY_TAB, 65f, 9f, 44, 34),
        CustomControlButton(
            id = "joy_move", name = "JOYSTICK", isJoystick = true,
            xPercent = 14f, yPercent = 70f, widthDp = 118, heightDp = 118,
            opacity = 0.88f, cornerRadiusDp = 59,
            showMode = ControlShowMode.GAME
        ),
        gameKey("pvp_sprint", "SPRINT", LwjglGlfwKeycode.GLFW_KEY_LEFT_CONTROL, 14f, 44f, 52, 42, toggle = true),
        CustomControlButton(
            id = "key_sneak", name = "SNEAK", icon = "sneak",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT, isToggle = true,
            xPercent = 28.5f, yPercent = 82f, widthDp = 52, heightDp = 52,
            opacity = 0.9f, cornerRadiusDp = 26,
            showMode = ControlShowMode.GAME
        ),
        gameKey("pvp_drop", "DROP", LwjglGlfwKeycode.GLFW_KEY_Q, 28.5f, 62f, 46, 40),
        gameKey("pvp_swap", "SWAP", LwjglGlfwKeycode.GLFW_KEY_F, 72f, 62f, 48, 42),
        CustomControlButton(
            id = "mouse_attack", name = "ATTACK", icon = "attack",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT,
            xPercent = 84f, yPercent = 58f, widthDp = 78, heightDp = 78,
            opacity = 0.92f, cornerRadiusDp = 39,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_use", name = "USE", icon = "use",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT,
            xPercent = 74f, yPercent = 83f, widthDp = 64, heightDp = 64,
            opacity = 0.92f, cornerRadiusDp = 32,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_jump", name = "JUMP", icon = "jump",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_SPACE,
            xPercent = 92f, yPercent = 81f, widthDp = 72, heightDp = 72,
            opacity = 0.92f, cornerRadiusDp = 36,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "widget_scroll", name = "HOTBAR", isScroll = true,
            xPercent = 96.5f, yPercent = 36f, widthDp = 40, heightDp = 92,
            opacity = 0.9f, cornerRadiusDp = 14,
            showMode = ControlShowMode.GAME
        )
    )

    private fun moddedCreateButtons(): List<CustomControlButton> = commonTopBar() + listOf(
        gameKey("mod_f3", "F3", LwjglGlfwKeycode.GLFW_KEY_F3, 65f, 9f, 42, 34),
        gameKey("mod_tab", "TAB", LwjglGlfwKeycode.GLFW_KEY_TAB, 71.5f, 9f, 44, 34),
        CustomControlButton(
            id = "joy_move", name = "JOYSTICK", isJoystick = true,
            xPercent = 14f, yPercent = 71f, widthDp = 114, heightDp = 114,
            opacity = 0.88f, cornerRadiusDp = 57,
            showMode = ControlShowMode.GAME
        ),
        gameKey("create_g", "G", LwjglGlfwKeycode.GLFW_KEY_G, 7.5f, 42f, 44, 38),
        gameKey("create_r", "R", LwjglGlfwKeycode.GLFW_KEY_R, 15.5f, 42f, 44, 38),
        gameKey("create_u", "U", LwjglGlfwKeycode.GLFW_KEY_U, 23.5f, 42f, 44, 38),
        gameKey("create_b", "BAG", LwjglGlfwKeycode.GLFW_KEY_B, 28.5f, 64f, 46, 40),
        CustomControlButton(
            id = "key_sneak", name = "SNEAK", icon = "sneak",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT, isToggle = true,
            xPercent = 28.5f, yPercent = 83f, widthDp = 50, heightDp = 50,
            opacity = 0.9f, cornerRadiusDp = 25,
            showMode = ControlShowMode.GAME
        ),
        gameKey("create_zoom", "ZOOM", LwjglGlfwKeycode.GLFW_KEY_C, 73f, 52f, 48, 38),
        gameKey("create_swap", "F", LwjglGlfwKeycode.GLFW_KEY_F, 73f, 66f, 46, 38),
        CustomControlButton(
            id = "mouse_attack", name = "ATTACK", icon = "attack",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT,
            xPercent = 84f, yPercent = 60f, widthDp = 70, heightDp = 70,
            opacity = 0.9f, cornerRadiusDp = 35,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_use", name = "USE", icon = "use",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT,
            xPercent = 75.5f, yPercent = 84f, widthDp = 58, heightDp = 58,
            opacity = 0.9f, cornerRadiusDp = 29,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_jump", name = "JUMP", icon = "jump",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_SPACE,
            xPercent = 92f, yPercent = 80f, widthDp = 66, heightDp = 66,
            opacity = 0.9f, cornerRadiusDp = 33,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "widget_scroll", name = "HOTBAR", isScroll = true,
            xPercent = 96.5f, yPercent = 36f, widthDp = 40, heightDp = 92,
            opacity = 0.9f, cornerRadiusDp = 14,
            showMode = ControlShowMode.GAME
        )
    )

    private fun moddedRpgButtons(): List<CustomControlButton> = commonTopBar() + listOf(
        gameKey("rpg_map", "MAP", LwjglGlfwKeycode.GLFW_KEY_M, 65f, 9f, 44, 34),
        gameKey("rpg_bag", "BAG", LwjglGlfwKeycode.GLFW_KEY_B, 71.5f, 9f, 44, 34),
        CustomControlButton(
            id = "joy_move", name = "JOYSTICK", isJoystick = true,
            xPercent = 14.5f, yPercent = 71f, widthDp = 116, heightDp = 116,
            opacity = 0.88f, cornerRadiusDp = 58,
            showMode = ControlShowMode.GAME
        ),
        gameKey("rpg_sprint", "SPRINT", LwjglGlfwKeycode.GLFW_KEY_LEFT_CONTROL, 14f, 43f, 52, 40, toggle = true),
        gameKey("rpg_zoom", "C", LwjglGlfwKeycode.GLFW_KEY_C, 26f, 43f, 44, 40),
        CustomControlButton(
            id = "key_sneak", name = "SNEAK", icon = "sneak",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT, isToggle = true,
            xPercent = 28.5f, yPercent = 83f, widthDp = 50, heightDp = 50,
            opacity = 0.9f, cornerRadiusDp = 25,
            showMode = ControlShowMode.GAME
        ),
        gameKey("rpg_skill_r", "R", LwjglGlfwKeycode.GLFW_KEY_R, 73f, 45f, 46, 40),
        gameKey("rpg_skill_f", "F", LwjglGlfwKeycode.GLFW_KEY_F, 73f, 59f, 46, 40),
        gameKey("rpg_skill_v", "V", LwjglGlfwKeycode.GLFW_KEY_V, 83f, 42f, 46, 40),
        CustomControlButton(
            id = "mouse_attack", name = "ATTACK", icon = "attack",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT,
            xPercent = 84f, yPercent = 62f, widthDp = 70, heightDp = 70,
            opacity = 0.9f, cornerRadiusDp = 35,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_use", name = "USE", icon = "use",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT,
            xPercent = 75.5f, yPercent = 84f, widthDp = 58, heightDp = 58,
            opacity = 0.9f, cornerRadiusDp = 29,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_jump", name = "JUMP", icon = "jump",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_SPACE,
            xPercent = 92f, yPercent = 80f, widthDp = 66, heightDp = 66,
            opacity = 0.9f, cornerRadiusDp = 33,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "widget_scroll", name = "HOTBAR", isScroll = true,
            xPercent = 96.5f, yPercent = 36f, widthDp = 40, heightDp = 92,
            opacity = 0.9f, cornerRadiusDp = 14,
            showMode = ControlShowMode.GAME
        )
    )

    private fun skyblockUtilityButtons(): List<CustomControlButton> = commonTopBar() + listOf(
        gameKey("sky_f3", "F3", LwjglGlfwKeycode.GLFW_KEY_F3, 65f, 9f, 42, 34),
        gameKey("sky_tab", "TAB", LwjglGlfwKeycode.GLFW_KEY_TAB, 71.5f, 9f, 44, 34),
        CustomControlButton(
            id = "joy_move", name = "JOYSTICK", isJoystick = true,
            xPercent = 15f, yPercent = 71f, widthDp = 116, heightDp = 116,
            opacity = 0.88f, cornerRadiusDp = 58,
            showMode = ControlShowMode.GAME
        ),
        gameKey("sky_sprint", "SPRINT", LwjglGlfwKeycode.GLFW_KEY_LEFT_CONTROL, 15f, 44f, 52, 40, toggle = true),
        gameKey("sky_drop", "Q", LwjglGlfwKeycode.GLFW_KEY_Q, 28.5f, 64f, 46, 40),
        CustomControlButton(
            id = "key_sneak", name = "SNEAK", icon = "sneak",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_LEFT_SHIFT, isToggle = true,
            xPercent = 28.5f, yPercent = 83f, widthDp = 52, heightDp = 52,
            opacity = 0.9f, cornerRadiusDp = 26,
            showMode = ControlShowMode.GAME
        ),
        gameKey("sky_swap", "F", LwjglGlfwKeycode.GLFW_KEY_F, 73.5f, 64f, 46, 40),
        CustomControlButton(
            id = "mouse_attack", name = "ATTACK", icon = "attack",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_LEFT,
            xPercent = 84f, yPercent = 62f, widthDp = 72, heightDp = 72,
            opacity = 0.9f, cornerRadiusDp = 36,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "mouse_use", name = "USE", icon = "use",
            isMouseButton = true, mouseButton = LwjglGlfwKeycode.GLFW_MOUSE_BUTTON_RIGHT,
            xPercent = 75.5f, yPercent = 84f, widthDp = 60, heightDp = 60,
            opacity = 0.9f, cornerRadiusDp = 30,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "key_jump", name = "JUMP", icon = "jump",
            keyCode = LwjglGlfwKeycode.GLFW_KEY_SPACE,
            xPercent = 92f, yPercent = 80f, widthDp = 68, heightDp = 68,
            opacity = 0.9f, cornerRadiusDp = 34,
            showMode = ControlShowMode.GAME
        ),
        CustomControlButton(
            id = "widget_scroll", name = "HOTBAR", isScroll = true,
            xPercent = 96.5f, yPercent = 36f, widthDp = 40, heightDp = 92,
            opacity = 0.9f, cornerRadiusDp = 14,
            showMode = ControlShowMode.GAME
        )
    )
}

enum class SnapGuideAxis { VERTICAL, HORIZONTAL }

enum class SnapGuideKind {
    SCREEN_CENTER,
    RULE_OF_THIRDS,
    BUTTON_CENTER,
    GRID
}

data class SnapGuideLine(
    val axis: SnapGuideAxis,
    val positionPercent: Float,
    val kind: SnapGuideKind
)

data class SnapPositionResult(
    val xPercent: Float,
    val yPercent: Float,
    val guides: List<SnapGuideLine>,
    val snappedToCenter: Boolean,
    val snappedToButton: Boolean
)

data class SnapSizeResult(
    val widthDp: Int,
    val heightDp: Int,
    val matchedWidth: Boolean,
    val matchedHeight: Boolean
)

/**
 * Shared snap-to-grid and smart alignment guideline engine used by both
 * TouchControlConfigScreen and CustomGuiEditorScreen.
 */
object TouchGridSnapEngine {
    val GRID_STEPS: List<Float> = listOf(0f, 2.5f, 4f, 5f, 10f)
    private const val MAGNETIC_THRESHOLD_PERCENT = 1.65f
    private const val THIRD_A = 33.333f
    private const val THIRD_B = 66.667f

    fun clampCenterPercent(rawPercent: Float, minPercent: Float, maxPercent: Float): Float =
        if (minPercent > maxPercent) (minPercent + maxPercent) / 2f
        else rawPercent.coerceIn(minPercent, maxPercent)

    fun snapPosition(
        rawXPercent: Float,
        rawYPercent: Float,
        movingButtonId: String,
        allButtons: List<CustomControlButton>,
        gridStepPercent: Float,
        smartGuidesEnabled: Boolean,
        minXPercent: Float = 2f,
        maxXPercent: Float = 98f,
        minYPercent: Float = 4f,
        maxYPercent: Float = 96f
    ): SnapPositionResult {
        val guides = mutableListOf<SnapGuideLine>()
        var targetX = rawXPercent
        var targetY = rawYPercent
        var snappedCenter = false
        var snappedButton = false

        var bestDx = MAGNETIC_THRESHOLD_PERCENT
        var bestDy = MAGNETIC_THRESHOLD_PERCENT
        var chosenXGuide: SnapGuideLine? = null
        var chosenYGuide: SnapGuideLine? = null

        if (smartGuidesEnabled) {
            // 1. Screen center & rule-of-thirds guides
            val xRefs = listOf(
                50f to SnapGuideKind.SCREEN_CENTER,
                THIRD_A to SnapGuideKind.RULE_OF_THIRDS,
                THIRD_B to SnapGuideKind.RULE_OF_THIRDS
            )
            val yRefs = xRefs

            xRefs.forEach { (pos, kind) ->
                val d = abs(rawXPercent - pos)
                if (d < bestDx) {
                    bestDx = d
                    targetX = pos
                    chosenXGuide = SnapGuideLine(SnapGuideAxis.VERTICAL, pos, kind)
                }
            }
            yRefs.forEach { (pos, kind) ->
                val d = abs(rawYPercent - pos)
                if (d < bestDy) {
                    bestDy = d
                    targetY = pos
                    chosenYGuide = SnapGuideLine(SnapGuideAxis.HORIZONTAL, pos, kind)
                }
            }

            // 2. Align against other buttons' centers
            allButtons.forEach { other ->
                if (other.id == movingButtonId) return@forEach
                val dx = abs(rawXPercent - other.xPercent)
                if (dx < bestDx) {
                    bestDx = dx
                    targetX = other.xPercent
                    chosenXGuide = SnapGuideLine(
                        SnapGuideAxis.VERTICAL,
                        other.xPercent,
                        SnapGuideKind.BUTTON_CENTER
                    )
                }
                val dy = abs(rawYPercent - other.yPercent)
                if (dy < bestDy) {
                    bestDy = dy
                    targetY = other.yPercent
                    chosenYGuide = SnapGuideLine(
                        SnapGuideAxis.HORIZONTAL,
                        other.yPercent,
                        SnapGuideKind.BUTTON_CENTER
                    )
                }
            }
        }

        // 3. Fallback to grid step when no higher-priority magnetic guide locked (via Rust core)
        if (chosenXGuide == null && gridStepPercent > 0f) {
            targetX = com.aistudio.novacraft.launcher.core.utils.RustMemoryBridge.snapGridMilli(
                rawMilli = (rawXPercent * 1000f).roundToInt(),
                stepMilli = (gridStepPercent * 1000f).roundToInt(),
                minMilli = (minXPercent * 1000f).roundToInt(),
                maxMilli = (maxXPercent * 1000f).roundToInt()
            ) / 1000f
            guides += SnapGuideLine(SnapGuideAxis.VERTICAL, targetX, SnapGuideKind.GRID)
        } else if (chosenXGuide != null) {
            guides += chosenXGuide!!
            if (chosenXGuide!!.kind == SnapGuideKind.SCREEN_CENTER) snappedCenter = true
            if (chosenXGuide!!.kind == SnapGuideKind.BUTTON_CENTER) snappedButton = true
        }

        if (chosenYGuide == null && gridStepPercent > 0f) {
            targetY = com.aistudio.novacraft.launcher.core.utils.RustMemoryBridge.snapGridMilli(
                rawMilli = (rawYPercent * 1000f).roundToInt(),
                stepMilli = (gridStepPercent * 1000f).roundToInt(),
                minMilli = (minYPercent * 1000f).roundToInt(),
                maxMilli = (maxYPercent * 1000f).roundToInt()
            ) / 1000f
            guides += SnapGuideLine(SnapGuideAxis.HORIZONTAL, targetY, SnapGuideKind.GRID)
        } else if (chosenYGuide != null) {
            guides += chosenYGuide!!
            if (chosenYGuide!!.kind == SnapGuideKind.SCREEN_CENTER) snappedCenter = true
            if (chosenYGuide!!.kind == SnapGuideKind.BUTTON_CENTER) snappedButton = true
        }

        return SnapPositionResult(
            xPercent = clampCenterPercent(targetX, minXPercent, maxXPercent),
            yPercent = clampCenterPercent(targetY, minYPercent, maxYPercent),
            guides = guides,
            snappedToCenter = snappedCenter,
            snappedToButton = snappedButton
        )
    }

    fun snapSize(
        rawWidthDp: Float,
        rawHeightDp: Float,
        resizingButtonId: String,
        isJoystick: Boolean,
        allButtons: List<CustomControlButton>,
        snapEnabled: Boolean,
        smartGuidesEnabled: Boolean,
        minDp: Int = 26,
        maxDp: Int = 156
    ): SnapSizeResult {
        var targetW = rawWidthDp.roundToInt().coerceIn(minDp, maxDp)
        var targetH = if (isJoystick) targetW else rawHeightDp.roundToInt().coerceIn(minDp, maxDp)
        var matchedW = false
        var matchedH = false

        if (smartGuidesEnabled) {
            allButtons.forEach { other ->
                if (other.id == resizingButtonId) return@forEach
                if (other.isJoystick != isJoystick) return@forEach
                if (!matchedW && abs(targetW - other.widthDp) <= 3) {
                    targetW = other.widthDp
                    matchedW = true
                }
                if (!isJoystick && !matchedH && abs(targetH - other.heightDp) <= 3) {
                    targetH = other.heightDp
                    matchedH = true
                }
            }
        }

        if (snapEnabled) {
            if (!matchedW) {
                targetW = com.aistudio.novacraft.launcher.core.utils.RustMemoryBridge.snapSizeDp(
                    rawDp = targetW,
                    stepDp = 4,
                    minDp = minDp,
                    maxDp = maxDp
                )
            }
            if (!matchedH) {
                targetH = if (isJoystick) targetW else {
                    com.aistudio.novacraft.launcher.core.utils.RustMemoryBridge.snapSizeDp(
                        rawDp = targetH,
                        stepDp = 4,
                        minDp = minDp,
                        maxDp = maxDp
                    )
                }
            }
        }

        return SnapSizeResult(
            widthDp = targetW,
            heightDp = targetH,
            matchedWidth = matchedW,
            matchedHeight = if (isJoystick) matchedW else matchedH
        )
    }
}

package com.aistudio.novacraft.launcher.core.game.input

import android.content.Context
import android.os.SystemClock
import android.text.InputType
import android.util.AttributeSet
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.SoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.aistudio.novacraft.launcher.R
import com.movtery.inputmap.keycodes.LwjglGlfwKeycode
import com.movtery.zalithlauncher.bridge.LoggerBridge
import org.lwjgl.glfw.CallbackBridge

/**
 * NovaCraft unified in-game keyboard & typing preview input core:
 * - TypingMirror & TypingPreviewBar
 * - TouchCharInput & HidableInputLayout
 */

@Stable
class TypingMirror {
    private val buf = StringBuilder()

    var shown by mutableStateOf("")
        private set

    fun append(c: Char) {
        if (c < ' ') return
        buf.append(c)
        if (buf.length > MAX_KEEP) buf.delete(0, buf.length - MAX_KEEP)
        publish()
    }

    fun backspace() {
        if (buf.isEmpty()) return
        buf.setLength(buf.length - 1)
        publish()
    }

    fun clear() {
        if (buf.isEmpty()) return
        buf.setLength(0)
        publish()
    }

    private fun publish() {
        val len = buf.length
        shown = if (len <= SHOW_CHARS) {
            buf.toString()
        } else {
            var from = len - SHOW_CHARS
            if (Character.isLowSurrogate(buf[from])) from++
            "…" + buf.substring(from)
        }
    }

    private companion object {
        const val MAX_KEEP = 1024
        const val SHOW_CHARS = 80
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TypingPreviewBar(mirror: TypingMirror) {
    if (!WindowInsets.isImeVisible) return
    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .padding(horizontal = 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        val typed = mirror.shown
        val hintText = stringResource(R.string.typing_preview_hint)
        val shape = RoundedCornerShape(14.dp)
        Row(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(Color(0xF20D1524), shape)
                .border(1.dp, Color(0x54BAE6FD), shape)
                .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0x3322D3EE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Keyboard,
                    contentDescription = null,
                    tint = Color(0xFF67E8F9),
                    modifier = Modifier.size(14.dp)
                )
            }
            androidx.compose.material3.Text(
                text = if (typed.isEmpty()) hintText else typed,
                color = if (typed.isEmpty()) Color(0xFF94A3B8) else Color(0xFFF8FAFC),
                fontSize = 13.sp,
                fontWeight = if (typed.isEmpty()) FontWeight.Normal else FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (typed.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f), CircleShape)
                        .clickable(role = Role.Button) { mirror.clear() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.typing_preview_clear),
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

private fun noteKeyboard(message: String) {
    try {
        LoggerBridge.append("▷ [Keyboard] $message")
    } catch (_: Throwable) {
    }
}

class TouchCharInput @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = android.R.attr.editTextStyle
) : EditText(context, attrs, defStyleAttr) {

    interface InputListener {
        fun onSend(char: Char)
        fun onBackspace()
        fun onEnter()
    }

    companion object {
        const val TEXT_FILLER = "                              "
        private var sActiveInput: TouchCharInput? = null

        @JvmStatic
        fun disableActiveInput() {
            sActiveInput?.disableKeyboard()
        }

        @JvmStatic
        fun isActive(): Boolean = sActiveInput != null

        @Volatile
        private var sLastEndedAt = -1_000_000L

        @JvmStatic
        fun recentlyActive(windowMs: Long): Boolean =
            sActiveInput != null || SystemClock.uptimeMillis() - sLastEndedAt < windowMs
    }

    private var mIsDoingInternalChanges = false
    private var mListener: InputListener? = null

    init {
        setup()
    }

    private fun setup() {
        setOnEditorActionListener { _, _, _ ->
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.hideSoftInputFromWindow(windowToken, 0)
            mListener?.onEnter()
            clear()
            false
        }
        clear()
        disableKeyboard()
    }

    fun enableKeyboard() {
        try {
            enable()
            sActiveInput = this
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            imm?.showSoftInput(this, InputMethodManager.SHOW_IMPLICIT)
            clear()
        } catch (_: Throwable) {
        }
    }

    fun disableKeyboard() {
        try {
            val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
            windowToken?.let { token -> imm?.hideSoftInputFromWindow(token, 0) }
            clearFocus()
            visibility = GONE
            isEnabled = false
        } catch (_: Throwable) {
        } finally {
            if (sActiveInput === this) {
                sActiveInput = null
                sLastEndedAt = SystemClock.uptimeMillis()
            }
        }
    }

    fun clear() {
        mIsDoingInternalChanges = true
        setText(TEXT_FILLER)
        setSelection(TEXT_FILLER.length)
        mIsDoingInternalChanges = false
    }

    private fun enable() {
        isEnabled = true
        isFocusable = true
        isFocusableInTouchMode = true
        visibility = VISIBLE
        requestFocus()
    }

    fun setListener(listener: InputListener) {
        mListener = listener
    }

    override fun onKeyPreIme(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            disableKeyboard()
        }
        return super.onKeyPreIme(keyCode, event)
    }

    override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
        super.onWindowFocusChanged(hasWindowFocus)
        if (!hasWindowFocus) {
            if (sActiveInput === this) {
                noteKeyboard("Sesi ketik layar ditutup: jendela game kehilangan fokus")
            }
            disableKeyboard()
        }
    }

    override fun onTextChanged(text: CharSequence, start: Int, lengthBefore: Int, lengthAfter: Int) {
        super.onTextChanged(text, start, lengthBefore, lengthAfter)
        if (mIsDoingInternalChanges) return

        mListener?.let { listener ->
            for (i in 0 until lengthBefore) {
                listener.onBackspace()
            }
            var count = 0
            var i = start
            while (count < lengthAfter && i < text.length) {
                listener.onSend(text[i])
                count++
                i++
            }
        }

        if (text.isEmpty()) {
            clear()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HidableInputLayout(
    onClose: () -> Unit,
    mirror: TypingMirror = remember { TypingMirror() },
    keyboardController: SoftwareKeyboardController? = LocalSoftwareKeyboardController.current
) {
    var view by remember { mutableStateOf<TouchCharInput?>(null) }
    val localView = LocalView.current

    AndroidView(
        modifier = Modifier
            .alpha(0f)
            .size(1.dp),
        factory = { context ->
            TouchCharInput(context).apply {
                id = View.generateViewId()

                imeOptions = EditorInfo.IME_FLAG_NO_FULLSCREEN or
                    EditorInfo.IME_FLAG_NO_EXTRACT_UI or
                    EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING or
                    EditorInfo.IME_ACTION_DONE

                inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD or
                    InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS

                setEms(10)
                isFocusableInTouchMode = true
            }.also { view0 ->
                view = view0.also {
                    it.setListener(
                        object : TouchCharInput.InputListener {
                            override fun onSend(char: Char) {
                                CallbackBridge.sendChar(char, 0)
                                mirror.append(char)
                            }

                            override fun onBackspace() {
                                mirror.backspace()
                                CallbackBridge.sendKeycode(
                                    LwjglGlfwKeycode.GLFW_KEY_BACKSPACE,
                                    '\u0008',
                                    0,
                                    0,
                                    true
                                )
                                CallbackBridge.sendKeycode(
                                    LwjglGlfwKeycode.GLFW_KEY_BACKSPACE,
                                    '\u0008',
                                    0,
                                    0,
                                    false
                                )
                            }

                            override fun onEnter() {
                                mirror.clear()
                                CallbackBridge.sendKeyPress(LwjglGlfwKeycode.GLFW_KEY_ENTER)
                                onClose()
                            }
                        }
                    )
                }
            }
        }
    )

    LaunchedEffect(view) {
        view?.enableKeyboard()
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                mirror.clear()
                view?.disableKeyboard()
                keyboardController?.hide()
                view = null
                localView.requestFocus()
            } catch (_: Throwable) {
            }
        }
    }

    val imeVisible = WindowInsets.isImeVisible
    var lastImeVisible by remember { mutableStateOf(imeVisible) }

    LaunchedEffect(imeVisible) {
        if (lastImeVisible && !imeVisible) {
            noteKeyboard("Sesi ketik layar ditutup: keyboard tidak terlihat lagi")
            onClose()
        }
        lastImeVisible = imeVisible
    }
}

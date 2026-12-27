package com.enzo.liquidglass

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class LiquidKeyboardService : InputMethodService() {
    private var shifted = false
    private var symbols = false
    private var outerContainer: FrameLayout? = null
    private var glassPanel: LinearLayout? = null
    private var rowsContainer: LinearLayout? = null
    private var themeChip: TextView? = null
    private var shiftButton: Button? = null
    private val letterButtons = mutableListOf<Pair<String, Button>>()
    private var currentPalette: GlassPalette = GlassPreferences.paletteFor(GlassThemeId.OBSIDIAN)
    private var currentImeAction: Int = EditorInfo.IME_ACTION_NONE
    private val springInterpolator = OvershootInterpolator(1.8f)

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        shifted = false
        currentImeAction = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        currentPalette = GlassPreferences.loadPalette(this)
        applyWindowTransparencyAndBlur()
        renderKeyboard()
    }

    override fun onCreateInputView(): View {
        currentPalette = GlassPreferences.loadPalette(this)
        applyWindowTransparencyAndBlur()

        val outer = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(8), dp(6), dp(8), dp(10))
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(7), dp(8), dp(7), dp(10))
        }

        val rows = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        outer.addView(
            panel,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )

        ViewCompat.setOnApplyWindowInsetsListener(outer) { view, insets ->
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.setPadding(dp(8), dp(6), dp(8), dp(10) + navBottom)
            insets
        }

        outerContainer = outer
        glassPanel = panel
        rowsContainer = rows
        renderKeyboard()
        return outer
    }

    private fun applyWindowTransparencyAndBlur() {
        val imeWindow = window?.window ?: return
        try {
            imeWindow.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val blurPx = when (GlassPreferences.getClarity(this)) {
                    GlassClarity.SOFT -> dp(32)
                    GlassClarity.BALANCED -> dp(24)
                    GlassClarity.CRYSTAL -> dp(16)
                }
                imeWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                imeWindow.setBackgroundBlurRadius(blurPx)
                imeWindow.attributes = imeWindow.attributes.apply {
                    blurBehindRadius = blurPx
                }
            }
        } catch (_: Exception) {
            // O blur em janelas IME depende do suporte do Android e do fabricante (ex.: One UI).
        }
    }

    private fun renderKeyboard() {
        val panel = glassPanel ?: return
        val rows = rowsContainer ?: return
        val palette = currentPalette

        panel.removeAllViews()
        panel.background = GlassDrawables.glassPanel(this, palette, radiusDp = 26f)

        panel.addView(buildTopBar(palette))

        rows.removeAllViews()
        letterButtons.clear()
        shiftButton = null

        val keyRows = if (symbols) {
            listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
                listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/"),
                listOf("=", "_", "!", "?", "'", "\"", ";", ":", "⌫"),
                listOf("ABC", ",", "🌐", "espaço", ".", "↵")
            )
        } else {
            listOf(
                listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
                listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
                listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫"),
                listOf("?123", ",", "🌐", "espaço", ".", "↵")
            )
        }

        keyRows.forEachIndexed { index, rowKeys ->
            val indentHomeRow = !symbols && index == 1
            addRow(rows, rowKeys, palette, indentHomeRow)
        }

        panel.addView(
            rows,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun buildTopBar(palette: GlassPalette): View {
        val bar = FrameLayout(this).apply {
            setPadding(dp(8), dp(2), dp(8), dp(8))
        }

        val langBadge = TextView(this).apply {
            text = "PT-BR"
            textSize = 10f
            letterSpacing = 0.08f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.textSecondary)
            gravity = Gravity.CENTER_VERTICAL
        }
        bar.addView(
            langBadge,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.START or Gravity.CENTER_VERTICAL
            )
        )

        val handle = View(this).apply {
            background = GlassDrawables.handleBar(this@LiquidKeyboardService, palette.handleColor)
        }
        bar.addView(
            handle,
            FrameLayout.LayoutParams(dp(40), dp(4), Gravity.CENTER)
        )

        val chip = TextView(this).apply {
            text = palette.id.displayName
            textSize = 10.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.textPrimary)
            setPadding(dp(10), dp(3), dp(10), dp(3))
            background = GlassDrawables.glassPill(this@LiquidKeyboardService, palette, selected = false)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                val nextTheme = GlassPreferences.getThemeId(this@LiquidKeyboardService).next()
                GlassPreferences.setThemeId(this@LiquidKeyboardService, nextTheme)
                currentPalette = GlassPreferences.loadPalette(this@LiquidKeyboardService)
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                applyWindowTransparencyAndBlur()
                renderKeyboard()
            }
        }
        themeChip = chip
        bar.addView(
            chip,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.END or Gravity.CENTER_VERTICAL
            )
        )

        return bar
    }

    private fun addRow(
        container: LinearLayout,
        keys: List<String>,
        palette: GlassPalette,
        indentSides: Boolean
    ) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            if (indentSides) {
                setPadding(dp(14), 0, dp(14), 0)
            }
        }
        val rowParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(50)
        ).apply {
            bottomMargin = dp(5)
        }
        container.addView(row, rowParams)

        keys.forEach { key ->
            val isSpace = key == "espaço"
            val isShift = key == "⇧"
            val isEnter = key == "↵"
            val isSpecial = key in SPECIAL_KEYS
            val isAccent = isEnter || (isShift && shifted)
            val isLetter = key.length == 1 && key[0].isLetter()

            val button = Button(this).apply {
                text = keyLabel(key)
                textSize = when {
                    isSpace -> 11.5f
                    isEnter -> 16f
                    isSpecial -> 13.5f
                    else -> 18f
                }
                isAllCaps = false
                typeface = if (isSpecial && !isSpace) {
                    Typeface.create("sans-serif-medium", Typeface.NORMAL)
                } else {
                    Typeface.create("sans-serif", Typeface.NORMAL)
                }
                setTextColor(
                    when {
                        isAccent -> palette.textOnAccent
                        isSpace -> palette.textSecondary
                        else -> palette.textPrimary
                    }
                )
                stateListAnimator = null
                minWidth = 0
                minimumWidth = 0
                minHeight = 0
                minimumHeight = 0
                setPadding(dp(1), 0, dp(1), dp(1))
                background = GlassDrawables.glassKey(
                    context = this@LiquidKeyboardService,
                    palette = palette,
                    special = isSpecial && !isSpace,
                    accent = isAccent,
                    radiusDp = if (isSpace) 14f else 13f
                )
                attachLiquidTouch(this, key)
            }

            if (isLetter) {
                letterButtons.add(key to button)
            }
            if (isShift) {
                shiftButton = button
            }

            val weight = when (key) {
                "espaço" -> 3.4f
                "⇧", "⌫", "↵" -> 1.48f
                "?123", "ABC" -> 1.42f
                "🌐" -> 1.12f
                ",", "." -> 0.96f
                else -> 1f
            }
            row.addView(
                button,
                LinearLayout.LayoutParams(0, dp(47), weight).apply {
                    setMargins(dp(2), 0, dp(2), 0)
                }
            )
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachLiquidTouch(view: View, key: String) {
        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.isPressed = true
                    v.animate()
                        .scaleX(0.93f)
                        .scaleY(0.93f)
                        .setDuration(65)
                        .start()
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    true
                }

                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(140)
                        .setInterpolator(springInterpolator)
                        .start()
                    val slack = dp(8).toFloat()
                    val inside = event.x >= -slack && event.x <= v.width + slack &&
                        event.y >= -slack && event.y <= v.height + slack
                    if (inside) {
                        handleKey(key)
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    v.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(110)
                        .start()
                    true
                }

                else -> false
            }
        }
    }

    private fun keyLabel(key: String): String = when (key) {
        "espaço" -> "Português"
        "↵" -> enterSymbol()
        else -> if (shifted && key.length == 1 && key[0].isLetter()) key.uppercase() else key
    }

    private fun enterSymbol(): String = when (currentImeAction) {
        EditorInfo.IME_ACTION_SEARCH -> "⌕"
        EditorInfo.IME_ACTION_NEXT -> "→"
        EditorInfo.IME_ACTION_DONE -> "✓"
        EditorInfo.IME_ACTION_SEND -> "➤"
        else -> "↵"
    }

    private fun updateShiftVisualState() {
        val palette = currentPalette
        letterButtons.forEach { (raw, btn) ->
            btn.text = if (shifted) raw.uppercase() else raw
        }
        shiftButton?.apply {
            setTextColor(if (shifted) palette.textOnAccent else palette.textPrimary)
            background = GlassDrawables.glassKey(
                context = this@LiquidKeyboardService,
                palette = palette,
                special = true,
                accent = shifted,
                radiusDp = 13f
            )
        }
    }

    private fun handleKey(key: String) {
        val ic: InputConnection = currentInputConnection ?: return
        when (key) {
            "⇧" -> {
                shifted = !shifted
                updateShiftVisualState()
            }

            "?123", "ABC" -> {
                symbols = !symbols
                shifted = false
                renderKeyboard()
            }

            "🌐" -> (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showInputMethodPicker()

            "⌫" -> ic.deleteSurroundingText(1, 0)

            "↵" -> {
                val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                if (action != null && action != EditorInfo.IME_ACTION_NONE &&
                    action != EditorInfo.IME_ACTION_UNSPECIFIED
                ) {
                    ic.performEditorAction(action)
                } else {
                    ic.commitText("\n", 1)
                }
            }

            "espaço" -> ic.commitText(" ", 1)

            else -> {
                val output = if (shifted && key.length == 1 && key[0].isLetter()) key.uppercase() else key
                ic.commitText(output, 1)
                if (shifted) {
                    shifted = false
                    updateShiftVisualState()
                }
            }
        }
    }

    companion object {
        private val SPECIAL_KEYS = setOf("⇧", "⌫", "↵", "?123", "ABC", "🌐")
    }
}

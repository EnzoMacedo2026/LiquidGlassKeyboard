package com.enzo.liquidglass

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.concurrent.Executors

private enum class KeyboardPanelMode {
    KEYS,
    AI,
    CLIPBOARD,
    EMOJI,
    TOOLS,
    TEXT_EDIT,
    NUMPAD
}

private enum class KeyPage {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2
}

private enum class ShiftState {
    OFF,
    ONCE,
    CAPS_LOCK
}

class LiquidKeyboardService : InputMethodService() {
    private var settings: KeyboardSettings = KeyboardSettings()
    private var palette: GlassPalette = GlassPreferences.paletteFor(GlassThemeId.SLATE)
    private var panelMode: KeyboardPanelMode = KeyboardPanelMode.KEYS
    private var keyPage: KeyPage = KeyPage.LETTERS
    private var shiftState: ShiftState = ShiftState.OFF
    private var lastShiftTapMs: Long = 0L
    private var lastSpaceTapMs: Long = 0L
    private var showSuggestionsBar: Boolean = false
    private var lastSuggestionWord: String = ""
    private var suggestionsDismissedForWord: String? = null
    private var selectionMode: Boolean = false
    private var selectedEmojiCategoryId: String = "recents"
    private var currentImeAction: Int = EditorInfo.IME_ACTION_NONE
    private var learnedWords: Set<String> = emptySet()

    // AI Panel state
    private var selectedAiAction: AiAction = AiAction.FIX_GRAMMAR
    private var aiSourceText: String = ""
    private var aiSourceWasSelection: Boolean = false
    private var aiResultText: String = ""
    private var aiStatusText: String = ""
    private var aiLoading: Boolean = false
    private var aiUndoSnapshot: Pair<String, String>? = null // (replacedText, insertedText)
    private var aiRequestToken: Int = 0
    private val aiExecutor = Executors.newSingleThreadExecutor()

    // Root views
    private var outerRoot: FrameLayout? = null
    private var glassShell: LinearLayout? = null
    private var topBarSlot: FrameLayout? = null
    private var contentSlot: FrameLayout? = null
    private var shiftIconView: ImageView? = null
    private var shiftKeyContainer: View? = null
    private val letterLabels = mutableListOf<Pair<String, TextView>>()

    // System services & handlers
    private val mainHandler = Handler(Looper.getMainLooper())
    private var clipboardManager: ClipboardManager? = null
    private var clipListener: ClipboardManager.OnPrimaryClipChangedListener? = null
    private var activePopup: PopupWindow? = null
    private var repeatDeleteRunnable: Runnable? = null
    private var repeatDeleteCount: Int = 0
    private var longPressRunnable: Runnable? = null
    private val springInterpolator = OvershootInterpolator(1.6f)
    private var touchSlop: Int = 24

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()
    private fun dpF(v: Float): Float = v * resources.displayMetrics.density

    override fun onCreate() {
        super.onCreate()
        touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        settings = GlassPreferences.loadSettings(this)
        palette = GlassPreferences.paletteFor(settings.themeId, settings.clarity)
        learnedWords = PortugueseEngine.loadLearnedWords(this)

        clipboardManager = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipListener = ClipboardManager.OnPrimaryClipChangedListener { captureCurrentClipboard() }
        try {
            clipboardManager?.addPrimaryClipChangedListener(clipListener)
        } catch (_: Exception) {
            // Safe guard for restricted clipboard environments.
        }
    }

    override fun onDestroy() {
        cancelAllPendingRunnables()
        dismissPopup()
        try {
            clipListener?.let { clipboardManager?.removePrimaryClipChangedListener(it) }
        } catch (_: Exception) {
        }
        aiExecutor.shutdownNow()
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        cancelAllPendingRunnables()
        dismissPopup()
        settings = GlassPreferences.loadSettings(this)
        palette = GlassPreferences.paletteFor(settings.themeId, settings.clarity)
        learnedWords = PortugueseEngine.loadLearnedWords(this)
        currentImeAction = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        panelMode = KeyboardPanelMode.KEYS
        keyPage = KeyPage.LETTERS
        selectionMode = false
        showSuggestionsBar = false

        shiftState = if (settings.autoCapEnabled && shouldAutoCap(info)) {
            ShiftState.ONCE
        } else {
            ShiftState.OFF
        }

        captureCurrentClipboard()
        applyWindowTransparencyAndBlur()
        renderCurrentState()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        cancelAllPendingRunnables()
        dismissPopup()
        super.onFinishInputView(finishingInput)
    }

    override fun onWindowHidden() {
        cancelAllPendingRunnables()
        dismissPopup()
        super.onWindowHidden()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (panelMode == KeyboardPanelMode.KEYS && keyPage == KeyPage.LETTERS) {
            val before = getTextBeforeCursorSafe(80)
            val word = PortugueseEngine.extractCurrentWord(before)
            if (word != suggestionsDismissedForWord) {
                suggestionsDismissedForWord = null
            }
            val dismissed = word.isNotEmpty() && word == suggestionsDismissedForWord
            val shouldShow = settings.suggestionsEnabled && word.isNotEmpty() && !dismissed
            if (shouldShow != showSuggestionsBar || (shouldShow && word != lastSuggestionWord)) {
                showSuggestionsBar = shouldShow
                lastSuggestionWord = word
                refreshTopBar()
            } else if (!shouldShow && word.isEmpty()) {
                lastSuggestionWord = ""
            }
            if (shiftState != ShiftState.CAPS_LOCK && settings.autoCapEnabled && word.isEmpty()) {
                val desired = if (PortugueseEngine.shouldAutoCapitalize(before)) ShiftState.ONCE else ShiftState.OFF
                if (desired != shiftState) {
                    shiftState = desired
                    updateShiftVisuals()
                }
            }
        }
    }

    override fun onCreateInputView(): View {
        settings = GlassPreferences.loadSettings(this)
        palette = GlassPreferences.paletteFor(settings.themeId, settings.clarity)
        applyWindowTransparencyAndBlur()

        val outer = FrameLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setPadding(dp(8), dp(6), dp(8), dp(10))
            clipChildren = false
            clipToPadding = false
        }

        val shell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(10), dp(12), dp(10), dp(12))
            clipChildren = false
            clipToPadding = false
        }

        val topBar = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }

        val content = FrameLayout(this).apply {
            clipChildren = false
            clipToPadding = false
        }

        shell.addView(
            topBar,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(10) }
        )
        shell.addView(
            content,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        )

        outer.addView(shell, buildShellLayoutParams())

        ViewCompat.setOnApplyWindowInsetsListener(outer) { view, insets ->
            val navBottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            view.setPadding(dp(8), dp(6), dp(8), dp(10) + navBottom)
            insets
        }

        outerRoot = outer
        glassShell = shell
        topBarSlot = topBar
        contentSlot = content
        renderCurrentState()
        return outer
    }

    private fun buildShellLayoutParams(): FrameLayout.LayoutParams {
        val screenWidth = resources.displayMetrics.widthPixels
        return when (settings.oneHandMode) {
            OneHandMode.OFF -> FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            )

            OneHandMode.LEFT -> FrameLayout.LayoutParams(
                (screenWidth * 0.82f).toInt(),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.START
            )

            OneHandMode.RIGHT -> FrameLayout.LayoutParams(
                (screenWidth * 0.82f).toInt(),
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.END
            )
        }
    }

    private fun applyWindowTransparencyAndBlur() {
        val imeWindow = window?.window ?: return
        try {
            imeWindow.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val blurPx = when (settings.clarity) {
                    GlassClarity.SOFT -> dp(36)
                    GlassClarity.BALANCED -> dp(28)
                    GlassClarity.CRYSTAL -> dp(18)
                }
                imeWindow.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
                imeWindow.setBackgroundBlurRadius(blurPx)
                imeWindow.attributes = imeWindow.attributes.apply {
                    blurBehindRadius = blurPx
                }
            }
        } catch (_: Exception) {
            // Blur support varies by device / One UI version.
        }
    }

    private fun renderCurrentState() {
        val outer = outerRoot ?: return
        val shell = glassShell ?: return
        val content = contentSlot ?: return

        // Update one-hand side anchor & switcher button
        while (outer.childCount > 1) {
            outer.removeViewAt(outer.childCount - 1)
        }
        shell.layoutParams = buildShellLayoutParams()
        if (settings.oneHandMode != OneHandMode.OFF) {
            outer.addView(buildOneHandSideStrip())
        }

        shell.background = GlassDrawables.glassPanel(this, palette, radiusDp = 32f)
        refreshTopBar()

        content.removeAllViews()
        letterLabels.clear()
        shiftIconView = null
        shiftKeyContainer = null

        val bodyView = when (panelMode) {
            KeyboardPanelMode.KEYS -> buildKeysPanel()
            KeyboardPanelMode.AI -> buildAiPanel()
            KeyboardPanelMode.CLIPBOARD -> buildClipboardPanel()
            KeyboardPanelMode.EMOJI -> buildEmojiPanel()
            KeyboardPanelMode.TOOLS -> buildToolsPanel()
            KeyboardPanelMode.TEXT_EDIT -> buildTextEditPanel()
            KeyboardPanelMode.NUMPAD -> buildNumpadPanel()
        }
        content.addView(
            bodyView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
    }

    private fun buildOneHandSideStrip(): View {
        val isLeft = settings.oneHandMode == OneHandMode.LEFT
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(8), dp(4), dp(8))
        }

        val flipBtn = createIconCircle(GlassIconType.BACK_ARROW, active = false, sizeDp = 36) {
            val next = if (isLeft) OneHandMode.RIGHT else OneHandMode.LEFT
            settings = settings.copy(oneHandMode = next)
            GlassPreferences.saveSettings(this, settings)
            renderCurrentState()
        }
        if (isLeft) flipBtn.rotation = 180f

        val expandBtn = createIconCircle(GlassIconType.CLOSE, active = false, sizeDp = 36) {
            settings = settings.copy(oneHandMode = OneHandMode.OFF)
            GlassPreferences.saveSettings(this, settings)
            renderCurrentState()
        }

        strip.addView(flipBtn, LinearLayout.LayoutParams(dp(38), dp(38)).apply { bottomMargin = dp(10) })
        strip.addView(expandBtn, LinearLayout.LayoutParams(dp(38), dp(38)))

        return FrameLayout(this).apply {
            addView(strip, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
            layoutParams = FrameLayout.LayoutParams(
                dp(48),
                dp(160),
                Gravity.CENTER_VERTICAL or if (isLeft) Gravity.END else Gravity.START
            )
        }
    }

    private fun refreshTopBar() {
        val topBar = topBarSlot ?: return
        topBar.removeAllViews()

        if (panelMode == KeyboardPanelMode.KEYS && showSuggestionsBar && settings.suggestionsEnabled) {
            topBar.addView(buildSuggestionsBar())
        } else {
            topBar.addView(buildIridescentPillBar())
        }
    }

    /**
     * Signature centered iridescent capsule bar with 5 dark circular vector icons:
     * AI Sparkle | Clipboard | Emoji Sticker | Settings Gears | More Vertical
     */
    private fun buildIridescentPillBar(): View {
        val wrapper = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            )
            clipChildren = false
            clipToPadding = false
        }

        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(5), dp(8), dp(5))
            background = GlassDrawables.iridescentPillBar(this@LiquidKeyboardService, palette)
        }

        val items = listOf(
            Triple(GlassIconType.AI_SPARKLE, panelMode == KeyboardPanelMode.AI) { openAiPanel() },
            Triple(GlassIconType.CLIPBOARD, panelMode == KeyboardPanelMode.CLIPBOARD) { togglePanel(KeyboardPanelMode.CLIPBOARD) },
            Triple(GlassIconType.EMOJI_STICKER, panelMode == KeyboardPanelMode.EMOJI) { togglePanel(KeyboardPanelMode.EMOJI) },
            Triple(GlassIconType.SETTINGS_GEARS, false) { openSettingsActivity() },
            Triple(GlassIconType.MORE_VERTICAL, panelMode == KeyboardPanelMode.TOOLS) { togglePanel(KeyboardPanelMode.TOOLS) }
        )

        items.forEachIndexed { idx, (icon, active, action) ->
            val circle = createIconCircle(icon, active = active, sizeDp = 34, onClick = action)
            pill.addView(
                circle,
                LinearLayout.LayoutParams(dp(34), dp(34)).apply {
                    marginEnd = if (idx < items.lastIndex) dp(7) else 0
                }
            )
        }

        wrapper.addView(
            pill,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                dp(46),
                Gravity.CENTER
            )
        )
        return wrapper
    }

    private fun buildSuggestionsBar(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(3), dp(4), dp(3))
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                dp(48)
            )
        }

        val backToPill = createIconCircle(GlassIconType.BACK_ARROW, active = false, sizeDp = 34) {
            suggestionsDismissedForWord = lastSuggestionWord.takeIf { it.isNotEmpty() }
            showSuggestionsBar = false
            refreshTopBar()
        }
        row.addView(backToPill, LinearLayout.LayoutParams(dp(34), dp(34)).apply { marginEnd = dp(6) })

        val before = getTextBeforeCursorSafe(80)
        val currentWord = PortugueseEngine.extractCurrentWord(before)
        val list = PortugueseEngine.suggestions(currentWord, before, learnedWords, limit = 3)

        val chipsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = GlassDrawables.iridescentPillBar(this@LiquidKeyboardService, palette)
            setPadding(dp(6), dp(4), dp(6), dp(4))
        }

        if (list.isEmpty()) {
            val emptyHint = TextView(this).apply {
                text = currentWord
                textSize = 13f
                setTextColor(palette.textSecondary)
                gravity = Gravity.CENTER
            }
            chipsRow.addView(emptyHint, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f))
        } else {
            list.forEachIndexed { idx, suggestion ->
                val chip = TextView(this).apply {
                    text = suggestion
                    textSize = 13.5f
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                    gravity = Gravity.CENTER
                    typeface = Typeface.create(
                        if (idx == 0) "sans-serif-medium" else "sans-serif",
                        Typeface.NORMAL
                    )
                    setTextColor(palette.textPrimary)
                    setPadding(dp(8), dp(4), dp(8), dp(4))
                    setOnClickListener {
                        performKeyFeedback(it)
                        commitSuggestion(currentWord, suggestion)
                    }
                }
                chipsRow.addView(
                    chip,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
                )
                if (idx < list.lastIndex) {
                    val divider = View(this).apply {
                        setBackgroundColor(palette.keyBorder)
                    }
                    chipsRow.addView(divider, LinearLayout.LayoutParams(dp(1), dp(18)))
                }
            }
        }

        row.addView(
            chipsRow,
            LinearLayout.LayoutParams(0, dp(40), 1f).apply { marginEnd = dp(6) }
        )

        val aiShortcut = createIconCircle(GlassIconType.AI_SPARKLE, active = false, sizeDp = 34) {
            openAiPanel()
        }
        row.addView(aiShortcut, LinearLayout.LayoutParams(dp(34), dp(34)))
        return row
    }

    private fun createIconCircle(
        icon: GlassIconType,
        active: Boolean,
        sizeDp: Int,
        onClick: () -> Unit
    ): View {
        val frame = FrameLayout(this).apply {
            background = GlassDrawables.pillCircleButton(this@LiquidKeyboardService, palette, active = active)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                performKeyFeedback(it)
                onClick()
            }
        }
        val iv = ImageView(this).apply {
            val iconColor = if (active) palette.textOnAccent else palette.pillIconColor
            setImageDrawable(GlassIconDrawable(icon, iconColor))
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val iconSize = dp((sizeDp * 0.56f).toInt())
        frame.addView(iv, FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER))
        return frame
    }

    private fun buildKeysPanel(): View {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            clipChildren = false
            clipToPadding = false
        }

        val keyHeight = settings.heightPreset.keyHeightDp
        val rows: List<List<String>> = when (keyPage) {
            KeyPage.LETTERS -> buildList {
                if (settings.showNumberRow) {
                    add(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"))
                }
                add(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"))
                add(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"))
                add(listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫"))
                add(listOf("!#1", ",", "espaço", ".", "↵"))
            }

            KeyPage.SYMBOLS_1 -> listOf(
                listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
                listOf("@", "#", "$", "%", "&", "-", "+", "(", ")", "/"),
                listOf("1/2", "*", "\"", "'", ":", ";", "!", "?", "⌫"),
                listOf("ABC", ",", "espaço", ".", "↵")
            )

            KeyPage.SYMBOLS_2 -> listOf(
                listOf("~", "`", "|", "•", "√", "π", "÷", "×", "¶", "∆"),
                listOf("£", "¢", "€", "¥", "^", "°", "=", "{", "}", "\\"),
                listOf("2/2", "©", "®", "™", "✓", "[", "]", "-", "⌫"),
                listOf("ABC", "<", "espaço", ">", "↵")
            )
        }

        rows.forEachIndexed { idx, keys ->
            val isNumberRow = keyPage == KeyPage.LETTERS && settings.showNumberRow && idx == 0
            val isHomeRow = (keyPage == KeyPage.LETTERS && ((!settings.showNumberRow && idx == 1) || (settings.showNumberRow && idx == 2)))
            val rowHeightDp = if (isNumberRow) (keyHeight - 9).coerceAtLeast(34) else keyHeight
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                if (isHomeRow) {
                    setPadding(dp(12), 0, dp(12), 0)
                }
                clipChildren = false
                clipToPadding = false
            }

            keys.forEach { key ->
                val weight = when (key) {
                    "espaço" -> 4.2f
                    "!#1", "ABC", "↵" -> 1.48f
                    "⇧", "⌫", "1/2", "2/2" -> 1.42f
                    ",", ".", "<", ">" -> 1.02f
                    else -> 1f
                }
                val keyView = buildKeyView(key, isNumberRow)
                row.addView(
                    keyView,
                    LinearLayout.LayoutParams(0, dp(rowHeightDp), weight).apply {
                        setMargins(dp(2), 0, dp(2), 0)
                    }
                )
            }

            container.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(rowHeightDp + 2)
                ).apply {
                    bottomMargin = if (idx < rows.lastIndex) dp(5) else 0
                }
            )
        }

        return container
    }

    private fun buildKeyView(key: String, compact: Boolean): View {
        val isSpace = key == "espaço"
        val isShift = key == "⇧"
        val isBackspace = key == "⌫"
        val isEnter = key == "↵"
        val isSpecial = key in SPECIAL_KEYS
        val isLetter = key.length == 1 && key[0].isLetter()
        val isShiftActive = isShift && shiftState != ShiftState.OFF

        val container = FrameLayout(this).apply {
            background = GlassDrawables.glassKey(
                context = this@LiquidKeyboardService,
                palette = palette,
                special = isSpecial && !isSpace,
                accent = isShiftActive,
                radiusDp = if (compact) 9f else 11.5f
            )
            isClickable = true
            isFocusable = true
        }

        when {
            isShift -> {
                val iv = ImageView(this).apply {
                    setImageDrawable(GlassIconDrawable(currentShiftIcon(), if (isShiftActive) palette.textOnAccent else palette.textPrimary))
                }
                shiftIconView = iv
                shiftKeyContainer = container
                container.addView(iv, FrameLayout.LayoutParams(dp(21), dp(21), Gravity.CENTER))
            }

            isBackspace -> {
                val iv = ImageView(this).apply {
                    setImageDrawable(GlassIconDrawable(GlassIconType.BACKSPACE, palette.textPrimary))
                }
                container.addView(iv, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
            }

            isEnter -> {
                val iv = ImageView(this).apply {
                    setImageDrawable(GlassIconDrawable(enterIconType(), palette.textPrimary))
                }
                container.addView(iv, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER))
            }

            isSpace -> {
                val label = TextView(this).apply {
                    text = getString(R.string.space_label)
                    textSize = 13f
                    setTextColor(palette.textSecondary)
                    gravity = Gravity.CENTER
                    typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                }
                container.addView(label, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))
            }

            else -> {
                val tv = TextView(this).apply {
                    text = if (shiftState != ShiftState.OFF && isLetter) key.uppercase() else key
                    setTextSize(
                        TypedValue.COMPLEX_UNIT_SP,
                        when {
                            compact -> 15.5f
                            key == "!#1" || key == "ABC" -> 14f
                            key == "1/2" || key == "2/2" -> 12f
                            key == "," || key == "." -> 20f
                            else -> 20f
                        }
                    )
                    typeface = Typeface.create("sans-serif", Typeface.NORMAL)
                    setTextColor(palette.textPrimary)
                    gravity = Gravity.CENTER
                }
                if (isLetter) {
                    letterLabels.add(key to tv)
                }
                container.addView(tv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT, Gravity.CENTER))

                // Subtle Samsung-style number hint on top row when number row is hidden
                if (keyPage == KeyPage.LETTERS && !settings.showNumberRow) {
                    val hint = PortugueseEngine.subLabelFor(key, showNumberHints = true)
                    if (hint != null) {
                        val hintTv = TextView(this).apply {
                            text = hint
                            textSize = 9f
                            setTextColor(palette.textHint)
                            setPadding(0, dp(3), dp(5), 0)
                        }
                        container.addView(
                            hintTv,
                            FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.WRAP_CONTENT,
                                FrameLayout.LayoutParams.WRAP_CONTENT,
                                Gravity.TOP or Gravity.END
                            )
                        )
                    }
                }
            }
        }

        attachKeyTouchBehavior(container, key)
        return container
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun attachKeyTouchBehavior(view: View, key: String) {
        var downX = 0f
        var downY = 0f
        var longPressTriggered = false
        var spaceCursorDragging = false
        var lastCursorStepX = 0f
        var swipeDeleteTriggered = false

        view.setOnTouchListener { v, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    lastCursorStepX = event.rawX
                    longPressTriggered = false
                    spaceCursorDragging = false
                    swipeDeleteTriggered = false
                    v.isPressed = true
                    v.animate().scaleX(0.93f).scaleY(0.93f).setDuration(55).start()
                    performKeyFeedback(v)

                    if (key == "⌫") {
                        deleteOneUnit()
                        startRepeatDelete()
                    } else {
                        scheduleLongPress(v, key) {
                            longPressTriggered = true
                        }
                    }
                    true
                }

                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (key == "espaço" && kotlin.math.abs(dx) > touchSlop * 1.15f) {
                        cancelLongPress()
                        spaceCursorDragging = true
                        val stepPx = dpF(11f)
                        val deltaFromLast = event.rawX - lastCursorStepX
                        if (kotlin.math.abs(deltaFromLast) >= stepPx) {
                            val steps = (deltaFromLast / stepPx).toInt()
                            moveCursor(steps)
                            lastCursorStepX += steps * stepPx
                            if (settings.hapticsEnabled) {
                                v.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                        }
                    } else if (key == "⌫" && dx < -dpF(34f) && !swipeDeleteTriggered) {
                        stopRepeatDelete()
                        swipeDeleteTriggered = true
                        deletePreviousWord()
                    } else if (kotlin.math.abs(dx) > touchSlop || kotlin.math.abs(dy) > touchSlop) {
                        if (!longPressTriggered) {
                            cancelLongPress()
                        }
                    }
                    true
                }

                MotionEvent.ACTION_UP -> {
                    v.isPressed = false
                    v.animate().scaleX(1f).scaleY(1f).setDuration(130).setInterpolator(springInterpolator).start()
                    cancelLongPress()
                    stopRepeatDelete()

                    val slack = dpF(10f)
                    val inside = event.x >= -slack && event.x <= v.width + slack &&
                        event.y >= -slack && event.y <= v.height + slack

                    if (key == "⌫" || longPressTriggered || spaceCursorDragging || swipeDeleteTriggered) {
                        return@setOnTouchListener true
                    }
                    if (inside) {
                        handleKey(key)
                    }
                    true
                }

                MotionEvent.ACTION_CANCEL -> {
                    v.isPressed = false
                    v.animate().scaleX(1f).scaleY(1f).setDuration(100).start()
                    cancelLongPress()
                    stopRepeatDelete()
                    true
                }

                else -> false
            }
        }
    }

    private fun scheduleLongPress(anchor: View, key: String, onTriggered: () -> Unit) {
        cancelLongPress()
        val runnable = Runnable {
            when {
                key == "espaço" -> {
                    onTriggered()
                    (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                        .showInputMethodPicker()
                }

                key == "!#1" -> {
                    onTriggered()
                    togglePanel(KeyboardPanelMode.NUMPAD)
                }

                else -> {
                    val includeNum = keyPage == KeyPage.LETTERS && !settings.showNumberRow
                    val options = PortugueseEngine.accentsFor(
                        key = key,
                        shifted = shiftState != ShiftState.OFF,
                        includeNumberHint = includeNum
                    )
                    if (options.isNotEmpty()) {
                        onTriggered()
                        showAccentPopup(anchor, options)
                    }
                }
            }
        }
        longPressRunnable = runnable
        mainHandler.postDelayed(runnable, 360L)
    }

    private fun cancelLongPress() {
        longPressRunnable?.let { mainHandler.removeCallbacks(it) }
        longPressRunnable = null
    }

    private fun startRepeatDelete() {
        stopRepeatDelete()
        repeatDeleteCount = 0
        val runnable = object : Runnable {
            override fun run() {
                repeatDeleteCount++
                if (repeatDeleteCount > 16) {
                    deletePreviousWord()
                } else {
                    deleteOneUnit()
                }
                val delay = if (repeatDeleteCount > 16) 130L else 62L
                mainHandler.postDelayed(this, delay)
            }
        }
        repeatDeleteRunnable = runnable
        mainHandler.postDelayed(runnable, 380L)
    }

    private fun stopRepeatDelete() {
        repeatDeleteRunnable?.let { mainHandler.removeCallbacks(it) }
        repeatDeleteRunnable = null
    }

    private fun cancelAllPendingRunnables() {
        cancelLongPress()
        stopRepeatDelete()
    }

    private fun showAccentPopup(anchor: View, options: List<String>) {
        if (!anchor.isAttachedToWindow || anchor.windowToken == null) return
        dismissPopup()

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(5), dp(6), dp(5))
            background = GlassDrawables.popupGlass(this@LiquidKeyboardService, palette, radiusDp = 16f)
        }

        options.forEach { option ->
            val btn = TextView(this).apply {
                text = option
                textSize = 18f
                gravity = Gravity.CENTER
                setTextColor(palette.textPrimary)
                setPadding(dp(11), dp(7), dp(11), dp(7))
                background = GlassDrawables.glassKey(
                    context = this@LiquidKeyboardService,
                    palette = palette,
                    special = false,
                    accent = false,
                    radiusDp = 10f
                )
                setOnClickListener {
                    performKeyFeedback(it)
                    commitTextWithShiftReset(option)
                    dismissPopup()
                }
            }
            row.addView(btn, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                setMargins(dp(2), 0, dp(2), 0)
            })
        }

        row.measure(
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )

        val popup = PopupWindow(
            row,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            false
        ).apply {
            isOutsideTouchable = true
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            elevation = dpF(12f)
        }

        try {
            val xOff = (anchor.width - row.measuredWidth) / 2
            val yOff = -(anchor.height + row.measuredHeight + dp(10))
            popup.showAsDropDown(anchor, xOff, yOff)
            activePopup = popup
        } catch (_: Exception) {
            // Avoid BadTokenException if IME window is detaching.
        }
    }

    private fun dismissPopup() {
        try {
            activePopup?.dismiss()
        } catch (_: Exception) {
        }
        activePopup = null
    }

    // ==================== AI PANEL (GALAXY AI STYLE) ====================

    private fun openAiPanel() {
        if (panelMode == KeyboardPanelMode.AI) {
            panelMode = KeyboardPanelMode.KEYS
            renderCurrentState()
            return
        }
        refreshAiSourceFromEditor()
        aiResultText = ""
        aiStatusText = if (settings.geminiApiKey.isNotBlank()) "Gemini AI pronto" else "IA Local (configure chave Gemini nos ajustes)"
        aiLoading = false
        panelMode = KeyboardPanelMode.AI
        renderCurrentState()
    }

    private fun refreshAiSourceFromEditor() {
        val ic = currentInputConnection
        val selected = try {
            ic?.getSelectedText(0)?.toString() ?: ""
        } catch (_: Exception) {
            ""
        }
        if (selected.isNotBlank()) {
            aiSourceText = selected
            aiSourceWasSelection = true
        } else {
            val before = getTextBeforeCursorSafe(500)
            val after = getTextAfterCursorSafe(200)
            aiSourceText = (before + after).trim()
            aiSourceWasSelection = false
        }
    }

    private fun buildAiPanel(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(2), 0, dp(2), dp(2))
        }

        root.addView(
            buildSubPanelHeader(
                title = "Assistente de IA",
                trailingText = if (settings.geminiApiKey.isNotBlank()) "Gemini" else "Local",
                onBack = {
                    panelMode = KeyboardPanelMode.KEYS
                    renderCurrentState()
                }
            )
        )

        // Source text preview box
        val sourcePreview = TextView(this).apply {
            text = if (aiSourceText.isBlank()) {
                "Digite ou selecione um texto para reescrever, corrigir ou traduzir."
            } else {
                val tag = if (aiSourceWasSelection) "Seleção: " else "Texto: "
                tag + aiSourceText.take(140)
            }
            textSize = 12f
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(palette.textSecondary)
            setPadding(dp(12), dp(9), dp(12), dp(9))
            background = GlassDrawables.glassCard(this@LiquidKeyboardService, palette, radiusDp = 14f)
        }
        root.addView(
            sourcePreview,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        )

        // Action chips carousel
        val hScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val chips = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(1), 0, dp(2))
        }
        val actions = listOf(
            AiAction.FIX_GRAMMAR,
            AiAction.TONE_PROFESSIONAL,
            AiAction.TONE_CASUAL,
            AiAction.TONE_POLITE,
            AiAction.TONE_SOCIAL,
            AiAction.TONE_CONCISE,
            AiAction.EXPAND,
            AiAction.SUMMARIZE,
            AiAction.REPLY,
            AiAction.TRANSLATE_EN,
            AiAction.TRANSLATE_ES,
            AiAction.TRANSLATE_IT,
            AiAction.TRANSLATE_FR
        )
        actions.forEach { action ->
            val isSelected = action == selectedAiAction
            val chip = TextView(this).apply {
                text = action.shortLabel
                textSize = 12.5f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(if (isSelected) palette.textOnAccent else palette.textPrimary)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = GlassDrawables.glassPill(
                    context = this@LiquidKeyboardService,
                    palette = palette,
                    selected = isSelected
                )
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    performKeyFeedback(it)
                    selectedAiAction = action
                    runAiAction(action)
                }
            }
            chips.addView(chip, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(6)
            })
        }
        hScroll.addView(chips)
        root.addView(
            hScroll,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        )

        // Result box
        val resultBox = TextView(this).apply {
            text = when {
                aiLoading -> "Pensando…"
                aiResultText.isNotEmpty() -> aiResultText
                else -> aiStatusText
            }
            textSize = 13.5f
            maxLines = 4
            ellipsize = TextUtils.TruncateAt.END
            setTextColor(if (aiResultText.isNotEmpty()) palette.textPrimary else palette.textSecondary)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            minHeight = dp(62)
            background = GlassDrawables.glassKey(
                context = this@LiquidKeyboardService,
                palette = palette,
                special = false,
                accent = false,
                radiusDp = 14f
            )
        }
        root.addView(
            resultBox,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(8) }
        )

        // Bottom controls
        val actionsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val replaceBtn = buildCompactActionButton("Substituir", accent = true) {
            applyAiResult(replaceAll = true)
        }
        val insertBtn = buildCompactActionButton("Inserir", accent = false) {
            applyAiResult(replaceAll = false)
        }
        val copyBtn = buildCompactActionButton("Copiar", accent = false) {
            if (aiResultText.isNotBlank()) {
                copyTextToClipboard(aiResultText)
                aiStatusText = "Copiado para a área de transferência."
                renderCurrentState()
            }
        }
        val undoBtn = buildCompactActionButton("Desfazer", accent = false) {
            undoLastAiApply()
        }

        actionsRow.addView(replaceBtn, LinearLayout.LayoutParams(0, dp(38), 1.2f).apply { marginEnd = dp(5) })
        actionsRow.addView(insertBtn, LinearLayout.LayoutParams(0, dp(38), 1f).apply { marginEnd = dp(5) })
        actionsRow.addView(copyBtn, LinearLayout.LayoutParams(0, dp(38), 0.9f).apply { marginEnd = dp(5) })
        actionsRow.addView(undoBtn, LinearLayout.LayoutParams(0, dp(38), 1f))
        root.addView(actionsRow)

        return root
    }

    private fun runAiAction(action: AiAction) {
        refreshAiSourceFromEditor()
        val input = aiSourceText
        val token = ++aiRequestToken
        aiLoading = true
        aiStatusText = "Gerando com ${if (settings.geminiApiKey.isNotBlank()) "Gemini AI" else "IA Local"}…"
        renderCurrentState()

        val apiKey = settings.geminiApiKey
        val model = settings.geminiModel
        aiExecutor.execute {
            val result = AiAssistant.process(
                text = input,
                action = action,
                apiKey = apiKey,
                model = model
            )
            mainHandler.post {
                if (token != aiRequestToken) return@post
                aiLoading = false
                aiResultText = result.text
                aiStatusText = buildString {
                    append(result.sourceLabel)
                    if (!result.warning.isNullOrBlank()) {
                        append(" · ")
                        append(result.warning)
                    }
                }
                if (panelMode == KeyboardPanelMode.AI) {
                    renderCurrentState()
                }
            }
        }
    }

    private fun applyAiResult(replaceAll: Boolean) {
        val ic = currentInputConnection ?: return
        val output = aiResultText.trim()
        if (output.isEmpty()) return

        ic.beginBatchEdit()
        try {
            if (replaceAll) {
                val selected = try { ic.getSelectedText(0)?.toString() ?: "" } catch (_: Exception) { "" }
                if (selected.isNotEmpty()) {
                    aiUndoSnapshot = selected to output
                    ic.commitText(output, 1)
                } else {
                    val before = getTextBeforeCursorSafe(500)
                    val after = getTextAfterCursorSafe(200)
                    aiUndoSnapshot = (before + after) to output
                    ic.deleteSurroundingText(before.length, after.length)
                    ic.commitText(output, 1)
                }
            } else {
                aiUndoSnapshot = "" to output
                ic.commitText(output, 1)
            }
        } finally {
            ic.endBatchEdit()
        }
        panelMode = KeyboardPanelMode.KEYS
        renderCurrentState()
    }

    private fun undoLastAiApply() {
        val ic = currentInputConnection ?: return
        val snapshot = aiUndoSnapshot ?: return
        val (original, inserted) = snapshot
        ic.deleteSurroundingText(inserted.length, 0)
        if (original.isNotEmpty()) {
            ic.commitText(original, 1)
        }
        aiUndoSnapshot = null
        panelMode = KeyboardPanelMode.KEYS
        renderCurrentState()
    }

    // ==================== CLIPBOARD PANEL ====================

    private fun captureCurrentClipboard() {
        val cm = clipboardManager ?: return
        try {
            val clip = cm.primaryClip ?: return
            if (clip.itemCount <= 0) return
            val text = clip.getItemAt(0).coerceToText(this)?.toString() ?: return
            if (text.isBlank()) return
            val current = ClipboardStore.load(this)
            val updated = ClipboardStore.addItem(current, text)
            ClipboardStore.save(this, updated)
        } catch (_: Exception) {
            // Android may restrict clipboard reads when IME is inactive.
        }
    }

    private fun copyTextToClipboard(text: String) {
        try {
            clipboardManager?.setPrimaryClip(ClipData.newPlainText("LiquidGlass", text))
            val updated = ClipboardStore.addItem(ClipboardStore.load(this), text)
            ClipboardStore.save(this, updated)
        } catch (_: Exception) {
        }
    }

    private fun buildClipboardPanel(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val entries = ClipboardStore.load(this)
        root.addView(
            buildSubPanelHeader(
                title = "Área de transferência",
                trailingText = if (entries.any { !it.pinned }) "Limpar" else null,
                onTrailingClick = {
                    val cleaned = ClipboardStore.clearUnpinned(entries)
                    ClipboardStore.save(this, cleaned)
                    renderCurrentState()
                },
                onBack = {
                    panelMode = KeyboardPanelMode.KEYS
                    renderCurrentState()
                }
            )
        )

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(196)
            )
        }

        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        if (entries.isEmpty()) {
            val empty = TextView(this).apply {
                text = getString(R.string.clipboard_empty)
                textSize = 13f
                gravity = Gravity.CENTER
                setTextColor(palette.textSecondary)
                setPadding(dp(16), dp(42), dp(16), dp(42))
            }
            list.addView(empty)
        } else {
            entries.forEach { entry ->
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(12), dp(10), dp(8), dp(10))
                    background = GlassDrawables.glassKey(
                        context = this@LiquidKeyboardService,
                        palette = palette,
                        special = entry.pinned,
                        accent = false,
                        radiusDp = 12f
                    )
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { bottomMargin = dp(6) }
                    setOnClickListener {
                        performKeyFeedback(it)
                        currentInputConnection?.commitText(entry.text, 1)
                        panelMode = KeyboardPanelMode.KEYS
                        renderCurrentState()
                    }
                }

                val textTv = TextView(this).apply {
                    text = entry.text
                    textSize = 13f
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setTextColor(palette.textPrimary)
                }
                card.addView(textTv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })

                val pinBtn = createIconCircle(GlassIconType.PIN, active = entry.pinned, sizeDp = 28) {
                    ClipboardStore.save(this, ClipboardStore.togglePin(entries, entry.id))
                    renderCurrentState()
                }
                val delBtn = createIconCircle(GlassIconType.TRASH, active = false, sizeDp = 28) {
                    ClipboardStore.save(this, ClipboardStore.removeItem(entries, entry.id))
                    renderCurrentState()
                }

                card.addView(pinBtn, LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(5) })
                card.addView(delBtn, LinearLayout.LayoutParams(dp(28), dp(28)))
                list.addView(card)
            }
        }

        scroll.addView(list)
        root.addView(scroll)
        return root
    }

    // ==================== EMOJI PANEL ====================

    private fun buildEmojiPanel(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(
            buildSubPanelHeader(
                title = "Emojis",
                trailingText = "⌫",
                onTrailingClick = { deleteOneUnit() },
                onBack = {
                    panelMode = KeyboardPanelMode.KEYS
                    renderCurrentState()
                }
            )
        )

        // Category tabs
        val tabScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val tabRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, dp(6))
        }

        val tabs = listOf(Triple("recents", "⏱", "Recentes")) +
            EmojiCatalog.CATEGORIES.map { Triple(it.id, it.icon, it.label) }

        tabs.forEach { (id, icon, _) ->
            val selected = id == selectedEmojiCategoryId
            val tab = TextView(this).apply {
                text = icon
                textSize = 15f
                gravity = Gravity.CENTER
                setPadding(dp(11), dp(5), dp(11), dp(5))
                background = GlassDrawables.glassPill(this@LiquidKeyboardService, palette, selected = selected)
                setOnClickListener {
                    performKeyFeedback(it)
                    selectedEmojiCategoryId = id
                    renderCurrentState()
                }
            }
            tabRow.addView(tab, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginEnd = dp(5)
            })
        }
        tabScroll.addView(tabRow)
        root.addView(tabScroll)

        val items = if (selectedEmojiCategoryId == "recents") {
            EmojiCatalog.loadRecents(this)
        } else {
            EmojiCatalog.CATEGORIES.firstOrNull { it.id == selectedEmojiCategoryId }?.items ?: emptyList()
        }
        val isKaomoji = selectedEmojiCategoryId == "kaomoji"
        val cols = if (isKaomoji) 2 else 8

        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(160)
            )
        }
        val grid = GridLayout(this).apply {
            columnCount = cols
        }
        val panelWidth = if (settings.oneHandMode == OneHandMode.OFF) {
            resources.displayMetrics.widthPixels - dp(38)
        } else {
            (resources.displayMetrics.widthPixels * 0.82f).toInt() - dp(38)
        }
        val cellWidth = (panelWidth / cols).coerceAtLeast(dp(34))

        items.forEach { emoji ->
            val tv = TextView(this).apply {
                text = emoji
                textSize = if (isKaomoji) 13.5f else 22f
                gravity = Gravity.CENTER
                setTextColor(palette.textPrimary)
                setPadding(dp(2), dp(6), dp(2), dp(6))
                background = GlassDrawables.glassKey(this@LiquidKeyboardService, palette, special = false, accent = false, radiusDp = 10f)
                    .takeIf { isKaomoji }
                setOnClickListener {
                    performKeyFeedback(it)
                    currentInputConnection?.commitText(emoji, 1)
                    EmojiCatalog.recordRecent(this@LiquidKeyboardService, emoji)
                }
            }
            val params = GridLayout.LayoutParams().apply {
                width = cellWidth - if (isKaomoji) dp(6) else 0
                height = dp(if (isKaomoji) 38 else 40)
                setMargins(if (isKaomoji) dp(3) else 0, dp(2), if (isKaomoji) dp(3) else 0, dp(2))
            }
            grid.addView(tv, params)
        }

        scroll.addView(grid)
        root.addView(scroll)
        return root
    }

    // ==================== MORE TOOLS PANEL (⋮) ====================

    private fun buildToolsPanel(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        root.addView(
            buildSubPanelHeader(
                title = "Ferramentas",
                trailingText = palette.id.displayName,
                onTrailingClick = {
                    settings = settings.copy(themeId = settings.themeId.next())
                    GlassPreferences.saveSettings(this, settings)
                    palette = GlassPreferences.paletteFor(settings.themeId, settings.clarity)
                    applyWindowTransparencyAndBlur()
                    renderCurrentState()
                },
                onBack = {
                    panelMode = KeyboardPanelMode.KEYS
                    renderCurrentState()
                }
            )
        )

        val tools = listOf(
            Triple(GlassIconType.TEXT_EDIT, "Edição") {
                panelMode = KeyboardPanelMode.TEXT_EDIT
                renderCurrentState()
            },
            Triple(GlassIconType.NUMPAD, "Numérico") {
                panelMode = KeyboardPanelMode.NUMPAD
                renderCurrentState()
            },
            Triple(GlassIconType.ONE_HAND, "Uma mão") {
                settings = settings.copy(oneHandMode = settings.oneHandMode.next())
                GlassPreferences.saveSettings(this, settings)
                renderCurrentState()
            },
            Triple(GlassIconType.UNDO, "Desfazer") {
                sendCtrlKey(KeyEvent.KEYCODE_Z)
            },
            Triple(GlassIconType.REDO, "Refazer") {
                sendCtrlKey(KeyEvent.KEYCODE_Y)
            },
            Triple(GlassIconType.GLOBE, "Idioma") {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showInputMethodPicker()
            },
            Triple(GlassIconType.AI_SPARKLE, if (settings.showNumberRow) "Ocultar 1-0" else "Linha 1-0") {
                settings = settings.copy(showNumberRow = !settings.showNumberRow)
                GlassPreferences.saveSettings(this, settings)
                panelMode = KeyboardPanelMode.KEYS
                renderCurrentState()
            },
            Triple(GlassIconType.COPY, "Copiar tudo") {
                sendCtrlKey(KeyEvent.KEYCODE_A)
                sendCtrlKey(KeyEvent.KEYCODE_C)
            },
            Triple(GlassIconType.SETTINGS_GEARS, "Ajustes") {
                openSettingsActivity()
            }
        )

        val rows = tools.chunked(3)
        rows.forEach { chunk ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            chunk.forEachIndexed { idx, (icon, label, action) ->
                val tile = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(12), dp(8), dp(12))
                    background = GlassDrawables.glassKey(this@LiquidKeyboardService, palette, special = false, accent = false, radiusDp = 14f)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        performKeyFeedback(it)
                        action()
                    }
                    addView(
                        ImageView(this@LiquidKeyboardService).apply {
                            setImageDrawable(GlassIconDrawable(icon, palette.textPrimary))
                        },
                        LinearLayout.LayoutParams(dp(22), dp(22)).apply { bottomMargin = dp(5) }
                    )
                    addView(
                        TextView(this@LiquidKeyboardService).apply {
                            text = label
                            textSize = 11.5f
                            setTextColor(palette.textPrimary)
                            gravity = Gravity.CENTER
                        }
                    )
                }
                row.addView(
                    tile,
                    LinearLayout.LayoutParams(0, dp(64), 1f).apply {
                        marginEnd = if (idx < chunk.lastIndex) dp(6) else 0
                    }
                )
            }
            root.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
            )
        }

        return root
    }

    // ==================== TEXT EDITING PANEL ====================

    private fun buildTextEditPanel(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(
            buildSubPanelHeader(
                title = "Edição de texto",
                trailingText = if (selectionMode) "Seleção ON" else "Seleção OFF",
                onTrailingClick = {
                    selectionMode = !selectionMode
                    renderCurrentState()
                },
                onBack = {
                    panelMode = KeyboardPanelMode.KEYS
                    renderCurrentState()
                }
            )
        )

        val grid = listOf(
            listOf("Início" to { sendNavKey(KeyEvent.KEYCODE_MOVE_HOME) }, "↑" to { sendNavKey(KeyEvent.KEYCODE_DPAD_UP) }, "Fim" to { sendNavKey(KeyEvent.KEYCODE_MOVE_END) }, "Copiar" to { sendCtrlKey(KeyEvent.KEYCODE_C) }),
            listOf("←" to { sendNavKey(KeyEvent.KEYCODE_DPAD_LEFT) }, "Selecionar" to {
                selectionMode = !selectionMode
                renderCurrentState()
            }, "→" to { sendNavKey(KeyEvent.KEYCODE_DPAD_RIGHT) }, "Colar" to { sendCtrlKey(KeyEvent.KEYCODE_V) }),
            listOf("Tudo" to { sendCtrlKey(KeyEvent.KEYCODE_A) }, "↓" to { sendNavKey(KeyEvent.KEYCODE_DPAD_DOWN) }, "Recortar" to { sendCtrlKey(KeyEvent.KEYCODE_X) }, "⌫" to { deleteOneUnit() })
        )

        grid.forEachIndexed { rIdx, items ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            items.forEachIndexed { cIdx, (label, action) ->
                val isSelectedToggle = label == "Selecionar" && selectionMode
                val btn = TextView(this).apply {
                    text = label
                    textSize = if (label.length == 1) 18f else 12.5f
                    gravity = Gravity.CENTER
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setTextColor(if (isSelectedToggle) palette.textOnAccent else palette.textPrimary)
                    background = GlassDrawables.glassKey(this@LiquidKeyboardService, palette, special = label.length > 1, accent = isSelectedToggle, radiusDp = 12f)
                    setOnClickListener {
                        performKeyFeedback(it)
                        action()
                    }
                }
                row.addView(
                    btn,
                    LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                        marginEnd = if (cIdx < items.lastIndex) dp(5) else 0
                    }
                )
            }
            root.addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(52)).apply {
                    bottomMargin = if (rIdx < grid.lastIndex) dp(6) else 0
                }
            )
        }
        return root
    }

    // ==================== NUMPAD PANEL ====================

    private fun buildNumpadPanel(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(
            buildSubPanelHeader(
                title = "Teclado numérico",
                trailingText = "ABC",
                onTrailingClick = {
                    panelMode = KeyboardPanelMode.KEYS
                    keyPage = KeyPage.LETTERS
                    renderCurrentState()
                },
                onBack = {
                    panelMode = KeyboardPanelMode.KEYS
                    renderCurrentState()
                }
            )
        )

        val rows = listOf(
            listOf("1", "2", "3", "-"),
            listOf("4", "5", "6", "+"),
            listOf("7", "8", "9", "⌫"),
            listOf(",", "0", ".", "↵")
        )

        rows.forEachIndexed { rIdx, keys ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            keys.forEachIndexed { cIdx, key ->
                val btn = buildKeyView(key, compact = false)
                row.addView(
                    btn,
                    LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                        marginEnd = if (cIdx < keys.lastIndex) dp(5) else 0
                    }
                )
            }
            root.addView(
                row,
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)).apply {
                    bottomMargin = if (rIdx < rows.lastIndex) dp(5) else 0
                }
            )
        }
        return root
    }

    private fun buildSubPanelHeader(
        title: String,
        trailingText: String? = null,
        onTrailingClick: (() -> Unit)? = null,
        onBack: () -> Unit
    ): View {
        val bar = FrameLayout(this).apply {
            setPadding(dp(2), 0, dp(2), dp(8))
        }
        val back = createIconCircle(GlassIconType.BACK_ARROW, active = false, sizeDp = 30, onClick = onBack)
        bar.addView(back, FrameLayout.LayoutParams(dp(30), dp(30), Gravity.START or Gravity.CENTER_VERTICAL))

        val titleTv = TextView(this).apply {
            text = title
            textSize = 13.5f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.textPrimary)
        }
        bar.addView(titleTv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.CENTER))

        if (!trailingText.isNullOrBlank()) {
            val trail = TextView(this).apply {
                text = trailingText
                textSize = 11.5f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(palette.textPrimary)
                setPadding(dp(10), dp(4), dp(10), dp(4))
                background = GlassDrawables.glassPill(this@LiquidKeyboardService, palette, selected = false)
                if (onTrailingClick != null) {
                    setOnClickListener {
                        performKeyFeedback(it)
                        onTrailingClick()
                    }
                }
            }
            bar.addView(trail, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT, Gravity.END or Gravity.CENTER_VERTICAL))
        }
        return bar
    }

    private fun buildCompactActionButton(label: String, accent: Boolean, onClick: () -> Unit): View {
        return TextView(this).apply {
            text = label
            textSize = 12f
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(if (accent) palette.textOnAccent else palette.textPrimary)
            background = GlassDrawables.glassPill(this@LiquidKeyboardService, palette, selected = accent)
            isClickable = true
            isFocusable = true
            setOnClickListener {
                performKeyFeedback(it)
                onClick()
            }
        }
    }

    // ==================== INPUT HANDLING ====================

    private fun handleKey(key: String) {
        val ic = currentInputConnection ?: return
        when (key) {
            "⇧" -> {
                val now = System.currentTimeMillis()
                shiftState = when {
                    shiftState == ShiftState.CAPS_LOCK -> ShiftState.OFF
                    shiftState == ShiftState.ONCE && (now - lastShiftTapMs) < 340L -> ShiftState.CAPS_LOCK
                    shiftState == ShiftState.OFF -> ShiftState.ONCE
                    else -> ShiftState.OFF
                }
                lastShiftTapMs = now
                updateShiftVisuals()
            }

            "!#1" -> {
                keyPage = KeyPage.SYMBOLS_1
                shiftState = ShiftState.OFF
                renderCurrentState()
            }

            "1/2" -> {
                keyPage = KeyPage.SYMBOLS_2
                renderCurrentState()
            }

            "2/2" -> {
                keyPage = KeyPage.SYMBOLS_1
                renderCurrentState()
            }

            "ABC" -> {
                keyPage = KeyPage.LETTERS
                panelMode = KeyboardPanelMode.KEYS
                renderCurrentState()
            }

            "⌫" -> deleteOneUnit()

            "↵" -> {
                maybeAutoCorrectAndLearn()
                val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                if (action != null && action != EditorInfo.IME_ACTION_NONE &&
                    action != EditorInfo.IME_ACTION_UNSPECIFIED
                ) {
                    ic.performEditorAction(action)
                } else {
                    ic.commitText("\n", 1)
                }
                if (settings.autoCapEnabled) {
                    shiftState = ShiftState.ONCE
                    updateShiftVisuals()
                }
            }

            "espaço" -> handleSpaceKey(ic)

            ".", ",", "!", "?" -> {
                maybeAutoCorrectAndLearn()
                ic.commitText(key, 1)
                if (settings.autoCapEnabled && (key == "." || key == "!" || key == "?")) {
                    shiftState = ShiftState.ONCE
                    updateShiftVisuals()
                }
            }

            else -> {
                val output = if (shiftState != ShiftState.OFF && key.length == 1 && key[0].isLetter()) {
                    key.uppercase()
                } else {
                    key
                }
                commitTextWithShiftReset(output)
            }
        }
    }

    private fun handleSpaceKey(ic: InputConnection) {
        val now = System.currentTimeMillis()
        val before = getTextBeforeCursorSafe(6)
        if (settings.doubleSpacePeriod &&
            (now - lastSpaceTapMs) < 320L &&
            before.endsWith(" ") &&
            before.length >= 2 &&
            before[before.length - 2].isLetterOrDigit()
        ) {
            ic.deleteSurroundingText(1, 0)
            ic.commitText(". ", 1)
            lastSpaceTapMs = 0L
            if (settings.autoCapEnabled) {
                shiftState = ShiftState.ONCE
                updateShiftVisuals()
            }
            return
        }

        lastSpaceTapMs = now
        maybeAutoCorrectAndLearn()
        ic.commitText(" ", 1)
        showSuggestionsBar = false
        refreshTopBar()
    }

    private fun maybeAutoCorrectAndLearn() {
        val ic = currentInputConnection ?: return
        val before = getTextBeforeCursorSafe(64)
        val word = PortugueseEngine.extractCurrentWord(before)
        if (word.isEmpty()) return

        if (settings.autoCorrectEnabled) {
            val corrected = PortugueseEngine.autoCorrectWord(word)
            if (corrected != null && corrected != word) {
                ic.deleteSurroundingText(word.length, 0)
                ic.commitText(corrected, 1)
                PortugueseEngine.learnWord(this, corrected)
                learnedWords = PortugueseEngine.loadLearnedWords(this)
                return
            }
        }
        PortugueseEngine.learnWord(this, word)
        learnedWords = PortugueseEngine.loadLearnedWords(this)
    }

    private fun commitSuggestion(currentWord: String, suggestion: String) {
        val ic = currentInputConnection ?: return
        if (currentWord.isNotEmpty()) {
            ic.deleteSurroundingText(currentWord.length, 0)
        }
        ic.commitText("$suggestion ", 1)
        PortugueseEngine.learnWord(this, suggestion)
        learnedWords = PortugueseEngine.loadLearnedWords(this)
        showSuggestionsBar = false
        refreshTopBar()
    }

    private fun commitTextWithShiftReset(text: String) {
        currentInputConnection?.commitText(text, 1)
        if (shiftState == ShiftState.ONCE) {
            shiftState = ShiftState.OFF
            updateShiftVisuals()
        }
    }

    private fun deleteOneUnit() {
        val ic = currentInputConnection ?: return
        val selected = try { ic.getSelectedText(0) } catch (_: Exception) { null }
        if (!selected.isNullOrEmpty()) {
            ic.commitText("", 1)
            return
        }
        val before = getTextBeforeCursorSafe(4)
        if (before.length >= 2) {
            val lastPair = before.takeLast(2)
            if (Character.isHighSurrogate(lastPair[0]) && Character.isLowSurrogate(lastPair[1])) {
                ic.deleteSurroundingText(2, 0)
                return
            }
        }
        ic.deleteSurroundingText(1, 0)
    }

    private fun deletePreviousWord() {
        val ic = currentInputConnection ?: return
        val before = getTextBeforeCursorSafe(64)
        if (before.isEmpty()) return
        var idx = before.length
        while (idx > 0 && before[idx - 1].isWhitespace()) idx--
        while (idx > 0 && !before[idx - 1].isWhitespace()) idx--
        val deleteCount = (before.length - idx).coerceAtLeast(1)
        ic.deleteSurroundingText(deleteCount, 0)
    }

    private fun moveCursor(steps: Int) {
        val ic = currentInputConnection ?: return
        val code = if (steps < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT
        repeat(kotlin.math.abs(steps).coerceAtMost(8)) {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
        }
    }

    private fun sendNavKey(keyCode: Int) {
        val ic = currentInputConnection ?: return
        val meta = if (selectionMode) KeyEvent.META_SHIFT_ON else 0
        val now = System.currentTimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta))
    }

    private fun sendCtrlKey(keyCode: Int) {
        val ic = currentInputConnection ?: return
        val now = System.currentTimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, KeyEvent.META_CTRL_ON))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, KeyEvent.META_CTRL_ON))
    }

    private fun updateShiftVisuals() {
        val active = shiftState != ShiftState.OFF
        letterLabels.forEach { (raw, tv) ->
            tv.text = if (active) raw.uppercase() else raw
        }
        shiftIconView?.setImageDrawable(
            GlassIconDrawable(currentShiftIcon(), if (active) palette.textOnAccent else palette.textPrimary)
        )
        shiftKeyContainer?.background = GlassDrawables.glassKey(
            context = this,
            palette = palette,
            special = true,
            accent = active,
            radiusDp = 11.5f
        )
    }

    private fun currentShiftIcon(): GlassIconType = when (shiftState) {
        ShiftState.OFF -> GlassIconType.SHIFT
        ShiftState.ONCE -> GlassIconType.SHIFT_ACTIVE
        ShiftState.CAPS_LOCK -> GlassIconType.CAPS_LOCK
    }

    private fun enterIconType(): GlassIconType = when (currentImeAction) {
        EditorInfo.IME_ACTION_SEARCH -> GlassIconType.SEARCH
        EditorInfo.IME_ACTION_SEND -> GlassIconType.SEND
        EditorInfo.IME_ACTION_NEXT -> GlassIconType.NEXT
        EditorInfo.IME_ACTION_DONE -> GlassIconType.DONE
        else -> GlassIconType.ENTER
    }

    private fun shouldAutoCap(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: 0
        if (inputType and EditorInfo.TYPE_MASK_CLASS != EditorInfo.TYPE_CLASS_TEXT) return false
        val before = getTextBeforeCursorSafe(8)
        return PortugueseEngine.shouldAutoCapitalize(before)
    }

    private fun getTextBeforeCursorSafe(length: Int): String = try {
        currentInputConnection?.getTextBeforeCursor(length, 0)?.toString() ?: ""
    } catch (_: Exception) {
        ""
    }

    private fun getTextAfterCursorSafe(length: Int): String = try {
        currentInputConnection?.getTextAfterCursor(length, 0)?.toString() ?: ""
    } catch (_: Exception) {
        ""
    }

    private fun togglePanel(target: KeyboardPanelMode) {
        panelMode = if (panelMode == target) KeyboardPanelMode.KEYS else target
        renderCurrentState()
    }

    private fun openSettingsActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun performKeyFeedback(view: View) {
        if (settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (settings.soundEnabled) {
            try {
                val am = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD)
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        private val SPECIAL_KEYS = setOf("⇧", "⌫", "↵", "!#1", "ABC", "1/2", "2/2")
    }
}

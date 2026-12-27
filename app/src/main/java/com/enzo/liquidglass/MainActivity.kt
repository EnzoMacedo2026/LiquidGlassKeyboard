package com.enzo.liquidglass

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : Activity() {
    private lateinit var rootFrame: FrameLayout
    private lateinit var contentColumn: LinearLayout
    private var savedTestText: String = ""
    private var unsavedApiKeyText: String? = null
    private var testInput: EditText? = null
    private var apiKeyInput: EditText? = null
    private var apiStatusMessage: String = ""

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)

        rootFrame = FrameLayout(this)
        val scroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }
        contentColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(28))
        }
        scroll.addView(
            contentColumn,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT
            )
        )
        rootFrame.addView(
            scroll,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        ViewCompat.setOnApplyWindowInsetsListener(scroll) { view, insets ->
            val sysBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(sysBars.left, sysBars.top, sysBars.right, maxOf(sysBars.bottom, ime.bottom))
            insets
        }

        setContentView(rootFrame)
        renderScreen()
    }

    override fun onResume() {
        super.onResume()
        renderScreen()
    }

    private fun updateSettings(transform: (KeyboardSettings) -> KeyboardSettings) {
        val updated = transform(GlassPreferences.loadSettings(this))
        GlassPreferences.saveSettings(this, updated)
        renderScreen()
    }

    private fun renderScreen() {
        savedTestText = testInput?.text?.toString() ?: savedTestText
        unsavedApiKeyText = apiKeyInput?.text?.toString() ?: unsavedApiKeyText
        val settings = GlassPreferences.loadSettings(this)
        val palette = GlassPreferences.paletteFor(settings.themeId, settings.clarity)

        applySystemBarAppearance(palette)
        rootFrame.background = GlassDrawables.auroraBackdrop(this, palette)
        contentColumn.removeAllViews()

        contentColumn.addView(buildHeader(palette))
        contentColumn.addView(buildStatusCard(palette))
        contentColumn.addView(buildReferenceKeyboardPreview(palette, settings))
        contentColumn.addView(buildActionsSection(palette))
        contentColumn.addView(buildTestInputCard(palette))
        contentColumn.addView(buildAppearanceCard(palette, settings))
        contentColumn.addView(buildSamsungFeaturesCard(palette, settings))
        contentColumn.addView(buildAiConfigCard(palette, settings))
        contentColumn.addView(buildFooter(palette))
    }

    @Suppress("DEPRECATION")
    private fun applySystemBarAppearance(palette: GlassPalette) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.statusBarColor = Color.TRANSPARENT
            window.navigationBarColor = Color.TRANSPARENT
        }
        val controller = WindowInsetsControllerCompat(window, rootFrame)
        controller.isAppearanceLightStatusBars = palette.isLight
        controller.isAppearanceLightNavigationBars = palette.isLight
    }

    private fun buildHeader(palette: GlassPalette): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(6), dp(2), dp(14))

            val iconBox = FrameLayout(this@MainActivity).apply {
                background = GlassDrawables.iridescentPillBar(this@MainActivity, palette)
                addView(
                    ImageView(this@MainActivity).apply {
                        setImageDrawable(GlassIconDrawable(GlassIconType.AI_SPARKLE, palette.textPrimary))
                    },
                    FrameLayout.LayoutParams(dp(26), dp(26), Gravity.CENTER)
                )
            }
            addView(iconBox, LinearLayout.LayoutParams(dp(48), dp(48)).apply { marginEnd = dp(14) })

            addView(
                LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(this@MainActivity).apply {
                        text = getString(R.string.app_name)
                        textSize = 23f
                        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                        setTextColor(palette.textPrimary)
                    })
                    addView(TextView(this@MainActivity).apply {
                        text = getString(R.string.intro)
                        textSize = 13f
                        setTextColor(palette.textSecondary)
                        setPadding(0, dp(2), 0, 0)
                    })
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
        }
    }

    private fun buildStatusCard(palette: GlassPalette): View {
        val enabled = isKeyboardEnabled()
        val selected = isKeyboardSelected()

        val statusTitle = when {
            enabled && selected -> getString(R.string.status_ready)
            enabled -> getString(R.string.status_enabled_not_selected)
            else -> getString(R.string.status_not_enabled)
        }
        val statusColor = when {
            enabled && selected -> Color.rgb(52, 211, 153)
            enabled -> Color.rgb(96, 165, 250)
            else -> Color.rgb(251, 191, 36)
        }

        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(15), dp(12), dp(15), dp(12))
            background = GlassDrawables.glassCard(this@MainActivity, palette, radiusDp = 20f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(
                View(this@MainActivity).apply { background = GlassDrawables.statusDot(statusColor) },
                LinearLayout.LayoutParams(dp(10), dp(10)).apply { marginEnd = dp(11) }
            )
            addView(
                TextView(this@MainActivity).apply {
                    text = statusTitle
                    textSize = 13f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setTextColor(palette.textPrimary)
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(TextView(this@MainActivity).apply {
                text = getString(R.string.version_badge)
                textSize = 11f
                setTextColor(palette.textSecondary)
                setPadding(dp(9), dp(3), dp(9), dp(3))
                background = GlassDrawables.glassPill(this@MainActivity, palette, selected = false)
            })
        }
    }

    /**
     * Faithful miniature preview mirroring the reference screenshot:
     * smoked slate frosted squircle, iridescent edge, centered glowing pill
     * with the 5 circular vector icons, and rounded dark glass keys.
     */
    private fun buildReferenceKeyboardPreview(palette: GlassPalette, settings: KeyboardSettings): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(12), dp(14), dp(12), dp(14))
            background = GlassDrawables.glassPanel(this@MainActivity, palette, radiusDp = 30f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }

        // Centered iridescent pill bar with 5 icons
        val pill = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(4), dp(6), dp(4))
            background = GlassDrawables.iridescentPillBar(this@MainActivity, palette)
        }
        val icons = listOf(
            GlassIconType.AI_SPARKLE,
            GlassIconType.CLIPBOARD,
            GlassIconType.EMOJI_STICKER,
            GlassIconType.SETTINGS_GEARS,
            GlassIconType.MORE_VERTICAL
        )
        icons.forEachIndexed { idx, iconType ->
            val circle = FrameLayout(this).apply {
                background = GlassDrawables.pillCircleButton(this@MainActivity, palette, active = false)
                addView(
                    ImageView(this@MainActivity).apply {
                        setImageDrawable(GlassIconDrawable(iconType, palette.pillIconColor))
                    },
                    FrameLayout.LayoutParams(dp(15), dp(15), Gravity.CENTER)
                )
            }
            pill.addView(
                circle,
                LinearLayout.LayoutParams(dp(26), dp(26)).apply {
                    marginEnd = if (idx < icons.lastIndex) dp(5) else 0
                }
            )
        }
        wrapper.addView(
            pill,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                dp(36)
            ).apply { bottomMargin = dp(12) }
        )

        val rows = buildList {
            if (settings.showNumberRow) {
                add(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"))
            }
            add(listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"))
            add(listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"))
            add(listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL"))
            add(listOf("!#1", ",", "Português", ".", "ENTER"))
        }

        rows.forEachIndexed { idx, keys ->
            val isHomeRow = (!settings.showNumberRow && idx == 1) || (settings.showNumberRow && idx == 2)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                if (isHomeRow) setPadding(dp(10), 0, dp(10), 0)
            }
            keys.forEach { key ->
                val isSpace = key == "Português"
                val isIcon = key == "SHIFT" || key == "DEL" || key == "ENTER"
                val isSpecial = isIcon || key == "!#1"
                val cell = FrameLayout(this).apply {
                    background = GlassDrawables.glassKey(
                        context = this@MainActivity,
                        palette = palette,
                        special = isSpecial && !isSpace,
                        accent = false,
                        radiusDp = 8.5f
                    )
                }
                if (isIcon) {
                    val iconType = when (key) {
                        "SHIFT" -> GlassIconType.SHIFT
                        "DEL" -> GlassIconType.BACKSPACE
                        else -> GlassIconType.ENTER
                    }
                    cell.addView(
                        ImageView(this).apply {
                            setImageDrawable(GlassIconDrawable(iconType, palette.textPrimary))
                        },
                        FrameLayout.LayoutParams(dp(13), dp(13), Gravity.CENTER)
                    )
                } else {
                    cell.addView(
                        TextView(this).apply {
                            text = key
                            textSize = when {
                                isSpace -> 9.5f
                                key == "!#1" -> 9f
                                else -> 12f
                            }
                            setTextColor(if (isSpace) palette.textSecondary else palette.textPrimary)
                            gravity = Gravity.CENTER
                        },
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            FrameLayout.LayoutParams.MATCH_PARENT,
                            Gravity.CENTER
                        )
                    )
                }
                val weight = when (key) {
                    "Português" -> 4.2f
                    "!#1", "ENTER" -> 1.48f
                    "SHIFT", "DEL" -> 1.42f
                    ",", "." -> 1.02f
                    else -> 1f
                }
                row.addView(
                    cell,
                    LinearLayout.LayoutParams(0, dp(29), weight).apply {
                        setMargins(dp(2), 0, dp(2), 0)
                    }
                )
            }
            wrapper.addView(
                row,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(29)
                ).apply {
                    bottomMargin = if (idx < rows.lastIndex) dp(4) else 0
                }
            )
        }

        return wrapper
    }

    private fun buildActionsSection(palette: GlassPalette): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(
                glassButton(getString(R.string.enable_keyboard), palette, accent = true) {
                    startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                },
                LinearLayout.LayoutParams(0, dp(50), 1f).apply { marginEnd = dp(8) }
            )
            addView(
                glassButton(getString(R.string.choose_keyboard), palette, accent = false) {
                    (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                        .showInputMethodPicker()
                },
                LinearLayout.LayoutParams(0, dp(50), 1f)
            )
        }
    }

    private fun glassButton(label: String, palette: GlassPalette, accent: Boolean, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(if (accent) palette.textOnAccent else palette.textPrimary)
            stateListAnimator = null
            background = GlassDrawables.glassKey(
                context = this@MainActivity,
                palette = palette,
                special = !accent,
                accent = accent,
                radiusDp = 16f
            )
            setOnClickListener {
                it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                action()
            }
        }

    private fun buildTestInputCard(palette: GlassPalette): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(13), dp(15), dp(15))
            background = GlassDrawables.glassCard(this@MainActivity, palette, radiusDp = 22f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(sectionTitle(getString(R.string.section_test), palette))

            val editText = EditText(this@MainActivity).apply {
                hint = getString(R.string.test_hint)
                setText(savedTestText)
                setSelection(savedTestText.length)
                textSize = 14f
                setTextColor(palette.textPrimary)
                setHintTextColor(palette.textSecondary)
                setSingleLine(true)
                imeOptions = EditorInfo.IME_ACTION_DONE
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                setPadding(dp(14), dp(11), dp(14), dp(11))
                background = GlassDrawables.glassPill(this@MainActivity, palette, selected = false, radiusDp = 14f)
            }
            testInput = editText
            addView(editText, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
    }

    private fun buildAppearanceCard(palette: GlassPalette, settings: KeyboardSettings): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(13), dp(15), dp(15))
            background = GlassDrawables.glassCard(this@MainActivity, palette, radiusDp = 22f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(sectionTitle(getString(R.string.section_theme), palette))
            addView(buildOptionRow(
                options = GlassThemeId.entries.map { it.displayName to (it == settings.themeId) },
                palette = palette
            ) { idx -> updateSettings { it.copy(themeId = GlassThemeId.entries[idx]) } })

            addView(sectionTitle(getString(R.string.section_clarity), palette).apply { setPadding(0, dp(12), 0, dp(8)) })
            addView(buildOptionRow(
                options = GlassClarity.entries.map { it.displayName to (it == settings.clarity) },
                palette = palette
            ) { idx -> updateSettings { it.copy(clarity = GlassClarity.entries[idx]) } })

            addView(sectionTitle(getString(R.string.section_height), palette).apply { setPadding(0, dp(12), 0, dp(8)) })
            addView(buildOptionRow(
                options = KeyboardHeightPreset.entries.map { it.displayName to (it == settings.heightPreset) },
                palette = palette
            ) { idx -> updateSettings { it.copy(heightPreset = KeyboardHeightPreset.entries[idx]) } })

            addView(sectionTitle(getString(R.string.section_one_hand), palette).apply { setPadding(0, dp(12), 0, dp(8)) })
            addView(buildOptionRow(
                options = OneHandMode.entries.map { it.displayName to (it == settings.oneHandMode) },
                palette = palette
            ) { idx -> updateSettings { it.copy(oneHandMode = OneHandMode.entries[idx]) } })
        }
    }

    private fun buildSamsungFeaturesCard(palette: GlassPalette, settings: KeyboardSettings): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(13), dp(15), dp(10))
            background = GlassDrawables.glassCard(this@MainActivity, palette, radiusDp = 22f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(sectionTitle(getString(R.string.section_features), palette))
            addView(toggleRow("Linha de números fixa (1–0)", settings.showNumberRow, palette) { checked ->
                updateSettings { it.copy(showNumberRow = checked) }
            })
            addView(toggleRow("Sugestões de palavras PT-BR", settings.suggestionsEnabled, palette) { checked ->
                updateSettings { it.copy(suggestionsEnabled = checked) }
            })
            addView(toggleRow("Correção automática PT-BR", settings.autoCorrectEnabled, palette) { checked ->
                updateSettings { it.copy(autoCorrectEnabled = checked) }
            })
            addView(toggleRow("Maiúscula automática", settings.autoCapEnabled, palette) { checked ->
                updateSettings { it.copy(autoCapEnabled = checked) }
            })
            addView(toggleRow("Ponto com duplo espaço", settings.doubleSpacePeriod, palette) { checked ->
                updateSettings { it.copy(doubleSpacePeriod = checked) }
            })
            addView(toggleRow("Vibração ao tocar", settings.hapticsEnabled, palette) { checked ->
                updateSettings { it.copy(hapticsEnabled = checked) }
            })
            addView(toggleRow("Som ao tocar", settings.soundEnabled, palette) { checked ->
                updateSettings { it.copy(soundEnabled = checked) }
            })
        }
    }

    private fun buildAiConfigCard(palette: GlassPalette, settings: KeyboardSettings): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(13), dp(15), dp(15))
            background = GlassDrawables.glassCard(this@MainActivity, palette, radiusDp = 22f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(sectionTitle(getString(R.string.section_ai), palette))
            addView(TextView(this@MainActivity).apply {
                text = if (settings.geminiApiKey.isNotBlank()) {
                    "Gemini AI configurado (${settings.geminiModel}). Sem internet, o modo IA Local assume automaticamente."
                } else {
                    "O modo IA Local já funciona offline. Para usar Gemini AI completo, informe sua chave de API abaixo (salva apenas neste aparelho)."
                }
                textSize = 12.5f
                setTextColor(palette.textSecondary)
                setLineSpacing(dp(2).toFloat(), 1f)
                setPadding(0, 0, 0, dp(10))
            })

            val keyEdit = EditText(this@MainActivity).apply {
                hint = "Chave Gemini API (opcional)"
                setText(unsavedApiKeyText ?: settings.geminiApiKey)
                textSize = 13.5f
                setTextColor(palette.textPrimary)
                setHintTextColor(palette.textSecondary)
                setSingleLine(true)
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                setPadding(dp(13), dp(10), dp(13), dp(10))
                background = GlassDrawables.glassPill(this@MainActivity, palette, selected = false, radiusDp = 14f)
            }
            apiKeyInput = keyEdit
            addView(keyEdit, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(10) })

            val btnRow = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.HORIZONTAL }
            btnRow.addView(
                glassButton("Salvar chave", palette, accent = true) {
                    val value = apiKeyInput?.text?.toString()?.trim() ?: ""
                    unsavedApiKeyText = null
                    apiStatusMessage = if (value.isEmpty()) "Chave removida — usando IA Local." else "Chave Gemini salva com sucesso!"
                    updateSettings { it.copy(geminiApiKey = value) }
                },
                LinearLayout.LayoutParams(0, dp(44), 1.3f).apply { marginEnd = dp(8) }
            )
            btnRow.addView(
                glassButton("Limpar", palette, accent = false) {
                    unsavedApiKeyText = null
                    apiKeyInput?.setText("")
                    apiStatusMessage = "Chave removida — usando IA Local."
                    updateSettings { it.copy(geminiApiKey = "") }
                },
                LinearLayout.LayoutParams(0, dp(44), 1f)
            )
            addView(btnRow)

            if (apiStatusMessage.isNotEmpty()) {
                addView(TextView(this@MainActivity).apply {
                    text = apiStatusMessage
                    textSize = 12f
                    setTextColor(palette.textPrimary)
                    setPadding(0, dp(8), 0, 0)
                })
            }
        }
    }

    private fun toggleRow(label: String, checked: Boolean, palette: GlassPalette, onChange: (Boolean) -> Unit): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(6), dp(2), dp(6))
            addView(
                TextView(this@MainActivity).apply {
                    text = label
                    textSize = 13.5f
                    setTextColor(palette.textPrimary)
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            addView(Switch(this@MainActivity).apply {
                isChecked = checked
                setOnCheckedChangeListener { _, isChecked -> onChange(isChecked) }
            })
        }
    }

    private fun sectionTitle(title: String, palette: GlassPalette): TextView = TextView(this).apply {
        text = title
        textSize = 11.5f
        letterSpacing = 0.06f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(palette.textSecondary)
        setPadding(0, 0, 0, dp(8))
    }

    private fun buildOptionRow(
        options: List<Pair<String, Boolean>>,
        palette: GlassPalette,
        onSelect: (Int) -> Unit
    ): View {
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        options.forEachIndexed { index, (label, selected) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 12f
                gravity = Gravity.CENTER
                maxLines = 1
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(if (selected) palette.textOnAccent else palette.textPrimary)
                setPadding(dp(6), dp(9), dp(6), dp(9))
                background = GlassDrawables.glassPill(this@MainActivity, palette, selected = selected)
                isClickable = true
                isFocusable = true
                setOnClickListener {
                    it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    onSelect(index)
                }
            }
            row.addView(
                chip,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = if (index < options.lastIndex) dp(6) else 0
                }
            )
        }
        return row
    }

    private fun buildFooter(palette: GlassPalette): TextView = TextView(this).apply {
        text = getString(R.string.instructions)
        textSize = 12f
        setLineSpacing(dp(3).toFloat(), 1f)
        setTextColor(palette.textSecondary)
        setPadding(dp(4), dp(2), dp(4), 0)
    }

    private fun isKeyboardEnabled(): Boolean {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        return imm.enabledInputMethodList.any { it.packageName == packageName }
    }

    private fun isKeyboardSelected(): Boolean {
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: return false
        return current.startsWith("$packageName/")
    }
}

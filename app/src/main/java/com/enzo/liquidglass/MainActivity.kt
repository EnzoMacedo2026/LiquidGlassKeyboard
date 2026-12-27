package com.enzo.liquidglass

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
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
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : Activity() {
    private lateinit var rootFrame: FrameLayout
    private lateinit var contentColumn: LinearLayout
    private var savedTestText: String = ""
    private var testInput: EditText? = null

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
            setPadding(dp(20), dp(22), dp(20), dp(28))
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
            val bottom = maxOf(sysBars.bottom, ime.bottom)
            view.setPadding(sysBars.left, sysBars.top, sysBars.right, bottom)
            insets
        }

        setContentView(rootFrame)
        renderScreen()
    }

    override fun onResume() {
        super.onResume()
        renderScreen()
    }

    private fun renderScreen() {
        savedTestText = testInput?.text?.toString() ?: savedTestText
        val palette = GlassPreferences.loadPalette(this)
        val activeTheme = GlassPreferences.getThemeId(this)
        val activeClarity = GlassPreferences.getClarity(this)

        applySystemBarAppearance(palette)
        rootFrame.background = GlassDrawables.auroraBackdrop(this, palette)
        contentColumn.removeAllViews()

        contentColumn.addView(buildHeader(palette))
        contentColumn.addView(buildStatusCard(palette))
        contentColumn.addView(buildKeyboardPreview(palette))
        contentColumn.addView(buildAppearanceCard(palette, activeTheme, activeClarity))
        contentColumn.addView(buildActionsSection(palette))
        contentColumn.addView(buildTestInputCard(palette))
        contentColumn.addView(buildFooter(palette))
    }

    private fun applySystemBarAppearance(palette: GlassPalette) {
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        val controller = WindowInsetsControllerCompat(window, rootFrame)
        controller.isAppearanceLightStatusBars = palette.isLight
        controller.isAppearanceLightNavigationBars = palette.isLight
    }

    private fun buildHeader(palette: GlassPalette): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(6), dp(2), dp(18))

            addView(
                TextView(this@MainActivity).apply {
                    text = "LG"
                    textSize = 18f
                    typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                    setTextColor(palette.textOnAccent)
                    gravity = Gravity.CENTER
                    background = GlassDrawables.glassKey(
                        context = this@MainActivity,
                        palette = palette,
                        special = false,
                        accent = true,
                        radiusDp = 16f
                    )
                },
                LinearLayout.LayoutParams(dp(48), dp(48)).apply {
                    marginEnd = dp(14)
                }
            )

            addView(
                LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    addView(TextView(this@MainActivity).apply {
                        text = getString(R.string.app_name)
                        textSize = 24f
                        typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
                        setTextColor(palette.textPrimary)
                    })
                    addView(TextView(this@MainActivity).apply {
                        text = getString(R.string.intro)
                        textSize = 13.5f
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
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = GlassDrawables.glassCard(this@MainActivity, palette, radiusDp = 20f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(
                View(this@MainActivity).apply {
                    background = GlassDrawables.statusDot(statusColor)
                },
                LinearLayout.LayoutParams(dp(10), dp(10)).apply {
                    marginEnd = dp(12)
                }
            )

            addView(
                TextView(this@MainActivity).apply {
                    text = statusTitle
                    textSize = 13.5f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setTextColor(palette.textPrimary)
                },
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )

            addView(TextView(this@MainActivity).apply {
                text = "v0.1.0"
                textSize = 11f
                setTextColor(palette.textSecondary)
                setPadding(dp(9), dp(3), dp(9), dp(3))
                background = GlassDrawables.glassPill(this@MainActivity, palette, selected = false)
            })
        }
    }

    private fun buildKeyboardPreview(palette: GlassPalette): View {
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(10), dp(12), dp(12))
            background = GlassDrawables.glassPanel(this@MainActivity, palette, radiusDp = 24f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }
        }

        val topBar = FrameLayout(this).apply {
            setPadding(dp(6), dp(0), dp(6), dp(8))
        }
        topBar.addView(
            TextView(this).apply {
                text = getString(R.string.preview_label)
                textSize = 10f
                letterSpacing = 0.08f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(palette.textSecondary)
            },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.START or Gravity.CENTER_VERTICAL
            )
        )
        topBar.addView(
            View(this).apply {
                background = GlassDrawables.handleBar(this@MainActivity, palette.handleColor)
            },
            FrameLayout.LayoutParams(dp(34), dp(3), Gravity.CENTER)
        )
        topBar.addView(
            TextView(this).apply {
                text = palette.id.displayName
                textSize = 10f
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(palette.textPrimary)
            },
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.END or Gravity.CENTER_VERTICAL
            )
        )
        wrapper.addView(topBar)

        val previewRows = listOf(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            listOf("⇧", "z", "x", "c", "v", "b", "n", "m", "⌫"),
            listOf("?123", "Português", ".", "↵")
        )

        previewRows.forEachIndexed { idx, keys ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                if (idx == 1) setPadding(dp(11), 0, dp(11), 0)
            }
            val rowParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(30)
            ).apply {
                if (idx < previewRows.lastIndex) bottomMargin = dp(4)
            }

            keys.forEach { label ->
                val isSpace = label == "Português"
                val isEnter = label == "↵"
                val isSpecial = label in setOf("⇧", "⌫", "?123", "↵")
                val keyView = TextView(this).apply {
                    text = label
                    textSize = when {
                        isSpace -> 9.5f
                        isSpecial -> 10f
                        else -> 12f
                    }
                    gravity = Gravity.CENTER
                    setTextColor(
                        when {
                            isEnter -> palette.textOnAccent
                            isSpace -> palette.textSecondary
                            else -> palette.textPrimary
                        }
                    )
                    background = GlassDrawables.glassKey(
                        context = this@MainActivity,
                        palette = palette,
                        special = isSpecial && !isSpace,
                        accent = isEnter,
                        radiusDp = 9f
                    )
                }
                val weight = when (label) {
                    "Português" -> 4.4f
                    "?123", "⇧", "⌫", "↵" -> 1.45f
                    else -> 1f
                }
                row.addView(
                    keyView,
                    LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight).apply {
                        setMargins(dp(2), 0, dp(2), 0)
                    }
                )
            }
            wrapper.addView(row, rowParams)
        }

        return wrapper
    }

    private fun buildAppearanceCard(
        palette: GlassPalette,
        activeTheme: GlassThemeId,
        activeClarity: GlassClarity
    ): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(16))
            background = GlassDrawables.glassCard(this@MainActivity, palette, radiusDp = 22f)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(sectionTitle(getString(R.string.section_theme), palette))
            addView(buildOptionRow(
                options = GlassThemeId.entries.map { it.displayName to (it == activeTheme) },
                palette = palette,
                onSelect = { index ->
                    GlassPreferences.setThemeId(this@MainActivity, GlassThemeId.entries[index])
                    renderScreen()
                }
            ))

            addView(sectionTitle(getString(R.string.section_clarity), palette).apply {
                setPadding(0, dp(14), 0, dp(8))
            })
            addView(buildOptionRow(
                options = GlassClarity.entries.map { it.displayName to (it == activeClarity) },
                palette = palette,
                onSelect = { index ->
                    GlassPreferences.setClarity(this@MainActivity, GlassClarity.entries[index])
                    renderScreen()
                }
            ))
        }
    }

    private fun sectionTitle(title: String, palette: GlassPalette): TextView = TextView(this).apply {
        text = title
        textSize = 12f
        letterSpacing = 0.05f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(palette.textSecondary)
        setPadding(0, 0, 0, dp(8))
    }

    private fun buildOptionRow(
        options: List<Pair<String, Boolean>>,
        palette: GlassPalette,
        onSelect: (Int) -> Unit
    ): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        options.forEachIndexed { index, (label, selected) ->
            val chip = TextView(this).apply {
                text = label
                textSize = 13f
                gravity = Gravity.CENTER
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                setTextColor(if (selected) palette.textOnAccent else palette.textPrimary)
                setPadding(dp(8), dp(10), dp(8), dp(10))
                background = GlassDrawables.glassPill(
                    context = this@MainActivity,
                    palette = palette,
                    selected = selected
                )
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
                    marginEnd = if (index < options.lastIndex) dp(8) else 0
                }
            )
        }
        return row
    }

    private fun buildActionsSection(palette: GlassPalette): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(14) }

            addView(glassButton(
                label = getString(R.string.enable_keyboard),
                palette = palette,
                accent = true
            ) {
                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
            })

            addView(glassButton(
                label = getString(R.string.choose_keyboard),
                palette = palette,
                accent = false
            ) {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showInputMethodPicker()
            })
        }
    }

    private fun glassButton(
        label: String,
        palette: GlassPalette,
        accent: Boolean,
        action: () -> Unit
    ): Button = Button(this).apply {
        text = label
        isAllCaps = false
        textSize = 15f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(if (accent) palette.textOnAccent else palette.textPrimary)
        stateListAnimator = null
        background = GlassDrawables.glassKey(
            context = this@MainActivity,
            palette = palette,
            special = !accent,
            accent = accent,
            radiusDp = 18f
        )
        setOnClickListener {
            it.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            action()
        }
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            dp(54)
        ).apply {
            bottomMargin = if (accent) dp(10) else 0
        }
    }

    private fun buildTestInputCard(palette: GlassPalette): View {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(16))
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
                textSize = 14.5f
                setTextColor(palette.textPrimary)
                setHintTextColor(palette.textSecondary)
                setSingleLine(true)
                imeOptions = EditorInfo.IME_ACTION_DONE
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = GlassDrawables.glassPill(
                    context = this@MainActivity,
                    palette = palette,
                    selected = false,
                    radiusDp = 14f
                )
            }
            testInput = editText
            addView(
                editText,
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                )
            )
        }
    }

    private fun buildFooter(palette: GlassPalette): TextView = TextView(this).apply {
        text = getString(R.string.instructions)
        textSize = 12.5f
        setLineSpacing(dp(3).toFloat(), 1f)
        setTextColor(palette.textSecondary)
        setPadding(dp(4), dp(2), dp(4), 0)
    }

    private fun isKeyboardEnabled(): Boolean {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val targetPackage = packageName
        return imm.enabledInputMethodList.any { it.packageName == targetPackage }
    }

    private fun isKeyboardSelected(): Boolean {
        val current = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.DEFAULT_INPUT_METHOD
        ) ?: return false
        return current.startsWith("$packageName/")
    }
}

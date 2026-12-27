package com.enzo.liquidglass

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout

class LiquidKeyboardService : InputMethodService() {
    private var shifted = false
    private var symbols = false
    private var keyboardRoot: LinearLayout? = null

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onEvaluateFullscreenMode() = false

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        shifted = false
        applyBlurIfAvailable()
        rebuildKeyboard()
    }

    override fun onCreateInputView(): View {
        keyboardRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(5), dp(9), dp(5), dp(9))
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat()
                setColor(Color.argb(218, 27, 29, 43))
                setStroke(dp(1), Color.argb(95, 255, 255, 255))
            }
        }
        rebuildKeyboard()
        return keyboardRoot!!
    }

    private fun applyBlurIfAvailable() {
        if (Build.VERSION.SDK_INT >= 31) {
            try { window?.window?.setBackgroundBlurRadius(dp(24)) }
            catch (_: Exception) { /* Blur depende do fabricante e da janela IME. */ }
        }
    }

    private fun rebuildKeyboard() {
        val root = keyboardRoot ?: return
        root.removeAllViews()
        val rows = if (symbols) listOf(
            listOf("1","2","3","4","5","6","7","8","9","0"),
            listOf("@","#","$","%","&","-","+","(",")","/"),
            listOf("=","_","!","?","'","\"",";",":","⌫"),
            listOf("ABC",",","🌐","espaço",".","↵")
        ) else listOf(
            listOf("q","w","e","r","t","y","u","i","o","p"),
            listOf("a","s","d","f","g","h","j","k","l"),
            listOf("⇧","z","x","c","v","b","n","m","⌫"),
            listOf("?123",",","🌐","espaço",".","↵")
        )
        rows.forEach { addRow(root, it) }
    }

    private fun addRow(root: LinearLayout, keys: List<String>) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val rowParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(49)
        ).apply { bottomMargin = dp(5) }
        root.addView(row, rowParams)

        keys.forEach { key ->
            val special = key in listOf("⇧","⌫","↵","?123","ABC","🌐")
            val button = Button(this).apply {
                text = when (key) {
                    "espaço" -> " "
                    else -> if (shifted && key.length == 1 && key[0].isLetter()) key.uppercase() else key
                }
                textSize = if (key == "espaço") 12f else if (special) 14f else 17f
                isAllCaps = false
                setTextColor(Color.WHITE)
                stateListAnimator = null
                minWidth = 0
                minimumWidth = 0
                setPadding(dp(1), 0, dp(1), 0)
                background = GradientDrawable().apply {
                    cornerRadius = dp(11).toFloat()
                    setColor(if (special) Color.argb(105,157,143,255) else Color.argb(67,255,255,255))
                    setStroke(dp(1), Color.argb(85,255,255,255))
                }
                setOnClickListener { handleKey(key) }
            }
            val weight = when (key) {
                "espaço" -> 2.8f
                "⇧","⌫","↵","?123","ABC","🌐" -> 1.35f
                else -> 1f
            }
            row.addView(button, LinearLayout.LayoutParams(0, dp(46), weight).apply {
                setMargins(dp(2), 0, dp(2), 0)
            })
        }
    }

    private fun handleKey(key: String) {
        val ic: InputConnection = currentInputConnection ?: return
        when (key) {
            "⇧" -> { shifted = !shifted; rebuildKeyboard() }
            "?123", "ABC" -> { symbols = !symbols; shifted = false; rebuildKeyboard() }
            "🌐" -> (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showInputMethodPicker()
            "⌫" -> ic.deleteSurroundingText(1, 0)
            "↵" -> {
                val action = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
                if (action != null && action != EditorInfo.IME_ACTION_NONE &&
                    action != EditorInfo.IME_ACTION_UNSPECIFIED) ic.performEditorAction(action)
                else ic.commitText("\n", 1)
            }
            "espaço" -> ic.commitText(" ", 1)
            else -> {
                val output = if (shifted && key.length == 1 && key[0].isLetter()) key.uppercase() else key
                ic.commitText(output, 1)
                if (shifted) { shifted = false; rebuildKeyboard() }
            }
        }
    }
}

package com.enzo.liquidglass

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(32), dp(24), dp(24))
            setBackgroundColor(Color.rgb(245, 243, 255))
        }
        root.addView(TextView(this).apply {
            text = "Liquid Glass Keyboard"
            textSize = 26f
            setTextColor(Color.rgb(35, 31, 55))
            typeface = Typeface.DEFAULT_BOLD
        })
        root.addView(TextView(this).apply {
            text = getString(R.string.intro)
            textSize = 15f
            setTextColor(Color.rgb(90, 85, 110))
            setPadding(0, dp(10), 0, dp(22))
        })
        root.addView(actionButton(getString(R.string.enable_keyboard)) {
            startActivity(Intent("android.settings.INPUT_METHOD_SETTINGS"))
        })
        root.addView(actionButton(getString(R.string.choose_keyboard)) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                .showInputMethodPicker()
        })
        root.addView(TextView(this).apply {
            text = getString(R.string.instructions)
            textSize = 14f
            setTextColor(Color.rgb(75, 70, 95))
            setPadding(0, dp(24), 0, 0)
        })
        setContentView(root)
    }

    private fun actionButton(label: String, action: () -> Unit) =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 15f
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.rgb(105, 86, 210))
            }
            setOnClickListener { action() }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(54)
            ).apply { bottomMargin = dp(12) }
        }
}

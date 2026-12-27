package com.enzo.liquidglass

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable

object GlassDrawables {
    private fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)

    private fun dpF(context: Context, value: Float): Float =
        value * context.resources.displayMetrics.density

    /**
     * Multi-layer floating glass panel with outer shadow, gradient body,
     * top specular light strip, and crisp crystalline border.
     */
    fun glassPanel(context: Context, palette: GlassPalette, radiusDp: Float = 26f): Drawable {
        val radius = dpF(context, radiusDp)
        val stroke = dp(context, 1f)
        val shadowInset = dp(context, 1f)

        val shadow = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius + dpF(context, 1f)
            setColor(palette.panelShadow)
        }

        val body = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(palette.panelTop, palette.panelBottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setStroke(stroke, palette.panelBorder)
        }

        val specular = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(palette.panelHighlight, Color.TRANSPARENT)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }

        return LayerDrawable(arrayOf(shadow, body, specular)).apply {
            setLayerInset(1, 0, 0, 0, shadowInset)
            setLayerInset(2, stroke, stroke, stroke, dp(context, 48f))
        }
    }

    /**
     * Glass card drawable used in MainActivity.
     */
    fun glassCard(
        context: Context,
        palette: GlassPalette,
        radiusDp: Float = 22f,
        strokeWidthDp: Float = 1f,
        overrideStrokeColor: Int? = null
    ): Drawable {
        val radius = dpF(context, radiusDp)
        val stroke = dp(context, strokeWidthDp)
        val body = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(palette.cardTop, palette.cardBottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setStroke(stroke, overrideStrokeColor ?: palette.cardBorder)
        }

        val highlightAlpha = if (palette.isLight) 150 else 56
        val highlight = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(highlightAlpha, 255, 255, 255), Color.TRANSPARENT)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }

        return LayerDrawable(arrayOf(body, highlight)).apply {
            setLayerInset(1, stroke, stroke, stroke, dp(context, 36f))
        }
    }

    /**
     * Interactive liquid glass key with recessed lip, specular sheen,
     * and bright pressed state.
     */
    fun glassKey(
        context: Context,
        palette: GlassPalette,
        special: Boolean = false,
        accent: Boolean = false,
        radiusDp: Float = 13f
    ): Drawable {
        val normal = buildKeyLayer(context, palette, special, accent, pressed = false, radiusDp = radiusDp)
        val pressed = buildKeyLayer(context, palette, special, accent, pressed = true, radiusDp = radiusDp)
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    private fun buildKeyLayer(
        context: Context,
        palette: GlassPalette,
        special: Boolean,
        accent: Boolean,
        pressed: Boolean,
        radiusDp: Float
    ): Drawable {
        val radius = dpF(context, radiusDp)
        val stroke = dp(context, if (pressed) 1.25f else 0.9f)
        val lipOffset = dp(context, if (pressed) 0.5f else 1.5f)

        val topColor = when {
            accent && pressed -> palette.accentPressedTop
            accent -> palette.accentTop
            special && pressed -> palette.specialPressedTop
            special -> palette.specialTop
            pressed -> palette.keyPressedTop
            else -> palette.keyTop
        }
        val bottomColor = when {
            accent && pressed -> palette.accentPressedBottom
            accent -> palette.accentBottom
            special && pressed -> palette.specialPressedBottom
            special -> palette.specialBottom
            pressed -> palette.keyPressedBottom
            else -> palette.keyBottom
        }
        val borderColor = when {
            accent -> palette.accentBorder
            pressed -> palette.keyPressedBorder
            else -> palette.keyBorder
        }

        val lip = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(if (pressed) Color.TRANSPARENT else palette.keyLip)
        }

        val face = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(topColor, bottomColor)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setStroke(stroke, borderColor)
        }

        val sheenAlpha = when {
            pressed -> if (palette.isLight) 190 else 120
            accent -> 95
            else -> if (palette.isLight) 170 else 64
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(sheenAlpha, 255, 255, 255), Color.TRANSPARENT)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(radius, radius, radius, radius, radius * 0.4f, radius * 0.4f, radius * 0.4f, radius * 0.4f)
        }

        return LayerDrawable(arrayOf(lip, face, sheen)).apply {
            setLayerInset(0, 0, lipOffset, 0, 0)
            setLayerInset(1, 0, 0, 0, lipOffset)
            setLayerInset(2, stroke, stroke, stroke, dp(context, 22f) + lipOffset)
        }
    }

    /**
     * Pill-shaped glass drawable for theme chips, top handle, and action badges.
     */
    fun glassPill(
        context: Context,
        palette: GlassPalette,
        selected: Boolean = false,
        radiusDp: Float = 999f
    ): Drawable {
        val radius = dpF(context, radiusDp)
        val stroke = dp(context, if (selected) 1.2f else 0.9f)

        val normal = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (selected) intArrayOf(palette.accentTop, palette.accentBottom)
            else intArrayOf(palette.keyTop, palette.keyBottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setStroke(stroke, if (selected) palette.accentBorder else palette.keyBorder)
        }

        val pressed = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (selected) intArrayOf(palette.accentPressedTop, palette.accentPressedBottom)
            else intArrayOf(palette.keyPressedTop, palette.keyPressedBottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setStroke(stroke, if (selected) palette.accentBorder else palette.keyPressedBorder)
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    /**
     * Ambient layered gradient backdrop for MainActivity so translucent glass cards pop.
     */
    fun auroraBackdrop(context: Context, palette: GlassPalette): Drawable {
        val baseRadius = context.resources.displayMetrics.widthPixels.toFloat().coerceAtLeast(720f)

        val base = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(palette.appBgBase)
        }

        val glowTopLeft = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = baseRadius * 0.92f
            setGradientCenter(0.12f, 0.06f)
            colors = intArrayOf(palette.appGlowA, Color.TRANSPARENT)
        }

        val glowRight = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = baseRadius * 1.02f
            setGradientCenter(0.94f, 0.42f)
            colors = intArrayOf(palette.appGlowB, Color.TRANSPARENT)
        }

        val glowBottom = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = baseRadius * 0.88f
            setGradientCenter(0.24f, 0.95f)
            colors = intArrayOf(palette.appGlowC, Color.TRANSPARENT)
        }

        return LayerDrawable(arrayOf(base, glowTopLeft, glowRight, glowBottom))
    }

    /**
     * Simple solid rounded dot drawable for status indicators.
     */
    fun statusDot(color: Int): Drawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    /**
     * Rounded translucent bar for the drag/glass handle at top of the keyboard.
     */
    fun handleBar(context: Context, color: Int): Drawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(context, 4f)
        setColor(color)
    }
}

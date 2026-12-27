package com.enzo.liquidglass

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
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
     * Smoked frosted squircle keyboard panel matching the reference image:
     * deep outer shadow, subtle translucent slate body, diffuse violet/cyan aura
     * behind the center, soft top specular sheen, and an iridescent gradient edge.
     */
    fun glassPanel(context: Context, palette: GlassPalette, radiusDp: Float = 32f): Drawable {
        return ReferenceGlassPanelDrawable(
            palette = palette,
            cornerRadiusPx = dpF(context, radiusDp),
            strokeWidthPx = dpF(context, 1.3f),
            glowWidthPx = dpF(context, 3.2f)
        )
    }

    /**
     * Iridescent pill container around the 5 circular toolbar icons, matching the
     * signature glowing capsule in the reference screenshot.
     */
    fun iridescentPillBar(context: Context, palette: GlassPalette): Drawable {
        return IridescentPillDrawable(
            fillColor = palette.pillBg,
            borderColors = palette.pillBorderColors,
            strokeWidthPx = dpF(context, 1.35f),
            glowWidthPx = dpF(context, 3.0f)
        )
    }

    /**
     * Dark circular button container inside the iridescent toolbar pill.
     */
    fun pillCircleButton(context: Context, palette: GlassPalette, active: Boolean = false): Drawable {
        val normal = if (active) {
            GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(palette.accentTop, palette.accentBottom)
            ).apply {
                shape = GradientDrawable.OVAL
                setStroke(dp(context, 0.9f), palette.accentBorder)
            }
        } else {
            GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(palette.pillCircleBg)
            }
        }

        val pressed = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(palette.pillCirclePressedBg)
            setStroke(dp(context, 0.8f), palette.keyPressedBorder)
        }

        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    /**
     * Clean smoked glass rounded key matching Samsung Keyboard + reference image.
     */
    fun glassKey(
        context: Context,
        palette: GlassPalette,
        special: Boolean = false,
        accent: Boolean = false,
        radiusDp: Float = 11f
    ): Drawable {
        val normal = buildKeyDrawable(context, palette, special, accent, pressed = false, radiusDp = radiusDp)
        val pressed = buildKeyDrawable(context, palette, special, accent, pressed = true, radiusDp = radiusDp)
        return StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_pressed), pressed)
            addState(intArrayOf(), normal)
        }
    }

    private fun buildKeyDrawable(
        context: Context,
        palette: GlassPalette,
        special: Boolean,
        accent: Boolean,
        pressed: Boolean,
        radiusDp: Float
    ): Drawable {
        val radius = dpF(context, radiusDp)
        val stroke = dp(context, if (pressed || accent) 1.0f else 0.7f)

        val top = when {
            accent && pressed -> palette.accentPressedTop
            accent -> palette.accentTop
            special && pressed -> palette.specialPressedBg
            special -> palette.specialKeyBg
            pressed -> palette.keyPressedBg
            else -> palette.keyBg
        }
        val bottom = when {
            accent && pressed -> palette.accentPressedBottom
            accent -> palette.accentBottom
            special && pressed -> palette.specialPressedBg
            special -> palette.specialKeyBgBottom
            pressed -> palette.keyPressedBgBottom
            else -> palette.keyBgBottom
        }
        val borderColor = when {
            accent -> palette.accentBorder
            pressed -> palette.keyPressedBorder
            else -> palette.keyBorder
        }

        val body = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(top, bottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setStroke(stroke, borderColor)
        }

        val sheenAlpha = when {
            accent -> 58
            pressed -> if (palette.isLight) 170 else 54
            else -> Color.alpha(palette.keySheen)
        }
        val sheen = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(sheenAlpha, 255, 255, 255), Color.TRANSPARENT)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }

        return LayerDrawable(arrayOf(body, sheen)).apply {
            setLayerInset(1, stroke, stroke, stroke, dp(context, 18f))
        }
    }

    /**
     * Frosted glass card drawable used in MainActivity and overlay panels.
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

        val highlightAlpha = if (palette.isLight) 130 else 28
        val highlight = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.argb(highlightAlpha, 255, 255, 255), Color.TRANSPARENT)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
        }

        return LayerDrawable(arrayOf(body, highlight)).apply {
            setLayerInset(1, stroke, stroke, stroke, dp(context, 28f))
        }
    }

    /**
     * Pill-shaped selectable glass chip.
     */
    fun glassPill(
        context: Context,
        palette: GlassPalette,
        selected: Boolean = false,
        radiusDp: Float = 999f
    ): Drawable {
        val radius = dpF(context, radiusDp)
        val stroke = dp(context, if (selected) 1.15f else 0.8f)

        val normal = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (selected) intArrayOf(palette.accentTop, palette.accentBottom)
            else intArrayOf(palette.keyBg, palette.keyBgBottom)
        ).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setStroke(stroke, if (selected) palette.accentBorder else palette.keyBorder)
        }

        val pressed = GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (selected) intArrayOf(palette.accentPressedTop, palette.accentPressedBottom)
            else intArrayOf(palette.keyPressedBg, palette.keyPressedBgBottom)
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
     * Floating glass popup used for accent/long-press pickers and key preview.
     */
    fun popupGlass(context: Context, palette: GlassPalette, radiusDp: Float = 16f): Drawable {
        val radius = dpF(context, radiusDp)
        val stroke = dp(context, 1.2f)
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radius
            setColor(palette.popupBg)
            setStroke(stroke, palette.popupBorder)
        }
    }

    /**
     * Ambient dark/light aurora backdrop for MainActivity.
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
            gradientRadius = baseRadius * 0.9f
            setGradientCenter(0.14f, 0.08f)
            colors = intArrayOf(palette.appGlowA, Color.TRANSPARENT)
        }
        val glowRight = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = baseRadius * 0.96f
            setGradientCenter(0.92f, 0.44f)
            colors = intArrayOf(palette.appGlowB, Color.TRANSPARENT)
        }
        val glowBottom = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            gradientType = GradientDrawable.RADIAL_GRADIENT
            gradientRadius = baseRadius * 0.85f
            setGradientCenter(0.28f, 0.94f)
            colors = intArrayOf(palette.appGlowC, Color.TRANSPARENT)
        }
        return LayerDrawable(arrayOf(base, glowTopLeft, glowRight, glowBottom))
    }

    fun statusDot(color: Int): Drawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
    }

    fun handleBar(context: Context, color: Int): Drawable = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = dpF(context, 4f)
        setColor(color)
    }
}

private class ReferenceGlassPanelDrawable(
    private val palette: GlassPalette,
    private val cornerRadiusPx: Float,
    private val strokeWidthPx: Float,
    private val glowWidthPx: Float
) : Drawable() {
    private val rect = RectF()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val auraPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPx
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = glowWidthPx
    }
    private var alphaValue = 255

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        val inset = glowWidthPx * 0.7f
        rect.set(
            bounds.left + inset,
            bounds.top + inset,
            bounds.right - inset,
            bounds.bottom - inset
        )

        val clipPath = android.graphics.Path().apply {
            addRoundRect(rect, cornerRadiusPx, cornerRadiusPx, android.graphics.Path.Direction.CW)
        }

        // Base smoked slate gradient body
        fillPaint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            intArrayOf(palette.panelTop, palette.panelMid, palette.panelBottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, fillPaint)

        // Internal diffuse iridescent auras (matching the reference's center & edge glow)
        canvas.save()
        canvas.clipPath(clipPath)

        auraPaint.shader = RadialGradient(
            rect.centerX() - w * 0.24f, rect.top + h * 0.28f, w * 0.48f,
            intArrayOf(palette.panelAuraLeft, Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, auraPaint)

        auraPaint.shader = RadialGradient(
            rect.centerX(), rect.top + h * 0.52f, w * 0.54f,
            intArrayOf(palette.panelAuraCenter, Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, auraPaint)

        auraPaint.shader = RadialGradient(
            rect.centerX() + w * 0.26f, rect.bottom - h * 0.14f, w * 0.46f,
            intArrayOf(palette.panelAuraRight, Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect, auraPaint)

        // Soft top glass specular sheen
        val sheenAlpha = if (palette.isLight) 115 else 34
        sheenPaint.shader = LinearGradient(
            rect.left, rect.top, rect.left, rect.top + h * 0.22f,
            intArrayOf(Color.argb(sheenAlpha, 255, 255, 255), Color.TRANSPARENT),
            null, Shader.TileMode.CLAMP
        )
        canvas.drawRect(rect.left, rect.top, rect.right, rect.top + h * 0.22f, sheenPaint)

        canvas.restore()

        // Outer soft iridescent halo stroke
        val glowColors = palette.panelBorderColors.map {
            Color.argb((Color.alpha(it) * 0.30f).toInt(), Color.red(it), Color.green(it), Color.blue(it))
        }.toIntArray()
        glowPaint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            glowColors, null, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, glowPaint)

        // Crisp iridescent rim border
        borderPaint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            palette.panelBorderColors, null, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, cornerRadiusPx, cornerRadiusPx, borderPaint)
    }

    override fun setAlpha(alpha: Int) {
        alphaValue = alpha
        fillPaint.alpha = alpha
        borderPaint.alpha = alpha
        glowPaint.alpha = alpha
        auraPaint.alpha = alpha
        sheenPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        borderPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

private class IridescentPillDrawable(
    private val fillColor: Int,
    private val borderColors: IntArray,
    private val strokeWidthPx: Float,
    private val glowWidthPx: Float
) : Drawable() {
    private val rect = RectF()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = fillColor
        style = Paint.Style.FILL
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = glowWidthPx
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPx
    }

    override fun draw(canvas: Canvas) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        if (w <= 0f || h <= 0f) return

        val inset = glowWidthPx * 0.65f
        rect.set(
            bounds.left + inset,
            bounds.top + inset,
            bounds.right - inset,
            bounds.bottom - inset
        )
        val radius = rect.height() / 2f

        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        val glowColors = borderColors.map {
            Color.argb((Color.alpha(it) * 0.34f).toInt(), Color.red(it), Color.green(it), Color.blue(it))
        }.toIntArray()
        glowPaint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            glowColors, null, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, glowPaint)

        borderPaint.shader = LinearGradient(
            rect.left, rect.top, rect.right, rect.bottom,
            borderColors, null, Shader.TileMode.CLAMP
        )
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        glowPaint.alpha = alpha
        borderPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        borderPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

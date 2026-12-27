package com.enzo.liquidglass

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable

enum class GlassIconType {
    AI_SPARKLE,
    CLIPBOARD,
    EMOJI_STICKER,
    SETTINGS_GEARS,
    MORE_VERTICAL,
    SHIFT,
    SHIFT_ACTIVE,
    CAPS_LOCK,
    BACKSPACE,
    ENTER,
    SEARCH,
    SEND,
    NEXT,
    DONE,
    ELLIPSIS,
    BACK_ARROW,
    CLOSE,
    UNDO,
    REDO,
    COPY,
    PASTE,
    CUT,
    PIN,
    TRASH,
    ONE_HAND,
    NUMPAD,
    TEXT_EDIT,
    GLOBE
}

/**
 * Crisp stroke-based vector icons drawn on Canvas to match the thin white line
 * aesthetic in the reference screenshot (no blurry emojis or external assets).
 */
class GlassIconDrawable(
    private val type: GlassIconType,
    private var tintColor: Int
) : Drawable() {

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        color = tintColor
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = tintColor
    }

    override fun draw(canvas: Canvas) {
        val size = minOf(bounds.width(), bounds.height()).toFloat()
        if (size <= 0f) return

        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        val s = size / 24f // 24x24 virtual viewBox

        strokePaint.color = tintColor
        fillPaint.color = tintColor
        strokePaint.strokeWidth = (1.65f * s).coerceAtLeast(1.2f)

        canvas.save()
        canvas.translate(cx - 12f * s, cy - 12f * s)
        canvas.scale(s, s)

        when (type) {
            GlassIconType.AI_SPARKLE -> drawAiSparkle(canvas)
            GlassIconType.CLIPBOARD -> drawClipboard(canvas)
            GlassIconType.EMOJI_STICKER -> drawEmojiSticker(canvas)
            GlassIconType.SETTINGS_GEARS -> drawSettingsGears(canvas)
            GlassIconType.MORE_VERTICAL -> drawMoreVertical(canvas)
            GlassIconType.SHIFT -> drawShift(canvas, filled = false, capsLock = false)
            GlassIconType.SHIFT_ACTIVE -> drawShift(canvas, filled = true, capsLock = false)
            GlassIconType.CAPS_LOCK -> drawShift(canvas, filled = true, capsLock = true)
            GlassIconType.BACKSPACE -> drawBackspace(canvas)
            GlassIconType.ENTER -> drawEnter(canvas)
            GlassIconType.SEARCH -> drawSearch(canvas)
            GlassIconType.SEND -> drawSend(canvas)
            GlassIconType.NEXT -> drawNext(canvas)
            GlassIconType.DONE -> drawDone(canvas)
            GlassIconType.ELLIPSIS -> drawEllipsis(canvas)
            GlassIconType.BACK_ARROW -> drawBackArrow(canvas)
            GlassIconType.CLOSE -> drawClose(canvas)
            GlassIconType.UNDO -> drawUndo(canvas, mirrored = false)
            GlassIconType.REDO -> drawUndo(canvas, mirrored = true)
            GlassIconType.COPY -> drawCopy(canvas)
            GlassIconType.PASTE -> drawClipboard(canvas)
            GlassIconType.CUT -> drawCut(canvas)
            GlassIconType.PIN -> drawPin(canvas)
            GlassIconType.TRASH -> drawTrash(canvas)
            GlassIconType.ONE_HAND -> drawOneHand(canvas)
            GlassIconType.NUMPAD -> drawNumpad(canvas)
            GlassIconType.TEXT_EDIT -> drawTextEdit(canvas)
            GlassIconType.GLOBE -> drawGlobe(canvas)
        }

        canvas.restore()
    }

    private fun drawStar4(canvas: Canvas, cx: Float, cy: Float, r: Float, inner: Float, fill: Boolean) {
        val path = Path().apply {
            moveTo(cx, cy - r)
            quadTo(cx + inner, cy - inner, cx + r, cy)
            quadTo(cx + inner, cy + inner, cx, cy + r)
            quadTo(cx - inner, cy + inner, cx - r, cy)
            quadTo(cx - inner, cy - inner, cx, cy - r)
            close()
        }
        canvas.drawPath(path, if (fill) fillPaint else strokePaint)
    }

    private fun drawAiSparkle(canvas: Canvas) {
        drawStar4(canvas, 13.5f, 12.2f, 6.8f, 1.3f, fill = false)
        drawStar4(canvas, 6.2f, 7.2f, 2.8f, 0.55f, fill = true)
        drawStar4(canvas, 7.2f, 17.5f, 1.8f, 0.35f, fill = true)
    }

    private fun drawClipboard(canvas: Canvas) {
        canvas.drawRoundRect(RectF(6f, 5.5f, 18f, 20f), 2.2f, 2.2f, strokePaint)
        canvas.drawRoundRect(RectF(9.2f, 3.6f, 14.8f, 7.1f), 1.3f, 1.3f, strokePaint)
        canvas.drawLine(9f, 10.6f, 15f, 10.6f, strokePaint)
        canvas.drawLine(9f, 13.8f, 15f, 13.8f, strokePaint)
        canvas.drawLine(9f, 17f, 13f, 17f, strokePaint)
    }

    private fun drawEmojiSticker(canvas: Canvas) {
        val body = Path().apply {
            moveTo(5.8f, 5.8f)
            lineTo(18.2f, 5.8f)
            quadTo(19.6f, 5.8f, 19.6f, 7.2f)
            lineTo(19.6f, 14.2f)
            lineTo(14.2f, 19.6f)
            lineTo(7.2f, 19.6f)
            quadTo(5.8f, 19.6f, 5.8f, 18.2f)
            lineTo(5.8f, 7.2f)
            quadTo(5.8f, 5.8f, 5.8f, 5.8f)
            close()
        }
        canvas.drawPath(body, strokePaint)
        // Folded corner
        val fold = Path().apply {
            moveTo(14.2f, 19.6f)
            lineTo(14.2f, 15.2f)
            quadTo(14.2f, 14.2f, 15.2f, 14.2f)
            lineTo(19.6f, 14.2f)
        }
        canvas.drawPath(fold, strokePaint)
        // Smile
        val smile = Path().apply {
            moveTo(8.8f, 11.4f)
            quadTo(12.2f, 14.8f, 15.8f, 11.4f)
        }
        canvas.drawPath(smile, strokePaint)
    }

    private fun drawGear(canvas: Canvas, cx: Float, cy: Float, rOuter: Float, rInner: Float, teeth: Int) {
        val path = Path()
        val step = (Math.PI * 2.0) / teeth
        for (i in 0 until teeth) {
            val a0 = i * step
            val a1 = a0 + step * 0.28
            val a2 = a0 + step * 0.50
            val a3 = a0 + step * 0.78
            val x0 = cx + (Math.cos(a0) * rInner).toFloat()
            val y0 = cy + (Math.sin(a0) * rInner).toFloat()
            if (i == 0) path.moveTo(x0, y0) else path.lineTo(x0, y0)
            path.lineTo(cx + (Math.cos(a1) * rOuter).toFloat(), cy + (Math.sin(a1) * rOuter).toFloat())
            path.lineTo(cx + (Math.cos(a2) * rOuter).toFloat(), cy + (Math.sin(a2) * rOuter).toFloat())
            path.lineTo(cx + (Math.cos(a3) * rInner).toFloat(), cy + (Math.sin(a3) * rInner).toFloat())
        }
        path.close()
        val prev = strokePaint.strokeWidth
        strokePaint.strokeWidth = prev * 0.85f
        canvas.drawPath(path, strokePaint)
        canvas.drawCircle(cx, cy, rInner * 0.45f, strokePaint)
        strokePaint.strokeWidth = prev
    }

    private fun drawSettingsGears(canvas: Canvas) {
        drawGear(canvas, 9.4f, 9.2f, 4.3f, 3.0f, 6)
        drawGear(canvas, 15.4f, 15.2f, 4.3f, 3.0f, 6)
    }

    private fun drawMoreVertical(canvas: Canvas) {
        canvas.drawCircle(12f, 6.2f, 1.45f, fillPaint)
        canvas.drawCircle(12f, 12f, 1.45f, fillPaint)
        canvas.drawCircle(12f, 17.8f, 1.45f, fillPaint)
    }

    private fun drawEllipsis(canvas: Canvas) {
        canvas.drawCircle(6.8f, 12f, 1.35f, fillPaint)
        canvas.drawCircle(12f, 12f, 1.35f, fillPaint)
        canvas.drawCircle(17.2f, 12f, 1.35f, fillPaint)
    }

    private fun drawShift(canvas: Canvas, filled: Boolean, capsLock: Boolean) {
        val path = Path().apply {
            moveTo(12f, 5.2f)
            lineTo(19.2f, 12.6f)
            lineTo(15.2f, 12.6f)
            lineTo(15.2f, 17.5f)
            lineTo(8.8f, 17.5f)
            lineTo(8.8f, 12.6f)
            lineTo(4.8f, 12.6f)
            close()
        }
        canvas.drawPath(path, if (filled) fillPaint else strokePaint)
        if (capsLock) {
            canvas.drawLine(8.2f, 20.2f, 15.8f, 20.2f, strokePaint)
        }
    }

    private fun drawBackspace(canvas: Canvas) {
        val path = Path().apply {
            moveTo(8.6f, 6.6f)
            lineTo(19.2f, 6.6f)
            quadTo(20.6f, 6.6f, 20.6f, 8f)
            lineTo(20.6f, 16f)
            quadTo(20.6f, 17.4f, 19.2f, 17.4f)
            lineTo(8.6f, 17.4f)
            lineTo(3.6f, 12f)
            close()
        }
        canvas.drawPath(path, strokePaint)
        canvas.drawLine(11.6f, 9.8f, 16.4f, 14.2f, strokePaint)
        canvas.drawLine(16.4f, 9.8f, 11.6f, 14.2f, strokePaint)
    }

    private fun drawEnter(canvas: Canvas) {
        val path = Path().apply {
            moveTo(18.6f, 6.6f)
            lineTo(18.6f, 13.8f)
            lineTo(6.2f, 13.8f)
        }
        canvas.drawPath(path, strokePaint)
        val head = Path().apply {
            moveTo(10.2f, 10.2f)
            lineTo(6.0f, 13.8f)
            lineTo(10.2f, 17.4f)
        }
        canvas.drawPath(head, strokePaint)
    }

    private fun drawSearch(canvas: Canvas) {
        canvas.drawCircle(10.8f, 10.8f, 5.6f, strokePaint)
        canvas.drawLine(15.0f, 15.0f, 19.4f, 19.4f, strokePaint)
    }

    private fun drawSend(canvas: Canvas) {
        val path = Path().apply {
            moveTo(4.6f, 12f)
            lineTo(19.4f, 5.2f)
            lineTo(14.8f, 19.2f)
            lineTo(11.2f, 13.6f)
            close()
        }
        canvas.drawPath(path, strokePaint)
        canvas.drawLine(11.2f, 13.6f, 19.4f, 5.2f, strokePaint)
    }

    private fun drawNext(canvas: Canvas) {
        canvas.drawLine(5.5f, 12f, 18.5f, 12f, strokePaint)
        val head = Path().apply {
            moveTo(13.2f, 6.8f)
            lineTo(18.5f, 12f)
            lineTo(13.2f, 17.2f)
        }
        canvas.drawPath(head, strokePaint)
    }

    private fun drawDone(canvas: Canvas) {
        val path = Path().apply {
            moveTo(5.2f, 12.6f)
            lineTo(10.0f, 17.4f)
            lineTo(19.0f, 7.2f)
        }
        canvas.drawPath(path, strokePaint)
    }

    private fun drawBackArrow(canvas: Canvas) {
        canvas.drawLine(18.6f, 12f, 5.8f, 12f, strokePaint)
        val head = Path().apply {
            moveTo(11.2f, 6.8f)
            lineTo(5.8f, 12f)
            lineTo(11.2f, 17.2f)
        }
        canvas.drawPath(head, strokePaint)
    }

    private fun drawClose(canvas: Canvas) {
        canvas.drawLine(6.6f, 6.6f, 17.4f, 17.4f, strokePaint)
        canvas.drawLine(17.4f, 6.6f, 6.6f, 17.4f, strokePaint)
    }

    private fun drawUndo(canvas: Canvas, mirrored: Boolean) {
        canvas.save()
        if (mirrored) {
            canvas.scale(-1f, 1f, 12f, 12f)
        }
        val path = Path().apply {
            moveTo(9.2f, 6.6f)
            lineTo(5.2f, 10.6f)
            lineTo(9.2f, 14.6f)
        }
        canvas.drawPath(path, strokePaint)
        val arc = Path().apply {
            moveTo(5.6f, 10.6f)
            lineTo(14.2f, 10.6f)
            quadTo(19.2f, 10.6f, 19.2f, 15.2f)
            quadTo(19.2f, 18.6f, 15.2f, 18.6f)
        }
        canvas.drawPath(arc, strokePaint)
        canvas.restore()
    }

    private fun drawCopy(canvas: Canvas) {
        canvas.drawRoundRect(RectF(8.8f, 7.6f, 18.8f, 19.4f), 2f, 2f, strokePaint)
        val back = Path().apply {
            moveTo(15.2f, 7.6f)
            lineTo(15.2f, 5.8f)
            quadTo(15.2f, 4.6f, 14f, 4.6f)
            lineTo(6.6f, 4.6f)
            quadTo(5.4f, 4.6f, 5.4f, 5.8f)
            lineTo(5.4f, 15.2f)
            quadTo(5.4f, 16.4f, 6.6f, 16.4f)
            lineTo(8.8f, 16.4f)
        }
        canvas.drawPath(back, strokePaint)
    }

    private fun drawCut(canvas: Canvas) {
        canvas.drawCircle(7.8f, 16.8f, 2.3f, strokePaint)
        canvas.drawCircle(16.2f, 16.8f, 2.3f, strokePaint)
        canvas.drawLine(9.5f, 15.1f, 16.8f, 5.4f, strokePaint)
        canvas.drawLine(14.5f, 15.1f, 7.2f, 5.4f, strokePaint)
    }

    private fun drawPin(canvas: Canvas) {
        val head = Path().apply {
            moveTo(8.5f, 5.2f)
            lineTo(15.5f, 5.2f)
            lineTo(14.4f, 10.6f)
            lineTo(17.2f, 13.4f)
            lineTo(6.8f, 13.4f)
            lineTo(9.6f, 10.6f)
            close()
        }
        canvas.drawPath(head, strokePaint)
        canvas.drawLine(12f, 13.4f, 12f, 19.6f, strokePaint)
    }

    private fun drawTrash(canvas: Canvas) {
        canvas.drawLine(5.8f, 7.2f, 18.2f, 7.2f, strokePaint)
        canvas.drawLine(9.5f, 5.0f, 14.5f, 5.0f, strokePaint)
        canvas.drawRoundRect(RectF(7.4f, 7.2f, 16.6f, 19.4f), 1.8f, 1.8f, strokePaint)
        canvas.drawLine(10.6f, 10.6f, 10.6f, 16.2f, strokePaint)
        canvas.drawLine(13.4f, 10.6f, 13.4f, 16.2f, strokePaint)
    }

    private fun drawOneHand(canvas: Canvas) {
        canvas.drawRoundRect(RectF(6.8f, 4.2f, 17.2f, 19.8f), 2.2f, 2.2f, strokePaint)
        canvas.drawLine(9.8f, 13.8f, 14.2f, 13.8f, strokePaint)
        canvas.drawLine(9.8f, 16.6f, 14.2f, 16.6f, strokePaint)
    }

    private fun drawNumpad(canvas: Canvas) {
        val xs = floatArrayOf(7.2f, 12f, 16.8f)
        val ys = floatArrayOf(6.8f, 12f, 17.2f)
        for (x in xs) {
            for (y in ys) {
                canvas.drawCircle(x, y, 1.35f, fillPaint)
            }
        }
    }

    private fun drawTextEdit(canvas: Canvas) {
        val p = Path().apply {
            moveTo(12f, 4.8f); lineTo(9.4f, 7.6f)
            moveTo(12f, 4.8f); lineTo(14.6f, 7.6f)
            moveTo(12f, 19.2f); lineTo(9.4f, 16.4f)
            moveTo(12f, 19.2f); lineTo(14.6f, 16.4f)
            moveTo(4.8f, 12f); lineTo(7.6f, 9.4f)
            moveTo(4.8f, 12f); lineTo(7.6f, 14.6f)
            moveTo(19.2f, 12f); lineTo(16.4f, 9.4f)
            moveTo(19.2f, 12f); lineTo(16.4f, 14.6f)
        }
        canvas.drawPath(p, strokePaint)
        canvas.drawLine(12f, 5.2f, 12f, 18.8f, strokePaint)
        canvas.drawLine(5.2f, 12f, 18.8f, 12f, strokePaint)
    }

    private fun drawGlobe(canvas: Canvas) {
        canvas.drawCircle(12f, 12f, 7.6f, strokePaint)
        canvas.drawOval(RectF(8.6f, 4.4f, 15.4f, 19.6f), strokePaint)
        canvas.drawLine(4.6f, 12f, 19.4f, 12f, strokePaint)
    }

    override fun setAlpha(alpha: Int) {
        strokePaint.alpha = alpha
        fillPaint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        strokePaint.colorFilter = colorFilter
        fillPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}

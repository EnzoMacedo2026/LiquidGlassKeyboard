package com.enzo.liquidglass

import android.content.Context
import android.graphics.Color

enum class GlassThemeId(val storageKey: String, val displayName: String) {
    OBSIDIAN("obsidian", "Obsidian"),
    FROST("frost", "Frost"),
    AURORA("aurora", "Aurora");

    fun next(): GlassThemeId {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }

    companion object {
        fun fromKey(key: String?): GlassThemeId =
            entries.firstOrNull { it.storageKey == key } ?: OBSIDIAN
    }
}

enum class GlassClarity(val storageKey: String, val displayName: String, val panelAlphaFactor: Float) {
    SOFT("soft", "Suave", 1.18f),
    BALANCED("balanced", "Padrão", 1.0f),
    CRYSTAL("crystal", "Cristal", 0.72f);

    companion object {
        fun fromKey(key: String?): GlassClarity =
            entries.firstOrNull { it.storageKey == key } ?: BALANCED
    }
}

data class GlassPalette(
    val id: GlassThemeId,
    val isLight: Boolean,
    val panelTop: Int,
    val panelBottom: Int,
    val panelBorder: Int,
    val panelHighlight: Int,
    val panelShadow: Int,
    val keyTop: Int,
    val keyBottom: Int,
    val keyPressedTop: Int,
    val keyPressedBottom: Int,
    val keyBorder: Int,
    val keyPressedBorder: Int,
    val keyShadow: Int,
    val keyLip: Int,
    val specialTop: Int,
    val specialBottom: Int,
    val specialPressedTop: Int,
    val specialPressedBottom: Int,
    val accentTop: Int,
    val accentBottom: Int,
    val accentPressedTop: Int,
    val accentPressedBottom: Int,
    val accentBorder: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textOnAccent: Int,
    val handleColor: Int,
    val appBgBase: Int,
    val appGlowA: Int,
    val appGlowB: Int,
    val appGlowC: Int,
    val cardTop: Int,
    val cardBottom: Int,
    val cardBorder: Int
)

object GlassPreferences {
    private const val PREFS_NAME = "liquid_glass_prefs"
    private const val KEY_THEME = "theme_id"
    private const val KEY_CLARITY = "clarity_id"

    fun getThemeId(context: Context): GlassThemeId {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return GlassThemeId.fromKey(prefs.getString(KEY_THEME, GlassThemeId.OBSIDIAN.storageKey))
    }

    fun setThemeId(context: Context, themeId: GlassThemeId) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME, themeId.storageKey)
            .apply()
    }

    fun getClarity(context: Context): GlassClarity {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return GlassClarity.fromKey(prefs.getString(KEY_CLARITY, GlassClarity.BALANCED.storageKey))
    }

    fun setClarity(context: Context, clarity: GlassClarity) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CLARITY, clarity.storageKey)
            .apply()
    }

    fun loadPalette(context: Context): GlassPalette =
        paletteFor(getThemeId(context), getClarity(context))

    private fun scaleAlpha(color: Int, factor: Float, minAlpha: Int = 40, maxAlpha: Int = 242): Int {
        val scaled = (Color.alpha(color) * factor).toInt().coerceIn(minAlpha, maxAlpha)
        return Color.argb(scaled, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun paletteFor(id: GlassThemeId, clarity: GlassClarity = GlassClarity.BALANCED): GlassPalette {
        val f = clarity.panelAlphaFactor
        return when (id) {
            GlassThemeId.OBSIDIAN -> GlassPalette(
                id = id,
                isLight = false,
                panelTop = scaleAlpha(Color.argb(176, 30, 34, 52), f),
                panelBottom = scaleAlpha(Color.argb(198, 16, 18, 30), f),
                panelBorder = Color.argb(110, 255, 255, 255),
                panelHighlight = Color.argb(72, 255, 255, 255),
                panelShadow = Color.argb(115, 4, 6, 14),
                keyTop = scaleAlpha(Color.argb(78, 255, 255, 255), f.coerceAtMost(1.1f), minAlpha = 34, maxAlpha = 115),
                keyBottom = scaleAlpha(Color.argb(38, 220, 226, 255), f.coerceAtMost(1.1f), minAlpha = 20, maxAlpha = 75),
                keyPressedTop = Color.argb(150, 255, 255, 255),
                keyPressedBottom = Color.argb(88, 190, 200, 255),
                keyBorder = Color.argb(92, 255, 255, 255),
                keyPressedBorder = Color.argb(195, 255, 255, 255),
                keyShadow = Color.argb(95, 0, 0, 0),
                keyLip = Color.argb(46, 0, 0, 0),
                specialTop = scaleAlpha(Color.argb(112, 138, 126, 245), f.coerceAtMost(1.1f), minAlpha = 55, maxAlpha = 148),
                specialBottom = scaleAlpha(Color.argb(66, 92, 86, 196), f.coerceAtMost(1.1f), minAlpha = 35, maxAlpha = 112),
                specialPressedTop = Color.argb(180, 168, 158, 255),
                specialPressedBottom = Color.argb(122, 118, 108, 232),
                accentTop = Color.argb(232, 142, 124, 255),
                accentBottom = Color.argb(218, 86, 144, 255),
                accentPressedTop = Color.argb(248, 174, 160, 255),
                accentPressedBottom = Color.argb(236, 114, 168, 255),
                accentBorder = Color.argb(175, 235, 232, 255),
                textPrimary = Color.argb(248, 255, 255, 255),
                textSecondary = Color.argb(178, 214, 219, 242),
                textOnAccent = Color.WHITE,
                handleColor = Color.argb(118, 255, 255, 255),
                appBgBase = Color.rgb(12, 14, 26),
                appGlowA = Color.argb(150, 104, 82, 235),
                appGlowB = Color.argb(120, 42, 158, 238),
                appGlowC = Color.argb(95, 196, 78, 212),
                cardTop = Color.argb(46, 255, 255, 255),
                cardBottom = Color.argb(24, 210, 216, 255),
                cardBorder = Color.argb(72, 255, 255, 255)
            )

            GlassThemeId.FROST -> GlassPalette(
                id = id,
                isLight = true,
                panelTop = scaleAlpha(Color.argb(196, 248, 250, 255), f),
                panelBottom = scaleAlpha(Color.argb(214, 226, 233, 252), f),
                panelBorder = Color.argb(215, 255, 255, 255),
                panelHighlight = Color.argb(165, 255, 255, 255),
                panelShadow = Color.argb(58, 36, 48, 92),
                keyTop = scaleAlpha(Color.argb(226, 255, 255, 255), f.coerceAtMost(1.08f), minAlpha = 115, maxAlpha = 240),
                keyBottom = scaleAlpha(Color.argb(182, 238, 243, 255), f.coerceAtMost(1.08f), minAlpha = 95, maxAlpha = 215),
                keyPressedTop = Color.argb(252, 255, 255, 255),
                keyPressedBottom = Color.argb(225, 214, 226, 255),
                keyBorder = Color.argb(210, 255, 255, 255),
                keyPressedBorder = Color.argb(255, 146, 134, 255),
                keyShadow = Color.argb(42, 42, 54, 98),
                keyLip = Color.argb(34, 52, 64, 108),
                specialTop = scaleAlpha(Color.argb(176, 206, 212, 244), f.coerceAtMost(1.08f), minAlpha = 90, maxAlpha = 212),
                specialBottom = scaleAlpha(Color.argb(148, 184, 194, 234), f.coerceAtMost(1.08f), minAlpha = 76, maxAlpha = 190),
                specialPressedTop = Color.argb(220, 196, 188, 255),
                specialPressedBottom = Color.argb(190, 168, 180, 248),
                accentTop = Color.argb(238, 108, 92, 238),
                accentBottom = Color.argb(232, 68, 132, 248),
                accentPressedTop = Color.argb(255, 130, 114, 255),
                accentPressedBottom = Color.argb(245, 92, 150, 255),
                accentBorder = Color.argb(185, 255, 255, 255),
                textPrimary = Color.argb(242, 28, 30, 52),
                textSecondary = Color.argb(180, 74, 80, 116),
                textOnAccent = Color.WHITE,
                handleColor = Color.argb(92, 48, 54, 96),
                appBgBase = Color.rgb(232, 236, 252),
                appGlowA = Color.argb(150, 174, 158, 255),
                appGlowB = Color.argb(140, 128, 212, 255),
                appGlowC = Color.argb(115, 252, 186, 232),
                cardTop = Color.argb(168, 255, 255, 255),
                cardBottom = Color.argb(114, 244, 247, 255),
                cardBorder = Color.argb(225, 255, 255, 255)
            )

            GlassThemeId.AURORA -> GlassPalette(
                id = id,
                isLight = false,
                panelTop = scaleAlpha(Color.argb(170, 32, 24, 64), f),
                panelBottom = scaleAlpha(Color.argb(198, 12, 26, 48), f),
                panelBorder = Color.argb(122, 194, 238, 255),
                panelHighlight = Color.argb(80, 210, 248, 255),
                panelShadow = Color.argb(120, 4, 8, 20),
                keyTop = scaleAlpha(Color.argb(82, 198, 224, 255), f.coerceAtMost(1.1f), minAlpha = 36, maxAlpha = 118),
                keyBottom = scaleAlpha(Color.argb(38, 132, 178, 255), f.coerceAtMost(1.1f), minAlpha = 20, maxAlpha = 76),
                keyPressedTop = Color.argb(165, 168, 244, 255),
                keyPressedBottom = Color.argb(98, 158, 124, 255),
                keyBorder = Color.argb(102, 196, 236, 255),
                keyPressedBorder = Color.argb(215, 210, 252, 255),
                keyShadow = Color.argb(98, 0, 4, 14),
                keyLip = Color.argb(46, 0, 0, 12),
                specialTop = scaleAlpha(Color.argb(116, 86, 196, 226), f.coerceAtMost(1.1f), minAlpha = 52, maxAlpha = 148),
                specialBottom = scaleAlpha(Color.argb(72, 130, 82, 216), f.coerceAtMost(1.1f), minAlpha = 36, maxAlpha = 114),
                specialPressedTop = Color.argb(188, 114, 226, 250),
                specialPressedBottom = Color.argb(136, 168, 110, 255),
                accentTop = Color.argb(236, 56, 212, 218),
                accentBottom = Color.argb(226, 148, 86, 255),
                accentPressedTop = Color.argb(252, 108, 236, 240),
                accentPressedBottom = Color.argb(242, 176, 120, 255),
                accentBorder = Color.argb(190, 216, 255, 255),
                textPrimary = Color.argb(250, 246, 252, 255),
                textSecondary = Color.argb(184, 186, 226, 242),
                textOnAccent = Color.WHITE,
                handleColor = Color.argb(128, 184, 238, 255),
                appBgBase = Color.rgb(10, 16, 32),
                appGlowA = Color.argb(150, 32, 206, 214),
                appGlowB = Color.argb(145, 142, 72, 236),
                appGlowC = Color.argb(95, 255, 102, 196),
                cardTop = Color.argb(52, 186, 228, 255),
                cardBottom = Color.argb(26, 124, 108, 235),
                cardBorder = Color.argb(88, 186, 234, 255)
            )
        }
    }
}

package com.enzo.liquidglass

import android.content.Context
import android.graphics.Color

enum class GlassThemeId(val storageKey: String, val displayName: String) {
    SLATE("slate", "Slate Glass"),
    OBSIDIAN("obsidian", "Obsidian"),
    FROST("frost", "Frost"),
    AURORA("aurora", "Aurora");

    fun next(): GlassThemeId {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }

    companion object {
        fun fromKey(key: String?): GlassThemeId =
            entries.firstOrNull { it.storageKey == key } ?: SLATE
    }
}

enum class GlassClarity(val storageKey: String, val displayName: String, val panelAlphaFactor: Float) {
    SOFT("soft", "Suave", 1.15f),
    BALANCED("balanced", "Padrão", 1.0f),
    CRYSTAL("crystal", "Cristal", 0.72f);

    companion object {
        fun fromKey(key: String?): GlassClarity =
            entries.firstOrNull { it.storageKey == key } ?: BALANCED
    }
}

enum class KeyboardHeightPreset(val storageKey: String, val displayName: String, val keyHeightDp: Int) {
    COMPACT("compact", "Compacto", 43),
    NORMAL("normal", "Normal", 49),
    TALL("tall", "Alto", 55);

    companion object {
        fun fromKey(key: String?): KeyboardHeightPreset =
            entries.firstOrNull { it.storageKey == key } ?: NORMAL
    }
}

enum class OneHandMode(val storageKey: String, val displayName: String) {
    OFF("off", "Desligado"),
    LEFT("left", "Esquerda"),
    RIGHT("right", "Direita");

    fun next(): OneHandMode {
        val values = entries
        return values[(ordinal + 1) % values.size]
    }

    companion object {
        fun fromKey(key: String?): OneHandMode =
            entries.firstOrNull { it.storageKey == key } ?: OFF
    }
}

data class KeyboardSettings(
    val themeId: GlassThemeId = GlassThemeId.SLATE,
    val clarity: GlassClarity = GlassClarity.BALANCED,
    val heightPreset: KeyboardHeightPreset = KeyboardHeightPreset.NORMAL,
    val oneHandMode: OneHandMode = OneHandMode.OFF,
    val showNumberRow: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundEnabled: Boolean = false,
    val autoCapEnabled: Boolean = true,
    val doubleSpacePeriod: Boolean = true,
    val suggestionsEnabled: Boolean = true,
    val autoCorrectEnabled: Boolean = true,
    val geminiApiKey: String = "",
    val geminiModel: String = DEFAULT_GEMINI_MODEL
) {
    companion object {
        const val DEFAULT_GEMINI_MODEL = "gemini-2.5-flash"
    }
}

data class GlassPalette(
    val id: GlassThemeId,
    val isLight: Boolean,
    val panelTop: Int,
    val panelMid: Int,
    val panelBottom: Int,
    val panelAuraLeft: Int,
    val panelAuraCenter: Int,
    val panelAuraRight: Int,
    val panelBorderColors: IntArray,
    val panelGlowColor: Int,
    val panelShadow: Int,
    val pillBg: Int,
    val pillBorderColors: IntArray,
    val pillCircleBg: Int,
    val pillCirclePressedBg: Int,
    val pillIconColor: Int,
    val keyBg: Int,
    val keyBgBottom: Int,
    val keyPressedBg: Int,
    val keyPressedBgBottom: Int,
    val keyBorder: Int,
    val keyPressedBorder: Int,
    val keySheen: Int,
    val specialKeyBg: Int,
    val specialKeyBgBottom: Int,
    val specialPressedBg: Int,
    val accentTop: Int,
    val accentBottom: Int,
    val accentPressedTop: Int,
    val accentPressedBottom: Int,
    val accentBorder: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val textHint: Int,
    val textOnAccent: Int,
    val popupBg: Int,
    val popupBorder: Int,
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
    private const val KEY_HEIGHT = "height_preset"
    private const val KEY_ONE_HAND = "one_hand_mode"
    private const val KEY_NUMBER_ROW = "show_number_row"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_SOUND = "sound_enabled"
    private const val KEY_AUTO_CAP = "auto_cap_enabled"
    private const val KEY_DOUBLE_SPACE = "double_space_period"
    private const val KEY_SUGGESTIONS = "suggestions_enabled"
    private const val KEY_AUTO_CORRECT = "auto_correct_enabled"
    private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    private const val KEY_GEMINI_MODEL = "gemini_model"

    fun loadSettings(context: Context): KeyboardSettings {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return KeyboardSettings(
            themeId = GlassThemeId.fromKey(prefs.getString(KEY_THEME, GlassThemeId.SLATE.storageKey)),
            clarity = GlassClarity.fromKey(prefs.getString(KEY_CLARITY, GlassClarity.BALANCED.storageKey)),
            heightPreset = KeyboardHeightPreset.fromKey(prefs.getString(KEY_HEIGHT, KeyboardHeightPreset.NORMAL.storageKey)),
            oneHandMode = OneHandMode.fromKey(prefs.getString(KEY_ONE_HAND, OneHandMode.OFF.storageKey)),
            showNumberRow = prefs.getBoolean(KEY_NUMBER_ROW, false),
            hapticsEnabled = prefs.getBoolean(KEY_HAPTICS, true),
            soundEnabled = prefs.getBoolean(KEY_SOUND, false),
            autoCapEnabled = prefs.getBoolean(KEY_AUTO_CAP, true),
            doubleSpacePeriod = prefs.getBoolean(KEY_DOUBLE_SPACE, true),
            suggestionsEnabled = prefs.getBoolean(KEY_SUGGESTIONS, true),
            autoCorrectEnabled = prefs.getBoolean(KEY_AUTO_CORRECT, true),
            geminiApiKey = prefs.getString(KEY_GEMINI_API_KEY, "") ?: "",
            geminiModel = prefs.getString(KEY_GEMINI_MODEL, KeyboardSettings.DEFAULT_GEMINI_MODEL)
                ?.takeIf { it.isNotBlank() } ?: KeyboardSettings.DEFAULT_GEMINI_MODEL
        )
    }

    fun saveSettings(context: Context, settings: KeyboardSettings) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_THEME, settings.themeId.storageKey)
            .putString(KEY_CLARITY, settings.clarity.storageKey)
            .putString(KEY_HEIGHT, settings.heightPreset.storageKey)
            .putString(KEY_ONE_HAND, settings.oneHandMode.storageKey)
            .putBoolean(KEY_NUMBER_ROW, settings.showNumberRow)
            .putBoolean(KEY_HAPTICS, settings.hapticsEnabled)
            .putBoolean(KEY_SOUND, settings.soundEnabled)
            .putBoolean(KEY_AUTO_CAP, settings.autoCapEnabled)
            .putBoolean(KEY_DOUBLE_SPACE, settings.doubleSpacePeriod)
            .putBoolean(KEY_SUGGESTIONS, settings.suggestionsEnabled)
            .putBoolean(KEY_AUTO_CORRECT, settings.autoCorrectEnabled)
            .putString(KEY_GEMINI_API_KEY, settings.geminiApiKey.trim())
            .putString(KEY_GEMINI_MODEL, settings.geminiModel.trim().ifEmpty { KeyboardSettings.DEFAULT_GEMINI_MODEL })
            .apply()
    }

    fun getThemeId(context: Context): GlassThemeId = loadSettings(context).themeId

    fun setThemeId(context: Context, themeId: GlassThemeId) {
        saveSettings(context, loadSettings(context).copy(themeId = themeId))
    }

    fun getClarity(context: Context): GlassClarity = loadSettings(context).clarity

    fun setClarity(context: Context, clarity: GlassClarity) {
        saveSettings(context, loadSettings(context).copy(clarity = clarity))
    }

    fun loadPalette(context: Context): GlassPalette {
        val settings = loadSettings(context)
        return paletteFor(settings.themeId, settings.clarity)
    }

    internal fun scaleAlpha(color: Int, factor: Float, minAlpha: Int = 45, maxAlpha: Int = 242): Int {
        val scaled = (Color.alpha(color) * factor).toInt().coerceIn(minAlpha, maxAlpha)
        return Color.argb(scaled, Color.red(color), Color.green(color), Color.blue(color))
    }

    fun paletteFor(id: GlassThemeId, clarity: GlassClarity = GlassClarity.BALANCED): GlassPalette {
        val f = clarity.panelAlphaFactor
        return when (id) {
            // Default palette matched tightly to the user's reference screenshot:
            // smoked slate frosted squircle, subtle violet/cyan iridescent aura,
            // iridescent pill bar with 5 dark circular icons, crisp dark rounded keys.
            GlassThemeId.SLATE -> GlassPalette(
                id = id,
                isLight = false,
                panelTop = scaleAlpha(Color.argb(208, 78, 84, 98), f, 120, 238),
                panelMid = scaleAlpha(Color.argb(204, 62, 67, 82), f, 112, 234),
                panelBottom = scaleAlpha(Color.argb(214, 58, 63, 76), f, 122, 240),
                panelAuraLeft = Color.argb(56, 138, 118, 255),
                panelAuraCenter = Color.argb(62, 186, 132, 214),
                panelAuraRight = Color.argb(54, 92, 224, 218),
                panelBorderColors = intArrayOf(
                    Color.argb(185, 200, 178, 255),
                    Color.argb(150, 162, 152, 246),
                    Color.argb(190, 112, 244, 226),
                    Color.argb(165, 228, 166, 255),
                    Color.argb(185, 200, 178, 255)
                ),
                panelGlowColor = Color.argb(68, 178, 156, 255),
                panelShadow = Color.argb(145, 5, 6, 10),
                pillBg = scaleAlpha(Color.argb(115, 76, 80, 96), f, 65, 165),
                pillBorderColors = intArrayOf(
                    Color.argb(235, 198, 166, 255),
                    Color.argb(225, 255, 166, 232),
                    Color.argb(240, 102, 246, 224),
                    Color.argb(225, 132, 218, 255),
                    Color.argb(235, 198, 166, 255)
                ),
                pillCircleBg = Color.argb(212, 42, 45, 54),
                pillCirclePressedBg = Color.argb(245, 78, 82, 102),
                pillIconColor = Color.argb(240, 232, 235, 244),
                keyBg = Color.argb(212, 44, 46, 54),
                keyBgBottom = Color.argb(218, 38, 40, 48),
                keyPressedBg = Color.argb(236, 76, 82, 102),
                keyPressedBgBottom = Color.argb(232, 62, 68, 86),
                keyBorder = Color.argb(38, 255, 255, 255),
                keyPressedBorder = Color.argb(150, 174, 212, 255),
                keySheen = Color.argb(22, 255, 255, 255),
                specialKeyBg = Color.argb(206, 40, 42, 50),
                specialKeyBgBottom = Color.argb(214, 34, 36, 44),
                specialPressedBg = Color.argb(236, 74, 80, 100),
                accentTop = Color.argb(238, 128, 112, 252),
                accentBottom = Color.argb(230, 82, 192, 218),
                accentPressedTop = Color.argb(252, 158, 144, 255),
                accentPressedBottom = Color.argb(244, 110, 214, 234),
                accentBorder = Color.argb(190, 224, 242, 255),
                textPrimary = Color.argb(242, 236, 238, 244),
                textSecondary = Color.argb(190, 200, 205, 218),
                textHint = Color.argb(122, 196, 202, 218),
                textOnAccent = Color.WHITE,
                popupBg = Color.argb(242, 46, 50, 62),
                popupBorder = Color.argb(180, 168, 228, 242),
                appBgBase = Color.rgb(12, 13, 18),
                appGlowA = Color.argb(115, 116, 98, 214),
                appGlowB = Color.argb(95, 62, 168, 186),
                appGlowC = Color.argb(80, 158, 86, 176),
                cardTop = Color.argb(195, 42, 46, 58),
                cardBottom = Color.argb(195, 30, 33, 42),
                cardBorder = Color.argb(82, 210, 216, 242)
            )

            GlassThemeId.OBSIDIAN -> GlassPalette(
                id = id,
                isLight = false,
                panelTop = scaleAlpha(Color.argb(212, 26, 28, 42), f, 110, 242),
                panelMid = scaleAlpha(Color.argb(214, 18, 20, 32), f, 110, 244),
                panelBottom = scaleAlpha(Color.argb(224, 12, 14, 24), f, 120, 248),
                panelAuraLeft = Color.argb(72, 124, 92, 255),
                panelAuraCenter = Color.argb(58, 84, 112, 255),
                panelAuraRight = Color.argb(52, 64, 198, 245),
                panelBorderColors = intArrayOf(
                    Color.argb(165, 166, 148, 255),
                    Color.argb(120, 255, 255, 255),
                    Color.argb(165, 96, 186, 255),
                    Color.argb(120, 200, 142, 255),
                    Color.argb(165, 166, 148, 255)
                ),
                panelGlowColor = Color.argb(66, 128, 108, 255),
                panelShadow = Color.argb(165, 0, 0, 6),
                pillBg = scaleAlpha(Color.argb(125, 36, 40, 58), f, 65, 180),
                pillBorderColors = intArrayOf(
                    Color.argb(230, 168, 144, 255),
                    Color.argb(210, 224, 134, 255),
                    Color.argb(230, 96, 212, 255),
                    Color.argb(210, 144, 162, 255),
                    Color.argb(230, 168, 144, 255)
                ),
                pillCircleBg = Color.argb(220, 24, 26, 38),
                pillCirclePressedBg = Color.argb(248, 58, 62, 88),
                pillIconColor = Color.argb(242, 236, 238, 250),
                keyBg = Color.argb(208, 28, 30, 44),
                keyBgBottom = Color.argb(216, 22, 24, 36),
                keyPressedBg = Color.argb(240, 68, 64, 108),
                keyPressedBgBottom = Color.argb(235, 50, 52, 86),
                keyBorder = Color.argb(46, 255, 255, 255),
                keyPressedBorder = Color.argb(175, 172, 158, 255),
                keySheen = Color.argb(26, 255, 255, 255),
                specialKeyBg = Color.argb(206, 32, 32, 54),
                specialKeyBgBottom = Color.argb(214, 24, 25, 42),
                specialPressedBg = Color.argb(240, 82, 74, 138),
                accentTop = Color.argb(240, 136, 112, 255),
                accentBottom = Color.argb(234, 78, 142, 255),
                accentPressedTop = Color.argb(255, 168, 148, 255),
                accentPressedBottom = Color.argb(245, 108, 168, 255),
                accentBorder = Color.argb(190, 228, 224, 255),
                textPrimary = Color.argb(248, 246, 247, 255),
                textSecondary = Color.argb(188, 198, 204, 230),
                textHint = Color.argb(122, 178, 186, 218),
                textOnAccent = Color.WHITE,
                popupBg = Color.argb(244, 28, 30, 46),
                popupBorder = Color.argb(185, 156, 140, 255),
                appBgBase = Color.rgb(9, 10, 18),
                appGlowA = Color.argb(145, 98, 72, 228),
                appGlowB = Color.argb(115, 42, 138, 234),
                appGlowC = Color.argb(92, 186, 72, 208),
                cardTop = Color.argb(192, 28, 30, 46),
                cardBottom = Color.argb(192, 18, 20, 32),
                cardBorder = Color.argb(80, 194, 186, 255)
            )

            GlassThemeId.FROST -> GlassPalette(
                id = id,
                isLight = true,
                panelTop = scaleAlpha(Color.argb(214, 238, 242, 252), f, 128, 242),
                panelMid = scaleAlpha(Color.argb(210, 224, 230, 246), f, 122, 238),
                panelBottom = scaleAlpha(Color.argb(220, 212, 220, 240), f, 130, 244),
                panelAuraLeft = Color.argb(66, 170, 150, 255),
                panelAuraCenter = Color.argb(54, 255, 172, 224),
                panelAuraRight = Color.argb(62, 108, 226, 222),
                panelBorderColors = intArrayOf(
                    Color.argb(235, 255, 255, 255),
                    Color.argb(195, 186, 170, 255),
                    Color.argb(215, 104, 228, 218),
                    Color.argb(235, 255, 255, 255),
                    Color.argb(235, 255, 255, 255)
                ),
                panelGlowColor = Color.argb(72, 170, 196, 255),
                panelShadow = Color.argb(68, 32, 42, 82),
                pillBg = scaleAlpha(Color.argb(165, 248, 250, 255), f, 96, 210),
                pillBorderColors = intArrayOf(
                    Color.argb(235, 148, 122, 255),
                    Color.argb(220, 232, 120, 206),
                    Color.argb(235, 58, 206, 192),
                    Color.argb(225, 92, 168, 248),
                    Color.argb(235, 148, 122, 255)
                ),
                pillCircleBg = Color.argb(228, 255, 255, 255),
                pillCirclePressedBg = Color.argb(255, 228, 232, 252),
                pillIconColor = Color.argb(238, 44, 48, 72),
                keyBg = Color.argb(232, 255, 255, 255),
                keyBgBottom = Color.argb(224, 240, 244, 254),
                keyPressedBg = Color.argb(255, 224, 230, 255),
                keyPressedBgBottom = Color.argb(255, 206, 216, 252),
                keyBorder = Color.argb(180, 255, 255, 255),
                keyPressedBorder = Color.argb(220, 126, 112, 246),
                keySheen = Color.argb(160, 255, 255, 255),
                specialKeyBg = Color.argb(214, 214, 220, 240),
                specialKeyBgBottom = Color.argb(218, 198, 206, 230),
                specialPressedBg = Color.argb(248, 188, 196, 242),
                accentTop = Color.argb(242, 108, 92, 238),
                accentBottom = Color.argb(238, 56, 178, 206),
                accentPressedTop = Color.argb(255, 130, 114, 255),
                accentPressedBottom = Color.argb(248, 82, 198, 224),
                accentBorder = Color.argb(220, 255, 255, 255),
                textPrimary = Color.argb(244, 30, 34, 54),
                textSecondary = Color.argb(190, 74, 82, 116),
                textHint = Color.argb(138, 84, 94, 130),
                textOnAccent = Color.WHITE,
                popupBg = Color.argb(248, 252, 253, 255),
                popupBorder = Color.argb(215, 138, 126, 242),
                appBgBase = Color.rgb(228, 233, 248),
                appGlowA = Color.argb(145, 172, 156, 255),
                appGlowB = Color.argb(130, 118, 214, 246),
                appGlowC = Color.argb(105, 250, 182, 228),
                cardTop = Color.argb(210, 255, 255, 255),
                cardBottom = Color.argb(182, 240, 244, 254),
                cardBorder = Color.argb(235, 255, 255, 255)
            )

            GlassThemeId.AURORA -> GlassPalette(
                id = id,
                isLight = false,
                panelTop = scaleAlpha(Color.argb(208, 44, 36, 78), f, 112, 238),
                panelMid = scaleAlpha(Color.argb(208, 26, 42, 68), f, 112, 238),
                panelBottom = scaleAlpha(Color.argb(218, 20, 34, 58), f, 120, 242),
                panelAuraLeft = Color.argb(88, 166, 98, 255),
                panelAuraCenter = Color.argb(72, 238, 114, 214),
                panelAuraRight = Color.argb(86, 56, 232, 222),
                panelBorderColors = intArrayOf(
                    Color.argb(220, 202, 152, 255),
                    Color.argb(210, 255, 146, 224),
                    Color.argb(225, 84, 248, 226),
                    Color.argb(210, 118, 198, 255),
                    Color.argb(220, 202, 152, 255)
                ),
                panelGlowColor = Color.argb(84, 116, 216, 238),
                panelShadow = Color.argb(150, 4, 8, 18),
                pillBg = scaleAlpha(Color.argb(122, 42, 44, 78), f, 65, 178),
                pillBorderColors = intArrayOf(
                    Color.argb(245, 208, 150, 255),
                    Color.argb(235, 255, 148, 222),
                    Color.argb(250, 76, 252, 226),
                    Color.argb(235, 122, 212, 255),
                    Color.argb(245, 208, 150, 255)
                ),
                pillCircleBg = Color.argb(216, 30, 32, 52),
                pillCirclePressedBg = Color.argb(248, 68, 72, 108),
                pillIconColor = Color.argb(246, 240, 248, 255),
                keyBg = Color.argb(198, 30, 36, 56),
                keyBgBottom = Color.argb(208, 22, 28, 46),
                keyPressedBg = Color.argb(236, 72, 108, 138),
                keyPressedBgBottom = Color.argb(232, 86, 68, 134),
                keyBorder = Color.argb(58, 176, 228, 255),
                keyPressedBorder = Color.argb(195, 124, 248, 236),
                keySheen = Color.argb(28, 206, 246, 255),
                specialKeyBg = Color.argb(200, 36, 36, 68),
                specialKeyBgBottom = Color.argb(210, 26, 30, 56),
                specialPressedBg = Color.argb(236, 86, 114, 156),
                accentTop = Color.argb(242, 62, 218, 214),
                accentBottom = Color.argb(236, 158, 92, 255),
                accentPressedTop = Color.argb(255, 108, 238, 234),
                accentPressedBottom = Color.argb(246, 184, 122, 255),
                accentBorder = Color.argb(210, 212, 255, 252),
                textPrimary = Color.argb(248, 244, 250, 255),
                textSecondary = Color.argb(196, 186, 222, 238),
                textHint = Color.argb(132, 168, 208, 228),
                textOnAccent = Color.WHITE,
                popupBg = Color.argb(244, 28, 36, 60),
                popupBorder = Color.argb(205, 96, 242, 226),
                appBgBase = Color.rgb(10, 14, 28),
                appGlowA = Color.argb(150, 42, 206, 214),
                appGlowB = Color.argb(145, 152, 74, 238),
                appGlowC = Color.argb(98, 255, 104, 196),
                cardTop = Color.argb(188, 30, 36, 58),
                cardBottom = Color.argb(188, 18, 24, 44),
                cardBorder = Color.argb(92, 168, 232, 248)
            )
        }
    }
}

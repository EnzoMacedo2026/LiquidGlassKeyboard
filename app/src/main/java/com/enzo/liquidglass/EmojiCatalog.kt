package com.enzo.liquidglass

import android.content.Context

data class EmojiCategory(
    val id: String,
    val label: String,
    val icon: String,
    val items: List<String>
)

object EmojiCatalog {
    private const val PREFS_NAME = "liquid_glass_emoji"
    private const val KEY_RECENTS = "recent_emojis"
    private const val MAX_RECENTS = 28

    val CATEGORIES: List<EmojiCategory> = listOf(
        EmojiCategory(
            id = "faces",
            label = "Rostos",
            icon = "😀",
            items = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "🤣", "😂",
                "🙂", "🙃", "😉", "😊", "😇", "🥰", "😍", "🤩",
                "😘", "😗", "😚", "😋", "😛", "😜", "🤪", "😝",
                "🤑", "🤗", "🤭", "🤫", "🤔", "🫡", "🤐", "🤨",
                "😐", "😑", "😶", "😏", "😒", "🙄", "😬", "😌",
                "😔", "😪", "😴", "😷", "🤒", "🥵", "🥶", "🥴",
                "😵", "🤯", "🤠", "🥳", "🥸", "😎", "🤓", "🧐",
                "😕", "😟", "😮", "😯", "😲", "😳", "🥺", "🥹",
                "😢", "😭", "😱", "😖", "😞", "😓", "😩", "😤",
                "😡", "😠", "🤬", "😈", "👿", "💀", "👻", "🤡"
            )
        ),
        EmojiCategory(
            id = "gestures",
            label = "Gestos",
            icon = "👍",
            items = listOf(
                "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🫰",
                "🤟", "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️",
                "✋", "🤚", "🖐️", "🖖", "👋", "👏", "🙌", "🫶",
                "👐", "🤲", "🤝", "🙏", "✍️", "💪", "🦾", "👀",
                "👁️", "🧠", "🫂", "🙋", "🤷", "🤦", "🙇", "🫡"
            )
        ),
        EmojiCategory(
            id = "hearts",
            label = "Corações",
            icon = "💜",
            items = listOf(
                "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
                "🤎", "🩷", "🩵", "🩶", "💔", "❤️‍🔥", "💕", "💞",
                "💓", "💗", "💖", "💘", "💝", "💟", "✨", "🌟",
                "⭐", "💫", "🔥", "💯", "💥", "💢", "💤", "🎉",
                "🎊", "🎈", "🎁", "🏆", "🥇", "🎵", "🎶", "⚡"
            )
        ),
        EmojiCategory(
            id = "nature",
            label = "Natureza",
            icon = "🌙",
            items = listOf(
                "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
                "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵", "🦋",
                "🌸", "🌹", "🌺", "🌻", "🌼", "🌷", "🌱", "🍀",
                "☀️", "🌤️", "⛅", "🌧️", "⛈️", "🌈", "🌙", "⭐",
                "❄️", "💧", "🌊", "🔥", "🪐", "🌍", "🍁", "🌵"
            )
        ),
        EmojiCategory(
            id = "food",
            label = "Comida",
            icon = "☕",
            items = listOf(
                "☕", "🍵", "🧃", "🥤", "🧋", "🍺", "🍻", "🍷",
                "🍕", "🍔", "🍟", "🌭", "🥪", "🌮", "🍣", "🍜",
                "🍝", "🍛", "🥗", "🍿", "🥐", "🍞", "🧀", "🍳",
                "🍎", "🍌", "🍓", "🍇", "🍉", "🍍", "🥑", "🍋",
                "🍰", "🎂", "🧁", "🍩", "🍪", "🍫", "🍦", "🍯"
            )
        ),
        EmojiCategory(
            id = "objects",
            label = "Objetos",
            icon = "📱",
            items = listOf(
                "📱", "💻", "⌨️", "🖥️", "🎧", "🎮", "📷", "🎬",
                "📚", "✏️", "📝", "📌", "📎", "🔒", "🔑", "💡",
                "⏰", "📅", "🚀", "🚗", "✈️", "🏠", "💼", "💰",
                "💳", "🛒", "⚽", "🏀", "🎯", "🎲", "💎", "⌚"
            )
        ),
        EmojiCategory(
            id = "kaomoji",
            label = "Kaomoji",
            icon = "ツ",
            items = listOf(
                "(◕‿◕)", "(＾▽＾)", "(づ｡◕‿‿◕｡)づ", "¯\\_(ツ)_/¯",
                "(ノಠ益ಠ)ノ", "(╯°□°）╯", "(•_•)", "(¬‿¬)",
                "(╥﹏╥)", "(っ´▽`)っ", "(ง'̀-'́)ง", "(★‿★)",
                "(✿◠‿◠)", "ಠ_ಠ", "♡(˃͈ દ ˂͈ ༶ )", "(≧▽≦)"
            )
        )
    )

    fun loadRecents(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_RECENTS, null) ?: return listOf("😂", "❤️", "👍", "✨", "🔥", "🙏", "😊", "🎉")
        return raw.split("|").filter { it.isNotEmpty() }
    }

    fun recordRecent(context: Context, emoji: String) {
        if (emoji.isBlank()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = loadRecents(context).toMutableList()
        current.remove(emoji)
        current.add(0, emoji)
        val trimmed = current.take(MAX_RECENTS)
        prefs.edit().putString(KEY_RECENTS, trimmed.joinToString("|")).apply()
    }
}

package com.enzo.liquidglass

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class ClipboardEntry(
    val id: Long,
    val text: String,
    val pinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

/**
 * Persistent clipboard history store inspired by Samsung Keyboard's clipboard tray.
 * Keeps pinned items at the top and caps history at 30 entries.
 */
object ClipboardStore {
    private const val PREFS_NAME = "liquid_glass_clipboard"
    private const val KEY_ENTRIES = "entries_json"
    const val MAX_ITEMS = 30

    fun addItem(entries: List<ClipboardEntry>, rawText: String, now: Long = System.currentTimeMillis()): List<ClipboardEntry> {
        val text = rawText.trim()
        if (text.isEmpty()) return entries
        val existing = entries.firstOrNull { it.text == text }
        val updated = if (existing != null) {
            listOf(existing.copy(timestamp = now)) + entries.filterNot { it.id == existing.id }
        } else {
            val nextId = (entries.maxOfOrNull { it.id } ?: 0L) + 1L
            listOf(ClipboardEntry(id = nextId, text = text, pinned = false, timestamp = now)) + entries
        }
        return sortAndTrim(updated)
    }

    fun togglePin(entries: List<ClipboardEntry>, id: Long): List<ClipboardEntry> {
        val updated = entries.map { if (it.id == id) it.copy(pinned = !it.pinned) else it }
        return sortAndTrim(updated)
    }

    fun removeItem(entries: List<ClipboardEntry>, id: Long): List<ClipboardEntry> =
        entries.filterNot { it.id == id }

    fun clearUnpinned(entries: List<ClipboardEntry>): List<ClipboardEntry> =
        entries.filter { it.pinned }

    private fun sortAndTrim(entries: List<ClipboardEntry>): List<ClipboardEntry> {
        val pinned = entries.filter { it.pinned }.sortedByDescending { it.timestamp }
        val unpinned = entries.filterNot { it.pinned }.sortedByDescending { it.timestamp }
        return (pinned + unpinned).take(MAX_ITEMS)
    }

    fun serialize(entries: List<ClipboardEntry>): String {
        val arr = JSONArray()
        entries.forEach { entry ->
            arr.put(JSONObject().apply {
                put("id", entry.id)
                put("text", entry.text)
                put("pinned", entry.pinned)
                put("timestamp", entry.timestamp)
            })
        }
        return arr.toString()
    }

    fun deserialize(json: String?): List<ClipboardEntry> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val text = obj.optString("text", "")
                    if (text.isNotEmpty()) {
                        add(
                            ClipboardEntry(
                                id = obj.optLong("id", i.toLong() + 1L),
                                text = text,
                                pinned = obj.optBoolean("pinned", false),
                                timestamp = obj.optLong("timestamp", 0L)
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun load(context: Context): List<ClipboardEntry> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return sortAndTrim(deserialize(prefs.getString(KEY_ENTRIES, null)))
    }

    fun save(context: Context, entries: List<ClipboardEntry>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ENTRIES, serialize(sortAndTrim(entries))).apply()
    }
}

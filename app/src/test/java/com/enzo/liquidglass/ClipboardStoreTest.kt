package com.enzo.liquidglass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardStoreTest {

    @Test
    fun `addItem deduplicates and keeps pinned entries at top`() {
        var list = emptyList<ClipboardEntry>()
        list = ClipboardStore.addItem(list, "primeiro", now = 100)
        list = ClipboardStore.addItem(list, "segundo", now = 200)
        val pinnedId = list.first { it.text == "primeiro" }.id
        list = ClipboardStore.togglePin(list, pinnedId)
        list = ClipboardStore.addItem(list, "terceiro", now = 300)
        list = ClipboardStore.addItem(list, "segundo", now = 400)

        assertEquals(3, list.size)
        assertEquals("primeiro", list.first().text)
        assertTrue(list.first().pinned)
        assertEquals("segundo", list[1].text)
    }

    @Test
    fun `clearUnpinned keeps only pinned entries`() {
        var list = emptyList<ClipboardEntry>()
        list = ClipboardStore.addItem(list, "fixo", now = 1)
        list = ClipboardStore.addItem(list, "solto", now = 2)
        list = ClipboardStore.togglePin(list, list.first { it.text == "fixo" }.id)

        val cleaned = ClipboardStore.clearUnpinned(list)
        assertEquals(1, cleaned.size)
        assertEquals("fixo", cleaned.first().text)
    }

    @Test
    fun `serialize and deserialize roundtrip preserves all fields`() {
        val original = listOf(
            ClipboardEntry(id = 1, text = "Olá mundo", pinned = true, timestamp = 12345L),
            ClipboardEntry(id = 2, text = "Linha 1\nLinha 2", pinned = false, timestamp = 67890L)
        )
        val json = ClipboardStore.serialize(original)
        val decoded = ClipboardStore.deserialize(json)
        assertEquals(original, decoded)
    }

    @Test
    fun `deserialize gracefully handles corrupt json`() {
        assertTrue(ClipboardStore.deserialize("{invalid").isEmpty())
        assertTrue(ClipboardStore.deserialize(null).isEmpty())
    }

    @Test
    fun `addItem enforces max item cap`() {
        var list = emptyList<ClipboardEntry>()
        for (i in 1..45) {
            list = ClipboardStore.addItem(list, "item $i", now = i.toLong())
        }
        assertEquals(ClipboardStore.MAX_ITEMS, list.size)
    }
}

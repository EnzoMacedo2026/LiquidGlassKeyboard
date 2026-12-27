package com.enzo.liquidglass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PortugueseEngineTest {

    @Test
    fun `extractCurrentWord grabs trailing letters and ignores punctuation`() {
        assertEquals("ola", PortugueseEngine.extractCurrentWord("Oi, ola"))
        assertEquals("configuração", PortugueseEngine.extractCurrentWord("Veja a configuração"))
        assertEquals("", PortugueseEngine.extractCurrentWord("Olá "))
        assertEquals("", PortugueseEngine.extractCurrentWord("Olá!"))
    }

    @Test
    fun `autoCorrectWord restores Portuguese accents and preserves case`() {
        assertEquals("não", PortugueseEngine.autoCorrectWord("nao"))
        assertEquals("Você", PortugueseEngine.autoCorrectWord("Voce"))
        assertEquals("TAMBÉM", PortugueseEngine.autoCorrectWord("TB"))
        assertEquals("porque", PortugueseEngine.autoCorrectWord("pq"))
        assertNull(PortugueseEngine.autoCorrectWord("casa"))
        assertNull(PortugueseEngine.autoCorrectWord("a"))
    }

    @Test
    fun `accentsFor returns expected accents and number hints`() {
        val aLower = PortugueseEngine.accentsFor("a", shifted = false, includeNumberHint = false)
        assertTrue(aLower.contains("á"))
        assertTrue(aLower.contains("ã"))
        assertTrue(aLower.contains("â"))

        val cUpper = PortugueseEngine.accentsFor("c", shifted = true, includeNumberHint = false)
        assertTrue(cUpper.contains("Ç"))

        val qWithNum = PortugueseEngine.accentsFor("q", shifted = false, includeNumberHint = true)
        assertEquals("1", qWithNum.first())
    }

    @Test
    fun `suggestions prioritizes autocorrect and learned words`() {
        val res = PortugueseEngine.suggestions("nao")
        assertEquals("não", res.first())

        val learned = PortugueseEngine.suggestions("li", learnedWords = setOf("liquidglass"))
        assertTrue(learned.contains("liquidglass"))
    }

    @Test
    fun `next word hints appear after common Portuguese triggers`() {
        val res = PortugueseEngine.suggestions("", textBeforeCursor = "Bom ")
        assertTrue(res.contains("dia"))
    }

    @Test
    fun `shouldAutoCapitalize matches sentence boundaries`() {
        assertTrue(PortugueseEngine.shouldAutoCapitalize(""))
        assertTrue(PortugueseEngine.shouldAutoCapitalize("Olá. "))
        assertTrue(PortugueseEngine.shouldAutoCapitalize("Tudo bem?\n"))
        assertFalse(PortugueseEngine.shouldAutoCapitalize("Olá tudo "))
    }

    @Test
    fun `subLabelFor returns digits only when enabled`() {
        assertEquals("1", PortugueseEngine.subLabelFor("q", showNumberHints = true))
        assertEquals("0", PortugueseEngine.subLabelFor("p", showNumberHints = true))
        assertNull(PortugueseEngine.subLabelFor("q", showNumberHints = false))
        assertNull(PortugueseEngine.subLabelFor("z", showNumberHints = true))
    }

    @Test
    fun `autoCorrectWord returns null for identical canonical words`() {
        assertNull(PortugueseEngine.autoCorrectWord("preço"))
        assertNull(PortugueseEngine.autoCorrectWord("serviço"))
        assertNotNull(PortugueseEngine.autoCorrectWord("preco"))
    }
}

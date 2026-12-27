package com.enzo.liquidglass

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAssistantTest {

    @Test
    fun `fixGrammarOffline corrects abbreviations accents spacing and capitalization`() {
        val fixed = AiAssistant.fixGrammarOffline("oi , vc nao vai tb  amanha ?")
        assertTrue(fixed.startsWith("Oi,"))
        assertTrue(fixed.contains("você"))
        assertTrue(fixed.contains("não"))
        assertTrue(fixed.contains("também"))
        assertTrue(fixed.contains("amanhã?"))
    }

    @Test
    fun `tone transforms produce distinct meaningful outputs`() {
        val pro = AiAssistant.process("oi blz vou mandar pra vc", AiAction.TONE_PROFESSIONAL)
        assertFalse(pro.usedCloud)
        assertTrue(pro.text.contains("Olá"))
        assertTrue(pro.text.contains("Perfeito"))

        val polite = AiAssistant.process("manda o arquivo", AiAction.TONE_POLITE)
        assertTrue(polite.text.contains("por favor"))
        assertTrue(polite.text.contains("enviar"))

        val social = AiAssistant.process("bom dia", AiAction.TONE_SOCIAL)
        assertTrue(social.text.contains("☀") || social.text.contains("✨"))

        val concise = AiAssistant.process("Na verdade eu queria dizer que estou indo. Depois falamos mais.", AiAction.TONE_CONCISE)
        assertFalse(concise.text.contains("Na verdade"))
    }

    @Test
    fun `offline translation replaces known phrases accurately`() {
        val en = AiAssistant.process("bom dia amigo", AiAction.TRANSLATE_EN)
        assertTrue(en.text.lowercase().contains("good morning"))
        assertTrue(en.text.lowercase().contains("friend"))

        val it = AiAssistant.process("muito obrigado", AiAction.TRANSLATE_IT)
        assertTrue(it.text.lowercase().contains("molte grazie"))
    }

    @Test
    fun `summarize handles multiple sentences`() {
        val text = "Primeira frase importante. Detalhe intermediário longo. Conclusão final clara."
        val summary = AiAssistant.process(text, AiAction.SUMMARIZE)
        assertTrue(summary.text.contains("Primeira frase"))
        assertTrue(summary.text.contains("Conclusão final"))
        assertFalse(summary.text.contains("intermediário"))
    }

    @Test
    fun `empty input returns helpful warning instead of crashing`() {
        val res = AiAssistant.process("   ", AiAction.FIX_GRAMMAR)
        assertEquals("", res.text)
        assertNotNull(res.warning)
    }

    @Test
    fun `reply action still works on empty or question input`() {
        val res = AiAssistant.process("Tudo bem?", AiAction.REPLY)
        assertTrue(res.text.isNotBlank())
    }

    @Test
    fun `parseGeminiResponse extracts text cleanly`() {
        val json = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "text": "Olá, tudo bem?" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        assertEquals("Olá, tudo bem?", AiAssistant.parseGeminiResponse(json))
    }

    @Test(expected = IllegalStateException::class)
    fun `parseGeminiResponse throws on empty candidates`() {
        AiAssistant.parseGeminiResponse("""{"candidates":[]}""")
    }
}

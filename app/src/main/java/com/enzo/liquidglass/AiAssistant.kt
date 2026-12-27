package com.enzo.liquidglass

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

enum class AiAction(val label: String, val shortLabel: String) {
    FIX_GRAMMAR("Corrigir ortografia e gramática", "Corrigir"),
    TONE_PROFESSIONAL("Tom profissional", "Profissional"),
    TONE_CASUAL("Tom casual", "Casual"),
    TONE_POLITE("Tom educado", "Educado"),
    TONE_SOCIAL("Tom social com emojis", "Social"),
    TONE_CONCISE("Mais curto e direto", "Conciso"),
    EXPAND("Expandir texto", "Expandir"),
    SUMMARIZE("Resumir", "Resumir"),
    REPLY("Sugerir resposta", "Responder"),
    TRANSLATE_EN("Traduzir para Inglês", "→ EN"),
    TRANSLATE_ES("Traduzir para Espanhol", "→ ES"),
    TRANSLATE_IT("Traduzir para Italiano", "→ IT"),
    TRANSLATE_FR("Traduzir para Francês", "→ FR"),
    CUSTOM("Pedido livre", "Livre")
}

data class AiResult(
    val text: String,
    val usedCloud: Boolean,
    val sourceLabel: String,
    val warning: String? = null
)

/**
 * Galaxy AI-inspired writing assistant for Liquid Glass Keyboard.
 * - When the user configures a Gemini API key in settings, calls the Gemini REST API.
 * - When no key is configured (or network fails), falls back to a real, deterministic
 *   offline Portuguese rewriting/correction/translation engine so every button works.
 */
object AiAssistant {
    private val PT_BR = Locale("pt", "BR")

    private val EN_PHRASES: List<Pair<String, String>> = listOf(
        "bom dia" to "good morning",
        "boa tarde" to "good afternoon",
        "boa noite" to "good evening",
        "tudo bem" to "how are you",
        "por favor" to "please",
        "muito obrigado" to "thank you very much",
        "obrigado" to "thank you",
        "obrigada" to "thank you",
        "até logo" to "see you soon",
        "olá" to "hello",
        "oi" to "hi",
        "sim" to "yes",
        "não" to "no",
        "você" to "you",
        "eu" to "I",
        "estou" to "am",
        "agora" to "now",
        "hoje" to "today",
        "amanhã" to "tomorrow",
        "aqui" to "here",
        "muito" to "very",
        "trabalho" to "work",
        "casa" to "home",
        "mensagem" to "message",
        "teclado" to "keyboard",
        "amigo" to "friend",
        "amor" to "love",
        "tempo" to "time",
        "bem" to "well"
    )

    private val ES_PHRASES: List<Pair<String, String>> = listOf(
        "bom dia" to "buenos días",
        "boa tarde" to "buenas tardes",
        "boa noite" to "buenas noches",
        "tudo bem" to "todo bien",
        "por favor" to "por favor",
        "muito obrigado" to "muchas gracias",
        "obrigado" to "gracias",
        "obrigada" to "gracias",
        "até logo" to "hasta pronto",
        "olá" to "hola",
        "oi" to "hola",
        "sim" to "sí",
        "não" to "no",
        "você" to "tú",
        "eu" to "yo",
        "agora" to "ahora",
        "hoje" to "hoy",
        "amanhã" to "mañana",
        "aqui" to "aquí",
        "muito" to "muy",
        "trabalho" to "trabajo",
        "mensagem" to "mensaje",
        "teclado" to "teclado",
        "amigo" to "amigo",
        "amor" to "amor",
        "tempo" to "tiempo"
    )

    private val IT_PHRASES: List<Pair<String, String>> = listOf(
        "bom dia" to "buongiorno",
        "boa tarde" to "buon pomeriggio",
        "boa noite" to "buonasera",
        "tudo bem" to "tutto bene",
        "por favor" to "per favore",
        "muito obrigado" to "molte grazie",
        "obrigado" to "grazie",
        "obrigada" to "grazie",
        "até logo" to "a presto",
        "olá" to "ciao",
        "oi" to "ciao",
        "sim" to "sì",
        "não" to "no",
        "você" to "tu",
        "eu" to "io",
        "agora" to "adesso",
        "hoje" to "oggi",
        "amanhã" to "domani",
        "aqui" to "qui",
        "muito" to "molto",
        "trabalho" to "lavoro",
        "mensagem" to "messaggio",
        "teclado" to "tastiera",
        "amigo" to "amico",
        "amor" to "amore",
        "tempo" to "tempo"
    )

    private val FR_PHRASES: List<Pair<String, String>> = listOf(
        "bom dia" to "bonjour",
        "boa tarde" to "bon après-midi",
        "boa noite" to "bonsoir",
        "tudo bem" to "tout va bien",
        "por favor" to "s'il vous plaît",
        "muito obrigado" to "merci beaucoup",
        "obrigado" to "merci",
        "obrigada" to "merci",
        "até logo" to "à bientôt",
        "olá" to "bonjour",
        "oi" to "salut",
        "sim" to "oui",
        "não" to "non",
        "você" to "vous",
        "eu" to "je",
        "agora" to "maintenant",
        "hoje" to "aujourd'hui",
        "amanhã" to "demain",
        "aqui" to "ici",
        "muito" to "très",
        "trabalho" to "travail",
        "mensagem" to "message",
        "teclado" to "clavier",
        "amigo" to "ami",
        "amor" to "amour",
        "tempo" to "temps"
    )

    fun process(
        text: String,
        action: AiAction,
        customPrompt: String = "",
        apiKey: String = "",
        model: String = KeyboardSettings.DEFAULT_GEMINI_MODEL
    ): AiResult {
        val cleanInput = text.trim()
        if (cleanInput.isEmpty() && action != AiAction.CUSTOM && action != AiAction.REPLY) {
            return AiResult(
                text = "",
                usedCloud = false,
                sourceLabel = "IA Local",
                warning = "Digite ou selecione algum texto primeiro."
            )
        }

        val trimmedKey = apiKey.trim()
        if (trimmedKey.isNotEmpty()) {
            try {
                val cloudText = callGemini(
                    apiKey = trimmedKey,
                    model = model.trim().ifEmpty { KeyboardSettings.DEFAULT_GEMINI_MODEL },
                    prompt = buildPrompt(cleanInput, action, customPrompt)
                )
                return AiResult(
                    text = cloudText,
                    usedCloud = true,
                    sourceLabel = "Gemini AI"
                )
            } catch (e: Exception) {
                val offline = processOffline(cleanInput, action, customPrompt)
                return AiResult(
                    text = offline,
                    usedCloud = false,
                    sourceLabel = "IA Local (fallback)",
                    warning = "Sem resposta do Gemini (${e.message?.take(48) ?: "erro de rede"})."
                )
            }
        }

        return AiResult(
            text = processOffline(cleanInput, action, customPrompt),
            usedCloud = false,
            sourceLabel = "IA Local"
        )
    }

    internal fun buildPrompt(text: String, action: AiAction, customPrompt: String): String {
        val rules = "Responda apenas com o texto final, sem explicações, sem aspas e mantendo o sentido original."
        return when (action) {
            AiAction.FIX_GRAMMAR -> "Corrija ortografia, acentuação, pontuação e gramática em português do texto abaixo. $rules\n\nTexto:\n$text"
            AiAction.TONE_PROFESSIONAL -> "Reescreva em português com tom profissional, claro e objetivo. $rules\n\nTexto:\n$text"
            AiAction.TONE_CASUAL -> "Reescreva em português com tom casual, leve e natural. $rules\n\nTexto:\n$text"
            AiAction.TONE_POLITE -> "Reescreva em português com tom muito educado e cordial. $rules\n\nTexto:\n$text"
            AiAction.TONE_SOCIAL -> "Reescreva em português em estilo descontraído para redes sociais com 1 ou 2 emojis pertinentes. $rules\n\nTexto:\n$text"
            AiAction.TONE_CONCISE -> "Reescreva em português de forma bem curta, direta e sem redundâncias. $rules\n\nTexto:\n$text"
            AiAction.EXPAND -> "Expanda o texto abaixo em português com mais clareza e contexto natural, sem inventar fatos específicos. $rules\n\nTexto:\n$text"
            AiAction.SUMMARIZE -> "Resuma o texto abaixo em português em 1 ou 2 frases claras. $rules\n\nTexto:\n$text"
            AiAction.REPLY -> "Sugira uma resposta curta, natural e educada em português para a mensagem abaixo. $rules\n\nMensagem:\n${text.ifEmpty { "Oi, tudo bem?" }}"
            AiAction.TRANSLATE_EN -> "Traduza para inglês natural. $rules\n\nTexto:\n$text"
            AiAction.TRANSLATE_ES -> "Traduza para espanhol natural. $rules\n\nTexto:\n$text"
            AiAction.TRANSLATE_IT -> "Traduza para italiano natural. $rules\n\nTexto:\n$text"
            AiAction.TRANSLATE_FR -> "Traduza para francês natural. $rules\n\nTexto:\n$text"
            AiAction.CUSTOM -> {
                val instruction = customPrompt.trim().ifEmpty { "Melhore este texto em português." }
                "Instrução do usuário: $instruction\n$rules\n\nTexto de referência:\n$text"
            }
        }
    }

    internal fun processOffline(text: String, action: AiAction, customPrompt: String = ""): String {
        val base = fixGrammarOffline(text)
        return when (action) {
            AiAction.FIX_GRAMMAR -> base
            AiAction.TONE_PROFESSIONAL -> toProfessional(base)
            AiAction.TONE_CASUAL -> toCasual(base)
            AiAction.TONE_POLITE -> toPolite(base)
            AiAction.TONE_SOCIAL -> toSocial(base)
            AiAction.TONE_CONCISE -> toConcise(base)
            AiAction.EXPAND -> toExpanded(base)
            AiAction.SUMMARIZE -> summarizeOffline(base)
            AiAction.REPLY -> suggestReplyOffline(text)
            AiAction.TRANSLATE_EN -> translateOffline(base, EN_PHRASES)
            AiAction.TRANSLATE_ES -> translateOffline(base, ES_PHRASES)
            AiAction.TRANSLATE_IT -> translateOffline(base, IT_PHRASES)
            AiAction.TRANSLATE_FR -> translateOffline(base, FR_PHRASES)
            AiAction.CUSTOM -> {
                val p = customPrompt.lowercase(PT_BR)
                when {
                    "ingl" in p || "english" in p -> translateOffline(base, EN_PHRASES)
                    "espan" in p -> translateOffline(base, ES_PHRASES)
                    "ital" in p -> translateOffline(base, IT_PHRASES)
                    "franc" in p -> translateOffline(base, FR_PHRASES)
                    "formal" in p || "profiss" in p -> toProfessional(base)
                    "casual" in p || "informal" in p -> toCasual(base)
                    "educ" in p || "gentil" in p -> toPolite(base)
                    "emoji" in p || "social" in p -> toSocial(base)
                    "resum" in p -> summarizeOffline(base)
                    "curt" in p || "concis" in p -> toConcise(base)
                    else -> base
                }
            }
        }
    }

    fun fixGrammarOffline(input: String): String {
        if (input.isBlank()) return ""
        var result = input.replace(Regex("\\s+"), " ").trim()
        result = result.replace(Regex("\\s+([,.!?;:])"), "$1")
        result = result.replace(Regex("([,.!?;:])([^\\s0-9.,!?;:])"), "$1 $2")

        // Fix common Portuguese abbreviations and missing accents word-by-word
        val wordRegex = Regex("[\\p{L}]+")
        result = wordRegex.replace(result) { match ->
            val word = match.value
            val corrected = PortugueseEngine.autoCorrectWord(word)
            corrected ?: word
        }

        // Common multi-word fixes
        result = result
            .replace(Regex("\\bpor\\s+q\\b", RegexOption.IGNORE_CASE), "por que")
            .replace(Regex("\\bpra\\s+mim\\b", RegexOption.IGNORE_CASE), "para mim")
            .replace(Regex("\\bta\\s+bom\\b", RegexOption.IGNORE_CASE), "está bom")
            .replace(Regex("\\btudo\\s+b\\b", RegexOption.IGNORE_CASE), "tudo bem")

        result = capitalizeSentences(result)
        if (result.isNotEmpty() && result.last().isLetterOrDigit()) {
            result += "."
        }
        return result
    }

    private fun capitalizeSentences(input: String): String {
        val chars = input.toCharArray()
        var capitalizeNext = true
        for (i in chars.indices) {
            val c = chars[i]
            if (capitalizeNext && c.isLetter()) {
                chars[i] = c.uppercaseChar()
                capitalizeNext = false
            } else if (c == '.' || c == '!' || c == '?' || c == '\n') {
                capitalizeNext = true
            }
        }
        return String(chars)
    }

    private fun toProfessional(text: String): String {
        var r = text
            .replace(Regex("\\b(oi|eae|e aí|fala)\\b", RegexOption.IGNORE_CASE), "Olá")
            .replace(Regex("\\b(tá|ta)\\b", RegexOption.IGNORE_CASE), "está")
            .replace(Regex("\\b(tô|to)\\b", RegexOption.IGNORE_CASE), "estou")
            .replace(Regex("\\b(pra|pro)\\b", RegexOption.IGNORE_CASE)) { m ->
                if (m.value.equals("pro", ignoreCase = true)) "para o" else "para"
            }
            .replace(Regex("\\b(valeu|vlw)\\b", RegexOption.IGNORE_CASE), "Agradeço")
            .replace(Regex("\\b(blz|beleza)\\b", RegexOption.IGNORE_CASE), "Perfeito")
            .replace(Regex("!+"), ".")
        r = capitalizeSentences(r)
        if (!r.lowercase(PT_BR).startsWith("olá") && !r.lowercase(PT_BR).startsWith("prezado")) {
            r = "Olá. $r"
        }
        return r
    }

    private fun toCasual(text: String): String {
        var r = text
            .replace(Regex("\\bprezado\\(a\\)|prezado\\b", RegexOption.IGNORE_CASE), "Oi")
            .replace(Regex("\\bAgradeço\\b", RegexOption.IGNORE_CASE), "Valeu")
            .replace(Regex("\\bpara o\\b", RegexOption.IGNORE_CASE), "pro")
            .replace(Regex("\\bestou\\b", RegexOption.IGNORE_CASE), "tô")
            .replace(Regex("\\bestá\\b", RegexOption.IGNORE_CASE), "tá")
        if (r.endsWith(".")) r = r.dropLast(1)
        return capitalizeSentences(r)
    }

    private fun toPolite(text: String): String {
        var r = text.trimEnd('.', '!')
        val lower = r.lowercase(PT_BR)
        r = when {
            lower.startsWith("manda ") ->
                "Você poderia, por favor, enviar ${r.substring(6)}?"
            lower.startsWith("envia ") ->
                "Você poderia, por favor, enviar ${r.substring(6)}?"
            lower.startsWith("faz ") ->
                "Você poderia, por gentileza, fazer ${r.substring(4)}?"
            lower.startsWith("faça ") ->
                "Você poderia, por gentileza, fazer ${r.substring(5)}?"
            "por favor" in lower || "gentileza" in lower ->
                "$r. Muito obrigado pela atenção!"
            else ->
                "Por gentileza, ${r.replaceFirstChar { it.lowercase(PT_BR) }}. Agradeço desde já!"
        }
        return capitalizeSentences(r)
    }

    private fun toSocial(text: String): String {
        var r = text.trimEnd('.')
        val lower = r.lowercase(PT_BR)
        val emoji = when {
            "obrigad" in lower || "valeu" in lower -> "🙏✨"
            "bom dia" in lower -> "☀️😊"
            "boa noite" in lower -> "🌙✨"
            "parabéns" in lower || "festa" in lower -> "🎉🥳"
            "amor" in lower || "amo" in lower -> "💜✨"
            "ideia" in lower || "ótim" in lower || "incrível" in lower -> "🚀✨"
            else -> "✨😊"
        }
        return "$r $emoji"
    }

    private fun toConcise(text: String): String {
        val fillers = listOf(
            "na verdade", "basicamente", "se possível", "por gentileza",
            "eu queria dizer que", "gostaria de saber se", "só para avisar que",
            "tipo assim", "eu acho que"
        )
        var r = text
        fillers.forEach { f ->
            r = r.replace(Regex("\\b${Regex.escape(f)}\\b[, ]*", RegexOption.IGNORE_CASE), "")
        }
        r = r.replace(Regex("\\s+"), " ").trim()
        val firstSentence = r.split(Regex("(?<=[.!?])\\s+")).firstOrNull() ?: r
        return capitalizeSentences(firstSentence)
    }

    private fun toExpanded(text: String): String {
        val clean = text.trimEnd('.', '!', '?')
        return "$clean. Se precisar de mais algum detalhe ou quiser ajustar alguma informação, é só avisar que eu continuo por aqui para ajudar."
    }

    private fun summarizeOffline(text: String): String {
        val sentences = text.split(Regex("(?<=[.!?])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
        if (sentences.size <= 1) return text
        return "${sentences.first()} ${sentences.last()}"
    }

    private fun suggestReplyOffline(incoming: String): String {
        val lower = incoming.lowercase(PT_BR)
        return when {
            "bom dia" in lower -> "Bom dia! Tudo ótimo por aqui, e com você?"
            "boa tarde" in lower -> "Boa tarde! Como posso te ajudar hoje?"
            "boa noite" in lower -> "Boa noite! Descansa bem e qualquer coisa me chama."
            "tudo bem" in lower || "como vai" in lower -> "Tudo ótimo por aqui, obrigado por perguntar! E você?"
            "obrigad" in lower || "valeu" in lower -> "Por nada! Sempre que precisar é só avisar."
            "?" in incoming -> "Combinado, vou verificar e já te retorno com uma resposta!"
            else -> "Perfeito, recebido! Obrigado por avisar."
        }
    }

    private fun translateOffline(text: String, dictionary: List<Pair<String, String>>): String {
        var r = text
        dictionary.sortedByDescending { it.first.length }.forEach { (pt, target) ->
            r = r.replace(Regex("\\b${Regex.escape(pt)}\\b", RegexOption.IGNORE_CASE), target)
        }
        return capitalizeSentences(r)
    }

    internal fun parseGeminiResponse(jsonBody: String): String {
        val root = JSONObject(jsonBody)
        val candidates = root.optJSONArray("candidates")
            ?: throw IllegalStateException("Resposta vazia")
        if (candidates.length() == 0) {
            throw IllegalStateException("Sem candidatos")
        }
        val content = candidates.getJSONObject(0).optJSONObject("content")
            ?: throw IllegalStateException("Sem conteúdo")
        val parts = content.optJSONArray("parts")
            ?: throw IllegalStateException("Sem texto")
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            sb.append(parts.getJSONObject(i).optString("text", ""))
        }
        val text = sb.toString().trim()
        if (text.isEmpty()) throw IllegalStateException("Texto vazio")
        return text
    }

    private fun callGemini(apiKey: String, model: String, prompt: String): String {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"
        val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 8000
            readTimeout = 15000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        }

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.4)
                    put("maxOutputTokens", 512)
                }
            )
        }

        try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use {
                it.write(payload.toString())
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val responseText = BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).use {
                it.readText()
            }
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            return parseGeminiResponse(responseText)
        } finally {
            conn.disconnect()
        }
    }
}

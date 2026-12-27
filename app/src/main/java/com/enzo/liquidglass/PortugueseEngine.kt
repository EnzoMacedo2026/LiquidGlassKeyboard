package com.enzo.liquidglass

import android.content.Context
import java.util.Locale

/**
 * Portuguese (BR) language engine: long-press accents, smart autocorrection,
 * prefix-based suggestions, and lightweight local user word learning.
 */
object PortugueseEngine {
    private const val PREFS_NAME = "liquid_glass_dict"
    private const val KEY_LEARNED = "learned_words"
    private val PT_BR = Locale("pt", "BR")

    private val ACCENTS: Map<String, List<String>> = mapOf(
        "a" to listOf("á", "à", "â", "ã", "ä", "ª"),
        "e" to listOf("é", "è", "ê", "ë"),
        "i" to listOf("í", "ì", "î", "ï"),
        "o" to listOf("ó", "ò", "ô", "õ", "ö", "º"),
        "u" to listOf("ú", "ù", "û", "ü"),
        "c" to listOf("ç"),
        "n" to listOf("ñ"),
        "y" to listOf("ý"),
        "s" to listOf("$", "§"),
        "q" to listOf("1"),
        "w" to listOf("2"),
        "r" to listOf("4"),
        "t" to listOf("5"),
        "p" to listOf("0"),
        "." to listOf("?", "!", ",", ";", ":", "…", "-", "@"),
        "," to listOf("...", "?", "!", ";", ":", "'", "\""),
        "-" to listOf("_", "–", "—", "•"),
        "?" to listOf("¿", "!", "?!"),
        "!" to listOf("¡", "?", "!?"),
        "\"" to listOf("“", "”", "'", "«", "»"),
        "'" to listOf("‘", "’", "`", "\"")
    )

    private val NUMBER_ALT: Map<String, String> = mapOf(
        "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
        "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0"
    )

    val AUTOCORRECT_MAP: Map<String, String> = mapOf(
        "nao" to "não",
        "voce" to "você",
        "voces" to "vocês",
        "tambem" to "também",
        "entao" to "então",
        "ja" to "já",
        "so" to "só",
        "ate" to "até",
        "ta" to "tá",
        "to" to "tô",
        "eh" to "é",
        "vc" to "você",
        "vcs" to "vocês",
        "tb" to "também",
        "tbm" to "também",
        "pq" to "porque",
        "mto" to "muito",
        "obg" to "obrigado",
        "cmg" to "comigo",
        "ctg" to "contigo",
        "acao" to "ação",
        "acoes" to "ações",
        "coracao" to "coração",
        "informacao" to "informação",
        "informacoes" to "informações",
        "configuracao" to "configuração",
        "configuracoes" to "configurações",
        "atualizacao" to "atualização",
        "opcao" to "opção",
        "opcoes" to "opções",
        "solucao" to "solução",
        "atencao" to "atenção",
        "questao" to "questão",
        "reuniao" to "reunião",
        "amanha" to "amanhã",
        "irmao" to "irmão",
        "irma" to "irmã",
        "pao" to "pão",
        "mae" to "mãe",
        "sao" to "são",
        "estao" to "estão",
        "farao" to "farão",
        "serao" to "serão",
        "estarao" to "estarão",
        "alguem" to "alguém",
        "ninguem" to "ninguém",
        "porem" to "porém",
        "alem" to "além",
        "parabens" to "parabéns",
        "posso" to "posso",
        "proximo" to "próximo",
        "proxima" to "próxima",
        "ultimo" to "último",
        "ultima" to "última",
        "unico" to "único",
        "unica" to "única",
        "facil" to "fácil",
        "dificil" to "difícil",
        "rapido" to "rápido",
        "rapida" to "rápida",
        "otimo" to "ótimo",
        "otima" to "ótima",
        "numero" to "número",
        "numeros" to "números",
        "pagina" to "página",
        "musica" to "música",
        "video" to "vídeo",
        "horario" to "horário",
        "necessario" to "necessário",
        "possivel" to "possível",
        "impossivel" to "impossível",
        "inteligencia" to "inteligência",
        "experiencia" to "experiência",
        "portugues" to "português",
        "ingles" to "inglês",
        "cafe" to "café",
        "aviao" to "avião",
        "sabado" to "sábado",
        "terca" to "terça",
        "comecar" to "começar",
        "comeca" to "começa",
        "endereco" to "endereço",
        "preço" to "preço",
        "preco" to "preço",
        "serviço" to "serviço",
        "servico" to "serviço",
        "espaco" to "espaço",
        "cabeca" to "cabeça",
        "forca" to "força",
        "crianca" to "criança",
        "diferenca" to "diferença",
        "lembranca" to "lembrança",
        "licenca" to "licença",
        "abraco" to "abraço",
        "abracos" to "abraços",
        "gracas" to "graças",
        "faca" to "faça",
        "peco" to "peço",
        "depois" to "depois",
        "tres" to "três",
        "mes" to "mês",
        "pais" to "país",
        "agua" to "água",
        "ideia" to "ideia",
        "historia" to "história",
        "memoria" to "memória",
        "familia" to "família",
        "saude" to "saúde",
        "dicionario" to "dicionário",
        "aniversario" to "aniversário",
        "calendario" to "calendário",
        "proprio" to "próprio",
        "propria" to "própria",
        "serio" to "sério",
        "seria" to "séria",
        "alias" to "aliás",
        "atras" to "atrás",
        "atraves" to "através",
        "tamben" to "também",
        "comigo" to "comigo",
        "ola" to "olá"
    )

    private val COMMON_WORDS: List<String> = listOf(
        "que", "não", "para", "com", "uma", "por", "mais", "como", "mas", "foi",
        "você", "muito", "está", "também", "isso", "tudo", "bem", "bom", "boa", "dia",
        "noite", "tarde", "olá", "oi", "obrigado", "obrigada", "favor", "pode", "posso",
        "vamos", "estou", "estava", "tenho", "tem", "fazer", "agora", "aqui", "hoje",
        "amanhã", "ontem", "sempre", "nunca", "quando", "onde", "porque", "porém",
        "então", "ainda", "depois", "antes", "mesmo", "sobre", "entre", "outro", "outra",
        "nosso", "nossa", "seu", "sua", "meu", "minha", "ele", "ela", "eles", "elas",
        "nós", "vocês", "qual", "quem", "quanto", "melhor", "maior", "menor", "novo",
        "nova", "tempo", "coisa", "vida", "casa", "trabalho", "mundo", "gente", "pessoa",
        "texto", "mensagem", "enviar", "responder", "confirmar", "configuração",
        "teclado", "português", "inteligência", "artificial", "ótimo", "ótima", "legal",
        "claro", "certo", "verdade", "ideia", "problema", "solução", "abraço", "abraços",
        "até", "logo", "pronto", "valeu", "beleza", "tranquilo", "rápido", "fácil",
        "difícil", "possível", "importante", "preciso", "quero", "gostaria", "espero",
        "desculpa", "desculpe", "licença", "parabéns", "saúde", "família", "número",
        "espaço", "começar", "terminar", "atualizar", "salvar", "copiar", "colar"
    )

    private val NEXT_WORD_HINTS: Map<String, List<String>> = mapOf(
        "bom" to listOf("dia", "trabalho", "saber"),
        "boa" to listOf("tarde", "noite", "ideia"),
        "por" to listOf("favor", "que", "isso"),
        "tudo" to listOf("bem", "certo", "ótimo"),
        "obrigado" to listOf("por", "pela", "mesmo"),
        "até" to listOf("logo", "amanhã", "mais"),
        "muito" to listOf("obrigado", "bom", "bem"),
        "eu" to listOf("estou", "quero", "tenho"),
        "você" to listOf("está", "pode", "quer"),
        "não" to listOf("sei", "tenho", "consigo")
    )

    fun subLabelFor(key: String, showNumberHints: Boolean): String? {
        if (!showNumberHints) return null
        return NUMBER_ALT[key.lowercase(PT_BR)]
    }

    fun accentsFor(key: String, shifted: Boolean, includeNumberHint: Boolean): List<String> {
        val lower = key.lowercase(PT_BR)
        val raw = ACCENTS[lower]?.toMutableList() ?: mutableListOf()
        if (includeNumberHint) {
            val digit = NUMBER_ALT[lower]
            if (digit != null && digit !in raw) {
                raw.add(0, digit)
            }
        }
        if (raw.isEmpty()) return emptyList()
        return if (shifted) {
            raw.map { ch ->
                if (ch.length == 1 && ch[0].isLetter()) ch.uppercase(PT_BR) else ch
            }
        } else {
            raw
        }
    }

    fun extractCurrentWord(textBeforeCursor: String): String {
        if (textBeforeCursor.isEmpty()) return ""
        val sb = StringBuilder()
        for (i in textBeforeCursor.length - 1 downTo 0) {
            val c = textBeforeCursor[i]
            if (c.isLetterOrDigit() || c == '-' || c == '\'') {
                sb.append(c)
            } else {
                break
            }
        }
        return sb.reverse().toString()
    }

    fun extractLastCompletedWord(textBeforeCursor: String): String {
        val trimmed = textBeforeCursor.trimEnd()
        return extractCurrentWord(trimmed).lowercase(PT_BR)
    }

    fun autoCorrectWord(word: String): String? {
        if (word.length < 2) return null
        val lower = word.lowercase(PT_BR)
        val corrected = AUTOCORRECT_MAP[lower] ?: return null
        if (corrected == lower) return null
        return applyCasePattern(word, corrected)
    }

    fun suggestions(
        currentWord: String,
        textBeforeCursor: String = "",
        learnedWords: Set<String> = emptySet(),
        limit: Int = 3
    ): List<String> {
        if (currentWord.isEmpty()) {
            val prev = extractLastCompletedWord(textBeforeCursor)
            val nextHints = NEXT_WORD_HINTS[prev]
            if (!nextHints.isNullOrEmpty()) return nextHints.take(limit)
            return listOf("Olá", "Tudo", "Obrigado").take(limit)
        }

        val lower = currentWord.lowercase(PT_BR)
        val results = linkedSetOf<String>()

        // 1. Exact autocorrect match first
        AUTOCORRECT_MAP[lower]?.let { corrected ->
            if (corrected != lower) {
                results.add(applyCasePattern(currentWord, corrected))
            }
        }

        // 2. Learned words starting with prefix
        learnedWords.asSequence()
            .filter { it.lowercase(PT_BR).startsWith(lower) && it.lowercase(PT_BR) != lower }
            .sortedBy { it.length }
            .forEach { if (results.size < limit) results.add(applyCasePattern(currentWord, it)) }

        // 3. Common PT-BR words starting with prefix
        COMMON_WORDS.asSequence()
            .filter { it.lowercase(PT_BR).startsWith(lower) && it.lowercase(PT_BR) != lower }
            .forEach { if (results.size < limit) results.add(applyCasePattern(currentWord, it)) }

        // 4. Autocorrect targets starting with prefix (helps accented matches)
        if (results.size < limit) {
            AUTOCORRECT_MAP.values.asSequence()
                .filter { it.lowercase(PT_BR).startsWith(lower) && it.lowercase(PT_BR) != lower }
                .forEach { if (results.size < limit) results.add(applyCasePattern(currentWord, it)) }
        }

        return results.take(limit)
    }

    fun shouldAutoCapitalize(textBeforeCursor: String): Boolean {
        if (textBeforeCursor.isEmpty()) return true
        val trimmed = textBeforeCursor.trimEnd(' ', '\t')
        if (trimmed.isEmpty()) return true
        val last = trimmed.last()
        return last == '.' || last == '!' || last == '?' || last == '\n'
    }

    fun applyCasePattern(source: String, replacement: String): String {
        if (source.isEmpty() || replacement.isEmpty()) return replacement
        return when {
            source.length > 1 && source.all { !it.isLetter() || it.isUpperCase() } ->
                replacement.uppercase(PT_BR)
            source[0].isUpperCase() ->
                replacement.replaceFirstChar { if (it.isLowerCase()) it.titlecase(PT_BR) else it.toString() }
            else -> replacement
        }
    }

    fun loadLearnedWords(context: Context): Set<String> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getStringSet(KEY_LEARNED, emptySet())?.toSet() ?: emptySet()
    }

    fun learnWord(context: Context, word: String) {
        val clean = word.trim()
        if (clean.length < 3 || clean.length > 28 || clean.any { !it.isLetter() }) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = (prefs.getStringSet(KEY_LEARNED, emptySet()) ?: emptySet()).toMutableSet()
        updated.add(clean.lowercase(PT_BR))
        if (updated.size > 200) {
            updated.remove(updated.first())
        }
        prefs.edit().putStringSet(KEY_LEARNED, updated).apply()
    }
}

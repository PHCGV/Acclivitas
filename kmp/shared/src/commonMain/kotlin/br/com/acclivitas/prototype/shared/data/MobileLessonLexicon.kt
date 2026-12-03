package br.com.acclivitas.prototype.shared.data

data class MobileWordSense(val start: Int, val end: Int, val surface: String, val meaning: String)
data class MobileLessonText(val text: String, val words: List<MobileWordSense> = emptyList())

/** Small authored glossary for this lesson; never searches hidden answers or user drafts. */
object MobileLessonLexicon {
    private val senses = mapOf(
        "hello" to "olá", "hi" to "oi · cumprimento informal", "my" to "meu / minha",
        "name" to "nome", "is" to "é / está · forma de be", "i" to "eu", "am" to "sou / estou · usado com I",
        "i'm" to "eu sou / eu estou · contração de I am", "your" to "seu / sua; de você",
        "classmate" to "colega de turma", "good" to "bom / boa", "morning" to "manhã",
        "the" to "o / a / os / as", "new" to "novo / nova", "assistant" to "assistente",
        "nice" to "agradável / bom", "to" to "para / a; também introduz um verbo no infinitivo",
        "meet" to "conhecer / encontrar", "you" to "você / vocês",
        "maya" to "nome de pessoa", "leo" to "nome de pessoa", "priya" to "nome de pessoa",
        "mina" to "nome de pessoa", "sam" to "nome de pessoa",
    )
    private val token = Regex("[A-Za-z]+(?:['’][A-Za-z]+)?")

    fun english(text: String): MobileLessonText = MobileLessonText(text, token.findAll(text).mapNotNull { match ->
        senses[match.value.lowercase().replace('’', '\'')]?.let {
            MobileWordSense(match.range.first, match.range.last + 1, match.value, it)
        }
    }.toList())

    /** Each Boolean marks an editorial English run. Portuguese is never dictionary-matched. */
    private fun runs(vararg parts: Pair<String, Boolean>): MobileLessonText {
        val text = StringBuilder()
        val words = mutableListOf<MobileWordSense>()
        for ((part, isEnglish) in parts) {
            val offset = text.length
            if (isEnglish) words += english(part).words.map { it.copy(start = it.start + offset, end = it.end + offset) }
            text.append(part)
        }
        return MobileLessonText(text.toString(), words)
    }
    private val explanations = listOf(
        runs("My name is Maya" to true, " significa Meu nome é Maya." to false),
        runs("Leo se apresenta com " to false, "I am Leo" to true, " e diz que é seu colega de turma." to false),
        runs("I'm" to true, " é a forma curta de " to false, "I am" to true, ". Use " to false, "I'm" to true, " antes de Priya." to false),
        runs("My name is Sam" to true, " e " to false, "I'm Sam" to true, " são duas formas de apresentar esse nome." to false),
        runs("Nice to meet you" to true, " demonstra prazer em conhecer a outra pessoa." to false),
        runs("Nice to meet you" to true, " significa Prazer em conhecer você." to false),
    ).associateBy { it.text }

    fun explanation(text: String): MobileLessonText = explanations[text] ?: MobileLessonText(text)

    fun prompt(text: String): MobileLessonText = when (text) {
        "Complete a apresentação de Priya." -> runs("Complete a apresentação de " to false, "Priya" to true, "." to false)
        "Apresente-se em inglês usando o nome Sam." -> runs("Apresente-se em inglês usando o nome " to false, "Sam" to true, "." to false)
        "Diga a apresentação de Maya em inglês." -> runs("Diga a apresentação de " to false, "Maya" to true, " em inglês." to false)
        "O que Maya diz ao terminar a apresentação?" -> runs("O que " to false, "Maya" to true, " diz ao terminar a apresentação?" to false)
        else -> MobileLessonText(text)
    }

    fun option(text: String): MobileLessonText = if (text in setOf("Leo", "Priya", "Mina", "Maya")) english(text) else MobileLessonText(text)

    fun help(position: Int): MobileLessonText = when (position) {
        0 -> runs("Procure a expressão " to false, "My name is" to true, ". O nome aparece logo depois." to false)
        1 -> runs("A expressão " to false, "your classmate" to true, " significa seu colega de turma. Procure quem se apresenta." to false)
        2 -> runs("Use uma forma de " to false, "I am" to true, " antes do nome da pessoa." to false)
        3 -> runs("Você pode começar com " to false, "My name is" to true, " ou " to false, "I'm" to true, "." to false)
        else -> runs("Comece com " to false, "Hello" to true, ", diga o nome e termine com " to false, "Nice to meet you" to true, "." to false)
    }
}

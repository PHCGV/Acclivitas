package br.com.acclivitas.prototype.shared.data

/** Composes one modern Hangul syllable from compatibility jamo, matching the HTML authoring preview. */
object HangulSyllableComposer {
    private const val INITIALS = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private const val VOWELS = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
    private val finals = listOf(
        "", "ㄱ", "ㄲ", "ㄳ", "ㄴ", "ㄵ", "ㄶ", "ㄷ", "ㄹ", "ㄺ", "ㄻ", "ㄼ", "ㄽ", "ㄾ", "ㄿ", "ㅀ",
        "ㅁ", "ㅂ", "ㅄ", "ㅅ", "ㅆ", "ㅇ", "ㅈ", "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ",
    )

    /** Returns null for an unknown or malformed jamo sequence instead of inventing a syllable. */
    fun compose(initial: String, vowel: String, final: String? = null): String? {
        val initialChar = initial.singleOrNull() ?: return null
        val vowelChar = vowel.singleOrNull() ?: return null
        val initialIndex = INITIALS.indexOf(initialChar)
        val vowelIndex = VOWELS.indexOf(vowelChar)
        val finalIndex = when {
            final.isNullOrEmpty() -> 0
            final.length == 1 -> finals.indexOf(final)
            else -> -1
        }
        if (initialIndex < 0 || vowelIndex < 0 || finalIndex < 0) return null

        val codePoint = 0xAC00 + (initialIndex * VOWELS.length + vowelIndex) * finals.size + finalIndex
        return codePoint.toChar().toString()
    }
}

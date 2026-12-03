package br.com.acclivitas.prototype.shared.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class HangulSyllableComposerTest {
    @Test
    fun composesSupportedJamoIntoUnicodeSyllables() {
        assertEquals("하", HangulSyllableComposer.compose("ㅎ", "ㅏ"))
        assertEquals("호", HangulSyllableComposer.compose("ㅎ", "ㅗ"))
        assertEquals("히", HangulSyllableComposer.compose("ㅎ", "ㅣ"))
        assertEquals("한", HangulSyllableComposer.compose("ㅎ", "ㅏ", "ㄴ"))
        assertEquals("화", HangulSyllableComposer.compose("ㅎ", "ㅘ"))
    }

    @Test
    fun mapsEveryModernHangulInitialVowelAndFinalToItsUnicodeSyllable() {
        val initials = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
        val vowels = "ㅏㅐㅑㅒㅓㅔㅕㅖㅗㅘㅙㅚㅛㅜㅝㅞㅟㅠㅡㅢㅣ"
        val finals = listOf(
            "", "ㄱ", "ㄲ", "ㄳ", "ㄴ", "ㄵ", "ㄶ", "ㄷ", "ㄹ", "ㄺ", "ㄻ", "ㄼ", "ㄽ", "ㄾ", "ㄿ", "ㅀ",
            "ㅁ", "ㅂ", "ㅄ", "ㅅ", "ㅆ", "ㅇ", "ㅈ", "ㅊ", "ㅋ", "ㅌ", "ㅍ", "ㅎ",
        )
        var checked = 0
        for ((initialIndex, initial) in initials.withIndex()) {
            for ((vowelIndex, vowel) in vowels.withIndex()) {
                for ((finalIndex, final) in finals.withIndex()) {
                    val expected = (0xAC00 + (initialIndex * vowels.length + vowelIndex) * finals.size + finalIndex).toChar().toString()
                    assertEquals(expected, HangulSyllableComposer.compose(initial.toString(), vowel.toString(), final))
                    checked++
                }
            }
        }
        assertEquals(11_172, checked)
    }

    @Test
    fun rejectsUnknownOrMultiCharacterJamoInsteadOfShowingWrongSyllables() {
        assertNull(HangulSyllableComposer.compose("x", "ㅏ"))
        assertNull(HangulSyllableComposer.compose("ㅎ", "ㅎ"))
        assertNull(HangulSyllableComposer.compose("ㅎㄴ", "ㅏ"))
        assertNull(HangulSyllableComposer.compose("ㅎ", "ㅏ", "x"))
    }
}

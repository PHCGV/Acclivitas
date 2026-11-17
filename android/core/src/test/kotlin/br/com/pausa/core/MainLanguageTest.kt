package br.com.pausa.core

import org.junit.Assert.assertEquals
import org.junit.Test

class MainLanguageTest {
    @Test fun resolvesExplicitPreferenceAndDeviceFallback() {
        assertEquals(MainLanguage.ENGLISH, MainLanguage.resolve(null, "en-GB"))
        assertEquals(MainLanguage.PORTUGUESE, MainLanguage.resolve(null, "pt-PT"))
        assertEquals(MainLanguage.PORTUGUESE, MainLanguage.resolve(null, "ja-JP"))
        assertEquals(MainLanguage.ENGLISH, MainLanguage.resolve("en", "pt-BR"))
        assertEquals(MainLanguage.PORTUGUESE, MainLanguage.resolve("pt-BR", "en-US"))
    }

    @Test fun pairingDoesNotAffectSpanish() {
        assertEquals("en", MainLanguage.PORTUGUESE.studyLanguage("en"))
        assertEquals("pt", MainLanguage.ENGLISH.studyLanguage("en"))
        assertEquals("es", MainLanguage.ENGLISH.studyLanguage("es"))
        assertEquals("es", MainLanguage.PORTUGUESE.studyLanguage("es"))
        assertEquals(StudyCourse.PORTUGUESE.id, StudyCourse.selected("pt"))
    }
}

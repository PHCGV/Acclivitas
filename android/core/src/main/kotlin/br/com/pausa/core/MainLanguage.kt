package br.com.pausa.core

import java.util.Locale

enum class MainLanguage(val tag: String, val pairedCourseLanguage: String) {
    PORTUGUESE("pt-BR", "en"),
    ENGLISH("en", "pt");

    fun studyLanguage(selection: String): String =
        if (selection == StudyLanguage.SPANISH.code) selection else pairedCourseLanguage

    companion object {
        fun resolve(preference: String?, systemTag: String): MainLanguage =
            entries.firstOrNull { it.tag == preference }
                ?: if (Locale.forLanguageTag(systemTag).language == "en") ENGLISH else PORTUGUESE
    }
}

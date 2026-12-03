package br.com.acclivitas.prototype.shared.presentation

import br.com.pausa.core.ExerciseKind
import br.com.pausa.core.StudyItem
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class QuestionPresentationTest {
    @Test fun comprehensionKeepsInstructionPassageAndQuestionSeparate() {
        val item = StudyItem("q", ExerciseKind.CHOICE,
            "Leia a situação e escolha a resposta.\nHello. My name is Maya.\nQual é o nome de quem fala?",
            "Maya", explanation = "Maya se apresenta.")
        val view = presentStudyQuestion(item)
        assertEquals("Qual é o nome de quem fala?", view.title)
        assertEquals("Hello. My name is Maya.", view.passage)
        assertEquals("Leia a situação e escolha a resposta.", view.support)
    }

    @Test fun gapKeepsBankAndInstructionWithoutShowingTheCompletedReference() {
        val item = StudyItem("q", ExerciseKind.GAP,
            "Complete com uma palavra. Banco: is · am · are\nMy name ____ Maya.",
            "My name is Maya.", explanation = "Use is.")
        val view = presentStudyQuestion(item)
        assertEquals(listOf("is", "am", "are"), view.bank)
        assertEquals("My name ____ Maya.", view.passage)
        assertTrue(!view.passage.contains(item.reference))
        assertEquals("Complete com uma palavra.", view.support)
    }
    @Test fun gapKeepsItsContextWithoutLeakingTheCompletedReference() {
        val item = StudyItem("context-gap", ExerciseKind.GAP,
            "Complete a conversa. Banco: Buongiorno · Buonasera\n____, signora.",
            "Buonasera, signora.", explanation = "Cumprimento ao chegar.", context = "Na rua, à noite")
        val view = presentStudyQuestion(item)
        assertTrue(view.support.contains("Na rua, à noite"))
        assertEquals("____, signora.", view.passage)
        assertTrue(!view.passage.contains(item.reference))
    }
}

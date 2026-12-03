package br.com.pausa.core

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StudyRulesTest {
    @Test fun `course accepts common contractions and comma variations without changing meaning`() {
        val course = StudyItem("course:a1-01:16", ExerciseKind.TEXT, "Traduza", "I am fine, thank you.",
            listOf("I am fine, thank you."), explanation = "Saudação")
        assertTrue(StudyRules.correct(course, StudyAnswer.Text("I'm fine thank you")))
        assertTrue(StudyRules.correct(course.copy(kind=ExerciseKind.SPEAK), StudyAnswer.Spoken("I’m fine thank you")))
        assertFalse(StudyRules.correct(course, StudyAnswer.Text("I am not fine, thank you")))
        assertFalse(StudyRules.correct(course, StudyAnswer.Text("I'm fine, thanks")))
        assertTrue(StudyRules.correct(course.copy(accepted=course.accepted+"I'm fine, thanks."), StudyAnswer.Text("I'm fine thanks")))
        val negative=course.copy(accepted=listOf("You are not late."))
        assertTrue(StudyRules.correct(negative, StudyAnswer.Text("You aren't late")))
        assertFalse(StudyRules.correct(negative, StudyAnswer.Text("You're late")))
        assertFalse(StudyRules.correct(course.copy(accepted=listOf("He has gone")), StudyAnswer.Text("He's gone")))
    }
    @Test fun `imported decks require explicit variants and preserve numeric punctuation`() {
        val deck=StudyItem("deck:custom:1",ExerciseKind.TEXT,"Traduza","I am fine, thank you.",listOf("I am fine, thank you."),explanation="")
        assertFalse(StudyRules.correct(deck,StudyAnswer.Text("I'm fine thank you")))
        assertTrue(StudyRules.correct(deck.copy(accepted=deck.accepted+"I'm fine thank you"),StudyAnswer.Text("I'm fine thank you")))
        assertFalse(StudyRules.correct(deck.copy(id="course:test",accepted=listOf("It costs 1,50")),StudyAnswer.Text("It costs 150")))
    }
    private val item = StudyItem("x", ExerciseKind.TEXT, "Traduza", "Good morning.", listOf("Good morning", "Morning"), explanation = "Uma saudação.")
    @Test fun `answers normalize unicode case whitespace and final punctuation but preserve accents`() {
        assertTrue(StudyRules.correct(item, StudyAnswer.Text("  GOOD   morning! ")))
        assertTrue(StudyRules.correct(item, StudyAnswer.Text("Morning")))
        assertFalse(StudyRules.correct(item, StudyAnswer.Text("Good evening")))
        val accented = item.copy(accepted = listOf("avó"))
        assertFalse(StudyRules.correct(accented, StudyAnswer.Text("avo")))
    }
    @Test fun `speech requires final transcript and never uses pronunciation confidence as score`() {
        val speaking = item.copy(kind = ExerciseKind.SPEAK)
        assertTrue(StudyRules.correct(speaking, StudyAnswer.Spoken("good morning", true)))
        assertFalse(StudyRules.correct(speaking, StudyAnswer.Spoken("good morning", false)))
        assertFalse(StudyRules.correct(speaking, StudyAnswer.SelfRating(true)))
    }
    @Test fun `self evaluation cannot grade a verified exercise`() {
        assertFalse(StudyRules.correct(item, StudyAnswer.SelfRating(true)))
        assertTrue(StudyRules.correct(item.copy(kind = ExerciseKind.FLASHCARD), StudyAnswer.SelfRating(true)))
        assertFalse(StudyRules.correct(item.copy(kind = ExerciseKind.FLASHCARD), StudyAnswer.SelfRating(false)))
    }
    @Test fun `choice answers validate the selected index`() {
        val choice = item.copy(kind = ExerciseKind.CHOICE, options = listOf("a", "b", "c", "d"), correctIndex = 2)
        assertTrue(StudyRules.correct(choice, StudyAnswer.Choice(2)))
        assertFalse(StudyRules.correct(choice, StudyAnswer.Choice(8)))
    }
}

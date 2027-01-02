package com.example.schedule5v

import org.junit.Assert.assertTrue
import org.junit.Test

class LocalStudyEngineTest {
    @Test
    fun explainsKnownGradeFiveTopicWithoutNetwork() {
        val result = LocalStudyEngine.explain("Английский", "Am / is / are")
        assertTrue(result.contains("Am используется с I"))
        assertTrue(result.contains("She ___ my friend."))
    }

    @Test
    fun unknownTopicDoesNotReturnAnUnrelatedExplanation() {
        val result = LocalStudyEngine.explain("Математика", "плюс")
        assertTrue(result.contains("пока нет объяснения"))
        assertTrue(!result.contains("ТЕМА: Дроби"))
    }

    @Test
    fun englishCheckerFlagsCommonSubjectVerbAgreementErrors() {
        assertTrue(LocalStudyEngine.checkEnglish("She are happy").contains("нужно is"))
        assertTrue(LocalStudyEngine.checkEnglish("I is ready").contains("используется am"))
        assertTrue(LocalStudyEngine.checkEnglish("He have a pen").contains("используется has"))
    }

    @Test
    fun solvesArithmeticWithOrderAndParentheses() {
        assertTrue(LocalStudyEngine.solveMath("(24 + 6) / 5").contains("6"))
        assertTrue(LocalStudyEngine.solveMath("7 × 8 - 6").contains("50"))
        assertTrue(LocalStudyEngine.solveMath("8 / 0").contains("Делить на ноль нельзя"))
    }

    @Test
    fun quizOnlyReturnsTopicsForSelectedSubject() {
        val topic = LocalStudyEngine.quiz("Биология")
        assertTrue(topic != null)
        assertTrue(topic!!.subject == "Биология")
    }

    @Test
    fun quizSetHasNoRepeatedQuestionsAndRespectsSubject() {
        val questions = LocalStudyEngine.quizSet("Английский", 5)
        assertTrue(questions.isNotEmpty())
        assertTrue(questions.size <= 2)
        assertTrue(questions.all { it.subject == "Английский" })
        assertTrue(questions.map { it.title }.distinct().size == questions.size)
    }

    @Test
    fun dailyFlashcardIsStableForTheSameDay() {
        val first = LocalStudyEngine.dailyFlashcard("Все предметы", 42)
        val second = LocalStudyEngine.dailyFlashcard("Все предметы", 42)
        assertTrue(first != null)
        assertTrue(first == second)
        assertTrue(LocalStudyEngine.dailyFlashcard("Нет такого предмета", 42) == null)
    }
}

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
    fun englishCheckerFlagsCommonSubjectVerbAgreementErrors() {
        assertTrue(LocalStudyEngine.checkEnglish("She are happy").contains("нужно is"))
        assertTrue(LocalStudyEngine.checkEnglish("I is ready").contains("используется am"))
        assertTrue(LocalStudyEngine.checkEnglish("He have a pen").contains("используется has"))
    }

    @Test
    fun quizOnlyReturnsTopicsForSelectedSubject() {
        val topic = LocalStudyEngine.quiz("Биология")
        assertTrue(topic != null)
        assertTrue(topic!!.subject == "Биология")
    }
}

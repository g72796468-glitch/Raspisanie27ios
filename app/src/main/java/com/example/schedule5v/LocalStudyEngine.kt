package com.example.schedule5v

import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Deterministic offline study helpers. This is deliberately not presented as a
 * generative model: it provides local explanations and practice without network access.
 */
object LocalStudyEngine {
    data class Topic(val subject: String, val title: String, val explanation: String, val question: String, val answer: String)

    private val topics = listOf(
        Topic("Английский", "Am / is / are",
            "Am используется с I. Is — с he, she, it и одним предметом. Are — с you, we, they и множественным числом.",
            "She ___ my friend.", "is"),
        Topic("Английский", "Has / have",
            "Has используется с he, she, it. Have — с I, you, we, they. Например: She has a book. They have books.",
            "He ___ a new pen.", "has"),
        Topic("Биология", "Порядок таксонов",
            "Основные таксоны от большего к меньшему: царство → тип (у растений — отдел) → класс → отряд → семейство → род → вид.",
            "Какой таксон самый маленький?", "Вид"),
        Topic("История", "Древняя Греция",
            "Полис — самостоятельный город-государство. Афины известны развитием демократии, а Спарта — военным устройством общества.",
            "Как назывался город-государство в Древней Греции?", "Полис"),
        Topic("Математика", "Дроби",
            "Числитель показывает, сколько долей взяли, а знаменатель — на сколько равных частей разделили целое. При сложении дробей с одинаковыми знаменателями складывают числители.",
            "Сколько будет 2/7 + 3/7?", "5/7")
    )

    fun explain(subject: String, query: String): String {
        val normalized = query.trim().lowercase(Locale.ROOT)
        val topic = topics.firstOrNull {
            (subject == "Все предметы" || it.subject.equals(subject, true)) &&
                (normalized.isBlank() || it.title.lowercase(Locale.ROOT).contains(normalized) ||
                    it.explanation.lowercase(Locale.ROOT).contains(normalized) ||
                    normalized.split(Regex("\\s+")).any { word -> word.length > 3 && it.title.lowercase(Locale.ROOT).contains(word) })
        } ?: topics.firstOrNull { subject == "Все предметы" || it.subject.equals(subject, true) }
        return if (topic != null) "ТЕМА: ${topic.title}\n\n${topic.explanation}\n\nПРОВЕРЬ СЕБЯ\n${topic.question}\nОтвет: ${topic.answer}"
        else "В локальной базе пока нет объяснения по этому запросу. Генеративная модель ещё не установлена, поэтому я не буду придумывать ответ."
    }

    fun quiz(subject: String): Topic? = topics.filter {
        subject == "Все предметы" || it.subject.equals(subject, true)
    }.randomOrNull()

    fun checkEnglish(input: String): String {
        val sentence = input.trim()
        if (sentence.isBlank()) return "Напиши английское предложение."
        val lower = sentence.lowercase(Locale.ROOT)
        val advice = when {
            Regex("\\b(she|he|it)\\s+are\\b").containsMatchIn(lower) ->
                "После he / she / it обычно нужно is, а не are."
            Regex("\\b(i)\\s+is\\b").containsMatchIn(lower) ->
                "С местоимением I используется am."
            Regex("\\b(they|we|you)\\s+is\\b").containsMatchIn(lower) ->
                "С they / we / you используется are."
            Regex("\\b(he|she|it)\\s+have\\b").containsMatchIn(lower) ->
                "С he / she / it используется has."
            Regex("\\b(i|you|we|they)\\s+has\\b").containsMatchIn(lower) ->
                "С I / you / we / they используется have."
            else -> "В известных мне базовых правилах явной ошибки не найдено. Это не полная проверка грамматики."
        }
        return advice
    }

    fun homeworkPlan(prefs: SharedPreferences): List<String> {
        val dateFormat = SimpleDateFormat("yyyyMMdd", Locale.US)
        return prefs.all.entries.mapNotNull { entry ->
            val match = Regex("^hw_(\\d{8})_(\\d+)$").matchEntire(entry.key) ?: return@mapNotNull null
            val body = entry.value as? String ?: return@mapNotNull null
            if (body.isBlank()) return@mapNotNull null
            val date = runCatching { dateFormat.parse(match.groupValues[1]) }.getOrNull() ?: return@mapNotNull null
            Triple(date, match.groupValues[2], body.trim())
        }.sortedBy { it.first }.take(12).map { (date, lesson, body) ->
            "${SimpleDateFormat("d MMM", Locale("ru")).format(date)} · урок ${lesson}: ${body.take(110)}"
        }
    }

    fun subjects(): List<String> = listOf("Все предметы", "Английский", "Биология", "История", "Математика")
}

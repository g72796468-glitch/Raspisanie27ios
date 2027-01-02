package com.example.schedule5v

import android.content.SharedPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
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
        val topic = if (normalized.isBlank()) {
            topics.firstOrNull { subject == "Все предметы" || it.subject.equals(subject, true) }
        } else {
            topics.firstOrNull {
                (subject == "Все предметы" || it.subject.equals(subject, true)) &&
                    (it.title.lowercase(Locale.ROOT).contains(normalized) ||
                        it.explanation.lowercase(Locale.ROOT).contains(normalized) ||
                        normalized.split(Regex("\\s+")).any { word ->
                            word.length > 3 && (it.title.lowercase(Locale.ROOT).contains(word) ||
                                it.explanation.lowercase(Locale.ROOT).contains(word))
                        })
            }
        }
        return if (topic != null) "ТЕМА: ${topic.title}\n\n${topic.explanation}\n\nПРОВЕРЬ СЕБЯ\n${topic.question}\nОтвет: ${topic.answer}"
        else "В локальной базе пока нет объяснения по этому запросу. Генеративная модель ещё не установлена, поэтому я не буду придумывать ответ."
    }

    fun quiz(subject: String): Topic? = quizSet(subject, 1).firstOrNull()

    /** Returns a small shuffled offline quiz without repeating a topic in the same round. */
    fun quizSet(subject: String, count: Int = 5): List<Topic> {
        val available = topics.filter {
            subject == "Все предметы" || it.subject.equals(subject, true)
        }
        return available.shuffled().take(count.coerceIn(1, topics.size))
    }

    /** Keeps the featured flashcard stable for the whole local calendar day. */
    fun dailyFlashcard(
        subject: String,
        dayOfYear: Int = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
    ): Topic? {
        val available = topics.filter {
            subject == "Все предметы" || it.subject.equals(subject, true)
        }
        if (available.isEmpty()) return null
        return available[Math.floorMod(dayOfYear, available.size)]
    }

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
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }.time
        val entries = prefs.all.entries.mapNotNull { entry ->
            val match = Regex("^hw_(\\d{8})_(\\d+)$").matchEntire(entry.key) ?: return@mapNotNull null
            val body = entry.value as? String ?: return@mapNotNull null
            if (body.isBlank() || prefs.getBoolean(entry.key + "_done", false)) return@mapNotNull null
            val date = runCatching { dateFormat.parse(match.groupValues[1]) }.getOrNull() ?: return@mapNotNull null
            Triple(date, match.groupValues[2], body.trim())
        }
        // Keep unfinished overdue work visible first (most recent overdue first),
        // then show today's and upcoming assignments in chronological order.
        return entries.sortedWith { left, right ->
            val leftOverdue = left.first.before(today)
            val rightOverdue = right.first.before(today)
            when {
                leftOverdue && !rightOverdue -> -1
                !leftOverdue && rightOverdue -> 1
                leftOverdue -> right.first.compareTo(left.first)
                else -> left.first.compareTo(right.first)
            }
        }.take(12).map { (date, lesson, body) ->
            val overdue = if (date.before(today)) "Просрочено · " else ""
            overdue + "${SimpleDateFormat("d MMM", Locale("ru")).format(date)} · урок ${lesson}: ${body.take(110)}"
        }
    }


    /** Safe offline arithmetic parser: +, -, ×, ÷, parentheses and decimals. */
    fun solveMath(raw: String): String {
        val expression = raw.trim().replace('×', '*').replace('÷', '/').replace('−', '-').replace(',', '.')
        if (expression.isBlank()) return "Введи пример, например: (24 + 6) / 5."
        if (expression.length > 120 || expression.any { !(it.isDigit() || "+-*/(). ".contains(it)) }) {
            return "Пока поддерживаются только числа, скобки и действия +, −, ×, ÷."
        }
        return try {
            class Parser(private val source: String) {
                private var pos = 0
                private fun spaces() { while (pos < source.length && source[pos].isWhitespace()) pos++ }
                private fun take(c: Char): Boolean {
                    spaces()
                    if (pos < source.length && source[pos] == c) { pos++; return true }
                    return false
                }
                fun parse(): Double {
                    val value = expression()
                    spaces()
                    require(pos == source.length) { "Лишние символы" }
                    require(value.isFinite() && kotlin.math.abs(value) <= 1.0e12) { "Слишком большое число" }
                    return value
                }
                private fun expression(): Double {
                    var value = term()
                    while (true) {
                        value = when {
                            take('+') -> value + term()
                            take('-') -> value - term()
                            else -> return value
                        }
                    }
                }
                private fun term(): Double {
                    var value = unary()
                    while (true) {
                        value = when {
                            take('*') -> value * unary()
                            take('/') -> {
                                val divisor = unary()
                                require(divisor != 0.0) { "Делить на ноль нельзя" }
                                value / divisor
                            }
                            else -> return value
                        }
                    }
                }
                private fun unary(): Double {
                    if (take('+')) return unary()
                    if (take('-')) return -unary()
                    return primary()
                }
                private fun primary(): Double {
                    if (take('(')) {
                        val value = expression()
                        require(take(')')) { "Проверь скобки" }
                        return value
                    }
                    spaces()
                    val start = pos
                    var dots = 0
                    while (pos < source.length && (source[pos].isDigit() || source[pos] == '.')) {
                        if (source[pos] == '.') dots++
                        pos++
                    }
                    require(pos > start && dots <= 1) { "Ожидалось число" }
                    return source.substring(start, pos).toDouble()
                }
            }
            val answer = Parser(expression).parse()
            val rounded = kotlin.math.round(answer * 1_000_000.0) / 1_000_000.0
            val formatted = if (rounded == kotlin.math.round(rounded) && kotlin.math.abs(rounded) < Long.MAX_VALUE.toDouble()) {
                rounded.toLong().toString()
            } else String.format(Locale.US, "%.6f", rounded).trimEnd('0').trimEnd('.')
            "Ответ: " + formatted.replace('.', ',')
        } catch (error: IllegalArgumentException) {
            error.message ?: "Не получилось разобрать пример. Проверь запись."
        } catch (error: Exception) {
            "Не получилось разобрать пример. Проверь числа и знаки действий."
        }
    }

    fun subjects(): List<String> = listOf("Все предметы", "Английский", "Биология", "История", "Математика")
}

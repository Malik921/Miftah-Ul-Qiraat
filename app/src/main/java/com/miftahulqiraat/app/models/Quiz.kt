package com.miftahulqiraat.app.models

/** An answer choice. Arabic options (letters, words) are the same in both languages. */
data class QuizOption(val text: LocalizedText, val isArabic: Boolean)

data class QuizQuestion(
    val id: String,
    val question: LocalizedText,
    val options: List<QuizOption>,
    val correctIndex: Int,
    val explanation: LocalizedText
)

data class UnitQuizBank(
    val unitId: Int,
    val quizSize: Int,
    val questions: List<QuizQuestion>
)
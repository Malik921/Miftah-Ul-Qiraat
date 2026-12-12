package com.miftahulqiraat.app.models

data class TajweedQuestion(
    val questionId: String,
    val sourceExampleId: String,
    val surah: Int,
    val ayah: Int,
    val arabicText: String,
    val targetStart: Int,
    val targetEnd: Int,
    val correctRule: String,
    val correctAnswer: String,
    val questionType: String,
    val question: String,
    val optionA: String?,
    val optionB: String?,
    val optionC: String?,
    val optionD: String?,
    val answerKey: String,
    val questionUr: String? = null,
    val correctAnswerUr: String? = null,
    val optionAUr: String? = null,
    val optionBUr: String? = null,
    val optionCUr: String? = null,
    val optionDUr: String? = null
)

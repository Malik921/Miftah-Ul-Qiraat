package com.miftahulqiraat.app.models

data class TajweedMcqQuestion(
    val questionId: String,
    val ruleId: String,
    val ruleName: String,
    val questionType: String,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    val correctAnswer: String,
    val answerKey: String,
    val questionUr: String? = null,
    val optionAUr: String? = null,
    val optionBUr: String? = null,
    val optionCUr: String? = null,
    val optionDUr: String? = null,
    val correctAnswerUr: String? = null,
    val ruleNameUr: String? = null
)

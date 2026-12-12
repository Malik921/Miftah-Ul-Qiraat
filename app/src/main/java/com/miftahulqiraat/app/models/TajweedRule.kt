
package com.miftahulqiraat.app.models

data class TajweedRule(
    val id: String,
    val order: Int,
    val name: TajweedLocalizedText,
    val arabicName: String,
    val transliteration: String,
    val definition: TajweedLocalizedText,
    val whenToApply: TajweedLocalizedText,
    val readingTip: TajweedLocalizedText,
    val letters: List<String>,
    val examples: List<TajweedExample>
)

data class TajweedLocalizedText(
    val english: String,
    val urdu: String
)

data class TajweedExample(
    val arabic: String,
    val focus: String,
    val english: String,
    val urdu: String
)

package com.miftahulqiraat.app.models

enum class RevelationType { MAKKI, MADANI, DISPUTED }

enum class RevelationFilter { ALL, MAKKI, MADANI, DISPUTED }

data class LocalizedText(val en: String, val ur: String) {
    fun forLanguage(language: String): String =
        if (language == "ur" && ur.isNotBlank()) ur else en
}

data class Surah(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val urduName: String,
    val revelationType: RevelationType,
    val revelationPlace: LocalizedText,
    val nameMeaning: LocalizedText,
    val theme: LocalizedText,
    // Optional: shown only when a surah has this text in surahs.json
    val significance: LocalizedText? = null
)
package com.miftahulqiraat.app.models

/** One answer choice, written in both Quran scripts so it matches the script the child chose. */
data class MemQuizOption(val uthmani: String, val indopak: String)

/** An ayah with one missing word. */
data class MemQuizQuestion(
    val key: String,
    val ayahNumber: Int,
    val uthmaniWords: List<String>,
    val indopakWords: List<String>,
    val indopakMarker: String,
    val blankIndex: Int,
    val options: List<MemQuizOption>,
    val correctIndex: Int,
    val meaning: LocalizedText
)
package com.miftahulqiraat.app.models

enum class QuranScript { UTHMANI, INDOPAK }

data class MemAyah(
    val number: Int,
    val uthmani: String,
    val indopak: String,
    val meaning: LocalizedText
)

data class MemBasmala(
    val uthmani: String,
    val indopak: String,
    val meaning: LocalizedText
)

data class MemSurah(
    val number: Int,
    val order: Int,
    val arabicName: String,
    val englishName: String,
    val urduName: String,
    val basmala: MemBasmala?,
    val ayahs: List<MemAyah>
)

object MemorizationRules {
    /** Score needed in a memorization quiz to unlock the next surah. */
    const val PASS_PERCENT = 70
}

data class MemSurahState(
    val surah: MemSurah,
    val isUnlocked: Boolean,
    val readDone: Boolean,
    val bestScore: Int?
) {
    val isPassed: Boolean
        get() = bestScore != null && bestScore >= MemorizationRules.PASS_PERCENT
}
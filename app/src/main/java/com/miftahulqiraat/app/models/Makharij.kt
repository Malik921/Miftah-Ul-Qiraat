package com.miftahulqiraat.app.models

data class ExampleWord(val arabic: String, val transliteration: String)

data class LessonCard(
    val title: LocalizedText,
    val letters: String,
    val body: LocalizedText,
    val tip: LocalizedText,
    val examples: List<ExampleWord>
)

data class MakharijUnit(
    val id: Int,
    val arabicName: String,
    val title: LocalizedText,
    val subtitle: LocalizedText,
    val lessons: List<LessonCard>
)

object MakharijRules {
    /** Score needed in a unit quiz to unlock the next unit. */
    const val PASS_PERCENT = 70
}

data class UnitState(
    val unit: MakharijUnit,
    val isUnlocked: Boolean,
    val lessonsDone: Boolean,
    val bestScore: Int?
) {
    val isPassed: Boolean
        get() = bestScore != null && bestScore >= MakharijRules.PASS_PERCENT
}
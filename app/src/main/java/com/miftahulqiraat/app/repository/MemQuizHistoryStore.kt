package com.miftahulqiraat.app.repository

import android.content.Context

/** Remembers which words the learner missed last time, so a retry can practise them. */
class MemQuizHistoryStore private constructor(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("mem_quiz_history", Context.MODE_PRIVATE)

    fun missedKeys(surah: Int): Set<String> =
        prefs.getStringSet("missed_$surah", emptySet())?.toSet() ?: emptySet()

    fun saveMissed(surah: Int, keys: Collection<String>) {
        prefs.edit().putStringSet("missed_$surah", keys.toSet()).apply()
    }

    companion object {
        @Volatile
        private var instance: MemQuizHistoryStore? = null

        fun get(context: Context): MemQuizHistoryStore =
            instance ?: synchronized(this) {
                instance ?: MemQuizHistoryStore(context).also { instance = it }
            }
    }
}
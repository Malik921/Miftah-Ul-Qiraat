package com.miftahulqiraat.app.repository

import android.content.Context

/** Remembers the learner's name on this phone. */
class LearnerStore private constructor(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun hasLearner(): Boolean = getName().isNotBlank()

    fun getName(): String = prefs.getString(KEY_NAME, "").orEmpty()

    fun saveName(name: String) {
        prefs.edit().putString(KEY_NAME, name).apply()
    }

    companion object {
        private const val PREFS = "learner_store"
        private const val KEY_NAME = "learner_name"

        @Volatile
        private var instance: LearnerStore? = null

        fun get(context: Context): LearnerStore =
            instance ?: synchronized(this) {
                instance ?: LearnerStore(context).also { instance = it }
            }
    }
}
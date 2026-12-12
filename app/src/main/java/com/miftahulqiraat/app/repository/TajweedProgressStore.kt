
package com.miftahulqiraat.app.repository

import android.content.Context

object TajweedProgressStore {

    private const val PREFS_NAME = "progress_store"
    private const val COMPLETED_RULES_KEY = "tajweed_completed_rules"
    private const val PROGRESS_KEY = "module_TAJWEED"
    private const val TOTAL_CHAPTERS = 8

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(
            PREFS_NAME,
            Context.MODE_PRIVATE
        )

    fun isCompleted(context: Context, ruleId: String): Boolean {
        return prefs(context)
            .getStringSet(COMPLETED_RULES_KEY, emptySet())
            ?.contains(ruleId) == true
    }

    fun markCompleted(context: Context, ruleId: String) {
        if (ruleId.isBlank()) return

        val preferences = prefs(context)

        val completed = preferences
            .getStringSet(COMPLETED_RULES_KEY, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()

        completed.add(ruleId)

        val percentage =
            (completed.size * 100f / TOTAL_CHAPTERS)
                .toInt()
                .coerceIn(0, 100)

        preferences.edit()
            .putStringSet(COMPLETED_RULES_KEY, completed)
            .putInt(PROGRESS_KEY, percentage)
            .apply()
    }

    fun getProgress(context: Context): Int {
        return prefs(context).getInt(PROGRESS_KEY, 0)
    }

    fun getCompletedCount(context: Context): Int {
        return prefs(context)
            .getStringSet(COMPLETED_RULES_KEY, emptySet())
            ?.size ?: 0
    }
}

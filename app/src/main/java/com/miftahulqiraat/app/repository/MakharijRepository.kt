package com.miftahulqiraat.app.repository

import android.content.Context
import com.miftahulqiraat.app.models.ExampleWord
import com.miftahulqiraat.app.models.LessonCard
import com.miftahulqiraat.app.models.LocalizedText
import com.miftahulqiraat.app.models.MakharijRules
import com.miftahulqiraat.app.models.MakharijUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

interface MakharijRepository {
    suspend fun getUnits(): List<MakharijUnit>
    suspend fun getUnit(id: Int): MakharijUnit?
}

/** Reads the lessons from assets/makharij.json once, then keeps them in memory. */
class AssetMakharijRepository private constructor(context: Context) : MakharijRepository {

    private val appContext = context.applicationContext

    @Volatile
    private var cache: List<MakharijUnit>? = null

    override suspend fun getUnits(): List<MakharijUnit> = withContext(Dispatchers.IO) {
        cache ?: load().also { cache = it }
    }

    override suspend fun getUnit(id: Int): MakharijUnit? =
        getUnits().firstOrNull { it.id == id }

    private fun load(): List<MakharijUnit> {
        val text = appContext.assets.open(FILE_NAME)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val array = JSONObject(text).getJSONArray("units")
        return List(array.length()) { parseUnit(array.getJSONObject(it)) }
    }

    private fun parseUnit(o: JSONObject): MakharijUnit {
        val lessons = o.getJSONArray("lessons")
        return MakharijUnit(
            id = o.getInt("id"),
            arabicName = o.getString("arabic_name"),
            title = o.localized("title"),
            subtitle = o.localized("subtitle"),
            lessons = List(lessons.length()) { parseLesson(lessons.getJSONObject(it)) }
        )
    }

    private fun parseLesson(o: JSONObject): LessonCard {
        val examples = o.getJSONArray("examples")
        return LessonCard(
            title = o.localized("title"),
            letters = o.getString("letters"),
            body = o.localized("body"),
            tip = o.localized("tip"),
            examples = List(examples.length()) {
                val e = examples.getJSONObject(it)
                ExampleWord(e.getString("arabic"), e.getString("transliteration"))
            }
        )
    }

    private fun JSONObject.localized(key: String): LocalizedText =
        getJSONObject(key).let { LocalizedText(it.getString("english"), it.getString("urdu")) }

    companion object {
        private const val FILE_NAME = "makharij.json"

        @Volatile
        private var instance: AssetMakharijRepository? = null

        fun get(context: Context): AssetMakharijRepository =
            instance ?: synchronized(this) {
                instance ?: AssetMakharijRepository(context).also { instance = it }
            }
    }
}

/** Remembers which units the learner has finished and their best quiz score. */
class MakharijProgressStore private constructor(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("makharij_progress", Context.MODE_PRIVATE)

    fun isLessonsDone(unitId: Int): Boolean = prefs.getBoolean("lessons_$unitId", false)

    fun markLessonsDone(unitId: Int) {
        prefs.edit().putBoolean("lessons_$unitId", true).apply()
    }

    fun bestScore(unitId: Int): Int? = prefs.getInt("best_$unitId", -1).takeIf { it >= 0 }

    /** Keeps only the best score, so retrying never lowers it. */
    fun saveQuizScore(unitId: Int, percent: Int) {
        val best = bestScore(unitId) ?: -1
        if (percent > best) {
            prefs.edit().putInt("best_$unitId", percent.coerceIn(0, 100)).apply()
        }
    }

    fun unitPercent(unitId: Int): Int {
        val score = bestScore(unitId)
        return when {
            score != null && score >= MakharijRules.PASS_PERCENT -> 100
            isLessonsDone(unitId) -> 50
            else -> 0
        }
    }

    companion object {
        @Volatile
        private var instance: MakharijProgressStore? = null

        fun get(context: Context): MakharijProgressStore =
            instance ?: synchronized(this) {
                instance ?: MakharijProgressStore(context).also { instance = it }
            }
    }
}
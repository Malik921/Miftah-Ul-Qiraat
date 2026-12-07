package com.miftahulqiraat.app.repository

import android.content.Context
import com.miftahulqiraat.app.models.LocalizedText
import com.miftahulqiraat.app.models.QuizOption
import com.miftahulqiraat.app.models.QuizQuestion
import com.miftahulqiraat.app.models.UnitQuizBank
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

interface QuizRepository {
    suspend fun getBank(unitId: Int): UnitQuizBank?
}

/** Reads the question bank from assets/makharij_quiz.json once, then keeps it in memory. */
class AssetQuizRepository private constructor(context: Context) : QuizRepository {

    private val appContext = context.applicationContext

    @Volatile
    private var cache: List<UnitQuizBank>? = null

    override suspend fun getBank(unitId: Int): UnitQuizBank? = withContext(Dispatchers.IO) {
        (cache ?: load().also { cache = it }).firstOrNull { it.unitId == unitId }
    }

    private fun load(): List<UnitQuizBank> {
        val text = appContext.assets.open(FILE_NAME)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val units = JSONObject(text).getJSONArray("units")
        return List(units.length()) { i ->
            val u = units.getJSONObject(i)
            val questions = u.getJSONArray("questions")
            UnitQuizBank(
                unitId = u.getInt("unit_id"),
                quizSize = u.getInt("quiz_size"),
                questions = List(questions.length()) { parseQuestion(questions.getJSONObject(it)) }
            )
        }
    }

    private fun parseQuestion(o: JSONObject): QuizQuestion {
        val options = o.getJSONArray("options")
        return QuizQuestion(
            id = o.getString("id"),
            question = o.localized("question"),
            options = List(options.length()) {
                val item = options.get(it)
                if (item is String) {
                    // A plain string is Arabic text, shown the same in both languages
                    QuizOption(LocalizedText(item, item), isArabic = true)
                } else {
                    val obj = item as JSONObject
                    QuizOption(
                        LocalizedText(obj.getString("english"), obj.getString("urdu")),
                        isArabic = false
                    )
                }
            },
            correctIndex = o.getInt("correct"),
            explanation = o.localized("explanation")
        )
    }

    private fun JSONObject.localized(key: String): LocalizedText =
        getJSONObject(key).let { LocalizedText(it.getString("english"), it.getString("urdu")) }

    companion object {
        private const val FILE_NAME = "makharij_quiz.json"

        @Volatile
        private var instance: AssetQuizRepository? = null

        fun get(context: Context): AssetQuizRepository =
            instance ?: synchronized(this) {
                instance ?: AssetQuizRepository(context).also { instance = it }
            }
    }
}

/** Remembers which questions the learner got wrong last time, so a retry can focus on them. */
class QuizHistoryStore private constructor(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("quiz_history", Context.MODE_PRIVATE)

    fun missedIds(unitId: Int): Set<String> =
        prefs.getStringSet("missed_$unitId", emptySet())?.toSet() ?: emptySet()

    fun saveMissed(unitId: Int, ids: Collection<String>) {
        prefs.edit().putStringSet("missed_$unitId", ids.toSet()).apply()
    }

    companion object {
        @Volatile
        private var instance: QuizHistoryStore? = null

        fun get(context: Context): QuizHistoryStore =
            instance ?: synchronized(this) {
                instance ?: QuizHistoryStore(context).also { instance = it }
            }
    }
}
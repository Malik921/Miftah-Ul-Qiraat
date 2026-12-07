package com.miftahulqiraat.app.repository

import android.content.Context
import com.miftahulqiraat.app.models.LocalizedText
import com.miftahulqiraat.app.models.MemAyah
import com.miftahulqiraat.app.models.MemBasmala
import com.miftahulqiraat.app.models.MemSurah
import com.miftahulqiraat.app.models.MemorizationRules
import com.miftahulqiraat.app.models.QuranScript
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

interface MemorizationRepository {
    suspend fun getSurahs(): List<MemSurah>
    suspend fun getSurah(number: Int): MemSurah?
}

/** Reads the surahs from assets/surah_memorization.json once, then keeps them in memory. */
class AssetMemorizationRepository private constructor(context: Context) : MemorizationRepository {

    private val appContext = context.applicationContext

    @Volatile
    private var cache: List<MemSurah>? = null

    override suspend fun getSurahs(): List<MemSurah> = withContext(Dispatchers.IO) {
        cache ?: load().also { cache = it }
    }

    override suspend fun getSurah(number: Int): MemSurah? =
        getSurahs().firstOrNull { it.number == number }

    private fun load(): List<MemSurah> {
        val text = appContext.assets.open(FILE_NAME)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val array = JSONObject(text).getJSONArray("surahs")
        return List(array.length()) { parseSurah(array.getJSONObject(it)) }.sortedBy { it.order }
    }

    private fun parseSurah(o: JSONObject): MemSurah {
        val ayahs = o.getJSONArray("ayahs")
        val basmala = o.optJSONObject("basmala")?.let {
            MemBasmala(it.getString("uthmani"), it.getString("indopak"), it.meaning())
        }
        return MemSurah(
            number = o.getInt("number"),
            order = o.getInt("order"),
            arabicName = o.getString("arabic_name"),
            englishName = o.getString("english_name"),
            urduName = o.getString("urdu_name"),
            basmala = basmala,
            ayahs = List(ayahs.length()) {
                val a = ayahs.getJSONObject(it)
                MemAyah(
                    number = a.getInt("number"),
                    uthmani = a.getString("uthmani"),
                    indopak = a.getString("indopak"),
                    meaning = a.meaning()
                )
            }
        )
    }

    private fun JSONObject.meaning(): LocalizedText =
        getJSONObject("meaning").let { LocalizedText(it.getString("english"), it.getString("urdu")) }

    companion object {
        private const val FILE_NAME = "surah_memorization.json"

        @Volatile
        private var instance: AssetMemorizationRepository? = null

        fun get(context: Context): AssetMemorizationRepository =
            instance ?: synchronized(this) {
                instance ?: AssetMemorizationRepository(context).also { instance = it }
            }
    }
}

/** Remembers which surahs the learner has read and their best quiz score. */
class MemorizationProgressStore private constructor(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("memorization_progress", Context.MODE_PRIVATE)

    fun isReadDone(surah: Int): Boolean = prefs.getBoolean("read_$surah", false)

    fun markReadDone(surah: Int) {
        prefs.edit().putBoolean("read_$surah", true).apply()
    }

    fun bestScore(surah: Int): Int? = prefs.getInt("best_$surah", -1).takeIf { it >= 0 }

    /** Keeps only the best score, so retrying never lowers it. */
    fun saveQuizScore(surah: Int, percent: Int) {
        val best = bestScore(surah) ?: -1
        if (percent > best) {
            prefs.edit().putInt("best_$surah", percent.coerceIn(0, 100)).apply()
        }
    }

    fun surahPercent(surah: Int): Int {
        val score = bestScore(surah)
        return when {
            score != null && score >= MemorizationRules.PASS_PERCENT -> 100
            isReadDone(surah) -> 50
            else -> 0
        }
    }

    companion object {
        @Volatile
        private var instance: MemorizationProgressStore? = null

        fun get(context: Context): MemorizationProgressStore =
            instance ?: synchronized(this) {
                instance ?: MemorizationProgressStore(context).also { instance = it }
            }
    }
}

/** Remembers the learner's reading choices: script, text size, and meaning language. */
class ReaderPrefs private constructor(context: Context) {

    private val prefs =
        context.applicationContext.getSharedPreferences("reader_prefs", Context.MODE_PRIVATE)

    var script: QuranScript
        get() = if (prefs.getString("script", "indopak") == "uthmani") {
            QuranScript.UTHMANI
        } else {
            QuranScript.INDOPAK
        }
        set(value) {
            prefs.edit()
                .putString("script", if (value == QuranScript.UTHMANI) "uthmani" else "indopak")
                .apply()
        }

    /** 0 = small, 1 = normal, 2 = large, 3 = extra large. */
    var sizeStep: Int
        get() = prefs.getInt("size_step", 1).coerceIn(0, 3)
        set(value) {
            prefs.edit().putInt("size_step", value.coerceIn(0, 3)).apply()
        }

    /** "en" or "ur". Null means follow the app language. */
    var meaningLanguage: String?
        get() = prefs.getString("meaning_language", null)
        set(value) {
            prefs.edit().putString("meaning_language", value).apply()
        }

    companion object {
        @Volatile
        private var instance: ReaderPrefs? = null

        fun get(context: Context): ReaderPrefs =
            instance ?: synchronized(this) {
                instance ?: ReaderPrefs(context).also { instance = it }
            }
    }
}
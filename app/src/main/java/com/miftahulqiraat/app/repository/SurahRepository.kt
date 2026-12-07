package com.miftahulqiraat.app.repository

import android.content.Context
import com.miftahulqiraat.app.models.LocalizedText
import com.miftahulqiraat.app.models.RevelationType
import com.miftahulqiraat.app.models.Surah
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

interface SurahRepository {
    suspend fun getAllSurahs(): List<Surah>
    suspend fun getSurah(number: Int): Surah?
}

/** Reads the surahs from assets/surahs.json once, then keeps them in memory. */
class AssetSurahRepository private constructor(context: Context) : SurahRepository {

    private val appContext = context.applicationContext

    @Volatile
    private var cache: List<Surah>? = null

    override suspend fun getAllSurahs(): List<Surah> = withContext(Dispatchers.IO) {
        cache ?: load().also { cache = it }
    }

    override suspend fun getSurah(number: Int): Surah? =
        getAllSurahs().firstOrNull { it.number == number }

    private fun load(): List<Surah> {
        val text = appContext.assets.open(FILE_NAME)
            .bufferedReader(Charsets.UTF_8)
            .use { it.readText() }
        val array = JSONArray(text)
        return List(array.length()) { parse(array.getJSONObject(it)) }
    }

    private fun parse(o: JSONObject) = Surah(
        number = o.getInt("surah_number"),
        arabicName = o.getString("arabic_name"),
        englishName = o.getString("english_name"),
        urduName = o.getString("urdu_name"),
        revelationType = when (o.getString("revelation_type")) {
            "makki" -> RevelationType.MAKKI
            "madani" -> RevelationType.MADANI
            else -> RevelationType.DISPUTED
        },
        revelationPlace = o.localized("revelation_place"),
        nameMeaning = o.localized("name_meaning"),
        theme = o.localized("theme"),
        significance = o.optJSONObject("significance")?.let {
            LocalizedText(it.optString("english"), it.optString("urdu"))
        }
    )

    private fun JSONObject.localized(key: String): LocalizedText =
        getJSONObject(key).let { LocalizedText(it.getString("english"), it.getString("urdu")) }

    companion object {
        private const val FILE_NAME = "surahs.json"

        @Volatile
        private var instance: AssetSurahRepository? = null

        fun get(context: Context): AssetSurahRepository =
            instance ?: synchronized(this) {
                instance ?: AssetSurahRepository(context).also { instance = it }
            }
    }
}
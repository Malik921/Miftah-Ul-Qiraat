package com.miftahulqiraat.app.repository

import android.content.Context
import com.miftahulqiraat.app.models.ModuleId
import com.miftahulqiraat.app.models.ModuleProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Screens only talk to this interface. Today progress is saved on the phone;
 * in the backend stage a cloud version replaces it.
 */
interface ProgressRepository {
    suspend fun getModuleProgress(): List<ModuleProgress>
}

class LocalProgressRepository(context: Context) : ProgressRepository {

    private val appContext = context.applicationContext
    private val prefs =
        appContext.getSharedPreferences("progress_store", Context.MODE_PRIVATE)

    override suspend fun getModuleProgress(): List<ModuleProgress> =
        withContext(Dispatchers.IO) {
            listOf(
                ModuleProgress(ModuleId.MAKHARIJ, makharijPercent()),
                ModuleProgress(ModuleId.TAJWEED, read(ModuleId.TAJWEED)),
                ModuleProgress(ModuleId.SURAH_MEMORIZATION, memorizationPercent()),
                ModuleProgress(ModuleId.SURAH_INFO, null)
            )
        }

    /** Average of all units: 0% not started, 50% lessons done, 100% quiz passed. */
    private suspend fun makharijPercent(): Int {
        val units = AssetMakharijRepository.get(appContext).getUnits()
        if (units.isEmpty()) return 0
        val store = MakharijProgressStore.get(appContext)
        return units.sumOf { store.unitPercent(it.id) } / units.size
    }

    /** Average of all surahs: 0% not started, 50% read, 100% quiz passed. */
    private suspend fun memorizationPercent(): Int {
        val surahs = AssetMemorizationRepository.get(appContext).getSurahs()
        if (surahs.isEmpty()) return 0
        val store = MemorizationProgressStore.get(appContext)
        return surahs.sumOf { store.surahPercent(it.number) } / surahs.size
    }

    private fun read(id: ModuleId): Int =
        prefs.getInt("module_${id.name}", 0).coerceIn(0, 100)
}
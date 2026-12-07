package com.miftahulqiraat.app.models

enum class ModuleId { MAKHARIJ, TAJWEED, SURAH_MEMORIZATION, SURAH_INFO }

/** percent is null for modules that have no progress, like Surah Information. */
data class ModuleProgress(val module: ModuleId, val percent: Int?)
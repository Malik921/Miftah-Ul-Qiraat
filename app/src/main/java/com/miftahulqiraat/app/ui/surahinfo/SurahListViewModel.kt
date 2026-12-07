package com.miftahulqiraat.app.ui.surahinfo

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.miftahulqiraat.app.models.RevelationFilter
import com.miftahulqiraat.app.models.RevelationType
import com.miftahulqiraat.app.models.Surah
import com.miftahulqiraat.app.repository.AssetSurahRepository
import com.miftahulqiraat.app.repository.SurahRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SurahListState(
    val items: List<Surah> = emptyList(),
    val isLoading: Boolean = true
)

class SurahListViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: SurahRepository = AssetSurahRepository.get(app)

    private var all: List<Surah> = emptyList()
    private var loaded = false
    private var query = ""
    private var filter = RevelationFilter.ALL

    private val _state = MutableStateFlow(SurahListState())
    val state: StateFlow<SurahListState> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            all = repository.getAllSurahs()
            loaded = true
            publish()
        }
    }

    fun setQuery(value: String) {
        query = value
        publish()
    }

    fun setFilter(value: RevelationFilter) {
        filter = value
        publish()
    }

    private fun publish() {
        if (!loaded) return
        val q = normalize(query)
        _state.value = SurahListState(
            items = all.filter { matchesFilter(it) && matchesQuery(it, q) },
            isLoading = false
        )
    }

    private fun matchesFilter(surah: Surah): Boolean = when (filter) {
        RevelationFilter.ALL -> true
        RevelationFilter.MAKKI -> surah.revelationType == RevelationType.MAKKI
        RevelationFilter.MADANI -> surah.revelationType == RevelationType.MADANI
        RevelationFilter.DISPUTED -> surah.revelationType == RevelationType.DISPUTED
    }

    private fun matchesQuery(surah: Surah, q: String): Boolean {
        if (q.isEmpty()) return true
        if (q.all { it.isDigit() }) return surah.number.toString() == q
        return listOf(surah.englishName, surah.arabicName, surah.urduName, surah.nameMeaning.en)
            .any { normalize(it).contains(q) }
    }

    /** Ignores case, spaces, hyphens, and apostrophes so "ar rad" finds "Ar-Rad". */
    private fun normalize(value: String): String =
        value.lowercase().filter { it.isLetterOrDigit() }
}
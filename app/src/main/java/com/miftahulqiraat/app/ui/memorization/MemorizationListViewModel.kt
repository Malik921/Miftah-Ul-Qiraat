package com.miftahulqiraat.app.ui.memorization

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.miftahulqiraat.app.models.MemSurahState
import com.miftahulqiraat.app.repository.AssetMemorizationRepository
import com.miftahulqiraat.app.repository.MemorizationProgressStore
import com.miftahulqiraat.app.repository.MemorizationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MemorizationListViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: MemorizationRepository = AssetMemorizationRepository.get(app)
    private val store = MemorizationProgressStore.get(app)

    private val _surahs = MutableStateFlow<List<MemSurahState>>(emptyList())
    val surahs: StateFlow<List<MemSurahState>> = _surahs.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            // The first surah is always open. Every other surah opens when the one before it is passed.
            var previousPassed = true
            _surahs.value = repository.getSurahs().map { surah ->
                val state = MemSurahState(
                    surah = surah,
                    isUnlocked = previousPassed,
                    readDone = store.isReadDone(surah.number),
                    bestScore = store.bestScore(surah.number)
                )
                previousPassed = state.isPassed
                state
            }
        }
    }
}
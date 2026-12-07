package com.miftahulqiraat.app.ui.memorization

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.miftahulqiraat.app.models.MemQuizQuestion
import com.miftahulqiraat.app.repository.AssetMemorizationRepository
import com.miftahulqiraat.app.repository.MemQuizHistoryStore
import com.miftahulqiraat.app.repository.MemorizationProgressStore
import com.miftahulqiraat.app.utils.MemQuizBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MemQuizUiState(
    val loading: Boolean = true,
    val questions: List<MemQuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedIndex: Int? = null,
    val correctCount: Int = 0,
    val missedKeys: List<String> = emptyList()
) {
    val current: MemQuizQuestion? get() = questions.getOrNull(currentIndex)
    val isLast: Boolean get() = currentIndex == questions.lastIndex
}

data class MemQuizResult(val surahNumber: Int, val correct: Int, val total: Int)

class MemQuizViewModel(app: Application, handle: SavedStateHandle) : AndroidViewModel(app) {

    private val appContext: Application = app
    private val surahNumber: Int = handle.get<Int>("surahNumber") ?: 0
    private val history = MemQuizHistoryStore.get(app)

    private val _state = MutableStateFlow(MemQuizUiState())
    val state: StateFlow<MemQuizUiState> = _state.asStateFlow()

    private val _result = MutableStateFlow<MemQuizResult?>(null)
    val result: StateFlow<MemQuizResult?> = _result.asStateFlow()

    init {
        viewModelScope.launch {
            val all = AssetMemorizationRepository.get(appContext).getSurahs()
            val surah = all.firstOrNull { it.number == surahNumber } ?: return@launch
            val questions = MemQuizBuilder.build(
                surah = surah,
                allSurahs = all,
                priorityKeys = history.missedKeys(surahNumber)
            )
            _state.value = MemQuizUiState(loading = false, questions = questions)
        }
    }

    fun select(index: Int) {
        val s = _state.value
        val question = s.current ?: return
        if (s.selectedIndex != null) return // already answered

        val isCorrect = index == question.correctIndex
        _state.value = s.copy(
            selectedIndex = index,
            correctCount = s.correctCount + if (isCorrect) 1 else 0,
            missedKeys = if (isCorrect) s.missedKeys else s.missedKeys + question.key
        )
    }

    fun next() {
        val s = _state.value
        if (s.selectedIndex == null) return
        if (!s.isLast) {
            _state.value = s.copy(currentIndex = s.currentIndex + 1, selectedIndex = null)
        } else {
            finish(s)
        }
    }

    private fun finish(s: MemQuizUiState) {
        if (_result.value != null) return
        val total = s.questions.size
        val percent = if (total == 0) 0 else s.correctCount * 100 / total

        val progress = MemorizationProgressStore.get(appContext)
        progress.markReadDone(surahNumber)
        progress.saveQuizScore(surahNumber, percent)
        history.saveMissed(surahNumber, s.missedKeys)

        _result.value = MemQuizResult(surahNumber, s.correctCount, total)
    }

    fun resultHandled() {
        _result.value = null
    }
}
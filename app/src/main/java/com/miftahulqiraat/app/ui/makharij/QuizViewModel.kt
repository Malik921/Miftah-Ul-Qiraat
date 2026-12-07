package com.miftahulqiraat.app.ui.makharij

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.miftahulqiraat.app.models.QuizQuestion
import com.miftahulqiraat.app.repository.AssetQuizRepository
import com.miftahulqiraat.app.repository.MakharijProgressStore
import com.miftahulqiraat.app.repository.QuizHistoryStore
import com.miftahulqiraat.app.utils.QuizBuilder
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class QuizUiState(
    val loading: Boolean = true,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedIndex: Int? = null,
    val correctCount: Int = 0,
    val missedIds: List<String> = emptyList()
) {
    val current: QuizQuestion? get() = questions.getOrNull(currentIndex)
    val isLast: Boolean get() = currentIndex == questions.lastIndex
}

data class QuizResult(
    val unitId: Int,
    val correct: Int,
    val total: Int,
    val missedIds: List<String>
)

class QuizViewModel(app: Application, handle: SavedStateHandle) : AndroidViewModel(app) {

    private val appContext: Application = app
    private val unitId: Int = handle.get<Int>("unitId") ?: 0
    private val history = QuizHistoryStore.get(app)

    private val _state = MutableStateFlow(QuizUiState())
    val state: StateFlow<QuizUiState> = _state.asStateFlow()

    private val _result = MutableStateFlow<QuizResult?>(null)
    val result: StateFlow<QuizResult?> = _result.asStateFlow()

    init {
        viewModelScope.launch {
            val bank = AssetQuizRepository.get(appContext).getBank(unitId) ?: return@launch
            val questions = QuizBuilder.build(
                bank = bank.questions,
                size = bank.quizSize,
                priorityIds = history.missedIds(unitId)
            )
            _state.value = QuizUiState(loading = false, questions = questions)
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
            missedIds = if (isCorrect) s.missedIds else s.missedIds + question.id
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

    private fun finish(s: QuizUiState) {
        if (_result.value != null) return
        val total = s.questions.size
        val percent = if (total == 0) 0 else s.correctCount * 100 / total

        MakharijProgressStore.get(appContext).saveQuizScore(unitId, percent)
        history.saveMissed(unitId, s.missedIds)

        _result.value = QuizResult(unitId, s.correctCount, total, s.missedIds)
    }

    fun resultHandled() {
        _result.value = null
    }
}
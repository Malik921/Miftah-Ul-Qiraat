package com.miftahulqiraat.app.ui.makharij

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.miftahulqiraat.app.models.MakharijRules
import com.miftahulqiraat.app.models.UnitState
import com.miftahulqiraat.app.repository.AssetMakharijRepository
import com.miftahulqiraat.app.repository.MakharijProgressStore
import com.miftahulqiraat.app.repository.MakharijRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MakharijUnitsViewModel(app: Application) : AndroidViewModel(app) {

    private val repository: MakharijRepository = AssetMakharijRepository.get(app)
    private val store = MakharijProgressStore.get(app)

    private val _units = MutableStateFlow<List<UnitState>>(emptyList())
    val units: StateFlow<List<UnitState>> = _units.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            // Unit 1 is always open. Every other unit opens when the one before it is passed.
            var previousPassed = true
            _units.value = repository.getUnits().map { unit ->
                val best = store.bestScore(unit.id)
                val state = UnitState(
                    unit = unit,
                    isUnlocked = previousPassed,
                    lessonsDone = store.isLessonsDone(unit.id),
                    bestScore = best
                )
                previousPassed = best != null && best >= MakharijRules.PASS_PERCENT
                state
            }
        }
    }
}
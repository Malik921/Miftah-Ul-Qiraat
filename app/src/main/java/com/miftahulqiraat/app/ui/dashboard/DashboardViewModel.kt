package com.miftahulqiraat.app.ui.dashboard

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.miftahulqiraat.app.models.ModuleProgress
import com.miftahulqiraat.app.repository.LearnerStore
import com.miftahulqiraat.app.repository.LocalProgressRepository
import com.miftahulqiraat.app.repository.ProgressRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class DashboardUiState(
    val learnerName: String = "",
    val overallPercent: Int = 0,
    val modules: List<ModuleProgress> = emptyList()
)

class DashboardViewModel(app: Application) : AndroidViewModel(app) {

    private val learnerStore = LearnerStore.get(app)
    private val repository: ProgressRepository = LocalProgressRepository(app)

    private val _state = MutableStateFlow(DashboardUiState(learnerName = learnerStore.getName()))
    val state: StateFlow<DashboardUiState> = _state.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            val modules = repository.getModuleProgress()

            // Overall progress = average of the modules that have progress
            val values = modules.mapNotNull { it.percent }
            val overall = if (values.isEmpty()) 0 else values.sum() / values.size

            _state.value = DashboardUiState(learnerStore.getName(), overall, modules)
        }
    }
}
package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRepository
import com.example.ai.RoutineDnaAdviceResponse
import com.example.data.local.dao.ExperimentWithResults
import com.example.data.local.entity.RoutineAdjustmentHistoryEntity
import com.example.data.local.entity.RoutineExperimentEntity
import com.example.data.repository.RoutineRepository
import com.example.domain.model.EnergyLevel
import com.example.domain.model.ExperimentStatus
import com.example.domain.usecase.RoutineAnalyticsSnapshot
import com.example.domain.usecase.RoutineDnaAnalyzer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DnaAiAdviceState {
    data object Idle : DnaAiAdviceState
    data object Loading : DnaAiAdviceState
    data class Ready(
        val response: RoutineDnaAdviceResponse,
        val isDemoMode: Boolean,
        val notice: String?
    ) : DnaAiAdviceState
    data class Error(val message: String) : DnaAiAdviceState
}

data class ProgressUiState(
    val analytics: RoutineAnalyticsSnapshot? = null,
    val adjustmentHistory: List<RoutineAdjustmentHistoryEntity> = emptyList(),
    val experiments: List<ExperimentWithResults> = emptyList(),
    val dnaAiState: DnaAiAdviceState = DnaAiAdviceState.Idle
)

class ProgressViewModel(
    private val routineRepository: RoutineRepository,
    private val dnaAnalyzer: RoutineDnaAnalyzer,
    private val aiRepository: AiRepository
) : ViewModel() {

    private val _dnaAiState = MutableStateFlow<DnaAiAdviceState>(DnaAiAdviceState.Idle)

    val uiState: StateFlow<ProgressUiState> = combine(
        routineRepository.completionsFlow,
        routineRepository.adjustmentHistoryFlow,
        routineRepository.allRoutinesFlow,
        routineRepository.activeRoutineFlow,
        routineRepository.experimentsFlow
    ) { completions, adjustments, routines, active, experiments ->
        val snapshot = dnaAnalyzer.analyze(
            completions = completions,
            adjustments = adjustments,
            routines = routines,
            activeRoutine = active
        )
        ProgressUiState(
            analytics = snapshot,
            adjustmentHistory = adjustments,
            experiments = experiments,
            dnaAiState = _dnaAiState.value
        )
    }.combine(_dnaAiState) { state, ai ->
        state.copy(dnaAiState = ai)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ProgressUiState()
    )

    fun refreshAiDnaRecommendations() {
        val snapshot = uiState.value.analytics ?: return
        if (_dnaAiState.value is DnaAiAdviceState.Loading) return

        viewModelScope.launch {
            _dnaAiState.value = DnaAiAdviceState.Loading
            try {
                val res = aiRepository.generateRoutineDnaAdvice(snapshot.toSummaryString())
                res.fold(
                    onSuccess = { ai ->
                        _dnaAiState.value = DnaAiAdviceState.Ready(ai.data, ai.isDemoMode, ai.notice)
                    },
                    onFailure = { e ->
                        _dnaAiState.value = DnaAiAdviceState.Error(e.localizedMessage ?: "Failed to generate DNA advice.")
                    }
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _dnaAiState.value = DnaAiAdviceState.Error(e.localizedMessage ?: "Error generating insights.")
            }
        }
    }

    fun createExperiment(
        title: String,
        hypothesis: String,
        versionALabel: String,
        versionBLabel: String
    ) {
        viewModelScope.launch {
            routineRepository.createExperiment(
                title = title.ifBlank { "Morning vs Evening Focus" },
                hypothesis = hypothesis.ifBlank { "Compare completion rates across two schedule windows." },
                versionALabel = versionALabel.ifBlank { "Version A (Morning)" },
                versionBLabel = versionBLabel.ifBlank { "Version B (Evening)" }
            )
        }
    }

    fun updateExperimentStatus(experiment: RoutineExperimentEntity, status: ExperimentStatus) {
        viewModelScope.launch {
            routineRepository.updateExperimentStatus(experiment, status)
        }
    }

    fun switchExperimentVersion(experiment: RoutineExperimentEntity, version: String) {
        viewModelScope.launch {
            routineRepository.switchExperimentActiveVersion(experiment, version)
        }
    }

    fun logExperimentDay(
        experimentId: Long,
        versionChoice: String,
        completed: Boolean,
        energyAfter: EnergyLevel,
        notes: String
    ) {
        viewModelScope.launch {
            routineRepository.logExperimentResult(
                experimentId = experimentId,
                versionChoice = versionChoice,
                completed = completed,
                energyAfter = energyAfter,
                notes = notes
            )
        }
    }

    class Factory(
        private val routineRepository: RoutineRepository,
        private val dnaAnalyzer: RoutineDnaAnalyzer,
        private val aiRepository: AiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ProgressViewModel(routineRepository, dnaAnalyzer, aiRepository) as T
    }
}

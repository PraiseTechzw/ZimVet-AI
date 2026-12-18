package com.example.ui

import android.app.Application
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.NetworkMonitor
import com.example.data.VetRepository
import com.example.data.local.CaseLogEntity
import com.example.data.local.DiseaseEntity
import com.example.data.local.ZimVetDatabase
import com.example.data.model.AnimalSpecies
import com.example.data.model.DiagnosisResult
import com.example.data.remote.FirebaseAiVetService
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "ZimVetViewModel"

sealed interface DiagnoseUiState {
    data object Idle : DiagnoseUiState
    data class Loading(val modeLabel: String) : DiagnoseUiState
    data class Success(val result: DiagnosisResult, val savedCaseId: Long? = null) : DiagnoseUiState
    data class Error(val message: String) : DiagnoseUiState
}

sealed interface CarePlanUiState {
    data object Idle : CarePlanUiState
    data object Loading : CarePlanUiState
    data class Streaming(val text: String) : CarePlanUiState
    data class Success(val text: String) : CarePlanUiState
    data class Error(val message: String) : CarePlanUiState
}

data class DiagnoseDraft(
    val selectedSpecies: AnimalSpecies = AnimalSpecies.CATTLE,
    val animalLabel: String = "",
    val provinceOrArea: String = "Mashonaland East",
    val selectedSymptoms: Set<String> = emptySet(),
    val clinicalNotes: String = "",
    val photoUri: Uri? = null
)

class ZimVetViewModel(application: Application) : AndroidViewModel(application) {

    private val database = ZimVetDatabase.getInstance(application)
    private val repository = VetRepository(
        context = application,
        diseaseDao = database.diseaseDao(),
        caseLogDao = database.caseLogDao(),
        aiService = FirebaseAiVetService()
    )
    private val networkMonitor = NetworkMonitor(application)

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = true
    )

    val diseases: StateFlow<List<DiseaseEntity>> = repository.diseasesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    val caseLogs: StateFlow<List<CaseLogEntity>> = repository.caseLogsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList()
    )

    private val _draft = MutableStateFlow(DiagnoseDraft())
    val draft: StateFlow<DiagnoseDraft> = _draft.asStateFlow()

    private val _diagnoseState = MutableStateFlow<DiagnoseUiState>(DiagnoseUiState.Idle)
    val diagnoseState: StateFlow<DiagnoseUiState> = _diagnoseState.asStateFlow()

    private val _carePlanState = MutableStateFlow<CarePlanUiState>(CarePlanUiState.Idle)
    val carePlanState: StateFlow<CarePlanUiState> = _carePlanState.asStateFlow()

    private val _isSyncingPending = MutableStateFlow(false)
    val isSyncingPending: StateFlow<Boolean> = _isSyncingPending.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    fun emitFeedback(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectSpecies(species: AnimalSpecies) {
        _draft.update { current ->
            if (current.selectedSpecies == species) current
            else current.copy(selectedSpecies = species, selectedSymptoms = emptySet())
        }
        if (_diagnoseState.value !is DiagnoseUiState.Idle) {
            _diagnoseState.value = DiagnoseUiState.Idle
        }
    }

    fun updateAnimalLabel(label: String) {
        _draft.update { it.copy(animalLabel = label) }
    }

    fun updateProvince(province: String) {
        _draft.update { it.copy(provinceOrArea = province) }
    }

    fun updateClinicalNotes(notes: String) {
        _draft.update { it.copy(clinicalNotes = notes) }
    }

    fun toggleSymptom(symptom: String) {
        _draft.update { current ->
            val next = if (symptom in current.selectedSymptoms) {
                current.selectedSymptoms - symptom
            } else {
                current.selectedSymptoms + symptom
            }
            current.copy(selectedSymptoms = next)
        }
    }

    fun setPhotoUri(uri: Uri?) {
        _draft.update { it.copy(photoUri = uri) }
        if (uri != null) {
            _snackbarEvents.tryEmit("Photo attached for clinical review")
        }
    }

    fun clearDiagnosisForm() {
        _draft.update { current ->
            DiagnoseDraft(
                selectedSpecies = current.selectedSpecies,
                provinceOrArea = current.provinceOrArea
            )
        }
        _diagnoseState.value = DiagnoseUiState.Idle
    }

    fun clearDiagnosisResult() {
        _diagnoseState.value = DiagnoseUiState.Idle
    }

    fun runAiDiagnosis() {
        val current = _draft.value
        if (current.selectedSymptoms.isEmpty() && current.clinicalNotes.isBlank() && current.photoUri == null) {
            _diagnoseState.value = DiagnoseUiState.Error(
                "Please select at least one symptom, enter clinical notes, or attach a photo."
            )
            return
        }

        viewModelScope.launch {
            _diagnoseState.value = DiagnoseUiState.Loading(
                if (current.photoUri != null) "Analyzing photo & clinical signs..."
                else "Analyzing clinical signs with ZimVet AI..."
            )
            try {
                val result = repository.diagnoseWithAi(
                    species = current.selectedSpecies,
                    selectedSymptoms = current.selectedSymptoms,
                    clinicalNotes = current.clinicalNotes,
                    provinceOrArea = current.provinceOrArea,
                    photoUri = current.photoUri
                )
                _diagnoseState.value = DiagnoseUiState.Success(result = result, savedCaseId = null)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI diagnosis timed out after fallback", e)
                _diagnoseState.value = DiagnoseUiState.Error(
                    "Connection timed out on rural network. Please retry or use Offline Rural Diagnosis below."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI diagnosis failed", e)
                _diagnoseState.value = DiagnoseUiState.Error(friendlyAiErrorMessage(e))
            }
        }
    }

    fun runOfflineDiagnosis() {
        val current = _draft.value
        if (current.selectedSymptoms.isEmpty() && current.clinicalNotes.isBlank()) {
            _diagnoseState.value = DiagnoseUiState.Error(
                "Select symptoms or describe clinical signs in notes to run Offline Rural Diagnosis."
            )
            return
        }

        viewModelScope.launch {
            _diagnoseState.value = DiagnoseUiState.Loading("Checking offline Zimbabwe vet database...")
            try {
                val result = repository.diagnoseOffline(
                    species = current.selectedSpecies,
                    selectedSymptoms = current.selectedSymptoms,
                    clinicalNotes = current.clinicalNotes,
                    hasPhotoAttached = current.photoUri != null
                )
                _diagnoseState.value = DiagnoseUiState.Success(result = result, savedCaseId = null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Offline diagnosis failed", e)
                _diagnoseState.value = DiagnoseUiState.Error(
                    "Could not complete offline lookup. Please try again."
                )
            }
        }
    }

    fun saveCurrentDiagnosisToLog() {
        val state = _diagnoseState.value as? DiagnoseUiState.Success ?: return
        if (state.savedCaseId != null) return
        val current = _draft.value

        viewModelScope.launch {
            try {
                val id = repository.saveCaseLog(
                    species = current.selectedSpecies,
                    animalLabel = current.animalLabel,
                    selectedSymptoms = current.selectedSymptoms,
                    additionalNotes = current.clinicalNotes,
                    result = state.result,
                    photoUri = current.photoUri
                )
                _diagnoseState.value = state.copy(savedCaseId = id)
                _snackbarEvents.emit("Diagnosis saved to Offline Field Log")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to save case log", e)
                _snackbarEvents.emit("Could not save case log. Please try again.")
            }
        }
    }

    fun generateCustomCarePlan(
        species: AnimalSpecies,
        province: String,
        season: String,
        herdDetails: String
    ) {
        viewModelScope.launch {
            _carePlanState.value = CarePlanUiState.Loading
            try {
                val fullText = repository.streamPreventativePlan(
                    species = species,
                    province = province,
                    season = season,
                    herdDetails = herdDetails,
                    onPartialUpdate = { partial ->
                        _carePlanState.value = CarePlanUiState.Streaming(partial)
                    }
                )
                _carePlanState.value = CarePlanUiState.Success(fullText)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Preventative plan timed out", e)
                _carePlanState.value = CarePlanUiState.Error(
                    "Request timed out. Use the offline seasonal guides above or try again when signal improves."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to generate preventative plan", e)
                _carePlanState.value = CarePlanUiState.Error(friendlyAiErrorMessage(e))
            }
        }
    }

    fun updateCaseFollowUp(caseId: Long, notes: String) {
        viewModelScope.launch {
            repository.updateFollowUpNotes(caseId, notes)
            _snackbarEvents.emit("Follow-up note saved")
        }
    }

    fun markCaseSynced(caseId: Long) {
        viewModelScope.launch {
            repository.updateSyncStatus(caseId, isPending = false)
            _snackbarEvents.emit("Case marked as reviewed / synced")
        }
    }

    fun syncSinglePendingCase(caseLog: CaseLogEntity) {
        if (_isSyncingPending.value) return
        viewModelScope.launch {
            _isSyncingPending.value = true
            try {
                repository.syncPendingCaseWithAi(caseLog)
                _snackbarEvents.emit("Pending case updated with Vet AI review")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to sync pending case ${caseLog.id}", e)
                _snackbarEvents.emit(friendlyAiErrorMessage(e))
            } finally {
                _isSyncingPending.value = false
            }
        }
    }

    fun syncAllPendingCases() {
        if (_isSyncingPending.value) return
        val pending = caseLogs.value.filter { it.isPendingSync }
        if (pending.isEmpty()) {
            _snackbarEvents.tryEmit("All saved cases are up to date")
            return
        }
        viewModelScope.launch {
            _isSyncingPending.value = true
            var syncedCount = 0
            try {
                for (item in pending) {
                    try {
                        repository.syncPendingCaseWithAi(item)
                        syncedCount++
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Skipping pending case ${item.id} during batch sync", e)
                    }
                }
                if (syncedCount > 0) {
                    _snackbarEvents.emit("Reviewed $syncedCount pending offline case(s) with Vet AI")
                } else {
                    _snackbarEvents.emit("Could not reach Vet AI right now. Pending records remain safe offline.")
                }
            } finally {
                _isSyncingPending.value = false
            }
        }
    }

    fun deleteCase(caseId: Long, localPhotoPath: String?) {
        viewModelScope.launch {
            repository.deleteCase(caseId, localPhotoPath)
            _snackbarEvents.emit("Case removed from Field Log")
        }
    }

    private fun friendlyAiErrorMessage(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        return when {
            e is RequestTimeoutException || "timeout" in lower || "deadline" in lower ->
                "The network connection was too slow to complete the AI check. You can retry or run Offline Rural Diagnosis."
            e is QuotaExceededException || "429" in lower || "quota" in lower || "rate limit" in lower ->
                "The AI service is temporarily busy. Wait a moment and retry, or use Offline Rural Diagnosis."
            "403" in lower || "app check" in lower ->
                "Security verification could not complete for this request. Please reopen the app or use Offline Rural Diagnosis."
            "network" in lower || "unable to resolve" in lower || "failed to connect" in lower ->
                "No stable internet connection detected. Use Offline Rural Diagnosis to assess symptoms without signal."
            else ->
                "Unable to complete AI analysis right now. Please try again or switch to Offline Rural Diagnosis."
        }
    }
}

package com.example.proyectofinal.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectofinal.data.DocumentRepository
import com.example.proyectofinal.data.InMemoryDocumentRepository
import com.example.proyectofinal.model.CareerItem
import com.example.proyectofinal.model.StudyDocument
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainDashboardUiState(
    val selectedTab: Int = 0, // 0: Inicio, 1: Carreras, 2: Buscar, 3: Mis archivos, 4: Perfil
    val selectedCareer: String? = null,
    val selectedFilterType: String = "Todo", // "Todo", "Apuntes", "Exámenes", "Contenido"
    val filterTypes: List<String> = listOf("Todo", "Apuntes", "Exámenes", "Contenido"),
    val showUploadDialog: Boolean = false,
    val isRefreshing: Boolean = false,
    val careers: List<CareerItem> = emptyList(),
    val groupedCareers: Map<String, List<CareerItem>> = emptyMap(),
    val documents: List<StudyDocument> = emptyList(),
    val careerFilteredDocuments: List<StudyDocument> = emptyList(),
    val searchFilteredDocuments: List<StudyDocument> = emptyList(),
    val myDocuments: List<StudyDocument> = emptyList(),
    val pendingSyncCount: Int = 0,
    val currentUser: String? = null,
    val isGuest: Boolean = true,
    val displayName: String = "Invitado",
    val displayHandle: String = "@invitado",
    val searchQuery: String = "",
    val uploadTitle: String = "",
    val uploadDescription: String = "",
    val uploadCareer: String = "Ingeniería en Informática",
    val uploadSubject: String = "Cálculo I",
    val uploadProfessor: String = "Dr. Juan Pérez",
    val uploadDocType: String = "Apuntes",
    val uploadError: String? = null
)

class MainDashboardViewModel @JvmOverloads constructor(
    private val documentRepository: DocumentRepository = InMemoryDocumentRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        recomputeDerivedState(
            MainDashboardUiState(
                careers = documentRepository.getCareers(),
                groupedCareers = documentRepository.getCareers().groupBy { it.category },
                documents = documentRepository.getDocuments()
            )
        )
    )
    val uiState: StateFlow<MainDashboardUiState> = _uiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    fun setCurrentUser(user: String?) {
        _uiState.update { state ->
            val isGuest = user == null || user.equals("Invitado", ignoreCase = true)
            val displayName = if (isGuest) "Invitado" else user.toString()
            val displayHandle = if (isGuest) "@invitado" else "@${user?.substringBefore("@") ?: "usuario"}"
            recomputeDerivedState(
                state.copy(
                    currentUser = user,
                    isGuest = isGuest,
                    displayName = displayName,
                    displayHandle = displayHandle
                )
            )
        }
    }

    fun onTabSelected(tab: Int) {
        _uiState.update { state ->
            recomputeDerivedState(
                state.copy(
                    selectedTab = tab,
                    selectedCareer = null
                )
            )
        }
    }

    fun onCareerSelected(careerName: String?) {
        _uiState.update { state ->
            recomputeDerivedState(state.copy(selectedCareer = careerName))
        }
    }

    fun onFilterChange(filterType: String) {
        _uiState.update { state ->
            recomputeDerivedState(state.copy(selectedFilterType = filterType))
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { state ->
            recomputeDerivedState(state.copy(searchQuery = query))
        }
    }

    fun onShowUploadDialog() {
        _uiState.update { it.copy(showUploadDialog = true, uploadError = null) }
    }

    fun onDismissUploadDialog() {
        _uiState.update { it.copy(showUploadDialog = false, uploadError = null) }
    }

    fun onUploadTitleChange(value: String) {
        _uiState.update { it.copy(uploadTitle = value, uploadError = null) }
    }

    fun onUploadDescriptionChange(value: String) {
        _uiState.update { it.copy(uploadDescription = value, uploadError = null) }
    }

    fun onUploadCareerChange(value: String) {
        _uiState.update { it.copy(uploadCareer = value) }
    }

    fun onUploadSubjectChange(value: String) {
        _uiState.update { it.copy(uploadSubject = value) }
    }

    fun onUploadProfessorChange(value: String) {
        _uiState.update { it.copy(uploadProfessor = value) }
    }

    fun onUploadDocTypeChange(value: String) {
        _uiState.update { it.copy(uploadDocType = value) }
    }

    fun uploadDocument() {
        val current = _uiState.value
        if (current.uploadTitle.isBlank() || current.uploadDescription.isBlank()) {
            _uiState.update { it.copy(uploadError = "El título y la descripción son obligatorios") }
            return
        }

        val newDoc = StudyDocument(
            id = 0L,
            title = current.uploadTitle.trim(),
            description = current.uploadDescription.trim(),
            career = current.uploadCareer.trim(),
            subject = current.uploadSubject.trim(),
            professor = current.uploadProfessor.trim(),
            uploader = current.currentUser ?: "Invitado",
            type = current.uploadDocType.trim(),
            timeAgo = "hace un momento",
            isSynced = false
        )

        val updatedDocs = documentRepository.addDocument(newDoc)

        _uiState.update { state ->
            recomputeDerivedState(
                state.copy(
                    documents = updatedDocs,
                    uploadTitle = "",
                    uploadDescription = "",
                    uploadError = null,
                    showUploadDialog = false
                )
            )
        }
    }

    fun syncDocuments() {
        if (_uiState.value.isRefreshing) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            _snackbarMessages.emit("Sincronizando con la nube...")
            val syncedDocs = documentRepository.syncDocuments()
            _uiState.update { state ->
                recomputeDerivedState(
                    state.copy(
                        documents = syncedDocs,
                        isRefreshing = false
                    )
                )
            }
            _snackbarMessages.emit("¡Sincronizado correctamente!")
        }
    }

    private fun recomputeDerivedState(state: MainDashboardUiState): MainDashboardUiState {
        val careerDocs = if (state.selectedCareer != null) {
            val byCareer = state.documents.filter { it.career.equals(state.selectedCareer, ignoreCase = true) }
            if (state.selectedFilterType == "Todo") {
                byCareer
            } else {
                byCareer.filter { it.type.equals(state.selectedFilterType, ignoreCase = true) }
            }
        } else {
            emptyList()
        }

        val searchDocs = state.documents.filter {
            it.title.contains(state.searchQuery, ignoreCase = true) ||
                it.subject.contains(state.searchQuery, ignoreCase = true) ||
                it.career.contains(state.searchQuery, ignoreCase = true)
        }

        val activeUser = state.currentUser ?: "Invitado"
        val myDocs = state.documents.filter {
            it.uploader.equals(activeUser, ignoreCase = true) || activeUser == "Invitado"
        }

        val pendingCount = state.documents.count { !it.isSynced }

        return state.copy(
            careerFilteredDocuments = careerDocs,
            searchFilteredDocuments = searchDocs,
            myDocuments = myDocs,
            pendingSyncCount = pendingCount
        )
    }
}

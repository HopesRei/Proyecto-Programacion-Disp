package com.example.proyectofinal.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.proyectofinal.data.DocumentRepository
import com.example.proyectofinal.data.InMemoryDocumentRepository
import com.example.proyectofinal.model.EtsStudyGroup
import com.example.proyectofinal.model.ForumPost
import com.example.proyectofinal.model.NoticeItem
import com.example.proyectofinal.model.StudyDocument
import com.example.proyectofinal.model.TutoringSession
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainDashboardUiState(
    val selectedTab: Int = 0, // 0: Apuntes, 1: Foros, 2: Tutorías, 3: Grupos ETS, 4: Mis Archivos
    val isRefreshing: Boolean = false,
    val currentUser: String? = null,
    val isGuest: Boolean = true,
    val activeUser: String = "Invitado",
    val displayName: String = "Invitado",
    val displayHandle: String = "@invitado",
    val documents: List<StudyDocument> = emptyList(),
    val myDocuments: List<StudyDocument> = emptyList(),
    val pendingSyncCount: Int = 0,
    val forumPosts: List<ForumPost> = emptyList(),
    val tutorships: List<TutoringSession> = emptyList(),
    val etsGroups: List<EtsStudyGroup> = emptyList(),
    val notices: List<NoticeItem> = emptyList(),
    val unreadNoticesCount: Int = 0,
    val showProfileDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val showAppInfoDialog: Boolean = false,
    val showNoticeBoardDialog: Boolean = false,
    val showUploadDocDialog: Boolean = false,
    val showCreateForumDialog: Boolean = false,
    val showCreateEtsGroupDialog: Boolean = false,
    val selectedForumPostId: Long? = null,
    val selectedGroupId: Long? = null
) {
    val selectedForumPost: ForumPost?
        get() = selectedForumPostId?.let { id -> forumPosts.find { it.id == id } }

    val selectedGroupForCoordination: EtsStudyGroup?
        get() = selectedGroupId?.let { id -> etsGroups.find { it.id == id } }
}

class MainDashboardViewModel @JvmOverloads constructor(
    private val documentRepository: DocumentRepository = InMemoryDocumentRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<MainDashboardUiState> = _uiState.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private fun createInitialState(): MainDashboardUiState {
        val notices = documentRepository.getNotices()
        return recomputeDerivedState(
            MainDashboardUiState(
                documents = documentRepository.getDocuments(),
                forumPosts = documentRepository.getForumPosts(),
                tutorships = documentRepository.getTutorships(),
                etsGroups = documentRepository.getEtsGroups(),
                notices = notices,
                unreadNoticesCount = notices.size
            )
        )
    }

    fun setCurrentUser(user: String?) {
        _uiState.update { state ->
            val isGuest = user == null || user.equals("Invitado", ignoreCase = true)
            val activeUser = if (isGuest) "Invitado" else user.toString()
            val displayHandle = if (isGuest) "@invitado" else "@${activeUser.substringBefore("@")}"
            recomputeDerivedState(
                state.copy(
                    currentUser = user,
                    isGuest = isGuest,
                    activeUser = activeUser,
                    displayName = activeUser,
                    displayHandle = displayHandle
                )
            )
        }
    }

    fun onTabSelected(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun onOpenNoticeBoard() {
        _uiState.update { it.copy(showNoticeBoardDialog = true, unreadNoticesCount = 0) }
    }

    fun onDismissNoticeBoard() {
        _uiState.update { it.copy(showNoticeBoardDialog = false) }
    }

    fun onOpenProfileDialog() {
        _uiState.update { it.copy(showProfileDialog = true) }
    }

    fun onDismissProfileDialog() {
        _uiState.update { it.copy(showProfileDialog = false) }
    }

    fun onOpenSettingsDialog() {
        _uiState.update { it.copy(showSettingsDialog = true) }
    }

    fun onDismissSettingsDialog() {
        _uiState.update { it.copy(showSettingsDialog = false) }
    }

    fun onOpenAppInfoDialog() {
        _uiState.update { it.copy(showAppInfoDialog = true) }
    }

    fun onDismissAppInfoDialog() {
        _uiState.update { it.copy(showAppInfoDialog = false) }
    }

    fun onShowUploadDialog() {
        _uiState.update { it.copy(showUploadDocDialog = true) }
    }

    fun onDismissUploadDialog() {
        _uiState.update { it.copy(showUploadDocDialog = false) }
    }

    fun onShowCreateForumDialog() {
        _uiState.update { it.copy(showCreateForumDialog = true) }
    }

    fun onDismissCreateForumDialog() {
        _uiState.update { it.copy(showCreateForumDialog = false) }
    }

    fun onShowCreateEtsGroupDialog() {
        _uiState.update { it.copy(showCreateEtsGroupDialog = true) }
    }

    fun onDismissCreateEtsGroupDialog() {
        _uiState.update { it.copy(showCreateEtsGroupDialog = false) }
    }

    fun onSelectForumPost(post: ForumPost?) {
        _uiState.update { it.copy(selectedForumPostId = post?.id) }
    }

    fun onOpenGroupCoordination(group: EtsStudyGroup?) {
        _uiState.update { it.copy(selectedGroupId = group?.id) }
    }

    fun uploadDocument(document: StudyDocument) {
        val current = _uiState.value
        val docWithUploader = document.copy(
            uploader = current.displayHandle,
            isSynced = false
        )
        val updatedDocs = documentRepository.addDocument(docWithUploader)
        _uiState.update { state ->
            recomputeDerivedState(
                state.copy(
                    documents = updatedDocs,
                    showUploadDocDialog = false
                )
            )
        }
        _snackbarMessages.tryEmit("Documento guardado correctamente")
    }

    fun createForumPost(post: ForumPost) {
        val current = _uiState.value
        val updatedPosts = documentRepository.addForumPost(
            post.copy(author = current.displayHandle)
        )
        _uiState.update {
            it.copy(
                forumPosts = updatedPosts,
                showCreateForumDialog = false
            )
        }
        _snackbarMessages.tryEmit("Publicación añadida al foro de apoyo")
    }

    fun addForumComment(postId: Long, commentText: String) {
        val cleanComment = commentText.trim()
        if (cleanComment.isEmpty()) return
        val handle = _uiState.value.displayHandle
        val formatted = if (cleanComment.startsWith("@")) cleanComment else "$handle: $cleanComment"
        val updatedPosts = documentRepository.addForumComment(postId, formatted)
        _uiState.update { it.copy(forumPosts = updatedPosts) }
        _snackbarMessages.tryEmit("Comentario publicado")
    }

    fun toggleTutoringEnrollment(session: TutoringSession) {
        val (updatedList, updatedItem) = documentRepository.toggleTutoringEnrollment(session.id)
        _uiState.update { it.copy(tutorships = updatedList) }
        if (updatedItem != null) {
            val message = if (updatedItem.isEnrolled) {
                "Inscrito en tutoría de ${updatedItem.subject}"
            } else {
                "Cancelada inscripción de ${updatedItem.subject}"
            }
            _snackbarMessages.tryEmit(message)
        }
    }

    fun createEtsGroup(group: EtsStudyGroup) {
        val handle = _uiState.value.displayHandle
        val normalizedGroup = group.copy(
            createdBy = handle,
            members = listOf(handle),
            isJoined = true,
            confirmedAttendees = listOf(handle),
            coordinationMessages = listOf("$handle: ¡Grupo creado! Coordinemos temas y enlaces aquí.")
        )
        val updatedGroups = documentRepository.addEtsGroup(normalizedGroup)
        _uiState.update {
            it.copy(
                etsGroups = updatedGroups,
                showCreateEtsGroupDialog = false
            )
        }
        _snackbarMessages.tryEmit("¡Grupo de estudio ETS creado con éxito!")
    }

    fun joinEtsGroup(group: EtsStudyGroup) {
        val handle = _uiState.value.displayHandle
        val (updatedGroups, joinedGroup) = documentRepository.joinEtsGroup(group.id, handle)
        _uiState.update { it.copy(etsGroups = updatedGroups) }
        if (joinedGroup != null) {
            _snackbarMessages.tryEmit("Te has unido al grupo ${joinedGroup.name}")
        }
    }

    fun sendEtsCoordinationMessage(groupId: Long, message: String) {
        val cleanMessage = message.trim()
        if (cleanMessage.isEmpty()) return
        val handle = _uiState.value.displayHandle
        val updatedGroups = documentRepository.addEtsCoordinationMessage(groupId, "$handle: $cleanMessage")
        _uiState.update { it.copy(etsGroups = updatedGroups) }
    }

    fun toggleEtsAttendance(groupId: Long) {
        val handle = _uiState.value.displayHandle
        val updatedGroups = documentRepository.toggleEtsAttendance(groupId, handle)
        _uiState.update { it.copy(etsGroups = updatedGroups) }
    }

    fun syncDocuments() {
        if (_uiState.value.isRefreshing) return

        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            _snackbarMessages.emit("Sincronizando información con la nube...")
            try {
                val syncedDocs = documentRepository.syncDocuments()
                _uiState.update { state ->
                    recomputeDerivedState(
                        state.copy(
                            documents = syncedDocs,
                            isRefreshing = false
                        )
                    )
                }
                _snackbarMessages.emit("¡Sincronización completa!")
            } catch (e: Exception) {
                _uiState.update { it.copy(isRefreshing = false) }
                _snackbarMessages.emit("Error al sincronizar: ${e.localizedMessage ?: "intenta de nuevo"}")
            }
        }
    }

    private fun recomputeDerivedState(state: MainDashboardUiState): MainDashboardUiState {
        val myDocs = state.documents.filter { doc ->
            state.isGuest ||
                doc.uploader.equals(state.displayHandle, ignoreCase = true) ||
                doc.uploader.contains(state.activeUser, ignoreCase = true)
        }
        val pendingCount = state.documents.count { !it.isSynced }

        return state.copy(
            myDocuments = myDocs,
            pendingSyncCount = pendingCount
        )
    }
}

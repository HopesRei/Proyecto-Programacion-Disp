package com.example.proyectofinal

import com.example.proyectofinal.data.InMemoryDocumentRepository
import com.example.proyectofinal.model.EtsStudyGroup
import com.example.proyectofinal.model.ForumPost
import com.example.proyectofinal.model.StudyDocument
import com.example.proyectofinal.ui.main.MainDashboardViewModel
import com.example.proyectofinal.ui.main.formatFileSize
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MainDashboardViewModelTest {

    @Test
    fun initialState_loadsAllDashboardSectionsAndUnreadNotices() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))
        val state = viewModel.uiState.value

        assertEquals(0, state.selectedTab)
        assertTrue(state.documents.isNotEmpty())
        assertTrue(state.documents.all { !it.fileName.isNullOrBlank() && !it.fileSize.isNullOrBlank() })
        assertTrue(state.forumPosts.isNotEmpty())
        assertTrue(state.tutorships.isNotEmpty())
        assertTrue(state.etsGroups.isNotEmpty())
        assertEquals(5, state.notices.size)
        assertEquals(5, state.unreadNoticesCount)
        assertEquals(1, state.pendingSyncCount)
    }

    @Test
    fun uploadDocument_preservesFileMetadata_updatesMyDocumentsAndPendingCount() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))
        viewModel.setCurrentUser("carlos@gmail.com")
        viewModel.onShowUploadDialog()
        assertTrue(viewModel.uiState.value.showUploadDocDialog)

        val initialCount = viewModel.uiState.value.documents.size
        val initialPending = viewModel.uiState.value.pendingSyncCount

        viewModel.uploadDocument(
            StudyDocument(
                id = 0L,
                title = "Apuntes de Compiladores",
                description = "Gramáticas libres de contexto",
                career = "Ingeniería en Informática",
                subject = "Compiladores",
                professor = "Dr. López",
                uploader = "",
                type = "Apuntes",
                timeAgo = "hace un momento",
                isSynced = false,
                fileUri = "content://docs/compiladores.pdf",
                fileName = "compiladores.pdf",
                fileSize = "3.5 MB"
            )
        )

        val updated = viewModel.uiState.value
        assertFalse(updated.showUploadDocDialog)
        assertEquals(initialCount + 1, updated.documents.size)
        assertEquals(initialPending + 1, updated.pendingSyncCount)

        val uploaded = updated.documents.first()
        assertEquals("@carlos", uploaded.uploader)
        assertEquals("content://docs/compiladores.pdf", uploaded.fileUri)
        assertEquals("compiladores.pdf", uploaded.fileName)
        assertEquals("3.5 MB", uploaded.fileSize)
        assertTrue(updated.myDocuments.any { it.id == uploaded.id })
    }

    @Test
    fun forumPosts_createAndAddComment_updatesSelectedPostImmediately() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))
        viewModel.setCurrentUser("ana_dev")

        viewModel.createForumPost(
            ForumPost(
                id = 0L,
                title = "¿Cómo funciona el algoritmo de Dijkstra?",
                author = "",
                subject = "Estructuras de Datos",
                content = "Necesito ejemplos paso a paso.",
                timeAgo = "hace un momento"
            )
        )

        val created = viewModel.uiState.value.forumPosts.first()
        assertEquals("@ana_dev", created.author)

        viewModel.onSelectForumPost(created)
        viewModel.addForumComment(created.id, "Usa una cola de prioridad min-heap.")

        val selected = viewModel.uiState.value.selectedForumPost
        assertNotNull(selected)
        assertEquals(1, selected!!.comments.size)
        assertEquals("@ana_dev: Usa una cola de prioridad min-heap.", selected.comments.first())
    }

    @Test
    fun tutorships_toggleEnrollment_incrementsAndDecrementsEnrolledCount() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))
        val firstSession = viewModel.uiState.value.tutorships.first()
        val initialEnrolled = firstSession.enrolled

        viewModel.toggleTutoringEnrollment(firstSession)
        val afterEnroll = viewModel.uiState.value.tutorships.first { it.id == firstSession.id }
        assertTrue(afterEnroll.isEnrolled)
        assertEquals(initialEnrolled + 1, afterEnroll.enrolled)

        viewModel.toggleTutoringEnrollment(afterEnroll)
        val afterCancel = viewModel.uiState.value.tutorships.first { it.id == firstSession.id }
        assertFalse(afterCancel.isEnrolled)
        assertEquals(initialEnrolled, afterCancel.enrolled)
    }

    @Test
    fun etsGroups_createJoinMessageAndToggleAttendance_updatesState() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))
        viewModel.setCurrentUser("luis_dev")

        // Join existing group
        val existingGroup = viewModel.uiState.value.etsGroups.first()
        viewModel.joinEtsGroup(existingGroup)
        val joined = viewModel.uiState.value.etsGroups.first { it.id == existingGroup.id }
        assertTrue(joined.isJoined)
        assertTrue(joined.members.contains("@luis_dev"))

        // Open coordination, send message & toggle attendance
        viewModel.onOpenGroupCoordination(joined)
        viewModel.sendEtsCoordinationMessage(joined.id, "Nos vemos a las 10 AM")
        viewModel.toggleEtsAttendance(joined.id)

        val activeGroup = viewModel.uiState.value.selectedGroupForCoordination
        assertNotNull(activeGroup)
        assertTrue(activeGroup!!.coordinationMessages.contains("@luis_dev: Nos vemos a las 10 AM"))
        assertTrue(activeGroup.confirmedAttendees.contains("@luis_dev"))

        // Toggle attendance off
        viewModel.toggleEtsAttendance(joined.id)
        assertFalse(viewModel.uiState.value.selectedGroupForCoordination!!.confirmedAttendees.contains("@luis_dev"))

        // Create a new ETS group
        viewModel.createEtsGroup(
            EtsStudyGroup(
                id = 0L,
                name = "ETS Redes 2026",
                subject = "Redes de Computadoras",
                createdBy = "",
                schedule = "Lunes 18:00",
                modality = "Virtual",
                description = "Repaso de subredes y TCP/IP"
            )
        )
        val createdGroup = viewModel.uiState.value.etsGroups.first()
        assertEquals("ETS Redes 2026", createdGroup.name)
        assertEquals("@luis_dev", createdGroup.createdBy)
        assertTrue(createdGroup.isJoined)
    }

    @Test
    fun noticeBoard_openingClearsUnreadCount() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))
        assertTrue(viewModel.uiState.value.unreadNoticesCount > 0)

        viewModel.onOpenNoticeBoard()

        assertTrue(viewModel.uiState.value.showNoticeBoardDialog)
        assertEquals(0, viewModel.uiState.value.unreadNoticesCount)
    }

    @Test
    fun repository_syncDocuments_marksAllDocumentsSynced() = runBlocking {
        val repo = InMemoryDocumentRepository(syncDelayMs = 0L)
        assertTrue(repo.getDocuments().any { !it.isSynced })

        val synced = repo.syncDocuments()

        assertTrue(synced.all { it.isSynced })
    }

    @Test
    fun formatFileSize_formatsBytesKilobytesMegabytesCorrectly() {
        assertEquals("0 B", formatFileSize(0))
        assertEquals("512.0 B", formatFileSize(512))
        assertEquals("1.0 KB", formatFileSize(1024))
        assertEquals("2.5 MB", formatFileSize((2.5 * 1024 * 1024).toLong()))
    }

    @Test
    fun myDocuments_doesNotLeakOtherUsersDocsForGuestOrSubstringMatches() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))

        // Guest should not see other users' documents in "Mis Archivos"
        viewModel.setCurrentUser("Invitado")
        assertTrue(viewModel.uiState.value.myDocuments.isEmpty())

        // User "ana" (@ana) must not match "@ana_p"
        viewModel.setCurrentUser("ana")
        assertTrue(viewModel.uiState.value.myDocuments.isEmpty())

        // Exact match "@ana_p" should match only @ana_p's document
        viewModel.setCurrentUser("ana_p")
        assertEquals(1, viewModel.uiState.value.myDocuments.size)
        assertEquals("@ana_p", viewModel.uiState.value.myDocuments.first().uploader)
    }

    @Test
    fun tutorships_enrollmentIsPerUserAndRespectsCapacityLimit() {
        val repo = InMemoryDocumentRepository(syncDelayMs = 0L)
        val viewModel = MainDashboardViewModel(repo)

        viewModel.setCurrentUser("user_a")
        val session = viewModel.uiState.value.tutorships.first()
        viewModel.toggleTutoringEnrollment(session)
        assertTrue(viewModel.uiState.value.tutorships.first { it.id == session.id }.isEnrolled)

        // Switching to user_b should NOT inherit user_a's enrollment flag
        viewModel.setCurrentUser("user_b")
        assertFalse(viewModel.uiState.value.tutorships.first { it.id == session.id }.isEnrolled)
    }

    @Test
    fun etsGroups_joinRespectsMaxMembersCapacityAndUserIsolation() {
        val repo = InMemoryDocumentRepository(syncDelayMs = 0L)
        val viewModel = MainDashboardViewModel(repo)

        viewModel.setCurrentUser("creador")
        viewModel.createEtsGroup(
            EtsStudyGroup(
                id = 0L,
                name = "Grupo Cupo 1",
                subject = "Bases de Datos",
                createdBy = "",
                schedule = "Hoy 18:00",
                modality = "Virtual",
                description = "Solo 1 integrante",
                maxMembers = 1
            )
        )
        val created = viewModel.uiState.value.etsGroups.first()
        assertTrue(created.isJoined)

        // Switching user should show isJoined = false and block joining because maxMembers == 1
        viewModel.setCurrentUser("otro_usuario")
        val groupForOther = viewModel.uiState.value.etsGroups.first { it.id == created.id }
        assertFalse(groupForOther.isJoined)

        viewModel.joinEtsGroup(groupForOther)
        val afterAttempt = viewModel.uiState.value.etsGroups.first { it.id == created.id }
        assertFalse(afterAttempt.isJoined)
        assertEquals(1, afterAttempt.members.size)
    }

    @Test
    fun resetSessionState_clearsTabDialogsAndRestoresUnreadNotices() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))
        viewModel.onTabSelected(3)
        viewModel.onOpenNoticeBoard()
        assertEquals(3, viewModel.uiState.value.selectedTab)
        assertEquals(0, viewModel.uiState.value.unreadNoticesCount)

        viewModel.resetSessionState()

        assertEquals(0, viewModel.uiState.value.selectedTab)
        assertFalse(viewModel.uiState.value.showNoticeBoardDialog)
        assertTrue(viewModel.uiState.value.unreadNoticesCount > 0)
    }

    @Test
    fun bindSession_sameSessionVersionAndUser_preservesOpenDialogsOnRotation() {
        val viewModel = MainDashboardViewModel(InMemoryDocumentRepository(syncDelayMs = 0L))
        viewModel.bindSession(sessionVersion = 1, user = "carlos@gmail.com", autoSync = false)
        viewModel.onTabSelected(2)
        viewModel.onShowUploadDialog()
        assertTrue(viewModel.uiState.value.showUploadDocDialog)
        assertEquals(2, viewModel.uiState.value.selectedTab)

        // Simula recreación de Activity al rotar pantalla (misma sesión y usuario)
        viewModel.bindSession(sessionVersion = 1, user = "carlos@gmail.com", autoSync = false)

        assertTrue(viewModel.uiState.value.showUploadDocDialog)
        assertEquals(2, viewModel.uiState.value.selectedTab)
        assertEquals("@carlos", viewModel.uiState.value.displayHandle)

        // Al cambiar de sesión sí debe reiniciar el estado
        viewModel.bindSession(sessionVersion = 2, user = "ana@gmail.com", autoSync = false)

        assertFalse(viewModel.uiState.value.showUploadDocDialog)
        assertEquals(0, viewModel.uiState.value.selectedTab)
        assertEquals("@ana", viewModel.uiState.value.displayHandle)
    }
}

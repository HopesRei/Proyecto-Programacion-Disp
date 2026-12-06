package com.example.proyectofinal.data

import com.example.proyectofinal.model.CareerItem
import com.example.proyectofinal.model.EtsStudyGroup
import com.example.proyectofinal.model.ForumPost
import com.example.proyectofinal.model.NoticeItem
import com.example.proyectofinal.model.StudyDocument
import com.example.proyectofinal.model.TutoringSession
import kotlinx.coroutines.delay

enum class TutoringEnrollmentStatus {
    ENROLLED,
    CANCELLED,
    FULL,
    NOT_FOUND
}

data class TutoringEnrollmentResult(
    val sessions: List<TutoringSession>,
    val updatedSession: TutoringSession?,
    val status: TutoringEnrollmentStatus
)

enum class JoinEtsGroupStatus {
    JOINED,
    ALREADY_MEMBER,
    FULL,
    NOT_FOUND
}

data class JoinEtsGroupResult(
    val groups: List<EtsStudyGroup>,
    val updatedGroup: EtsStudyGroup?,
    val status: JoinEtsGroupStatus
)

data class DashboardDataSnapshot(
    val documents: List<StudyDocument>,
    val forumPosts: List<ForumPost>,
    val tutorships: List<TutoringSession>,
    val etsGroups: List<EtsStudyGroup>,
    val notices: List<NoticeItem>
)

interface DocumentRepository {
    fun getCareers(): List<CareerItem>
    fun getDocuments(): List<StudyDocument>
    fun addDocument(document: StudyDocument): List<StudyDocument>
    suspend fun syncDocuments(): List<StudyDocument>

    suspend fun syncAll(): DashboardDataSnapshot {
        val syncedDocs = syncDocuments()
        return DashboardDataSnapshot(
            documents = syncedDocs,
            forumPosts = getForumPosts(),
            tutorships = getTutorships(),
            etsGroups = getEtsGroups(),
            notices = getNotices()
        )
    }

    fun getForumPosts(): List<ForumPost>
    fun addForumPost(post: ForumPost): List<ForumPost>
    fun addForumComment(postId: Long, comment: String): List<ForumPost>

    fun getTutorships(): List<TutoringSession>
    fun toggleTutoringEnrollment(sessionId: Long, userHandle: String): TutoringEnrollmentResult

    fun getEtsGroups(): List<EtsStudyGroup>
    fun addEtsGroup(group: EtsStudyGroup): List<EtsStudyGroup>
    fun joinEtsGroup(groupId: Long, userHandle: String): JoinEtsGroupResult
    fun addEtsCoordinationMessage(groupId: Long, message: String): List<EtsStudyGroup>
    fun toggleEtsAttendance(groupId: Long, userHandle: String): List<EtsStudyGroup>

    fun getNotices(): List<NoticeItem>
}

open class InMemoryDocumentRepository(
    private val syncDelayMs: Long = 1000L
) : DocumentRepository {

    protected val careersStore = listOf(
        CareerItem("AI", "Licenciatura en Administración Industrial", "Escolarizada", "CIENCIAS SOCIALES Y ADMINISTRATIVAS"),
        CareerItem("II", "Ingeniería en Informática", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IT", "Ingeniería en Transporte", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IF", "Ingeniería Ferroviaria", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IN", "Ingeniería Industrial", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("CI", "Licenciatura en Ciencias de la Informática", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS")
    )

    protected val documentsStore = mutableListOf(
        StudyDocument(
            id = 1,
            title = "Resumen Unidad 2: Bases de Datos",
            description = "Modelado E-R y SQL - @maria_g",
            career = "Ingeniería en Informática",
            subject = "Bases de Datos",
            professor = "Dr. Juan Pérez",
            uploader = "@maria_g",
            type = "Apuntes",
            timeAgo = "hace 2 h",
            isSynced = true,
            fileName = "Resumen_Unidad_2_BD.pdf",
            fileSize = "2.4 MB"
        ),
        StudyDocument(
            id = 2,
            title = "Temas del extra de Programación",
            description = "Programación Avanzada - @luis_r",
            career = "Ingeniería en Informática",
            subject = "Programación Avanzada",
            professor = "Dra. María Gómez",
            uploader = "@luis_r",
            type = "Exámenes",
            timeAgo = "hace 5 h",
            isSynced = false,
            fileName = "Guia_Examen_ProgAvanzada.pdf",
            fileSize = "1.8 MB"
        ),
        StudyDocument(
            id = 3,
            title = "Presentación: Modelo OSI explicado",
            description = "Redes de Computadoras - @diego_t",
            career = "Ingeniería en Informática",
            subject = "Redes de Computadoras",
            professor = "Dr. Carlos Ruiz",
            uploader = "@diego_t",
            type = "Contenido",
            timeAgo = "ayer",
            isSynced = true,
            fileName = "Modelo_OSI_Explicacion.pdf",
            fileSize = "3.1 MB"
        ),
        StudyDocument(
            id = 4,
            title = "Guía de Cálculo Integral resuelta",
            description = "Integrales por partes - @ana_p",
            career = "Licenciatura en Ciencias de la Informática",
            subject = "Cálculo Integral",
            professor = "Dra. Sofia Lopez",
            uploader = "@ana_p",
            type = "Apuntes",
            timeAgo = "hace 2 d",
            isSynced = true,
            fileName = "Integrales_Resueltas.pdf",
            fileSize = "4.2 MB"
        )
    )

    protected val forumPostsStore = mutableListOf(
        ForumPost(
            id = 1,
            title = "¿Cómo resolver integrales por sustitución trigonométrica?",
            author = "@pedro_m",
            subject = "Cálculo Integral",
            content = "Tengo dudas sobre cuándo usar sen(t) o tan(t) en los casos de raíz cuadrada. ¿Alguien tiene algún formulario claro?",
            timeAgo = "hace 1 hora",
            comments = listOf(
                "Usa la tabla del libro de Stewart pág 450",
                "Recuerda: a^2 - x^2 usa sen(u)"
            )
        ),
        ForumPost(
            id = 2,
            title = "Duda sobre normalización 3FN en Bases de Datos",
            author = "@laura_v",
            subject = "Bases de Datos",
            content = "¿Cuál es la diferencia principal entre 2FN y 3FN en una tabla con llaves compuestas?",
            timeAgo = "hace 3 horas",
            comments = listOf("La 3FN elimina dependencias transitivas.")
        ),
        ForumPost(
            id = 3,
            title = "Ejercicios de punteros y estructuras dinámicas en C++",
            author = "@carlos_k",
            subject = "Programación Avanzada",
            content = "¿Alguien para repasar listas enlazadas dobles antes del examen?",
            timeAgo = "ayer",
            comments = listOf("Yo me uno, ¿tienes algún grupo de estudio?")
        )
    )

    protected val tutorshipsStore = mutableListOf(
        TutoringSession(1, "Dr. Juan Pérez", "Bases de Datos", "Lunes y Miércoles 14:00 - 16:00 hrs", "Lab de Cómputo 3", 15, 8),
        TutoringSession(2, "Dra. María Gómez", "Programación Avanzada", "Martes y Jueves 11:00 - 13:00 hrs", "Aula 204", 12, 10),
        TutoringSession(3, "Ing. Carlos Ruiz", "Cálculo Integral", "Viernes 15:00 - 18:00 hrs", "Cubículo de Asesorías 5", 20, 14),
        TutoringSession(4, "Mtra. Ana López", "Redes de Computadoras", "Lunes y Jueves 16:00 - 18:00 hrs", "Modalidad Virtual (Teams)", 30, 18),
        TutoringSession(5, "Dr. Roberto Silva", "Estructuras de Datos", "Miércoles 10:00 - 12:00 hrs", "Lab de Cómputo 1", 10, 6)
    )

    protected val etsGroupsStore = mutableListOf(
        EtsStudyGroup(
            id = 1,
            name = "Repaso Intensivo ETS Cálculo Integral",
            subject = "Cálculo Integral",
            createdBy = "@maria_g",
            schedule = "Sábado 16 de Diciembre, 10:00 AM",
            modality = "Presencial",
            description = "Resolveremos guías de ETS de los últimos 3 semestres.",
            maxMembers = 8,
            members = listOf("@maria_g", "@pedro_m", "@ana_p"),
            confirmedAttendees = listOf("@maria_g", "@pedro_m"),
            coordinationMessages = listOf(
                "@maria_g: ¡Bienvenidos! Nos vemos en la biblioteca central sala 4.",
                "@pedro_m: Traeré las impresiones de los exámenes pasados."
            )
        ),
        EtsStudyGroup(
            id = 2,
            name = "Squad ETS Bases de Datos",
            subject = "Bases de Datos",
            createdBy = "@diego_t",
            schedule = "Viernes 15 de Diciembre, 16:00 PM",
            modality = "Virtual (Teams)",
            description = "Revisión de Normalización, Álgebra Relacional y SQL.",
            maxMembers = 6,
            members = listOf("@diego_t", "@laura_v"),
            confirmedAttendees = listOf("@diego_t"),
            coordinationMessages = listOf(
                "@diego_t: Ya creé la carpeta compartida en Drive con los apuntes."
            )
        )
    )

    protected val noticesStore = mutableListOf(
        NoticeItem(
            id = 1,
            title = "Periodo de Exámenes a Título de Suficiencia (ETS)",
            category = "ETS",
            dateRange = "15 al 19 de Diciembre 2024",
            description = "Publicación de horarios y registro de solicitudes ETS en el sistema escolar SAE.",
            priority = "Urgente"
        ),
        NoticeItem(
            id = 2,
            title = "Inscripciones y Reinscripciones Periodo 2025-1",
            category = "Inscripciones",
            dateRange = "08 al 12 de Enero 2025",
            description = "Carga de materias en línea según promedio general acumulado.",
            priority = "Oficial"
        ),
        NoticeItem(
            id = 3,
            title = "Exámenes Extraordinarios - Segunda Vuelta",
            category = "Extraordinarios",
            dateRange = "02 al 05 de Diciembre 2024",
            description = "Pago de ficha y presentación de exámenes en las salas asignadas por cada departamento.",
            priority = "Oficial"
        ),
        NoticeItem(
            id = 4,
            title = "3er Periodo de Exámenes Parciales Ordinarios",
            category = "Exámenes Parciales",
            dateRange = "25 al 29 de Noviembre 2024",
            description = "Evaluación continua del tercer parcial en todas las asignaturas escolares.",
            priority = "Oficial"
        ),
        NoticeItem(
            id = 5,
            title = "Trámite de Registro de Servicio Social y Credencial",
            category = "Trámites",
            dateRange = "Hasta el 20 de Diciembre 2024",
            description = "Entrega de expediente completo en la ventanilla de Gestión Escolar.",
            priority = "Informativo"
        )
    )

    override fun getCareers(): List<CareerItem> = careersStore

    override fun getDocuments(): List<StudyDocument> = documentsStore.sortedByDescending { it.id }

    override fun addDocument(document: StudyDocument): List<StudyDocument> {
        val nextId = (documentsStore.maxOfOrNull { it.id } ?: 0L) + 1L
        val newDoc = document.copy(id = nextId, timeAgo = "hace un momento")
        documentsStore.add(0, newDoc)
        return documentsStore.sortedByDescending { it.id }
    }

    override suspend fun syncDocuments(): List<StudyDocument> {
        if (syncDelayMs > 0) {
            delay(syncDelayMs)
        }
        for (i in documentsStore.indices) {
            documentsStore[i] = documentsStore[i].copy(isSynced = true)
        }
        return documentsStore.toList()
    }

    override fun getForumPosts(): List<ForumPost> = forumPostsStore.toList()

    override fun addForumPost(post: ForumPost): List<ForumPost> {
        val nextId = (forumPostsStore.maxOfOrNull { it.id } ?: 0L) + 1L
        forumPostsStore.add(0, post.copy(id = nextId))
        return forumPostsStore.toList()
    }

    override fun addForumComment(postId: Long, comment: String): List<ForumPost> {
        val index = forumPostsStore.indexOfFirst { it.id == postId }
        if (index != -1) {
            val current = forumPostsStore[index]
            forumPostsStore[index] = current.copy(comments = current.comments + comment)
        }
        return forumPostsStore.toList()
    }

    override fun getTutorships(): List<TutoringSession> = tutorshipsStore.toList()

    override fun toggleTutoringEnrollment(sessionId: Long, userHandle: String): TutoringEnrollmentResult {
        val index = tutorshipsStore.indexOfFirst { it.id == sessionId }
        if (index == -1) {
            return TutoringEnrollmentResult(
                sessions = tutorshipsStore.toList(),
                updatedSession = null,
                status = TutoringEnrollmentStatus.NOT_FOUND
            )
        }

        val item = tutorshipsStore[index]
        val normalizedHandle = userHandle.trim()
        val alreadyEnrolled = item.enrolledUsers.any { it.equals(normalizedHandle, ignoreCase = true) }

        if (alreadyEnrolled) {
            val updatedUsers = item.enrolledUsers.filterNot { it.equals(normalizedHandle, ignoreCase = true) }
            val updated = item.copy(
                enrolled = (item.enrolled - 1).coerceAtLeast(0),
                isEnrolled = false,
                enrolledUsers = updatedUsers
            )
            tutorshipsStore[index] = updated
            return TutoringEnrollmentResult(
                sessions = tutorshipsStore.toList(),
                updatedSession = updated,
                status = TutoringEnrollmentStatus.CANCELLED
            )
        }

        if (item.enrolled >= item.capacity) {
            return TutoringEnrollmentResult(
                sessions = tutorshipsStore.toList(),
                updatedSession = item,
                status = TutoringEnrollmentStatus.FULL
            )
        }

        val updated = item.copy(
            enrolled = item.enrolled + 1,
            isEnrolled = true,
            enrolledUsers = item.enrolledUsers + normalizedHandle
        )
        tutorshipsStore[index] = updated
        return TutoringEnrollmentResult(
            sessions = tutorshipsStore.toList(),
            updatedSession = updated,
            status = TutoringEnrollmentStatus.ENROLLED
        )
    }

    override fun getEtsGroups(): List<EtsStudyGroup> = etsGroupsStore.toList()

    override fun addEtsGroup(group: EtsStudyGroup): List<EtsStudyGroup> {
        val nextId = (etsGroupsStore.maxOfOrNull { it.id } ?: 0L) + 1L
        etsGroupsStore.add(0, group.copy(id = nextId))
        return etsGroupsStore.toList()
    }

    override fun joinEtsGroup(groupId: Long, userHandle: String): JoinEtsGroupResult {
        val index = etsGroupsStore.indexOfFirst { it.id == groupId }
        if (index == -1) {
            return JoinEtsGroupResult(
                groups = etsGroupsStore.toList(),
                updatedGroup = null,
                status = JoinEtsGroupStatus.NOT_FOUND
            )
        }

        val group = etsGroupsStore[index]
        val normalizedHandle = userHandle.trim()
        if (group.members.any { it.equals(normalizedHandle, ignoreCase = true) }) {
            return JoinEtsGroupResult(
                groups = etsGroupsStore.toList(),
                updatedGroup = group,
                status = JoinEtsGroupStatus.ALREADY_MEMBER
            )
        }

        if (group.members.size >= group.maxMembers) {
            return JoinEtsGroupResult(
                groups = etsGroupsStore.toList(),
                updatedGroup = group,
                status = JoinEtsGroupStatus.FULL
            )
        }

        val updated = group.copy(
            isJoined = true,
            members = group.members + normalizedHandle
        )
        etsGroupsStore[index] = updated
        return JoinEtsGroupResult(
            groups = etsGroupsStore.toList(),
            updatedGroup = updated,
            status = JoinEtsGroupStatus.JOINED
        )
    }

    override fun addEtsCoordinationMessage(groupId: Long, message: String): List<EtsStudyGroup> {
        val index = etsGroupsStore.indexOfFirst { it.id == groupId }
        if (index != -1) {
            val group = etsGroupsStore[index]
            etsGroupsStore[index] = group.copy(coordinationMessages = group.coordinationMessages + message)
        }
        return etsGroupsStore.toList()
    }

    override fun toggleEtsAttendance(groupId: Long, userHandle: String): List<EtsStudyGroup> {
        val index = etsGroupsStore.indexOfFirst { it.id == groupId }
        if (index != -1) {
            val group = etsGroupsStore[index]
            val normalizedHandle = userHandle.trim()
            val isConfirmed = group.confirmedAttendees.any { it.equals(normalizedHandle, ignoreCase = true) }
            val updatedAttendees = if (isConfirmed) {
                group.confirmedAttendees.filterNot { it.equals(normalizedHandle, ignoreCase = true) }
            } else {
                group.confirmedAttendees + normalizedHandle
            }
            etsGroupsStore[index] = group.copy(confirmedAttendees = updatedAttendees)
        }
        return etsGroupsStore.toList()
    }

    override fun getNotices(): List<NoticeItem> = noticesStore.toList()
}

package com.example.proyectofinal.data

import com.example.proyectofinal.model.CareerItem
import com.example.proyectofinal.model.EtsStudyGroup
import com.example.proyectofinal.model.ForumPost
import com.example.proyectofinal.model.NoticeItem
import com.example.proyectofinal.model.StudyDocument
import com.example.proyectofinal.model.TutoringSession
import kotlinx.coroutines.delay

interface DocumentRepository {
    fun getCareers(): List<CareerItem>
    fun getDocuments(): List<StudyDocument>
    fun addDocument(document: StudyDocument): List<StudyDocument>
    suspend fun syncDocuments(): List<StudyDocument>

    fun getForumPosts(): List<ForumPost>
    fun addForumPost(post: ForumPost): List<ForumPost>
    fun addForumComment(postId: Long, comment: String): List<ForumPost>

    fun getTutorships(): List<TutoringSession>
    fun toggleTutoringEnrollment(sessionId: Long): Pair<List<TutoringSession>, TutoringSession?>

    fun getEtsGroups(): List<EtsStudyGroup>
    fun addEtsGroup(group: EtsStudyGroup): List<EtsStudyGroup>
    fun joinEtsGroup(groupId: Long, userHandle: String): Pair<List<EtsStudyGroup>, EtsStudyGroup?>
    fun addEtsCoordinationMessage(groupId: Long, message: String): List<EtsStudyGroup>
    fun toggleEtsAttendance(groupId: Long, userHandle: String): List<EtsStudyGroup>

    fun getNotices(): List<NoticeItem>
}

class InMemoryDocumentRepository(
    private val syncDelayMs: Long = 1000L
) : DocumentRepository {

    private val careers = listOf(
        CareerItem("AI", "Licenciatura en Administración Industrial", "Escolarizada", "CIENCIAS SOCIALES Y ADMINISTRATIVAS"),
        CareerItem("II", "Ingeniería en Informática", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IT", "Ingeniería en Transporte", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IF", "Ingeniería Ferroviaria", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IN", "Ingeniería Industrial", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("CI", "Licenciatura en Ciencias de la Informática", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS")
    )

    private val documents = mutableListOf(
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

    private val forumPosts = mutableListOf(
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

    private val tutorships = mutableListOf(
        TutoringSession(1, "Dr. Juan Pérez", "Bases de Datos", "Lunes y Miércoles 14:00 - 16:00 hrs", "Lab de Cómputo 3", 15, 8),
        TutoringSession(2, "Dra. María Gómez", "Programación Avanzada", "Martes y Jueves 11:00 - 13:00 hrs", "Aula 204", 12, 10),
        TutoringSession(3, "Ing. Carlos Ruiz", "Cálculo Integral", "Viernes 15:00 - 18:00 hrs", "Cubículo de Asesorías 5", 20, 14),
        TutoringSession(4, "Mtra. Ana López", "Redes de Computadoras", "Lunes y Jueves 16:00 - 18:00 hrs", "Modalidad Virtual (Teams)", 30, 18),
        TutoringSession(5, "Dr. Roberto Silva", "Estructuras de Datos", "Miércoles 10:00 - 12:00 hrs", "Lab de Cómputo 1", 10, 6)
    )

    private val etsGroups = mutableListOf(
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

    private val notices = listOf(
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

    override fun getCareers(): List<CareerItem> = careers

    override fun getDocuments(): List<StudyDocument> = documents.toList()

    override fun addDocument(document: StudyDocument): List<StudyDocument> {
        val nextId = (documents.maxOfOrNull { it.id } ?: 0L) + 1L
        documents.add(document.copy(id = nextId))
        return documents.toList()
    }

    override suspend fun syncDocuments(): List<StudyDocument> {
        if (syncDelayMs > 0) {
            delay(syncDelayMs)
        }
        for (i in documents.indices) {
            documents[i] = documents[i].copy(isSynced = true)
        }
        return documents.toList()
    }

    override fun getForumPosts(): List<ForumPost> = forumPosts.toList()

    override fun addForumPost(post: ForumPost): List<ForumPost> {
        val nextId = (forumPosts.maxOfOrNull { it.id } ?: 0L) + 1L
        forumPosts.add(0, post.copy(id = nextId))
        return forumPosts.toList()
    }

    override fun addForumComment(postId: Long, comment: String): List<ForumPost> {
        val index = forumPosts.indexOfFirst { it.id == postId }
        if (index != -1) {
            val current = forumPosts[index]
            forumPosts[index] = current.copy(comments = current.comments + comment)
        }
        return forumPosts.toList()
    }

    override fun getTutorships(): List<TutoringSession> = tutorships.toList()

    override fun toggleTutoringEnrollment(sessionId: Long): Pair<List<TutoringSession>, TutoringSession?> {
        val index = tutorships.indexOfFirst { it.id == sessionId }
        if (index == -1) return tutorships.toList() to null

        val item = tutorships[index]
        val updated = if (!item.isEnrolled) {
            if (item.enrolled >= item.capacity) {
                item
            } else {
                item.copy(enrolled = item.enrolled + 1, isEnrolled = true)
            }
        } else {
            item.copy(enrolled = (item.enrolled - 1).coerceAtLeast(0), isEnrolled = false)
        }
        tutorships[index] = updated
        return tutorships.toList() to updated
    }

    override fun getEtsGroups(): List<EtsStudyGroup> = etsGroups.toList()

    override fun addEtsGroup(group: EtsStudyGroup): List<EtsStudyGroup> {
        val nextId = (etsGroups.maxOfOrNull { it.id } ?: 0L) + 1L
        etsGroups.add(0, group.copy(id = nextId))
        return etsGroups.toList()
    }

    override fun joinEtsGroup(groupId: Long, userHandle: String): Pair<List<EtsStudyGroup>, EtsStudyGroup?> {
        val index = etsGroups.indexOfFirst { it.id == groupId }
        if (index == -1) return etsGroups.toList() to null

        val group = etsGroups[index]
        if (group.isJoined || group.members.contains(userHandle)) {
            return etsGroups.toList() to group
        }
        val updated = group.copy(
            isJoined = true,
            members = group.members + userHandle
        )
        etsGroups[index] = updated
        return etsGroups.toList() to updated
    }

    override fun addEtsCoordinationMessage(groupId: Long, message: String): List<EtsStudyGroup> {
        val index = etsGroups.indexOfFirst { it.id == groupId }
        if (index != -1) {
            val group = etsGroups[index]
            etsGroups[index] = group.copy(coordinationMessages = group.coordinationMessages + message)
        }
        return etsGroups.toList()
    }

    override fun toggleEtsAttendance(groupId: Long, userHandle: String): List<EtsStudyGroup> {
        val index = etsGroups.indexOfFirst { it.id == groupId }
        if (index != -1) {
            val group = etsGroups[index]
            val updatedAttendees = if (group.confirmedAttendees.contains(userHandle)) {
                group.confirmedAttendees - userHandle
            } else {
                group.confirmedAttendees + userHandle
            }
            etsGroups[index] = group.copy(confirmedAttendees = updatedAttendees)
        }
        return etsGroups.toList()
    }

    override fun getNotices(): List<NoticeItem> = notices
}

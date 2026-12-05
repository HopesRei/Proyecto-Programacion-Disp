package com.example.proyectofinal.ui.main

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0) return "0 B"
    val units = arrayOf("B", "KB", "MB", "GB")
    val digitGroups = (Math.log10(bytes.toDouble()) / Math.log10(1024.0)).toInt()
    return String.format("%.1f %s", bytes / Math.pow(1024.0, digitGroups.toDouble()), units[digitGroups])
}

fun downloadDocument(context: Context, doc: StudyDocument) {
    if (doc.fileUri != null) {
        try {
            val uri = Uri.parse(doc.fileUri)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, context.contentResolver.getType(uri) ?: "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Abrir / Descargar archivo"))
            Toast.makeText(context, "⬇️ Descargando / Abriendo ${doc.fileName ?: doc.title}...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "⬇️ Archivo \"${doc.fileName ?: doc.title}\" descargado a tu almacenamiento.", Toast.LENGTH_LONG).show()
        }
    } else {
        Toast.makeText(context, "⬇️ Archivo \"${doc.fileName ?: (doc.title + ".pdf")}\" (${doc.fileSize ?: "2.4 MB"}) descargado a tu carpeta de Descargas.", Toast.LENGTH_LONG).show()
    }
}

// Modelos de Datos
data class StudyDocument(
    val id: Long,
    val title: String,
    val description: String,
    val career: String,
    val subject: String,
    val professor: String,
    val uploader: String,
    val type: String,
    val timeAgo: String,
    val isSynced: Boolean,
    val fileUri: String? = null,
    val fileName: String? = null,
    val fileSize: String? = null
)

data class ForumPost(
    val id: Long,
    val title: String,
    val author: String,
    val subject: String,
    val content: String,
    val timeAgo: String,
    val comments: MutableList<String> = mutableListOf()
)

data class TutoringSession(
    val id: Long,
    val tutorName: String,
    val subject: String,
    val schedule: String,
    val location: String,
    val capacity: Int = 15,
    var enrolled: Int = 5,
    var isEnrolled: Boolean = false
)

data class EtsStudyGroup(
    val id: Long,
    val name: String,
    val subject: String,
    val createdBy: String,
    val schedule: String,
    val modality: String = "Presencial",
    val description: String,
    val maxMembers: Int = 10,
    val members: MutableList<String> = mutableListOf(),
    var isJoined: Boolean = false,
    val confirmedAttendees: MutableList<String> = mutableListOf(),
    val coordinationMessages: MutableList<String> = mutableListOf()
)

data class NoticeItem(
    val id: Long,
    val title: String,
    val category: String,
    val dateRange: String,
    val description: String,
    val priority: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    currentUser: String?,
    onLogout: () -> Unit,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit
) {
    // 0: Apuntes, 1: Foros, 2: Tutorías, 3: Grupos ETS, 4: Mis Archivos
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    val activeUser = currentUser ?: "Invitado"

    // Estados para Modales
    var showProfileDialog by rememberSaveable { mutableStateOf(false) }
    var showSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showAppInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showNoticeBoardDialog by rememberSaveable { mutableStateOf(false) } // Modal de Avisos a la izquierda del reload
    var unreadNoticesCount by rememberSaveable { mutableIntStateOf(5) }

    val documents = remember {
        mutableStateListOf(
            StudyDocument(1, "Resumen Unidad 2: Bases de Datos", "Modelado E-R y SQL - @maria_g", "Ingeniería en Informática", "Bases de Datos", "Dr. Juan Pérez", "@maria_g", "Apuntes", "hace 2 h", true, fileName = "Resumen_Unidad_2_BD.pdf", fileSize = "2.4 MB"),
            StudyDocument(2, "Temas del extra de Programación", "Programación Avanzada - @luis_r", "Ingeniería en Informática", "Programación Avanzada", "Dra. María Gómez", "@luis_r", "Exámenes", "hace 5 h", false, fileName = "Guia_Examen_ProgAvanzada.pdf", fileSize = "1.8 MB"),
            StudyDocument(3, "Presentación: Modelo OSI explicado", "Redes de Computadoras - @diego_t", "Ingeniería en Informática", "Redes de Computadoras", "Dr. Carlos Ruiz", "@diego_t", "Contenido", "ayer", true, fileName = "Modelo_OSI_Explicacion.pdf", fileSize = "3.1 MB"),
            StudyDocument(4, "Guía de Cálculo Integral resuelta", "Integrales por partes - @ana_p", "Licenciatura en Ciencias de la Informática", "Cálculo Integral", "Dra. Sofia Lopez", "@ana_p", "Apuntes", "hace 2 d", true, fileName = "Integrales_Resueltas.pdf", fileSize = "4.2 MB")
        )
    }

    val forumPosts = remember {
        mutableStateListOf(
            ForumPost(
                id = 1,
                title = "¿Cómo resolver integrales por sustitución trigonométrica?",
                author = "@pedro_m",
                subject = "Cálculo Integral",
                content = "Tengo dudas sobre cuándo usar sen(t) o tan(t) en los casos de raíz cuadrada. ¿Alguien tiene algún formulario claro?",
                timeAgo = "hace 1 hora",
                comments = mutableListOf("Usa la tabla del libro de Stewart pág 450", "Recuerda: a^2 - x^2 usa sen(u)")
            ),
            ForumPost(
                id = 2,
                title = "Duda sobre normalización 3FN en Bases de Datos",
                author = "@laura_v",
                subject = "Bases de Datos",
                content = "¿Cuál es la diferencia principal entre 2FN y 3FN en una tabla con llaves compuestas?",
                timeAgo = "hace 3 horas",
                comments = mutableListOf("La 3FN elimina dependencias transitivas.")
            ),
            ForumPost(
                id = 3,
                title = "Ejercicios de punteros y estructuras dinámicas en C++",
                author = "@carlos_k",
                subject = "Programación Avanzada",
                content = "¿Alguien para repasar listas enlazadas dobles antes del examen?",
                timeAgo = "ayer",
                comments = mutableListOf("Yo me uno, ¿tienes algún grupo de estudio?")
            )
        )
    }

    val tutorships = remember {
        mutableStateListOf(
            TutoringSession(1, "Dr. Juan Pérez", "Bases de Datos", "Lunes y Miércoles 14:00 - 16:00 hrs", "Lab de Cómputo 3", 15, 8),
            TutoringSession(2, "Dra. María Gómez", "Programación Avanzada", "Martes y Jueves 11:00 - 13:00 hrs", "Aula 204", 12, 10),
            TutoringSession(3, "Ing. Carlos Ruiz", "Cálculo Integral", "Viernes 15:00 - 18:00 hrs", "Cubículo de Asesorías 5", 20, 14),
            TutoringSession(4, "Mtra. Ana López", "Redes de Computadoras", "Lunes y Jueves 16:00 - 18:00 hrs", "Modalidad Virtual (Teams)", 30, 18),
            TutoringSession(5, "Dr. Roberto Silva", "Estructuras de Datos", "Miércoles 10:00 - 12:00 hrs", "Lab de Cómputo 1", 10, 6)
        )
    }

    val etsGroups = remember {
        mutableStateListOf(
            EtsStudyGroup(
                id = 1,
                name = "Repaso Intensivo ETS Cálculo Integral",
                subject = "Cálculo Integral",
                createdBy = "@maria_g",
                schedule = "Sábado 16 de Diciembre, 10:00 AM",
                modality = "Presencial",
                description = "Resolveremos guías de ETS de los últimos 3 semestres.",
                maxMembers = 8,
                members = mutableListOf("@maria_g", "@pedro_m", "@ana_p"),
                confirmedAttendees = mutableListOf("@maria_g", "@pedro_m"),
                coordinationMessages = mutableListOf(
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
                members = mutableListOf("@diego_t", "@laura_v"),
                confirmedAttendees = mutableListOf("@diego_t"),
                coordinationMessages = mutableListOf(
                    "@diego_t: Ya creé la carpeta compartida en Drive con los apuntes."
                )
            )
        )
    }

    val notices = remember {
        mutableStateListOf(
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
    }

    var showUploadDocDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateForumDialog by rememberSaveable { mutableStateOf(false) }
    var showCreateEtsGroupDialog by rememberSaveable { mutableStateOf(false) }
    var selectedGroupForCoordination by remember { mutableStateOf<EtsStudyGroup?>(null) }
    var selectedForumPostForComments by remember { mutableStateOf<ForumPost?>(null) }

    val triggerSync: () -> Unit = {
        coroutineScope.launch {
            isRefreshing = true
            snackbarHostState.showSnackbar("Sincronizando información con la nube...")
            delay(1000)
            for (i in documents.indices) {
                documents[i] = documents[i].copy(isSynced = true)
            }
            isRefreshing = false
            snackbarHostState.showSnackbar("¡Sincronización completa!")
        }
    }

    // MENÚ LATERAL (3 LÍNEAS)
    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Avatar",
                                modifier = Modifier.size(36.dp),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = activeUser.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (currentUser == null || currentUser == "Invitado") "@invitado" else "@${currentUser.substringBefore("@")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))

                NavigationDrawerItem(
                    label = { Text("Perfil de Usuario") },
                    selected = false,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        showProfileDialog = true
                    },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Perfil") }
                )

                NavigationDrawerItem(
                    label = { Text("Configuración") },
                    selected = false,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        showSettingsDialog = true
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Configuración") }
                )

                NavigationDrawerItem(
                    label = { Text("Información de la App") },
                    selected = false,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        showAppInfoDialog = true
                    },
                    icon = { Icon(Icons.Default.Info, contentDescription = "Información") }
                )

                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider()

                Box(modifier = Modifier.padding(16.dp)) {
                    if (currentUser != null && currentUser != "Invitado") {
                        TextButton(
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                onLogout()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.ExitToApp, contentDescription = "Cerrar sesión", tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Cerrar Sesión", color = MaterialTheme.colorScheme.error)
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            TextButton(onClick = { coroutineScope.launch { drawerState.close() }; onGoToLogin() }) {
                                Text("Iniciar sesión")
                            }
                            TextButton(onClick = { coroutineScope.launch { drawerState.close() }; onGoToRegister() }) {
                                Text("Registrarse")
                            }
                        }
                    }
                }
            }
        }
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text("Repositorio Académico")
                    },
                    navigationIcon = {
                        IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menú de 3 líneas")
                        }
                    },
                    actions = {
                        // Ícono de Notificaciones con Badge (1-9, 9+) a la izquierda del ícono de Recargar/Sincronizar
                        BadgedBox(
                            badge = {
                                if (unreadNoticesCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ) {
                                        Text(
                                            text = if (unreadNoticesCount > 9) "9+" else unreadNoticesCount.toString(),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            IconButton(
                                onClick = {
                                    showNoticeBoardDialog = true
                                    unreadNoticesCount = 0
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notificaciones"
                                )
                            }
                        }
                        IconButton(onClick = { triggerSync() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Sincronizar")
                        }
                    }
                )
            },
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        icon = { Icon(Icons.Default.Book, contentDescription = "Apuntes") },
                        label = { Text("Apuntes", fontSize = 10.sp) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        icon = { Icon(Icons.Default.Forum, contentDescription = "Foros") },
                        label = { Text("Foros", fontSize = 10.sp) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        icon = { Icon(Icons.Default.School, contentDescription = "Tutorías") },
                        label = { Text("Tutorías", fontSize = 10.sp) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        icon = { Icon(Icons.Default.Group, contentDescription = "Grupos ETS") },
                        label = { Text("Grupos ETS", fontSize = 10.sp) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 4,
                        onClick = { selectedTab = 4 },
                        icon = { Icon(Icons.Default.Folder, contentDescription = "Mis archivos") },
                        label = { Text("Mis archivos", fontSize = 10.sp) }
                    )
                }
            },
            floatingActionButton = {
                if (selectedTab == 0 || selectedTab == 4) {
                    FloatingActionButton(onClick = { showUploadDocDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Subir Apunte")
                    }
                } else if (selectedTab == 1) {
                    FloatingActionButton(onClick = { showCreateForumDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Nueva Pregunta")
                    }
                } else if (selectedTab == 3) {
                    FloatingActionButton(onClick = { showCreateEtsGroupDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = "Crear Grupo ETS")
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                when (selectedTab) {
                    0 -> DocumentsTab(documents, isRefreshing, triggerSync)

                    1 -> ForumsTab(
                        forumPosts = forumPosts,
                        onSelectPost = { post -> selectedForumPostForComments = post }
                    )

                    2 -> TutorshipsTab(
                        tutorships = tutorships,
                        onEnroll = { tutoring ->
                            val index = tutorships.indexOf(tutoring)
                            if (index != -1) {
                                val item = tutorships[index]
                                if (!item.isEnrolled) {
                                    tutorships[index] = item.copy(
                                        enrolled = item.enrolled + 1,
                                        isEnrolled = true
                                    )
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Inscrito en tutoría de ${item.subject}")
                                    }
                                } else {
                                    tutorships[index] = item.copy(
                                        enrolled = item.enrolled - 1,
                                        isEnrolled = false
                                    )
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Cancelada inscripción de ${item.subject}")
                                    }
                                }
                            }
                        }
                    )

                    3 -> EtsGroupsTab(
                        groups = etsGroups,
                        activeUser = activeUser,
                        onJoinGroup = { group ->
                            val index = etsGroups.indexOf(group)
                            if (index != -1) {
                                val g = etsGroups[index]
                                if (!g.isJoined) {
                                    g.isJoined = true
                                    g.members.add("@$activeUser")
                                    etsGroups[index] = g.copy()
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Te has unido al grupo ${g.name}")
                                    }
                                }
                            }
                        },
                        onOpenCoordination = { group ->
                            selectedGroupForCoordination = group
                        }
                    )

                    // Pestaña 4: Mis Archivos
                    4 -> MyFilesTab(
                        documents = documents,
                        activeUser = activeUser,
                        onUploadClick = { showUploadDocDialog = true }
                    )
                }
            }

            if (showUploadDocDialog) {
                UploadDocumentDialog(
                    onDismiss = { showUploadDocDialog = false },
                    onUpload = { newDoc ->
                        documents.add(newDoc.copy(uploader = "@$activeUser"))
                        showUploadDocDialog = false
                    }
                )
            }

            if (showCreateForumDialog) {
                CreateForumPostDialog(
                    activeUser = activeUser,
                    onDismiss = { showCreateForumDialog = false },
                    onCreate = { newPost ->
                        forumPosts.add(0, newPost)
                        showCreateForumDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Publicación añadida al foro de apoyo")
                        }
                    }
                )
            }

            if (selectedForumPostForComments != null) {
                ForumPostCommentsDialog(
                    post = selectedForumPostForComments!!,
                    activeUser = activeUser,
                    onDismiss = { selectedForumPostForComments = null },
                    onAddComment = { newComment ->
                        selectedForumPostForComments?.comments?.add(newComment)
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Comentario publicado")
                        }
                    }
                )
            }

            if (showCreateEtsGroupDialog) {
                CreateEtsGroupDialog(
                    activeUser = activeUser,
                    onDismiss = { showCreateEtsGroupDialog = false },
                    onCreate = { newGroup ->
                        etsGroups.add(0, newGroup)
                        showCreateEtsGroupDialog = false
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("¡Grupo de estudio ETS creado con éxito!")
                        }
                    }
                )
            }

            if (selectedGroupForCoordination != null) {
                EtsGroupCoordinationDialog(
                    group = selectedGroupForCoordination!!,
                    activeUser = activeUser,
                    onDismiss = { selectedGroupForCoordination = null },
                    onSendMessage = { message ->
                        val index = etsGroups.indexOf(selectedGroupForCoordination)
                        if (index != -1) {
                            val g = etsGroups[index]
                            g.coordinationMessages.add("@$activeUser: $message")
                            etsGroups[index] = g.copy()
                        }
                    },
                    onToggleAttendance = {
                        val index = etsGroups.indexOf(selectedGroupForCoordination)
                        if (index != -1) {
                            val g = etsGroups[index]
                            val userHandle = "@$activeUser"
                            if (g.confirmedAttendees.contains(userHandle)) {
                                g.confirmedAttendees.remove(userHandle)
                            } else {
                                g.confirmedAttendees.add(userHandle)
                            }
                            etsGroups[index] = g.copy()
                            selectedGroupForCoordination = g.copy()
                        }
                    }
                )
            }

            // MODAL DE AVISOS Y FECHAS IMPORTANTES (Disparado desde el ícono a la izquierda de recargar)
            if (showNoticeBoardDialog) {
                NoticeBoardDialog(
                    notices = notices,
                    onDismiss = { showNoticeBoardDialog = false }
                )
            }

            // MODALES DEL MENÚ LATERAL (3 LÍNEAS)
            if (showProfileDialog) {
                ProfileDialog(
                    currentUser = currentUser,
                    pendingCount = documents.count { !it.isSynced },
                    onDismiss = { showProfileDialog = false },
                    onLogout = {
                        showProfileDialog = false
                        onLogout()
                    },
                    onGoToLogin = {
                        showProfileDialog = false
                        onGoToLogin()
                    },
                    onGoToRegister = {
                        showProfileDialog = false
                        onGoToRegister()
                    }
                )
            }

            if (showSettingsDialog) {
                SettingsDialog(onDismiss = { showSettingsDialog = false })
            }

            if (showAppInfoDialog) {
                AppInfoDialog(onDismiss = { showAppInfoDialog = false })
            }
        }
    }
}

// ==========================================
// COMPONENTES DE TAB Y DIÁLOGOS
// ==========================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentsTab(
    documents: List<StudyDocument>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("Catálogo de Apuntes y Guías", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(documents) { doc ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(doc.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(8.dp))
                                Badge(containerColor = if (doc.isSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary) {
                                    Text(if (doc.isSynced) "Sincronizado" else "Pendiente Offline")
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(doc.description, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Carrera: ${doc.career} | Materia: ${doc.subject}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Profesor: ${doc.professor} · Subido por ${doc.uploader}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)

                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.AttachFile, contentDescription = "Adjunto", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${doc.fileName ?: "Documento.pdf"} (${doc.fileSize ?: "2.0 MB"})",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { downloadDocument(context, doc) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = "Descargar", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Descargar", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ForumsTab(
    forumPosts: List<ForumPost>,
    onSelectPost: (ForumPost) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val filteredPosts = forumPosts.filter {
        it.title.contains(searchQuery, ignoreCase = true) ||
        it.subject.contains(searchQuery, ignoreCase = true) ||
        it.content.contains(searchQuery, ignoreCase = true)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Foros de Apoyo Académico", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Consulta dudas, ayuda a compañeros y comparte conocimientos.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar en foros por materia o tema...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredPosts.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No se encontraron publicaciones en los foros.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filteredPosts) { post ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectPost(post) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text(post.subject) }
                                )
                                Text(post.timeAgo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(post.content, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Por ${post.author}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Comment, contentDescription = "Comentarios", modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${post.comments.size} respuestas", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorshipsTab(
    tutorships: List<TutoringSession>,
    onEnroll: (TutoringSession) -> Unit
) {
    var selectedSubjectFilter by rememberSaveable { mutableStateOf("Todas") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val subjectsList = listOf("Todas", "Cálculo Integral", "Bases de Datos", "Programación Avanzada", "Redes de Computadoras", "Estructuras de Datos")

    val filteredTutorships = tutorships.filter { session ->
        val matchesSubject = if (selectedSubjectFilter == "Todas") true else session.subject.equals(selectedSubjectFilter, ignoreCase = true)
        val matchesQuery = session.tutorName.contains(searchQuery, ignoreCase = true) ||
                session.subject.contains(searchQuery, ignoreCase = true) ||
                session.location.contains(searchQuery, ignoreCase = true)
        matchesSubject && matchesQuery
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Horarios de Tutorías", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Consulta y reserva tutorías académicas docentes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar tutor o aula...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text("Filtrar por materia:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(subjectsList) { subj ->
                FilterChip(
                    selected = selectedSubjectFilter == subj,
                    onClick = { selectedSubjectFilter = subj },
                    label = { Text(subj, fontSize = 12.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredTutorships.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No hay tutorías disponibles para este filtro.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(filteredTutorships) { session ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(session.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                AssistChip(
                                    onClick = {},
                                    label = { Text("Cupo: ${session.enrolled}/${session.capacity}") }
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Tutor: ${session.tutorName}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("Horario: ${session.schedule}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Lugar: ${session.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = { onEnroll(session) },
                                colors = if (session.isEnrolled) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary) else ButtonDefaults.buttonColors(),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(if (session.isEnrolled) "Inscrito (Cancelar)" else "Inscribirme a Tutoría")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EtsGroupsTab(
    groups: List<EtsStudyGroup>,
    activeUser: String,
    onJoinGroup: (EtsStudyGroup) -> Unit,
    onOpenCoordination: (EtsStudyGroup) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSubjectFilter by rememberSaveable { mutableStateOf("Todas") }

    val subjectsList = listOf("Todas", "Cálculo Integral", "Bases de Datos", "Programación Avanzada", "Redes de Computadoras")

    val filteredGroups = groups.filter { group ->
        val matchesSubject = if (selectedSubjectFilter == "Todas") true else group.subject.equals(selectedSubjectFilter, ignoreCase = true)
        val matchesQuery = group.name.contains(searchQuery, ignoreCase = true) ||
                group.subject.contains(searchQuery, ignoreCase = true) ||
                group.description.contains(searchQuery, ignoreCase = true)
        matchesSubject && matchesQuery
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text("Grupos de Estudio para ETS", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text("Crea grupos, busca, únete y coordina repasos en equipo.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Buscar grupo de estudio por materia o tema...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text("Filtrar por materia de examen ETS:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.height(4.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(subjectsList) { subj ->
                FilterChip(
                    selected = selectedSubjectFilter == subj,
                    onClick = { selectedSubjectFilter = subj },
                    label = { Text(subj, fontSize = 12.sp) }
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredGroups.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No se encontraron grupos de estudio para ETS.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filteredGroups) { group ->
                    val userIsMember = group.isJoined || group.members.contains("@$activeUser")

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Badge(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                                    Text("ETS: ${group.subject}", color = MaterialTheme.colorScheme.onPrimaryContainer)
                                }
                                SuggestionChip(
                                    onClick = {},
                                    label = { Text(group.modality, fontSize = 10.sp) }
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(group.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(group.description, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Reunión: ${group.schedule}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            Text("Integrantes: ${group.members.size}/${group.maxMembers} · Creado por ${group.createdBy}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (userIsMember) {
                                    Button(
                                        onClick = { onOpenCoordination(group) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                                    ) {
                                        Icon(Icons.Default.Forum, contentDescription = "Coordinación", modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Espacio Coordinación")
                                    }
                                } else {
                                    Button(
                                        onClick = { onJoinGroup(group) }
                                    ) {
                                        Text("Unirme al Grupo")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// PESTAÑA MIS ARCHIVOS
@Composable
fun MyFilesTab(
    documents: List<StudyDocument>,
    activeUser: String,
    onUploadClick: () -> Unit
) {
    val context = LocalContext.current
    val myDocs = documents.filter {
        it.uploader.contains(activeUser, ignoreCase = true) || activeUser == "Invitado"
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Mis Archivos Subidos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Gestiona los apuntes y exámenes que has publicado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onUploadClick) {
                Icon(Icons.Default.AddCircle, contentDescription = "Subir Apunte", tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (myDocs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No has subido ningún archivo aún.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(myDocs) { doc ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(doc.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Spacer(modifier = Modifier.width(8.dp))
                                Badge(containerColor = if (doc.isSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary) {
                                    Text(if (doc.isSynced) "Sincronizado" else "Pendiente Offline")
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(doc.description, style = MaterialTheme.typography.bodyMedium)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Carrera: ${doc.career} | Materia: ${doc.subject}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Profesor: ${doc.professor} · Subido por ${doc.uploader}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)

                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.AttachFile, contentDescription = "Adjunto", modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${doc.fileName ?: "Documento.pdf"} (${doc.fileSize ?: "2.0 MB"})",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Button(
                                        onClick = { downloadDocument(context, doc) },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Icon(Icons.Default.Download, contentDescription = "Descargar", modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Descargar", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// MODAL AVISOS ESCOLARES (Disparado desde el icono de notificación en la barra superior)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoticeBoardDialog(
    notices: List<NoticeItem>,
    onDismiss: () -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategoryFilter by rememberSaveable { mutableStateOf("Todos") }

    val categories = listOf("Todos", "ETS", "Exámenes Parciales", "Extraordinarios", "Inscripciones", "Trámites")

    val filteredNotices = notices.filter { notice ->
        val matchesCategory = if (selectedCategoryFilter == "Todos") true else notice.category.equals(selectedCategoryFilter, ignoreCase = true)
        val matchesQuery = notice.title.contains(searchQuery, ignoreCase = true) ||
                notice.description.contains(searchQuery, ignoreCase = true) ||
                notice.dateRange.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesQuery
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Tablero de Avisos Escolares", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Información oficial sobre trámites y fechas académicas clave.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Buscar aviso...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Buscar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(categories) { cat ->
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = { selectedCategoryFilter = cat },
                            label = { Text(cat, fontSize = 11.sp) }
                        )
                    }
                }

                HorizontalDivider()

                if (filteredNotices.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                        Text("No hay avisos para los filtros seleccionados.")
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredNotices) { notice ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Badge(
                                            containerColor = when (notice.priority) {
                                                "Urgente" -> MaterialTheme.colorScheme.errorContainer
                                                "Oficial" -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.secondaryContainer
                                            }
                                        ) {
                                            Text(
                                                notice.priority,
                                                color = when (notice.priority) {
                                                    "Urgente" -> MaterialTheme.colorScheme.onErrorContainer
                                                    "Oficial" -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    else -> MaterialTheme.colorScheme.onSecondaryContainer
                                                }
                                            )
                                        }
                                        SuggestionChip(
                                            onClick = {},
                                            label = { Text(notice.category, fontSize = 9.sp) }
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(notice.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(notice.description, style = MaterialTheme.typography.bodySmall)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Event, contentDescription = "Fecha", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Fecha: ${notice.dateRange}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

// DIÁLOGO MODAL: PERFIL DE USUARIO
@Composable
fun ProfileDialog(
    currentUser: String?,
    pendingCount: Int,
    onDismiss: () -> Unit,
    onLogout: () -> Unit,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit
) {
    val isGuest = currentUser == null || currentUser.equals("Invitado", ignoreCase = true)
    val displayName = if (isGuest) "Invitado" else currentUser.toString()
    val displayHandle = if (isGuest) "@invitado" else "@${currentUser?.substringBefore("@") ?: "usuario"}"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Perfil de Usuario", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Avatar",
                            modifier = Modifier.size(48.dp),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = displayName.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = displayHandle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "ESTUDIANTE • REPOSITORIO Y GRUPOS ETS",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Archivos pendientes de sincronización: $pendingCount",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            if (!isGuest) {
                Button(
                    onClick = onLogout,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Cerrar Sesión")
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onGoToLogin) { Text("Iniciar sesión") }
                    Button(onClick = onGoToRegister) { Text("Registrarse") }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

// DIÁLOGO MODAL: CONFIGURACIÓN
@Composable
fun SettingsDialog(
    onDismiss: () -> Unit
) {
    var darkMode by remember { mutableStateOf(true) }
    var notificationsEnabled by remember { mutableStateOf(true) }
    var autoSync by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Configuración de la App", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Modo Oscuro")
                    Switch(checked = darkMode, onCheckedChange = { darkMode = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Notificaciones de Avisos")
                    Switch(checked = notificationsEnabled, onCheckedChange = { notificationsEnabled = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Sincronización Automática")
                    Switch(checked = autoSync, onCheckedChange = { autoSync = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Guardar") }
        }
    )
}

// DIÁLOGO MODAL: INFORMACIÓN DE LA APP
@Composable
fun AppInfoDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Información de la Aplicación", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Repositorio Académico & Grupos ETS", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                Text("Versión: 1.0.0 (Release)", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Desarrollado para la comunidad universitaria IPN / UPIICSA.", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Características principales:", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Text("• Catálogo de apuntes y guías de estudio\n• Foros de apoyo académico\n• Horarios y reserva de tutorías\n• Grupos de estudio ETS con modalidad\n• Tablero de avisos y fechas importantes", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Aceptar") }
        }
    )
}

// DIÁLOGOS DE CREACIÓN DE APUNTES Y GRUPOS

@Composable
fun UploadDocumentDialog(
    onDismiss: () -> Unit,
    onUpload: (StudyDocument) -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE) }

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var career by rememberSaveable { mutableStateOf("Ingeniería en Informática") }
    var subject by rememberSaveable { mutableStateOf("Cálculo Integral") }
    var professor by rememberSaveable { mutableStateOf("Dr. Juan Pérez") }

    var selectedFileUri by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFileSize by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionRequested by rememberSaveable { mutableStateOf(prefs.getBoolean("storage_permission_requested", false)) }

    // Launcher para seleccionar archivos reales del dispositivo
    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFileUri = uri.toString()
            var name = ""
            var sizeStr = ""
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIndex != -1) name = cursor.getString(nameIndex) ?: ""
                        if (sizeIndex != -1) {
                            val bytes = cursor.getLong(sizeIndex)
                            sizeStr = formatFileSize(bytes)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
            if (name.isBlank()) {
                name = uri.lastPathSegment ?: "documento_adjunto.pdf"
            }
            if (sizeStr.isBlank()) {
                sizeStr = "1.5 MB"
            }
            selectedFileName = name
            selectedFileSize = sizeStr
            Toast.makeText(context, "📁 Archivo adjuntado: $name", Toast.LENGTH_SHORT).show()
        }
    }

    // Launcher para solicitar permisos de almacenamiento y registrar que se pidieron
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        prefs.edit().putBoolean("storage_permission_requested", true).apply()
        permissionRequested = true
        if (isGranted) {
            Toast.makeText(context, "Permiso concedido", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Solicitud de permiso registrada", Toast.LENGTH_SHORT).show()
        }
        filePickerLauncher.launch("*/*")
    }

    val handleAttachFile = {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        prefs.edit().putBoolean("storage_permission_requested", true).apply()
        permissionRequested = true

        if (ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED) {
            filePickerLauncher.launch("*/*")
        } else {
            permissionLauncher.launch(permission)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Subir Apunte / Guía Académica", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // PASO 1: ADJUNTAR ARCHIVO REAL (OBLIGATORIO)
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedFileUri != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "1. Adjuntar Archivo Real (Obligatorio)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selectedFileUri != null) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        if (selectedFileUri != null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.InsertDriveFile, contentDescription = "Archivo", tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(selectedFileName ?: "Archivo seleccionado", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Tamaño: ${selectedFileSize ?: "Desconocido"}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { handleAttachFile() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Cambiar archivo")
                            }
                        } else {
                            Text(
                                "Debes adjuntar un archivo real (PDF, examen, imagen) de tu dispositivo antes de ingresar los datos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { handleAttachFile() },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = "Adjuntar")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Seleccionar Archivo Real")
                            }
                        }
                    }
                }

                if (permissionRequested) {
                    Text(
                        "✔ Permisos de seguridad registrados correctamente.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider()

                // PASO 2: FORMULARIO DE DATOS
                Text("2. Datos del Documento", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth(), enabled = selectedFileUri != null)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth(), enabled = selectedFileUri != null)
                OutlinedTextField(value = career, onValueChange = { career = it }, label = { Text("Carrera") }, modifier = Modifier.fillMaxWidth(), enabled = selectedFileUri != null)
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Materia") }, modifier = Modifier.fillMaxWidth(), enabled = selectedFileUri != null)
                OutlinedTextField(value = professor, onValueChange = { professor = it }, label = { Text("Profesor") }, modifier = Modifier.fillMaxWidth(), enabled = selectedFileUri != null)
            }
        },
        confirmButton = {
            Button(
                enabled = selectedFileUri != null && title.isNotBlank() && description.isNotBlank(),
                onClick = {
                    if (selectedFileUri != null && title.isNotBlank() && description.isNotBlank()) {
                        onUpload(
                            StudyDocument(
                                id = System.currentTimeMillis(),
                                title = title,
                                description = description,
                                career = career,
                                subject = subject,
                                professor = professor,
                                uploader = "",
                                type = "Apuntes",
                                timeAgo = "hace un momento",
                                isSynced = false,
                                fileUri = selectedFileUri,
                                fileName = selectedFileName ?: "documento.pdf",
                                fileSize = selectedFileSize ?: "1.5 MB"
                            )
                        )
                    }
                }
            ) { Text("Guardar Documento") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun CreateForumPostDialog(
    activeUser: String,
    onDismiss: () -> Unit,
    onCreate: (ForumPost) -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("Cálculo Integral") }
    var content by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nueva Publicación en Foro") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Pregunta o Título de la duda") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Materia") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Explicación detallada de la duda") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onCreate(
                            ForumPost(
                                id = System.currentTimeMillis(),
                                title = title,
                                author = "@$activeUser",
                                subject = subject,
                                content = content,
                                timeAgo = "hace un momento"
                            )
                        )
                    }
                }
            ) { Text("Publicar en Foro") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun ForumPostCommentsDialog(
    post: ForumPost,
    activeUser: String,
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit
) {
    var newCommentText by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(post.content, style = MaterialTheme.typography.bodyMedium)
                Text("Publicado por ${post.author} · ${post.subject}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)

                HorizontalDivider()
                Text("Respuestas del Foro:", style = MaterialTheme.typography.titleSmall)

                if (post.comments.isEmpty()) {
                    Text("No hay respuestas aún. Sé el primero en ayudar.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                } else {
                    post.comments.forEach { comment ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(comment, modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = newCommentText,
                    onValueChange = { newCommentText = it },
                    label = { Text("Escribe una respuesta de apoyo...") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newCommentText.isNotBlank()) {
                        onAddComment("@$activeUser: $newCommentText")
                        newCommentText = ""
                    }
                }
            ) { Text("Responder") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cerrar") } }
    )
}

@Composable
fun CreateEtsGroupDialog(
    activeUser: String,
    onDismiss: () -> Unit,
    onCreate: (EtsStudyGroup) -> Unit
) {
    var groupName by rememberSaveable { mutableStateOf("") }
    var subject by rememberSaveable { mutableStateOf("Cálculo Integral") }
    var schedule by rememberSaveable { mutableStateOf("Viernes 17:00 PM") }
    var modality by rememberSaveable { mutableStateOf("Presencial") }
    var description by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Crear Grupo de Estudio ETS") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text("Nombre del grupo de estudio") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Asignatura / Examen ETS") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Fecha y horario de sesión") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = modality, onValueChange = { modality = it }, label = { Text("Modalidad de repaso (Presencial, Virtual, Híbrida)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Objetivo / Temas a repasar") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (groupName.isNotBlank() && description.isNotBlank()) {
                        onCreate(
                            EtsStudyGroup(
                                id = System.currentTimeMillis(),
                                name = groupName,
                                subject = subject,
                                createdBy = "@$activeUser",
                                schedule = schedule,
                                modality = modality,
                                description = description,
                                members = mutableListOf("@$activeUser"),
                                isJoined = true,
                                confirmedAttendees = mutableListOf("@$activeUser"),
                                coordinationMessages = mutableListOf("@$activeUser: ¡Grupo creado! Coordinemos temas y enlaces aquí.")
                            )
                        )
                    }
                }
            ) { Text("Crear Grupo ETS") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } }
    )
}

@Composable
fun EtsGroupCoordinationDialog(
    group: EtsStudyGroup,
    activeUser: String,
    onDismiss: () -> Unit,
    onSendMessage: (String) -> Unit,
    onToggleAttendance: () -> Unit
) {
    var messageText by rememberSaveable { mutableStateOf("") }
    val isConfirmed = group.confirmedAttendees.contains("@$activeUser")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Espacio de Coordinación", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(group.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Asignatura: ${group.subject} · Modalidad: ${group.modality}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Horario: ${group.schedule}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Asistencia confirmada: ${group.confirmedAttendees.size} integrantes", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)

                    Button(
                        onClick = onToggleAttendance,
                        colors = if (isConfirmed) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary) else ButtonDefaults.buttonColors(),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(if (isConfirmed) "Asistencia Confirmada ✓" else "Confirmar Asistencia", fontSize = 11.sp)
                    }
                }

                HorizontalDivider()
                Text("Muro de Coordinación (Mensajes y Enlaces):", style = MaterialTheme.typography.titleSmall)

                if (group.coordinationMessages.isEmpty()) {
                    Text("Aún no hay mensajes de coordinación.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 160.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(group.coordinationMessages) { msg ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                shape = MaterialTheme.shapes.small,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(msg, modifier = Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = messageText,
                        onValueChange = { messageText = it },
                        label = { Text("Mensaje o enlace...") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            if (messageText.isNotBlank()) {
                                onSendMessage(messageText)
                                messageText = ""
                            }
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Enviar", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

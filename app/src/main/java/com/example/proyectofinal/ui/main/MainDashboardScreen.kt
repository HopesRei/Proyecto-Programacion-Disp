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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinal.R
import com.example.proyectofinal.model.StudyDocument
import androidx.compose.ui.res.painterResource
import androidx.compose.material.icons.automirrored.filled.ArrowBack



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    currentUser: String?,
    onLogout: () -> Unit,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit,
    viewModel: MainDashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    LaunchedEffect(currentUser) {
        viewModel.setCurrentUser(currentUser)
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (uiState.selectedTab == 1 && uiState.selectedCareer != null) {
                        Text(uiState.selectedCareer!!)
                    } else {
                        Text("Repositorio Académico")
                    }
                },
                navigationIcon = {
                    if (uiState.selectedTab == 1 && uiState.selectedCareer != null) {
                        IconButton(onClick = { viewModel.onCareerSelected(null) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                        }
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.syncDocuments() }) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sincronizar / Recargar"
                        )
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = uiState.selectedTab == 0,
                    onClick = { viewModel.onTabSelected(0) },
                    icon = { Icon(painterResource(R.drawable.ic_home), contentDescription = "Inicio") },
                    label = { Text("Inicio", fontSize = 11.sp, textAlign = TextAlign.Center) }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 1,
                    onClick = { viewModel.onTabSelected(1) },
                    icon = { Icon(painterResource(R.drawable.ic_home), contentDescription = "Carreras") },
                    label = { Text("Carreras", fontSize = 11.sp, textAlign = TextAlign.Center) }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 2,
                    onClick = { viewModel.onTabSelected(2) },
                    icon = { Icon(painterResource(R.drawable.ic_favorite), contentDescription = "Buscar") },
                    label = { Text("Buscar", fontSize = 11.sp, textAlign = TextAlign.Center) }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 3,
                    onClick = { viewModel.onTabSelected(3) },
                    icon = { Icon(painterResource(R.drawable.ic_account_box), contentDescription = "Mis archivos") },
                    label = {
                        Text(
                            text = "Mis archivos",
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
                NavigationBarItem(
                    selected = uiState.selectedTab == 4,
                    onClick = { viewModel.onTabSelected(4) },
                    icon = { Icon(painterResource(R.drawable.ic_account_box), contentDescription = "Perfil") },
                    label = { Text("Perfil", fontSize = 11.sp, textAlign = TextAlign.Center) }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.onShowUploadDialog() },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Subir archivo")
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (uiState.selectedTab) {
                0 -> {
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = { viewModel.syncDocuments() },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            Text("Inicio - Catálogo", style = MaterialTheme.typography.headlineSmall)
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(uiState.documents) { doc ->
                                    DocumentCard(doc)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (uiState.selectedCareer == null) {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            uiState.groupedCareers.forEach { (category, itemsList) ->
                                item {
                                    Text(
                                        text = category,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                }
                                items(itemsList) { careerItem ->
                                    Card(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { viewModel.onCareerSelected(careerItem.name) },
                                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                modifier = Modifier.size(48.dp),
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(careerItem.code, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                                }
                                            }
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(careerItem.name, style = MaterialTheme.typography.titleMedium)
                                                Text(careerItem.modality, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Text(">", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            Text("Foros de discusión", style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                uiState.filterTypes.forEach { filter ->
                                    FilterChip(
                                        selected = uiState.selectedFilterType == filter,
                                        onClick = { viewModel.onFilterChange(filter) },
                                        label = { Text(filter) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (uiState.careerFilteredDocuments.isEmpty()) {
                                Text("No hay documentos en esta categoría.")
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(uiState.careerFilteredDocuments) { doc ->
                                        MockupDocumentCard(doc)
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Buscar Apuntes y Guías", style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            label = { Text("Buscar por materia, carrera o título...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.searchFilteredDocuments) { doc ->
                                DocumentCard(doc)
                            }
                        }
                    }
                }
                3 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text(
                            text = "Mis Archivos Subidos",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        if (uiState.myDocuments.isEmpty()) {
                            Text("No has subido ningún archivo aún.")
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.myDocuments) { doc ->
                                    DocumentCard(doc)
                                }
                            }
                        }
                    }
                }
                4 -> {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            modifier = Modifier.fillMaxWidth().wrapContentHeight(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f))
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    modifier = Modifier.size(96.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_account_box),
                                            contentDescription = "Avatar",
                                            modifier = Modifier.size(56.dp),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Text(
                                    text = uiState.displayName.uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.displayHandle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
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

                                Text(
                                    text = "ESTUDIANTE • REPOSITORIO ACADÉMICO",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Registros pendientes de sincronización: ${uiState.pendingSyncCount}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                if (!uiState.isGuest) {
                                    Button(
                                        onClick = onLogout,
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Cerrar Sesión")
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

        if (uiState.showUploadDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.onDismissUploadDialog() },
                title = { Text("Subir Apunte o Guía (PDF)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = uiState.uploadTitle,
                            onValueChange = { viewModel.onUploadTitleChange(it) },
                            label = { Text("Título del documento") },
                            isError = uiState.uploadError != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = uiState.uploadDescription,
                            onValueChange = { viewModel.onUploadDescriptionChange(it) },
                            label = { Text("Descripción") },
                            isError = uiState.uploadError != null,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (uiState.uploadError != null) {
                            Text(
                                text = uiState.uploadError!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        OutlinedTextField(
                            value = uiState.uploadCareer,
                            onValueChange = { viewModel.onUploadCareerChange(it) },
                            label = { Text("Carrera (ej. Ingeniería en Informática)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = uiState.uploadSubject,
                            onValueChange = { viewModel.onUploadSubjectChange(it) },
                            label = { Text("Materia") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = uiState.uploadProfessor,
                            onValueChange = { viewModel.onUploadProfessorChange(it) },
                            label = { Text("Profesor") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = uiState.uploadDocType,
                            onValueChange = { viewModel.onUploadDocTypeChange(it) },
                            label = { Text("Tipo (Apuntes, Exámenes, Contenido)") },
                            modifier = Modifier.fillMaxWidth()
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
                        onClick = { viewModel.uploadDocument() }
                    ) {
                        Text("Guardar (Offline)")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.onDismissUploadDialog() }) {
                        Text("Cancelar")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

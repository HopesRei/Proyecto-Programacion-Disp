package com.example.proyectofinal.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinal.R
import com.example.proyectofinal.model.StudyDocument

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

                                Spacer(modifier = Modifier.height(16.dp))
                                HorizontalDivider(modifier = Modifier.width(64.dp), thickness = 2.dp, color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(16.dp))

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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        TextButton(onClick = onGoToLogin) {
                                            Text("Iniciar sesión")
                                        }
                                        TextButton(onClick = onGoToRegister) {
                                            Text("Registrarse")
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
                },
                confirmButton = {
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
            )
        }
    }
}

@Composable
fun MockupDocumentCard(doc: StudyDocument) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Badge(
                containerColor = when (doc.type) {
                    "Apuntes" -> MaterialTheme.colorScheme.primaryContainer
                    "Exámenes" -> MaterialTheme.colorScheme.tertiaryContainer
                    else -> MaterialTheme.colorScheme.secondaryContainer
                }
            ) {
                Text(doc.type, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(doc.title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(doc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(4.dp))
            Text("12 respuestas · ${doc.timeAgo}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
fun DocumentCard(doc: StudyDocument) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(doc.title, style = MaterialTheme.typography.titleMedium)
                Badge(
                    containerColor = if (doc.isSynced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
                ) {
                    Text(if (doc.isSynced) "Sincronizado" else "Pendiente Offline")
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text("Descripción: ${doc.description}", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Carrera: ${doc.career} | Materia: ${doc.subject}", style = MaterialTheme.typography.bodySmall)
            Text("Profesor: ${doc.professor}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

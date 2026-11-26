package com.example.proyectofinal.ui.main

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.proyectofinal.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class StudyDocument(
    val id: Long,
    val title: String,
    val description: String,
    val career: String,
    val subject: String,
    val professor: String,
    val uploader: String,
    val isSynced: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    currentUser: String?,
    onLogout: () -> Unit,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) } // 0: Inicio, 1: Buscar, 2: Mis archivos, 3: Perfil
    var showUploadDialog by rememberSaveable { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val documents = remember {
        mutableStateListOf(
            StudyDocument(1, "Guía de Integrales Indefinidas", "Ejercicios resueltos paso a paso", "Ingeniería", "Cálculo I", "Dr. Juan Pérez", "admin@gmail.com", true),
            StudyDocument(2, "Apuntes de Estructuras de Datos", "Árboles binarios y Grafos", "Ingeniería", "Programación Avanzada", "Dra. María Gómez", "alumno1@gmail.com", false)
        )
    }

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var career by rememberSaveable { mutableStateOf("Ingeniería") }
    var subject by rememberSaveable { mutableStateOf("Cálculo I") }
    var professor by rememberSaveable { mutableStateOf("Dr. Juan Pérez") }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val triggerSync = {
        coroutineScope.launch {
            isRefreshing = true
            snackbarHostState.showSnackbar("Sincronizando con la nube...")
            delay(1200)
            for (i in documents.indices) {
                documents[i] = documents[i].copy(isSynced = true)
            }
            isRefreshing = false
            snackbarHostState.showSnackbar("¡Sincronizado correctamente!")
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Repositorio Académico") },
                actions = {
                    IconButton(onClick = { triggerSync() }) {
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
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(painterResource(R.drawable.ic_home), contentDescription = "Inicio") },
                    label = { Text("Inicio") }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(painterResource(R.drawable.ic_favorite), contentDescription = "Buscar") },
                    label = { Text("Buscar") }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(painterResource(R.drawable.ic_account_box), contentDescription = "Mis archivos") },
                    label = { Text("Mis archivos") }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(painterResource(R.drawable.ic_account_box), contentDescription = "Perfil") },
                    label = { Text("Perfil") }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showUploadDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Subir archivo")
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> {
                    PullToRefreshBox(
                        isRefreshing = isRefreshing,
                        onRefresh = { triggerSync() },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            Text("Inicio - Catálogo", style = MaterialTheme.typography.headlineSmall)
                            Spacer(modifier = Modifier.height(12.dp))
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(documents) { doc ->
                                    DocumentCard(doc)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Buscar Apuntes y Guías", style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Buscar por materia, carrera o título...") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        val filteredDocs = documents.filter {
                            it.title.contains(searchQuery, ignoreCase = true) ||
                            it.subject.contains(searchQuery, ignoreCase = true) ||
                            it.career.contains(searchQuery, ignoreCase = true)
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(filteredDocs) { doc ->
                                DocumentCard(doc)
                            }
                        }
                    }
                }
                2 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text("Mis Archivos Subidos", style = MaterialTheme.typography.headlineSmall)
                        Spacer(modifier = Modifier.height(12.dp))
                        val activeUser = currentUser ?: "Invitado"
                        val myDocs = documents.filter { it.uploader.equals(activeUser, ignoreCase = true) || activeUser == "Invitado" }
                        if (myDocs.isEmpty()) {
                            Text("No has subido ningún archivo aún.")
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(myDocs) { doc ->
                                    DocumentCard(doc)
                                }
                            }
                        }
                    }
                }
                3 -> {
                    val isGuest = currentUser == null || currentUser.equals("Invitado", ignoreCase = true)
                    val displayName = if (isGuest) "Invitado" else currentUser.toString()
                    val displayHandle = if (isGuest) "@invitado" else "@${currentUser?.substringBefore("@") ?: "usuario"}"
                    val pendingCount = documents.count { !it.isSynced }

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
                                    text = displayName.uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = displayHandle,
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
                                    text = "Registros pendientes de sincronización: $pendingCount",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                if (!isGuest) {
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

        if (showUploadDialog) {
            AlertDialog(
                onDismissRequest = { showUploadDialog = false },
                title = { Text("Subir Apunte o Guía (PDF)") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Título del documento") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Descripción") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = career,
                            onValueChange = { career = it },
                            label = { Text("Carrera") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = subject,
                            onValueChange = { subject = it },
                            label = { Text("Materia") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = professor,
                            onValueChange = { professor = it },
                            label = { Text("Profesor") },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (title.isNotBlank() && description.isNotBlank()) {
                                documents.add(
                                    StudyDocument(
                                        id = (documents.size + 1).toLong(),
                                        title = title,
                                        description = description,
                                        career = career,
                                        subject = subject,
                                        professor = professor,
                                        uploader = currentUser ?: "Invitado",
                                        isSynced = false
                                    )
                                )
                                title = ""
                                description = ""
                                showUploadDialog = false
                            }
                        }
                    ) {
                        Text("Guardar (Offline)")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUploadDialog = false }) {
                        Text("Cancelar")
                    }
                }
            )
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

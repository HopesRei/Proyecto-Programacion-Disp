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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val type: String, // "Apuntes", "Exámenes", "Contenido"
    val timeAgo: String,
    val isSynced: Boolean
)

data class CareerItem(
    val code: String,
    val name: String,
    val modality: String,
    val category: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    currentUser: String?,
    onLogout: () -> Unit,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableStateOf(0) } // 0: Inicio, 1: Carreras, 2: Buscar, 3: Mis archivos, 4: Perfil
    var selectedCareer by rememberSaveable { mutableStateOf<String?>(null) } // For career detail view
    var selectedFilterType by rememberSaveable { mutableStateOf("Todo") } // "Todo", "Apuntes", "Exámenes", "Contenido"
    var showUploadDialog by rememberSaveable { mutableStateOf(false) }
    var isRefreshing by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val careers = listOf(
        CareerItem("AI", "Licenciatura en Administración Industrial", "Escolarizada", "CIENCIAS SOCIALES Y ADMINISTRATIVAS"),
        CareerItem("II", "Ingeniería en Informática", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IT", "Ingeniería en Transporte", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IF", "Ingeniería Ferroviaria", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("IN", "Ingeniería Industrial", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS"),
        CareerItem("CI", "Licenciatura en Ciencias de la Informática", "Escolarizada", "INGENIERÍA Y CIENCIAS FÍSICO MATEMÁTICAS")
    )

    val documents = remember {
        mutableStateListOf(
            StudyDocument(1, "Resumen Unidad 2: Bases de Datos", "Bases de Datos - @maria_g", "Ingeniería en Informática", "Bases de Datos", "Dr. Juan Pérez", "@maria_g", "Apuntes", "hace 2 h", true),
            StudyDocument(2, "Temas del extra de Programación", "Programación Avanzada - @luis_r", "Ingeniería en Informática", "Programación Avanzada", "Dra. María Gómez", "@luis_r", "Exámenes", "hace 5 h", false),
            StudyDocument(3, "Presentación: Modelo OSI explicado", "Redes de Computadoras - @diego_t", "Ingeniería en Informática", "Redes de Computadoras", "Dr. Carlos Ruiz", "@diego_t", "Contenido", "ayer", true),
            StudyDocument(4, "Guía de Cálculo Integral resuelta", "Cálculo Integral - @ana_p", "Licenciatura en Ciencias de la Informática", "Cálculo Integral", "Dra. Sofia Lopez", "@ana_p", "Apuntes", "hace 2 d", true),
            StudyDocument(5, "Reactivos de Estructuras de Datos", "Estructuras de Datos - @karla_m", "Ingeniería en Informática", "Estructuras de Datos", "Dr. Juan Pérez", "@karla_m", "Exámenes", "hace 1 d", true)
        )
    }

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var career by rememberSaveable { mutableStateOf("Ingeniería en Informática") }
    var subject by rememberSaveable { mutableStateOf("Cálculo I") }
    var professor by rememberSaveable { mutableStateOf("Dr. Juan Pérez") }
    var docType by rememberSaveable { mutableStateOf("Apuntes") }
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
                title = {
                    if (selectedTab == 1 && selectedCareer != null) {
                        Text(selectedCareer!!)
                    } else {
                        Text("Repositorio Académico")
                    }
                },
                navigationIcon = {
                    if (selectedTab == 1 && selectedCareer != null) {
                        IconButton(onClick = { selectedCareer = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar")
                        }
                    }
                },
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
                    onClick = { selectedTab = 0; selectedCareer = null },
                    icon = { Icon(painterResource(R.drawable.ic_home), contentDescription = "Inicio") },
                    label = { Text("Inicio", fontSize = 11.sp, textAlign = TextAlign.Center) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1; selectedCareer = null },
                    icon = { Icon(painterResource(R.drawable.ic_home), contentDescription = "Carreras") },
                    label = { Text("Carreras", fontSize = 11.sp, textAlign = TextAlign.Center) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2; selectedCareer = null },
                    icon = { Icon(painterResource(R.drawable.ic_favorite), contentDescription = "Buscar") },
                    label = { Text("Buscar", fontSize = 11.sp, textAlign = TextAlign.Center) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3; selectedCareer = null },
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
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4; selectedCareer = null },
                    icon = { Icon(painterResource(R.drawable.ic_account_box), contentDescription = "Perfil") },
                    label = { Text("Perfil", fontSize = 11.sp, textAlign = TextAlign.Center) }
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
                    if (selectedCareer == null) {
                        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            val grouped = careers.groupBy { it.category }
                            grouped.forEach { (category, itemsList) ->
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
                                            .clickable { selectedCareer = careerItem.name },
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

                            val filters = listOf("Todo", "Apuntes", "Exámenes", "Contenido")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                filters.forEach { filter ->
                                    FilterChip(
                                        selected = selectedFilterType == filter,
                                        onClick = { selectedFilterType = filter },
                                        label = { Text(filter) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            val careerDocs = documents.filter { it.career.equals(selectedCareer, ignoreCase = true) }
                            val filteredDocs = if (selectedFilterType == "Todo") {
                                careerDocs
                            } else {
                                careerDocs.filter { it.type.equals(selectedFilterType, ignoreCase = true) }
                            }

                            if (filteredDocs.isEmpty()) {
                                Text("No hay documentos en esta categoría.")
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(filteredDocs) { doc ->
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
                3 -> {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        Text(
                            text = "Mis Archivos Subidos",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 23.sp),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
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
                4 -> {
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
                            label = { Text("Carrera (ej. Ingeniería en Informática)") },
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
                        OutlinedTextField(
                            value = docType,
                            onValueChange = { docType = it },
                            label = { Text("Tipo (Apuntes, Exámenes, Contenido)") },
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
                                        type = docType,
                                        timeAgo = "hace un momento",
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

package com.example.proyectofinal.ui.main

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.io.File
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectofinal.data.AppSettings
import com.example.proyectofinal.model.EtsStudyGroup
import com.example.proyectofinal.model.ForumPost
import com.example.proyectofinal.model.NoticeItem
import com.example.proyectofinal.model.StudyDocument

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
                        items(filteredNotices, key = { it.id }) { notice ->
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

@Composable
fun ProfileDialog(
    displayName: String,
    displayHandle: String,
    isGuest: Boolean,
    pendingCount: Int,
    onDismiss: () -> Unit,
    onLogout: () -> Unit,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit
) {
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

@Composable
fun SettingsDialog(
    currentSettings: AppSettings,
    onSave: (AppSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var darkMode by remember(currentSettings) { mutableStateOf(currentSettings.darkMode) }
    var notificationsEnabled by remember(currentSettings) { mutableStateOf(currentSettings.notificationsEnabled) }
    var autoSync by remember(currentSettings) { mutableStateOf(currentSettings.autoSync) }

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
            Button(
                onClick = {
                    onSave(
                        AppSettings(
                            darkMode = darkMode,
                            notificationsEnabled = notificationsEnabled,
                            autoSync = autoSync
                        )
                    )
                    onDismiss()
                }
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AutocompleteDropdown(
    label: String,
    selectedValue: String,
    options: List<String>,
    onValueChanged: (String) -> Unit,
    enabled: Boolean
) {
    var expanded by remember { mutableStateOf(false) }
    val filteredOptions = options.filter { it.contains(selectedValue, ignoreCase = true) }

    ExposedDropdownMenuBox(
        expanded = expanded && enabled,
        onExpandedChange = { if (enabled) expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedValue,
            onValueChange = {
                onValueChanged(it)
                expanded = true
            },
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(),
            enabled = enabled,
            singleLine = true
        )

        if (filteredOptions.isNotEmpty()) {
            ExposedDropdownMenu(
                expanded = expanded && enabled,
                onDismissRequest = { expanded = false }
            ) {
                filteredOptions.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onValueChanged(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun UploadDocumentDialog(
    onDismiss: () -> Unit,
    onUpload: (StudyDocument) -> Unit
) {
    val context = LocalContext.current

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var career by rememberSaveable { mutableStateOf("Ingeniería en Informática") }
    var subject by rememberSaveable { mutableStateOf("Cálculo Integral") }
    var professor by rememberSaveable { mutableStateOf("Dr. Juan Pérez") }

    var selectedFileUri by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFileName by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedFileSize by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionDialogTitle by rememberSaveable { mutableStateOf<String?>(null) }
    var permissionDialogMessage by rememberSaveable { mutableStateOf<String?>(null) }

    val careersList = listOf(
        "Ingeniería en Informática",
        "Licenciatura en Administración Industrial",
        "Ingeniería en Transporte",
        "Ingeniería Ferroviaria",
        "Ingeniería Industrial",
        "Licenciatura en Ciencias de la Informática"
    )

    val subjectsList = listOf(
        "Cálculo Integral",
        "Cálculo Diferencial",
        "Álgebra Lineal",
        "Estructuras de Datos",
        "Bases de Datos",
        "Programación Orientada a Objetos",
        "Física",
        "Química",
        "Economía",
        "Investigación de Operaciones",
        "Contabilidad",
        "Redes de Computadoras",
        "Ingeniería de Software"
    )

    val isFileLarge = remember(selectedFileSize) {
        val isGb = selectedFileSize?.contains("GB", ignoreCase = true) == true
        val isMb = selectedFileSize?.contains("MB", ignoreCase = true) == true
        val numericValue = selectedFileSize?.filter { it.isDigit() || it == '.' }?.toFloatOrNull() ?: 0f
        isGb || (isMb && numericValue > 20.0f)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val persisted = persistSelectedDocument(context, uri)
            selectedFileUri = persisted.uriString
            selectedFileName = persisted.fileName
            selectedFileSize = persisted.fileSize
            Toast.makeText(context, "Archivo adjuntado correctamente", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success: Boolean ->
        val capturedPath = pendingCameraFilePath
        pendingCameraFilePath = null
        if (success && capturedPath != null) {
            val persisted = persistCapturedPhoto(context, File(capturedPath))
            if (persisted != null) {
                selectedFileUri = persisted.uriString
                selectedFileName = persisted.fileName
                selectedFileSize = persisted.fileSize
                Toast.makeText(context, "Foto del apunte capturada correctamente", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, "No se pudo guardar la foto capturada", Toast.LENGTH_SHORT).show()
            }
        } else if (capturedPath != null) {
            runCatching { File(capturedPath).delete() }
        }
    }

    val launchCameraCapture: () -> Unit = {
        val target = createCameraCaptureTarget(context)
        if (target != null) {
            pendingCameraFilePath = target.file.absolutePath
            runCatching {
                cameraLauncher.launch(target.contentUri)
            }.onFailure {
                pendingCameraFilePath = null
                target.file.delete()
                Toast.makeText(context, "No se encontró una app de cámara disponible", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "No se pudo iniciar la cámara", Toast.LENGTH_SHORT).show()
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            launchCameraCapture()
        } else {
            permissionDialogTitle = "Permiso de cámara requerido"
            permissionDialogMessage = "Necesitamos acceso a la cámara para tomar fotos de tus apuntes y subirlos como material de estudio. Puedes habilitarlo desde los ajustes de la aplicación."
        }
    }

    val storagePermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted: Boolean ->
        if (granted) {
            filePickerLauncher.launch(arrayOf("*/*"))
        } else {
            permissionDialogTitle = "Permiso de archivos requerido"
            permissionDialogMessage = "Necesitamos permiso de acceso a los archivos del dispositivo para seleccionar y adjuntar tus documentos académicos. Puedes habilitarlo desde los ajustes de la aplicación."
        }
    }

    val requestFileSelection: () -> Unit = {
        val storagePermission = requiredStoragePermission()
        if (hasPermission(context, storagePermission)) {
            filePickerLauncher.launch(arrayOf("*/*"))
        } else {
            storagePermissionLauncher.launch(storagePermission)
        }
    }

    val requestCameraCapture: () -> Unit = {
        if (hasPermission(context, Manifest.permission.CAMERA)) {
            launchCameraCapture()
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    if (permissionDialogTitle != null && permissionDialogMessage != null) {
        AlertDialog(
            onDismissRequest = {
                permissionDialogTitle = null
                permissionDialogMessage = null
            },
            title = { Text(permissionDialogTitle.orEmpty(), fontWeight = FontWeight.Bold) },
            text = { Text(permissionDialogMessage.orEmpty()) },
            confirmButton = {
                Button(
                    onClick = {
                        permissionDialogTitle = null
                        permissionDialogMessage = null
                        openAppSettings(context)
                    }
                ) {
                    Text("Abrir Ajustes")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        permissionDialogTitle = null
                        permissionDialogMessage = null
                    }
                ) {
                    Text("Cerrar")
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Subir Apunte / Guía Académica", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (selectedFileUri != null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "1. Selecciona un Archivo o Toma Foto (Obligatorio)",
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = requestFileSelection,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Archivo", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = requestCameraCapture,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Cámara", maxLines = 1)
                                }
                            }
                        } else {
                            Text(
                                "Adjunta un archivo (PDF, Word, PowerPoint, imagen) de tu dispositivo o toma una foto de tus apuntes con la cámara.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = requestFileSelection,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.UploadFile, contentDescription = "Adjuntar")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Seleccionar Archivo")
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = requestCameraCapture,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = "Tomar foto")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Tomar Foto (Cámara)")
                            }
                        }
                    }
                }

                if (isFileLarge) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = "Advertencia", tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "El archivo seleccionado es muy grande (> 20 MB). La subida a la nube podría tardar más tiempo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                HorizontalDivider()

                Text("2. Datos del Documento", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Título") }, modifier = Modifier.fillMaxWidth(), enabled = selectedFileUri != null)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Descripción") }, modifier = Modifier.fillMaxWidth(), enabled = selectedFileUri != null)
                
                AutocompleteDropdown(
                    label = "Carrera",
                    selectedValue = career,
                    options = careersList,
                    onValueChanged = { career = it },
                    enabled = selectedFileUri != null
                )

                AutocompleteDropdown(
                    label = "Materia",
                    selectedValue = subject,
                    options = subjectsList,
                    onValueChanged = { subject = it },
                    enabled = selectedFileUri != null
                )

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
                                id = 0L,
                                title = title.trim(),
                                description = description.trim(),
                                career = career.trim(),
                                subject = subject.trim(),
                                professor = professor.trim(),
                                uploader = "",
                                type = "Apuntes",
                                timeAgo = "hace un momento",
                                isSynced = false,
                                fileUri = selectedFileUri,
                                fileName = selectedFileName ?: "documento.pdf",
                                fileSize = selectedFileSize ?: "Tamaño desconocido"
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
    displayHandle: String,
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Pregunta o Título de la duda") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Materia") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Explicación detallada de la duda") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() && content.isNotBlank(),
                onClick = {
                    if (title.isNotBlank() && content.isNotBlank()) {
                        onCreate(
                            ForumPost(
                                id = 0L,
                                title = title.trim(),
                                author = displayHandle,
                                subject = subject.trim(),
                                content = content.trim(),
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
    onDismiss: () -> Unit,
    onAddComment: (String) -> Unit
) {
    var newCommentText by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                enabled = newCommentText.isNotBlank(),
                onClick = {
                    if (newCommentText.isNotBlank()) {
                        onAddComment(newCommentText)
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
    displayHandle: String,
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
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = groupName, onValueChange = { groupName = it }, label = { Text("Nombre del grupo de estudio") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Asignatura / Examen ETS") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = schedule, onValueChange = { schedule = it }, label = { Text("Fecha y horario de sesión") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = modality, onValueChange = { modality = it }, label = { Text("Modalidad de repaso (Presencial, Virtual, Híbrida)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Objetivo / Temas a repasar") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            }
        },
        confirmButton = {
            Button(
                enabled = groupName.isNotBlank() && description.isNotBlank(),
                onClick = {
                    if (groupName.isNotBlank() && description.isNotBlank()) {
                        onCreate(
                            EtsStudyGroup(
                                id = 0L,
                                name = groupName.trim(),
                                subject = subject.trim(),
                                createdBy = displayHandle,
                                schedule = schedule.trim(),
                                modality = modality.trim(),
                                description = description.trim()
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
    displayHandle: String,
    onDismiss: () -> Unit,
    onSendMessage: (String) -> Unit,
    onToggleAttendance: () -> Unit
) {
    var messageText by rememberSaveable { mutableStateOf("") }
    val isConfirmed = group.confirmedAttendees.any { it.equals(displayHandle, ignoreCase = true) }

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
                    Text(
                        text = "Asistencia confirmada: ${group.confirmedAttendees.size} integrantes",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )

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

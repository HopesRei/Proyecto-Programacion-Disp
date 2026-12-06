package com.example.proyectofinal.ui.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.proyectofinal.model.EtsStudyGroup
import com.example.proyectofinal.model.ForumPost
import com.example.proyectofinal.model.StudyDocument
import com.example.proyectofinal.model.TutoringSession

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
                items(documents, key = { it.id }) { doc ->
                    DocumentAttachmentCard(
                        doc = doc,
                        onDownload = { downloadDocument(context, doc) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun DocumentAttachmentCard(
    doc: StudyDocument,
    onDownload: () -> Unit
) {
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
                        onClick = onDownload,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = "Abrir", modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (doc.hasAttachableFile()) "Abrir" else "Sin archivo", fontSize = 11.sp)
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
                items(filteredPosts, key = { it.id }) { post ->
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

    val subjectsList = remember(tutorships) {
        listOf("Todas") + tutorships.map { it.subject }.distinct()
    }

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
                items(filteredTutorships, key = { it.id }) { session ->
                    val isFull = !session.isEnrolled && session.enrolled >= session.capacity
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(session.subject, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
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
                                enabled = !isFull,
                                colors = if (session.isEnrolled) ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary) else ButtonDefaults.buttonColors(),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(
                                    when {
                                        session.isEnrolled -> "Inscrito (Cancelar)"
                                        isFull -> "Cupo lleno"
                                        else -> "Inscribirme a Tutoría"
                                    }
                                )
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
    displayHandle: String,
    onJoinGroup: (EtsStudyGroup) -> Unit,
    onOpenCoordination: (EtsStudyGroup) -> Unit
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSubjectFilter by rememberSaveable { mutableStateOf("Todas") }

    val subjectsList = remember(groups) {
        listOf("Todas") + groups.map { it.subject }.distinct()
    }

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
                items(filteredGroups, key = { it.id }) { group ->
                    val userIsMember = group.isJoined || group.members.any { it.equals(displayHandle, ignoreCase = true) }
                    val isFull = !userIsMember && group.members.size >= group.maxMembers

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
                                        onClick = { onJoinGroup(group) },
                                        enabled = !isFull
                                    ) {
                                        Text(if (isFull) "Cupo lleno" else "Unirme al Grupo")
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
fun MyFilesTab(
    documents: List<StudyDocument>,
    onUploadClick: () -> Unit
) {
    val context = LocalContext.current

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Mis Archivos Subidos", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("Gestiona los apuntes y exámenes que has publicado.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onUploadClick) {
                Icon(Icons.Default.AddCircle, contentDescription = "Subir Apunte", tint = MaterialTheme.colorScheme.primary)
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (documents.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No has subido ningún archivo aún.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(documents, key = { it.id }) { doc ->
                    DocumentAttachmentCard(
                        doc = doc,
                        onDownload = { downloadDocument(context, doc) }
                    )
                }
            }
        }
    }
}

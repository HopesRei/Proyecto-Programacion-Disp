package com.example.proyectofinal.ui.main

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.proyectofinal.data.AppSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainDashboardScreen(
    currentUser: String?,
    sessionVersion: Int = 0,
    appSettings: AppSettings = AppSettings(),
    onUpdateSettings: (AppSettings) -> Unit = {},
    onLogout: () -> Unit,
    onGoToLogin: () -> Unit,
    onGoToRegister: () -> Unit,
    viewModel: MainDashboardViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    LaunchedEffect(sessionVersion, currentUser) {
        viewModel.resetSessionState()
        viewModel.setCurrentUser(currentUser)
        val isGuest = currentUser == null || currentUser.equals("Invitado", ignoreCase = true)
        if (appSettings.autoSync && !isGuest) {
            viewModel.syncDocuments(silent = true)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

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
                        text = uiState.displayName.uppercase(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = uiState.displayHandle,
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
                        viewModel.onOpenProfileDialog()
                    },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Perfil") }
                )

                NavigationDrawerItem(
                    label = { Text("Configuración") },
                    selected = false,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        viewModel.onOpenSettingsDialog()
                    },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Configuración") }
                )

                NavigationDrawerItem(
                    label = { Text("Información de la App") },
                    selected = false,
                    onClick = {
                        coroutineScope.launch { drawerState.close() }
                        viewModel.onOpenAppInfoDialog()
                    },
                    icon = { Icon(Icons.Default.Info, contentDescription = "Información") }
                )

                Spacer(modifier = Modifier.weight(1f))
                HorizontalDivider()

                Box(modifier = Modifier.padding(16.dp)) {
                    if (!uiState.isGuest) {
                        TextButton(
                            onClick = {
                                coroutineScope.launch { drawerState.close() }
                                viewModel.resetSessionState()
                                onLogout()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = "Cerrar sesión", tint = MaterialTheme.colorScheme.error)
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
                    title = { Text("Repositorio Académico") },
                    navigationIcon = {
                        IconButton(onClick = { coroutineScope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Menú de 3 líneas")
                        }
                    },
                    actions = {
                        BadgedBox(
                            badge = {
                                if (appSettings.notificationsEnabled && uiState.unreadNoticesCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.error,
                                        contentColor = MaterialTheme.colorScheme.onError
                                    ) {
                                        Text(
                                            text = if (uiState.unreadNoticesCount > 9) "9+" else uiState.unreadNoticesCount.toString(),
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        ) {
                            IconButton(onClick = { viewModel.onOpenNoticeBoard() }) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Notificaciones"
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.syncDocuments() }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Sincronizar")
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
                        icon = { Icon(Icons.Default.Book, contentDescription = "Apuntes") },
                        label = { Text("Apuntes", fontSize = 10.sp) }
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == 1,
                        onClick = { viewModel.onTabSelected(1) },
                        icon = { Icon(Icons.Default.Forum, contentDescription = "Foros") },
                        label = { Text("Foros", fontSize = 10.sp) }
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == 2,
                        onClick = { viewModel.onTabSelected(2) },
                        icon = { Icon(Icons.Default.School, contentDescription = "Tutorías") },
                        label = { Text("Tutorías", fontSize = 10.sp) }
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == 3,
                        onClick = { viewModel.onTabSelected(3) },
                        icon = { Icon(Icons.Default.Group, contentDescription = "Grupos ETS") },
                        label = { Text("Grupos ETS", fontSize = 10.sp) }
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == 4,
                        onClick = { viewModel.onTabSelected(4) },
                        icon = { Icon(Icons.Default.Folder, contentDescription = "Mis archivos") },
                        label = { Text("Mis archivos", fontSize = 10.sp) }
                    )
                }
            },
            floatingActionButton = {
                when (uiState.selectedTab) {
                    0, 4 -> FloatingActionButton(onClick = { viewModel.onShowUploadDialog() }) {
                        Icon(Icons.Default.Add, contentDescription = "Subir Apunte")
                    }
                    1 -> FloatingActionButton(onClick = { viewModel.onShowCreateForumDialog() }) {
                        Icon(Icons.Default.Add, contentDescription = "Nueva Pregunta")
                    }
                    3 -> FloatingActionButton(onClick = { viewModel.onShowCreateEtsGroupDialog() }) {
                        Icon(Icons.Default.Add, contentDescription = "Crear Grupo ETS")
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                when (uiState.selectedTab) {
                    0 -> DocumentsTab(
                        documents = uiState.documents,
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = { viewModel.syncDocuments() }
                    )

                    1 -> ForumsTab(
                        forumPosts = uiState.forumPosts,
                        onSelectPost = { post -> viewModel.onSelectForumPost(post) }
                    )

                    2 -> TutorshipsTab(
                        tutorships = uiState.tutorships,
                        onEnroll = { tutoring -> viewModel.toggleTutoringEnrollment(tutoring) }
                    )

                    3 -> EtsGroupsTab(
                        groups = uiState.etsGroups,
                        displayHandle = uiState.displayHandle,
                        onJoinGroup = { group -> viewModel.joinEtsGroup(group) },
                        onOpenCoordination = { group -> viewModel.onOpenGroupCoordination(group) }
                    )

                    4 -> MyFilesTab(
                        documents = uiState.myDocuments,
                        onUploadClick = { viewModel.onShowUploadDialog() }
                    )
                }
            }

            if (uiState.showUploadDocDialog) {
                UploadDocumentDialog(
                    onDismiss = { viewModel.onDismissUploadDialog() },
                    onUpload = { newDoc ->
                        viewModel.uploadDocument(newDoc, autoSync = appSettings.autoSync)
                    }
                )
            }

            if (uiState.showCreateForumDialog) {
                CreateForumPostDialog(
                    displayHandle = uiState.displayHandle,
                    onDismiss = { viewModel.onDismissCreateForumDialog() },
                    onCreate = { newPost -> viewModel.createForumPost(newPost) }
                )
            }

            uiState.selectedForumPost?.let { post ->
                ForumPostCommentsDialog(
                    post = post,
                    onDismiss = { viewModel.onSelectForumPost(null) },
                    onAddComment = { commentText -> viewModel.addForumComment(post.id, commentText) }
                )
            }

            if (uiState.showCreateEtsGroupDialog) {
                CreateEtsGroupDialog(
                    displayHandle = uiState.displayHandle,
                    onDismiss = { viewModel.onDismissCreateEtsGroupDialog() },
                    onCreate = { newGroup -> viewModel.createEtsGroup(newGroup) }
                )
            }

            uiState.selectedGroupForCoordination?.let { group ->
                EtsGroupCoordinationDialog(
                    group = group,
                    displayHandle = uiState.displayHandle,
                    onDismiss = { viewModel.onOpenGroupCoordination(null) },
                    onSendMessage = { message -> viewModel.sendEtsCoordinationMessage(group.id, message) },
                    onToggleAttendance = { viewModel.toggleEtsAttendance(group.id) }
                )
            }

            if (uiState.showNoticeBoardDialog) {
                NoticeBoardDialog(
                    notices = uiState.notices,
                    onDismiss = { viewModel.onDismissNoticeBoard() }
                )
            }

            if (uiState.showProfileDialog) {
                ProfileDialog(
                    displayName = uiState.displayName,
                    displayHandle = uiState.displayHandle,
                    isGuest = uiState.isGuest,
                    pendingCount = uiState.pendingSyncCount,
                    onDismiss = { viewModel.onDismissProfileDialog() },
                    onLogout = {
                        viewModel.onDismissProfileDialog()
                        viewModel.resetSessionState()
                        onLogout()
                    },
                    onGoToLogin = {
                        viewModel.onDismissProfileDialog()
                        onGoToLogin()
                    },
                    onGoToRegister = {
                        viewModel.onDismissProfileDialog()
                        onGoToRegister()
                    }
                )
            }

            if (uiState.showSettingsDialog) {
                SettingsDialog(
                    currentSettings = appSettings,
                    onSave = onUpdateSettings,
                    onDismiss = { viewModel.onDismissSettingsDialog() }
                )
            }

            if (uiState.showAppInfoDialog) {
                AppInfoDialog(onDismiss = { viewModel.onDismissAppInfoDialog() })
            }
        }
    }
}

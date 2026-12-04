package com.immodi.noteit.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.immodi.noteit.data.model.AppSection
import com.immodi.noteit.ui.auth.AuthScreen
import com.immodi.noteit.ui.notes.DailyScreen
import com.immodi.noteit.ui.notes.NoteEditorScreen
import com.immodi.noteit.ui.notes.NotesListScreen
import com.immodi.noteit.ui.notes.NotesUiState
import com.immodi.noteit.ui.notes.NotesViewModel
import com.immodi.noteit.ui.notes.QuickCaptureDialog
import com.immodi.noteit.ui.notes.SearchScreen
import com.immodi.noteit.ui.notes.SettingsScreen
import com.immodi.noteit.ui.notes.TagNotesScreen
import com.immodi.noteit.ui.notes.TagsScreen
import kotlinx.coroutines.launch

@Composable
fun NoteitApp() {
    val auth = remember { FirebaseAuth.getInstance() }
    var user by remember { mutableStateOf(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { user = it.currentUser }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val current = user
    if (current == null) {
        AuthScreen(auth)
    } else {
        NoteitMain(
            user = current,
            onSignOut = { auth.signOut() },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NoteitMain(user: FirebaseUser, onSignOut: () -> Unit) {
    val viewModel: NotesViewModel = viewModel(
        key = "notes-${user.uid}",
        factory = NotesViewModel.factory(user.uid),
    )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val online = rememberOnline()

    var sectionName by rememberSaveable { mutableStateOf(AppSection.INBOX.name) }
    val section = AppSection.valueOf(sectionName)
    var selectedNoteId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedTagId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCapture by rememberSaveable { mutableStateOf(false) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    BackHandler(enabled = selectedNoteId != null) {
        selectedNoteId = null
    }
    BackHandler(enabled = selectedNoteId == null && selectedTagId != null) {
        selectedTagId = null
    }

    val selectedNote = selectedNoteId?.let { id -> state.notes.firstOrNull { it.id == id } }
    if (selectedNote != null) {
        NoteEditorScreen(
            note = selectedNote,
            allNotes = state.notes,
            tags = state.tags,
            viewModel = viewModel,
            onBack = { selectedNoteId = null },
            onOpenNote = { selectedNoteId = it },
        )
        return
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(horizontal = 12.dp, vertical = 20.dp),
                ) {
                    Text(
                        text = "Noteit",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(horizontal = 14.dp),
                    )
                    Text(
                        text = user.email.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                    Spacer(Modifier.height(16.dp))

                    listOf(
                        AppSection.INBOX,
                        AppSection.NOTES,
                        AppSection.IDEAS,
                        AppSection.DAILY,
                        AppSection.TAGS,
                        AppSection.STARRED,
                        AppSection.ARCHIVE,
                        AppSection.TRASH,
                    ).forEach { item ->
                        NavigationDrawerItem(
                            label = { Text(item.label) },
                            selected = section == item && selectedTagId == null,
                            onClick = {
                                sectionName = item.name
                                selectedTagId = null
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(vertical = 1.dp),
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    NavigationDrawerItem(
                        label = { Text(AppSection.SEARCH.label) },
                        selected = section == AppSection.SEARCH,
                        onClick = {
                            sectionName = AppSection.SEARCH.name
                            selectedTagId = null
                            scope.launch { drawerState.close() }
                        },
                    )
                    NavigationDrawerItem(
                        label = { Text(AppSection.SETTINGS.label) },
                        selected = section == AppSection.SETTINGS,
                        onClick = {
                            sectionName = AppSection.SETTINGS.name
                            selectedTagId = null
                            scope.launch { drawerState.close() }
                        },
                    )

                    Spacer(Modifier.weight(1f))
                    NavigationDrawerItem(
                        label = { Text("Sign out") },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                    )
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (selectedTagId != null) {
                                state.tags.firstOrNull { it.id == selectedTagId }?.name ?: "Tag"
                            } else {
                                section.label
                            },
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Default.Menu, contentDescription = "Open navigation")
                        }
                    },
                    actions = {
                        SyncPill(online = online, pending = state.pendingWrites)
                        IconButton(
                            onClick = {
                                sectionName = AppSection.SEARCH.name
                                selectedTagId = null
                            },
                        ) {
                            Icon(Icons.Default.Search, contentDescription = "Search")
                        }
                    },
                )
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCapture = true },
                    modifier = Modifier.testTag("capture-fab"),
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Quick capture")
                }
            },
        ) { innerPadding ->
            val contentModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)

            when {
                state.loading -> Column(
                    modifier = contentModifier,
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                }

                selectedTagId != null -> {
                    val tag = state.tags.firstOrNull { it.id == selectedTagId }
                    if (tag != null) {
                        TagNotesScreen(
                            tag = tag,
                            notes = state.notes,
                            tags = state.tags,
                            onOpenNote = { selectedNoteId = it },
                            onBack = { selectedTagId = null },
                            modifier = contentModifier,
                        )
                    }
                }

                section == AppSection.DAILY -> DailyScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenNote = { selectedNoteId = it },
                    modifier = contentModifier,
                )

                section == AppSection.TAGS -> TagsScreen(
                    state = state,
                    viewModel = viewModel,
                    onOpenTag = { selectedTagId = it },
                    modifier = contentModifier,
                )

                section == AppSection.SEARCH -> SearchScreen(
                    state = state,
                    onOpenNote = { selectedNoteId = it },
                    modifier = contentModifier,
                )

                section == AppSection.SETTINGS -> SettingsScreen(
                    user = user,
                    state = state,
                    viewModel = viewModel,
                    onSignOut = onSignOut,
                    modifier = contentModifier,
                )

                else -> NotesListScreen(
                    section = section,
                    state = state,
                    viewModel = viewModel,
                    onOpenNote = { selectedNoteId = it },
                    onCapture = { showCapture = true },
                    modifier = contentModifier,
                )
            }
        }
    }

    if (showCapture) {
        QuickCaptureDialog(
            viewModel = viewModel,
            onDismiss = { showCapture = false },
        )
    }
}

@Composable
private fun SyncPill(online: Boolean, pending: Boolean) {
    val (label, color) = when {
        online && !pending -> "Synced" to MaterialTheme.colorScheme.primary
        online && pending -> "Saving…" to MaterialTheme.colorScheme.tertiary
        !online && pending -> "Pending" to MaterialTheme.colorScheme.tertiary
        else -> "Offline" to MaterialTheme.colorScheme.error
    }
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.small,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun rememberOnline(): Boolean {
    val context = LocalContext.current
    var online by remember { mutableStateOf(true) }

    DisposableEffect(context) {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val handler = Handler(Looper.getMainLooper())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                online = true
            }

            override fun onLost(network: Network) {
                online = false
            }
        }
        online = manager.activeNetwork != null
        manager.registerDefaultNetworkCallback(callback, handler)
        onDispose {
            runCatching { manager.unregisterNetworkCallback(callback) }
        }
    }

    return online
}

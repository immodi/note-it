package com.immodi.noteit.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.immodi.noteit.data.model.AppSection
import com.immodi.noteit.ui.auth.AuthScreen
import com.immodi.noteit.ui.components.BrandMark
import com.immodi.noteit.ui.components.StatusBarAppearance
import com.immodi.noteit.ui.notes.DailyScreen
import com.immodi.noteit.ui.notes.NoteEditorScreen
import com.immodi.noteit.ui.notes.NotesListScreen
import com.immodi.noteit.ui.notes.NotesViewModel
import com.immodi.noteit.ui.notes.QuickCaptureDialog
import com.immodi.noteit.ui.notes.SearchScreen
import com.immodi.noteit.ui.notes.SettingsScreen
import com.immodi.noteit.ui.notes.TagNotesScreen
import com.immodi.noteit.ui.notes.TagsScreen
import com.immodi.noteit.ui.theme.Accent
import com.immodi.noteit.ui.theme.Gold
import com.immodi.noteit.ui.theme.Ink
import com.immodi.noteit.ui.theme.Paper
import kotlinx.coroutines.launch

private data class NavEntry(
    val section: AppSection,
    val icon: ImageVector,
)

private val drawerSections = listOf(
    NavEntry(AppSection.INBOX, Icons.Outlined.Inbox),
    NavEntry(AppSection.NOTES, Icons.Outlined.Description),
    NavEntry(AppSection.IDEAS, Icons.Outlined.Lightbulb),
    NavEntry(AppSection.DAILY, Icons.Outlined.CalendarToday),
    NavEntry(AppSection.TAGS, Icons.Outlined.Label),
    NavEntry(AppSection.STARRED, Icons.Outlined.StarBorder),
    NavEntry(AppSection.ARCHIVE, Icons.Outlined.Archive),
    NavEntry(AppSection.TRASH, Icons.Outlined.DeleteOutline),
)

private val bottomSections = listOf(
    NavEntry(AppSection.INBOX, Icons.Outlined.Inbox),
    NavEntry(AppSection.NOTES, Icons.Outlined.Description),
    NavEntry(AppSection.DAILY, Icons.Outlined.CalendarToday),
    NavEntry(AppSection.TAGS, Icons.Outlined.Label),
)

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
    StatusBarAppearance(lightIcons = drawerState.isOpen)

    fun openSection(target: AppSection) {
        sectionName = target.name
        selectedTagId = null
        scope.launch { drawerState.close() }
    }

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
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                drawerContainerColor = Ink,
                drawerContentColor = Paper,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 22.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrandMark(size = 36.dp, fontSize = 21.sp)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "Noteit",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Paper,
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { scope.launch { drawerState.close() } }) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close navigation",
                                tint = Paper.copy(alpha = 0.65f),
                            )
                        }
                    }

                    Text(
                        text = "PERSONAL KNOWLEDGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = Paper.copy(alpha = 0.38f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                    )

                    drawerSections.forEach { entry ->
                        NavigationDrawerItem(
                            label = {
                                Text(
                                    text = entry.section.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            },
                            icon = {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            selected = section == entry.section && selectedTagId == null,
                            onClick = { openSection(entry.section) },
                            modifier = Modifier.padding(vertical = 1.dp),
                            colors = NavigationDrawerItemDefaults.colors(
                                selectedContainerColor = Color.White.copy(alpha = 0.09f),
                                unselectedContainerColor = Color.Transparent,
                                selectedTextColor = Paper,
                                unselectedTextColor = Paper.copy(alpha = 0.64f),
                                selectedIconColor = Color(0xFF9ADAC1),
                                unselectedIconColor = Paper.copy(alpha = 0.5f),
                            ),
                        )
                    }

                    Spacer(Modifier.size(16.dp))

                    SyncPill(online = online, pending = state.pendingWrites, onDark = true)

                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = "Search",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        selected = section == AppSection.SEARCH,
                        onClick = { openSection(AppSection.SEARCH) },
                        colors = drawerItemColors(),
                    )
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = "Settings",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        selected = section == AppSection.SETTINGS,
                        onClick = { openSection(AppSection.SETTINGS) },
                        colors = drawerItemColors(),
                    )

                    Spacer(Modifier.size(8.dp))

                    Text(
                        text = user.email.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Paper.copy(alpha = 0.52f),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = "Sign out",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onSignOut()
                        },
                        modifier = Modifier.testTag("sign-out"),
                        colors = drawerItemColors(),
                    )
                }
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            BrandMark(size = 30.dp, fontSize = 18.sp)
                            Spacer(Modifier.width(9.dp))
                            Text(
                                text = "Noteit",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Open navigation")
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
                            Icon(Icons.Outlined.Search, contentDescription = "Search")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    bottomSections.forEach { entry ->
                        NavigationBarItem(
                            selected = section == entry.section && selectedTagId == null,
                            onClick = { openSection(entry.section) },
                            icon = {
                                Icon(
                                    imageVector = entry.icon,
                                    contentDescription = entry.section.label,
                                )
                            },
                            label = { Text(entry.section.label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        )
                    }
                    NavigationBarItem(
                        selected = false,
                        onClick = { scope.launch { drawerState.open() } },
                        icon = {
                            Icon(
                                imageVector = Icons.Outlined.Menu,
                                contentDescription = "More navigation",
                            )
                        },
                        label = { Text("More") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                    )
                }
            },
            floatingActionButton = {
                FloatingActionButton(
                    onClick = { showCapture = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.testTag("capture-fab"),
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Quick capture")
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
private fun drawerItemColors() = NavigationDrawerItemDefaults.colors(
    selectedContainerColor = Color.White.copy(alpha = 0.09f),
    unselectedContainerColor = Color.Transparent,
    selectedTextColor = Paper,
    unselectedTextColor = Paper.copy(alpha = 0.64f),
    selectedIconColor = Color(0xFF9ADAC1),
    unselectedIconColor = Paper.copy(alpha = 0.5f),
)

@Composable
private fun SyncPill(online: Boolean, pending: Boolean, onDark: Boolean = false) {
    val label: String
    val color: Color
    when {
        online && !pending -> {
            label = "Synced"
            color = if (onDark) Color(0xFF9ADAC1) else MaterialTheme.colorScheme.primary
        }
        online && pending -> {
            label = "Saving…"
            color = if (onDark) Color(0xFFE5C37C) else MaterialTheme.colorScheme.tertiary
        }
        !online && pending -> {
            label = "Pending"
            color = if (onDark) Color(0xFFE5C37C) else MaterialTheme.colorScheme.tertiary
        }
        else -> {
            label = "Offline"
            color = if (onDark) Color(0xFFE7A29A) else MaterialTheme.colorScheme.error
        }
    }
    Surface(
        color = if (onDark) Color.White.copy(alpha = 0.06f) else color.copy(alpha = 0.12f),
        shape = MaterialTheme.shapes.small,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .background(color, RoundedCornerShape(50)),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
            )
        }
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

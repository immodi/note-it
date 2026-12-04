package com.immodi.noteit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.immodi.noteit.auth.GoogleAuthConfig
import com.immodi.noteit.auth.signInWithGoogle
import com.immodi.noteit.ui.theme.Star
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.DateFormat
import java.util.Date
import java.util.UUID

private data class NoteRow(
    val id: String,
    val title: String,
    val content: String,
    val type: String,
    val stage: String,
    val isStarred: Boolean,
    val createdAt: Timestamp?,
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
        HomeScreen(auth, current)
    }
}

@Composable
private fun AuthScreen(auth: FirebaseAuth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var createMode by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                if (createMode) {
                    auth.createUserWithEmailAndPassword(email.trim(), password).await()
                } else {
                    auth.signInWithEmailAndPassword(email.trim(), password).await()
                }
            } catch (exception: Exception) {
                error = exception.message ?: "Authentication failed."
            } finally {
                busy = false
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 28.dp, vertical = 44.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(10.dp),
                        ),
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Noteit",
                    style = MaterialTheme.typography.headlineMedium,
                )
            }

            Spacer(Modifier.height(18.dp))
            Text(
                text = if (createMode) "Create your account" else "Welcome back",
                style = MaterialTheme.typography.headlineLarge,
            )
            Text(
                text = if (createMode) {
                    "Your notes are private to your account."
                } else {
                    "Sign in to pick up where you left off."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )

            error?.let {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            Button(
                onClick = { submit() },
                enabled = !busy && email.isNotBlank() && password.length >= 6,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (busy) "Please wait…"
                    else if (createMode) "Create account"
                    else "Sign in",
                )
            }

            if (GoogleAuthConfig.WEB_CLIENT_ID.isNotBlank()) {
                Button(
                    onClick = {
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                signInWithGoogle(context, auth)
                            } catch (exception: Exception) {
                                error = exception.message ?: "Google sign-in failed."
                            } finally {
                                busy = false
                            }
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Continue with Google")
                }
            }

            TextButton(
                onClick = {
                    createMode = !createMode
                    error = null
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (createMode) "Already have an account? Sign in"
                    else "New here? Create an account",
                )
            }

            Text(
                text = "Capture now. Make sense of it later.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(auth: FirebaseAuth, user: FirebaseUser) {
    val notes = remember { mutableStateListOf<NoteRow>() }
    var loading by remember { mutableStateOf(true) }
    var showCapture by remember { mutableStateOf(false) }

    DisposableEffect(user.uid) {
        val registration = FirebaseFirestore.getInstance()
            .collection("users")
            .document(user.uid)
            .collection("notes")
            .addSnapshotListener { snapshot, _ ->
                loading = false
                if (snapshot == null) return@addSnapshotListener
                val rows = snapshot.documents.mapNotNull { document ->
                    if (document.getTimestamp("deletedAt") != null) return@mapNotNull null
                    val stage = document.getString("stage") ?: "filed"
                    if (stage == "archived") return@mapNotNull null
                    NoteRow(
                        id = document.id,
                        title = document.getString("title").orEmpty(),
                        content = document.getString("content").orEmpty(),
                        type = document.getString("type") ?: "note",
                        stage = stage,
                        isStarred = document.getBoolean("isStarred") == true,
                        createdAt = document.getTimestamp("createdAt"),
                    )
                }
                notes.clear()
                notes.addAll(
                    rows.sortedWith(
                        compareByDescending<NoteRow> { it.createdAt?.toDate()?.time ?: 0L },
                    ),
                )
            }
        onDispose { registration.remove() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Noteit",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    TextButton(onClick = { auth.signOut() }) {
                        Text("Sign out")
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCapture = true }) {
                Icon(Icons.Default.Add, contentDescription = "Quick capture")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Inbox",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = user.email.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when {
                loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }

                notes.isEmpty() -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Your Inbox is clear",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = "Tap + to capture a thought.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(notes, key = { it.id }) { note ->
                        NoteCard(note)
                    }
                }
            }
        }
    }

    if (showCapture) {
        CaptureDialog(
            uid = user.uid,
            onDismiss = { showCapture = false },
            onSaved = { showCapture = false },
        )
    }
}

@Composable
private fun NoteCard(note: NoteRow) {
    val title = note.title.ifBlank {
        note.content.lineSequence().firstOrNull { it.isNotBlank() }
            ?.replace(Regex("^#+\\s*"), "")
            ?.take(80)
            ?: "Untitled"
    }
    val excerpt = note.content
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(160)

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (note.isStarred) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = "Starred",
                        tint = Star,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (excerpt.isNotBlank() && excerpt != title) {
                Text(
                    text = excerpt,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50),
                ) {
                    Text(
                        text = note.type.replace('_', ' ').uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = note.stage,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                note.createdAt?.toDate()?.let { date ->
                    Text(
                        text = DateFormat.getDateTimeInstance(
                            DateFormat.MEDIUM,
                            DateFormat.SHORT,
                        ).format(Date(date.time)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CaptureDialog(
    uid: String,
    onDismiss: () -> Unit,
    onSaved: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var content by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Quick capture") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("A thought, a link, something to remember…") },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = content.isNotBlank() && !saving,
                onClick = {
                    saving = true
                    error = null
                    scope.launch {
                        try {
                            createNote(uid, content.trim())
                            onSaved()
                        } catch (exception: Exception) {
                            error = exception.message ?: "Could not save."
                        } finally {
                            saving = false
                        }
                    }
                },
            ) {
                Text(if (saving) "Saving…" else "Capture")
            }
        },
        dismissButton = {
            TextButton(
                enabled = !saving,
                onClick = onDismiss,
            ) {
                Text("Cancel")
            }
        },
    )
}

private suspend fun createNote(uid: String, content: String) {
    val reference = FirebaseFirestore.getInstance()
        .collection("users")
        .document(uid)
        .collection("notes")
        .document(UUID.randomUUID().toString())

    reference.set(
        mapOf<String, Any?>(
            "title" to "",
            "content" to content,
            "type" to "note",
            "tags" to emptyList<String>(),
            "linkedNoteIds" to emptyList<String>(),
            "status" to null,
            "url" to null,
            "dailyDate" to null,
            "stage" to "inbox",
            "isStarred" to false,
            "deletedAt" to null,
            "resurfacedAt" to null,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
        ),
    ).await()
}

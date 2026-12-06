package com.immodi.noteit.ui.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.immodi.noteit.auth.linkWithGoogle
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun SettingsScreen(
    user: FirebaseUser,
    state: NotesUiState,
    viewModel: NotesViewModel,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { FirebaseAuth.getInstance() }
    var days by rememberSaveable { mutableStateOf(state.preferences.resurfaceDays.toString()) }
    var saved by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var googleLinked by remember(user.uid) {
        mutableStateOf(user.providerData.any { it.providerId == "google.com" })
    }
    var passwordLinked by remember(user.uid) {
        mutableStateOf(user.providerData.any { it.providerId == "password" })
    }
    var newPassword by rememberSaveable { mutableStateOf("") }
    var linkMessage by remember { mutableStateOf<String?>(null) }
    var linkError by remember { mutableStateOf<String?>(null) }
    var linking by remember { mutableStateOf(false) }

    LaunchedEffect(state.preferences.resurfaceDays) {
        days = state.preferences.resurfaceDays.toString()
    }

    fun connectGoogle() {
        if (linking) return
        linking = true
        linkError = null
        linkMessage = null
        scope.launch {
            try {
                linkWithGoogle(context, auth)
                googleLinked = true
                linkMessage = "Google sign-in is now linked."
            } catch (exception: Exception) {
                linkError = exception.message ?: "Could not link Google."
            } finally {
                linking = false
            }
        }
    }

    fun connectPassword() {
        if (linking) return
        val email = user.email
        if (email.isNullOrBlank()) {
            linkError = "This account has no email address."
            return
        }
        if (newPassword.length < 6) {
            linkError = "Use at least 6 characters."
            return
        }
        linking = true
        linkError = null
        linkMessage = null
        scope.launch {
            try {
                val credential = EmailAuthProvider.getCredential(email, newPassword)
                val current = auth.currentUser ?: error("You must be signed in.")
                current.linkWithCredential(credential).await()
                passwordLinked = true
                newPassword = ""
                linkMessage = "Password sign-in is now linked."
            } catch (exception: Exception) {
                linkError = exception.message ?: "Could not link password."
            } finally {
                linking = false
            }
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            ScreenHeader(
                eyebrow = "Preferences",
                title = "Settings",
                subtitle = "A few quiet controls. Nothing more than needed.",
            )
        }

        item {
            SettingsCard(
                title = "Resurfacing",
                body = "Show old Inbox notes after they have been sitting for a while. Dismissed suggestions stay quiet for seven days.",
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = days,
                        onValueChange = {
                            days = it
                            saved = false
                        },
                        label = { Text("Days in Inbox") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val value = days.toIntOrNull()
                            if (value == null || value !in 1..365) {
                                error = "Choose a number between 1 and 365."
                                return@Button
                            }
                            error = null
                            viewModel.updatePreferences(value)
                            saved = true
                        },
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                    ) {
                        Text("Save")
                    }
                }
                if (saved) {
                    Text(
                        text = "Preference saved.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }

        item {
            SettingsCard(
                title = "Account",
                body = user.email.orEmpty(),
            ) {
                AccountLinkRow(
                    label = "Google",
                    linked = googleLinked,
                    actionLabel = "Link Google",
                    enabled = !linking,
                    onLink = { connectGoogle() },
                )

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Email and password",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = if (passwordLinked) "Linked" else "Not linked",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!passwordLinked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = newPassword,
                                onValueChange = { newPassword = it },
                                label = { Text("New password") },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                ),
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                enabled = !linking && newPassword.length >= 6,
                                onClick = { connectPassword() },
                            ) {
                                Text("Link password")
                            }
                        }
                    }
                }

                linkMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                linkError?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                Spacer(Modifier.height(4.dp))
                TextButton(
                    onClick = onSignOut,
                    contentPadding = PaddingValues(horizontal = 0.dp),
                ) {
                    Text(
                        text = "Log out",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }

        item {
            SettingsCard(
                title = "Data",
                body = "Noteit has no account deletion. Your notes live in your own Firebase project and can be removed directly from Firestore if ever needed.",
            )
        }
    }
}

@Composable
private fun AccountLinkRow(
    label: String,
    linked: Boolean,
    actionLabel: String,
    enabled: Boolean,
    onLink: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = if (linked) "Linked" else "Not linked",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!linked) {
            TextButton(
                enabled = enabled,
                onClick = onLink,
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun SettingsCard(
    title: String,
    body: String,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

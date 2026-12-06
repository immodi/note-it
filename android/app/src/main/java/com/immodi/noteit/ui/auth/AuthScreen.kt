package com.immodi.noteit.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.immodi.noteit.auth.GoogleAuthConfig
import com.immodi.noteit.auth.signInWithGoogle
import com.immodi.noteit.ui.components.BrandMark
import com.immodi.noteit.ui.components.StatusBarAppearance
import com.immodi.noteit.ui.theme.Paper
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@Composable
fun AuthScreen(auth: FirebaseAuth) {
    StatusBarAppearance(lightIcons = true)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var createMode by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }

    fun submit() {
        if (busy) return
        busy = true
        error = null
        info = null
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

    fun resetPassword() {
        if (busy) return
        val target = email.trim()
        if (target.isBlank()) {
            error = "Enter your email first."
            return
        }
        busy = true
        error = null
        info = null
        scope.launch {
            try {
                auth.sendPasswordResetEmail(target).await()
                info = "Password reset email sent to $target."
            } catch (exception: Exception) {
                error = exception.message ?: "Could not send the reset email."
            } finally {
                busy = false
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            bottomStart = 32.dp,
                            bottomEnd = 32.dp,
                        ),
                    )
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1C2A25), Color(0xFF111A17)),
                        ),
                    )
                    .padding(horizontal = 28.dp, vertical = 38.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        BrandMark(size = 44.dp, fontSize = 25.sp)
                        Spacer(Modifier.width(11.dp))
                        Text(
                            text = "Noteit",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Paper,
                        )
                    }

                    Text(
                        text = "PERSONAL KNOWLEDGE, QUIETLY KEPT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.6.sp,
                        ),
                        color = Color(0xFF9ADAC1),
                    )

                    Text(
                        text = "Capture now.\nMake sense of it later.",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontSize = 38.sp,
                            lineHeight = 40.sp,
                            letterSpacing = (-0.7).sp,
                        ),
                        color = Paper,
                    )

                    Text(
                        text = "A calm place for everything you want to remember. It works offline and keeps both of your devices in step.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Paper.copy(alpha = 0.7f),
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (createMode) "Create your account" else "Welcome back",
                    style = MaterialTheme.typography.headlineMedium,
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
                    enabled = !busy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth-email"),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    enabled = !busy,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth-password"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        enabled = !busy,
                        onClick = { resetPassword() },
                    ) {
                        Text(
                            text = "Forgot password?",
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }

                error?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                info?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                Button(
                    onClick = { submit() },
                    enabled = !busy && email.isNotBlank() && password.length >= 6,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("auth-submit"),
                ) {
                    Text(
                        if (busy) "Please wait…"
                        else if (createMode) "Create account"
                        else "Sign in",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                if (GoogleAuthConfig.WEB_CLIENT_ID.isNotBlank()) {
                    OutlinedButton(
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
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(21.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "G",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Spacer(Modifier.width(9.dp))
                        Text("Continue with Google")
                    }
                }

                TextButton(
                    onClick = {
                        createMode = !createMode
                        error = null
                        info = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("auth-toggle"),
                ) {
                    Text(
                        if (createMode) "Already have an account? Sign in"
                        else "New here? Create an account",
                        style = MaterialTheme.typography.labelMedium,
                    )
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Markdown · offline-first · yours",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

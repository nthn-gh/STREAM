package com.tech.stream.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tech.stream.data.supabase.supabase
import com.tech.stream.ui.components.ScreenHeader
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.*
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch
import com.tech.stream.ui.theme.StreamShapes

@Composable
fun ForgotPasswordScreen(
    onNavigateBack: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var isSuccess by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current

    // The button and the keyboard's Done key run the same check and the same send.
    fun submit() {
        if (isLoading) return
        if (email.isBlank()) {
            errorMessage = "Please enter your email"
            return
        }
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            errorMessage = "Please enter a valid email"
            return
        }
        scope.launch {
            isLoading = true
            try {
                supabase.auth.resetPasswordForEmail(email)
                isSuccess = true
            } catch (e: Exception) {
                errorMessage = "Could not send reset email. Check your address."
            } finally {
                isLoading = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        // ── Header ─────────────────────────────────────────────
        ScreenHeader(
            title = "Reset Password",
            subtitle = "We'll send you a reset link",
            onBack = onNavigateBack
        )

        Spacer(modifier = Modifier.height(32.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (!isSuccess) {
                // ── Email Input ────────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = StreamShapes.Large,
                    colors = CardDefaults.cardColors(containerColor = White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Enter your account email and we'll send you a link to reset your password.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate600,
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = {
                                email = it
                                errorMessage = null
                            },
                            label = { Text("Email address") },
                            leadingIcon = {
                                Icon(StreamIcons.Email, contentDescription = null,
                                    tint = Slate400)
                            },
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    submit()
                                }
                            ),
                            singleLine = true,
                            isError = errorMessage != null,
                            supportingText = errorMessage?.let {
                                { Text(it, color = ErrorRedText) }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = StreamShapes.Small,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryBlueSolid,
                                unfocusedBorderColor = Slate500
                            )
                        )
                    }
                }

                // ── Send Button ────────────────────────────────
                Button(
                    onClick = { submit() },
                    enabled = !isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = StreamShapes.Medium,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(StreamIcons.Send, contentDescription = null,
                            tint = White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Send Reset Link", color = White,
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelLarge)
                    }
                }

            } else {
                // ── Success State ──────────────────────────────
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = StreamShapes.Large,
                    colors = CardDefaults.cardColors(containerColor = White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(SuccessGreenLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                StreamIcons.EmailRead,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Text(
                            text = "Check Your Email",
                            style = MaterialTheme.typography.titleLarge,
                            color = Slate900,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "We sent a password reset link to\n$email",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Slate600,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = "Didn't receive it? Check your spam folder or try again.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = StreamShapes.Medium,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlueSolid)
                ) {
                    Text("Back to Login", color = White,
                        fontWeight = FontWeight.SemiBold,
                        style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
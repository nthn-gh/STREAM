package com.tech.stream.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.AuthUiState
import com.tech.stream.viewmodel.AuthViewModel
import com.tech.stream.ui.theme.StreamShapes

@Composable
fun LoginScreen(
    onLoginSuccess: (String) -> Unit,             // ✅ receives role string
    onForgotPassword: () -> Unit = {},
    onRegister: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel()
) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()

    LaunchedEffect(authState.isLoggedIn) {
        if (authState.isLoggedIn) {
            onLoginSuccess(authState.userRole ?: "patient")   // ✅ passes role
        }
    }

    LoginContent(
        authState = authState,
        onSignIn = { email, password ->
            authViewModel.clearError()
            authViewModel.signIn(email, password)
        },
        onForgotPassword = onForgotPassword,
        onRegister = onRegister
    )
}

/** The sign-in form with its state passed in (no logic moved), so it can be rendered and tested. */
@Composable
internal fun LoginContent(
    authState: AuthUiState,
    onSignIn: (email: String, password: String) -> Unit,
    onForgotPassword: () -> Unit,
    onRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    // The button and the keyboard's Done key share one rule, so Done never submits a form the button would refuse.
    val canSubmit = email.isNotBlank() && password.isNotBlank() && !authState.isLoading
    val submit = { onSignIn(email.trim(), password) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            Spacer(modifier = Modifier.height(64.dp))

            Text(
                text = "STREAM",
                style = MaterialTheme.typography.displayLarge,
                color = PrimaryBlueText,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "AI Telerehabilitation",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(48.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = StreamShapes.Large,
                colors = CardDefaults.cardColors(containerColor = White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Welcome back",
                        style = MaterialTheme.typography.titleLarge,
                        color = Slate900
                    )
                    Text(
                        text = "Sign in to your account",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email address") },
                        leadingIcon = {
                            Icon(StreamIcons.Email,
                                contentDescription = null, tint = Slate400)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Next) }
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = StreamShapes.Small,
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = {
                            Icon(StreamIcons.Lock,
                                contentDescription = null, tint = Slate400)
                        },
                        trailingIcon = {
                            PasswordVisibilityToggle(
                                visible = passwordVisible,
                                onToggle = { passwordVisible = !passwordVisible }
                            )
                        },
                        visualTransformation = if (passwordVisible)
                            VisualTransformation.None
                        else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { if (canSubmit) submit() }
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = StreamShapes.Small,
                        singleLine = true
                    )

                    authState.error?.let { error ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = ErrorRedLight
                            ),
                            shape = StreamShapes.Chip
                        ) {
                            Text(
                                text = error,
                                color = ErrorRedText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = submit,
                        enabled = canSubmit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = StreamShapes.Small,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PrimaryBlueSolid
                        )
                    ) {
                        if (authState.isLoading) {
                            CircularProgressIndicator(
                                color = White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Sign In",
                                style = MaterialTheme.typography.labelLarge,
                                color = White
                            )
                        }
                    }

                    TextButton(
                        onClick = onForgotPassword,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Forgot your password?",
                            style = MaterialTheme.typography.bodySmall,
                            color = PrimaryBlueText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // The sentence and the Register button share a row; at large text they do not fit side by side
            // (the button's word was breaking letter by letter), so the button goes under the sentence.
            val noAccount: @Composable () -> Unit = {
                Text(
                    text = "Don't have an account? ",
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600
                )
            }
            val registerButton: @Composable () -> Unit = {
                TextButton(
                    onClick = onRegister,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(
                        text = "Register",
                        style = MaterialTheme.typography.bodySmall,
                        color = PrimaryBlueText,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (isLargeText()) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    noAccount()
                    registerButton()
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    noAccount()
                    registerButton()
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "STREAM • AI Telerehabilitation Platform",
                style = MaterialTheme.typography.labelSmall, // caption
                color = TextSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}
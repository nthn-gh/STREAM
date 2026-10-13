package com.tech.stream.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.UserRole
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.AuthViewModel

@Composable
fun RegisterScreen(
    role: String,                                // ✅ from nav arg — always correct
    onNavigateBack: () -> Unit,
    onRegistrationComplete: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val registerState by authViewModel.registerState.collectAsStateWithLifecycle()

    // Parse role from nav arg — guaranteed non-null
    val selectedRole = remember(role) {
        when (role.uppercase()) {
            "THERAPIST" -> UserRole.THERAPIST
            else -> UserRole.PATIENT
        }
    }

    // Account fields
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }

    // Patient fields → public.patients
    var age by remember { mutableStateOf("") }
    var strokeType by remember { mutableStateOf("") }
    var condition by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    // Therapist fields → public.therapist_profiles
    var clinicName by remember { mutableStateOf("") }
    var licenseNumber by remember { mutableStateOf("") }

    val passwordsMatch = password == confirmPassword || confirmPassword.isEmpty()
    val isFormValid = fullName.isNotBlank()
            && email.isNotBlank()
            && password.length >= 8
            && password == confirmPassword

    LaunchedEffect(registerState.isSuccess) {
        if (registerState.isSuccess) {
            authViewModel.clearRegisterState()
            onRegistrationComplete()
        }
    }

    val roleLabel = when (selectedRole) {
        UserRole.PATIENT -> "Patient"
        UserRole.THERAPIST -> "Therapist"
        else -> "User"
    }

    val roleColor = when (selectedRole) {
        UserRole.PATIENT -> PrimaryBlueText
        UserRole.THERAPIST -> Teal500
        else -> Slate400
    }
    val roleBg = when (selectedRole) {
        UserRole.PATIENT -> Blue50
        UserRole.THERAPIST -> Color(0xFFE0F7FA)
        else -> Slate100
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {

        // ── Header ─────────────────────────────────────────────
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(PrimaryBlue, Color(0xFF0284C7))
                    )
                )
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f))
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = White
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(SuccessGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(2.dp)
                            .background(White.copy(alpha = 0.8f))
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "2",
                            style = MaterialTheme.typography.labelSmall,
                            color = PrimaryBlueText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Create Account",
                            style = MaterialTheme.typography.headlineSmall,
                            color = White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Step 2 of 2 — Your details",
                            style = MaterialTheme.typography.bodySmall,
                            color = White.copy(alpha = 0.8f)
                        )
                    }
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = White.copy(alpha = 0.2f)
                        )
                    ) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(
                                horizontal = 14.dp, vertical = 6.dp
                            )
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        // ── Account Details ────────────────────────────────────
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Text(
                text = "Account Details",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full name") },
                        leadingIcon = {
                            Icon(Icons.Default.Person,
                                contentDescription = null, tint = Slate400)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlueSolid,
                            unfocusedBorderColor = Slate500
                        )
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email address") },
                        leadingIcon = {
                            Icon(Icons.Default.Email,
                                contentDescription = null, tint = Slate400)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlueSolid,
                            unfocusedBorderColor = Slate500
                        )
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock,
                                contentDescription = null, tint = Slate400)
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    if (passwordVisible) Icons.Default.VisibilityOff
                                    else Icons.Default.Visibility,
                                    contentDescription = null, tint = Slate400
                                )
                            }
                        },
                        visualTransformation = if (passwordVisible)
                            VisualTransformation.None
                        else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        isError = password.isNotEmpty() && password.length < 8,
                        supportingText = {
                            Text(
                                text = if (password.isNotEmpty() && password.length < 8)
                                    "At least 8 characters required"
                                else "Min. 8 characters",
                                color = if (password.isNotEmpty() && password.length < 8)
                                    ErrorRedText else Slate400
                            )
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlueSolid,
                            unfocusedBorderColor = Slate500
                        )
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm password") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock,
                                contentDescription = null, tint = Slate400)
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                confirmPasswordVisible = !confirmPasswordVisible
                            }) {
                                Icon(
                                    if (confirmPasswordVisible) Icons.Default.VisibilityOff
                                    else Icons.Default.Visibility,
                                    contentDescription = null, tint = Slate400
                                )
                            }
                        },
                        visualTransformation = if (confirmPasswordVisible)
                            VisualTransformation.None
                        else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = true,
                        isError = !passwordsMatch,
                        supportingText = {
                            if (!passwordsMatch) {
                                Text("Passwords do not match", color = ErrorRedText)
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PrimaryBlueSolid,
                            unfocusedBorderColor = Slate500,
                            errorBorderColor = ErrorRedText
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Role-Specific Fields — ALWAYS VISIBLE ──────────────
        Column(modifier = Modifier.padding(horizontal = 24.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = Slate200)
                Text(
                    text = "$roleLabel Profile",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Slate200)
            }

            Spacer(Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = White),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // ── Context hint ───────────────────────────
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(roleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                when (selectedRole) {
                                    UserRole.PATIENT -> Icons.Default.Accessibility
                                    UserRole.THERAPIST -> Icons.Default.MedicalServices
                                    else -> Icons.Default.Person
                                },
                                contentDescription = null,
                                tint = roleColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "$roleLabel Information",
                                style = MaterialTheme.typography.labelMedium,
                                color = roleColor,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (selectedRole) {
                                    UserRole.PATIENT ->
                                        "All fields are optional — helps personalise your exercise plan."
                                    UserRole.THERAPIST ->
                                        "All fields are optional — helps verify your professional account."
                                    else ->
                                        "All fields are optional."
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Slate500,
                                lineHeight = 16.sp
                            )
                        }
                    }

                    HorizontalDivider(color = Slate100)

                    // ── Patient fields → public.patients ───────
                    if (selectedRole == UserRole.PATIENT) {
                        ProfileField(
                            value = age,
                            onValueChange = { age = it },
                            label = "Age",
                            placeholder = "e.g. 45",
                            icon = Icons.Default.Cake
                        )
                        ProfileField(
                            value = strokeType,
                            onValueChange = { strokeType = it },
                            label = "Stroke type",
                            placeholder = "e.g. Ischaemic, Haemorrhagic",
                            icon = Icons.Default.MonitorHeart
                        )
                        ProfileField(
                            value = condition,
                            onValueChange = { condition = it },
                            label = "Condition / diagnosis",
                            placeholder = "e.g. Left-side weakness",
                            icon = Icons.Default.MedicalInformation
                        )
                        ProfileField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it },
                            label = "Invite Code (if your therapist gave you one)",
                            placeholder = "e.g. 7K3PQR",
                            icon = Icons.Default.VpnKey
                        )
                    }

                    // ── Therapist fields → public.therapist_profiles
                    if (selectedRole == UserRole.THERAPIST) {
                        ProfileField(
                            value = clinicName,
                            onValueChange = { clinicName = it },
                            label = "Clinic name",
                            placeholder = "e.g. St. Luke's Rehabilitation Center",
                            icon = Icons.Default.LocalHospital
                        )
                        ProfileField(
                            value = licenseNumber,
                            onValueChange = { licenseNumber = it },
                            label = "License / PRC number",
                            placeholder = "e.g. PT-12345",
                            icon = Icons.Default.Badge
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // ── Error ──────────────────────────────────────────────
        registerState.error?.let { error ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                colors = CardDefaults.cardColors(containerColor = ErrorRedLight),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = error,
                    color = ErrorRedText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(16.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        // ── Complete Registration Button ───────────────────────
        Button(
            onClick = {
                authViewModel.saveRegisterStep1(
                    email = email.trim(),
                    password = password,
                    fullName = fullName.trim()
                )
                authViewModel.saveRegisterRole(selectedRole)
                when (selectedRole) {
                    UserRole.PATIENT ->
                        authViewModel.savePatientFields(age, strokeType, condition, inviteCode)
                    UserRole.THERAPIST ->
                        authViewModel.saveTherapistFields(clinicName, licenseNumber)
                    else -> { }
                }
                authViewModel.completeRegistration()
            },
            enabled = isFormValid && !registerState.isLoading,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = SuccessGreenSolid,
                disabledContainerColor = Slate200
            )
        ) {
            if (registerState.isLoading) {
                CircularProgressIndicator(
                    color = White,
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp
                )
            } else {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (isFormValid) White else TextSecondary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Complete Registration",
                    color = if (isFormValid) White else TextSecondary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Already have an account? Go back and sign in.",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(32.dp))
    }
}
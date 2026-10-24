package com.tech.stream.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.UserRole
import com.tech.stream.ui.components.HeaderBackButton
import com.tech.stream.ui.components.isLargeText
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.AuthViewModel
import com.tech.stream.viewmodel.RegisterUiState
import com.tech.stream.ui.theme.StreamShapes

@Composable
fun RegisterScreen(
    role: String,                                // ✅ from nav arg — always correct
    onNavigateBack: () -> Unit,
    onRegistrationComplete: () -> Unit,
    authViewModel: AuthViewModel = viewModel()
) {
    val registerState by authViewModel.registerState.collectAsStateWithLifecycle()

    LaunchedEffect(registerState.isSuccess) {
        if (registerState.isSuccess) {
            authViewModel.clearRegisterState()
            onRegistrationComplete()
        }
    }

    RegisterContent(
        role = role,
        registerState = registerState,
        onNavigateBack = onNavigateBack,
        onSubmit = { form ->
            authViewModel.saveRegisterStep1(
                email = form.email,
                password = form.password,
                fullName = form.fullName
            )
            authViewModel.saveRegisterRole(form.role)
            when (form.role) {
                UserRole.PATIENT ->
                    authViewModel.savePatientFields(form.age, form.strokeType, form.condition, form.inviteCode)
                UserRole.THERAPIST ->
                    authViewModel.saveTherapistFields(form.clinicName, form.licenseNumber)
                else -> { }
            }
            authViewModel.completeRegistration()
        }
    )
}

/** What the registration form holds when it is submitted (already trimmed where the screen trims it). */
internal data class RegisterForm(
    val role: UserRole,
    val fullName: String,
    val email: String,
    val password: String,
    val age: String,
    val strokeType: String,
    val condition: String,
    val inviteCode: String,
    val clinicName: String,
    val licenseNumber: String
)

/** The registration form with its state passed in (no logic moved), so it can be rendered and tested. */
@Composable
internal fun RegisterContent(
    role: String,
    registerState: RegisterUiState,
    onNavigateBack: () -> Unit,
    onSubmit: (RegisterForm) -> Unit
) {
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

    val focusManager = LocalFocusManager.current
    val canSubmit = isFormValid && !registerState.isLoading

    // The button and the keyboard's Done key share this, and Done only gets here when the button is enabled.
    val submit = {
        onSubmit(
            RegisterForm(
                role = selectedRole,
                fullName = fullName.trim(),
                email = email.trim(),
                password = password,
                age = age,
                strokeType = strokeType,
                condition = condition,
                inviteCode = inviteCode,
                clinicName = clinicName,
                licenseNumber = licenseNumber
            )
        )
    }
    val moveNext = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Next) })
    val submitOnDone = KeyboardActions(onDone = { if (canSubmit) submit() })

    val roleLabel = when (selectedRole) {
        UserRole.PATIENT -> "Patient"
        UserRole.THERAPIST -> "Therapist"
        else -> "User"
    }

    val roleColor = when (selectedRole) {
        UserRole.PATIENT -> PrimaryBlueText
        UserRole.THERAPIST -> TealText
        else -> TextSecondary
    }
    val roleBg = when (selectedRole) {
        UserRole.PATIENT -> Blue50
        UserRole.THERAPIST -> Teal100
        else -> Slate100
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {

        // ── Header ─────────────────────────────────────────────
        // The numbered step circles grow with the text size, or the digit is clipped at large text.
        val stepSize = 24.dp * LocalDensity.current.fontScale.coerceIn(1f, 2f)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(PrimaryBlueSolid)
                .padding(24.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                HeaderBackButton(onClick = onNavigateBack)

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(stepSize)
                            .clip(CircleShape)
                            .background(White),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            StreamIcons.Check,
                            contentDescription = null,
                            tint = PrimaryBlueText,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(32.dp)
                            .height(2.dp)
                            .background(White)
                    )
                    Box(
                        modifier = Modifier
                            .size(stepSize)
                            .clip(CircleShape)
                            .background(White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "2",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlueText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // The role chip sits beside the title; at large text there is no room for it there, so it goes below.
                val title: @Composable (Modifier) -> Unit = { titleModifier ->
                    Column(modifier = titleModifier) {
                        Text(
                            text = "Create Account",
                            style = MaterialTheme.typography.headlineSmall,
                            color = White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Step 2 of 2 — Your details",
                            style = MaterialTheme.typography.bodySmall,
                            color = White
                        )
                    }
                }
                val roleChip: @Composable () -> Unit = {
                    Card(
                        shape = StreamShapes.Large,
                        colors = CardDefaults.cardColors(
                            containerColor = OnHeaderScrim
                        )
                    ) {
                        Text(
                            text = roleLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(
                                horizontal = 16.dp, vertical = 8.dp
                            )
                        )
                    }
                }
                if (isLargeText()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        title(Modifier)
                        roleChip()
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        title(Modifier.weight(1f))
                        roleChip()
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
                shape = StreamShapes.Large,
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
                            Icon(StreamIcons.Person,
                                contentDescription = null, tint = Slate400)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = moveNext,
                        modifier = Modifier.fillMaxWidth(),
                        shape = StreamShapes.Small,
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
                            Icon(StreamIcons.Email,
                                contentDescription = null, tint = Slate400)
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = moveNext,
                        modifier = Modifier.fillMaxWidth(),
                        shape = StreamShapes.Small,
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
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = moveNext,
                        modifier = Modifier.fillMaxWidth(),
                        shape = StreamShapes.Small,
                        singleLine = true,
                        isError = password.isNotEmpty() && password.length < 8,
                        supportingText = {
                            Text(
                                text = if (password.isNotEmpty() && password.length < 8)
                                    "At least 8 characters required"
                                else "Min. 8 characters",
                                color = if (password.isNotEmpty() && password.length < 8)
                                    ErrorRedText else TextSecondary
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
                            Icon(StreamIcons.Lock,
                                contentDescription = null, tint = Slate400)
                        },
                        trailingIcon = {
                            PasswordVisibilityToggle(
                                visible = confirmPasswordVisible,
                                onToggle = { confirmPasswordVisible = !confirmPasswordVisible }
                            )
                        },
                        visualTransformation = if (confirmPasswordVisible)
                            VisualTransformation.None
                        else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = moveNext,
                        modifier = Modifier.fillMaxWidth(),
                        shape = StreamShapes.Small,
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
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = Slate200)
            }

            Spacer(Modifier.height(12.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = StreamShapes.Large,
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
                                    UserRole.PATIENT -> StreamIcons.Accessibility
                                    UserRole.THERAPIST -> StreamIcons.Clinician
                                    else -> StreamIcons.Person
                                },
                                contentDescription = null,
                                tint = roleColor,
                                modifier = Modifier.size(20.dp)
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
                                style = MaterialTheme.typography.bodySmall,
                                color = Slate500,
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
                            icon = StreamIcons.Birthday,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Number,
                                imeAction = ImeAction.Next
                            ),
                            keyboardActions = moveNext
                        )
                        ProfileField(
                            value = strokeType,
                            onValueChange = { strokeType = it },
                            label = "Stroke type",
                            placeholder = "e.g. Ischaemic, Haemorrhagic",
                            icon = StreamIcons.Activity,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = moveNext
                        )
                        ProfileField(
                            value = condition,
                            onValueChange = { condition = it },
                            label = "Condition / diagnosis",
                            placeholder = "e.g. Left-side weakness",
                            icon = StreamIcons.MedicalInfo,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = moveNext
                        )
                        ProfileField(
                            value = inviteCode,
                            onValueChange = { inviteCode = it },
                            label = "Invite Code (if your therapist gave you one)",
                            placeholder = "e.g. 7K3PQR",
                            icon = StreamIcons.Key,
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = submitOnDone
                        )
                    }

                    // ── Therapist fields → public.therapist_profiles
                    if (selectedRole == UserRole.THERAPIST) {
                        ProfileField(
                            value = clinicName,
                            onValueChange = { clinicName = it },
                            label = "Clinic name",
                            placeholder = "e.g. St. Luke's Rehabilitation Center",
                            icon = StreamIcons.Hospital,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            keyboardActions = moveNext
                        )
                        ProfileField(
                            value = licenseNumber,
                            onValueChange = { licenseNumber = it },
                            label = "License / PRC number",
                            placeholder = "e.g. PT-12345",
                            icon = StreamIcons.IdCard,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = submitOnDone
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
                shape = StreamShapes.Small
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
            onClick = submit,
            enabled = canSubmit,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .height(56.dp),
            shape = StreamShapes.Medium,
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
                    StreamIcons.CheckCircle,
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
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(32.dp))
    }
}
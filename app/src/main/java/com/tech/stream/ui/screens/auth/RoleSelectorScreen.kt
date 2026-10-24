package com.tech.stream.ui.screens.auth

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.data.model.UserRole
import com.tech.stream.ui.components.HeaderBackButton
import com.tech.stream.ui.icons.StreamIcons
import com.tech.stream.ui.theme.*
import com.tech.stream.viewmodel.AuthViewModel
import com.tech.stream.ui.theme.StreamShapes


@Composable
fun RoleSelectorScreen(
    onNavigateBack: () -> Unit,
    onRoleSelected: (UserRole) -> Unit,          // ✅ passes role back
    authViewModel: AuthViewModel = viewModel()
) {
    var selectedRole by remember { mutableStateOf<UserRole?>(null) }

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
                        Text(
                            "1",
                            style = MaterialTheme.typography.labelMedium,
                            color = PrimaryBlueText,
                            fontWeight = FontWeight.Bold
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
                            .background(OnHeaderScrim),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "2",
                            style = MaterialTheme.typography.labelMedium,
                            color = White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column {
                    Text(
                        text = "Welcome to STREAM",
                        style = MaterialTheme.typography.headlineSmall,
                        color = White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Step 1 of 2 — Choose your role",
                        style = MaterialTheme.typography.bodySmall,
                        color = White
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = "How will you use STREAM?",
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(start = 28.dp, bottom = 8.dp)
        )

        // ── Role Cards ─────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RolePickerCard(
                title = "Patient",
                subtitle = "I'm doing rehabilitation exercises",
                description = "Track your recovery, follow your exercise plan, and monitor your progress.",
                icon = StreamIcons.Accessibility,
                iconColor = PrimaryBlue,
                bgColor = Blue50,
                isSelected = selectedRole == UserRole.PATIENT,
                onClick = { selectedRole = UserRole.PATIENT }
            )

            RolePickerCard(
                title = "Therapist",
                subtitle = "I'm managing patient rehabilitation",
                description = "Monitor patients, assign exercise plans, and review session data.",
                icon = StreamIcons.Clinician,
                iconColor = TealText,
                bgColor = Teal100,
                isSelected = selectedRole == UserRole.THERAPIST,
                onClick = { selectedRole = UserRole.THERAPIST }
            )
        }

        Spacer(Modifier.weight(1f))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    selectedRole?.let { role ->
                        authViewModel.saveRegisterRole(role)
                        onRoleSelected(role)                  // ✅ passes role to AppNavigation
                    }
                },
                enabled = selectedRole != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = StreamShapes.Medium,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PrimaryBlueSolid,
                    disabledContainerColor = Slate200
                )
            ) {
                Text(
                    text = if (selectedRole != null)
                        "Continue as ${
                            selectedRole!!.name
                                .lowercase()
                                .replaceFirstChar { it.uppercase() }
                        }"
                    else "Select a role to continue",
                    color = if (selectedRole != null) White else TextSecondary,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelLarge
                )
                if (selectedRole != null) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        StreamIcons.ArrowForward,
                        contentDescription = null,
                        tint = White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Text(
                text = "You can update this later in your profile",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ── Role Picker Card ──────────────────────────────────────────────────
@Composable
fun RolePickerCard(
    title: String,
    subtitle: String,
    description: String,
    icon: ImageVector,
    iconColor: Color,
    bgColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) PrimaryBlue else Slate200,
        animationSpec = tween(200),
        label = "border"
    )
    val cardBg by animateColorAsState(
        targetValue = if (isSelected) Blue50 else White,
        animationSpec = tween(200),
        label = "bg"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = borderColor,
                shape = StreamShapes.Large
            )
            .clickable { onClick() },
        shape = StreamShapes.Large,
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 4.dp else 1.dp
        )
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(bgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Slate900,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = PrimaryBlueText,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Slate600,
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(PrimaryBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        StreamIcons.Check,
                        contentDescription = null,
                        tint = White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

// ── Profile Field — shared with RegisterScreen ────────────────────────
@Composable
fun ProfileField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: ImageVector,
    keyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder, color = TextSecondary) },
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = Slate400)
        },
        modifier = Modifier.fillMaxWidth(),
        shape = StreamShapes.Small,
        singleLine = true,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = PrimaryBlueSolid,
            unfocusedBorderColor = Slate500
        )
    )
}
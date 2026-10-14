package com.tech.stream.ui.screens.patient

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tech.stream.BuildConfig
import com.tech.stream.R
import com.tech.stream.ui.components.ButtonVariant
import com.tech.stream.ui.components.ChipColors
import com.tech.stream.ui.components.ConfirmDialog
import com.tech.stream.ui.components.HeaderBackButton
import com.tech.stream.ui.components.HeaderSurface
import com.tech.stream.ui.components.InfoRow
import com.tech.stream.ui.components.NavRow
import com.tech.stream.ui.components.SectionCard
import com.tech.stream.ui.components.StatCardRow
import com.tech.stream.ui.components.StatItem
import com.tech.stream.ui.components.StreamButton
import com.tech.stream.ui.theme.Blue50
import com.tech.stream.ui.theme.OnHeaderScrim
import com.tech.stream.ui.theme.PrimaryBlueText
import com.tech.stream.ui.theme.Slate100
import com.tech.stream.ui.theme.Slate50
import com.tech.stream.ui.theme.Spacing
import com.tech.stream.ui.theme.StreamShapes
import com.tech.stream.ui.theme.SuccessGreenLight
import com.tech.stream.ui.theme.SuccessGreenText
import com.tech.stream.ui.theme.WarningOrangeLight
import com.tech.stream.ui.theme.WarningOrangeText
import com.tech.stream.ui.theme.White
import com.tech.stream.viewmodel.AuthViewModel
import com.tech.stream.viewmodel.PatientViewModel
import com.tech.stream.ui.components.InlineMessage

@Composable
fun ProfileScreen(
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit,
    onSettingsScreen: () -> Unit = {},
    onHelpScreen: () -> Unit = {},
    authViewModel: AuthViewModel = viewModel(),
    patientViewModel: PatientViewModel = viewModel()
) {
    val authState by authViewModel.authState.collectAsStateWithLifecycle()
    val patientState by patientViewModel.state.collectAsStateWithLifecycle()
    val profile = patientState.profile

    ProfileContent(
        name = profile?.name?.takeIf { it.isNotBlank() } ?: authState.userEmail?.substringBefore("@"),
        email = authState.userEmail,
        status = profile?.status?.takeIf { it.isNotBlank() }
            ?.replace("_", " ")
            ?.replaceFirstChar { it.uppercase() },
        totalSessions = profile?.totalSessions,
        adherenceRate = profile?.adherenceRate,
        avgAccuracy = profile?.avgAccuracy,
        loadError = if (profile == null) patientState.error else null,
        onRetry = { patientViewModel.loadPatientData(forceRefresh = true) },
        onNavigateBack = onNavigateBack,
        onSignOut = onSignOut,
        onSettings = onSettingsScreen,
        onHelp = onHelpScreen
    )
}

/**
 * The profile page with its data passed in. Anything that is not known is left out or shown as a
 * dash: no invented name, email or "Active" status (audit F-21). The version is the app's own.
 */
@Composable
internal fun ProfileContent(
    name: String?,
    email: String?,
    status: String?,
    totalSessions: Int?,
    adherenceRate: Int?,
    avgAccuracy: Double?,
    onNavigateBack: () -> Unit,
    onSignOut: () -> Unit,
    onSettings: () -> Unit,
    onHelp: () -> Unit,
    /** Why the profile could not be loaded, or null. Shown with Try again; a dash means "not known". */
    loadError: String? = null,
    onRetry: () -> Unit = {}
) {
    var showSignOutDialog by remember { mutableStateOf(false) }
    val unknown = "—"

    if (showSignOutDialog) {
        ConfirmDialog(
            icon = Icons.AutoMirrored.Filled.Logout,
            title = stringResource(R.string.sign_out_title),
            message = stringResource(R.string.sign_out_message),
            confirmLabel = stringResource(R.string.home_sign_out),
            onConfirm = {
                showSignOutDialog = false
                onSignOut()
            },
            onDismiss = { showSignOutDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Slate50)
            .verticalScroll(rememberScrollState())
    ) {
        HeaderSurface {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeaderBackButton(onClick = onNavigateBack)
                    Text(
                        text = stringResource(R.string.nav_profile),
                        style = MaterialTheme.typography.titleMedium,
                        color = White,
                        modifier = Modifier.semantics { heading() }
                    )
                    // balances the back button so the title stays centred
                    Box(modifier = Modifier.size(40.dp))
                }

                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = null,
                        tint = White,
                        modifier = Modifier.size(44.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (name != null) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.titleLarge,
                            color = White,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (email != null) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodySmall,
                            color = White,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Card(
                    shape = StreamShapes.Large,
                    colors = CardDefaults.cardColors(containerColor = OnHeaderScrim)
                ) {
                    Text(
                        text = stringResource(R.string.profile_role_patient),
                        style = MaterialTheme.typography.labelMedium,
                        color = White,
                        modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm)
                    )
                }
            }
        }

        if (loadError != null) {
            Spacer(modifier = Modifier.height(Spacing.lg))
            InlineMessage(message = loadError)
            StreamButton(
                text = stringResource(R.string.action_try_again),
                onClick = onRetry,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.lg),
                variant = ButtonVariant.Tertiary
            )
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        StatCardRow(
            items = listOf(
                StatItem(totalSessions?.toString() ?: unknown, stringResource(R.string.stat_sessions), Icons.Default.FitnessCenter, PrimaryBlueText, Blue50),
                StatItem(adherenceRate?.let { "$it%" } ?: unknown, stringResource(R.string.stat_plan_followed), Icons.Default.TaskAlt, SuccessGreenText, SuccessGreenLight),
                StatItem(avgAccuracy?.let { "${it.toInt()}%" } ?: unknown, stringResource(R.string.stat_movement_score), Icons.AutoMirrored.Filled.TrendingUp, WarningOrangeText, WarningOrangeLight)
            ),
            modifier = Modifier.padding(horizontal = Spacing.lg)
        )

        Spacer(modifier = Modifier.height(Spacing.lg))

        if (email != null || name != null || status != null) {
            SectionCard(title = stringResource(R.string.profile_account_title)) {
                val rows = buildList<@Composable () -> Unit> {
                    if (email != null) add { InfoRow(Icons.Default.Email, ChipColors.Info, stringResource(R.string.profile_email), email) }
                    if (name != null) add { InfoRow(Icons.Default.Person, ChipColors.Info, stringResource(R.string.profile_name), name) }
                    if (status != null) add { InfoRow(Icons.Default.Shield, ChipColors.Success, stringResource(R.string.profile_status), status) }
                }
                rows.forEachIndexed { index, row ->
                    row()
                    if (index < rows.lastIndex) HorizontalDivider(color = Slate100)
                }
            }
            Spacer(modifier = Modifier.height(Spacing.lg))
        }

        SectionCard(title = stringResource(R.string.about_title)) {
            InfoRow(
                icon = Icons.Default.Info,
                iconColors = ChipColors.Neutral,
                label = stringResource(R.string.about_app_version),
                value = BuildConfig.VERSION_NAME
            )
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        SectionCard(title = stringResource(R.string.support_title)) {
            NavRow(Icons.Default.Settings, ChipColors.Neutral, stringResource(R.string.support_settings), onSettings)
            HorizontalDivider(color = Slate100)
            NavRow(Icons.AutoMirrored.Filled.Help, ChipColors.Neutral, stringResource(R.string.support_help), onHelp)
        }

        Spacer(modifier = Modifier.height(Spacing.lg))

        StreamButton(
            text = stringResource(R.string.home_sign_out),
            onClick = { showSignOutDialog = true },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg),
            variant = ButtonVariant.DestructiveQuiet,
            icon = Icons.AutoMirrored.Filled.Logout
        )

        Spacer(modifier = Modifier.height(Spacing.xxl))
    }
}

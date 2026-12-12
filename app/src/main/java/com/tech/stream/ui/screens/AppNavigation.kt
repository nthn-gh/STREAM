package com.tech.stream.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tech.stream.ui.loader.StartupLoaderScreen
import com.tech.stream.ui.screens.auth.EmailVerificationScreen
import com.tech.stream.ui.screens.auth.ForgotPasswordScreen
import com.tech.stream.ui.screens.auth.LoginScreen
import com.tech.stream.ui.screens.auth.RegisterScreen
import com.tech.stream.ui.screens.auth.RoleSelectorScreen
import com.tech.stream.ui.screens.onboarding.OnboardingScreen
import com.tech.stream.ui.screens.patient.CaregiverModeScreen
import com.tech.stream.ui.screens.patient.ConversationScreen
import com.tech.stream.ui.screens.patient.ExercisesScreen
import com.tech.stream.ui.screens.patient.HelpScreen
import com.tech.stream.ui.screens.patient.NotificationsScreen
import com.tech.stream.ui.screens.patient.PatientHomeScreen
import com.tech.stream.ui.screens.patient.ProfileScreen
import com.tech.stream.ui.screens.patient.ProgressScreen
import com.tech.stream.ui.screens.patient.SettingsScreen
import com.tech.stream.ui.screens.session.ExerciseDetailScreen
import com.tech.stream.ui.screens.session.ExerciseSessionScreen
import com.tech.stream.ui.screens.session.SessionSummaryScreen
import com.tech.stream.ui.screens.therapist.PatientDetailScreen
import com.tech.stream.ui.screens.therapist.TherapistHomeScreen
import com.tech.stream.viewmodel.AuthViewModel
import com.tech.stream.viewmodel.ExerciseSessionViewModel
import com.tech.stream.viewmodel.PatientViewModel
import com.tech.stream.viewmodel.SessionViewModel

@Composable
fun AppNavigation(
    startDestination: String = NavRoutes.AUTH_GATE
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val authViewModel: AuthViewModel = viewModel()
    val patientViewModel: PatientViewModel = viewModel()
    val sessionViewModel: SessionViewModel = viewModel()
    val exerciseSessionViewModel: ExerciseSessionViewModel = viewModel()
    val authState by authViewModel.authState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(NavRoutes.AUTH_GATE) {
            // The splash: the STREAM logo loader, driven by the real saved-sign-in restore. It plays its
            // completion (or error) animation once the restore ends, then hands over here to navigate.
            StartupLoaderScreen(
                progress = authState.restoreProgress,
                restoring = authState.isRestoring,
                failed = authState.restoreFailed,
                onDone = {
                    val destination = when {
                        authState.requiresEmailVerification -> NavRoutes.EMAIL_VERIFICATION
                        authState.isLoggedIn && authState.userRole == "therapist" -> NavRoutes.THERAPIST_HOME
                        authState.isLoggedIn -> NavRoutes.PATIENT_HOME
                        else -> NavRoutes.LOGIN
                    }

                    navController.navigate(destination) {
                        popUpTo(NavRoutes.AUTH_GATE) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        composable(NavRoutes.LOGIN) {
            LaunchedEffect(authState.requiresEmailVerification) {
                if (authState.requiresEmailVerification) {
                    navController.navigate(NavRoutes.EMAIL_VERIFICATION)
                }
            }

            LoginScreen(
                onLoginSuccess = { role ->
                    val destination = if (role == "therapist") NavRoutes.THERAPIST_HOME else NavRoutes.PATIENT_HOME
                    navController.navigate(destination) {
                        popUpTo(NavRoutes.LOGIN) { inclusive = true }
                    }
                },
                onForgotPassword = { navController.navigate(NavRoutes.FORGOT_PASSWORD) },
                onRegister = { navController.navigate(NavRoutes.ROLE_SETUP) },
                authViewModel = authViewModel
            )
        }

        composable(NavRoutes.EMAIL_VERIFICATION) {
            EmailVerificationScreen(
                onVerified = {
                    val destination = if (authState.userRole == "therapist") NavRoutes.THERAPIST_HOME else NavRoutes.PATIENT_HOME
                    navController.navigate(destination) {
                        popUpTo(NavRoutes.EMAIL_VERIFICATION) { inclusive = true }
                    }
                },
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }

        composable(
            route = NavRoutes.PATIENT_DETAIL,
            arguments = listOf(navArgument("patientId") { type = NavType.StringType })
        ) { backStackEntry ->
            val patientId = backStackEntry.arguments?.getString("patientId") ?: ""
            PatientDetailScreen(
                patientId = patientId,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(NavRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(NavRoutes.ROLE_SETUP) {
            RoleSelectorScreen(
                onNavigateBack = { navController.popBackStack() },
                onRoleSelected = { role ->
                    authViewModel.saveRegisterRole(role)
                    navController.navigate(NavRoutes.register(role.name))
                },
                authViewModel = authViewModel
            )
        }

        composable(
            route = NavRoutes.REGISTER,
            arguments = listOf(navArgument("role") { type = NavType.StringType })
        ) { backStackEntry ->
            val roleArg = backStackEntry.arguments?.getString("role") ?: "PATIENT"
            RegisterScreen(
                role = roleArg,
                onNavigateBack = { navController.popBackStack() },
                onRegistrationComplete = {
                    navController.navigate(NavRoutes.EMAIL_VERIFICATION) {
                        popUpTo(NavRoutes.LOGIN) { inclusive = false }
                    }
                },
                authViewModel = authViewModel
            )
        }

        composable(NavRoutes.PATIENT_HOME) {
            PatientHomeScreen(
                onStartExercise = { assignedExercise ->
                    navController.navigate(NavRoutes.exerciseDetail(assignedExercise.planExerciseId))
                },
                onExercisesScreen = { navController.navigate(NavRoutes.EXERCISES) },
                onProgressScreen = {
                    sessionViewModel.setPatientId(patientViewModel.getPatientId())
                    navController.navigate(NavRoutes.PROGRESS)
                },
                onProfileScreen = { navController.navigate(NavRoutes.PROFILE) },
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onNotificationsScreen = { navController.navigate(NavRoutes.NOTIFICATIONS) },
                onCaregiverModeScreen = { navController.navigate(NavRoutes.CAREGIVER_MODE) },
                onHelpScreen = { navController.navigate(NavRoutes.HELP) },
                onMessagesScreen = { navController.navigate(NavRoutes.CONVERSATION) },
                patientViewModel = patientViewModel
            )
        }

        composable(NavRoutes.EXERCISES) {
            ExercisesScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenExercise = { assignedExercise ->
                    navController.navigate(NavRoutes.exerciseDetail(assignedExercise.planExerciseId))
                },
                onMessages = { navController.navigate(NavRoutes.CONVERSATION) },
                patientViewModel = patientViewModel
            )
        }

        composable(
            route = NavRoutes.EXERCISE_DETAIL,
            arguments = listOf(navArgument("planExerciseId") { type = NavType.StringType })
        ) { backStackEntry ->
            val planExerciseId = backStackEntry.arguments?.getString("planExerciseId") ?: ""
            ExerciseDetailScreen(
                planExerciseId = planExerciseId,
                onNavigateBack = { navController.popBackStack() },
                onStartSession = { assignedExercise, replayOptedIn, videoOptedIn ->
                    val patientId = patientViewModel.getPatientId()
                    if (patientId != null) {
                        exerciseSessionViewModel.clearSession()
                        exerciseSessionViewModel.startSession(context, patientId, assignedExercise,
                            replayOptedIn = replayOptedIn, videoOptedIn = videoOptedIn)
                        navController.navigate(NavRoutes.EXERCISE_SESSION)
                    }
                },
                patientViewModel = patientViewModel
            )
        }

        composable(NavRoutes.EXERCISE_SESSION) {
            ExerciseSessionScreen(
                onNavigateBack = { navController.popBackStack() },
                onSessionEnd = {
                    patientViewModel.loadPatientData()
                    navController.navigate(NavRoutes.SESSION_SUMMARY) {
                        popUpTo(NavRoutes.EXERCISE_SESSION) { inclusive = true }
                    }
                },
                sessionViewModel = exerciseSessionViewModel
            )
        }

        composable(NavRoutes.SESSION_SUMMARY) {
            val currentPlanExerciseId = exerciseSessionViewModel.uiState.collectAsStateWithLifecycle().value.planExerciseId
            val assignedExercises = patientViewModel.getAssignedExercises()
            val currentIndex = assignedExercises.indexOfFirst { it.planExerciseId == currentPlanExerciseId }
            val nextExercise = if (currentIndex >= 0) assignedExercises.getOrNull(currentIndex + 1) else null

            SessionSummaryScreen(
                onDone = {
                    exerciseSessionViewModel.clearSession()
                    patientViewModel.loadPatientData()
                    navController.navigate(NavRoutes.PATIENT_HOME) {
                        popUpTo(NavRoutes.PATIENT_HOME) { inclusive = false }
                    }
                },
                onRetry = {
                    val currentExercise = assignedExercises.getOrNull(currentIndex)
                    val patientId = patientViewModel.getPatientId()
                    if (currentExercise != null && patientId != null) {
                        exerciseSessionViewModel.clearSession()
                        exerciseSessionViewModel.startSession(context, patientId, currentExercise)
                        navController.navigate(NavRoutes.EXERCISE_SESSION) {
                            popUpTo(NavRoutes.SESSION_SUMMARY) { inclusive = true }
                        }
                    }
                },
                onNextExercise = nextExercise?.let { exercise ->
                    {
                        val patientId = patientViewModel.getPatientId()
                        if (patientId != null) {
                            exerciseSessionViewModel.clearSession()
                            exerciseSessionViewModel.startSession(context, patientId, exercise)
                            navController.navigate(NavRoutes.EXERCISE_SESSION) {
                                popUpTo(NavRoutes.SESSION_SUMMARY) { inclusive = true }
                            }
                        }
                    }
                },
                sessionViewModel = exerciseSessionViewModel
            )
        }

        composable(NavRoutes.PROGRESS) {
            sessionViewModel.setPatientId(patientViewModel.getPatientId())
            ProgressScreen(
                onNavigateBack = { navController.popBackStack() },
                onOpenExercises = { navController.navigate(NavRoutes.EXERCISES) },
                sessionViewModel = sessionViewModel
            )
        }

        composable(NavRoutes.PROFILE) {
            ProfileScreen(
                onNavigateBack = { navController.popBackStack() },
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onSettingsScreen = { navController.navigate(NavRoutes.SETTINGS) },
                onHelpScreen = { navController.navigate(NavRoutes.HELP) },
                authViewModel = authViewModel
            )
        }

        composable(NavRoutes.CONVERSATION) {
            ConversationScreen(
                therapist = patientViewModel.state.collectAsStateWithLifecycle().value.therapist,
                onNavigateBack = { navController.popBackStack() },
                onOpenHelp = { navController.navigate(NavRoutes.HELP) },
                onRetry = { patientViewModel.loadPatientData(forceRefresh = true) }
            )
        }

        composable(NavRoutes.NOTIFICATIONS) {
            NotificationsScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(NavRoutes.CAREGIVER_MODE) {
            CaregiverModeScreen(
                onNavigateBack = { navController.popBackStack() },
                onStartSupervised = { navController.navigate(NavRoutes.EXERCISES) }
            )
        }

        composable(NavRoutes.SETTINGS) {
            SettingsScreen(onNavigateBack = { navController.popBackStack() })
        }

        composable(NavRoutes.HELP) {
            HelpScreen(
                onNavigateBack = { navController.popBackStack() },
                onMessageTherapist = { navController.navigate(NavRoutes.CONVERSATION) }
            )
        }

        composable(NavRoutes.THERAPIST_HOME) {
            TherapistHomeScreen(
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onPatientClick = { patientId ->
                    navController.navigate(NavRoutes.patientDetail(patientId))
                }
            )
        }
    }
}

package com.tech.stream.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.tech.stream.ui.screens.auth.ForgotPasswordScreen
import com.tech.stream.ui.screens.auth.LoginScreen
import com.tech.stream.ui.screens.auth.RegisterScreen
import com.tech.stream.ui.screens.auth.RoleSelectorScreen
import com.tech.stream.ui.screens.onboarding.OnboardingScreen
import com.tech.stream.ui.screens.patient.*
import com.tech.stream.ui.screens.session.ExerciseDetailScreen
import com.tech.stream.ui.screens.session.ExerciseSessionScreen
import com.tech.stream.ui.screens.session.SessionSummaryScreen
import com.tech.stream.ui.screens.therapist.TherapistHomeScreen
import com.tech.stream.viewmodel.AuthViewModel
import com.tech.stream.ui.screens.therapist.PatientDetailScreen

@Composable
fun AppNavigation(
    startDestination: String = NavRoutes.ONBOARDING
) {
    val navController = rememberNavController()
    val authViewModel: AuthViewModel = viewModel()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {

        // ── Onboarding ─────────────────────────────────────────
        composable(NavRoutes.ONBOARDING) {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(NavRoutes.ONBOARDING) { inclusive = true }
                    }
                }
            )
        }

        // ── Login ──────────────────────────────────────────────
        composable(NavRoutes.LOGIN) {
            LoginScreen(
                onLoginSuccess = { role ->
                    val destination = if (role == "therapist")
                        NavRoutes.THERAPIST_HOME
                    else
                        NavRoutes.PATIENT_HOME
                    navController.navigate(destination) {
                        popUpTo(NavRoutes.LOGIN) { inclusive = true }
                    }
                },
                onForgotPassword = {
                    navController.navigate(NavRoutes.FORGOT_PASSWORD)
                },
                onRegister = {
                    navController.navigate(NavRoutes.ROLE_SETUP)
                },
                authViewModel = authViewModel
            )
        }

        // ── Patient Detail ─────────────────────────────────────────
        composable(
            route = NavRoutes.PATIENT_DETAIL,
            arguments = listOf(
                navArgument("patientId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val patientId = backStackEntry.arguments?.getString("patientId") ?: ""
            PatientDetailScreen(
                patientId = patientId,
                onNavigateBack = { navController.popBackStack() }
            )
        }
        // ── Forgot Password ────────────────────────────────────
        composable(NavRoutes.FORGOT_PASSWORD) {
            ForgotPasswordScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // ── Register Step 1 — Pick Role ────────────────────────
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

        // ── Register Step 2 — Fill Details ─────────────────────────
        composable(
            route = NavRoutes.REGISTER,
            arguments = listOf(
                navArgument("role") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val roleArg = backStackEntry.arguments?.getString("role") ?: "PATIENT"
            RegisterScreen(
                role = roleArg,
                onNavigateBack = { navController.popBackStack() },
                onRegistrationComplete = {
                    // ✅ Route to correct home based on role
                    val destination = if (roleArg.uppercase() == "THERAPIST")
                        NavRoutes.THERAPIST_HOME
                    else
                        NavRoutes.PATIENT_HOME
                    navController.navigate(destination) {
                        popUpTo(NavRoutes.LOGIN) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }

        // ── Patient Home ───────────────────────────────────────
        composable(NavRoutes.PATIENT_HOME) {
            PatientHomeScreen(
                onStartExercise = {
                    navController.navigate(NavRoutes.exerciseDetail("Elbow Flexion", ""))
                },
                onProgressScreen = { navController.navigate(NavRoutes.PROGRESS) },
                onProfileScreen = { navController.navigate(NavRoutes.PROFILE) },
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // ── Therapist Home ─────────────────────────────────────
        composable(NavRoutes.THERAPIST_HOME) {
            TherapistHomeScreen(
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                onPatientClick = { patientId ->
                    navController.navigate(NavRoutes.patientDetail(patientId))  // ✅ now wired
                }
            )
        }

        // ── Exercise Detail ────────────────────────────────────
        composable(
            route = NavRoutes.EXERCISE_DETAIL,
            arguments = listOf(
                navArgument("exerciseName") { type = NavType.StringType },
                navArgument("exerciseId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val exerciseName = backStackEntry.arguments?.getString("exerciseName") ?: "Exercise"
            val exerciseId = backStackEntry.arguments?.getString("exerciseId") ?: ""
            ExerciseDetailScreen(
                exerciseName = exerciseName,
                exerciseId = exerciseId,
                onNavigateBack = { navController.popBackStack() },
                onStartSession = { name, id ->
                    navController.navigate(NavRoutes.exerciseSession(name, id))
                }
            )
        }

        // ── Exercise Session ───────────────────────────────────
        composable(
            route = NavRoutes.EXERCISE_SESSION,
            arguments = listOf(
                navArgument("exerciseName") { type = NavType.StringType },
                navArgument("exerciseId") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val exerciseName = backStackEntry.arguments
                ?.getString("exerciseName") ?: "Elbow Flexion"
            ExerciseSessionScreen(
                exerciseName = exerciseName,
                onNavigateBack = { navController.popBackStack() },
                onSessionEnd = { reps, duration ->
                    navController.navigate(
                        NavRoutes.sessionSummary(reps, duration, exerciseName)
                    ) {
                        popUpTo(NavRoutes.EXERCISE_SESSION) { inclusive = true }
                    }
                }
            )
        }

        // ── Session Summary ────────────────────────────────────
        composable(
            route = NavRoutes.SESSION_SUMMARY,
            arguments = listOf(
                navArgument("reps") { type = NavType.IntType },
                navArgument("duration") { type = NavType.IntType },
                navArgument("exerciseName") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val reps = backStackEntry.arguments?.getInt("reps") ?: 0
            val duration = backStackEntry.arguments?.getInt("duration") ?: 0
            val exerciseName = backStackEntry.arguments?.getString("exerciseName") ?: "Exercise"
            SessionSummaryScreen(
                repsCompleted = reps,
                durationSeconds = duration,
                exerciseName = exerciseName,
                onDone = {
                    navController.navigate(NavRoutes.PATIENT_HOME) {
                        popUpTo(NavRoutes.PATIENT_HOME) { inclusive = false }
                    }
                },
                onRetry = {
                    navController.navigate(NavRoutes.exerciseSession(exerciseName, "")) {
                        popUpTo(NavRoutes.SESSION_SUMMARY) { inclusive = true }
                    }
                }
            )
        }

        // ── Progress ───────────────────────────────────────────
        composable(NavRoutes.PROGRESS) {
            ProgressScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── Profile ────────────────────────────────────────────
        composable(NavRoutes.PROFILE) {
            ProfileScreen(
                onNavigateBack = { navController.popBackStack() },
                onSignOut = {
                    authViewModel.signOut()
                    navController.navigate(NavRoutes.LOGIN) {
                        popUpTo(0) { inclusive = true }
                    }
                },
                authViewModel = authViewModel
            )
        }

        // ── Messages ───────────────────────────────────────────
        composable(NavRoutes.MESSAGES) {
            MessagesScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── Notifications ──────────────────────────────────────
        composable(NavRoutes.NOTIFICATIONS) {
            NotificationsScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── Caregiver Mode ─────────────────────────────────────
        composable(NavRoutes.CAREGIVER_MODE) {
            CaregiverModeScreen(
                onNavigateBack = { navController.popBackStack() },
                onStartSupervised = {
                    navController.navigate(NavRoutes.exerciseDetail("Elbow Flexion", ""))
                }
            )
        }

        // ── Settings ───────────────────────────────────────────
        composable(NavRoutes.SETTINGS) {
            SettingsScreen(onNavigateBack = { navController.popBackStack() })
        }

        // ── Help ───────────────────────────────────────────────
        composable(NavRoutes.HELP) {
            HelpScreen(onNavigateBack = { navController.popBackStack() })
        }

    }
}
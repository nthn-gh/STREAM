package com.tech.stream.ui.screens

import android.net.Uri

object NavRoutes {
    const val AUTH_GATE = "auth_gate"
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"
    const val ROLE_SETUP = "role_setup"
    const val REGISTER = "register/{role}"
    const val EMAIL_VERIFICATION = "email_verification"
    const val PATIENT_HOME = "patient_home"
    const val EXERCISES = "exercises"
    const val EXERCISE_DETAIL = "exercise_detail/{planExerciseId}"
    const val EXERCISE_SESSION = "exercise_session"
    const val SESSION_SUMMARY = "session_summary"
    const val PROGRESS = "progress"
    const val PROFILE = "profile"
    const val CONVERSATION = "conversation"
    const val MESSAGES = CONVERSATION
    const val NOTIFICATIONS = "notifications"
    const val CAREGIVER_MODE = "caregiver_mode"
    const val SETTINGS = "settings"
    const val HELP = "help"

    const val THERAPIST_HOME = "therapist_home"

    const val PATIENT_DETAIL = "patient_detail/{patientId}"
    fun patientDetail(patientId: String) = "patient_detail/$patientId"
    fun register(role: String) = "register/$role"

    fun exerciseDetail(planExerciseId: String) = "exercise_detail/${Uri.encode(planExerciseId)}"
}

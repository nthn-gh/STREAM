package com.tech.stream.navigation

object NavRoutes {
    const val ONBOARDING = "onboarding"
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"
    const val ROLE_SETUP = "role_setup"
    const val REGISTER = "register/{role}"             // ✅ role as nav arg
    const val PATIENT_HOME = "patient_home"
    const val EXERCISE_DETAIL = "exercise_detail/{exerciseName}/{exerciseId}"
    const val EXERCISE_SESSION = "exercise_session/{exerciseName}/{exerciseId}"
    const val SESSION_SUMMARY = "session_summary/{reps}/{duration}/{exerciseName}"
    const val PROGRESS = "progress"
    const val PROFILE = "profile"
    const val MESSAGES = "messages"
    const val NOTIFICATIONS = "notifications"
    const val CAREGIVER_MODE = "caregiver_mode"
    const val SETTINGS = "settings"
    const val HELP = "help"

    const val THERAPIST_HOME = "therapist_home"    // ✅ ADD this line

    const val PATIENT_DETAIL = "patient_detail/{patientId}"        // ✅ ADD
    fun patientDetail(patientId: String) = "patient_detail/$patientId"  // ✅ ADD
    fun register(role: String) = "register/$role"      // ✅ helper

    fun exerciseDetail(exerciseName: String, exerciseId: String) =
        "exercise_detail/$exerciseName/$exerciseId"
    fun exerciseSession(exerciseName: String, exerciseId: String) =
        "exercise_session/$exerciseName/$exerciseId"
    fun sessionSummary(reps: Int, duration: Int, exerciseName: String) =
        "session_summary/$reps/$duration/$exerciseName"
}
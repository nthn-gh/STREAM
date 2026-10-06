package com.tech.stream.viewmodel

import com.tech.stream.data.model.TherapistContact

/**
 * Where the patient's "message my therapist" path stands. Only [Ready] carries
 * an id that may be used as a message receiver.
 */
sealed interface PatientTherapistState {
    /** Not resolved yet (patient data still loading). */
    data object Loading : PatientTherapistState

    /** The patient has no therapist linked (patients.therapist_id is null). */
    data object NotAssigned : PatientTherapistState

    /** A therapist is linked but could not be resolved (lookup failed or came back empty). */
    data object Unavailable : PatientTherapistState

    data class Ready(val userId: String, val name: String) : PatientTherapistState
}

/**
 * Keeps a resolved [PatientTherapistState.Ready] across a refresh/failure, so a transient
 * reload doesn't knock an already-working conversation back to Loading/Unavailable.
 */
fun PatientTherapistState.unlessReady(replacement: PatientTherapistState): PatientTherapistState =
    if (this is PatientTherapistState.Ready) this else replacement

/** Name shown in the conversation header; never fabricated. */
fun PatientTherapistState.displayName(): String =
    (this as? PatientTherapistState.Ready)?.name?.takeIf { it.isNotBlank() } ?: DEFAULT_THERAPIST_LABEL

const val DEFAULT_THERAPIST_LABEL = "Your therapist"

/**
 * Maps the patient's assignment and the `get_my_therapist()` result onto a [PatientTherapistState].
 *
 *  - no therapist linked                   -> [PatientTherapistState.NotAssigned] (lookup is ignored)
 *  - lookup failed                         -> [PatientTherapistState.Unavailable]
 *  - lookup returned nothing / blank id    -> [PatientTherapistState.Unavailable]
 *  - lookup returned a therapist           -> [PatientTherapistState.Ready]
 */
fun resolveTherapistState(
    hasTherapistAssigned: Boolean,
    lookup: Result<TherapistContact?>
): PatientTherapistState {
    if (!hasTherapistAssigned) return PatientTherapistState.NotAssigned
    val contact = lookup.getOrNull()
    if (contact == null || contact.userId.isBlank()) return PatientTherapistState.Unavailable
    return PatientTherapistState.Ready(userId = contact.userId, name = contact.fullName.trim())
}

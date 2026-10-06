package com.tech.stream.viewmodel

import com.tech.stream.data.model.TherapistContact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class PatientTherapistStateTest {

    private val contact = TherapistContact(userId = "a7414d01-f028-43e1-8c3c-8c4042818e2b", fullName = "Dr. Test")

    @Test
    fun noTherapistLinkedIsNotAssigned() {
        val state = resolveTherapistState(hasTherapistAssigned = false, lookup = Result.success(null))
        assertSame(PatientTherapistState.NotAssigned, state)
    }

    @Test
    fun noTherapistLinkedIsNotAssignedEvenIfLookupFailed() {
        val state = resolveTherapistState(hasTherapistAssigned = false, lookup = Result.failure(RuntimeException("boom")))
        assertSame(PatientTherapistState.NotAssigned, state)
    }

    @Test
    fun linkedButLookupFailedIsUnavailable() {
        val state = resolveTherapistState(hasTherapistAssigned = true, lookup = Result.failure(RuntimeException("boom")))
        assertSame(PatientTherapistState.Unavailable, state)
    }

    @Test
    fun linkedButLookupEmptyIsUnavailable() {
        val state = resolveTherapistState(hasTherapistAssigned = true, lookup = Result.success(null))
        assertSame(PatientTherapistState.Unavailable, state)
    }

    @Test
    fun linkedButBlankUserIdIsUnavailable() {
        val state = resolveTherapistState(
            hasTherapistAssigned = true,
            lookup = Result.success(TherapistContact(userId = "  ", fullName = "Dr. Test"))
        )
        assertSame(PatientTherapistState.Unavailable, state)
    }

    @Test
    fun linkedAndResolvedIsReadyWithIdAndName() {
        val state = resolveTherapistState(hasTherapistAssigned = true, lookup = Result.success(contact))
        assertEquals(PatientTherapistState.Ready(userId = contact.userId, name = "Dr. Test"), state)
    }

    @Test
    fun readyTrimsTheName() {
        val state = resolveTherapistState(
            hasTherapistAssigned = true,
            lookup = Result.success(contact.copy(fullName = "  Dr. Test "))
        )
        assertEquals("Dr. Test", (state as PatientTherapistState.Ready).name)
    }

    @Test
    fun displayNameUsesRealNameOnlyWhenReady() {
        assertEquals("Dr. Test", PatientTherapistState.Ready("id", "Dr. Test").displayName())
        assertEquals(DEFAULT_THERAPIST_LABEL, PatientTherapistState.Ready("id", "").displayName())
        assertEquals(DEFAULT_THERAPIST_LABEL, PatientTherapistState.Loading.displayName())
        assertEquals(DEFAULT_THERAPIST_LABEL, PatientTherapistState.NotAssigned.displayName())
        assertEquals(DEFAULT_THERAPIST_LABEL, PatientTherapistState.Unavailable.displayName())
    }

    @Test
    fun unlessReadyKeepsAWorkingTherapistAcrossARefresh() {
        val ready = PatientTherapistState.Ready("id", "Dr. Test")
        assertSame(ready, ready.unlessReady(PatientTherapistState.Loading))
        assertSame(PatientTherapistState.Loading, PatientTherapistState.Unavailable.unlessReady(PatientTherapistState.Loading))
        assertSame(PatientTherapistState.Unavailable, PatientTherapistState.Loading.unlessReady(PatientTherapistState.Unavailable))
    }
}

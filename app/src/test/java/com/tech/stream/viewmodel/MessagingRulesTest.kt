package com.tech.stream.viewmodel

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessagingRulesTest {

    @Test
    fun sendsWithARealReceiverAndContent() {
        assertTrue(canSendMessage("a7414d01-f028-43e1-8c3c-8c4042818e2b", "Hello"))
    }

    @Test
    fun neverSendsToABlankReceiver() {
        assertFalse(canSendMessage("", "Hello"))
        assertFalse(canSendMessage("   ", "Hello"))
    }

    @Test
    fun neverSendsBlankContent() {
        assertFalse(canSendMessage("a7414d01-f028-43e1-8c3c-8c4042818e2b", ""))
        assertFalse(canSendMessage("a7414d01-f028-43e1-8c3c-8c4042818e2b", "  \n "))
    }

    @Test
    fun friendlyErrorsDoNotLeakRawDatabaseText() {
        listOf(MESSAGES_LOAD_ERROR, MESSAGES_SEND_ERROR).forEach {
            assertFalse(it.contains("uuid", ignoreCase = true))
            assertFalse(it.contains("22P02"))
            assertTrue(it.endsWith("Try again."))
        }
    }
}

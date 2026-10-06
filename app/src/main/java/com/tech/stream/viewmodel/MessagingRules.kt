package com.tech.stream.viewmodel

const val MESSAGES_LOAD_ERROR = "Couldn't load messages. Try again."
const val MESSAGES_SEND_ERROR = "Couldn't send your message. Try again."

/**
 * A message may only be sent with a real receiver id and non-blank content.
 * The receiver must come from [PatientTherapistState.Ready]; an empty or default id
 * must never reach the database.
 */
fun canSendMessage(receiverId: String, content: String): Boolean =
    receiverId.isNotBlank() && content.isNotBlank()

package com.tech.stream.data.supabase

import com.tech.stream.data.model.Message
import com.tech.stream.data.model.MessageInsert
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import io.github.jan.supabase.realtime.PostgresAction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class MessageRepository {

    suspend fun getMessages(
        currentUserId: String,
        otherUserId: String
    ): Result<List<Message>> {
        return try {
            val messages = supabase.from("messages")
                .select {
                    filter {
                        or {
                            and {
                                eq("sender_id", currentUserId)
                                eq("receiver_id", otherUserId)
                            }
                            and {
                                eq("sender_id", otherUserId)
                                eq("receiver_id", currentUserId)
                            }
                        }
                    }
                    order("created_at", Order.ASCENDING)
                }
                .decodeList<Message>()
            Result.success(messages)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        senderId: String,
        receiverId: String,
        content: String
    ): Result<Unit> {
        return try {
            supabase.from("messages").insert(
                MessageInsert(
                    senderId = senderId,
                    receiverId = receiverId,
                    content = content
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAsRead(messageId: String): Result<Unit> {
        return try {
            supabase.from("messages").update(
                mapOf("read_at" to java.time.Instant.now().toString())
            ) {
                filter { eq("id", messageId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
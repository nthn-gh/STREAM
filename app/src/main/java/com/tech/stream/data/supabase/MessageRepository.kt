package com.tech.stream.data.supabase

import com.tech.stream.data.model.Message
import com.tech.stream.data.model.MessageInsert
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.decodeRecord
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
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
    ): Result<Message> {
        return try {
            val inserted = supabase.from("messages").insert(
                MessageInsert(
                    senderId = senderId,
                    receiverId = receiverId,
                    content = content
                )
            ) {
                select()
            }.decodeSingle<Message>()
            Result.success(inserted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Creates (but does not subscribe) a Realtime channel that emits every new
     * message INSERTed where [currentUserId] is the receiver. The caller must
     * filter to the current conversation's other participant (a single
     * postgres_changes subscription only supports one equality filter, so
     * sender+receiver can't both be expressed server-side) and is responsible
     * for calling [subscribe] before collecting, and [unsubscribe] when done.
     */
    fun createIncomingMessageChannel(currentUserId: String): Pair<RealtimeChannel, Flow<Message>> {
        val channel = supabase.realtime.channel("messages-inbox-$currentUserId")
        val flow = channel.postgresChangeFlow<PostgresAction.Insert>(schema = "public") {
            table = "messages"
            filter("receiver_id", FilterOperator.EQ, currentUserId)
        }.map { it.decodeRecord<Message>() }
        return channel to flow
    }

    suspend fun subscribe(channel: RealtimeChannel) {
        channel.subscribe()
    }

    suspend fun unsubscribe(channel: RealtimeChannel) {
        supabase.realtime.removeChannel(channel)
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
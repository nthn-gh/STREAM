package com.tech.stream.data.supabase

import com.tech.stream.data.model.Notification
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Order

class NotificationRepository {

    suspend fun getNotifications(userId: String): Result<List<Notification>> {
        return try {
            val notifications = supabase.from("notifications")
                .select {
                    filter { eq("user_id", userId) }
                    order("created_at", Order.DESCENDING)
                    limit(50)
                }
                .decodeList<Notification>()
            Result.success(notifications)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAsRead(notificationId: String): Result<Unit> {
        return try {
            supabase.from("notifications").update(
                mapOf("read" to true)
            ) {
                filter { eq("id", notificationId) }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAllAsRead(userId: String): Result<Unit> {
        return try {
            supabase.from("notifications").update(
                mapOf("read" to true)
            ) {
                filter {
                    eq("user_id", userId)
                    eq("read", false)
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
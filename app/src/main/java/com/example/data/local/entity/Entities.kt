package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profiles")
data class UserProfileEntity(
    @PrimaryKey val id: String,
    val username: String,
    val handle: String,
    val avatarColor: Int,
    val bio: String,
    val ipAddress: String,
    val lastSeen: Long = System.currentTimeMillis(),
    val isCurrentUser: Boolean = false,
    val isOnline: Boolean = true
)

@Entity(tableName = "posts")
data class PostEntity(
    @PrimaryKey val id: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarColor: Int,
    val authorHandle: String,
    val content: String,
    val attachmentPath: String? = null,
    val attachmentName: String? = null,
    val attachmentSize: String? = null,
    val attachmentType: String? = null, // "image", "document", "audio"
    val timestamp: Long = System.currentTimeMillis(),
    val likesCount: Int = 0,
    val isLikedByMe: Boolean = false,
    val reactionsJson: String = "", // serialized "👍:3|❤️:1"
    val myReaction: String? = null, // "👍", "❤️", "🔥", "😂", "😮", "👏"
    val commentsCount: Int = 0,
    val groupId: String? = null, // null = Global feed
    val groupName: String? = null
) {
    fun getReactionsMap(): Map<String, Int> {
        if (reactionsJson.isBlank()) {
            if (likesCount > 0) return mapOf("👍" to likesCount)
            return emptyMap()
        }
        return try {
            reactionsJson.split("|")
                .filter { it.contains(":") }
                .associate {
                    val parts = it.split(":")
                    parts[0] to (parts.getOrNull(1)?.toIntOrNull() ?: 0)
                }
                .filterValues { it > 0 }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun withReaction(emoji: String): PostEntity {
        val currentMap = getReactionsMap().toMutableMap()
        val previousReaction = myReaction

        if (previousReaction == emoji) {
            val count = currentMap[emoji] ?: 1
            if (count <= 1) currentMap.remove(emoji) else currentMap[emoji] = count - 1
            val newSerialized = currentMap.entries.joinToString("|") { "${it.key}:${it.value}" }
            val newTotal = currentMap.values.sum()
            return copy(
                reactionsJson = newSerialized,
                myReaction = null,
                likesCount = newTotal,
                isLikedByMe = false
            )
        } else {
            if (previousReaction != null) {
                val count = currentMap[previousReaction] ?: 1
                if (count <= 1) currentMap.remove(previousReaction) else currentMap[previousReaction] = count - 1
            }
            currentMap[emoji] = (currentMap[emoji] ?: 0) + 1
            val newSerialized = currentMap.entries.joinToString("|") { "${it.key}:${it.value}" }
            val newTotal = currentMap.values.sum()
            return copy(
                reactionsJson = newSerialized,
                myReaction = emoji,
                likesCount = newTotal,
                isLikedByMe = true
            )
        }
    }
}

@Entity(tableName = "comments")
data class CommentEntity(
    @PrimaryKey val id: String,
    val postId: String,
    val authorId: String,
    val authorName: String,
    val authorAvatarColor: Int,
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String, // peerId for direct chat or groupId for group chat
    val senderId: String,
    val senderName: String,
    val senderAvatarColor: Int,
    val recipientId: String?, // null if group chat
    val groupId: String?, // null if direct chat
    val content: String,
    val attachmentPath: String? = null,
    val attachmentName: String? = null,
    val attachmentSize: String? = null,
    val attachmentType: String? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val isFromMe: Boolean = false
)

@Entity(tableName = "groups")
data class GroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val category: String, // e.g. "Технологии", "Развлечения", "Работа", "Общий"
    val avatarColor: Int,
    val creatorId: String,
    val memberCount: Int = 1,
    val isJoined: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notifications")
data class NotificationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val body: String,
    val type: String, // "post", "message", "group", "peer_join"
    val targetId: String?, // postId, groupId, peerId
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)

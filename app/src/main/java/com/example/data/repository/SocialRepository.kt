package com.example.data.repository

import com.example.data.local.dao.SocialDao
import com.example.data.local.entity.*
import com.example.data.network.LanNetworkEngine
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class SocialRepository(
    private val dao: SocialDao,
    private val networkEngine: LanNetworkEngine
) {
    // Current User & Peers
    val currentUserFlow: Flow<UserProfileEntity?> = dao.getCurrentUserFlow()
    val allUsersFlow: Flow<List<UserProfileEntity>> = dao.getAllUsersFlow()

    // Posts & Feed
    val globalPostsFlow: Flow<List<PostEntity>> = dao.getGlobalPostsFlow()

    // Messages
    val allMessagesFlow: Flow<List<MessageEntity>> = dao.getAllMessagesFlow()
    val unreadMessageCountFlow: Flow<Int> = dao.getUnreadMessageCountFlow()

    // Groups
    val allGroupsFlow: Flow<List<GroupEntity>> = dao.getAllGroupsFlow()

    // Notifications
    val notificationsFlow: Flow<List<NotificationEntity>> = dao.getNotificationsFlow()
    val unreadNotificationCountFlow: Flow<Int> = dao.getUnreadNotificationCountFlow()

    // Actions
    suspend fun createPost(
        content: String,
        attachmentPath: String? = null,
        attachmentName: String? = null,
        attachmentSize: String? = null,
        attachmentType: String? = null,
        groupId: String? = null,
        groupName: String? = null
    ) {
        val user = dao.getCurrentUser() ?: return
        val postId = UUID.randomUUID().toString()
        val newPost = PostEntity(
            id = postId,
            authorId = user.id,
            authorName = user.username,
            authorAvatarColor = user.avatarColor,
            authorHandle = user.handle,
            content = content,
            attachmentPath = attachmentPath,
            attachmentName = attachmentName,
            attachmentSize = attachmentSize,
            attachmentType = attachmentType,
            timestamp = System.currentTimeMillis(),
            groupId = groupId,
            groupName = groupName
        )
        dao.insertPost(newPost)
        networkEngine.broadcastPacket("NEW_POST:$postId")
    }

    suspend fun toggleReaction(postId: String, emoji: String) {
        val post = dao.getPostById(postId) ?: return
        val updatedPost = post.withReaction(emoji)
        dao.updatePost(updatedPost)
    }

    suspend fun toggleLikePost(postId: String) {
        toggleReaction(postId, "👍")
    }

    fun getCommentsForPost(postId: String): Flow<List<CommentEntity>> {
        return dao.getCommentsForPostFlow(postId)
    }

    suspend fun addComment(postId: String, content: String) {
        val user = dao.getCurrentUser() ?: return
        val comment = CommentEntity(
            id = UUID.randomUUID().toString(),
            postId = postId,
            authorId = user.id,
            authorName = user.username,
            authorAvatarColor = user.avatarColor,
            content = content,
            timestamp = System.currentTimeMillis()
        )
        dao.insertComment(comment)

        // Increment comments count on post
        val post = dao.getPostById(postId)
        if (post != null) {
            dao.updatePost(post.copy(commentsCount = post.commentsCount + 1))
        }
    }

    fun getMessagesForConversation(conversationId: String): Flow<List<MessageEntity>> {
        return dao.getMessagesForConversationFlow(conversationId)
    }

    suspend fun sendMessage(
        conversationId: String,
        content: String,
        recipientId: String? = null,
        groupId: String? = null,
        attachmentPath: String? = null,
        attachmentName: String? = null,
        attachmentSize: String? = null,
        attachmentType: String? = null
    ) {
        val user = dao.getCurrentUser() ?: return
        val msgId = UUID.randomUUID().toString()
        val message = MessageEntity(
            id = msgId,
            conversationId = conversationId,
            senderId = user.id,
            senderName = user.username,
            senderAvatarColor = user.avatarColor,
            recipientId = recipientId,
            groupId = groupId,
            content = content,
            attachmentPath = attachmentPath,
            attachmentName = attachmentName,
            attachmentSize = attachmentSize,
            attachmentType = attachmentType,
            timestamp = System.currentTimeMillis(),
            isRead = true,
            isFromMe = true
        )
        dao.insertMessage(message)
        networkEngine.broadcastPacket("NEW_MSG:$msgId")
    }

    suspend fun markConversationAsRead(conversationId: String) {
        dao.markConversationAsRead(conversationId)
    }

    suspend fun createGroup(
        name: String,
        description: String,
        category: String,
        avatarColor: Int
    ) {
        val user = dao.getCurrentUser() ?: return
        val groupId = "group_" + UUID.randomUUID().toString().take(8)
        val group = GroupEntity(
            id = groupId,
            name = name,
            description = description,
            category = category,
            avatarColor = avatarColor,
            creatorId = user.id,
            memberCount = 1,
            isJoined = true
        )
        dao.insertGroup(group)

        // Add a system welcome post inside the group
        val post = PostEntity(
            id = UUID.randomUUID().toString(),
            authorId = user.id,
            authorName = user.username,
            authorAvatarColor = user.avatarColor,
            authorHandle = user.handle,
            content = "Группа '$name' успешно создана в локальной сети! Присоединяйтесь к дискуссии.",
            timestamp = System.currentTimeMillis(),
            groupId = groupId,
            groupName = name
        )
        dao.insertPost(post)
    }

    suspend fun toggleJoinGroup(groupId: String) {
        val group = dao.getGroupById(groupId) ?: return
        val isNowJoined = !group.isJoined
        val updatedMemberCount = if (isNowJoined) group.memberCount + 1 else (group.memberCount - 1).coerceAtLeast(1)
        dao.updateGroup(group.copy(isJoined = isNowJoined, memberCount = updatedMemberCount))
    }

    fun getGroupPosts(groupId: String): Flow<List<PostEntity>> {
        return dao.getGroupPostsFlow(groupId)
    }

    suspend fun markAllNotificationsAsRead() {
        dao.markAllNotificationsAsRead()
    }

    suspend fun updateProfile(username: String, handle: String, bio: String, avatarColor: Int) {
        val currentUser = dao.getCurrentUser() ?: return
        val updated = currentUser.copy(
            username = username,
            handle = if (handle.startsWith("@")) handle else "@$handle",
            bio = bio,
            avatarColor = avatarColor
        )
        dao.insertOrUpdateUser(updated)
    }

    suspend fun triggerNetworkScan() {
        networkEngine.scanLocalNetwork()
    }
}

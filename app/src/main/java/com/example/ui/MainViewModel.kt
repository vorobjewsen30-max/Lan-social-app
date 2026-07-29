package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.*
import com.example.data.network.LanNetworkEngine
import com.example.data.repository.SocialRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

enum class ScreenTab {
    FEED, MESSAGES, GROUPS, NOTIFICATIONS, PROFILE
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)
    private val dao = database.socialDao()
    val networkEngine = LanNetworkEngine(application, dao)
    val repository = SocialRepository(dao, networkEngine)

    init {
        networkEngine.initialize()
    }

    // UI State Navigation & Tabs
    private val _currentTab = MutableStateFlow(ScreenTab.FEED)
    val currentTab: StateFlow<ScreenTab> = _currentTab.asStateFlow()

    fun selectTab(tab: ScreenTab) {
        _currentTab.value = tab
    }

    // Active Direct Chat or Group Chat target
    private val _activeChatConversationId = MutableStateFlow<String?>(null)
    val activeChatConversationId: StateFlow<String?> = _activeChatConversationId.asStateFlow()

    private val _activeChatTitle = MutableStateFlow<String>("")
    val activeChatTitle: StateFlow<String> = _activeChatTitle.asStateFlow()

    private val _activeChatAvatarColor = MutableStateFlow<Int>(0xFF1E88E5.toInt())
    val activeChatAvatarColor: StateFlow<Int> = _activeChatAvatarColor.asStateFlow()

    private val _isGroupChat = MutableStateFlow<Boolean>(false)
    val isGroupChat: StateFlow<Boolean> = _isGroupChat.asStateFlow()

    // Active Group View
    private val _activeGroup = MutableStateFlow<GroupEntity?>(null)
    val activeGroup: StateFlow<GroupEntity?> = _activeGroup.asStateFlow()

    // State Flows from Repository
    val currentUser: StateFlow<UserProfileEntity?> = repository.currentUserFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), null
    )

    val allUsers: StateFlow<List<UserProfileEntity>> = repository.allUsersFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val globalPosts: StateFlow<List<PostEntity>> = repository.globalPostsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val allMessages: StateFlow<List<MessageEntity>> = repository.allMessagesFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val unreadMessageCount: StateFlow<Int> = repository.unreadMessageCountFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )

    val allGroups: StateFlow<List<GroupEntity>> = repository.allGroupsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val notifications: StateFlow<List<NotificationEntity>> = repository.notificationsFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    val unreadNotificationCount: StateFlow<Int> = repository.unreadNotificationCountFlow.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), 0
    )

    val localIp: StateFlow<String> = networkEngine.localIp
    val activePeerCount: StateFlow<Int> = networkEngine.activePeerCount
    val isScanning: StateFlow<Boolean> = networkEngine.isScanning

    // Dialog state flags
    var showCreatePostDialog = MutableStateFlow(false)
    var showCreateGroupDialog = MutableStateFlow(false)
    var showEditProfileDialog = MutableStateFlow(false)
    var showLanRadarSheet = MutableStateFlow(false)

    // Actions
    fun openChat(conversationId: String, title: String, avatarColor: Int, isGroup: Boolean) {
        _activeChatConversationId.value = conversationId
        _activeChatTitle.value = title
        _activeChatAvatarColor.value = avatarColor
        _isGroupChat.value = isGroup
        viewModelScope.launch {
            repository.markConversationAsRead(conversationId)
        }
    }

    fun closeChat() {
        _activeChatConversationId.value = null
    }

    fun openGroupDetail(group: GroupEntity) {
        _activeGroup.value = group
    }

    fun closeGroupDetail() {
        _activeGroup.value = null
    }

    fun createPost(
        content: String,
        attachmentPath: String? = null,
        attachmentName: String? = null,
        attachmentSize: String? = null,
        attachmentType: String? = null,
        groupId: String? = null,
        groupName: String? = null
    ) {
        viewModelScope.launch {
            repository.createPost(
                content, attachmentPath, attachmentName, attachmentSize, attachmentType, groupId, groupName
            )
        }
    }

    fun toggleLikePost(postId: String) {
        viewModelScope.launch {
            repository.toggleLikePost(postId)
        }
    }

    fun toggleReaction(postId: String, emoji: String) {
        viewModelScope.launch {
            repository.toggleReaction(postId, emoji)
        }
    }

    fun addComment(postId: String, content: String) {
        viewModelScope.launch {
            repository.addComment(postId, content)
        }
    }

    fun sendMessage(
        conversationId: String,
        content: String,
        attachmentPath: String? = null,
        attachmentName: String? = null,
        attachmentSize: String? = null,
        attachmentType: String? = null
    ) {
        viewModelScope.launch {
            val isGroup = _isGroupChat.value
            repository.sendMessage(
                conversationId = conversationId,
                content = content,
                recipientId = if (isGroup) null else conversationId,
                groupId = if (isGroup) conversationId else null,
                attachmentPath = attachmentPath,
                attachmentName = attachmentName,
                attachmentSize = attachmentSize,
                attachmentType = attachmentType
            )
        }
    }

    fun createGroup(name: String, description: String, category: String, avatarColor: Int) {
        viewModelScope.launch {
            repository.createGroup(name, description, category, avatarColor)
        }
    }

    fun toggleJoinGroup(groupId: String) {
        viewModelScope.launch {
            repository.toggleJoinGroup(groupId)
            // Refresh active group if currently open
            val currentGroup = _activeGroup.value
            if (currentGroup?.id == groupId) {
                val updatedGroup = repository.allGroupsFlow.firstOrNull()?.find { it.id == groupId }
                if (updatedGroup != null) {
                    _activeGroup.value = updatedGroup
                }
            }
        }
    }

    fun markNotificationsRead() {
        viewModelScope.launch {
            repository.markAllNotificationsAsRead()
        }
    }

    fun updateProfile(username: String, handle: String, bio: String, avatarColor: Int) {
        viewModelScope.launch {
            repository.updateProfile(username, handle, bio, avatarColor)
        }
    }

    fun triggerLanScan() {
        viewModelScope.launch {
            repository.triggerNetworkScan()
        }
    }

    fun getCommentsFlow(postId: String) = repository.getCommentsForPost(postId)
    fun getMessagesFlow(conversationId: String) = repository.getMessagesForConversation(conversationId)
    fun getGroupPostsFlow(groupId: String) = repository.getGroupPosts(groupId)
}

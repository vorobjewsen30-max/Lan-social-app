package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.MainViewModel
import com.example.ui.ScreenTab
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            MyApplicationTheme {
                MainAppScreen(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MainAppScreen(viewModel: MainViewModel) {
    val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()

    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val globalPosts by viewModel.globalPosts.collectAsStateWithLifecycle()
    val allMessages by viewModel.allMessages.collectAsStateWithLifecycle()
    val unreadMessages by viewModel.unreadMessageCount.collectAsStateWithLifecycle()
    val allGroups by viewModel.allGroups.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotifications by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    val localIp by viewModel.localIp.collectAsStateWithLifecycle()
    val activePeerCount by viewModel.activePeerCount.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

    val activeChatId by viewModel.activeChatConversationId.collectAsStateWithLifecycle()
    val activeChatTitle by viewModel.activeChatTitle.collectAsStateWithLifecycle()
    val activeChatAvatarColor by viewModel.activeChatAvatarColor.collectAsStateWithLifecycle()
    val isGroupChat by viewModel.isGroupChat.collectAsStateWithLifecycle()

    val activeGroup by viewModel.activeGroup.collectAsStateWithLifecycle()

    val showCreatePost by viewModel.showCreatePostDialog.collectAsStateWithLifecycle()
    val showCreateGroup by viewModel.showCreateGroupDialog.collectAsStateWithLifecycle()
    val showEditProfile by viewModel.showEditProfileDialog.collectAsStateWithLifecycle()
    val showLanRadar by viewModel.showLanRadarSheet.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            // Hide bottom bar if deep inside chat conversation
            if (activeChatId == null && activeGroup == null) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp,
                    modifier = Modifier.testTag("main_bottom_navigation")
                ) {
                    NavigationBarItem(
                        selected = currentTab == ScreenTab.FEED,
                        onClick = { viewModel.selectTab(ScreenTab.FEED) },
                        icon = { Icon(Icons.Default.RssFeed, contentDescription = "Лента") },
                        label = { Text("Лента", fontSize = 11.sp) },
                        modifier = Modifier.testTag("tab_feed")
                    )

                    NavigationBarItem(
                        selected = currentTab == ScreenTab.MESSAGES,
                        onClick = { viewModel.selectTab(ScreenTab.MESSAGES) },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (unreadMessages > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                            Text("$unreadMessages", color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Message, contentDescription = "Сообщения")
                            }
                        },
                        label = { Text("Сообщения", fontSize = 11.sp) },
                        modifier = Modifier.testTag("tab_messages")
                    )

                    NavigationBarItem(
                        selected = currentTab == ScreenTab.GROUPS,
                        onClick = { viewModel.selectTab(ScreenTab.GROUPS) },
                        icon = { Icon(Icons.Default.Group, contentDescription = "Группы") },
                        label = { Text("Группы", fontSize = 11.sp) },
                        modifier = Modifier.testTag("tab_groups")
                    )

                    NavigationBarItem(
                        selected = currentTab == ScreenTab.NOTIFICATIONS,
                        onClick = {
                            viewModel.selectTab(ScreenTab.NOTIFICATIONS)
                            viewModel.markNotificationsRead()
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (unreadNotifications > 0) {
                                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                            Text("$unreadNotifications", color = Color.White)
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Notifications, contentDescription = "Уведомления")
                            }
                        },
                        label = { Text("Уведомления", fontSize = 11.sp) },
                        modifier = Modifier.testTag("tab_notifications")
                    )

                    NavigationBarItem(
                        selected = currentTab == ScreenTab.PROFILE,
                        onClick = { viewModel.selectTab(ScreenTab.PROFILE) },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Профиль") },
                        label = { Text("Профиль", fontSize = 11.sp) },
                        modifier = Modifier.testTag("tab_profile")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentTab) {
                ScreenTab.FEED -> FeedScreen(
                    viewModel = viewModel,
                    posts = globalPosts,
                    groups = allGroups,
                    users = allUsers,
                    activePeerCount = activePeerCount,
                    localIp = localIp,
                    onOpenCreatePost = { viewModel.showCreatePostDialog.value = true },
                    onOpenLanRadar = { viewModel.showLanRadarSheet.value = true },
                    onOpenChat = { id, title, color, isGrp -> viewModel.openChat(id, title, color, isGrp) },
                    onOpenGroupDetail = { group -> viewModel.openGroupDetail(group) }
                )

                ScreenTab.MESSAGES -> MessagesScreen(
                    viewModel = viewModel,
                    users = allUsers,
                    groups = allGroups,
                    allMessages = allMessages,
                    activeChatId = activeChatId,
                    activeChatTitle = activeChatTitle,
                    activeChatAvatarColor = activeChatAvatarColor,
                    isGroupChat = isGroupChat,
                    onOpenChat = { id, title, color, isGrp -> viewModel.openChat(id, title, color, isGrp) },
                    onCloseChat = { viewModel.closeChat() }
                )

                ScreenTab.GROUPS -> GroupsScreen(
                    viewModel = viewModel,
                    groups = allGroups,
                    activeGroup = activeGroup,
                    onOpenCreateGroup = { viewModel.showCreateGroupDialog.value = true },
                    onOpenGroupDetail = { group -> viewModel.openGroupDetail(group) },
                    onCloseGroupDetail = { viewModel.closeGroupDetail() },
                    onOpenGroupChat = { groupId, name, color ->
                        viewModel.selectTab(ScreenTab.MESSAGES)
                        viewModel.openChat(groupId, name, color, true)
                    }
                )

                ScreenTab.NOTIFICATIONS -> NotificationsScreen(
                    viewModel = viewModel,
                    notifications = notifications,
                    unreadCount = unreadNotifications,
                    onMarkAllRead = { viewModel.markNotificationsRead() }
                )

                ScreenTab.PROFILE -> ProfileScreen(
                    viewModel = viewModel,
                    user = currentUser,
                    myPosts = globalPosts.filter { it.authorId == currentUser?.id },
                    localIp = localIp,
                    activePeerCount = activePeerCount,
                    onOpenEditProfile = { viewModel.showEditProfileDialog.value = true },
                    onOpenLanRadar = { viewModel.showLanRadarSheet.value = true }
                )
            }

            // Dialog Modals
            if (showCreatePost) {
                CreatePostDialog(
                    groups = allGroups,
                    onDismiss = { viewModel.showCreatePostDialog.value = false },
                    onSubmitPost = { content, path, name, size, type, gId, gName ->
                        viewModel.createPost(content, path, name, size, type, gId, gName)
                    }
                )
            }

            if (showCreateGroup) {
                CreateGroupDialog(
                    onDismiss = { viewModel.showCreateGroupDialog.value = false },
                    onSubmitGroup = { name, desc, cat, color ->
                        viewModel.createGroup(name, desc, cat, color)
                    }
                )
            }

            if (showEditProfile) {
                EditProfileDialog(
                    user = currentUser,
                    onDismiss = { viewModel.showEditProfileDialog.value = false },
                    onSubmitProfile = { uname, handle, bio, color ->
                        viewModel.updateProfile(uname, handle, bio, color)
                    }
                )
            }

            if (showLanRadar) {
                LanRadarSheet(
                    localIp = localIp,
                    peers = allUsers,
                    isScanning = isScanning,
                    onScanClick = { viewModel.triggerLanScan() },
                    onDismiss = { viewModel.showLanRadarSheet.value = false }
                )
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.GroupEntity
import com.example.data.local.entity.MessageEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.ui.MainViewModel
import com.example.ui.components.AttachmentView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun MessagesScreen(
    viewModel: MainViewModel,
    users: List<UserProfileEntity>,
    groups: List<GroupEntity>,
    allMessages: List<MessageEntity>,
    activeChatId: String?,
    activeChatTitle: String,
    activeChatAvatarColor: Int,
    isGroupChat: Boolean,
    onOpenChat: (conversationId: String, title: String, avatarColor: Int, isGroup: Boolean) -> Unit,
    onCloseChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (activeChatId != null) {
        // Chat Conversation View
        ChatConversationView(
            viewModel = viewModel,
            conversationId = activeChatId,
            title = activeChatTitle,
            avatarColor = activeChatAvatarColor,
            isGroup = isGroupChat,
            onBackClick = onCloseChat,
            modifier = modifier
        )
    } else {
        // Conversations List
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            Text(
                text = "Личные сообщения и чаты LAN",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Мгновенный обмен сообщениями и файлами на скорости локальной сети",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Combined list of users (Direct Messages) & Groups (Group Chats)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Section: Groups
                item {
                    Text(
                        text = "ГРУППОВЫЕ ЧАТЫ",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(groups, key = { "group_${it.id}" }) { group ->
                    val lastMsg = allMessages.filter { it.conversationId == group.id }.maxByOrNull { it.timestamp }
                    ConversationRow(
                        title = group.name,
                        subtitle = lastMsg?.content ?: group.description,
                        time = lastMsg?.timestamp?.let { formatTime(it) } ?: "",
                        avatarColor = group.avatarColor,
                        unreadCount = 0,
                        isGroup = true,
                        onClick = {
                            onOpenChat(group.id, group.name, group.avatarColor, true)
                        }
                    )
                }

                // Section: Direct Messages
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "УСТРОЙСТВА В СЕТИ (ЛИЧНЫЕ ЧАТЫ)",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                items(users.filter { !it.isCurrentUser }, key = { "user_${it.id}" }) { user ->
                    val userMessages = allMessages.filter { it.conversationId == user.id }
                    val lastMsg = userMessages.maxByOrNull { it.timestamp }
                    val unreadCount = userMessages.count { !it.isRead && !it.isFromMe }

                    ConversationRow(
                        title = user.username,
                        subtitle = lastMsg?.content ?: "${user.handle} • ${user.ipAddress}",
                        time = lastMsg?.timestamp?.let { formatTime(it) } ?: "",
                        avatarColor = user.avatarColor,
                        unreadCount = unreadCount,
                        isGroup = false,
                        onClick = {
                            onOpenChat(user.id, user.username, user.avatarColor, false)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ConversationRow(
    title: String,
    subtitle: String,
    time: String,
    avatarColor: Int,
    unreadCount: Int,
    isGroup: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .testTag("conversation_row_$title")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color(avatarColor)),
                contentAlignment = Alignment.Center
            ) {
                if (isGroup) {
                    Icon(
                        imageVector = Icons.Default.Tag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                } else {
                    Text(
                        text = title.take(1).uppercase(),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (time.isNotEmpty()) {
                        Text(
                            text = time,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    if (unreadCount > 0) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Badge(containerColor = MaterialTheme.colorScheme.primary) {
                            Text("$unreadCount", color = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatConversationView(
    viewModel: MainViewModel,
    conversationId: String,
    title: String,
    avatarColor: Int,
    isGroup: Boolean,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.getMessagesFlow(conversationId).collectAsState(initial = emptyList())
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showAttachOptions by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(avatarColor)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isGroup) {
                                Icon(
                                    imageVector = Icons.Default.Tag,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Text(
                                    text = title.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isGroup) "Групповой чат LAN" else "Прямое соединение P2P",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick, modifier = Modifier.testTag("chat_back_button")) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Назад")
                    }
                }
            )
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(8.dp)
            ) {
                // Attachments Picker Expandable Bar
                AnimatedVisibility(visible = showAttachOptions) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        OutlinedButton(
                            onClick = {
                                viewModel.sendMessage(
                                    conversationId = conversationId,
                                    content = "Отправил фото из галереи",
                                    attachmentPath = "photo_${System.currentTimeMillis()}.jpg",
                                    attachmentName = "LAN_Photo_${System.currentTimeMillis() % 1000}.jpg",
                                    attachmentSize = "4.2 MB",
                                    attachmentType = "image"
                                )
                                showAttachOptions = false
                            },
                            modifier = Modifier.testTag("send_photo_chat_button")
                        ) {
                            Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Фото", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.sendMessage(
                                    conversationId = conversationId,
                                    content = "Отправил документ",
                                    attachmentPath = "doc_${System.currentTimeMillis()}.pdf",
                                    attachmentName = "Document_${System.currentTimeMillis() % 1000}.pdf",
                                    attachmentSize = "1.5 MB",
                                    attachmentType = "document"
                                )
                                showAttachOptions = false
                            },
                            modifier = Modifier.testTag("send_doc_chat_button")
                        ) {
                            Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Файл", fontSize = 12.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                viewModel.sendMessage(
                                    conversationId = conversationId,
                                    content = "Отправил трек",
                                    attachmentPath = "audio_${System.currentTimeMillis()}.mp3",
                                    attachmentName = "Track_${System.currentTimeMillis() % 1000}.mp3",
                                    attachmentSize = "5.8 MB",
                                    attachmentType = "audio"
                                )
                                showAttachOptions = false
                            },
                            modifier = Modifier.testTag("send_audio_chat_button")
                        ) {
                            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Аудио", fontSize = 12.sp)
                        }
                    }
                }

                // Chat Input Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { showAttachOptions = !showAttachOptions },
                        modifier = Modifier.testTag("chat_attach_toggle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.AttachFile,
                            contentDescription = "Прикрепить файл",
                            tint = if (showAttachOptions) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Сообщение...") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input_field"),
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                viewModel.sendMessage(conversationId = conversationId, content = inputText)
                                inputText = ""
                            }
                        },
                        enabled = inputText.isNotBlank(),
                        modifier = Modifier.testTag("send_chat_msg_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Send,
                            contentDescription = "Отправить",
                            tint = if (inputText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isFromMe = msg.isFromMe

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isFromMe) Alignment.End else Alignment.Start
                ) {
                    if (!isFromMe && isGroup) {
                        Text(
                            text = msg.senderName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isFromMe) 16.dp else 4.dp,
                            bottomEnd = if (isFromMe) 4.dp else 16.dp
                        ),
                        color = if (isFromMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isFromMe) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(text = msg.content, style = MaterialTheme.typography.bodyMedium)

                            if (msg.attachmentName != null) {
                                Spacer(modifier = Modifier.height(8.dp))
                                AttachmentView(
                                    fileName = msg.attachmentName,
                                    fileSize = msg.attachmentSize ?: "1.0 MB",
                                    fileType = msg.attachmentType
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = formatTime(msg.timestamp),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = (if (isFromMe) Color.White else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = 0.7f),
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(timestamp: Long): String {
    return SimpleDateFormat("HH:mm", Locale("ru")).format(Date(timestamp))
}

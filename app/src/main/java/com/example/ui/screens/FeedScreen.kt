package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Message
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RssFeed
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WifiTethering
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
import com.example.data.local.entity.PostEntity
import com.example.data.local.entity.UserProfileEntity
import com.example.ui.MainViewModel
import com.example.ui.ScreenTab
import com.example.ui.components.PostCard

enum class SearchFilterType {
    ALL, POSTS, USERS, GROUPS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    viewModel: MainViewModel,
    posts: List<PostEntity>,
    groups: List<GroupEntity>,
    users: List<UserProfileEntity>,
    activePeerCount: Int,
    localIp: String,
    onOpenCreatePost: () -> Unit,
    onOpenLanRadar: () -> Unit,
    onOpenChat: (id: String, title: String, color: Int, isGroup: Boolean) -> Unit,
    onOpenGroupDetail: (group: GroupEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterType by remember { mutableStateOf(SearchFilterType.ALL) }

    val matchingPosts = remember(posts, searchQuery) {
        if (searchQuery.isBlank()) posts
        else posts.filter {
            it.content.contains(searchQuery, ignoreCase = true) ||
                    it.authorName.contains(searchQuery, ignoreCase = true) ||
                    it.authorHandle.contains(searchQuery, ignoreCase = true) ||
                    (it.groupName != null && it.groupName.contains(searchQuery, ignoreCase = true))
        }
    }

    val matchingUsers = remember(users, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else users.filter {
            it.username.contains(searchQuery, ignoreCase = true) ||
                    it.handle.contains(searchQuery, ignoreCase = true) ||
                    it.bio.contains(searchQuery, ignoreCase = true) ||
                    it.ipAddress.contains(searchQuery, ignoreCase = true)
        }
    }

    val matchingGroups = remember(groups, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else groups.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                    it.description.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onOpenCreatePost,
                icon = { Icon(Icons.Default.Add, contentDescription = "Новый пост") },
                text = { Text("Написать пост", fontWeight = FontWeight.Bold) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier.testTag("create_post_fab")
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // LAN Status Banner Header
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenLanRadar() }
                    .testTag("lan_status_banner"),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.WifiTethering,
                        contentDescription = "LAN Mesh",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Локальная сеть LAN активна",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        )
                        Text(
                            text = "IP: $localIp • Устройств: $activePeerCount",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "Радар",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Search Bar Component
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Поиск пользователей, групп, постов...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Поиск",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Очистить")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("network_search_input"),
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true
                )

                // Search Category Filter Chips (when searching or active)
                if (searchQuery.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedFilterType == SearchFilterType.ALL,
                            onClick = { selectedFilterType = SearchFilterType.ALL },
                            label = { Text("Все", fontSize = 12.sp) },
                            modifier = Modifier.testTag("filter_chip_all")
                        )
                        FilterChip(
                            selected = selectedFilterType == SearchFilterType.POSTS,
                            onClick = { selectedFilterType = SearchFilterType.POSTS },
                            label = { Text("Посты (${matchingPosts.size})", fontSize = 12.sp) },
                            modifier = Modifier.testTag("filter_chip_posts")
                        )
                        FilterChip(
                            selected = selectedFilterType == SearchFilterType.USERS,
                            onClick = { selectedFilterType = SearchFilterType.USERS },
                            label = { Text("Люди (${matchingUsers.size})", fontSize = 12.sp) },
                            modifier = Modifier.testTag("filter_chip_users")
                        )
                        FilterChip(
                            selected = selectedFilterType == SearchFilterType.GROUPS,
                            onClick = { selectedFilterType = SearchFilterType.GROUPS },
                            label = { Text("Группы (${matchingGroups.size})", fontSize = 12.sp) },
                            modifier = Modifier.testTag("filter_chip_groups")
                        )
                    }
                }
            }

            // Quick Create Bar (only shown when not searching)
            if (searchQuery.isBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onOpenCreatePost() }
                        .testTag("quick_create_post_bar"),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Я",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Поделитесь новостью или файлом в LAN...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Results Listing Content
            val isSearchActive = searchQuery.isNotBlank()

            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // Display Matching Users if searching and filter includes USERS
                if (isSearchActive && (selectedFilterType == SearchFilterType.ALL || selectedFilterType == SearchFilterType.USERS)) {
                    if (matchingUsers.isNotEmpty()) {
                        item {
                            Text(
                                text = "Найденные пользователи (${matchingUsers.size}):",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(matchingUsers, key = { "user_${it.id}" }) { user ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(user.avatarColor)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = user.username.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = user.username,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${user.handle} • IP: ${user.ipAddress}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            viewModel.selectTab(ScreenTab.MESSAGES)
                                            onOpenChat(user.id, user.username, user.avatarColor, false)
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Default.Message, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Чат", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Display Matching Groups if searching and filter includes GROUPS
                if (isSearchActive && (selectedFilterType == SearchFilterType.ALL || selectedFilterType == SearchFilterType.GROUPS)) {
                    if (matchingGroups.isNotEmpty()) {
                        item {
                            Text(
                                text = "Найденные группы (${matchingGroups.size}):",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        items(matchingGroups, key = { "group_${it.id}" }) { group ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenGroupDetail(group) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(Color(group.avatarColor)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.Group, contentDescription = null, tint = Color.White)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = group.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = "${group.category} • Участников: ${group.memberCount}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { onOpenGroupDetail(group) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Открыть", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                // Display Matching Posts if filter includes POSTS or ALL
                if (selectedFilterType == SearchFilterType.ALL || selectedFilterType == SearchFilterType.POSTS) {
                    if (isSearchActive && matchingPosts.isNotEmpty()) {
                        item {
                            Text(
                                text = "Найденные посты (${matchingPosts.size}):",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }

                    if (matchingPosts.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.RssFeed,
                                        contentDescription = "Пусто",
                                        modifier = Modifier.size(48.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = if (isSearchActive) "По запросу '$searchQuery' ничего не найдено" else "Лента пуста",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = if (isSearchActive) "Попробуйте изменить запрос или критерии поиска." else "Напишите первый пост в локальную сеть LAN!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(matchingPosts, key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                onLikeClick = { viewModel.toggleLikePost(post.id) },
                                onReactionClick = { emoji -> viewModel.toggleReaction(post.id, emoji) },
                                onCommentAdd = { comment -> viewModel.addComment(post.id, comment) },
                                commentsFlow = viewModel.getCommentsFlow(post.id)
                            )
                        }
                    }
                }
            }
        }
    }
}

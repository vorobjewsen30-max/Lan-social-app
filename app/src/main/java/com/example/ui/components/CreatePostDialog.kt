package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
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
import androidx.compose.ui.window.Dialog
import com.example.data.local.entity.GroupEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostDialog(
    groups: List<GroupEntity>,
    onDismiss: () -> Unit,
    onSubmitPost: (
        content: String,
        attachmentPath: String?,
        attachmentName: String?,
        attachmentSize: String?,
        attachmentType: String?,
        groupId: String?,
        groupName: String?
    ) -> Unit
) {
    var contentText by remember { mutableStateOf("") }
    var selectedGroup by remember { mutableStateOf<GroupEntity?>(null) }
    var selectedAttachmentType by remember { mutableStateOf<String?>(null) } // "image", "document", "audio"
    var selectedAttachmentName by remember { mutableStateOf<String?>(null) }
    var selectedAttachmentSize by remember { mutableStateOf<String?>(null) }

    var expandedGroupDropdown by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Новая публикация",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "Закрыть")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Select Target Destination (Global Feed or Group)
                ExposedDropdownMenuBox(
                    expanded = expandedGroupDropdown,
                    onExpandedChange = { expandedGroupDropdown = !expandedGroupDropdown },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedGroup?.name ?: "Общая лента LAN",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Куда опубликовать") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGroupDropdown) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = expandedGroupDropdown,
                        onDismissRequest = { expandedGroupDropdown = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Общая лента LAN") },
                            onClick = {
                                selectedGroup = null
                                expandedGroupDropdown = false
                            }
                        )
                        groups.forEach { group ->
                            DropdownMenuItem(
                                text = { Text(group.name) },
                                onClick = {
                                    selectedGroup = group
                                    expandedGroupDropdown = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Text Content Input
                OutlinedTextField(
                    value = contentText,
                    onValueChange = { contentText = it },
                    placeholder = { Text("Что нового в вашей локальной сети?") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .testTag("create_post_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Attachment Preview if selected
                if (selectedAttachmentName != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp)),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = when (selectedAttachmentType) {
                                    "image" -> Icons.Default.Image
                                    "audio" -> Icons.Default.AudioFile
                                    else -> Icons.Default.Description
                                },
                                contentDescription = "Прикрепленный файл",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = selectedAttachmentName!!,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                                Text(
                                    text = "${selectedAttachmentSize ?: "1.5 MB"} • Готов к передаче",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = {
                                selectedAttachmentType = null
                                selectedAttachmentName = null
                                selectedAttachmentSize = null
                            }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = "Удалить вложение")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // File Attachment Buttons Row
                Text(
                    text = "Прикрепить файл (обмен в LAN):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedAttachmentType == "image",
                        onClick = {
                            selectedAttachmentType = "image"
                            selectedAttachmentName = "Photo_LAN_${System.currentTimeMillis() % 1000}.jpg"
                            selectedAttachmentSize = "3.4 MB"
                        },
                        label = { Text("Фото", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("attach_photo_button")
                    )

                    FilterChip(
                        selected = selectedAttachmentType == "document",
                        onClick = {
                            selectedAttachmentType = "document"
                            selectedAttachmentName = "Document_${System.currentTimeMillis() % 1000}.pdf"
                            selectedAttachmentSize = "1.8 MB"
                        },
                        label = { Text("Документ", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("attach_doc_button")
                    )

                    FilterChip(
                        selected = selectedAttachmentType == "audio",
                        onClick = {
                            selectedAttachmentType = "audio"
                            selectedAttachmentName = "Audio_Track_${System.currentTimeMillis() % 1000}.mp3"
                            selectedAttachmentSize = "6.2 MB"
                        },
                        label = { Text("Аудио", fontSize = 12.sp) },
                        leadingIcon = { Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("attach_audio_button")
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Submit Post Button
                Button(
                    onClick = {
                        if (contentText.isNotBlank() || selectedAttachmentName != null) {
                            onSubmitPost(
                                contentText,
                                selectedAttachmentName,
                                selectedAttachmentName,
                                selectedAttachmentSize,
                                selectedAttachmentType,
                                selectedGroup?.id,
                                selectedGroup?.name
                            )
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("submit_post_button"),
                    enabled = contentText.isNotBlank() || selectedAttachmentName != null,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Опубликовать в LAN", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

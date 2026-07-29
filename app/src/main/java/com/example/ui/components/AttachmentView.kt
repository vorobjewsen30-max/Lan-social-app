package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun AttachmentView(
    fileName: String,
    fileSize: String,
    fileType: String?, // "image", "document", "audio"
    modifier: Modifier = Modifier,
    onDownloadClick: (() -> Unit)? = null
) {
    var isDownloading by remember { mutableStateOf(false) }
    var isDownloaded by remember { mutableStateOf(false) }

    val icon = when (fileType) {
        "image" -> Icons.Default.Image
        "audio" -> Icons.Default.AudioFile
        else -> Icons.Default.Description
    }

    val iconBgColor = when (fileType) {
        "image" -> Color(0xFFE0F2FE)
        "audio" -> Color(0xFFFCE7F3)
        else -> Color(0xFFDCFCE7)
    }

    val iconTint = when (fileType) {
        "image" -> Color(0xFF0284C7)
        "audio" -> Color(0xFFDB2777)
        else -> Color(0xFF16A34A)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable {
                if (!isDownloaded && !isDownloading) {
                    isDownloading = true
                }
            },
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBgColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "Файл",
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = fileName,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$fileSize • LAN P2P",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (isDownloaded) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "• Скачано ✓",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF10B981)
                            )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (isDownloading && !isDownloaded) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1200)
                    isDownloading = false
                    isDownloaded = true
                }
            } else {
                IconButton(
                    onClick = {
                        if (!isDownloaded) {
                            isDownloading = true
                        }
                        onDownloadClick?.invoke()
                    },
                    modifier = Modifier.testTag("download_attachment_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = "Скачать файл",
                        tint = if (isDownloaded) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

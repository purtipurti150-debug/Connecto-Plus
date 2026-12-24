package com.example.presentation.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.ConnectoEmptyState
import com.example.core.ui.ConnectoErrorState
import com.example.core.ui.ConnectoLoadingState
import com.example.core.ui.ConnectoTopBar
import com.example.core.ui.UiState
import com.example.core.ui.UserAvatarImage
import com.example.data.repository.SendMessageStatus
import com.example.domain.model.ChatMessage
import com.example.domain.model.UserProfile
import com.example.ui.theme.ConnectoAccent
import com.example.ui.theme.ConnectoOutline
import com.example.ui.theme.ConnectoOutlineVariant
import com.example.ui.theme.ConnectoPrimary
import com.example.ui.theme.ConnectoSurface
import com.example.ui.theme.ConnectoSurfaceElevated
import com.example.ui.theme.ConnectoWarningAmber
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun GroupChatScreen(
    communityTitle: String,
    messagesState: UiState<List<ChatMessage>>,
    currentUserId: String,
    currentProfile: UserProfile,
    blockedUserIds: List<String>,
    isModerator: Boolean,
    isMutedInCommunity: Boolean,
    isSending: Boolean,
    hasMoreOlder: Boolean = false,
    isLoadingOlder: Boolean = false,
    feedback: SendMessageStatus?,
    errorMessage: String?,
    onClearFeedback: () -> Unit,
    onLoadOlder: () -> Unit = {},
    onBack: () -> Unit,
    onSendMessage: (String, () -> Unit) -> Unit,
    onRemoveMessage: (String) -> Unit,
    onReportMessage: (String, String) -> Unit
) {
    val strings = LocalAppStrings.current
    var draft by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val quickEmojis = listOf("🙏", "❤️", "👏", "✨", "🎵", "😊", "🔥", "🎉")
    val timeFormatter = remember { SimpleDateFormat("hh:mm a", Locale.getDefault()) }

    val visibleMessages = remember(messagesState, blockedUserIds) {
        val list = (messagesState as? UiState.Success)?.data.orEmpty()
        list.filter { !blockedUserIds.contains(it.senderId) }
    }

    val latestMessageId = visibleMessages.lastOrNull()?.id
    LaunchedEffect(latestMessageId) {
        if (visibleMessages.isNotEmpty()) {
            val offset = if (hasMoreOlder) 1 else 0
            listState.animateScrollToItem(visibleMessages.lastIndex + offset)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        ConnectoTopBar(title = communityTitle, onBack = onBack)

        if (isMutedInCommunity) {
            Surface(
                color = ConnectoWarningAmber.copy(alpha = 0.2f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = strings.mutedBanner,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }
        }

        val warningText = when (feedback) {
            SendMessageStatus.RATE_LIMITED -> strings.rateLimitWarning
            SendMessageStatus.DUPLICATE -> strings.duplicateMessageWarning
            else -> errorMessage
        }
        if (warningText != null) {
            Surface(
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = warningText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            when (messagesState) {
                is UiState.Loading -> ConnectoLoadingState()
                is UiState.Error -> ConnectoErrorState(message = messagesState.message)
                is UiState.Success -> {
                    if (visibleMessages.isEmpty()) {
                        ConnectoEmptyState(
                            title = strings.emptyChatTitle,
                            body = strings.emptyChatBody,
                            icon = Icons.AutoMirrored.Filled.Chat
                        )
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            if (hasMoreOlder) {
                                item(key = "load_older_messages") {
                                    Box(
                                        modifier = Modifier.fillMaxWidth(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        OutlinedButton(
                                            onClick = onLoadOlder,
                                            enabled = !isLoadingOlder,
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("chat_load_older_button")
                                        ) {
                                            if (isLoadingOlder) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp
                                                )
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Text(strings.loadOlderMessages)
                                        }
                                    }
                                }
                            }
                            items(visibleMessages, key = { it.id }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                val tsText = msg.createdAt?.toDate()?.let { timeFormatter.format(it) } ?: ""

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (!isMine) {
                                            UserAvatarImage(
                                                avatarKey = msg.senderAvatarKey,
                                                contentDescription = msg.senderName,
                                                size = 32.dp
                                            )
                                        }
                                        Card(
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isMine) ConnectoPrimary else ConnectoSurface
                                            ),
                                            border = if (isMine) null else BorderStroke(1.dp, ConnectoOutlineVariant),
                                            shape = RoundedCornerShape(18.dp),
                                            modifier = Modifier.widthIn(max = 300.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (!isMine) {
                                                    Text(
                                                        text = msg.senderName,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = ConnectoAccent,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                                Text(
                                                    text = msg.text,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = Color.White
                                                )
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = tsText,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White.copy(alpha = 0.7f)
                                                    )
                                                    if (isMine) {
                                                        Icon(
                                                            imageVector = Icons.Filled.DoneAll,
                                                            contentDescription = strings.deliveredLabel,
                                                            tint = ConnectoAccent,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (!isMine) {
                                            IconButton(
                                                onClick = { onReportMessage(msg.id, msg.senderId) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Flag,
                                                    contentDescription = strings.reportMessage,
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        if (isMine || isModerator) {
                                            IconButton(
                                                onClick = { onRemoveMessage(msg.id) }
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Delete,
                                                    contentDescription = strings.removeMessage,
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Emoji Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickEmojis) { emoji ->
                Surface(
                    color = ConnectoSurfaceElevated,
                    shape = CircleShape,
                    modifier = Modifier.clickable {
                        draft += emoji
                        onClearFeedback()
                    }
                ) {
                    Text(
                        text = emoji,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // Message Composer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = {
                    if (it.length <= 1000) draft = it
                    onClearFeedback()
                },
                enabled = !isMutedInCommunity,
                placeholder = { Text(strings.chatPlaceholder) },
                maxLines = 3,
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_message_input")
            )
            Surface(
                shape = CircleShape,
                color = if (!isMutedInCommunity && draft.isNotBlank() && !isSending) ConnectoPrimary else ConnectoSurfaceElevated
            ) {
                IconButton(
                    enabled = !isMutedInCommunity && draft.isNotBlank() && !isSending,
                    onClick = {
                        onSendMessage(draft) {
                            draft = ""
                        }
                    },
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    if (isSending) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = strings.sendMessage,
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

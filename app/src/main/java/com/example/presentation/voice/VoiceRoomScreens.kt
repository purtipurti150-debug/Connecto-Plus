package com.example.presentation.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.ConnectoEmptyState
import com.example.core.ui.ConnectoErrorState
import com.example.core.ui.ConnectoLoadingState
import com.example.core.ui.ConnectoTopBar
import com.example.core.ui.UiState
import com.example.core.ui.UserAvatarImage
import com.example.domain.model.Community
import com.example.domain.model.VoiceParticipant
import com.example.domain.model.VoiceRoom
import com.example.domain.voice.VoiceEngineStatus
import com.example.presentation.community.CreateVoiceRoomDialog
import com.example.ui.theme.ConnectoAccent
import com.example.ui.theme.ConnectoLiveGreen
import com.example.ui.theme.ConnectoOutline
import com.example.ui.theme.ConnectoPrimary
import com.example.ui.theme.ConnectoSurface
import com.example.ui.theme.ConnectoSurfaceElevated
import com.example.ui.theme.ConnectoWarningAmber

@Composable
fun VoiceRoomsHubScreen(
    language: AppLanguage,
    voiceRooms: List<VoiceRoom>,
    communities: List<Community>,
    onOpenRoom: (String) -> Unit,
    onCreateRoom: (communityId: String, titleHi: String, titleEn: String, topicHi: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            if (communities.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = ConnectoPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("fab_create_voice_room")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = strings.createRoom)
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ConnectoTopBar(title = strings.voiceRoomsTitle)

            if (voiceRooms.isEmpty()) {
                ConnectoEmptyState(
                    title = strings.voiceRoomsTitle,
                    body = strings.onboardingBody2,
                    icon = Icons.Filled.RecordVoiceOver,
                    actionLabel = if (communities.isNotEmpty()) strings.createRoom else null,
                    onAction = if (communities.isNotEmpty()) { { showCreateDialog = true } } else null
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(voiceRooms, key = { it.id }) { room ->
                        val title = if (language == AppLanguage.HINDI) room.titleHi else room.titleEn
                        val topic = if (language == AppLanguage.HINDI) room.topicHi else room.topicEn
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                            border = BorderStroke(1.dp, ConnectoOutline),
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenRoom(room.id) }
                                .testTag("voice_room_card_${room.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = ConnectoLiveGreen.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ConnectoLiveGreen, modifier = Modifier.size(16.dp))
                                            Text(strings.liveBadge, style = MaterialTheme.typography.labelMedium, color = ConnectoLiveGreen)
                                        }
                                    }
                                    if (room.locked) {
                                        Icon(Icons.Filled.Lock, contentDescription = null, tint = ConnectoWarningAmber, modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(text = title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                if (topic.isNotBlank()) {
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = "${room.hostName} • ${room.participantCount} 🎧",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ConnectoAccent
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog && communities.isNotEmpty()) {
        CreateVoiceRoomDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { titleHi, titleEn, topicHi ->
                showCreateDialog = false
                onCreateRoom(communities.first().id, titleHi, titleEn, topicHi)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ModeratedVoiceRoomScreen(
    roomState: UiState<VoiceRoom?>,
    participants: List<VoiceParticipant>,
    currentUserId: String,
    isAdmin: Boolean,
    language: AppLanguage,
    audioStatus: VoiceEngineStatus,
    micLevel: Float,
    audioError: String?,
    speakerphoneEnabled: Boolean,
    onBack: () -> Unit,
    onSyncAudioPermission: (Boolean) -> Unit,
    onToggleMute: (currentlyMuted: Boolean, handRaised: Boolean, canSpeak: Boolean) -> Unit,
    onToggleHandRaise: (currentlyMuted: Boolean, currentlyRaised: Boolean) -> Unit,
    onToggleSpeakerphone: () -> Unit,
    onPromoteToSpeaker: (String) -> Unit,
    onDemoteToListener: (String) -> Unit,
    onMuteParticipant: (String, String) -> Unit,
    onToggleLock: (Boolean) -> Unit,
    onEndRoom: () -> Unit,
    onLeaveRoom: () -> Unit,
    onReportRoomOrUser: (targetType: String, targetId: String) -> Unit
) {
    val strings = LocalAppStrings.current
    val context = LocalContext.current

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var showPermissionDialog by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        onSyncAudioPermission(granted)
    }

    val me = remember(participants, currentUserId) {
        participants.firstOrNull { it.userId == currentUserId }
    }
    val canSpeak = me?.role in listOf("host", "moderator", "speaker")

    LaunchedEffect(canSpeak, hasMicPermission) {
        onSyncAudioPermission(canSpeak && hasMicPermission)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(
            title = strings.voiceRoomsTitle,
            onBack = onBack,
            actions = {
                val room = (roomState as? UiState.Success)?.data
                if (room != null) {
                    IconButton(onClick = { onReportRoomOrUser("voice_room", room.id) }) {
                        Icon(Icons.Filled.Flag, contentDescription = strings.reportTitle, tint = ConnectoAccent)
                    }
                }
            }
        )

        when (roomState) {
            is UiState.Loading -> ConnectoLoadingState()
            is UiState.Error -> ConnectoErrorState(message = roomState.message)
            is UiState.Success -> {
                val room = roomState.data
                if (room == null || room.status == "ended") {
                    ConnectoEmptyState(
                        title = strings.endRoom,
                        body = strings.voiceRoomsTitle,
                        icon = Icons.Filled.MicOff,
                        actionLabel = strings.close,
                        onAction = onBack
                    )
                } else {
                    val isMod = isAdmin || room.hostId == currentUserId || room.moderatorUids.contains(currentUserId)
                    val title = if (language == AppLanguage.HINDI) room.titleHi else room.titleEn
                    val topic = if (language == AppLanguage.HINDI) room.topicHi else room.topicEn
                    val speakers = participants.filter { it.role in listOf("host", "moderator", "speaker") }
                    val listeners = participants.filter { it.role == "listener" }

                    Column(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                                    border = BorderStroke(1.dp, ConnectoPrimary.copy(alpha = 0.5f)),
                                    shape = RoundedCornerShape(22.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = title, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                            if (isMod) {
                                                IconButton(onClick = { onToggleLock(room.locked) }) {
                                                    Icon(
                                                        imageVector = if (room.locked) Icons.Filled.Lock else Icons.Filled.LockOpen,
                                                        contentDescription = if (room.locked) strings.unlockRoom else strings.lockRoom,
                                                        tint = if (room.locked) ConnectoWarningAmber else ConnectoAccent
                                                    )
                                                }
                                            }
                                        }
                                        if (topic.isNotBlank()) {
                                            Text(
                                                text = topic,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        // Live Audio Engine Telemetry Indicator
                                        val levelAnim by animateFloatAsState(targetValue = micLevel, label = "mic_level")
                                        Surface(
                                            color = ConnectoSurfaceElevated,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (audioStatus == VoiceEngineStatus.ACTIVE_SPEAKING) Icons.Filled.GraphicEq else Icons.Filled.MicOff,
                                                    contentDescription = null,
                                                    tint = if (audioStatus == VoiceEngineStatus.ACTIVE_SPEAKING) ConnectoLiveGreen else ConnectoAccent
                                                )
                                                Text(
                                                    text = if (audioStatus == VoiceEngineStatus.ACTIVE_SPEAKING) strings.audioActiveLabel else strings.audioMutedLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .width(48.dp)
                                                        .height(6.dp)
                                                        .clip(CircleShape)
                                                        .background(ConnectoOutline)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .fillMaxWidth(levelAnim.coerceIn(0.05f, 1f))
                                                            .height(6.dp)
                                                            .background(ConnectoLiveGreen)
                                                    )
                                                }
                                            }
                                        }

                                        if (audioError != null) {
                                            Text(
                                                text = audioError,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "${strings.speakersSection} (${speakers.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }

                            item {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    speakers.forEach { sp ->
                                        val activeRing = !sp.muted && (sp.userId != currentUserId || micLevel > 0.08f)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .width(96.dp)
                                                .clickable {
                                                    if (sp.userId != currentUserId) {
                                                        onReportRoomOrUser("user", sp.userId)
                                                    }
                                                }
                                        ) {
                                            Box {
                                                UserAvatarImage(
                                                    avatarKey = sp.avatarKey,
                                                    contentDescription = sp.displayName,
                                                    size = 64.dp,
                                                    borderColor = if (activeRing) ConnectoLiveGreen else ConnectoAccent,
                                                    modifier = if (activeRing) {
                                                        Modifier.border(2.5.dp, ConnectoLiveGreen, CircleShape)
                                                    } else Modifier
                                                )
                                                Surface(
                                                    shape = CircleShape,
                                                    color = if (sp.muted) ConnectoSurfaceElevated else ConnectoLiveGreen,
                                                    modifier = Modifier
                                                        .align(Alignment.BottomEnd)
                                                        .size(22.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = if (sp.muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = sp.displayName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = sp.role.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ConnectoAccent
                                            )
                                            if (isMod && sp.userId != room.hostId && sp.userId != currentUserId) {
                                                Row {
                                                    IconButton(onClick = { onMuteParticipant(sp.userId, sp.role) }) {
                                                        Icon(Icons.Filled.MicOff, contentDescription = strings.muteMic, tint = ConnectoWarningAmber, modifier = Modifier.size(18.dp))
                                                    }
                                                    IconButton(onClick = { onDemoteToListener(sp.userId) }) {
                                                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = strings.moveToListener, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Text(
                                    text = "${strings.listenersSection} (${listeners.size})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                            }

                            items(listeners, key = { it.id }) { listener ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            UserAvatarImage(
                                                avatarKey = listener.avatarKey,
                                                contentDescription = listener.displayName,
                                                size = 40.dp
                                            )
                                            Text(
                                                text = listener.displayName,
                                                style = MaterialTheme.typography.bodyLarge,
                                                color = Color.White
                                            )
                                            if (listener.handRaised) {
                                                Icon(Icons.Filled.PanTool, contentDescription = strings.raiseHand, tint = ConnectoWarningAmber)
                                            }
                                        }
                                        if (isMod) {
                                            TextButton(onClick = { onPromoteToSpeaker(listener.userId) }) {
                                                Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.makeSpeaker)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Voice Room Control Dock
                        Surface(
                            color = ConnectoSurface,
                            tonalElevation = 8.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (room.hostId == currentUserId) onEndRoom() else onLeaveRoom()
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.testTag("voice_leave_end_button")
                                ) {
                                    Text(if (room.hostId == currentUserId) strings.endRoom else strings.leaveRoom)
                                }

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = onToggleSpeakerphone,
                                        modifier = Modifier.testTag("voice_speakerphone_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                            contentDescription = "Speakerphone",
                                            tint = if (speakerphoneEnabled) ConnectoAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    if (!canSpeak) {
                                        IconButton(
                                            onClick = {
                                                onToggleHandRaise(me?.muted ?: true, me?.handRaised ?: false)
                                            },
                                            modifier = Modifier.testTag("voice_raise_hand_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.PanTool,
                                                contentDescription = if (me?.handRaised == true) strings.lowerHand else strings.raiseHand,
                                                tint = if (me?.handRaised == true) ConnectoWarningAmber else Color.White
                                            )
                                        }
                                    } else {
                                        val muted = me?.muted ?: true
                                        Surface(
                                            shape = CircleShape,
                                            color = if (muted) ConnectoSurfaceElevated else ConnectoLiveGreen
                                        ) {
                                            IconButton(
                                                onClick = {
                                                    if (!hasMicPermission && muted) {
                                                        showPermissionDialog = true
                                                    } else {
                                                        onToggleMute(muted, me?.handRaised ?: false, canSpeak)
                                                    }
                                                },
                                                modifier = Modifier.testTag("voice_mic_toggle_button")
                                            ) {
                                                Icon(
                                                    imageVector = if (muted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                                    contentDescription = if (muted) strings.unmuteMic else strings.muteMic,
                                                    tint = Color.White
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
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = { Text(strings.micPermissionTitle) },
            text = { Text(strings.micPermissionBody) },
            confirmButton = {
                Button(onClick = {
                    showPermissionDialog = false
                    micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }) {
                    Text(strings.grantPermission)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

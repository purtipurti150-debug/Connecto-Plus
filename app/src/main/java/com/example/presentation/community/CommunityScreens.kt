package com.example.presentation.community

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.ConnectoEmptyState
import com.example.core.ui.ConnectoErrorState
import com.example.core.ui.ConnectoLoadingState
import com.example.core.ui.ConnectoTopBar
import com.example.core.ui.GradientPrimaryButton
import com.example.core.ui.MediaAssets
import com.example.core.ui.UiState
import com.example.core.ui.UserAvatarImage
import com.example.domain.model.Community
import com.example.domain.model.CommunityMember
import com.example.presentation.home.CommunityCard
import com.example.ui.theme.ConnectoAccent
import com.example.ui.theme.ConnectoOutline
import com.example.ui.theme.ConnectoOutlineVariant
import com.example.ui.theme.ConnectoPrimary
import com.example.ui.theme.ConnectoSurface
import com.example.ui.theme.ConnectoSurfaceElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CommunityDiscoveryScreen(
    language: AppLanguage,
    communitiesState: UiState<List<Community>>,
    memberships: List<CommunityMember>,
    canLoadMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    onOpenCommunity: (String) -> Unit,
    onJoinCommunity: (String) -> Unit,
    onCreateCommunity: (nameHi: String, nameEn: String, descHi: String, descEn: String, category: String, bannerKey: String) -> Unit,
    onSetupStarterSpaces: () -> Unit
) {
    val strings = LocalAppStrings.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedCategory by rememberSaveable { mutableStateOf("all") }
    var showCreateDialog by rememberSaveable { mutableStateOf(false) }

    val joinedIds = remember(memberships) { memberships.map { it.communityId }.toSet() }
    val categories = listOf("all", "culture", "tech", "music", "lifestyle", "general")

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                containerColor = ConnectoPrimary,
                contentColor = Color.White,
                modifier = Modifier.testTag("fab_create_community")
            ) {
                Icon(Icons.Filled.Add, contentDescription = strings.createCommunity)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ConnectoTopBar(title = strings.discoverTitle)

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = Color.Transparent,
                contentColor = ConnectoAccent
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(strings.discoverTab) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("${strings.joinedTab} (${joinedIds.size})") }
                )
            }

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.uppercase(), style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ConnectoPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = ConnectoSurfaceElevated
                        )
                    )
                }
            }

            when (communitiesState) {
                is UiState.Loading -> ConnectoLoadingState()
                is UiState.Error -> ConnectoErrorState(message = communitiesState.message)
                is UiState.Success -> {
                    val filtered = communitiesState.data.filter { comm ->
                        val tabOk = if (selectedTab == 1) joinedIds.contains(comm.id) else true
                        val catOk = selectedCategory == "all" || comm.category.equals(selectedCategory, ignoreCase = true)
                        tabOk && catOk
                    }

                    if (filtered.isEmpty()) {
                        ConnectoEmptyState(
                            title = strings.emptyCommunitiesTitle,
                            body = strings.emptyCommunitiesBody,
                            icon = Icons.Filled.Groups,
                            actionLabel = if (communitiesState.data.isEmpty()) strings.setupStarterSpaces else strings.createCommunity,
                            onAction = {
                                if (communitiesState.data.isEmpty()) onSetupStarterSpaces()
                                else showCreateDialog = true
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filtered, key = { it.id }) { community ->
                                CommunityCard(
                                    community = community,
                                    language = language,
                                    isJoined = joinedIds.contains(community.id),
                                    membersLabel = strings.membersCountLabel,
                                    joinLabel = strings.joinCommunity,
                                    onCardClick = { onOpenCommunity(community.id) },
                                    onJoinClick = { onJoinCommunity(community.id) }
                                )
                            }
                            if (canLoadMore && selectedTab == 0) {
                                item(key = "load_more_communities") {
                                    OutlinedButton(
                                        onClick = onLoadMore,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("communities_load_more_button")
                                    ) {
                                        Text(strings.loadMore)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateCommunityDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { nameHi, nameEn, descHi, descEn, cat, banner ->
                showCreateDialog = false
                onCreateCommunity(nameHi, nameEn, descHi, descEn, cat, banner)
            }
        )
    }
}

@Composable
fun CreateCommunityDialog(
    onDismiss: () -> Unit,
    onCreate: (nameHi: String, nameEn: String, descHi: String, descEn: String, category: String, bannerKey: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var nameHi by rememberSaveable { mutableStateOf("") }
    var nameEn by rememberSaveable { mutableStateOf("") }
    var descHi by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("culture") }
    var bannerKey by rememberSaveable { mutableStateOf(MediaAssets.AVATAR_SPOTLIGHT) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createCommunity) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = nameHi,
                    onValueChange = { nameHi = it; error = null },
                    label = { Text("नाम (हिंदी / Name)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text("English Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = descHi,
                    onValueChange = { descHi = it; error = null },
                    label = { Text("विवरण / Description") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("culture", "tech", "music").forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MediaAssets.communityBannerKeys.forEach { key ->
                        UserAvatarImage(
                            avatarKey = key,
                            contentDescription = key,
                            size = 42.dp,
                            borderColor = if (bannerKey == key) ConnectoAccent else Color.Transparent,
                            modifier = Modifier.clickable { bannerKey = key }
                        )
                    }
                }
                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (nameHi.trim().length < 2 || descHi.trim().length < 4) {
                    error = "कृपया नाम और विवरण दर्ज करें / Enter valid name & description"
                } else {
                    onCreate(nameHi, nameEn.ifBlank { nameHi }, descHi, descHi, category, bannerKey)
                }
            }) {
                Text(strings.createCommunity)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun CommunityDetailScreen(
    communityState: UiState<Community?>,
    members: List<CommunityMember>,
    canLoadMoreMembers: Boolean = false,
    onLoadMoreMembers: () -> Unit = {},
    currentUserId: String,
    isAdmin: Boolean,
    language: AppLanguage,
    onBack: () -> Unit,
    onJoin: (String) -> Unit,
    onLeave: (String) -> Unit,
    onOpenChat: (String) -> Unit,
    onStartVoiceRoom: (communityId: String, titleHi: String, titleEn: String, topicHi: String) -> Unit,
    onModerateMember: (communityId: String, targetUserId: String, newStatus: String) -> Unit,
    onReportCommunity: (String) -> Unit,
    onReportUser: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var showRoomDialog by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(
            title = strings.navCommunities,
            onBack = onBack,
            actions = {
                val comm = (communityState as? UiState.Success)?.data
                if (comm != null) {
                    IconButton(onClick = { onReportCommunity(comm.id) }) {
                        Icon(Icons.Filled.Flag, contentDescription = strings.reportTitle, tint = ConnectoAccent)
                    }
                }
            }
        )

        when (communityState) {
            is UiState.Loading -> ConnectoLoadingState()
            is UiState.Error -> ConnectoErrorState(message = communityState.message)
            is UiState.Success -> {
                val community = communityState.data
                if (community == null) {
                    ConnectoEmptyState(
                        title = strings.emptyCommunitiesTitle,
                        body = strings.emptyCommunitiesBody
                    )
                } else {
                    val isMember = members.any { it.userId == currentUserId }
                    val isMod = isAdmin || community.ownerId == currentUserId || community.moderatorUids.contains(currentUserId)
                    val name = if (language == AppLanguage.HINDI) community.nameHi else community.nameEn
                    val desc = if (language == AppLanguage.HINDI) community.descriptionHi else community.descriptionEn
                    val guidelines = if (language == AppLanguage.HINDI) community.guidelinesHi else community.guidelinesEn
                    val bannerRes = MediaAssets.drawableForKey(community.bannerKey)
                    val previewPainter = if (LocalInspectionMode.current) painterResource(bannerRes) else null

                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                            ) {
                                AsyncImage(
                                    model = bannerRes,
                                    contentDescription = name,
                                    placeholder = previewPainter,
                                    error = previewPainter,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC100B1D))))
                                )
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = name, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Badge(containerColor = ConnectoSurfaceElevated, contentColor = ConnectoAccent) {
                                    Text(
                                        text = "${community.memberCount} ${strings.membersCountLabel}",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (!isMember) {
                                    GradientPrimaryButton(
                                        text = strings.joinCommunity,
                                        onClick = { onJoin(community.id) },
                                        modifier = Modifier.fillMaxWidth(),
                                        testTag = "detail_join_button"
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        GradientPrimaryButton(
                                            text = strings.openGroupChat,
                                            onClick = { onOpenChat(community.id) },
                                            modifier = Modifier.weight(1f),
                                            testTag = "detail_open_chat_button"
                                        )
                                        OutlinedButton(
                                            onClick = { showRoomDialog = true },
                                            shape = RoundedCornerShape(16.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(52.dp)
                                                .testTag("detail_start_voice_button")
                                        ) {
                                            Icon(Icons.Filled.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.startVoiceRoom, maxLines = 1)
                                        }
                                    }
                                    if (community.ownerId != currentUserId) {
                                        TextButton(
                                            onClick = { onLeave(community.id) },
                                            modifier = Modifier.align(Alignment.End)
                                        ) {
                                            Text(strings.leaveCommunity, color = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                }
                            }
                        }

                        if (guidelines.isNotBlank()) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                                    border = BorderStroke(1.dp, ConnectoOutline),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(Icons.Filled.Shield, contentDescription = null, tint = ConnectoAccent)
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = strings.communityGuidelines,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = Color.White
                                            )
                                            Text(
                                                text = guidelines,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Text(
                                text = "${strings.membersTitle} (${members.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                        }

                        items(members, key = { it.id }) { member ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                                border = BorderStroke(1.dp, ConnectoOutlineVariant),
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
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        UserAvatarImage(
                                            avatarKey = member.avatarKey,
                                            contentDescription = member.displayName,
                                            size = 42.dp
                                        )
                                        Column {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = member.displayName,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = Color.White
                                                )
                                                if (member.role == "owner" || member.role == "moderator") {
                                                    Surface(
                                                        color = ConnectoPrimary.copy(alpha = 0.25f),
                                                        shape = RoundedCornerShape(8.dp)
                                                    ) {
                                                        Text(
                                                            text = if (member.role == "owner") strings.ownerBadge else strings.moderatorBadge,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = ConnectoAccent,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = "@${member.handle}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    if (member.userId != currentUserId) {
                                        Row {
                                            if (isMod) {
                                                IconButton(onClick = { onModerateMember(community.id, member.userId, "muted") }) {
                                                    Icon(Icons.Filled.VolumeOff, contentDescription = strings.muteMember, tint = ConnectoAccent)
                                                }
                                                IconButton(onClick = { onModerateMember(community.id, member.userId, "banned") }) {
                                                    Icon(Icons.Filled.Block, contentDescription = strings.banMember, tint = MaterialTheme.colorScheme.error)
                                                }
                                            }
                                            IconButton(onClick = { onReportUser(member.userId) }) {
                                                Icon(Icons.Filled.Flag, contentDescription = strings.reportTitle, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (canLoadMoreMembers) {
                            item(key = "load_more_members") {
                                OutlinedButton(
                                    onClick = onLoadMoreMembers,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("members_load_more_button")
                                ) {
                                    Text(strings.loadMore)
                                }
                            }
                        }
                    }

                    if (showRoomDialog) {
                        CreateVoiceRoomDialog(
                            onDismiss = { showRoomDialog = false },
                            onCreate = { titleHi, titleEn, topicHi ->
                                showRoomDialog = false
                                onStartVoiceRoom(community.id, titleHi, titleEn, topicHi)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreateVoiceRoomDialog(
    onDismiss: () -> Unit,
    onCreate: (titleHi: String, titleEn: String, topicHi: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var titleHi by rememberSaveable { mutableStateOf("") }
    var topicHi by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.createRoom) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = titleHi,
                    onValueChange = { titleHi = it; error = null },
                    label = { Text(strings.roomTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = topicHi,
                    onValueChange = { topicHi = it },
                    label = { Text(strings.roomTopicLabel) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (titleHi.trim().length < 2) {
                    error = "कम से कम 2 अक्षरों का शीर्षक दें"
                } else {
                    onCreate(titleHi.trim(), titleHi.trim(), topicHi.trim())
                }
            }) {
                Text(strings.createRoom)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

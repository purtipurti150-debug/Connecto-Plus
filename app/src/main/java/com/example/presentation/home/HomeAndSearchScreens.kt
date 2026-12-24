package com.example.presentation.home

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.domain.model.UserProfile
import com.example.domain.model.VoiceRoom
import com.example.ui.theme.ConnectoAccent
import com.example.ui.theme.ConnectoLiveGreen
import com.example.ui.theme.ConnectoOutline
import com.example.ui.theme.ConnectoOutlineVariant
import com.example.ui.theme.ConnectoPrimary
import com.example.ui.theme.ConnectoSecondary
import com.example.ui.theme.ConnectoSurface
import com.example.ui.theme.ConnectoSurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    language: AppLanguage,
    communitiesState: UiState<List<Community>>,
    memberships: List<CommunityMember>,
    activeVoiceRooms: List<VoiceRoom>,
    onOpenSearch: () -> Unit,
    onOpenSafetyCenter: () -> Unit,
    onOpenVideoPlayer: () -> Unit,
    onOpenCommunity: (String) -> Unit,
    onJoinCommunity: (String) -> Unit,
    onOpenVoiceRoom: (String) -> Unit,
    onOpenDiscover: () -> Unit,
    onCreateCommunityClick: () -> Unit,
    onSetupStarterSpaces: () -> Unit
) {
    val strings = LocalAppStrings.current
    val joinedIds = remember(memberships) { memberships.map { it.communityId }.toSet() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    UserAvatarImage(
                        avatarKey = profile.avatarKey,
                        contentDescription = profile.displayName,
                        size = 48.dp
                    )
                    Column {
                        Text(
                            text = "${strings.homeGreeting}, ${profile.displayName}",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "@${profile.handle} • ${strings.tagline}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ConnectoAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onOpenSearch,
                        modifier = Modifier.testTag("home_search_button")
                    ) {
                        Icon(Icons.Filled.Search, contentDescription = strings.search, tint = Color.White)
                    }
                    IconButton(
                        onClick = onOpenSafetyCenter,
                        modifier = Modifier.testTag("home_safety_button")
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = strings.safetyCenterTitle, tint = ConnectoAccent)
                    }
                }
            }
        }

        // Quick Search Entry Card
        item {
            Surface(
                color = ConnectoSurface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, ConnectoOutlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenSearch)
                    .testTag("home_quick_search_card")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = ConnectoAccent)
                    Text(
                        text = strings.quickSearchHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Featured Supplied MP4 Video Spotlight Card
        item {
            FeaturedVideoSpotlightCard(
                title = strings.featuredVideoTitle,
                subtitle = strings.featuredVideoSubtitle,
                ctaLabel = strings.watchVideo,
                onClick = onOpenVideoPlayer
            )
        }

        // Live Voice Rooms Carousel
        if (activeVoiceRooms.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.liveVoiceRooms,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(activeVoiceRooms, key = { it.id }) { room ->
                            LiveVoiceRoomMiniCard(
                                room = room,
                                language = language,
                                liveLabel = strings.liveBadge,
                                onClick = { onOpenVoiceRoom(room.id) }
                            )
                        }
                    }
                }
            }
        }

        // Community Photo Moments Gallery (integrating supplied user photos)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (language == AppLanguage.HINDI) "समुदाय फ़ोटो गैलरी" else "Community Moments",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(MediaAssets.presetAvatarKeys) { photoKey ->
                        val resId = MediaAssets.drawableForKey(photoKey)
                        val previewPainter = if (LocalInspectionMode.current) painterResource(resId) else null
                        AsyncImage(
                            model = resId,
                            contentDescription = photoKey,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 128.dp, height = 160.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                    }
                }
            }
        }

        // Featured Communities List
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.activeCommunities,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onOpenDiscover) {
                        Text(strings.seeAll, color = ConnectoAccent)
                    }
                    IconButton(
                        onClick = onCreateCommunityClick,
                        modifier = Modifier.testTag("home_create_community_btn")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = strings.createCommunity, tint = ConnectoAccent)
                    }
                }
            }
        }

        when (communitiesState) {
            is UiState.Loading -> item { ConnectoLoadingState() }
            is UiState.Error -> item { ConnectoErrorState(message = communitiesState.message) }
            is UiState.Success -> {
                val communities = communitiesState.data
                if (communities.isEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            ConnectoEmptyState(
                                title = strings.emptyCommunitiesTitle,
                                body = strings.emptyCommunitiesBody,
                                icon = Icons.Filled.Groups,
                                actionLabel = strings.setupStarterSpaces,
                                onAction = onSetupStarterSpaces
                            )
                            OutlinedButton(
                                onClick = onCreateCommunityClick,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(strings.createCommunity)
                            }
                        }
                    }
                } else {
                    items(communities, key = { it.id }) { community ->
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
                }
            }
        }
    }
}

@Composable
fun FeaturedVideoSpotlightCard(
    title: String,
    subtitle: String,
    ctaLabel: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    var thumbnailBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val isPreview = LocalInspectionMode.current

    LaunchedEffect(Unit) {
        if (!isPreview) {
            thumbnailBitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val retriever = MediaMetadataRetriever()
                    val uri = Uri.parse("android.resource://${context.packageName}/${MediaAssets.featuredCommunityVideo}")
                    retriever.setDataSource(context, uri)
                    val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    retriever.release()
                    frame
                }.getOrNull()
            }
        }
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
        border = BorderStroke(1.dp, ConnectoOutline),
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("home_video_spotlight_card")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                val bmp = thumbnailBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    val fallbackRes = MediaAssets.drawableForKey(MediaAssets.AVATAR_SPOTLIGHT)
                    val previewPainter = if (isPreview) painterResource(fallbackRes) else null
                    AsyncImage(
                        model = fallbackRes,
                        contentDescription = title,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC100B1D))
                            )
                        )
                )

                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.VolumeOff, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text("MP4", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = ConnectoPrimary.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = ctaLabel,
                            tint = Color.White,
                            modifier = Modifier.size(34.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(12.dp))
                FilledTonalButton(onClick = onClick) {
                    Text(ctaLabel)
                }
            }
        }
    }
}

@Composable
fun LiveVoiceRoomMiniCard(
    room: VoiceRoom,
    language: AppLanguage,
    liveLabel: String,
    onClick: () -> Unit
) {
    val title = if (language == AppLanguage.HINDI) room.titleHi else room.titleEn
    Card(
        colors = CardDefaults.cardColors(containerColor = ConnectoSurfaceElevated),
        border = BorderStroke(1.dp, ConnectoPrimary.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .width(240.dp)
            .clickable(onClick = onClick)
            .testTag("voice_room_mini_${room.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = ConnectoLiveGreen.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ConnectoLiveGreen, modifier = Modifier.size(14.dp))
                        Text(liveLabel, style = MaterialTheme.typography.labelSmall, color = ConnectoLiveGreen)
                    }
                }
                Text(
                    text = "${room.participantCount} 🎧",
                    style = MaterialTheme.typography.labelMedium,
                    color = ConnectoAccent
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = room.hostName,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CommunityCard(
    community: Community,
    language: AppLanguage,
    isJoined: Boolean,
    membersLabel: String,
    joinLabel: String,
    onCardClick: () -> Unit,
    onJoinClick: () -> Unit
) {
    val name = if (language == AppLanguage.HINDI) community.nameHi else community.nameEn
    val desc = if (language == AppLanguage.HINDI) community.descriptionHi else community.descriptionEn
    val bannerRes = MediaAssets.drawableForKey(community.bannerKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(bannerRes) else null

    Card(
        colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
        border = BorderStroke(1.dp, ConnectoOutlineVariant),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCardClick)
            .testTag("community_card_${community.id}")
    ) {
        Column {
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
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC100B1D)))
                        )
                )
                Surface(
                    color = ConnectoPrimary.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                ) {
                    Text(
                        text = community.category.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(text = name, style = MaterialTheme.typography.titleLarge, color = Color.White)
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Badge(containerColor = ConnectoSurfaceElevated, contentColor = ConnectoAccent) {
                        Text(
                            text = "${community.memberCount} $membersLabel",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (!isJoined) {
                        GradientPrimaryButton(
                            text = joinLabel,
                            onClick = onJoinClick,
                            testTag = "join_community_btn_${community.id}"
                        )
                    } else {
                        FilledTonalButton(onClick = onCardClick) {
                            Text(if (language == AppLanguage.HINDI) "खोलें" else "Open")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchScreen(
    language: AppLanguage,
    communitiesState: UiState<List<Community>>,
    voiceRooms: List<VoiceRoom>,
    onBack: () -> Unit,
    onOpenCommunity: (String) -> Unit,
    onOpenVoiceRoom: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    var query by rememberSaveable { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(title = strings.search, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.quickSearchHint) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input_field")
            )

            val q = query.trim().lowercase()
            val communities = (communitiesState as? UiState.Success)?.data.orEmpty().filter {
                q.isEmpty() ||
                    it.nameHi.lowercase().contains(q) ||
                    it.nameEn.lowercase().contains(q) ||
                    it.descriptionHi.lowercase().contains(q) ||
                    it.descriptionEn.lowercase().contains(q) ||
                    it.category.lowercase().contains(q)
            }
            val matchedRooms = voiceRooms.filter {
                q.isEmpty() ||
                    it.titleHi.lowercase().contains(q) ||
                    it.titleEn.lowercase().contains(q) ||
                    it.hostName.lowercase().contains(q)
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (matchedRooms.isNotEmpty()) {
                    item {
                        Text(
                            text = strings.liveVoiceRooms,
                            style = MaterialTheme.typography.titleMedium,
                            color = ConnectoAccent
                        )
                    }
                    items(matchedRooms, key = { "sr_${it.id}" }) { room ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenVoiceRoom(room.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ConnectoLiveGreen)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (language == AppLanguage.HINDI) room.titleHi else room.titleEn,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White
                                    )
                                    Text(
                                        text = "${room.hostName} • ${room.participantCount}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = strings.activeCommunities,
                        style = MaterialTheme.typography.titleMedium,
                        color = ConnectoAccent
                    )
                }

                if (communities.isEmpty() && matchedRooms.isEmpty()) {
                    item {
                        ConnectoEmptyState(
                            title = strings.emptyCommunitiesTitle,
                            body = strings.quickSearchHint,
                            icon = Icons.Filled.Search
                        )
                    }
                } else {
                    items(communities, key = { "sc_${it.id}" }) { community ->
                        CommunityCard(
                            community = community,
                            language = language,
                            isJoined = true,
                            membersLabel = strings.membersCountLabel,
                            joinLabel = strings.joinCommunity,
                            onCardClick = { onOpenCommunity(community.id) },
                            onJoinClick = { onOpenCommunity(community.id) }
                        )
                    }
                }
            }
        }
    }
}

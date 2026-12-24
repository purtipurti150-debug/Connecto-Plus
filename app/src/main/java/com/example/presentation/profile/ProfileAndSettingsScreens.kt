package com.example.presentation.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.ConnectoTopBar
import com.example.core.ui.GradientPrimaryButton
import com.example.core.ui.MediaAssets
import com.example.core.ui.UserAvatarImage
import com.example.domain.model.UserPrivateSettings
import com.example.domain.model.UserProfile
import com.example.ui.theme.ConnectoAccent
import com.example.ui.theme.ConnectoOutline
import com.example.ui.theme.ConnectoOutlineVariant
import com.example.ui.theme.ConnectoPrimary
import com.example.ui.theme.ConnectoSurface
import com.example.ui.theme.ConnectoSurfaceElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UserProfileScreen(
    profile: UserProfile,
    isAdmin: Boolean,
    onEditProfile: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSafety: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = LocalAppStrings.current
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ConnectoTopBar(
                title = strings.profileTitle,
                actions = {
                    IconButton(onClick = onOpenSettings, modifier = Modifier.testTag("profile_settings_btn")) {
                        Icon(Icons.Filled.Settings, contentDescription = strings.settingsTitle, tint = Color.White)
                    }
                }
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                border = BorderStroke(1.dp, ConnectoOutline),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        UserAvatarImage(
                            avatarKey = profile.avatarKey,
                            contentDescription = profile.displayName,
                            size = 76.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = profile.displayName, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                            Text(text = "@${profile.handle}", style = MaterialTheme.typography.bodyMedium, color = ConnectoAccent)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "${strings.userIdLabel}: ${profile.userId.take(10)}…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                IconButton(onClick = { clipboard.setText(AnnotatedString(profile.userId)) }) {
                                    Icon(Icons.Filled.ContentCopy, contentDescription = strings.userIdLabel, modifier = Modifier.size(16.dp), tint = ConnectoAccent)
                                }
                            }
                        }
                    }

                    if (profile.bio.isNotBlank() && profile.bioVisible) {
                        Text(
                            text = profile.bio,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (profile.interests.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            profile.interests.forEach { tag ->
                                Surface(
                                    color = ConnectoPrimary.copy(alpha = 0.22f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ConnectoAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onEditProfile,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("profile_edit_btn")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.editProfileTitle)
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                ProfileMenuRow(
                    icon = Icons.Filled.AdminPanelSettings,
                    title = strings.adminModerationTitle,
                    accent = ConnectoAccent,
                    onClick = onOpenAdminDashboard,
                    testTag = "menu_admin_moderation"
                )
            }
        }

        item {
            ProfileMenuRow(
                icon = Icons.Filled.Settings,
                title = strings.settingsTitle,
                onClick = onOpenSettings,
                testTag = "menu_settings"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.Lock,
                title = strings.privacySettingsTitle,
                onClick = onOpenPrivacy,
                testTag = "menu_privacy"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.Filled.Shield,
                title = strings.safetyCenterTitle,
                onClick = onOpenSafety,
                testTag = "menu_safety"
            )
        }
        item {
            ProfileMenuRow(
                icon = Icons.AutoMirrored.Filled.HelpOutline,
                title = strings.helpCenterTitle,
                onClick = onOpenHelp,
                testTag = "menu_help"
            )
        }
        item {
            OutlinedButton(
                onClick = onSignOut,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("profile_sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(strings.signOut)
            }
        }
    }
}

@Composable
private fun ProfileMenuRow(
    icon: ImageVector,
    title: String,
    accent: Color = Color.White,
    onClick: () -> Unit,
    testTag: String
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
        border = BorderStroke(1.dp, ConnectoOutlineVariant),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent)
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = accent)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditProfileScreen(
    profile: UserProfile,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSave: (displayName: String, handle: String, avatarKey: String, bio: String, bioVisible: Boolean, interests: List<String>) -> Unit
) {
    val strings = LocalAppStrings.current
    var displayName by rememberSaveable { mutableStateOf(profile.displayName) }
    var handle by rememberSaveable { mutableStateOf(profile.handle) }
    var avatarKey by rememberSaveable { mutableStateOf(profile.avatarKey) }
    var bio by rememberSaveable { mutableStateOf(profile.bio) }
    var bioVisible by rememberSaveable { mutableStateOf(profile.bioVisible) }
    var error by remember { mutableStateOf<String?>(null) }

    val availableInterests = listOf(
        "संस्कृति / Culture",
        "संगीत / Music",
        "टेक्नोलॉजी / Tech",
        "किताबें / Books",
        "फ़ोटोग्राफ़ी / Photo",
        "करियर / Career"
    )
    val selectedInterests = remember { mutableStateListOf<String>().apply { addAll(profile.interests) } }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarKey = MediaAssets.AVATAR_SPOTLIGHT
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(title = strings.editProfileTitle, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MediaAssets.presetAvatarKeys.forEach { key ->
                    val selected = avatarKey == key
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .clickable { avatarKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        UserAvatarImage(
                            avatarKey = key,
                            contentDescription = key,
                            size = 54.dp,
                            borderColor = if (selected) ConnectoAccent else Color.Transparent
                        )
                        if (selected) {
                            Surface(
                                color = ConnectoPrimary,
                                shape = CircleShape,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .size(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.pickFromGallery, style = MaterialTheme.typography.labelSmall)
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it; error = null },
                label = { Text(strings.displayNameLabel) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it; error = null },
                label = { Text(strings.handleLabel) },
                prefix = { Text("@") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { if (it.length <= 240) bio = it },
                label = { Text(strings.bioLabel) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.bioPublicLabel, modifier = Modifier.weight(1f))
                Switch(checked = bioVisible, onCheckedChange = { bioVisible = it })
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableInterests.forEach { item ->
                    val selected = selectedInterests.contains(item)
                    FilterChip(
                        selected = selected,
                        onClick = {
                            if (selected) selectedInterests.remove(item)
                            else if (selectedInterests.size < 8) selectedInterests.add(item)
                        },
                        label = { Text(item) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ConnectoPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = ConnectoSurfaceElevated
                        )
                    )
                }
            }

            if (error != null) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            }

            GradientPrimaryButton(
                text = if (isSubmitting) strings.loading else strings.save,
                enabled = !isSubmitting,
                onClick = {
                    val clean = handle.trim().lowercase()
                    when {
                        displayName.trim().length < 2 -> error = strings.validationNameError
                        !clean.matches(Regex("^[a-z0-9_]{3,32}$")) -> error = strings.validationHandleError
                        else -> onSave(displayName, clean, avatarKey, bio, bioVisible, selectedInterests.toList())
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "edit_profile_save_btn"
            )
        }
    }
}

@Composable
fun SettingsScreen(
    language: AppLanguage,
    privateSettings: UserPrivateSettings?,
    onBack: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onUpdateNotifications: (communities: Boolean, messages: Boolean, moderation: Boolean) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSafety: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val strings = LocalAppStrings.current
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val notifyComm = privateSettings?.notifyCommunities ?: true
    val notifyMsg = privateSettings?.notifyMessages ?: true
    val notifyMod = privateSettings?.notifyModeration ?: true

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(title = strings.settingsTitle, onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                    border = BorderStroke(1.dp, ConnectoOutline),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = language == lang,
                                    onClick = { onSelectLanguage(lang) },
                                    label = {
                                        Text(if (language == AppLanguage.HINDI) lang.labelHi else lang.labelEn)
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = ConnectoPrimary,
                                        selectedLabelColor = Color.White,
                                        containerColor = ConnectoSurfaceElevated
                                    ),
                                    modifier = Modifier.testTag("settings_lang_${lang.code}")
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                    border = BorderStroke(1.dp, ConnectoOutlineVariant),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.notificationsPrefTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        SettingSwitchRow(strings.notifyCommunitiesLabel, notifyComm) {
                            onUpdateNotifications(it, notifyMsg, notifyMod)
                        }
                        SettingSwitchRow(strings.notifyMessagesLabel, notifyMsg) {
                            onUpdateNotifications(notifyComm, it, notifyMod)
                        }
                        SettingSwitchRow(strings.notifyModerationLabel, notifyMod) {
                            onUpdateNotifications(notifyComm, notifyMsg, it)
                        }
                    }
                }
            }

            item {
                ProfileMenuRow(Icons.Filled.Lock, strings.privacySettingsTitle, onClick = onOpenPrivacy, testTag = "settings_privacy")
            }
            item {
                ProfileMenuRow(Icons.Filled.Shield, strings.safetyCenterTitle, onClick = onOpenSafety, testTag = "settings_safety")
            }
            item {
                ProfileMenuRow(Icons.AutoMirrored.Filled.HelpOutline, strings.helpCenterTitle, onClick = onOpenHelp, testTag = "settings_help")
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(strings.signOut)
                }
            }

            item {
                Button(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("settings_delete_account_btn")
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.deleteAccount)
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(strings.deleteAccount) },
            text = { Text(strings.deleteAccountConfirm) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAccount()
                    }
                ) {
                    Text(strings.delete)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun PrivacySettingsScreen(
    privateSettings: UserPrivateSettings?,
    onBack: () -> Unit,
    onUpdatePrivacy: (allowVoiceInvites: Boolean, discoverable: Boolean) -> Unit,
    onUnblockUser: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val allowVoice = privateSettings?.allowVoiceInvites ?: true
    val discoverable = privateSettings?.discoverableInCommunities ?: true
    val blocked = privateSettings?.blockedUserIds.orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(title = strings.privacySettingsTitle, onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                    border = BorderStroke(1.dp, ConnectoOutline),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Filled.Shield, contentDescription = null, tint = ConnectoAccent)
                        Text(
                            text = strings.privacyGuaranteeNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                }
            }

            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                    border = BorderStroke(1.dp, ConnectoOutlineVariant),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SettingSwitchRow(strings.allowVoiceInvitesLabel, allowVoice) {
                            onUpdatePrivacy(it, discoverable)
                        }
                        SettingSwitchRow(strings.discoverableLabel, discoverable) {
                            onUpdatePrivacy(allowVoice, it)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${strings.blockedUsersTitle} (${blocked.size})",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
            }

            if (blocked.isEmpty()) {
                item {
                    Text(
                        text = strings.noBlockedUsers,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(blocked, key = { it }) { blockedUid ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = blockedUid.take(14), style = MaterialTheme.typography.bodyMedium, color = Color.White)
                            TextButton(onClick = { onUnblockUser(blockedUid) }) {
                                Text(strings.unblockUser, color = ConnectoAccent)
                            }
                        }
                    }
                }
            }
        }
    }
}

package com.example.presentation.safety

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.ui.ConnectoEmptyState
import com.example.core.ui.ConnectoErrorState
import com.example.core.ui.ConnectoLoadingState
import com.example.core.ui.ConnectoTopBar
import com.example.core.ui.GradientPrimaryButton
import com.example.core.ui.UiState
import com.example.domain.model.AppNotification
import com.example.domain.model.ModerationAction
import com.example.domain.model.SafetyReport
import com.example.ui.theme.ConnectoAccent
import com.example.ui.theme.ConnectoLiveGreen
import com.example.ui.theme.ConnectoOutline
import com.example.ui.theme.ConnectoOutlineVariant
import com.example.ui.theme.ConnectoPrimary
import com.example.ui.theme.ConnectoSurface
import com.example.ui.theme.ConnectoSurfaceElevated

@Composable
fun NotificationsScreen(
    language: AppLanguage,
    notificationsState: UiState<List<AppNotification>>,
    canLoadMore: Boolean = false,
    onLoadMore: () -> Unit = {},
    onMarkRead: (String) -> Unit,
    onMarkAllRead: (List<AppNotification>) -> Unit,
    onOpenSafetyCenter: () -> Unit
) {
    val strings = LocalAppStrings.current

    Column(modifier = Modifier.fillMaxSize()) {
        val currentList = (notificationsState as? UiState.Success)?.data.orEmpty()
        ConnectoTopBar(
            title = strings.notificationsTitle,
            actions = {
                if (currentList.any { !it.read }) {
                    TextButton(onClick = { onMarkAllRead(currentList) }) {
                        Icon(Icons.Filled.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp), tint = ConnectoAccent)
                        Spacer(Modifier.width(4.dp))
                        Text(strings.markAllRead, color = ConnectoAccent)
                    }
                }
            }
        )

        when (notificationsState) {
            is UiState.Loading -> ConnectoLoadingState()
            is UiState.Error -> ConnectoErrorState(message = notificationsState.message)
            is UiState.Success -> {
                if (notificationsState.data.isEmpty()) {
                    ConnectoEmptyState(
                        title = strings.notificationsTitle,
                        body = strings.emptyNotifications,
                        icon = Icons.Filled.NotificationsNone
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(notificationsState.data, key = { it.id }) { notif ->
                            val title = if (language == AppLanguage.HINDI) notif.titleHi else notif.titleEn
                            val body = if (language == AppLanguage.HINDI) notif.bodyHi else notif.bodyEn
                            Card(
                                colors = CardDefaults.cardColors(
                                    containerColor = if (notif.read) ConnectoSurface else ConnectoSurfaceElevated
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (notif.read) ConnectoOutlineVariant else ConnectoPrimary.copy(alpha = 0.6f)
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onMarkRead(notif.id)
                                        if (notif.targetType == "safety_center") onOpenSafetyCenter()
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = notif.category.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ConnectoAccent
                                        )
                                        if (!notif.read) {
                                            Text("●", color = ConnectoLiveGreen, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        if (canLoadMore) {
                            item(key = "load_more_notifications") {
                                OutlinedButton(
                                    onClick = onLoadMore,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("notifications_load_more_button")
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

@Composable
fun HelpCenterScreen(
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenSafetyCenter: () -> Unit
) {
    val strings = LocalAppStrings.current
    val faqs = if (language == AppLanguage.HINDI) {
        listOf(
            "कनेक्टो प्लस क्या है?" to "कनेक्टो प्लस एक सुरक्षित, मॉडरेटेड सोशल कम्युनिटी ऐप है जहाँ आप रुचि-आधारित समूह चैट और लाइव वॉइस रूम्स में भाग ले सकते हैं।",
            "वॉइस रूम में बोलने की अनुमति कैसे मिलती है?" to "नए सदस्य श्रोता के रूप में जुड़ते हैं। बोलने के लिए 'हाथ उठाएं' दबाएं; होस्ट या मॉडरेटर आपको वक्ता बना सकते हैं और माइक अनुमति मांगी जाएगी।",
            "मेरी गोपनीयता कैसे सुरक्षित रहती है?" to "कनेक्टो प्लस न तो आपका फ़ोन नंबर सार्वजनिक करता है और न ही लाइव स्थान लेता है। आप किसी भी उपयोगकर्ता को तुरंत ब्लॉक या रिपोर्ट कर सकते हैं।",
            "मैं अपना खाता कैसे हटा सकता हूँ?" to "सेटिंग्स > खाता स्थायी रूप से हटाएं पर जाकर आप अपना प्रोफ़ाइल और प्रमाणीकरण खाता हटा सकते हैं।"
        )
    } else {
        listOf(
            "What is Connecto Plus?" to "Connecto Plus is a safety-first, moderated social community platform offering topic-based group chats and structured live voice rooms.",
            "How do speaker permissions work in Voice Rooms?" to "Participants join safely as muted listeners. Tap Raise Hand to request the stage; hosts and moderators control speaker promotion and room locks.",
            "How is my privacy protected?" to "Your phone number and live GPS location are never collected or shared. You can block users or submit safety reports anytime.",
            "How do I delete my account?" to "Open Settings > Delete Account to permanently erase your user profile, private settings, and Firebase Auth account."
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(title = strings.helpCenterTitle, onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(faqs) { (q, a) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                    border = BorderStroke(1.dp, ConnectoOutlineVariant),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(text = q, style = MaterialTheme.typography.titleMedium, color = ConnectoAccent)
                        Text(text = a, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onOpenSafetyCenter,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.safetyCenterTitle)
                }
            }
        }
    }
}

@Composable
fun SafetyCenterScreen(
    language: AppLanguage,
    onBack: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenReport: () -> Unit
) {
    val strings = LocalAppStrings.current
    val pillars = if (language == AppLanguage.HINDI) {
        listOf(
            "आयु-उपयुक्त समुदाय (13+)" to "पंजीकरण के समय आयु और समुदाय दिशानिर्देशों की पुष्टि अनिवार्य है।",
            "कोई अजनबी-मिलान या लाइव स्थान नहीं" to "कनेक्टो प्लस में रैंडम अजनबी-मिलान, सार्वजनिक फ़ोन नंबर या लाइव GPS ट्रैकिंग नहीं है।",
            "सक्रिय मॉडरेशन और दर-सीमा" to "स्पैम रोकथाम, डुप्लिकेट संदेश अवरोधन और मॉडरेटर द्वारा तुरंत संदेश/सदस्य नियंत्रण सक्रिय है।",
            "जीरो-ट्रस्ट डेटाबेस सुरक्षा" to "सभी रीड/राइट संचालन Firestore सुरक्षा नियमों और सत्यापित Google खाते द्वारा सुरक्षित हैं।"
        )
    } else {
        listOf(
            "Age-Appropriate Experience (13+)" to "Age and guideline confirmation is mandatory during registration before accessing communities.",
            "No Stranger Matching or Live Location" to "Connecto Plus prohibits unrestricted stranger matching, public phone numbers, and live GPS tracking.",
            "Active Moderation & Rate Limiting" to "Built-in anti-spam cooldowns, duplicate message filtering, and real-time moderator removal/mute/ban tools.",
            "Zero-Trust Database Security" to "All reads and writes are enforced by hardened Firestore security rules and authenticated Google sessions."
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(title = strings.safetyCenterTitle, onBack = onBack)

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(pillars) { (title, desc) ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                    border = BorderStroke(1.dp, ConnectoOutline),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ConnectoAccent)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(text = title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                            Text(text = desc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            item {
                GradientPrimaryButton(
                    text = strings.reportTitle,
                    onClick = onOpenReport,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "safety_open_report_btn"
                )
            }
            item {
                OutlinedButton(
                    onClick = onOpenPrivacy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(strings.privacySettingsTitle)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportScreen(
    targetType: String,
    targetId: String,
    communityId: String?,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onSubmitReport: (reason: String, details: String, alsoBlockUser: Boolean) -> Unit
) {
    val strings = LocalAppStrings.current
    val reasons = listOf("spam", "harassment", "hate_speech", "misinformation", "unsafe_content", "other")
    var selectedReason by rememberSaveable { mutableStateOf("spam") }
    var details by rememberSaveable { mutableStateOf("") }
    var alsoBlock by rememberSaveable { mutableStateOf(targetType == "user") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(title = strings.reportTitle, onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.Flag, contentDescription = null, tint = ConnectoAccent)
                    Text(
                        text = "${targetType.uppercase()} • ${targetId.take(16)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                }
            }

            Text(strings.reportReasonLabel, style = MaterialTheme.typography.titleMedium, color = Color.White)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                reasons.forEach { reason ->
                    FilterChip(
                        selected = selectedReason == reason,
                        onClick = { selectedReason = reason },
                        label = { Text(reason.replace('_', ' ').uppercase()) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ConnectoPrimary,
                            selectedLabelColor = Color.White,
                            containerColor = ConnectoSurfaceElevated
                        )
                    )
                }
            }

            OutlinedTextField(
                value = details,
                onValueChange = { if (it.length <= 600) details = it; error = null },
                label = { Text(strings.reportDetailsLabel) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("report_details_input")
            )

            if (targetType == "user") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { alsoBlock = !alsoBlock },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(checked = alsoBlock, onCheckedChange = { alsoBlock = it })
                    Text(strings.blockUserAlso, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (error != null) {
                Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
            }

            GradientPrimaryButton(
                text = if (isSubmitting) strings.loading else strings.submit,
                enabled = !isSubmitting,
                onClick = {
                    if (details.trim().length < 3) {
                        error = "कृपया कम से कम 3 अक्षरों में विवरण लिखें / Please enter at least 3 characters"
                    } else {
                        onSubmitReport(selectedReason, details, alsoBlock)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTag = "report_submit_button"
            )
        }
    }
}

@Composable
fun AdminModerationDashboardScreen(
    reportsState: UiState<List<SafetyReport>>,
    actions: List<ModerationAction>,
    canLoadMoreReports: Boolean = false,
    onLoadMoreReports: () -> Unit = {},
    canLoadMoreActions: Boolean = false,
    onLoadMoreActions: () -> Unit = {},
    onBack: () -> Unit,
    onResolveReport: (SafetyReport, actionType: String, newStatus: String) -> Unit
) {
    val strings = LocalAppStrings.current
    var tabIndex by rememberSaveable { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        ConnectoTopBar(title = strings.adminModerationTitle, onBack = onBack)

        TabRow(
            selectedTabIndex = tabIndex,
            containerColor = Color.Transparent,
            contentColor = ConnectoAccent
        ) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(strings.pendingReportsTab) })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("${strings.actionLogTab} (${actions.size})") })
        }

        if (tabIndex == 0) {
            when (reportsState) {
                is UiState.Loading -> ConnectoLoadingState()
                is UiState.Error -> ConnectoErrorState(message = reportsState.message)
                is UiState.Success -> {
                    val reports = reportsState.data
                    if (reports.isEmpty()) {
                        ConnectoEmptyState(
                            title = strings.pendingReportsTab,
                            body = strings.emptyReports,
                            icon = Icons.Filled.CheckCircle
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(reports, key = { it.id }) { report ->
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                                    border = BorderStroke(1.dp, ConnectoOutline),
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${report.targetType.uppercase()} • ${report.reason}",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = ConnectoAccent
                                            )
                                            Surface(
                                                color = ConnectoSurfaceElevated,
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = report.status.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Text(text = report.details, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                        if (report.status == "pending") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(
                                                    onClick = { onResolveReport(report, "warn", "resolved") },
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(strings.resolveAction)
                                                }
                                                OutlinedButton(
                                                    onClick = { onResolveReport(report, "dismiss_report", "dismissed") },
                                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(strings.dismissAction)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            if (canLoadMoreReports) {
                                item(key = "load_more_reports") {
                                    OutlinedButton(
                                        onClick = onLoadMoreReports,
                                        shape = RoundedCornerShape(16.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("reports_load_more_button")
                                    ) {
                                        Text(strings.loadMore)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (actions.isEmpty()) {
                ConnectoEmptyState(
                    title = strings.actionLogTab,
                    body = strings.emptyReports,
                    icon = Icons.Filled.AdminPanelSettings
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(actions, key = { it.id }) { act ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = ConnectoSurface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "${act.actionType.uppercase()} • ${act.targetType}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = ConnectoAccent
                                )
                                Text(text = act.reason, style = MaterialTheme.typography.bodyMedium, color = Color.White)
                                Text(
                                    text = "By ${act.moderatorName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    if (canLoadMoreActions) {
                        item(key = "load_more_actions") {
                            OutlinedButton(
                                onClick = onLoadMoreActions,
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("actions_load_more_button")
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

package com.example.core.i18n

import androidx.compose.runtime.staticCompositionLocalOf

enum class AppLanguage(val code: String, val labelHi: String, val labelEn: String) {
    HINDI("hi", "हिंदी (डिफ़ॉल्ट)", "Hindi (Default)"),
    ENGLISH("en", "अंग्रेज़ी", "English");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HINDI
    }
}

val LocalAppStrings = staticCompositionLocalOf<AppStrings> { HindiStrings }

interface AppStrings {
    val appName: String
    val tagline: String
    val navHome: String
    val navCommunities: String
    val navRooms: String
    val navNotifications: String
    val navProfile: String

    // Network & Global states
    val offlineBanner: String
    val backOnline: String
    val loading: String
    val retry: String
    val cancel: String
    val save: String
    val submit: String
    val close: String
    val delete: String
    val confirm: String
    val search: String
    val loadMore: String
    val loadOlderMessages: String

    // Welcome & Onboarding
    val welcomeTitle: String
    val welcomeSubtitle: String
    val getStarted: String
    val alreadyHaveAccount: String
    val skip: String
    val next: String
    val finishOnboarding: String
    val onboardingTitle1: String
    val onboardingBody1: String
    val onboardingTitle2: String
    val onboardingBody2: String
    val onboardingTitle3: String
    val onboardingBody3: String

    // Auth & Registration
    val signInTitle: String
    val signInSubtitle: String
    val continueWithGoogle: String
    val authCancelled: String
    val authSafetyNote: String
    val authConsoleInfo: String
    val registerTitle: String
    val registerSubtitle: String
    val displayNameLabel: String
    val handleLabel: String
    val bioLabel: String
    val selectAvatar: String
    val pickFromGallery: String
    val interestsLabel: String
    val ageConfirmationLabel: String
    val bioPublicLabel: String
    val completeRegistration: String
    val validationNameError: String
    val validationHandleError: String
    val validationAgeError: String

    // Home Dashboard
    val homeGreeting: String
    val featuredVideoTitle: String
    val featuredVideoSubtitle: String
    val watchVideo: String
    val liveVoiceRooms: String
    val activeCommunities: String
    val seeAll: String
    val quickSearchHint: String
    val emptyCommunitiesTitle: String
    val emptyCommunitiesBody: String
    val createCommunity: String
    val setupStarterSpaces: String

    // Communities
    val discoverTitle: String
    val joinedTab: String
    val discoverTab: String
    val membersCountLabel: String
    val joinCommunity: String
    val leaveCommunity: String
    val openGroupChat: String
    val startVoiceRoom: String
    val communityGuidelines: String
    val membersTitle: String
    val moderatorBadge: String
    val ownerBadge: String
    val muteMember: String
    val banMember: String

    // Group Chat
    val chatPlaceholder: String
    val sendMessage: String
    val rateLimitWarning: String
    val duplicateMessageWarning: String
    val mutedBanner: String
    val reportMessage: String
    val removeMessage: String
    val deliveredLabel: String
    val emptyChatTitle: String
    val emptyChatBody: String

    // Voice Rooms
    val voiceRoomsTitle: String
    val createRoom: String
    val roomTitleLabel: String
    val roomTopicLabel: String
    val liveBadge: String
    val speakersSection: String
    val listenersSection: String
    val muteMic: String
    val unmuteMic: String
    val raiseHand: String
    val lowerHand: String
    val leaveRoom: String
    val endRoom: String
    val lockRoom: String
    val unlockRoom: String
    val makeSpeaker: String
    val moveToListener: String
    val micPermissionTitle: String
    val micPermissionBody: String
    val grantPermission: String
    val audioActiveLabel: String
    val audioMutedLabel: String

    // Profile & Settings
    val profileTitle: String
    val editProfileTitle: String
    val userIdLabel: String
    val settingsTitle: String
    val languageLabel: String
    val notificationsPrefTitle: String
    val notifyCommunitiesLabel: String
    val notifyMessagesLabel: String
    val notifyModerationLabel: String
    val privacySettingsTitle: String
    val allowVoiceInvitesLabel: String
    val discoverableLabel: String
    val blockedUsersTitle: String
    val unblockUser: String
    val noBlockedUsers: String
    val privacyGuaranteeNote: String
    val helpCenterTitle: String
    val safetyCenterTitle: String
    val adminModerationTitle: String
    val signOut: String
    val deleteAccount: String
    val deleteAccountConfirm: String

    // Notifications, Report & Admin
    val notificationsTitle: String
    val emptyNotifications: String
    val markAllRead: String
    val reportTitle: String
    val reportReasonLabel: String
    val reportDetailsLabel: String
    val reportSubmitted: String
    val blockUserAlso: String
    val pendingReportsTab: String
    val actionLogTab: String
    val resolveAction: String
    val dismissAction: String
    val emptyReports: String

    // Video Player
    val videoPlayerTitle: String
    val videoMutedNotice: String
    val play: String
    val pause: String
    val replay: String
    val fullscreen: String
    val exitFullscreen: String
    val videoError: String
}

object HindiStrings : AppStrings {
    override val appName = "कनेक्टो प्लस"
    override val tagline = "कनेक्ट • संवाद • समुदाय"
    override val navHome = "होम"
    override val navCommunities = "समुदाय"
    override val navRooms = "कमरे"
    override val navNotifications = "सूचनाएं"
    override val navProfile = "प्रोफ़ाइल"

    override val offlineBanner = "आप ऑफ़लाइन हैं — नेटवर्क जुड़ने पर डेटा सिंक होगा"
    override val backOnline = "इंटरनेट पुनः जुड़ गया"
    override val loading = "लोड हो रहा है..."
    override val retry = "पुनः प्रयास करें"
    override val cancel = "रद्द करें"
    override val save = "सहेजें"
    override val submit = "सबमिट करें"
    override val close = "बंद करें"
    override val delete = "हटाएं"
    override val confirm = "पुष्टि करें"
    override val search = "खोजें"
    override val loadMore = "और लोड करें"
    override val loadOlderMessages = "पुराने संदेश लोड करें"

    override val welcomeTitle = "कनेक्टो प्लस में आपका स्वागत है"
    override val welcomeSubtitle = "सुरक्षित, मॉडरेटेड और सार्थक समुदायों से जुड़ें — चैट और लाइव वॉइस रूम्स के साथ।"
    override val getStarted = "शुरू करें"
    override val alreadyHaveAccount = "पहले से खाता है? साइन इन करें"
    override val skip = "छोड़ें"
    override val next = "आगे बढ़ें"
    override val finishOnboarding = "जारी रखें"
    override val onboardingTitle1 = "पसंदीदा समुदाय खोजें"
    override val onboardingBody1 = "संगीत, तकनीक, संस्कृति और रचनात्मकता जैसे विषयों पर सुरक्षित समूहों में शामिल हों।"
    override val onboardingTitle2 = "मॉडरेटेड लाइव वॉइस रूम्स"
    override val onboardingBody2 = "होस्ट और मॉडरेटर नियंत्रण, स्पष्ट माइक अनुमति और रीयल-टाइम ऑडियो गुणवत्ता के साथ चर्चा करें।"
    override val onboardingTitle3 = "सुरक्षा और गोपनीयता सर्वोपरि"
    override val onboardingBody3 = "कोई सार्वजनिक फ़ोन नंबर या लाइव लोकेशन नहीं। तुरंत ब्लॉक, रिपोर्ट और सक्रिय मॉडरेशन।"

    override val signInTitle = "सुरक्षित साइन इन"
    override val signInSubtitle = "अपने Google खाते से सुरक्षित रूप से जुड़ें और अपने समुदायों तक पहुँचें।"
    override val continueWithGoogle = "Google से साइन इन करें"
    override val authCancelled = "साइन इन रद्द किया गया। जारी रखने के लिए खाता चुनें।"
    override val authSafetyNote = "आपका ईमेल और खाता डेटा Firebase सुरक्षा नियमों द्वारा सुरक्षित है।"
    override val authConsoleInfo = "ईमेल/पासवर्ड प्रदाता जोड़ने के लिए Firebase Console में Email/Password Auth सक्षम करें; Google Sign-In अभी सक्रिय है।"
    override val registerTitle = "प्रोफ़ाइल पंजीकरण"
    override val registerSubtitle = "समुदाय में भाग लेने से पहले अपनी पहचान और गोपनीयता सेट करें।"
    override val displayNameLabel = "प्रदर्शन नाम"
    override val handleLabel = "यूनिक यूज़र ID (@handle)"
    override val bioLabel = "संक्षिप्त परिचय (बायो)"
    override val selectAvatar = "अवतार चुनें"
    override val pickFromGallery = "गैलरी से चुनें"
    override val interestsLabel = "आपकी रुचियाँ"
    override val ageConfirmationLabel = "मैं पुष्टि करता/करती हूँ कि मेरी आयु 13+ वर्ष है और मैं समुदाय दिशानिर्देशों का पालन करूँगा/करूँगी।"
    override val bioPublicLabel = "समुदाय सदस्यों को मेरा बायो दिखाएं"
    override val completeRegistration = "पंजीकरण पूरा करें"
    override val validationNameError = "कृपया कम से कम 2 अक्षरों का नाम दर्ज करें।"
    override val validationHandleError = "यूनिक ID में 3-32 अक्षर, अंक या '_' होने चाहिए।"
    override val validationAgeError = "जारी रखने के लिए आयु और दिशानिर्देश सहमति आवश्यक है।"

    override val homeGreeting = "नमस्ते"
    override val featuredVideoTitle = "समुदाय उत्सव झलक (MP4)"
    override val featuredVideoSubtitle = "कनेक्टो प्लस समुदाय वीडियो • साउंड म्यूट सुरक्षा के साथ"
    override val watchVideo = "वीडियो देखें"
    override val liveVoiceRooms = "सक्रिय वॉइस रूम्स"
    override val activeCommunities = "लोकप्रिय समुदाय"
    override val seeAll = "सभी देखें"
    override val quickSearchHint = "समुदाय या वॉइस रूम खोजें..."
    override val emptyCommunitiesTitle = "अभी कोई समुदाय नहीं मिला"
    override val emptyCommunitiesBody = "अपना नया समुदाय बनाएं या आधिकारिक स्टार्टर समुदाय तुरंत सेटअप करें।"
    override val createCommunity = "नया समुदाय बनाएं"
    override val setupStarterSpaces = "स्टार्टर समुदाय सेटअप करें"

    override val discoverTitle = "समुदाय डिस्कवरी"
    override val joinedTab = "जुड़े हुए"
    override val discoverTab = "खोजें"
    override val membersCountLabel = "सदस्य"
    override val joinCommunity = "समुदाय से जुड़ें"
    override val leaveCommunity = "समुदाय छोड़ें"
    override val openGroupChat = "समूह चैट खोलें"
    override val startVoiceRoom = "वॉइस रूम शुरू करें"
    override val communityGuidelines = "समुदाय दिशानिर्देश"
    override val membersTitle = "सदस्य सूची"
    override val moderatorBadge = "मॉडरेटर"
    override val ownerBadge = "निर्माता"
    override val muteMember = "म्यूट करें"
    override val banMember = "प्रतिबंधित करें"

    override val chatPlaceholder = "संदेश लिखें..."
    override val sendMessage = "भेजें"
    override val rateLimitWarning = "स्पैम रोकथाम: कृपया अगला संदेश भेजने से पहले कुछ सेकंड प्रतीक्षा करें।"
    override val duplicateMessageWarning = "एक ही संदेश तुरंत दोबारा नहीं भेजा जा सकता।"
    override val mutedBanner = "आपको इस समुदाय में मॉडरेटर द्वारा म्यूट किया गया है।"
    override val reportMessage = "संदेश की रिपोर्ट करें"
    override val removeMessage = "संदेश हटाएं"
    override val deliveredLabel = "प्रेषित"
    override val emptyChatTitle = "चर्चा शुरू करें"
    override val emptyChatBody = "इस समुदाय में पहला सभ्य संदेश भेजें।"

    override val voiceRoomsTitle = "मॉडरेटेड वॉइस रूम्स"
    override val createRoom = "नया रूम बनाएं"
    override val roomTitleLabel = "रूम का शीर्षक"
    override val roomTopicLabel = "चर्चा का विषय"
    override val liveBadge = "लाइव"
    override val speakersSection = "वक्ता मंच"
    override val listenersSection = "श्रोतागण"
    override val muteMic = "माइक म्यूट करें"
    override val unmuteMic = "माइक चालू करें"
    override val raiseHand = "हाथ उठाएं"
    override val lowerHand = "हाथ नीचे करें"
    override val leaveRoom = "रूम छोड़ें"
    override val endRoom = "रूम समाप्त करें"
    override val lockRoom = "रूम लॉक करें"
    override val unlockRoom = "रूम अनलॉक करें"
    override val makeSpeaker = "वक्ता बनाएं"
    override val moveToListener = "श्रोता बनाएं"
    override val micPermissionTitle = "माइक्रोफ़ोन अनुमति आवश्यक"
    override val micPermissionBody = "वॉइस रूम में बोलने के लिए माइक्रोफ़ोन अनुमति दें। श्रोता बिना माइक के भी सुन सकते हैं।"
    override val grantPermission = "अनुमति दें"
    override val audioActiveLabel = "लाइव ऑडियो कैप्चर सक्रिय"
    override val audioMutedLabel = "माइक्रोफ़ोन म्यूट है"

    override val profileTitle = "मेरी प्रोफ़ाइल"
    override val editProfileTitle = "प्रोफ़ाइल संपादित करें"
    override val userIdLabel = "यूनिक ID"
    override val settingsTitle = "सेटिंग्स"
    override val languageLabel = "ऐप की भाषा"
    override val notificationsPrefTitle = "सूचना प्राथमिकताएं"
    override val notifyCommunitiesLabel = "समुदाय अपडेट"
    override val notifyMessagesLabel = "नए समूह संदेश"
    override val notifyModerationLabel = "मॉडरेशन और सुरक्षा अलर्ट"
    override val privacySettingsTitle = "गोपनीयता सेटिंग्स"
    override val allowVoiceInvitesLabel = "वॉइस रूम निमंत्रण की अनुमति दें"
    override val discoverableLabel = "समुदाय सदस्य सूची में दिखाई दें"
    override val blockedUsersTitle = "ब्लॉक किए गए उपयोगकर्ता"
    override val unblockUser = "अनब्लॉक करें"
    override val noBlockedUsers = "कोई उपयोगकर्ता ब्लॉक नहीं है।"
    override val privacyGuaranteeNote = "कनेक्टो प्लस आपका फ़ोन नंबर या लाइव GPS स्थान कभी साझा नहीं करता और न ही अनियंत्रित अजनबी-मिलान की अनुमति देता है।"
    override val helpCenterTitle = "सहायता केंद्र"
    override val safetyCenterTitle = "सुरक्षा केंद्र"
    override val adminModerationTitle = "व्यवस्थापक मॉडरेशन डैशबोर्ड"
    override val signOut = "साइन आउट करें"
    override val deleteAccount = "खाता स्थायी रूप से हटाएं"
    override val deleteAccountConfirm = "क्या आप वाकई अपना खाता और प्रोफ़ाइल डेटा हटाना चाहते हैं? यह क्रिया पूर्ववत नहीं हो सकती।"

    override val notificationsTitle = "सूचनाएं"
    override val emptyNotifications = "अभी कोई नई सूचना नहीं है।"
    override val markAllRead = "सभी पढ़ा हुआ चिह्नित करें"
    override val reportTitle = "सुरक्षा रिपोर्ट सबमिट करें"
    override val reportReasonLabel = "रिपोर्ट का कारण"
    override val reportDetailsLabel = "अतिरिक्त विवरण"
    override val reportSubmitted = "आपकी रिपोर्ट मॉडरेशन टीम को भेज दी गई है।"
    override val blockUserAlso = "इस उपयोगकर्ता को भी ब्लॉक करें"
    override val pendingReportsTab = "लंबित रिपोर्ट्स"
    override val actionLogTab = "मॉडरेशन लॉग"
    override val resolveAction = "कार्रवाई कर बंद करें"
    override val dismissAction = "खारिज करें"
    override val emptyReports = "समीक्षा के लिए कोई लंबित रिपोर्ट नहीं है।"

    override val videoPlayerTitle = "समुदाय वीडियो प्लेयर"
    override val videoMutedNotice = "ऑटो-प्ले डिफ़ॉल्ट रूप से म्यूट है — ध्वनि के लिए अनम्यूट टैप करें"
    override val play = "चलाएं"
    override val pause = "रोकें"
    override val replay = "फिर से चलाएं"
    override val fullscreen = "फुलस्क्रीन"
    override val exitFullscreen = "फुलस्क्रीन बंद करें"
    override val videoError = "वीडियो लोड करने में समस्या हुई।"
}

object EnglishStrings : AppStrings {
    override val appName = "Connecto Plus"
    override val tagline = "Connect • Converse • Community"
    override val navHome = "Home"
    override val navCommunities = "Communities"
    override val navRooms = "Rooms"
    override val navNotifications = "Alerts"
    override val navProfile = "Profile"

    override val offlineBanner = "You are offline — changes will sync when reconnected"
    override val backOnline = "Back online"
    override val loading = "Loading..."
    override val retry = "Retry"
    override val cancel = "Cancel"
    override val save = "Save"
    override val submit = "Submit"
    override val close = "Close"
    override val delete = "Delete"
    override val confirm = "Confirm"
    override val search = "Search"
    override val loadMore = "Load more"
    override val loadOlderMessages = "Load earlier messages"

    override val welcomeTitle = "Welcome to Connecto Plus"
    override val welcomeSubtitle = "Join safe, moderated, meaningful communities with real-time chat and live voice rooms."
    override val getStarted = "Get Started"
    override val alreadyHaveAccount = "Already have an account? Sign In"
    override val skip = "Skip"
    override val next = "Next"
    override val finishOnboarding = "Continue"
    override val onboardingTitle1 = "Discover Trusted Communities"
    override val onboardingBody1 = "Explore interest-driven groups across music, tech, culture, and storytelling."
    override val onboardingTitle2 = "Moderated Live Voice Rooms"
    override val onboardingBody2 = "Join structured audio conversations with host controls, speaker permissions, and real mic handling."
    override val onboardingTitle3 = "Safety & Privacy by Default"
    override val onboardingBody3 = "No public phone numbers or live GPS location. Instant blocking, reporting, and active moderation."

    override val signInTitle = "Secure Sign In"
    override val signInSubtitle = "Sign in securely with your Google account to access your communities."
    override val continueWithGoogle = "Sign in with Google"
    override val authCancelled = "Sign-in was cancelled. Select an account to continue."
    override val authSafetyNote = "Your email and profile are protected by Firebase security rules."
    override val authConsoleInfo = "To add Email/Password login, enable Email/Password provider in Firebase Console; Google Sign-In is active."
    override val registerTitle = "Complete Registration"
    override val registerSubtitle = "Set your community identity and privacy preferences before joining."
    override val displayNameLabel = "Display Name"
    override val handleLabel = "Unique User ID (@handle)"
    override val bioLabel = "Short Bio"
    override val selectAvatar = "Choose Avatar"
    override val pickFromGallery = "Pick from Gallery"
    override val interestsLabel = "Your Interests"
    override val ageConfirmationLabel = "I confirm I am 13+ years old and agree to follow the Community Guidelines."
    override val bioPublicLabel = "Show my bio to community members"
    override val completeRegistration = "Complete Registration"
    override val validationNameError = "Please enter a display name of at least 2 characters."
    override val validationHandleError = "Unique ID must be 3-32 letters, numbers, or '_'."
    override val validationAgeError = "Age & guideline confirmation is required to continue."

    override val homeGreeting = "Namaste"
    override val featuredVideoTitle = "Community Spotlight Video (MP4)"
    override val featuredVideoSubtitle = "Connecto Plus Community Reel • Muted by default"
    override val watchVideo = "Watch Video"
    override val liveVoiceRooms = "Live Voice Rooms"
    override val activeCommunities = "Featured Communities"
    override val seeAll = "See All"
    override val quickSearchHint = "Search communities or voice rooms..."
    override val emptyCommunitiesTitle = "No communities yet"
    override val emptyCommunitiesBody = "Create a new community or initialize starter spaces to begin."
    override val createCommunity = "Create Community"
    override val setupStarterSpaces = "Initialize Starter Spaces"

    override val discoverTitle = "Discover Communities"
    override val joinedTab = "Joined"
    override val discoverTab = "Explore"
    override val membersCountLabel = "members"
    override val joinCommunity = "Join Community"
    override val leaveCommunity = "Leave Community"
    override val openGroupChat = "Open Group Chat"
    override val startVoiceRoom = "Start Voice Room"
    override val communityGuidelines = "Community Guidelines"
    override val membersTitle = "Members"
    override val moderatorBadge = "Moderator"
    override val ownerBadge = "Owner"
    override val muteMember = "Mute"
    override val banMember = "Ban"

    override val chatPlaceholder = "Write a message..."
    override val sendMessage = "Send"
    override val rateLimitWarning = "Rate limit: please wait a couple seconds before sending again."
    override val duplicateMessageWarning = "Duplicate message blocked."
    override val mutedBanner = "You are currently muted by a moderator in this community."
    override val reportMessage = "Report Message"
    override val removeMessage = "Remove Message"
    override val deliveredLabel = "Delivered"
    override val emptyChatTitle = "Start the conversation"
    override val emptyChatBody = "Send the first respectful message in this community."

    override val voiceRoomsTitle = "Moderated Voice Rooms"
    override val createRoom = "Create Room"
    override val roomTitleLabel = "Room Title"
    override val roomTopicLabel = "Discussion Topic"
    override val liveBadge = "LIVE"
    override val speakersSection = "Stage Speakers"
    override val listenersSection = "Audience Listeners"
    override val muteMic = "Mute Mic"
    override val unmuteMic = "Unmute Mic"
    override val raiseHand = "Raise Hand"
    override val lowerHand = "Lower Hand"
    override val leaveRoom = "Leave Room"
    override val endRoom = "End Room"
    override val lockRoom = "Lock Room"
    override val unlockRoom = "Unlock Room"
    override val makeSpeaker = "Promote Speaker"
    override val moveToListener = "Move to Listener"
    override val micPermissionTitle = "Microphone Permission Required"
    override val micPermissionBody = "Grant microphone access to speak in live voice rooms. Listeners can listen without mic access."
    override val grantPermission = "Grant Permission"
    override val audioActiveLabel = "Live Audio Capture Active"
    override val audioMutedLabel = "Microphone Muted"

    override val profileTitle = "My Profile"
    override val editProfileTitle = "Edit Profile"
    override val userIdLabel = "Unique ID"
    override val settingsTitle = "Settings"
    override val languageLabel = "App Language"
    override val notificationsPrefTitle = "Notification Preferences"
    override val notifyCommunitiesLabel = "Community updates"
    override val notifyMessagesLabel = "Group chat alerts"
    override val notifyModerationLabel = "Moderation & safety alerts"
    override val privacySettingsTitle = "Privacy Settings"
    override val allowVoiceInvitesLabel = "Allow voice room invites"
    override val discoverableLabel = "Discoverable inside joined communities"
    override val blockedUsersTitle = "Blocked Users"
    override val unblockUser = "Unblock"
    override val noBlockedUsers = "No blocked users."
    override val privacyGuaranteeNote = "Connecto Plus never exposes your phone number or live GPS location, and prohibits unrestricted stranger matching."
    override val helpCenterTitle = "Help Center"
    override val safetyCenterTitle = "Safety Center"
    override val adminModerationTitle = "Admin Moderation Dashboard"
    override val signOut = "Sign Out"
    override val deleteAccount = "Delete Account"
    override val deleteAccountConfirm = "Are you sure you want to permanently delete your account and profile data? This cannot be undone."

    override val notificationsTitle = "Notifications"
    override val emptyNotifications = "No notifications yet."
    override val markAllRead = "Mark all read"
    override val reportTitle = "Submit Safety Report"
    override val reportReasonLabel = "Reason"
    override val reportDetailsLabel = "Details"
    override val reportSubmitted = "Your report has been sent to the moderation team."
    override val blockUserAlso = "Also block this user"
    override val pendingReportsTab = "Pending Reports"
    override val actionLogTab = "Moderation Log"
    override val resolveAction = "Resolve"
    override val dismissAction = "Dismiss"
    override val emptyReports = "No pending reports to review."

    override val videoPlayerTitle = "Community Video Player"
    override val videoMutedNotice = "Muted by default — tap unmute for audio"
    override val play = "Play"
    override val pause = "Pause"
    override val replay = "Replay"
    override val fullscreen = "Fullscreen"
    override val exitFullscreen = "Exit Fullscreen"
    override val videoError = "Unable to load video."
}

fun stringsFor(language: AppLanguage): AppStrings = when (language) {
    AppLanguage.HINDI -> HindiStrings
    AppLanguage.ENGLISH -> EnglishStrings
}

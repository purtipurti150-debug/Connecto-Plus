package com.example.navigation

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.core.di.AppContainer
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.i18n.stringsFor
import com.example.core.ui.ConnectoEmptyState
import com.example.core.ui.ConnectoErrorState
import com.example.core.ui.ConnectoGradientBackground
import com.example.core.ui.ConnectoLoadingState
import com.example.core.ui.OfflineStatusBanner
import com.example.core.ui.UiState
import com.example.data.auth.authStateFlow
import com.example.data.auth.signOut
import com.example.domain.model.Community
import com.example.domain.model.UserPrivateSettings
import com.example.domain.model.UserProfile
import com.example.presentation.auth.OnboardingScreen
import com.example.presentation.auth.RegistrationScreen
import com.example.presentation.auth.SignInScreen
import com.example.presentation.auth.SplashScreen
import com.example.presentation.auth.WelcomeScreen
import com.example.presentation.chat.ChatViewModel
import com.example.presentation.chat.GroupChatScreen
import com.example.presentation.community.CommunityDetailScreen
import com.example.presentation.community.CommunityDiscoveryScreen
import com.example.presentation.community.CommunityViewModel
import com.example.presentation.community.CreateCommunityDialog
import com.example.presentation.home.HomeDashboardScreen
import com.example.presentation.home.SearchScreen
import com.example.presentation.media.VideoPlayerScreen
import com.example.presentation.profile.EditProfileScreen
import com.example.presentation.profile.PrivacySettingsScreen
import com.example.presentation.profile.SessionViewModel
import com.example.presentation.profile.SettingsScreen
import com.example.presentation.profile.UserProfileScreen
import com.example.presentation.safety.AdminModerationDashboardScreen
import com.example.presentation.safety.HelpCenterScreen
import com.example.presentation.safety.NotificationsScreen
import com.example.presentation.safety.ReportScreen
import com.example.presentation.safety.SafetyCenterScreen
import com.example.presentation.safety.SafetyViewModel
import com.example.presentation.voice.ModeratedVoiceRoomScreen
import com.example.presentation.voice.VoiceRoomViewModel
import com.example.presentation.voice.VoiceRoomsHubScreen
import com.example.ui.theme.ConnectoAccent
import com.example.ui.theme.ConnectoPlusTheme
import com.example.ui.theme.ConnectoPrimary
import com.example.ui.theme.ConnectoSurface
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

object ConnectoRoutes {
    const val SPLASH = "splash"
    const val WELCOME = "welcome"
    const val ONBOARDING = "onboarding"
    const val SIGN_IN = "sign_in"

    const val HOME = "home"
    const val COMMUNITIES = "communities"
    const val ROOMS = "rooms"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"

    const val SEARCH = "search"
    const val COMMUNITY_DETAIL = "community/{communityId}"
    const val GROUP_CHAT = "chat/{communityId}"
    const val VOICE_ROOM = "voice_room/{roomId}"
    const val VIDEO_PLAYER = "video_player"
    const val EDIT_PROFILE = "edit_profile"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val HELP = "help"
    const val SAFETY = "safety"
    const val REPORT = "report/{targetType}/{targetId}?communityId={communityId}"
    const val ADMIN_MODERATION = "admin_moderation"

    fun communityDetail(communityId: String) = "community/$communityId"
    fun groupChat(communityId: String) = "chat/$communityId"
    fun voiceRoom(roomId: String) = "voice_room/$roomId"
    fun report(targetType: String, targetId: String, communityId: String = "") =
        "report/$targetType/$targetId?communityId=$communityId"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val badgeCount: Int = 0
)

@Composable
fun ConnectoApp(appContainer: AppContainer) {
    val language by appContainer.preferencesManager.languageFlow
        .collectAsStateWithLifecycle(initialValue = AppLanguage.HINDI)
    val onboardingDone by appContainer.preferencesManager.onboardingDoneFlow
        .collectAsStateWithLifecycle(initialValue = false)
    val isOnline by appContainer.networkMonitor.isOnlineFlow
        .collectAsStateWithLifecycle(initialValue = true)
    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    CompositionLocalProvider(LocalAppStrings provides stringsFor(language)) {
        ConnectoPlusTheme {
            val user = currentUser
            if (user == null) {
                UnauthenticatedFlow(
                    appContainer = appContainer,
                    language = language,
                    onboardingDone = onboardingDone,
                    isOnline = isOnline
                )
            } else {
                key(user.uid) {
                    AuthenticatedFlow(
                        appContainer = appContainer,
                        uid = user.uid,
                        initialDisplayName = user.displayName.orEmpty(),
                        isOnline = isOnline
                    )
                }
            }
        }
    }
}

@Composable
private fun UnauthenticatedFlow(
    appContainer: AppContainer,
    language: AppLanguage,
    onboardingDone: Boolean,
    isOnline: Boolean
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()

    ConnectoGradientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            OfflineStatusBanner(isOnline = isOnline)
            NavHost(
                navController = navController,
                startDestination = ConnectoRoutes.SPLASH,
                modifier = Modifier.weight(1f)
            ) {
                composable(ConnectoRoutes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(ConnectoRoutes.WELCOME) {
                                popUpTo(ConnectoRoutes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }
                composable(ConnectoRoutes.WELCOME) {
                    WelcomeScreen(
                        currentLanguage = language,
                        onSelectLanguage = { lang ->
                            scope.launch { appContainer.preferencesManager.setLanguage(lang) }
                        },
                        onGetStarted = {
                            val target = if (onboardingDone) ConnectoRoutes.SIGN_IN else ConnectoRoutes.ONBOARDING
                            navController.navigate(target)
                        },
                        onSignIn = {
                            navController.navigate(ConnectoRoutes.SIGN_IN)
                        }
                    )
                }
                composable(ConnectoRoutes.ONBOARDING) {
                    OnboardingScreen(
                        onFinish = {
                            scope.launch {
                                appContainer.preferencesManager.setOnboardingDone(true)
                                navController.navigate(ConnectoRoutes.SIGN_IN) {
                                    popUpTo(ConnectoRoutes.ONBOARDING) { inclusive = true }
                                }
                            }
                        }
                    )
                }
                composable(ConnectoRoutes.SIGN_IN) {
                    SignInScreen(
                        onBack = { navController.popBackStack() },
                        onAuthSuccess = { /* Firebase.auth.authStateFlow handles transition */ }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedFlow(
    appContainer: AppContainer,
    uid: String,
    initialDisplayName: String,
    isOnline: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val sessionViewModel: SessionViewModel = viewModel(
        key = "session_$uid",
        factory = viewModelFactory {
            initializer {
                SessionViewModel(
                    userRepository = appContainer.userRepository,
                    safetyRepository = appContainer.safetyRepository,
                    preferencesManager = appContainer.preferencesManager,
                    networkMonitor = appContainer.networkMonitor,
                    currentUserId = uid
                )
            }
        }
    )

    val profileState by sessionViewModel.profileState.collectAsStateWithLifecycle()
    val privateSettings by sessionViewModel.privateSettings.collectAsStateWithLifecycle()
    val isAdmin by sessionViewModel.isAdmin.collectAsStateWithLifecycle()
    val language by sessionViewModel.language.collectAsStateWithLifecycle()
    val isSubmitting by sessionViewModel.isSubmitting.collectAsStateWithLifecycle()
    val sessionMessage by sessionViewModel.actionMessage.collectAsStateWithLifecycle()
    val strings = LocalAppStrings.current

    ConnectoGradientBackground {
        Column(modifier = Modifier.fillMaxSize()) {
            OfflineStatusBanner(isOnline = isOnline)
            Box(modifier = Modifier.weight(1f)) {
                when (val state = profileState) {
                    is UiState.Loading -> ConnectoLoadingState()
                    is UiState.Error -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(modifier = Modifier.weight(1f)) {
                                ConnectoErrorState(message = state.message)
                            }
                            Button(onClick = { signOut(credentialManager, scope) }) {
                                Text(strings.signOut)
                            }
                        }
                    }
                    is UiState.Success -> {
                        val profile = state.data
                        if (profile == null || !profile.profileCompleted) {
                            RegistrationScreen(
                                initialName = initialDisplayName,
                                isSubmitting = isSubmitting,
                                errorMessage = sessionMessage,
                                onClearError = { sessionViewModel.clearMessage() },
                                onSubmit = { displayName, handle, avatarKey, bio, bioVisible, ageConfirmed, interests ->
                                    sessionViewModel.completeRegistration(
                                        displayName = displayName,
                                        handle = handle,
                                        avatarKey = avatarKey,
                                        bio = bio,
                                        bioVisible = bioVisible,
                                        ageConfirmed = ageConfirmed,
                                        interests = interests,
                                        onSuccess = {
                                            // Snapshot flow automatically promotes to main shell
                                        }
                                    )
                                }
                            )
                        } else {
                            AuthenticatedMainShell(
                                appContainer = appContainer,
                                uid = uid,
                                profile = profile,
                                privateSettings = privateSettings,
                                isAdmin = isAdmin,
                                language = language,
                                sessionViewModel = sessionViewModel
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMainShell(
    appContainer: AppContainer,
    uid: String,
    profile: UserProfile,
    privateSettings: UserPrivateSettings?,
    isAdmin: Boolean,
    language: AppLanguage,
    sessionViewModel: SessionViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val strings = LocalAppStrings.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val communityViewModel: CommunityViewModel = viewModel(
        key = "comm_$uid",
        factory = viewModelFactory {
            initializer {
                CommunityViewModel(
                    communityRepository = appContainer.communityRepository,
                    voiceRoomRepository = appContainer.voiceRoomRepository,
                    safetyRepository = appContainer.safetyRepository,
                    currentUserId = uid
                )
            }
        }
    )

    val safetyViewModel: SafetyViewModel = viewModel(
        key = "safety_${uid}_$isAdmin",
        factory = viewModelFactory {
            initializer {
                SafetyViewModel(
                    safetyRepository = appContainer.safetyRepository,
                    currentUserId = uid,
                    isAdmin = isAdmin
                )
            }
        }
    )

    val communitiesState by communityViewModel.communitiesState.collectAsStateWithLifecycle()
    val communitiesLimit by communityViewModel.communitiesLimit.collectAsStateWithLifecycle()
    val memberships by communityViewModel.myMemberships.collectAsStateWithLifecycle()
    val activeVoiceRooms by communityViewModel.activeVoiceRooms.collectAsStateWithLifecycle()
    val communityError by communityViewModel.errorBanner.collectAsStateWithLifecycle()

    val notificationsState by safetyViewModel.notificationsState.collectAsStateWithLifecycle()
    val notificationsLimit by safetyViewModel.notificationsLimit.collectAsStateWithLifecycle()
    val reportsState by safetyViewModel.reportsState.collectAsStateWithLifecycle()
    val reportsLimit by safetyViewModel.reportsLimit.collectAsStateWithLifecycle()
    val actionsState by safetyViewModel.actionsState.collectAsStateWithLifecycle()
    val actionsLimit by safetyViewModel.actionsLimit.collectAsStateWithLifecycle()
    val safetyError by safetyViewModel.errorMessage.collectAsStateWithLifecycle()
    val safetySubmitting by safetyViewModel.isSubmitting.collectAsStateWithLifecycle()

    val sessionMessage by sessionViewModel.actionMessage.collectAsStateWithLifecycle()
    val isProfileSubmitting by sessionViewModel.isSubmitting.collectAsStateWithLifecycle()

    var showCreateCommunityFromHome by rememberSaveable { mutableStateOf(false) }
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled gracefully */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !askedNotificationPermission) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(sessionMessage) {
        sessionMessage?.let {
            snackbarHostState.showSnackbar(it)
            sessionViewModel.clearMessage()
        }
    }
    LaunchedEffect(communityError) {
        communityError?.let {
            snackbarHostState.showSnackbar(it)
            communityViewModel.clearError()
        }
    }
    LaunchedEffect(safetyError) {
        safetyError?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    val unreadCount = remember(notificationsState) {
        (notificationsState as? UiState.Success)?.data?.count { !it.read } ?: 0
    }

    val navTabs = listOf(
        NavTabItem(ConnectoRoutes.HOME, strings.navHome, Icons.Filled.Home, Icons.Outlined.Home),
        NavTabItem(ConnectoRoutes.COMMUNITIES, strings.navCommunities, Icons.Filled.Groups, Icons.Outlined.Groups),
        NavTabItem(ConnectoRoutes.ROOMS, strings.navRooms, Icons.Filled.RecordVoiceOver, Icons.Outlined.RecordVoiceOver),
        NavTabItem(ConnectoRoutes.NOTIFICATIONS, strings.navNotifications, Icons.Filled.Notifications, Icons.Outlined.Notifications, unreadCount),
        NavTabItem(ConnectoRoutes.PROFILE, strings.navProfile, Icons.Filled.Person, Icons.Outlined.Person)
    )
    val topLevelRoutes = remember { navTabs.map { it.route }.toSet() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showChrome = currentRoute in topLevelRoutes

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showChrome && !useNavRail) {
                    NavigationBar(
                        containerColor = ConnectoSurface,
                        contentColor = Color.White
                    ) {
                        navTabs.forEach { tab ->
                            val selected = backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (tab.badgeCount > 0) {
                                                Badge(containerColor = ConnectoPrimary, contentColor = Color.White) {
                                                    Text(tab.badgeCount.coerceAtMost(99).toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ConnectoAccent,
                                    selectedTextColor = ConnectoAccent,
                                    indicatorColor = ConnectoPrimary.copy(alpha = 0.24f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("bottom_nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showChrome && useNavRail) {
                    NavigationRail(
                        containerColor = ConnectoSurface,
                        contentColor = Color.White
                    ) {
                        navTabs.forEach { tab ->
                            val selected = backStackEntry?.destination?.hierarchy?.any { it.route == tab.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (tab.badgeCount > 0) {
                                                Badge(containerColor = ConnectoPrimary, contentColor = Color.White) {
                                                    Text(tab.badgeCount.coerceAtMost(99).toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ConnectoAccent,
                                    selectedTextColor = ConnectoAccent,
                                    indicatorColor = ConnectoPrimary.copy(alpha = 0.24f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_nav_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ConnectoRoutes.HOME,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(ConnectoRoutes.HOME) {
                            HomeDashboardScreen(
                                profile = profile,
                                language = language,
                                communitiesState = communitiesState,
                                memberships = memberships,
                                activeVoiceRooms = activeVoiceRooms,
                                onOpenSearch = { navController.navigate(ConnectoRoutes.SEARCH) },
                                onOpenSafetyCenter = { navController.navigate(ConnectoRoutes.SAFETY) },
                                onOpenVideoPlayer = { navController.navigate(ConnectoRoutes.VIDEO_PLAYER) },
                                onOpenCommunity = { commId -> navController.navigate(ConnectoRoutes.communityDetail(commId)) },
                                onJoinCommunity = { commId -> communityViewModel.joinCommunity(commId, profile) },
                                onOpenVoiceRoom = { roomId -> navController.navigate(ConnectoRoutes.voiceRoom(roomId)) },
                                onOpenDiscover = { navigateToTab(ConnectoRoutes.COMMUNITIES) },
                                onCreateCommunityClick = { showCreateCommunityFromHome = true },
                                onSetupStarterSpaces = { communityViewModel.initializeStarterSpaces(profile) }
                            )
                        }

                        composable(ConnectoRoutes.COMMUNITIES) {
                            val canLoadMoreCommunities = ((communitiesState as? UiState.Success)?.data?.size ?: 0).toLong() >= communitiesLimit
                            CommunityDiscoveryScreen(
                                language = language,
                                communitiesState = communitiesState,
                                memberships = memberships,
                                canLoadMore = canLoadMoreCommunities,
                                onLoadMore = { communityViewModel.loadMoreCommunities() },
                                onOpenCommunity = { commId -> navController.navigate(ConnectoRoutes.communityDetail(commId)) },
                                onJoinCommunity = { commId -> communityViewModel.joinCommunity(commId, profile) },
                                onCreateCommunity = { nameHi, nameEn, descHi, descEn, cat, bannerKey ->
                                    communityViewModel.createCommunity(
                                        nameHi = nameHi,
                                        nameEn = nameEn,
                                        descHi = descHi,
                                        descEn = descEn,
                                        category = cat,
                                        bannerKey = bannerKey,
                                        profile = profile,
                                        onCreated = { commId -> navController.navigate(ConnectoRoutes.communityDetail(commId)) }
                                    )
                                },
                                onSetupStarterSpaces = { communityViewModel.initializeStarterSpaces(profile) }
                            )
                        }

                        composable(ConnectoRoutes.ROOMS) {
                            val communitiesList = (communitiesState as? UiState.Success)?.data.orEmpty()
                            VoiceRoomsHubScreen(
                                language = language,
                                voiceRooms = activeVoiceRooms,
                                communities = communitiesList,
                                onOpenRoom = { roomId -> navController.navigate(ConnectoRoutes.voiceRoom(roomId)) },
                                onCreateRoom = { commId, titleHi, titleEn, topicHi ->
                                    communityViewModel.createVoiceRoom(
                                        communityId = commId,
                                        titleHi = titleHi,
                                        titleEn = titleEn,
                                        topicHi = topicHi,
                                        topicEn = topicHi,
                                        profile = profile,
                                        onCreated = { roomId -> navController.navigate(ConnectoRoutes.voiceRoom(roomId)) }
                                    )
                                }
                            )
                        }

                        composable(ConnectoRoutes.NOTIFICATIONS) {
                            val canLoadMoreNotifications = ((notificationsState as? UiState.Success)?.data?.size ?: 0).toLong() >= notificationsLimit
                            NotificationsScreen(
                                language = language,
                                notificationsState = notificationsState,
                                canLoadMore = canLoadMoreNotifications,
                                onLoadMore = { safetyViewModel.loadMoreNotifications() },
                                onMarkRead = { safetyViewModel.markRead(it) },
                                onMarkAllRead = { safetyViewModel.markAllRead(it) },
                                onOpenSafetyCenter = { navController.navigate(ConnectoRoutes.SAFETY) }
                            )
                        }

                        composable(ConnectoRoutes.PROFILE) {
                            UserProfileScreen(
                                profile = profile,
                                isAdmin = isAdmin,
                                onEditProfile = { navController.navigate(ConnectoRoutes.EDIT_PROFILE) },
                                onOpenSettings = { navController.navigate(ConnectoRoutes.SETTINGS) },
                                onOpenPrivacy = { navController.navigate(ConnectoRoutes.PRIVACY) },
                                onOpenHelp = { navController.navigate(ConnectoRoutes.HELP) },
                                onOpenSafety = { navController.navigate(ConnectoRoutes.SAFETY) },
                                onOpenAdminDashboard = { navController.navigate(ConnectoRoutes.ADMIN_MODERATION) },
                                onSignOut = { signOut(credentialManager, scope) }
                            )
                        }

                        composable(ConnectoRoutes.SEARCH) {
                            SearchScreen(
                                language = language,
                                communitiesState = communitiesState,
                                voiceRooms = activeVoiceRooms,
                                onBack = { navController.popBackStack() },
                                onOpenCommunity = { commId -> navController.navigate(ConnectoRoutes.communityDetail(commId)) },
                                onOpenVoiceRoom = { roomId -> navController.navigate(ConnectoRoutes.voiceRoom(roomId)) }
                            )
                        }

                        composable(
                            route = ConnectoRoutes.COMMUNITY_DETAIL,
                            arguments = listOf(navArgument("communityId") { type = NavType.StringType })
                        ) { entry ->
                            val communityId = entry.arguments?.getString("communityId").orEmpty()
                            val detailFlow = remember(communityId) { communityViewModel.observeCommunityDetail(communityId) }
                            val membersFlow = remember(communityId) { communityViewModel.observeMembers(communityId) }
                            val memberLimitFlow = remember(communityId) { communityViewModel.memberLimitState(communityId) }
                            val detailState by detailFlow.collectAsStateWithLifecycle()
                            val members by membersFlow.collectAsStateWithLifecycle()
                            val memberLimit by memberLimitFlow.collectAsStateWithLifecycle()
                            val canLoadMoreMembers = members.size.toLong() >= memberLimit

                            CommunityDetailScreen(
                                communityState = detailState,
                                members = members,
                                canLoadMoreMembers = canLoadMoreMembers,
                                onLoadMoreMembers = { communityViewModel.loadMoreMembers(communityId) },
                                currentUserId = uid,
                                isAdmin = isAdmin,
                                language = language,
                                onBack = { navController.popBackStack() },
                                onJoin = { communityViewModel.joinCommunity(it, profile) },
                                onLeave = { communityViewModel.leaveCommunity(it) },
                                onOpenChat = { navController.navigate(ConnectoRoutes.groupChat(it)) },
                                onStartVoiceRoom = { cId, titleHi, titleEn, topicHi ->
                                    communityViewModel.createVoiceRoom(
                                        communityId = cId,
                                        titleHi = titleHi,
                                        titleEn = titleEn,
                                        topicHi = topicHi,
                                        topicEn = topicHi,
                                        profile = profile,
                                        onCreated = { roomId -> navController.navigate(ConnectoRoutes.voiceRoom(roomId)) }
                                    )
                                },
                                onModerateMember = { cId, targetUid, status ->
                                    communityViewModel.moderateMember(
                                        communityId = cId,
                                        targetUserId = targetUid,
                                        newStatus = status,
                                        moderatorName = profile.displayName,
                                        reason = "Moderated inside community"
                                    )
                                },
                                onReportCommunity = { cId ->
                                    navController.navigate(ConnectoRoutes.report("community", cId, cId))
                                },
                                onReportUser = { targetUid ->
                                    navController.navigate(ConnectoRoutes.report("user", targetUid, communityId))
                                }
                            )
                        }

                        composable(
                            route = ConnectoRoutes.GROUP_CHAT,
                            arguments = listOf(navArgument("communityId") { type = NavType.StringType })
                        ) { entry ->
                            val communityId = entry.arguments?.getString("communityId").orEmpty()
                            val chatViewModel: ChatViewModel = viewModel(
                                key = "chat_${uid}_$communityId",
                                factory = viewModelFactory {
                                    initializer {
                                        ChatViewModel(
                                            chatRepository = appContainer.chatRepository,
                                            safetyRepository = appContainer.safetyRepository,
                                            communityId = communityId
                                        )
                                    }
                                }
                            )

                            val communitiesList = (communitiesState as? UiState.Success)?.data.orEmpty()
                            val community: Community? = remember(communitiesList, communityId) {
                                communitiesList.firstOrNull { it.id == communityId }
                            }
                            val communityTitle = community?.let {
                                if (language == AppLanguage.HINDI) it.nameHi else it.nameEn
                            } ?: strings.openGroupChat

                            val myMembership = remember(memberships, communityId) {
                                memberships.firstOrNull { it.communityId == communityId }
                            }
                            val isModerator = isAdmin ||
                                community?.ownerId == uid ||
                                (community?.moderatorUids?.contains(uid) == true) ||
                                myMembership?.role in listOf("owner", "moderator")
                            val isMutedInCommunity = myMembership?.status in listOf("muted", "banned")

                            val messagesState by chatViewModel.messagesState.collectAsStateWithLifecycle()
                            val hasMoreOlder by chatViewModel.hasMoreOlder.collectAsStateWithLifecycle()
                            val isLoadingOlder by chatViewModel.isLoadingOlder.collectAsStateWithLifecycle()
                            val isSending by chatViewModel.isSending.collectAsStateWithLifecycle()
                            val feedback by chatViewModel.feedback.collectAsStateWithLifecycle()
                            val chatError by chatViewModel.errorMessage.collectAsStateWithLifecycle()

                            GroupChatScreen(
                                communityTitle = communityTitle,
                                messagesState = messagesState,
                                currentUserId = uid,
                                currentProfile = profile,
                                blockedUserIds = privateSettings?.blockedUserIds.orEmpty(),
                                isModerator = isModerator,
                                isMutedInCommunity = isMutedInCommunity,
                                isSending = isSending,
                                hasMoreOlder = hasMoreOlder,
                                isLoadingOlder = isLoadingOlder,
                                feedback = feedback,
                                errorMessage = chatError,
                                onClearFeedback = { chatViewModel.clearFeedback() },
                                onLoadOlder = { chatViewModel.loadOlderMessages() },
                                onBack = { navController.popBackStack() },
                                onSendMessage = { text, onSent ->
                                    chatViewModel.sendMessage(text, profile, onSent)
                                },
                                onRemoveMessage = { msgId ->
                                    chatViewModel.removeMessage(msgId, profile.displayName)
                                },
                                onReportMessage = { msgId, _ ->
                                    navController.navigate(ConnectoRoutes.report("message", msgId, communityId))
                                }
                            )
                        }

                        composable(
                            route = ConnectoRoutes.VOICE_ROOM,
                            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
                        ) { entry ->
                            val roomId = entry.arguments?.getString("roomId").orEmpty()
                            val voiceRoomViewModel: VoiceRoomViewModel = viewModel(
                                key = "voice_${uid}_$roomId",
                                factory = viewModelFactory {
                                    initializer {
                                        VoiceRoomViewModel(
                                            voiceRoomRepository = appContainer.voiceRoomRepository,
                                            voiceAudioEngine = appContainer.voiceAudioEngine,
                                            roomId = roomId,
                                            currentUserId = uid
                                        )
                                    }
                                }
                            )

                            val roomState by voiceRoomViewModel.roomState.collectAsStateWithLifecycle()
                            val participants by voiceRoomViewModel.participants.collectAsStateWithLifecycle()
                            val audioStatus by voiceRoomViewModel.audioStatus.collectAsStateWithLifecycle()
                            val micLevel by voiceRoomViewModel.micLevel.collectAsStateWithLifecycle()
                            val audioError by voiceRoomViewModel.audioError.collectAsStateWithLifecycle()
                            val speakerphoneEnabled by voiceRoomViewModel.speakerphoneEnabled.collectAsStateWithLifecycle()
                            val roomActionError by voiceRoomViewModel.roomActionError.collectAsStateWithLifecycle()

                            val loadedRoom = (roomState as? UiState.Success)?.data
                            LaunchedEffect(roomId, loadedRoom?.id) {
                                val room = loadedRoom
                                if (room != null && room.status != "ended") {
                                    voiceRoomViewModel.joinRoomIfNeeded(profile, isHost = room.hostId == uid)
                                }
                            }
                            LaunchedEffect(roomActionError) {
                                roomActionError?.let { snackbarHostState.showSnackbar(it) }
                            }

                            ModeratedVoiceRoomScreen(
                                roomState = roomState,
                                participants = participants,
                                currentUserId = uid,
                                isAdmin = isAdmin,
                                language = language,
                                audioStatus = audioStatus,
                                micLevel = micLevel,
                                audioError = audioError,
                                speakerphoneEnabled = speakerphoneEnabled,
                                onBack = { navController.popBackStack() },
                                onSyncAudioPermission = { canSpeak ->
                                    voiceRoomViewModel.syncAudioPermission(canSpeak)
                                },
                                onToggleMute = { currentlyMuted, handRaised, canSpeak ->
                                    voiceRoomViewModel.toggleMute(currentlyMuted, handRaised, canSpeak)
                                },
                                onToggleHandRaise = { currentlyMuted, currentlyRaised ->
                                    voiceRoomViewModel.toggleHandRaise(currentlyMuted, currentlyRaised)
                                },
                                onToggleSpeakerphone = { voiceRoomViewModel.toggleSpeakerphone() },
                                onPromoteToSpeaker = { voiceRoomViewModel.promoteToSpeaker(it) },
                                onDemoteToListener = { voiceRoomViewModel.demoteToListener(it) },
                                onMuteParticipant = { targetUid, role ->
                                    voiceRoomViewModel.muteParticipant(targetUid, role)
                                },
                                onToggleLock = { locked -> voiceRoomViewModel.toggleLock(locked) },
                                onEndRoom = {
                                    voiceRoomViewModel.endRoom { navController.popBackStack() }
                                },
                                onLeaveRoom = {
                                    voiceRoomViewModel.leaveRoom { navController.popBackStack() }
                                },
                                onReportRoomOrUser = { targetType, targetId ->
                                    navController.navigate(ConnectoRoutes.report(targetType, targetId))
                                }
                            )
                        }

                        composable(ConnectoRoutes.VIDEO_PLAYER) {
                            VideoPlayerScreen(onBack = { navController.popBackStack() })
                        }

                        composable(ConnectoRoutes.EDIT_PROFILE) {
                            EditProfileScreen(
                                profile = profile,
                                isSubmitting = isProfileSubmitting,
                                onBack = { navController.popBackStack() },
                                onSave = { displayName, handle, avatarKey, bio, bioVisible, interests ->
                                    sessionViewModel.updateProfile(
                                        displayName = displayName,
                                        handle = handle,
                                        avatarKey = avatarKey,
                                        bio = bio,
                                        bioVisible = bioVisible,
                                        interests = interests,
                                        onSuccess = { navController.popBackStack() }
                                    )
                                }
                            )
                        }

                        composable(ConnectoRoutes.SETTINGS) {
                            SettingsScreen(
                                language = language,
                                privateSettings = privateSettings,
                                onBack = { navController.popBackStack() },
                                onSelectLanguage = { sessionViewModel.setLanguage(it) },
                                onUpdateNotifications = { comm, msg, mod ->
                                    sessionViewModel.updatePrivateSettings(
                                        notifyCommunities = comm,
                                        notifyMessages = msg,
                                        notifyModeration = mod,
                                        allowVoiceInvites = privateSettings?.allowVoiceInvites ?: true,
                                        discoverableInCommunities = privateSettings?.discoverableInCommunities ?: true
                                    )
                                },
                                onOpenPrivacy = { navController.navigate(ConnectoRoutes.PRIVACY) },
                                onOpenHelp = { navController.navigate(ConnectoRoutes.HELP) },
                                onOpenSafety = { navController.navigate(ConnectoRoutes.SAFETY) },
                                onSignOut = { signOut(credentialManager, scope) },
                                onDeleteAccount = {
                                    sessionViewModel.deleteAccount(
                                        onDeleted = { signOut(credentialManager, scope) },
                                        onError = { err ->
                                            scope.launch { snackbarHostState.showSnackbar(err) }
                                        }
                                    )
                                }
                            )
                        }

                        composable(ConnectoRoutes.PRIVACY) {
                            PrivacySettingsScreen(
                                privateSettings = privateSettings,
                                onBack = { navController.popBackStack() },
                                onUpdatePrivacy = { allowVoice, discoverable ->
                                    sessionViewModel.updatePrivateSettings(
                                        notifyCommunities = privateSettings?.notifyCommunities ?: true,
                                        notifyMessages = privateSettings?.notifyMessages ?: true,
                                        notifyModeration = privateSettings?.notifyModeration ?: true,
                                        allowVoiceInvites = allowVoice,
                                        discoverableInCommunities = discoverable
                                    )
                                },
                                onUnblockUser = { sessionViewModel.unblockUser(it) }
                            )
                        }

                        composable(ConnectoRoutes.HELP) {
                            HelpCenterScreen(
                                language = language,
                                onBack = { navController.popBackStack() },
                                onOpenSafetyCenter = { navController.navigate(ConnectoRoutes.SAFETY) }
                            )
                        }

                        composable(ConnectoRoutes.SAFETY) {
                            SafetyCenterScreen(
                                language = language,
                                onBack = { navController.popBackStack() },
                                onOpenPrivacy = { navController.navigate(ConnectoRoutes.PRIVACY) },
                                onOpenReport = {
                                    navController.navigate(ConnectoRoutes.report("general", "platform_safety"))
                                }
                            )
                        }

                        composable(
                            route = ConnectoRoutes.REPORT,
                            arguments = listOf(
                                navArgument("targetType") { type = NavType.StringType },
                                navArgument("targetId") { type = NavType.StringType },
                                navArgument("communityId") {
                                    type = NavType.StringType
                                    defaultValue = ""
                                }
                            )
                        ) { entry ->
                            val targetType = entry.arguments?.getString("targetType").orEmpty()
                            val targetId = entry.arguments?.getString("targetId").orEmpty()
                            val commId = entry.arguments?.getString("communityId").orEmpty().ifBlank { null }

                            ReportScreen(
                                targetType = targetType,
                                targetId = targetId,
                                communityId = commId,
                                isSubmitting = safetySubmitting,
                                onBack = { navController.popBackStack() },
                                onSubmitReport = { reason, details, alsoBlockUser ->
                                    safetyViewModel.submitReport(
                                        targetType = targetType,
                                        targetId = targetId,
                                        communityId = commId,
                                        reason = reason,
                                        details = details,
                                        onSuccess = {
                                            if (alsoBlockUser && targetType == "user") {
                                                sessionViewModel.blockUser(targetId)
                                            }
                                            scope.launch {
                                                snackbarHostState.showSnackbar(strings.reportSubmitted)
                                            }
                                            navController.popBackStack()
                                        }
                                    )
                                }
                            )
                        }

                        composable(ConnectoRoutes.ADMIN_MODERATION) {
                            if (!isAdmin) {
                                ConnectoEmptyState(
                                    title = strings.adminModerationTitle,
                                    body = strings.authSafetyNote,
                                    actionLabel = strings.close,
                                    onAction = { navController.popBackStack() }
                                )
                            } else {
                                val canLoadMoreReports = ((reportsState as? UiState.Success)?.data?.size ?: 0).toLong() >= reportsLimit
                                val canLoadMoreActions = actionsState.size.toLong() >= actionsLimit
                                AdminModerationDashboardScreen(
                                    reportsState = reportsState,
                                    actions = actionsState,
                                    canLoadMoreReports = canLoadMoreReports,
                                    onLoadMoreReports = { safetyViewModel.loadMoreReports() },
                                    canLoadMoreActions = canLoadMoreActions,
                                    onLoadMoreActions = { safetyViewModel.loadMoreActions() },
                                    onBack = { navController.popBackStack() },
                                    onResolveReport = { report, actionType, newStatus ->
                                        safetyViewModel.resolveReport(
                                            report = report,
                                            moderatorName = profile.displayName,
                                            actionType = actionType,
                                            newStatus = newStatus,
                                            note = "Reviewed via Admin Dashboard"
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateCommunityFromHome) {
        CreateCommunityDialog(
            onDismiss = { showCreateCommunityFromHome = false },
            onCreate = { nameHi, nameEn, descHi, descEn, cat, bannerKey ->
                showCreateCommunityFromHome = false
                communityViewModel.createCommunity(
                    nameHi = nameHi,
                    nameEn = nameEn,
                    descHi = descHi,
                    descEn = descEn,
                    category = cat,
                    bannerKey = bannerKey,
                    profile = profile,
                    onCreated = { commId ->
                        navController.navigate(ConnectoRoutes.communityDetail(commId))
                    }
                )
            }
        )
    }
}

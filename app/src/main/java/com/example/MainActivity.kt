package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.domain.model.AppSettings
import com.example.domain.model.EventCtaType
import com.example.domain.model.GlobalEventAnnouncement
import com.example.domain.model.ReportType
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.BannedAccountScreen
import com.example.ui.auth.CloudSessionViewModel
import com.example.ui.auth.HandleCollisionDialog
import com.example.ui.auth.authStateFlow
import com.example.ui.auth.signOutWithCleanup
import com.example.ui.components.NotificationPillOverlay
import com.example.ui.components.NotificationSeverity
import com.example.ui.components.RedeemCodeDialog
import com.example.ui.components.ReportRequest
import com.example.ui.components.SubmitReportDialog
import com.example.ui.navigation.AdminConsoleRoute
import com.example.ui.navigation.AnimeDetailRoute
import com.example.ui.navigation.AppearanceStudioRoute
import com.example.ui.navigation.CollectionRoute
import com.example.ui.navigation.EconomyHubRoute
import com.example.ui.navigation.FloatingBottomDock
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.PlayerRoute
import com.example.ui.navigation.ProfileRoute
import com.example.ui.navigation.PublicProfileRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.StatsRoute
import com.example.ui.navigation.TopLevelTab
import com.example.ui.screens.admin.AdminConsoleScreen
import com.example.ui.screens.admin.AdminConsoleViewModel
import com.example.ui.screens.collection.CollectionScreen
import com.example.ui.screens.collection.CollectionViewModel
import com.example.ui.screens.detail.AnimeDetailScreen
import com.example.ui.screens.detail.AnimeDetailViewModel
import com.example.ui.screens.economy.EconomyHubScreen
import com.example.ui.screens.economy.EconomyHubViewModel
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.home.HomeViewModel
import com.example.ui.screens.player.PlayerScreen
import com.example.ui.screens.player.PlayerViewModel
import com.example.ui.screens.player.comments.EpisodeCommentsSection
import com.example.ui.screens.player.comments.EpisodeCommentsViewModel
import com.example.ui.screens.profile.ProfileHubScreen
import com.example.ui.screens.profile.ProfileViewModel
import com.example.ui.screens.profile.PublicProfileScreen
import com.example.ui.screens.search.SearchScreen
import com.example.ui.screens.search.SearchViewModel
import com.example.ui.screens.settings.AppearanceStudioScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.SettingsViewModel
import com.example.ui.screens.stats.StatsScreen
import com.example.ui.screens.stats.StatsViewModel
import com.example.ui.theme.ArcticBackdrop
import com.example.ui.theme.KoriAnimeTheme
import com.example.ui.theme.LocalAppDesign
import com.example.ui.theme.LocalBackdropCapture
import com.example.ui.theme.ThemeSelection
import com.example.ui.theme.backdropSource
import com.example.ui.theme.rememberBackdropCaptureState
import com.example.ui.theme.resolveIsDark
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        val app = application as KoriAnimeApp
        setContent {
            val settings by app.container.animeRepository.settingsFlow
                .collectAsStateWithLifecycle(initialValue = AppSettings())
            val selection = remember(settings.themePresetId) {
                ThemeSelection.decode(settings.themePresetId)
            }
            val isDark = resolveIsDark(selection.mode)

            LaunchedEffect(isDark) {
                val style = if (isDark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    )
                }
                enableEdgeToEdge(
                    statusBarStyle = style,
                    navigationBarStyle = style,
                )
            }

            KoriAnimeTheme(selection = selection) {
                AppAuthGate(app = app)
            }
        }
    }
}

@Composable
private fun AppAuthGate(app: KoriAnimeApp) {
    val auth = Firebase.auth
    val preferences = app.container.preferencesRepository
    val scope = rememberCoroutineScope()
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val authSkippedState by preferences.authSkippedFlow.collectAsStateWithLifecycle(initialValue = null)
    val user = currentUser

    when {
        user != null -> {
            val uid = user.uid
            key(uid) {
                LaunchedEffect(uid) {
                    preferences.setAuthSkipped(false)
                }
                val cloudSessionViewModel: CloudSessionViewModel = viewModel(
                    key = uid,
                    factory = CloudSessionViewModel.factory(
                        syncCoordinator = app.container.firestoreSyncCoordinator,
                        currentUserId = uid,
                    ),
                )
                // Keep session ViewModel active across tab switches
                cloudSessionViewModel.syncState.collectAsStateWithLifecycle()
                KoriAnimeRoot(app = app, currentUserId = uid)
            }
        }

        authSkippedState == null -> {
            ArcticBackdrop {}
        }

        authSkippedState == true -> {
            key("guest") {
                LaunchedEffect(Unit) {
                    preferences.setLastActiveScope("guest")
                }
                KoriAnimeRoot(app = app, currentUserId = "guest")
            }
        }

        else -> {
            AuthScreen(
                onAuthSuccess = {
                    scope.launch { preferences.setAuthSkipped(false) }
                },
                onSkipAuth = {
                    scope.launch { preferences.setAuthSkipped(true) }
                },
            )
        }
    }
}

@Composable
private fun KoriAnimeRoot(
    app: KoriAnimeApp,
    currentUserId: String,
) {
    val repository = app.container.animeRepository
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = backStackEntry?.destination

    val currentTab = when {
        currentDest?.hasRoute<HomeRoute>() == true -> TopLevelTab.HOME
        currentDest?.hasRoute<SearchRoute>() == true -> TopLevelTab.SEARCH
        currentDest?.hasRoute<CollectionRoute>() == true -> TopLevelTab.COLLECTION
        currentDest?.hasRoute<StatsRoute>() == true -> TopLevelTab.STATS
        currentDest?.hasRoute<ProfileRoute>() == true -> TopLevelTab.PROFILE
        else -> null
    }

    val rootViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)
    val homeViewModel: HomeViewModel = viewModel(
        key = "home_$currentUserId",
        factory = HomeViewModel.factory(repository),
    )
    val profileViewModel: ProfileViewModel = viewModel(
        key = "profile_$currentUserId",
        factory = ProfileViewModel.factory(
            animeRepository = repository,
            preferences = app.container.preferencesRepository,
            communityRepo = app.container.communityProfileRepository,
            adminRepo = app.container.adminControlRepository,
            adminExtRepo = app.container.adminExtendedRepository,
            notificationHub = app.container.notificationHub,
            currentUserId = currentUserId,
            economyLedgerRepo = app.container.economyLedgerRepository,
        ),
    )
    val ownProfile by profileViewModel.ownProfile.collectAsStateWithLifecycle()
    val ownBanRecord by profileViewModel.ownBanRecord.collectAsStateWithLifecycle()
    val adminAccess by profileViewModel.adminAccess.collectAsStateWithLifecycle()
    val activeGlobalEvents by profileViewModel.activeGlobalEvents.collectAsStateWithLifecycle()
    val isStoreBusy by profileViewModel.isStoreBusy.collectAsStateWithLifecycle()
    val pendingCollision by app.container.firestoreSyncCoordinator.pendingHandleCollision.collectAsStateWithLifecycle()
    val rootScope = rememberCoroutineScope()
    val dockReservedPadding = 92.dp
    var pendingReportRequest by remember { mutableStateOf<ReportRequest?>(null) }
    var isSubmittingReport by remember { mutableStateOf(false) }
    var showRedeemDialog by remember { mutableStateOf(false) }

    val activeBan = ownBanRecord?.takeIf { it.isActiveAt() }
    LaunchedEffect(activeBan, adminAccess.isSuperAdmin) {
        repository.activePointEarningBlocked =
            activeBan != null && activeBan.blocksPointEarning && !adminAccess.isSuperAdmin
    }
    if (activeBan != null && activeBan.blocksAppAccess && !adminAccess.isSuperAdmin) {
        val context = LocalContext.current
        val credentialManager = remember(context) { CredentialManager.create(context) }
        BannedAccountScreen(
            banRecord = activeBan,
            onSignOut = {
                signOutWithCleanup(
                    credentialManager = credentialManager,
                    scope = rootScope,
                    beforeFirebaseSignOut = {
                        app.container.preferencesRepository.setAuthSkipped(false)
                        repository.prepareForSignOut()
                        app.container.notificationHub.clearAll()
                    },
                )
            },
        )
        return
    }

    fun navigateTopTab(route: Any) {
        navController.navigate(route) {
            popUpTo(HomeRoute) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun requestReport(req: ReportRequest) {
        if (currentUserId == "guest") {
            rootScope.launch {
                app.container.notificationHub.post(
                    message = "Conecta Google para enviar reportes.",
                    severity = NotificationSeverity.WARNING,
                    dedupKey = "report_guest",
                )
            }
            return
        }
        pendingReportRequest = req
    }

    val handleEventCta: (GlobalEventAnnouncement) -> Unit = { event ->
        when (event.ctaType) {
            EventCtaType.STORE, EventCtaType.PROFILE -> navigateTopTab(ProfileRoute)
            EventCtaType.ANIME -> {
                val slug = event.ctaTarget.trim()
                if (slug.isNotEmpty()) {
                    navController.navigate(AnimeDetailRoute(slug)) {
                        launchSingleTop = true
                    }
                }
            }
            EventCtaType.NONE -> Unit
        }
    }

    val tokens = LocalAppDesign.current
    val backdropCapture = rememberBackdropCaptureState(
        enabled = tokens.elevation.useOpticalBlur && currentTab != null,
    )

    CompositionLocalProvider(LocalBackdropCapture provides backdropCapture) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Recorded layer: atmospheric backdrop + screen content ONLY (never wraps overlays)
            ArcticBackdrop(
                modifier = Modifier
                    .fillMaxSize()
                    .backdropSource(backdropCapture),
            ) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.fillMaxSize(),
                ) {
                composable<HomeRoute> {
                    HomeScreen(
                        viewModel = homeViewModel,
                        onOpenAnime = { slug -> navController.navigate(AnimeDetailRoute(slug)) },
                        onOpenSearch = { navigateTopTab(SearchRoute) },
                        onPlayEpisode = { slug, episodeNumber, animeTitle, posterUrl, categoryId ->
                            navController.navigate(
                                PlayerRoute(
                                    slug = slug,
                                    episodeNumber = episodeNumber,
                                    animeTitle = animeTitle,
                                    posterUrl = posterUrl,
                                    categoryId = categoryId,
                                ),
                            )
                        },
                        contentBottomPadding = dockReservedPadding,
                        profilePreview = ownProfile,
                        activeGlobalEvents = activeGlobalEvents,
                        isSignedIn = currentUserId != "guest",
                        onEventCtaClick = handleEventCta,
                        onOpenProfile = { navigateTopTab(ProfileRoute) },
                    )
                }

                composable<SearchRoute> {
                    val searchViewModel: SearchViewModel = viewModel(
                        viewModelStoreOwner = rootViewModelStoreOwner,
                        key = "search_$currentUserId",
                        factory = SearchViewModel.factory(repository),
                    )
                    SearchScreen(
                        viewModel = searchViewModel,
                        onOpenAnime = { slug -> navController.navigate(AnimeDetailRoute(slug)) },
                        contentBottomPadding = dockReservedPadding,
                    )
                }

                composable<CollectionRoute> {
                    val collectionViewModel: CollectionViewModel = viewModel(
                        viewModelStoreOwner = rootViewModelStoreOwner,
                        key = "collection_$currentUserId",
                        factory = CollectionViewModel.factory(repository),
                    )
                    CollectionScreen(
                        viewModel = collectionViewModel,
                        onOpenAnime = { slug -> navController.navigate(AnimeDetailRoute(slug)) },
                        onPlayEpisode = { slug, episodeNumber, animeTitle, posterUrl, categoryId ->
                            navController.navigate(
                                PlayerRoute(
                                    slug = slug,
                                    episodeNumber = episodeNumber,
                                    animeTitle = animeTitle,
                                    posterUrl = posterUrl,
                                    categoryId = categoryId,
                                ),
                            )
                        },
                        onExploreSearch = { navigateTopTab(SearchRoute) },
                        onExploreHome = { navigateTopTab(HomeRoute) },
                        contentBottomPadding = dockReservedPadding,
                    )
                }

                composable<StatsRoute> {
                    val statsViewModel: StatsViewModel = viewModel(
                        key = "stats_$currentUserId",
                        factory = StatsViewModel.factory(repository),
                    )
                    StatsScreen(
                        viewModel = statsViewModel,
                        onPlayTitle = { metric ->
                            navController.navigate(
                                PlayerRoute(
                                    slug = metric.slug,
                                    episodeNumber = metric.lastEpisodeNumber,
                                    animeTitle = metric.title,
                                    posterUrl = metric.posterUrl,
                                    categoryId = metric.categoryId,
                                ),
                            )
                        },
                        onOpenAnime = { slug -> navController.navigate(AnimeDetailRoute(slug)) },
                        contentBottomPadding = dockReservedPadding,
                    )
                }

                composable<ProfileRoute> {
                    ProfileHubScreen(
                        viewModel = profileViewModel,
                        onOpenAdminConsole = { navController.navigate(AdminConsoleRoute) },
                        onOpenPublicProfile = { uid -> navController.navigate(PublicProfileRoute(uid)) },
                        onOpenAnime = { slug -> navController.navigate(AnimeDetailRoute(slug)) },
                        onOpenStats = { navigateTopTab(StatsRoute) },
                        onOpenEconomyHub = { tab ->
                            navController.navigate(EconomyHubRoute(initialTab = tab)) {
                                launchSingleTop = true
                            }
                        },
                        onEventCtaClick = handleEventCta,
                        contentBottomPadding = dockReservedPadding,
                    )
                }

                composable<EconomyHubRoute> { entry ->
                    val route = entry.toRoute<EconomyHubRoute>()
                    val economySummary by profileViewModel.economySummary.collectAsStateWithLifecycle()
                    val walletState by profileViewModel.walletState.collectAsStateWithLifecycle()
                    val ownBan by profileViewModel.ownBanRecord.collectAsStateWithLifecycle()
                    val isSanctioned = ownBan?.takeIf { it.isActiveAt() }?.blocksPointEarning == true &&
                        !adminAccess.isSuperAdmin
                    val economyVm: EconomyHubViewModel = viewModel(
                        key = "economy_${currentUserId}_${route.initialTab}",
                        factory = EconomyHubViewModel.factory(
                            ledgerRepo = app.container.economyLedgerRepository,
                            engagementRepo = app.container.economyEngagementRepository,
                            socialRepo = app.container.economySocialRepository,
                            communityRepo = app.container.communityProfileRepository,
                            adminRepo = app.container.adminControlRepository,
                            preferences = app.container.preferencesRepository,
                            notificationHub = app.container.notificationHub,
                            currentUserId = currentUserId,
                        ),
                    )
                    EconomyHubScreen(
                        viewModel = economyVm,
                        ownProfile = ownProfile,
                        baseEconomySummary = economySummary,
                        ownedItemsCount = walletState.ownedItemIds.size,
                        isSanctioned = isSanctioned,
                        initialTabKey = route.initialTab,
                        onOpenPublicProfile = { uid ->
                            if (uid.isNotBlank() && uid != "guest") {
                                navController.navigate(PublicProfileRoute(uid)) {
                                    launchSingleTop = true
                                }
                            }
                        },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<AdminConsoleRoute> {
                    val adminViewModel: AdminConsoleViewModel = viewModel(
                        key = "admin_$currentUserId",
                        factory = AdminConsoleViewModel.factory(
                            communityRepo = app.container.communityProfileRepository,
                            adminRepo = app.container.adminControlRepository,
                            adminExtRepo = app.container.adminExtendedRepository,
                            reportsRepo = app.container.moderationReportsRepository,
                            notificationHub = app.container.notificationHub,
                            currentUserId = currentUserId,
                            preferences = app.container.preferencesRepository,
                            adminEconomyOpsRepo = app.container.adminEconomyOpsRepository,
                            economyEngagementRepo = app.container.economyEngagementRepository,
                            economySocialRepo = app.container.economySocialRepository,
                            economyLedgerRepo = app.container.economyLedgerRepository,
                        ),
                    )
                    AdminConsoleScreen(
                        viewModel = adminViewModel,
                        ownProfile = ownProfile,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<PublicProfileRoute> { entry ->
                    val route = entry.toRoute<PublicProfileRoute>()
                    PublicProfileScreen(
                        userId = route.userId,
                        viewModel = profileViewModel,
                        onBack = { navController.popBackStack() },
                        onOpenAnime = { slug -> navController.navigate(AnimeDetailRoute(slug)) },
                        isOwnProfile = route.userId == currentUserId,
                        onReportProfile = { targetProfile ->
                            val label = targetProfile.displayIdentity.ifBlank { "Perfil" }
                            requestReport(
                                ReportRequest(
                                    reportType = ReportType.PROFILE,
                                    targetId = targetProfile.userId,
                                    targetLabel = label,
                                    targetUserId = targetProfile.userId,
                                ),
                            )
                        },
                        onSendGiftClick = {
                            navController.navigate(EconomyHubRoute(initialTab = "GIFTS")) {
                                launchSingleTop = true
                            }
                        },
                    )
                }

                composable<SettingsRoute> {
                    val settingsViewModel: SettingsViewModel = viewModel(
                        key = "settings_$currentUserId",
                        factory = SettingsViewModel.factory(
                            repository = repository,
                            notificationHub = app.container.notificationHub,
                        ),
                    )
                    SettingsScreen(
                        viewModel = settingsViewModel,
                        contentBottomPadding = 24.dp,
                        onBack = { navController.popBackStack() },
                        onOpenAppearanceStudio = {
                            navController.navigate(AppearanceStudioRoute) {
                                launchSingleTop = true
                            }
                        },
                        onOpenRedeemCode = {
                            if (currentUserId == "guest") {
                                rootScope.launch {
                                    app.container.notificationHub.post(
                                        message = "Conecta Google para canjear códigos en tu cuenta.",
                                        severity = NotificationSeverity.WARNING,
                                        dedupKey = "redeem_guest",
                                    )
                                }
                            } else {
                                showRedeemDialog = true
                            }
                        },
                        onOpenSupportReport = {
                            requestReport(
                                ReportRequest(
                                    reportType = ReportType.SUPPORT,
                                    targetId = "app_support_$currentUserId",
                                    targetLabel = "Soporte de cuenta o fallo técnico",
                                    targetUserId = currentUserId,
                                ),
                            )
                        },
                        onOpenEconomyHub = {
                            navController.navigate(EconomyHubRoute(initialTab = "OVERVIEW")) {
                                launchSingleTop = true
                            }
                        },
                    )
                }

                composable<AppearanceStudioRoute> {
                    val settingsViewModel: SettingsViewModel = viewModel(
                        key = "settings_$currentUserId",
                        factory = SettingsViewModel.factory(
                            repository = repository,
                            notificationHub = app.container.notificationHub,
                        ),
                    )
                    AppearanceStudioScreen(
                        viewModel = settingsViewModel,
                        contentBottomPadding = 24.dp,
                        onBack = { navController.popBackStack() },
                    )
                }

                composable<AnimeDetailRoute> { entry ->
                    val route = entry.toRoute<AnimeDetailRoute>()
                    val detailVm: AnimeDetailViewModel = viewModel(
                        key = "detail_${route.slug}",
                        factory = AnimeDetailViewModel.factory(route.slug, repository),
                    )
                    AnimeDetailScreen(
                        viewModel = detailVm,
                        onBack = { navController.popBackStack() },
                        onPlayEpisode = { detail, epNum ->
                            navController.navigate(
                                PlayerRoute(
                                    slug = detail.slug,
                                    episodeNumber = epNum,
                                    animeTitle = detail.title,
                                    posterUrl = detail.posterUrl,
                                    categoryId = detail.categoryId,
                                ),
                            )
                        },
                    )
                }

                composable<PlayerRoute> { entry ->
                    val route = entry.toRoute<PlayerRoute>()
                    val playerVm: PlayerViewModel = viewModel(
                        key = "player_${route.slug}_${route.episodeNumber}",
                        factory = PlayerViewModel.factory(
                            slug = route.slug,
                            episodeNumber = route.episodeNumber,
                            animeTitle = route.animeTitle,
                            posterUrl = route.posterUrl,
                            categoryId = route.categoryId,
                            repository = repository,
                        ),
                    )
                    val commentsVm: EpisodeCommentsViewModel = viewModel(
                        key = "comments_${currentUserId}_${route.slug}",
                        factory = EpisodeCommentsViewModel.factory(
                            currentUserId = currentUserId,
                            commentsRepo = app.container.episodeCommentsRepository,
                            communityRepo = app.container.communityProfileRepository,
                            notificationHub = app.container.notificationHub,
                            economyLedgerRepo = app.container.economyLedgerRepository,
                        ),
                    )
                    PlayerScreen(
                        animeTitle = route.animeTitle,
                        viewModel = playerVm,
                        onBack = { navController.popBackStack() },
                        onReportEpisode = { epNum, serverName ->
                            val epKey = "${route.slug}__ep_$epNum"
                            val srvSuffix = serverName.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
                            requestReport(
                                ReportRequest(
                                    reportType = ReportType.EPISODE,
                                    targetId = epKey,
                                    targetLabel = "${route.animeTitle} • Ep. $epNum$srvSuffix",
                                    episodeKey = epKey,
                                    serverName = serverName,
                                ),
                            )
                        },
                        commentsContent = { activeEpisodeNumber ->
                            EpisodeCommentsSection(
                                slug = route.slug,
                                episodeNumber = activeEpisodeNumber,
                                viewModel = commentsVm,
                                onOpenPublicProfile = { uid ->
                                    if (uid.isNotBlank() && uid != "guest") {
                                        navController.navigate(PublicProfileRoute(uid)) {
                                            launchSingleTop = true
                                        }
                                    }
                                },
                            )
                        },
                    )
                }
                }
            }

            if (currentTab != null) {
                FloatingBottomDock(
                    selectedTab = currentTab,
                    onSelectTab = { tab -> navigateTopTab(tab.route) },
                    onLongPressProfile = {
                        navController.navigate(SettingsRoute) {
                            launchSingleTop = true
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }

            NotificationPillOverlay(
                hub = app.container.notificationHub,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(50f),
            )

        pendingCollision?.let { collision ->
            HandleCollisionDialog(
                pending = collision,
                syncCoordinator = app.container.firestoreSyncCoordinator,
                notificationHub = app.container.notificationHub,
            )
        }

        pendingReportRequest?.let { req ->
            SubmitReportDialog(
                reportType = req.reportType,
                targetLabel = req.targetLabel,
                busy = isSubmittingReport,
                onDismiss = { if (!isSubmittingReport) pendingReportRequest = null },
                onSubmit = { reason, details ->
                    if (isSubmittingReport) return@SubmitReportDialog
                    isSubmittingReport = true
                    rootScope.launch {
                        try {
                            val res = app.container.moderationReportsRepository.submitReport(
                                reportType = req.reportType,
                                targetId = req.targetId,
                                targetLabel = req.targetLabel,
                                targetUserId = req.targetUserId,
                                episodeKey = req.episodeKey,
                                serverName = req.serverName,
                                reporterHandle = ownProfile.formattedHandle,
                                reason = reason,
                                details = details,
                            )
                            res.fold(
                                onSuccess = {
                                    pendingReportRequest = null
                                    app.container.notificationHub.post(
                                        message = "Reporte enviado. Gracias por avisar.",
                                        severity = NotificationSeverity.SUCCESS,
                                        dedupKey = "report_sent",
                                    )
                                },
                                onFailure = { err ->
                                    app.container.notificationHub.post(
                                        message = err.localizedMessage ?: "No se pudo enviar el reporte.",
                                        severity = NotificationSeverity.ERROR,
                                        dedupKey = "report_error",
                                    )
                                },
                            )
                        } finally {
                            isSubmittingReport = false
                        }
                    }
                },
            )
        }

        if (showRedeemDialog) {
            RedeemCodeDialog(
                busy = isStoreBusy,
                isGuest = currentUserId == "guest",
                onDismiss = { if (!isStoreBusy) showRedeemDialog = false },
                onSubmit = { code ->
                    profileViewModel.redeemCode(
                        rawCode = code,
                        onSuccess = { showRedeemDialog = false },
                    )
                },
            )
        }
        }
    }
}

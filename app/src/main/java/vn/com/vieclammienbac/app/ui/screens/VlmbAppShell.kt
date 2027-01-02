package vn.com.vieclammienbac.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.outlined.Login
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Feedback
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import vn.com.vieclammienbac.app.R
import vn.com.vieclammienbac.app.data.ComplaintPhotoUpload
import vn.com.vieclammienbac.app.data.DeepLinkDecision
import vn.com.vieclammienbac.app.data.NotificationInboxTab
import vn.com.vieclammienbac.app.data.PartnerPortalService
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalAuthService
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PortalRouteGuard
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.VlmbNotificationPreferences
import vn.com.vieclammienbac.app.data.VlmbNotificationPrefsState
import vn.com.vieclammienbac.app.data.VlmbPushNotificationManager
import vn.com.vieclammienbac.app.data.VlmbPushRuntimeBridge
import vn.com.vieclammienbac.app.data.VlmbPushRuntimeEvent
import vn.com.vieclammienbac.app.data.WorkerNotificationsService
import vn.com.vieclammienbac.app.data.WorkerPayrollSubTab
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.ui.components.AttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.DefaultAttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbShellBottomBar
import vn.com.vieclammienbac.app.ui.components.VlmbShellNavItem
import vn.com.vieclammienbac.app.ui.components.VlmbThemeColorDotsRow
import vn.com.vieclammienbac.app.ui.components.VlmbTopBarBrandIdentity
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.VlmbThemes

private fun PortalAppTab.toNavItem(): VlmbShellNavItem<PortalAppTab> = when (this) {
    PortalAppTab.JOBS -> VlmbShellNavItem(this, route, label, Icons.Filled.Work, Icons.Outlined.WorkOutline)
    PortalAppTab.INTRO -> VlmbShellNavItem(this, route, label, Icons.Filled.Info, Icons.Outlined.Info)
    PortalAppTab.CONTACT -> VlmbShellNavItem(this, route, label, Icons.Filled.Phone, Icons.Outlined.Phone)
    PortalAppTab.LOGIN -> VlmbShellNavItem(this, route, label, Icons.AutoMirrored.Filled.Login, Icons.AutoMirrored.Outlined.Login)
    PortalAppTab.NOTIFICATIONS -> VlmbShellNavItem(this, route, label, Icons.Filled.Notifications, Icons.Outlined.Notifications)
    PortalAppTab.WORKER_ATTENDANCE -> VlmbShellNavItem(this, route, label, Icons.Filled.EventAvailable, Icons.Outlined.EventAvailable)
    PortalAppTab.WORKER_EPISODES -> VlmbShellNavItem(this, route, label, Icons.Filled.History, Icons.Outlined.History)
    PortalAppTab.WORKER_PAYROLL -> VlmbShellNavItem(this, route, label, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
    PortalAppTab.WORKER_PROFILE -> VlmbShellNavItem(this, route, label, Icons.Filled.Badge, Icons.Outlined.Badge)
    PortalAppTab.WORKER_COMPLAINTS -> VlmbShellNavItem(this, route, label, Icons.Filled.Feedback, Icons.Outlined.Feedback)
    PortalAppTab.WORKER_REFERRALS -> VlmbShellNavItem(this, route, label, Icons.Filled.GroupAdd, Icons.Outlined.GroupAdd)
    PortalAppTab.PARTNER_RECRUITMENT -> VlmbShellNavItem(this, route, label, Icons.Filled.Analytics, Icons.Outlined.Analytics)
    PortalAppTab.PARTNER_WORKERS -> VlmbShellNavItem(this, route, label, Icons.Filled.Groups, Icons.Outlined.Groups)
    PortalAppTab.PARTNER_FINANCE -> VlmbShellNavItem(this, route, label, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet)
    PortalAppTab.PARTNER_PROFILE -> VlmbShellNavItem(this, route, label, Icons.Filled.Badge, Icons.Outlined.Badge)
}

@Composable
fun VlmbAppShell(
    httpClient: PortalHttpClient = remember { PortalHttpClient() },
    portalService: PublicJobsPortalService = remember(httpClient) {
        PublicJobsPortalService(baseUrl = httpClient.normalizedBaseUrl, client = httpClient.okHttpClient)
    },
    selectedThemeId: String = DEFAULT_VLMB_THEME_ID,
    onSelectTheme: (String) -> Unit = {},
    initialActor: PortalActor? = null,
    initialTab: PortalAppTab? = null,
    deepLinkPath: String? = null,
    onConsumeDeepLink: () -> Unit = {},
    locationProvider: AttendanceLocationProvider = DefaultAttendanceLocationProvider,
    bypassRuntimePermissionsInTest: Boolean = false,
    directPhotoBytesForTest: ByteArray? = null,
    directComplaintPhotoForTest: ComplaintPhotoUpload? = null,
    pushTokenOverrideForTest: String? = null
) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val hapticFeedback = LocalHapticFeedback.current

    val authService = remember(httpClient) { PortalAuthService(httpClient) }
    val workerService = remember(httpClient) { WorkerPortalService(httpClient) }
    val partnerService = remember(httpClient) { PartnerPortalService(httpClient) }
    val notificationsService = remember(httpClient) { WorkerNotificationsService(httpClient) }

    val notifPrefs by remember(context) {
        VlmbNotificationPreferences.stateFlow(context)
    }.collectAsStateWithLifecycle(initialValue = VlmbNotificationPrefsState())

    val portalHost = remember(httpClient.normalizedBaseUrl) {
        httpClient.normalizedBaseUrl.toHttpUrlOrNull()?.host ?: "hrpartner.vn"
    }

    var currentActor by remember { mutableStateOf(initialActor) }
    var bootstrappingSession by remember {
        mutableStateOf(initialActor == null && authService.hasStoredSessionCookies())
    }
    var sessionEpoch by remember { mutableIntStateOf(0) }
    var activeTab by rememberSaveable {
        mutableStateOf(initialTab ?: PortalRouteGuard.defaultLandingTab(initialActor))
    }
    var tabBeforeNotifications by rememberSaveable {
        mutableStateOf(initialTab ?: PortalRouteGuard.defaultLandingTab(initialActor))
    }
    var resolvedDeviceId by remember { mutableStateOf("") }
    var resolvedPushToken by remember(pushTokenOverrideForTest) { mutableStateOf(pushTokenOverrideForTest) }
    var unreadNotificationCount by remember { mutableIntStateOf(0) }
    var pushSyncTrigger by remember { mutableIntStateOf(0) }
    var themePickerOpen by remember { mutableStateOf(false) }
    var accountMenuOpen by remember { mutableStateOf(false) }
    var changePasswordOpen by remember { mutableStateOf(false) }
    var statusBannerError by remember { mutableStateOf<String?>(null) }
    var sessionExpiredNotice by remember { mutableStateOf<String?>(null) }
    var pendingPostLoginDeepLink by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingJobSlug by rememberSaveable { mutableStateOf<String?>(null) }
    var activeReferralCode by rememberSaveable { mutableStateOf<String?>(null) }
    var activeCampaignId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingComplaintId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPayrollSubTab by rememberSaveable { mutableStateOf<WorkerPayrollSubTab?>(null) }
    var pendingSalaryAdvanceMonth by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingNotificationTab by rememberSaveable { mutableStateOf<NotificationInboxTab?>(null) }
    var referralsOpenedFromProfile by rememberSaveable { mutableStateOf(false) }
    var cachedWorkerReferralCode by remember(sessionEpoch) {
        mutableStateOf(currentActor?.workerAccount?.referralCode)
    }
    var cachedShareBaseUrl by remember(sessionEpoch) {
        mutableStateOf(httpClient.origin)
    }

    LaunchedEffect(authService) {
        if (initialActor != null) {
            bootstrappingSession = false
            return@LaunchedEffect
        }
        if (!authService.hasStoredSessionCookies()) {
            bootstrappingSession = false
            return@LaunchedEffect
        }
        try {
            val restored = authService.fetchSession()
            if (restored != null) {
                currentActor = restored
                sessionEpoch++
                if (deepLinkPath.isNullOrBlank()) {
                    activeTab = PortalRouteGuard.defaultLandingTab(restored)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Keep guest fallback on startup network error
        } finally {
            bootstrappingSession = false
        }
    }

    val applyDeepLinkDecision: (String, Boolean) -> Unit = { rawPath, trackCampaignOpen ->
        when (val decision = PortalRouteGuard.resolveDeepLink(rawPath, currentActor)) {
            is DeepLinkDecision.OpenTab -> {
                referralsOpenedFromProfile = false
                if (decision.tab == PortalAppTab.NOTIFICATIONS && activeTab != PortalAppTab.NOTIFICATIONS) {
                    tabBeforeNotifications = activeTab
                }
                activeTab = decision.tab
                decision.jobSlug?.let { pendingJobSlug = it }
                decision.referralCode?.let { activeReferralCode = it }
                decision.campaignId?.let { cid ->
                    activeCampaignId = cid
                    if (trackCampaignOpen) {
                        val devId = resolvedDeviceId.ifBlank { notifPrefs.deviceId }
                        if (devId.isNotBlank()) {
                            scope.launch {
                                notificationsService.trackCampaignOpen(cid, devId)
                            }
                        }
                    }
                }
                decision.complaintId?.let { pendingComplaintId = it }
                decision.payrollSubTab?.let { pendingPayrollSubTab = it }
                decision.salaryAdvanceMonth?.let { pendingSalaryAdvanceMonth = it }
                decision.notificationTab?.let { pendingNotificationTab = it }
            }
            is DeepLinkDecision.Denied -> {
                if (currentActor == null && decision.fallbackTab == PortalAppTab.LOGIN) {
                    pendingPostLoginDeepLink = rawPath
                }
                statusBannerError = decision.message
                activeTab = decision.fallbackTab
            }
        }
    }

    LaunchedEffect(context, pushTokenOverrideForTest) {
        val devId = runCatching { VlmbNotificationPreferences.getOrCreateDeviceId(context) }.getOrDefault("")
        if (devId.isNotBlank()) {
            resolvedDeviceId = devId
        }
        val token = pushTokenOverrideForTest?.trim()?.takeIf { it.isNotEmpty() }
            ?: VlmbPushNotificationManager.tryFetchFcmToken(context)
            ?: notifPrefs.lastPushToken
        if (!token.isNullOrBlank()) {
            resolvedPushToken = token
            runCatching { VlmbNotificationPreferences.savePushToken(context, token) }
        }
    }

    LaunchedEffect(context) {
        VlmbPushRuntimeBridge.events.collect { event ->
            when (event) {
                is VlmbPushRuntimeEvent.TokenRefreshed -> {
                    resolvedPushToken = event.token
                    pushSyncTrigger++
                }
                is VlmbPushRuntimeEvent.MessageReceived -> {
                    event.payload.unreadCount?.let { count ->
                        unreadNotificationCount = count
                    } ?: run {
                        if (currentActor?.isWorker == true) {
                            runCatching {
                                val res = notificationsService.fetchWorkerNotifications(unreadOnly = true, limit = 1, offset = 0)
                                if (!res.featureUnavailable) unreadNotificationCount = res.unreadCount
                            }
                        }
                    }
                }
            }
        }
    }

    LaunchedEffect(
        bootstrappingSession,
        resolvedDeviceId,
        resolvedPushToken,
        sessionEpoch,
        notifPrefs.optInPromo,
        notifPrefs.optInPersonal,
        notifPrefs.preferredProvinceCode,
        pushSyncTrigger
    ) {
        if (bootstrappingSession) return@LaunchedEffect
        val devId = resolvedDeviceId.ifBlank { notifPrefs.deviceId }
        val token = resolvedPushToken?.takeIf { it.isNotBlank() } ?: notifPrefs.lastPushToken
        if (devId.length in 8..128 && !token.isNullOrBlank()) {
            runCatching {
                notificationsService.syncPushDevice(
                    deviceId = devId,
                    pushToken = token,
                    preferredProvinceCode = notifPrefs.preferredProvinceCode,
                    optInPromo = notifPrefs.optInPromo,
                    optInPersonal = notifPrefs.optInPersonal
                )
            }
        }
    }

    LaunchedEffect(bootstrappingSession, currentActor?.appUserId, currentActor?.isWorker, sessionEpoch) {
        if (bootstrappingSession) return@LaunchedEffect
        if (currentActor?.isWorker != true) {
            unreadNotificationCount = 0
            return@LaunchedEffect
        }
        runCatching {
            val page = notificationsService.fetchWorkerNotifications(unreadOnly = true, limit = 1, offset = 0)
            if (!page.featureUnavailable) {
                unreadNotificationCount = page.unreadCount
            }
        }
    }

    LaunchedEffect(deepLinkPath, bootstrappingSession, currentActor) {
        if (bootstrappingSession) return@LaunchedEffect
        val rawPath = deepLinkPath?.trim().orEmpty()
        if (rawPath.isEmpty()) return@LaunchedEffect
        applyDeepLinkDecision(rawPath, true)
        onConsumeDeepLink()
    }

    val handleSessionExpired: () -> Unit = {
        httpClient.cookieJar.clearHost(httpClient.normalizedBaseUrl)
        currentActor = null
        sessionEpoch++
        pendingPostLoginDeepLink = null
        pendingComplaintId = null
        referralsOpenedFromProfile = false
        accountMenuOpen = false
        changePasswordOpen = false
        sessionExpiredNotice = "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
        statusBannerError = null
        activeTab = PortalAppTab.LOGIN
    }

    val handleLogout: () -> Unit = {
        scope.launch {
            val devId = resolvedDeviceId.ifBlank { notifPrefs.deviceId }
            runCatching { authService.logout() }
            if (devId.length in 8..128) {
                runCatching { notificationsService.unlinkWorkerKeepGuest(devId) }
            }
            currentActor = null
            unreadNotificationCount = 0
            sessionEpoch++
            pendingPostLoginDeepLink = null
            pendingComplaintId = null
            referralsOpenedFromProfile = false
            accountMenuOpen = false
            changePasswordOpen = false
            sessionExpiredNotice = null
            statusBannerError = null
            activeTab = PortalAppTab.JOBS
        }
    }

    if (bootstrappingSession) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .testTag("portal_bootstrap_splash"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 32.dp)
                    .vlmbCardSurface()
                    .padding(horizontal = 28.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier.size(64.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vlmb_icon),
                        contentDescription = "Việc làm HRPartner",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                }
                Text(
                    text = "Việc làm HRPartner",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                CircularProgressIndicator(modifier = Modifier.size(22.dp))
                Text(
                    text = "Đang kiểm tra phiên đăng nhập…",
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val actorSnapshot = currentActor
    val allowedTabs = remember(actorSnapshot) { PortalRouteGuard.tabsForRole(actorSnapshot) }
    val resolvedTab = if (PortalRouteGuard.isTabAllowedForRole(activeTab, actorSnapshot)) {
        activeTab
    } else {
        PortalRouteGuard.defaultLandingTab(actorSnapshot)
    }
    val bottomSelectedTab = PortalRouteGuard.bottomNavHighlightTab(resolvedTab, actorSnapshot)
    val navItems = remember(allowedTabs) { allowedTabs.map { it.toNavItem() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vlmb_fixed_topbar")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VlmbTopBarBrandIdentity(
                            modifier = Modifier.weight(1f),
                            title = "Việc làm HRPartner",
                            brandBadgeLabel = null,
                            subtitle = if (actorSnapshot != null) {
                                "${actorSnapshot.role?.badgeLabel?.let { "$it · " }.orEmpty()}${actorSnapshot.displayName}"
                            } else {
                                portalHost
                            },
                            onLogoClick = {
                                statusBannerError = null
                                referralsOpenedFromProfile = false
                                activeTab = PortalAppTab.JOBS
                            }
                        )

                        // Header Notification Bell button with unread badge/dot (Guest, Worker, Partner)
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    VlmbHaptics.tick(hapticFeedback)
                                    statusBannerError = null
                                    if (activeTab != PortalAppTab.NOTIFICATIONS) {
                                        tabBeforeNotifications = activeTab
                                    }
                                    pendingNotificationTab = if (actorSnapshot?.isWorker == true && unreadNotificationCount > 0) {
                                        NotificationInboxTab.PERSONAL
                                    } else {
                                        null
                                    }
                                    activeTab = PortalAppTab.NOTIFICATIONS
                                }
                                .testTag("topbar_notifications_bell_button")
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (activeTab == PortalAppTab.NOTIFICATIONS) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    SemanticColors.SurfaceSubtle
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (activeTab == PortalAppTab.NOTIFICATIONS) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                    } else {
                                        SemanticColors.SurfaceBorder
                                    }
                                )
                            ) {
                                Icon(
                                    imageVector = if (unreadNotificationCount > 0) Icons.Filled.Notifications else Icons.Outlined.Notifications,
                                    contentDescription = "Hộp thư thông báo",
                                    tint = if (activeTab == PortalAppTab.NOTIFICATIONS || unreadNotificationCount > 0) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                            if (unreadNotificationCount > 0) {
                                val badgeLabel = if (unreadNotificationCount > 99) "99+" else unreadNotificationCount.toString()
                                Surface(
                                    shape = CircleShape,
                                    color = SemanticColors.ErrorText,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                                        .testTag("topbar_notifications_badge")
                                ) {
                                    Text(
                                        text = badgeLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }

                        if (actorSnapshot != null) {
                            Surface(
                                shape = CircleShape,
                                color = SemanticColors.SurfaceSubtle,
                                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        VlmbHaptics.tick(hapticFeedback)
                                        accountMenuOpen = true
                                    }
                                    .testTag("topbar_account_menu_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Mở menu tài khoản",
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(8.dp).size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        },
        bottomBar = {
            VlmbShellBottomBar(
                items = navItems,
                selectedId = bottomSelectedTab,
                onSelect = { tab ->
                    statusBannerError = null
                    referralsOpenedFromProfile = false
                    activeTab = tab
                },
                hapticFeedback = hapticFeedback,
                itemTestTagPrefix = "vlmb_bottom_nav_"
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            if (!statusBannerError.isNullOrBlank()) {
                Surface(
                    color = SemanticColors.ErrorBg,
                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("portal_access_denied_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = statusBannerError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.ErrorText,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { statusBannerError = null },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Đóng", tint = SemanticColors.ErrorText, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            key(sessionEpoch) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (resolvedTab) {
                        PortalAppTab.JOBS -> PublicJobsPortalContent(
                            service = portalService,
                            actor = actorSnapshot,
                            workerService = if (actorSnapshot?.isWorker == true) workerService else null,
                            initialDetailSlug = pendingJobSlug,
                            onConsumeInitialDetailSlug = { pendingJobSlug = null },
                            referralCodeFromLink = activeReferralCode,
                            campaignIdFromLink = activeCampaignId,
                            workerReferralCode = cachedWorkerReferralCode ?: actorSnapshot?.workerAccount?.referralCode,
                            shareBaseUrl = cachedShareBaseUrl,
                            onWorkerReferralCodeLoaded = { code, baseUrl ->
                                cachedWorkerReferralCode = code
                                if (baseUrl.isNotBlank()) cachedShareBaseUrl = baseUrl
                            },
                            onProvinceFilterChanged = { nextProvinceCode ->
                                scope.launch {
                                    runCatching {
                                        VlmbNotificationPreferences.savePreferredProvinceCode(context, nextProvinceCode)
                                    }
                                    pushSyncTrigger++
                                }
                            },
                            onSessionExpired = handleSessionExpired
                        )
                        PortalAppTab.INTRO -> PublicIntroScreen(
                            selectedThemeId = selectedThemeId,
                            onSelectTheme = onSelectTheme,
                            websiteUrl = httpClient.origin
                        )
                        PortalAppTab.CONTACT -> PublicContactScreen(websiteUrl = httpClient.origin)
                        PortalAppTab.LOGIN -> PortalLoginScreen(
                            authService = authService,
                            sessionExpiredNotice = sessionExpiredNotice,
                            portalBaseUrl = httpClient.origin,
                            onLoginSuccess = { loggedActor ->
                                currentActor = loggedActor
                                sessionEpoch++
                                sessionExpiredNotice = null
                                val pendingDeepLink = pendingPostLoginDeepLink
                                pendingPostLoginDeepLink = null
                                if (pendingDeepLink != null) {
                                    when (val decision = PortalRouteGuard.resolveDeepLink(pendingDeepLink, loggedActor)) {
                                        is DeepLinkDecision.OpenTab -> {
                                            statusBannerError = null
                                            activeTab = decision.tab
                                            decision.jobSlug?.let { pendingJobSlug = it }
                                            decision.referralCode?.let { activeReferralCode = it }
                                            decision.campaignId?.let { activeCampaignId = it }
                                            decision.complaintId?.let { pendingComplaintId = it }
                                            decision.payrollSubTab?.let { pendingPayrollSubTab = it }
                                            decision.salaryAdvanceMonth?.let { pendingSalaryAdvanceMonth = it }
                                            decision.notificationTab?.let { pendingNotificationTab = it }
                                        }
                                        is DeepLinkDecision.Denied -> {
                                            statusBannerError = decision.message
                                            activeTab = decision.fallbackTab
                                        }
                                    }
                                } else {
                                    statusBannerError = null
                                    activeTab = PortalRouteGuard.defaultLandingTab(loggedActor)
                                }
                            },
                            onRegisterSuccess = { registeredActor ->
                                currentActor = registeredActor
                                sessionEpoch++
                                pushSyncTrigger++
                                sessionExpiredNotice = null
                                pendingPostLoginDeepLink = null
                                statusBannerError = null
                                referralsOpenedFromProfile = false
                                activeTab = PortalAppTab.WORKER_REFERRALS
                            },
                            onBrowseJobs = {
                                statusBannerError = null
                                activeTab = PortalAppTab.JOBS
                            }
                        )
                        PortalAppTab.NOTIFICATIONS -> NotificationsInboxScreen(
                            notificationsService = notificationsService,
                            actor = actorSnapshot,
                            deviceId = resolvedDeviceId.ifBlank { notifPrefs.deviceId },
                            preferredProvinceCode = notifPrefs.preferredProvinceCode,
                            requestedTab = pendingNotificationTab,
                            onConsumeRequestedTab = { pendingNotificationTab = null },
                            onUnreadCountChanged = { count -> unreadNotificationCount = count },
                            onNavigateDeepLink = { targetPath, campaignId ->
                                val resolved = if (!campaignId.isNullOrBlank() && !targetPath.contains("campaign_id=")) {
                                    val sep = if (targetPath.contains('?')) '&' else '?'
                                    "$targetPath${sep}campaign_id=$campaignId"
                                } else {
                                    targetPath
                                }
                                applyDeepLinkDecision(resolved, false)
                            },
                            onOpenLogin = {
                                statusBannerError = null
                                activeTab = PortalAppTab.LOGIN
                            },
                            onBack = {
                                statusBannerError = null
                                activeTab = if (
                                    tabBeforeNotifications != PortalAppTab.NOTIFICATIONS &&
                                    PortalRouteGuard.isTabAllowedForRole(tabBeforeNotifications, actorSnapshot)
                                ) {
                                    tabBeforeNotifications
                                } else {
                                    PortalRouteGuard.defaultLandingTab(actorSnapshot)
                                }
                            },
                            showPermissionRationaleOverride = if (bypassRuntimePermissionsInTest) {
                                false
                            } else if (notifPrefs.permissionRationaleDismissed) {
                                false
                            } else {
                                null
                            },
                            onDismissPermissionRationale = {
                                scope.launch {
                                    VlmbNotificationPreferences.setPermissionRationaleDismissed(context, true)
                                }
                            },
                            onPermissionGranted = {
                                scope.launch {
                                    VlmbNotificationPreferences.setPermissionRationaleDismissed(context, false)
                                    val token = VlmbPushNotificationManager.tryFetchFcmToken(context)
                                    if (!token.isNullOrBlank()) {
                                        resolvedPushToken = token
                                        VlmbNotificationPreferences.savePushToken(context, token)
                                    }
                                    pushSyncTrigger++
                                }
                            }
                        )
                        PortalAppTab.WORKER_ATTENDANCE -> if (actorSnapshot?.isWorker == true) {
                            WorkerAttendanceScreen(
                                workerService = workerService,
                                onSessionExpired = handleSessionExpired,
                                onBrowseJobs = { activeTab = PortalAppTab.JOBS },
                                locationProvider = locationProvider,
                                bypassRuntimePermissionsInTest = bypassRuntimePermissionsInTest,
                                directPhotoBytesForTest = directPhotoBytesForTest
                            )
                        }
                        PortalAppTab.WORKER_EPISODES -> if (actorSnapshot?.isWorker == true) {
                            WorkerEpisodesScreen(
                                workerService = workerService,
                                onSessionExpired = handleSessionExpired,
                                onBackToProfile = {
                                    statusBannerError = null
                                    activeTab = PortalAppTab.WORKER_PROFILE
                                }
                            )
                        }
                        PortalAppTab.WORKER_PAYROLL -> if (actorSnapshot?.isWorker == true) {
                            WorkerPayrollHubScreen(
                                workerService = workerService,
                                onSessionExpired = handleSessionExpired,
                                onBrowseJobs = { activeTab = PortalAppTab.JOBS },
                                onOpenComplaints = {
                                    statusBannerError = null
                                    activeTab = PortalAppTab.WORKER_COMPLAINTS
                                },
                                requestedSubTab = pendingPayrollSubTab,
                                requestedAdvanceMonth = pendingSalaryAdvanceMonth,
                                onConsumeRequestedNavigation = {
                                    pendingPayrollSubTab = null
                                    pendingSalaryAdvanceMonth = null
                                }
                            )
                        }
                        PortalAppTab.WORKER_PROFILE -> if (actorSnapshot?.isWorker == true) {
                            WorkerProfileScreen(
                                actor = actorSnapshot,
                                workerService = workerService,
                                selectedThemeId = selectedThemeId,
                                onSelectTheme = onSelectTheme,
                                onOpenChangePassword = { changePasswordOpen = true },
                                onSessionExpired = handleSessionExpired,
                                onLogout = handleLogout,
                                onOpenComplaints = {
                                    statusBannerError = null
                                    activeTab = PortalAppTab.WORKER_COMPLAINTS
                                },
                                onOpenReferrals = {
                                    statusBannerError = null
                                    referralsOpenedFromProfile = true
                                    activeTab = PortalAppTab.WORKER_REFERRALS
                                },
                                onOpenSalaryAdvances = {
                                    statusBannerError = null
                                    pendingPayrollSubTab = WorkerPayrollSubTab.SALARY_ADVANCES
                                    activeTab = PortalAppTab.WORKER_PAYROLL
                                },
                                onOpenEpisodes = {
                                    statusBannerError = null
                                    activeTab = PortalAppTab.WORKER_EPISODES
                                },
                                onOpenAttendance = {
                                    statusBannerError = null
                                    activeTab = PortalAppTab.WORKER_ATTENDANCE
                                },
                                optInPromo = notifPrefs.optInPromo,
                                optInPersonal = notifPrefs.optInPersonal,
                                onTogglePromo = { enabled ->
                                    scope.launch {
                                        VlmbNotificationPreferences.updateOptIn(context, optInPromo = enabled)
                                        pushSyncTrigger++
                                    }
                                },
                                onTogglePersonal = { enabled ->
                                    scope.launch {
                                        VlmbNotificationPreferences.updateOptIn(context, optInPersonal = enabled)
                                        pushSyncTrigger++
                                    }
                                },
                                websiteUrl = httpClient.origin
                            )
                        }
                        PortalAppTab.WORKER_COMPLAINTS -> if (actorSnapshot?.isWorker == true) {
                            WorkerComplaintsScreen(
                                workerService = workerService,
                                onSessionExpired = handleSessionExpired,
                                onBackToProfile = { activeTab = PortalAppTab.WORKER_PROFILE },
                                initialComplaintId = pendingComplaintId,
                                onConsumeInitialComplaintId = { pendingComplaintId = null },
                                directPhotoForTest = directComplaintPhotoForTest
                            )
                        }
                        PortalAppTab.WORKER_REFERRALS -> if (actorSnapshot?.isWorker == true) {
                            WorkerReferralsScreen(
                                workerService = workerService,
                                onSessionExpired = handleSessionExpired,
                                showBackButton = referralsOpenedFromProfile,
                                onBackToProfile = {
                                    referralsOpenedFromProfile = false
                                    activeTab = PortalAppTab.WORKER_PROFILE
                                },
                                onReferralInfoLoaded = { code, baseUrl ->
                                    cachedWorkerReferralCode = code
                                    if (baseUrl.isNotBlank()) cachedShareBaseUrl = baseUrl
                                },
                                initialReferralCode = cachedWorkerReferralCode ?: actorSnapshot.workerAccount?.referralCode
                            )
                        }
                        PortalAppTab.PARTNER_RECRUITMENT -> if (actorSnapshot?.isVendor == true) {
                            PartnerRecruitmentScreen(
                                partnerService = partnerService,
                                onSessionExpired = handleSessionExpired
                            )
                        }
                        PortalAppTab.PARTNER_WORKERS -> if (actorSnapshot?.isVendor == true) {
                            PartnerWorkersScreen(
                                partnerService = partnerService,
                                onSessionExpired = handleSessionExpired
                            )
                        }
                        PortalAppTab.PARTNER_FINANCE -> if (actorSnapshot?.isPartner == true) {
                            PartnerFinanceScreen(
                                partnerService = partnerService,
                                onSessionExpired = handleSessionExpired
                            )
                        }
                        PortalAppTab.PARTNER_PROFILE -> if (actorSnapshot?.isPartner == true) {
                            PartnerProfileScreen(
                                actor = actorSnapshot,
                                partnerService = partnerService,
                                selectedThemeId = selectedThemeId,
                                onSelectTheme = onSelectTheme,
                                onProfileUpdated = { newDisplayName ->
                                    currentActor = actorSnapshot.copy(displayName = newDisplayName)
                                },
                                onOpenChangePassword = { changePasswordOpen = true },
                                onSessionExpired = handleSessionExpired,
                                onLogout = handleLogout,
                                optInPromo = notifPrefs.optInPromo,
                                optInPersonal = notifPrefs.optInPersonal,
                                onTogglePromo = { enabled ->
                                    scope.launch {
                                        VlmbNotificationPreferences.updateOptIn(context, optInPromo = enabled)
                                        pushSyncTrigger++
                                    }
                                },
                                onTogglePersonal = { enabled ->
                                    scope.launch {
                                        VlmbNotificationPreferences.updateOptIn(context, optInPersonal = enabled)
                                        pushSyncTrigger++
                                    }
                                },
                                portalBaseUrl = httpClient.origin
                            )
                        }
                    }
                }
            }
        }
    }

    if (themePickerOpen) {
        VlmbThemePickerDialog(
            selectedThemeId = selectedThemeId,
            onSelectTheme = { nextTheme ->
                onSelectTheme(nextTheme)
                themePickerOpen = false
            },
            onDismiss = { themePickerOpen = false }
        )
    }

    if (accountMenuOpen && actorSnapshot != null) {
        PortalAccountMenuDialog(
            actor = actorSnapshot,
            onNavigateTab = { target ->
                statusBannerError = null
                referralsOpenedFromProfile = false
                activeTab = target
            },
            onOpenThemePicker = { themePickerOpen = true },
            onOpenChangePassword = { changePasswordOpen = true },
            onLogout = handleLogout,
            onDismiss = { accountMenuOpen = false }
        )
    }

    if (changePasswordOpen && actorSnapshot != null) {
        PortalChangePasswordDialog(
            authService = authService,
            isWorkerVoluntaryNotice = actorSnapshot.isWorker,
            onPasswordChanged = {
                val latest = currentActor
                if (latest?.workerAccount != null) {
                    currentActor = latest.copy(
                        workerAccount = latest.workerAccount.copy(mustChangePassword = false)
                    )
                } else if (latest?.partnerAccount != null) {
                    currentActor = latest.copy(
                        partnerAccount = latest.partnerAccount.copy(mustChangePassword = false)
                    )
                }
            },
            onSessionExpired = handleSessionExpired,
            onDismiss = { changePasswordOpen = false }
        )
    }
}

@Composable
private fun VlmbThemePickerDialog(
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    VlmbSafeDialogShell(
        title = "Chủ đề màu sắc",
        subtitle = "Tùy chỉnh giao diện theo sở thích",
        onDismiss = onDismiss,
        dialogTestTag = "theme_picker_dialog",
        constrainHeight = false,
        footer = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("theme_picker_close_button")
            ) {
                Text("Xong", fontWeight = FontWeight.Bold)
            }
        }
    ) {
        VlmbThemeColorDotsRow(
            selectedThemeId = selectedThemeId,
            onSelectTheme = onSelectTheme,
            dotSize = 34.dp,
            testTagPrefix = "header_theme_dot_",
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VlmbThemes.forEach { palette ->
                val selected = palette.id == selectedThemeId
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = if (selected) palette.lightPrimaryContainer else SemanticColors.SurfaceSubtle,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) palette.lightPrimary else SemanticColors.SurfaceBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            onSelectTheme(palette.id)
                        }
                        .testTag("header_theme_row_${palette.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.lightPrimary)
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = palette.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.lightOnPrimaryContainer else SemanticColors.TextPrimary
                            )
                            Text(
                                text = palette.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Đang chọn",
                                tint = palette.lightPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

package vn.com.vieclammienbac.app.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.data.NotificationInboxTab
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PublicNotificationCampaignItem
import vn.com.vieclammienbac.app.data.WorkerNotificationsService
import vn.com.vieclammienbac.app.data.WorkerPersonalNotificationItem
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsInboxScreen(
    notificationsService: WorkerNotificationsService,
    actor: PortalActor?,
    deviceId: String,
    preferredProvinceCode: String?,
    requestedTab: NotificationInboxTab? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onUnreadCountChanged: (Int) -> Unit = {},
    onNavigateDeepLink: (deepLinkPath: String, campaignId: String?) -> Unit,
    onOpenLogin: () -> Unit,
    onBack: () -> Unit,
    showPermissionRationaleOverride: Boolean? = null,
    onDismissPermissionRationale: () -> Unit = {},
    onPermissionGranted: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isWorker = actor?.isWorker == true

    var activeTab by rememberSaveable {
        mutableStateOf(
            requestedTab ?: if (isWorker) NotificationInboxTab.PERSONAL else NotificationInboxTab.PROMO
        )
    }
    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            activeTab = requestedTab
            onConsumeRequestedTab()
        }
    }

    // Android 13+ POST_NOTIFICATIONS runtime permission state
    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            onPermissionGranted()
        } else {
            permissionDeniedOnce = true
        }
    }
    val shouldShowRationale = showPermissionRationaleOverride
        ?: (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission)

    // Tab 1: Promo / Hot jobs
    var promoItems by remember { mutableStateOf<List<PublicNotificationCampaignItem>>(emptyList()) }
    var promoLoading by remember { mutableStateOf(true) }
    var promoRefreshing by remember { mutableStateOf(false) }
    var promoError by remember { mutableStateOf<String?>(null) }
    var promoUnavailable by remember { mutableStateOf(false) }
    var promoReloadNonce by remember { mutableIntStateOf(0) }

    // Tab 2: Personal worker inbox
    var personalItems by remember { mutableStateOf<List<WorkerPersonalNotificationItem>>(emptyList()) }
    var personalUnreadCount by remember { mutableIntStateOf(0) }
    var personalLoading by remember { mutableStateOf(isWorker) }
    var personalRefreshing by remember { mutableStateOf(false) }
    var personalError by remember { mutableStateOf<String?>(null) }
    var personalUnavailable by remember { mutableStateOf(false) }
    var personalReloadNonce by remember { mutableIntStateOf(0) }
    var markingAllRead by remember { mutableStateOf(false) }

    LaunchedEffect(notificationsService, preferredProvinceCode, promoReloadNonce) {
        if (!promoRefreshing) promoLoading = true
        promoError = null
        try {
            val res = notificationsService.fetchPublicNotifications(
                provinceCode = preferredProvinceCode,
                limit = 20,
                offset = 0
            )
            promoUnavailable = res.featureUnavailable
            promoItems = res.items
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            promoError = e.message
        } catch (_: Exception) {
            promoError = "Không thể tải tin việc hot lúc này. Vui lòng thử lại."
        } finally {
            promoLoading = false
            promoRefreshing = false
        }
    }

    LaunchedEffect(notificationsService, isWorker, actor?.appUserId, personalReloadNonce) {
        if (!isWorker) {
            personalItems = emptyList()
            personalUnreadCount = 0
            personalLoading = false
            personalRefreshing = false
            onUnreadCountChanged(0)
            return@LaunchedEffect
        }
        if (!personalRefreshing) personalLoading = true
        personalError = null
        try {
            val res = notificationsService.fetchWorkerNotifications(
                unreadOnly = false,
                limit = 30,
                offset = 0
            )
            personalUnavailable = res.featureUnavailable
            personalItems = res.items
            personalUnreadCount = res.unreadCount
            onUnreadCountChanged(res.unreadCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            personalError = e.message
        } catch (_: Exception) {
            personalError = "Không thể tải thông báo cá nhân lúc này. Vui lòng thử lại."
        } finally {
            personalLoading = false
            personalRefreshing = false
        }
    }

    BackHandler(onBack = onBack)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("notifications_inbox_screen")
    ) {
        // Header bar
        Surface(color = SemanticColors.SurfaceLight, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SemanticColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onBack)
                            .testTag("notifications_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = SemanticColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Thông báo",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary
                        )
                        Text(
                            text = if (isWorker && personalUnreadCount > 0) {
                                "$personalUnreadCount thông báo cá nhân chưa đọc"
                            } else {
                                "Việc hot & cập nhật công – lương"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }

                    if (isWorker && activeTab == NotificationInboxTab.PERSONAL && personalUnreadCount > 0) {
                        TextButton(
                            onClick = {
                                if (markingAllRead) return@TextButton
                                VlmbHaptics.tick(haptic)
                                markingAllRead = true
                                scope.launch {
                                    try {
                                        val res = notificationsService.markAllWorkerNotificationsRead()
                                        personalItems = personalItems.map { it.copy(isRead = true, readAt = it.readAt ?: res.readAt) }
                                        personalUnreadCount = res.unreadCount
                                        onUnreadCountChanged(res.unreadCount)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {
                                        // keep current state on transient failure
                                    } finally {
                                        markingAllRead = false
                                    }
                                }
                            },
                            enabled = !markingAllRead,
                            modifier = Modifier.testTag("notifications_read_all_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Đọc tất cả", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    IconButton(
                        onClick = {
                            if (activeTab == NotificationInboxTab.PROMO) {
                                promoRefreshing = true
                                promoReloadNonce++
                            } else {
                                personalRefreshing = true
                                personalReloadNonce++
                            }
                        },
                        modifier = Modifier.testTag("notifications_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới thông báo",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notifications_tabs_row")
                ) {
                    NotificationInboxTab.entries.forEachIndexed { index, tab ->
                        val label = if (tab == NotificationInboxTab.PERSONAL && personalUnreadCount > 0) {
                            "${tab.label} ($personalUnreadCount)"
                        } else {
                            tab.label
                        }
                        SegmentedButton(
                            selected = activeTab == tab,
                            onClick = {
                                if (activeTab != tab) {
                                    VlmbHaptics.tick(haptic)
                                    activeTab = tab
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = NotificationInboxTab.entries.size
                            ),
                            modifier = Modifier.testTag("notifications_tab_${tab.queryValue}")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (activeTab == tab) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        val isRefreshing = if (activeTab == NotificationInboxTab.PROMO) promoRefreshing else personalRefreshing
        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = {
                if (activeTab == NotificationInboxTab.PROMO) {
                    promoRefreshing = true
                    promoReloadNonce++
                } else {
                    personalRefreshing = true
                    personalReloadNonce++
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (shouldShowRationale) {
                    item(key = "notif_permission_rationale") {
                        NotificationPermissionRationaleCard(
                            showOpenSettings = permissionDeniedOnce,
                            onRequestPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onOpenSettings = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                    )
                                }.onFailure {
                                    runCatching {
                                        context.startActivity(
                                            Intent(
                                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                                Uri.fromParts("package", context.packageName, null)
                                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        )
                                    }
                                }
                            },
                            onDismiss = onDismissPermissionRationale
                        )
                    }
                }

                if (activeTab == NotificationInboxTab.PROMO) {
                    when {
                        promoLoading -> item(key = "promo_loading") {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        promoUnavailable -> item(key = "promo_unavailable") {
                            NotificationEmptyCard(
                                title = "Tin việc hot đang được kích hoạt",
                                subtitle = "Các bản tin việc làm hot và thưởng cao sẽ tự động hiển thị tại đây."
                            )
                        }
                        !promoError.isNullOrBlank() -> item(key = "promo_error") {
                            NotificationErrorCard(
                                message = promoError.orEmpty(),
                                onRetry = { promoReloadNonce++ }
                            )
                        }
                        promoItems.isEmpty() -> item(key = "promo_empty") {
                            NotificationEmptyCard(
                                title = "Chưa có tin việc hot mới",
                                subtitle = "Khi có đợt tuyển dụng thưởng cao hoặc việc làm phù hợp khu vực, bạn sẽ thấy ngay tại đây."
                            )
                        }
                        else -> items(promoItems, key = { it.campaignId }) { campaign ->
                            PromoNotificationCard(
                                item = campaign,
                                onClick = {
                                    VlmbHaptics.tick(haptic)
                                    if (deviceId.isNotBlank()) {
                                        scope.launch {
                                            notificationsService.trackCampaignOpen(campaign.campaignId, deviceId)
                                        }
                                    }
                                    val path = campaign.deepLinkPath?.takeIf { it.startsWith("/") } ?: "/viec-lam"
                                    onNavigateDeepLink(path, campaign.campaignId)
                                }
                            )
                        }
                    }
                } else {
                    if (!isWorker) {
                        item(key = "personal_guest_prompt") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .vlmbCardSurface()
                                    .padding(20.dp)
                                    .testTag("notifications_personal_login_prompt"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text(
                                    text = "Đăng nhập để xem thông báo cá nhân",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SemanticColors.TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Nhận thông báo tức thời khi mở check công, phát hành phiếu lương, duyệt ứng lương và phản hồi khiếu nại.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onOpenLogin,
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                    modifier = Modifier.testTag("notifications_login_cta")
                                ) {
                                    Text("Đăng nhập ngay", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        when {
                            personalLoading -> item(key = "personal_loading") {
                                Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator()
                                }
                            }
                            personalUnavailable -> item(key = "personal_unavailable") {
                                NotificationEmptyCard(
                                    title = "Hộp thư cá nhân đang được kích hoạt",
                                    subtitle = "Thông báo check công, phiếu lương và ứng lương sẽ hiển thị tại đây."
                                )
                            }
                            !personalError.isNullOrBlank() -> item(key = "personal_error") {
                                NotificationErrorCard(
                                    message = personalError.orEmpty(),
                                    onRetry = { personalReloadNonce++ }
                                )
                            }
                            personalItems.isEmpty() -> item(key = "personal_empty") {
                                NotificationEmptyCard(
                                    title = "Chưa có thông báo cá nhân",
                                    subtitle = "Mọi cập nhật về check công, phiếu lương, ứng lương, khiếu nại và giới thiệu bạn bè sẽ hiển thị tại đây."
                                )
                            }
                            else -> items(personalItems, key = { it.notificationId }) { notif ->
                                PersonalNotificationCard(
                                    item = notif,
                                    onClick = {
                                        VlmbHaptics.tick(haptic)
                                        if (!notif.isRead) {
                                            personalItems = personalItems.map {
                                                if (it.notificationId == notif.notificationId) it.copy(isRead = true) else it
                                            }
                                            personalUnreadCount = (personalUnreadCount - 1).coerceAtLeast(0)
                                            onUnreadCountChanged(personalUnreadCount)
                                            scope.launch {
                                                runCatching {
                                                    val res = notificationsService.markWorkerNotificationRead(notif.notificationId)
                                                    personalUnreadCount = res.unreadCount
                                                    onUnreadCountChanged(res.unreadCount)
                                                }
                                            }
                                        }
                                        val targetPath = notif.deepLinkPath?.takeIf { it.startsWith("/") }
                                        if (targetPath != null && targetPath != "/worker/notifications") {
                                            onNavigateDeepLink(targetPath, null)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationPermissionRationaleCard(
    showOpenSettings: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
        color = SemanticColors.InfoBg,
        border = BorderStroke(1.dp, SemanticColors.InfoBorder),
        modifier = modifier
            .fillMaxWidth()
            .testTag("notification_permission_rationale_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.NotificationsActive,
                    contentDescription = null,
                    tint = SemanticColors.InfoText,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "Bật thông báo để không bỏ lỡ quyền lợi",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.InfoText
                )
            }
            Text(
                text = "Báo ngay lịch check công, phiếu lương, ứng lương đã chi và các tin việc hot thưởng cao theo khu vực của bạn.",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    modifier = Modifier.weight(0.8f)
                ) {
                    Text("Để sau")
                }
                Button(
                    onClick = if (showOpenSettings) onOpenSettings else onRequestPermission,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("notification_permission_allow_button")
                ) {
                    Text(
                        text = if (showOpenSettings) "Mở Cài đặt" else "Bật thông báo",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun PromoNotificationCard(
    item: PublicNotificationCampaignItem,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("notif_promo_card_${item.campaignId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VlmbStatusBadge(
                text = WorkerNotificationsService.formatCampaignCategoryVi(item.category),
                icon = Icons.Default.Campaign,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.primary
            )
            if (!item.sentAt.isNullOrBlank()) {
                Text(
                    text = VlmbAttendanceDateUtils.formatTimestampVi(item.sentAt),
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextMuted
                )
            }
        }

        if (!item.imageUrl.isNullOrBlank() && item.imageUrl.startsWith("https://", ignoreCase = true)) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            )
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary
        )
        if (item.body.isNotBlank()) {
            Text(
                text = item.body,
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextSecondary
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.ctaLabel?.takeIf { it.isNotBlank() } ?: "Xem ngay",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun PersonalNotificationCard(
    item: WorkerPersonalNotificationItem,
    onClick: () -> Unit
) {
    val containerColor = if (item.isRead) MaterialTheme.colorScheme.surface else SemanticColors.InfoBg.copy(alpha = 0.45f)
    val borderColor = if (item.isRead) SemanticColors.SurfaceBorder else SemanticColors.InfoBorder

    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusCard))
            .clickable(onClick = onClick)
            .testTag("notif_personal_card_${item.notificationId}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!item.isRead) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("notif_unread_dot_${item.notificationId}")
                        )
                    }
                    VlmbStatusBadge(
                        text = WorkerNotificationsService.formatPersonalEventTypeVi(item.eventType),
                        containerColor = if (item.isRead) SemanticColors.SurfaceSubtle else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (item.isRead) SemanticColors.TextSecondary else MaterialTheme.colorScheme.primary
                    )
                }
                if (item.createdAt.isNotBlank()) {
                    Text(
                        text = VlmbAttendanceDateUtils.formatTimestampVi(item.createdAt),
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextMuted
                    )
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = if (item.isRead) FontWeight.SemiBold else FontWeight.Bold,
                color = SemanticColors.TextPrimary
            )
            if (item.body.isNotBlank()) {
                Text(
                    text = item.body,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary
                )
            }
        }
    }
}

@Composable
private fun NotificationEmptyCard(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(24.dp)
            .testTag("notifications_empty_state"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.NotificationsOff,
            contentDescription = null,
            tint = SemanticColors.TextMuted,
            modifier = Modifier.size(32.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun NotificationErrorCard(message: String, onRetry: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = SemanticColors.ErrorBg,
        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = SemanticColors.ErrorText)
            OutlinedButton(onClick = onRetry, shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS)) {
                Text("Thử lại")
            }
        }
    }
}

/**
 * 2-switch notification preferences card for Profile/Account screens:
 * - opt_in_promo ("Nhận tin việc hot & thưởng cao")
 * - opt_in_personal ("Thông báo công–lương & cá nhân")
 */
@Composable
fun NotificationPreferencesCard(
    optInPromo: Boolean,
    optInPersonal: Boolean,
    onTogglePromo: (Boolean) -> Unit,
    onTogglePersonal: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(16.dp)
            .testTag("notification_preferences_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        PublicSectionHeading(title = "Cài đặt thông báo")

        NotificationPreferenceSwitchRow(
            title = "Nhận tin việc hot & thưởng cao",
            subtitle = "Việc làm mới, thưởng đi làm và ưu đãi theo khu vực",
            checked = optInPromo,
            onCheckedChange = onTogglePromo,
            testTag = "notif_pref_opt_in_promo"
        )

        NotificationPreferenceSwitchRow(
            title = "Thông báo công–lương & cá nhân",
            subtitle = "Nhắc check công, phiếu lương, ứng lương, khiếu nại & giới thiệu",
            checked = optInPersonal,
            onCheckedChange = onTogglePersonal,
            testTag = "notif_pref_opt_in_personal"
        )
    }
}

@Composable
private fun NotificationPreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = SemanticColors.SurfaceSubtle,
        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Notifications,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = null
            )
        }
    }
}

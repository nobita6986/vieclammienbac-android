package vn.com.vieclammienbac.app.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import vn.com.vieclammienbac.app.data.HrpCompanyProfileData
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.WorkerEpisodeDetail
import vn.com.vieclammienbac.app.data.WorkerEpisodeSummary
import vn.com.vieclammienbac.app.data.WorkerEpisodesPage
import vn.com.vieclammienbac.app.data.WorkerPortalProfile
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.ui.components.PortalLegalLinksCard
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.VlmbThemeColorDotsRow
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.resolveVlmbPalette
import vn.com.vieclammienbac.app.ui.theme.tabularNums

@Composable
fun WorkerProfileScreen(
    actor: PortalActor,
    workerService: WorkerPortalService,
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit,
    onOpenChangePassword: () -> Unit,
    onSessionExpired: () -> Unit,
    onLogout: () -> Unit,
    onOpenComplaints: () -> Unit = {},
    onOpenReferrals: () -> Unit = {},
    onOpenSalaryAdvances: () -> Unit = {},
    onOpenEpisodes: () -> Unit = {},
    onOpenAttendance: () -> Unit = {},
    optInPromo: Boolean = true,
    optInPersonal: Boolean = true,
    onTogglePromo: (Boolean) -> Unit = {},
    onTogglePersonal: (Boolean) -> Unit = {},
    websiteUrl: String = HrpCompanyProfileData.profile.website,
    modifier: Modifier = Modifier
) {
    var profile by remember { mutableStateOf<WorkerPortalProfile?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(workerService, actor.appUserId, retryNonce) {
        loading = true
        errorMsg = null
        try {
            profile = workerService.fetchProfile()
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            errorMsg = e.message
        } catch (_: Exception) {
            errorMsg = "Không thể tải hồ sơ người lao động."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(actor.mustChangePassword) {
        if (!actor.mustChangePassword && profile?.mustChangePassword == true) {
            profile = profile?.copy(mustChangePassword = false)
        }
    }

    val activePalette = resolveVlmbPalette(selectedThemeId)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("worker_profile_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = profile?.displayName ?: actor.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                }
                VlmbStatusBadge(
                    text = "Chỉ đọc",
                    icon = Icons.Default.Lock,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextSecondary,
                    borderColor = SemanticColors.SurfaceBorder
                )
            }

            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp))
            } else if (!errorMsg.isNullOrBlank()) {
                Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SemanticColors.ErrorText)
                OutlinedButton(onClick = { retryNonce++ }, shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS)) {
                    Text("Thử lại")
                }
            }

            val p = profile
            p?.workerCode?.takeIf { it.isNotBlank() }?.let { code ->
                WorkerProfileInfoRow("Mã NLĐ", code)
            }
            (p?.loginUsername?.takeIf { it.isNotBlank() }
                ?: actor.workerAccount?.loginUsername?.takeIf { it.isNotBlank() })?.let { username ->
                WorkerProfileInfoRow("Username", username)
            }
            (p?.registrationPhone?.takeIf { it.isNotBlank() }
                ?: actor.workerAccount?.registrationPhone?.takeIf { it.isNotBlank() })?.let { regPhone ->
                WorkerProfileInfoRow("SĐT đăng ký", regPhone)
            }
            val cccdValue = p?.cccdPlain?.takeIf { it.isNotBlank() }
                ?: actor.workerAccount?.cccdDisplay?.takeIf { it.isNotBlank() }
                ?: p?.cccdMasked?.takeIf { it.isNotBlank() }
                ?: "Chưa cập nhật"
            WorkerProfileInfoRow("CCCD", cccdValue)
            WorkerProfileInfoRow(
                "Trạng thái",
                formatWorkerAccountStateVi(p?.accountState ?: actor.workerAccount?.accountState)
            )
            WorkerProfileInfoRow(
                "Hồ sơ đã xác minh",
                "${p?.verifiedEpisodeCount ?: actor.workerAccount?.verifiedEpisodeCount ?: 0} đợt làm việc"
            )
            p?.activatedAt?.let { WorkerProfileInfoRow("Kích hoạt lúc", it.take(10)) }
        }

        val showPasswordNotice = profile?.mustChangePassword ?: actor.mustChangePassword
        if (showPasswordNotice) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.InfoBg,
                border = BorderStroke(1.dp, SemanticColors.InfoBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("worker_voluntary_password_notice")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = SemanticColors.InfoText, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Bạn có thể đổi mật khẩu bất cứ lúc nào để bảo mật tài khoản.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.InfoText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusCard))
                .clickable(onClick = onOpenEpisodes)
                .testTag("worker_profile_episodes_button")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lịch sử làm việc",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Xem các đợt làm việc & trạng thái",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SemanticColors.TextMuted)
            }
        }

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusCard))
                .clickable(onClick = onOpenAttendance)
                .testTag("worker_profile_attendance_button")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chấm công",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Chấm công vào/ra ca & lịch sử ca",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SemanticColors.TextMuted)
            }
        }

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusCard))
                .clickable(onClick = onOpenSalaryAdvances)
                .testTag("worker_profile_salary_advances_button")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Lịch sử ứng lương",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Xem phiếu ứng tiền & ảnh chứng từ",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SemanticColors.TextMuted)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("worker_profile_utilities_row"),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(VlmbDesignTokens.RadiusCard))
                    .clickable(onClick = onOpenReferrals)
                    .testTag("worker_profile_referrals_button")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.GroupAdd,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Giới thiệu bạn bè",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Chia sẻ mã, gửi SĐT bạn",
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.TextSecondary
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(VlmbDesignTokens.RadiusCard))
                    .clickable(onClick = onOpenComplaints)
                    .testTag("worker_profile_complaints_button")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Feedback,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Kiến nghị - Khiếu nại",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Chấm công, lương, công việc",
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.TextSecondary
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusCard))
                .clickable(onClick = onOpenChangePassword)
                .testTag("worker_change_password_button")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.LockReset, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Đổi mật khẩu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Cập nhật mật khẩu cá nhân của NLĐ", style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SemanticColors.TextMuted)
            }
        }

        CompanyContactChannelsCard(
            websiteUrl = websiteUrl,
            sectionTestTag = "worker_profile_contact_section"
        )

        NotificationPreferencesCard(
            optInPromo = optInPromo,
            optInPersonal = optInPersonal,
            onTogglePromo = onTogglePromo,
            onTogglePersonal = onTogglePersonal
        )

        PortalLegalLinksCard(
            portalBaseUrl = websiteUrl,
            sectionTestTag = "worker_profile_legal_section"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp)
                .testTag("account_theme_section"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PublicSectionHeading(title = "Chủ đề màu sắc")
            VlmbThemeColorDotsRow(
                selectedThemeId = activePalette.id,
                onSelectTheme = onSelectTheme,
                dotSize = 30.dp,
                testTagPrefix = "account_theme_"
            )
            Text(
                text = "Đang dùng: ${activePalette.name}",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextSecondary
            )
        }

        OutlinedButton(
            onClick = onLogout,
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("worker_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = SemanticColors.ErrorText, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Đăng xuất", fontWeight = FontWeight.Bold, color = SemanticColors.ErrorText)
        }
    }
}

internal fun formatWorkerAccountStateVi(rawState: String?): String = when (rawState?.trim()?.uppercase(java.util.Locale.ROOT)) {
    null, "", "ACTIVE" -> "Đang hoạt động"
    "PENDING", "PENDING_ACTIVATION" -> "Chờ kích hoạt"
    "LOCKED", "SUSPENDED" -> "Đang tạm khóa"
    "DISABLED", "INACTIVE" -> "Ngừng hoạt động"
    else -> "Đang hoạt động"
}

internal fun formatWorkerGenderVi(rawGender: String?): String? {
    val clean = rawGender?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when (clean.uppercase(java.util.Locale.ROOT)) {
        "MALE", "M", "NAM" -> "Nam"
        "FEMALE", "F", "NU", "NỮ" -> "Nữ"
        "OTHER", "KHAC", "KHÁC" -> "Khác"
        else -> clean
    }
}

@Composable
private fun WorkerProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall.tabularNums(), fontWeight = FontWeight.SemiBold, color = SemanticColors.TextPrimary)
    }
}

@Composable
fun WorkerEpisodesScreen(
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onBackToProfile: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var loadedEpisodes by remember { mutableStateOf<List<WorkerEpisodeSummary>>(emptyList()) }
    var totalEpisodes by remember { mutableIntStateOf(0) }
    var lastLoadedPage by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var selectedEntryId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(workerService, page, retryNonce) {
        val isLoadMore = page > 1 && loadedEpisodes.isNotEmpty()
        if (isLoadMore) {
            loadingMore = true
            loadMoreError = null
        } else {
            loading = true
            errorMsg = null
            loadMoreError = null
        }
        try {
            val result = workerService.fetchEpisodes(page = page)
            totalEpisodes = result.total
            lastLoadedPage = result.page.coerceAtLeast(page)
            loadedEpisodes = if (page <= 1) {
                result.episodes
            } else {
                val existingIds = loadedEpisodes.mapTo(HashSet()) { it.entryId }
                loadedEpisodes + result.episodes.filter { it.entryId !in existingIds }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            if (isLoadMore) {
                loadMoreError = e.message
            } else {
                errorMsg = e.message
            }
        } catch (_: Exception) {
            if (isLoadMore) {
                loadMoreError = "Không thể tải thêm đợt làm việc."
            } else {
                errorMsg = "Không thể tải lịch sử làm việc."
            }
        } finally {
            loading = false
            loadingMore = false
        }
    }

    if (onBackToProfile != null) {
        BackHandler(onBack = onBackToProfile)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("worker_episodes_screen")
    ) {
        if (onBackToProfile != null) {
            Surface(color = SemanticColors.SurfaceLight, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = androidx.compose.foundation.shape.CircleShape,
                        color = SemanticColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .clickable(onClick = onBackToProfile)
                            .testTag("worker_episodes_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại hồ sơ NLĐ",
                                tint = SemanticColors.TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lịch sử làm việc",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary
                        )
                        Text(
                            text = "Theo dõi các đợt làm việc và trạng thái hồ sơ",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            }
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (onBackToProfile == null) {
                item {
                    PublicSectionHeading(title = "Lịch sử làm việc")
                }
            }
            if (loading) {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else if (!errorMsg.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.ErrorBg,
                        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(errorMsg.orEmpty(), color = SemanticColors.ErrorText)
                            OutlinedButton(
                                onClick = { retryNonce++ },
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                modifier = Modifier.testTag("worker_episodes_retry_button")
                            ) {
                                Text("Thử lại")
                            }
                        }
                    }
                }
            } else if (loadedEpisodes.isEmpty()) {
                item {
                    Text(
                        text = "Chưa có lịch sử đợt làm việc nào được liên kết.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SemanticColors.TextSecondary,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                }
            } else {
                item(key = "episodes_total_count") {
                    Text(
                        text = "Tổng cộng $totalEpisodes đợt",
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        color = SemanticColors.TextSecondary,
                        modifier = Modifier.testTag("worker_episodes_total_count")
                    )
                }
                items(loadedEpisodes, key = { it.entryId }) { ep ->
                    WorkerEpisodeRowCard(ep = ep, onClick = { selectedEntryId = ep.entryId })
                }
                if (!loadMoreError.isNullOrBlank()) {
                    item(key = "episodes_load_more_error") {
                        Surface(
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                            color = SemanticColors.ErrorBg,
                            border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = loadMoreError.orEmpty(),
                                color = SemanticColors.ErrorText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                if (loadedEpisodes.size < totalEpisodes) {
                    item(key = "episodes_load_more") {
                        OutlinedButton(
                            onClick = {
                                if (!loadingMore) {
                                    if (!loadMoreError.isNullOrBlank()) {
                                        retryNonce++
                                    } else {
                                        page = lastLoadedPage + 1
                                    }
                                }
                            },
                            enabled = !loadingMore,
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("worker_episodes_load_more")
                        ) {
                            Text(if (loadingMore) "Đang tải thêm..." else "Tải thêm đợt làm việc")
                        }
                    }
                }
            }
        }
    }

    selectedEntryId?.let { entryId ->
        WorkerEpisodeDetailDialog(
            entryId = entryId,
            workerService = workerService,
            onSessionExpired = onSessionExpired,
            onDismiss = { selectedEntryId = null }
        )
    }
}

private fun formatWorkerEmploymentStatusVi(status: String): String =
    when (status.trim().uppercase(java.util.Locale.ROOT)) {
        "ON" -> "Đang làm"
        "OFF" -> "Đã nghỉ"
        "UNCONFIRMED" -> "Chưa xác nhận"
        else -> status.trim().ifEmpty { "Chưa xác nhận" }
    }

@Composable
private fun WorkerEpisodeRowCard(
    ep: WorkerEpisodeSummary,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("worker_episode_${ep.entryId}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = ep.projectName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            VlmbStatusBadge(
                text = formatWorkerEmploymentStatusVi(ep.employmentStatus),
                containerColor = if (ep.employmentStatus == "ON") SemanticColors.SuccessBg else SemanticColors.SurfaceSubtle,
                contentColor = if (ep.employmentStatus == "ON") SemanticColors.SuccessText else SemanticColors.TextSecondary
            )
        }
        Text(
            text = "Mã NV: ${ep.employeeCode} · ${ep.laborTypeDisplay}",
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            color = SemanticColors.TextSecondary
        )
        Text(
            text = "Ngày vào làm: ${VlmbAttendanceDateUtils.formatIsoDateVi(ep.firstWorkDate.take(10))}",
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            color = SemanticColors.TextMuted
        )
        if (ep.employmentStatus == "OFF" && !ep.leaveDate.isNullOrBlank()) {
            Text(
                text = "Ngày nghỉ việc: ${VlmbAttendanceDateUtils.formatIsoDateVi(ep.leaveDate.take(10))}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = SemanticColors.TextMuted
            )
        }
    }
}

@Composable
private fun WorkerEpisodeDetailDialog(
    entryId: String,
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onDismiss: () -> Unit
) {
    var detail by remember(entryId) { mutableStateOf<WorkerEpisodeDetail?>(null) }
    var loading by remember(entryId) { mutableStateOf(true) }
    var errorMsg by remember(entryId) { mutableStateOf<String?>(null) }
    var retryNonce by remember(entryId) { mutableIntStateOf(0) }

    LaunchedEffect(entryId, retryNonce) {
        loading = true
        errorMsg = null
        try {
            detail = workerService.fetchEpisodeDetail(entryId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            errorMsg = e.message
        } catch (_: Exception) {
            errorMsg = "Không thể tải chi tiết đợt làm việc."
        } finally {
            loading = false
        }
    }

    VlmbSafeDialogShell(
        title = detail?.projectName ?: "Chi tiết đợt làm việc",
        subtitle = detail?.employeeCode,
        onDismiss = onDismiss,
        dialogTestTag = "worker_episode_detail_dialog",
        footer = {
            OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f).height(44.dp)) {
                Text("Đóng")
            }
        }
    ) {
        if (loading) {
            CircularProgressIndicator()
        } else if (!errorMsg.isNullOrBlank()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(errorMsg.orEmpty(), color = SemanticColors.ErrorText)
                OutlinedButton(
                    onClick = { retryNonce++ },
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    modifier = Modifier.testTag("worker_episode_detail_retry_button")
                ) {
                    Text("Thử lại")
                }
            }
        } else {
            detail?.let { ep ->
                WorkerProfileInfoRow("Họ tên", ep.displayName)
                WorkerProfileInfoRow("CCCD", ep.cccdMasked)
                WorkerProfileInfoRow(
                    "Ngày sinh",
                    ep.dateOfBirth?.takeIf { it.isNotBlank() }?.let {
                        VlmbAttendanceDateUtils.formatIsoDateVi(it.take(10))
                    } ?: "Chưa cập nhật"
                )
                formatWorkerGenderVi(ep.gender)?.let { WorkerProfileInfoRow("Giới tính", it) }
                WorkerProfileInfoRow(
                    "Ngày vào làm",
                    VlmbAttendanceDateUtils.formatIsoDateVi(ep.firstWorkDate.take(10))
                )
                ep.leaveDate?.takeIf { it.isNotBlank() }?.let {
                    WorkerProfileInfoRow(
                        "Ngày nghỉ việc",
                        VlmbAttendanceDateUtils.formatIsoDateVi(it.take(10))
                    )
                }
                WorkerProfileInfoRow("Loại hình", ep.laborTypeDisplay)
                ep.recruiterName?.takeIf { it.isNotBlank() }?.let { WorkerProfileInfoRow("Nhân sự phụ trách", it) }
                ep.phoneMasked?.takeIf { it.isNotBlank() }?.let { WorkerProfileInfoRow("Số điện thoại", it) }
                ep.addressMasked?.takeIf { it.isNotBlank() }?.let { WorkerProfileInfoRow("Địa chỉ", it) }
                HorizontalDivider(color = SemanticColors.SurfaceBorder)
                Text("Lịch sử trạng thái", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                ep.employmentStatusHistory.forEach { ev ->
                    val statusVi = formatWorkerEmploymentStatusVi(ev.status)
                    val rawDate = ev.effectiveDate?.takeIf { it.isNotBlank() } ?: ev.appliedAt.take(10)
                    val dateVi = if (rawDate.isNotBlank()) {
                        VlmbAttendanceDateUtils.formatIsoDateVi(rawDate.take(10))
                    } else {
                        "Chưa cập nhật"
                    }
                    Text(
                        text = "• $statusVi ($dateVi)",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = SemanticColors.TextSecondary
                    )
                }
            }
        }
    }
}

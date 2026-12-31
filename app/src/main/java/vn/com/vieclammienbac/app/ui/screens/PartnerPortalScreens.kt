package vn.com.vieclammienbac.app.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.data.HrpCompanyProfileData
import vn.com.vieclammienbac.app.data.PartnerFinanceBalanceFilter
import vn.com.vieclammienbac.app.data.PartnerFinanceFormatters
import vn.com.vieclammienbac.app.data.PartnerFinanceMonthlyLegacyRow
import vn.com.vieclammienbac.app.data.PartnerFinanceMonthlyReport
import vn.com.vieclammienbac.app.data.PartnerFinanceMonthlyRow
import vn.com.vieclammienbac.app.data.PartnerFinanceOverview
import vn.com.vieclammienbac.app.data.PartnerFinanceOverviewHelper
import vn.com.vieclammienbac.app.data.PartnerFinancePartnerSummary
import vn.com.vieclammienbac.app.data.PartnerFinanceSafePeriod
import vn.com.vieclammienbac.app.data.PartnerFinanceSubLedger
import vn.com.vieclammienbac.app.data.PartnerFinanceSummary
import vn.com.vieclammienbac.app.data.PartnerFinanceTransactionItem
import vn.com.vieclammienbac.app.data.PartnerFinanceTransactionsPage
import vn.com.vieclammienbac.app.data.PartnerPortalService
import vn.com.vieclammienbac.app.data.PartnerProfile
import vn.com.vieclammienbac.app.data.PartnerRecruitmentSummary
import vn.com.vieclammienbac.app.data.PartnerWorkersPage
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PublicJobsContract
import vn.com.vieclammienbac.app.ui.components.PortalLegalLinksCard
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.VlmbThemeColorDotsRow
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.resolveVlmbPalette
import vn.com.vieclammienbac.app.ui.theme.tabularNums
import java.util.Locale

@Composable
fun PartnerProfileScreen(
    actor: PortalActor,
    partnerService: PartnerPortalService,
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit,
    onProfileUpdated: (String) -> Unit = {},
    onOpenChangePassword: () -> Unit,
    onSessionExpired: () -> Unit,
    onLogout: () -> Unit,
    optInPromo: Boolean = true,
    optInPersonal: Boolean = true,
    onTogglePromo: (Boolean) -> Unit = {},
    onTogglePersonal: (Boolean) -> Unit = {},
    portalBaseUrl: String = HrpCompanyProfileData.profile.website,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var profile by remember { mutableStateOf<PartnerProfile?>(null) }
    var displayNameInput by remember { mutableStateOf(actor.displayName) }
    var addressInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    var idempotencyKey by remember { mutableStateOf(PublicJobsContract.newIdempotencyKey()) }

    LaunchedEffect(partnerService, actor.appUserId, retryNonce) {
        loading = true
        errorMsg = null
        try {
            val loaded = partnerService.fetchProfile()
            profile = loaded
            displayNameInput = loaded.displayName
            addressInput = loaded.address
            phoneInput = loaded.phone
            idempotencyKey = PublicJobsContract.newIdempotencyKey()
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            errorMsg = e.message
        } catch (_: Exception) {
            errorMsg = "Không thể tải hồ sơ đối tác."
        } finally {
            loading = false
        }
    }

    val activePalette = resolveVlmbPalette(selectedThemeId)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("partner_profile_screen"),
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text("Hồ sơ của tôi", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                VlmbStatusBadge(
                    text = "${actor.role?.badgeLabel ?: "Đối tác"} · ${actor.partnerAccount?.partnerCode.orEmpty()}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp))
            } else {
                OutlinedTextField(
                    value = displayNameInput,
                    onValueChange = { displayNameInput = it; errorMsg = null; successMsg = null },
                    label = { Text("Tên hiển thị") },
                    singleLine = true,
                    enabled = !saving,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_profile_display_name")
                )
                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = { phoneInput = it; errorMsg = null; successMsg = null },
                    label = { Text("Số điện thoại") },
                    singleLine = true,
                    enabled = !saving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_profile_phone")
                )
                OutlinedTextField(
                    value = addressInput,
                    onValueChange = { addressInput = it; errorMsg = null; successMsg = null },
                    label = { Text("Địa chỉ") },
                    enabled = !saving,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_profile_address")
                )

                if (!errorMsg.isNullOrBlank()) {
                    PartnerErrorRetryBanner(
                        message = errorMsg.orEmpty(),
                        onRetry = { retryNonce++ },
                        retryTestTag = "partner_profile_retry_button"
                    )
                }
                if (!successMsg.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.SuccessBg,
                        border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                        modifier = Modifier.fillMaxWidth().testTag("partner_profile_save_success")
                    ) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SemanticColors.SuccessText, modifier = Modifier.size(18.dp))
                            Text(successMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SemanticColors.SuccessText)
                        }
                    }
                }

                Button(
                    onClick = {
                        val currentVersion = profile?.version ?: return@Button
                        if (saving) return@Button
                        saving = true
                        errorMsg = null
                        successMsg = null
                        scope.launch {
                            try {
                                val updated = partnerService.updateProfile(
                                    displayName = displayNameInput,
                                    address = addressInput,
                                    phone = phoneInput,
                                    expectedVersion = currentVersion,
                                    idempotencyKey = idempotencyKey
                                )
                                profile = updated
                                displayNameInput = updated.displayName
                                addressInput = updated.address
                                phoneInput = updated.phone
                                idempotencyKey = PublicJobsContract.newIdempotencyKey()
                                successMsg = "Đã cập nhật hồ sơ."
                                onProfileUpdated(updated.displayName)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: PortalApiException) {
                                if (e.isSessionExpired) {
                                    onSessionExpired()
                                    return@launch
                                }
                                errorMsg = e.message
                            } catch (_: Exception) {
                                errorMsg = "Không thể lưu hồ sơ. Vui lòng thử lại."
                            } finally {
                                saving = false
                            }
                        }
                    },
                    enabled = !saving && profile != null && displayNameInput.isNotBlank(),
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("partner_profile_save_button")
                ) {
                    Text(if (saving) "Đang lưu…" else "Lưu thay đổi", fontWeight = FontWeight.Bold)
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
                .testTag("partner_change_password_button")
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.LockReset, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column(modifier = Modifier.weight(1f)) {
                    Text("Đổi mật khẩu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Cập nhật mật khẩu tài khoản đối tác", style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = SemanticColors.TextMuted)
            }
        }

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
            Text("Đang dùng: ${activePalette.name}", style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
        }

        NotificationPreferencesCard(
            optInPromo = optInPromo,
            optInPersonal = optInPersonal,
            onTogglePromo = onTogglePromo,
            onTogglePersonal = onTogglePersonal
        )

        PortalLegalLinksCard(
            portalBaseUrl = portalBaseUrl,
            sectionTestTag = "partner_profile_legal_section"
        )

        OutlinedButton(
            onClick = onLogout,
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("partner_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = SemanticColors.ErrorText, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Đăng xuất", fontWeight = FontWeight.Bold, color = SemanticColors.ErrorText)
        }
    }
}

@Composable
fun PartnerRecruitmentScreen(
    partnerService: PartnerPortalService,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    var summary by remember { mutableStateOf<PartnerRecruitmentSummary?>(null) }
    var groupBy by rememberSaveable { mutableStateOf("month") }
    var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }

    LaunchedEffect(partnerService, groupBy, selectedProjectId, retryNonce) {
        loading = true
        errorMsg = null
        try {
            summary = partnerService.fetchRecruitmentSummary(
                projectId = selectedProjectId,
                groupBy = groupBy
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            errorMsg = e.message
        } catch (_: Exception) {
            errorMsg = "Không thể tải số liệu tuyển dụng Vendor."
        } finally {
            loading = false
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("partner_recruitment_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vlmbCardSurface()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PublicSectionHeading(title = "Tuyển dụng của tôi")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = groupBy == "month",
                        onClick = { groupBy = "month" },
                        label = { Text("Theo tháng") },
                        modifier = Modifier.testTag("partner_recruitment_group_month")
                    )
                    FilterChip(
                        selected = groupBy == "day",
                        onClick = { groupBy = "day" },
                        label = { Text("Theo ngày") },
                        modifier = Modifier.testTag("partner_recruitment_group_day")
                    )
                }
                val projects = summary?.availableProjects.orEmpty()
                if (projects.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedProjectId == null,
                            onClick = { selectedProjectId = null },
                            label = { Text("Tất cả dự án") }
                        )
                        projects.forEach { proj ->
                            FilterChip(
                                selected = selectedProjectId == proj.projectId,
                                onClick = { selectedProjectId = proj.projectId },
                                label = { Text("${proj.projectName} (${proj.workerCount})") }
                            )
                        }
                    }
                }
            }
        }

        if (loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    if (!Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
                        CircularProgressIndicator()
                    } else {
                        Text(
                            text = "Đang tải...",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            }
        } else if (!errorMsg.isNullOrBlank()) {
            item {
                PartnerErrorRetryBanner(
                    message = errorMsg.orEmpty(),
                    onRetry = { retryNonce++ },
                    retryTestTag = "partner_recruitment_retry_button"
                )
            }
        } else {
            val data = summary
            if (data != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PartnerKpiCard("Tổng NLĐ", data.totalWorkers.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                        PartnerKpiCard("Đang làm", data.onCount.toString(), SemanticColors.SuccessText, Modifier.weight(1f))
                        PartnerKpiCard("Đã nghỉ", data.offCount.toString(), SemanticColors.TextSecondary, Modifier.weight(1f))
                    }
                }
                if (data.byProject.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PublicSectionHeading(title = "Theo dự án")
                            data.byProject.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().vlmbMutedTile().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(row.projectName, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                    Text("${row.onCount}/${row.totalWorkers} ON", style = MaterialTheme.typography.bodySmall.tabularNums(), color = SemanticColors.SuccessText)
                                }
                            }
                        }
                    }
                }
                if (data.byPeriod.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PublicSectionHeading(title = "Theo kỳ (${data.groupBy})")
                            data.byPeriod.forEach { row ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().vlmbMutedTile().padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(row.periodKey, fontWeight = FontWeight.SemiBold)
                                    Text("${row.totalWorkers} NLĐ (ON ${row.onCount})", style = MaterialTheme.typography.bodySmall.tabularNums())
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
private fun PartnerKpiCard(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .vlmbCardSurface()
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(value, style = MaterialTheme.typography.titleLarge.tabularNums(), fontWeight = FontWeight.ExtraBold, color = valueColor)
        Text(label, style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal fun computePartnerTotalPages(total: Int, pageSize: Int): Int {
    val safePageSize = pageSize.coerceAtLeast(1)
    return if (total <= 0) 0 else (total + safePageSize - 1) / safePageSize
}

@Composable
fun PartnerWorkersScreen(
    partnerService: PartnerPortalService,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchInput by rememberSaveable { mutableStateOf("") }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedProjectId by rememberSaveable { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(1) }
    var workersPage by remember { mutableStateOf<PartnerWorkersPage?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()

    LaunchedEffect(page) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.animateScrollToItem(0)
        }
    }

    LaunchedEffect(partnerService, searchQuery, selectedProjectId, page, retryNonce) {
        loading = true
        errorMsg = null
        var clampingPage = false
        try {
            val loaded = partnerService.fetchWorkers(
                page = page,
                pageSize = 20,
                search = searchQuery.ifBlank { null },
                projectId = selectedProjectId
            )
            val loadedTotalPages = computePartnerTotalPages(loaded.total, loaded.pageSize)
            if (loadedTotalPages > 0 && page > loadedTotalPages) {
                clampingPage = true
                page = loadedTotalPages
                return@LaunchedEffect
            }
            workersPage = loaded
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            errorMsg = e.message
        } catch (_: Exception) {
            errorMsg = "Không thể tải danh sách NLĐ."
        } finally {
            if (!clampingPage) {
                loading = false
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("partner_workers_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PublicSectionHeading(title = "Danh sách NLĐ")
                    workersPage?.let {
                        VlmbStatusBadge(
                            text = "${it.total} NLĐ",
                            containerColor = SemanticColors.InfoBg,
                            contentColor = SemanticColors.InfoText
                        )
                    }
                }
                OutlinedTextField(
                    value = searchInput,
                    onValueChange = { searchInput = it },
                    placeholder = { Text("Tìm theo tên hoặc mã NV…") },
                    trailingIcon = {
                        IconButton(onClick = { searchQuery = searchInput; page = 1 }) {
                            Icon(Icons.Default.Search, contentDescription = "Tìm")
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { searchQuery = searchInput; page = 1 }),
                    modifier = Modifier.fillMaxWidth().testTag("partner_workers_search_input")
                )
            }
        }

        if (loading) {
            item {
                Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    if (!Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
                        CircularProgressIndicator()
                    } else {
                        Text(
                            text = "Đang tải...",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            }
        } else if (!errorMsg.isNullOrBlank()) {
            item {
                PartnerErrorRetryBanner(
                    message = errorMsg.orEmpty(),
                    onRetry = { retryNonce++ },
                    retryTestTag = "partner_workers_retry_button"
                )
            }
        } else {
            val wp = workersPage
            val itemsList = wp?.items.orEmpty()
            val total = wp?.total ?: itemsList.size
            val pageSize = (wp?.pageSize ?: 20).coerceAtLeast(1)
            val totalPages = computePartnerTotalPages(total, pageSize)
            val currentPage = (wp?.page ?: page).coerceIn(1, totalPages.coerceAtLeast(1))

            if (itemsList.isEmpty()) {
                val hasActiveSearch = searchQuery.isNotBlank() || !selectedProjectId.isNullOrBlank()
                item(key = "partner_workers_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .vlmbCardSurface()
                            .padding(20.dp)
                            .testTag("partner_workers_empty"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (hasActiveSearch) "Không tìm thấy NLĐ phù hợp" else "Chưa có người lao động",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary
                        )
                        Text(
                            text = if (hasActiveSearch) {
                                "Không có NLĐ nào khớp với từ khóa hoặc bộ lọc đã chọn."
                            } else {
                                "Hiện chưa có người lao động nào trong danh sách."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            } else {
                val start = (currentPage - 1) * pageSize + 1
                val end = (start + itemsList.size - 1).coerceAtMost(total.coerceAtLeast(start))
                item(key = "partner_workers_count") {
                    Text(
                        text = "Hiển thị $start–$end / $total NLĐ",
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        color = SemanticColors.TextSecondary,
                        modifier = Modifier.testTag("partner_workers_count_summary")
                    )
                }
                items(itemsList, key = { it.entryId }) { w ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .vlmbCardSurface()
                            .padding(12.dp)
                            .testTag("partner_worker_${w.entryId}"),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = w.fullName?.takeIf { it.isNotBlank() } ?: w.employeeCode,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            VlmbStatusBadge(
                                text = w.employmentStatus,
                                containerColor = if (w.employmentStatus == "ON") SemanticColors.SuccessBg else SemanticColors.SurfaceSubtle,
                                contentColor = if (w.employmentStatus == "ON") SemanticColors.SuccessText else SemanticColors.TextSecondary
                            )
                        }
                        Text("${w.projectName} · Mã: ${w.employeeCode}", style = MaterialTheme.typography.bodySmall.tabularNums(), color = SemanticColors.TextSecondary)
                        Text("Vào làm: ${w.firstWorkDate}", style = MaterialTheme.typography.labelSmall.tabularNums(), color = SemanticColors.TextMuted)
                    }
                }
            }

            if (totalPages > 1) {
                item(key = "partner_workers_pagination") {
                    PublicJobsPaginationBar(
                        page = currentPage,
                        totalPages = totalPages,
                        enabled = !loading,
                        onPrevPage = {
                            if (!loading && currentPage > 1) {
                                page = (currentPage - 1).coerceAtMost(totalPages)
                            }
                        },
                        onNextPage = {
                            if (!loading && currentPage < totalPages) {
                                page = currentPage + 1
                            }
                        },
                        prevTestTag = "partner_workers_prev_page",
                        indicatorTestTag = "partner_workers_page_indicator",
                        nextTestTag = "partner_workers_next_page"
                    )
                }
            }
        }
    }
}

private data class DueStatusFilterOption(
    val value: String,
    val label: String
)

private val DUE_STATUS_FILTER_OPTIONS = listOf(
    DueStatusFilterOption("ALL", "Tất cả"),
    DueStatusFilterOption("OVERDUE", "Quá hạn"),
    DueStatusFilterOption("DUE_TODAY", "Đến hạn hôm nay"),
    DueStatusFilterOption("UPCOMING", "Sắp đến hạn"),
    DueStatusFilterOption("PAID", "Đã thanh toán"),
    DueStatusFilterOption("NO_DUE_DATE", "Không có hạn")
)

@Composable
fun PartnerFinanceScreen(
    partnerService: PartnerPortalService,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var overviewPeriodMode by rememberSaveable { mutableStateOf("current") }
    var overviewPeriodId by rememberSaveable { mutableStateOf<String?>(null) }
    var overviewBalanceFilterName by rememberSaveable { mutableStateOf(PartnerFinanceBalanceFilter.ALL.name) }
    var selectedMonth by rememberSaveable { mutableStateOf(PartnerFinanceFormatters.currentYearMonthVn()) }
    var selectedReportPeriodId by rememberSaveable { mutableStateOf<String?>(null) }

    var overview by remember { mutableStateOf<PartnerFinanceOverview?>(null) }
    var availablePeriods by remember { mutableStateOf<List<PartnerFinanceSafePeriod>>(emptyList()) }

    var transactions by remember { mutableStateOf<PartnerFinanceTransactionsPage?>(null) }
    var loadedTxItems by remember { mutableStateOf<List<PartnerFinanceTransactionItem>>(emptyList()) }
    var txPage by remember { mutableIntStateOf(1) }
    var txLastLoadedPage by remember { mutableIntStateOf(0) }
    var txTotalPages by remember { mutableIntStateOf(1) }
    var txTotalCount by remember { mutableIntStateOf(0) }
    var txPeriodId by rememberSaveable { mutableStateOf<String?>(null) }
    var txDueStatus by rememberSaveable { mutableStateOf("ALL") }
    var txFilterNonce by remember { mutableIntStateOf(0) }
    var loadingMore by remember { mutableStateOf(false) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }

    var monthly by remember { mutableStateOf<PartnerFinanceMonthlyReport?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var retryNonce by remember { mutableIntStateOf(0) }

    fun applyTxFilters(nextPeriodId: String? = txPeriodId, nextDueStatus: String = txDueStatus) {
        if (nextPeriodId == txPeriodId && nextDueStatus == txDueStatus) return
        txPeriodId = nextPeriodId
        txDueStatus = nextDueStatus
        loadedTxItems = emptyList()
        transactions = null
        txPage = 1
        txLastLoadedPage = 0
        txTotalPages = 1
        txTotalCount = 0
        loadMoreError = null
        txFilterNonce++
    }

    LaunchedEffect(
        partnerService,
        selectedTab,
        overviewPeriodMode,
        overviewPeriodId,
        selectedMonth,
        selectedReportPeriodId,
        txPeriodId,
        txDueStatus,
        txPage,
        txFilterNonce,
        retryNonce
    ) {
        val isTxLoadMore = selectedTab == 1 && txPage > 1 && loadedTxItems.isNotEmpty()
        if (isTxLoadMore) {
            loadingMore = true
            loadMoreError = null
        } else {
            loading = true
            errorMsg = null
            loadMoreError = null
        }
        try {
            when (selectedTab) {
                0 -> {
                    val loaded = if (overviewPeriodId != null) {
                        partnerService.fetchFinanceOverview(periodId = overviewPeriodId)
                    } else {
                        partnerService.fetchFinanceOverview(periodMode = overviewPeriodMode)
                    }
                    overview = loaded
                    availablePeriods = loaded.periods.ifEmpty {
                        if (overviewPeriodId != null) availablePeriods else emptyList()
                    }
                }
                1 -> {
                    val pageResult = partnerService.fetchFinanceTransactions(
                        page = txPage,
                        periodId = txPeriodId,
                        dueStatus = txDueStatus.takeIf { it != "ALL" }
                    )
                    transactions = pageResult
                    txLastLoadedPage = pageResult.page.coerceAtLeast(txPage)
                    txTotalPages = pageResult.totalPages.coerceAtLeast(1)
                    txTotalCount = pageResult.totalCount
                    loadedTxItems = if (txPage <= 1) {
                        pageResult.items
                    } else {
                        val existingKeys = loadedTxItems.mapTo(HashSet()) { "${it.sourceKind}:${it.transactionId}" }
                        val appended = pageResult.items.filter { "${it.sourceKind}:${it.transactionId}" !in existingKeys }
                        loadedTxItems + appended
                    }
                }
                else -> {
                    val activePeriodId = selectedReportPeriodId?.takeIf { id ->
                        availablePeriods.isEmpty() || availablePeriods.any { it.periodId == id }
                    }
                    monthly = partnerService.fetchFinanceMonthlyReport(
                        month = if (activePeriodId == null) selectedMonth else null,
                        periodId = activePeriodId
                    )
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            if (isTxLoadMore) {
                loadMoreError = e.message
            } else {
                errorMsg = e.message
            }
        } catch (_: Exception) {
            if (isTxLoadMore) {
                loadMoreError = "Không thể tải thêm giao dịch."
            } else {
                errorMsg = "Không thể tải Sổ công nợ."
            }
        } finally {
            loading = false
            loadingMore = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("partner_finance_screen")
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Tổng quan") },
                modifier = Modifier.testTag("partner_finance_tab_overview")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Giao dịch") },
                modifier = Modifier.testTag("partner_finance_tab_transactions")
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(if (availablePeriods.isNotEmpty()) "Theo kỳ" else "Theo tháng") },
                modifier = Modifier.testTag("partner_finance_tab_report")
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val activeBalanceFilter = PartnerFinanceBalanceFilter.entries
                .firstOrNull { it.name == overviewBalanceFilterName }
                ?: PartnerFinanceBalanceFilter.ALL

            if (selectedTab == 0 && (availablePeriods.isNotEmpty() || overview?.periodWindow != null || overview?.subLedgers?.isNotEmpty() == true)) {
                item(key = "overview_filters") {
                    PartnerFinanceOverviewFilterCard(
                        availablePeriods = availablePeriods,
                        showPeriodChips = availablePeriods.isNotEmpty() || overview?.periodWindow != null,
                        selectedPeriodMode = overviewPeriodMode,
                        selectedPeriodId = overviewPeriodId,
                        showBalanceChips = overview?.subLedgers?.isNotEmpty() == true,
                        selectedBalanceFilter = activeBalanceFilter,
                        onSelectCurrentPeriod = {
                            overviewPeriodId = null
                            overviewPeriodMode = "current"
                        },
                        onSelectAllPeriods = {
                            overviewPeriodId = null
                            overviewPeriodMode = "all"
                        },
                        onSelectPeriodId = { periodId ->
                            overviewPeriodId = periodId
                        },
                        onSelectBalanceFilter = { filter ->
                            overviewBalanceFilterName = filter.name
                        }
                    )
                }
            } else if (selectedTab == 1) {
                item(key = "tx_filters") {
                    PartnerFinanceTransactionsFilterCard(
                        availablePeriods = availablePeriods,
                        selectedPeriodId = txPeriodId,
                        selectedDueStatus = txDueStatus,
                        onSelectPeriod = { periodId -> applyTxFilters(nextPeriodId = periodId) },
                        onSelectDueStatus = { dueStatus -> applyTxFilters(nextDueStatus = dueStatus) }
                    )
                }
            } else if (selectedTab == 2) {
                item(key = "report_period_selector") {
                    PartnerFinanceReportSelectorCard(
                        availablePeriods = availablePeriods,
                        selectedPeriodId = selectedReportPeriodId,
                        selectedMonth = selectedMonth,
                        onSelectPeriod = { selectedReportPeriodId = it },
                        onSelectMonth = { selectedMonth = it }
                    )
                }
            }

            if (loading) {
                item {
                    FinanceLoadingBox()
                }
            } else if (!errorMsg.isNullOrBlank()) {
                item {
                    PartnerErrorRetryBanner(
                        message = errorMsg.orEmpty(),
                        onRetry = { retryNonce++ },
                        modifier = Modifier.testTag("partner_finance_error_box"),
                        retryTestTag = "partner_finance_retry_button"
                    )
                }
            } else when (selectedTab) {
                0 -> {
                    val ov = overview
                    if (ov != null) {
                        val isAllTime = ov.periodWindow?.mode?.equals("all", ignoreCase = true)
                            ?: (overviewPeriodId == null && overviewPeriodMode == "all")
                        val isBalanceFiltered = activeBalanceFilter != PartnerFinanceBalanceFilter.ALL
                        val visibleSubLedgers = PartnerFinanceOverviewHelper.filterAndSortSubLedgers(
                            subLedgers = ov.subLedgers,
                            filter = activeBalanceFilter
                        )
                        val displaySummary = PartnerFinanceOverviewHelper.resolveSummary(
                            baseSummary = ov.summary,
                            filteredSubLedgers = visibleSubLedgers,
                            isFiltered = isBalanceFiltered
                        )
                        item(key = "overview_summary") {
                            PartnerFinanceOverviewSummaryCard(
                                ov = ov,
                                displaySummary = displaySummary,
                                isAllTime = isAllTime,
                                onViewOverdue = {
                                    txPeriodId = null
                                    txDueStatus = "OVERDUE"
                                    loadedTxItems = emptyList()
                                    transactions = null
                                    txPage = 1
                                    txLastLoadedPage = 0
                                    txTotalPages = 1
                                    txTotalCount = 0
                                    loadMoreError = null
                                    txFilterNonce++
                                    selectedTab = 1
                                }
                            )
                        }
                        if (!ov.summary.hasAnyLedger && ov.subLedgers.isEmpty()) {
                            item(key = "overview_empty_ledger") {
                                PartnerFinanceOverviewEmptyCard()
                            }
                        } else {
                            if (isBalanceFiltered && ov.subLedgers.isNotEmpty()) {
                                item(key = "overview_count_summary") {
                                    Text(
                                        text = "Hiển thị ${visibleSubLedgers.size} / ${ov.subLedgers.size} sổ",
                                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                                        color = SemanticColors.TextSecondary,
                                        modifier = Modifier.testTag("partner_finance_overview_count_summary")
                                    )
                                }
                            }
                            if (isBalanceFiltered && ov.subLedgers.isNotEmpty() && visibleSubLedgers.isEmpty()) {
                                item(key = "overview_filtered_empty") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .vlmbCardSurface()
                                            .padding(20.dp)
                                            .testTag("partner_finance_overview_filtered_empty"),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Không có sổ công nợ phù hợp",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.TextPrimary
                                        )
                                        Text(
                                            text = "Không có sổ nào khớp với bộ lọc trạng thái đã chọn.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.TextSecondary
                                        )
                                    }
                                }
                            } else {
                                items(visibleSubLedgers, key = { it.bookKey }) { ledger ->
                                    PartnerFinanceSubLedgerCard(ledger = ledger, isAllTime = isAllTime)
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (transactions != null && loadedTxItems.isEmpty()) {
                        item(key = "tx_empty") {
                            PartnerFinanceTxEmptyCard(
                                hasActiveFilter = txPeriodId != null || txDueStatus != "ALL"
                            )
                        }
                    } else if (loadedTxItems.isNotEmpty()) {
                        item(key = "tx_count_summary") {
                            Text(
                                text = "Đang hiển thị ${loadedTxItems.size} / $txTotalCount giao dịch",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                color = SemanticColors.TextSecondary,
                                modifier = Modifier.testTag("partner_finance_tx_count_summary")
                            )
                        }
                        items(loadedTxItems, key = { "${it.sourceKind}:${it.transactionId}" }) { item ->
                            PartnerFinanceTransactionCard(item = item)
                        }
                        if (!loadMoreError.isNullOrBlank()) {
                            item(key = "tx_load_more_error") {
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
                        if (txLastLoadedPage < txTotalPages) {
                            item(key = "tx_load_more") {
                                OutlinedButton(
                                    onClick = {
                                        if (!loadingMore) {
                                            if (!loadMoreError.isNullOrBlank()) {
                                                txFilterNonce++
                                            } else {
                                                txPage = txLastLoadedPage + 1
                                            }
                                        }
                                    },
                                    enabled = !loadingMore,
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("partner_finance_tx_load_more")
                                ) {
                                    if (loadingMore && !Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Text(if (loadingMore) "Đang tải thêm..." else "Tải thêm giao dịch")
                                }
                            }
                        }
                    }
                }
                else -> {
                    monthly?.let { rep ->
                        item(key = "report_summary") {
                            PartnerFinanceMonthlySummaryCard(rep = rep)
                        }
                        if (rep.rows.isEmpty() && rep.legacyRows.isEmpty()) {
                            item(key = "report_empty") {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .vlmbCardSurface()
                                        .padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Chưa có dữ liệu sổ dự án trong kỳ",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticColors.TextPrimary
                                    )
                                    Text(
                                        text = "Chưa phát sinh số liệu cho kỳ đã chọn.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.TextSecondary
                                    )
                                }
                            }
                        } else {
                            if (rep.rows.isNotEmpty()) {
                                items(rep.rows, key = { it.bookKey }) { row ->
                                    PartnerFinanceMonthlyRowCard(row = row)
                                }
                            }
                            if (rep.legacyRows.isNotEmpty()) {
                                item(key = "report_legacy_header") {
                                    Text(
                                        text = "Sổ cũ chưa phân bổ dự án",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticColors.TextPrimary,
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .testTag("partner_finance_monthly_legacy_header")
                                    )
                                }
                                itemsIndexed(rep.legacyRows, key = { idx, _ -> "legacy_$idx" }) { idx, legacy ->
                                    PartnerFinanceMonthlyLegacyRowCard(row = legacy, index = idx)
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
private fun FinanceLoadingBox() {
    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
        if (!Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            CircularProgressIndicator()
        } else {
            Text(
                text = "Đang tải...",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextSecondary
            )
        }
    }
}

@Composable
private fun PartnerFinanceOverviewFilterCard(
    availablePeriods: List<PartnerFinanceSafePeriod>,
    showPeriodChips: Boolean,
    selectedPeriodMode: String,
    selectedPeriodId: String?,
    showBalanceChips: Boolean,
    selectedBalanceFilter: PartnerFinanceBalanceFilter,
    onSelectCurrentPeriod: () -> Unit,
    onSelectAllPeriods: () -> Unit,
    onSelectPeriodId: (String) -> Unit,
    onSelectBalanceFilter: (PartnerFinanceBalanceFilter) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showPeriodChips) {
            Text(
                text = "Kỳ công nợ",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedPeriodId == null && selectedPeriodMode == "current",
                    onClick = onSelectCurrentPeriod,
                    label = { Text("Kỳ hiện tại") },
                    modifier = Modifier.testTag("partner_finance_overview_period_chip_CURRENT")
                )
                FilterChip(
                    selected = selectedPeriodId == null && selectedPeriodMode == "all",
                    onClick = onSelectAllPeriods,
                    label = { Text("Tất cả kỳ") },
                    modifier = Modifier.testTag("partner_finance_overview_period_chip_ALL")
                )
                availablePeriods.forEach { period ->
                    FilterChip(
                        selected = selectedPeriodId == period.periodId,
                        onClick = { onSelectPeriodId(period.periodId) },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("partner_finance_overview_period_chip_${period.periodId}")
                    )
                }
            }
        }
        if (showBalanceChips) {
            Text(
                text = "Trạng thái số dư",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PartnerFinanceBalanceFilter.entries.forEach { option ->
                    FilterChip(
                        selected = selectedBalanceFilter == option,
                        onClick = { onSelectBalanceFilter(option) },
                        label = { Text(option.label) },
                        modifier = Modifier.testTag("partner_finance_overview_balance_chip_${option.name}")
                    )
                }
            }
        }
    }
}

@Composable
private fun PartnerFinanceOverviewSummaryCard(
    ov: PartnerFinanceOverview,
    displaySummary: PartnerFinanceSummary,
    isAllTime: Boolean,
    onViewOverdue: () -> Unit
) {
    val hasOverdue = PartnerFinanceFormatters.isPositiveMinor(displaySummary.overduePayableMinor) || displaySummary.overdueEntryCount > 0
    val hasPeriodTotals = displaySummary.totalOpeningBalanceMinor != null ||
        displaySummary.totalPeriodPayableMinor != null ||
        displaySummary.totalPeriodPaidMinor != null
    Column(
        modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PublicSectionHeading(title = "Số dư Sổ công nợ")
        ov.periodWindow?.let { pw ->
            val dateRange = if (!pw.startDate.isNullOrBlank() && !pw.endDate.isNullOrBlank()) {
                "${pw.startDate} – ${pw.endDate}"
            } else {
                null
            }
            val windowText = listOfNotNull(pw.label?.takeIf { it.isNotBlank() }, dateRange)
                .distinct()
                .joinToString(" · ")
                .ifEmpty { if (isAllTime) "Tất cả kỳ" else "" }
            val periodStatusLabel = PartnerFinanceFormatters.periodStatusLabel(pw.status)
            if (windowText.isNotEmpty() || periodStatusLabel != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("partner_finance_overview_period_window"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = windowText,
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    if (periodStatusLabel != null) {
                        val isOpen = pw.status.equals("OPEN", ignoreCase = true)
                        VlmbStatusBadge(
                            text = periodStatusLabel,
                            containerColor = if (isOpen) SemanticColors.InfoBg else SemanticColors.SuccessBg,
                            contentColor = if (isOpen) SemanticColors.InfoText else SemanticColors.SuccessText,
                            borderColor = if (isOpen) SemanticColors.InfoBorder else SemanticColors.SuccessBorder
                        )
                    }
                }
            }
        }
        ov.partner?.let { partner ->
            FinancePartnerTaxHeader(partner = partner)
        }
        if (hasPeriodTotals) {
            displaySummary.totalOpeningBalanceMinor?.let { opening ->
                if (!isAllTime || PartnerFinanceFormatters.isNonZeroMinor(opening)) {
                    FinanceRow(
                        label = "Số dư đầu kỳ",
                        amount = PartnerFinanceFormatters.formatVndMinor(opening),
                        amountColor = SemanticColors.TextSecondary
                    )
                }
            }
            displaySummary.totalPeriodPayableMinor?.let { periodPayable ->
                FinanceRow(
                    label = if (isAllTime) "Tổng nợ PS" else "Nợ trong kỳ",
                    amount = PartnerFinanceFormatters.formatVndMinor(periodPayable),
                    amountColor = SemanticColors.TextPrimary
                )
            }
            displaySummary.totalPeriodPaidMinor?.let { periodPaid ->
                FinanceRow(
                    label = "Đã thanh toán",
                    amount = PartnerFinanceFormatters.formatVndMinor(periodPaid),
                    amountColor = SemanticColors.SuccessText
                )
            }
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
        }
        FinanceRow("HRP còn phải trả", PartnerFinanceFormatters.formatVndMinor(displaySummary.payableMinor), SemanticColors.SuccessText)
        if (displaySummary.overduePayableMinor != null || displaySummary.overdueEntryCount > 0) {
            FinanceRow(
                label = "Nợ quá hạn",
                amount = PartnerFinanceFormatters.formatVndMinor(displaySummary.overduePayableMinor ?: "0"),
                amountColor = if (hasOverdue) SemanticColors.ErrorText else SemanticColors.TextSecondary
            )
            if (hasOverdue) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VlmbStatusBadge(
                        text = "${displaySummary.overdueEntryCount} khoản quá hạn",
                        containerColor = SemanticColors.ErrorBg,
                        contentColor = SemanticColors.ErrorText,
                        borderColor = SemanticColors.ErrorBorder,
                        modifier = Modifier.testTag("partner_finance_overview_overdue_badge")
                    )
                    Text(
                        text = "Xem quá hạn →",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier
                            .clickable(onClick = onViewOverdue)
                            .testTag("partner_finance_overview_view_overdue")
                    )
                }
            }
        }
        FinanceRow("Đã ứng theo sổ dự án", PartnerFinanceFormatters.formatVndMinor(displaySummary.subLedgerAdvanceMinor), SemanticColors.TextPrimary)
        FinanceRow("Đã ứng chung", PartnerFinanceFormatters.formatVndMinor(displaySummary.sharedAdvanceBalanceMinor), SemanticColors.TextPrimary)
    }
}

@Composable
private fun PartnerFinanceSubLedgerCard(
    ledger: PartnerFinanceSubLedger,
    isAllTime: Boolean = false
) {
    val hasOverdue = PartnerFinanceFormatters.isPositiveMinor(ledger.overduePayableMinor) || ledger.overdueEntryCount > 0
    val hasPeriodMetrics = ledger.periodPayableMinor != null ||
        ledger.periodPaidMinor != null ||
        ledger.openingBalanceMinor != null
    val hasPositiveAdvance = PartnerFinanceFormatters.isPositiveMinor(ledger.advanceMinor)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(12.dp)
            .testTag("partner_finance_sub_ledger_${ledger.bookKey}"),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VlmbStatusBadge(
                text = PartnerFinanceFormatters.contractTypeLabel(ledger.contractType),
                containerColor = SemanticColors.SurfaceSubtle,
                contentColor = SemanticColors.TextSecondary,
                borderColor = SemanticColors.SurfaceBorder
            )
            Text(
                text = ledger.projectDisplayName?.takeIf { it.isNotBlank() }
                    ?: PartnerFinanceFormatters.ledgerScopeLabel(ledger.ledgerScope),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (hasOverdue) {
                VlmbStatusBadge(
                    text = "Quá hạn (${ledger.overdueEntryCount} khoản)",
                    containerColor = SemanticColors.ErrorBg,
                    contentColor = SemanticColors.ErrorText,
                    borderColor = SemanticColors.ErrorBorder
                )
            }
        }
        HorizontalDivider(color = SemanticColors.SurfaceBorder.copy(alpha = 0.75f))
        if (hasPeriodMetrics) {
            ledger.openingBalanceMinor?.let { opening ->
                if (!isAllTime || PartnerFinanceFormatters.isNonZeroMinor(opening)) {
                    FinanceRow(
                        label = "Số dư đầu kỳ",
                        amount = PartnerFinanceFormatters.formatVndMinor(opening),
                        amountColor = SemanticColors.TextSecondary
                    )
                }
            }
            ledger.periodPayableMinor?.let { periodPayable ->
                FinanceRow(
                    label = if (isAllTime) "Tổng nợ PS" else "Nợ trong kỳ",
                    amount = PartnerFinanceFormatters.formatVndMinor(periodPayable),
                    amountColor = SemanticColors.TextPrimary
                )
            }
            ledger.periodPaidMinor?.let { periodPaid ->
                FinanceRow(
                    label = "Đã thanh toán",
                    amount = PartnerFinanceFormatters.formatVndMinor(periodPaid),
                    amountColor = SemanticColors.SuccessText
                )
            }
            val remainingColor = when (ledger.balanceDirection.trim().uppercase(Locale.US)) {
                "PAYABLE" -> if (PartnerFinanceFormatters.isNonZeroMinor(ledger.currentBalanceMinor)) {
                    MaterialTheme.colorScheme.primary
                } else {
                    SemanticColors.TextSecondary
                }
                "ADVANCE" -> SemanticColors.InfoText
                else -> SemanticColors.TextSecondary
            }
            FinanceRow(
                label = "Còn lại",
                amount = PartnerFinanceFormatters.formatVndMinor(ledger.currentBalanceMinor),
                amountColor = remainingColor
            )
        } else {
            FinanceRow(
                PartnerFinanceFormatters.directionLabel(ledger.balanceDirection),
                PartnerFinanceFormatters.formatVndMinor(ledger.currentBalanceMinor),
                SemanticColors.TextPrimary
            )
        }
        if (hasPositiveAdvance) {
            FinanceRow(
                label = "Đã ứng",
                amount = PartnerFinanceFormatters.formatVndMinor(ledger.advanceMinor),
                amountColor = SemanticColors.InfoText
            )
        }
        if (hasOverdue) {
            FinanceRow(
                label = "Nợ quá hạn",
                amount = PartnerFinanceFormatters.formatVndMinor(ledger.overduePayableMinor ?: "0"),
                amountColor = SemanticColors.ErrorText
            )
        }
    }
}

@Composable
private fun PartnerFinanceTransactionsFilterCard(
    availablePeriods: List<PartnerFinanceSafePeriod>,
    selectedPeriodId: String?,
    selectedDueStatus: String,
    onSelectPeriod: (String?) -> Unit,
    onSelectDueStatus: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (availablePeriods.isNotEmpty()) {
            Text(
                text = "Kỳ công nợ",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedPeriodId == null,
                    onClick = { onSelectPeriod(null) },
                    label = { Text("Tất cả kỳ") },
                    modifier = Modifier.testTag("partner_finance_tx_period_chip_ALL")
                )
                availablePeriods.forEach { period ->
                    FilterChip(
                        selected = selectedPeriodId == period.periodId,
                        onClick = { onSelectPeriod(period.periodId) },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("partner_finance_tx_period_chip_${period.periodId}")
                    )
                }
            }
        }
        Text(
            text = "Trạng thái hạn",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = SemanticColors.TextSecondary
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DUE_STATUS_FILTER_OPTIONS.forEach { option ->
                FilterChip(
                    selected = selectedDueStatus == option.value,
                    onClick = { onSelectDueStatus(option.value) },
                    label = { Text(option.label) },
                    modifier = Modifier.testTag("partner_finance_tx_due_chip_${option.value}")
                )
            }
        }
    }
}

@Composable
private fun PartnerFinanceTxEmptyCard(hasActiveFilter: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(20.dp)
            .testTag("partner_finance_tx_empty"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Chưa có giao dịch",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary
        )
        Text(
            text = if (hasActiveFilter) {
                "Không có giao dịch phù hợp với bộ lọc đã chọn."
            } else {
                "Hiện chưa phát sinh giao dịch công nợ hoặc tạm ứng nào."
            },
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary
        )
    }
}

@Composable
private fun PartnerFinanceTransactionCard(item: PartnerFinanceTransactionItem) {
    val dueLabel = PartnerFinanceFormatters.dueStatusLabel(item.dueStatus, item.overdueDays)
    val isOverdue = item.dueStatus.equals("OVERDUE", ignoreCase = true)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(12.dp)
            .testTag("partner_finance_tx_card_${item.transactionId}"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.documentNo,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall.tabularNums()
                )
                if (item.isReversed) {
                    VlmbStatusBadge(
                        text = "Đã đảo",
                        containerColor = SemanticColors.WarningBg,
                        contentColor = SemanticColors.WarningText,
                        borderColor = SemanticColors.WarningBorder,
                        modifier = Modifier.testTag("partner_finance_tx_reversed_${item.transactionId}")
                    )
                }
            }
            Text(
                text = item.effectiveDate,
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = SemanticColors.TextMuted
            )
        }

        Text(
            text = item.projectDisplayName?.takeIf { it.isNotBlank() }
                ?: PartnerFinanceFormatters.ledgerScopeLabel(item.ledgerScope),
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary
        )

        if (!item.reversedDocumentNo.isNullOrBlank()) {
            Text(
                text = "Đảo phiếu: ${item.reversedDocumentNo}",
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = SemanticColors.TextMuted
            )
        }
        if (!item.referenceDocumentNo.isNullOrBlank()) {
            Text(
                text = "Tham chiếu: ${item.referenceDocumentNo}",
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = SemanticColors.TextMuted
            )
        }

        FinanceRow(
            label = PartnerFinanceFormatters.transactionCategoryLabel(item.transactionCategory),
            amount = PartnerFinanceFormatters.formatVndMinor(item.amountMinor),
            amountColor = MaterialTheme.colorScheme.primary
        )

        if (!item.taxType.isNullOrBlank()) {
            FinanceInfoRow(
                label = "Loại thuế",
                value = PartnerFinanceFormatters.taxTypeLabel(item.taxType)
            )
        }

        if (!item.dueDate.isNullOrBlank() || dueLabel != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!item.dueDate.isNullOrBlank()) {
                    Text(
                        text = "Hạn phải trả: ${item.dueDate}",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextSecondary
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                if (dueLabel != null) {
                    val (bg, fg, border) = dueStatusBadgeColors(item.dueStatus)
                    VlmbStatusBadge(
                        text = dueLabel,
                        containerColor = bg,
                        contentColor = fg,
                        borderColor = border
                    )
                }
            }
        }

        if (!item.remainingPayableMinor.isNullOrBlank()) {
            val remainingPositive = PartnerFinanceFormatters.isPositiveMinor(item.remainingPayableMinor)
            if (isOverdue && remainingPositive) {
                FinanceRow(
                    label = "Nợ quá hạn",
                    amount = PartnerFinanceFormatters.formatVndMinor(item.remainingPayableMinor),
                    amountColor = SemanticColors.ErrorText
                )
            } else if (remainingPositive || item.dueStatus.equals("PAID", ignoreCase = true)) {
                FinanceRow(
                    label = "Còn phải trả",
                    amount = PartnerFinanceFormatters.formatVndMinor(item.remainingPayableMinor),
                    amountColor = if (remainingPositive) SemanticColors.TextPrimary else SemanticColors.TextMuted
                )
            }
        }
    }
}

private fun dueStatusBadgeColors(dueStatus: String?): Triple<Color, Color, Color> =
    when (dueStatus?.trim()?.uppercase()) {
        "OVERDUE" -> Triple(SemanticColors.ErrorBg, SemanticColors.ErrorText, SemanticColors.ErrorBorder)
        "DUE_TODAY" -> Triple(SemanticColors.WarningBg, SemanticColors.WarningText, SemanticColors.WarningBorder)
        "UPCOMING" -> Triple(SemanticColors.InfoBg, SemanticColors.InfoText, SemanticColors.InfoBorder)
        "PAID" -> Triple(SemanticColors.SuccessBg, SemanticColors.SuccessText, SemanticColors.SuccessBorder)
        else -> Triple(SemanticColors.SurfaceSubtle, SemanticColors.TextSecondary, SemanticColors.SurfaceBorder)
    }

@Composable
private fun PartnerFinanceReportSelectorCard(
    availablePeriods: List<PartnerFinanceSafePeriod>,
    selectedPeriodId: String?,
    selectedMonth: String,
    onSelectPeriod: (String?) -> Unit,
    onSelectMonth: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (availablePeriods.isNotEmpty()) {
            Text(
                text = "Kỳ công nợ",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedPeriodId == null,
                    onClick = { onSelectPeriod(null) },
                    label = { Text("Chọn tháng") },
                    modifier = Modifier.testTag("partner_finance_report_month_mode_chip")
                )
                availablePeriods.forEach { period ->
                    FilterChip(
                        selected = selectedPeriodId == period.periodId,
                        onClick = { onSelectPeriod(period.periodId) },
                        label = { Text(period.label) },
                        modifier = Modifier.testTag("partner_finance_report_period_chip_${period.periodId}")
                    )
                }
            }
        }
        if (selectedPeriodId == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { onSelectMonth(PartnerFinanceFormatters.shiftYearMonth(selectedMonth, -1)) },
                    modifier = Modifier.testTag("partner_finance_report_prev_month")
                ) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Tháng trước")
                }
                Text(
                    text = "Tháng $selectedMonth",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall.tabularNums()
                )
                IconButton(
                    onClick = { onSelectMonth(PartnerFinanceFormatters.shiftYearMonth(selectedMonth, 1)) },
                    modifier = Modifier.testTag("partner_finance_report_next_month")
                ) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Tháng sau")
                }
            }
        }
    }
}

@Composable
private fun PartnerFinanceMonthlySummaryCard(rep: PartnerFinanceMonthlyReport) {
    val title = when {
        !rep.month.isNullOrBlank() -> "Tổng hợp tháng ${rep.month}"
        !rep.period?.label.isNullOrBlank() -> "Tổng hợp ${rep.period?.label}"
        rep.period != null -> "Tổng hợp kỳ ${rep.period.startDate} – ${rep.period.endDate}"
        else -> "Tổng hợp kỳ đã chọn"
    }
    val hasTotalsOverdue = PartnerFinanceFormatters.isPositiveMinor(rep.totals.overduePayableMinor) || rep.totals.overdueEntryCount > 0
    val periodStatusLabel = PartnerFinanceFormatters.periodStatusLabel(rep.period?.status)
    val periodUnitLabel = if (rep.month != null) "trong tháng" else "trong kỳ"

    Column(
        modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        PublicSectionHeading(title = title)
        rep.period?.let { period ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${period.startDate} – ${period.endDate}",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextSecondary
                )
                if (periodStatusLabel != null) {
                    val isOpen = period.status.equals("OPEN", ignoreCase = true)
                    VlmbStatusBadge(
                        text = periodStatusLabel,
                        containerColor = if (isOpen) SemanticColors.InfoBg else SemanticColors.SuccessBg,
                        contentColor = if (isOpen) SemanticColors.InfoText else SemanticColors.SuccessText,
                        borderColor = if (isOpen) SemanticColors.InfoBorder else SemanticColors.SuccessBorder
                    )
                }
            }
        }
        rep.partner?.let { partner ->
            FinancePartnerTaxHeader(partner = partner)
        }
        FinanceRow(
            label = "Phát sinh $periodUnitLabel",
            amount = PartnerFinanceFormatters.formatVndMinor(rep.totals.obligationsInMonthMinor),
            amountColor = SemanticColors.TextPrimary
        )
        FinanceRow(
            label = "Đã chi trả $periodUnitLabel",
            amount = PartnerFinanceFormatters.formatVndMinor(rep.totals.paidInMonthMinor),
            amountColor = SemanticColors.SuccessText
        )
        HorizontalDivider(color = SemanticColors.SurfaceBorder)
        FinanceRow(
            label = "Cuối kỳ còn phải trả",
            amount = PartnerFinanceFormatters.formatVndMinor(rep.totals.closingPayableMinor),
            amountColor = MaterialTheme.colorScheme.primary
        )
        if (PartnerFinanceFormatters.isPositiveMinor(rep.totals.closingAdvanceMinor)) {
            FinanceRow(
                label = "Cuối kỳ đối tác dư ứng",
                amount = PartnerFinanceFormatters.formatVndMinor(rep.totals.closingAdvanceMinor),
                amountColor = SemanticColors.InfoText
            )
        }
        if (rep.totals.overduePayableMinor != null || rep.totals.overdueEntryCount > 0) {
            FinanceRow(
                label = "Nợ quá hạn",
                amount = PartnerFinanceFormatters.formatVndMinor(rep.totals.overduePayableMinor ?: "0"),
                amountColor = if (hasTotalsOverdue) SemanticColors.ErrorText else SemanticColors.TextSecondary
            )
            if (hasTotalsOverdue) {
                VlmbStatusBadge(
                    text = "${rep.totals.overdueEntryCount} khoản quá hạn",
                    containerColor = SemanticColors.ErrorBg,
                    contentColor = SemanticColors.ErrorText,
                    borderColor = SemanticColors.ErrorBorder
                )
            }
        }
    }
}

@Composable
private fun PartnerFinanceMonthlyRowCard(row: PartnerFinanceMonthlyRow) {
    val hasRowOverdue = PartnerFinanceFormatters.isPositiveMinor(row.overduePayableMinor) || row.overdueEntryCount > 0
    val closingLabel = PartnerFinanceFormatters.directionLabel(row.closingDirection)
    Column(
        modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${row.projectDisplayName} (${PartnerFinanceFormatters.contractTypeLabel(row.contractType)})",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (hasRowOverdue) {
                VlmbStatusBadge(
                    text = "Quá hạn (${row.overdueEntryCount} khoản)",
                    containerColor = SemanticColors.ErrorBg,
                    contentColor = SemanticColors.ErrorText,
                    borderColor = SemanticColors.ErrorBorder
                )
            }
        }
        FinanceRow("Đầu kỳ", PartnerFinanceFormatters.formatVndMinor(row.balanceBeforeMonthMinor), SemanticColors.TextSecondary)
        FinanceRow("Cuối kỳ ($closingLabel)", PartnerFinanceFormatters.formatVndMinor(row.closingBalanceMinor), SemanticColors.TextPrimary)
        if (hasRowOverdue) {
            FinanceRow(
                label = "Nợ quá hạn",
                amount = PartnerFinanceFormatters.formatVndMinor(row.overduePayableMinor ?: "0"),
                amountColor = SemanticColors.ErrorText
            )
        }
    }
}

@Composable
private fun PartnerFinanceMonthlyLegacyRowCard(
    row: PartnerFinanceMonthlyLegacyRow,
    index: Int
) {
    val hasRowOverdue = PartnerFinanceFormatters.isPositiveMinor(row.overduePayableMinor) || row.overdueEntryCount > 0
    val closingLabel = PartnerFinanceFormatters.directionLabel(row.closingDirection)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(12.dp)
            .testTag("partner_finance_monthly_legacy_row_$index"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Sổ chưa phân bổ dự án",
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            if (hasRowOverdue) {
                VlmbStatusBadge(
                    text = "Quá hạn (${row.overdueEntryCount} khoản)",
                    containerColor = SemanticColors.ErrorBg,
                    contentColor = SemanticColors.ErrorText,
                    borderColor = SemanticColors.ErrorBorder
                )
            }
        }
        FinanceRow("Đầu kỳ", PartnerFinanceFormatters.formatVndMinor(row.balanceBeforeMonthMinor), SemanticColors.TextSecondary)
        FinanceRow("Phát sinh trong kỳ", PartnerFinanceFormatters.formatVndMinor(row.obligationsInMonthMinor), SemanticColors.TextPrimary)
        FinanceRow("Đã thanh toán / ứng", PartnerFinanceFormatters.formatVndMinor(row.paidAndAdvancedInMonthMinor), SemanticColors.SuccessText)
        FinanceRow("Cuối kỳ ($closingLabel)", PartnerFinanceFormatters.formatVndMinor(row.closingBalanceMinor), SemanticColors.TextPrimary)
        FinanceInfoRow("Số bút toán trong kỳ", "${row.inMonthEntryCount}")
        if (hasRowOverdue) {
            FinanceRow(
                label = "Nợ quá hạn",
                amount = PartnerFinanceFormatters.formatVndMinor(row.overduePayableMinor ?: "0"),
                amountColor = SemanticColors.ErrorText
            )
        }
    }
}

@Composable
private fun FinancePartnerTaxHeader(partner: PartnerFinancePartnerSummary) {
    FinanceInfoRow(
        label = "Loại thuế",
        value = PartnerFinanceFormatters.taxTypeLabel(partner.taxType)
    )
}

@Composable
private fun FinanceInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = SemanticColors.TextPrimary)
    }
}

@Composable
private fun FinanceRow(label: String, amount: String, amountColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
        Text(amount, style = MaterialTheme.typography.bodyMedium.tabularNums(), fontWeight = FontWeight.Bold, color = amountColor)
    }
}

@Composable
private fun PartnerFinanceOverviewEmptyCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(20.dp)
            .testTag("partner_finance_overview_empty"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Chưa có sổ công nợ",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary
        )
        Text(
            text = "Đối tác hiện chưa phát sinh sổ công nợ hoặc tạm ứng theo dự án nào.",
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary
        )
    }
}

@Composable
private fun PartnerErrorRetryBanner(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryTestTag: String? = null
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = SemanticColors.ErrorBg,
        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.ErrorText
            )
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = if (retryTestTag != null) Modifier.testTag(retryTestTag) else Modifier
            ) {
                Text("Thử lại")
            }
        }
    }
}

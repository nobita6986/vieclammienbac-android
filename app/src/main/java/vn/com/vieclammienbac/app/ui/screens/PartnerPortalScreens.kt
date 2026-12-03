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
import vn.com.vieclammienbac.app.data.PartnerFinanceFormatters
import vn.com.vieclammienbac.app.data.PartnerFinanceMonthlyReport
import vn.com.vieclammienbac.app.data.PartnerFinanceOverview
import vn.com.vieclammienbac.app.data.PartnerFinanceTransactionsPage
import vn.com.vieclammienbac.app.data.PartnerPortalService
import vn.com.vieclammienbac.app.data.PartnerProfile
import vn.com.vieclammienbac.app.data.PartnerRecruitmentSummary
import vn.com.vieclammienbac.app.data.PartnerWorkersPage
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PublicJobsContract
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.VlmbThemeColorDotsRow
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.resolveVlmbPalette
import vn.com.vieclammienbac.app.ui.theme.tabularNums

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
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.ErrorBg,
                        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SemanticColors.ErrorText, modifier = Modifier.padding(10.dp))
                    }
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

    LaunchedEffect(partnerService, groupBy, selectedProjectId) {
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
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = SemanticColors.ErrorBg,
                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(errorMsg.orEmpty(), color = SemanticColors.ErrorText, modifier = Modifier.padding(12.dp))
                }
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

    LaunchedEffect(partnerService, searchQuery, selectedProjectId, page) {
        loading = true
        errorMsg = null
        try {
            workersPage = partnerService.fetchWorkers(
                page = page,
                search = searchQuery.ifBlank { null },
                projectId = selectedProjectId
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
            errorMsg = "Không thể tải danh sách NLĐ."
        } finally {
            loading = false
        }
    }

    LazyColumn(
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
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = SemanticColors.ErrorBg,
                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder)
                ) {
                    Text(errorMsg.orEmpty(), color = SemanticColors.ErrorText, modifier = Modifier.padding(12.dp))
                }
            }
        } else {
            val itemsList = workersPage?.items.orEmpty()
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
    }
}

@Composable
fun PartnerFinanceScreen(
    partnerService: PartnerPortalService,
    onSessionExpired: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedMonth by rememberSaveable { mutableStateOf(PartnerFinanceFormatters.currentYearMonthVn()) }
    var overview by remember { mutableStateOf<PartnerFinanceOverview?>(null) }
    var transactions by remember { mutableStateOf<PartnerFinanceTransactionsPage?>(null) }
    var monthly by remember { mutableStateOf<PartnerFinanceMonthlyReport?>(null) }
    var loading by remember { mutableStateOf(true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var txPage by remember { mutableIntStateOf(1) }

    LaunchedEffect(partnerService, selectedTab, selectedMonth, txPage) {
        loading = true
        errorMsg = null
        try {
            when (selectedTab) {
                0 -> overview = partnerService.fetchFinanceOverview()
                1 -> transactions = partnerService.fetchFinanceTransactions(page = txPage)
                else -> monthly = partnerService.fetchFinanceMonthlyReport(month = selectedMonth)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            errorMsg = e.message
        } catch (_: Exception) {
            errorMsg = "Không thể tải Sổ công nợ."
        } finally {
            loading = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("partner_finance_screen")
    ) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Tổng quan") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Giao dịch") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Theo tháng") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.ErrorBg,
                        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                        modifier = Modifier.fillMaxWidth().testTag("partner_finance_error_box")
                    ) {
                        Text(errorMsg.orEmpty(), color = SemanticColors.ErrorText, modifier = Modifier.padding(12.dp))
                    }
                }
            } else when (selectedTab) {
                0 -> {
                    val ov = overview
                    if (ov != null) {
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PublicSectionHeading(title = "Số dư Sổ công nợ")
                                FinanceRow("HRP còn phải trả", PartnerFinanceFormatters.formatVndMinor(ov.summary.payableMinor), SemanticColors.SuccessText)
                                FinanceRow("Dư ứng theo sổ dự án", PartnerFinanceFormatters.formatVndMinor(ov.summary.subLedgerAdvanceMinor), SemanticColors.TextPrimary)
                                FinanceRow("Dư ứng chung", PartnerFinanceFormatters.formatVndMinor(ov.summary.sharedAdvanceBalanceMinor), SemanticColors.TextPrimary)
                            }
                        }
                        items(ov.subLedgers, key = { it.bookKey }) { ledger ->
                            Column(
                                modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = ledger.projectDisplayName ?: ledger.ledgerScope,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(PartnerFinanceFormatters.contractTypeLabel(ledger.contractType), style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextMuted)
                                FinanceRow(
                                    PartnerFinanceFormatters.directionLabel(ledger.balanceDirection),
                                    PartnerFinanceFormatters.formatVndMinor(ledger.currentBalanceMinor),
                                    SemanticColors.TextPrimary
                                )
                            }
                        }
                    }
                }
                1 -> {
                    val txList = transactions?.items.orEmpty()
                    items(txList, key = { it.transactionId }) { item ->
                        Column(
                            modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(item.documentNo, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall.tabularNums())
                                Text(item.effectiveDate, style = MaterialTheme.typography.bodySmall.tabularNums(), color = SemanticColors.TextMuted)
                            }
                            Text(item.projectDisplayName ?: item.ledgerScope, style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
                            FinanceRow(item.transactionCategory, PartnerFinanceFormatters.formatVndMinor(item.amountMinor), MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                else -> {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { selectedMonth = PartnerFinanceFormatters.shiftYearMonth(selectedMonth, -1) }) {
                                Icon(Icons.Default.ChevronLeft, contentDescription = "Tháng trước")
                            }
                            Text("Tháng $selectedMonth", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall.tabularNums())
                            IconButton(onClick = { selectedMonth = PartnerFinanceFormatters.shiftYearMonth(selectedMonth, 1) }) {
                                Icon(Icons.Default.ChevronRight, contentDescription = "Tháng sau")
                            }
                        }
                    }
                    monthly?.let { rep ->
                        item {
                            Column(
                                modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PublicSectionHeading(title = "Tổng hợp tháng ${rep.month}")
                                FinanceRow("Phát sinh trong tháng", PartnerFinanceFormatters.formatVndMinor(rep.totals.obligationsInMonthMinor), SemanticColors.TextPrimary)
                                FinanceRow("Đã chi trả trong tháng", PartnerFinanceFormatters.formatVndMinor(rep.totals.paidInMonthMinor), SemanticColors.SuccessText)
                                HorizontalDivider(color = SemanticColors.SurfaceBorder)
                                FinanceRow("Cuối kỳ còn phải trả", PartnerFinanceFormatters.formatVndMinor(rep.totals.closingPayableMinor), MaterialTheme.colorScheme.primary)
                            }
                        }
                        items(rep.rows, key = { it.bookKey }) { row ->
                            Column(modifier = Modifier.fillMaxWidth().vlmbCardSurface().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("${row.projectDisplayName} (${PartnerFinanceFormatters.contractTypeLabel(row.contractType)})", fontWeight = FontWeight.Bold)
                                FinanceRow("Đầu kỳ", PartnerFinanceFormatters.formatVndMinor(row.balanceBeforeMonthMinor), SemanticColors.TextSecondary)
                                FinanceRow("Cuối kỳ (${row.closingDirection})", PartnerFinanceFormatters.formatVndMinor(row.closingBalanceMinor), SemanticColors.TextPrimary)
                            }
                        }
                    }
                }
            }
        }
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

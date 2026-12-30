package vn.com.vieclammienbac.app.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.WorkerPayrollPeriod
import vn.com.vieclammienbac.app.data.WorkerPayrollSubTab
import vn.com.vieclammienbac.app.data.WorkerPayslipItem
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.data.WorkerWorkdayCheckItem
import vn.com.vieclammienbac.app.data.WorkerWorkdayDisputeReason
import vn.com.vieclammienbac.app.ui.components.VlmbCompactFilterChip
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

internal data class WorkdayCheckCountdownUi(
    val expired: Boolean,
    val label: String
)

private val FRACTIONAL_SECONDS_CLEAN_REGEX = Regex("\\.(\\d+)(?=Z|[+-]|$)")
private val PERIOD_YM_REGEX = Regex("^\\d{4}-(0[1-9]|1[0-2])$")

internal fun parseIsoUtcMillisOrNull(isoString: String?): Long? {
    val raw = isoString?.trim().orEmpty()
    if (raw.isEmpty()) return null
    val normalized = raw.replace(FRACTIONAL_SECONDS_CLEAN_REGEX) { match ->
        "." + match.groupValues[1].take(3).padEnd(3, '0')
    }
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
        "yyyy-MM-dd'T'HH:mm:ss'Z'",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSX",
        "yyyy-MM-dd'T'HH:mm:ssX"
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply {
                isLenient = false
                if (pattern.endsWith("'Z'")) {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
            }.parse(normalized)?.time
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

internal fun formatWorkdayCheckCountdown(
    deadlineIso: String?,
    nowEpochMs: Long = System.currentTimeMillis()
): WorkdayCheckCountdownUi {
    if (deadlineIso.isNullOrBlank()) {
        return WorkdayCheckCountdownUi(expired = false, label = "Chưa có hạn check công")
    }
    val targetMs = parseIsoUtcMillisOrNull(deadlineIso)
        ?: return WorkdayCheckCountdownUi(expired = false, label = "—")
    val diffMs = targetMs - nowEpochMs
    if (diffMs <= 0L) {
        return WorkdayCheckCountdownUi(expired = true, label = "Đã hết thời gian check công")
    }
    val totalMinutes = diffMs / 60_000L
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val minutes = totalMinutes % 60L
    return when {
        days >= 1L -> WorkdayCheckCountdownUi(expired = false, label = "Còn $days ngày $hours giờ")
        hours >= 1L -> WorkdayCheckCountdownUi(expired = false, label = "Còn $hours giờ $minutes phút")
        else -> WorkdayCheckCountdownUi(expired = false, label = "Còn ${maxOf(1L, minutes)} phút")
    }
}

@Composable
fun WorkerPayrollHubScreen(
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onBrowseJobs: () -> Unit,
    onOpenComplaints: () -> Unit = {},
    requestedSubTab: WorkerPayrollSubTab? = null,
    requestedAdvanceMonth: String? = null,
    onConsumeRequestedNavigation: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var activeSubTab by rememberSaveable {
        mutableStateOf(requestedSubTab ?: WorkerPayrollSubTab.WORKDAY_CHECK)
    }
    var advanceMonthJump by rememberSaveable { mutableStateOf(requestedAdvanceMonth) }

    LaunchedEffect(requestedSubTab, requestedAdvanceMonth) {
        if (requestedSubTab != null || requestedAdvanceMonth != null) {
            if (requestedSubTab != null) {
                activeSubTab = requestedSubTab
            }
            if (requestedAdvanceMonth != null) {
                advanceMonthJump = requestedAdvanceMonth
            }
            onConsumeRequestedNavigation()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("vlmb_payroll_screen")
    ) {
        Surface(
            color = SemanticColors.SurfaceLight,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_payroll_subtabs")
                ) {
                    WorkerPayrollSubTab.entries.forEachIndexed { index, tab ->
                        SegmentedButton(
                            selected = activeSubTab == tab,
                            onClick = {
                                if (activeSubTab != tab) {
                                    VlmbHaptics.tick(haptic)
                                    activeSubTab = tab
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = WorkerPayrollSubTab.entries.size
                            ),
                            modifier = Modifier.testTag("worker_payroll_tab_${tab.queryValue}")
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (activeSubTab == tab) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeSubTab) {
                WorkerPayrollSubTab.WORKDAY_CHECK -> WorkerWorkdayCheckTab(
                    workerService = workerService,
                    onSessionExpired = onSessionExpired,
                    onBrowseJobs = onBrowseJobs,
                    onOpenComplaints = onOpenComplaints
                )
                WorkerPayrollSubTab.PAYSLIPS -> WorkerPayslipsTab(
                    workerService = workerService,
                    onSessionExpired = onSessionExpired,
                    onBrowseJobs = onBrowseJobs,
                    onOpenComplaints = onOpenComplaints,
                    onJumpToSalaryAdvances = { periodCode ->
                        val month = periodCode?.trim()?.takeIf { PERIOD_YM_REGEX.matches(it) }
                        advanceMonthJump = month
                        activeSubTab = WorkerPayrollSubTab.SALARY_ADVANCES
                    }
                )
                WorkerPayrollSubTab.SALARY_ADVANCES -> WorkerSalaryAdvancesScreen(
                    workerService = workerService,
                    onSessionExpired = onSessionExpired,
                    onBrowseJobs = onBrowseJobs,
                    initialMonthOverride = advanceMonthJump,
                    embeddedInHub = true,
                    onJumpToPayslips = { activeSubTab = WorkerPayrollSubTab.PAYSLIPS }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WorkerWorkdayCheckTab(
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onBrowseJobs: () -> Unit,
    onOpenComplaints: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }

    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(isRobolectric) {
        if (!isRobolectric) {
            while (true) {
                delay(60_000L)
                nowEpochMs = System.currentTimeMillis()
            }
        }
    }

    var selectedPeriodId by rememberSaveable { mutableStateOf<String?>(null) }
    var periods by remember { mutableStateOf<List<WorkerPayrollPeriod>>(emptyList()) }
    var items by remember { mutableStateOf<List<WorkerWorkdayCheckItem>>(emptyList()) }
    var featureUnavailable by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var actionSuccess by remember { mutableStateOf<String?>(null) }
    var confirmingRowId by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var disputeTarget by remember { mutableStateOf<WorkerWorkdayCheckItem?>(null) }

    LaunchedEffect(workerService, selectedPeriodId, reloadNonce) {
        val isPull = refreshing && items.isNotEmpty()
        if (!isPull && items.isEmpty()) {
            loading = true
        }
        errorMsg = null
        try {
            val result = workerService.fetchWorkdayChecks(periodId = selectedPeriodId)
            featureUnavailable = result.featureUnavailable
            if (result.featureUnavailable) {
                items = emptyList()
                periods = emptyList()
            } else {
                if (result.periods.isNotEmpty()) {
                    periods = result.periods
                }
                items = result.items.filter {
                    it.matchTier == "AUTO_DETERMINISTIC" || it.matchTier == "CONFIRMED_MANUAL"
                }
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
            errorMsg = "Không thể tải bảng check công. Vui lòng thử lại."
        } finally {
            loading = false
            refreshing = false
        }
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            reloadNonce++
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("worker_workday_check_tab")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PublicSectionHeading(title = "Check công hàng tháng")
                        Text(
                            text = "Đối chiếu số công và xác nhận trong thời gian mở check công",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            refreshing = true
                            reloadNonce++
                        },
                        enabled = !loading && !refreshing,
                        modifier = Modifier.testTag("workday_check_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới check công",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (periods.isNotEmpty() && !featureUnavailable) {
                item(key = "period_chips") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workday_check_period_chips")
                    ) {
                        item(key = "period_all") {
                            VlmbCompactFilterChip(
                                label = "Tất cả kỳ",
                                selected = selectedPeriodId == null,
                                onClick = { selectedPeriodId = null },
                                testTag = "workday_check_period_all"
                            )
                        }
                        items(periods, key = { it.periodId }) { period ->
                            VlmbCompactFilterChip(
                                label = period.label,
                                selected = selectedPeriodId == period.periodId,
                                onClick = { selectedPeriodId = period.periodId },
                                testTag = "workday_check_period_${period.periodCode}"
                            )
                        }
                    }
                }
            }

            if (!actionSuccess.isNullOrBlank()) {
                item(key = "action_success") {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.SuccessBg,
                        border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workday_check_action_success")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SemanticColors.SuccessText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = actionSuccess.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.SuccessText
                            )
                        }
                    }
                }
            }

            if (!actionError.isNullOrBlank()) {
                item(key = "action_error") {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.ErrorBg,
                        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("workday_check_action_error")
                    ) {
                        Text(
                            text = actionError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.ErrorText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            when {
                featureUnavailable -> {
                    item(key = "feature_unavailable") {
                        PayrollFeatureUnavailableCard(
                            title = WorkerPortalService.SALARY_ADVANCE_FEATURE_PENDING_MSG,
                            description = "Dữ liệu check công hàng tháng sẽ hiển thị ngay khi phân hệ được kích hoạt.",
                            containerTestTag = "workday_check_feature_unavailable",
                            onRetry = { reloadNonce++ },
                            onBrowseJobs = onBrowseJobs
                        )
                    }
                }
                loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                !errorMsg.isNullOrBlank() -> {
                    item(key = "error") {
                        PayrollErrorCard(
                            message = errorMsg.orEmpty(),
                            retryTestTag = "workday_check_retry_button",
                            onRetry = { reloadNonce++ }
                        )
                    }
                }
                items.isEmpty() -> {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .vlmbCardSurface()
                                .padding(24.dp)
                                .testTag("workday_check_empty_state"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.FactCheck,
                                contentDescription = null,
                                tint = SemanticColors.TextMuted,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Chưa có bảng công nào được phát hành",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Khi kế toán dự án phát hành bảng công hàng tháng, số ngày công và nút xác nhận sẽ hiển thị tại đây.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                else -> {
                    items(items, key = { it.rowId }) { item ->
                        WorkdayCheckItemCard(
                            item = item,
                            nowEpochMs = nowEpochMs,
                            isConfirming = confirmingRowId == item.rowId,
                            actionsLocked = confirmingRowId != null,
                            onConfirm = {
                                if (confirmingRowId != null) return@WorkdayCheckItemCard
                                VlmbHaptics.tick(haptic)
                                confirmingRowId = item.rowId
                                actionError = null
                                actionSuccess = null
                                scope.launch {
                                    try {
                                        val res = workerService.confirmWorkdayCheck(rowId = item.rowId)
                                        actionSuccess = if (res.alreadyConfirmed) {
                                            "Bạn đã xác nhận đúng công trước đó (${item.projectName})."
                                        } else {
                                            "Đã xác nhận đúng công · ${item.projectName} (${item.periodLabel})."
                                        }
                                        reloadNonce++
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: PortalApiException) {
                                        if (e.isSessionExpired) {
                                            onSessionExpired()
                                            return@launch
                                        }
                                        actionError = e.message
                                    } catch (_: Exception) {
                                        actionError = "Không thể xác nhận công đúng lúc này. Vui lòng thử lại."
                                    } finally {
                                        confirmingRowId = null
                                    }
                                }
                            },
                            onOpenDispute = {
                                VlmbHaptics.tick(haptic)
                                actionError = null
                                disputeTarget = item
                            }
                        )
                    }
                }
            }

            item(key = "complaints_callout") {
                PayrollComplaintsShortcutCard(
                    onOpenComplaints = onOpenComplaints,
                    testTag = "workday_check_open_complaints"
                )
            }
        }
    }

    disputeTarget?.let { target ->
        WorkdayDisputeDialog(
            item = target,
            workerService = workerService,
            onSessionExpired = {
                disputeTarget = null
                onSessionExpired()
            },
            onSubmitted = { result ->
                disputeTarget = null
                actionSuccess = if (result.requestCode.isNotBlank()) {
                    "Đã gửi báo sai công (${result.requestCode}). QLDA và Kế toán sẽ đối chiếu lại."
                } else {
                    "Đã gửi báo sai công. QLDA và Kế toán sẽ đối chiếu lại."
                }
                reloadNonce++
            },
            onDismiss = { disputeTarget = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkdayCheckItemCard(
    item: WorkerWorkdayCheckItem,
    nowEpochMs: Long,
    isConfirming: Boolean,
    actionsLocked: Boolean,
    onConfirm: () -> Unit,
    onOpenDispute: () -> Unit
) {
    val countdown = formatWorkdayCheckCountdown(item.checkDeadlineAt, nowEpochMs)
    val windowBadge = when (item.checkWindowStatus) {
        "OPEN" -> Triple("Đang mở check công", SemanticColors.WarningBg, SemanticColors.WarningText)
        "FINALIZED" -> Triple("Đã chốt công", SemanticColors.SuccessBg, SemanticColors.SuccessText)
        else -> Triple("Hết hạn check công", SemanticColors.SurfaceSubtle, SemanticColors.TextSecondary)
    }
    val confirmBadge = when (item.confirmationState) {
        "CONFIRMED_BY_WORKER" -> Triple("Đã xác nhận đúng công", SemanticColors.SuccessBg, SemanticColors.SuccessText)
        "AUTO_CONFIRMED" -> Triple("Tự động xác nhận", SemanticColors.InfoBg, SemanticColors.InfoText)
        "DISPUTED" -> Triple("Đang khiếu nại công", SemanticColors.ErrorBg, SemanticColors.ErrorText)
        else -> Triple("Chờ xác nhận", SemanticColors.WarningBg, SemanticColors.WarningText)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp)
            .testTag("workday_check_card_${item.rowId}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.projectName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Kỳ ${item.periodLabel} · Mã NV: ${item.employeeCode}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = SemanticColors.TextSecondary
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VlmbStatusBadge(
                text = windowBadge.first,
                containerColor = windowBadge.second,
                contentColor = windowBadge.third
            )
            VlmbStatusBadge(
                text = confirmBadge.first,
                containerColor = confirmBadge.second,
                contentColor = confirmBadge.third
            )
        }

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            color = SemanticColors.SurfaceSubtle,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workday_check_countdown_${item.rowId}")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val primaryLine = when (item.checkWindowStatus) {
                        "OPEN" -> countdown.label
                        "FINALIZED" -> "Kế toán đã chốt công sang làm lương"
                        else -> "Đã hết thời gian check công · Chờ chốt lương"
                    }
                    Text(
                        text = primaryLine,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    val detailLine = when {
                        item.checkWindowStatus == "FINALIZED" && !item.workdayFinalizedAt.isNullOrBlank() ->
                            "Chốt lúc: ${VlmbAttendanceDateUtils.formatTimestampVi(item.workdayFinalizedAt)}"
                        !item.checkDeadlineAt.isNullOrBlank() ->
                            "Hạn check công: ${VlmbAttendanceDateUtils.formatTimestampVi(item.checkDeadlineAt)}"
                        else -> null
                    }
                    if (!detailLine.isNullOrBlank()) {
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            }
        }

        if (!item.disputeRequestCode.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Phiếu báo sai công đang theo dõi: ${item.disputeRequestCode}" +
                        (item.disputeStatus?.let { " ($it)" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkdayMetricTile(
                label = "Tổng công",
                value = WorkerPortalService.formatWorkdayNumber(item.totalWorkdays),
                highlighted = true,
                modifier = Modifier.weight(1f)
            )
            WorkdayMetricTile(
                label = "Công HC",
                value = WorkerPortalService.formatWorkdayNumber(item.hcWorkdays),
                modifier = Modifier.weight(1f)
            )
            WorkdayMetricTile(
                label = "Công CN",
                value = WorkerPortalService.formatWorkdayNumber(item.cnWorkdays),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkdayMetricTile(
                label = "Công lễ",
                value = WorkerPortalService.formatWorkdayNumber(item.holidayWorkdays),
                modifier = Modifier.weight(1f)
            )
            WorkdayMetricTile(
                label = "Tổng giờ",
                value = item.totalHours?.let { "${WorkerPortalService.formatWorkdayNumber(it)}h" } ?: "—",
                modifier = Modifier.weight(1f)
            )
            if (item.prevMonthWorkdays != null && item.prevMonthWorkdays != 0.0) {
                WorkdayMetricTile(
                    label = "Tháng trước",
                    value = WorkerPortalService.formatWorkdayNumber(item.prevMonthWorkdays),
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (item.canConfirm || item.canDispute) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.canDispute) {
                    OutlinedButton(
                        onClick = onOpenDispute,
                        enabled = !actionsLocked,
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("workday_check_dispute_btn_${item.rowId}")
                    ) {
                        Text(
                            text = "Báo sai công",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (item.canConfirm) {
                    Button(
                        onClick = onConfirm,
                        enabled = !actionsLocked,
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(42.dp)
                            .testTag("workday_check_confirm_btn_${item.rowId}")
                    ) {
                        if (isConfirming) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đang xác nhận…", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Text(
                                text = "Xác nhận đúng công",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkdayMetricTile(
    label: String,
    value: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else SemanticColors.SurfaceSubtle,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else SemanticColors.SurfaceBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabularNums(),
                fontWeight = FontWeight.ExtraBold,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else SemanticColors.TextPrimary
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkdayDisputeDialog(
    item: WorkerWorkdayCheckItem,
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onSubmitted: (vn.com.vieclammienbac.app.data.WorkerDisputeSubmitResult) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var selectedReason by remember(item.rowId) { mutableStateOf(WorkerWorkdayDisputeReason.MISSING_WORKDAYS) }
    var expectedWorkdaysInput by remember(item.rowId) { mutableStateOf("") }
    var reasonText by remember(item.rowId) { mutableStateOf("") }
    var busy by remember(item.rowId) { mutableStateOf(false) }
    var errorMsg by remember(item.rowId) { mutableStateOf<String?>(null) }
    var idempotencyKey by remember(item.rowId) { mutableStateOf(UUID.randomUUID().toString()) }

    val submit: () -> Unit = submit@{
        if (busy) return@submit
        val trimmedReason = reasonText.trim()
        if (trimmedReason.length < 5) {
            errorMsg = "Vui lòng mô tả cụ thể sai lệch ngày công (tối thiểu 5 ký tự)."
            return@submit
        }
        val parsedExpected = expectedWorkdaysInput.trim().takeIf { it.isNotEmpty() }?.let { raw ->
            val v = raw.replace(',', '.').toDoubleOrNull()
            if (v == null || !v.isFinite() || v < 0.0 || v > 60.0) {
                errorMsg = "Số ngày công thực tế không hợp lệ (0–60)."
                return@submit
            }
            v
        }
        busy = true
        errorMsg = null
        scope.launch {
            try {
                val res = workerService.submitWorkdayDispute(
                    entryId = item.entryId,
                    periodId = item.periodId,
                    reasonCode = selectedReason.wireCode,
                    reasonText = trimmedReason,
                    expectedWorkdays = parsedExpected,
                    idempotencyKey = idempotencyKey
                )
                idempotencyKey = UUID.randomUUID().toString()
                onSubmitted(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    onSessionExpired()
                    return@launch
                }
                errorMsg = e.message
            } catch (_: Exception) {
                errorMsg = "Không gửi được báo sai công. Vui lòng thử lại."
            } finally {
                busy = false
            }
        }
    }

    VlmbSafeDialogShell(
        title = "Báo sai công / Khiếu nại",
        subtitle = "${item.projectName} · ${item.periodLabel}",
        onDismiss = onDismiss,
        dialogTestTag = "workday_dispute_dialog",
        dismissible = !busy,
        constrainHeight = true,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier.weight(0.8f).height(44.dp)
            ) {
                Text("Hủy")
            }
            Button(
                onClick = submit,
                enabled = !busy && reasonText.trim().length >= 5,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1.4f)
                    .height(44.dp)
                    .testTag("workday_dispute_submit_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Text("Gửi báo sai công", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        Text(
            text = "Loại sai lệch *",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WorkerWorkdayDisputeReason.entries.forEach { reason ->
                VlmbCompactFilterChip(
                    label = reason.labelVi,
                    selected = selectedReason == reason,
                    onClick = { if (!busy) selectedReason = reason },
                    testTag = "workday_dispute_reason_${reason.wireCode}"
                )
            }
        }

        OutlinedTextField(
            value = expectedWorkdaysInput,
            onValueChange = { expectedWorkdaysInput = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(6) },
            label = { Text("Số ngày công thực tế (tùy chọn)") },
            placeholder = { Text("VD: 26") },
            singleLine = true,
            enabled = !busy,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workday_dispute_expected_input")
        )

        OutlinedTextField(
            value = reasonText,
            onValueChange = { reasonText = it.take(1000); errorMsg = null },
            label = { Text("Mô tả chi tiết sai lệch *") },
            placeholder = { Text("VD: Em đi làm đủ 26 ngày nhưng bảng công chỉ ghi nhận 24 ngày...") },
            minLines = 3,
            maxLines = 5,
            enabled = !busy,
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("workday_dispute_reason_input")
        )

        if (!errorMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier.fillMaxWidth().testTag("workday_dispute_error_box")
            ) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WorkerPayslipsTab(
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onBrowseJobs: () -> Unit,
    onOpenComplaints: () -> Unit,
    onJumpToSalaryAdvances: (periodCode: String?) -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var selectedPeriodId by rememberSaveable { mutableStateOf<String?>(null) }
    var periods by remember { mutableStateOf<List<WorkerPayrollPeriod>>(emptyList()) }
    var items by remember { mutableStateOf<List<WorkerPayslipItem>>(emptyList()) }
    var featureUnavailable by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var actionSuccess by remember { mutableStateOf<String?>(null) }
    var confirmingRowId by remember { mutableStateOf<String?>(null) }
    var reloadNonce by remember { mutableIntStateOf(0) }
    var disputeTarget by remember { mutableStateOf<WorkerPayslipItem?>(null) }

    LaunchedEffect(workerService, selectedPeriodId, reloadNonce) {
        val isPull = refreshing && items.isNotEmpty()
        if (!isPull && items.isEmpty()) {
            loading = true
        }
        errorMsg = null
        try {
            val result = workerService.fetchPayslips(periodId = selectedPeriodId)
            featureUnavailable = result.featureUnavailable
            if (result.featureUnavailable) {
                items = emptyList()
                periods = emptyList()
            } else {
                if (result.periods.isNotEmpty()) {
                    periods = result.periods
                }
                items = result.items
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
            errorMsg = "Không thể tải phiếu lương. Vui lòng thử lại."
        } finally {
            loading = false
            refreshing = false
        }
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            reloadNonce++
        },
        modifier = Modifier
            .fillMaxSize()
            .testTag("worker_payslips_tab")
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        PublicSectionHeading(title = "Phiếu lương hàng tháng")
                        Text(
                            text = "Thu nhập, khấu trừ ứng lương, thực lĩnh và trạng thái chi lương",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                    IconButton(
                        onClick = {
                            refreshing = true
                            reloadNonce++
                        },
                        enabled = !loading && !refreshing,
                        modifier = Modifier.testTag("payslips_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới phiếu lương",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (periods.isNotEmpty() && !featureUnavailable) {
                item(key = "period_chips") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payslips_period_chips")
                    ) {
                        item(key = "period_all") {
                            VlmbCompactFilterChip(
                                label = "Tất cả kỳ",
                                selected = selectedPeriodId == null,
                                onClick = { selectedPeriodId = null },
                                testTag = "payslips_period_all"
                            )
                        }
                        items(periods, key = { it.periodId }) { period ->
                            VlmbCompactFilterChip(
                                label = period.label,
                                selected = selectedPeriodId == period.periodId,
                                onClick = { selectedPeriodId = period.periodId },
                                testTag = "payslips_period_${period.periodCode}"
                            )
                        }
                    }
                }
            }

            if (!actionSuccess.isNullOrBlank()) {
                item(key = "action_success") {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.SuccessBg,
                        border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payslips_action_success")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SemanticColors.SuccessText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = actionSuccess.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.SuccessText
                            )
                        }
                    }
                }
            }

            if (!actionError.isNullOrBlank()) {
                item(key = "action_error") {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.ErrorBg,
                        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("payslips_action_error")
                    ) {
                        Text(
                            text = actionError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.ErrorText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            when {
                featureUnavailable -> {
                    item(key = "feature_unavailable") {
                        PayrollFeatureUnavailableCard(
                            title = WorkerPortalService.SALARY_ADVANCE_FEATURE_PENDING_MSG,
                            description = "Phiếu lương hàng tháng sẽ hiển thị ngay khi phân hệ được kích hoạt.",
                            containerTestTag = "payslips_feature_unavailable",
                            onRetry = { reloadNonce++ },
                            onBrowseJobs = onBrowseJobs
                        )
                    }
                }
                loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                !errorMsg.isNullOrBlank() -> {
                    item(key = "error") {
                        PayrollErrorCard(
                            message = errorMsg.orEmpty(),
                            retryTestTag = "payslips_retry_button",
                            onRetry = { reloadNonce++ }
                        )
                    }
                }
                items.isEmpty() -> {
                    item(key = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .vlmbCardSurface()
                                .padding(24.dp)
                                .testTag("payslips_empty_state"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                contentDescription = null,
                                tint = SemanticColors.TextMuted,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = "Chưa có phiếu lương nào được phát hành",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Sau khi kế toán chốt công và công bố bảng lương dự án, phiếu lương chi tiết sẽ hiển thị tại đây.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                else -> {
                    items(items, key = { it.payslipRowId }) { item ->
                        PayslipItemCard(
                            item = item,
                            isConfirming = confirmingRowId == item.payslipRowId,
                            actionsLocked = confirmingRowId != null,
                            onJumpToAdvances = {
                                VlmbHaptics.tick(haptic)
                                onJumpToSalaryAdvances(item.periodCode)
                            },
                            onConfirm = {
                                if (confirmingRowId != null) return@PayslipItemCard
                                VlmbHaptics.tick(haptic)
                                confirmingRowId = item.payslipRowId
                                actionError = null
                                actionSuccess = null
                                scope.launch {
                                    try {
                                        val res = workerService.confirmPayslip(payslipRowId = item.payslipRowId)
                                        actionSuccess = if (res.alreadyConfirmed) {
                                            "Bạn đã xác nhận phiếu lương trước đó (${item.projectName})."
                                        } else {
                                            "Đã xác nhận phiếu lương · ${item.projectName} (${item.periodLabel})."
                                        }
                                        reloadNonce++
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: PortalApiException) {
                                        if (e.isSessionExpired) {
                                            onSessionExpired()
                                            return@launch
                                        }
                                        actionError = e.message
                                    } catch (_: Exception) {
                                        actionError = "Không thể xác nhận phiếu lương lúc này. Vui lòng thử lại."
                                    } finally {
                                        confirmingRowId = null
                                    }
                                }
                            },
                            onOpenDispute = {
                                VlmbHaptics.tick(haptic)
                                actionError = null
                                disputeTarget = item
                            }
                        )
                    }
                }
            }

            item(key = "complaints_callout") {
                PayrollComplaintsShortcutCard(
                    onOpenComplaints = onOpenComplaints,
                    testTag = "payslips_open_complaints"
                )
            }
        }
    }

    disputeTarget?.let { target ->
        PayslipDisputeDialog(
            item = target,
            workerService = workerService,
            onSessionExpired = {
                disputeTarget = null
                onSessionExpired()
            },
            onSubmitted = { res ->
                disputeTarget = null
                val code = res.dispute?.requestCode.orEmpty()
                actionSuccess = if (code.isNotBlank()) {
                    "Đã gửi khiếu nại sai lương ($code). Kế toán dự án sẽ kiểm tra và phản hồi."
                } else {
                    "Đã gửi khiếu nại sai lương. Kế toán dự án sẽ kiểm tra và phản hồi."
                }
                reloadNonce++
            },
            onDismiss = { disputeTarget = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PayslipItemCard(
    item: WorkerPayslipItem,
    isConfirming: Boolean,
    actionsLocked: Boolean,
    onJumpToAdvances: () -> Unit,
    onConfirm: () -> Unit,
    onOpenDispute: () -> Unit
) {
    val isPaid = item.paymentStatus == "PAID"
    val confirmBadge = when (item.confirmationState) {
        "CONFIRMED_BY_WORKER" -> Triple("Đã xác nhận phiếu lương", SemanticColors.SuccessBg, SemanticColors.SuccessText)
        "DISPUTED" -> Triple("Đang khiếu nại lương", SemanticColors.ErrorBg, SemanticColors.ErrorText)
        else -> Triple("Chờ kiểm tra", SemanticColors.InfoBg, SemanticColors.InfoText)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp)
            .testTag("payslip_card_${item.payslipRowId}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = item.projectName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "Kỳ ${item.periodLabel} · Mã NV: ${item.employeeCode} · Tổng công: ${WorkerPortalService.formatWorkdayNumber(item.totalWorkdays)}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = SemanticColors.TextSecondary
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VlmbStatusBadge(
                text = if (isPaid) "Đã chi lương" else "Đã công bố · Chờ chi",
                containerColor = if (isPaid) SemanticColors.SuccessBg else SemanticColors.WarningBg,
                contentColor = if (isPaid) SemanticColors.SuccessText else SemanticColors.WarningText
            )
            VlmbStatusBadge(
                text = confirmBadge.first,
                containerColor = confirmBadge.second,
                contentColor = confirmBadge.third
            )
        }

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Payments,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Thực lĩnh",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = WorkerPortalService.formatVnd(item.netPayVnd),
                        style = MaterialTheme.typography.titleLarge.tabularNums(),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("payslip_net_pay_${item.payslipRowId}")
                    )
                    val tsLine = when {
                        !item.paidAt.isNullOrBlank() -> "Đã chi lúc: ${VlmbAttendanceDateUtils.formatTimestampVi(item.paidAt)}"
                        !item.publishedAt.isNullOrBlank() -> "Công bố lúc: ${VlmbAttendanceDateUtils.formatTimestampVi(item.publishedAt)}"
                        else -> null
                    }
                    if (!tsLine.isNullOrBlank()) {
                        Text(
                            text = tsLine,
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusMD)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            PayslipMoneyRow("Lương cơ bản", WorkerPortalService.formatVnd(item.baseSalaryVnd))
            PayslipMoneyRow("Lương tăng ca", WorkerPortalService.formatVnd(item.overtimeSalaryVnd))
            PayslipMoneyRow("Phụ cấp / Thưởng", WorkerPortalService.formatVnd(item.allowanceBonusVnd))
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
            PayslipMoneyRow(
                label = "Tổng thu nhập",
                amount = WorkerPortalService.formatVnd(item.grossIncomeVnd),
                bold = true,
                valueColor = SemanticColors.TextPrimary
            )
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Khấu trừ ứng lương",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(onClick = onJumpToAdvances)
                            .padding(vertical = 2.dp)
                            .testTag("payslip_jump_advances_${item.payslipRowId}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "Xem lịch sử ứng lương",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
                Text(
                    text = "-${WorkerPortalService.formatVnd(item.advanceDeductionVnd)}",
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.ErrorText
                )
            }
            PayslipMoneyRow(
                label = "Khấu trừ khác",
                amount = "-${WorkerPortalService.formatVnd(item.otherDeductionVnd)}",
                valueColor = SemanticColors.TextSecondary
            )
        }

        if (!item.disputeRequestCode.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Phiếu báo sai lương đang theo dõi: ${item.disputeRequestCode}" +
                        (item.disputeStatus?.let { " ($it)" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                )
            }
        }

        if (item.canConfirm || item.canDispute) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.canDispute) {
                    OutlinedButton(
                        onClick = onOpenDispute,
                        enabled = !actionsLocked,
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("payslip_dispute_btn_${item.payslipRowId}")
                    ) {
                        Text(
                            text = "Khiếu nại sai lương",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (item.canConfirm) {
                    Button(
                        onClick = onConfirm,
                        enabled = !actionsLocked,
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier
                            .weight(1.25f)
                            .height(42.dp)
                            .testTag("payslip_confirm_btn_${item.payslipRowId}")
                    ) {
                        if (isConfirming) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Đang xác nhận…", style = MaterialTheme.typography.labelMedium)
                        } else {
                            Text(
                                text = "Xác nhận phiếu lương",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PayslipMoneyRow(
    label: String,
    amount: String,
    bold: Boolean = false,
    valueColor: Color = SemanticColors.TextPrimary
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) SemanticColors.TextPrimary else SemanticColors.TextSecondary
        )
        Text(
            text = amount,
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
private fun PayslipDisputeDialog(
    item: WorkerPayslipItem,
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onSubmitted: (vn.com.vieclammienbac.app.data.WorkerPayslipConfirmResult) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var reasonText by remember(item.payslipRowId) { mutableStateOf("") }
    var busy by remember(item.payslipRowId) { mutableStateOf(false) }
    var errorMsg by remember(item.payslipRowId) { mutableStateOf<String?>(null) }
    var idempotencyKey by remember(item.payslipRowId) { mutableStateOf(UUID.randomUUID().toString()) }

    val submit: () -> Unit = submit@{
        if (busy) return@submit
        val trimmed = reasonText.trim()
        if (trimmed.length < 5) {
            errorMsg = "Vui lòng mô tả cụ thể khoản lương / khấu trừ chưa đúng (tối thiểu 5 ký tự)."
            return@submit
        }
        busy = true
        errorMsg = null
        scope.launch {
            try {
                val res = workerService.disputePayslip(
                    payslipRowId = item.payslipRowId,
                    reasonText = trimmed,
                    idempotencyKey = idempotencyKey
                )
                idempotencyKey = UUID.randomUUID().toString()
                onSubmitted(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    onSessionExpired()
                    return@launch
                }
                errorMsg = e.message
            } catch (_: Exception) {
                errorMsg = "Không gửi được báo sai lương. Vui lòng thử lại."
            } finally {
                busy = false
            }
        }
    }

    VlmbSafeDialogShell(
        title = "Khiếu nại sai lương",
        subtitle = "${item.projectName} · ${item.periodLabel} · Thực lĩnh: ${WorkerPortalService.formatVnd(item.netPayVnd)}",
        onDismiss = onDismiss,
        dialogTestTag = "payslip_dispute_dialog",
        dismissible = !busy,
        constrainHeight = false,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier.weight(0.8f).height(44.dp)
            ) {
                Text("Hủy")
            }
            Button(
                onClick = submit,
                enabled = !busy && reasonText.trim().length >= 5,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1.4f)
                    .height(44.dp)
                    .testTag("payslip_dispute_submit_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Text("Gửi báo sai lương", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        OutlinedTextField(
            value = reasonText,
            onValueChange = { reasonText = it.take(1000); errorMsg = null },
            label = { Text("Nội dung sai lệch trên phiếu lương *") },
            placeholder = { Text("VD: Khoản phụ cấp chuyên cần hoặc khấu trừ ứng lương chưa đúng với thực tế...") },
            minLines = 3,
            maxLines = 5,
            enabled = !busy,
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("payslip_dispute_reason_input")
        )

        if (!errorMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier.fillMaxWidth().testTag("payslip_dispute_error_box")
            ) {
                Text(
                    text = errorMsg.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun PayrollFeatureUnavailableCard(
    title: String,
    description: String,
    containerTestTag: String,
    onRetry: () -> Unit,
    onBrowseJobs: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(20.dp)
            .testTag(containerTestTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = SemanticColors.InfoBg,
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = SemanticColors.InfoText,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier.weight(1f)
            ) {
                Text("Thử lại", fontWeight = FontWeight.SemiBold)
            }
            OutlinedButton(
                onClick = onBrowseJobs,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Xem việc", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PayrollErrorCard(
    message: String,
    retryTestTag: String,
    onRetry: () -> Unit
) {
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = SemanticColors.ErrorText, modifier = Modifier.size(18.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SemanticColors.ErrorText
                )
            }
            OutlinedButton(
                onClick = onRetry,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier.testTag(retryTestTag)
            ) {
                Text("Thử lại", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun PayrollComplaintsShortcutCard(
    onOpenComplaints: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = SemanticColors.SurfaceSubtle,
        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .clickable(onClick = onOpenComplaints)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Feedback,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Cần gửi phản ánh kèm ảnh chứng từ?",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary
                )
                Text(
                    text = "Mở mục Kiến nghị - Khiếu nại để gửi phản ánh trực tiếp cho Kế toán & QLDA.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary
                )
            }
        }
    }
}

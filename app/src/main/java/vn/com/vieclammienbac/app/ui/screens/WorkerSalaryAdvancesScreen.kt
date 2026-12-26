package vn.com.vieclammienbac.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.SalaryAdvanceBadgeTone
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.data.WorkerSalaryAdvanceEvidencePhoto
import vn.com.vieclammienbac.app.data.WorkerSalaryAdvanceItem
import vn.com.vieclammienbac.app.data.WorkerSalaryAdvanceSummary
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.VlmbZoomableImageLightboxDialog
import vn.com.vieclammienbac.app.ui.components.decodeLightboxSampledBitmap
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums

private const val SALARY_ADVANCE_PAGE_SIZE = 25
private const val SALARY_ADVANCE_THUMB_MAX_DIM_PX = 360
private const val SALARY_ADVANCE_PHOTO_CACHE_LIMIT = 30

private data class SalaryAdvanceLightboxTarget(
    val item: WorkerSalaryAdvanceItem,
    val photo: WorkerSalaryAdvanceEvidencePhoto
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerSalaryAdvancesScreen(
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onBrowseJobs: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMonth by rememberSaveable { mutableStateOf<String?>(null) }
    var availableMonths by remember { mutableStateOf<List<String>>(emptyList()) }
    var items by remember { mutableStateOf<List<WorkerSalaryAdvanceItem>>(emptyList()) }
    var summary by remember { mutableStateOf(WorkerSalaryAdvanceSummary()) }
    var total by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(1) }
    var featureUnavailable by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var loadMoreRetryNonce by remember { mutableIntStateOf(0) }
    var isManualRefresh by remember { mutableStateOf(false) }

    val photoCache = remember { mutableStateMapOf<String, ByteArray>() }
    val photoCacheOrder = remember { mutableStateListOf<String>() }
    var lightboxTarget by remember { mutableStateOf<SalaryAdvanceLightboxTarget?>(null) }

    fun putCachedPhoto(key: String, bytes: ByteArray) {
        photoCacheOrder.remove(key)
        photoCacheOrder.add(key)
        photoCache[key] = bytes
        while (photoCacheOrder.size > SALARY_ADVANCE_PHOTO_CACHE_LIMIT) {
            val evicted = photoCacheOrder.removeAt(0)
            photoCache.remove(evicted)
        }
    }

    LaunchedEffect(workerService, selectedMonth, refreshNonce) {
        val showPullSpinner = isManualRefresh
        isManualRefresh = false
        if (showPullSpinner && items.isNotEmpty()) {
            refreshing = true
        } else {
            loading = true
        }
        errorMsg = null
        loadMoreError = null
        try {
            val res = workerService.fetchSalaryAdvances(
                month = selectedMonth,
                page = 1,
                pageSize = SALARY_ADVANCE_PAGE_SIZE
            )
            featureUnavailable = res.featureUnavailable
            if (!res.featureUnavailable) {
                items = res.items
                summary = res.summary
                total = res.total
                currentPage = res.page.coerceAtLeast(1)
                if (res.availableMonths.isNotEmpty()) {
                    availableMonths = res.availableMonths
                }
            } else {
                items = emptyList()
                total = 0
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
            errorMsg = "Không thể tải lịch sử ứng lương. Vui lòng thử lại."
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(workerService, selectedMonth, currentPage, loadMoreRetryNonce) {
        if (currentPage <= 1 || featureUnavailable) return@LaunchedEffect
        loadingMore = true
        loadMoreError = null
        try {
            val res = workerService.fetchSalaryAdvances(
                month = selectedMonth,
                page = currentPage,
                pageSize = SALARY_ADVANCE_PAGE_SIZE
            )
            if (res.featureUnavailable) {
                featureUnavailable = true
                return@LaunchedEffect
            }
            val existingIds = items.mapTo(HashSet()) { it.requestId }
            items = items + res.items.filter { it.requestId !in existingIds }
            total = res.total
            summary = res.summary
            if (res.availableMonths.isNotEmpty()) {
                availableMonths = res.availableMonths
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            loadMoreError = e.message
        } catch (_: Exception) {
            loadMoreError = "Không tải thêm được phiếu ứng lương."
        } finally {
            loadingMore = false
        }
    }

    val triggerRefresh: () -> Unit = {
        isManualRefresh = true
        currentPage = 1
        refreshNonce++
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = triggerRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("vlmb_payroll_screen")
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
                        PublicSectionHeading(title = "Lịch sử ứng lương")
                        Text(
                            text = "Theo dõi khoản tạm ứng và ảnh chứng từ",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                    IconButton(
                        onClick = triggerRefresh,
                        enabled = !loading && !refreshing,
                        modifier = Modifier.testTag("salary_advances_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Làm mới",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (featureUnavailable) {
                item(key = "feature_unavailable") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .vlmbCardSurface()
                            .padding(20.dp)
                            .testTag("salary_advances_feature_unavailable"),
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
                            text = WorkerPortalService.SALARY_ADVANCE_FEATURE_PENDING_MSG,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Lịch sử ứng lương và ảnh chứng từ của bạn sẽ tự động hiển thị tại đây ngay khi phân hệ được bật.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = triggerRefresh,
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Thử lại", fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = onBrowseJobs,
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("payroll_browse_jobs_button")
                            ) {
                                Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Xem việc", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            } else {
                item(key = "summary_card") {
                    SalaryAdvanceSummaryCard(summary = summary)
                }

                if (availableMonths.isNotEmpty()) {
                    item(key = "month_chips") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advances_month_chips")
                        ) {
                            item(key = "chip_ALL") {
                                SalaryAdvanceFilterChip(
                                    label = "Tất cả",
                                    selected = selectedMonth == null,
                                    onClick = {
                                        if (selectedMonth != null) {
                                            selectedMonth = null
                                            currentPage = 1
                                        }
                                    },
                                    modifier = Modifier.testTag("salary_advances_month_chip_ALL")
                                )
                            }
                            items(availableMonths, key = { "chip_$it" }) { ym ->
                                SalaryAdvanceFilterChip(
                                    label = WorkerPortalService.formatSalaryAdvanceMonthLabel(ym),
                                    selected = selectedMonth == ym,
                                    onClick = {
                                        if (selectedMonth != ym) {
                                            selectedMonth = ym
                                            currentPage = 1
                                        }
                                    },
                                    modifier = Modifier.testTag("salary_advances_month_chip_$ym")
                                )
                            }
                        }
                    }
                }

                when {
                    loading -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    !errorMsg.isNullOrBlank() -> {
                        item(key = "error") {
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
                                    Text(
                                        text = errorMsg.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = SemanticColors.ErrorText
                                    )
                                    OutlinedButton(
                                        onClick = triggerRefresh,
                                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                        modifier = Modifier.testTag("salary_advances_retry_button")
                                    ) {
                                        Text("Thử lại", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }

                    items.isEmpty() -> {
                        item(key = "empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .vlmbCardSurface()
                                    .padding(24.dp)
                                    .testTag("salary_advances_empty_state"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = SemanticColors.TextMuted,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = if (selectedMonth == null) {
                                        "Chưa có phiếu ứng lương nào"
                                    } else {
                                        "Không có phiếu ứng lương trong ${WorkerPortalService.formatSalaryAdvanceMonthLabel(selectedMonth.orEmpty())}"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SemanticColors.TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Khi bạn có yêu cầu ứng lương hoặc nhận tiền ứng, chi tiết và ảnh chứng từ sẽ hiển thị tại đây.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    else -> {
                        item(key = "count_label") {
                            Text(
                                text = "Hiển thị ${items.size}/$total phiếu",
                                style = MaterialTheme.typography.labelMedium.tabularNums(),
                                color = SemanticColors.TextSecondary,
                                modifier = Modifier.testTag("salary_advances_count_label")
                            )
                        }

                        items(items, key = { it.requestId.ifBlank { it.voucherCode } }) { item ->
                            SalaryAdvanceItemCard(
                                item = item,
                                workerService = workerService,
                                photoCache = photoCache,
                                onCachePhoto = ::putCachedPhoto,
                                onSessionExpired = onSessionExpired,
                                onOpenPhoto = { photo ->
                                    lightboxTarget = SalaryAdvanceLightboxTarget(item = item, photo = photo)
                                }
                            )
                        }

                        if (!loadMoreError.isNullOrBlank()) {
                            item(key = "load_more_error") {
                                Surface(
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    color = SemanticColors.ErrorBg,
                                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = loadMoreError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.ErrorText,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        if (items.size < total) {
                            item(key = "load_more") {
                                OutlinedButton(
                                    onClick = {
                                        if (!loadingMore) {
                                            if (!loadMoreError.isNullOrBlank()) {
                                                loadMoreRetryNonce++
                                            } else {
                                                currentPage++
                                            }
                                        }
                                    },
                                    enabled = !loadingMore,
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("salary_advances_load_more_button")
                                ) {
                                    Text(
                                        text = when {
                                            loadingMore -> "Đang tải thêm…"
                                            !loadMoreError.isNullOrBlank() -> "Thử tải thêm lại"
                                            else -> "Xem thêm (${total - items.size} phiếu còn lại)"
                                        },
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Subtle bottom notice about future periodic payslips
            item(key = "payslip_notice") {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = SemanticColors.SurfaceSubtle,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("salary_advances_payslip_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = SemanticColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Bảng lương theo kỳ",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextPrimary
                            )
                            Text(
                                text = "Phiếu lương hàng tháng sẽ hiển thị song song tại mục này khi được phát hành.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    lightboxTarget?.let { target ->
        val cacheKey = "${target.item.requestId}:${target.photo.version}"
        var bytes by remember(cacheKey) { mutableStateOf(photoCache[cacheKey]) }
        var photoLoading by remember(cacheKey) { mutableStateOf(bytes == null) }
        var photoError by remember(cacheKey) { mutableStateOf<String?>(null) }
        var retryNonce by remember(cacheKey) { mutableIntStateOf(0) }

        LaunchedEffect(cacheKey, retryNonce) {
            if (bytes != null && retryNonce == 0) {
                photoLoading = false
                return@LaunchedEffect
            }
            photoLoading = true
            photoError = null
            try {
                val loaded = workerService.fetchSalaryAdvanceEvidencePhoto(
                    requestId = target.item.requestId,
                    version = target.photo.version
                )
                putCachedPhoto(cacheKey, loaded)
                bytes = loaded
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    lightboxTarget = null
                    onSessionExpired()
                    return@LaunchedEffect
                }
                photoError = e.message
            } catch (_: Exception) {
                photoError = "Không tải được ảnh chứng từ."
            } finally {
                photoLoading = false
            }
        }

        VlmbZoomableImageLightboxDialog(
            title = WorkerPortalService.formatSalaryAdvanceEvidenceKindVi(target.photo.evidenceKind),
            subtitle = buildString {
                if (target.item.voucherCode.isNotBlank()) append(target.item.voucherCode).append(" · ")
                append("Ảnh v").append(target.photo.version)
            },
            imageBytes = bytes,
            loading = photoLoading,
            errorMessage = photoError,
            onRetry = { retryNonce++ },
            onDismiss = { lightboxTarget = null },
            dialogTestTag = "salary_advance_photo_viewer_dialog"
        )
    }
}

@Composable
private fun SalaryAdvanceSummaryCard(
    summary: WorkerSalaryAdvanceSummary
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp)
            .testTag("salary_advances_summary_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SalaryAdvanceKpiTile(
                label = "Đã nhận ứng",
                value = WorkerPortalService.formatVnd(summary.disbursedAmountVnd),
                subtitle = "${summary.disbursedCount} phiếu đã chi",
                accentColor = SemanticColors.SuccessText,
                bgColor = SemanticColors.HeroIncomeBg,
                borderColor = SemanticColors.HeroIncomeBorder,
                modifier = Modifier.weight(1f)
            )
            SalaryAdvanceKpiTile(
                label = "Tháng này",
                value = WorkerPortalService.formatVnd(summary.thisMonthAmountVnd),
                subtitle = "Tổng phát sinh tháng",
                accentColor = MaterialTheme.colorScheme.primary,
                bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SalaryAdvanceKpiTile(
                label = "Đã duyệt",
                value = WorkerPortalService.formatVnd(summary.approvedAmountVnd),
                subtitle = "${summary.approvedCount} phiếu",
                accentColor = SemanticColors.InfoText,
                bgColor = SemanticColors.InfoBg.copy(alpha = 0.65f),
                borderColor = SemanticColors.InfoBorder,
                modifier = Modifier.weight(1f)
            )
            SalaryAdvanceKpiTile(
                label = "Chờ xử lý",
                value = "${summary.pendingCount} phiếu",
                subtitle = "Tổng ${summary.totalCount} phiếu",
                accentColor = SemanticColors.WarningText,
                bgColor = SemanticColors.WarningBg.copy(alpha = 0.7f),
                borderColor = SemanticColors.WarningBorder,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SalaryAdvanceKpiTile(
    label: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.tabularNums(),
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = SemanticColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SalaryAdvanceFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else SemanticColors.SurfaceBorder
        ),
        modifier = modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else SemanticColors.TextPrimary,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun SalaryAdvanceItemCard(
    item: WorkerSalaryAdvanceItem,
    workerService: WorkerPortalService,
    photoCache: Map<String, ByteArray>,
    onCachePhoto: (String, ByteArray) -> Unit,
    onSessionExpired: () -> Unit,
    onOpenPhoto: (WorkerSalaryAdvanceEvidencePhoto) -> Unit
) {
    val badge = remember(item) { WorkerPortalService.resolveSalaryAdvanceStatusBadge(item) }
    val (badgeBg, badgeFg, badgeBorder, badgeIcon) = when (badge.tone) {
        SalaryAdvanceBadgeTone.SUCCESS -> Quadruple(
            SemanticColors.SuccessBg,
            SemanticColors.SuccessText,
            SemanticColors.SuccessBorder,
            Icons.Default.CheckCircle
        )
        SalaryAdvanceBadgeTone.INFO -> Quadruple(
            SemanticColors.InfoBg,
            SemanticColors.InfoText,
            SemanticColors.InfoBorder,
            Icons.Default.Info
        )
        SalaryAdvanceBadgeTone.WARNING -> Quadruple(
            SemanticColors.WarningBg,
            SemanticColors.WarningText,
            SemanticColors.WarningBorder,
            Icons.Default.Schedule
        )
        SalaryAdvanceBadgeTone.ERROR -> Quadruple(
            SemanticColors.ErrorBg,
            SemanticColors.ErrorText,
            SemanticColors.ErrorBorder,
            Icons.Default.ErrorOutline
        )
        SalaryAdvanceBadgeTone.NEUTRAL -> Quadruple(
            SemanticColors.SurfaceSubtle,
            SemanticColors.TextSecondary,
            SemanticColors.SurfaceBorder,
            Icons.Default.Info
        )
    }
    val isBankTransfer = item.paymentMethod.equals("BANK_TRANSFER", ignoreCase = true)
    val paymentLabel = WorkerPortalService.formatSalaryAdvancePaymentMethodVi(item.paymentMethod)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp)
            .testTag("salary_advance_card_${item.requestId.ifBlank { item.voucherCode }}"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Voucher code + Status pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                color = SemanticColors.SurfaceSubtle,
                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder)
            ) {
                Text(
                    text = item.voucherCode.ifBlank { "UL-..." },
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            VlmbStatusBadge(
                text = badge.label,
                icon = badgeIcon,
                containerColor = badgeBg,
                contentColor = badgeFg,
                borderColor = badgeBorder
            )
        }

        // Amount + Payment method badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = WorkerPortalService.formatVnd(item.requestedAmountVnd),
                style = MaterialTheme.typography.titleLarge.tabularNums(),
                fontWeight = FontWeight.ExtraBold,
                color = SemanticColors.TextPrimary
            )
            VlmbStatusBadge(
                text = paymentLabel,
                icon = if (isBankTransfer) Icons.Default.AccountBalance else Icons.Default.Payments,
                containerColor = if (isBankTransfer) SemanticColors.InfoBg.copy(alpha = 0.7f) else SemanticColors.SurfaceSubtle,
                contentColor = if (isBankTransfer) SemanticColors.InfoText else SemanticColors.TextSecondary,
                borderColor = if (isBankTransfer) SemanticColors.InfoBorder else SemanticColors.SurfaceBorder
            )
        }

        // Project / Employee code / Dates
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbMutedTile()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val projectLine = buildString {
                if (item.projectName.isNotBlank()) append(item.projectName)
                if (item.employeeCode.isNotBlank()) {
                    if (isNotEmpty()) append(" · ")
                    append(item.employeeCode)
                }
            }.ifBlank { "Không rõ dự án" }
            Text(
                text = projectLine,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextPrimary
            )
            item.effectiveDate?.takeIf { it.isNotBlank() }?.let { eff ->
                Text(
                    text = "Ngày hiệu lực: ${VlmbAttendanceDateUtils.formatIsoDateVi(eff.take(10))}",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextSecondary
                )
            }
            if (item.isDisbursed && !item.disbursedAt.isNullOrBlank()) {
                Text(
                    text = "Đã chi lúc: ${VlmbAttendanceDateUtils.formatTimestampVi(item.disbursedAt)}",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.SuccessText
                )
            } else if (!item.decidedAt.isNullOrBlank()) {
                Text(
                    text = "Cập nhật: ${VlmbAttendanceDateUtils.formatTimestampVi(item.decidedAt)}",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextSecondary
                )
            }
        }

        // Evidence photos strip
        if (item.evidencePhotos.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Ảnh chứng từ (${item.evidencePhotos.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(item.evidencePhotos, key = { "${item.requestId}_v${it.version}" }) { photo ->
                        val cacheKey = "${item.requestId}:${photo.version}"
                        SalaryAdvanceEvidenceThumbnail(
                            requestId = item.requestId,
                            photo = photo,
                            cachedBytes = photoCache[cacheKey],
                            workerService = workerService,
                            onLoaded = { bytes -> onCachePhoto(cacheKey, bytes) },
                            onSessionExpired = onSessionExpired,
                            onClick = { onOpenPhoto(photo) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SalaryAdvanceEvidenceThumbnail(
    requestId: String,
    photo: WorkerSalaryAdvanceEvidencePhoto,
    cachedBytes: ByteArray?,
    workerService: WorkerPortalService,
    onLoaded: (ByteArray) -> Unit,
    onSessionExpired: () -> Unit,
    onClick: () -> Unit
) {
    var loading by remember(requestId, photo.version) { mutableStateOf(cachedBytes == null) }
    var failed by remember(requestId, photo.version) { mutableStateOf(false) }
    var retryNonce by remember(requestId, photo.version) { mutableIntStateOf(0) }

    LaunchedEffect(requestId, photo.version, cachedBytes, retryNonce) {
        if (cachedBytes != null && retryNonce == 0) {
            loading = false
            failed = false
            return@LaunchedEffect
        }
        loading = true
        failed = false
        try {
            val bytes = workerService.fetchSalaryAdvanceEvidencePhoto(requestId, photo.version)
            onLoaded(bytes)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            failed = true
        } catch (_: Exception) {
            failed = true
        } finally {
            loading = false
        }
    }

    val bitmap by produceState<ImageBitmap?>(initialValue = null, key1 = cachedBytes) {
        val raw = cachedBytes ?: run {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.Default) {
            decodeLightboxSampledBitmap(raw, SALARY_ADVANCE_THUMB_MAX_DIM_PX)
        }
    }

    val caption = WorkerPortalService.formatSalaryAdvanceEvidenceKindVi(photo.evidenceKind)

    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = SemanticColors.SurfaceSubtle,
        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
        modifier = Modifier
            .width(104.dp)
            .height(104.dp)
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .clickable {
                if (failed) {
                    retryNonce++
                } else {
                    onClick()
                }
            }
            .testTag("salary_advance_photo_${requestId}_v${photo.version}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when {
                bitmap != null -> {
                    Image(
                        bitmap = bitmap!!,
                        contentDescription = caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SemanticColors.SurfaceSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }

                failed -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.BrokenImage,
                            contentDescription = "Thử tải lại ảnh",
                            tint = SemanticColors.TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Thử lại",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                else -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = caption,
                            tint = SemanticColors.TextMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Bottom label strip
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xB30F172A))
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            ) {
                Text(
                    text = caption,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

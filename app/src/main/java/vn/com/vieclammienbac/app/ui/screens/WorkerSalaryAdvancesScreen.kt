package vn.com.vieclammienbac.app.ui.screens

import android.util.LruCache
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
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
import java.math.BigDecimal
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger

private const val SALARY_ADVANCE_PAGE_SIZE = 25
private const val SALARY_ADVANCE_THUMB_MAX_DIM_PX = 360
private const val SALARY_ADVANCE_PHOTO_CACHE_MAX_BYTES = 16 * 1024 * 1024
private const val SALARY_ADVANCE_PHOTO_CACHE_ITEM_MAX_BYTES = 4 * 1024 * 1024

internal data class SalaryAdvancePeriodMetrics(
    val periodLabel: String,
    val disbursedAmountVnd: String,
    val disbursedCount: Int,
    val waitingAmountVnd: String,
    val waitingAmountKnown: Boolean,
    val waitingCount: Int,
    val totalCount: Int,
    val otherCount: Int
)

private val SALARY_ADVANCE_MONTH_SORT_REGEX = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
private val WAITING_ADVANCE_STATES = setOf("APPROVED", "OPEN", "NEEDS_INFO")

internal fun orderedSalaryAdvanceMonths(availableMonths: List<String>): List<String> =
    availableMonths
        .map { it.trim() }
        .filter { SALARY_ADVANCE_MONTH_SORT_REGEX.matches(it) }
        .distinct()
        .sortedDescending()

internal fun resolveDefaultSalaryAdvanceMonth(
    currentVnMonth: String,
    availableMonths: List<String>
): String? {
    val ordered = orderedSalaryAdvanceMonths(availableMonths)
    if (ordered.isEmpty()) return null
    val normalizedCurrent = currentVnMonth.trim()
    return if (normalizedCurrent in ordered) normalizedCurrent else ordered.first()
}

private fun parseSafeBigDecimal(raw: String?): BigDecimal {
    val clean = raw?.trim().orEmpty()
    if (clean.isEmpty()) return BigDecimal.ZERO
    return runCatching { BigDecimal(clean) }.getOrDefault(BigDecimal.ZERO)
}

internal fun computeSalaryAdvancePeriodMetrics(
    items: List<WorkerSalaryAdvanceItem>,
    total: Int,
    summary: WorkerSalaryAdvanceSummary?,
    selectedMonth: String?
): SalaryAdvancePeriodMetrics {
    val periodLabel = selectedMonth
        ?.takeIf { it.isNotBlank() }
        ?.let { WorkerPortalService.formatSalaryAdvanceMonthLabel(it) }
        ?: "Tất cả"

    val allItemsLoaded = items.size >= total && (items.isNotEmpty() || total == 0)
    if (allItemsLoaded) {
        var disbursedAmt = BigDecimal.ZERO
        var disbursedCount = 0
        var waitingAmt = BigDecimal.ZERO
        var waitingCount = 0
        var otherCount = 0
        items.forEach { item ->
            val amt = parseSafeBigDecimal(item.requestedAmountVnd)
            val state = item.requestState.trim().uppercase(Locale.ROOT)
            when {
                item.isDisbursed -> {
                    disbursedCount++
                    disbursedAmt = disbursedAmt.add(amt)
                }
                state in WAITING_ADVANCE_STATES -> {
                    waitingCount++
                    waitingAmt = waitingAmt.add(amt)
                }
                else -> {
                    otherCount++
                }
            }
        }
        return SalaryAdvancePeriodMetrics(
            periodLabel = periodLabel,
            disbursedAmountVnd = disbursedAmt.toPlainString(),
            disbursedCount = disbursedCount,
            waitingAmountVnd = waitingAmt.toPlainString(),
            waitingAmountKnown = true,
            waitingCount = waitingCount,
            totalCount = items.size,
            otherCount = otherCount
        )
    }

    val safeSummary = summary ?: WorkerSalaryAdvanceSummary(totalCount = total)
    val disbursedCount = safeSummary.disbursedCount.coerceAtLeast(0)
    val disbursedAmt = parseSafeBigDecimal(safeSummary.disbursedAmountVnd).max(BigDecimal.ZERO)
    val approvedNotDisbursedCount = (safeSummary.approvedCount - disbursedCount).coerceAtLeast(0)
    val approvedAmt = parseSafeBigDecimal(safeSummary.approvedAmountVnd).max(BigDecimal.ZERO)
    val approvedNotDisbursedAmt = approvedAmt.subtract(disbursedAmt).max(BigDecimal.ZERO)
    val pendingCount = safeSummary.pendingCount.coerceAtLeast(0)
    val waitingCount = approvedNotDisbursedCount + pendingCount
    val waitingAmountKnown = waitingCount == 0 || pendingCount == 0
    val totalCount = maxOf(safeSummary.totalCount, total, disbursedCount + waitingCount)
    val otherCount = (totalCount - disbursedCount - waitingCount).coerceAtLeast(0)

    return SalaryAdvancePeriodMetrics(
        periodLabel = periodLabel,
        disbursedAmountVnd = disbursedAmt.toPlainString(),
        disbursedCount = disbursedCount,
        waitingAmountVnd = if (waitingCount == 0) "0" else approvedNotDisbursedAmt.toPlainString(),
        waitingAmountKnown = waitingAmountKnown,
        waitingCount = waitingCount,
        totalCount = totalCount,
        otherCount = otherCount
    )
}

private data class SalaryAdvanceLightboxTarget(
    val item: WorkerSalaryAdvanceItem,
    val photo: WorkerSalaryAdvanceEvidencePhoto
)

private data class SalaryAdvanceLoadTrigger(
    val id: Int,
    val month: String?,
    val page: Int,
    val isPullRefresh: Boolean
)

private sealed interface ThumbnailDecodeState {
    data object Idle : ThumbnailDecodeState
    data object Decoding : ThumbnailDecodeState
    data class Ready(val bitmap: ImageBitmap) : ThumbnailDecodeState
    data object Failed : ThumbnailDecodeState
}

/**
 * Byte-bounded LRU cache + single-flight loader so thumbnails and lightbox share
 * one in-flight HTTP call per evidence photo and memory stays capped at 16 MB.
 */
private class SalaryAdvancePhotoStore(
    private val workerService: WorkerPortalService
) {
    private val cache = object : LruCache<String, ByteArray>(SALARY_ADVANCE_PHOTO_CACHE_MAX_BYTES) {
        override fun sizeOf(key: String, value: ByteArray): Int = value.size.coerceAtLeast(1)
    }
    private val inFlightLock = Any()
    private val inFlight = mutableMapOf<String, Deferred<ByteArray>>()

    fun get(cacheKey: String): ByteArray? = cache.get(cacheKey)

    fun put(cacheKey: String, bytes: ByteArray) {
        if (bytes.isEmpty() || bytes.size > SALARY_ADVANCE_PHOTO_CACHE_ITEM_MAX_BYTES) return
        cache.put(cacheKey, bytes)
    }

    suspend fun loadOrJoin(
        scope: CoroutineScope,
        requestId: String,
        version: Int,
        forceRefresh: Boolean = false
    ): ByteArray {
        val cacheKey = "$requestId:$version"
        if (!forceRefresh) {
            cache.get(cacheKey)?.let { return it }
        }
        val deferred = synchronized(inFlightLock) {
            val existing = inFlight[cacheKey]
            if (existing != null && existing.isActive) {
                existing
            } else {
                val created = scope.async {
                    try {
                        val bytes = workerService.fetchSalaryAdvanceEvidencePhoto(requestId, version)
                        put(cacheKey, bytes)
                        bytes
                    } finally {
                        synchronized(inFlightLock) {
                            inFlight.remove(cacheKey)
                        }
                    }
                }
                inFlight[cacheKey] = created
                created
            }
        }
        return deferred.await()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerSalaryAdvancesScreen(
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onBrowseJobs: () -> Unit,
    initialMonthOverride: String? = null,
    embeddedInHub: Boolean = false,
    onJumpToPayslips: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val loaderScope = rememberCoroutineScope()
    val photoStore = remember(workerService) { SalaryAdvancePhotoStore(workerService) }

    val currentVnMonth = remember { VlmbAttendanceDateUtils.todayIsoVietnam().substring(0, 7) }
    val normalizedOverride = remember(initialMonthOverride) {
        initialMonthOverride?.trim()?.takeIf { SALARY_ADVANCE_MONTH_SORT_REGEX.matches(it) }
    }
    var selectedMonth by rememberSaveable { mutableStateOf<String?>(normalizedOverride ?: currentVnMonth) }
    var hasAutoResolvedInitialMonth by rememberSaveable { mutableStateOf(normalizedOverride != null) }
    var availableMonths by remember { mutableStateOf<List<String>>(emptyList()) }
    var items by remember { mutableStateOf<List<WorkerSalaryAdvanceItem>>(emptyList()) }
    var summary by remember { mutableStateOf<WorkerSalaryAdvanceSummary?>(null) }
    var total by remember { mutableIntStateOf(0) }
    var currentPage by remember { mutableIntStateOf(1) }
    var featureUnavailable by remember { mutableStateOf(false) }

    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }

    val loadCounter = remember { AtomicInteger(0) }
    var loadTrigger by remember(workerService) {
        mutableStateOf(
            SalaryAdvanceLoadTrigger(
                id = loadCounter.incrementAndGet(),
                month = selectedMonth,
                page = 1,
                isPullRefresh = false
            )
        )
    }
    var lightboxTarget by remember { mutableStateOf<SalaryAdvanceLightboxTarget?>(null) }

    fun dispatchLoad(month: String?, page: Int, isPullRefresh: Boolean = false) {
        selectedMonth = month
        currentPage = page
        loadTrigger = SalaryAdvanceLoadTrigger(
            id = loadCounter.incrementAndGet(),
            month = month,
            page = page,
            isPullRefresh = isPullRefresh
        )
    }

    LaunchedEffect(normalizedOverride) {
        if (normalizedOverride != null && normalizedOverride != selectedMonth) {
            hasAutoResolvedInitialMonth = true
            dispatchLoad(month = normalizedOverride, page = 1, isPullRefresh = false)
        }
    }

    LaunchedEffect(workerService, loadTrigger) {
        val trigger = loadTrigger
        val reqId = trigger.id
        val isPageOne = trigger.page <= 1
        val isPull = isPageOne && trigger.isPullRefresh && items.isNotEmpty()

        if (isPageOne) {
            if (isPull) {
                refreshing = true
                loading = false
            } else {
                loading = true
                refreshing = false
                summary = null
                items = emptyList()
                total = 0
            }
            loadingMore = false
            errorMsg = null
            loadMoreError = null
        } else {
            loadingMore = true
            loadMoreError = null
        }

        try {
            val res = workerService.fetchSalaryAdvances(
                month = trigger.month,
                page = trigger.page,
                pageSize = SALARY_ADVANCE_PAGE_SIZE
            )
            if (reqId != loadCounter.get()) return@LaunchedEffect

            featureUnavailable = res.featureUnavailable
            if (res.featureUnavailable) {
                items = emptyList()
                summary = null
                total = 0
                currentPage = 1
                return@LaunchedEffect
            }

            if (res.availableMonths.isNotEmpty()) {
                availableMonths = orderedSalaryAdvanceMonths(res.availableMonths)
            }
            if (!hasAutoResolvedInitialMonth) {
                hasAutoResolvedInitialMonth = true
                val preferredMonth = resolveDefaultSalaryAdvanceMonth(
                    currentVnMonth = currentVnMonth,
                    availableMonths = res.availableMonths
                )
                if (preferredMonth != trigger.month) {
                    dispatchLoad(month = preferredMonth, page = 1, isPullRefresh = false)
                    return@LaunchedEffect
                }
            }
            if (isPageOne) {
                items = res.items
                summary = res.summary
                total = res.total
                currentPage = res.page.coerceAtLeast(1)
            } else {
                val existingIds = items.mapTo(HashSet()) { it.requestId }
                val newItems = res.items.filter { it.requestId !in existingIds }
                val merged = items + newItems
                items = merged
                summary = res.summary
                total = if (newItems.isEmpty()) merged.size else res.total
                currentPage = res.page.coerceAtLeast(trigger.page)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (reqId != loadCounter.get()) return@LaunchedEffect
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            if (isPageOne) {
                summary = null
                items = emptyList()
                total = 0
                errorMsg = e.message
            } else {
                loadMoreError = e.message
            }
        } catch (_: Exception) {
            if (reqId != loadCounter.get()) return@LaunchedEffect
            if (isPageOne) {
                summary = null
                items = emptyList()
                total = 0
                errorMsg = "Không thể tải lịch sử ứng lương. Vui lòng thử lại."
            } else {
                loadMoreError = "Không tải thêm được phiếu ứng lương."
            }
        } finally {
            if (reqId == loadCounter.get()) {
                loading = false
                refreshing = false
                loadingMore = false
            }
        }
    }

    val triggerPullRefresh: () -> Unit = {
        dispatchLoad(month = selectedMonth, page = 1, isPullRefresh = true)
    }

    val triggerRetryFirstPage: () -> Unit = {
        dispatchLoad(month = selectedMonth, page = 1, isPullRefresh = false)
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = triggerPullRefresh,
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag(if (embeddedInHub) "worker_salary_advances_tab_content" else "vlmb_payroll_screen")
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
                        onClick = triggerPullRefresh,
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
                                onClick = triggerRetryFirstPage,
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
                if (availableMonths.isNotEmpty()) {
                    item(key = "month_chips") {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("salary_advances_month_chips")
                        ) {
                            items(availableMonths, key = { "chip_$it" }) { ym ->
                                SalaryAdvanceFilterChip(
                                    label = WorkerPortalService.formatSalaryAdvanceMonthLabel(ym),
                                    selected = selectedMonth == ym,
                                    onClick = {
                                        if (selectedMonth != ym) {
                                            dispatchLoad(month = ym, page = 1, isPullRefresh = false)
                                        }
                                    },
                                    modifier = Modifier.testTag("salary_advances_month_chip_$ym")
                                )
                            }
                            item(key = "chip_ALL") {
                                SalaryAdvanceFilterChip(
                                    label = "Tất cả",
                                    selected = selectedMonth == null,
                                    onClick = {
                                        if (selectedMonth != null) {
                                            dispatchLoad(month = null, page = 1, isPullRefresh = false)
                                        }
                                    },
                                    modifier = Modifier.testTag("salary_advances_month_chip_ALL")
                                )
                            }
                        }
                    }
                }

                if (!loading && errorMsg.isNullOrBlank() && (summary != null || items.isNotEmpty())) {
                    val metrics = computeSalaryAdvancePeriodMetrics(
                        items = items,
                        total = total,
                        summary = summary,
                        selectedMonth = selectedMonth
                    )
                    item(key = "summary_card") {
                        SalaryAdvanceSummaryCard(metrics = metrics)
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
                                        onClick = triggerRetryFirstPage,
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
                                photoStore = photoStore,
                                loaderScope = loaderScope,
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
                                            val nextPage = if (!loadMoreError.isNullOrBlank()) currentPage else currentPage + 1
                                            dispatchLoad(month = selectedMonth, page = nextPage, isPullRefresh = false)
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

            // Helpful shortcut to Payslips when embedded in Payroll Hub
            item(key = "payslip_notice") {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = SemanticColors.SurfaceSubtle,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .let { base ->
                            if (onJumpToPayslips != null) {
                                base.clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
                                    .clickable(onClick = onJumpToPayslips)
                            } else {
                                base
                            }
                        }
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
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Đối chiếu Phiếu lương hàng tháng",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextPrimary
                            )
                            Text(
                                text = "Các khoản đã ứng lương sẽ được khấu trừ minh bạch trên mục Phiếu lương theo từng kỳ.",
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
        var bytes by remember(cacheKey) { mutableStateOf(photoStore.get(cacheKey)) }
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
                val loaded = photoStore.loadOrJoin(
                    scope = loaderScope,
                    requestId = target.item.requestId,
                    version = target.photo.version,
                    forceRefresh = retryNonce > 0
                )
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
            imageBytes = if (photoError.isNullOrBlank()) bytes else null,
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
    metrics: SalaryAdvancePeriodMetrics
) {
    val totalSubtitle = when {
        metrics.otherCount > 0 -> "${metrics.otherCount} từ chối / khác"
        metrics.disbursedCount > 0 && metrics.waitingCount > 0 ->
            "${metrics.disbursedCount} đã nhận · ${metrics.waitingCount} chờ"
        metrics.disbursedCount > 0 -> "Đã nhận đủ"
        metrics.waitingCount > 0 -> "Đang chờ xử lý"
        else -> "Chưa phát sinh"
    }
    val hasWaiting = metrics.waitingCount > 0
    val waitingValue = if (metrics.waitingAmountKnown) {
        WorkerPortalService.formatVnd(metrics.waitingAmountVnd)
    } else {
        "${metrics.waitingCount} phiếu"
    }
    val waitingSubtitle = if (metrics.waitingAmountKnown) {
        "${metrics.waitingCount} phiếu chờ nhận"
    } else {
        "Đang chờ duyệt / chi"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp)
            .testTag("salary_advances_summary_card"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Primary prominent hero card: Đã nhận tiền
        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            color = SemanticColors.HeroIncomeBg,
            border = BorderStroke(1.dp, SemanticColors.HeroIncomeBorder),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("salary_advances_kpi_disbursed")
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đã nhận tiền",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.SuccessText
                    )
                    Surface(
                        shape = CircleShape,
                        color = SemanticColors.SuccessBg,
                        border = BorderStroke(1.dp, SemanticColors.SuccessBorder)
                    ) {
                        Text(
                            text = metrics.periodLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.SuccessText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = WorkerPortalService.formatVnd(metrics.disbursedAmountVnd),
                    style = MaterialTheme.typography.headlineSmall.tabularNums(),
                    fontWeight = FontWeight.ExtraBold,
                    color = SemanticColors.SuccessText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${metrics.disbursedCount} phiếu đã nhận",
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    color = SemanticColors.TextSecondary
                )
            }
        }

        // Secondary row: 2 crisp strictly disjoint cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SalaryAdvanceKpiTile(
                label = "Đang chờ nhận",
                value = waitingValue,
                subtitle = waitingSubtitle,
                accentColor = if (hasWaiting) SemanticColors.WarningText else SemanticColors.TextPrimary,
                bgColor = if (hasWaiting) SemanticColors.WarningBg.copy(alpha = 0.72f) else SemanticColors.SurfaceSubtle,
                borderColor = if (hasWaiting) SemanticColors.WarningBorder else SemanticColors.SurfaceBorder,
                modifier = Modifier
                    .weight(1f)
                    .testTag("salary_advances_kpi_waiting")
            )
            SalaryAdvanceKpiTile(
                label = "Tổng phiếu",
                value = "${metrics.totalCount} phiếu",
                subtitle = totalSubtitle,
                accentColor = MaterialTheme.colorScheme.primary,
                bgColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                modifier = Modifier
                    .weight(1f)
                    .testTag("salary_advances_kpi_total")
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
    photoStore: SalaryAdvancePhotoStore,
    loaderScope: CoroutineScope,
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
                    text = "Ngày ứng: ${VlmbAttendanceDateUtils.formatIsoDateVi(eff.take(10))}",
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
                        SalaryAdvanceEvidenceThumbnail(
                            requestId = item.requestId,
                            photo = photo,
                            photoStore = photoStore,
                            loaderScope = loaderScope,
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
    photoStore: SalaryAdvancePhotoStore,
    loaderScope: CoroutineScope,
    onSessionExpired: () -> Unit,
    onClick: () -> Unit
) {
    val cacheKey = "$requestId:${photo.version}"
    var localBytes by remember(cacheKey) { mutableStateOf(photoStore.get(cacheKey)) }
    var loading by remember(cacheKey) { mutableStateOf(localBytes == null) }
    var fetchFailed by remember(cacheKey) { mutableStateOf(false) }
    var retryNonce by remember(cacheKey) { mutableIntStateOf(0) }

    LaunchedEffect(cacheKey, retryNonce) {
        if (localBytes != null && retryNonce == 0) {
            loading = false
            fetchFailed = false
            return@LaunchedEffect
        }
        loading = true
        fetchFailed = false
        try {
            localBytes = photoStore.loadOrJoin(
                scope = loaderScope,
                requestId = requestId,
                version = photo.version,
                forceRefresh = retryNonce > 0
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            fetchFailed = true
        } catch (_: Exception) {
            fetchFailed = true
        } finally {
            loading = false
        }
    }

    val decodeState by produceState<ThumbnailDecodeState>(
        initialValue = if (localBytes == null) ThumbnailDecodeState.Idle else ThumbnailDecodeState.Decoding,
        key1 = localBytes
    ) {
        val raw = localBytes
        if (raw == null) {
            value = ThumbnailDecodeState.Idle
            return@produceState
        }
        value = ThumbnailDecodeState.Decoding
        val decoded = withContext(Dispatchers.Default) {
            decodeLightboxSampledBitmap(raw, SALARY_ADVANCE_THUMB_MAX_DIM_PX)
        }
        value = if (decoded != null) {
            ThumbnailDecodeState.Ready(decoded)
        } else {
            ThumbnailDecodeState.Failed
        }
    }

    val isDecodeFailed = localBytes != null && decodeState is ThumbnailDecodeState.Failed
    val isFailed = fetchFailed || isDecodeFailed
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
                if (isFailed) {
                    retryNonce++
                } else {
                    onClick()
                }
            }
            .testTag("salary_advance_photo_${requestId}_v${photo.version}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            when (val state = decodeState) {
                is ThumbnailDecodeState.Ready -> {
                    Image(
                        bitmap = state.bitmap,
                        contentDescription = caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                ThumbnailDecodeState.Decoding -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(SemanticColors.SurfaceSubtle),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    }
                }

                ThumbnailDecodeState.Failed -> {
                    ThumbnailRetryPlaceholder(caption = "Thử lại")
                }

                ThumbnailDecodeState.Idle -> {
                    when {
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

                        fetchFailed -> {
                            ThumbnailRetryPlaceholder(caption = "Thử lại")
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

@Composable
private fun ThumbnailRetryPlaceholder(caption: String) {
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
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private data class Quadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

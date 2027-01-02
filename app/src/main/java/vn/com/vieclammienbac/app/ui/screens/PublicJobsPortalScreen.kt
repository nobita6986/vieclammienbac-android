package vn.com.vieclammienbac.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.R
import vn.com.vieclammienbac.app.data.HrpCompanyProfileData
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PublicJobCardViewModel
import vn.com.vieclammienbac.app.data.PublicJobDetailResult
import vn.com.vieclammienbac.app.data.PublicJobItem
import vn.com.vieclammienbac.app.data.PublicJobsApiException
import vn.com.vieclammienbac.app.data.PublicJobsContract
import vn.com.vieclammienbac.app.data.PublicJobsFacets
import vn.com.vieclammienbac.app.data.PublicJobsListResult
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.PublicJobsQuery
import vn.com.vieclammienbac.app.data.QuickApplySubmitResult
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.ui.components.PortalLegalLinksCard
import vn.com.vieclammienbac.app.ui.components.QuickApplyPassiveConsentNotice
import vn.com.vieclammienbac.app.ui.components.VlmbCompactFilterChip
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbFilterChipItem
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbSkeletonCard
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.VlmbThemeColorDotsRow
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.components.vlmbPressableScale
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums

private data class QuickApplyTarget(
    val slug: String,
    val customerName: String,
    val locationDisplay: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicJobsPortalContent(
    service: PublicJobsPortalService,
    modifier: Modifier = Modifier,
    actor: PortalActor? = null,
    workerService: WorkerPortalService? = null,
    initialDetailSlug: String? = null,
    onConsumeInitialDetailSlug: () -> Unit = {},
    referralCodeFromLink: String? = null,
    campaignIdFromLink: String? = null,
    workerReferralCode: String? = null,
    shareBaseUrl: String = service.origin,
    onWorkerReferralCodeLoaded: (String, String) -> Unit = { _, _ -> },
    onProvinceFilterChanged: ((String?) -> Unit)? = null,
    onSessionExpired: () -> Unit = {}
) {
    val canApply = actor?.isPartner != true
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val listState = rememberLazyListState()

    var query by remember { mutableStateOf(PublicJobsQuery()) }
    var searchInput by remember { mutableStateOf("") }
    var refreshNonce by remember { mutableIntStateOf(0) }

    var listResult by remember { mutableStateOf<PublicJobsListResult?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var isRefreshing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var filterDialogOpen by remember { mutableStateOf(false) }
    var detailSlug by remember { mutableStateOf<String?>(null) }
    var quickApplyTarget by remember { mutableStateOf<QuickApplyTarget?>(null) }

    LaunchedEffect(initialDetailSlug) {
        val targetSlug = initialDetailSlug?.trim()?.takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        detailSlug = targetSlug
        onConsumeInitialDetailSlug()
    }

    LaunchedEffect(searchInput) {
        val normalized = searchInput.trim().take(PublicJobsContract.MAX_QUERY_LENGTH).ifEmpty { null }
        if (normalized == query.q) return@LaunchedEffect
        delay(300)
        query = query.copy(q = normalized, page = 1)
    }

    LaunchedEffect(service, query, refreshNonce) {
        isLoading = true
        errorMessage = null
        try {
            listResult = service.fetchPublicJobs(query)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PublicJobsApiException) {
            errorMessage = e.message
        } catch (_: Exception) {
            errorMessage = PublicJobsContract.ERROR_PUBLIC_JOBS_UNAVAILABLE
        } finally {
            isLoading = false
            isRefreshing = false
        }
    }

    val currentResult = listResult
    val cards = remember(currentResult) {
        currentResult?.items?.map { PublicJobsContract.toCardViewModel(it) }.orEmpty()
    }
    val hasActiveFilters = query.hasActiveFilters()
    val activeDialogFilterCount = query.activeDialogFilterCount()

    LaunchedEffect(currentResult?.pagination?.page) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    val onRefresh: () -> Unit = {
        VlmbHaptics.tick(haptic)
        isRefreshing = true
        refreshNonce++
    }

    val onClearAllFilters: () -> Unit = {
        VlmbHaptics.tick(haptic)
        val prevProvince = query.provinceCode
        searchInput = ""
        query = PublicJobsQuery(sort = query.sort, pageSize = query.pageSize)
        if (prevProvince != null) {
            onProvinceFilterChanged?.invoke(null)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("public_jobs_screen")
    ) {
        PublicJobsHeaderBar(
            searchInput = searchInput,
            onSearchInputChange = { updated ->
                searchInput = updated.take(PublicJobsContract.MAX_QUERY_LENGTH)
            },
            onSubmitSearch = {
                val normalized = searchInput.trim().take(PublicJobsContract.MAX_QUERY_LENGTH).ifEmpty { null }
                if (normalized != query.q) {
                    query = query.copy(q = normalized, page = 1)
                }
                focusManager.clearFocus()
                keyboardController?.hide()
            },
            onClearSearch = {
                searchInput = ""
                if (query.q != null) {
                    query = query.copy(q = null, page = 1)
                }
            },
            activeDialogFilterCount = activeDialogFilterCount,
            hasActiveFilters = hasActiveFilters,
            onOpenFilter = {
                VlmbHaptics.tick(haptic)
                focusManager.clearFocus()
                keyboardController?.hide()
                filterDialogOpen = true
            },
            onClearFilters = onClearAllFilters,
            listResult = currentResult
        )

        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        when {
            isLoading && currentResult == null -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp)
                        .testTag("public_jobs_loading"),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    repeat(3) {
                        VlmbSkeletonCard(lineCount = 4)
                    }
                }
            }

            errorMessage != null && currentResult == null -> {
                PublicJobsStatusBox(
                    title = "Không thể tải danh sách",
                    message = errorMessage.orEmpty(),
                    actionLabel = "Thử lại",
                    onAction = onRefresh,
                    containerTestTag = "public_jobs_error_box",
                    buttonTestTag = "public_jobs_retry_button"
                )
            }

            currentResult != null && cards.isEmpty() -> {
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hasActiveFilters) {
                            PublicJobsStatusBox(
                                title = "Không có việc làm phù hợp",
                                message = "Không tìm thấy tin tuyển dụng nào khớp với điều kiện tìm kiếm và bộ lọc đã chọn.",
                                actionLabel = "Xóa bộ lọc",
                                onAction = onClearAllFilters,
                                containerTestTag = "public_jobs_filtered_empty_box",
                                buttonTestTag = "public_jobs_empty_clear_filters"
                            )
                        } else {
                            PublicJobsStatusBox(
                                title = "Chưa có tin tuyển dụng",
                                message = "Hiện chưa có tin tuyển dụng công khai nào đang mở.",
                                actionLabel = "Làm mới",
                                onAction = onRefresh,
                                containerTestTag = "public_jobs_empty_box",
                                buttonTestTag = "public_jobs_empty_refresh_button"
                            )
                        }
                    }
                }
            }

            currentResult != null -> {
                val pagination = currentResult.pagination
                PullToRefreshBox(
                    isRefreshing = isRefreshing,
                    onRefresh = onRefresh,
                    modifier = Modifier.fillMaxSize()
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("public_jobs_list"),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isLoading && !isRefreshing) {
                            item(key = "loading_indicator") {
                                LinearProgressIndicator(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(4.dp))
                                )
                            }
                        }

                        if (!errorMessage.isNullOrBlank()) {
                            item(key = "inline_error") {
                                PublicJobsInlineErrorBanner(
                                    message = errorMessage.orEmpty(),
                                    onRetry = onRefresh
                                )
                            }
                        }

                        itemsIndexed(cards, key = { _, card -> card.publicSlug }) { idx, card ->
                            val orderNumber = (pagination.page - 1) * pagination.pageSize + idx + 1
                            PublicJobSummaryCard(
                                orderNumber = orderNumber,
                                card = card,
                                showQuickApply = canApply,
                                onOpenDetail = { detailSlug = card.publicSlug },
                                onQuickApply = {
                                    quickApplyTarget = QuickApplyTarget(
                                        slug = card.publicSlug,
                                        customerName = card.customerNameDisplay,
                                        locationDisplay = "${card.industrialParkName} · ${card.provinceName}"
                                    )
                                }
                            )
                        }

                        if (pagination.totalPages >= 1) {
                            item(key = "pagination_bar") {
                                PublicJobsPaginationBar(
                                    page = pagination.page,
                                    totalPages = pagination.totalPages,
                                    enabled = !isLoading,
                                    onPrevPage = {
                                        if (pagination.page > 1) {
                                            VlmbHaptics.tick(haptic)
                                            query = query.copy(page = pagination.page - 1)
                                        }
                                    },
                                    onNextPage = {
                                        if (pagination.page < pagination.totalPages) {
                                            VlmbHaptics.tick(haptic)
                                            query = query.copy(page = pagination.page + 1)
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

    if (filterDialogOpen) {
        PublicJobsFilterDialog(
            currentQuery = query,
            facets = currentResult?.facets,
            onApply = { updatedQuery ->
                val provinceChanged = updatedQuery.provinceCode != query.provinceCode
                query = updatedQuery.copy(page = 1)
                filterDialogOpen = false
                if (provinceChanged) {
                    onProvinceFilterChanged?.invoke(updatedQuery.provinceCode)
                }
            },
            onDismiss = { filterDialogOpen = false }
        )
    }

    detailSlug?.let { activeSlug ->
        PublicJobDetailDialog(
            slug = activeSlug,
            service = service,
            showQuickApply = canApply,
            actor = actor,
            workerService = workerService,
            workerReferralCode = workerReferralCode,
            shareBaseUrl = shareBaseUrl,
            onWorkerReferralCodeLoaded = onWorkerReferralCodeLoaded,
            onSessionExpired = {
                detailSlug = null
                onSessionExpired()
            },
            onSelectRelatedSlug = { relatedSlug -> detailSlug = relatedSlug },
            onQuickApply = { item ->
                quickApplyTarget = QuickApplyTarget(
                    slug = item.publicSlug,
                    customerName = item.general.customerName,
                    locationDisplay = "${item.location.industrialParkName} · ${item.location.provinceName}"
                )
            },
            onDismiss = { detailSlug = null }
        )
    }

    quickApplyTarget?.let { target ->
        QuickApplyDialog(
            target = target,
            service = service,
            workerActor = actor?.takeIf { it.isWorker },
            refCode = referralCodeFromLink,
            campaignId = campaignIdFromLink,
            onSessionExpired = {
                quickApplyTarget = null
                onSessionExpired()
            },
            onDismiss = { quickApplyTarget = null }
        )
    }
}

@Composable
private fun PublicJobsHeaderBar(
    searchInput: String,
    onSearchInputChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    activeDialogFilterCount: Int,
    hasActiveFilters: Boolean,
    onOpenFilter: () -> Unit,
    onClearFilters: () -> Unit,
    listResult: PublicJobsListResult?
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Icon(
                        imageVector = Icons.Default.Work,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = "Việc làm đang tuyển",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                if (listResult != null) {
                    val badgeText = if (hasActiveFilters) {
                        "${listResult.pagination.totalCount}/${listResult.facets.totalPublishedCount} việc làm"
                    } else {
                        "${listResult.pagination.totalCount} việc làm"
                    }
                    Surface(
                        shape = CircleShape,
                        color = SemanticColors.InfoBg,
                        border = BorderStroke(1.dp, SemanticColors.InfoBorder)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.InfoText,
                            maxLines = 1,
                            modifier = Modifier
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                                .testTag("public_jobs_count_badge")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = searchInput,
                    onValueChange = onSearchInputChange,
                    placeholder = {
                        Text(
                            text = "Tìm theo công ty, KCN, công việc…",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = SemanticColors.TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = if (searchInput.isNotEmpty()) {
                        {
                            IconButton(onClick = onClearSearch) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Xóa từ khóa",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("public_jobs_search_input")
                )

                val filterActive = activeDialogFilterCount > 0
                val filterLabel = if (filterActive) "Lọc ($activeDialogFilterCount)" else "Lọc"
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = if (filterActive) MaterialTheme.colorScheme.primaryContainer else SemanticColors.SurfaceSubtle,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (filterActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                        } else {
                            SemanticColors.SurfaceBorder
                        }
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
                        .clickable(onClick = onOpenFilter)
                        .testTag("public_jobs_filter_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Bộ lọc",
                            tint = if (filterActive) MaterialTheme.colorScheme.primary else SemanticColors.TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = filterLabel,
                            style = MaterialTheme.typography.labelLarge.tabularNums(),
                            fontWeight = if (filterActive) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (filterActive) MaterialTheme.colorScheme.primary else SemanticColors.TextPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (hasActiveFilters) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Đang áp dụng tìm kiếm / bộ lọc",
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.TextMuted
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SemanticColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        modifier = Modifier
                            .height(30.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onClearFilters)
                            .testTag("public_jobs_clear_filters")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Xóa bộ lọc",
                                tint = SemanticColors.TextSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Xóa bộ lọc",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicJobSummaryCard(
    orderNumber: Int,
    card: PublicJobCardViewModel,
    showQuickApply: Boolean = true,
    onOpenDetail: () -> Unit,
    onQuickApply: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val locationText = "${card.industrialParkName} · ${card.provinceName}"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbPressableScale(interactionSource)
            .vlmbCardSurface()
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current
            ) {
                VlmbHaptics.tick(haptic)
                onOpenDetail()
            }
            .testTag("public_job_card_${card.publicSlug}")
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                    modifier = Modifier.testTag("public_job_index_$orderNumber")
                ) {
                    Text(
                        text = "#$orderNumber",
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = card.customerNameDisplay,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = locationText,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = SemanticColors.SuccessBg.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, SemanticColors.SuccessLight.copy(alpha = 0.28f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Payments,
                    contentDescription = null,
                    tint = SemanticColors.SuccessText,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = card.baseSalaryAndIncomeDisplay,
                    style = MaterialTheme.typography.bodySmall.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.SuccessText,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (isProvidedPublicValue(card.jobDescriptionDisplay)) {
            PublicJobDescriptionHighlightBlock(
                label = "Nội dung công việc",
                description = card.jobDescriptionDisplay,
                containerAlpha = 0.42f,
                descriptionFontSize = 14.5.sp,
                labelStyle = MaterialTheme.typography.labelSmall,
                maxLines = 3,
                descriptionModifier = Modifier.testTag("public_job_description_${card.publicSlug}")
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isProvidedPublicValue(card.expectedHeadcountDisplay)) {
                PublicCardBadgePill(
                    text = "SL: ${card.expectedHeadcountDisplay}",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                    bold = true
                )
            }
            if (isProvidedPublicValue(card.shiftPatternDisplay)) {
                PublicCardBadgePill(
                    text = card.shiftPatternDisplay,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextPrimary,
                    bold = true
                )
            }
            if (isProvidedPublicValue(card.genderAndAgeDisplay)) {
                PublicCardBadgePill(
                    text = card.genderAndAgeDisplay,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextSecondary
                )
            }
            card.laborTypes.forEach { labor ->
                PublicCardBadgePill(
                    text = labor.displayName,
                    containerColor = SemanticColors.SurfaceSubtle,
                    contentColor = SemanticColors.TextPrimary
                )
            }
            if (card.salaryAdvanceAvailable) {
                VlmbStatusBadge(
                    text = "Ứng lương",
                    containerColor = SemanticColors.InfoBg,
                    contentColor = SemanticColors.InfoText,
                    borderColor = SemanticColors.InfoBorder
                )
            }
        }

        PublicJobContactPhoneRow(
            contactPhone = card.contactPhone,
            contactName = card.contactName,
            contactRole = card.contactRole,
            testTag = "public_job_contact_${card.publicSlug}",
            compact = true
        )

        HorizontalDivider(color = SemanticColors.SurfaceBorder.copy(alpha = 0.7f))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = {
                    VlmbHaptics.tick(haptic)
                    onOpenDetail()
                },
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .testTag("public_job_detail_btn_${card.publicSlug}")
            ) {
                Text(
                    text = "Xem chi tiết",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (showQuickApply) {
                Button(
                    onClick = {
                        VlmbHaptics.tick(haptic)
                        onQuickApply()
                    },
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .testTag("public_job_quick_apply_${card.publicSlug}")
                ) {
                    Text(
                        text = "Ứng tuyển ngay",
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

@Composable
private fun PublicJobDescriptionHighlightBlock(
    label: String,
    description: String,
    containerAlpha: Float,
    descriptionFontSize: TextUnit,
    labelStyle: TextStyle,
    maxLines: Int = Int.MAX_VALUE,
    descriptionModifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = containerAlpha),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = label,
                    style = labelStyle,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = descriptionFontSize,
                        lineHeight = (descriptionFontSize.value + 5.5f).sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary,
                    maxLines = maxLines,
                    overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
                    modifier = descriptionModifier
                )
            }
        }
    }
}

@Composable
private fun PublicCardBadgePill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    bold: Boolean = false
) {
    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.tabularNums(),
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun PublicJobContactPhoneRow(
    contactPhone: String?,
    contactName: String?,
    contactRole: String?,
    testTag: String,
    compact: Boolean = true
) {
    val phone = contactPhone?.trim()?.takeIf { it.isNotEmpty() } ?: return
    val telUri = normalizeTelUri(phone) ?: return
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val label = PublicJobsContract.formatContactLabel(contactRole, contactName)
    if (compact) {
        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
            color = SemanticColors.InfoBg.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, SemanticColors.InfoBorder.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusXS))
                .clickable {
                    VlmbHaptics.tick(haptic)
                    launchExternalIntent(context, Intent.ACTION_DIAL, telUri)
                }
                .testTag(testTag)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Phone,
                    contentDescription = "Gọi $label",
                    tint = SemanticColors.InfoText,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = SemanticColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = phone,
                    style = MaterialTheme.typography.labelMedium.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.InfoText,
                    maxLines = 1
                )
            }
        }
    } else {
        PublicContactActionRow(
            icon = Icons.Default.Phone,
            label = label,
            value = phone,
            testTag = testTag,
            badgeContainerColor = SemanticColors.SuccessBg,
            badgeContentColor = SemanticColors.SuccessText,
            onClick = {
                VlmbHaptics.tick(haptic)
                launchExternalIntent(context, Intent.ACTION_DIAL, telUri)
            }
        )
    }
}

@Composable
internal fun PublicJobsPaginationBar(
    page: Int,
    totalPages: Int,
    enabled: Boolean,
    onPrevPage: () -> Unit,
    onNextPage: () -> Unit,
    prevTestTag: String = "public_jobs_prev_page",
    indicatorTestTag: String = "public_jobs_page_indicator",
    nextTestTag: String = "public_jobs_next_page"
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface(cornerRadius = VlmbDesignTokens.RadiusMD)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onPrevPage,
            enabled = enabled && page > 1,
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .height(34.dp)
                .testTag(prevTestTag)
        ) {
            Icon(
                imageVector = Icons.Default.ChevronLeft,
                contentDescription = "Trang trước",
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text("Trước", style = MaterialTheme.typography.labelMedium)
        }

        Text(
            text = "Trang $page / $totalPages",
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            fontWeight = FontWeight.SemiBold,
            color = SemanticColors.TextPrimary,
            modifier = Modifier.testTag(indicatorTestTag)
        )

        OutlinedButton(
            onClick = onNextPage,
            enabled = enabled && page < totalPages,
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            modifier = Modifier
                .height(34.dp)
                .testTag(nextTestTag)
        ) {
            Text("Sau", style = MaterialTheme.typography.labelMedium)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = "Trang sau",
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun PublicJobsInlineErrorBanner(
    message: String,
    onRetry: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = SemanticColors.ErrorBg,
        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("public_jobs_inline_error")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.ErrorText,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onRetry) {
                Text("Thử lại", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun PublicJobsStatusBox(
    title: String,
    message: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    containerTestTag: String,
    buttonTestTag: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag(containerTestTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = SemanticColors.TextSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    modifier = Modifier.testTag(buttonTestTag)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicJobsFilterDialog(
    currentQuery: PublicJobsQuery,
    facets: PublicJobsFacets?,
    onApply: (PublicJobsQuery) -> Unit,
    onDismiss: () -> Unit
) {
    var draftProvinceCode by remember(currentQuery) { mutableStateOf(currentQuery.provinceCode) }
    var draftParkCode by remember(currentQuery) { mutableStateOf(currentQuery.industrialParkCode) }
    var draftLaborTypeKey by remember(currentQuery) { mutableStateOf(currentQuery.laborTypeKey) }
    var draftShiftPattern by remember(currentQuery) { mutableStateOf(currentQuery.shiftPattern) }
    var draftGender by remember(currentQuery) { mutableStateOf(currentQuery.genderRequirement) }
    var draftSalaryAdvance by remember(currentQuery) { mutableStateOf(currentQuery.salaryAdvanceAvailable) }

    val availableProvinces = facets?.provinces.orEmpty()
    val visibleParks = remember(facets?.industrialParks, draftProvinceCode) {
        val allParks = facets?.industrialParks.orEmpty()
        if (draftProvinceCode.isNullOrBlank()) {
            allParks
        } else {
            allParks.filter { it.provinceCode.equals(draftProvinceCode, ignoreCase = true) }
        }
    }
    val availableLaborTypes = facets?.laborTypes.orEmpty()

    VlmbSafeDialogShell(
        title = "Lọc việc làm",
        onDismiss = onDismiss,
        dialogTestTag = "public_jobs_filter_dialog",
        constrainHeight = true,
        footer = {
            TextButton(
                onClick = {
                    draftProvinceCode = null
                    draftParkCode = null
                    draftLaborTypeKey = null
                    draftShiftPattern = null
                    draftGender = null
                    draftSalaryAdvance = false
                },
                modifier = Modifier.testTag("public_jobs_filter_reset")
            ) {
                Text("Đặt lại")
            }
            Spacer(modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier.testTag("public_jobs_filter_cancel")
            ) {
                Text("Hủy")
            }
            Button(
                onClick = {
                    onApply(
                        currentQuery.copy(
                            provinceCode = draftProvinceCode,
                            industrialParkCode = draftParkCode,
                            laborTypeKey = draftLaborTypeKey,
                            shiftPattern = draftShiftPattern,
                            genderRequirement = draftGender,
                            salaryAdvanceAvailable = draftSalaryAdvance,
                            page = 1
                        )
                    )
                },
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier.testTag("public_jobs_filter_apply")
            ) {
                Text("Áp dụng", fontWeight = FontWeight.Bold)
            }
        }
    ) {
        if (availableProvinces.isNotEmpty()) {
            PublicFilterChipSection(
                title = "Tỉnh / Thành phố",
                allLabel = "Tất cả",
                allTestTag = "public_jobs_filter_province_all",
                items = availableProvinces.map { province ->
                    VlmbFilterChipItem(
                        key = province.provinceCode,
                        label = "${province.displayName} (${province.jobCount})",
                        testTag = "public_jobs_filter_province_${province.provinceCode}"
                    )
                },
                selectedKey = draftProvinceCode,
                onSelect = { selected ->
                    draftProvinceCode = selected
                    if (!selected.isNullOrBlank() && !draftParkCode.isNullOrBlank()) {
                        val stillValid = facets?.industrialParks.orEmpty().any {
                            it.industrialParkCode.equals(draftParkCode, ignoreCase = true) &&
                                it.provinceCode.equals(selected, ignoreCase = true)
                        }
                        if (!stillValid) {
                            draftParkCode = null
                        }
                    }
                }
            )
        }

        if (visibleParks.isNotEmpty()) {
            PublicFilterChipSection(
                title = "Khu công nghiệp",
                allLabel = "Tất cả KCN",
                allTestTag = "public_jobs_filter_park_all",
                items = visibleParks.map { park ->
                    VlmbFilterChipItem(
                        key = park.industrialParkCode,
                        label = "${park.displayName} (${park.jobCount})",
                        testTag = "public_jobs_filter_park_${park.industrialParkCode}"
                    )
                },
                selectedKey = draftParkCode,
                onSelect = { draftParkCode = it }
            )
        }

        if (availableLaborTypes.isNotEmpty()) {
            PublicFilterChipSection(
                title = "Ngành nghề / Loại hình",
                allLabel = "Tất cả",
                allTestTag = "public_jobs_filter_labor_all",
                items = availableLaborTypes.map { lt ->
                    VlmbFilterChipItem(
                        key = lt.laborTypeKey,
                        label = "${lt.displayName} (${lt.jobCount})",
                        testTag = "public_jobs_filter_labor_${lt.laborTypeKey}"
                    )
                },
                selectedKey = draftLaborTypeKey,
                onSelect = { draftLaborTypeKey = it }
            )
        }

        PublicFilterChipSection(
            title = "Ca làm việc",
            allLabel = "Tất cả",
            allTestTag = "public_jobs_filter_shift_all",
            items = PublicJobsContract.SHIFT_PATTERN_LABELS.map { (key, label) ->
                VlmbFilterChipItem(
                    key = key,
                    label = label,
                    testTag = "public_jobs_filter_shift_$key"
                )
            },
            selectedKey = draftShiftPattern,
            onSelect = { draftShiftPattern = it }
        )

        PublicFilterChipSection(
            title = "Giới tính yêu cầu",
            allLabel = "Tất cả",
            allTestTag = "public_jobs_filter_gender_all",
            items = PublicJobsContract.GENDER_REQUIREMENT_LABELS.map { (key, label) ->
                VlmbFilterChipItem(
                    key = key,
                    label = label,
                    testTag = "public_jobs_filter_gender_$key"
                )
            },
            selectedKey = draftGender,
            onSelect = { draftGender = it }
        )

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            color = SemanticColors.SurfaceSubtle,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
                .toggleable(
                    value = draftSalaryAdvance,
                    role = Role.Switch,
                    onValueChange = { draftSalaryAdvance = it }
                )
                .testTag("public_jobs_filter_salary_advance")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Hỗ trợ ứng lương",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = SemanticColors.TextPrimary
                )
                Switch(
                    checked = draftSalaryAdvance,
                    onCheckedChange = null
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicFilterChipSection(
    title: String,
    allLabel: String,
    allTestTag: String,
    items: List<VlmbFilterChipItem>,
    selectedKey: String?,
    onSelect: (String?) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VlmbCompactFilterChip(
                label = allLabel,
                selected = selectedKey.isNullOrBlank(),
                onClick = { onSelect(null) },
                testTag = allTestTag
            )
            items.forEach { item ->
                val selected = selectedKey.equals(item.key, ignoreCase = true)
                VlmbCompactFilterChip(
                    label = item.label,
                    selected = selected,
                    onClick = { onSelect(item.key) },
                    testTag = item.testTag
                )
            }
        }
    }
}

private data class DetailKeyValueRowData(
    val label: String,
    val value: String,
    val note: String? = null
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PublicJobDetailDialog(
    slug: String,
    service: PublicJobsPortalService,
    showQuickApply: Boolean = true,
    actor: PortalActor? = null,
    workerService: WorkerPortalService? = null,
    workerReferralCode: String? = null,
    shareBaseUrl: String = service.origin,
    onWorkerReferralCodeLoaded: (String, String) -> Unit = { _, _ -> },
    onSessionExpired: () -> Unit = {},
    onSelectRelatedSlug: (String) -> Unit,
    onQuickApply: (PublicJobItem) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detailResult by remember(slug) { mutableStateOf<PublicJobDetailResult?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var error by remember(slug) { mutableStateOf<String?>(null) }
    var retryNonce by remember(slug) { mutableIntStateOf(0) }
    var shareBusy by remember(slug) { mutableStateOf(false) }
    var shareError by remember(slug) { mutableStateOf<String?>(null) }

    val isActiveWorker = actor?.isWorker == true && (
        actor.workerAccount?.accountState.isNullOrBlank() ||
            actor.workerAccount?.accountState.equals("ACTIVE", ignoreCase = true)
        )
    val showReferFriendButton = isActiveWorker && (!workerReferralCode.isNullOrBlank() || workerService != null)

    LaunchedEffect(slug, retryNonce) {
        loading = true
        error = null
        try {
            detailResult = service.fetchPublicJobDetail(slug)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PublicJobsApiException) {
            error = e.message
        } catch (_: Exception) {
            error = PublicJobsContract.ERROR_PUBLIC_JOBS_UNAVAILABLE
        } finally {
            loading = false
        }
    }

    val detailViewModel = remember(detailResult?.item) {
        detailResult?.item?.let { PublicJobsContract.toDetailViewModel(it) }
    }

    VlmbSafeDialogShell(
        title = detailViewModel?.general?.customerNameDisplay ?: "Chi tiết công việc",
        subtitle = detailViewModel?.general?.let { "${it.industrialParkName} · ${it.provinceName}" },
        onDismiss = onDismiss,
        dialogTestTag = "public_job_detail_dialog",
        closeButtonTestTag = "public_job_detail_close_button",
        constrainHeight = true,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("public_job_detail_bottom_close_button")
            ) {
                Text("Đóng", fontWeight = FontWeight.SemiBold)
            }
            if (showQuickApply) {
                val activeItem = detailResult?.item
                Button(
                    onClick = {
                        if (activeItem != null) {
                            onDismiss()
                            onQuickApply(activeItem)
                        }
                    },
                    enabled = activeItem != null && !loading,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(44.dp)
                        .testTag("public_job_detail_quick_apply_button")
                ) {
                    Text(
                        text = "Ứng tuyển ngay",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    ) {
        when {
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp)
                        .testTag("public_job_detail_loading"),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            error != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                        .testTag("public_job_detail_error"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SemanticColors.ErrorText,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { retryNonce++ },
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier.testTag("public_job_detail_retry_button")
                    ) {
                        Text("Thử lại")
                    }
                }
            }

            detailResult != null && detailViewModel != null -> {
                val detail = detailResult!!
                val rawItem = detail.item
                val g = detailViewModel.general
                val c = detailViewModel.candidate
                val comp = detailViewModel.compensation
                val docs = detailViewModel.documents

                // Khối 1 — Tóm tắt & Thu nhập nổi bật (Hero Card)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .vlmbCardSurface()
                        .padding(14.dp)
                        .testTag("public_job_detail_hero_card"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = g.customerNameDisplay,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${g.industrialParkName} · ${g.provinceName}",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = SemanticColors.TextSecondary
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.HeroIncomeBg,
                        border = BorderStroke(1.dp, SemanticColors.HeroIncomeBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isProvidedPublicValue(comp.incomeRangeDisplay)) {
                                Text(
                                    text = "Thu nhập TB: ${comp.incomeRangeDisplay}",
                                    style = MaterialTheme.typography.titleMedium.tabularNums().copy(fontSize = 17.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = SemanticColors.HeroIncomeText
                                )
                            }
                            if (isProvidedPublicValue(comp.baseSalaryVndDisplay)) {
                                Text(
                                    text = "Lương cơ bản: ${comp.baseSalaryVndDisplay}",
                                    style = MaterialTheme.typography.bodyMedium.tabularNums(),
                                    fontWeight = FontWeight.Bold,
                                    color = SemanticColors.SuccessText
                                )
                            }
                            if (rawItem.compensation.salaryAdvanceAvailable) {
                                val advText = if (isProvidedPublicValue(comp.salaryAdvanceAmountVndDisplay)) {
                                    "Hỗ trợ ứng lương đến ${comp.salaryAdvanceAmountVndDisplay}"
                                } else {
                                    "Có hỗ trợ ứng lương"
                                }
                                VlmbStatusBadge(
                                    text = advText,
                                    containerColor = SemanticColors.InfoBg,
                                    contentColor = SemanticColors.InfoText,
                                    borderColor = SemanticColors.InfoBorder,
                                    icon = Icons.Default.Payments
                                )
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isProvidedPublicValue(g.expectedHeadcountDisplay)) {
                            PublicCardBadgePill(
                                text = "SL: ${g.expectedHeadcountDisplay}",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                bold = true
                            )
                        }
                        if (isProvidedPublicValue(g.shiftPatternDisplay)) {
                            PublicCardBadgePill(
                                text = g.shiftPatternDisplay,
                                containerColor = SemanticColors.SurfaceSubtle,
                                contentColor = SemanticColors.TextPrimary,
                                bold = true
                            )
                        }
                        if (isProvidedPublicValue(c.ageRangeDisplay)) {
                            PublicCardBadgePill(
                                text = "Tuổi ${c.ageRangeDisplay}",
                                containerColor = SemanticColors.SurfaceSubtle,
                                contentColor = SemanticColors.TextSecondary
                            )
                        }
                        if (isProvidedPublicValue(c.genderDisplay)) {
                            PublicCardBadgePill(
                                text = c.genderDisplay,
                                containerColor = SemanticColors.SurfaceSubtle,
                                contentColor = SemanticColors.TextSecondary
                            )
                        }
                        rawItem.general.laborTypes.forEach { labor ->
                            PublicCardBadgePill(
                                text = labor.displayName,
                                containerColor = SemanticColors.SurfaceSubtle,
                                contentColor = SemanticColors.TextPrimary
                            )
                        }
                    }

                    PublicJobContactPhoneRow(
                        contactPhone = detailViewModel.contactPhone,
                        contactName = detailViewModel.contactName,
                        contactRole = detailViewModel.contactRole,
                        testTag = "public_job_detail_contact_phone",
                        compact = false
                    )

                    if (showReferFriendButton) {
                        OutlinedButton(
                            onClick = {
                                if (shareBusy) return@OutlinedButton
                                shareError = null
                                val knownCode = workerReferralCode?.trim()?.takeIf { it.isNotEmpty() }
                                if (knownCode != null) {
                                    val shareUrl = PublicJobsContract.buildReferralJobShareUrl(
                                        shareBaseUrl = shareBaseUrl,
                                        publicSlug = rawItem.publicSlug,
                                        referralCode = knownCode
                                    )
                                    launchReferralShareIntent(
                                        context = context,
                                        shareText = "Mình giới thiệu việc làm ${g.customerNameDisplay} (${g.industrialParkName} · ${g.provinceName}). Ứng tuyển qua link: $shareUrl",
                                        chooserTitle = "Giới thiệu bạn bè"
                                    )
                                    return@OutlinedButton
                                }
                                val svc = workerService ?: return@OutlinedButton
                                shareBusy = true
                                scope.launch {
                                    try {
                                        val refPage = svc.fetchReferrals(limit = 1, offset = 0)
                                        if (refPage.referralCode.isBlank()) {
                                            shareError = "Không lấy được mã giới thiệu cá nhân."
                                        } else {
                                            onWorkerReferralCodeLoaded(refPage.referralCode, refPage.shareBaseUrl)
                                            val shareUrl = PublicJobsContract.buildReferralJobShareUrl(
                                                shareBaseUrl = refPage.shareBaseUrl,
                                                publicSlug = rawItem.publicSlug,
                                                referralCode = refPage.referralCode
                                            )
                                            launchReferralShareIntent(
                                                context = context,
                                                shareText = "Mình giới thiệu việc làm ${g.customerNameDisplay} (${g.industrialParkName} · ${g.provinceName}). Ứng tuyển qua link: $shareUrl",
                                                chooserTitle = "Giới thiệu bạn bè"
                                            )
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: PortalApiException) {
                                        if (e.isSessionExpired) {
                                            onSessionExpired()
                                            return@launch
                                        }
                                        shareError = e.message
                                    } catch (_: Exception) {
                                        shareError = "Không thể tạo link giới thiệu lúc này."
                                    } finally {
                                        shareBusy = false
                                    }
                                }
                            },
                            enabled = !shareBusy,
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp)
                                .testTag("public_job_detail_refer_share_button")
                        ) {
                            if (shareBusy) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Đang lấy mã giới thiệu…", style = MaterialTheme.typography.labelLarge)
                            } else {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Giới thiệu bạn bè", fontWeight = FontWeight.Bold)
                            }
                        }
                        if (!shareError.isNullOrBlank()) {
                            Text(
                                text = shareError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.ErrorText
                            )
                        }
                    }
                }

                // Khối 2 — Phụ cấp & Chế độ lương (chỉ render các dòng có giá trị thật)
                val allowanceRows = buildList {
                    if (isProvidedPublicValue(comp.baseSalaryVndDisplay)) {
                        add(
                            DetailKeyValueRowData(
                                label = "Lương cơ bản",
                                value = comp.baseSalaryVndDisplay,
                                note = comp.baseSalaryConditionsDisplay.takeIf(::isProvidedPublicValue)
                            )
                        )
                    }
                    if (isProvidedPublicValue(comp.attendanceBonusVndDisplay)) {
                        add(
                            DetailKeyValueRowData(
                                label = "Thưởng chuyên cần",
                                value = comp.attendanceBonusVndDisplay,
                                note = comp.attendanceBonusConditionsDisplay.takeIf(::isProvidedPublicValue)
                            )
                        )
                    }
                    if (isProvidedPublicValue(comp.livingAllowanceVndDisplay)) {
                        add(
                            DetailKeyValueRowData(
                                label = "Phụ cấp đời sống",
                                value = comp.livingAllowanceVndDisplay,
                                note = comp.livingAllowanceConditionsDisplay.takeIf(::isProvidedPublicValue)
                            )
                        )
                    }
                    if (isProvidedPublicValue(comp.seniorityAllowanceVndDisplay)) {
                        add(
                            DetailKeyValueRowData(
                                label = "Phụ cấp thâm niên",
                                value = comp.seniorityAllowanceVndDisplay,
                                note = comp.seniorityAllowanceConditionsDisplay.takeIf(::isProvidedPublicValue)
                            )
                        )
                    }
                    if (isProvidedPublicValue(comp.eyesightAllowanceVndDisplay)) {
                        add(
                            DetailKeyValueRowData(
                                label = "Phụ cấp độc hại / KHV",
                                value = comp.eyesightAllowanceVndDisplay,
                                note = comp.eyesightAllowanceConditionsDisplay.takeIf(::isProvidedPublicValue)
                            )
                        )
                    }
                    if (isProvidedPublicValue(comp.otherAllowanceTextDisplay)) {
                        add(DetailKeyValueRowData(label = "Phụ cấp khác", value = comp.otherAllowanceTextDisplay))
                    }
                    if (isProvidedPublicValue(comp.salaryPaymentScheduleDisplay)) {
                        add(DetailKeyValueRowData(label = "Ngày trả lương", value = comp.salaryPaymentScheduleDisplay))
                    }
                    if (rawItem.compensation.salaryAdvanceAvailable) {
                        val advVal = if (isProvidedPublicValue(comp.salaryAdvanceAmountVndDisplay)) {
                            comp.salaryAdvanceAmountVndDisplay
                        } else {
                            "Có hỗ trợ"
                        }
                        add(
                            DetailKeyValueRowData(
                                label = "Hỗ trợ ứng lương",
                                value = advVal,
                                note = comp.salaryAdvanceScheduleDisplay.takeIf(::isProvidedPublicValue)
                            )
                        )
                    }
                    if (rawItem.compensation.weeklySalaryAvailable) {
                        add(
                            DetailKeyValueRowData(
                                label = "Trả lương tuần",
                                value = "Có hỗ trợ",
                                note = comp.weeklySalaryPaymentScheduleDisplay.takeIf(::isProvidedPublicValue)
                            )
                        )
                    }
                    if (isProvidedPublicValue(comp.otherBenefitsDisplay)) {
                        add(DetailKeyValueRowData(label = "Phúc lợi khác", value = comp.otherBenefitsDisplay))
                    }
                }

                if (allowanceRows.isNotEmpty()) {
                    PublicDetailCardWithIcon(
                        icon = Icons.Default.Payments,
                        title = "Phụ cấp & Chế độ lương",
                        modifier = Modifier.testTag("public_job_detail_compensation_card")
                    ) {
                        allowanceRows.forEachIndexed { idx, row ->
                            PublicDetailKeyValueRow(
                                label = row.label,
                                value = row.value,
                                subNote = row.note
                            )
                            if (idx < allowanceRows.lastIndex) {
                                HorizontalDivider(color = SemanticColors.SurfaceBorder.copy(alpha = 0.65f))
                            }
                        }
                    }
                }

                // Khối 3 — Đơn giá theo ca / Tăng ca (chỉ hiển thị nếu >= 1 trường có dữ liệu)
                val shiftRateItems = listOf(
                    "Ca ngày 8h" to comp.dayShift8hVndDisplay,
                    "Ca ngày 11h" to comp.dayShift11hVndDisplay,
                    "Ca đêm 8h" to comp.nightShift8hVndDisplay,
                    "Ca đêm 11h" to comp.nightShift11hVndDisplay,
                    "Chủ nhật ngày 11h" to comp.sundayDay11hVndDisplay,
                    "Chủ nhật đêm 11h" to comp.sundayNight11hVndDisplay,
                    "Ngày lễ ngày 11h" to comp.holidayDay11hVndDisplay,
                    "Ngày lễ đêm 11h" to comp.holidayNight11hVndDisplay
                ).filter { isProvidedPublicValue(it.second) }

                if (shiftRateItems.isNotEmpty()) {
                    PublicDetailCardWithIcon(
                        icon = Icons.Default.Schedule,
                        title = "Đơn giá theo ca / Tăng ca",
                        modifier = Modifier.testTag("public_job_detail_shift_rates_card")
                    ) {
                        shiftRateItems.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { (label, rate) ->
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusXS)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SemanticColors.TextMuted
                                        )
                                        Text(
                                            text = rate,
                                            style = MaterialTheme.typography.bodyMedium.tabularNums(),
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.TextPrimary
                                        )
                                    }
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Khối 4 — Công việc & Yêu cầu ứng viên
                val jobAndCandidateRows = buildList {
                    if (isProvidedPublicValue(g.laborTypesDisplay)) {
                        add("Hình thức tuyển" to g.laborTypesDisplay)
                    }
                    if (isProvidedPublicValue(g.shiftPatternDisplay)) {
                        add("Ca làm việc" to g.shiftPatternDisplay)
                    }
                    if (isProvidedPublicValue(g.shiftDetailsDisplay)) {
                        add("Chi tiết ca làm" to g.shiftDetailsDisplay)
                    }
                    if (isProvidedPublicValue(g.environmentTypesDisplay)) {
                        add("Môi trường" to g.environmentTypesDisplay)
                    }
                    if (isProvidedPublicValue(g.workPosturesDisplay)) {
                        add("Tư thế làm việc" to g.workPosturesDisplay)
                    }
                    if (isProvidedPublicValue(g.manufacturingIndustryDisplay)) {
                        add("Ngành sản xuất" to g.manufacturingIndustryDisplay)
                    }
                    if (isProvidedPublicValue(g.investmentOriginDisplay)) {
                        add("Vốn đầu tư" to g.investmentOriginDisplay)
                    }
                    if (isProvidedPublicValue(g.supplyScheduleTextDisplay)) {
                        add("Lịch tiếp nhận" to g.supplyScheduleTextDisplay)
                    }
                    if (isProvidedPublicValue(c.ageRangeDisplay)) {
                        add("Độ tuổi" to c.ageRangeDisplay)
                    }
                    if (isProvidedPublicValue(c.genderDisplay)) {
                        add("Giới tính" to c.genderDisplay)
                    }
                    if (isProvidedPublicValue(c.minimumEducationDisplay)) {
                        add("Trình độ học vấn" to c.minimumEducationDisplay)
                    }
                    val expDisplay = if (rawItem.candidate.experienceRequired && isProvidedPublicValue(c.experienceDetailsDisplay)) {
                        "${c.experienceRequiredDisplay} (${c.experienceDetailsDisplay})"
                    } else {
                        c.experienceRequiredDisplay
                    }
                    if (isProvidedPublicValue(expDisplay)) {
                        add("Kinh nghiệm" to expDisplay)
                    }
                    if (isProvidedPublicValue(c.acceptsFormerWorkersDisplay)) {
                        add("Từng làm tại KH" to c.acceptsFormerWorkersDisplay)
                    }
                    if (isProvidedPublicValue(c.entryTestFormatDisplay)) {
                        add("Kiểm tra đầu vào" to c.entryTestFormatDisplay)
                    }
                    if (isProvidedPublicValue(c.otherRequirementsDisplay)) {
                        add("Yêu cầu khác" to c.otherRequirementsDisplay)
                    }
                    val ppeDisplay = if (rawItem.compensation.ppeProvided && isProvidedPublicValue(comp.ppeDetailsDisplay)) {
                        "${comp.ppeProvidedDisplay} (${comp.ppeDetailsDisplay})"
                    } else {
                        comp.ppeProvidedDisplay
                    }
                    if (isProvidedPublicValue(ppeDisplay)) {
                        add("Đồng phục / bảo hộ" to ppeDisplay)
                    }
                }

                PublicDetailCardWithIcon(
                    icon = Icons.Default.Groups,
                    title = "Công việc & Yêu cầu ứng viên",
                    modifier = Modifier.testTag("public_job_detail_requirements_card")
                ) {
                    if (isProvidedPublicValue(g.jobDescriptionDisplay)) {
                        PublicJobDescriptionHighlightBlock(
                            label = "Mô tả công việc",
                            description = g.jobDescriptionDisplay,
                            containerAlpha = 0.38f,
                            descriptionFontSize = 15.sp,
                            labelStyle = MaterialTheme.typography.labelMedium,
                            descriptionModifier = Modifier.testTag("public_job_detail_description")
                        )
                    }

                    jobAndCandidateRows.forEachIndexed { idx, (label, value) ->
                        PublicDetailKeyValueRow(label = label, value = value)
                        if (idx < jobAndCandidateRows.lastIndex) {
                            HorizontalDivider(color = SemanticColors.SurfaceBorder.copy(alpha = 0.65f))
                        }
                    }
                }

                // Khối 5 — Hồ sơ cần chuẩn bị
                PublicDetailCardWithIcon(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    title = "Hồ sơ cần chuẩn bị",
                    modifier = Modifier.testTag("public_job_detail_documents_card")
                ) {
                    val checklist = listOf(
                        "CCCD gốc & bản sao" to docs.requireOriginalCccdAndCopy,
                        "Sơ yếu lý lịch công chứng" to docs.requireCertifiedResume,
                        "Giấy khám sức khỏe (6 tháng)" to docs.requireHealthCertificateWithin6Months,
                        "Ảnh 3x4" to docs.requirePhoto3x4,
                        "Bằng cấp / chứng chỉ" to docs.requireDegreeOrCertificate,
                        "Sổ BHXH" to docs.requireSocialInsuranceBook,
                        "Giấy tờ khác" to docs.requireOtherDocuments
                    )
                    checklist.forEachIndexed { idx, (label, required) ->
                        PublicDetailDocRow(
                            label = label,
                            required = required,
                            value = if (required) "Cần mang" else "Không bắt buộc"
                        )
                        if (idx < checklist.lastIndex) {
                            HorizontalDivider(color = SemanticColors.SurfaceBorder.copy(alpha = 0.65f))
                        }
                    }
                    if (docs.requireOtherDocuments && isProvidedPublicValue(docs.otherDocumentsTextDisplay)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusXS)
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Chi tiết giấy tờ khác",
                                style = MaterialTheme.typography.labelSmall,
                                color = SemanticColors.TextMuted
                            )
                            Text(
                                text = docs.otherDocumentsTextDisplay,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = SemanticColors.TextPrimary
                            )
                        }
                    }
                }

                // Khối 6 — Việc làm liên quan
                if (detail.relatedItems.isNotEmpty()) {
                    PublicDetailCardWithIcon(
                        icon = Icons.Default.Work,
                        title = "Việc làm liên quan",
                        modifier = Modifier.testTag("public_job_detail_related_section")
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            detail.relatedItems.forEach { related ->
                                val relCard = remember(related) { PublicJobsContract.toCardViewModel(related) }
                                Surface(
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                    color = SemanticColors.SurfaceSubtle,
                                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(VlmbDesignTokens.RadiusXS))
                                        .clickable { onSelectRelatedSlug(relCard.publicSlug) }
                                        .testTag("public_job_related_card_${relCard.publicSlug}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = relCard.customerNameDisplay,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${relCard.industrialParkName} · ${relCard.provinceName}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SemanticColors.TextSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = relCard.baseSalaryAndIncomeDisplay,
                                                style = MaterialTheme.typography.bodySmall.tabularNums(),
                                                fontWeight = FontWeight.SemiBold,
                                                color = SemanticColors.SuccessText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = SemanticColors.TextMuted,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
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
private fun QuickApplyDialog(
    target: QuickApplyTarget,
    service: PublicJobsPortalService,
    workerActor: PortalActor? = null,
    refCode: String? = null,
    campaignId: String? = null,
    onSessionExpired: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val isWorkerMode = workerActor?.isWorker == true

    var nameInput by remember(target.slug) { mutableStateOf("") }
    var phoneInput by remember(target.slug) { mutableStateOf("") }
    var needSupplementalPhone by remember(target.slug) { mutableStateOf(false) }
    var nameError by remember(target.slug) { mutableStateOf<String?>(null) }
    var phoneError by remember(target.slug) { mutableStateOf<String?>(null) }
    var serverError by remember(target.slug) { mutableStateOf<String?>(null) }
    var serverErrorField by remember(target.slug) { mutableStateOf<String?>(null) }
    var submitting by remember(target.slug) { mutableStateOf(false) }
    var submitResult by remember(target.slug) { mutableStateOf<QuickApplySubmitResult?>(null) }

    // Retain the exact same idempotencyKey across retries and 422 supplemental-phone completion for the same application.
    var idempotencyKey by remember(target.slug) { mutableStateOf(PublicJobsContract.newIdempotencyKey()) }
    var lastCompletedFingerprint by remember(target.slug) {
        mutableStateOf<Triple<String, String, String>?>(null)
    }

    val handleInputChanged: (String, String) -> Unit = { nextName, nextPhone ->
        val normName = if (isWorkerMode) "worker" else PublicJobsContract.normalizeApplicantName(nextName).orEmpty()
        val normPhone = PublicJobsContract.normalizeVietnamPhone(nextPhone).orEmpty()
        val last = lastCompletedFingerprint
        if (last != null && (normName != last.second || normPhone != last.third)) {
            submitResult = null
        }
    }

    val submitApplication: () -> Unit = submit@{
        if (submitting) return@submit
        focusManager.clearFocus()
        keyboardController?.hide()

        nameError = null
        phoneError = null
        serverError = null
        serverErrorField = null

        if (isWorkerMode) {
            val supplemental = if (needSupplementalPhone) {
                val normalized = PublicJobsContract.normalizeVietnamPhone(phoneInput)
                if (normalized == null) {
                    phoneError = "Số điện thoại Việt Nam chưa hợp lệ (VD: 0912345678 hoặc +84912345678)."
                    return@submit
                }
                normalized
            } else {
                null
            }
            val currentFingerprint = Triple(target.slug, "worker", supplemental.orEmpty())
            val keyForRequest = if (
                lastCompletedFingerprint != null &&
                lastCompletedFingerprint != currentFingerprint
            ) {
                PublicJobsContract.newIdempotencyKey().also { idempotencyKey = it }
            } else {
                idempotencyKey
            }
            submitting = true
            scope.launch {
                try {
                    val result = service.submitWorkerProfileQuickApply(
                        slug = target.slug,
                        supplementalPhone = supplemental,
                        idempotencyKey = keyForRequest,
                        refCode = refCode,
                        campaignId = campaignId
                    )
                    submitResult = result
                    lastCompletedFingerprint = currentFingerprint
                } catch (e: CancellationException) {
                    throw e
                } catch (e: PublicJobsApiException) {
                    if (e.statusCode == 401) {
                        onSessionExpired()
                        return@launch
                    }
                    if (e.statusCode == 422 && e.field == "applicant_phone") {
                        needSupplementalPhone = true
                        serverError = "Hồ sơ của bạn chưa có số điện thoại. Vui lòng bổ sung số điện thoại để hoàn tất."
                    } else {
                        serverError = e.message
                    }
                    serverErrorField = e.field
                } catch (_: Exception) {
                    serverError = PublicJobsContract.ERROR_PUBLIC_JOBS_UNAVAILABLE
                } finally {
                    submitting = false
                }
            }
            return@submit
        }

        val normalizedName = PublicJobsContract.normalizeApplicantName(nameInput)
        val normalizedPhone = PublicJobsContract.normalizeVietnamPhone(phoneInput)
        if (normalizedName == null) {
            nameError = "Họ và tên phải từ 2 đến 120 ký tự và không chứa ký tự điều khiển."
        }
        if (normalizedPhone == null) {
            phoneError = "Số điện thoại Việt Nam chưa hợp lệ (VD: 0912345678 hoặc +84912345678)."
        }
        if (normalizedName == null || normalizedPhone == null) return@submit

        val currentFingerprint = Triple(target.slug, normalizedName, normalizedPhone)
        val keyForRequest = if (
            lastCompletedFingerprint != null &&
            lastCompletedFingerprint != currentFingerprint
        ) {
            PublicJobsContract.newIdempotencyKey().also { idempotencyKey = it }
        } else {
            idempotencyKey
        }

        submitting = true
        scope.launch {
            try {
                val result = service.submitQuickApply(
                    slug = target.slug,
                    applicantName = normalizedName,
                    applicantPhone = normalizedPhone,
                    idempotencyKey = keyForRequest,
                    refCode = refCode,
                    campaignId = campaignId
                )
                submitResult = result
                lastCompletedFingerprint = currentFingerprint
            } catch (e: CancellationException) {
                throw e
            } catch (e: PublicJobsApiException) {
                serverError = e.message
                serverErrorField = e.field
            } catch (_: Exception) {
                serverError = PublicJobsContract.ERROR_PUBLIC_JOBS_UNAVAILABLE
            } finally {
                submitting = false
            }
        }
    }

    VlmbSafeDialogShell(
        title = if (isWorkerMode) "Xác nhận ứng tuyển" else "Ứng tuyển nhanh",
        subtitle = "${target.customerName} · ${target.locationDisplay}",
        onDismiss = onDismiss,
        dialogTestTag = "quick_apply_dialog",
        dismissible = !submitting,
        constrainHeight = false,
        footerSubtext = {
            QuickApplyPassiveConsentNotice(portalBaseUrl = service.origin)
        },
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !submitting,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(0.7f)
                    .heightIn(min = 44.dp)
                    .testTag("quick_apply_close_button")
            ) {
                Text("Đóng", maxLines = 1, softWrap = false)
            }

            Button(
                onClick = submitApplication,
                enabled = !submitting,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier
                    .weight(1.8f)
                    .heightIn(min = 44.dp)
                    .testTag("quick_apply_submit_button")
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Đang gửi…", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                } else {
                    Text(
                        text = if (isWorkerMode) "Xác nhận ứng tuyển" else "Gửi ứng tuyển",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    ) {
        if (!refCode.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.InfoBg,
                border = BorderStroke(1.dp, SemanticColors.InfoBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_apply_ref_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        tint = SemanticColors.InfoText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Được giới thiệu qua mã $refCode",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.InfoText
                    )
                }
            }
        }

        if (workerActor != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusMD)
                    .padding(12.dp)
                    .testTag("worker_quick_apply_profile_card"),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Ứng tuyển bằng hồ sơ NLĐ",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = workerActor.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )
                workerActor.workerAccount?.cccdDisplay?.takeIf { it.isNotBlank() }?.let { cccdText ->
                    Text(
                        text = "CCCD: $cccdText",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = SemanticColors.TextSecondary
                    )
                }
                Text(
                    text = if (needSupplementalPhone) {
                        "Vui lòng bổ sung số điện thoại để hệ thống tiếp nhận đơn ứng tuyển."
                    } else {
                        "Hệ thống sẽ sử dụng họ tên và số điện thoại đã lưu trong hồ sơ NLĐ của bạn."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary
                )
            }
        }

        if (!isWorkerMode) {
            OutlinedTextField(
                value = nameInput,
                onValueChange = { updated ->
                    nameInput = updated
                    nameError = null
                    if (serverErrorField == "applicant_name") {
                        serverError = null
                        serverErrorField = null
                    }
                    handleInputChanged(updated, phoneInput)
                },
                label = { Text("Họ và tên") },
                placeholder = { Text("VD: Nguyễn Văn A") },
                isError = nameError != null || serverErrorField == "applicant_name",
                supportingText = nameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !submitting,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_apply_name_input")
            )
        }

        if (!isWorkerMode || needSupplementalPhone) {
            OutlinedTextField(
                value = phoneInput,
                onValueChange = { updated ->
                    phoneInput = updated
                    phoneError = null
                    if (serverErrorField == "applicant_phone") {
                        serverError = null
                        serverErrorField = null
                    }
                    handleInputChanged(nameInput, updated)
                },
                label = { Text(if (isWorkerMode) "Số điện thoại bổ sung" else "Số điện thoại") },
                placeholder = { Text("VD: 0912345678") },
                isError = phoneError != null || serverErrorField == "applicant_phone",
                supportingText = phoneError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !submitting,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submitApplication() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_apply_phone_input")
            )
        }

        if (!serverError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_apply_error_box")
            ) {
                Text(
                    text = serverError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        submitResult?.let { result ->
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.SuccessBg,
                border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) {}
                    .testTag("quick_apply_success_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = SemanticColors.SuccessText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Đã tiếp nhận hồ sơ ứng tuyển",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.SuccessText
                        )
                    }
                    Text(
                        text = "Mã hồ sơ: ${result.applicationId}",
                        style = MaterialTheme.typography.bodySmall.tabularNums(),
                        color = SemanticColors.SuccessText
                    )
                    if (result.idempotentReplay) {
                        Text(
                            text = "Đã ghi nhận trước đó (không tạo trùng đơn)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.SuccessText
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PublicIntroScreen(
    modifier: Modifier = Modifier,
    selectedThemeId: String = DEFAULT_VLMB_THEME_ID,
    onSelectTheme: ((String) -> Unit)? = null,
    websiteUrl: String = HrpCompanyProfileData.profile.website
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("public_intro_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CompanyBrandHeaderCard()
        CompanyAboutSectionsContent()
        PortalLegalLinksCard(
            portalBaseUrl = websiteUrl,
            sectionTestTag = "public_intro_legal_section"
        )
        if (onSelectTheme != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vlmbCardSurface()
                    .padding(16.dp)
                    .testTag("intro_theme_picker_card"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PublicSectionHeading(title = "Chủ đề màu sắc")
                VlmbThemeColorDotsRow(
                    selectedThemeId = selectedThemeId,
                    onSelectTheme = onSelectTheme,
                    dotSize = 32.dp,
                    testTagPrefix = "intro_theme_dot_",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun PublicContactScreen(
    websiteUrl: String = HrpCompanyProfileData.profile.website,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("public_contact_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CompanyBrandHeaderCard()
        CompanyContactChannelsCard(websiteUrl = websiteUrl)
        PortalLegalLinksCard(
            portalBaseUrl = websiteUrl,
            sectionTestTag = "public_contact_legal_section"
        )
    }
}

@Composable
fun PublicAboutScreen(
    websiteUrl: String = HrpCompanyProfileData.profile.website,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("public_about_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CompanyBrandHeaderCard()
        CompanyContactChannelsCard(websiteUrl = websiteUrl)
        CompanyAboutSectionsContent()
    }
}

@Composable
private fun CompanyBrandHeaderCard() {
    val profile = HrpCompanyProfileData.profile
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            color = Color.White,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(116.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vlmb_logo_full),
                contentDescription = "Việc làm HRPartner",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = profile.legalName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary
            )
            Text(
                text = profile.englishName,
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextSecondary
            )
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VlmbStatusBadge(
                text = "MST: ${profile.taxCode}",
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = profile.tagline,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextSecondary
            )
        }

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.LocationOn,
                contentDescription = null,
                tint = SemanticColors.TextMuted,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(16.dp)
            )
            Text(
                text = profile.address,
                style = MaterialTheme.typography.bodyMedium,
                color = SemanticColors.TextSecondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun CompanyContactChannelsCard(
    websiteUrl: String = HrpCompanyProfileData.profile.website,
    sectionTestTag: String = "public_contact_section",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val profile = HrpCompanyProfileData.profile
    Column(
        modifier = modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(16.dp)
            .testTag(sectionTestTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PublicSectionHeading(title = "Kênh liên hệ trực tiếp")

        profile.hotlines.forEach { hotline ->
            PublicContactActionRow(
                icon = Icons.Default.Phone,
                label = "Hotline",
                value = hotline.display,
                testTag = "public_contact_hotline_${hotline.digits}",
                onClick = { launchExternalIntent(context, Intent.ACTION_DIAL, hotline.telUri) }
            )
        }

        PublicContactActionRow(
            icon = Icons.Default.Email,
            label = "Email",
            value = profile.email,
            testTag = "public_contact_email",
            onClick = { launchExternalIntent(context, Intent.ACTION_SENDTO, profile.emailMailtoUri) }
        )

        PublicContactActionRow(
            icon = Icons.Default.Language,
            label = "Website",
            value = websiteUrl,
            testTag = "public_contact_website",
            onClick = { launchExternalIntent(context, Intent.ACTION_VIEW, websiteUrl) }
        )

        PublicContactActionRow(
            icon = Icons.AutoMirrored.Filled.Chat,
            label = "Zalo OA",
            value = profile.zaloOaLabel,
            testTag = "public_contact_zalo_oa",
            badgeContainerColor = SemanticColors.ZaloBg,
            badgeContentColor = SemanticColors.ZaloBlue,
            onClick = { launchExternalIntent(context, Intent.ACTION_VIEW, profile.zaloOaUrl) }
        )

        PublicContactActionRow(
            icon = Icons.Default.Business,
            label = "Facebook",
            value = profile.facebookFanpageLabel,
            testTag = "public_contact_facebook",
            badgeContainerColor = SemanticColors.FacebookBg,
            badgeContentColor = SemanticColors.FacebookBlue,
            onClick = { launchExternalIntent(context, Intent.ACTION_VIEW, profile.facebookFanpageUrl) }
        )

        PublicContactActionRow(
            icon = Icons.Default.Map,
            label = "Bản đồ Google Maps",
            value = "Mở chỉ đường tới văn phòng HRP Việt Nam",
            testTag = "public_contact_map",
            onClick = { launchExternalIntent(context, Intent.ACTION_VIEW, profile.mapExternalUrl) }
        )
    }
}

@Composable
private fun CompanyAboutSectionsContent() {
    val profile = HrpCompanyProfileData.profile
    profile.aboutSections.forEach { section ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PublicSectionHeading(title = section.title)
            section.paragraphs.forEach { paragraph ->
                Text(
                    text = paragraph,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SemanticColors.TextSecondary
                )
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PublicSectionHeading(title = "Lĩnh vực hoạt động & Dịch vụ")
        profile.services.forEachIndexed { idx, serviceName ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusXS)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = serviceName,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = SemanticColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PublicContactActionRow(
    icon: ImageVector,
    label: String,
    value: String,
    testTag: String,
    badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = SemanticColors.SurfaceSubtle,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = badgeContainerColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeContentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = SemanticColors.TextMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.tabularNums(),
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = SemanticColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun PublicSectionHeading(title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun PublicDetailCardWithIcon(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(28.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            content = content
        )
    }
}

@Composable
private fun PublicDetailKeyValueRow(
    label: String,
    value: String,
    subNote: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = SemanticColors.TextSecondary
            )
            if (!subNote.isNullOrBlank()) {
                Text(
                    text = subNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextMuted
                )
            }
        }
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f, fill = false)
        )
    }
}

@Composable
private fun PublicDetailDocRow(
    label: String,
    required: Boolean,
    value: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = SemanticColors.TextPrimary,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        VlmbStatusBadge(
            text = value,
            containerColor = if (required) SemanticColors.SuccessBg else SemanticColors.SurfaceSubtle,
            contentColor = if (required) SemanticColors.SuccessText else SemanticColors.TextMuted,
            borderColor = if (required) SemanticColors.SuccessBorder else SemanticColors.SurfaceBorder
        )
    }
}

private fun PublicJobsQuery.hasActiveFilters(): Boolean =
    !q.isNullOrBlank() ||
        !provinceCode.isNullOrBlank() ||
        !industrialParkCode.isNullOrBlank() ||
        !laborTypeKey.isNullOrBlank() ||
        !shiftPattern.isNullOrBlank() ||
        !genderRequirement.isNullOrBlank() ||
        salaryAdvanceAvailable

private fun PublicJobsQuery.activeDialogFilterCount(): Int {
    var count = 0
    if (!provinceCode.isNullOrBlank()) count++
    if (!industrialParkCode.isNullOrBlank()) count++
    if (!laborTypeKey.isNullOrBlank()) count++
    if (!shiftPattern.isNullOrBlank()) count++
    if (!genderRequirement.isNullOrBlank()) count++
    if (salaryAdvanceAvailable) count++
    return count
}

private fun isProvidedPublicValue(raw: String?): Boolean {
    val trimmed = raw?.trim().orEmpty()
    return trimmed.isNotEmpty() &&
        trimmed != PublicJobsContract.UNPROVIDED_LABEL &&
        trimmed != "Chưa cập nhật"
}

private fun launchExternalIntent(context: Context, action: String, uriString: String) {
    runCatching {
        val intent = Intent(action, Uri.parse(uriString))
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

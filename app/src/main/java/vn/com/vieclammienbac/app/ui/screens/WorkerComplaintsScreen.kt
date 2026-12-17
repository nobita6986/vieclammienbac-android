package vn.com.vieclammienbac.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import vn.com.vieclammienbac.app.data.ComplaintContactPerson
import vn.com.vieclammienbac.app.data.ComplaintPhotoUpload
import vn.com.vieclammienbac.app.data.HrpCompanyProfileData
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.WorkerComplaintCategory
import vn.com.vieclammienbac.app.data.WorkerComplaintCounts
import vn.com.vieclammienbac.app.data.WorkerComplaintDetail
import vn.com.vieclammienbac.app.data.WorkerComplaintEpisodeOption
import vn.com.vieclammienbac.app.data.WorkerComplaintMessage
import vn.com.vieclammienbac.app.data.WorkerComplaintPhoto
import vn.com.vieclammienbac.app.data.WorkerComplaintStatusContract
import vn.com.vieclammienbac.app.data.WorkerComplaintSummary
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.ui.components.ComplaintPhotoPreparer
import vn.com.vieclammienbac.app.ui.components.VlmbCompactFilterChip
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums
import java.io.File
import java.util.Locale
import java.util.UUID

private const val COMPLAINTS_PAGE_SIZE = 20
private const val COMPLAINT_THUMB_MAX_DIM_PX = 256
private const val COMPLAINT_VIEWER_MAX_DIM_PX = 1600

private data class ComplaintCategoryVisual(
    val category: WorkerComplaintCategory,
    val hintVi: String,
    val icon: ImageVector
)

private val COMPLAINT_CATEGORY_VISUALS = listOf(
    ComplaintCategoryVisual(
        category = WorkerComplaintCategory.ATTENDANCE,
        hintVi = "Thiếu công, sai giờ",
        icon = Icons.Default.Schedule
    ),
    ComplaintCategoryVisual(
        category = WorkerComplaintCategory.PAYROLL_ADVANCE,
        hintVi = "Sai lương, ứng tiền",
        icon = Icons.Default.Payments
    ),
    ComplaintCategoryVisual(
        category = WorkerComplaintCategory.WORKPLACE_ENVIRONMENT,
        hintVi = "Xưởng, ăn ở, an toàn",
        icon = Icons.Default.Business
    ),
    ComplaintCategoryVisual(
        category = WorkerComplaintCategory.PROJECT_MANAGER,
        hintVi = "Gửi riêng cấp trên",
        icon = Icons.Default.Shield
    )
)

private fun visualForCategory(category: WorkerComplaintCategory): ComplaintCategoryVisual =
    COMPLAINT_CATEGORY_VISUALS.firstOrNull { it.category == category } ?: COMPLAINT_CATEGORY_VISUALS.first()

private sealed interface DecodedPhotoState {
    data object Idle : DecodedPhotoState
    data object Decoding : DecodedPhotoState
    data class Ready(val bitmap: ImageBitmap) : DecodedPhotoState
    data object Failed : DecodedPhotoState
}

internal fun decodeSampledImageBitmap(bytes: ByteArray, maxDimPx: Int): ImageBitmap? {
    if (bytes.isEmpty() || maxDimPx <= 0) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var inSample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / (inSample * 2) >= maxDimPx) {
            inSample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
    }.getOrNull()
}

internal fun computeComplaintDraftFingerprint(
    categoryWire: String,
    description: String,
    entryId: String?,
    photos: List<ComplaintPhotoUpload>
): String {
    val photosSig = photos.joinToString(",") {
        "${it.fileName}:${it.mimeType}:${it.bytes.size}:${it.bytes.contentHashCode()}"
    }
    return "$categoryWire|${entryId.orEmpty()}|$description|$photosSig"
}

internal fun normalizeTelUri(rawPhone: String?): String? {
    val cleaned = rawPhone?.trim().orEmpty()
    if (cleaned.isEmpty()) return null
    val withoutPrefix = (
        if (cleaned.startsWith("tel:", ignoreCase = true)) cleaned.substring(4) else cleaned
        ).trim()
    if (withoutPrefix.isEmpty() || withoutPrefix.any { it == '*' || it == '•' || it.equals('x', ignoreCase = true) }) {
        return null
    }
    val dialDigits = buildString {
        withoutPrefix.forEachIndexed { idx, ch ->
            if (ch in '0'..'9' || (ch == '+' && idx == 0)) append(ch)
        }
    }
    return if (dialDigits.count { it in '0'..'9' } >= 6) "tel:$dialDigits" else null
}

private fun launchComplaintDialIntent(context: Context, rawPhone: String?) {
    val telUri = normalizeTelUri(rawPhone) ?: return
    runCatching {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse(telUri))
        if (context !is Activity) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkerComplaintsScreen(
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onBackToProfile: () -> Unit = {},
    initialComplaintId: String? = null,
    onConsumeInitialComplaintId: () -> Unit = {},
    directPhotoForTest: ComplaintPhotoUpload? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var selectedStatus by rememberSaveable { mutableStateOf<String?>(null) }
    var items by remember { mutableStateOf<List<WorkerComplaintSummary>>(emptyList()) }
    var counts by remember { mutableStateOf(WorkerComplaintCounts(0, 0, 0, 0, 0)) }
    var episodes by remember { mutableStateOf<List<WorkerComplaintEpisodeOption>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successBanner by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    var pendingCreateCategoryWire by rememberSaveable { mutableStateOf<String?>(null) }
    val pendingCreateCategory = pendingCreateCategoryWire?.let { wire ->
        WorkerComplaintCategory.creatableCategories.firstOrNull { it.wireValue == wire }
    }
    var detailComplaintId by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = pendingCreateCategory == null && detailComplaintId == null, onBack = onBackToProfile)

    LaunchedEffect(initialComplaintId) {
        val target = initialComplaintId?.trim()?.takeIf { it.isNotEmpty() } ?: return@LaunchedEffect
        detailComplaintId = target
        onConsumeInitialComplaintId()
    }

    LaunchedEffect(workerService, selectedStatus, refreshNonce) {
        if (!refreshing) loading = true
        loadingMore = false
        errorMsg = null
        try {
            val page = workerService.fetchComplaints(
                status = selectedStatus,
                limit = COMPLAINTS_PAGE_SIZE,
                offset = 0
            )
            items = page.items
            counts = page.counts
            total = page.total
            if (page.episodes.isNotEmpty() || episodes.isEmpty()) {
                episodes = page.episodes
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
            errorMsg = "Không thể tải danh sách khiếu nại / phản ánh."
        } finally {
            loading = false
            refreshing = false
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("worker_complaints_screen")
    ) {
        Surface(color = SemanticColors.SurfaceLight, modifier = Modifier.fillMaxWidth()) {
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
                        shape = CircleShape,
                        color = SemanticColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                VlmbHaptics.tick(haptic)
                                onBackToProfile()
                            }
                            .testTag("worker_complaints_back_button")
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
                    Text(
                        text = "Kiến nghị - Khiếu nại",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "Chọn vấn đề bạn cần gửi để công ty hỗ trợ:",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = SemanticColors.TextSecondary
                )

                ComplaintCategoryGrid(
                    selectedCategory = null,
                    enabled = true,
                    compact = true,
                    testTagPrefix = "worker_complaint_quick_category_",
                    onSelect = { category ->
                        VlmbHaptics.tick(haptic)
                        successBanner = null
                        pendingCreateCategoryWire = category.wireValue
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VlmbCompactFilterChip(
                        label = "Tất cả (${counts.total})",
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        testTag = "complaints_filter_ALL"
                    )
                    VlmbCompactFilterChip(
                        label = "Mới gửi (${counts.open})",
                        selected = selectedStatus == WorkerComplaintStatusContract.OPEN,
                        onClick = { selectedStatus = WorkerComplaintStatusContract.OPEN },
                        testTag = "complaints_filter_OPEN"
                    )
                    VlmbCompactFilterChip(
                        label = "Đang xử lý (${counts.inProgress})",
                        selected = selectedStatus == WorkerComplaintStatusContract.IN_PROGRESS,
                        onClick = { selectedStatus = WorkerComplaintStatusContract.IN_PROGRESS },
                        testTag = "complaints_filter_IN_PROGRESS"
                    )
                    VlmbCompactFilterChip(
                        label = "Đã xong (${counts.resolved})",
                        selected = selectedStatus == WorkerComplaintStatusContract.RESOLVED,
                        onClick = { selectedStatus = WorkerComplaintStatusContract.RESOLVED },
                        testTag = "complaints_filter_RESOLVED"
                    )
                    VlmbCompactFilterChip(
                        label = "Từ chối (${counts.rejected})",
                        selected = selectedStatus == WorkerComplaintStatusContract.REJECTED,
                        onClick = { selectedStatus = WorkerComplaintStatusContract.REJECTED },
                        testTag = "complaints_filter_REJECTED"
                    )
                }
            }
        }
        HorizontalDivider(color = SemanticColors.SurfaceBorder)

        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                refreshing = true
                refreshNonce++
            },
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("worker_complaints_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!successBanner.isNullOrBlank()) {
                    item(key = "success_banner") {
                        Surface(
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                            color = SemanticColors.SuccessBg,
                            border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("worker_complaints_success_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SemanticColors.SuccessText,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = successBanner.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.SuccessText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { successBanner = null },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Đóng",
                                        tint = SemanticColors.SuccessText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                when {
                    loading && items.isEmpty() -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    !errorMsg.isNullOrBlank() && items.isEmpty() -> {
                        item(key = "error") {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.ErrorBg,
                                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("worker_complaints_error_box")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = errorMsg.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.ErrorText
                                    )
                                    OutlinedButton(
                                        onClick = { refreshNonce++ },
                                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                        modifier = Modifier.testTag("worker_complaints_retry_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Thử lại")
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
                                    .padding(horizontal = 20.dp, vertical = 24.dp)
                                    .testTag("worker_complaints_empty"),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    modifier = Modifier.size(52.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Chat,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (selectedStatus == null) {
                                        "Bạn chưa gửi khiếu nại nào"
                                    } else {
                                        "Chưa có khiếu nại ở mục \"${WorkerComplaintStatusContract.labelVi(selectedStatus)}\""
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.TextPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Chọn một trong 4 mục phía trên để gửi.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("worker_complaints_empty_hint")
                                )
                            }
                        }
                    }

                    else -> {
                        if (!errorMsg.isNullOrBlank()) {
                            item(key = "inline_error") {
                                Surface(
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    color = SemanticColors.ErrorBg,
                                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = errorMsg.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.ErrorText,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                        }

                        items(items, key = { it.complaintId }) { item ->
                            WorkerComplaintCard(
                                item = item,
                                onClick = { detailComplaintId = item.complaintId }
                            )
                        }

                        if (items.size < total) {
                            item(key = "load_more") {
                                OutlinedButton(
                                    onClick = {
                                        if (loadingMore) return@OutlinedButton
                                        val requestedStatus = selectedStatus
                                        val requestedNonce = refreshNonce
                                        val requestedOffset = items.size
                                        loadingMore = true
                                        scope.launch {
                                            try {
                                                val nextPage = workerService.fetchComplaints(
                                                    status = requestedStatus,
                                                    limit = COMPLAINTS_PAGE_SIZE,
                                                    offset = requestedOffset
                                                )
                                                if (selectedStatus != requestedStatus || refreshNonce != requestedNonce) {
                                                    return@launch
                                                }
                                                val seen = items.mapTo(HashSet()) { it.complaintId }
                                                items = items + nextPage.items.filter { it.complaintId !in seen }
                                                total = nextPage.total
                                                counts = nextPage.counts
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: PortalApiException) {
                                                if (e.isSessionExpired) {
                                                    onSessionExpired()
                                                    return@launch
                                                }
                                                if (selectedStatus == requestedStatus && refreshNonce == requestedNonce) {
                                                    errorMsg = e.message
                                                }
                                            } catch (_: Exception) {
                                                if (selectedStatus == requestedStatus && refreshNonce == requestedNonce) {
                                                    errorMsg = "Không thể tải thêm khiếu nại."
                                                }
                                            } finally {
                                                if (selectedStatus == requestedStatus && refreshNonce == requestedNonce) {
                                                    loadingMore = false
                                                }
                                            }
                                        }
                                    },
                                    enabled = !loadingMore,
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("worker_complaints_load_more")
                                ) {
                                    Text(if (loadingMore) "Đang tải thêm…" else "Tải thêm khiếu nại")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingCreateCategory?.let { initialCategory ->
        key(initialCategory.wireValue) {
            CreateComplaintDialog(
                initialCategory = initialCategory,
                workerService = workerService,
                episodes = episodes,
                directPhotoForTest = directPhotoForTest,
                onSessionExpired = {
                    pendingCreateCategoryWire = null
                    onSessionExpired()
                },
                onCreated = { created ->
                    pendingCreateCategoryWire = null
                    successBanner = "Đã gửi khiếu nại ${created.complaintCode} thành công."
                    refreshNonce++
                    detailComplaintId = created.complaintId
                },
                onDismiss = { pendingCreateCategoryWire = null }
            )
        }
    }

    detailComplaintId?.let { activeId ->
        ComplaintDetailDialog(
            complaintId = activeId,
            workerService = workerService,
            onSessionExpired = {
                detailComplaintId = null
                onSessionExpired()
            },
            onUpdated = { refreshNonce++ },
            onDismiss = { detailComplaintId = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerComplaintCard(
    item: WorkerComplaintSummary,
    onClick: () -> Unit
) {
    val (statusBg, statusFg, statusBorder) = complaintStatusColors(item.status)
    val isConfidential = item.isConfidentialToPm ||
        item.routingTier == WorkerComplaintStatusContract.ROUTING_HR_BOD_ONLY

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("complaint_card_${item.complaintId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.complaintCode.ifBlank { "KN" },
                style = MaterialTheme.typography.labelMedium.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            VlmbStatusBadge(
                text = WorkerComplaintStatusContract.labelVi(item.status),
                containerColor = statusBg,
                contentColor = statusFg,
                borderColor = statusBorder
            )
        }

        Text(
            text = item.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VlmbStatusBadge(
                text = WorkerComplaintCategory.labelForWire(item.category),
                containerColor = SemanticColors.SurfaceSubtle,
                contentColor = SemanticColors.TextPrimary,
                borderColor = SemanticColors.SurfaceBorder
            )
            if (!item.appealedAt.isNullOrBlank()) {
                VlmbStatusBadge(
                    text = "Đã gửi Ban Giám đốc",
                    icon = Icons.Default.Lock,
                    containerColor = SemanticColors.WarningBg,
                    contentColor = SemanticColors.WarningText,
                    borderColor = SemanticColors.WarningBorder
                )
            } else if (isConfidential) {
                VlmbStatusBadge(
                    text = "Gửi riêng cấp trên",
                    icon = Icons.Default.Lock,
                    containerColor = SemanticColors.WarningBg,
                    contentColor = SemanticColors.WarningText,
                    borderColor = SemanticColors.WarningBorder
                )
            }
            item.projectName?.takeIf { it.isNotBlank() }?.let { proj ->
                VlmbStatusBadge(
                    text = proj,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        item.assignedHandlerName?.takeIf { it.isNotBlank() }?.let { handlerName ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "Đang xử lý: $handlerName",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = SemanticColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${item.photoCount} ảnh",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextSecondary
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = SemanticColors.TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${item.messageCount} phản hồi",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextSecondary
                    )
                }
            }
            Text(
                text = VlmbAttendanceDateUtils.formatTimestampVi(item.createdAt),
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = SemanticColors.TextMuted
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateComplaintDialog(
    initialCategory: WorkerComplaintCategory,
    workerService: WorkerPortalService,
    episodes: List<WorkerComplaintEpisodeOption>,
    directPhotoForTest: ComplaintPhotoUpload? = null,
    onSessionExpired: () -> Unit,
    onCreated: (WorkerComplaintDetail) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedCategoryWire by rememberSaveable(initialCategory.wireValue) {
        mutableStateOf(initialCategory.wireValue)
    }
    var isChangingCategory by rememberSaveable(initialCategory.wireValue) {
        mutableStateOf(false)
    }
    val selectedCategory = WorkerComplaintCategory.fromWireOrNull(selectedCategoryWire)
        ?.takeIf { it in WorkerComplaintCategory.creatableCategories }
        ?: initialCategory
    val selectedVisual = visualForCategory(selectedCategory)
    var selectedEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var descriptionInput by rememberSaveable { mutableStateOf("") }
    var photos by remember { mutableStateOf<List<ComplaintPhotoUpload>>(emptyList()) }
    var photoBusy by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var descriptionError by remember { mutableStateOf<String?>(null) }
    var serverError by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var idempotencyKey by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var lastFormFingerprint by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFilePath by rememberSaveable { mutableStateOf<String?>(null) }

    val isProjectManager = WorkerComplaintCategory.forcesConfidentialToPm(selectedCategory.wireValue)

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(WorkerPortalService.MAX_COMPLAINT_PHOTOS)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        val remaining = (WorkerPortalService.MAX_COMPLAINT_PHOTOS - photos.size).coerceAtLeast(0)
        if (remaining <= 0) {
            photoError = "Chỉ được đính kèm tối đa ${WorkerPortalService.MAX_COMPLAINT_PHOTOS} ảnh."
            return@rememberLauncherForActivityResult
        }
        val toProcess = uris.take(remaining)
        photoBusy = true
        photoError = if (uris.size > remaining) {
            "Chỉ chọn tối đa ${WorkerPortalService.MAX_COMPLAINT_PHOTOS} ảnh, các ảnh thừa đã được bỏ qua."
        } else {
            null
        }
        scope.launch {
            try {
                val added = mutableListOf<ComplaintPhotoUpload>()
                for ((idx, uri) in toProcess.withIndex()) {
                    val compressed = ComplaintPhotoPreparer.prepareFromContentUri(context, uri)
                    compressed.fold(
                        onSuccess = { bytes ->
                            added.add(
                                ComplaintPhotoUpload(
                                    fileName = "complaint_${photos.size + idx + 1}.jpg",
                                    mimeType = "image/jpeg",
                                    bytes = bytes
                                )
                            )
                        },
                        onFailure = { err ->
                            photoError = err.message ?: "Không xử lý được một ảnh đã chọn."
                        }
                    )
                }
                if (added.isNotEmpty()) {
                    photos = (photos + added).take(WorkerPortalService.MAX_COMPLAINT_PHOTOS)
                }
            } finally {
                photoBusy = false
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        val file = path?.let(::File)
        if (!success || file == null) {
            runCatching { file?.delete() }
            return@rememberLauncherForActivityResult
        }
        photoBusy = true
        photoError = null
        scope.launch {
            try {
                ComplaintPhotoPreparer.prepareFromCameraFile(file).fold(
                    onSuccess = { bytes ->
                        if (photos.size < WorkerPortalService.MAX_COMPLAINT_PHOTOS) {
                            photos = photos + ComplaintPhotoUpload(
                                fileName = "complaint_cam_${photos.size + 1}.jpg",
                                mimeType = "image/jpeg",
                                bytes = bytes
                            )
                        }
                    },
                    onFailure = { err ->
                        photoError = err.message ?: "Không xử lý được ảnh vừa chụp."
                    }
                )
            } finally {
                photoBusy = false
            }
        }
    }

    val launchCameraCapture: () -> Unit = {
        runCatching {
            val (file, uri) = ComplaintPhotoPreparer.createTempCameraFile(context)
            pendingCameraFilePath = file.absolutePath
            cameraLauncher.launch(uri)
        }.onFailure {
            pendingCameraFilePath = null
            photoError = "Không thể mở camera trên thiết bị này."
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchCameraCapture()
        } else {
            photoError = "Cần cấp quyền Camera để chụp ảnh bằng chứng."
        }
    }

    val submitComplaint: () -> Unit = submit@{
        if (submitting || photoBusy) return@submit
        descriptionError = null
        serverError = null

        val trimmedDesc = descriptionInput.trim()
        if (trimmedDesc.length !in WorkerPortalService.COMPLAINT_DESCRIPTION_MIN_LEN..WorkerPortalService.COMPLAINT_DESCRIPTION_MAX_LEN) {
            descriptionError = "Vui lòng kể rõ hơn (từ ${WorkerPortalService.COMPLAINT_DESCRIPTION_MIN_LEN} đến ${WorkerPortalService.COMPLAINT_DESCRIPTION_MAX_LEN} ký tự)."
            return@submit
        }

        val fingerprint = computeComplaintDraftFingerprint(
            categoryWire = selectedCategory.wireValue,
            description = trimmedDesc,
            entryId = selectedEntryId,
            photos = photos
        )
        if (lastFormFingerprint != null && lastFormFingerprint != fingerprint) {
            idempotencyKey = UUID.randomUUID().toString()
        }
        lastFormFingerprint = fingerprint
        val requestKey = idempotencyKey

        submitting = true
        scope.launch {
            try {
                val created = workerService.createComplaint(
                    category = selectedCategory.wireValue,
                    description = trimmedDesc,
                    entryId = selectedEntryId,
                    photos = photos,
                    idempotencyKey = requestKey
                )
                idempotencyKey = UUID.randomUUID().toString()
                lastFormFingerprint = null
                onCreated(created.complaint)
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    onSessionExpired()
                    return@launch
                }
                if (e.backendCode == "WORKER_COMPLAINT_IDEMPOTENCY_CONFLICT" || e.statusCode == 409) {
                    idempotencyKey = UUID.randomUUID().toString()
                    lastFormFingerprint = null
                }
                serverError = e.message
            } catch (_: Exception) {
                serverError = "Không thể gửi khiếu nại lúc này. Vui lòng thử lại."
            } finally {
                submitting = false
            }
        }
    }

    VlmbSafeDialogShell(
        title = "Gửi khiếu nại",
        onDismiss = onDismiss,
        dialogTestTag = "create_complaint_dialog",
        dismissible = !submitting && !photoBusy,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !submitting && !photoBusy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                modifier = Modifier
                    .weight(0.75f)
                    .height(48.dp)
                    .testTag("complaint_create_cancel_button")
            ) {
                Text("Đóng", fontWeight = FontWeight.SemiBold)
            }
            Button(
                onClick = submitComplaint,
                enabled = !submitting && !photoBusy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                modifier = Modifier
                    .weight(1.75f)
                    .height(48.dp)
                    .testTag("complaint_create_submit_button")
            ) {
                if (submitting) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Đang gửi…", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                } else {
                    Text("Gửi ngay", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("complaint_selected_category_card")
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
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = selectedVisual.icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = "Loại vấn đề",
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.TextSecondary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = selectedCategory.labelVi,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .testTag("complaint_selected_category_label")
                        )
                        if (isProjectManager) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = SemanticColors.WarningText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { isChangingCategory = !isChangingCategory },
                    enabled = !submitting,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .testTag("complaint_change_category_button")
                ) {
                    Text(
                        text = if (isChangingCategory) "Xong" else "Đổi",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (isChangingCategory) {
            Text(
                text = "Bạn cần hỗ trợ việc gì?",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary
            )
            ComplaintCategoryGrid(
                selectedCategory = selectedCategory,
                enabled = !submitting,
                compact = false,
                testTagPrefix = "complaint_category_",
                onSelect = { category ->
                    selectedCategoryWire = category.wireValue
                    isChangingCategory = false
                    serverError = null
                }
            )
        }

        if (isProjectManager) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.WarningBg,
                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complaint_pm_confidential_lock_notice")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = SemanticColors.WarningText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Chỉ gửi riêng cho cấp trên, Quản lý dự án không xem được.",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.WarningText
                    )
                }
            }
        }

        if (episodes.isNotEmpty()) {
            Text(
                text = "Nơi làm việc (không bắt buộc)",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                VlmbCompactFilterChip(
                    label = "Không chọn",
                    selected = selectedEntryId == null,
                    onClick = { if (!submitting) selectedEntryId = null },
                    testTag = "complaint_episode_none"
                )
                episodes.forEach { ep ->
                    val label = if (ep.employeeCode.isNotBlank()) {
                        "${ep.projectName} (${ep.employeeCode})"
                    } else {
                        ep.projectName
                    }
                    VlmbCompactFilterChip(
                        label = label,
                        selected = selectedEntryId == ep.entryId,
                        onClick = { if (!submitting) selectedEntryId = ep.entryId },
                        testTag = "complaint_episode_${ep.entryId}"
                    )
                }
            }
        }

        OutlinedTextField(
            value = descriptionInput,
            onValueChange = { updated ->
                descriptionInput = updated.take(WorkerPortalService.COMPLAINT_DESCRIPTION_MAX_LEN)
                descriptionError = null
                serverError = null
            },
            label = { Text("Kể ngắn gọn việc bạn gặp phải *") },
            placeholder = { Text("Ví dụ: Ngày 15/12 tôi có đi làm nhưng chưa thấy tính công...") },
            isError = descriptionError != null,
            supportingText = {
                Text(
                    text = descriptionError ?: "${descriptionInput.trim().length}/${WorkerPortalService.COMPLAINT_DESCRIPTION_MAX_LEN}",
                    style = MaterialTheme.typography.labelSmall.tabularNums()
                )
            },
            minLines = 4,
            maxLines = 8,
            enabled = !submitting,
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("complaint_description_input")
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Thêm ảnh chụp (tối đa ${WorkerPortalService.MAX_COMPLAINT_PHOTOS} ảnh)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (photoBusy) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${photos.size}/${WorkerPortalService.MAX_COMPLAINT_PHOTOS}",
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        color = if (photos.isNotEmpty()) MaterialTheme.colorScheme.primary else SemanticColors.TextMuted,
                        modifier = Modifier.testTag("complaint_photo_count_label")
                    )
                }
            }

            if (photos.size < WorkerPortalService.MAX_COMPLAINT_PHOTOS) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            if (directPhotoForTest != null) {
                                if (photos.size < WorkerPortalService.MAX_COMPLAINT_PHOTOS) {
                                    photos = photos + directPhotoForTest.copy(
                                        fileName = "test_photo_${photos.size + 1}.jpg"
                                    )
                                }
                            } else {
                                galleryLauncher.launch(
                                    PickVisualMediaRequest.Builder()
                                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        .build()
                                )
                            }
                        },
                        enabled = !submitting && !photoBusy,
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("complaint_pick_photo_button")
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chọn ảnh", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                launchCameraCapture()
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        enabled = !submitting && !photoBusy,
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("complaint_camera_photo_button")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Chụp ảnh", fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }

            if (photos.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    photos.forEachIndexed { idx, photo ->
                        key("${photo.fileName}_${photo.bytes.contentHashCode()}_$idx") {
                            ComplaintDraftPhotoThumb(
                                photo = photo,
                                index = idx,
                                enabled = !submitting,
                                onRemove = {
                                    photos = photos.filterIndexed { i, _ -> i != idx }
                                    photoError = null
                                }
                            )
                        }
                    }
                }
            }

            if (!photoError.isNullOrBlank()) {
                Text(
                    text = photoError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.ErrorText
                )
            }
        }

        if (!serverError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complaint_create_error_box")
            ) {
                Text(
                    text = serverError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.ErrorText,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
    }
}

@Composable
private fun ComplaintCategoryGrid(
    selectedCategory: WorkerComplaintCategory?,
    enabled: Boolean,
    compact: Boolean,
    testTagPrefix: String,
    onSelect: (WorkerComplaintCategory) -> Unit
) {
    val spacing = if (compact) 8.dp else 10.dp
    Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
        WorkerComplaintCategory.creatableCategories.chunked(2).forEach { rowCategories ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                rowCategories.forEach { category ->
                    ComplaintCategoryTileCard(
                        item = visualForCategory(category),
                        selected = selectedCategory == category,
                        enabled = enabled,
                        compact = compact,
                        testTag = "$testTagPrefix${category.wireValue}",
                        onClick = { onSelect(category) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
                if (rowCategories.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ComplaintCategoryTileCard(
    item: ComplaintCategoryVisual,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    testTag: String = "complaint_category_${item.category.wireValue}"
) {
    val cardShape = RoundedCornerShape(14.dp)
    val isConfidential = WorkerComplaintCategory.forcesConfidentialToPm(item.category.wireValue)
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
        SemanticColors.SurfaceLight
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        SemanticColors.SurfaceBorder
    }
    val iconBg = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        SemanticColors.SurfaceSubtle
    }
    val iconTint = if (selected) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val tilePadding = if (compact) 10.dp else 12.dp
    val iconCircleSize = if (compact) 30.dp else 34.dp
    val iconSize = if (compact) 16.dp else 18.dp
    val innerSpacing = if (compact) 4.dp else 6.dp

    Surface(
        shape = cardShape,
        color = bgColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 0.dp else 0.5.dp,
        modifier = modifier
            .heightIn(min = if (compact) 72.dp else 76.dp)
            .clip(cardShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(tilePadding),
            verticalArrangement = Arrangement.spacedBy(innerSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = iconBg,
                    modifier = Modifier.size(iconCircleSize)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(iconSize)
                        )
                    }
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                } else if (isConfidential) {
                    Surface(
                        shape = CircleShape,
                        color = SemanticColors.WarningBg,
                        border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                        modifier = Modifier.size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Gửi riêng cấp trên",
                                tint = SemanticColors.WarningText,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
            Text(
                text = item.category.labelVi,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else SemanticColors.TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.hintVi,
                style = MaterialTheme.typography.labelSmall,
                color = SemanticColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ComplaintDraftPhotoThumb(
    photo: ComplaintPhotoUpload,
    index: Int,
    enabled: Boolean,
    onRemove: () -> Unit
) {
    val previewBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = photo.bytes) {
        value = withContext(Dispatchers.Default) {
            decodeSampledImageBitmap(photo.bytes, COMPLAINT_THUMB_MAX_DIM_PX)
        }
    }
    val sizeKb = ((photo.bytes.size + 1023) / 1024).coerceAtLeast(1)

    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .background(SemanticColors.SurfaceSubtle)
            .border(1.dp, SemanticColors.SurfaceBorder, RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .testTag("complaint_photo_thumb_$index")
    ) {
        val loadedBitmap = previewBitmap
        if (loadedBitmap != null) {
            Image(
                bitmap = loadedBitmap,
                contentDescription = "Ảnh bằng chứng ${index + 1}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Image, contentDescription = null, tint = SemanticColors.TextMuted)
                Text("${sizeKb} KB", style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextMuted)
            }
        }

        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(4.dp)
        ) {
            Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = Color.White,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }

        Surface(
            shape = CircleShape,
            color = Color.Black.copy(alpha = 0.65f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(22.dp)
                .clip(CircleShape)
                .clickable(enabled = enabled, onClick = onRemove)
                .testTag("complaint_photo_remove_$index")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Xóa ảnh ${index + 1}",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComplaintDetailDialog(
    complaintId: String,
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onUpdated: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var detail by remember(complaintId) { mutableStateOf<WorkerComplaintDetail?>(null) }
    var loading by remember(complaintId) { mutableStateOf(true) }
    var errorMsg by remember(complaintId) { mutableStateOf<String?>(null) }
    var retryNonce by remember(complaintId) { mutableIntStateOf(0) }

    var replyInput by rememberSaveable(complaintId) { mutableStateOf("") }
    var replySending by remember(complaintId) { mutableStateOf(false) }
    var replyError by remember(complaintId) { mutableStateOf<String?>(null) }
    var replyIdempotencyKey by rememberSaveable(complaintId) { mutableStateOf(UUID.randomUUID().toString()) }
    var lastReplyFingerprint by rememberSaveable(complaintId) { mutableStateOf<String?>(null) }

    var appealComposerOpen by rememberSaveable(complaintId) { mutableStateOf(false) }
    var appealReasonInput by rememberSaveable(complaintId) { mutableStateOf("") }
    var appealSubmitting by remember(complaintId) { mutableStateOf(false) }
    var appealError by remember(complaintId) { mutableStateOf<String?>(null) }
    var appealSuccessBanner by remember(complaintId) { mutableStateOf<String?>(null) }
    var appealIdempotencyKey by rememberSaveable(complaintId) { mutableStateOf(UUID.randomUUID().toString()) }
    var lastAppealFingerprint by rememberSaveable(complaintId) { mutableStateOf<String?>(null) }

    var photoBytesMap by remember(complaintId) { mutableStateOf<Map<String, ByteArray>>(emptyMap()) }
    var viewerPhoto by remember(complaintId) { mutableStateOf<WorkerComplaintPhoto?>(null) }

    LaunchedEffect(complaintId, retryNonce) {
        loading = true
        errorMsg = null
        try {
            detail = workerService.fetchComplaintDetail(complaintId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            errorMsg = e.message
        } catch (_: Exception) {
            errorMsg = "Không thể tải chi tiết khiếu nại."
        } finally {
            loading = false
        }
    }

    val sendReply: () -> Unit = send@{
        if (replySending) return@send
        val active = detail ?: return@send
        if (WorkerComplaintStatusContract.isClosed(active.status)) return@send
        val trimmed = replyInput.trim()
        if (trimmed.isEmpty()) {
            replyError = "Vui lòng nhập nội dung phản hồi."
            return@send
        }
        if (lastReplyFingerprint != null && lastReplyFingerprint != trimmed) {
            replyIdempotencyKey = UUID.randomUUID().toString()
        }
        lastReplyFingerprint = trimmed
        val requestKey = replyIdempotencyKey

        replySending = true
        replyError = null
        scope.launch {
            try {
                val res = workerService.postComplaintMessage(
                    complaintId = complaintId,
                    body = trimmed,
                    idempotencyKey = requestKey
                )
                val existingIds = active.messages.mapTo(HashSet()) { it.messageId }
                val updatedMsgs = if (res.message.messageId in existingIds) {
                    active.messages
                } else {
                    active.messages + res.message
                }
                detail = active.copy(messages = updatedMsgs)
                replyInput = ""
                replyIdempotencyKey = UUID.randomUUID().toString()
                lastReplyFingerprint = null
                onUpdated()
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    onSessionExpired()
                    return@launch
                }
                if (e.backendCode == "WORKER_COMPLAINT_IDEMPOTENCY_CONFLICT") {
                    replyIdempotencyKey = UUID.randomUUID().toString()
                    lastReplyFingerprint = null
                }
                replyError = e.message
                if (e.backendCode == "WORKER_COMPLAINT_CLOSED" || e.statusCode == 409) {
                    retryNonce++
                    onUpdated()
                }
            } catch (_: Exception) {
                replyError = "Không thể gửi phản hồi lúc này. Vui lòng thử lại."
            } finally {
                replySending = false
            }
        }
    }

    val submitAppeal: () -> Unit = appeal@{
        if (appealSubmitting) return@appeal
        val active = detail ?: return@appeal
        if (!active.canAppeal) return@appeal
        val trimmed = appealReasonInput.trim()
        if (trimmed.length !in WorkerPortalService.COMPLAINT_APPEAL_REASON_MIN_LEN..WorkerPortalService.COMPLAINT_APPEAL_REASON_MAX_LEN) {
            appealError = "Vui lòng nhập lý do rõ hơn (từ ${WorkerPortalService.COMPLAINT_APPEAL_REASON_MIN_LEN} đến ${WorkerPortalService.COMPLAINT_APPEAL_REASON_MAX_LEN} ký tự)."
            return@appeal
        }
        if (lastAppealFingerprint != null && lastAppealFingerprint != trimmed) {
            appealIdempotencyKey = UUID.randomUUID().toString()
        }
        lastAppealFingerprint = trimmed
        val requestKey = appealIdempotencyKey

        appealSubmitting = true
        appealError = null
        scope.launch {
            try {
                val res = workerService.appealComplaint(
                    complaintId = complaintId,
                    reason = trimmed,
                    idempotencyKey = requestKey
                )
                detail = res.complaint
                appealComposerOpen = false
                appealReasonInput = ""
                appealIdempotencyKey = UUID.randomUUID().toString()
                lastAppealFingerprint = null
                appealSuccessBanner = "Đã chuyển khiếu nại lên Ban Giám đốc xem xét (ẩn với QLDA)."
                onUpdated()
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    onSessionExpired()
                    return@launch
                }
                if (e.backendCode == "WORKER_COMPLAINT_IDEMPOTENCY_CONFLICT") {
                    appealIdempotencyKey = UUID.randomUUID().toString()
                    lastAppealFingerprint = null
                }
                appealError = e.message
                if (e.backendCode == "WORKER_COMPLAINT_APPEAL_NOT_ALLOWED") {
                    retryNonce++
                    onUpdated()
                }
            } catch (_: Exception) {
                appealError = "Không thể gửi lên Ban Giám đốc lúc này. Vui lòng thử lại."
            } finally {
                appealSubmitting = false
            }
        }
    }

    VlmbSafeDialogShell(
        title = detail?.complaintCode?.ifBlank { "Chi tiết khiếu nại" } ?: "Chi tiết khiếu nại",
        subtitle = detail?.let { WorkerComplaintCategory.labelForWire(it.category) },
        onDismiss = onDismiss,
        dialogTestTag = "complaint_detail_dialog",
        dismissible = !replySending && !appealSubmitting,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !replySending && !appealSubmitting,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("complaint_detail_close_button")
            ) {
                Text("Đóng")
            }
        }
    ) {
        when {
            loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            !errorMsg.isNullOrBlank() -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(errorMsg.orEmpty(), color = SemanticColors.ErrorText, style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(
                        onClick = { retryNonce++ },
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier.testTag("complaint_detail_retry_button")
                    ) {
                        Text("Thử lại")
                    }
                }
            }

            detail != null -> {
                val item = detail!!
                val (statusBg, statusFg, statusBorder) = complaintStatusColors(item.status)
                val isPrivateHrBod = item.isConfidentialToPm ||
                    item.routingTier == WorkerComplaintStatusContract.ROUTING_HR_BOD_ONLY ||
                    !item.appealedAt.isNullOrBlank()
                val isClosed = WorkerComplaintStatusContract.isClosed(item.status)
                val hotlineDisplay = item.hotlinePhone.ifBlank { HrpCompanyProfileData.BOD_HOTLINE_DISPLAY }
                val hotlineDial = item.hotlineTel.ifBlank { HrpCompanyProfileData.BOD_HOTLINE_DIGITS }

                if (!appealSuccessBanner.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.SuccessBg,
                        border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("complaint_appeal_success_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SemanticColors.SuccessText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = appealSuccessBanner.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.SuccessText
                            )
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    VlmbStatusBadge(
                        text = WorkerComplaintStatusContract.labelVi(item.status),
                        containerColor = statusBg,
                        contentColor = statusFg,
                        borderColor = statusBorder
                    )
                    if (!item.appealedAt.isNullOrBlank()) {
                        VlmbStatusBadge(
                            text = "Đã chuyển lên Ban Giám đốc (ẩn với QLDA)",
                            icon = Icons.Default.Lock,
                            containerColor = SemanticColors.WarningBg,
                            contentColor = SemanticColors.WarningText,
                            borderColor = SemanticColors.WarningBorder,
                            modifier = Modifier.testTag("complaint_detail_appealed_badge")
                        )
                    } else if (isPrivateHrBod) {
                        VlmbStatusBadge(
                            text = "Gửi riêng cấp trên",
                            icon = Icons.Default.Lock,
                            containerColor = SemanticColors.WarningBg,
                            contentColor = SemanticColors.WarningText,
                            borderColor = SemanticColors.WarningBorder
                        )
                    }
                    item.projectName?.takeIf { it.isNotBlank() }?.let { proj ->
                        VlmbStatusBadge(
                            text = proj,
                            containerColor = SemanticColors.SurfaceSubtle,
                            contentColor = SemanticColors.TextPrimary,
                            borderColor = SemanticColors.SurfaceBorder
                        )
                    }
                }

                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )

                Text(
                    text = "Gửi lúc: ${VlmbAttendanceDateUtils.formatTimestampVi(item.createdAt)}",
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextMuted
                )

                ComplaintRecipientsAndHandlerCard(
                    isPrivateHrBod = isPrivateHrBod,
                    projectManagers = item.projectManagers,
                    assignedHandler = item.assignedHandler,
                    hotlineDisplay = hotlineDisplay,
                    hotlineDial = hotlineDial,
                    onCallPhone = { phone -> launchComplaintDialIntent(context, phone) }
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .vlmbMutedTile()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Nội dung bạn đã gửi",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextSecondary
                    )
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = SemanticColors.TextPrimary
                    )
                }

                if (!item.resolutionSummary.isNullOrBlank()) {
                    val resBg = if (item.status == WorkerComplaintStatusContract.RESOLVED) {
                        SemanticColors.SuccessBg
                    } else {
                        SemanticColors.SurfaceSubtle
                    }
                    val resFg = if (item.status == WorkerComplaintStatusContract.RESOLVED) {
                        SemanticColors.SuccessText
                    } else {
                        SemanticColors.TextPrimary
                    }
                    val resBorder = if (item.status == WorkerComplaintStatusContract.RESOLVED) {
                        SemanticColors.SuccessBorder
                    } else {
                        SemanticColors.SurfaceBorder
                    }
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = resBg,
                        border = BorderStroke(1.dp, resBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("complaint_detail_resolution_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Kết quả từ công ty",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = resFg
                            )
                            Text(
                                text = item.resolutionSummary,
                                style = MaterialTheme.typography.bodySmall,
                                color = resFg
                            )
                            item.resolvedByHandler?.let { resolver ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Người chốt: ${resolver.displayName} (${resolver.roleLabel})",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = resFg,
                                        modifier = Modifier.weight(1f)
                                    )
                                    resolver.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                                        Spacer(modifier = Modifier.width(6.dp))
                                        ComplaintPhoneCallChip(
                                            phoneDisplay = phone,
                                            onClick = { launchComplaintDialIntent(context, phone) },
                                            testTag = "complaint_resolved_by_call"
                                        )
                                    }
                                }
                            }
                            item.resolvedAt?.takeIf { it.isNotBlank() }?.let { resolvedAt ->
                                Text(
                                    text = "Cập nhật: ${VlmbAttendanceDateUtils.formatTimestampVi(resolvedAt)}",
                                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                                    color = resFg.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                if (item.photos.isNotEmpty()) {
                    Text(
                        text = "Ảnh đã gửi (${item.photos.size})",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item.photos.forEach { photo ->
                            key(photo.photoId) {
                                AuthenticatedComplaintPhotoThumb(
                                    complaintId = item.complaintId,
                                    photo = photo,
                                    cachedBytes = photoBytesMap[photo.photoId],
                                    workerService = workerService,
                                    onBytesLoaded = { bytes ->
                                        photoBytesMap = photoBytesMap + (photo.photoId to bytes)
                                    },
                                    onSessionExpired = onSessionExpired,
                                    onClick = { viewerPhoto = photo }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = SemanticColors.SurfaceBorder)

                Text(
                    text = "Tin nhắn trao đổi (${item.messages.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )

                if (item.messages.isEmpty()) {
                    Text(
                        text = if (isClosed) {
                            "Không có tin nhắn trao đổi."
                        } else {
                            "Chưa có tin nhắn. Bạn có thể nhắn thêm thông tin bên dưới."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextMuted
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item.messages.forEach { msg ->
                            ComplaintMessageBubble(
                                message = msg,
                                onCallPhone = { phone -> launchComplaintDialIntent(context, phone) }
                            )
                        }
                    }
                }

                if (isClosed) {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.SurfaceSubtle,
                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("complaint_closed_notice")
                    ) {
                        Text(
                            text = "Khiếu nại này đã ${WorkerComplaintStatusContract.labelVi(item.status).lowercase(Locale.ROOT)}, không thể gửi thêm tin nhắn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary,
                            modifier = Modifier.padding(12.dp)
                        )
                    }

                    if (item.canAppeal) {
                        Surface(
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                            color = SemanticColors.WarningBg,
                            border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("complaint_appeal_safeguard_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Chưa hài lòng với kết quả? Bạn có thể gửi trực tiếp lên Ban Giám đốc kiểm tra lại (QLDA không xem được).",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = SemanticColors.WarningText
                                )
                                if (!appealComposerOpen) {
                                    OutlinedButton(
                                        onClick = {
                                            appealComposerOpen = true
                                            appealError = null
                                        },
                                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                            .testTag("complaint_appeal_open_button")
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Chưa thỏa đáng — Gửi lên Ban Giám đốc",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    OutlinedTextField(
                                        value = appealReasonInput,
                                        onValueChange = { updated ->
                                            appealReasonInput = updated.take(WorkerPortalService.COMPLAINT_APPEAL_REASON_MAX_LEN)
                                            appealError = null
                                        },
                                        label = { Text("Lý do chưa thỏa đáng *") },
                                        placeholder = { Text("Ví dụ: Bảng công vẫn còn thiếu 2 ngày, mong Ban Giám đốc kiểm tra giúp…") },
                                        isError = appealError != null,
                                        supportingText = {
                                            Text(
                                                text = appealError ?: "${appealReasonInput.trim().length}/${WorkerPortalService.COMPLAINT_APPEAL_REASON_MAX_LEN}",
                                                style = MaterialTheme.typography.labelSmall.tabularNums()
                                            )
                                        },
                                        minLines = 3,
                                        maxLines = 6,
                                        enabled = !appealSubmitting,
                                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("complaint_appeal_reason_input")
                                    )
                                    if (!appealError.isNullOrBlank()) {
                                        Text(
                                            text = appealError.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.ErrorText,
                                            modifier = Modifier.testTag("complaint_appeal_error")
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                appealComposerOpen = false
                                                appealError = null
                                            },
                                            enabled = !appealSubmitting,
                                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                            modifier = Modifier
                                                .weight(0.7f)
                                                .height(44.dp)
                                                .testTag("complaint_appeal_cancel_button")
                                        ) {
                                            Text("Hủy")
                                        }
                                        Button(
                                            onClick = submitAppeal,
                                            enabled = !appealSubmitting && appealReasonInput.isNotBlank(),
                                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                            modifier = Modifier
                                                .weight(1.6f)
                                                .height(44.dp)
                                                .testTag("complaint_appeal_submit_button")
                                        ) {
                                            if (appealSubmitting) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Đang gửi…", fontWeight = FontWeight.Bold)
                                            } else {
                                                Text("Gửi lên Ban Giám đốc", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (item.appealCount >= 1) {
                        Surface(
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                            color = SemanticColors.InfoBg,
                            border = BorderStroke(1.dp, SemanticColors.InfoBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("complaint_appeal_final_notice")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Đã được Ban Điều hành xem xét và chốt kết quả · Hotline $hotlineDisplay",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SemanticColors.InfoText
                                )
                                ComplaintPhoneCallChip(
                                    phoneDisplay = hotlineDisplay,
                                    onClick = { launchComplaintDialIntent(context, hotlineDial) },
                                    testTag = "complaint_appeal_final_call_button"
                                )
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = replyInput,
                            onValueChange = { updated ->
                                replyInput = updated.take(WorkerPortalService.COMPLAINT_BODY_MAX_LEN)
                                replyError = null
                            },
                            label = { Text("Nhắn thêm cho công ty") },
                            placeholder = { Text("Viết thêm thông tin nếu cần…") },
                            enabled = !replySending,
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("complaint_reply_input")
                        )
                        if (!replyError.isNullOrBlank()) {
                            Text(
                                text = replyError.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.ErrorText,
                                modifier = Modifier.testTag("complaint_reply_error")
                            )
                        }
                        Button(
                            onClick = sendReply,
                            enabled = !replySending && replyInput.isNotBlank(),
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("complaint_reply_send_button")
                        ) {
                            if (replySending) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Đang gửi…")
                            } else {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Gửi tin nhắn", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    viewerPhoto?.let { activePhoto ->
        ComplaintPhotoViewerDialog(
            complaintId = complaintId,
            photo = activePhoto,
            initialBytes = photoBytesMap[activePhoto.photoId],
            workerService = workerService,
            onBytesLoaded = { bytes ->
                photoBytesMap = photoBytesMap + (activePhoto.photoId to bytes)
            },
            onSessionExpired = {
                viewerPhoto = null
                onSessionExpired()
            },
            onDismiss = { viewerPhoto = null }
        )
    }
}

@Composable
private fun AuthenticatedComplaintPhotoThumb(
    complaintId: String,
    photo: WorkerComplaintPhoto,
    cachedBytes: ByteArray?,
    workerService: WorkerPortalService,
    onBytesLoaded: (ByteArray) -> Unit,
    onSessionExpired: () -> Unit,
    onClick: () -> Unit
) {
    var loading by remember(photo.photoId) { mutableStateOf(cachedBytes == null) }
    var failed by remember(photo.photoId) { mutableStateOf(false) }

    LaunchedEffect(complaintId, photo.photoId, cachedBytes) {
        if (cachedBytes != null) {
            loading = false
            failed = false
            return@LaunchedEffect
        }
        loading = true
        failed = false
        try {
            val bytes = workerService.fetchComplaintPhotoBytes(complaintId, photo.photoId)
            onBytesLoaded(bytes)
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
        value = cachedBytes?.let { raw ->
            withContext(Dispatchers.Default) {
                decodeSampledImageBitmap(raw, COMPLAINT_THUMB_MAX_DIM_PX)
            }
        }
    }

    Box(
        modifier = Modifier
            .size(78.dp)
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .background(SemanticColors.SurfaceSubtle)
            .border(1.dp, SemanticColors.SurfaceBorder, RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .clickable(onClick = onClick)
            .testTag("complaint_detail_photo_${photo.photoId}"),
        contentAlignment = Alignment.Center
    ) {
        val loadedBitmap = bitmap
        when {
            loadedBitmap != null -> Image(
                bitmap = loadedBitmap,
                contentDescription = "Ảnh bằng chứng ${photo.sortOrder}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            loading -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
            failed -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Image, contentDescription = null, tint = SemanticColors.ErrorText, modifier = Modifier.size(18.dp))
                Text("Xem lại", style = MaterialTheme.typography.labelSmall, color = SemanticColors.ErrorText)
            }
            else -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Image, contentDescription = null, tint = SemanticColors.TextMuted, modifier = Modifier.size(20.dp))
                Text("Ảnh ${photo.sortOrder}", style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun ComplaintPhotoViewerDialog(
    complaintId: String,
    photo: WorkerComplaintPhoto,
    initialBytes: ByteArray?,
    workerService: WorkerPortalService,
    onBytesLoaded: (ByteArray) -> Unit,
    onSessionExpired: () -> Unit,
    onDismiss: () -> Unit
) {
    var bytes by remember(photo.photoId) { mutableStateOf(initialBytes) }
    var loading by remember(photo.photoId) { mutableStateOf(initialBytes == null) }
    var errorMsg by remember(photo.photoId) { mutableStateOf<String?>(null) }
    var retryNonce by remember(photo.photoId) { mutableIntStateOf(0) }

    LaunchedEffect(photo.photoId, retryNonce) {
        if (bytes != null && retryNonce == 0) {
            loading = false
            return@LaunchedEffect
        }
        loading = true
        errorMsg = null
        try {
            val loaded = workerService.fetchComplaintPhotoBytes(complaintId, photo.photoId)
            bytes = loaded
            onBytesLoaded(loaded)
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            errorMsg = e.message
        } catch (_: Exception) {
            errorMsg = "Không tải được ảnh bằng chứng."
        } finally {
            loading = false
        }
    }

    val decodedState by produceState<DecodedPhotoState>(
        initialValue = if (bytes == null) DecodedPhotoState.Idle else DecodedPhotoState.Decoding,
        key1 = bytes
    ) {
        val raw = bytes
        if (raw == null) {
            value = DecodedPhotoState.Idle
            return@produceState
        }
        value = DecodedPhotoState.Decoding
        val decoded = withContext(Dispatchers.Default) {
            decodeSampledImageBitmap(raw, COMPLAINT_VIEWER_MAX_DIM_PX)
        }
        value = if (decoded != null) DecodedPhotoState.Ready(decoded) else DecodedPhotoState.Failed
    }

    VlmbSafeDialogShell(
        title = "Ảnh bằng chứng #${photo.sortOrder}",
        onDismiss = onDismiss,
        dialogTestTag = "complaint_photo_viewer_dialog",
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Text("Đóng")
            }
        }
    ) {
        when {
            loading || decodedState is DecodedPhotoState.Decoding -> Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            !errorMsg.isNullOrBlank() -> Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(errorMsg.orEmpty(), color = SemanticColors.ErrorText, style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { retryNonce++ }) { Text("Thử lại") }
            }
            decodedState is DecodedPhotoState.Ready -> Image(
                bitmap = (decodedState as DecodedPhotoState.Ready).bitmap,
                contentDescription = "Ảnh bằng chứng #${photo.sortOrder}",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 220.dp, max = 420.dp)
                    .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            )
            else -> Text(
                text = "Không giải mã được định dạng ảnh.",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.ErrorText
            )
        }
    }
}

@Composable
private fun ComplaintRecipientsAndHandlerCard(
    isPrivateHrBod: Boolean,
    projectManagers: List<ComplaintContactPerson>,
    assignedHandler: ComplaintContactPerson?,
    hotlineDisplay: String,
    hotlineDial: String,
    onCallPhone: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = SemanticColors.SurfaceLight,
        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("complaint_detail_recipients_card")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Nơi tiếp nhận & Người xử lý",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary
            )

            if (isPrivateHrBod) {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    color = SemanticColors.WarningBg,
                    border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complaint_recipients_private_notice")
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = SemanticColors.WarningText,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Gửi riêng Phòng Nhân sự & Ban Điều hành (QLDA không xem được)",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.WarningText
                            )
                        }
                        ComplaintPhoneCallChip(
                            phoneDisplay = hotlineDisplay,
                            onClick = { onCallPhone(hotlineDial) },
                            testTag = "complaint_detail_hotline_call_button"
                        )
                    }
                }
            } else {
                projectManagers.forEachIndexed { idx, pm ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("complaint_recipient_pm_$idx"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = pm.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary
                            )
                            Text(
                                text = pm.roleLabel.ifBlank { "Quản lý dự án" },
                                style = MaterialTheme.typography.labelSmall,
                                color = SemanticColors.TextSecondary
                            )
                        }
                        pm.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                            Spacer(modifier = Modifier.width(8.dp))
                            ComplaintPhoneCallChip(
                                phoneDisplay = phone,
                                onClick = { onCallPhone(phone) },
                                testTag = "complaint_pm_call_$idx"
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complaint_recipient_hr_bod"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Phòng Nhân sự & Ban Điều hành",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = SemanticColors.TextPrimary
                        )
                        Text(
                            text = "Đường dây nóng hỗ trợ",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    ComplaintPhoneCallChip(
                        phoneDisplay = hotlineDisplay,
                        onClick = { onCallPhone(hotlineDial) },
                        testTag = "complaint_detail_hotline_call_button"
                    )
                }
            }

            if (assignedHandler != null) {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complaint_assigned_handler_row")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Đang xử lý: ${assignedHandler.displayName} (${assignedHandler.roleLabel})",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        assignedHandler.phone?.takeIf { it.isNotBlank() }?.let { phone ->
                            Spacer(modifier = Modifier.width(8.dp))
                            ComplaintPhoneCallChip(
                                phoneDisplay = phone,
                                onClick = { onCallPhone(phone) },
                                testTag = "complaint_assigned_handler_call"
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ComplaintPhoneCallChip(
    phoneDisplay: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
        color = SemanticColors.SuccessBg,
        border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
        modifier = Modifier
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusXS))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Phone,
                contentDescription = "Gọi $phoneDisplay",
                tint = SemanticColors.SuccessText,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = "Gọi $phoneDisplay",
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                fontWeight = FontWeight.Bold,
                color = SemanticColors.SuccessText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ComplaintMessageBubble(
    message: WorkerComplaintMessage,
    onCallPhone: (String) -> Unit = {}
) {
    val isWorker = message.senderKind.equals("WORKER", ignoreCase = true)
    val bgColor = if (isWorker) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
    } else {
        SemanticColors.SurfaceSubtle
    }
    val borderColor = if (isWorker) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)
    } else {
        SemanticColors.SurfaceBorder
    }

    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("complaint_message_${message.messageId}")
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = message.senderDisplayLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isWorker) MaterialTheme.colorScheme.onPrimaryContainer else SemanticColors.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = VlmbAttendanceDateUtils.formatTimestampVi(message.createdAt),
                    style = MaterialTheme.typography.labelSmall.tabularNums(),
                    color = SemanticColors.TextMuted
                )
            }
            Text(
                text = message.body,
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextPrimary
            )
            if (!isWorker && !message.senderPhone.isNullOrBlank()) {
                ComplaintPhoneCallChip(
                    phoneDisplay = message.senderPhone,
                    onClick = { onCallPhone(message.senderPhone) },
                    testTag = "complaint_message_call_${message.messageId}"
                )
            }
        }
    }
}

private fun complaintStatusColors(status: String): Triple<Color, Color, Color> =
    when (status.trim().uppercase(Locale.ROOT)) {
        WorkerComplaintStatusContract.OPEN ->
            Triple(SemanticColors.InfoBg, SemanticColors.InfoText, SemanticColors.InfoBorder)
        WorkerComplaintStatusContract.IN_PROGRESS ->
            Triple(SemanticColors.WarningBg, SemanticColors.WarningText, SemanticColors.WarningBorder)
        WorkerComplaintStatusContract.RESOLVED ->
            Triple(SemanticColors.SuccessBg, SemanticColors.SuccessText, SemanticColors.SuccessBorder)
        WorkerComplaintStatusContract.REJECTED ->
            Triple(SemanticColors.ErrorBg, SemanticColors.ErrorText, SemanticColors.ErrorBorder)
        else ->
            Triple(SemanticColors.SurfaceSubtle, SemanticColors.TextSecondary, SemanticColors.SurfaceBorder)
    }

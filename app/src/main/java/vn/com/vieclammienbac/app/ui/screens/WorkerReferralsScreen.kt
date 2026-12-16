package vn.com.vieclammienbac.app.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.data.HrpCompanyProfileData
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PublicJobsContract
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.data.WorkerReferralActiveJob
import vn.com.vieclammienbac.app.data.WorkerReferralContract
import vn.com.vieclammienbac.app.data.WorkerReferralCounts
import vn.com.vieclammienbac.app.data.WorkerReferralItem
import vn.com.vieclammienbac.app.ui.components.VlmbCompactFilterChip
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums
import java.util.Locale
import java.util.UUID

private const val REFERRALS_PAGE_SIZE = 30

internal fun launchReferralShareIntent(
    context: Context,
    shareText: String,
    chooserTitle: String = "Chia sẻ giới thiệu việc làm"
) {
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle)
        if (context !is Activity) {
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}

internal fun buildPersonalReferralShareMessage(
    shareBaseUrl: String,
    referralCode: String,
    selectedJob: WorkerReferralActiveJob? = null
): String {
    val cleanBase = shareBaseUrl.trim().trimEnd('/').ifEmpty { HrpCompanyProfileData.profile.website }
    val cleanCode = referralCode.trim().uppercase(Locale.ROOT)
    return if (selectedJob != null && selectedJob.publicSlug.isNotBlank()) {
        val jobUrl = PublicJobsContract.buildReferralJobShareUrl(cleanBase, selectedJob.publicSlug, cleanCode)
        "Mình giới thiệu việc làm \"${selectedJob.jobTitle}\" trên Việc làm HRPartner. Ứng tuyển qua link: $jobUrl"
    } else {
        "Mình giới thiệu cơ hội việc làm tại HRPartner Việt Nam. Xem việc đang tuyển qua mã $cleanCode: $cleanBase/viec-lam?ref=$cleanCode"
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WorkerReferralsScreen(
    workerService: WorkerPortalService,
    onSessionExpired: () -> Unit,
    onBackToProfile: () -> Unit = {},
    onReferralInfoLoaded: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()

    var referralCode by remember { mutableStateOf("") }
    var shareBaseUrl by remember { mutableStateOf(HrpCompanyProfileData.profile.website) }
    var counts by remember { mutableStateOf(WorkerReferralCounts(0, 0, 0, 0, 0)) }
    var items by remember { mutableStateOf<List<WorkerReferralItem>>(emptyList()) }
    var activeJobs by remember { mutableStateOf<List<WorkerReferralActiveJob>>(emptyList()) }
    var total by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var loadingMore by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var loadMoreError by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    var copiedNotice by remember { mutableStateOf<String?>(null) }
    var selectedProgressFilter by rememberSaveable { mutableStateOf<String?>(null) }

    // Quick referral form states
    var candidateName by rememberSaveable { mutableStateOf("") }
    var candidatePhone by rememberSaveable { mutableStateOf("") }
    var selectedJob by remember { mutableStateOf<WorkerReferralActiveJob?>(null) }
    var jobMenuExpanded by remember { mutableStateOf(false) }
    var noteInput by rememberSaveable { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var formSuccess by remember { mutableStateOf<String?>(null) }
    var submitting by remember { mutableStateOf(false) }
    var idempotencyKey by rememberSaveable { mutableStateOf(UUID.randomUUID().toString()) }
    var lastFormFingerprint by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBackToProfile)

    LaunchedEffect(workerService, refreshNonce) {
        if (!refreshing) loading = true
        loadingMore = false
        loadError = null
        loadMoreError = null
        try {
            val page = workerService.fetchReferrals(limit = REFERRALS_PAGE_SIZE, offset = 0)
            referralCode = page.referralCode
            shareBaseUrl = page.shareBaseUrl
            counts = page.counts
            items = page.items
            activeJobs = page.activeJobs
            total = page.total
            if (page.referralCode.isNotBlank()) {
                onReferralInfoLoaded(page.referralCode, page.shareBaseUrl)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            loadError = e.message
        } catch (_: Exception) {
            loadError = "Không thể tải thông tin giới thiệu bạn bè."
        } finally {
            loading = false
            refreshing = false
        }
    }

    val submitReferral: () -> Unit = submit@{
        if (submitting) return@submit
        focusManager.clearFocus()
        keyboardController?.hide()
        nameError = null
        phoneError = null
        formError = null
        formSuccess = null

        val normName = PublicJobsContract.normalizeApplicantName(candidateName)
        val normPhone = PublicJobsContract.normalizeVietnamPhone(candidatePhone)
        if (normName == null) {
            nameError = "Họ tên bạn bè cần từ 2 đến 120 ký tự."
        }
        if (normPhone == null) {
            phoneError = "Số điện thoại Việt Nam chưa hợp lệ (VD: 0912345678)."
        }
        if (normName == null || normPhone == null) return@submit

        val cleanNote = noteInput.trim().takeIf { it.isNotEmpty() }
        val fingerprint = "$normName|$normPhone|${selectedJob?.briefId.orEmpty()}|${cleanNote.orEmpty()}"
        if (lastFormFingerprint != null && lastFormFingerprint != fingerprint) {
            idempotencyKey = UUID.randomUUID().toString()
        }
        lastFormFingerprint = fingerprint

        submitting = true
        scope.launch {
            try {
                val res = workerService.createReferral(
                    candidateName = normName,
                    candidatePhone = normPhone,
                    briefId = selectedJob?.briefId,
                    note = cleanNote,
                    idempotencyKey = idempotencyKey
                )
                formSuccess = if (res.idempotentReplay) {
                    "Đã ghi nhận giới thiệu ${res.referral.candidateName} trước đó."
                } else {
                    "Đã gửi giới thiệu ${res.referral.candidateName} (${res.referral.candidatePhoneMasked}) thành công!"
                }
                candidateName = ""
                candidatePhone = ""
                noteInput = ""
                selectedJob = null
                idempotencyKey = UUID.randomUUID().toString()
                lastFormFingerprint = null
                refreshNonce++
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    onSessionExpired()
                    return@launch
                }
                formError = e.message
            } catch (_: Exception) {
                formError = "Không thể gửi giới thiệu lúc này. Vui lòng thử lại."
            } finally {
                submitting = false
            }
        }
    }

    val displayedItems = remember(items, selectedProgressFilter) {
        val filter = selectedProgressFilter
        if (filter.isNullOrBlank()) items else items.filter { it.progressStatus.equals(filter, ignoreCase = true) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("worker_referrals_screen")
    ) {
        Surface(color = SemanticColors.SurfaceLight, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        .testTag("worker_referrals_back_button")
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
                        text = "Giới thiệu bạn bè",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Gửi mã hoặc số điện thoại bạn bè để công ty gọi tư vấn việc làm",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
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
                    .testTag("worker_referrals_list"),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (loading && referralCode.isBlank() && items.isEmpty()) {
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
                } else if (!loadError.isNullOrBlank() && referralCode.isBlank()) {
                    item(key = "load_error") {
                        Surface(
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                            color = SemanticColors.ErrorBg,
                            border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("worker_referrals_error_box")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(loadError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SemanticColors.ErrorText)
                                OutlinedButton(
                                    onClick = { refreshNonce++ },
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                    modifier = Modifier.testTag("worker_referrals_retry_button")
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Thử lại")
                                }
                            }
                        }
                    }
                } else {
                    // 1. Personal Referral Code Card
                    if (referralCode.isNotBlank()) {
                        item(key = "referral_code_card") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .vlmbCardSurface()
                                    .padding(16.dp)
                                    .testTag("worker_referral_code_card"),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.CardGiftcard,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Mã giới thiệu của bạn",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.TextPrimary
                                        )
                                        Text(
                                            text = "Gửi mã hoặc link này cho bạn bè đăng ký đi làm",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.TextSecondary
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = referralCode,
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 26.sp,
                                            letterSpacing = 2.sp
                                        ),
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                            .testTag("worker_referral_code_value")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            VlmbHaptics.tick(haptic)
                                            runCatching {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                                cm?.setPrimaryClip(ClipData.newPlainText("Mã giới thiệu HRPartner", referralCode))
                                            }
                                            copiedNotice = "Đã sao chép mã $referralCode"
                                        },
                                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("worker_referral_copy_button")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Sao chép mã", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                    Button(
                                        onClick = {
                                            VlmbHaptics.tick(haptic)
                                            val text = buildPersonalReferralShareMessage(
                                                shareBaseUrl = shareBaseUrl,
                                                referralCode = referralCode,
                                                selectedJob = selectedJob
                                            )
                                            launchReferralShareIntent(context, text)
                                        },
                                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("worker_referral_share_button")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Chia sẻ link", fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }

                                if (!copiedNotice.isNullOrBlank()) {
                                    Text(
                                        text = copiedNotice.orEmpty(),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SemanticColors.SuccessText,
                                        modifier = Modifier.testTag("worker_referral_copied_notice")
                                    )
                                }
                            }
                        }
                    }

                    // 2. Quick Referral Form Card
                    item(key = "quick_referral_form") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .vlmbCardSurface()
                                .padding(16.dp)
                                .testTag("worker_referral_form_card"),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PublicSectionHeading(title = "Gửi thông tin bạn bè")
                            Text(
                                text = "Điền tên và số điện thoại, công ty sẽ gọi tư vấn việc cho bạn của bạn.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )

                            OutlinedTextField(
                                value = candidateName,
                                onValueChange = { updated ->
                                    candidateName = updated.take(120)
                                    nameError = null
                                    formError = null
                                },
                                label = { Text("Tên bạn bè *") },
                                placeholder = { Text("Ví dụ: Trần Văn B") },
                                isError = nameError != null,
                                supportingText = nameError?.let { msg -> { Text(msg) } },
                                singleLine = true,
                                enabled = !submitting,
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("referral_candidate_name_input")
                            )

                            OutlinedTextField(
                                value = candidatePhone,
                                onValueChange = { updated ->
                                    candidatePhone = updated.take(20)
                                    phoneError = null
                                    formError = null
                                },
                                label = { Text("Số điện thoại *") },
                                placeholder = { Text("Ví dụ: 0912345678") },
                                isError = phoneError != null,
                                supportingText = phoneError?.let { msg -> { Text(msg) } },
                                singleLine = true,
                                enabled = !submitting,
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Phone,
                                    imeAction = ImeAction.Next
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("referral_candidate_phone_input")
                            )

                            if (activeJobs.isNotEmpty()) {
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    Surface(
                                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                        color = SemanticColors.SurfaceSubtle,
                                        border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
                                            .clickable(enabled = !submitting) { jobMenuExpanded = true }
                                            .testTag("referral_job_selector")
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Việc làm (không bắt buộc)",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SemanticColors.TextMuted
                                                )
                                                Text(
                                                    text = selectedJob?.let { job ->
                                                        if (!job.projectName.isNullOrBlank()) {
                                                            "${job.jobTitle} · ${job.projectName}"
                                                        } else {
                                                            job.jobTitle
                                                        }
                                                    } ?: "Để công ty tự tư vấn việc phù hợp",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = SemanticColors.TextPrimary,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Icon(
                                                imageVector = Icons.Default.ExpandMore,
                                                contentDescription = "Chọn việc làm",
                                                tint = SemanticColors.TextSecondary
                                            )
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = jobMenuExpanded,
                                        onDismissRequest = { jobMenuExpanded = false },
                                        modifier = Modifier.fillMaxWidth(0.88f)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Để công ty tự tư vấn việc phù hợp") },
                                            onClick = {
                                                selectedJob = null
                                                jobMenuExpanded = false
                                            }
                                        )
                                        activeJobs.forEach { job ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column {
                                                        Text(
                                                            text = job.jobTitle,
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                        job.projectName?.takeIf { it.isNotBlank() }?.let { proj ->
                                                            Text(
                                                                text = proj,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = SemanticColors.TextSecondary
                                                            )
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    selectedJob = job
                                                    jobMenuExpanded = false
                                                },
                                                modifier = Modifier.testTag("referral_job_option_${job.briefId}")
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = noteInput,
                                onValueChange = { updated ->
                                    noteInput = updated.take(WorkerPortalService.REFERRAL_NOTE_MAX_LEN)
                                    formError = null
                                },
                                label = { Text("Ghi chú thêm (không bắt buộc)") },
                                placeholder = { Text("Ví dụ: Đi làm ngay, muốn làm ca ngày…") },
                                minLines = 2,
                                maxLines = 4,
                                enabled = !submitting,
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("referral_note_input")
                            )

                            if (!formError.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    color = SemanticColors.ErrorBg,
                                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("referral_error_box")
                                ) {
                                    Text(
                                        text = formError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.ErrorText,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            if (!formSuccess.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    color = SemanticColors.SuccessBg,
                                    border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("referral_success_box")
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
                                            text = formSuccess.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = SemanticColors.SuccessText,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = submitReferral,
                                enabled = !submitting && candidateName.isNotBlank() && candidatePhone.isNotBlank(),
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("referral_submit_button")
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
                                    Icon(Icons.Default.GroupAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Gửi giới thiệu", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // 3. Progress Summary & Referred List
                    item(key = "referrals_history_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            PublicSectionHeading(title = "Bạn bè đã giới thiệu (${counts.total})")
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VlmbCompactFilterChip(
                                    label = "Tất cả (${counts.total})",
                                    selected = selectedProgressFilter == null,
                                    onClick = { selectedProgressFilter = null },
                                    testTag = "referrals_filter_ALL"
                                )
                                VlmbCompactFilterChip(
                                    label = "Đã gửi (${counts.submitted})",
                                    selected = selectedProgressFilter == WorkerReferralContract.PROGRESS_SUBMITTED,
                                    onClick = { selectedProgressFilter = WorkerReferralContract.PROGRESS_SUBMITTED },
                                    testTag = "referrals_filter_SUBMITTED"
                                )
                                VlmbCompactFilterChip(
                                    label = "Đã liên hệ (${counts.contacting})",
                                    selected = selectedProgressFilter == WorkerReferralContract.PROGRESS_CONTACTING,
                                    onClick = { selectedProgressFilter = WorkerReferralContract.PROGRESS_CONTACTING },
                                    testTag = "referrals_filter_CONTACTING"
                                )
                                VlmbCompactFilterChip(
                                    label = "Đã đi làm (${counts.hired})",
                                    selected = selectedProgressFilter == WorkerReferralContract.PROGRESS_HIRED,
                                    onClick = { selectedProgressFilter = WorkerReferralContract.PROGRESS_HIRED },
                                    testTag = "referrals_filter_HIRED"
                                )
                                VlmbCompactFilterChip(
                                    label = "Chưa phù hợp (${counts.notEligible})",
                                    selected = selectedProgressFilter == WorkerReferralContract.PROGRESS_NOT_ELIGIBLE,
                                    onClick = { selectedProgressFilter = WorkerReferralContract.PROGRESS_NOT_ELIGIBLE },
                                    testTag = "referrals_filter_NOT_ELIGIBLE"
                                )
                            }
                        }
                    }

                    if (displayedItems.isEmpty()) {
                        item(key = "referrals_empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .vlmbMutedTile()
                                    .padding(18.dp)
                                    .testTag("worker_referrals_empty"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (selectedProgressFilter == null) {
                                        "Bạn chưa giới thiệu ai. Hãy gửi mã hoặc điền tên, SĐT bạn bè ở trên."
                                    } else {
                                        "Chưa có ai ở mục \"${WorkerReferralContract.progressLabelVi(selectedProgressFilter)}\"."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.TextSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else {
                        items(displayedItems, key = { it.referralId }) { item ->
                            WorkerReferralItemCard(item = item)
                        }
                    }

                    if (!loadMoreError.isNullOrBlank()) {
                        item(key = "referrals_load_more_error") {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.ErrorBg,
                                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("worker_referrals_load_more_error")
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
                        item(key = "referrals_load_more") {
                            OutlinedButton(
                                onClick = {
                                    if (loadingMore) return@OutlinedButton
                                    val requestedNonce = refreshNonce
                                    val requestedOffset = items.size
                                    loadingMore = true
                                    loadMoreError = null
                                    scope.launch {
                                        try {
                                            val next = workerService.fetchReferrals(
                                                limit = REFERRALS_PAGE_SIZE,
                                                offset = requestedOffset
                                            )
                                            if (refreshNonce != requestedNonce) return@launch
                                            val seen = items.mapTo(HashSet()) { it.referralId }
                                            items = items + next.items.filter { it.referralId !in seen }
                                            total = next.total
                                            counts = next.counts
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: PortalApiException) {
                                            if (e.isSessionExpired) {
                                                onSessionExpired()
                                                return@launch
                                            }
                                            if (refreshNonce == requestedNonce) {
                                                loadMoreError = e.message
                                            }
                                        } catch (_: Exception) {
                                            if (refreshNonce == requestedNonce) {
                                                loadMoreError = "Không thể tải thêm danh sách giới thiệu."
                                            }
                                        } finally {
                                            if (refreshNonce == requestedNonce) {
                                                loadingMore = false
                                            }
                                        }
                                    }
                                },
                                enabled = !loadingMore,
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("worker_referrals_load_more")
                            ) {
                                Text(if (loadingMore) "Đang tải thêm…" else "Tải thêm danh sách giới thiệu")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkerReferralItemCard(item: WorkerReferralItem) {
    val (progBg, progFg, progBorder) = referralProgressColors(item.progressStatus)
    val isLinkSource = item.sourceMode.equals(WorkerReferralContract.SOURCE_REFERRAL_LINK, ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp)
            .testTag("referral_item_${item.referralId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.candidateName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = SemanticColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            VlmbStatusBadge(
                text = WorkerReferralContract.progressLabelVi(item.progressStatus),
                containerColor = progBg,
                contentColor = progFg,
                borderColor = progBorder
            )
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            VlmbStatusBadge(
                text = item.candidatePhoneMasked,
                icon = Icons.Default.Phone,
                containerColor = SemanticColors.SurfaceSubtle,
                contentColor = SemanticColors.TextPrimary,
                borderColor = SemanticColors.SurfaceBorder
            )
            VlmbStatusBadge(
                text = WorkerReferralContract.sourceModeLabelVi(item.sourceMode),
                icon = if (isLinkSource) Icons.Default.Link else Icons.Default.GroupAdd,
                containerColor = if (isLinkSource) SemanticColors.InfoBg else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                contentColor = if (isLinkSource) SemanticColors.InfoText else MaterialTheme.colorScheme.onPrimaryContainer,
                borderColor = if (isLinkSource) SemanticColors.InfoBorder else null
            )
        }

        val jobLine = listOfNotNull(
            item.jobTitle?.takeIf { it.isNotBlank() },
            item.projectName?.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" · ")
        if (jobLine.isNotBlank()) {
            Text(
                text = jobLine,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = SemanticColors.TextSecondary
            )
        }

        item.note?.takeIf { it.isNotBlank() }?.let { note ->
            Text(
                text = "Ghi chú: $note",
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Text(
            text = "Giới thiệu lúc: ${VlmbAttendanceDateUtils.formatTimestampVi(item.createdAt)}",
            style = MaterialTheme.typography.labelSmall.tabularNums(),
            color = SemanticColors.TextMuted
        )
    }
}

private fun referralProgressColors(progressStatus: String): Triple<Color, Color, Color> =
    when (progressStatus.trim().uppercase(Locale.ROOT)) {
        WorkerReferralContract.PROGRESS_SUBMITTED ->
            Triple(SemanticColors.InfoBg, SemanticColors.InfoText, SemanticColors.InfoBorder)
        WorkerReferralContract.PROGRESS_CONTACTING ->
            Triple(SemanticColors.WarningBg, SemanticColors.WarningText, SemanticColors.WarningBorder)
        WorkerReferralContract.PROGRESS_HIRED ->
            Triple(SemanticColors.SuccessBg, SemanticColors.SuccessText, SemanticColors.SuccessBorder)
        WorkerReferralContract.PROGRESS_NOT_ELIGIBLE ->
            Triple(SemanticColors.ErrorBg, SemanticColors.ErrorText, SemanticColors.ErrorBorder)
        else ->
            Triple(SemanticColors.SurfaceSubtle, SemanticColors.TextSecondary, SemanticColors.SurfaceBorder)
    }

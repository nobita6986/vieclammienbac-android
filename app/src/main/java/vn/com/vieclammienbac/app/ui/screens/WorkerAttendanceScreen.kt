package vn.com.vieclammienbac.app.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.data.AttendanceEligibleEpisode
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.WorkerAttendanceContext
import vn.com.vieclammienbac.app.data.WorkerAttendanceHistoryItem
import vn.com.vieclammienbac.app.data.WorkerAttendancePunchRequest
import vn.com.vieclammienbac.app.data.WorkerAttendancePunchResult
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.ui.components.AttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.AttendancePhotoPreparer
import vn.com.vieclammienbac.app.ui.components.DefaultAttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.DefaultAttendancePhotoPreparer
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.components.vlmbPressableScale
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

internal object VlmbAttendanceDateUtils {
    private val ISO_DATE_REGEX = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private val UTC_TZ: TimeZone = TimeZone.getTimeZone("UTC")
    private val VN_TZ: TimeZone = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")

    fun isValidIsoDate(raw: String?): Boolean {
        val trimmed = raw?.trim().orEmpty()
        if (!ISO_DATE_REGEX.matches(trimmed)) return false
        return parseUtcNoonCalendar(trimmed) != null
    }

    fun todayIsoVietnam(nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(VN_TZ, Locale.US).apply { timeInMillis = nowEpochMs }
        return formatCalendarIso(cal)
    }

    fun formatTimeHmsVietnam(nowEpochMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(VN_TZ, Locale.US).apply { timeInMillis = nowEpochMs }
        return String.format(
            Locale.US,
            "%02d:%02d:%02d",
            cal.get(Calendar.HOUR_OF_DAY),
            cal.get(Calendar.MINUTE),
            cal.get(Calendar.SECOND)
        )
    }

    fun formatTimestampVi(isoUtc: String?): String {
        val raw = isoUtc?.trim().orEmpty()
        if (raw.isEmpty()) return "—"
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX"
        )
        for (pattern in patterns) {
            val parsed: Date? = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { timeZone = UTC_TZ }.parse(raw)
            }.getOrNull()
            if (parsed != null) {
                return SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.US).apply { timeZone = VN_TZ }
                    .format(parsed)
            }
        }
        return raw
    }

    private fun parseUtcNoonCalendar(isoDate: String): Calendar? {
        val trimmed = isoDate.trim()
        if (!ISO_DATE_REGEX.matches(trimmed)) return null
        val parts = trimmed.split('-')
        val year = parts.getOrNull(0)?.toIntOrNull() ?: return null
        val month = parts.getOrNull(1)?.toIntOrNull() ?: return null
        val day = parts.getOrNull(2)?.toIntOrNull() ?: return null
        if (month !in 1..12 || day !in 1..31) return null
        val cal = Calendar.getInstance(UTC_TZ, Locale.US).apply {
            isLenient = false
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
        return runCatching {
            cal.timeInMillis
            cal
        }.getOrNull()
    }

    private fun formatCalendarIso(cal: Calendar): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )

    fun mondayOfWeek(isoDate: String?, fallbackIso: String): String {
        val cal = (isoDate?.let { parseUtcNoonCalendar(it) }
            ?: parseUtcNoonCalendar(fallbackIso)
            ?: parseUtcNoonCalendar(todayIsoVietnam()))!!
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val offsetFromMonday = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        cal.add(Calendar.DAY_OF_MONTH, -offsetFromMonday)
        return formatCalendarIso(cal)
    }

    fun addDays(isoDate: String, deltaDays: Int): String {
        val cal = parseUtcNoonCalendar(isoDate) ?: return isoDate
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return formatCalendarIso(cal)
    }

    fun dayOfMonth(isoDate: String): Int =
        parseUtcNoonCalendar(isoDate)?.get(Calendar.DAY_OF_MONTH) ?: 1

    fun weekdayShortLabelVi(isoDate: String): String {
        val cal = parseUtcNoonCalendar(isoDate) ?: return "T2"
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "T2"
            Calendar.TUESDAY -> "T3"
            Calendar.WEDNESDAY -> "T4"
            Calendar.THURSDAY -> "T5"
            Calendar.FRIDAY -> "T6"
            Calendar.SATURDAY -> "T7"
            Calendar.SUNDAY -> "CN"
            else -> "T2"
        }
    }

    fun formatIsoDateVi(isoDate: String): String {
        val parts = isoDate.trim().split('-')
        val year = parts.getOrNull(0) ?: return isoDate
        val month = parts.getOrNull(1) ?: return isoDate
        val day = parts.getOrNull(2) ?: return isoDate
        return "$day/$month/$year"
    }

    fun formatVietnameseWeekdayAndDate(isoDate: String): String {
        val cal = parseUtcNoonCalendar(isoDate)
        val dowLabel = when (cal?.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "Thứ Hai"
            Calendar.TUESDAY -> "Thứ Ba"
            Calendar.WEDNESDAY -> "Thứ Tư"
            Calendar.THURSDAY -> "Thứ Năm"
            Calendar.FRIDAY -> "Thứ Sáu"
            Calendar.SATURDAY -> "Thứ Bảy"
            Calendar.SUNDAY -> "Chủ Nhật"
            else -> ""
        }
        val dateVi = formatIsoDateVi(isoDate)
        return if (dowLabel.isNotBlank()) "$dowLabel, $dateVi" else dateVi
    }
}

@Composable
fun WorkerAttendanceScreen(
    workerService: WorkerPortalService?,
    onSessionExpired: () -> Unit = {},
    onBrowseJobs: (() -> Unit)? = null,
    locationProvider: AttendanceLocationProvider = DefaultAttendanceLocationProvider,
    photoPreparer: AttendancePhotoPreparer = DefaultAttendancePhotoPreparer,
    bypassRuntimePermissionsInTest: Boolean = false,
    directPhotoBytesForTest: ByteArray? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }

    var nowEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(isRobolectric) {
        if (!isRobolectric) {
            while (true) {
                delay(1000L)
                nowEpochMs = System.currentTimeMillis()
            }
        }
    }
    val todayIso = remember(nowEpochMs) { VlmbAttendanceDateUtils.todayIsoVietnam(nowEpochMs) }
    val liveClockText = remember(nowEpochMs) { VlmbAttendanceDateUtils.formatTimeHmsVietnam(nowEpochMs) }

    var attContext by remember { mutableStateOf<WorkerAttendanceContext?>(null) }
    var selectedEntryId by rememberSaveable { mutableStateOf<String?>(null) }
    var historyItems by remember { mutableStateOf<List<WorkerAttendanceHistoryItem>>(emptyList()) }
    var historyPage by remember { mutableIntStateOf(1) }
    var historyHasMore by remember { mutableStateOf(false) }

    var loadingContext by remember { mutableStateOf(true) }
    var loadingMoreHistory by remember { mutableStateOf(false) }
    var contextError by remember { mutableStateOf<String?>(null) }
    var contextForbidden by remember { mutableStateOf(false) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    var punching by remember { mutableStateOf(false) }
    var punchResult by remember { mutableStateOf<WorkerAttendancePunchResult?>(null) }
    var punchError by remember { mutableStateOf<String?>(null) }
    var pendingRetryPunch by remember { mutableStateOf<WorkerAttendancePunchRequest?>(null) }

    var pendingPhotoFile by remember { mutableStateOf<File?>(null) }
    var pendingPunchTypeForCapture by remember { mutableStateOf("CHECK_IN") }
    var pendingEntryIdForCapture by remember { mutableStateOf<String?>(null) }
    var pendingPairedCheckinIdForCapture by remember { mutableStateOf<String?>(null) }

    var previewPhotoEventId by remember { mutableStateOf<String?>(null) }
    var previewPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewPhotoLoading by remember { mutableStateOf(false) }
    var previewPhotoError by remember { mutableStateOf<String?>(null) }
    var previewPhotoExpired by remember { mutableStateOf(false) }

    LaunchedEffect(workerService, refreshNonce) {
        if (workerService == null) {
            loadingContext = false
            return@LaunchedEffect
        }
        loadingContext = true
        contextError = null
        contextForbidden = false
        try {
            val (ctx, hist) = coroutineScope {
                val ctxDeferred = async { workerService.fetchAttendanceContext() }
                val histDeferred = async { workerService.fetchAttendanceHistory(1) }
                ctxDeferred.await() to histDeferred.await()
            }
            attContext = ctx
            historyItems = hist.items
            historyHasMore = hist.hasMore
            historyPage = 1
            if (selectedEntryId == null || ctx.eligibleEpisodes.none { it.entryId == selectedEntryId }) {
                selectedEntryId = ctx.openShift?.entryId ?: ctx.eligibleEpisodes.firstOrNull()?.entryId
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            contextForbidden = e.isForbidden
            contextError = e.message
        } catch (_: Exception) {
            contextError = "Không thể tải dữ liệu chấm công. Vui lòng thử lại."
        } finally {
            loadingContext = false
        }
    }

    val executePunchWithLocationAndPhoto: (String, String?, String?, ByteArray?) -> Unit =
        execPunch@{ punchType, entryId, pairedCheckinId, photoBytes ->
            val service = workerService ?: return@execPunch
            punching = true
            punchError = null
            punchResult = null
            scope.launch {
                try {
                    val gpsResult = locationProvider.captureFreshFix(context)
                    val gps = gpsResult.getOrElse { err ->
                        punchError = err.message ?: "Không lấy được vị trí GPS."
                        return@launch
                    }
                    val req = WorkerAttendancePunchRequest(
                        clientRequestId = UUID.randomUUID().toString(),
                        punchType = punchType,
                        latitude = gps.latitude,
                        longitude = gps.longitude,
                        accuracyMeters = gps.accuracyMeters,
                        gpsCapturedAtUtc = gps.capturedAtIsoUtc,
                        entryId = entryId,
                        pairedCheckinId = pairedCheckinId,
                        photoJpegBytes = photoBytes
                    )
                    pendingRetryPunch = req
                    val res = service.recordAttendancePunch(req)
                    punchResult = res
                    pendingRetryPunch = null
                    refreshNonce++
                } catch (e: CancellationException) {
                    throw e
                } catch (e: PortalApiException) {
                    if (e.isSessionExpired) {
                        onSessionExpired()
                        return@launch
                    }
                    punchError = e.message
                } catch (_: Exception) {
                    punchError = "Mất kết nối khi gửi chấm công. Bấm Thử gửi lại để giữ nguyên lượt chấm công."
                } finally {
                    punching = false
                }
            }
        }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captureOk ->
        val file = pendingPhotoFile
        pendingPhotoFile = null
        if (!captureOk || file == null) {
            punchError = "Đã hủy chụp ảnh chấm công."
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val prepared = photoPreparer.readAndCompressJpeg(file)
            prepared.onSuccess { bytes ->
                executePunchWithLocationAndPhoto(
                    pendingPunchTypeForCapture,
                    pendingEntryIdForCapture,
                    pendingPairedCheckinIdForCapture,
                    bytes
                )
            }.onFailure { err ->
                punchError = err.message ?: "Không đọc được ảnh chấm công."
            }
        }
    }

    val proceedAfterPermissions: (String, String?, String?, Boolean) -> Unit =
        proceed@{ punchType, entryId, pairedId, photoRequired ->
            pendingPunchTypeForCapture = punchType
            pendingEntryIdForCapture = entryId
            pendingPairedCheckinIdForCapture = pairedId
            if (!photoRequired) {
                executePunchWithLocationAndPhoto(punchType, entryId, pairedId, null)
            } else if (directPhotoBytesForTest != null) {
                executePunchWithLocationAndPhoto(punchType, entryId, pairedId, directPhotoBytesForTest)
            } else {
                val (file, uri) = photoPreparer.createTempCaptureFile(context)
                pendingPhotoFile = file
                takePictureLauncher.launch(uri)
            }
        }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val ctx = attContext
        val photoRequired = ctx?.photoRequired ?: true
        val fineOk = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseOk = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val camOk = !photoRequired || grants[Manifest.permission.CAMERA] == true
        if (!fineOk && !coarseOk) {
            punchError = "Cần cấp quyền Vị trí để xác thực bán kính 200 m tại dự án."
            return@rememberLauncherForActivityResult
        }
        if (!camOk) {
            punchError = "Cần cấp quyền Camera để chụp ảnh chấm công."
            return@rememberLauncherForActivityResult
        }
        proceedAfterPermissions(
            pendingPunchTypeForCapture,
            pendingEntryIdForCapture,
            pendingPairedCheckinIdForCapture,
            photoRequired
        )
    }

    val beginPunchFlow: (String, String?, String?) -> Unit = { punchType, entryId, pairedId ->
        VlmbHaptics.tick(haptic)
        val photoRequired = attContext?.photoRequired ?: true
        pendingPunchTypeForCapture = punchType
        pendingEntryIdForCapture = entryId
        pendingPairedCheckinIdForCapture = pairedId
        pendingRetryPunch = null
        punchError = null
        punchResult = null

        val hasLocation = bypassRuntimePermissionsInTest ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCamera = bypassRuntimePermissionsInTest || !photoRequired ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

        if (hasLocation && hasCamera) {
            proceedAfterPermissions(punchType, entryId, pairedId, photoRequired)
        } else {
            val needed = buildList {
                if (!hasLocation) {
                    add(Manifest.permission.ACCESS_FINE_LOCATION)
                    add(Manifest.permission.ACCESS_COARSE_LOCATION)
                }
                if (photoRequired && !hasCamera) add(Manifest.permission.CAMERA)
            }.toTypedArray()
            permissionLauncher.launch(needed)
        }
    }

    val checkInButtonInteraction = remember { MutableInteractionSource() }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .testTag("vlmb_attendance_screen"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vlmbCardSurface(cornerRadius = VlmbDesignTokens.RadiusHero)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Chấm công NLĐ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    VlmbStatusBadge(
                        text = VlmbAttendanceDateUtils.formatVietnameseWeekdayAndDate(todayIso),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.primary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusCard)
                        .padding(vertical = 12.dp, horizontal = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = liveClockText,
                        fontSize = 34.sp,
                        lineHeight = 38.sp,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.displaySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("attendance_live_digital_clock")
                    )
                    Text(
                        text = "Giờ Việt Nam (GMT+7)",
                        style = MaterialTheme.typography.labelSmall,
                        color = SemanticColors.TextSecondary
                    )
                }

                if (loadingContext) {
                    Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        if (!isRobolectric) {
                            CircularProgressIndicator()
                        } else {
                            Text(
                                text = "Đang tải dữ liệu chấm công...",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                        }
                    }
                } else if (!contextError.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = SemanticColors.ErrorBg,
                        border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (contextForbidden) "attendance_forbidden_banner" else "attendance_error_banner")
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(contextError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SemanticColors.ErrorText)
                            if (!contextForbidden) {
                                OutlinedButton(onClick = { refreshNonce++ }) {
                                    Text("Thử lại")
                                }
                            }
                        }
                    }
                } else {
                    val ctx = attContext
                    if (ctx != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .vlmbMutedTile()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Bán kính ${ctx.gpsPolicy.maxRadiusMeters} m · Sai số GPS <= ${ctx.gpsPolicy.maxAccuracyMeters} m" +
                                    if (ctx.photoRequired) " · Yêu cầu chụp ảnh" else " · Không bắt buộc ảnh",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                color = SemanticColors.TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (ctx.eligibleEpisodes.size > 1 && ctx.openShift == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Chọn dự án chấm công:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                ctx.eligibleEpisodes.forEach { ep ->
                                    EpisodeChoiceRow(
                                        episode = ep,
                                        selected = ep.entryId == selectedEntryId,
                                        onClick = { selectedEntryId = ep.entryId }
                                    )
                                }
                            }
                        } else if (ctx.eligibleEpisodes.size == 1) {
                            val only = ctx.eligibleEpisodes.first()
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.InfoBg.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, SemanticColors.InfoBorder),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_active_project_card")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Dự án: ${only.projectDisplayName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SemanticColors.InfoText)
                                    only.location.address?.let {
                                        Text(it, style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
                                    }
                                }
                            }
                        } else if (ctx.eligibleEpisodes.isEmpty() && ctx.openShift == null) {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.WarningBg,
                                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_no_eligible_episodes")
                            ) {
                                Text(
                                    text = "Hiện chưa có dự án nào đủ điều kiện chấm công (hoặc dự án chưa xác nhận tọa độ).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.WarningText,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        val openShift = ctx.openShift
                        if (openShift != null) {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.SuccessBg,
                                border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_open_shift_banner")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text("Đang có ca mở (${openShift.projectId})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = SemanticColors.SuccessText)
                                    Text("Đã vào lúc: ${VlmbAttendanceDateUtils.formatTimestampVi(openShift.recordedAt)}", style = MaterialTheme.typography.bodySmall.tabularNums(), color = SemanticColors.SuccessText)
                                }
                            }
                        }

                        ctx.staleOpenShift?.let { stale ->
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.WarningBg,
                                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = SemanticColors.WarningText, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Ca ngày ${stale.shiftBusinessDate} chưa có lượt Ra (${stale.status}).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.WarningText
                                    )
                                }
                            }
                        }

                        val canPunchOut = openShift != null && openShift.checkoutAllowed
                        val canPunchIn = openShift == null && selectedEntryId != null && ctx.eligibleEpisodes.isNotEmpty()
                        val punchType = if (canPunchOut) "CHECK_OUT" else "CHECK_IN"

                        Button(
                            onClick = {
                                if (openShift != null && openShift.checkoutAllowed) {
                                    beginPunchFlow("CHECK_OUT", openShift.entryId, openShift.eventId)
                                } else if (canPunchIn) {
                                    beginPunchFlow("CHECK_IN", selectedEntryId, null)
                                }
                            },
                            enabled = !punching && (canPunchOut || canPunchIn),
                            interactionSource = checkInButtonInteraction,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .vlmbPressableScale(interactionSource = checkInButtonInteraction, enabled = canPunchOut || canPunchIn)
                                .testTag("attendance_punch_button")
                        ) {
                            if (punching) {
                                CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Đang gửi chấm công…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (punchType == "CHECK_OUT") "Chấm công Ra (CHECK_OUT)" else "Chấm công Vào (CHECK_IN)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!punchError.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.ErrorBg,
                                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_punch_error_box")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(punchError.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SemanticColors.ErrorText)
                                    val pendingReq = pendingRetryPunch
                                    if (pendingReq != null) {
                                        OutlinedButton(
                                            onClick = {
                                                val svc = workerService ?: return@OutlinedButton
                                                punching = true
                                                punchError = null
                                                scope.launch {
                                                    try {
                                                        punchResult = svc.recordAttendancePunch(pendingReq)
                                                        pendingRetryPunch = null
                                                        refreshNonce++
                                                    } catch (e: CancellationException) {
                                                        throw e
                                                    } catch (e: PortalApiException) {
                                                        if (e.isSessionExpired) {
                                                            onSessionExpired()
                                                            return@launch
                                                        }
                                                        punchError = e.message
                                                    } catch (_: Exception) {
                                                        punchError = "Vẫn mất kết nối. Bấm Thử gửi lại để giữ nguyên mã lượt."
                                                    } finally {
                                                        punching = false
                                                    }
                                                }
                                            },
                                            enabled = !punching,
                                            modifier = Modifier.testTag("attendance_retry_same_request_button")
                                        ) {
                                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Thử gửi lại (cùng lượt)")
                                        }
                                    }
                                }
                            }
                        }

                        punchResult?.let { ok ->
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.SuccessBg,
                                border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_punch_success_box")
                            ) {
                                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SemanticColors.SuccessText)
                                    Column {
                                        Text(
                                            text = if (ok.punchType == "CHECK_OUT") "Đã ghi nhận chấm công Ra" else "Đã ghi nhận chấm công Vào",
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.SuccessText
                                        )
                                        Text(
                                            text = "Thời gian: ${VlmbAttendanceDateUtils.formatTimestampVi(ok.recordedAt)}" +
                                                if (ok.replayed) " (Đã đồng bộ trước đó)" else "",
                                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                                            color = SemanticColors.SuccessText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PublicSectionHeading(title = "Lịch sử chấm công")
                if (onBrowseJobs != null) {
                    TextButton(onClick = onBrowseJobs) {
                        Text("Việc đang tuyển")
                    }
                }
            }
        }

        if (!loadingContext && historyItems.isEmpty() && contextError.isNullOrBlank()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .vlmbCardSurface()
                        .padding(16.dp)
                        .testTag("attendance_history_empty"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Chưa có lượt chấm công nào được ghi nhận.", style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary)
                }
            }
        }

        items(historyItems, key = { it.eventId }) { shift ->
            AttendanceShiftHistoryCard(
                shift = shift,
                onViewPhoto = { targetEventId ->
                    val svc = workerService ?: return@AttendanceShiftHistoryCard
                    previewPhotoEventId = targetEventId
                    previewPhotoBytes = null
                    previewPhotoError = null
                    previewPhotoExpired = false
                    previewPhotoLoading = true
                    scope.launch {
                        try {
                            previewPhotoBytes = svc.fetchAttendancePhoto(targetEventId)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: PortalApiException) {
                            if (e.isSessionExpired) {
                                previewPhotoEventId = null
                                onSessionExpired()
                                return@launch
                            }
                            if (e.isExpiredPhoto) {
                                previewPhotoExpired = true
                                previewPhotoError = WorkerPortalService.EXPIRED_PHOTO_NOTICE
                            } else {
                                previewPhotoError = e.message
                            }
                        } catch (_: Exception) {
                            previewPhotoError = "Không tải được ảnh chấm công."
                        } finally {
                            previewPhotoLoading = false
                        }
                    }
                }
            )
        }

        if (historyHasMore) {
            item {
                OutlinedButton(
                    onClick = {
                        val svc = workerService ?: return@OutlinedButton
                        if (loadingMoreHistory) return@OutlinedButton
                        loadingMoreHistory = true
                        scope.launch {
                            try {
                                val next = svc.fetchAttendanceHistory(historyPage + 1)
                                historyItems = (historyItems + next.items).distinctBy { it.eventId }
                                historyHasMore = next.hasMore
                                historyPage++
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: PortalApiException) {
                                if (e.isSessionExpired) onSessionExpired()
                            } finally {
                                loadingMoreHistory = false
                            }
                        }
                    },
                    enabled = !loadingMoreHistory,
                    modifier = Modifier.fillMaxWidth().testTag("attendance_history_load_more")
                ) {
                    Text(if (loadingMoreHistory) "Đang tải thêm…" else "Tải thêm lịch sử")
                }
            }
        }
    }

    previewPhotoEventId?.let {
        VlmbSafeDialogShell(
            title = "Ảnh xác thực chấm công",
            onDismiss = { previewPhotoEventId = null },
            dialogTestTag = "attendance_photo_dialog",
            footer = {
                OutlinedButton(
                    onClick = { previewPhotoEventId = null },
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("Đóng")
                }
            }
        ) {
            when {
                previewPhotoLoading -> CircularProgressIndicator()
                previewPhotoExpired || !previewPhotoError.isNullOrBlank() -> {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = if (previewPhotoExpired) SemanticColors.WarningBg else SemanticColors.ErrorBg,
                        border = BorderStroke(
                            1.dp,
                            if (previewPhotoExpired) SemanticColors.WarningBorder else SemanticColors.ErrorBorder
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("attendance_photo_dialog_message")
                    ) {
                        Text(
                            text = previewPhotoError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (previewPhotoExpired) SemanticColors.WarningText else SemanticColors.ErrorText,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                previewPhotoBytes != null -> {
                    val bmp = remember(previewPhotoBytes) {
                        previewPhotoBytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "Ảnh chấm công",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)
                        )
                    } else {
                        Text("Không hiển thị được ảnh.", color = SemanticColors.ErrorText)
                    }
                }
            }
        }
    }
}

@Composable
private fun EpisodeChoiceRow(
    episode: AttendanceEligibleEpisode,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else SemanticColors.SurfaceSubtle)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else SemanticColors.SurfaceBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("attendance_episode_choice_${episode.entryId}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(episode.projectDisplayName, fontWeight = FontWeight.Bold, color = SemanticColors.TextPrimary)
            episode.location.address?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = SemanticColors.TextSecondary) }
        }
        if (selected) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun AttendanceShiftHistoryCard(
    shift: WorkerAttendanceHistoryItem,
    onViewPhoto: (String) -> Unit
) {
    val (statusLabel, statusBg, statusFg) = when (shift.status) {
        "COMPLETED" -> Triple("Đủ lượt", SemanticColors.SuccessBg, SemanticColors.SuccessText)
        "OPEN" -> Triple("Đang trong ca", SemanticColors.InfoBg, SemanticColors.InfoText)
        else -> Triple("Thiếu lượt Ra", SemanticColors.WarningBg, SemanticColors.WarningText)
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp)
            .testTag("attendance_shift_${shift.eventId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = shift.project,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            VlmbStatusBadge(text = statusLabel, containerColor = statusBg, contentColor = statusFg)
        }
        Text(
            text = "Giờ vào: ${VlmbAttendanceDateUtils.formatTimestampVi(shift.recordedAt)}",
            style = MaterialTheme.typography.bodySmall.tabularNums(),
            color = SemanticColors.TextPrimary
        )
        shift.checkoutAt?.let { outTime ->
            Text(
                text = "Giờ ra: ${VlmbAttendanceDateUtils.formatTimestampVi(outTime)}",
                style = MaterialTheme.typography.bodySmall.tabularNums(),
                color = SemanticColors.TextPrimary
            )
        }

        val hasExpired = shift.checkinPhotoState == "EXPIRED" || shift.checkoutPhotoState == "EXPIRED"
        if (hasExpired) {
            Text(
                text = WorkerPortalService.EXPIRED_PHOTO_NOTICE,
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextMuted,
                modifier = Modifier.testTag("attendance_photo_expired_notice_${shift.eventId}")
            )
        }

        val showCheckinPhoto = shift.checkinPhotoState == "AVAILABLE"
        val showCheckoutPhoto = shift.checkoutPhotoState == "AVAILABLE" && shift.checkoutEventId != null
        if (showCheckinPhoto || showCheckoutPhoto) {
            HorizontalDivider(color = SemanticColors.SurfaceBorder.copy(alpha = 0.6f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showCheckinPhoto) {
                    OutlinedButton(
                        onClick = { onViewPhoto(shift.eventId) },
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier.testTag("attendance_photo_in_${shift.eventId}")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Xem ảnh vào", maxLines = 1)
                    }
                }
                if (showCheckoutPhoto) {
                    OutlinedButton(
                        onClick = { onViewPhoto(shift.checkoutEventId!!) },
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier.testTag("attendance_photo_out_${shift.eventId}")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Xem ảnh ra", maxLines = 1)
                    }
                }
            }
        }
    }
}

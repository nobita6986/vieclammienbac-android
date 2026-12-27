package vn.com.vieclammienbac.app.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.data.AttendanceEligibleEpisode
import vn.com.vieclammienbac.app.data.AttendanceIneligibleEpisode
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.WorkerAttendanceContext
import vn.com.vieclammienbac.app.data.WorkerAttendanceHistoryItem
import vn.com.vieclammienbac.app.data.WorkerAttendancePunchRequest
import vn.com.vieclammienbac.app.data.WorkerAttendancePunchResult
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.ui.components.AttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.AttendancePhotoPreparer
import vn.com.vieclammienbac.app.ui.components.CapturedGpsFix
import vn.com.vieclammienbac.app.ui.components.DefaultAttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.DefaultAttendancePhotoPreparer
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.VlmbZoomableImageLightboxDialog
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
import kotlin.math.ceil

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

    private val FRACTIONAL_SECONDS_REGEX = Regex("\\.(\\d+)(?=Z|[+-]|$)")

    private fun parseUtcTimestamp(isoUtc: String?): Date? {
        val raw = isoUtc?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val normalized = raw.replace(FRACTIONAL_SECONDS_REGEX) { match ->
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
            val parsed: Date? = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    if (pattern.endsWith("'Z'")) {
                        timeZone = UTC_TZ
                    }
                }.parse(normalized)
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    fun formatTimestampVi(isoUtc: String?): String {
        val parsed = parseUtcTimestamp(isoUtc) ?: return isoUtc?.trim().orEmpty().ifEmpty { "—" }
        return SimpleDateFormat("HH:mm dd/MM/yyyy", Locale.US).apply { timeZone = VN_TZ }.format(parsed)
    }

    fun isoDateVietnamFromTimestamp(isoUtc: String?): String? {
        val parsed = parseUtcTimestamp(isoUtc) ?: return null
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = VN_TZ }.format(parsed)
    }

    fun formatShiftTimeDisplay(isoUtc: String?, shiftDateIso: String?): String {
        val parsed = parseUtcTimestamp(isoUtc) ?: return "--:--"
        val hm = SimpleDateFormat("HH:mm", Locale.US).apply { timeZone = VN_TZ }.format(parsed)
        val itemDate = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = VN_TZ }.format(parsed)
        return if (shiftDateIso.isNullOrBlank() || itemDate == shiftDateIso) {
            hm
        } else {
            val dm = SimpleDateFormat("dd/MM", Locale.US).apply { timeZone = VN_TZ }.format(parsed)
            "$hm $dm"
        }
    }

    fun formatMonthYearVi(isoDate: String): String {
        val cal = parseUtcNoonCalendar(isoDate) ?: return isoDate
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        return String.format(Locale.US, "Tháng %02d, %d", month, year)
    }

    fun yearMonthFromIso(isoDate: String): String {
        val trimmed = isoDate.trim()
        return if (isValidIsoDate(trimmed)) trimmed.substring(0, 7) else todayIsoVietnam().substring(0, 7)
    }

    fun monthStartIso(ym: String): String = "${ym.trim()}-01"

    fun shiftYearMonth(ym: String, deltaMonths: Int): String {
        val cal = parseUtcNoonCalendar(monthStartIso(ym)) ?: return ym
        cal.add(Calendar.MONTH, deltaMonths)
        return String.format(
            Locale.US,
            "%04d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1
        )
    }

    fun formatMonthYearFromYmVi(ym: String): String = formatMonthYearVi(monthStartIso(ym))

    /** Builds Monday-first calendar cells ("YYYY-MM-DD" or null padding) so row chunking by 7 is exact. */
    fun buildMonthCalendarCells(ym: String): List<String?> {
        val cleanYm = ym.trim()
        val cal = parseUtcNoonCalendar(monthStartIso(cleanYm)) ?: return emptyList()
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val leadingEmpty = if (dow == Calendar.SUNDAY) 6 else dow - Calendar.MONDAY
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = ArrayList<String?>(42)
        repeat(leadingEmpty) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cells.add(String.format(Locale.US, "%s-%02d", cleanYm, day))
        }
        while (cells.size % 7 != 0) {
            cells.add(null)
        }
        return cells
    }

    fun resolveSlidingWindowEnd(
        selectedIso: String?,
        currentWindowEnd: String?,
        todayIso: String
    ): String {
        val safeToday = if (isValidIsoDate(todayIso)) todayIso.trim() else todayIsoVietnam()
        val windowEnd = currentWindowEnd?.takeIf { isValidIsoDate(it) && it <= safeToday } ?: safeToday
        val sel = selectedIso?.takeIf { isValidIsoDate(it) } ?: return windowEnd
        val clampedSel = if (sel > safeToday) safeToday else sel
        val windowStart = addDays(windowEnd, -6)
        if (clampedSel in windowStart..windowEnd) return windowEnd
        val shifted = addDays(clampedSel, 3)
        return if (shifted > safeToday) safeToday else shifted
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
    val lifecycleOwner = LocalLifecycleOwner.current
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
    var selectedHistoryDateIso by rememberSaveable { mutableStateOf<String?>(null) }
    var showMonthCalendar by rememberSaveable { mutableStateOf(false) }
    var selectedMonthYm by rememberSaveable { mutableStateOf(VlmbAttendanceDateUtils.yearMonthFromIso(todayIso)) }
    var loadingMonthHistory by remember { mutableStateOf(false) }

    var loadingContext by remember { mutableStateOf(true) }
    var loadingHistory by remember { mutableStateOf(false) }
    var loadingMoreHistory by remember { mutableStateOf(false) }
    var contextError by remember { mutableStateOf<String?>(null) }
    var contextForbidden by remember { mutableStateOf(false) }
    var historyError by remember { mutableStateOf<String?>(null) }
    var refreshNonce by remember { mutableIntStateOf(0) }
    var historyRefreshNonce by remember { mutableIntStateOf(0) }

    var punching by remember { mutableStateOf(false) }
    var punchStatusLabel by remember { mutableStateOf("Đang gửi chấm công…") }
    var punchResult by remember { mutableStateOf<WorkerAttendancePunchResult?>(null) }
    var punchError by remember { mutableStateOf<String?>(null) }
    var pendingRetryPunch by remember { mutableStateOf<WorkerAttendancePunchRequest?>(null) }
    var pendingCapturedPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var showEnableLocationButton by remember { mutableStateOf(false) }
    var showOpenAppSettingsButton by remember { mutableStateOf(false) }

    var prefetchedGps by remember { mutableStateOf<CapturedGpsFix?>(null) }
    var prefetchedGpsFetchedAtMs by remember { mutableLongStateOf(0L) }
    var prefetchedGpsLoading by remember { mutableStateOf(false) }
    var prefetchedGpsError by remember { mutableStateOf<String?>(null) }
    var prefetchedNeedsLocationSettings by remember { mutableStateOf(false) }
    var prefetchedNeedsAppSettings by remember { mutableStateOf(false) }
    var gpsRefreshNonce by remember { mutableIntStateOf(0) }
    var hasAutoPromptedPermissions by rememberSaveable { mutableStateOf(false) }
    var askedLocationPermission by rememberSaveable { mutableStateOf(false) }
    var askedCameraPermission by rememberSaveable { mutableStateOf(false) }
    var locationPermanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var cameraPermanentlyDenied by rememberSaveable { mutableStateOf(false) }
    var permissionStateRevision by remember { mutableIntStateOf(0) }
    var pausedAtLeastOnce by remember { mutableStateOf(false) }

    var pendingPhotoFilePath by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPunchTypeForCapture by rememberSaveable { mutableStateOf("CHECK_IN") }
    var pendingEntryIdForCapture by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingPairedCheckinIdForCapture by rememberSaveable { mutableStateOf<String?>(null) }

    var previewPhotoEventId by remember { mutableStateOf<String?>(null) }
    var previewPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var previewPhotoLoading by remember { mutableStateOf(false) }
    var previewPhotoError by remember { mutableStateOf<String?>(null) }
    var previewPhotoExpired by remember { mutableStateOf(false) }

    val openLocationSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    val openAppSettings: () -> Unit = {
        runCatching {
            context.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", context.packageName, null)
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun hasAnyLocationPermission(): Boolean = bypassRuntimePermissionsInTest ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun hasFineLocationPermission(): Boolean = bypassRuntimePermissionsInTest ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    fun hasCameraPermission(): Boolean = bypassRuntimePermissionsInTest ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    val currentPhotoRequired = attContext?.photoRequired ?: true
    val currentHasAnyLocation = remember(permissionStateRevision, bypassRuntimePermissionsInTest) {
        hasAnyLocationPermission()
    }
    val currentHasFineLocation = remember(permissionStateRevision, bypassRuntimePermissionsInTest) {
        hasFineLocationPermission()
    }
    val currentHasCamera = remember(permissionStateRevision, bypassRuntimePermissionsInTest) {
        hasCameraPermission()
    }
    val currentIsLocationEnabled = remember(permissionStateRevision, gpsRefreshNonce, attContext) {
        locationProvider.isLocationEnabled(context)
    }

    LaunchedEffect(currentHasFineLocation, currentHasCamera) {
        if (currentHasFineLocation && locationPermanentlyDenied) {
            locationPermanentlyDenied = false
        }
        if (currentHasCamera && cameraPermanentlyDenied) {
            cameraPermanentlyDenied = false
        }
    }

    val permissionCardState = remember(
        attContext,
        currentHasAnyLocation,
        currentHasFineLocation,
        currentHasCamera,
        currentPhotoRequired,
        currentIsLocationEnabled,
        locationPermanentlyDenied,
        cameraPermanentlyDenied
    ) {
        if (attContext == null) {
            null
        } else {
            resolveAttendancePermissionCardState(
                hasAnyLocation = currentHasAnyLocation,
                hasFineLocation = currentHasFineLocation,
                hasCamera = currentHasCamera,
                photoRequired = currentPhotoRequired,
                isLocationEnabled = currentIsLocationEnabled,
                locationPermanentlyDenied = locationPermanentlyDenied,
                cameraPermanentlyDenied = cameraPermanentlyDenied
            )
        }
    }

    LaunchedEffect(workerService, refreshNonce) {
        if (workerService == null) {
            loadingContext = false
            return@LaunchedEffect
        }
        loadingContext = true
        contextError = null
        contextForbidden = false
        try {
            val ctx = workerService.fetchAttendanceContext()
            attContext = ctx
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

    LaunchedEffect(workerService, refreshNonce, historyRefreshNonce) {
        if (workerService == null) {
            loadingHistory = false
            return@LaunchedEffect
        }
        loadingHistory = true
        historyError = null
        try {
            val hist = workerService.fetchAttendanceHistory(1)
            historyItems = hist.items
            historyHasMore = hist.hasMore
            historyPage = 1
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
            historyError = e.message
        } catch (_: Exception) {
            historyError = "Không tải được lịch sử chấm công. Vui lòng thử lại."
        } finally {
            loadingHistory = false
        }
    }

    LaunchedEffect(showMonthCalendar, selectedMonthYm, workerService, refreshNonce, historyRefreshNonce, loadingHistory) {
        val svc = workerService ?: return@LaunchedEffect
        if (!showMonthCalendar || loadingHistory || !historyHasMore) return@LaunchedEffect
        val targetStartIso = VlmbAttendanceDateUtils.monthStartIso(selectedMonthYm)
        var fetched = 0
        loadingMonthHistory = true
        try {
            while (fetched < 6 && historyHasMore) {
                val oldestIso = historyItems.mapNotNull {
                    VlmbAttendanceDateUtils.isoDateVietnamFromTimestamp(it.recordedAt)
                }.minOrNull()
                if (oldestIso != null && oldestIso < targetStartIso) break
                val next = svc.fetchAttendanceHistory(historyPage + 1)
                historyItems = (historyItems + next.items).distinctBy { it.eventId }
                historyHasMore = next.hasMore
                historyPage++
                fetched++
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: PortalApiException) {
            if (e.isSessionExpired) {
                onSessionExpired()
                return@LaunchedEffect
            }
        } catch (_: Exception) {
            // Keep already loaded history items if background month pagination fails transiently
        } finally {
            loadingMonthHistory = false
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    pausedAtLeastOnce = true
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!pausedAtLeastOnce) return@LifecycleEventObserver
                    pausedAtLeastOnce = false
                    permissionStateRevision++
                    val locGrantedNow = hasAnyLocationPermission()
                    val camGrantedNow = hasCameraPermission()
                    val gpsEnabledNow = locationProvider.isLocationEnabled(context)
                    if (locGrantedNow && gpsEnabledNow &&
                        (prefetchedGps == null || prefetchedGpsError != null || prefetchedNeedsLocationSettings || prefetchedNeedsAppSettings)
                    ) {
                        showEnableLocationButton = false
                        if (camGrantedNow) {
                            showOpenAppSettingsButton = false
                        }
                        gpsRefreshNonce++
                    }
                    if (camGrantedNow && punchError?.contains("Camera", ignoreCase = true) == true) {
                        punchError = null
                        showOpenAppSettingsButton = false
                    }
                    if (contextError != null) {
                        refreshNonce++
                    } else if (historyError != null) {
                        historyRefreshNonce++
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(attContext, gpsRefreshNonce) {
        val ctx = attContext ?: return@LaunchedEffect
        prefetchedNeedsLocationSettings = false
        prefetchedNeedsAppSettings = false
        if (!hasAnyLocationPermission()) {
            prefetchedGps = null
            prefetchedGpsError = "Cho phép dùng vị trí chính xác để chấm công."
            prefetchedNeedsAppSettings = askedLocationPermission
            return@LaunchedEffect
        }
        if (!locationProvider.isLocationEnabled(context)) {
            prefetchedGps = null
            prefetchedGpsError = "Bật vị trí trên điện thoại rồi thử lại."
            prefetchedNeedsLocationSettings = true
            return@LaunchedEffect
        }
        prefetchedGpsLoading = true
        prefetchedGpsError = null
        try {
            val res = locationProvider.captureFreshFix(context, ctx.gpsPolicy.maxGpsAgeSeconds, ctx.gpsPolicy.maxAccuracyMeters)
            res.onSuccess { fix ->
                if (fix.accuracyMeters > ctx.gpsPolicy.maxAccuracyMeters) {
                    prefetchedGps = null
                    if (!hasFineLocationPermission()) {
                        prefetchedNeedsAppSettings = true
                        prefetchedGpsError = "Cho phép dùng vị trí chính xác để chấm công."
                    } else {
                        prefetchedGpsError = "Vị trí chưa đủ rõ. Ra chỗ thoáng rồi thử lại."
                    }
                } else {
                    prefetchedGps = fix
                    prefetchedGpsFetchedAtMs = System.currentTimeMillis()
                    prefetchedGpsError = null
                }
            }.onFailure {
                prefetchedGps = null
                val disabled = !locationProvider.isLocationEnabled(context)
                prefetchedNeedsLocationSettings = disabled
                prefetchedGpsError = if (disabled) {
                    "Bật vị trí trên điện thoại rồi thử lại."
                } else {
                    "Chưa lấy được vị trí. Ra chỗ thoáng rồi thử lại."
                }
            }
        } finally {
            prefetchedGpsLoading = false
        }
    }

    val submitPunchRequest: suspend (WorkerPortalService, WorkerAttendancePunchRequest, ByteArray?) -> Unit =
        submit@{ service, req, preservedPhotoBytes ->
            try {
                val res = service.recordAttendancePunch(req)
                punchResult = res
                pendingRetryPunch = null
                pendingCapturedPhotoBytes = null
                showEnableLocationButton = false
                showOpenAppSettingsButton = false
                refreshNonce++
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    pendingRetryPunch = null
                    pendingCapturedPhotoBytes = null
                    onSessionExpired()
                    return@submit
                }
                punchError = e.message
                if (e.isRetryableSamePunch) {
                    pendingRetryPunch = req
                    pendingCapturedPhotoBytes = null
                } else {
                    pendingRetryPunch = null
                    if (e.isConflictReloadNeeded) {
                        pendingCapturedPhotoBytes = null
                        refreshNonce++
                    } else if (e.backendCode in GPS_ERROR_CODES_KEEPING_PHOTO && preservedPhotoBytes != null) {
                        prefetchedGps = null
                        pendingCapturedPhotoBytes = preservedPhotoBytes
                    } else {
                        pendingCapturedPhotoBytes = null
                    }
                }
            } catch (_: Exception) {
                pendingRetryPunch = req
                pendingCapturedPhotoBytes = null
                punchError = "Mất kết nối mạng. Vui lòng kiểm tra Internet và bấm Gửi lại."
            }
        }

    val runPunchWithLocationAndPhoto: suspend (WorkerPortalService, String, String?, String?, ByteArray?, Boolean) -> Unit =
        runPunch@{ service, punchType, entryId, pairedCheckinId, photoBytes, forceFreshGps ->
            punchError = null
            punchResult = null
            pendingRetryPunch = null
            showEnableLocationButton = false
            showOpenAppSettingsButton = false
            val ctx = attContext
            val maxGpsAgeSeconds = ctx?.gpsPolicy?.maxGpsAgeSeconds ?: 60
            val maxAccuracyMeters = ctx?.gpsPolicy?.maxAccuracyMeters ?: 50
            val reusableFix = if (forceFreshGps) {
                null
            } else {
                resolveReusablePrefetchedGps(prefetchedGps, prefetchedGpsFetchedAtMs, ctx, isRobolectric)
            }
            val gps = if (reusableFix != null) {
                reusableFix
            } else {
                punchStatusLabel = "Đang lấy vị trí…"
                val gpsResult = locationProvider.captureFreshFix(context, maxGpsAgeSeconds, maxAccuracyMeters)
                val captured = gpsResult.getOrElse {
                    prefetchedGps = null
                    pendingCapturedPhotoBytes = photoBytes
                    val disabled = !locationProvider.isLocationEnabled(context)
                    showEnableLocationButton = disabled
                    punchError = if (disabled) {
                        "Bật vị trí trên điện thoại rồi thử lại."
                    } else {
                        "Chưa lấy được vị trí. Ra chỗ thoáng rồi thử lại."
                    }
                    return@runPunch
                }
                if (captured.accuracyMeters > maxAccuracyMeters) {
                    prefetchedGps = null
                    pendingCapturedPhotoBytes = photoBytes
                    val roundedAccuracy = ceil(captured.accuracyMeters).toInt()
                    if (!hasFineLocationPermission()) {
                        showOpenAppSettingsButton = true
                        punchError = "Cho phép dùng vị trí chính xác để chấm công (sai số hiện tại $roundedAccuracy m)."
                    } else {
                        punchError = "Vị trí chưa đủ rõ ($roundedAccuracy m). Ra chỗ thoáng rồi thử lại."
                    }
                    return@runPunch
                }
                prefetchedGps = captured
                prefetchedGpsFetchedAtMs = System.currentTimeMillis()
                prefetchedGpsError = null
                captured
            }
            punchStatusLabel = "Đang gửi chấm công…"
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
            submitPunchRequest(service, req, photoBytes)
        }

    val executePunchWithLocationAndPhoto: (String, String?, String?, ByteArray?, Boolean) -> Unit =
        execPunch@{ punchType, entryId, pairedCheckinId, photoBytes, forceFreshGps ->
            val service = workerService ?: return@execPunch
            punching = true
            punchStatusLabel = "Đang lấy vị trí…"
            scope.launch {
                try {
                    runPunchWithLocationAndPhoto(
                        service,
                        punchType,
                        entryId,
                        pairedCheckinId,
                        photoBytes,
                        forceFreshGps
                    )
                } finally {
                    punching = false
                }
            }
        }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { captureOk ->
        val file = pendingPhotoFilePath?.let(::File)
        pendingPhotoFilePath = null
        if (!captureOk || file == null) {
            runCatching { file?.delete() }
            punchError = "Đã hủy chụp ảnh chấm công."
            return@rememberLauncherForActivityResult
        }
        val service = workerService ?: run {
            runCatching { file.delete() }
            return@rememberLauncherForActivityResult
        }
        punching = true
        punchStatusLabel = "Đang chuẩn bị ảnh…"
        punchError = null
        punchResult = null
        scope.launch {
            try {
                val prepared = photoPreparer.readAndCompressJpeg(file)
                val bytes = prepared.getOrElse { err ->
                    punchError = err.message ?: "Không đọc được ảnh chấm công."
                    return@launch
                }
                runPunchWithLocationAndPhoto(
                    service,
                    pendingPunchTypeForCapture,
                    pendingEntryIdForCapture,
                    pendingPairedCheckinIdForCapture,
                    bytes,
                    false
                )
            } finally {
                punching = false
            }
        }
    }

    val proceedAfterPermissions: (String, String?, String?, Boolean) -> Unit =
        proceed@{ punchType, entryId, pairedId, photoRequired ->
            pendingPunchTypeForCapture = punchType
            pendingEntryIdForCapture = entryId
            pendingPairedCheckinIdForCapture = pairedId
            if (!locationProvider.isLocationEnabled(context)) {
                showEnableLocationButton = true
                punchError = "Bật vị trí trên điện thoại rồi thử lại."
                return@proceed
            }
            if (!photoRequired) {
                executePunchWithLocationAndPhoto(punchType, entryId, pairedId, null, false)
            } else if (directPhotoBytesForTest != null) {
                executePunchWithLocationAndPhoto(punchType, entryId, pairedId, directPhotoBytesForTest, false)
            } else {
                val (file, uri) = photoPreparer.createTempCaptureFile(context)
                pendingPhotoFilePath = file.absolutePath
                takePictureLauncher.launch(uri)
            }
        }

    var pendingStartPunchAfterPermission by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val shouldProceedPunch = pendingStartPunchAfterPermission
        pendingStartPunchAfterPermission = false
        val ctx = attContext
        val photoRequired = ctx?.photoRequired ?: true
        val fineOk = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseOk = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val camOk = !photoRequired ||
            grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        val activity = context.findActivity()
        if (!fineOk) {
            val permanentlyDenied = askedLocationPermission && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION) &&
                (!coarseOk && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION) ||
                    coarseOk && !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_FINE_LOCATION))
            locationPermanentlyDenied = permanentlyDenied
        } else {
            locationPermanentlyDenied = false
        }
        if (photoRequired && !camOk) {
            val camPermDenied = askedCameraPermission && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            cameraPermanentlyDenied = camPermDenied
        } else {
            cameraPermanentlyDenied = false
        }
        permissionStateRevision++

        if (!fineOk && !coarseOk) {
            if (shouldProceedPunch) {
                showOpenAppSettingsButton = locationPermanentlyDenied
                punchError = if (locationPermanentlyDenied) {
                    "Cho phép dùng vị trí chính xác trong Cài đặt ứng dụng rồi thử lại."
                } else {
                    "Cho phép dùng vị trí chính xác để chấm công."
                }
            } else {
                prefetchedNeedsAppSettings = locationPermanentlyDenied
                prefetchedGpsError = "Cho phép dùng vị trí chính xác để chấm công."
            }
            return@rememberLauncherForActivityResult
        }
        gpsRefreshNonce++
        if (!shouldProceedPunch) return@rememberLauncherForActivityResult
        if (!camOk) {
            showOpenAppSettingsButton = cameraPermanentlyDenied
            punchError = if (cameraPermanentlyDenied) {
                "Cho phép dùng Camera trong Cài đặt ứng dụng để chụp ảnh chấm công."
            } else {
                "Cho phép dùng Camera để chụp ảnh chấm công."
            }
            return@rememberLauncherForActivityResult
        }
        proceedAfterPermissions(
            pendingPunchTypeForCapture,
            pendingEntryIdForCapture,
            pendingPairedCheckinIdForCapture,
            photoRequired
        )
    }

    val launchPermissionPrompt: (Boolean, Array<String>) -> Unit = { proceedPunchAfter, needed ->
        if (Manifest.permission.ACCESS_FINE_LOCATION in needed || Manifest.permission.ACCESS_COARSE_LOCATION in needed) {
            askedLocationPermission = true
        }
        if (Manifest.permission.CAMERA in needed) {
            askedCameraPermission = true
        }
        pendingStartPunchAfterPermission = proceedPunchAfter
        permissionLauncher.launch(needed)
    }

    LaunchedEffect(attContext, bypassRuntimePermissionsInTest) {
        val ctx = attContext ?: return@LaunchedEffect
        if (bypassRuntimePermissionsInTest || hasAutoPromptedPermissions) return@LaunchedEffect
        hasAutoPromptedPermissions = true
        val needed = collectMissingAttendancePermissions(
            hasAnyLocation = hasAnyLocationPermission(),
            hasFineLocation = hasFineLocationPermission(),
            hasCamera = hasCameraPermission(),
            photoRequired = ctx.photoRequired
        )
        if (needed.isNotEmpty()) {
            launchPermissionPrompt(false, needed)
        }
    }

    val beginPunchFlow: (String, String?, String?) -> Unit = { punchType, entryId, pairedId ->
        VlmbHaptics.tick(haptic)
        val photoRequired = attContext?.photoRequired ?: true
        pendingPunchTypeForCapture = punchType
        pendingEntryIdForCapture = entryId
        pendingPairedCheckinIdForCapture = pairedId
        pendingRetryPunch = null
        pendingCapturedPhotoBytes = null
        showEnableLocationButton = false
        showOpenAppSettingsButton = false
        punchError = null
        punchResult = null

        val needed = collectMissingAttendancePermissions(
            hasAnyLocation = hasAnyLocationPermission(),
            hasFineLocation = hasFineLocationPermission(),
            hasCamera = hasCameraPermission(),
            photoRequired = photoRequired
        )

        if (needed.isEmpty()) {
            proceedAfterPermissions(punchType, entryId, pairedId, photoRequired)
        } else {
            launchPermissionPrompt(true, needed)
        }
    }

    val checkInButtonInteraction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("vlmb_attendance_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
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
                        text = "Chấm công",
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

                Text(
                    text = liveClockText,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.displaySmall.tabularNums(),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                        .testTag("attendance_live_digital_clock")
                )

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
                        val projectNameById = remember(ctx) {
                            buildMap {
                                ctx.eligibleEpisodes.forEach { put(it.projectId, it.projectDisplayName) }
                                ctx.ineligibleEpisodes.forEach { put(it.projectId, it.projectDisplayName) }
                            }
                        }

                        if (ctx.eligibleEpisodes.size > 1 && ctx.openShift == null) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Chọn dự án chấm công:", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                ctx.eligibleEpisodes.forEach { ep ->
                                    EpisodeChoiceRow(
                                        episode = ep,
                                        selected = ep.entryId == selectedEntryId,
                                        enabled = !punching,
                                        onClick = { selectedEntryId = ep.entryId }
                                    )
                                }
                            }
                        } else if (ctx.eligibleEpisodes.size == 1) {
                            val only = ctx.eligibleEpisodes.first()
                            Text(
                                text = only.projectDisplayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_active_project_card")
                            )
                        }

                        val openShift = ctx.openShift
                        val canPunchOut = openShift != null && openShift.checkoutAllowed
                        val canPunchIn = openShift == null && selectedEntryId != null && ctx.eligibleEpisodes.isNotEmpty()
                        val blockedReasonLabel = when {
                            canPunchOut || canPunchIn -> null
                            openShift != null && !openShift.checkoutAllowed -> "Không thể chấm công do đã đổi dự án"
                            else -> "Chưa có đợt làm việc hợp lệ"
                        }

                        // Centerpiece circular action button
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                contentPadding = PaddingValues(12.dp),
                                modifier = Modifier
                                    .size(164.dp)
                                    .vlmbPressableScale(interactionSource = checkInButtonInteraction, enabled = canPunchOut || canPunchIn)
                                    .testTag("attendance_punch_button")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (punching && !isRobolectric) {
                                        CircularProgressIndicator(strokeWidth = 3.dp, color = Color.White, modifier = Modifier.size(32.dp))
                                    } else {
                                        Icon(Icons.Default.EventAvailable, contentDescription = null, modifier = Modifier.size(32.dp))
                                    }
                                    Text(
                                        text = "CHẤM CÔNG",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                            if (punching) {
                                Text(
                                    text = punchStatusLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.testTag("attendance_punch_status_label")
                                )
                            } else if (blockedReasonLabel != null) {
                                Text(
                                    text = blockedReasonLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SemanticColors.TextSecondary,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.testTag("attendance_next_action_label")
                                )
                            }
                        }

                        // Proactive permission & device GPS recovery card when Location / Camera / GPS needs action
                        permissionCardState?.let { card ->
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.WarningBg,
                                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("attendance_permission_recovery_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = null,
                                            tint = SemanticColors.WarningText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = card.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.WarningText
                                        )
                                    }
                                    Text(
                                        text = card.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.WarningText
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (card.canPromptPermissions) {
                                            Button(
                                                onClick = {
                                                    val needed = collectMissingAttendancePermissions(
                                                        hasAnyLocation = hasAnyLocationPermission(),
                                                        hasFineLocation = hasFineLocationPermission(),
                                                        hasCamera = hasCameraPermission(),
                                                        photoRequired = currentPhotoRequired
                                                    )
                                                    if (needed.isNotEmpty()) {
                                                        launchPermissionPrompt(false, needed)
                                                    } else {
                                                        permissionStateRevision++
                                                        gpsRefreshNonce++
                                                    }
                                                },
                                                enabled = !punching,
                                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("attendance_grant_permission_button")
                                            ) {
                                                Text(
                                                    text = "Cấp quyền ngay",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (card.needsAppSettings) {
                                            OutlinedButton(
                                                onClick = openAppSettings,
                                                enabled = !punching,
                                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("attendance_open_app_settings_button")
                                            ) {
                                                Text(
                                                    text = "Mở Cài đặt",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        if (card.needsLocationSettings) {
                                            OutlinedButton(
                                                onClick = openLocationSettings,
                                                enabled = !punching,
                                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("attendance_open_location_settings_button")
                                            ) {
                                                Text(
                                                    text = "Bật GPS",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Compact quiet GPS indicator directly below the action button
                        when {
                            prefetchedGpsLoading -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .testTag("attendance_gps_loading_badge"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = SemanticColors.TextSecondary, modifier = Modifier.size(13.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Đang lấy vị trí…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SemanticColors.TextSecondary
                                    )
                                }
                            }
                            prefetchedGps != null -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                        .testTag("attendance_gps_ready_badge"),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "✓ Đã lấy được vị trí hiện tại",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = SemanticColors.SuccessText
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(enabled = !punching) { gpsRefreshNonce++ }
                                            .padding(4.dp)
                                            .testTag("attendance_refresh_gps_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "Làm mới",
                                            tint = SemanticColors.TextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                            !prefetchedGpsError.isNullOrBlank() && permissionCardState == null -> {
                                Surface(
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                    color = SemanticColors.WarningBg,
                                    border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                    modifier = Modifier.fillMaxWidth().testTag("attendance_gps_warning_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = prefetchedGpsError.orEmpty(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SemanticColors.WarningText,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = { gpsRefreshNonce++ },
                                            enabled = !punching,
                                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("attendance_refresh_gps_button")
                                        ) {
                                            Text("Thử lại", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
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
                                                punchStatusLabel = "Đang gửi chấm công…"
                                                punchError = null
                                                showEnableLocationButton = false
                                                showOpenAppSettingsButton = false
                                                scope.launch {
                                                    try {
                                                        submitPunchRequest(svc, pendingReq, pendingReq.photoJpegBytes)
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
                                            Text("Gửi lại")
                                        }
                                    }
                                    val keptPhoto = pendingCapturedPhotoBytes
                                    if (keptPhoto != null && pendingReq == null) {
                                        OutlinedButton(
                                            onClick = {
                                                executePunchWithLocationAndPhoto(
                                                    pendingPunchTypeForCapture,
                                                    pendingEntryIdForCapture,
                                                    pendingPairedCheckinIdForCapture,
                                                    keptPhoto,
                                                    true
                                                )
                                            },
                                            enabled = !punching,
                                            modifier = Modifier.testTag("attendance_retry_gps_button")
                                        ) {
                                            Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Lấy lại GPS & gửi")
                                        }
                                    }
                                    if (showEnableLocationButton && permissionCardState == null) {
                                        OutlinedButton(
                                            onClick = openLocationSettings,
                                            enabled = !punching,
                                            modifier = Modifier.testTag("attendance_open_location_settings_button")
                                        ) {
                                            Text("Bật GPS")
                                        }
                                    }
                                    if (showOpenAppSettingsButton && permissionCardState == null) {
                                        OutlinedButton(
                                            onClick = openAppSettings,
                                            enabled = !punching,
                                            modifier = Modifier.testTag("attendance_open_app_settings_button")
                                        ) {
                                            Text("Mở Cài đặt")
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
                                            text = "Đã ghi nhận giờ chấm công",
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

                        if (openShift != null) {
                            val openShiftProjectName = projectNameById[openShift.projectId] ?: openShift.projectId
                            val checkoutBlocked = openShift.projectChangedMidShift || !openShift.checkoutAllowed
                            if (checkoutBlocked) {
                                Surface(
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                    color = SemanticColors.WarningBg,
                                    border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                    modifier = Modifier.fillMaxWidth().testTag("attendance_open_shift_banner")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "Đang có ca mở ($openShiftProjectName)",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.WarningText
                                        )
                                        Text(
                                            text = "Ca ngày ${VlmbAttendanceDateUtils.formatIsoDateVi(openShift.shiftBusinessDate)} · Đã vào lúc: ${VlmbAttendanceDateUtils.formatTimestampVi(openShift.recordedAt)}",
                                            style = MaterialTheme.typography.bodySmall.tabularNums(),
                                            color = SemanticColors.WarningText
                                        )
                                        Text(
                                            text = "Hồ sơ làm việc đã chuyển dự án giữa ca nên không thể chấm công Ra cho ca mở này. Vui lòng liên hệ nhân sự HRP để được hỗ trợ.",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = SemanticColors.ErrorText,
                                            modifier = Modifier.testTag("attendance_open_shift_blocked_warning")
                                        )
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                                    Surface(
                                        shape = CircleShape,
                                        color = SemanticColors.InfoBg,
                                        border = BorderStroke(1.dp, SemanticColors.InfoBorder),
                                        modifier = Modifier.testTag("attendance_open_shift_banner")
                                    ) {
                                        Text(
                                            text = "Đã chấm lúc ${VlmbAttendanceDateUtils.formatTimestampVi(openShift.recordedAt)}",
                                            style = MaterialTheme.typography.labelMedium.tabularNums(),
                                            fontWeight = FontWeight.Medium,
                                            color = SemanticColors.InfoText,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (ctx.eligibleEpisodes.isEmpty() && ctx.openShift == null) {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.WarningBg,
                                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_no_eligible_episodes")
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (ctx.ineligibleEpisodes.isEmpty()) {
                                        Text(
                                            text = "Hiện chưa có dự án nào đủ điều kiện chấm công (hoặc dự án chưa xác nhận tọa độ).",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.WarningText
                                        )
                                    } else {
                                        Text(
                                            text = "Chưa có đợt làm việc đủ điều kiện chấm công:",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = SemanticColors.WarningText
                                        )
                                        ctx.ineligibleEpisodes.forEach { ep ->
                                            Text(
                                                text = "• ${ep.projectDisplayName}: ${formatIneligibleReason(ep)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = SemanticColors.WarningText
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (ctx.eligibleEpisodes.isNotEmpty() && ctx.ineligibleEpisodes.isNotEmpty() && ctx.openShift == null) {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.WarningBg,
                                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_ineligible_episodes")
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Đợt chưa thể chấm công:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SemanticColors.WarningText
                                    )
                                    ctx.ineligibleEpisodes.forEach { ep ->
                                        Text(
                                            text = "• ${ep.projectDisplayName}: ${formatIneligibleReason(ep)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SemanticColors.WarningText
                                        )
                                    }
                                }
                            }
                        }

                        ctx.staleOpenShift?.let { stale ->
                            val staleProjectName = projectNameById[stale.projectId]
                                ?: historyItems.firstOrNull { it.eventId == stale.eventId }?.project?.takeIf { it.isNotBlank() }
                            val staleStatusLabel = when (stale.status.uppercase(Locale.ROOT)) {
                                "PROJECT_CHANGED_MID_SHIFT" -> "Đã đổi dự án giữa ca"
                                "MISSING_CHECKOUT" -> "Thiếu lượt Ra"
                                else -> "Chưa ghi giờ ra"
                            }
                            val staleProjectSuffix = staleProjectName?.let { " ($it)" } ?: ""
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.WarningBg,
                                border = BorderStroke(1.dp, SemanticColors.WarningBorder),
                                modifier = Modifier.fillMaxWidth().testTag("attendance_stale_open_shift_banner")
                            ) {
                                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.Warning, contentDescription = null, tint = SemanticColors.WarningText, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = "Ca ngày ${VlmbAttendanceDateUtils.formatIsoDateVi(stale.shiftBusinessDate)}$staleProjectSuffix chưa có lượt Ra ($staleStatusLabel).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SemanticColors.WarningText
                                    )
                                }
                            }
                        }
                    }
                }
            }

        val currentMonthYm = remember(todayIso) { VlmbAttendanceDateUtils.yearMonthFromIso(todayIso) }
        val historyStatusByDate = remember(historyItems) {
            historyItems
                .mapNotNull { item ->
                    VlmbAttendanceDateUtils.isoDateVietnamFromTimestamp(item.recordedAt)?.let { iso -> iso to item }
                }
                .groupBy({ it.first }, { it.second })
                .mapValues { (_, shifts) ->
                    if (shifts.any { it.status != "COMPLETED" }) "INCOMPLETE" else "COMPLETED"
                }
        }
        val historyMarkedDates = historyStatusByDate.keys
        val monthShifts = remember(historyItems, selectedMonthYm) {
            val prefix = "$selectedMonthYm-"
            historyItems.filter {
                VlmbAttendanceDateUtils.isoDateVietnamFromTimestamp(it.recordedAt)?.startsWith(prefix) == true
            }
        }
        val monthWorkedDays = remember(monthShifts) {
            monthShifts.mapNotNull { VlmbAttendanceDateUtils.isoDateVietnamFromTimestamp(it.recordedAt) }.toSet()
        }
        val monthCompletedCount = remember(monthShifts) { monthShifts.count { it.status == "COMPLETED" } }
        val monthIncompleteCount = remember(monthShifts) { monthShifts.count { it.status != "COMPLETED" } }
        val displayedHistoryItems = remember(historyItems, monthShifts, selectedHistoryDateIso, showMonthCalendar) {
            val sel = selectedHistoryDateIso
            when {
                !sel.isNullOrBlank() -> historyItems.filter {
                    VlmbAttendanceDateUtils.isoDateVietnamFromTimestamp(it.recordedAt) == sel
                }
                showMonthCalendar -> monthShifts
                else -> historyItems
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PublicSectionHeading(title = "Lịch sử chấm công")
            Surface(
                shape = CircleShape,
                color = if (showMonthCalendar) MaterialTheme.colorScheme.primary else SemanticColors.SurfaceSubtle,
                border = if (showMonthCalendar) null else BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable {
                        VlmbHaptics.tick(haptic)
                        if (!showMonthCalendar) {
                            selectedMonthYm = selectedHistoryDateIso?.let(VlmbAttendanceDateUtils::yearMonthFromIso)
                                ?: currentMonthYm
                            selectedHistoryDateIso = null
                            showMonthCalendar = true
                        } else {
                            showMonthCalendar = false
                        }
                    }
                    .testTag("attendance_history_month_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = if (showMonthCalendar) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (showMonthCalendar) "Xem theo tuần" else "Xem cả tháng",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (showMonthCalendar) MaterialTheme.colorScheme.onPrimary else SemanticColors.TextPrimary
                    )
                }
            }
        }

        if (showMonthCalendar) {
            VlmbAttendanceMonthCalendar(
                selectedMonthYm = selectedMonthYm,
                currentMonthYm = currentMonthYm,
                todayIso = todayIso,
                selectedDateIso = selectedHistoryDateIso,
                statusByDate = historyStatusByDate,
                workedDaysCount = monthWorkedDays.size,
                completedCount = monthCompletedCount,
                incompleteCount = monthIncompleteCount,
                loadingMoreMonth = loadingMonthHistory,
                onPrevMonth = {
                    selectedMonthYm = VlmbAttendanceDateUtils.shiftYearMonth(selectedMonthYm, -1)
                    selectedHistoryDateIso = null
                },
                onNextMonth = {
                    val nextYm = VlmbAttendanceDateUtils.shiftYearMonth(selectedMonthYm, 1)
                    if (nextYm <= currentMonthYm) {
                        selectedMonthYm = nextYm
                        selectedHistoryDateIso = null
                    }
                },
                onSelectDate = { pickedIso ->
                    selectedHistoryDateIso = if (selectedHistoryDateIso == pickedIso) null else pickedIso
                },
                onSelectAllMonth = { selectedHistoryDateIso = null }
            )
        } else {
            VlmbAttendanceWeekStrip(
                selectedDateIso = selectedHistoryDateIso,
                todayIso = todayIso,
                markedDates = historyMarkedDates,
                onSelectDate = { pickedIso ->
                    selectedHistoryDateIso = if (selectedHistoryDateIso == pickedIso) null else pickedIso
                },
                onSelectAll = { selectedHistoryDateIso = null },
                onOpenMonthCalendar = { anchorIso ->
                    selectedMonthYm = VlmbAttendanceDateUtils.yearMonthFromIso(anchorIso)
                    selectedHistoryDateIso = null
                    showMonthCalendar = true
                }
            )
        }

        if (!historyError.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("attendance_history_error_box")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = historyError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { historyRefreshNonce++ },
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        modifier = Modifier.testTag("attendance_history_retry_button")
                    ) {
                        Text("Thử lại")
                    }
                }
            }
        } else if (loadingHistory && historyItems.isEmpty() && contextError.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Đang tải lịch sử chấm công…",
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary
                )
            }
        } else if (!loadingContext && displayedHistoryItems.isEmpty() && contextError.isNullOrBlank()) {
            val sel = selectedHistoryDateIso
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vlmbCardSurface()
                    .padding(16.dp)
                    .testTag("attendance_history_empty"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = when {
                        !sel.isNullOrBlank() ->
                            "Chưa có nhật ký chấm công trong ngày ${VlmbAttendanceDateUtils.formatIsoDateVi(sel)}."
                        showMonthCalendar ->
                            "Chưa có nhật ký chấm công trong ${VlmbAttendanceDateUtils.formatMonthYearFromYmVi(selectedMonthYm)}."
                        else -> "Chưa có lượt chấm công nào được ghi nhận."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticColors.TextSecondary,
                    textAlign = TextAlign.Center
                )
                if (!sel.isNullOrBlank()) {
                    TextButton(onClick = { selectedHistoryDateIso = null }) {
                        Text(
                            if (showMonthCalendar) "Xem cả tháng" else "Xem tất cả",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else if (showMonthCalendar && selectedMonthYm != currentMonthYm) {
                    TextButton(onClick = { selectedMonthYm = currentMonthYm }) {
                        Text("Về tháng này", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        displayedHistoryItems.forEach { shift ->
            key(shift.eventId) {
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
                                val bytes = svc.fetchAttendancePhoto(targetEventId)
                                if (previewPhotoEventId == targetEventId) {
                                    previewPhotoBytes = bytes
                                }
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: PortalApiException) {
                                if (previewPhotoEventId != targetEventId) return@launch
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
                                if (previewPhotoEventId == targetEventId) {
                                    previewPhotoError = "Không tải được ảnh chấm công."
                                }
                            } finally {
                                if (previewPhotoEventId == targetEventId) {
                                    previewPhotoLoading = false
                                }
                            }
                        }
                    }
                )
            }
        }

        if (historyHasMore) {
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
                        } catch (_: Exception) {
                            // Keep loaded history items when load-more fails transiently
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

    previewPhotoEventId?.let {
        VlmbZoomableImageLightboxDialog(
            title = "Ảnh xác thực chấm công",
            imageBytes = if (!previewPhotoExpired && previewPhotoError.isNullOrBlank()) previewPhotoBytes else null,
            loading = previewPhotoLoading,
            errorMessage = previewPhotoError?.takeIf { it.isNotBlank() },
            isWarningMessage = previewPhotoExpired,
            onDismiss = { previewPhotoEventId = null },
            dialogTestTag = "attendance_photo_dialog",
            messageTestTag = "attendance_photo_dialog_message"
        )
    }
}

@Composable
private fun EpisodeChoiceRow(
    episode: AttendanceEligibleEpisode,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else SemanticColors.SurfaceSubtle)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else SemanticColors.SurfaceBorder, shape)
            .clickable(enabled = enabled, onClick = onClick)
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
private fun VlmbAttendanceMonthCalendar(
    selectedMonthYm: String,
    currentMonthYm: String,
    todayIso: String,
    selectedDateIso: String?,
    statusByDate: Map<String, String>,
    workedDaysCount: Int,
    completedCount: Int,
    incompleteCount: Int,
    loadingMoreMonth: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (String) -> Unit,
    onSelectAllMonth: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val safeToday = remember(todayIso) {
        if (VlmbAttendanceDateUtils.isValidIsoDate(todayIso)) todayIso.trim() else VlmbAttendanceDateUtils.todayIsoVietnam()
    }
    val monthLabel = remember(selectedMonthYm) { VlmbAttendanceDateUtils.formatMonthYearFromYmVi(selectedMonthYm) }
    val monthCells = remember(selectedMonthYm) { VlmbAttendanceDateUtils.buildMonthCalendarCells(selectedMonthYm) }
    val canAdvanceMonth = selectedMonthYm < currentMonthYm
    val allSelected = selectedDateIso.isNullOrBlank()
    val weekdayHeaders = remember { listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface(cornerRadius = VlmbDesignTokens.RadiusCard)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag("attendance_history_month_calendar"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SemanticColors.SurfaceSubtle,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            onPrevMonth()
                        }
                        .testTag("attendance_history_month_prev")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Tháng trước",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Text(
                    text = monthLabel,
                    style = MaterialTheme.typography.labelLarge.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.testTag("attendance_history_month_label")
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (allSelected) MaterialTheme.colorScheme.primary else SemanticColors.SurfaceSubtle,
                    border = if (allSelected) null else BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            onSelectAllMonth()
                        }
                        .testTag("attendance_history_month_all_chip")
                ) {
                    Text(
                        text = "Cả tháng",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (allSelected) MaterialTheme.colorScheme.onPrimary else SemanticColors.TextSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (canAdvanceMonth) SemanticColors.SurfaceSubtle else SemanticColors.SurfaceSubtle.copy(alpha = 0.4f),
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canAdvanceMonth) {
                            VlmbHaptics.tick(haptic)
                            onNextMonth()
                        }
                        .testTag("attendance_history_month_next")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Tháng sau",
                            tint = if (canAdvanceMonth) MaterialTheme.colorScheme.onSurface else SemanticColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("attendance_history_month_summary"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MonthSummaryStatTile(
                label = "Ngày công",
                value = "$workedDaysCount ngày",
                valueColor = SemanticColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            MonthSummaryStatTile(
                label = "Đủ lượt",
                value = "$completedCount ca",
                valueColor = SemanticColors.SuccessText,
                modifier = Modifier.weight(1f)
            )
            MonthSummaryStatTile(
                label = "Thiếu ra / Mở",
                value = "$incompleteCount ca",
                valueColor = if (incompleteCount > 0) SemanticColors.WarningText else SemanticColors.TextSecondary,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekdayHeaders.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SemanticColors.TextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        monthCells.chunked(7).forEach { weekRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekRow.forEach { dateIso ->
                    if (dateIso == null) {
                        Spacer(modifier = Modifier.weight(1f))
                    } else {
                        val isFuture = dateIso > safeToday
                        val isSelected = selectedDateIso == dateIso
                        val isToday = dateIso == safeToday
                        val dayStatus = statusByDate[dateIso]
                        val dotColor = when {
                            dayStatus == null -> Color.Transparent
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            dayStatus == "COMPLETED" -> SemanticColors.SuccessText
                            else -> SemanticColors.WarningText
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusXS))
                                .background(
                                    when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                        dayStatus != null -> SemanticColors.SurfaceSubtle
                                        else -> Color.Transparent
                                    }
                                )
                                .border(
                                    width = 1.dp,
                                    color = when {
                                        isSelected -> MaterialTheme.colorScheme.primary
                                        isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        dayStatus != null -> SemanticColors.SurfaceBorder
                                        else -> SemanticColors.SurfaceBorder.copy(alpha = 0.4f)
                                    },
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS)
                                )
                                .clickable(enabled = !isFuture) {
                                    VlmbHaptics.tick(haptic)
                                    onSelectDate(dateIso)
                                }
                                .padding(vertical = 5.dp)
                                .testTag("attendance_history_month_day_$dateIso"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = VlmbAttendanceDateUtils.dayOfMonth(dateIso).toString(),
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                fontWeight = if (isSelected || isToday || dayStatus != null) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    isFuture -> SemanticColors.TextMuted.copy(alpha = 0.5f)
                                    isToday -> MaterialTheme.colorScheme.primary
                                    else -> SemanticColors.TextPrimary
                                },
                                maxLines = 1
                            )
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MonthLegendDot(color = SemanticColors.SuccessText, label = "Đủ lượt")
                MonthLegendDot(color = SemanticColors.WarningText, label = "Thiếu ra / Mở")
            }
            if (loadingMoreMonth) {
                Text(
                    text = "Đang tải thêm…",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
private fun MonthSummaryStatTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusXS)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary, maxLines = 1)
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun MonthLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
    }
}

@Composable
private fun VlmbAttendanceWeekStrip(
    selectedDateIso: String?,
    todayIso: String,
    markedDates: Set<String>,
    onSelectDate: (String) -> Unit,
    onSelectAll: () -> Unit,
    onOpenMonthCalendar: (String) -> Unit = {},
    tagPrefix: String = "attendance_history_week_strip"
) {
    val haptic = LocalHapticFeedback.current
    val safeToday = remember(todayIso) {
        if (VlmbAttendanceDateUtils.isValidIsoDate(todayIso)) todayIso.trim() else VlmbAttendanceDateUtils.todayIsoVietnam()
    }
    var windowEndIso by remember {
        mutableStateOf(VlmbAttendanceDateUtils.resolveSlidingWindowEnd(selectedDateIso, null, safeToday))
    }
    LaunchedEffect(selectedDateIso, safeToday) {
        windowEndIso = VlmbAttendanceDateUtils.resolveSlidingWindowEnd(selectedDateIso, windowEndIso, safeToday)
    }

    val weekDates = remember(windowEndIso) {
        (6 downTo 0).map { offset -> VlmbAttendanceDateUtils.addDays(windowEndIso, -offset) }
    }
    val headerAnchorIso = if (!selectedDateIso.isNullOrBlank() && selectedDateIso in weekDates) selectedDateIso else windowEndIso
    val monthHeaderLabel = remember(headerAnchorIso) { VlmbAttendanceDateUtils.formatMonthYearVi(headerAnchorIso) }
    val canAdvanceWeek = windowEndIso < safeToday

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface(cornerRadius = VlmbDesignTokens.RadiusCard)
            .padding(horizontal = 10.dp, vertical = 10.dp)
            .testTag(tagPrefix),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SemanticColors.SurfaceSubtle,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            windowEndIso = VlmbAttendanceDateUtils.addDays(windowEndIso, -7)
                        }
                        .testTag("${tagPrefix}_prev_week")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Tuần trước",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = SemanticColors.SurfaceSubtle,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            onOpenMonthCalendar(headerAnchorIso)
                        }
                        .testTag("${tagPrefix}_month_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = monthHeaderLabel,
                            style = MaterialTheme.typography.labelMedium.tabularNums(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val allSelected = selectedDateIso.isNullOrBlank()
                Surface(
                    shape = CircleShape,
                    color = if (allSelected) MaterialTheme.colorScheme.primary else SemanticColors.SurfaceSubtle,
                    border = if (allSelected) null else BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            onSelectAll()
                        }
                        .testTag("${tagPrefix}_all_chip")
                ) {
                    Text(
                        text = "Tất cả",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (allSelected) MaterialTheme.colorScheme.onPrimary else SemanticColors.TextSecondary,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = if (canAdvanceWeek) SemanticColors.SurfaceSubtle else SemanticColors.SurfaceSubtle.copy(alpha = 0.4f),
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(enabled = canAdvanceWeek) {
                            VlmbHaptics.tick(haptic)
                            val next = VlmbAttendanceDateUtils.addDays(windowEndIso, 7)
                            windowEndIso = if (next > safeToday) safeToday else next
                        }
                        .testTag("${tagPrefix}_next_week")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Tuần sau",
                            tint = if (canAdvanceWeek) MaterialTheme.colorScheme.onSurface else SemanticColors.TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weekDates.forEach { dateIso ->
                val isSelected = selectedDateIso == dateIso
                val isToday = dateIso == safeToday
                val hasRecords = dateIso in markedDates
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(VlmbDesignTokens.RadiusXS))
                        .background(
                            when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                else -> SemanticColors.SurfaceSubtle
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else -> SemanticColors.SurfaceBorder
                            },
                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS)
                        )
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            onSelectDate(dateIso)
                        }
                        .padding(vertical = 6.dp)
                        .testTag("${tagPrefix}_day_$dateIso"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = VlmbAttendanceDateUtils.weekdayShortLabelVi(dateIso),
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f) else SemanticColors.TextSecondary,
                        maxLines = 1
                    )
                    Text(
                        text = VlmbAttendanceDateUtils.dayOfMonth(dateIso).toString(),
                        style = MaterialTheme.typography.labelMedium.tabularNums(),
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.primary
                            else -> SemanticColors.TextPrimary
                        },
                        maxLines = 1
                    )
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    hasRecords && isSelected -> MaterialTheme.colorScheme.onPrimary
                                    hasRecords -> MaterialTheme.colorScheme.primary
                                    else -> Color.Transparent
                                }
                            )
                    )
                }
            }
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
        "PROJECT_CHANGED_MID_SHIFT" -> Triple("Đổi dự án giữa ca", SemanticColors.WarningBg, SemanticColors.WarningText)
        else -> Triple("Thiếu lượt Ra", SemanticColors.WarningBg, SemanticColors.WarningText)
    }
    val shiftDateIso = VlmbAttendanceDateUtils.isoDateVietnamFromTimestamp(shift.recordedAt)
    val shiftDateLabel = shiftDateIso?.let { VlmbAttendanceDateUtils.formatIsoDateVi(it) } ?: "—"
    val checkinTimeLabel = VlmbAttendanceDateUtils.formatShiftTimeDisplay(shift.recordedAt, shiftDateIso)
    val checkoutTimeLabel = shift.checkoutAt?.let {
        VlmbAttendanceDateUtils.formatShiftTimeDisplay(it, shiftDateIso)
    } ?: "--:--"

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(12.dp)
            .testTag("attendance_shift_${shift.eventId}"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            VlmbStatusBadge(text = statusLabel, containerColor = statusBg, contentColor = statusFg)
            Text(
                text = shiftDateLabel,
                style = MaterialTheme.typography.labelSmall.tabularNums(),
                color = SemanticColors.TextSecondary,
                maxLines = 1
            )
        }
        Text(
            text = shift.project,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = SemanticColors.TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusXS)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Giờ vào", style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
                Text(
                    text = checkinTimeLabel,
                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusXS)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text("Giờ ra", style = MaterialTheme.typography.labelSmall, color = SemanticColors.TextSecondary)
                Text(
                    text = checkoutTimeLabel,
                    style = MaterialTheme.typography.titleSmall.tabularNums(),
                    fontWeight = FontWeight.Bold,
                    color = if (shift.checkoutAt != null) SemanticColors.TextPrimary else SemanticColors.TextMuted
                )
            }
        }

        val hasExpired = shift.checkinPhotoState == "EXPIRED" || shift.checkoutPhotoState == "EXPIRED"
        if (hasExpired) {
            Text(
                text = WorkerPortalService.EXPIRED_PHOTO_NOTICE,
                style = MaterialTheme.typography.labelSmall,
                color = SemanticColors.TextMuted,
                modifier = Modifier.testTag("attendance_photo_expired_notice_${shift.eventId}")
            )
        }

        val showCheckinPhoto = shift.checkinPhotoState == "AVAILABLE"
        val showCheckoutPhoto = shift.checkoutPhotoState == "AVAILABLE" && shift.checkoutEventId != null
        if (showCheckinPhoto || showCheckoutPhoto) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (showCheckinPhoto) {
                    OutlinedButton(
                        onClick = { onViewPhoto(shift.eventId) },
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).testTag("attendance_photo_in_${shift.eventId}")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Xem ảnh vào", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
                if (showCheckoutPhoto) {
                    OutlinedButton(
                        onClick = { onViewPhoto(shift.checkoutEventId!!) },
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(34.dp).testTag("attendance_photo_out_${shift.eventId}")
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Xem ảnh ra", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                }
            }
        }
    }
}

private val GPS_ERROR_CODES_KEEPING_PHOTO = setOf(
    "WORKER_ATTENDANCE_OUT_OF_RADIUS",
    "WORKER_ATTENDANCE_GPS_STALE",
    "WORKER_ATTENDANCE_GPS_ACCURACY_TOO_POOR",
    "WORKER_ATTENDANCE_GPS_INVALID",
    "WORKER_ATTENDANCE_GPS_FUTURE_TIMESTAMP"
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun resolveReusablePrefetchedGps(
    fix: CapturedGpsFix?,
    fetchedAtMs: Long,
    ctx: WorkerAttendanceContext?,
    isRobolectric: Boolean
): CapturedGpsFix? {
    if (fix == null) return null
    val policy = ctx?.gpsPolicy
    val maxAccuracyMeters = policy?.maxAccuracyMeters ?: 50
    if (fix.accuracyMeters > maxAccuracyMeters) return null
    val maxAgeSec = policy?.maxGpsAgeSeconds ?: 60
    val maxReusableMs = (maxAgeSec - 15).coerceAtLeast(15).coerceAtMost(maxAgeSec) * 1000L
    val refTimestamp = if (isRobolectric || fix.capturedAtEpochMs <= 0L) fetchedAtMs else fix.capturedAtEpochMs
    val ageMs = System.currentTimeMillis() - refTimestamp
    return if (ageMs in 0..maxReusableMs) fix else null
}

private fun formatIneligibleReason(ep: AttendanceIneligibleEpisode): String =
    when (ep.reason.uppercase(Locale.ROOT)) {
        "LOCATION_UNCONFIRMED" -> "Dự án chưa xác nhận tọa độ chấm công"
        "NOT_STARTED" -> "Chưa đến ngày bắt đầu (${VlmbAttendanceDateUtils.formatIsoDateVi(ep.firstWorkDate)})"
        "NOT_ON" -> "Hồ sơ chưa ở trạng thái đang làm việc"
        "NOT_SUBMITTED" -> "Hồ sơ chưa được gửi xác nhận"
        "ENTRY_VOIDED" -> "Hồ sơ làm việc đã bị hủy"
        "PROJECT_INACTIVE" -> "Dự án hiện không còn hoạt động"
        else -> "Chưa đủ điều kiện chấm công"
    }

internal data class AttendancePermissionCardState(
    val title: String,
    val message: String,
    val canPromptPermissions: Boolean,
    val needsAppSettings: Boolean,
    val needsLocationSettings: Boolean
)

internal fun collectMissingAttendancePermissions(
    hasAnyLocation: Boolean,
    hasFineLocation: Boolean,
    hasCamera: Boolean,
    photoRequired: Boolean
): Array<String> = buildList {
    if (!hasAnyLocation || !hasFineLocation) {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        add(Manifest.permission.ACCESS_COARSE_LOCATION)
    }
    if (photoRequired && !hasCamera) {
        add(Manifest.permission.CAMERA)
    }
}.toTypedArray()

internal fun resolveAttendancePermissionCardState(
    hasAnyLocation: Boolean,
    hasFineLocation: Boolean,
    hasCamera: Boolean,
    photoRequired: Boolean,
    isLocationEnabled: Boolean,
    locationPermanentlyDenied: Boolean,
    cameraPermanentlyDenied: Boolean
): AttendancePermissionCardState? {
    val missingLocation = !hasAnyLocation
    val approxOnly = hasAnyLocation && !hasFineLocation
    val missingCamera = photoRequired && !hasCamera
    val gpsOff = !isLocationEnabled

    if (!missingLocation && !approxOnly && !missingCamera && !gpsOff) return null

    val locationIssue = missingLocation || approxOnly
    val canPromptLocation = locationIssue && !locationPermanentlyDenied
    val canPromptCamera = missingCamera && !cameraPermanentlyDenied
    val needsAppSettings = (locationIssue && locationPermanentlyDenied) ||
        (missingCamera && cameraPermanentlyDenied)

    val title = when {
        missingLocation && missingCamera -> "Cần quyền Vị trí & Camera"
        missingLocation -> "Chưa có quyền Vị trí"
        approxOnly -> "Chỉ đang cấp Vị trí gần đúng"
        missingCamera -> "Chưa có quyền Camera"
        else -> "Vị trí (GPS) đang tắt"
    }

    val message = buildList {
        when {
            missingLocation && locationPermanentlyDenied ->
                add("Mở Cài đặt ứng dụng để bật Vị trí chính xác khi chấm công.")
            missingLocation ->
                add("Cần quyền Vị trí chính xác để xác nhận đúng nơi làm việc.")
            approxOnly && locationPermanentlyDenied ->
                add("Mở Cài đặt ứng dụng và bật \"Vị trí chính xác\" để chấm công.")
            approxOnly ->
                add("Bạn đang chỉ cấp Vị trí gần đúng. Hãy bật Vị trí chính xác để chấm công.")
        }
        when {
            missingCamera && cameraPermanentlyDenied ->
                add("Mở Cài đặt ứng dụng để cho phép Camera chụp ảnh chấm công.")
            missingCamera ->
                add("Cần quyền Camera để chụp ảnh xác thực khi chấm công.")
        }
        if (gpsOff) {
            add("GPS trên điện thoại đang tắt. Hãy bật GPS rồi quay lại chấm công.")
        }
    }.joinToString(" ")

    return AttendancePermissionCardState(
        title = title,
        message = message,
        canPromptPermissions = canPromptLocation || canPromptCamera,
        needsAppSettings = needsAppSettings,
        needsLocationSettings = gpsOff
    )
}

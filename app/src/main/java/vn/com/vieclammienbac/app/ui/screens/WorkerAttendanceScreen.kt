package vn.com.vieclammienbac.app.ui.screens

import android.app.DatePickerDialog
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.components.vlmbPressableScale
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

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

    fun dayOfMonth(isoDate: String): Int {
        val cal = parseUtcNoonCalendar(isoDate) ?: return 1
        return cal.get(Calendar.DAY_OF_MONTH)
    }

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

    fun formatMonthYearVi(isoDate: String): String {
        val cal = parseUtcNoonCalendar(isoDate) ?: return isoDate
        return String.format(
            Locale.US,
            "Tháng %02d, %04d",
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.YEAR)
        )
    }

    fun splitYearMonthDay(isoDate: String, fallbackIso: String): Triple<Int, Int, Int> {
        val safeIso = if (isValidIsoDate(isoDate)) isoDate.trim() else fallbackIso
        val parts = safeIso.split('-')
        val year = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val monthZero = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val day = parts.getOrNull(2)?.toIntOrNull() ?: 1
        return Triple(year, monthZero.coerceIn(0, 11), day.coerceIn(1, 31))
    }
}

/**
 * Worker attendance screen modeled after mini-bi-android's AttendanceScreen:
 * - Hero Check-in Card with live Vietnam digital clock (static on Robolectric) and Phase 2 preview
 * - 7-day (T2..CN) week strip selector updating the daily attendance history card below.
 */
@Composable
fun WorkerAttendanceScreen(
    onBrowseJobs: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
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
    var selectedDateIso by rememberSaveable { mutableStateOf(todayIso) }
    var phase2NoticeExpanded by rememberSaveable { mutableStateOf(false) }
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
                        text = "Ghi nhận Chấm công",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.testTag("attendance_today_date_pill")
                    ) {
                        Text(
                            text = VlmbAttendanceDateUtils.formatVietnameseWeekdayAndDate(todayIso),
                            style = MaterialTheme.typography.labelSmall.tabularNums(),
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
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
                        fontSize = 36.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.displaySmall.tabularNums(),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("attendance_live_digital_clock")
                    )
                    Text(
                        text = "Giờ Việt Nam (GMT+7) · Sẵn sàng ghi nhận lượt chấm công mới",
                        style = MaterialTheme.typography.labelSmall.tabularNums(),
                        color = SemanticColors.TextSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .vlmbMutedTile()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("attendance_reward_preview_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = null,
                        tint = SemanticColors.SuccessLight,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Chấm công tích điểm thưởng · Sẵn sàng Đợt 2",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.SuccessText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Mỗi ngày công hợp lệ tích điểm đổi quà phúc lợi dành riêng cho NLĐ.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = SemanticColors.SuccessLight,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .vlmbMutedTile()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .testTag("attendance_location_preview_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Định vị tại dự án & chụp ảnh xác thực sẽ kích hoạt ở Đợt 2",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Phiên bản v1.0 không yêu cầu cấp quyền Vị trí hay Camera.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SemanticColors.TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Button(
                    onClick = {
                        VlmbHaptics.tick(haptic)
                        phase2NoticeExpanded = !phase2NoticeExpanded
                    },
                    interactionSource = checkInButtonInteraction,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .vlmbPressableScale(interactionSource = checkInButtonInteraction)
                        .testTag("attendance_checkin_preview_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EventAvailable,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Chấm công tích điểm (Mở ở Đợt 2)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                AnimatedVisibility(visible = phase2NoticeExpanded) {
                    Surface(
                        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("attendance_phase2_notice_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Sắp kích hoạt ở Đợt 2",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                text = "Tính năng chấm công tại dự án và tích điểm thưởng sẽ tự động mở khi cổng tài khoản Người lao động ra mắt ở Đợt 2. Bạn vẫn có thể xem việc làm và ứng tuyển nhanh ngay hôm nay.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                            if (onBrowseJobs != null) {
                                OutlinedButton(
                                    onClick = {
                                        VlmbHaptics.tick(haptic)
                                        onBrowseJobs()
                                    },
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(38.dp)
                                        .testTag("attendance_browse_jobs_button")
                                ) {
                                    Text("Xem việc làm đang tuyển", fontWeight = FontWeight.SemiBold)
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
                Text(
                    text = "Lịch sử chấm công theo ngày",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )
                VlmbStatusBadge(
                    text = VlmbAttendanceDateUtils.formatIsoDateVi(selectedDateIso),
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        item {
            VlmbWeekStripDateSelector(
                selectedDateIso = selectedDateIso,
                todayIso = todayIso,
                onSelectDate = { pickedIso -> selectedDateIso = pickedIso },
                tagPrefix = "attendance_week_strip"
            )
        }

        item {
            WorkerDailyAttendanceHistoryCard(
                selectedDateIso = selectedDateIso,
                todayIso = todayIso
            )
        }
    }
}

@Composable
private fun VlmbWeekStripDateSelector(
    selectedDateIso: String,
    todayIso: String,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier,
    tagPrefix: String = "attendance_week_strip"
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val safeTodayIso = remember(todayIso) {
        if (VlmbAttendanceDateUtils.isValidIsoDate(todayIso)) {
            todayIso.trim()
        } else {
            VlmbAttendanceDateUtils.todayIsoVietnam()
        }
    }
    val validSelectedIso = remember(selectedDateIso, safeTodayIso) {
        selectedDateIso.trim().takeIf { VlmbAttendanceDateUtils.isValidIsoDate(it) } ?: safeTodayIso
    }
    val currentWeekMondayIso = remember(safeTodayIso) {
        VlmbAttendanceDateUtils.mondayOfWeek(safeTodayIso, safeTodayIso)
    }

    var displayedMondayIso by remember {
        mutableStateOf(VlmbAttendanceDateUtils.mondayOfWeek(validSelectedIso, safeTodayIso))
    }

    LaunchedEffect(validSelectedIso, safeTodayIso) {
        displayedMondayIso = VlmbAttendanceDateUtils.mondayOfWeek(validSelectedIso, safeTodayIso)
    }

    val weekDates = remember(displayedMondayIso) {
        (0..6).map { offset -> VlmbAttendanceDateUtils.addDays(displayedMondayIso, offset) }
    }
    val headerAnchorIso = remember(displayedMondayIso, validSelectedIso, weekDates) {
        if (validSelectedIso in weekDates) {
            validSelectedIso
        } else {
            VlmbAttendanceDateUtils.addDays(displayedMondayIso, 3)
        }
    }
    val monthHeaderLabel = remember(headerAnchorIso) {
        VlmbAttendanceDateUtils.formatMonthYearVi(headerAnchorIso)
    }
    val nextWeekMondayIso = remember(displayedMondayIso) {
        VlmbAttendanceDateUtils.addDays(displayedMondayIso, 7)
    }
    val canAdvanceWeek = nextWeekMondayIso <= currentWeekMondayIso
    val isTodayActive = validSelectedIso == safeTodayIso

    Column(
        modifier = modifier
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
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = SemanticColors.SurfaceSubtle,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            displayedMondayIso = VlmbAttendanceDateUtils.addDays(displayedMondayIso, -7)
                        }
                        .testTag("${tagPrefix}_prev_week")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ChevronLeft,
                            contentDescription = "Tuần trước",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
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
                            val (initYear, initMonthZero, initDay) = VlmbAttendanceDateUtils.splitYearMonthDay(
                                validSelectedIso,
                                safeTodayIso
                            )
                            DatePickerDialog(
                                context,
                                { _, year, monthZeroBased, dayOfMonth ->
                                    val picked = String.format(
                                        Locale.US,
                                        "%04d-%02d-%02d",
                                        year,
                                        monthZeroBased + 1,
                                        dayOfMonth
                                    )
                                    displayedMondayIso = VlmbAttendanceDateUtils.mondayOfWeek(picked, safeTodayIso)
                                    onSelectDate(picked)
                                },
                                initYear,
                                initMonthZero,
                                initDay
                            ).show()
                        }
                        .testTag("${tagPrefix}_month_picker")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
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
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isTodayActive) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                    } else {
                        SemanticColors.SurfaceSubtle
                    },
                    border = BorderStroke(
                        1.dp,
                        if (isTodayActive) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                        } else {
                            SemanticColors.SurfaceBorder
                        }
                    ),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            displayedMondayIso = currentWeekMondayIso
                            onSelectDate(safeTodayIso)
                        }
                        .testTag("${tagPrefix}_today_chip")
                ) {
                    Text(
                        text = "Hôm nay",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isTodayActive) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = SemanticColors.SurfaceSubtle,
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .alpha(if (canAdvanceWeek) 1f else 0.35f)
                        .clickable(enabled = canAdvanceWeek) {
                            VlmbHaptics.tick(haptic)
                            displayedMondayIso = nextWeekMondayIso
                        }
                        .testTag("${tagPrefix}_next_week")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Tuần kế tiếp",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            weekDates.forEach { dayIso ->
                val weekdayLabel = VlmbAttendanceDateUtils.weekdayShortLabelVi(dayIso)
                val dayNum = VlmbAttendanceDateUtils.dayOfMonth(dayIso)
                val isSelected = validSelectedIso == dayIso
                val isToday = dayIso == safeTodayIso
                val isFuture = dayIso > safeTodayIso
                val cellShape = RoundedCornerShape(VlmbDesignTokens.RadiusMD)

                val bgColor = when {
                    isSelected -> MaterialTheme.colorScheme.primary
                    isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    else -> SemanticColors.SurfaceSubtle.copy(alpha = 0.65f)
                }
                val borderModifier = if (!isSelected && isToday) {
                    Modifier.border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        shape = cellShape
                    )
                } else {
                    Modifier
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .alpha(if (isFuture && !isSelected) 0.72f else 1f)
                        .clip(cellShape)
                        .background(bgColor, cellShape)
                        .then(borderModifier)
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            onSelectDate(dayIso)
                        }
                        .padding(vertical = 6.dp, horizontal = 2.dp)
                        .testTag("${tagPrefix}_day_$dayIso"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = weekdayLabel,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                            isToday -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1
                    )
                    Text(
                        text = dayNum.toString(),
                        style = MaterialTheme.typography.labelLarge.tabularNums(),
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isToday -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1
                    )
                    val dotColor = when {
                        isSelected && isToday -> MaterialTheme.colorScheme.onPrimary
                        isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                        else -> Color.Transparent
                    }
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .background(dotColor, CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun WorkerDailyAttendanceHistoryCard(
    selectedDateIso: String,
    todayIso: String
) {
    val selectedDayLabel = remember(selectedDateIso) {
        VlmbAttendanceDateUtils.formatVietnameseWeekdayAndDate(selectedDateIso)
    }
    val isToday = selectedDateIso == todayIso
    val isFuture = selectedDateIso > todayIso

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(18.dp)
            .testTag("attendance_daily_history_card"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
            modifier = Modifier.size(44.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Text(
            text = selectedDayLabel,
            style = MaterialTheme.typography.titleSmall.tabularNums(),
            fontWeight = FontWeight.Bold,
            color = SemanticColors.TextPrimary,
            textAlign = TextAlign.Center
        )
        Text(
            text = when {
                isFuture -> "Chưa đến ngày $selectedDayLabel. Lịch sử chấm công sẽ hiển thị khi tới ngày làm việc ở Đợt 2."
                isToday -> "Chưa có dữ liệu chấm công hôm nay. Khi tính năng Chấm công Đợt 2 kích hoạt, các lượt check-in tại dự án sẽ xuất hiện tại đây."
                else -> "Chưa có dữ liệu chấm công trong ngày $selectedDayLabel."
            },
            style = MaterialTheme.typography.bodySmall,
            color = SemanticColors.TextSecondary,
            textAlign = TextAlign.Center
        )
        VlmbStatusBadge(
            text = if (isFuture) "Sắp tới · Đợt 2" else "Sẵn sàng Đợt 2",
            containerColor = SemanticColors.SurfaceSubtle,
            contentColor = SemanticColors.TextSecondary,
            borderColor = SemanticColors.SurfaceBorder
        )
    }
}

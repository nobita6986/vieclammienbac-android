package vn.com.vieclammienbac.app.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

data class WorkerPortalProfile(
    val workerAccountId: String,
    val appUserId: String,
    val displayName: String,
    val cccdMasked: String? = null,
    val cccdLast4: String? = null,
    val accountState: String,
    val activatedAt: String?,
    val mustChangePassword: Boolean,
    val passwordChangedAt: String?,
    val verifiedEpisodeCount: Int,
    val version: Int,
    val cccdPlain: String? = null,
    val workerId: String? = null,
    val workerCode: String? = null,
    val referralCode: String? = null,
    val loginUsername: String? = null,
    val accountOrigin: String? = null,
    val registrationPhone: String? = null
)

data class WorkerEpisodeSummary(
    val entryId: String,
    val linkId: String,
    val employeeCode: String,
    val projectId: String,
    val projectName: String,
    val firstWorkDate: String,
    val laborType: String,
    val laborTypeDisplay: String,
    val providerType: String,
    val employmentStatus: String,
    val employmentStatusEffectiveDate: String?,
    val leaveDate: String?,
    val verifiedAt: String,
    val entryVersion: Int
)

data class WorkerEpisodesPage(
    val workerAccountId: String,
    val page: Int,
    val pageSize: Int,
    val total: Int,
    val episodes: List<WorkerEpisodeSummary>
)

data class WorkerEpisodeStatusEvent(
    val eventId: String,
    val status: String,
    val effectiveDate: String?,
    val leaveDate: String?,
    val version: Int,
    val appliedAt: String
)

data class WorkerEpisodeDetail(
    val workerAccountId: String,
    val entryId: String,
    val employeeCode: String,
    val projectId: String,
    val projectName: String,
    val firstWorkDate: String,
    val laborTypeDisplay: String,
    val providerType: String,
    val recruiterName: String?,
    val employmentStatus: String,
    val employmentStatusEffectiveDate: String?,
    val leaveDate: String?,
    val displayName: String,
    val gender: String?,
    val dateOfBirth: String?,
    val cccdMasked: String,
    val addressMasked: String?,
    val phoneMasked: String?,
    val employmentStatusHistory: List<WorkerEpisodeStatusEvent>
)

data class AttendanceProjectLocation(
    val address: String?,
    val latitude: Double?,
    val longitude: Double?,
    val radiusMeters: Int,
    val confirmedAt: String?
)

data class AttendanceEligibleEpisode(
    val entryId: String,
    val employeeCode: String,
    val firstWorkDate: String,
    val projectId: String,
    val projectDisplayName: String,
    val projectVersion: Int,
    val location: AttendanceProjectLocation
)

data class AttendanceIneligibleEpisode(
    val entryId: String,
    val employeeCode: String,
    val projectId: String,
    val projectDisplayName: String,
    val firstWorkDate: String,
    val latestStatus: String?,
    val reason: String
)

data class AttendanceOpenShift(
    val eventId: String,
    val entryId: String,
    val projectId: String,
    val currentEntryProjectId: String?,
    val projectChangedMidShift: Boolean,
    val checkoutAllowed: Boolean,
    val shiftBusinessDate: String,
    val recordedAt: String
)

data class AttendanceStaleOpenShift(
    val eventId: String,
    val entryId: String,
    val projectId: String,
    val shiftBusinessDate: String,
    val recordedAt: String,
    val status: String
)

data class AttendanceGpsPolicy(
    val maxRadiusMeters: Int,
    val maxAccuracyMeters: Int,
    val maxGpsAgeSeconds: Int
)

data class WorkerAttendanceContext(
    val workerAccountId: String,
    val serverNow: String,
    val todayVn: String,
    val eligibleEpisodes: List<AttendanceEligibleEpisode>,
    val selectionRequired: Boolean,
    val openShift: AttendanceOpenShift?,
    val staleOpenShift: AttendanceStaleOpenShift?,
    val ineligibleEpisodes: List<AttendanceIneligibleEpisode>,
    val hMaxHours: Int,
    val photoRequired: Boolean,
    val gpsPolicy: AttendanceGpsPolicy
)

data class WorkerAttendancePunchRequest(
    val clientRequestId: String,
    val punchType: String,
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val gpsCapturedAtUtc: String,
    val entryId: String? = null,
    val pairedCheckinId: String? = null,
    val photoJpegBytes: ByteArray? = null
)

data class WorkerAttendancePunchResult(
    val eventId: String,
    val punchType: String,
    val recordedAt: String,
    val replayed: Boolean
)

data class WorkerAttendanceHistoryItem(
    val eventId: String,
    val checkoutEventId: String?,
    val project: String,
    val recordedAt: String,
    val checkoutAt: String?,
    val checkinPhotoState: String,
    val checkoutPhotoState: String,
    val status: String
)

data class WorkerAttendanceHistoryPage(
    val items: List<WorkerAttendanceHistoryItem>,
    val hasMore: Boolean
)

enum class WorkerComplaintCategory(val wireValue: String, val labelVi: String) {
    ATTENDANCE("ATTENDANCE", "Chấm công"),
    PAYROLL_ADVANCE("PAYROLL_ADVANCE", "Lương & Ứng lương"),
    PROJECT_MANAGER("PROJECT_MANAGER", "Quản lý dự án"),
    WORKPLACE_ENVIRONMENT("WORKPLACE_ENVIRONMENT", "Môi trường làm việc"),
    OTHER("OTHER", "Khác");

    companion object {
        val creatableCategories: List<WorkerComplaintCategory> = listOf(
            ATTENDANCE,
            PAYROLL_ADVANCE,
            WORKPLACE_ENVIRONMENT,
            PROJECT_MANAGER
        )

        fun fromWireOrNull(raw: String?): WorkerComplaintCategory? {
            val norm = raw?.trim()?.uppercase(Locale.ROOT) ?: return null
            return entries.firstOrNull { it.wireValue == norm }
        }

        fun isCreatableWire(raw: String?): Boolean {
            val parsed = fromWireOrNull(raw) ?: return false
            return parsed in creatableCategories
        }

        fun labelForWire(raw: String?): String =
            fromWireOrNull(raw)?.labelVi ?: raw?.trim()?.ifEmpty { "Khác" } ?: "Khác"

        fun forcesConfidentialToPm(categoryWire: String?): Boolean =
            categoryWire?.trim()?.uppercase(Locale.ROOT) == PROJECT_MANAGER.wireValue
    }
}

object WorkerComplaintStatusContract {
    const val OPEN = "OPEN"
    const val IN_PROGRESS = "IN_PROGRESS"
    const val RESOLVED = "RESOLVED"
    const val REJECTED = "REJECTED"

    const val ROUTING_PROJECT_AND_HR = "PROJECT_AND_HR"
    const val ROUTING_HR_BOD_ONLY = "HR_BOD_ONLY"

    fun labelVi(status: String?): String = when (status?.trim()?.uppercase(Locale.ROOT)) {
        OPEN -> "Mới gửi"
        IN_PROGRESS -> "Đang xử lý"
        RESOLVED -> "Đã xong"
        REJECTED -> "Từ chối"
        else -> status?.trim()?.ifEmpty { "Đang cập nhật" } ?: "Đang cập nhật"
    }

    fun isClosed(status: String?): Boolean {
        val norm = status?.trim()?.uppercase(Locale.ROOT)
        return norm == RESOLVED || norm == REJECTED
    }
}

object WorkerReferralContract {
    const val SOURCE_DIRECT_FORM = "DIRECT_FORM"
    const val SOURCE_REFERRAL_LINK = "REFERRAL_LINK"

    const val PROGRESS_SUBMITTED = "SUBMITTED"
    const val PROGRESS_CONTACTING = "CONTACTING"
    const val PROGRESS_HIRED = "HIRED"
    const val PROGRESS_NOT_ELIGIBLE = "NOT_ELIGIBLE"

    fun sourceModeLabelVi(sourceMode: String?): String = when (sourceMode?.trim()?.uppercase(Locale.ROOT)) {
        SOURCE_DIRECT_FORM -> "Gửi trực tiếp"
        SOURCE_REFERRAL_LINK -> "Qua link"
        else -> sourceMode?.trim()?.ifEmpty { "Khác" } ?: "Khác"
    }

    fun progressLabelVi(progressStatus: String?): String = when (progressStatus?.trim()?.uppercase(Locale.ROOT)) {
        PROGRESS_SUBMITTED -> "Đã gửi"
        PROGRESS_CONTACTING -> "Đã liên hệ"
        PROGRESS_HIRED -> "Đã đi làm"
        PROGRESS_NOT_ELIGIBLE -> "Chưa phù hợp"
        else -> progressStatus?.trim()?.ifEmpty { "Đang cập nhật" } ?: "Đang cập nhật"
    }
}

data class WorkerComplaintCounts(
    val total: Int,
    val open: Int,
    val inProgress: Int,
    val resolved: Int,
    val rejected: Int
)

data class WorkerComplaintEpisodeOption(
    val entryId: String,
    val employeeCode: String,
    val projectId: String,
    val projectName: String,
    val firstWorkDate: String,
    val employmentStatus: String
)

data class ComplaintContactPerson(
    val displayName: String,
    val roleLabel: String,
    val phone: String? = null
)

data class WorkerComplaintSummary(
    val complaintId: String,
    val complaintCode: String,
    val category: String,
    val isConfidentialToPm: Boolean,
    val routingTier: String,
    val title: String,
    val status: String,
    val entryId: String?,
    val projectId: String?,
    val projectName: String?,
    val photoCount: Int,
    val messageCount: Int,
    val resolutionSummary: String?,
    val version: Int,
    val createdAt: String,
    val updatedAt: String,
    val resolvedAt: String?,
    val assignedHandlerName: String? = null,
    val appealedAt: String? = null,
    val appealCount: Int = 0,
    val canAppeal: Boolean = false
)

data class WorkerComplaintsPage(
    val workerAccountId: String,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val counts: WorkerComplaintCounts,
    val items: List<WorkerComplaintSummary>,
    val episodes: List<WorkerComplaintEpisodeOption>
)

data class ComplaintPhotoUpload(
    val fileName: String = "evidence.jpg",
    val mimeType: String = "image/jpeg",
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ComplaintPhotoUpload) return false
        return fileName == other.fileName && mimeType == other.mimeType && bytes.contentEquals(other.bytes)
    }

    override fun hashCode(): Int {
        var result = fileName.hashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

data class WorkerComplaintPhoto(
    val photoId: String,
    val sortOrder: Int,
    val mimeType: String,
    val sizeBytes: Long,
    val url: String,
    val createdAt: String
)

data class WorkerComplaintMessage(
    val messageId: String,
    val senderKind: String,
    val senderDisplayLabel: String,
    val visibility: String,
    val body: String,
    val createdAt: String,
    val senderRoleLabel: String? = null,
    val senderPhone: String? = null
)

data class WorkerComplaintDetail(
    val complaintId: String,
    val complaintCode: String,
    val category: String,
    val isConfidentialToPm: Boolean,
    val routingTier: String,
    val title: String,
    val description: String,
    val status: String,
    val entryId: String?,
    val projectId: String?,
    val projectName: String?,
    val resolutionSummary: String?,
    val version: Int,
    val createdAt: String,
    val updatedAt: String,
    val resolvedAt: String?,
    val photos: List<WorkerComplaintPhoto>,
    val messages: List<WorkerComplaintMessage>,
    val hotlinePhone: String = HrpCompanyProfileData.BOD_HOTLINE_DISPLAY,
    val hotlineTel: String = HrpCompanyProfileData.BOD_HOTLINE_DIGITS,
    val recipientsSummary: String? = null,
    val projectManagers: List<ComplaintContactPerson> = emptyList(),
    val assignedHandler: ComplaintContactPerson? = null,
    val resolvedByHandler: ComplaintContactPerson? = null,
    val canAppeal: Boolean = false,
    val appealCount: Int = 0,
    val appealedAt: String? = null,
    val appealReason: String? = null
)

data class WorkerComplaintCreateResult(
    val idempotentReplay: Boolean,
    val complaint: WorkerComplaintDetail
)

data class WorkerComplaintAppealResult(
    val idempotentReplay: Boolean,
    val complaint: WorkerComplaintDetail
)

data class WorkerComplaintMessagePostResult(
    val idempotentReplay: Boolean,
    val message: WorkerComplaintMessage
)

data class WorkerReferralCounts(
    val total: Int,
    val submitted: Int,
    val contacting: Int,
    val hired: Int,
    val notEligible: Int
)

data class WorkerReferralItem(
    val referralId: String,
    val sourceMode: String,
    val candidateName: String,
    val candidatePhoneMasked: String,
    val briefId: String?,
    val jobTitle: String?,
    val projectId: String?,
    val projectName: String?,
    val progressStatus: String,
    val note: String?,
    val createdAt: String,
    val updatedAt: String
)

data class WorkerReferralActiveJob(
    val briefId: String,
    val publicSlug: String,
    val jobTitle: String,
    val projectId: String?,
    val projectName: String?
)

data class WorkerReferralsPage(
    val workerAccountId: String,
    val referralCode: String,
    val shareBaseUrl: String,
    val counts: WorkerReferralCounts,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val items: List<WorkerReferralItem>,
    val activeJobs: List<WorkerReferralActiveJob>
)

data class WorkerReferralCreateResult(
    val idempotentReplay: Boolean,
    val referral: WorkerReferralItem
)

enum class SalaryAdvanceBadgeTone {
    SUCCESS,
    INFO,
    WARNING,
    ERROR,
    NEUTRAL
}

data class SalaryAdvanceStatusBadge(
    val label: String,
    val tone: SalaryAdvanceBadgeTone
)

data class WorkerSalaryAdvanceEvidencePhoto(
    val version: Int,
    val evidenceKind: String,
    val mimeType: String,
    val sizeBytes: Long,
    val uploadedAt: String?,
    val previewUrl: String
)

data class WorkerSalaryAdvanceItem(
    val requestId: String,
    val voucherCode: String,
    val workerEntryId: String,
    val employeeCode: String,
    val projectId: String,
    val projectName: String,
    val requestedAmountVnd: String,
    val paymentMethod: String,
    val requestState: String,
    val evidenceReviewState: String?,
    val isDisbursed: Boolean,
    val disbursedAt: String?,
    val decidedAt: String?,
    val createdAt: String,
    val effectiveDate: String?,
    val evidencePhotos: List<WorkerSalaryAdvanceEvidencePhoto>
)

data class WorkerSalaryAdvanceSummary(
    val totalCount: Int = 0,
    val approvedCount: Int = 0,
    val approvedAmountVnd: String = "0",
    val disbursedCount: Int = 0,
    val disbursedAmountVnd: String = "0",
    val pendingCount: Int = 0,
    val thisMonthAmountVnd: String = "0"
)

data class WorkerSalaryAdvancePage(
    val workerAccountId: String,
    val page: Int,
    val pageSize: Int,
    val total: Int,
    val month: String?,
    val availableMonths: List<String>,
    val summary: WorkerSalaryAdvanceSummary,
    val items: List<WorkerSalaryAdvanceItem>,
    val featureUnavailable: Boolean = false
)

data class WorkerPayrollPeriod(
    val periodId: String,
    val periodCode: String,
    val label: String,
    val defaultStartDate: String,
    val defaultEndDate: String,
    val status: String
)

data class WorkerPayrollIdentity(
    val workerAccountId: String,
    val workerId: String? = null,
    val workerCode: String? = null,
    val displayName: String
)

data class WorkerWorkdayCheckItem(
    val rowId: String,
    val batchId: String,
    val periodId: String,
    val periodCode: String,
    val periodLabel: String,
    val projectId: String,
    val projectName: String,
    val entryId: String,
    val employeeCode: String,
    val totalWorkdays: Double?,
    val hcWorkdays: Double?,
    val cnWorkdays: Double?,
    val holidayWorkdays: Double?,
    val prevMonthWorkdays: Double?,
    val totalHours: Double?,
    val matchTier: String,
    val publishedAt: String?,
    val checkOpenedAt: String?,
    val checkDeadlineAt: String?,
    val workdayFinalizedAt: String?,
    val checkWindowDays: Int,
    val checkWindowStatus: String,
    val confirmationState: String?,
    val confirmedAt: String?,
    val workerNote: String?,
    val disputeRequestId: String?,
    val disputeRequestCode: String?,
    val disputeStatus: String?,
    val canConfirm: Boolean,
    val canDispute: Boolean
)

data class WorkerWorkdayCheckList(
    val worker: WorkerPayrollIdentity?,
    val periods: List<WorkerPayrollPeriod>,
    val items: List<WorkerWorkdayCheckItem>,
    val featureUnavailable: Boolean = false
)

data class WorkerWorkdayConfirmResult(
    val confirmationId: String,
    val rowId: String,
    val periodId: String,
    val projectId: String,
    val confirmationState: String,
    val confirmedAt: String,
    val workerNote: String?,
    val alreadyConfirmed: Boolean
)

data class WorkerDisputeSubmitResult(
    val requestId: String,
    val requestCode: String,
    val status: String,
    val projectId: String?,
    val periodId: String?
)

data class WorkerPayslipItem(
    val payslipRowId: String,
    val payslipBatchId: String,
    val periodId: String,
    val periodCode: String,
    val periodLabel: String,
    val projectId: String,
    val projectName: String,
    val entryId: String,
    val employeeCode: String,
    val totalWorkdays: Double?,
    val baseSalaryVnd: String,
    val overtimeSalaryVnd: String,
    val allowanceBonusVnd: String,
    val grossIncomeVnd: String,
    val advanceDeductionVnd: String,
    val systemAdvanceDeductionVnd: String,
    val otherDeductionVnd: String,
    val netPayVnd: String,
    val paymentStatus: String,
    val publishedAt: String?,
    val paidAt: String?,
    val confirmationState: String?,
    val confirmedAt: String?,
    val workerNote: String?,
    val disputeRequestId: String?,
    val disputeRequestCode: String?,
    val disputeStatus: String?,
    val canConfirm: Boolean,
    val canDispute: Boolean
)

data class WorkerPayslipList(
    val worker: WorkerPayrollIdentity?,
    val periods: List<WorkerPayrollPeriod>,
    val items: List<WorkerPayslipItem>,
    val featureUnavailable: Boolean = false
)

data class WorkerPayslipConfirmResult(
    val confirmationId: String,
    val payslipRowId: String,
    val periodId: String,
    val projectId: String,
    val confirmationState: String,
    val confirmedAt: String,
    val disputeRequestId: String?,
    val workerNote: String?,
    val alreadyConfirmed: Boolean,
    val dispute: WorkerDisputeSubmitResult?
)

enum class WorkerWorkdayDisputeReason(val wireCode: String, val labelVi: String) {
    MISSING_WORKDAYS("MISSING_WORKDAYS", "Thiếu ngày công so với thực tế đi làm"),
    WRONG_HOURS("WRONG_HOURS", "Sai số giờ thực tế / tăng ca"),
    MISSING_OVERTIME("MISSING_OVERTIME", "Thiếu công Chủ nhật / ngày lễ"),
    OTHER("OTHER", "Khiếu nại công / lương khác")
}

class WorkerPortalService(
    private val httpClient: PortalHttpClient
) {
    suspend fun fetchProfile(): WorkerPortalProfile {
        val json = httpClient.getJson("/api/worker/profile")
        val p = json.optJSONObject("profile")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu thông tin hồ sơ NLĐ.")
        return WorkerPortalProfile(
            workerAccountId = p.optString("worker_account_id", ""),
            appUserId = p.optString("app_user_id", ""),
            displayName = p.optString("display_name", "").trim(),
            cccdMasked = p.optNullableStr("cccd_masked"),
            cccdLast4 = p.optNullableStr("cccd_last4"),
            accountState = p.optString("account_state", "ACTIVE"),
            activatedAt = p.optNullableStr("activated_at"),
            mustChangePassword = p.optBoolean("must_change_password", false),
            passwordChangedAt = p.optNullableStr("password_changed_at"),
            verifiedEpisodeCount = p.optInt("verified_episode_count", 0),
            version = p.optInt("version", 1),
            cccdPlain = p.optNullableStr("cccd"),
            workerId = p.optNullableStr("worker_id"),
            workerCode = p.optNullableStr("worker_code"),
            referralCode = p.optNullableStr("referral_code"),
            loginUsername = p.optNullableStr("login_username"),
            accountOrigin = p.optNullableStr("account_origin"),
            registrationPhone = p.optNullableStr("registration_phone")
        )
    }

    suspend fun fetchEpisodes(page: Int = 1, pageSize: Int = 25): WorkerEpisodesPage {
        val safePage = page.coerceIn(1, 1000)
        val safeSize = pageSize.coerceIn(1, 100)
        val json = httpClient.getJson("/api/worker/episodes?page=$safePage&page_size=$safeSize")
        val arr = json.optJSONArray("episodes") ?: JSONArray()
        val episodes = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    WorkerEpisodeSummary(
                        entryId = obj.optString("entry_id", ""),
                        linkId = obj.optString("link_id", ""),
                        employeeCode = obj.optString("employee_code", ""),
                        projectId = obj.optString("project_id", ""),
                        projectName = obj.optString("project_name", ""),
                        firstWorkDate = obj.optString("first_work_date", ""),
                        laborType = obj.optString("labor_type", ""),
                        laborTypeDisplay = obj.optString("labor_type_display", ""),
                        providerType = obj.optString("provider_type", ""),
                        employmentStatus = obj.optString("employment_status", "UNCONFIRMED"),
                        employmentStatusEffectiveDate = obj.optNullableStr("employment_status_effective_date"),
                        leaveDate = obj.optNullableStr("leave_date"),
                        verifiedAt = obj.optString("verified_at", ""),
                        entryVersion = obj.optInt("entry_version", 1)
                    )
                )
            }
        }
        return WorkerEpisodesPage(
            workerAccountId = json.optString("worker_account_id", ""),
            page = json.optInt("page", safePage).coerceAtLeast(1),
            pageSize = json.optInt("page_size", safeSize).coerceAtLeast(1),
            total = json.optInt("total", episodes.size),
            episodes = episodes
        )
    }

    suspend fun fetchEpisodeDetail(entryId: String): WorkerEpisodeDetail {
        val json = httpClient.getJson("/api/worker/episodes/$entryId")
        val ep = json.optJSONObject("episode")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu chi tiết hồ sơ làm việc.")
        val historyArr = ep.optJSONArray("employment_status_history") ?: JSONArray()
        val history = buildList {
            for (i in 0 until historyArr.length()) {
                val ev = historyArr.optJSONObject(i) ?: continue
                add(
                    WorkerEpisodeStatusEvent(
                        eventId = ev.optString("event_id", ""),
                        status = ev.optString("status", ""),
                        effectiveDate = ev.optNullableStr("effective_date"),
                        leaveDate = ev.optNullableStr("leave_date"),
                        version = ev.optInt("version", 1),
                        appliedAt = ev.optString("applied_at", "")
                    )
                )
            }
        }
        return WorkerEpisodeDetail(
            workerAccountId = ep.optString("worker_account_id", ""),
            entryId = ep.optString("entry_id", ""),
            employeeCode = ep.optString("employee_code", ""),
            projectId = ep.optString("project_id", ""),
            projectName = ep.optString("project_name", ""),
            firstWorkDate = ep.optString("first_work_date", ""),
            laborTypeDisplay = ep.optString("labor_type_display", ""),
            providerType = ep.optString("provider_type", ""),
            recruiterName = ep.optNullableStr("recruiter_name"),
            employmentStatus = ep.optString("employment_status", "UNCONFIRMED"),
            employmentStatusEffectiveDate = ep.optNullableStr("employment_status_effective_date"),
            leaveDate = ep.optNullableStr("leave_date"),
            displayName = ep.optString("display_name", ""),
            gender = ep.optNullableStr("gender"),
            dateOfBirth = ep.optNullableStr("date_of_birth"),
            cccdMasked = ep.optString("cccd_masked", "************"),
            addressMasked = ep.optNullableStr("address_masked"),
            phoneMasked = ep.optNullableStr("phone_masked"),
            employmentStatusHistory = history
        )
    }

    suspend fun fetchAttendanceContext(): WorkerAttendanceContext {
        val json = httpClient.getJson("/api/worker/attendance/context")
        val eligibleArr = json.optJSONArray("eligible_episodes") ?: JSONArray()
        val eligible = buildList {
            for (i in 0 until eligibleArr.length()) {
                val obj = eligibleArr.optJSONObject(i) ?: continue
                val loc = obj.optJSONObject("location")
                add(
                    AttendanceEligibleEpisode(
                        entryId = obj.optString("entry_id", ""),
                        employeeCode = obj.optString("employee_code", ""),
                        firstWorkDate = obj.optString("first_work_date", ""),
                        projectId = obj.optString("project_id", ""),
                        projectDisplayName = obj.optString("project_display_name", ""),
                        projectVersion = obj.optInt("project_version", 1),
                        location = AttendanceProjectLocation(
                            address = loc?.optNullableStr("address"),
                            latitude = loc?.optDouble("latitude")?.takeIf { !it.isNaN() },
                            longitude = loc?.optDouble("longitude")?.takeIf { !it.isNaN() },
                            radiusMeters = loc?.optInt("radius_meters", 200) ?: 200,
                            confirmedAt = loc?.optNullableStr("confirmed_at")
                        )
                    )
                )
            }
        }
        val ineligibleArr = json.optJSONArray("ineligible_episodes") ?: JSONArray()
        val ineligible = buildList {
            for (i in 0 until ineligibleArr.length()) {
                val obj = ineligibleArr.optJSONObject(i) ?: continue
                add(
                    AttendanceIneligibleEpisode(
                        entryId = obj.optString("entry_id", ""),
                        employeeCode = obj.optString("employee_code", ""),
                        projectId = obj.optString("project_id", ""),
                        projectDisplayName = obj.optString("project_display_name", ""),
                        firstWorkDate = obj.optString("first_work_date", ""),
                        latestStatus = obj.optNullableStr("latest_status"),
                        reason = obj.optString("reason", "")
                    )
                )
            }
        }
        val openObj = json.optJSONObject("open_shift")
        val openShift = openObj?.let { o ->
            AttendanceOpenShift(
                eventId = o.optString("event_id", ""),
                entryId = o.optString("entry_id", ""),
                projectId = o.optString("project_id", ""),
                currentEntryProjectId = o.optNullableStr("current_entry_project_id"),
                projectChangedMidShift = o.optBoolean("project_changed_mid_shift", false),
                checkoutAllowed = o.optBoolean("checkout_allowed", true),
                shiftBusinessDate = o.optString("shift_business_date", ""),
                recordedAt = o.optString("recorded_at", "")
            )
        }
        val staleObj = json.optJSONObject("stale_open_shift")
        val staleOpenShift = staleObj?.let { s ->
            AttendanceStaleOpenShift(
                eventId = s.optString("event_id", ""),
                entryId = s.optString("entry_id", ""),
                projectId = s.optString("project_id", ""),
                shiftBusinessDate = s.optString("shift_business_date", ""),
                recordedAt = s.optString("recorded_at", ""),
                status = s.optString("status", "MISSING_CHECKOUT")
            )
        }
        val policyObj = json.optJSONObject("gps_policy")
        return WorkerAttendanceContext(
            workerAccountId = json.optString("worker_account_id", ""),
            serverNow = json.optString("server_now", ""),
            todayVn = json.optString("today_vn", ""),
            eligibleEpisodes = eligible,
            selectionRequired = json.optBoolean("selection_required", false),
            openShift = openShift,
            staleOpenShift = staleOpenShift,
            ineligibleEpisodes = ineligible,
            hMaxHours = json.optInt("h_max_hours", 16),
            photoRequired = json.optBoolean("photo_required", true),
            gpsPolicy = AttendanceGpsPolicy(
                maxRadiusMeters = policyObj?.optInt("max_radius_meters", 200) ?: 200,
                maxAccuracyMeters = policyObj?.optInt("max_accuracy_meters", 50) ?: 50,
                maxGpsAgeSeconds = policyObj?.optInt("max_gps_age_seconds", 60) ?: 60
            )
        )
    }

    suspend fun recordAttendancePunch(request: WorkerAttendancePunchRequest): WorkerAttendancePunchResult {
        val metadata = JSONObject().apply {
            put("client_request_id", request.clientRequestId)
            put("punch_type", request.punchType)
            put("latitude", request.latitude)
            put("longitude", request.longitude)
            put("accuracy_meters", request.accuracyMeters)
            put("gps_captured_at", request.gpsCapturedAtUtc)
            put("entry_id", request.entryId ?: JSONObject.NULL)
            put("paired_checkin_id", request.pairedCheckinId ?: JSONObject.NULL)
        }
        val multipartBuilder = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("metadata", metadata.toString())
        request.photoJpegBytes?.let { bytes ->
            multipartBuilder.addFormDataPart(
                "photo",
                "attendance.jpg",
                bytes.toRequestBody(JPEG_MEDIA_TYPE)
            )
        }
        val json = httpClient.postMultipart("/api/worker/attendance/punch", multipartBuilder.build())
        return WorkerAttendancePunchResult(
            eventId = json.optString("event_id", ""),
            punchType = json.optString("punch_type", request.punchType),
            recordedAt = json.optString("recorded_at", ""),
            replayed = json.optBoolean("replayed", false)
        )
    }

    suspend fun fetchAttendanceHistory(page: Int = 1): WorkerAttendanceHistoryPage {
        val safePage = page.coerceIn(1, 10000)
        val json = httpClient.getJson("/api/worker/attendance/history?page=$safePage")
        val arr = json.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                add(
                    WorkerAttendanceHistoryItem(
                        eventId = obj.optString("event_id", ""),
                        checkoutEventId = obj.optNullableStr("checkout_event_id"),
                        project = obj.optString("project", ""),
                        recordedAt = obj.optString("recorded_at", ""),
                        checkoutAt = obj.optNullableStr("checkout_at"),
                        checkinPhotoState = obj.optString("checkin_photo_state", "NONE")
                            .uppercase(Locale.ROOT),
                        checkoutPhotoState = obj.optString("checkout_photo_state", "NONE")
                            .uppercase(Locale.ROOT),
                        status = obj.optString("status", "OPEN").uppercase(Locale.ROOT)
                    )
                )
            }
        }
        return WorkerAttendanceHistoryPage(
            items = items,
            hasMore = json.optBoolean("has_more", false)
        )
    }

    suspend fun fetchAttendancePhoto(eventId: String): ByteArray =
        httpClient.getBytes("/api/worker/attendance/photos/$eventId")

    suspend fun fetchSalaryAdvances(
        month: String? = null,
        page: Int = 1,
        pageSize: Int = 25
    ): WorkerSalaryAdvancePage {
        val safePage = page.coerceIn(1, 1000)
        val safeSize = pageSize.coerceIn(1, 100)
        val path = buildSalaryAdvancesPath(month = month, page = safePage, pageSize = safeSize)
        return try {
            val json = httpClient.getJson(path)
            parseSalaryAdvancesPage(json, defaultPage = safePage, defaultPageSize = safeSize)
        } catch (e: PortalApiException) {
            if (e.statusCode == 404) {
                WorkerSalaryAdvancePage(
                    workerAccountId = "",
                    page = safePage,
                    pageSize = safeSize,
                    total = 0,
                    month = normalizeSalaryAdvanceMonthParam(month),
                    availableMonths = emptyList(),
                    summary = WorkerSalaryAdvanceSummary(),
                    items = emptyList(),
                    featureUnavailable = true
                )
            } else {
                throw e
            }
        }
    }

    suspend fun fetchSalaryAdvanceEvidencePhoto(requestId: String, version: Int): ByteArray {
        val path = buildSalaryAdvanceEvidencePhotoPath(requestId = requestId, version = version)
        return httpClient.getBytes(path)
    }

    suspend fun fetchWorkdayChecks(periodId: String? = null): WorkerWorkdayCheckList {
        val path = buildWorkdayCheckPath(periodId)
        return try {
            val json = httpClient.getJson(path)
            parseWorkdayCheckList(json)
        } catch (e: PortalApiException) {
            if (e.statusCode == 404) {
                WorkerWorkdayCheckList(
                    worker = null,
                    periods = emptyList(),
                    items = emptyList(),
                    featureUnavailable = true
                )
            } else {
                throw e
            }
        }
    }

    suspend fun confirmWorkdayCheck(
        rowId: String,
        workerNote: String? = null
    ): WorkerWorkdayConfirmResult {
        val safeRowId = requireSafeUuid(rowId, "row_id")
        val payload = JSONObject().apply {
            put("row_id", safeRowId)
            val cleanNote = workerNote?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanNote != null) {
                put("worker_note", cleanNote.take(1000))
            }
        }
        val (_, json) = httpClient.postJson(
            path = "/api/worker/workday-check/confirm",
            bodyJson = payload
        )
        return parseWorkdayConfirmResult(json)
    }

    suspend fun submitWorkdayDispute(
        entryId: String,
        periodId: String,
        reasonCode: String,
        reasonText: String,
        expectedWorkdays: Double? = null,
        note: String? = null,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): WorkerDisputeSubmitResult {
        val safeEntryId = requireSafeUuid(entryId, "entry_id")
        val safePeriodId = requireSafeUuid(periodId, "period_id")
        val cleanReasonText = reasonText.trim()
        if (cleanReasonText.length < 5 || cleanReasonText.length > 1000) {
            throw PortalApiException(
                422,
                "APPROVAL_INPUT_INVALID",
                field = "reason_text",
                message = "Vui lòng mô tả cụ thể sai lệch ngày công (từ 5 đến 1000 ký tự)."
            )
        }
        if (expectedWorkdays != null && (!expectedWorkdays.isFinite() || expectedWorkdays < 0.0 || expectedWorkdays > 60.0)) {
            throw PortalApiException(
                422,
                "APPROVAL_INPUT_INVALID",
                field = "expected_workdays",
                message = "Số ngày công thực tế cần nằm trong khoảng 0 đến 60."
            )
        }
        val cleanIdemKey = requireSafeUuid(idempotencyKey, "idempotency_key")
        val payload = JSONObject().apply {
            put("entry_id", safeEntryId)
            put("period_id", safePeriodId)
            put("reason_code", reasonCode.trim().uppercase(Locale.ROOT).ifEmpty { "MISSING_WORKDAYS" })
            put("reason_text", cleanReasonText)
            put("expected_workdays", expectedWorkdays ?: JSONObject.NULL)
            put("note", note?.trim()?.takeIf { it.isNotEmpty() } ?: JSONObject.NULL)
            put("idempotency_key", cleanIdemKey)
        }
        val (_, json) = httpClient.postJson(
            path = "/api/worker/disputes",
            bodyJson = payload,
            extraHeaders = mapOf("Idempotency-Key" to cleanIdemKey)
        )
        return parseWorkdayDisputeResult(json)
    }

    suspend fun fetchPayslips(periodId: String? = null): WorkerPayslipList {
        val path = buildPayslipsPath(periodId)
        return try {
            val json = httpClient.getJson(path)
            parsePayslipList(json)
        } catch (e: PortalApiException) {
            if (e.statusCode == 404) {
                WorkerPayslipList(
                    worker = null,
                    periods = emptyList(),
                    items = emptyList(),
                    featureUnavailable = true
                )
            } else {
                throw e
            }
        }
    }

    suspend fun confirmPayslip(
        payslipRowId: String,
        workerNote: String? = null
    ): WorkerPayslipConfirmResult {
        val safeRowId = requireSafeUuid(payslipRowId, "payslip_row_id")
        val payload = JSONObject().apply {
            put("action", "CONFIRM")
            val cleanNote = workerNote?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanNote != null) {
                put("worker_note", cleanNote.take(1000))
            }
        }
        val (_, json) = httpClient.postJson(
            path = "/api/worker/payslips/$safeRowId/confirm",
            bodyJson = payload
        )
        return parsePayslipConfirmResult(json)
    }

    suspend fun disputePayslip(
        payslipRowId: String,
        reasonText: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): WorkerPayslipConfirmResult {
        val safeRowId = requireSafeUuid(payslipRowId, "payslip_row_id")
        val cleanReason = reasonText.trim()
        if (cleanReason.length < 5 || cleanReason.length > 1000) {
            throw PortalApiException(
                422,
                "WORKER_INVALID",
                field = "reason_text",
                message = "Vui lòng mô tả cụ thể khoản lương / khấu trừ chưa đúng (từ 5 đến 1000 ký tự)."
            )
        }
        val cleanKey = requireValidIdempotencyKey(idempotencyKey)
        val payload = JSONObject().apply {
            put("action", "DISPUTE")
            put("reason_text", cleanReason)
            put("idempotency_key", cleanKey)
        }
        val (_, json) = httpClient.postJson(
            path = "/api/worker/payslips/$safeRowId/confirm",
            bodyJson = payload,
            extraHeaders = mapOf("Idempotency-Key" to cleanKey)
        )
        return parsePayslipConfirmResult(json)
    }

    suspend fun fetchComplaints(
        status: String? = null,
        limit: Int = 20,
        offset: Int = 0
    ): WorkerComplaintsPage {
        val safeLimit = limit.coerceIn(1, 100)
        val safeOffset = offset.coerceAtLeast(0)
        val urlBuilder = "https://placeholder.local/api/worker/complaints"
            .toHttpUrlOrNull()!!
            .newBuilder()
            .addQueryParameter("limit", safeLimit.toString())
            .addQueryParameter("offset", safeOffset.toString())
        status?.trim()?.uppercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }?.let {
            urlBuilder.addQueryParameter("status", it)
        }
        val built = urlBuilder.build()
        val relative = buildString {
            append(built.encodedPath)
            built.encodedQuery?.let { q -> append('?').append(q) }
        }
        val json = httpClient.getJson(relative)
        return parseComplaintsPage(json, defaultLimit = safeLimit, defaultOffset = safeOffset)
    }

    suspend fun createComplaint(
        category: String,
        description: String,
        entryId: String? = null,
        photos: List<ComplaintPhotoUpload> = emptyList(),
        idempotencyKey: String = UUID.randomUUID().toString()
    ): WorkerComplaintCreateResult {
        val cleanKey = requireValidIdempotencyKey(idempotencyKey)
        val multipart = buildCreateComplaintMultipartBody(
            category = category,
            description = description,
            entryId = entryId,
            photos = photos,
            idempotencyKey = cleanKey
        )
        val json = httpClient.postMultipart(
            path = "/api/worker/complaints",
            multipartBody = multipart,
            step = "complaint_create",
            extraHeaders = mapOf("Idempotency-Key" to cleanKey)
        )
        return parseComplaintCreateResult(json)
    }

    suspend fun fetchComplaintDetail(complaintId: String): WorkerComplaintDetail {
        val safeId = requireSafePathSegment(complaintId, "complaint_id")
        val json = unwrapDataEnvelope(httpClient.getJson("/api/worker/complaints/$safeId"))
        val obj = json.optJSONObject("complaint")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu chi tiết khiếu nại.")
        return parseComplaintDetail(obj)
    }

    suspend fun appealComplaint(
        complaintId: String,
        reason: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): WorkerComplaintAppealResult {
        val safeId = requireSafePathSegment(complaintId, "complaint_id")
        val cleanKey = requireValidIdempotencyKey(idempotencyKey)
        val payload = buildAppealComplaintPayload(reason = reason, idempotencyKey = cleanKey)
        val (_, json) = httpClient.postJson(
            path = "/api/worker/complaints/$safeId/appeal",
            bodyJson = payload,
            extraHeaders = mapOf("Idempotency-Key" to cleanKey)
        )
        return parseComplaintAppealResult(json)
    }

    suspend fun postComplaintMessage(
        complaintId: String,
        body: String,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): WorkerComplaintMessagePostResult {
        val safeId = requireSafePathSegment(complaintId, "complaint_id")
        val trimmedBody = body.trim()
        if (trimmedBody.length !in 1..COMPLAINT_BODY_MAX_LEN) {
            throw PortalApiException(
                422,
                "WORKER_COMPLAINT_INVALID_INPUT",
                field = "body",
                message = "Nội dung phản hồi cần từ 1 đến $COMPLAINT_BODY_MAX_LEN ký tự."
            )
        }
        val cleanKey = requireValidIdempotencyKey(idempotencyKey)
        val payload = JSONObject().apply {
            put("body", trimmedBody)
            put("idempotency_key", cleanKey)
        }
        val (_, json) = httpClient.postJson(
            path = "/api/worker/complaints/$safeId/messages",
            bodyJson = payload,
            extraHeaders = mapOf("Idempotency-Key" to cleanKey)
        )
        return parseComplaintMessagePostResult(json)
    }

    suspend fun fetchComplaintPhotoBytes(complaintId: String, photoId: String): ByteArray {
        val safeComplaintId = requireSafePathSegment(complaintId, "complaint_id")
        val safePhotoId = requireSafePathSegment(photoId, "photo_id")
        return httpClient.getBytes("/api/worker/complaints/$safeComplaintId/photos/$safePhotoId")
    }

    suspend fun fetchReferrals(
        limit: Int = 30,
        offset: Int = 0
    ): WorkerReferralsPage {
        val safeLimit = limit.coerceIn(1, 100)
        val safeOffset = offset.coerceAtLeast(0)
        val json = httpClient.getJson("/api/worker/referrals?limit=$safeLimit&offset=$safeOffset")
        return parseReferralsPage(json, defaultLimit = safeLimit, defaultOffset = safeOffset)
    }

    suspend fun createReferral(
        candidateName: String,
        candidatePhone: String,
        briefId: String? = null,
        note: String? = null,
        idempotencyKey: String = UUID.randomUUID().toString()
    ): WorkerReferralCreateResult {
        val cleanKey = requireValidIdempotencyKey(idempotencyKey)
        val payload = buildCreateReferralPayload(
            candidateName = candidateName,
            candidatePhone = candidatePhone,
            briefId = briefId,
            note = note,
            idempotencyKey = cleanKey
        )
        val (_, json) = httpClient.postJson(
            path = "/api/worker/referrals",
            bodyJson = payload,
            extraHeaders = mapOf("Idempotency-Key" to cleanKey)
        )
        return parseReferralCreateResult(json)
    }

    companion object {
        private val JPEG_MEDIA_TYPE = "image/jpeg".toMediaType()
        private val ALLOWED_COMPLAINT_PHOTO_MIMES = setOf("image/jpeg", "image/png", "image/webp")
        private val SAFE_PATH_SEGMENT_PATTERN = Regex("^[A-Za-z0-9_-]{1,128}$")
        const val EXPIRED_PHOTO_NOTICE = "Ảnh chấm công chỉ hiển thị trong 60 ngày."
        const val MAX_COMPLAINT_PHOTOS = 10
        const val MAX_COMPLAINT_PHOTO_BYTES = 10 * 1024 * 1024
        const val COMPLAINT_DESCRIPTION_MIN_LEN = 10
        const val COMPLAINT_DESCRIPTION_MAX_LEN = 4000
        const val COMPLAINT_BODY_MAX_LEN = 4000
        const val COMPLAINT_APPEAL_REASON_MIN_LEN = 10
        const val COMPLAINT_APPEAL_REASON_MAX_LEN = 2000
        const val REFERRAL_NOTE_MAX_LEN = 1000
        const val SALARY_ADVANCE_FEATURE_PENDING_MSG = "Tính năng đang được kích hoạt trên hệ thống"
        private val SALARY_ADVANCE_MONTH_PATTERN = Regex("^\\d{4}-(0[1-9]|1[0-2])$")
        private val UUID_PATTERN = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

        private fun requireSafeUuid(raw: String, field: String): String {
            val clean = raw.trim().lowercase(Locale.ROOT)
            if (!UUID_PATTERN.matches(clean)) {
                throw PortalApiException(
                    400,
                    "INVALID_UUID_PARAM",
                    field = field,
                    message = "Mã định danh không hợp lệ."
                )
            }
            return clean
        }

        fun buildWorkdayCheckPath(periodId: String? = null): String {
            val cleanPeriod = periodId?.trim()?.takeIf { it.isNotEmpty() } ?: return "/api/worker/workday-check"
            return "/api/worker/workday-check?period_id=${requireSafeUuid(cleanPeriod, "period_id")}"
        }

        fun buildPayslipsPath(periodId: String? = null): String {
            val cleanPeriod = periodId?.trim()?.takeIf { it.isNotEmpty() } ?: return "/api/worker/payslips"
            return "/api/worker/payslips?period_id=${requireSafeUuid(cleanPeriod, "period_id")}"
        }

        fun formatWorkdayNumber(value: Double?): String {
            if (value == null || !value.isFinite()) return "—"
            val rounded = kotlin.math.round(value)
            return if (kotlin.math.abs(value - rounded) < 0.0001) {
                rounded.toLong().toString()
            } else {
                String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
            }
        }

        private fun parsePayrollIdentity(obj: JSONObject?): WorkerPayrollIdentity? {
            if (obj == null) return null
            val accountId = obj.optString("worker_account_id", "").trim()
            val displayName = obj.optString("display_name", "").trim()
            if (accountId.isEmpty() && displayName.isEmpty()) return null
            return WorkerPayrollIdentity(
                workerAccountId = accountId,
                workerId = obj.optNullableStr("worker_id"),
                workerCode = obj.optNullableStr("worker_code"),
                displayName = displayName
            )
        }

        private fun parsePayrollPeriods(arr: JSONArray?): List<WorkerPayrollPeriod> {
            if (arr == null) return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val p = arr.optJSONObject(i) ?: continue
                    val periodId = p.optString("period_id", "").trim()
                    if (periodId.isEmpty()) continue
                    add(
                        WorkerPayrollPeriod(
                            periodId = periodId,
                            periodCode = p.optString("period_code", "").trim(),
                            label = p.optString("label", "").trim().ifEmpty { p.optString("period_code", "").trim() },
                            defaultStartDate = p.optString("default_start_date", "").trim(),
                            defaultEndDate = p.optString("default_end_date", "").trim(),
                            status = p.optString("status", "OPEN").trim().uppercase(Locale.ROOT)
                        )
                    )
                }
            }
        }

        fun parseWorkdayCheckList(json: JSONObject): WorkerWorkdayCheckList {
            val root = if (json.optJSONObject("data") != null && !json.has("items")) {
                json.optJSONObject("data") ?: json
            } else {
                json
            }
            val worker = parsePayrollIdentity(root.optJSONObject("worker"))
            val periods = parsePayrollPeriods(root.optJSONArray("periods"))
            val itemsArr = root.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until itemsArr.length()) {
                    val it = itemsArr.optJSONObject(i) ?: continue
                    val rowId = it.optString("row_id", "").trim()
                    if (rowId.isEmpty()) continue
                    add(
                        WorkerWorkdayCheckItem(
                            rowId = rowId,
                            batchId = it.optString("batch_id", "").trim(),
                            periodId = it.optString("period_id", "").trim(),
                            periodCode = it.optString("period_code", "").trim(),
                            periodLabel = it.optString("period_label", "").trim().ifEmpty { it.optString("period_code", "").trim() },
                            projectId = it.optString("project_id", "").trim(),
                            projectName = it.optString("project_name", "").trim(),
                            entryId = it.optString("entry_id", "").trim(),
                            employeeCode = it.optString("employee_code", "").trim(),
                            totalWorkdays = it.optNullableDouble("total_workdays"),
                            hcWorkdays = it.optNullableDouble("hc_workdays"),
                            cnWorkdays = it.optNullableDouble("cn_workdays"),
                            holidayWorkdays = it.optNullableDouble("holiday_workdays"),
                            prevMonthWorkdays = it.optNullableDouble("prev_month_workdays"),
                            totalHours = it.optNullableDouble("total_hours"),
                            matchTier = it.optString("match_tier", "AUTO_DETERMINISTIC").trim().uppercase(Locale.ROOT),
                            publishedAt = it.optNullableStr("published_at"),
                            checkOpenedAt = it.optNullableStr("check_opened_at"),
                            checkDeadlineAt = it.optNullableStr("check_deadline_at"),
                            workdayFinalizedAt = it.optNullableStr("workday_finalized_at"),
                            checkWindowDays = it.optInt("check_window_days", 0).coerceAtLeast(0),
                            checkWindowStatus = it.optString("check_window_status", "OPEN").trim().uppercase(Locale.ROOT),
                            confirmationState = it.optNullableStr("confirmation_state")?.uppercase(Locale.ROOT),
                            confirmedAt = it.optNullableStr("confirmed_at"),
                            workerNote = it.optNullableStr("worker_note"),
                            disputeRequestId = it.optNullableStr("dispute_request_id"),
                            disputeRequestCode = it.optNullableStr("dispute_request_code"),
                            disputeStatus = it.optNullableStr("dispute_status")?.uppercase(Locale.ROOT),
                            canConfirm = it.optBoolean("can_confirm", false),
                            canDispute = it.optBoolean("can_dispute", false)
                        )
                    )
                }
            }
            return WorkerWorkdayCheckList(
                worker = worker,
                periods = periods,
                items = items
            )
        }

        fun parseWorkdayConfirmResult(json: JSONObject): WorkerWorkdayConfirmResult {
            val root = if (json.optJSONObject("data") != null && !json.has("confirmation")) {
                json.optJSONObject("data") ?: json
            } else {
                json
            }
            val conf = root.optJSONObject("confirmation")
                ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu kết quả xác nhận công.")
            return WorkerWorkdayConfirmResult(
                confirmationId = conf.optString("confirmation_id", "").trim(),
                rowId = conf.optString("row_id", "").trim(),
                periodId = conf.optString("period_id", "").trim(),
                projectId = conf.optString("project_id", "").trim(),
                confirmationState = conf.optString("confirmation_state", "CONFIRMED_BY_WORKER").trim().uppercase(Locale.ROOT),
                confirmedAt = conf.optString("confirmed_at", "").trim(),
                workerNote = conf.optNullableStr("worker_note"),
                alreadyConfirmed = root.optBoolean("already_confirmed", false)
            )
        }

        fun parseWorkdayDisputeResult(json: JSONObject): WorkerDisputeSubmitResult {
            val dataObj = json.optJSONObject("data") ?: json
            val disputeObj = dataObj.optJSONObject("dispute") ?: dataObj
            return WorkerDisputeSubmitResult(
                requestId = disputeObj.optString("request_id", "").trim(),
                requestCode = disputeObj.optString("request_code", "").trim(),
                status = disputeObj.optString("status", "OPEN").trim().uppercase(Locale.ROOT),
                projectId = disputeObj.optNullableStr("project_id"),
                periodId = disputeObj.optNullableStr("period_id")
            )
        }

        fun parsePayslipList(json: JSONObject): WorkerPayslipList {
            val root = if (json.optJSONObject("data") != null && !json.has("items")) {
                json.optJSONObject("data") ?: json
            } else {
                json
            }
            val worker = parsePayrollIdentity(root.optJSONObject("worker"))
            val periods = parsePayrollPeriods(root.optJSONArray("periods"))
            val itemsArr = root.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until itemsArr.length()) {
                    val it = itemsArr.optJSONObject(i) ?: continue
                    val rowId = it.optString("payslip_row_id", "").trim()
                    if (rowId.isEmpty()) continue
                    add(
                        WorkerPayslipItem(
                            payslipRowId = rowId,
                            payslipBatchId = it.optString("payslip_batch_id", "").trim(),
                            periodId = it.optString("period_id", "").trim(),
                            periodCode = it.optString("period_code", "").trim(),
                            periodLabel = it.optString("period_label", "").trim().ifEmpty { it.optString("period_code", "").trim() },
                            projectId = it.optString("project_id", "").trim(),
                            projectName = it.optString("project_name", "").trim(),
                            entryId = it.optString("entry_id", "").trim(),
                            employeeCode = it.optString("employee_code", "").trim(),
                            totalWorkdays = it.optNullableDouble("total_workdays"),
                            baseSalaryVnd = it.optAmountString("base_salary_vnd"),
                            overtimeSalaryVnd = it.optAmountString("overtime_salary_vnd"),
                            allowanceBonusVnd = it.optAmountString("allowance_bonus_vnd"),
                            grossIncomeVnd = it.optAmountString("gross_income_vnd"),
                            advanceDeductionVnd = it.optAmountString("advance_deduction_vnd"),
                            systemAdvanceDeductionVnd = it.optAmountString("system_advance_deduction_vnd"),
                            otherDeductionVnd = it.optAmountString("other_deduction_vnd"),
                            netPayVnd = it.optAmountString("net_pay_vnd"),
                            paymentStatus = it.optString("payment_status", "UNPAID").trim().uppercase(Locale.ROOT),
                            publishedAt = it.optNullableStr("published_at"),
                            paidAt = it.optNullableStr("paid_at"),
                            confirmationState = it.optNullableStr("confirmation_state")?.uppercase(Locale.ROOT),
                            confirmedAt = it.optNullableStr("confirmed_at"),
                            workerNote = it.optNullableStr("worker_note"),
                            disputeRequestId = it.optNullableStr("dispute_request_id"),
                            disputeRequestCode = it.optNullableStr("dispute_request_code"),
                            disputeStatus = it.optNullableStr("dispute_status")?.uppercase(Locale.ROOT),
                            canConfirm = it.optBoolean("can_confirm", false),
                            canDispute = it.optBoolean("can_dispute", false)
                        )
                    )
                }
            }
            return WorkerPayslipList(
                worker = worker,
                periods = periods,
                items = items
            )
        }

        fun parsePayslipConfirmResult(json: JSONObject): WorkerPayslipConfirmResult {
            val root = if (json.optJSONObject("data") != null && !json.has("confirmation")) {
                json.optJSONObject("data") ?: json
            } else {
                json
            }
            val conf = root.optJSONObject("confirmation")
                ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu kết quả xác nhận phiếu lương.")
            val disputeObj = root.optJSONObject("dispute")
            val dispute = disputeObj?.let { d ->
                WorkerDisputeSubmitResult(
                    requestId = d.optString("request_id", "").trim(),
                    requestCode = d.optString("request_code", "").trim(),
                    status = d.optString("status", "OPEN").trim().uppercase(Locale.ROOT),
                    projectId = d.optNullableStr("project_id"),
                    periodId = d.optNullableStr("period_id")
                )
            }
            return WorkerPayslipConfirmResult(
                confirmationId = conf.optString("confirmation_id", "").trim(),
                payslipRowId = conf.optString("payslip_row_id", "").trim(),
                periodId = conf.optString("period_id", "").trim(),
                projectId = conf.optString("project_id", "").trim(),
                confirmationState = conf.optString("confirmation_state", "CONFIRMED_BY_WORKER").trim().uppercase(Locale.ROOT),
                confirmedAt = conf.optString("confirmed_at", "").trim(),
                disputeRequestId = conf.optNullableStr("dispute_request_id"),
                workerNote = conf.optNullableStr("worker_note"),
                alreadyConfirmed = root.optBoolean("already_confirmed", false),
                dispute = dispute
            )
        }

        private fun normalizeSalaryAdvanceMonthParam(month: String?): String? {
            val clean = month?.trim().orEmpty()
            if (clean.isEmpty() || clean.equals("ALL", ignoreCase = true)) return null
            if (!SALARY_ADVANCE_MONTH_PATTERN.matches(clean)) {
                throw PortalApiException(
                    400,
                    "INVALID_MONTH_FILTER",
                    field = "month",
                    message = "Tháng lọc không hợp lệ (định dạng YYYY-MM)."
                )
            }
            return clean
        }

        fun buildSalaryAdvancesPath(
            month: String? = null,
            page: Int = 1,
            pageSize: Int = 25
        ): String {
            val safePage = page.coerceIn(1, 1000)
            val safeSize = pageSize.coerceIn(1, 100)
            val normalizedMonth = normalizeSalaryAdvanceMonthParam(month)
            return buildString {
                append("/api/worker/salary-advances?page=")
                append(safePage)
                append("&page_size=")
                append(safeSize)
                if (normalizedMonth != null) {
                    append("&month=")
                    append(normalizedMonth)
                }
            }
        }

        fun buildSalaryAdvanceEvidencePhotoPath(requestId: String, version: Int): String {
            val safeRequestId = requireSafePathSegment(requestId, "request_id")
            if (version < 1) {
                throw PortalApiException(
                    400,
                    "INVALID_EVIDENCE_VERSION",
                    field = "version",
                    message = "Phiên bản ảnh bằng chứng không hợp lệ."
                )
            }
            return "/api/worker/salary-advances/$safeRequestId/evidence/$version/preview"
        }

        fun formatSalaryAdvanceMonthLabel(yearMonth: String): String {
            val clean = yearMonth.trim()
            if (!SALARY_ADVANCE_MONTH_PATTERN.matches(clean)) return clean
            val year = clean.substring(0, 4)
            val month = clean.substring(5, 7)
            return "Tháng $month/$year"
        }

        fun resolveSalaryAdvanceStatusBadge(item: WorkerSalaryAdvanceItem): SalaryAdvanceStatusBadge {
            val state = item.requestState.trim().uppercase(Locale.ROOT)
            return when {
                item.isDisbursed -> SalaryAdvanceStatusBadge("Đã nhận tiền", SalaryAdvanceBadgeTone.SUCCESS)
                state == "APPROVED" -> SalaryAdvanceStatusBadge("Đã duyệt · Chờ chi", SalaryAdvanceBadgeTone.INFO)
                state == "OPEN" || state == "NEEDS_INFO" -> SalaryAdvanceStatusBadge("Đang xử lý", SalaryAdvanceBadgeTone.WARNING)
                state == "REJECTED" -> SalaryAdvanceStatusBadge("Không được duyệt", SalaryAdvanceBadgeTone.ERROR)
                state == "HANDLED_EXTERNALLY" -> SalaryAdvanceStatusBadge("Xử lý ngoài hệ thống", SalaryAdvanceBadgeTone.NEUTRAL)
                else -> SalaryAdvanceStatusBadge("Đang cập nhật", SalaryAdvanceBadgeTone.NEUTRAL)
            }
        }

        fun formatSalaryAdvancePaymentMethodVi(paymentMethod: String?): String =
            if (paymentMethod?.trim()?.uppercase(Locale.ROOT) == "BANK_TRANSFER") {
                "Chuyển khoản"
            } else {
                "Tiền mặt"
            }

        fun formatSalaryAdvanceEvidenceKindVi(evidenceKind: String?): String =
            if (evidenceKind?.trim()?.uppercase(Locale.ROOT) == "BANK_TRANSFER_RECEIPT") {
                "Bill chuyển khoản"
            } else {
                "Ảnh nhận tiền mặt"
            }

        fun formatVnd(raw: String?): String {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return "0 ₫"
            val normalizedDecimal = runCatching {
                java.math.BigDecimal(trimmed).setScale(0, java.math.RoundingMode.HALF_UP).toPlainString()
            }.getOrNull() ?: return "0 ₫"
            val negative = normalizedDecimal.startsWith("-")
            val unsigned = normalizedDecimal.removePrefix("-").removePrefix("+").trimStart('0').ifEmpty { "0" }
            if (unsigned == "0") return "0 ₫"
            val sb = StringBuilder()
            val len = unsigned.length
            for (i in 0 until len) {
                if (i > 0 && (len - i) % 3 == 0) {
                    sb.append('.')
                }
                sb.append(unsigned[i])
            }
            return if (negative) "-$sb ₫" else "$sb ₫"
        }

        fun parseSalaryAdvancesPage(
            json: JSONObject,
            defaultPage: Int = 1,
            defaultPageSize: Int = 25
        ): WorkerSalaryAdvancePage {
            val root = if (json.optJSONObject("data") != null && !json.has("items") && !json.has("summary")) {
                json.optJSONObject("data") ?: json
            } else {
                json
            }
            val monthsArr = root.optJSONArray("available_months") ?: JSONArray()
            val availableMonths = buildList {
                for (i in 0 until monthsArr.length()) {
                    val raw = monthsArr.optString(i, "").trim()
                    if (SALARY_ADVANCE_MONTH_PATTERN.matches(raw) && raw !in this) {
                        add(raw)
                    }
                }
            }
            val summaryObj = root.optJSONObject("summary")
            val summary = WorkerSalaryAdvanceSummary(
                totalCount = summaryObj?.optInt("total_count", 0)?.coerceAtLeast(0) ?: 0,
                approvedCount = summaryObj?.optInt("approved_count", 0)?.coerceAtLeast(0) ?: 0,
                approvedAmountVnd = summaryObj.optAmountString("approved_amount_vnd"),
                disbursedCount = summaryObj?.optInt("disbursed_count", 0)?.coerceAtLeast(0) ?: 0,
                disbursedAmountVnd = summaryObj.optAmountString("disbursed_amount_vnd"),
                pendingCount = summaryObj?.optInt("pending_count", 0)?.coerceAtLeast(0) ?: 0,
                thisMonthAmountVnd = summaryObj.optAmountString("this_month_amount_vnd")
            )
            val itemsArr = root.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until itemsArr.length()) {
                    val obj = itemsArr.optJSONObject(i) ?: continue
                    val requestId = obj.optString("request_id", "").trim()
                    val photosArr = obj.optJSONArray("evidence_photos") ?: JSONArray()
                    val photos = buildList {
                        for (pIdx in 0 until photosArr.length()) {
                            val p = photosArr.optJSONObject(pIdx) ?: continue
                            val version = p.optInt("version", 0)
                            if (version < 1) continue
                            val defaultPreviewUrl = if (requestId.isNotEmpty() && SAFE_PATH_SEGMENT_PATTERN.matches(requestId)) {
                                "/api/worker/salary-advances/$requestId/evidence/$version/preview"
                            } else {
                                ""
                            }
                            add(
                                WorkerSalaryAdvanceEvidencePhoto(
                                    version = version,
                                    evidenceKind = p.optString("evidence_kind", "CASH_HANDOVER_PHOTO")
                                        .trim().uppercase(Locale.ROOT),
                                    mimeType = p.optString("mime_type", "image/jpeg").trim(),
                                    sizeBytes = p.optLong("size_bytes", 0L).coerceAtLeast(0L),
                                    uploadedAt = p.optNullableStr("uploaded_at"),
                                    previewUrl = p.optNullableStr("preview_url") ?: defaultPreviewUrl
                                )
                            )
                        }
                    }.sortedBy { it.version }
                    add(
                        WorkerSalaryAdvanceItem(
                            requestId = requestId,
                            voucherCode = obj.optString("voucher_code", "").trim(),
                            workerEntryId = obj.optString("worker_entry_id", "").trim(),
                            employeeCode = obj.optString("employee_code", "").trim(),
                            projectId = obj.optString("project_id", "").trim(),
                            projectName = obj.optString("project_name", "").trim(),
                            requestedAmountVnd = obj.optAmountString("requested_amount_vnd"),
                            paymentMethod = obj.optString("payment_method", "CASH")
                                .trim().uppercase(Locale.ROOT),
                            requestState = obj.optString("request_state", "OPEN")
                                .trim().uppercase(Locale.ROOT),
                            evidenceReviewState = obj.optNullableStr("evidence_review_state")
                                ?.uppercase(Locale.ROOT),
                            isDisbursed = obj.optBoolean("is_disbursed", false),
                            disbursedAt = obj.optNullableStr("disbursed_at"),
                            decidedAt = obj.optNullableStr("decided_at"),
                            createdAt = obj.optString("created_at", "").trim(),
                            effectiveDate = obj.optNullableStr("effective_date"),
                            evidencePhotos = photos
                        )
                    )
                }
            }
            val parsedTotal = root.optInt("total", items.size).coerceAtLeast(0)
            return WorkerSalaryAdvancePage(
                workerAccountId = root.optString("worker_account_id", "").trim(),
                page = root.optInt("page", defaultPage).coerceAtLeast(1),
                pageSize = root.optInt("page_size", defaultPageSize).coerceAtLeast(1),
                total = parsedTotal,
                month = root.optNullableStr("month")?.takeIf { SALARY_ADVANCE_MONTH_PATTERN.matches(it) },
                availableMonths = availableMonths,
                summary = if (summaryObj != null) summary else summary.copy(totalCount = parsedTotal),
                items = items
            )
        }

        private fun requireSafePathSegment(raw: String, field: String): String {
            val clean = raw.trim()
            if (!SAFE_PATH_SEGMENT_PATTERN.matches(clean)) {
                throw PortalApiException(
                    400,
                    "INVALID_PATH_PARAM",
                    field = field,
                    message = "Mã định danh không hợp lệ."
                )
            }
            return clean
        }

        private fun requireValidIdempotencyKey(raw: String): String {
            val clean = raw.trim()
            if (clean.length !in 16..128) {
                throw PortalApiException(
                    400,
                    "INVALID_IDEMPOTENCY_KEY",
                    message = "Khóa phiên gửi yêu cầu không hợp lệ. Vui lòng thử lại."
                )
            }
            return clean
        }

        fun buildCreateComplaintMultipartBody(
            category: String,
            description: String,
            entryId: String? = null,
            photos: List<ComplaintPhotoUpload> = emptyList(),
            idempotencyKey: String = UUID.randomUUID().toString()
        ): MultipartBody {
            val normalizedCategory = category.trim().uppercase(Locale.ROOT)
            if (!WorkerComplaintCategory.isCreatableWire(normalizedCategory)) {
                throw PortalApiException(
                    422,
                    "WORKER_COMPLAINT_INVALID_INPUT",
                    field = "category",
                    message = "Loại khiếu nại không hợp lệ. Vui lòng chọn một trong 4 nhóm khiếu nại."
                )
            }
            val trimmedDescription = description.trim()
            if (trimmedDescription.length !in COMPLAINT_DESCRIPTION_MIN_LEN..COMPLAINT_DESCRIPTION_MAX_LEN) {
                throw PortalApiException(
                    422,
                    "WORKER_COMPLAINT_INVALID_INPUT",
                    field = "description",
                    message = "Nội dung khiếu nại cần từ $COMPLAINT_DESCRIPTION_MIN_LEN đến $COMPLAINT_DESCRIPTION_MAX_LEN ký tự."
                )
            }
            if (photos.size > MAX_COMPLAINT_PHOTOS) {
                throw PortalApiException(
                    400,
                    "WORKER_COMPLAINT_TOO_MANY_PHOTOS",
                    field = "photos",
                    message = "Chỉ được đính kèm tối đa $MAX_COMPLAINT_PHOTOS ảnh bằng chứng cho mỗi khiếu nại."
                )
            }
            val cleanKey = requireValidIdempotencyKey(idempotencyKey)

            val builder = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("category", normalizedCategory)
                .addFormDataPart("description", trimmedDescription)
                .addFormDataPart("idempotency_key", cleanKey)

            entryId?.trim()?.takeIf { it.isNotEmpty() }?.let { cleanEntryId ->
                builder.addFormDataPart("entry_id", cleanEntryId)
            }

            photos.forEachIndexed { idx, photo ->
                val normalizedMime = photo.mimeType.trim().lowercase(Locale.ROOT)
                if (normalizedMime !in ALLOWED_COMPLAINT_PHOTO_MIMES) {
                    throw PortalApiException(
                        400,
                        "WORKER_COMPLAINT_PHOTO_INVALID",
                        field = "photos",
                        message = "Định dạng ảnh bằng chứng không hợp lệ. Chỉ hỗ trợ JPEG, PNG hoặc WebP."
                    )
                }
                if (photo.bytes.isEmpty() || photo.bytes.size > MAX_COMPLAINT_PHOTO_BYTES) {
                    throw PortalApiException(
                        413,
                        "WORKER_COMPLAINT_PHOTO_TOO_LARGE",
                        field = "photos",
                        message = "Ảnh bằng chứng phải lớn hơn 0 byte và không vượt quá 10 MB."
                    )
                }
                val safeFileName = photo.fileName.trim()
                    .replace(Regex("[^A-Za-z0-9._-]"), "_")
                    .ifEmpty { "complaint_photo_${idx + 1}.jpg" }
                builder.addFormDataPart(
                    "photos",
                    safeFileName,
                    photo.bytes.toRequestBody(normalizedMime.toMediaType())
                )
            }
            return builder.build()
        }

        fun buildAppealComplaintPayload(
            reason: String,
            idempotencyKey: String = UUID.randomUUID().toString()
        ): JSONObject {
            val trimmedReason = reason.trim()
            if (trimmedReason.length !in COMPLAINT_APPEAL_REASON_MIN_LEN..COMPLAINT_APPEAL_REASON_MAX_LEN) {
                throw PortalApiException(
                    422,
                    "WORKER_COMPLAINT_INVALID_INPUT",
                    field = "reason",
                    message = "Lý do gửi lên Ban Giám đốc cần từ $COMPLAINT_APPEAL_REASON_MIN_LEN đến $COMPLAINT_APPEAL_REASON_MAX_LEN ký tự."
                )
            }
            val cleanKey = requireValidIdempotencyKey(idempotencyKey)
            return JSONObject().apply {
                put("reason", trimmedReason)
                put("idempotency_key", cleanKey)
            }
        }

        fun buildCreateReferralPayload(
            candidateName: String,
            candidatePhone: String,
            briefId: String? = null,
            note: String? = null,
            idempotencyKey: String = UUID.randomUUID().toString()
        ): JSONObject {
            val normalizedName = PublicJobsContract.normalizeApplicantName(candidateName)
                ?: throw PortalApiException(
                    422,
                    "WORKER_REFERRAL_INVALID_INPUT",
                    field = "candidate_name",
                    message = "Họ tên bạn bè cần từ 2 đến 120 ký tự và không chứa ký tự điều khiển."
                )
            val normalizedPhone = PublicJobsContract.normalizeVietnamPhone(candidatePhone)
                ?: throw PortalApiException(
                    422,
                    "WORKER_REFERRAL_INVALID_INPUT",
                    field = "candidate_phone",
                    message = "Số điện thoại Việt Nam chưa hợp lệ (VD: 0912345678 hoặc +84912345678)."
                )
            val trimmedNote = note?.trim()?.takeIf { it.isNotEmpty() }
            if (trimmedNote != null && trimmedNote.length > REFERRAL_NOTE_MAX_LEN) {
                throw PortalApiException(
                    422,
                    "WORKER_REFERRAL_INVALID_INPUT",
                    field = "note",
                    message = "Ghi chú không được vượt quá $REFERRAL_NOTE_MAX_LEN ký tự."
                )
            }
            val cleanKey = requireValidIdempotencyKey(idempotencyKey)
            val cleanBriefId = briefId?.trim()?.takeIf { it.isNotEmpty() }
            return JSONObject().apply {
                put("candidate_name", normalizedName)
                put("candidate_phone", normalizedPhone)
                put("brief_id", cleanBriefId ?: JSONObject.NULL)
                if (trimmedNote != null) {
                    put("note", trimmedNote)
                }
                put("idempotency_key", cleanKey)
            }
        }

        private fun unwrapDataEnvelope(json: JSONObject): JSONObject {
            val dataObj = json.optJSONObject("data")
            return if (dataObj != null && (json.has("ok") || (!json.has("complaint") && !json.has("items") && !json.has("message")))) {
                dataObj
            } else {
                json
            }
        }

        private fun parseContactPerson(obj: JSONObject): ComplaintContactPerson? {
            val displayName = obj.optString("display_name", "").trim()
            if (displayName.isEmpty()) return null
            return ComplaintContactPerson(
                displayName = displayName,
                roleLabel = obj.optNullableStr("role_label") ?: "Nhân sự / Ban Điều hành",
                phone = obj.optNullableStr("phone")
            )
        }

        fun parseComplaintsPage(
            json: JSONObject,
            defaultLimit: Int = 20,
            defaultOffset: Int = 0
        ): WorkerComplaintsPage {
            val root = unwrapDataEnvelope(json)
            val countsObj = root.optJSONObject("counts")
            val itemsArr = root.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until itemsArr.length()) {
                    val obj = itemsArr.optJSONObject(i) ?: continue
                    add(
                        WorkerComplaintSummary(
                            complaintId = obj.optString("complaint_id", ""),
                            complaintCode = obj.optString("complaint_code", ""),
                            category = obj.optString("category", WorkerComplaintCategory.OTHER.wireValue)
                                .trim().uppercase(Locale.ROOT),
                            isConfidentialToPm = obj.optBoolean("is_confidential_to_pm", false),
                            routingTier = obj.optString("routing_tier", WorkerComplaintStatusContract.ROUTING_PROJECT_AND_HR)
                                .trim().uppercase(Locale.ROOT),
                            title = obj.optString("title", "").trim(),
                            status = obj.optString("status", WorkerComplaintStatusContract.OPEN)
                                .trim().uppercase(Locale.ROOT),
                            entryId = obj.optNullableStr("entry_id"),
                            projectId = obj.optNullableStr("project_id"),
                            projectName = obj.optNullableStr("project_name"),
                            photoCount = obj.optInt("photo_count", 0).coerceAtLeast(0),
                            messageCount = obj.optInt("message_count", 0).coerceAtLeast(0),
                            resolutionSummary = obj.optNullableStr("resolution_summary"),
                            version = obj.optInt("version", 1),
                            createdAt = obj.optString("created_at", ""),
                            updatedAt = obj.optString("updated_at", ""),
                            resolvedAt = obj.optNullableStr("resolved_at"),
                            assignedHandlerName = obj.optNullableStr("assigned_handler_name"),
                            appealedAt = obj.optNullableStr("appealed_at"),
                            appealCount = obj.optInt("appeal_count", 0).coerceAtLeast(0),
                            canAppeal = obj.optBoolean("can_appeal", false)
                        )
                    )
                }
            }
            val episodesArr = root.optJSONArray("episodes") ?: JSONArray()
            val episodes = buildList {
                for (i in 0 until episodesArr.length()) {
                    val ep = episodesArr.optJSONObject(i) ?: continue
                    val entryId = ep.optString("entry_id", "").trim()
                    if (entryId.isEmpty()) continue
                    add(
                        WorkerComplaintEpisodeOption(
                            entryId = entryId,
                            employeeCode = ep.optString("employee_code", "").trim(),
                            projectId = ep.optString("project_id", "").trim(),
                            projectName = ep.optString("project_name", "").trim(),
                            firstWorkDate = ep.optString("first_work_date", "").trim(),
                            employmentStatus = ep.optString("employment_status", "").trim().uppercase(Locale.ROOT)
                        )
                    )
                }
            }
            val total = root.optInt("total", items.size).coerceAtLeast(0)
            return WorkerComplaintsPage(
                workerAccountId = root.optString("worker_account_id", ""),
                total = total,
                limit = root.optInt("limit", defaultLimit).coerceAtLeast(1),
                offset = root.optInt("offset", defaultOffset).coerceAtLeast(0),
                counts = WorkerComplaintCounts(
                    total = countsObj?.optInt("total", total) ?: total,
                    open = countsObj?.optInt("open", 0) ?: 0,
                    inProgress = countsObj?.optInt("in_progress", 0) ?: 0,
                    resolved = countsObj?.optInt("resolved", 0) ?: 0,
                    rejected = countsObj?.optInt("rejected", 0) ?: 0
                ),
                items = items,
                episodes = episodes
            )
        }

        fun parseComplaintCreateResult(json: JSONObject): WorkerComplaintCreateResult {
            val root = unwrapDataEnvelope(json)
            val complaintObj = root.optJSONObject("complaint")
                ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu thông tin khiếu nại vừa tạo.")
            return WorkerComplaintCreateResult(
                idempotentReplay = root.optBoolean("idempotent_replay", false),
                complaint = parseComplaintDetail(complaintObj)
            )
        }

        fun parseComplaintAppealResult(json: JSONObject): WorkerComplaintAppealResult {
            val root = unwrapDataEnvelope(json)
            val complaintObj = root.optJSONObject("complaint")
                ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu thông tin khiếu nại sau khi gửi Ban Giám đốc.")
            return WorkerComplaintAppealResult(
                idempotentReplay = root.optBoolean("idempotent_replay", false),
                complaint = parseComplaintDetail(complaintObj)
            )
        }

        fun parseComplaintDetail(obj: JSONObject): WorkerComplaintDetail {
            val photosArr = obj.optJSONArray("photos") ?: JSONArray()
            val photos = buildList {
                for (i in 0 until photosArr.length()) {
                    val p = photosArr.optJSONObject(i) ?: continue
                    val photoId = p.optString("photo_id", "").trim()
                    if (photoId.isEmpty()) continue
                    add(
                        WorkerComplaintPhoto(
                            photoId = photoId,
                            sortOrder = p.optInt("sort_order", i + 1),
                            mimeType = p.optString("mime_type", "image/jpeg").trim(),
                            sizeBytes = p.optLong("size_bytes", 0L).coerceAtLeast(0L),
                            url = p.optString("url", "").trim(),
                            createdAt = p.optString("created_at", "")
                        )
                    )
                }
            }.sortedBy { it.sortOrder }

            val messagesArr = obj.optJSONArray("messages") ?: JSONArray()
            val messages = buildList {
                for (i in 0 until messagesArr.length()) {
                    val m = messagesArr.optJSONObject(i) ?: continue
                    val visibility = m.optString("visibility", "PUBLIC").trim().uppercase(Locale.ROOT)
                    if (visibility == "INTERNAL_ONLY") continue
                    val msg = parseComplaintMessage(m)
                    if (msg.messageId.isNotEmpty() || msg.body.isNotEmpty()) {
                        add(msg)
                    }
                }
            }

            val isConfidentialToPm = obj.optBoolean("is_confidential_to_pm", false)
            val routingTier = obj.optString("routing_tier", WorkerComplaintStatusContract.ROUTING_PROJECT_AND_HR)
                .trim().uppercase(Locale.ROOT)
            val appealedAt = obj.optNullableStr("appealed_at")
            val hideProjectManagers = isConfidentialToPm ||
                routingTier == WorkerComplaintStatusContract.ROUTING_HR_BOD_ONLY ||
                appealedAt != null

            val pmArr = obj.optJSONArray("project_managers") ?: JSONArray()
            val projectManagers = if (hideProjectManagers) {
                emptyList()
            } else {
                buildList {
                    for (i in 0 until pmArr.length()) {
                        val pmObj = pmArr.optJSONObject(i) ?: continue
                        parseContactPerson(pmObj)?.let(::add)
                    }
                }
            }

            return WorkerComplaintDetail(
                complaintId = obj.optString("complaint_id", ""),
                complaintCode = obj.optString("complaint_code", ""),
                category = obj.optString("category", WorkerComplaintCategory.OTHER.wireValue)
                    .trim().uppercase(Locale.ROOT),
                isConfidentialToPm = isConfidentialToPm,
                routingTier = routingTier,
                title = obj.optString("title", "").trim(),
                description = obj.optString("description", "").trim(),
                status = obj.optString("status", WorkerComplaintStatusContract.OPEN)
                    .trim().uppercase(Locale.ROOT),
                entryId = obj.optNullableStr("entry_id"),
                projectId = obj.optNullableStr("project_id"),
                projectName = obj.optNullableStr("project_name"),
                resolutionSummary = obj.optNullableStr("resolution_summary"),
                version = obj.optInt("version", 1),
                createdAt = obj.optString("created_at", ""),
                updatedAt = obj.optString("updated_at", ""),
                resolvedAt = obj.optNullableStr("resolved_at"),
                photos = photos,
                messages = messages,
                hotlinePhone = obj.optNullableStr("hotline_phone") ?: HrpCompanyProfileData.BOD_HOTLINE_DISPLAY,
                hotlineTel = obj.optNullableStr("hotline_tel") ?: HrpCompanyProfileData.BOD_HOTLINE_DIGITS,
                recipientsSummary = obj.optNullableStr("recipients_summary"),
                projectManagers = projectManagers,
                assignedHandler = obj.optJSONObject("assigned_handler")?.let(::parseContactPerson),
                resolvedByHandler = obj.optJSONObject("resolved_by_handler")?.let(::parseContactPerson),
                canAppeal = obj.optBoolean("can_appeal", false),
                appealCount = obj.optInt("appeal_count", 0).coerceAtLeast(0),
                appealedAt = appealedAt,
                appealReason = obj.optNullableStr("appeal_reason")
            )
        }

        fun parseComplaintMessagePostResult(json: JSONObject): WorkerComplaintMessagePostResult {
            val root = unwrapDataEnvelope(json)
            val msgObj = root.optJSONObject("message")
                ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu nội dung phản hồi từ máy chủ.")
            return WorkerComplaintMessagePostResult(
                idempotentReplay = root.optBoolean("idempotent_replay", false),
                message = parseComplaintMessage(msgObj)
            )
        }

        private fun parseComplaintMessage(obj: JSONObject): WorkerComplaintMessage {
            val senderKind = obj.optString("sender_kind", "STAFF").trim().uppercase(Locale.ROOT)
            val defaultLabel = if (senderKind == "WORKER") "Bạn" else "Nhân sự / Ban Điều hành"
            return WorkerComplaintMessage(
                messageId = obj.optString("message_id", "").trim(),
                senderKind = senderKind,
                senderDisplayLabel = obj.optNullableStr("sender_display_label") ?: defaultLabel,
                visibility = obj.optString("visibility", "PUBLIC").trim().uppercase(Locale.ROOT),
                body = obj.optString("body", "").trim(),
                createdAt = obj.optString("created_at", ""),
                senderRoleLabel = obj.optNullableStr("sender_role_label"),
                senderPhone = obj.optNullableStr("sender_phone")
            )
        }

        fun parseReferralsPage(
            json: JSONObject,
            defaultLimit: Int = 30,
            defaultOffset: Int = 0
        ): WorkerReferralsPage {
            val countsObj = json.optJSONObject("counts")
            val itemsArr = json.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until itemsArr.length()) {
                    val obj = itemsArr.optJSONObject(i) ?: continue
                    add(parseReferralItem(obj))
                }
            }
            val jobsArr = json.optJSONArray("active_jobs") ?: JSONArray()
            val activeJobs = buildList {
                for (i in 0 until jobsArr.length()) {
                    val j = jobsArr.optJSONObject(i) ?: continue
                    val briefId = j.optString("brief_id", "").trim()
                    if (briefId.isEmpty()) continue
                    add(
                        WorkerReferralActiveJob(
                            briefId = briefId,
                            publicSlug = j.optString("public_slug", "").trim(),
                            jobTitle = j.optString("job_title", "").trim(),
                            projectId = j.optNullableStr("project_id"),
                            projectName = j.optNullableStr("project_name")
                        )
                    )
                }
            }
            val total = json.optInt("total", items.size).coerceAtLeast(0)
            return WorkerReferralsPage(
                workerAccountId = json.optString("worker_account_id", ""),
                referralCode = json.optString("referral_code", "").trim(),
                shareBaseUrl = json.optNullableStr("share_base_url") ?: HrpCompanyProfileData.profile.website,
                counts = WorkerReferralCounts(
                    total = countsObj?.optInt("total", total) ?: total,
                    submitted = countsObj?.optInt("submitted", 0) ?: 0,
                    contacting = countsObj?.optInt("contacting", 0) ?: 0,
                    hired = countsObj?.optInt("hired", 0) ?: 0,
                    notEligible = countsObj?.optInt("not_eligible", 0) ?: 0
                ),
                total = total,
                limit = json.optInt("limit", defaultLimit).coerceAtLeast(1),
                offset = json.optInt("offset", defaultOffset).coerceAtLeast(0),
                items = items,
                activeJobs = activeJobs
            )
        }

        fun parseReferralCreateResult(json: JSONObject): WorkerReferralCreateResult {
            val refObj = json.optJSONObject("referral")
                ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu thông tin giới thiệu vừa tạo.")
            return WorkerReferralCreateResult(
                idempotentReplay = json.optBoolean("idempotent_replay", false),
                referral = parseReferralItem(refObj)
            )
        }

        private fun parseReferralItem(obj: JSONObject): WorkerReferralItem =
            WorkerReferralItem(
                referralId = obj.optString("referral_id", "").trim(),
                sourceMode = obj.optString("source_mode", WorkerReferralContract.SOURCE_DIRECT_FORM)
                    .trim().uppercase(Locale.ROOT),
                candidateName = obj.optString("candidate_name", "").trim(),
                candidatePhoneMasked = obj.optString("candidate_phone_masked", "").trim(),
                briefId = obj.optNullableStr("brief_id"),
                jobTitle = obj.optNullableStr("job_title"),
                projectId = obj.optNullableStr("project_id"),
                projectName = obj.optNullableStr("project_name"),
                progressStatus = obj.optString("progress_status", WorkerReferralContract.PROGRESS_SUBMITTED)
                    .trim().uppercase(Locale.ROOT),
                note = obj.optNullableStr("note"),
                createdAt = obj.optString("created_at", ""),
                updatedAt = obj.optString("updated_at", "")
            )
    }
}

private fun JSONObject.optNullableStr(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key, "").trim().ifEmpty { null }
}

private fun JSONObject.optNullableDouble(key: String): Double? {
    if (!has(key) || isNull(key)) return null
    return when (val raw = opt(key)) {
        is Number -> raw.toDouble().takeIf { it.isFinite() }
        is String -> raw.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
        else -> null
    }
}

private fun JSONObject?.optAmountString(key: String): String {
    if (this == null || !has(key) || isNull(key)) return "0"
    return when (val raw = opt(key)) {
        null, JSONObject.NULL -> "0"
        is String -> raw.trim().ifEmpty { "0" }
        is Number -> runCatching { java.math.BigDecimal(raw.toString()).toPlainString() }
            .getOrDefault(raw.toString())
        else -> raw.toString().trim().ifEmpty { "0" }
    }
}

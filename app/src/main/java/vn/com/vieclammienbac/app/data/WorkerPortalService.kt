package vn.com.vieclammienbac.app.data

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class WorkerPortalProfile(
    val workerAccountId: String,
    val appUserId: String,
    val displayName: String,
    val cccdMasked: String,
    val cccdLast4: String,
    val accountState: String,
    val activatedAt: String?,
    val mustChangePassword: Boolean,
    val passwordChangedAt: String?,
    val verifiedEpisodeCount: Int,
    val version: Int,
    val cccdPlain: String? = null,
    val workerId: String? = null,
    val workerCode: String? = null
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
            cccdMasked = p.optString("cccd_masked", "************"),
            cccdLast4 = p.optString("cccd_last4", ""),
            accountState = p.optString("account_state", "ACTIVE"),
            activatedAt = p.optNullableStr("activated_at"),
            mustChangePassword = p.optBoolean("must_change_password", false),
            passwordChangedAt = p.optNullableStr("password_changed_at"),
            verifiedEpisodeCount = p.optInt("verified_episode_count", 0),
            version = p.optInt("version", 1),
            cccdPlain = p.optNullableStr("cccd"),
            workerId = p.optNullableStr("worker_id"),
            workerCode = p.optNullableStr("worker_code")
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

    companion object {
        private val JPEG_MEDIA_TYPE = "image/jpeg".toMediaType()
        const val EXPIRED_PHOTO_NOTICE = "Ảnh chấm công chỉ hiển thị trong 60 ngày."
    }
}

private fun JSONObject.optNullableStr(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key, "").trim().ifEmpty { null }
}

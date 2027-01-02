package vn.com.vieclammienbac.app.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONObject
import java.util.Locale

enum class PortalRole(val badgeLabel: String) {
    WORKER("NLĐ"),
    VENDOR("Vendor"),
    COLLABORATOR("CTV")
}

data class WorkerAccountInfo(
    val cccdMasked: String? = null,
    val cccdLast4: String? = null,
    val accountState: String,
    val mustChangePassword: Boolean,
    val verifiedEpisodeCount: Int,
    val cccdPlain: String? = null,
    val referralCode: String? = null,
    val loginUsername: String? = null,
    val accountOrigin: String? = null,
    val registrationPhone: String? = null
) {
    val cccdDisplay: String?
        get() = cccdPlain?.takeIf { it.isNotBlank() } ?: cccdMasked?.takeIf { it.isNotBlank() }
}

data class PartnerAccountInfo(
    val partnerKind: String,
    val partnerCode: String,
    val accountState: String,
    val mustChangePassword: Boolean
)

data class PortalActor(
    val appUserId: String,
    val displayName: String,
    val workerAccount: WorkerAccountInfo? = null,
    val partnerAccount: PartnerAccountInfo? = null
) {
    val isWorker: Boolean get() = workerAccount != null && partnerAccount == null
    val isVendor: Boolean get() = partnerAccount?.partnerKind == "VENDOR"
    val isCollaborator: Boolean get() = partnerAccount?.partnerKind == "COLLABORATOR"
    val isPartner: Boolean get() = isVendor || isCollaborator

    val role: PortalRole?
        get() = when {
            isWorker -> PortalRole.WORKER
            isVendor -> PortalRole.VENDOR
            isCollaborator -> PortalRole.COLLABORATOR
            else -> null
        }

    val mustChangePassword: Boolean
        get() = workerAccount?.mustChangePassword == true ||
            partnerAccount?.mustChangePassword == true
}

enum class WorkerPayrollSubTab(val queryValue: String, val label: String) {
    WORKDAY_CHECK("check", "Check công"),
    PAYSLIPS("payslips", "Phiếu lương"),
    SALARY_ADVANCES("advances", "Ứng lương");

    companion object {
        fun fromQueryParam(raw: String?): WorkerPayrollSubTab? = when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "check", "workday", "workday-check", "workdays" -> WORKDAY_CHECK
            "payslips", "payslip", "salary" -> PAYSLIPS
            "advances", "salary-advances", "advance" -> SALARY_ADVANCES
            else -> null
        }
    }
}

enum class NotificationInboxTab(val queryValue: String, val label: String) {
    PROMO("promo", "Việc hot & Tin mới"),
    PERSONAL("personal", "Của tôi");

    companion object {
        fun fromQueryParam(raw: String?): NotificationInboxTab? = when (raw?.trim()?.lowercase(Locale.ROOT)) {
            "promo", "hot", "jobs" -> PROMO
            "personal", "my", "worker" -> PERSONAL
            else -> null
        }
    }
}

enum class PortalAppTab(val route: String, val label: String) {
    JOBS("jobs", "Việc làm"),
    INTRO("intro", "Giới thiệu"),
    CONTACT("contact", "Liên hệ"),
    LOGIN("login", "Đăng nhập"),
    NOTIFICATIONS("notifications", "Thông báo"),

    // Worker ("NLĐ")
    WORKER_ATTENDANCE("worker_attendance", "Chấm công"),
    WORKER_EPISODES("worker_history", "Lịch sử"),
    WORKER_PAYROLL("worker_payroll", "Bảng lương"),
    WORKER_PROFILE("worker_profile", "Hồ sơ"),
    WORKER_COMPLAINTS("worker_complaints", "Khiếu nại"),
    WORKER_REFERRALS("worker_referrals", "Giới thiệu"),

    // Vendor
    PARTNER_RECRUITMENT("partner_recruitment", "Tuyển dụng"),
    PARTNER_WORKERS("partner_workers", "NLĐ"),
    PARTNER_FINANCE("partner_finance", "Công nợ"),

    // Shared Partner (Vendor + CTV)
    PARTNER_PROFILE("partner_profile", "Hồ sơ")
}

sealed interface DeepLinkDecision {
    data class OpenTab(
        val tab: PortalAppTab,
        val jobSlug: String? = null,
        val referralCode: String? = null,
        val complaintId: String? = null,
        val payrollSubTab: WorkerPayrollSubTab? = null,
        val salaryAdvanceMonth: String? = null,
        val campaignId: String? = null,
        val notificationTab: NotificationInboxTab? = null
    ) : DeepLinkDecision
    data class Denied(val fallbackTab: PortalAppTab, val message: String) : DeepLinkDecision
}

object PortalRouteGuard {

    fun tabsForRole(actor: PortalActor?): List<PortalAppTab> = when {
        actor == null -> listOf(
            PortalAppTab.JOBS,
            PortalAppTab.INTRO,
            PortalAppTab.CONTACT,
            PortalAppTab.LOGIN
        )
        actor.isWorker -> listOf(
            PortalAppTab.JOBS,
            PortalAppTab.WORKER_PAYROLL,
            PortalAppTab.WORKER_ATTENDANCE,
            PortalAppTab.WORKER_REFERRALS,
            PortalAppTab.WORKER_PROFILE
        )
        actor.isVendor -> listOf(
            PortalAppTab.JOBS,
            PortalAppTab.PARTNER_RECRUITMENT,
            PortalAppTab.PARTNER_WORKERS,
            PortalAppTab.PARTNER_FINANCE,
            PortalAppTab.PARTNER_PROFILE
        )
        actor.isCollaborator -> listOf(
            PortalAppTab.JOBS,
            PortalAppTab.PARTNER_FINANCE,
            PortalAppTab.PARTNER_PROFILE,
            PortalAppTab.INTRO,
            PortalAppTab.CONTACT
        )
        else -> listOf(PortalAppTab.JOBS)
    }

    fun defaultLandingTab(actor: PortalActor?): PortalAppTab = when {
        actor == null -> PortalAppTab.JOBS
        actor.isWorker -> PortalAppTab.JOBS
        actor.isVendor -> PortalAppTab.PARTNER_RECRUITMENT
        actor.isCollaborator -> PortalAppTab.PARTNER_PROFILE
        else -> PortalAppTab.JOBS
    }

    fun isTabAllowedForRole(tab: PortalAppTab, actor: PortalActor?): Boolean {
        if (tab == PortalAppTab.NOTIFICATIONS) return true
        if (tab in tabsForRole(actor)) return true
        return actor?.isWorker == true && (
            tab == PortalAppTab.WORKER_COMPLAINTS ||
                tab == PortalAppTab.WORKER_EPISODES ||
                tab == PortalAppTab.WORKER_ATTENDANCE
            )
    }

    fun bottomNavHighlightTab(activeTab: PortalAppTab, actor: PortalActor?): PortalAppTab =
        when {
            activeTab == PortalAppTab.NOTIFICATIONS -> defaultLandingTab(actor)
            actor?.isWorker == true && (
                activeTab == PortalAppTab.WORKER_COMPLAINTS ||
                    activeTab == PortalAppTab.WORKER_EPISODES
                ) -> PortalAppTab.WORKER_PROFILE
            else -> activeTab
        }

    private fun extractQueryParam(rawPath: String, key: String): String? {
        if (!rawPath.contains('?')) return null
        val normalized = if (rawPath.startsWith("/")) rawPath else "/$rawPath"
        val parsed = "https://placeholder.local$normalized".toHttpUrlOrNull()
        if (parsed != null) {
            return parsed.queryParameter(key)
        }
        val query = rawPath.substringAfter('?', "").substringBefore('#')
        if (query.isEmpty()) return null
        return query.split('&')
            .firstOrNull { it.substringBefore('=').equals(key, ignoreCase = true) }
            ?.substringAfter('=', "")
            ?.takeIf { it.isNotBlank() }
    }

    fun resolveDeepLink(rawPath: String?, actor: PortalActor?): DeepLinkDecision {
        val trimmedRaw = rawPath?.trim().orEmpty()
        val parsedRef = extractQueryParam(trimmedRaw, "ref")
            ?.let { PublicJobsContract.normalizeReferralCode(it) }
        val parsedCampaignId = extractQueryParam(trimmedRaw, "campaign_id")
            ?.let { PublicJobsContract.normalizeCampaignId(it) }
        val parsedTabParam = extractQueryParam(trimmedRaw, "tab")
        val parsedMonthParam = extractQueryParam(trimmedRaw, "month")
            ?.trim()
            ?.takeIf { Regex("^\\d{4}-(0[1-9]|1[0-2])$").matches(it) }
        val pathNoQuery = trimmedRaw.substringBefore('?').substringBefore('#').trimEnd('/')
        val clean = pathNoQuery.lowercase(Locale.ROOT)
        if (clean.isEmpty() || clean == "/" || clean == "/viec-lam" || clean == "/jobs") {
            return DeepLinkDecision.OpenTab(
                tab = PortalAppTab.JOBS,
                referralCode = parsedRef,
                campaignId = parsedCampaignId
            )
        }
        if (clean.startsWith("/viec-lam/") || clean.startsWith("/jobs/")) {
            val prefix = if (clean.startsWith("/viec-lam/")) "/viec-lam/" else "/jobs/"
            val rawSlug = pathNoQuery.substring(prefix.length).trim().lowercase(Locale.ROOT)
            val validSlug = rawSlug.takeIf { !it.contains('/') && PublicJobsContract.isValidJobSlug(it) }
            return DeepLinkDecision.OpenTab(
                tab = PortalAppTab.JOBS,
                jobSlug = validSlug,
                referralCode = parsedRef,
                campaignId = parsedCampaignId
            )
        }
        if (clean == "/notifications" || clean == "/thong-bao") {
            val notifTab = NotificationInboxTab.fromQueryParam(parsedTabParam)
                ?: NotificationInboxTab.PROMO
            return DeepLinkDecision.OpenTab(
                tab = PortalAppTab.NOTIFICATIONS,
                campaignId = parsedCampaignId,
                notificationTab = notifTab
            )
        }
        if (clean == "/gioi-thieu") return DeepLinkDecision.OpenTab(PortalAppTab.INTRO)
        if (clean == "/lien-he") return DeepLinkDecision.OpenTab(PortalAppTab.CONTACT)
        if (clean == "/login") {
            return DeepLinkDecision.OpenTab(
                if (actor == null) PortalAppTab.LOGIN else defaultLandingTab(actor)
            )
        }

        if (clean.startsWith("/worker")) {
            if (clean == "/worker/notifications" || clean.startsWith("/worker/notifications/")) {
                if (actor == null) {
                    return DeepLinkDecision.OpenTab(
                        tab = PortalAppTab.NOTIFICATIONS,
                        campaignId = parsedCampaignId,
                        notificationTab = NotificationInboxTab.PROMO
                    )
                }
                if (!actor.isWorker) {
                    return DeepLinkDecision.OpenTab(
                        tab = PortalAppTab.NOTIFICATIONS,
                        campaignId = parsedCampaignId,
                        notificationTab = NotificationInboxTab.PROMO
                    )
                }
                val notifTab = NotificationInboxTab.fromQueryParam(parsedTabParam)
                    ?: NotificationInboxTab.PERSONAL
                return DeepLinkDecision.OpenTab(
                    tab = PortalAppTab.NOTIFICATIONS,
                    campaignId = parsedCampaignId,
                    notificationTab = notifTab
                )
            }
            if (actor == null) {
                return DeepLinkDecision.Denied(PortalAppTab.LOGIN, "Vui lòng đăng nhập tài khoản NLĐ để tiếp tục.")
            }
            if (!actor.isWorker) {
                return DeepLinkDecision.Denied(defaultLandingTab(actor), "Tài khoản này không có quyền truy cập khu vực NLĐ.")
            }
            if (clean == "/worker/complaints" || clean.startsWith("/worker/complaints/")) {
                val complaintId = if (clean.startsWith("/worker/complaints/")) {
                    pathNoQuery.substring("/worker/complaints/".length)
                        .trim()
                        .substringBefore('/')
                        .takeIf { seg ->
                            seg.isNotEmpty() &&
                                seg.length <= 128 &&
                                seg.all { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' }
                        }
                } else {
                    null
                }
                return DeepLinkDecision.OpenTab(
                    tab = PortalAppTab.WORKER_COMPLAINTS,
                    complaintId = complaintId
                )
            }
            if (clean == "/worker/referrals" || clean.startsWith("/worker/referrals/")) {
                return DeepLinkDecision.OpenTab(PortalAppTab.WORKER_REFERRALS)
            }
            if (clean == "/worker/salary-advances" || clean.startsWith("/worker/salary-advances/")) {
                return DeepLinkDecision.OpenTab(
                    tab = PortalAppTab.WORKER_PAYROLL,
                    payrollSubTab = WorkerPayrollSubTab.SALARY_ADVANCES,
                    salaryAdvanceMonth = parsedMonthParam
                )
            }
            if (clean == "/worker/payroll" || clean.startsWith("/worker/payroll/")) {
                val subTab = WorkerPayrollSubTab.fromQueryParam(parsedTabParam)
                    ?: WorkerPayrollSubTab.WORKDAY_CHECK
                return DeepLinkDecision.OpenTab(
                    tab = PortalAppTab.WORKER_PAYROLL,
                    payrollSubTab = subTab,
                    salaryAdvanceMonth = parsedMonthParam
                )
            }
            val target = when {
                clean.startsWith("/worker/attendance") -> PortalAppTab.WORKER_ATTENDANCE
                clean.startsWith("/worker/history") || clean.startsWith("/worker/episodes") -> PortalAppTab.WORKER_EPISODES
                else -> PortalAppTab.WORKER_PROFILE
            }
            return DeepLinkDecision.OpenTab(target)
        }

        if (clean.startsWith("/partner")) {
            if (actor == null) {
                return DeepLinkDecision.Denied(PortalAppTab.LOGIN, "Vui lòng đăng nhập tài khoản Vendor / CTV để tiếp tục.")
            }
            if (!actor.isPartner) {
                return DeepLinkDecision.Denied(defaultLandingTab(actor), "Tài khoản NLĐ không có quyền truy cập cổng Đối tác.")
            }
            val isVendorOnlyRoute = clean.startsWith("/partner/recruitment") ||
                clean.startsWith("/partner/workers")
            if (actor.isCollaborator && isVendorOnlyRoute) {
                return DeepLinkDecision.Denied(
                    fallbackTab = PortalAppTab.PARTNER_PROFILE,
                    message = "Tài khoản CTV không có quyền truy cập mục này."
                )
            }
            val target = when {
                clean.startsWith("/partner/finance") -> PortalAppTab.PARTNER_FINANCE
                clean.startsWith("/partner/recruitment") -> PortalAppTab.PARTNER_RECRUITMENT
                clean.startsWith("/partner/workers") -> PortalAppTab.PARTNER_WORKERS
                else -> PortalAppTab.PARTNER_PROFILE
            }
            return DeepLinkDecision.OpenTab(target)
        }

        return DeepLinkDecision.Denied(defaultLandingTab(actor), "Trang này không khả dụng trên app Việc làm HRPartner.")
    }
}

object PortalAuthContract {
    private val CCCD_PATTERN = Regex("^[0-9]{12}$")
    private val VN_PHONE_10_PATTERN = Regex("^0[0-9]{9}$")
    private val VN_PHONE_PLUS84_PATTERN = Regex("^\\+84[0-9]{9}$")
    private val VN_PHONE_84_PATTERN = Regex("^84[0-9]{9}$")
    private val PHONE_STRIP_SEPARATORS = Regex("[\\s.-]+")
    private val WORKER_UID_PATTERN = Regex("^[a-zA-Z0-9][a-zA-Z0-9._-]{2,47}$")
    private val WORKER_REGISTER_USERNAME_PATTERN = Regex("^[a-z0-9][a-z0-9._-]{2,47}$")
    private val MULTI_SPACE_PATTERN = Regex("\\s+")
    private val PARTNER_CODE_PATTERN = Regex("^[a-z0-9][a-z0-9._-]{0,63}$")

    const val WORKER_IDENTIFIER_ERROR_MESSAGE =
        "Nhập 12 số CCCD, SĐT 10 số, mã NLĐ (VD: NLD-2026-005362) hoặc username không dấu, không khoảng trắng."

    fun normalizeWorkerCccd(raw: String): String? {
        val trimmed = raw.trim()
        return trimmed.takeIf { CCCD_PATTERN.matches(it) }
    }

    fun normalizeWorkerPhone(raw: String): String? {
        val compact = raw.trim().replace(PHONE_STRIP_SEPARATORS, "")
        val normalized = when {
            VN_PHONE_PLUS84_PATTERN.matches(compact) -> "0" + compact.removePrefix("+84")
            VN_PHONE_84_PATTERN.matches(compact) -> "0" + compact.removePrefix("84")
            else -> compact
        }
        return normalized.takeIf { VN_PHONE_10_PATTERN.matches(it) }
    }

    fun normalizeWorkerDisplayName(raw: String): String? {
        val normalized = raw.trim().replace(MULTI_SPACE_PATTERN, " ")
        return normalized.takeIf { it.length in 2..120 }
    }

    fun normalizeWorkerRegisterUsername(raw: String): String? {
        val normalized = raw.trim().lowercase(Locale.ROOT)
        return normalized.takeIf { WORKER_REGISTER_USERNAME_PATTERN.matches(it) }
    }

    fun normalizeWorkerIdentifier(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        if (CCCD_PATTERN.matches(trimmed)) {
            return trimmed
        }
        if (VN_PHONE_10_PATTERN.matches(trimmed)) {
            return trimmed
        }
        if (VN_PHONE_PLUS84_PATTERN.matches(trimmed)) {
            return "0" + trimmed.removePrefix("+84")
        }
        if (WORKER_UID_PATTERN.matches(trimmed)) {
            return trimmed.lowercase(Locale.ROOT)
        }
        return null
    }

    fun isValidPartnerCode(raw: String): Boolean {
        val normalized = raw.trim().lowercase(Locale.ROOT)
        return normalized != "__system_vendor__" && PARTNER_CODE_PATTERN.matches(normalized)
    }

    internal fun JSONObject.optNullableNonBlankString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        val raw = opt(key) as? String ?: return null
        return raw.trim().ifEmpty { null }
    }

    fun parseActorEnvelope(json: JSONObject): PortalActor {
        if (!json.optBoolean("ok", false)) {
            throw PortalApiException(200, "CONTRACT_INVALID", message = "Phản hồi xác thực không hợp lệ.")
        }
        val actorObj = json.optJSONObject("actor")
            ?: throw PortalApiException(200, "ACTOR_MISSING", message = "Thiếu thông tin tài khoản từ máy chủ.")
        val appUserId = actorObj.optString("app_user_id", "").trim()
        val displayName = actorObj.optString("display_name", "").trim()
        if (appUserId.isEmpty() || displayName.isEmpty()) {
            throw PortalApiException(200, "ACTOR_INVALID", message = "Thông tin tài khoản không hợp lệ.")
        }

        val workerObj = actorObj.optJSONObject("worker_account")
        val partnerObj = actorObj.optJSONObject("partner_account")
        if ((workerObj != null && partnerObj != null) || (workerObj == null && partnerObj == null)) {
            throw PortalApiException(
                403,
                "ACCOUNT_NOT_AVAILABLE",
                message = "Tài khoản HRP nội bộ vui lòng đăng nhập trên ứng dụng HRP BI."
            )
        }

        val worker = workerObj?.let { w ->
            WorkerAccountInfo(
                cccdMasked = w.optNullableNonBlankString("cccd_masked"),
                cccdLast4 = w.optNullableNonBlankString("cccd_last4"),
                accountState = w.optString("account_state", "ACTIVE").ifBlank { "ACTIVE" },
                mustChangePassword = w.optBoolean("must_change_password", false),
                verifiedEpisodeCount = w.optInt("verified_episode_count", 0),
                cccdPlain = w.optNullableNonBlankString("cccd"),
                referralCode = w.optNullableNonBlankString("referral_code"),
                loginUsername = w.optNullableNonBlankString("login_username"),
                accountOrigin = w.optNullableNonBlankString("account_origin"),
                registrationPhone = w.optNullableNonBlankString("registration_phone")
            )
        }

        val partner = partnerObj?.let { p ->
            val kind = p.optString("partner_kind", "").trim().uppercase(Locale.ROOT)
            if (kind != "VENDOR" && kind != "COLLABORATOR") {
                throw PortalApiException(403, "ACCOUNT_NOT_AVAILABLE", message = "Loại đối tác không hợp lệ.")
            }
            PartnerAccountInfo(
                partnerKind = kind,
                partnerCode = p.optString("partner_code", "").trim(),
                accountState = p.optString("account_state", "ACTIVE"),
                mustChangePassword = p.optBoolean("must_change_password", false)
            )
        }

        return PortalActor(
            appUserId = appUserId,
            displayName = displayName,
            workerAccount = worker,
            partnerAccount = partner
        )
    }
}

class PortalAuthService(
    private val httpClient: PortalHttpClient
) {
    fun hasStoredSessionCookies(): Boolean =
        httpClient.cookieJar.hasCookiesForBaseUrl(httpClient.normalizedBaseUrl)

    suspend fun loginWorker(rawIdentifier: String, password: String): PortalActor {
        val identifier = PortalAuthContract.normalizeWorkerIdentifier(rawIdentifier)
            ?: throw PortalApiException(
                400,
                "WORKER_IDENTIFIER_INVALID",
                message = PortalAuthContract.WORKER_IDENTIFIER_ERROR_MESSAGE
            )
        if (password.isEmpty()) {
            throw PortalApiException(400, "AUTH_REQUEST_INVALID", message = "Vui lòng nhập mật khẩu.")
        }
        val payload = JSONObject().apply {
            put("email", identifier)
            put("password", password)
            put("login_mode", "worker")
        }
        val (_, json) = httpClient.postJson("/api/auth/login", payload)
        val actor = PortalAuthContract.parseActorEnvelope(json)
        val worker = actor.workerAccount ?: return actor
        val resolvedPlain = worker.cccdPlain ?: PortalAuthContract.normalizeWorkerCccd(identifier)
        if (!resolvedPlain.isNullOrBlank()) {
            httpClient.cookieJar.saveWorkerCccdForHost(
                httpClient.normalizedBaseUrl,
                actor.appUserId,
                worker.cccdLast4.orEmpty(),
                resolvedPlain
            )
            return actor.copy(workerAccount = worker.copy(cccdPlain = resolvedPlain))
        }
        return actor
    }

    suspend fun registerWorker(
        displayName: String,
        phone: String,
        username: String,
        password: String,
        cccd: String? = null
    ): PortalActor {
        val cleanName = PortalAuthContract.normalizeWorkerDisplayName(displayName)
            ?: throw PortalApiException(
                400,
                "WORKER_DISPLAY_NAME_INVALID",
                message = "Họ và tên cần từ 2 đến 120 ký tự."
            )
        val normalizedPhone = PortalAuthContract.normalizeWorkerPhone(phone)
            ?: throw PortalApiException(
                400,
                "WORKER_PHONE_INVALID",
                message = "Số điện thoại chưa hợp lệ. Vui lòng nhập SĐT Việt Nam gồm 10 số."
            )
        val normalizedUsername = PortalAuthContract.normalizeWorkerRegisterUsername(username)
            ?: throw PortalApiException(
                400,
                "WORKER_USERNAME_INVALID",
                message = "Username cần 3–48 ký tự, chỉ gồm chữ thường không dấu, số, dấu chấm, gạch dưới hoặc gạch ngang."
            )
        if (password.length < 8) {
            throw PortalApiException(
                400,
                "WORKER_PASSWORD_WEAK",
                message = "Mật khẩu cần tối thiểu 8 ký tự."
            )
        }
        val rawCccd = cccd?.trim().orEmpty()
        val normalizedCccd = if (rawCccd.isEmpty()) {
            null
        } else {
            PortalAuthContract.normalizeWorkerCccd(rawCccd)
                ?: throw PortalApiException(
                    400,
                    "WORKER_CCCD_INVALID",
                    message = "Số CCCD không hợp lệ. Vui lòng nhập đúng 12 chữ số hoặc để trống."
                )
        }

        val payload = JSONObject().apply {
            put("display_name", cleanName)
            put("phone", normalizedPhone)
            put("username", normalizedUsername)
            put("password", password)
            if (normalizedCccd != null) {
                put("cccd", normalizedCccd)
            }
        }
        val (_, json) = httpClient.postJson("/api/public/worker-register", payload)
        val parsedActor = PortalAuthContract.parseActorEnvelope(json)
        val worker = parsedActor.workerAccount ?: return parsedActor
        val mergedWorker = with(PortalAuthContract) {
            val resolvedPlain = worker.cccdPlain ?: normalizedCccd
            worker.copy(
                cccdMasked = worker.cccdMasked ?: json.optNullableNonBlankString("cccd_masked"),
                cccdLast4 = worker.cccdLast4 ?: json.optNullableNonBlankString("cccd_last4"),
                cccdPlain = resolvedPlain,
                referralCode = worker.referralCode ?: json.optNullableNonBlankString("referral_code"),
                loginUsername = worker.loginUsername ?: json.optNullableNonBlankString("login_username"),
                accountOrigin = worker.accountOrigin ?: json.optNullableNonBlankString("account_origin"),
                registrationPhone = worker.registrationPhone ?: json.optNullableNonBlankString("registration_phone")
            )
        }
        if (!mergedWorker.cccdPlain.isNullOrBlank()) {
            httpClient.cookieJar.saveWorkerCccdForHost(
                httpClient.normalizedBaseUrl,
                parsedActor.appUserId,
                mergedWorker.cccdLast4.orEmpty(),
                mergedWorker.cccdPlain
            )
        }
        return parsedActor.copy(workerAccount = mergedWorker)
    }

    suspend fun loginPartner(rawPartnerCode: String, password: String): PortalActor {
        val code = rawPartnerCode.trim().lowercase(Locale.ROOT)
        if (!PortalAuthContract.isValidPartnerCode(code)) {
            throw PortalApiException(
                400,
                "AUTH_REQUEST_INVALID",
                message = "Mã Vendor / CTV không hợp lệ."
            )
        }
        if (password.isEmpty()) {
            throw PortalApiException(400, "AUTH_REQUEST_INVALID", message = "Vui lòng nhập mật khẩu.")
        }
        val payload = JSONObject().apply {
            put("email", code)
            put("password", password)
            put("login_mode", "partner")
        }
        val (_, json) = httpClient.postJson("/api/auth/login", payload)
        return PortalAuthContract.parseActorEnvelope(json)
    }

    suspend fun fetchSession(): PortalActor? {
        return try {
            val json = httpClient.getJson("/api/auth/session")
            val actor = PortalAuthContract.parseActorEnvelope(json)
            val worker = actor.workerAccount
            if (worker != null && worker.cccdPlain.isNullOrBlank()) {
                val cachedPlain = httpClient.cookieJar.loadWorkerCccdForHost(
                    httpClient.normalizedBaseUrl,
                    actor.appUserId,
                    worker.cccdLast4.orEmpty()
                )
                if (!cachedPlain.isNullOrBlank()) {
                    return actor.copy(workerAccount = worker.copy(cccdPlain = cachedPlain))
                }
            }
            actor
        } catch (e: PortalApiException) {
            if (e.isSessionExpired || e.isForbidden) {
                httpClient.cookieJar.clearHost(httpClient.normalizedBaseUrl)
                null
            } else {
                throw e
            }
        }
    }

    suspend fun logout() {
        try {
            httpClient.postJson("/api/auth/logout", bodyJson = null)
        } finally {
            httpClient.cookieJar.clearHost(httpClient.normalizedBaseUrl)
        }
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ) {
        if (currentPassword.isEmpty()) {
            throw PortalApiException(400, "PASSWORD_CHANGE_INVALID", message = "Vui lòng nhập mật khẩu hiện tại.")
        }
        if (newPassword.length < 8) {
            throw PortalApiException(400, "PASSWORD_CHANGE_INVALID", message = "Mật khẩu mới phải có ít nhất 8 ký tự.")
        }
        if (newPassword != confirmPassword) {
            throw PortalApiException(400, "PASSWORD_CHANGE_INVALID", message = "Xác nhận mật khẩu mới không khớp.")
        }
        val payload = JSONObject().apply {
            put("currentPassword", currentPassword)
            put("newPassword", newPassword)
            put("confirmPassword", confirmPassword)
        }
        httpClient.postJson("/api/auth/change-password", payload)
    }
}

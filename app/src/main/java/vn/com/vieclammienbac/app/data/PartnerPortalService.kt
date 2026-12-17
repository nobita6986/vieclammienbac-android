package vn.com.vieclammienbac.app.data

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigInteger
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

data class PartnerProfile(
    val displayName: String,
    val address: String,
    val phone: String,
    val partnerCode: String,
    val partnerKind: String,
    val version: Int
)

data class PartnerAvailableProject(
    val projectId: String,
    val projectName: String,
    val workerCount: Int = 0,
    val active: Boolean = true
)

data class PartnerRecruitmentProjectRow(
    val projectId: String,
    val projectName: String,
    val totalWorkers: Int,
    val onCount: Int,
    val offCount: Int,
    val unconfirmedCount: Int
)

data class PartnerRecruitmentPeriodRow(
    val periodKey: String,
    val totalWorkers: Int,
    val onCount: Int,
    val offCount: Int,
    val unconfirmedCount: Int
)

data class PartnerRecruitmentSummary(
    val vendorId: String,
    val vendorName: String,
    val dateFrom: String,
    val dateTo: String,
    val projectId: String?,
    val groupBy: String,
    val totalWorkers: Int,
    val onCount: Int,
    val offCount: Int,
    val unconfirmedCount: Int,
    val byProject: List<PartnerRecruitmentProjectRow>,
    val byPeriod: List<PartnerRecruitmentPeriodRow>,
    val availableProjects: List<PartnerAvailableProject>
)

data class PartnerWorkerItem(
    val entryId: String,
    val fullName: String?,
    val employeeCode: String,
    val projectId: String,
    val projectName: String,
    val firstWorkDate: String,
    val employmentStatus: String
)

data class PartnerWorkersPage(
    val items: List<PartnerWorkerItem>,
    val total: Int,
    val page: Int,
    val pageSize: Int,
    val availableProjects: List<PartnerAvailableProject>
)

data class PartnerFinancePartnerSummary(
    val partnerKind: String,
    val partnerId: String,
    val displayName: String,
    val taxType: String? = null
)

data class PartnerFinanceSafePeriod(
    val periodId: String,
    val periodCode: String,
    val label: String,
    val startDate: String,
    val endDate: String,
    val status: String
)

data class PartnerFinanceResolvedPeriodWindow(
    val periodId: String?,
    val periodCode: String?,
    val label: String?,
    val startDate: String,
    val endDate: String,
    val status: String?,
    val month: String?
)

data class PartnerFinancePeriodWindow(
    val mode: String? = null,
    val periodId: String? = null,
    val periodCode: String? = null,
    val label: String? = null,
    val startDate: String? = null,
    val endDate: String? = null,
    val status: String? = null,
    val month: String? = null
)

data class PartnerFinanceSummary(
    val payableMinor: String,
    val subLedgerAdvanceMinor: String,
    val sharedAdvanceBalanceMinor: String,
    val sharedAdvanceMovementCount: Int,
    val subLedgerCount: Int,
    val hasAnyLedger: Boolean,
    val overduePayableMinor: String? = null,
    val overdueEntryCount: Int = 0,
    val totalOpeningBalanceMinor: String? = null,
    val totalPeriodPayableMinor: String? = null,
    val totalPeriodPaidMinor: String? = null
)

data class PartnerFinanceSubLedger(
    val bookKey: String,
    val ledgerScope: String,
    val projectId: String?,
    val projectDisplayName: String?,
    val contractType: String,
    val currentBalanceMinor: String,
    val balanceDirection: String,
    val payableMinor: String,
    val advanceMinor: String,
    val entryCount: Int,
    val latestEffectiveDate: String?,
    val overduePayableMinor: String? = null,
    val overdueEntryCount: Int = 0,
    val openingBalanceMinor: String? = null,
    val periodPayableMinor: String? = null,
    val periodPaidMinor: String? = null,
    val periodPaymentMinor: String? = null,
    val periodAdvanceOffsetMinor: String? = null,
    val periodEntryCount: Int? = null
)

data class PartnerFinanceOverview(
    val vendorDisplayName: String,
    val summary: PartnerFinanceSummary,
    val subLedgers: List<PartnerFinanceSubLedger>,
    val availableProjects: List<PartnerAvailableProject>,
    val partner: PartnerFinancePartnerSummary? = null,
    val periods: List<PartnerFinanceSafePeriod> = emptyList(),
    val periodWindow: PartnerFinancePeriodWindow? = null
)

data class PartnerFinanceTransactionItem(
    val transactionId: String,
    val sourceKind: String,
    val ledgerScope: String,
    val effectiveDate: String,
    val documentNo: String,
    val projectDisplayName: String?,
    val contractType: String?,
    val transactionType: String,
    val transactionCategory: String,
    val amountMinor: String,
    val balanceDeltaMinor: String,
    val balanceAfterMinor: String,
    val isReversed: Boolean,
    val dueDate: String? = null,
    val referenceDocumentNo: String? = null,
    val taxType: String? = null,
    val remainingPayableMinor: String? = null,
    val dueStatus: String? = null,
    val overdueDays: Int? = null,
    val reversedDocumentNo: String? = null
)

data class PartnerFinanceTransactionsPage(
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val totalPages: Int,
    val items: List<PartnerFinanceTransactionItem>,
    val month: String? = null,
    val periodId: String? = null,
    val dueStatus: String? = null
)

data class PartnerFinanceMonthlyTotals(
    val subLedgerCount: Int,
    val obligationsInMonthMinor: String,
    val paidInMonthMinor: String,
    val advancedInMonthMinor: String,
    val closingPayableMinor: String,
    val closingAdvanceMinor: String,
    val overduePayableMinor: String? = null,
    val overdueEntryCount: Int = 0
)

data class PartnerFinanceMonthlyRow(
    val bookKey: String,
    val projectId: String,
    val projectDisplayName: String,
    val contractType: String,
    val balanceBeforeMonthMinor: String,
    val obligationsInMonthMinor: String,
    val paidAndAdvancedInMonthMinor: String,
    val closingBalanceMinor: String,
    val closingDirection: String,
    val inMonthEntryCount: Int,
    val overduePayableMinor: String? = null,
    val overdueEntryCount: Int = 0
)

data class PartnerFinanceMonthlyLegacyRow(
    val balanceBeforeMonthMinor: String,
    val obligationsInMonthMinor: String,
    val paidAndAdvancedInMonthMinor: String,
    val closingBalanceMinor: String,
    val closingDirection: String,
    val inMonthEntryCount: Int,
    val overduePayableMinor: String? = null,
    val overdueEntryCount: Int = 0
)

data class PartnerFinanceMonthlyReport(
    val month: String?,
    val totals: PartnerFinanceMonthlyTotals,
    val rows: List<PartnerFinanceMonthlyRow>,
    val legacyRows: List<PartnerFinanceMonthlyLegacyRow> = emptyList(),
    val partner: PartnerFinancePartnerSummary? = null,
    val period: PartnerFinanceResolvedPeriodWindow? = null
)

object PartnerFinanceFormatters {
    private val VIETNAM_TZ = TimeZone.getTimeZone("Asia/Ho_Chi_Minh")
    private val YEAR_MONTH_REGEX = Regex("^([0-9]{4})-(0[1-9]|1[0-2])$")

    fun formatVndMinor(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return "0 ₫"
        val negative = trimmed.startsWith("-")
        val unsigned = trimmed.removePrefix("-").removePrefix("+")
        if (unsigned.isEmpty() || !unsigned.all { it in '0'..'9' }) return "0 ₫"
        val normalized = unsigned.trimStart('0').ifEmpty { "0" }
        if (normalized == "0") return "0 ₫"
        val len = normalized.length
        val sb = StringBuilder(len + len / 3)
        val first = len % 3
        var idx = 0
        if (first > 0) {
            sb.append(normalized, 0, first)
            idx = first
        }
        while (idx < len) {
            if (sb.isNotEmpty()) sb.append('.')
            sb.append(normalized, idx, idx + 3)
            idx += 3
        }
        return if (negative) "-$sb ₫" else "$sb ₫"
    }

    fun currentYearMonthVn(nowMillis: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance(VIETNAM_TZ).apply { timeInMillis = nowMillis }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun shiftYearMonth(yearMonth: String, delta: Int): String {
        val match = YEAR_MONTH_REGEX.matchEntire(yearMonth.trim())
        val baseYear = match?.groupValues?.get(1)?.toInt() ?: 2026
        val baseMonth = match?.groupValues?.get(2)?.toInt() ?: 1
        val total = (baseYear * 12 + (baseMonth - 1) + delta).coerceIn(1970 * 12, 2999 * 12 + 11)
        return String.format(Locale.US, "%04d-%02d", total / 12, (total % 12) + 1)
    }

    fun directionLabel(direction: String): String = when (direction.trim().uppercase(Locale.US)) {
        "PAYABLE" -> "HRP còn phải trả"
        "ADVANCE" -> "Đối tác đang dư ứng"
        else -> "Cân bằng"
    }

    fun contractTypeLabel(code: String?): String = when (code?.trim()?.uppercase(Locale.US)) {
        "ALL", null, "" -> "Tất cả loại HĐ"
        "SEASONAL" -> "Thời vụ"
        "OFFICIAL" -> "Chính thức"
        "UNCLASSIFIED" -> "Chưa phân loại"
        else -> code.trim()
    }

    fun taxTypeLabel(taxType: String?): String = when (taxType?.trim()?.uppercase(Locale.US)) {
        "VAT" -> "Thuế GTGT (VAT)"
        "TNCN" -> "Thuế TNCN"
        null, "" -> "Chưa phân loại thuế"
        else -> taxType.trim()
    }

    fun dueStatusLabel(dueStatus: String?, overdueDays: Int? = null): String? =
        when (dueStatus?.trim()?.uppercase(Locale.US)) {
            "PAID" -> "Đã tất toán"
            "NO_DUE_DATE" -> "Không có hạn"
            "UPCOMING" -> "Chưa đến hạn"
            "DUE_TODAY" -> "Đến hạn hôm nay"
            "OVERDUE" -> if (overdueDays != null && overdueDays > 0) {
                "Quá hạn $overdueDays ngày"
            } else {
                "Quá hạn"
            }
            null, "" -> null
            else -> dueStatus.trim()
        }

    fun transactionCategoryLabel(category: String?): String =
        when (category?.trim()?.uppercase(Locale.US)) {
            "ALL", null, "" -> "Tất cả loại giao dịch"
            "OPENING" -> "Số dư đầu kỳ"
            "OBLIGATION" -> "Phát sinh công nợ"
            "PAYMENT" -> "Thanh toán"
            "ADVANCE" -> "Tạm ứng"
            "OFFSET" -> "Cấn trừ"
            "REFUND" -> "Hoàn ứng"
            "ADJUSTMENT" -> "Điều chỉnh"
            "REVERSAL" -> "Phiếu đảo"
            else -> category.trim()
        }

    fun periodStatusLabel(status: String?): String? =
        when (status?.trim()?.uppercase(Locale.US)) {
            "OPEN" -> "Đang mở"
            "CLOSED" -> "Đã khóa sổ"
            null, "" -> null
            else -> status.trim()
        }

    fun ledgerScopeLabel(scope: String?): String =
        when (scope?.trim()?.uppercase(Locale.US)) {
            "SHARED_ADVANCE" -> "Dư ứng chung"
            "LEGACY_UNALLOCATED" -> "Sổ chưa phân bổ dự án"
            "PROJECT_ACCOUNTANT" -> "Sổ theo dự án"
            null, "" -> "Sổ theo dự án"
            else -> scope.trim()
        }

    fun isPositiveMinor(raw: String?): Boolean {
        val value = raw?.trim()?.toBigIntegerOrNull() ?: return false
        return value > BigInteger.ZERO
    }

    fun isNonZeroMinor(raw: String?): Boolean {
        val value = raw?.trim()?.toBigIntegerOrNull() ?: return false
        return value != BigInteger.ZERO
    }
}

enum class PartnerFinanceBalanceFilter(val label: String) {
    ALL("Tất cả"),
    NON_ZERO("Còn số dư"),
    PAYABLE("Phải trả"),
    OVERDUE("Quá hạn")
}

object PartnerFinanceOverviewHelper {
    private fun parseMinorOrZero(raw: String?): BigInteger =
        raw?.trim()?.toBigIntegerOrNull() ?: BigInteger.ZERO

    private fun isOverdue(ledger: PartnerFinanceSubLedger): Boolean =
        PartnerFinanceFormatters.isPositiveMinor(ledger.overduePayableMinor) || ledger.overdueEntryCount > 0

    fun filterAndSortSubLedgers(
        subLedgers: List<PartnerFinanceSubLedger>,
        filter: PartnerFinanceBalanceFilter
    ): List<PartnerFinanceSubLedger> {
        val filtered = when (filter) {
            PartnerFinanceBalanceFilter.ALL -> subLedgers
            PartnerFinanceBalanceFilter.NON_ZERO -> subLedgers.filter {
                parseMinorOrZero(it.currentBalanceMinor).abs() > BigInteger.ZERO
            }
            PartnerFinanceBalanceFilter.PAYABLE -> subLedgers.filter { ledger ->
                PartnerFinanceFormatters.isPositiveMinor(ledger.payableMinor) ||
                    (ledger.balanceDirection.equals("PAYABLE", ignoreCase = true) &&
                        parseMinorOrZero(ledger.currentBalanceMinor).abs() > BigInteger.ZERO)
            }
            PartnerFinanceBalanceFilter.OVERDUE -> subLedgers.filter(::isOverdue)
        }
        return filtered.sortedWith(
            compareByDescending<PartnerFinanceSubLedger> {
                parseMinorOrZero(it.currentBalanceMinor).abs() > BigInteger.ZERO
            }
                .thenByDescending(::isOverdue)
                .thenByDescending { parseMinorOrZero(it.currentBalanceMinor).abs() }
        )
    }

    fun resolveSummary(
        baseSummary: PartnerFinanceSummary,
        filteredSubLedgers: List<PartnerFinanceSubLedger>,
        isFiltered: Boolean
    ): PartnerFinanceSummary {
        if (!isFiltered) return baseSummary
        fun sumOptional(base: String?, selector: (PartnerFinanceSubLedger) -> String?): String? {
            if (base == null && filteredSubLedgers.none { selector(it) != null }) return null
            return filteredSubLedgers.fold(BigInteger.ZERO) { acc, item -> acc + parseMinorOrZero(selector(item)) }.toString()
        }
        return baseSummary.copy(
            payableMinor = filteredSubLedgers.fold(BigInteger.ZERO) { acc, it -> acc + parseMinorOrZero(it.payableMinor) }.toString(),
            subLedgerAdvanceMinor = filteredSubLedgers.fold(BigInteger.ZERO) { acc, it -> acc + parseMinorOrZero(it.advanceMinor) }.toString(),
            subLedgerCount = filteredSubLedgers.size,
            overduePayableMinor = sumOptional(baseSummary.overduePayableMinor) { it.overduePayableMinor },
            overdueEntryCount = filteredSubLedgers.sumOf { it.overdueEntryCount },
            totalOpeningBalanceMinor = sumOptional(baseSummary.totalOpeningBalanceMinor) { it.openingBalanceMinor },
            totalPeriodPayableMinor = sumOptional(baseSummary.totalPeriodPayableMinor) { it.periodPayableMinor },
            totalPeriodPaidMinor = sumOptional(baseSummary.totalPeriodPaidMinor) { it.periodPaidMinor }
        )
    }
}

class PartnerPortalService(
    private val httpClient: PortalHttpClient
) {
    private fun parsePartnerProfile(p: JSONObject, fallbackVersion: Int = 1): PartnerProfile = PartnerProfile(
        displayName = p.optNullableString("display_name").orEmpty(),
        address = p.optNullableString("address").orEmpty(),
        phone = p.optNullableString("phone").orEmpty(),
        partnerCode = p.optNullableString("partner_code")
            ?: p.optNullableString("code").orEmpty(),
        partnerKind = p.optNullableString("partner_kind").orEmpty(),
        version = p.optInt("version", fallbackVersion)
    )

    suspend fun fetchProfile(): PartnerProfile {
        val json = httpClient.getJson("/api/partner/profile")
        val p = json.optJSONObject("profile")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu thông tin hồ sơ đối tác.")
        return parsePartnerProfile(p)
    }

    suspend fun updateProfile(
        displayName: String,
        address: String,
        phone: String,
        expectedVersion: Int,
        idempotencyKey: String
    ): PartnerProfile {
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) {
            throw PortalApiException(400, "PARTNER_INVALID", message = "Tên hiển thị không được để trống.")
        }
        val payload = JSONObject().apply {
            put("display_name", cleanName)
            put("address", address.trim())
            put("phone", phone.trim())
            put("expected_version", expectedVersion)
            put("idempotency_key", idempotencyKey)
        }
        val json = httpClient.patchJson(
            path = "/api/partner/profile",
            bodyJson = payload,
            extraHeaders = mapOf("Idempotency-Key" to idempotencyKey)
        )
        val p = json.optJSONObject("profile")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu dữ liệu hồ sơ sau cập nhật.")
        return parsePartnerProfile(p, fallbackVersion = expectedVersion)
    }

    suspend fun fetchRecruitmentSummary(
        fromDate: String? = null,
        toDate: String? = null,
        projectId: String? = null,
        groupBy: String = "month"
    ): PartnerRecruitmentSummary {
        val builder = "https://placeholder.local/api/partner/recruitment/summary".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("group_by", groupBy.trim().ifEmpty { "month" })
        fromDate?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("from_date", it) }
        toDate?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("to_date", it) }
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("project_id", it) }
        val json = httpClient.getJson(toRelativePath(builder.build()))
        val s = json.optJSONObject("summary")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu dữ liệu tuyển dụng Vendor.")
        return PartnerRecruitmentSummary(
            vendorId = s.optNullableString("vendor_id").orEmpty(),
            vendorName = s.optNullableString("vendor_name").orEmpty(),
            dateFrom = s.optNullableString("date_from").orEmpty(),
            dateTo = s.optNullableString("date_to").orEmpty(),
            projectId = s.optNullableString("project_id"),
            groupBy = s.optNullableString("group_by") ?: "month",
            totalWorkers = s.optInt("total_workers", 0),
            onCount = s.optInt("on_count", 0),
            offCount = s.optInt("off_count", 0),
            unconfirmedCount = s.optInt("unconfirmed_count", 0),
            byProject = parseRecruitmentByProject(s.optJSONArray("by_project")),
            byPeriod = parseRecruitmentByPeriod(s.optJSONArray("by_period")),
            availableProjects = parseAvailableProjects(s.optJSONArray("available_projects"))
        )
    }

    suspend fun fetchWorkers(
        page: Int = 1,
        pageSize: Int = 20,
        search: String? = null,
        projectId: String? = null
    ): PartnerWorkersPage {
        val builder = "https://placeholder.local/api/partner/workers".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("page", page.coerceAtLeast(1).toString())
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())
        search?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("search", it) }
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("project_id", it) }
        val json = httpClient.getJson(toRelativePath(builder.build()))
        val w = json.optJSONObject("workers")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu danh sách NLĐ của Vendor.")
        val itemsArr = w.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until itemsArr.length()) {
                val obj = itemsArr.optJSONObject(i) ?: continue
                add(
                    PartnerWorkerItem(
                        entryId = obj.optNullableString("entry_id").orEmpty(),
                        fullName = obj.optNullableString("full_name"),
                        employeeCode = obj.optNullableString("employee_code").orEmpty(),
                        projectId = obj.optNullableString("project_id").orEmpty(),
                        projectName = obj.optNullableString("project_name").orEmpty(),
                        firstWorkDate = obj.optNullableString("first_work_date").orEmpty(),
                        employmentStatus = obj.optNullableString("employment_status") ?: "UNCONFIRMED"
                    )
                )
            }
        }
        return PartnerWorkersPage(
            items = items,
            total = w.optInt("total", items.size),
            page = w.optInt("page", 1).coerceAtLeast(1),
            pageSize = w.optInt("page_size", 20).coerceAtLeast(1),
            availableProjects = parseAvailableProjects(w.optJSONArray("available_projects"))
        )
    }

    suspend fun fetchFinanceOverview(
        projectId: String? = null,
        contractType: String = "all",
        periodMode: String? = null,
        periodId: String? = null,
        month: String? = null,
        fromDate: String? = null,
        toDate: String? = null
    ): PartnerFinanceOverview {
        val builder = "https://placeholder.local/api/partner/finance".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("contract_type", contractType)
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("project_id", it) }
        val cleanPeriodId = periodId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanPeriodMode = periodMode?.trim()?.lowercase(Locale.US)?.takeIf { it.isNotEmpty() }
        val cleanMonth = month?.trim()?.takeIf { it.isNotEmpty() }
        val cleanFromDate = fromDate?.trim()?.takeIf { it.isNotEmpty() }
        val cleanToDate = toDate?.trim()?.takeIf { it.isNotEmpty() }
        when {
            cleanPeriodId != null -> builder.addQueryParameter("period_id", cleanPeriodId)
            cleanPeriodMode in setOf("current", "all") -> builder.addQueryParameter("period_mode", cleanPeriodMode)
            cleanMonth != null -> builder.addQueryParameter("month", cleanMonth)
            cleanFromDate != null && cleanToDate != null -> {
                builder.addQueryParameter("from_date", cleanFromDate)
                builder.addQueryParameter("to_date", cleanToDate)
            }
        }
        val json = httpClient.getJson(toRelativePath(builder.build()))
        val ov = json.optJSONObject("overview")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu tổng quan Sổ công nợ.")
        val sum = ov.optJSONObject("summary") ?: JSONObject()
        val partner = parsePartnerSummary(ov.optJSONObject("partner"))
        val periods = parseSafePeriods(ov.optJSONArray("periods"))
        val periodWindow = parseOverviewPeriodWindow(ov.optJSONObject("period_window") ?: json.optJSONObject("period_window"))
        val ledgersArr = ov.optJSONArray("sub_ledgers") ?: JSONArray()
        val ledgers = buildList {
            for (i in 0 until ledgersArr.length()) {
                val o = ledgersArr.optJSONObject(i) ?: continue
                add(
                    PartnerFinanceSubLedger(
                        bookKey = o.optString("book_key", ""),
                        ledgerScope = o.optString("ledger_scope", ""),
                        projectId = o.optNullableString("project_id"),
                        projectDisplayName = o.optNullableString("project_display_name"),
                        contractType = o.optString("contract_type", ""),
                        currentBalanceMinor = o.optString("current_balance_minor", "0"),
                        balanceDirection = o.optString("balance_direction", "BALANCED"),
                        payableMinor = o.optString("payable_minor", "0"),
                        advanceMinor = o.optString("advance_minor", "0"),
                        entryCount = o.optInt("entry_count", 0),
                        latestEffectiveDate = o.optNullableString("latest_effective_date"),
                        overduePayableMinor = o.optNullableString("overdue_payable_minor"),
                        overdueEntryCount = o.optInt("overdue_entry_count", 0),
                        openingBalanceMinor = o.optNullableString("opening_balance_minor"),
                        periodPayableMinor = o.optNullableString("period_payable_minor"),
                        periodPaidMinor = o.optNullableString("period_paid_minor"),
                        periodPaymentMinor = o.optNullableString("period_payment_minor"),
                        periodAdvanceOffsetMinor = o.optNullableString("period_advance_offset_minor"),
                        periodEntryCount = o.optNullableInt("period_entry_count")
                    )
                )
            }
        }
        val projectsArr = ov.optJSONArray("available_projects") ?: JSONArray()
        val projects = buildList {
            for (i in 0 until projectsArr.length()) {
                val p = projectsArr.optJSONObject(i) ?: continue
                add(
                    PartnerAvailableProject(
                        projectId = p.optString("project_id", ""),
                        projectName = p.optString("display_name", ""),
                        active = p.optBoolean("active", true)
                    )
                )
            }
        }
        val vendorDisplayName = partner?.displayName?.takeIf { it.isNotEmpty() }
            ?: ov.optJSONObject("vendor")?.optString("display_name", "").orEmpty()
        return PartnerFinanceOverview(
            vendorDisplayName = vendorDisplayName,
            summary = PartnerFinanceSummary(
                payableMinor = sum.optString("payable_minor", "0"),
                subLedgerAdvanceMinor = sum.optString("sub_ledger_advance_minor", "0"),
                sharedAdvanceBalanceMinor = sum.optString("shared_advance_balance_minor", "0"),
                sharedAdvanceMovementCount = sum.optInt("shared_advance_movement_count", 0),
                subLedgerCount = sum.optInt("sub_ledger_count", ledgers.size),
                hasAnyLedger = sum.optBoolean("has_any_ledger", false),
                overduePayableMinor = sum.optNullableString("overdue_payable_minor"),
                overdueEntryCount = sum.optInt("overdue_entry_count", 0),
                totalOpeningBalanceMinor = sum.optNullableString("total_opening_balance_minor"),
                totalPeriodPayableMinor = sum.optNullableString("total_period_payable_minor"),
                totalPeriodPaidMinor = sum.optNullableString("total_period_paid_minor")
            ),
            subLedgers = ledgers,
            availableProjects = projects,
            partner = partner,
            periods = periods,
            periodWindow = periodWindow
        )
    }

    suspend fun fetchFinanceTransactions(
        projectId: String? = null,
        contractType: String = "all",
        month: String? = null,
        category: String = "all",
        page: Int = 1,
        pageSize: Int = 25,
        periodId: String? = null,
        dueStatus: String? = null
    ): PartnerFinanceTransactionsPage {
        val builder = "https://placeholder.local/api/partner/finance/transactions".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("contract_type", contractType)
            .addQueryParameter("category", category)
            .addQueryParameter("page", page.coerceAtLeast(1).toString())
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("project_id", it) }
        val cleanPeriodId = periodId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanPeriodId != null) {
            builder.addQueryParameter("period_id", cleanPeriodId)
        } else {
            month?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("month", it) }
        }
        dueStatus?.trim()?.takeIf { it.isNotEmpty() && !it.equals("all", ignoreCase = true) }?.let {
            builder.addQueryParameter("due_status", it.uppercase(Locale.US))
        }
        val json = httpClient.getJson(toRelativePath(builder.build()))
        val tx = json.optJSONObject("transactions")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu danh sách giao dịch công nợ.")
        val filtersObj = tx.optJSONObject("filters")
        val pg = tx.optJSONObject("pagination") ?: JSONObject()
        val arr = tx.optJSONArray("items") ?: JSONArray()
        val items = buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(
                    PartnerFinanceTransactionItem(
                        transactionId = o.optString("transaction_id", ""),
                        sourceKind = o.optString("source_kind", ""),
                        ledgerScope = o.optString("ledger_scope", ""),
                        effectiveDate = o.optString("effective_date", ""),
                        documentNo = o.optString("document_no", ""),
                        projectDisplayName = o.optNullableString("project_display_name"),
                        contractType = o.optNullableString("contract_type"),
                        transactionType = o.optString("transaction_type", ""),
                        transactionCategory = o.optString("transaction_category", ""),
                        amountMinor = o.optString("amount_minor", "0"),
                        balanceDeltaMinor = o.optString("balance_delta_minor", "0"),
                        balanceAfterMinor = o.optString("balance_after_minor", "0"),
                        isReversed = o.optBoolean("is_reversed", false),
                        dueDate = o.optNullableString("due_date"),
                        referenceDocumentNo = o.optNullableString("reference_document_no"),
                        taxType = o.optNullableString("tax_type"),
                        remainingPayableMinor = o.optNullableString("remaining_payable_minor"),
                        dueStatus = o.optNullableString("due_status"),
                        overdueDays = if (o.has("overdue_days") && !o.isNull("overdue_days")) {
                            o.optInt("overdue_days")
                        } else {
                            null
                        },
                        reversedDocumentNo = o.optNullableString("reversed_document_no")
                    )
                )
            }
        }
        return PartnerFinanceTransactionsPage(
            page = pg.optInt("page", page),
            pageSize = pg.optInt("page_size", pageSize),
            totalCount = pg.optInt("total_count", items.size),
            totalPages = pg.optInt("total_pages", 1),
            items = items,
            month = filtersObj?.optNullableString("month"),
            periodId = filtersObj?.optNullableString("period_id"),
            dueStatus = filtersObj?.optNullableString("due_status")
        )
    }

    suspend fun fetchFinanceMonthlyReport(
        month: String? = PartnerFinanceFormatters.currentYearMonthVn(),
        projectId: String? = null,
        contractType: String = "all",
        periodId: String? = null
    ): PartnerFinanceMonthlyReport {
        val builder = "https://placeholder.local/api/partner/finance/monthly".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("contract_type", contractType)
        val cleanPeriodId = periodId?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanPeriodId != null) {
            builder.addQueryParameter("period_id", cleanPeriodId)
        } else {
            val resolvedMonth = month?.trim()?.takeIf { it.isNotEmpty() }
                ?: PartnerFinanceFormatters.currentYearMonthVn()
            builder.addQueryParameter("month", resolvedMonth)
        }
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("project_id", it) }
        val json = httpClient.getJson(toRelativePath(builder.build()))
        val rep = json.optJSONObject("report")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu báo cáo công nợ theo tháng.")
        val partner = parsePartnerSummary(rep.optJSONObject("partner"))
        val period = parseResolvedPeriodWindow(rep.optJSONObject("period"))
        val filtersObj = rep.optJSONObject("filters")
        val resolvedFilterMonth = if (filtersObj != null && filtersObj.has("month")) {
            filtersObj.optNullableString("month")
        } else {
            month
        }
        val tot = rep.optJSONObject("totals") ?: JSONObject()
        val rowsArr = rep.optJSONArray("rows") ?: JSONArray()
        val rows = buildList {
            for (i in 0 until rowsArr.length()) {
                val r = rowsArr.optJSONObject(i) ?: continue
                add(
                    PartnerFinanceMonthlyRow(
                        bookKey = r.optString("book_key", ""),
                        projectId = r.optString("project_id", ""),
                        projectDisplayName = r.optString("project_display_name", ""),
                        contractType = r.optString("contract_type", ""),
                        balanceBeforeMonthMinor = r.optString("balance_before_month_minor", "0"),
                        obligationsInMonthMinor = r.optString("obligations_in_month_minor", "0"),
                        paidAndAdvancedInMonthMinor = r.optString("paid_and_advanced_in_month_minor", "0"),
                        closingBalanceMinor = r.optString("closing_balance_minor", "0"),
                        closingDirection = r.optString("closing_direction", "BALANCED"),
                        inMonthEntryCount = r.optInt("in_month_entry_count", 0),
                        overduePayableMinor = r.optNullableString("overdue_payable_minor"),
                        overdueEntryCount = r.optInt("overdue_entry_count", 0)
                    )
                )
            }
        }
        val legacyArr = rep.optJSONArray("legacy_rows") ?: JSONArray()
        val legacyRows = buildList {
            for (i in 0 until legacyArr.length()) {
                val r = legacyArr.optJSONObject(i) ?: continue
                add(
                    PartnerFinanceMonthlyLegacyRow(
                        balanceBeforeMonthMinor = r.optNullableString("balance_before_month_minor") ?: "0",
                        obligationsInMonthMinor = r.optNullableString("obligations_in_month_minor") ?: "0",
                        paidAndAdvancedInMonthMinor = r.optNullableString("paid_and_advanced_in_month_minor") ?: "0",
                        closingBalanceMinor = r.optNullableString("closing_balance_minor") ?: "0",
                        closingDirection = r.optNullableString("closing_direction") ?: "BALANCED",
                        inMonthEntryCount = r.optInt("in_month_entry_count", 0),
                        overduePayableMinor = r.optNullableString("overdue_payable_minor"),
                        overdueEntryCount = r.optInt("overdue_entry_count", 0)
                    )
                )
            }
        }
        return PartnerFinanceMonthlyReport(
            month = resolvedFilterMonth,
            totals = PartnerFinanceMonthlyTotals(
                subLedgerCount = tot.optInt("sub_ledger_count", rows.size),
                obligationsInMonthMinor = tot.optString("obligations_in_month_minor", "0"),
                paidInMonthMinor = tot.optString("paid_in_month_minor", "0"),
                advancedInMonthMinor = tot.optString("advanced_in_month_minor", "0"),
                closingPayableMinor = tot.optString("closing_payable_minor", "0"),
                closingAdvanceMinor = tot.optString("closing_advance_minor", "0"),
                overduePayableMinor = tot.optNullableString("overdue_payable_minor"),
                overdueEntryCount = tot.optInt("overdue_entry_count", 0)
            ),
            rows = rows,
            legacyRows = legacyRows,
            partner = partner,
            period = period
        )
    }

    private fun parsePartnerSummary(obj: JSONObject?): PartnerFinancePartnerSummary? {
        if (obj == null) return null
        val partnerKind = obj.optString("partner_kind", "").trim()
        val partnerId = obj.optString("partner_id", "").trim()
        if (partnerKind.isEmpty() || partnerId.isEmpty()) return null
        return PartnerFinancePartnerSummary(
            partnerKind = partnerKind,
            partnerId = partnerId,
            displayName = obj.optString("display_name", "").trim(),
            taxType = obj.optNullableString("tax_type")
        )
    }

    private fun parseSafePeriods(arr: JSONArray?): List<PartnerFinanceSafePeriod> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val periodId = o.optString("period_id", "").trim()
            val periodCode = o.optString("period_code", "").trim()
            val label = o.optString("label", "").trim()
            val startDate = o.optString("start_date", "").trim()
            val endDate = o.optString("end_date", "").trim()
            val status = o.optString("status", "").trim()
            if (periodId.isEmpty() || label.isEmpty()) continue
            add(
                PartnerFinanceSafePeriod(
                    periodId = periodId,
                    periodCode = periodCode,
                    label = label,
                    startDate = startDate,
                    endDate = endDate,
                    status = status
                )
            )
        }
    }

    private fun parseOverviewPeriodWindow(obj: JSONObject?): PartnerFinancePeriodWindow? {
        if (obj == null) return null
        val parsed = PartnerFinancePeriodWindow(
            mode = obj.optNullableString("mode"),
            periodId = obj.optNullableString("period_id"),
            periodCode = obj.optNullableString("period_code"),
            label = obj.optNullableString("label"),
            startDate = obj.optNullableString("start_date"),
            endDate = obj.optNullableString("end_date"),
            status = obj.optNullableString("status"),
            month = obj.optNullableString("month")
        )
        return if (parsed == PartnerFinancePeriodWindow()) null else parsed
    }

    private fun parseResolvedPeriodWindow(obj: JSONObject?): PartnerFinanceResolvedPeriodWindow? {
        if (obj == null) return null
        val startDate = obj.optString("start_date", "").trim()
        val endDate = obj.optString("end_date", "").trim()
        if (startDate.isEmpty() || endDate.isEmpty()) return null
        return PartnerFinanceResolvedPeriodWindow(
            periodId = obj.optNullableString("period_id"),
            periodCode = obj.optNullableString("period_code"),
            label = obj.optNullableString("label"),
            startDate = startDate,
            endDate = endDate,
            status = obj.optNullableString("status"),
            month = obj.optNullableString("month")
        )
    }

    private fun parseRecruitmentByProject(arr: JSONArray?): List<PartnerRecruitmentProjectRow> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                PartnerRecruitmentProjectRow(
                    projectId = o.optString("project_id", ""),
                    projectName = o.optString("project_name", ""),
                    totalWorkers = o.optInt("total_workers", 0),
                    onCount = o.optInt("on_count", 0),
                    offCount = o.optInt("off_count", 0),
                    unconfirmedCount = o.optInt("unconfirmed_count", 0)
                )
            )
        }
    }

    private fun parseRecruitmentByPeriod(arr: JSONArray?): List<PartnerRecruitmentPeriodRow> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                PartnerRecruitmentPeriodRow(
                    periodKey = o.optString("period_key", ""),
                    totalWorkers = o.optInt("total_workers", 0),
                    onCount = o.optInt("on_count", 0),
                    offCount = o.optInt("off_count", 0),
                    unconfirmedCount = o.optInt("unconfirmed_count", 0)
                )
            )
        }
    }

    private fun parseAvailableProjects(arr: JSONArray?): List<PartnerAvailableProject> = buildList {
        if (arr == null) return@buildList
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            add(
                PartnerAvailableProject(
                    projectId = o.optString("project_id", ""),
                    projectName = o.optString("project_name", "")
                        .ifEmpty { o.optString("display_name", "") },
                    workerCount = o.optInt("worker_count", 0),
                    active = o.optBoolean("active", true)
                )
            )
        }
    }

    private fun toRelativePath(url: HttpUrl): String =
        url.encodedPath + (url.encodedQuery?.let { "?$it" } ?: "")

    private fun JSONObject.optNullableString(key: String): String? {
        if (!has(key) || isNull(key)) return null
        return optString(key, "").trim().ifEmpty { null }
    }

    private fun JSONObject.optNullableInt(key: String): Int? {
        if (!has(key) || isNull(key)) return null
        return when (val raw = opt(key)) {
            is Int -> raw
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull()
            else -> null
        }
    }
}

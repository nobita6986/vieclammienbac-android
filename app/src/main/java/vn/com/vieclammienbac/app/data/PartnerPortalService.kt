package vn.com.vieclammienbac.app.data

import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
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

data class PartnerFinanceSummary(
    val payableMinor: String,
    val subLedgerAdvanceMinor: String,
    val sharedAdvanceBalanceMinor: String,
    val sharedAdvanceMovementCount: Int,
    val subLedgerCount: Int,
    val hasAnyLedger: Boolean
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
    val latestEffectiveDate: String?
)

data class PartnerFinanceOverview(
    val vendorDisplayName: String,
    val summary: PartnerFinanceSummary,
    val subLedgers: List<PartnerFinanceSubLedger>,
    val availableProjects: List<PartnerAvailableProject>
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
    val isReversed: Boolean
)

data class PartnerFinanceTransactionsPage(
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val totalPages: Int,
    val items: List<PartnerFinanceTransactionItem>
)

data class PartnerFinanceMonthlyTotals(
    val subLedgerCount: Int,
    val obligationsInMonthMinor: String,
    val paidInMonthMinor: String,
    val advancedInMonthMinor: String,
    val closingPayableMinor: String,
    val closingAdvanceMinor: String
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
    val inMonthEntryCount: Int
)

data class PartnerFinanceMonthlyReport(
    val month: String,
    val totals: PartnerFinanceMonthlyTotals,
    val rows: List<PartnerFinanceMonthlyRow>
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
        "ADVANCE" -> "Vendor đang dư ứng"
        else -> "Cân bằng"
    }

    fun contractTypeLabel(code: String?): String = when (code?.trim()?.uppercase(Locale.US)) {
        "ALL", null, "" -> "Tất cả loại HĐ"
        "SEASONAL" -> "Thời vụ"
        "OFFICIAL" -> "Chính thức"
        "UNCLASSIFIED" -> "Chưa phân loại"
        else -> code.trim()
    }
}

class PartnerPortalService(
    private val httpClient: PortalHttpClient
) {
    suspend fun fetchProfile(): PartnerProfile {
        val json = httpClient.getJson("/api/partner/profile")
        val p = json.optJSONObject("profile")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu thông tin hồ sơ đối tác.")
        return PartnerProfile(
            displayName = p.optString("display_name", "").trim(),
            address = p.optString("address", "").trim(),
            phone = p.optString("phone", "").trim(),
            partnerCode = p.optString("partner_code", "").trim(),
            partnerKind = p.optString("partner_kind", "").trim(),
            version = p.optInt("version", 1)
        )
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
        return PartnerProfile(
            displayName = p.optString("display_name", "").trim(),
            address = p.optString("address", "").trim(),
            phone = p.optString("phone", "").trim(),
            partnerCode = p.optString("partner_code", "").trim(),
            partnerKind = p.optString("partner_kind", "").trim(),
            version = p.optInt("version", expectedVersion)
        )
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
            vendorId = s.optString("vendor_id", ""),
            vendorName = s.optString("vendor_name", ""),
            dateFrom = s.optString("date_from", ""),
            dateTo = s.optString("date_to", ""),
            projectId = s.optNullableString("project_id"),
            groupBy = s.optString("group_by", "month"),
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
                        entryId = obj.optString("entry_id", ""),
                        fullName = obj.optNullableString("full_name"),
                        employeeCode = obj.optString("employee_code", ""),
                        projectId = obj.optString("project_id", ""),
                        projectName = obj.optString("project_name", ""),
                        firstWorkDate = obj.optString("first_work_date", ""),
                        employmentStatus = obj.optString("employment_status", "UNCONFIRMED")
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
        contractType: String = "all"
    ): PartnerFinanceOverview {
        val builder = "https://placeholder.local/api/partner/finance".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("contract_type", contractType)
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("project_id", it) }
        val json = httpClient.getJson(toRelativePath(builder.build()))
        val ov = json.optJSONObject("overview")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu tổng quan Sổ công nợ.")
        val sum = ov.optJSONObject("summary") ?: JSONObject()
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
                        latestEffectiveDate = o.optNullableString("latest_effective_date")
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
        return PartnerFinanceOverview(
            vendorDisplayName = ov.optJSONObject("vendor")?.optString("display_name", "") ?: "",
            summary = PartnerFinanceSummary(
                payableMinor = sum.optString("payable_minor", "0"),
                subLedgerAdvanceMinor = sum.optString("sub_ledger_advance_minor", "0"),
                sharedAdvanceBalanceMinor = sum.optString("shared_advance_balance_minor", "0"),
                sharedAdvanceMovementCount = sum.optInt("shared_advance_movement_count", 0),
                subLedgerCount = sum.optInt("sub_ledger_count", ledgers.size),
                hasAnyLedger = sum.optBoolean("has_any_ledger", false)
            ),
            subLedgers = ledgers,
            availableProjects = projects
        )
    }

    suspend fun fetchFinanceTransactions(
        projectId: String? = null,
        contractType: String = "all",
        month: String? = null,
        category: String = "all",
        page: Int = 1,
        pageSize: Int = 25
    ): PartnerFinanceTransactionsPage {
        val builder = "https://placeholder.local/api/partner/finance/transactions".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("contract_type", contractType)
            .addQueryParameter("category", category)
            .addQueryParameter("page", page.coerceAtLeast(1).toString())
            .addQueryParameter("page_size", pageSize.coerceIn(1, 100).toString())
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("project_id", it) }
        month?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("month", it) }
        val json = httpClient.getJson(toRelativePath(builder.build()))
        val tx = json.optJSONObject("transactions")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu danh sách giao dịch công nợ.")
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
                        isReversed = o.optBoolean("is_reversed", false)
                    )
                )
            }
        }
        return PartnerFinanceTransactionsPage(
            page = pg.optInt("page", page),
            pageSize = pg.optInt("page_size", pageSize),
            totalCount = pg.optInt("total_count", items.size),
            totalPages = pg.optInt("total_pages", 1),
            items = items
        )
    }

    suspend fun fetchFinanceMonthlyReport(
        month: String,
        projectId: String? = null,
        contractType: String = "all"
    ): PartnerFinanceMonthlyReport {
        val builder = "https://placeholder.local/api/partner/finance/monthly".toHttpUrlOrNull()!!.newBuilder()
            .addQueryParameter("month", month)
            .addQueryParameter("contract_type", contractType)
        projectId?.trim()?.takeIf { it.isNotEmpty() }?.let { builder.addQueryParameter("project_id", it) }
        val json = httpClient.getJson(toRelativePath(builder.build()))
        val rep = json.optJSONObject("report")
            ?: throw PortalApiException(200, "CONTRACT_INVALID", message = "Thiếu báo cáo công nợ theo tháng.")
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
                        inMonthEntryCount = r.optInt("in_month_entry_count", 0)
                    )
                )
            }
        }
        return PartnerFinanceMonthlyReport(
            month = rep.optJSONObject("filters")?.optString("month", month) ?: month,
            totals = PartnerFinanceMonthlyTotals(
                subLedgerCount = tot.optInt("sub_ledger_count", rows.size),
                obligationsInMonthMinor = tot.optString("obligations_in_month_minor", "0"),
                paidInMonthMinor = tot.optString("paid_in_month_minor", "0"),
                advancedInMonthMinor = tot.optString("advanced_in_month_minor", "0"),
                closingPayableMinor = tot.optString("closing_payable_minor", "0"),
                closingAdvanceMinor = tot.optString("closing_advance_minor", "0")
            ),
            rows = rows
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
}

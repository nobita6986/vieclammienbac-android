package vn.com.vieclammienbac.app

import android.net.Uri
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.com.vieclammienbac.app.data.CookieCipher
import vn.com.vieclammienbac.app.data.DeepLinkDecision
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.NotificationInboxTab
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PortalRouteGuard
import vn.com.vieclammienbac.app.data.PublicJobsContract
import vn.com.vieclammienbac.app.data.WorkerAccountInfo
import vn.com.vieclammienbac.app.data.WorkerPayrollSubTab
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.ui.components.PortalLegalUrls
import vn.com.vieclammienbac.app.ui.screens.formatWorkdayCheckCountdown

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkerPayrollAndPrivacyContractTest {

    private val servers = mutableListOf<MockWebServer>()

    @After
    fun tearDown() {
        servers.forEach { runCatching { it.shutdown() } }
        servers.clear()
    }

    private fun testCipher(): CookieCipher = object : CookieCipher {
        override fun encrypt(plainBytes: ByteArray): ByteArray = plainBytes.reversedArray()
        override fun decrypt(cipherBytes: ByteArray): ByteArray = cipherBytes.reversedArray()
    }

    private fun startServer(): MockWebServer = MockWebServer().apply {
        start()
        servers.add(this)
    }

    @Test
    fun workdayCheck_parsesForwardCompatibleJsonConfirmsAndSubmitsDispute() = runBlocking {
        val server = startServer()
        val rowId = "11111111-1111-4111-8111-111111111111"
        val periodId = "22222222-2222-4222-8222-222222222222"
        val entryId = "33333333-3333-4333-8333-333333333333"
        val idemKey = "44444444-4444-4444-8444-444444444444"

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "future_top_level_key": "ignored",
                  "worker": {
                    "worker_account_id": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
                    "worker_id": "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb",
                    "worker_code": "NLD-001",
                    "display_name": "Nguyễn Văn An"
                  },
                  "periods": [
                    {
                      "period_id": "$periodId",
                      "period_code": "2026-12",
                      "label": "Kỳ 12/2026",
                      "default_start_date": "2026-12-01",
                      "default_end_date": "2026-12-31",
                      "status": "OPEN",
                      "extra_period_field": true
                    }
                  ],
                  "items": [
                    {
                      "row_id": "$rowId",
                      "batch_id": "cccccccc-cccc-4ccc-8ccc-cccccccccccc",
                      "period_id": "$periodId",
                      "period_code": "2026-12",
                      "period_label": "Kỳ 12/2026",
                      "project_id": "PRJ_ALPHA",
                      "project_name": "Dự án Alpha",
                      "entry_id": "$entryId",
                      "employee_code": "NV-001",
                      "total_workdays": 26,
                      "hc_workdays": 24,
                      "cn_workdays": 2,
                      "holiday_workdays": 0,
                      "prev_month_workdays": null,
                      "total_hours": 220.5,
                      "match_tier": "AUTO_DETERMINISTIC",
                      "published_at": "2026-12-30T08:00:00Z",
                      "check_opened_at": "2026-12-30T08:00:00Z",
                      "check_deadline_at": "2027-01-02T08:00:00Z",
                      "workday_finalized_at": null,
                      "check_window_days": 3,
                      "check_window_status": "OPEN",
                      "confirmation_state": null,
                      "confirmed_at": null,
                      "worker_note": null,
                      "dispute_request_id": null,
                      "dispute_request_code": null,
                      "dispute_status": null,
                      "can_confirm": true,
                      "can_dispute": true,
                      "future_item_flag": 42
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "already_confirmed": false,
                  "confirmation": {
                    "confirmation_id": "55555555-5555-4555-8555-555555555555",
                    "row_id": "$rowId",
                    "period_id": "$periodId",
                    "project_id": "PRJ_ALPHA",
                    "confirmation_state": "CONFIRMED_BY_WORKER",
                    "confirmed_at": "2026-12-30T10:00:00Z",
                    "worker_note": null
                  }
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """
                {
                  "ok": true,
                  "data": {
                    "dispute": {
                      "request_id": "66666666-6666-4666-8666-666666666666",
                      "request_code": "KN-2026-001",
                      "status": "OPEN",
                      "project_id": "PRJ_ALPHA",
                      "period_id": "$periodId"
                    }
                  }
                }
                """.trimIndent()
            )
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val list = service.fetchWorkdayChecks(periodId = periodId)
        assertFalse(list.featureUnavailable)
        assertEquals(1, list.periods.size)
        assertEquals(1, list.items.size)
        assertEquals(26.0, list.items[0].totalWorkdays ?: 0.0, 0.001)
        assertTrue(list.items[0].canConfirm)
        assertTrue(list.items[0].canDispute)
        assertEquals("/api/worker/workday-check?period_id=$periodId", server.takeRequest().path)

        val confirmRes = service.confirmWorkdayCheck(rowId = rowId)
        assertEquals("CONFIRMED_BY_WORKER", confirmRes.confirmationState)
        assertFalse(confirmRes.alreadyConfirmed)
        val confirmReq = server.takeRequest()
        assertEquals("/api/worker/workday-check/confirm", confirmReq.path)
        assertEquals(httpClient.origin, confirmReq.getHeader("Origin"))
        assertEquals(rowId, JSONObject(confirmReq.body.readUtf8()).getString("row_id"))

        val disputeRes = service.submitWorkdayDispute(
            entryId = entryId,
            periodId = periodId,
            reasonCode = "MISSING_WORKDAYS",
            reasonText = "Em đi làm đủ 26 ngày nhưng bảng công thiếu 2 ngày",
            expectedWorkdays = 26.0,
            idempotencyKey = idemKey
        )
        assertEquals("KN-2026-001", disputeRes.requestCode)
        val disputeReq = server.takeRequest()
        assertEquals("/api/worker/disputes", disputeReq.path)
        assertEquals(idemKey, disputeReq.getHeader("Idempotency-Key"))
        val disputeBody = JSONObject(disputeReq.body.readUtf8())
        assertEquals(entryId, disputeBody.getString("entry_id"))
        assertEquals(periodId, disputeBody.getString("period_id"))
        assertEquals("MISSING_WORKDAYS", disputeBody.getString("reason_code"))
        assertEquals(26.0, disputeBody.getDouble("expected_workdays"), 0.001)
    }

    @Test
    fun payslips_parsesForwardCompatibleJsonConfirmsAndDisputes() = runBlocking {
        val server = startServer()
        val rowId = "11111111-1111-4111-8111-111111111112"
        val periodId = "22222222-2222-4222-8222-222222222223"
        val idemKey = "77777777-7777-4777-8777-777777777777"

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "worker": {
                    "worker_account_id": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
                    "display_name": "Nguyễn Văn An"
                  },
                  "periods": [
                    {
                      "period_id": "$periodId",
                      "period_code": "2026-12",
                      "label": "Kỳ 12/2026",
                      "default_start_date": "2026-12-01",
                      "default_end_date": "2026-12-31",
                      "status": "OPEN"
                    }
                  ],
                  "items": [
                    {
                      "payslip_row_id": "$rowId",
                      "payslip_batch_id": "cccccccc-cccc-4ccc-8ccc-ccccccccccc1",
                      "period_id": "$periodId",
                      "period_code": "2026-12",
                      "period_label": "Kỳ 12/2026",
                      "project_id": "PRJ_ALPHA",
                      "project_name": "Dự án Alpha",
                      "entry_id": "33333333-3333-4333-8333-333333333334",
                      "employee_code": "NV-001",
                      "total_workdays": 26,
                      "base_salary_vnd": "7500000",
                      "overtime_salary_vnd": "2100000",
                      "allowance_bonus_vnd": "900000",
                      "gross_income_vnd": "10500000",
                      "advance_deduction_vnd": "1500000",
                      "system_advance_deduction_vnd": "1500000",
                      "other_deduction_vnd": "0",
                      "net_pay_vnd": "9000000",
                      "payment_status": "PAID",
                      "published_at": "2026-12-30T08:00:00Z",
                      "paid_at": "2026-12-30T15:00:00Z",
                      "confirmation_state": null,
                      "confirmed_at": null,
                      "worker_note": null,
                      "dispute_request_id": null,
                      "dispute_request_code": null,
                      "dispute_status": null,
                      "can_confirm": true,
                      "can_dispute": true,
                      "extra_future_payslip_field": "ok"
                    }
                  ]
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "already_confirmed": false,
                  "confirmation": {
                    "confirmation_id": "88888888-8888-4888-8888-888888888888",
                    "payslip_row_id": "$rowId",
                    "period_id": "$periodId",
                    "project_id": "PRJ_ALPHA",
                    "confirmation_state": "CONFIRMED_BY_WORKER",
                    "confirmed_at": "2026-12-30T16:00:00Z",
                    "dispute_request_id": null,
                    "worker_note": null
                  },
                  "dispute": null
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "already_confirmed": false,
                  "confirmation": {
                    "confirmation_id": "99999999-9999-4999-8999-999999999999",
                    "payslip_row_id": "$rowId",
                    "period_id": "$periodId",
                    "project_id": "PRJ_ALPHA",
                    "confirmation_state": "DISPUTED",
                    "confirmed_at": "2026-12-30T16:05:00Z",
                    "dispute_request_id": "66666666-6666-4666-8666-666666666667",
                    "worker_note": null
                  },
                  "dispute": {
                    "request_id": "66666666-6666-4666-8666-666666666667",
                    "request_code": "KN-LUONG-001",
                    "status": "OPEN",
                    "project_id": "PRJ_ALPHA",
                    "period_id": "$periodId"
                  }
                }
                """.trimIndent()
            )
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val list = service.fetchPayslips()
        assertEquals(1, list.items.size)
        assertEquals("9000000", list.items[0].netPayVnd)
        assertEquals("1500000", list.items[0].advanceDeductionVnd)
        assertEquals("PAID", list.items[0].paymentStatus)
        assertEquals("/api/worker/payslips", server.takeRequest().path)

        val confirmRes = service.confirmPayslip(payslipRowId = rowId)
        assertEquals("CONFIRMED_BY_WORKER", confirmRes.confirmationState)
        assertNull(confirmRes.dispute)
        val confirmReq = server.takeRequest()
        assertEquals("/api/worker/payslips/$rowId/confirm", confirmReq.path)
        assertEquals("CONFIRM", JSONObject(confirmReq.body.readUtf8()).getString("action"))

        val disputeRes = service.disputePayslip(
            payslipRowId = rowId,
            reasonText = "Khấu trừ ứng lương lệch 500k",
            idempotencyKey = idemKey
        )
        assertEquals("DISPUTED", disputeRes.confirmationState)
        assertEquals("KN-LUONG-001", disputeRes.dispute?.requestCode)
        val disputeReq = server.takeRequest()
        assertEquals(idemKey, disputeReq.getHeader("Idempotency-Key"))
        val disputeBody = JSONObject(disputeReq.body.readUtf8())
        assertEquals("DISPUTE", disputeBody.getString("action"))
        assertEquals("Khấu trừ ứng lương lệch 500k", disputeBody.getString("reason_text"))
    }

    @Test
    fun countdownFormatting_handlesDaysHoursMinutesAndExpired() {
        val baseNow = 1_767_000_000_000L // arbitrary epoch
        val inTwoDaysThreeHours = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date(baseNow + (2 * 24 + 3) * 3_600_000L))
        val c1 = formatWorkdayCheckCountdown(inTwoDaysThreeHours, baseNow)
        assertFalse(c1.expired)
        assertEquals("Còn 2 ngày 3 giờ", c1.label)

        val past = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.format(java.util.Date(baseNow - 60_000L))
        val c2 = formatWorkdayCheckCountdown(past, baseNow)
        assertTrue(c2.expired)
        assertEquals("Đã hết thời gian check công", c2.label)
    }

    @Test
    fun legalUrlsAndQuickApplyCampaignId_followPlanA2() {
        assertEquals("https://x-ai.click/chinh-sach-bao-mat", PortalLegalUrls.privacyPolicyUrl("https://x-ai.click/"))
        assertEquals("https://x-ai.click/xoa-du-lieu", PortalLegalUrls.dataDeletionUrl("https://x-ai.click"))
        assertEquals("https://hrpartner.vn/chinh-sach-bao-mat", PortalLegalUrls.privacyPolicyUrl("https://hrpartner.vn"))

        val campaignUuid = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val guestPayload = PublicJobsContract.buildQuickApplyPayload(
            applicantName = "Nguyễn Văn A",
            applicantPhone = "0912345678",
            idempotencyKey = "vlmb_test_idemp_00001234",
            campaignId = campaignUuid
        )
        assertEquals(campaignUuid, guestPayload.getString("campaign_id"))

        val workerPayload = PublicJobsContract.buildWorkerProfileApplyPayload(
            supplementalPhone = null,
            idempotencyKey = "vlmb_test_idemp_00001235",
            campaignId = campaignUuid
        )
        assertEquals(campaignUuid, workerPayload.getString("campaign_id"))

        // Invalid non-UUID campaign_id is safely ignored rather than failing submission
        val ignoredPayload = PublicJobsContract.buildQuickApplyPayload(
            applicantName = "Nguyễn Văn A",
            applicantPhone = "0912345678",
            idempotencyKey = "vlmb_test_idemp_00001236",
            campaignId = "not-a-uuid"
        )
        assertFalse(ignoredPayload.has("campaign_id"))
    }

    @Test
    fun deepLinksSectionA3_routeAllStandardizedPathsAndSchemes() {
        val worker = PortalActor(
            appUserId = "w-1",
            displayName = "NLĐ Test",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val slug = "cong-ty-luxshare-11111111-1111-4111-8111-111111111111"
        val campaignUuid = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"

        // vlmb://viec-lam/{slug} and vlmb://jobs/{slug} alias
        val vlmbViecLam = extractPortalDeepLinkPath(Uri.parse("vlmb://viec-lam/$slug?campaign_id=$campaignUuid"))
        assertEquals("/viec-lam/$slug?campaign_id=$campaignUuid", vlmbViecLam)
        val jobDecision = PortalRouteGuard.resolveDeepLink(vlmbViecLam, null) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.JOBS, jobDecision.tab)
        assertEquals(slug, jobDecision.jobSlug)
        assertEquals(campaignUuid, jobDecision.campaignId)

        val vlmbJobsAlias = extractPortalDeepLinkPath(Uri.parse("vlmb://jobs/$slug"))
        assertEquals("/jobs/$slug", vlmbJobsAlias)
        val aliasDecision = PortalRouteGuard.resolveDeepLink(vlmbJobsAlias, null) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.JOBS, aliasDecision.tab)
        assertEquals(slug, aliasDecision.jobSlug)

        // /worker/payroll?tab=check & ?tab=payslips & /worker/salary-advances
        val checkDecision = PortalRouteGuard.resolveDeepLink("/worker/payroll?tab=check", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.WORKER_PAYROLL, checkDecision.tab)
        assertEquals(WorkerPayrollSubTab.WORKDAY_CHECK, checkDecision.payrollSubTab)

        val payslipDecision = PortalRouteGuard.resolveDeepLink("/worker/payroll?tab=payslips", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.WORKER_PAYROLL, payslipDecision.tab)
        assertEquals(WorkerPayrollSubTab.PAYSLIPS, payslipDecision.payrollSubTab)

        val advDecision = PortalRouteGuard.resolveDeepLink("/worker/salary-advances?month=2026-12", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.WORKER_PAYROLL, advDecision.tab)
        assertEquals(WorkerPayrollSubTab.SALARY_ADVANCES, advDecision.payrollSubTab)
        assertEquals("2026-12", advDecision.salaryAdvanceMonth)

        // /worker/complaints/{id} & /worker/referrals
        val complaintDecision = PortalRouteGuard.resolveDeepLink("/worker/complaints/cmp-123", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.WORKER_COMPLAINTS, complaintDecision.tab)
        assertEquals("cmp-123", complaintDecision.complaintId)

        val refDecision = PortalRouteGuard.resolveDeepLink("/worker/referrals", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.WORKER_REFERRALS, refDecision.tab)

        // /worker/notifications & vlmb://notifications
        val workerNotif = PortalRouteGuard.resolveDeepLink("/worker/notifications", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.NOTIFICATIONS, workerNotif.tab)
        assertEquals(NotificationInboxTab.PERSONAL, workerNotif.notificationTab)

        val guestNotifPath = extractPortalDeepLinkPath(Uri.parse("vlmb://notifications"))
        assertEquals("/notifications", guestNotifPath)
        val guestNotif = PortalRouteGuard.resolveDeepLink(guestNotifPath, null) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.NOTIFICATIONS, guestNotif.tab)
        assertEquals(NotificationInboxTab.PROMO, guestNotif.notificationTab)
    }
}

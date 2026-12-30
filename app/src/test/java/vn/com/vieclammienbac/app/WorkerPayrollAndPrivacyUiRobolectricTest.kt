package vn.com.vieclammienbac.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import vn.com.vieclammienbac.app.data.CookieCipher
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.WorkerAccountInfo
import vn.com.vieclammienbac.app.ui.screens.VlmbAppShell
import vn.com.vieclammienbac.app.ui.theme.VlmbTheme
import java.net.InetAddress
import java.util.concurrent.CopyOnWriteArrayList

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w480dp-h1400dp")
class WorkerPayrollAndPrivacyUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val serversToClose = mutableListOf<MockWebServer>()
    private val clientsToClose = mutableListOf<OkHttpClient>()

    @After
    fun tearDown() {
        clientsToClose.forEach { client ->
            runCatching { client.dispatcher.cancelAll() }
            runCatching { client.dispatcher.executorService.shutdownNow() }
            runCatching { client.connectionPool.evictAll() }
        }
        clientsToClose.clear()
        serversToClose.forEach { runCatching { it.shutdown() } }
        serversToClose.clear()
    }

    private fun trackClient(client: PortalHttpClient): PortalHttpClient = client.also {
        clientsToClose.add(it.okHttpClient)
    }

    private fun testCipher(): CookieCipher = object : CookieCipher {
        override fun encrypt(plainBytes: ByteArray): ByteArray = plainBytes.reversedArray()
        override fun decrypt(cipherBytes: ByteArray): ByteArray = cipherBytes.reversedArray()
    }

    private fun waitUntilOrFail(
        label: String,
        timeoutMillis: Long = 20_000,
        condition: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeTestRule.mainClock.advanceTimeByFrame()
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            if (condition()) return
            Thread.sleep(25)
        }
        val tree = runCatching {
            composeTestRule.onRoot(useUnmergedTree = true).printToString()
        }.getOrElse { "<tree error: ${it.message}>" }
        throw AssertionError("$label timed out after ${timeoutMillis}ms:\n$tree")
    }

    @Test
    fun workerPayrollHub_confirmsWorkdayViewsPayslipAndJumpsToSalaryAdvances() {
        val workdayRowId = "11111111-1111-4111-8111-111111111111"
        val payslipRowId = "22222222-2222-4222-8222-222222222222"
        val periodId = "33333333-3333-4333-8333-333333333333"
        val entryId = "44444444-4444-4444-8444-444444444444"
        var workdayConfirmed = false
        var payslipConfirmed = false
        val requestedPaths = CopyOnWriteArrayList<String>()

        val server = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    requestedPaths.add("${request.method} $path")
                    return when {
                        path.startsWith("/api/worker/workday-check") && request.method == "GET" -> {
                            val confirmState = if (workdayConfirmed) "\"CONFIRMED_BY_WORKER\"" else "null"
                            val canConfirm = if (workdayConfirmed) "false" else "true"
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "worker": {"worker_account_id": "wa-1", "display_name": "Nguyễn Văn An"},
                                  "periods": [{"period_id": "$periodId", "period_code": "2026-12", "label": "Kỳ 12/2026", "default_start_date": "2026-12-01", "default_end_date": "2026-12-31", "status": "OPEN"}],
                                  "items": [{
                                    "row_id": "$workdayRowId",
                                    "batch_id": "55555555-5555-4555-8555-555555555555",
                                    "period_id": "$periodId",
                                    "period_code": "2026-12",
                                    "period_label": "Kỳ 12/2026",
                                    "project_id": "PRJ_A",
                                    "project_name": "Dự án Luxshare BG",
                                    "entry_id": "$entryId",
                                    "employee_code": "NV-001",
                                    "total_workdays": 26,
                                    "hc_workdays": 24,
                                    "cn_workdays": 2,
                                    "holiday_workdays": 0,
                                    "prev_month_workdays": null,
                                    "total_hours": 216,
                                    "match_tier": "AUTO_DETERMINISTIC",
                                    "published_at": "2026-12-30T08:00:00Z",
                                    "check_opened_at": "2026-12-30T08:00:00Z",
                                    "check_deadline_at": "2027-01-05T08:00:00Z",
                                    "workday_finalized_at": null,
                                    "check_window_days": 3,
                                    "check_window_status": "OPEN",
                                    "confirmation_state": $confirmState,
                                    "confirmed_at": null,
                                    "worker_note": null,
                                    "dispute_request_id": null,
                                    "dispute_request_code": null,
                                    "dispute_status": null,
                                    "can_confirm": $canConfirm,
                                    "can_dispute": true
                                  }]
                                }
                                """.trimIndent()
                            )
                        }
                        path == "/api/worker/workday-check/confirm" && request.method == "POST" -> {
                            workdayConfirmed = true
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "already_confirmed": false,
                                  "confirmation": {
                                    "confirmation_id": "66666666-6666-4666-8666-666666666666",
                                    "row_id": "$workdayRowId",
                                    "period_id": "$periodId",
                                    "project_id": "PRJ_A",
                                    "confirmation_state": "CONFIRMED_BY_WORKER",
                                    "confirmed_at": "2026-12-30T12:00:00Z",
                                    "worker_note": null
                                  }
                                }
                                """.trimIndent()
                            )
                        }
                        path.startsWith("/api/worker/payslips") && request.method == "GET" -> {
                            val confirmState = if (payslipConfirmed) "\"CONFIRMED_BY_WORKER\"" else "null"
                            val canConfirm = if (payslipConfirmed) "false" else "true"
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "worker": {"worker_account_id": "wa-1", "display_name": "Nguyễn Văn An"},
                                  "periods": [{"period_id": "$periodId", "period_code": "2026-12", "label": "Kỳ 12/2026", "default_start_date": "2026-12-01", "default_end_date": "2026-12-31", "status": "OPEN"}],
                                  "items": [{
                                    "payslip_row_id": "$payslipRowId",
                                    "payslip_batch_id": "77777777-7777-4777-8777-777777777777",
                                    "period_id": "$periodId",
                                    "period_code": "2026-12",
                                    "period_label": "Kỳ 12/2026",
                                    "project_id": "PRJ_A",
                                    "project_name": "Dự án Luxshare BG",
                                    "entry_id": "$entryId",
                                    "employee_code": "NV-001",
                                    "total_workdays": 26,
                                    "base_salary_vnd": "7500000",
                                    "overtime_salary_vnd": "2000000",
                                    "allowance_bonus_vnd": "500000",
                                    "gross_income_vnd": "10000000",
                                    "advance_deduction_vnd": "1500000",
                                    "system_advance_deduction_vnd": "1500000",
                                    "other_deduction_vnd": "0",
                                    "net_pay_vnd": "8500000",
                                    "payment_status": "PAID",
                                    "published_at": "2026-12-30T08:00:00Z",
                                    "paid_at": "2026-12-30T14:00:00Z",
                                    "confirmation_state": $confirmState,
                                    "confirmed_at": null,
                                    "worker_note": null,
                                    "dispute_request_id": null,
                                    "dispute_request_code": null,
                                    "dispute_status": null,
                                    "can_confirm": $canConfirm,
                                    "can_dispute": true
                                  }]
                                }
                                """.trimIndent()
                            )
                        }
                        path == "/api/worker/payslips/$payslipRowId/confirm" && request.method == "POST" -> {
                            payslipConfirmed = true
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "already_confirmed": false,
                                  "confirmation": {
                                    "confirmation_id": "88888888-8888-4888-8888-888888888888",
                                    "payslip_row_id": "$payslipRowId",
                                    "period_id": "$periodId",
                                    "project_id": "PRJ_A",
                                    "confirmation_state": "CONFIRMED_BY_WORKER",
                                    "confirmed_at": "2026-12-30T15:00:00Z",
                                    "dispute_request_id": null,
                                    "worker_note": null
                                  },
                                  "dispute": null
                                }
                                """.trimIndent()
                            )
                        }
                        path.startsWith("/api/worker/salary-advances") -> MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "worker_account_id": "wa-1",
                              "page": 1,
                              "page_size": 25,
                              "total": 1,
                              "month": "2026-12",
                              "available_months": ["2026-12"],
                              "summary": {"total_count": 1, "approved_count": 1, "approved_amount_vnd": "1500000", "disbursed_count": 1, "disbursed_amount_vnd": "1500000", "pending_count": 0, "this_month_amount_vnd": "1500000"},
                              "items": [{
                                "request_id": "99999999-9999-4999-8999-999999999999",
                                "voucher_code": "UL-2026-01",
                                "worker_entry_id": "$entryId",
                                "employee_code": "NV-001",
                                "project_id": "PRJ_A",
                                "project_name": "Dự án Luxshare BG",
                                "requested_amount_vnd": "1500000",
                                "payment_method": "BANK_TRANSFER",
                                "request_state": "APPROVED",
                                "is_disbursed": true,
                                "created_at": "2026-12-15T08:00:00Z",
                                "evidence_photos": []
                              }]
                            }
                            """.trimIndent()
                        )
                        else -> MockResponse().setResponseCode(404)
                    }
                }
            }
            start(InetAddress.getByName("127.0.0.1"), 0)
            serversToClose.add(this)
        }

        val worker = PortalActor(
            appUserId = "w-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_PAYROLL
                )
            }
        }

        // 1. Check công loads & 1-tap confirms
        waitUntilOrFail("workday_check_card") {
            composeTestRule.onAllNodes(hasTestTag("workday_check_card_$workdayRowId")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("workday_check_countdown_$workdayRowId").assertIsDisplayed()
        composeTestRule.onNodeWithTag("workday_check_confirm_btn_$workdayRowId").performClick()
        waitUntilOrFail("workday_check_confirmed") {
            workdayConfirmed &&
                composeTestRule.onAllNodes(hasTestTag("workday_check_action_success")).fetchSemanticsNodes().isNotEmpty()
        }

        // 2. Switch to Phiếu lương -> displays net pay, confirms, and 1-tap jumps to Lịch sử ứng lương
        composeTestRule.onNodeWithTag("worker_payroll_tab_payslips").performClick()
        waitUntilOrFail("payslip_card") {
            composeTestRule.onAllNodes(hasTestTag("payslip_card_$payslipRowId")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("8.500.000 ₫", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("payslip_confirm_btn_$payslipRowId").performClick()
        waitUntilOrFail("payslip_confirmed") {
            payslipConfirmed &&
                composeTestRule.onAllNodes(hasTestTag("payslips_action_success")).fetchSemanticsNodes().isNotEmpty()
        }

        // 3. Jump from Khấu trừ ứng lương directly to Ứng lương sub-tab with month=2026-12
        waitUntilOrFail("payslip_jump_advances_visible") {
            composeTestRule.onAllNodes(hasTestTag("payslip_jump_advances_$payslipRowId")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("payslip_jump_advances_$payslipRowId").performClick()
        waitUntilOrFail("salary_advances_tab_loaded") {
            composeTestRule.onAllNodes(hasTestTag("worker_salary_advances_tab_content")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("UL-2026-01", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(requestedPaths.any { it.contains("/api/worker/salary-advances") && it.contains("month=2026-12") })
    }

    @Test
    fun quickApplyShowsPassiveConsentNoticeAndSendsCampaignId_andLoginShowsLegalLinks() {
        val slug = "cong-ty-tnhh-luxshare-11111111-1111-4111-8111-111111111111"
        val campaignId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        var capturedApplyBody: JSONObject? = null

        val server = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    return when {
                        path.startsWith("/api/public/jobs?") -> MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "schema_version": 1,
                              "data": {
                                "items": [{
                                  "id": "11111111-1111-4111-8111-111111111111",
                                  "brief_id": "11111111-1111-4111-8111-111111111111",
                                  "public_slug": "$slug",
                                  "version": 1,
                                  "published_at": "2026-12-01T08:00:00Z",
                                  "updated_at": "2026-12-02T08:00:00Z",
                                  "location": {"province_code": "BG", "province_name": "Bắc Giang", "industrial_park_code": "BG_QC", "industrial_park_name": "KCN Quang Châu"},
                                  "general": {"customer_name": "Công ty TNHH Luxshare", "investment_origin": null, "manufacturing_industry": null, "job_description": "Lắp ráp điện tử", "environment_types": ["CLEAN_ROOM"], "work_postures": ["SITTING"], "shift_pattern": "TWO_SHIFTS", "shift_details": null, "labor_types": [{"labor_type_key": "THOI_VU", "display_name": "Thời vụ"}], "supply_schedule_text": null, "expected_headcount": 50},
                                  "candidate": {"age_min": 18, "age_max": 40, "gender_requirement": "ANY", "gender_label": "Nam / Nữ", "education_requirement": "SECONDARY", "experience_required": false, "experience_details": null, "accept_former_customer_workers": true, "entry_assessment_text": null, "other_requirements_text": null},
                                  "compensation": {"base_salary_vnd": "6000000", "base_salary_conditions": null, "attendance_bonus_vnd": null, "attendance_bonus_conditions": null, "living_allowance_vnd": null, "living_allowance_conditions": null, "seniority_allowance_vnd": null, "seniority_allowance_conditions": null, "eyesight_allowance_vnd": null, "eyesight_allowance_conditions": null, "other_allowance_text": null, "average_income_min_vnd": "9000000", "average_income_max_vnd": "13000000", "salary_payment_schedule": null, "salary_advance_available": true, "salary_advance_amount_vnd": null, "salary_advance_schedule": null, "weekly_salary_available": false, "weekly_salary_payment_schedule": null, "day_shift_8h_vnd": null, "day_shift_11h_vnd": null, "night_shift_8h_vnd": null, "night_shift_11h_vnd": null, "sunday_day_11h_vnd": null, "sunday_night_11h_vnd": null, "holiday_day_11h_vnd": null, "holiday_night_11h_vnd": null, "ppe_provided": false, "ppe_details": null, "other_benefits": null},
                                  "documents": {"require_original_cccd_and_copy": true, "require_certified_resume": false, "require_health_certificate_within_6_months": false, "require_photo_3x4": false, "require_degree_or_certificate": false, "require_social_insurance_book": false, "require_other_documents": false, "other_documents_text": null}
                                }],
                                "pagination": {"page": 1, "page_size": 12, "total_count": 1, "total_pages": 1},
                                "facets": {"total_published_count": 1, "provinces": [], "industrial_parks": [], "labor_types": []}
                              }
                            }
                            """.trimIndent()
                        )
                        path == "/api/public/jobs/$slug/apply" && request.method == "POST" -> {
                            capturedApplyBody = JSONObject(request.body.readUtf8())
                            MockResponse().setResponseCode(201).setBody(
                                """{"schema_version":1,"data":{"status":"ACCEPTED","application_id":"77777777-7777-4777-8777-777777777777","submitted_at":"2026-12-30T10:00:00Z","idempotent_replay":false}}"""
                            )
                        }
                        else -> MockResponse().setResponseCode(404)
                    }
                }
            }
            start(InetAddress.getByName("127.0.0.1"), 0)
            serversToClose.add(this)
        }

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    deepLinkPath = "/viec-lam?campaign_id=$campaignId"
                )
            }
        }

        waitUntilOrFail("public_job_quick_apply") {
            composeTestRule.onAllNodes(hasTestTag("public_job_quick_apply_$slug")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("public_job_quick_apply_$slug").performClick()
        composeTestRule.waitForIdle()

        // Passive consent notice displayed below CTA with NO checkbox
        composeTestRule.onNodeWithTag("quick_apply_privacy_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_apply_name_input").performTextReplacement("Nguyễn Văn B")
        composeTestRule.onNodeWithTag("quick_apply_phone_input").performTextReplacement("0912345678")
        composeTestRule.onNodeWithTag("quick_apply_submit_button").performClick()

        waitUntilOrFail("quick_apply_success") {
            capturedApplyBody != null &&
                composeTestRule.onAllNodes(hasTestTag("quick_apply_success_card")).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(campaignId, capturedApplyBody?.optString("campaign_id"))

        // Close dialog and verify Login screen has Privacy Policy & Data Deletion links
        composeTestRule.onNodeWithTag("quick_apply_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_login").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("login_legal_section_privacy_policy").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_legal_section_data_deletion").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun headerBellOpensTwoTabInbox_tracksCampaignOpenMarksReadAndSyncsProfileSwitches() {
        val campaignId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val notifId = "11111111-2222-4333-8444-555555555555"
        val periodId = "33333333-3333-4333-8333-333333333333"
        val fakeToken = "fcm_token_robolectric_test_0123456789abcdef"
        val pushSyncBodies = CopyOnWriteArrayList<JSONObject>()
        var readAllCalled = false
        var trackOpenCalled = false

        val server = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    return when {
                        path == "/api/public/jobs/push-devices" && request.method == "PUT" -> {
                            pushSyncBodies.add(JSONObject(request.body.readUtf8()))
                            MockResponse().setResponseCode(200).setBody(
                                """{"ok":true,"device":{"device_registration_id":"dev-reg-1","platform":"android_fcm","device_id":"and-1","is_logged_in":true,"opt_in_promo":true,"opt_in_personal":true,"active":true}}"""
                            )
                        }
                        path.startsWith("/api/worker/notifications") && request.method == "GET" -> {
                            val unread = if (readAllCalled) 0 else 1
                            val isRead = if (readAllCalled) "true" else "false"
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "unread_count": $unread,
                                  "total": 1,
                                  "limit": 30,
                                  "offset": 0,
                                  "items": [{
                                    "notification_id": "$notifId",
                                    "event_type": "PAYSLIP_PUBLISHED",
                                    "title": "Phiếu lương tháng 12 đã phát hành",
                                    "body": "Bấm để xem chi tiết thực lĩnh",
                                    "deep_link_path": "/worker/payroll?tab=payslips",
                                    "read_at": null,
                                    "is_read": $isRead,
                                    "created_at": "2026-12-30T10:00:00Z"
                                  }]
                                }
                                """.trimIndent()
                            )
                        }
                        path == "/api/worker/notifications/read-all" && request.method == "POST" -> {
                            readAllCalled = true
                            MockResponse().setResponseCode(200).setBody("""{"ok":true,"marked_count":1,"unread_count":0,"read_at":"2026-12-30T10:05:00Z"}""")
                        }
                        path.startsWith("/api/public/jobs/notifications") && request.method == "GET" -> {
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "total": 1,
                                  "limit": 20,
                                  "offset": 0,
                                  "items": [{
                                    "campaign_id": "$campaignId",
                                    "title": "Việc hot Bắc Giang thưởng 2 triệu",
                                    "body": "Ứng tuyển ngay trong tuần",
                                    "category": "HOT_JOB",
                                    "image_url": null,
                                    "cta_label": "Xem ngay",
                                    "deep_link_path": "/viec-lam",
                                    "sent_at": "2026-12-30T08:00:00Z"
                                  }]
                                }
                                """.trimIndent()
                            )
                        }
                        path == "/api/public/jobs/notifications/$campaignId/track-open" && request.method == "POST" -> {
                            trackOpenCalled = true
                            MockResponse().setResponseCode(200).setBody("""{"ok":true,"campaign_id":"$campaignId","tracked":true,"open_count":1}""")
                        }
                        path == "/api/worker/profile" -> MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"profile":{"worker_account_id":"wa-1","app_user_id":"w-1","display_name":"Nguyễn Văn An","cccd_masked":"********0123","cccd_last4":"0123","account_state":"ACTIVE","must_change_password":false,"verified_episode_count":1,"version":1}}"""
                        )
                        path.startsWith("/api/public/jobs?") -> MockResponse().setResponseCode(200).setBody(
                            """{"schema_version":1,"data":{"items":[],"pagination":{"page":1,"page_size":12,"total_count":0,"total_pages":1},"facets":{"total_published_count":0,"provinces":[],"industrial_parks":[],"labor_types":[]}}}"""
                        )
                        path.startsWith("/api/worker/payslips") -> MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"worker":{"worker_account_id":"wa-1","display_name":"Nguyễn Văn An"},"periods":[{"period_id":"$periodId","period_code":"2026-12","label":"Kỳ 12/2026","default_start_date":"2026-12-01","default_end_date":"2026-12-31","status":"OPEN"}],"items":[]}"""
                        )
                        else -> MockResponse().setResponseCode(404)
                    }
                }
            }
            start(InetAddress.getByName("127.0.0.1"), 0)
            serversToClose.add(this)
        }

        val worker = PortalActor(
            appUserId = "w-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    initialActor = worker,
                    bypassRuntimePermissionsInTest = true,
                    pushTokenOverrideForTest = fakeToken
                )
            }
        }

        // Wait for header bell unread badge and initial push device sync
        waitUntilOrFail("topbar_notifications_badge") {
            pushSyncBodies.isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("topbar_notifications_badge"), useUnmergedTree = true)
                    .fetchSemanticsNodes().isNotEmpty()
        }

        // Open Notification Inbox via Header Bell
        composeTestRule.onNodeWithTag("topbar_notifications_bell_button").performClick()
        waitUntilOrFail("notifications_personal_card") {
            composeTestRule.onAllNodes(hasTestTag("notif_personal_card_$notifId")).fetchSemanticsNodes().isNotEmpty()
        }

        // Mark all read clears badge
        composeTestRule.onNodeWithTag("notifications_read_all_button").performClick()
        waitUntilOrFail("read_all_completed") { readAllCalled }

        // Switch to Tab 1 (Việc hot & Tin mới) and tap promo card -> calls track-open & navigates
        composeTestRule.onNodeWithTag("notifications_tab_promo").performClick()
        waitUntilOrFail("notif_promo_card") {
            composeTestRule.onAllNodes(hasTestTag("notif_promo_card_$campaignId")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("notif_promo_card_$campaignId").performClick()
        waitUntilOrFail("promo_tracked_and_navigated") {
            trackOpenCalled &&
                composeTestRule.onAllNodes(hasTestTag("public_jobs_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        // Open Worker Profile -> verify 2 notification switches & legal links, toggle promo switch triggers PUT sync
        val syncCountBeforeToggle = pushSyncBodies.size
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_profile").performClick()
        waitUntilOrFail("worker_profile_notif_switches") {
            composeTestRule.onAllNodes(hasTestTag("notif_pref_opt_in_promo")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("notif_pref_opt_in_promo").performScrollTo().performClick()
        waitUntilOrFail("push_sync_after_toggle") { pushSyncBodies.size > syncCountBeforeToggle }
        composeTestRule.onNodeWithTag("worker_profile_legal_section_privacy_policy").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_profile_legal_section_data_deletion").performScrollTo().assertIsDisplayed()
    }
}

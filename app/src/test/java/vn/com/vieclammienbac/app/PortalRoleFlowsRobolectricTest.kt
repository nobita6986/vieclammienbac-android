package vn.com.vieclammienbac.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import vn.com.vieclammienbac.app.data.CookieCipher
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PartnerAccountInfo
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.WorkerAccountInfo
import vn.com.vieclammienbac.app.ui.components.AttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.CapturedGpsFix
import vn.com.vieclammienbac.app.ui.screens.VlmbAppShell
import vn.com.vieclammienbac.app.ui.screens.VlmbAttendanceDateUtils
import vn.com.vieclammienbac.app.ui.theme.VlmbTheme
import java.net.InetAddress
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w480dp-h1400dp")
class PortalRoleFlowsRobolectricTest {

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

    private fun startLoopbackServer(dispatcher: Dispatcher): MockWebServer =
        MockWebServer().apply {
            this.dispatcher = dispatcher
            start(InetAddress.getByName("127.0.0.1"), 0)
            serversToClose.add(this)
        }

    private fun trackClient(client: PortalHttpClient): PortalHttpClient = client.also {
        clientsToClose.add(it.okHttpClient)
    }

    private fun waitUntilOrFail(
        label: String,
        timeoutMillis: Long = 30_000,
        debugInfo: () -> String = { "" },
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
        val extra = debugInfo().takeIf { it.isNotBlank() }?.let { " [$it]" } ?: ""
        val tree = runCatching {
            composeTestRule.onRoot(useUnmergedTree = true).printToString()
        }.getOrElse { "<tree error: ${it.message}>" }
        throw AssertionError("$label timed out after ${timeoutMillis}ms$extra:\n$tree")
    }

    private fun testCipher(): CookieCipher = object : CookieCipher {
        override fun encrypt(plainBytes: ByteArray): ByteArray = plainBytes.reversedArray()
        override fun decrypt(cipherBytes: ByteArray): ByteArray = cipherBytes.reversedArray()
    }

    private fun fakeJobsEnvelopeJson(slug: String = "cong-ty-tnhh-luxshare-11111111-1111-4111-8111-111111111111"): String = """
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
              "location": {
                "province_code": "BG",
                "province_name": "Bắc Giang",
                "industrial_park_code": "BG_QUANG_CHAU",
                "industrial_park_name": "KCN Quang Châu"
              },
              "general": {
                "customer_name": "Công ty TNHH Luxshare ICT",
                "investment_origin": null,
                "manufacturing_industry": null,
                "job_description": "Lắp ráp linh kiện điện tử",
                "environment_types": ["CLEAN_ROOM"],
                "work_postures": ["SITTING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": null,
                "labor_types": [{"labor_type_key": "THOI_VU", "display_name": "Thời vụ"}],
                "supply_schedule_text": null,
                "expected_headcount": 50
              },
              "candidate": {
                "age_min": 18, "age_max": 40,
                "gender_requirement": "ANY", "gender_label": "Nam / Nữ",
                "education_requirement": "SECONDARY", "experience_required": false,
                "experience_details": null, "accept_former_customer_workers": true,
                "entry_assessment_text": null, "other_requirements_text": null
              },
              "compensation": {
                "base_salary_vnd": "5500000", "base_salary_conditions": null,
                "attendance_bonus_vnd": null, "attendance_bonus_conditions": null,
                "living_allowance_vnd": null, "living_allowance_conditions": null,
                "seniority_allowance_vnd": null, "seniority_allowance_conditions": null,
                "eyesight_allowance_vnd": null, "eyesight_allowance_conditions": null,
                "other_allowance_text": null,
                "average_income_min_vnd": "9000000", "average_income_max_vnd": "13000000",
                "salary_payment_schedule": "Ngày 15 hàng tháng",
                "salary_advance_available": true, "salary_advance_amount_vnd": null, "salary_advance_schedule": null,
                "weekly_salary_available": false, "weekly_salary_payment_schedule": null,
                "day_shift_8h_vnd": null, "day_shift_11h_vnd": null,
                "night_shift_8h_vnd": null, "night_shift_11h_vnd": null,
                "sunday_day_11h_vnd": null, "sunday_night_11h_vnd": null,
                "holiday_day_11h_vnd": null, "holiday_night_11h_vnd": null,
                "ppe_provided": true, "ppe_details": null, "other_benefits": null
              },
              "documents": {
                "require_original_cccd_and_copy": true, "require_certified_resume": false,
                "require_health_certificate_within_6_months": false, "require_photo_3x4": false,
                "require_degree_or_certificate": false, "require_social_insurance_book": false,
                "require_other_documents": false, "other_documents_text": null
              }
            }],
            "pagination": {"page": 1, "page_size": 12, "total_count": 1, "total_pages": 1},
            "facets": {
              "total_published_count": 1,
              "provinces": [], "industrial_parks": [], "labor_types": []
            }
          }
        }
    """.trimIndent()

    @Test
    fun workerLoginQuickApply422PhonePromptAndPayrollPlaceholder() {
        val slug = "cong-ty-tnhh-luxshare-11111111-1111-4111-8111-111111111111"
        val appId = "77777777-7777-4777-8777-777777777777"
        val applyKeys = CopyOnWriteArrayList<String>()
        var loggedOutCalled = false

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/auth/login" -> MockResponse()
                        .setResponseCode(200)
                        .addHeader("Set-Cookie", "sb=worker_cookie; Path=/; HttpOnly")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "w-1",
                                "display_name": "Nguyễn Văn An",
                                "worker_account": {
                                  "cccd_masked": "********0123",
                                  "cccd_last4": "0123",
                                  "account_state": "ACTIVE",
                                  "must_change_password": true,
                                  "verified_episode_count": 1
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/attendance/context" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "worker_account_id": "wa-1",
                              "server_now": "2026-12-03T02:00:00Z",
                              "today_vn": "2026-12-03",
                              "selection_required": false,
                              "h_max_hours": 16,
                              "photo_required": false,
                              "gps_policy": {"max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60},
                              "eligible_episodes": [],
                              "ineligible_episodes": [],
                              "open_shift": null,
                              "stale_open_shift": null
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/worker/attendance/history") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"has_more":false,"items":[]}""")
                    path == "/api/worker/profile" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "profile": {
                                "worker_account_id": "wa-1",
                                "app_user_id": "w-1",
                                "display_name": "Nguyễn Văn An",
                                "cccd_masked": "********0123",
                                "cccd_last4": "0123",
                                "account_state": "ACTIVE",
                                "activated_at": "2026-12-01T08:00:00Z",
                                "must_change_password": true,
                                "password_changed_at": null,
                                "verified_episode_count": 1,
                                "version": 1
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/public/jobs?") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(fakeJobsEnvelopeJson(slug))
                    path == "/api/public/jobs/$slug/apply" && request.method == "POST" -> {
                        val body = JSONObject(request.body.readUtf8())
                        applyKeys.add(request.getHeader("Idempotency-Key").orEmpty())
                        if (!body.has("applicant_phone")) {
                            MockResponse()
                                .setResponseCode(422)
                                .setBody("""{"code":"APPLICATION_VALIDATION_FAILED","field":"applicant_phone"}""")
                        } else {
                            MockResponse()
                                .setResponseCode(201)
                                .setBody("""{"schema_version":1,"data":{"status":"ACCEPTED","application_id":"$appId","submitted_at":"2026-12-03T08:00:00Z","idempotent_replay":false}}""")
                        }
                    }
                    path == "/api/auth/logout" -> {
                        loggedOutCalled = true
                        MockResponse().setResponseCode(204)
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        serversToClose.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(httpClient = client, portalService = portalService, initialTab = PortalAppTab.LOGIN)
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("login_identifier_input").performTextReplacement("001199000123")
        composeTestRule.onNodeWithTag("login_password_input").performTextReplacement("hrp12345")
        composeTestRule.onNodeWithTag("login_submit_button").performClick()

        // Worker lands on Việc làm (Jobs) default tab right after login
        waitUntilOrFail("public_jobs_screen") {
            composeTestRule.onAllNodes(hasTestTag("public_jobs_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        val jobsLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_jobs").fetchSemanticsNode().boundsInRoot.left
        val payrollLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_payroll").fetchSemanticsNode().boundsInRoot.left
        val attendanceLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_attendance").fetchSemanticsNode().boundsInRoot.left
        val referralsLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_referrals").fetchSemanticsNode().boundsInRoot.left
        val profileLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_profile").fetchSemanticsNode().boundsInRoot.left
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_history").assertDoesNotExist()
        assertTrue(
            "Expected worker nav order Việc làm -> Ứng lương -> Chấm công -> Giới thiệu -> Hồ sơ",
            jobsLeft < payrollLeft && payrollLeft < attendanceLeft && attendanceLeft < referralsLeft && referralsLeft < profileLeft
        )

        // Profile tab -> displays worker identity + History/Attendance entries + voluntary password notice
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_profile").performClick()
        waitUntilOrFail("worker_profile_screen") {
            composeTestRule.onAllNodes(hasTestTag("worker_profile_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("worker_profile_episodes_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_profile_attendance_button").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Nguyễn Văn An", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("001199000123", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đang hoạt động", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("ACTIVE", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_voluntary_password_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_profile_contact_section").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_contact_hotline_02112216999").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_contact_hotline_0366060116").assertIsDisplayed()

        // Payroll hub -> defaults to Check công and shows graceful feature-pending state when API returns 404;
        // switching to Ứng lương also shows graceful feature-pending state on 404.
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_payroll").performClick()
        waitUntilOrFail("workday_check_feature_unavailable") {
            composeTestRule.onAllNodes(hasTestTag("workday_check_feature_unavailable")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("vlmb_payroll_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_payroll_tab_check").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_payroll_tab_payslips").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_payroll_tab_advances").performClick()
        waitUntilOrFail("salary_advances_feature_unavailable") {
            composeTestRule.onAllNodes(hasTestTag("salary_advances_feature_unavailable")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onAllNodesWithText(
            vn.com.vieclammienbac.app.data.WorkerPortalService.SALARY_ADVANCE_FEATURE_PENDING_MSG,
            useUnmergedTree = true
        ).onFirst().assertIsDisplayed()

        // Account menu puts "Việc đang tuyển" BEFORE "Công việc của tôi"
        composeTestRule.onNodeWithTag("topbar_account_menu_button").performClick()
        composeTestRule.waitForIdle()
        val jobsTop = composeTestRule.onNodeWithTag("menu_public_jobs_first").fetchSemanticsNode().boundsInRoot.top
        val myWorkTop = composeTestRule.onNodeWithTag("menu_worker_profile").fetchSemanticsNode().boundsInRoot.top
        assertTrue("Expected Việc đang tuyển above Công việc của tôi", jobsTop < myWorkTop)

        composeTestRule.onNodeWithTag("menu_public_jobs_first").performClick()
        waitUntilOrFail("public_job_quick_apply") {
            composeTestRule.onAllNodes(hasTestTag("public_job_quick_apply_$slug")).fetchSemanticsNodes().isNotEmpty()
        }

        // Worker quick apply -> first submit sends use_worker_profile: true -> 422 asks only for phone -> retry sends same Idempotency-Key
        composeTestRule.onNodeWithTag("public_job_quick_apply_$slug").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_quick_apply_profile_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("CCCD: 001199000123", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_apply_phone_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("quick_apply_submit_button").performClick()

        waitUntilOrFail("quick_apply_phone_input") {
            composeTestRule.onAllNodes(hasTestTag("quick_apply_phone_input")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("quick_apply_phone_input").performTextReplacement("0964984866")
        composeTestRule.onNodeWithTag("quick_apply_submit_button").performClick()

        waitUntilOrFail("quick_apply_success_card") {
            composeTestRule.onAllNodes(hasTestTag("quick_apply_success_card")).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(2, applyKeys.size)
        assertEquals(applyKeys[0], applyKeys[1])

        // Logout returns to public jobs list
        composeTestRule.onNodeWithTag("quick_apply_close_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("topbar_account_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("account_menu_logout_button").performClick()
        waitUntilOrFail("logout_to_public_jobs") {
            loggedOutCalled &&
                composeTestRule.onAllNodes(hasTestTag("vlmb_bottom_nav_login")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("public_jobs_screen").assertIsDisplayed()
    }

    @Test
    fun workerAttendance_expiredPhotoNeverCallsPhotoApiAnd400OutOfRadiusDisablesSameRequestRetry() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        val punchRequestIds = CopyOnWriteArrayList<String>()
        var failNextPunch = true
        var historyFetchCount = 0

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path == "/api/worker/attendance/context" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "worker_account_id": "wa-1",
                              "server_now": "2026-12-03T02:00:00Z",
                              "today_vn": "2026-12-03",
                              "selection_required": false,
                              "h_max_hours": 16,
                              "photo_required": true,
                              "gps_policy": {"max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60},
                              "eligible_episodes": [{
                                "entry_id": "99999999-9999-4999-8999-999999999999",
                                "employee_code": "HRP-001",
                                "first_work_date": "2026-12-01",
                                "project_id": "PRJ_LUX",
                                "project_display_name": "Luxshare ICT",
                                "project_version": 1,
                                "location": {"address": "KCN Quang Châu", "latitude": 21.3, "longitude": 105.6, "radius_meters": 200, "confirmed_at": "2026-12-01T00:00:00Z"}
                              }],
                              "ineligible_episodes": [],
                              "open_shift": null,
                              "stale_open_shift": null
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/worker/attendance/history") -> {
                        historyFetchCount++
                        MockResponse()
                            .setResponseCode(200)
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "has_more": false,
                                  "items": [{
                                    "event_id": "ev-expired-60d",
                                    "checkout_event_id": null,
                                    "project": "Luxshare ICT",
                                    "recorded_at": "2026-09-01T08:00:00Z",
                                    "checkout_at": "2026-09-01T17:00:00Z",
                                    "checkin_photo_state": "EXPIRED",
                                    "checkout_photo_state": "NONE",
                                    "status": "COMPLETED"
                                  }]
                                }
                                """.trimIndent()
                            )
                    }
                    path == "/api/worker/attendance/punch" && request.method == "POST" -> {
                        val raw = request.body.readUtf8()
                        val metaMatch = Regex("client_request_id\"\\s*:\\s*\"([^\"]+)\"").find(raw)
                        metaMatch?.groupValues?.getOrNull(1)?.let { punchRequestIds.add(it) }
                        if (failNextPunch) {
                            failNextPunch = false
                            MockResponse().setResponseCode(400).setBody("""{"ok":false,"code":"WORKER_ATTENDANCE_OUT_OF_RADIUS"}""")
                        } else {
                            MockResponse().setResponseCode(200).setBody("""{"ok":true,"event_id":"ev-new-1","punch_type":"CHECK_IN","recorded_at":"2026-12-03T02:01:00Z","replayed":false}""")
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val worker = PortalActor(
            appUserId = "w-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val fakeGps = object : AttendanceLocationProvider {
            override suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix> =
                Result.success(CapturedGpsFix(21.3001, 105.6001, 8.0, "2026-12-03T02:00:30.000Z"))
        }
        val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_ATTENDANCE,
                    locationProvider = fakeGps,
                    bypassRuntimePermissionsInTest = true,
                    directPhotoBytesForTest = fakeJpeg
                )
            }
        }

        waitUntilOrFail("attendance_shift_ev-expired-60d", debugInfo = { "requestedPaths=$requestedPaths" }) {
            composeTestRule.onAllNodes(hasTestTag("attendance_shift_ev-expired-60d")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("attendance_gps_ready_badge")).fetchSemanticsNodes().isNotEmpty()
        }

        // Proactive GPS badge is distinct from server punch confirmation, button sits above GPS pill, and clutter is removed
        composeTestRule.onNodeWithText("✓ Đã lấy được vị trí hiện tại", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_punch_success_box").assertDoesNotExist()
        composeTestRule.onNodeWithText("CHẤM CÔNG", useUnmergedTree = true).assertIsDisplayed()
        val punchBtnTop = composeTestRule.onNodeWithTag("attendance_punch_button").fetchSemanticsNode().boundsInRoot.top
        val gpsBadgeTop = composeTestRule.onNodeWithTag("attendance_gps_ready_badge").fetchSemanticsNode().boundsInRoot.top
        assertTrue("Expected CHẤM CÔNG button above GPS badge", punchBtnTop < gpsBadgeTop)
        composeTestRule.onNodeWithText("Giờ Việt Nam (GMT+7)", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Độ chính xác dưới", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Ghi giờ vào", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Ghi giờ ra", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("CHECK_IN", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("<=", substring = true, useUnmergedTree = true).assertDoesNotExist()

        // Expired photo shows notice cleanly and NEVER fetches photo API
        composeTestRule.onNodeWithTag("attendance_photo_expired_notice_ev-expired-60d").assertIsDisplayed()
        composeTestRule.onNodeWithText("Ảnh chấm công chỉ hiển thị trong 60 ngày.", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_photo_in_ev-expired-60d").assertDoesNotExist()
        assertFalse(requestedPaths.any { it.contains("/api/worker/attendance/photos/") })

        // 400 OUT_OF_RADIUS -> shows radius explanation, NEVER shows "Gửi lại" same-request button, allows fresh GPS retry
        composeTestRule.onNodeWithTag("attendance_punch_button").performClick()
        waitUntilOrFail("attendance_punch_error_box", debugInfo = { "requestedPaths=$requestedPaths" }) {
            composeTestRule.onAllNodes(hasTestTag("attendance_punch_error_box")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(
            "Bạn đang ở ngoài phạm vi 200 m của dự án nên chưa thể chấm công.",
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_retry_same_request_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("attendance_retry_gps_button").assertIsDisplayed()

        // Retaking GPS sends a NEW client_request_id while reusing the captured photo, then reloads history
        composeTestRule.onNodeWithTag("attendance_retry_gps_button").performClick()
        waitUntilOrFail("attendance_punch_success_box", debugInfo = { "requestedPaths=$requestedPaths" }) {
            historyFetchCount >= 2 &&
                composeTestRule.onAllNodes(hasTestTag("attendance_punch_success_box")).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(2, punchRequestIds.size)
        assertTrue("Fresh GPS retry must generate new client_request_id", punchRequestIds[0] != punchRequestIds[1])
        composeTestRule.onNodeWithText("Đã ghi nhận giờ chấm công", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun workerAttendance_disconnectAfterCommit_retriesSameClientRequestIdAndReplays() {
        val punchRequestIds = CopyOnWriteArrayList<String>()
        var serverReceivedCount = 0

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/worker/attendance/context" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "worker_account_id": "wa-1",
                              "server_now": "2026-12-03T02:00:00Z",
                              "today_vn": "2026-12-03",
                              "selection_required": false,
                              "h_max_hours": 16,
                              "photo_required": true,
                              "gps_policy": {"max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60},
                              "eligible_episodes": [{
                                "entry_id": "99999999-9999-4999-8999-999999999999",
                                "employee_code": "HRP-001",
                                "first_work_date": "2026-12-01",
                                "project_id": "PRJ_LUX",
                                "project_display_name": "Luxshare ICT",
                                "project_version": 1,
                                "location": {"address": "KCN Quang Châu", "latitude": 21.3, "longitude": 105.6, "radius_meters": 200, "confirmed_at": "2026-12-01T00:00:00Z"}
                              }],
                              "ineligible_episodes": [],
                              "open_shift": null,
                              "stale_open_shift": null
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/worker/attendance/history") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"has_more":false,"items":[]}""")
                    path == "/api/worker/attendance/punch" && request.method == "POST" -> {
                        serverReceivedCount++
                        val raw = request.body.readUtf8()
                        Regex("client_request_id\"\\s*:\\s*\"([^\"]+)\"").find(raw)
                            ?.groupValues?.getOrNull(1)?.let { punchRequestIds.add(it) }
                        when (serverReceivedCount) {
                            1 -> MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE)
                            2 -> MockResponse()
                                .setResponseCode(503)
                                .setBody("""{"ok":false,"code":"WORKER_ATTENDANCE_COMMIT_INDETERMINATE"}""")
                            else -> MockResponse()
                                .setResponseCode(200)
                                .setBody("""{"ok":true,"event_id":"ev-replayed-1","punch_type":"CHECK_IN","recorded_at":"2026-12-03T02:01:00Z","replayed":true}""")
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val jar = HostScopedCookieJar(cipher = testCipher())
        val shortTimeoutOkHttp = OkHttpClient.Builder()
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(250, TimeUnit.MILLISECONDS)
            .writeTimeout(2, TimeUnit.SECONDS)
            .cookieJar(jar)
            .build()
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = jar, client = shortTimeoutOkHttp))
        val worker = PortalActor(
            appUserId = "w-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val fakeGps = object : AttendanceLocationProvider {
            override suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix> =
                Result.success(CapturedGpsFix(21.3001, 105.6001, 8.0, "2026-12-03T02:00:30.000Z"))
        }
        val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_ATTENDANCE,
                    locationProvider = fakeGps,
                    bypassRuntimePermissionsInTest = true,
                    directPhotoBytesForTest = fakeJpeg
                )
            }
        }

        waitUntilOrFail("attendance_punch_button_ready") {
            composeTestRule.onAllNodes(hasTestTag("attendance_punch_button")).fetchSemanticsNodes().isNotEmpty()
        }

        // Attempt 1: Read timeout after server received punch -> shows same-request retry
        composeTestRule.onNodeWithTag("attendance_punch_button").performClick()
        waitUntilOrFail("attendance_retry_same_request_button_after_timeout") {
            composeTestRule.onAllNodes(hasTestTag("attendance_retry_same_request_button")).fetchSemanticsNodes().isNotEmpty()
        }

        // Attempt 2: 503 WORKER_ATTENDANCE_COMMIT_INDETERMINATE -> keeps same-request retry ("Gửi lại")
        composeTestRule.onNodeWithTag("attendance_retry_same_request_button").performClick()
        waitUntilOrFail("attendance_indeterminate_503") {
            serverReceivedCount >= 2 &&
                composeTestRule.onAllNodesWithText(
                    "Máy chủ chưa xác nhận được kết quả ghi nhận. Vui lòng bấm Gửi lại để tránh trùng ca.",
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Gửi lại", useUnmergedTree = true).assertIsDisplayed()

        // Attempt 3: Server returns replayed=true -> shows recorded_at in VN time and synced badge
        composeTestRule.onNodeWithTag("attendance_retry_same_request_button").performClick()
        waitUntilOrFail("attendance_punch_success_box_replayed") {
            composeTestRule.onAllNodes(hasTestTag("attendance_punch_success_box")).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(3, punchRequestIds.size)
        assertEquals("Retry 2 must reuse exact same client_request_id", punchRequestIds[0], punchRequestIds[1])
        assertEquals("Retry 3 must reuse exact same client_request_id", punchRequestIds[0], punchRequestIds[2])
        composeTestRule.onNodeWithText("Đã ghi nhận giờ chấm công", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Thời gian: 09:01 03/12/2026 (Đã đồng bộ trước đó)", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun workerAttendance_gpsStale400_409AutoReload_projectChangedBlocked_locationUnconfirmed_andPagination410() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        var contextFetchCount = 0
        var punchAttempt = 0

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path == "/api/worker/attendance/context" -> {
                        contextFetchCount++
                        if (contextFetchCount == 1) {
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "worker_account_id": "wa-1",
                                  "server_now": "2026-12-03T02:00:00Z",
                                  "today_vn": "2026-12-03",
                                  "selection_required": false,
                                  "h_max_hours": 16,
                                  "photo_required": true,
                                  "gps_policy": {"max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60},
                                  "eligible_episodes": [{
                                    "entry_id": "99999999-9999-4999-8999-999999999999",
                                    "employee_code": "HRP-001",
                                    "first_work_date": "2026-12-01",
                                    "project_id": "PRJ_LUX",
                                    "project_display_name": "Luxshare ICT",
                                    "project_version": 1,
                                    "location": {"address": "KCN Quang Châu", "latitude": 21.3, "longitude": 105.6, "radius_meters": 200, "confirmed_at": "2026-12-01T00:00:00Z"}
                                  }],
                                  "ineligible_episodes": [{
                                    "entry_id": "88888888-8888-4888-8888-888888888888",
                                    "employee_code": "HRP-002",
                                    "project_id": "PRJ_NEW",
                                    "project_display_name": "Foxconn Bắc Giang",
                                    "first_work_date": "2026-12-01",
                                    "latest_status": "ON",
                                    "reason": "LOCATION_UNCONFIRMED"
                                  }],
                                  "open_shift": null,
                                  "stale_open_shift": null
                                }
                                """.trimIndent()
                            )
                        } else {
                            // After 409 conflict reload: open_shift has project_changed_mid_shift=true, checkout_allowed=false
                            MockResponse().setResponseCode(200).setBody(
                                """
                                {
                                  "ok": true,
                                  "worker_account_id": "wa-1",
                                  "server_now": "2026-12-03T03:00:00Z",
                                  "today_vn": "2026-12-03",
                                  "selection_required": false,
                                  "h_max_hours": 16,
                                  "photo_required": true,
                                  "gps_policy": {"max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60},
                                  "eligible_episodes": [],
                                  "ineligible_episodes": [{
                                    "entry_id": "88888888-8888-4888-8888-888888888888",
                                    "employee_code": "HRP-002",
                                    "project_id": "PRJ_LUX",
                                    "project_display_name": "Luxshare ICT",
                                    "first_work_date": "2026-12-01",
                                    "latest_status": "ON",
                                    "reason": "LOCATION_UNCONFIRMED"
                                  }],
                                  "open_shift": {
                                    "event_id": "ev-open-1",
                                    "entry_id": "99999999-9999-4999-8999-999999999999",
                                    "project_id": "PRJ_LUX",
                                    "current_entry_project_id": "PRJ_NEW",
                                    "project_changed_mid_shift": true,
                                    "checkout_allowed": false,
                                    "shift_business_date": "2026-12-03",
                                    "recorded_at": "2026-12-03T01:30:00Z"
                                  },
                                  "stale_open_shift": null
                                }
                                """.trimIndent()
                            )
                        }
                    }
                    path == "/api/worker/attendance/history?page=1" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "has_more": true,
                          "items": [{
                            "event_id": "ev-avail-1",
                            "checkout_event_id": null,
                            "project": "Luxshare ICT",
                            "recorded_at": "2026-12-03T01:30:00Z",
                            "checkout_at": null,
                            "checkin_photo_state": "AVAILABLE",
                            "checkout_photo_state": "NONE",
                            "status": "OPEN"
                          }]
                        }
                        """.trimIndent()
                    )
                    path == "/api/worker/attendance/history?page=2" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "has_more": false,
                          "items": [{
                            "event_id": "ev-page2-1",
                            "checkout_event_id": null,
                            "project": "Foxconn Bắc Giang",
                            "recorded_at": "2026-12-02T00:05:00Z",
                            "checkout_at": "2026-12-02T10:15:00Z",
                            "checkin_photo_state": "NONE",
                            "checkout_photo_state": "NONE",
                            "status": "COMPLETED"
                          }]
                        }
                        """.trimIndent()
                    )
                    path == "/api/worker/attendance/photos/ev-avail-1" -> MockResponse()
                        .setResponseCode(410)
                        .setBody("""{"ok":false,"code":"WORKER_ATTENDANCE_PHOTO_EXPIRED"}""")
                    path == "/api/worker/attendance/punch" && request.method == "POST" -> {
                        punchAttempt++
                        if (punchAttempt == 1) {
                            MockResponse().setResponseCode(400).setBody("""{"ok":false,"code":"WORKER_ATTENDANCE_GPS_STALE"}""")
                        } else {
                            MockResponse().setResponseCode(409).setBody("""{"ok":false,"code":"WORKER_ATTENDANCE_SHIFT_PROJECT_MISMATCH"}""")
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val worker = PortalActor(
            appUserId = "w-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val fakeGps = object : AttendanceLocationProvider {
            override suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix> =
                Result.success(CapturedGpsFix(21.3001, 105.6001, 8.0, "2026-12-03T02:00:30.000Z"))
        }
        val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_ATTENDANCE,
                    locationProvider = fakeGps,
                    bypassRuntimePermissionsInTest = true,
                    directPhotoBytesForTest = fakeJpeg
                )
            }
        }

        waitUntilOrFail("attendance_initial_loaded") {
            composeTestRule.onAllNodes(hasTestTag("attendance_ineligible_episodes")).fetchSemanticsNodes().isNotEmpty()
        }
        // Ineligible episode shows specific LOCATION_UNCONFIRMED reason
        composeTestRule.onNodeWithText("• Foxconn Bắc Giang: Dự án chưa xác nhận tọa độ chấm công", useUnmergedTree = true)
            .assertIsDisplayed()
        // Week strip defaults to "Tất cả" so loaded history renders cleanly in 2-column compact card
        composeTestRule.onNodeWithTag("attendance_history_week_strip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_history_week_strip_all_chip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("03/12/2026", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("08:30", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        // AVAILABLE photo returns 410 -> dialog shows 60-day notice
        composeTestRule.onNodeWithTag("attendance_photo_in_ev-avail-1").performScrollTo().performClick()
        waitUntilOrFail("attendance_photo_dialog_message") {
            composeTestRule.onAllNodes(hasTestTag("attendance_photo_dialog_message")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Ảnh chấm công chỉ hiển thị trong 60 ngày.", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đóng").performClick()

        // Load more pagination fetches page=2 and renders VN timestamps
        composeTestRule.onNodeWithTag("attendance_history_load_more").performScrollTo().performClick()
        waitUntilOrFail("attendance_shift_ev-page2-1") {
            composeTestRule.onAllNodes(hasTestTag("attendance_shift_ev-page2-1")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("02/12/2026", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("07:05", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("17:15", useUnmergedTree = true).performScrollTo().assertIsDisplayed()

        // Filtering via week strip isolates single day and "Tất cả" restores all shifts
        val todayTag = "attendance_history_week_strip_day_${VlmbAttendanceDateUtils.todayIsoVietnam()}"
        composeTestRule.onNodeWithTag(todayTag).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("attendance_shift_ev-page2-1").assertDoesNotExist()
        composeTestRule.onNodeWithTag("attendance_history_week_strip_all_chip").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("attendance_shift_ev-page2-1").assertIsDisplayed()

        // Punch #1 -> 400 GPS_STALE (no same-request retry button)
        composeTestRule.onNodeWithTag("attendance_punch_button").performScrollTo().performClick()
        waitUntilOrFail("attendance_gps_stale_error") {
            composeTestRule.onAllNodes(hasTestTag("attendance_punch_error_box")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(
            "Dữ liệu vị trí GPS đã cũ hoặc lệch giờ. Vui lòng lấy lại vị trí mới.",
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_retry_same_request_button").assertDoesNotExist()

        // Punch #2 via "Lấy lại GPS & gửi" -> 409 SHIFT_PROJECT_MISMATCH triggers auto reload -> checkout_allowed=false warning
        composeTestRule.onNodeWithTag("attendance_retry_gps_button").performClick()
        waitUntilOrFail("attendance_open_shift_blocked_warning", debugInfo = { "contextFetchCount=$contextFetchCount" }) {
            composeTestRule.onAllNodes(hasTestTag("attendance_open_shift_blocked_warning")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue("409 conflict must trigger automatic context reload", contextFetchCount >= 2)
        composeTestRule.onNodeWithText("Đang có ca mở (Luxshare ICT)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_punch_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("attendance_retry_same_request_button").assertDoesNotExist()
    }

    @Test
    fun workerAttendance_midShiftProjectSwitch_opensNewProjectCheckInAndHidesRawProjectId() {
        val entryUuid = "11111111-2222-4333-8444-555555555555"
        val alphaCheckinUuid = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val betaCheckinUuid = "ffffffff-1111-4222-8333-444444444444"
        var punchedNewProject = false
        var lastPunchBody = ""

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/worker/attendance/context" -> if (!punchedNewProject) {
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "today_vn": "2026-12-03",
                              "open_shift": null,
                              "server_now": "2026-12-03T07:59:30.987Z",
                              "stale_open_shift": {
                                "status": "PROJECT_CHANGED_MID_SHIFT",
                                "entry_id": "$entryUuid",
                                "event_id": "$alphaCheckinUuid",
                                "project_id": "prj_dot2_alpha",
                                "recorded_at": "2026-12-03T07:59:30.964Z",
                                "shift_business_date": "2026-12-03",
                                "current_entry_project_id": "prj_dot2_beta",
                                "project_changed_mid_shift": true
                              },
                              "eligible_episodes": [{
                                "entry_id": "$entryUuid",
                                "location": {"address": "HCMC Site", "latitude": 10.776889, "longitude": 106.700806, "confirmed_at": "2026-12-03T07:59:25.616Z", "radius_meters": 200},
                                "project_id": "prj_dot2_beta",
                                "employee_code": "hrp-2026-200901",
                                "first_work_date": "2026-12-02",
                                "project_version": 3,
                                "project_display_name": "Dự Án Beta (HCMC)"
                              }],
                              "worker_account_id": "wa-switch-1",
                              "selection_required": false,
                              "ineligible_episodes": [],
                              "h_max_hours": 16,
                              "photo_required": true,
                              "gps_policy": {"max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60}
                            }
                            """.trimIndent()
                        )
                    } else {
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "today_vn": "2026-12-03",
                              "open_shift": {
                                "entry_id": "$entryUuid",
                                "event_id": "$betaCheckinUuid",
                                "project_id": "prj_dot2_beta",
                                "recorded_at": "2026-12-03T08:01:00.000Z",
                                "checkout_allowed": true,
                                "shift_business_date": "2026-12-03",
                                "current_entry_project_id": "prj_dot2_beta",
                                "project_changed_mid_shift": false
                              },
                              "server_now": "2026-12-03T08:01:00.100Z",
                              "stale_open_shift": null,
                              "eligible_episodes": [{
                                "entry_id": "$entryUuid",
                                "location": {"address": "HCMC Site", "latitude": 10.776889, "longitude": 106.700806, "confirmed_at": "2026-12-03T07:59:25.616Z", "radius_meters": 200},
                                "project_id": "prj_dot2_beta",
                                "employee_code": "hrp-2026-200901",
                                "first_work_date": "2026-12-02",
                                "project_version": 3,
                                "project_display_name": "Dự Án Beta (HCMC)"
                              }],
                              "worker_account_id": "wa-switch-1",
                              "selection_required": false,
                              "ineligible_episodes": [],
                              "h_max_hours": 16,
                              "photo_required": true,
                              "gps_policy": {"max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60}
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/worker/attendance/history?page=1" -> if (!punchedNewProject) {
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "has_more": false,
                              "items": [{
                                "event_id": "$alphaCheckinUuid",
                                "checkout_event_id": null,
                                "project": "Dự Án Alpha (Hanoi)",
                                "recorded_at": "2026-12-03T07:59:30.964Z",
                                "checkout_at": null,
                                "checkin_photo_state": "AVAILABLE",
                                "checkout_photo_state": "NONE",
                                "status": "PROJECT_CHANGED_MID_SHIFT"
                              }]
                            }
                            """.trimIndent()
                        )
                    } else {
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "has_more": false,
                              "items": [
                                {
                                  "event_id": "$betaCheckinUuid",
                                  "checkout_event_id": null,
                                  "project": "Dự Án Beta (HCMC)",
                                  "recorded_at": "2026-12-03T08:01:00.000Z",
                                  "checkout_at": null,
                                  "checkin_photo_state": "AVAILABLE",
                                  "checkout_photo_state": "NONE",
                                  "status": "OPEN"
                                },
                                {
                                  "event_id": "$alphaCheckinUuid",
                                  "checkout_event_id": null,
                                  "project": "Dự Án Alpha (Hanoi)",
                                  "recorded_at": "2026-12-03T07:59:30.964Z",
                                  "checkout_at": null,
                                  "checkin_photo_state": "AVAILABLE",
                                  "checkout_photo_state": "NONE",
                                  "status": "PROJECT_CHANGED_MID_SHIFT"
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/worker/attendance/punch" && request.method == "POST" -> {
                        lastPunchBody = request.body.readUtf8()
                        punchedNewProject = true
                        MockResponse().setResponseCode(200).setBody(
                            """{"ok":true,"event_id":"$betaCheckinUuid","punch_type":"CHECK_IN","recorded_at":"2026-12-03T08:01:00.000Z","replayed":false}"""
                        )
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val worker = PortalActor(
            appUserId = "w-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val fakeGps = object : AttendanceLocationProvider {
            override suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix> =
                Result.success(CapturedGpsFix(10.776889, 106.700806, 8.0, "2026-12-03T08:00:55.000Z"))
        }
        val fakeJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_ATTENDANCE,
                    locationProvider = fakeGps,
                    bypassRuntimePermissionsInTest = true,
                    directPhotoBytesForTest = fakeJpeg
                )
            }
        }

        waitUntilOrFail("mid_shift_new_project_ready") {
            composeTestRule.onAllNodes(hasTestTag("attendance_stale_open_shift_banner")).fetchSemanticsNodes().isNotEmpty()
        }

        // App unlocks check-in at new project Beta and resolves Alpha project name without showing raw project_id
        composeTestRule.onNodeWithText("Dự Án Beta (HCMC)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_punch_button").assertIsEnabled()
        composeTestRule.onNodeWithText(
            "Ca ngày 03/12/2026 (Dự Án Alpha (Hanoi)) chưa có lượt Ra (Đã đổi dự án giữa ca).",
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithText("prj_dot2_alpha", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Đổi dự án giữa ca", useUnmergedTree = true).assertIsDisplayed()

        // Tap CHẤM CÔNG -> sends CHECK_IN (not CHECK_OUT) for Beta, then shows Beta OPEN + Alpha switched
        composeTestRule.onNodeWithTag("attendance_punch_button").performClick()
        waitUntilOrFail("mid_shift_beta_checked_in") {
            punchedNewProject &&
                composeTestRule.onAllNodes(hasTestTag("attendance_punch_success_box")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("attendance_shift_$betaCheckinUuid")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(lastPunchBody.contains("\"punch_type\":\"CHECK_IN\""))
        assertTrue(lastPunchBody.contains("\"entry_id\":\"$entryUuid\""))
        assertTrue(lastPunchBody.contains("\"paired_checkin_id\":null"))
        composeTestRule.onNodeWithText("Đang trong ca", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đổi dự án giữa ca", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun ctvOpensFinanceDirectlyAndMenuHidesVendorTabs_whileRecruitmentWorkersDeniedAnd401RedirectsToLogin() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path.startsWith("/api/partner/finance") && !path.contains("/transactions") && !path.contains("/monthly") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "overview": {
                                "authorization_date": "2026-12-03",
                                "partner": {
                                  "partner_kind": "COLLABORATOR",
                                  "partner_id": "ctv-1",
                                  "display_name": "CTV Minh Anh",
                                  "tax_type": "TNCN"
                                },
                                "periods": [
                                  {
                                    "period_id": "per-2026-12",
                                    "period_code": "2026-12",
                                    "label": "Kỳ 12/2026",
                                    "start_date": "2026-12-01",
                                    "end_date": "2026-12-31",
                                    "status": "OPEN"
                                  }
                                ],
                                "summary": {
                                  "payable_minor": "8000000",
                                  "sub_ledger_advance_minor": "0",
                                  "shared_advance_balance_minor": "0",
                                  "shared_advance_movement_count": 0,
                                  "sub_ledger_count": 1,
                                  "has_any_ledger": true,
                                  "overdue_payable_minor": "2000000",
                                  "overdue_entry_count": 1
                                },
                                "sub_ledgers": [],
                                "available_projects": []
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/partner/profile" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"profile":{"display_name":"CTV Minh Anh","address":"Hà Nội","phone":"0912000111","partner_code":"ctv_01","partner_kind":"COLLABORATOR","version":1}}""")
                    path == "/api/partner/profile" && request.method == "PATCH" -> MockResponse()
                        .setResponseCode(401)
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED"}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val ctv = PortalActor(
            appUserId = "ctv-1",
            displayName = "CTV Minh Anh",
            partnerAccount = PartnerAccountInfo("COLLABORATOR", "ctv_01", "ACTIVE", false)
        )
        var activeDeepLink by mutableStateOf<String?>("/partner/finance")

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = ctv,
                    deepLinkPath = activeDeepLink,
                    onConsumeDeepLink = { activeDeepLink = null }
                )
            }
        }

        // CTV opens /partner/finance directly and sees finance tab + TNCN tax + overdue summary
        waitUntilOrFail("ctv_finance_screen_loaded", debugInfo = { "requestedPaths=$requestedPaths" }) {
            composeTestRule.onAllNodes(hasTestTag("partner_finance_screen")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("8.000.000 ₫", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_partner_finance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_partner_recruitment").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_partner_workers").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_attendance").assertDoesNotExist()
        composeTestRule.onNodeWithText("Loại thuế", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Thuế TNCN", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Nợ quá hạn", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_finance_overview_overdue_badge").assertIsDisplayed()

        // Account menu shows Sổ công nợ (menu_ctv_finance) and hides Vendor-only recruitment/workers
        composeTestRule.onNodeWithTag("topbar_account_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("menu_ctv_finance").assertIsDisplayed()
        composeTestRule.onNodeWithText("Sổ công nợ", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("menu_ctv_profile").assertIsDisplayed()
        composeTestRule.onNodeWithTag("menu_vendor_recruitment").assertDoesNotExist()
        composeTestRule.onNodeWithTag("menu_vendor_workers").assertDoesNotExist()
        composeTestRule.onNodeWithTag("menu_ctv_profile").performClick()
        composeTestRule.waitForIdle()

        // /partner/recruitment and /partner/workers remain denied for CTV without hitting Vendor APIs
        activeDeepLink = "/partner/recruitment"
        waitUntilOrFail("ctv_denied_recruitment") {
            composeTestRule.onAllNodes(hasTestTag("portal_access_denied_banner")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("partner_profile_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        activeDeepLink = "/partner/workers"
        waitUntilOrFail("ctv_denied_workers") {
            activeDeepLink == null &&
                composeTestRule.onAllNodes(hasTestTag("portal_access_denied_banner")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(requestedPaths.none { it.startsWith("/api/partner/recruitment") || it.startsWith("/api/partner/workers") })
        composeTestRule.onNodeWithText("Tài khoản CTV không có quyền truy cập mục này.", useUnmergedTree = true).assertIsDisplayed()

        // Saving profile when session expired (401) clears user data and opens Login
        composeTestRule.onNodeWithTag("partner_profile_save_button").performClick()
        waitUntilOrFail("ctv_401_to_login") {
            composeTestRule.onAllNodes(hasTestTag("portal_login_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun ctvOpensPartnerFinanceViaDeepLinkAfterLogin() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path == "/api/auth/login" && request.method == "POST" -> MockResponse()
                        .setResponseCode(200)
                        .addHeader("Set-Cookie", "sb=ctv_cookie; Path=/; HttpOnly")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "ctv-1",
                                "display_name": "CTV Minh Anh",
                                "partner_account": {
                                  "partner_kind": "COLLABORATOR",
                                  "partner_code": "ctv_01",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/partner/finance") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "overview": {
                                "authorization_date": "2026-12-03",
                                "partner": {
                                  "partner_kind": "COLLABORATOR",
                                  "partner_id": "ctv-1",
                                  "display_name": "CTV Minh Anh",
                                  "tax_type": "TNCN"
                                },
                                "periods": [],
                                "summary": {
                                  "payable_minor": "3200000",
                                  "sub_ledger_advance_minor": "0",
                                  "shared_advance_balance_minor": "0",
                                  "shared_advance_movement_count": 0,
                                  "sub_ledger_count": 0,
                                  "has_any_ledger": true
                                },
                                "sub_ledgers": [],
                                "available_projects": []
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        var activeDeepLink by mutableStateOf<String?>("/partner/finance")

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = null,
                    deepLinkPath = activeDeepLink,
                    onConsumeDeepLink = { activeDeepLink = null }
                )
            }
        }

        waitUntilOrFail("unauthenticated_deeplink_lands_on_login") {
            composeTestRule.onAllNodes(hasTestTag("portal_login_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("login_type_PARTNER").performClick()
        composeTestRule.onNodeWithTag("login_identifier_input").performTextReplacement("ctv_01")
        composeTestRule.onNodeWithTag("login_password_input").performTextReplacement("Secret#123")
        composeTestRule.onNodeWithTag("login_submit_button").performClick()

        waitUntilOrFail("ctv_post_login_lands_on_finance", debugInfo = { "requestedPaths=$requestedPaths" }) {
            composeTestRule.onAllNodes(hasTestTag("partner_finance_screen")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("3.200.000 ₫", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(requestedPaths.any { it.startsWith("/api/partner/finance") })
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_partner_finance").assertIsDisplayed()
    }

    @Test
    fun partnerFinanceScreen_coversEmptyStatePaginationOver25ReversedBadgeAndPr74PeriodReport() {
        val requestedPaths = CopyOnWriteArrayList<String>()

        fun buildTxItemJson(
            id: String,
            docNo: String,
            sourceKind: String = "SUB_LEDGER",
            ledgerScope: String = "PROJECT_ACCOUNTANT",
            projectDisplayName: String? = "Luxshare ICT",
            amountMinor: String = "1000000",
            isReversed: Boolean = false,
            reversedDocNo: String? = null,
            taxType: String? = null,
            dueDate: String? = null,
            dueStatus: String? = null,
            overdueDays: Int? = null,
            remainingPayableMinor: String? = null
        ): String {
            val projectField = projectDisplayName?.let { "\"$it\"" } ?: "null"
            val revField = reversedDocNo?.let { "\"$it\"" } ?: "null"
            val taxField = taxType?.let { "\"$it\"" } ?: "null"
            val dueDateField = dueDate?.let { "\"$it\"" } ?: "null"
            val dueStatusField = dueStatus?.let { "\"$it\"" } ?: "null"
            val overdueField = overdueDays?.toString() ?: "null"
            val remField = remainingPayableMinor?.let { "\"$it\"" } ?: "null"
            return """
                {
                  "transaction_id": "$id",
                  "source_kind": "$sourceKind",
                  "ledger_scope": "$ledgerScope",
                  "effective_date": "2026-12-03",
                  "document_no": "$docNo",
                  "project_display_name": $projectField,
                  "contract_type": "SEASONAL",
                  "transaction_type": "OBLIGATION",
                  "transaction_category": "OBLIGATION",
                  "amount_minor": "$amountMinor",
                  "balance_delta_minor": "$amountMinor",
                  "balance_after_minor": "$amountMinor",
                  "is_reversed": $isReversed,
                  "due_date": $dueDateField,
                  "reference_document_no": null,
                  "tax_type": $taxField,
                  "remaining_payable_minor": $remField,
                  "due_status": $dueStatusField,
                  "overdue_days": $overdueField,
                  "reversed_document_no": $revField
                }
            """.trimIndent()
        }

        val page1Items = (1..25).joinToString(",") { idx ->
            when (idx) {
                1 -> buildTxItemJson(
                    id = "tx-1",
                    docNo = "CN-001",
                    sourceKind = "SUB_LEDGER",
                    ledgerScope = "PROJECT_ACCOUNTANT",
                    isReversed = true,
                    reversedDocNo = "CN-ORIG-01",
                    taxType = "VAT",
                    dueDate = "2026-11-20",
                    dueStatus = "OVERDUE",
                    overdueDays = 13,
                    remainingPayableMinor = "4500000"
                )
                2 -> buildTxItemJson(
                    id = "tx-2",
                    docNo = "TU-002",
                    sourceKind = "SHARED_ADVANCE",
                    ledgerScope = "SHARED_ADVANCE",
                    projectDisplayName = null,
                    amountMinor = "5000000000",
                    taxType = null,
                    dueDate = null,
                    dueStatus = "NO_DUE_DATE",
                    overdueDays = null,
                    remainingPayableMinor = null
                )
                else -> buildTxItemJson(id = "tx-$idx", docNo = "CN-${idx.toString().padStart(3, '0')}")
            }
        }
        val page2Items = (26..30).joinToString(",") { idx ->
            buildTxItemJson(id = "tx-$idx", docNo = "CN-${idx.toString().padStart(3, '0')}")
        }

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path.startsWith("/api/partner/recruitment/summary") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"summary":{"vendor_id":"v-1","vendor_name":"VD DHR","date_from":"2026-12-01","date_to":"2026-12-30","project_id":null,"group_by":"month","total_workers":12,"on_count":10,"off_count":2,"unconfirmed_count":0,"by_project":[],"by_period":[],"available_projects":[]}}""")
                    path.startsWith("/api/partner/finance/transactions") -> when {
                        path.contains("due_status=PAID") -> MockResponse()
                            .setResponseCode(200)
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "transactions": {
                                    "filters": {"month": null, "period_id": null, "due_status": "PAID"},
                                    "pagination": {"page": 1, "page_size": 25, "total_count": 0, "total_pages": 1},
                                    "items": []
                                  }
                                }
                                """.trimIndent()
                            )
                        path.contains("page=2") -> MockResponse()
                            .setResponseCode(200)
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "transactions": {
                                    "filters": {"month": null, "period_id": null, "due_status": null},
                                    "pagination": {"page": 2, "page_size": 25, "total_count": 30, "total_pages": 2},
                                    "items": [$page2Items]
                                  }
                                }
                                """.trimIndent()
                            )
                        else -> MockResponse()
                            .setResponseCode(200)
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "transactions": {
                                    "filters": {"month": null, "period_id": null, "due_status": null},
                                    "pagination": {"page": 1, "page_size": 25, "total_count": 30, "total_pages": 2},
                                    "items": [$page1Items]
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/partner/finance/monthly") -> if (path.contains("period_id=per-2026-12")) {
                        MockResponse()
                            .setResponseCode(200)
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "report": {
                                    "filters": {"month": null, "period_id": "per-2026-12", "project_id": null, "contract_type": "all"},
                                    "partner": {"partner_kind": "VENDOR", "partner_id": "v-1", "display_name": "VD DHR", "tax_type": "VAT"},
                                    "period": {
                                      "period_id": "per-2026-12",
                                      "period_code": "2026-12",
                                      "label": "Kỳ 12/2026",
                                      "start_date": "2026-12-01",
                                      "end_date": "2026-12-31",
                                      "status": "OPEN",
                                      "month": null
                                    },
                                    "totals": {
                                      "sub_ledger_count": 2,
                                      "obligations_in_month_minor": "15000000",
                                      "paid_in_month_minor": "5000000",
                                      "advanced_in_month_minor": "1000000",
                                      "closing_payable_minor": "10000000",
                                      "closing_advance_minor": "1000000",
                                      "overdue_payable_minor": "4500000",
                                      "overdue_entry_count": 2
                                    },
                                    "rows": [
                                      {
                                        "book_key": "PRJ_LUX:SEASONAL",
                                        "project_id": "PRJ_LUX",
                                        "project_display_name": "Luxshare ICT",
                                        "contract_type": "SEASONAL",
                                        "balance_before_month_minor": "0",
                                        "obligations_in_month_minor": "15000000",
                                        "paid_and_advanced_in_month_minor": "5000000",
                                        "closing_balance_minor": "10000000",
                                        "closing_direction": "PAYABLE",
                                        "in_month_entry_count": 4,
                                        "overdue_payable_minor": "4500000",
                                        "overdue_entry_count": 2
                                      },
                                      {
                                        "book_key": "PRJ_FOX:OFFICIAL",
                                        "project_id": "PRJ_FOX",
                                        "project_display_name": "Foxconn",
                                        "contract_type": "OFFICIAL",
                                        "balance_before_month_minor": "0",
                                        "obligations_in_month_minor": "0",
                                        "paid_and_advanced_in_month_minor": "1000000",
                                        "closing_balance_minor": "1000000",
                                        "closing_direction": "ADVANCE",
                                        "in_month_entry_count": 1,
                                        "overdue_payable_minor": "0",
                                        "overdue_entry_count": 0
                                      }
                                    ]
                                  }
                                }
                                """.trimIndent()
                            )
                    } else {
                        MockResponse()
                            .setResponseCode(200)
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "report": {
                                    "filters": {"month": "2026-12", "project_id": null, "contract_type": "all"},
                                    "partner": {"partner_kind": "VENDOR", "partner_id": "v-1", "display_name": "VD DHR", "tax_type": "VAT"},
                                    "totals": {
                                      "sub_ledger_count": 1,
                                      "obligations_in_month_minor": "10000000",
                                      "paid_in_month_minor": "0",
                                      "advanced_in_month_minor": "0",
                                      "closing_payable_minor": "10000000",
                                      "closing_advance_minor": "0"
                                    },
                                    "rows": [
                                      {
                                        "book_key": "PRJ_LUX:SEASONAL",
                                        "project_id": "PRJ_LUX",
                                        "project_display_name": "Luxshare ICT",
                                        "contract_type": "SEASONAL",
                                        "balance_before_month_minor": "0",
                                        "obligations_in_month_minor": "10000000",
                                        "paid_and_advanced_in_month_minor": "0",
                                        "closing_balance_minor": "10000000",
                                        "closing_direction": "PAYABLE",
                                        "in_month_entry_count": 1
                                      }
                                    ]
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/partner/finance") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "overview": {
                                "authorization_date": "2026-12-03",
                                "partner": {"partner_kind": "VENDOR", "partner_id": "v-1", "display_name": "VD DHR", "tax_type": "VAT"},
                                "periods": [
                                  {
                                    "period_id": "per-2026-12",
                                    "period_code": "2026-12",
                                    "label": "Kỳ 12/2026",
                                    "start_date": "2026-12-01",
                                    "end_date": "2026-12-31",
                                    "status": "OPEN"
                                  }
                                ],
                                "summary": {
                                  "payable_minor": "5000000000",
                                  "sub_ledger_advance_minor": "0",
                                  "shared_advance_balance_minor": "0",
                                  "shared_advance_movement_count": 0,
                                  "sub_ledger_count": 1,
                                  "has_any_ledger": true,
                                  "overdue_payable_minor": "4500000",
                                  "overdue_entry_count": 2
                                },
                                "sub_ledgers": [
                                  {
                                    "book_key": "LEGACY:UNALLOCATED",
                                    "ledger_scope": "LEGACY_UNALLOCATED",
                                    "project_id": "",
                                    "project_display_name": null,
                                    "contract_type": "UNCLASSIFIED",
                                    "current_balance_minor": "5000000000",
                                    "balance_direction": "PAYABLE",
                                    "payable_minor": "5000000000",
                                    "advance_minor": "0",
                                    "entry_count": 2,
                                    "latest_effective_date": "2026-12-03"
                                  }
                                ],
                                "available_projects": []
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val vendor = PortalActor(
            appUserId = "v-1",
            displayName = "VD DHR",
            partnerAccount = PartnerAccountInfo("VENDOR", "dhr.vd", "ACTIVE", false)
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = vendor,
                    initialTab = PortalAppTab.PARTNER_FINANCE
                )
            }
        }

        waitUntilOrFail("finance_overview_pr74_loaded") {
            composeTestRule.onAllNodes(hasTestTag("partner_finance_overview_overdue_badge")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Loại thuế", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Thuế GTGT (VAT)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Nợ quá hạn", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Sổ chưa phân bổ dự án", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("5.000.000.000 ₫", useUnmergedTree = true).onFirst().assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("LEGACY_UNALLOCATED", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())

        // Tab 1: Transactions -> page 1 (25 items), reversed badge, tax/due/overdue fields, SHARED_ADVANCE + nullable fields, then pagination to page 2 (30 items)
        composeTestRule.onNodeWithTag("partner_finance_tab_transactions").performClick()
        waitUntilOrFail("finance_tx_page1_loaded") {
            composeTestRule.onAllNodes(hasTestTag("partner_finance_tx_card_tx-1")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Đang hiển thị 25 / 30 giao dịch", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_finance_tx_reversed_tx-1").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã đảo", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đảo phiếu: CN-ORIG-01", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Loại thuế", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Thuế GTGT (VAT)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Hạn phải trả", substring = true, useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Nợ quá hạn", useUnmergedTree = true).assertIsDisplayed()

        val verticalListMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeTestRule.onNode(verticalListMatcher).performScrollToNode(hasTestTag("partner_finance_tx_card_tx-2"))
        composeTestRule.onNodeWithText("Dư ứng chung", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(
            "Expected filter chip + tx-2 NO_DUE_DATE badge to render 'Không có hạn'",
            composeTestRule.onAllNodesWithText("Không có hạn", useUnmergedTree = true).fetchSemanticsNodes().size >= 2
        )
        composeTestRule.onNodeWithText("5.000.000.000 ₫", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("SHARED_ADVANCE", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("SUB_LEDGER", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("PROJECT_ACCOUNTANT", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("NO_DUE_DATE", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("null", substring = true, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())

        composeTestRule.onNode(verticalListMatcher).performScrollToNode(hasTestTag("partner_finance_tx_load_more"))
        composeTestRule.onNodeWithTag("partner_finance_tx_load_more").performClick()

        waitUntilOrFail("finance_tx_page2_fetched", debugInfo = { "requestedPaths=$requestedPaths" }) {
            requestedPaths.any { it.contains("/api/partner/finance/transactions") && it.contains("page=2") } &&
                composeTestRule.onAllNodes(hasTestTag("partner_finance_tx_load_more")).fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNode(verticalListMatcher).performScrollToNode(hasTestTag("partner_finance_tx_card_tx-30"))
        composeTestRule.onNodeWithTag("partner_finance_tx_card_tx-30").assertIsDisplayed()
        composeTestRule.onNode(verticalListMatcher).performScrollToIndex(0)
        composeTestRule.onNodeWithText("Đang hiển thị 30 / 30 giao dịch", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_finance_tx_card_tx-1").assertIsDisplayed()

        // Filter by period_id and due_status=PAID -> empty transactions shows "Chưa có giao dịch"
        composeTestRule.onNodeWithTag("partner_finance_tx_period_chip_per-2026-12").performScrollTo().performClick()
        waitUntilOrFail("tx_period_filter_sent") {
            requestedPaths.any { it.contains("period_id=per-2026-12") && !it.contains("month=") }
        }
        composeTestRule.onNodeWithTag("partner_finance_tx_due_chip_PAID").performScrollTo().performClick()
        waitUntilOrFail("tx_empty_state_shown") {
            composeTestRule.onAllNodes(hasTestTag("partner_finance_tx_empty")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Chưa có giao dịch", useUnmergedTree = true).assertIsDisplayed()

        // Tab 2: Period & Monthly Report -> period selection sends period_id without month and handles filters.month = null cleanly
        composeTestRule.onNodeWithTag("partner_finance_tab_report").performClick()
        waitUntilOrFail("finance_report_initial_loaded") {
            composeTestRule.onAllNodesWithText("Cuối kỳ (HRP còn phải trả)", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("partner_finance_report_period_chip_per-2026-12").performScrollTo().performClick()
        waitUntilOrFail("finance_report_period_loaded", debugInfo = { "requestedPaths=$requestedPaths" }) {
            requestedPaths.any { it.startsWith("/api/partner/finance/monthly") && it.contains("period_id=per-2026-12") } &&
                composeTestRule.onAllNodesWithText("Tổng hợp Kỳ 12/2026", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        val periodReportReq = requestedPaths.last { it.startsWith("/api/partner/finance/monthly") }
        assertTrue(periodReportReq.contains("period_id=per-2026-12"))
        assertFalse("period_id request must not include month", periodReportReq.contains("month="))

        composeTestRule.onNodeWithText("Tổng hợp Kỳ 12/2026", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Loại thuế", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Nợ quá hạn", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("Cuối kỳ (HRP còn phải trả)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Cuối kỳ (Đối tác đang dư ứng)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Cuối kỳ đối tác dư ứng", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("PAYABLE", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("Vendor đang dư ứng", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("null", substring = true, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun vendorViewsFinanceOverviewAnd401SessionExpiryWipesToLogin() {
        val server = MockWebServer()
        var trigger401 = false
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (trigger401) {
                    return MockResponse().setResponseCode(401).setBody("""{"ok":false,"code":"UNAUTHENTICATED"}""")
                }
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/partner/recruitment/summary") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"summary":{"vendor_id":"v-1","vendor_name":"VD DHR","date_from":"2026-12-01","date_to":"2026-12-30","project_id":null,"group_by":"month","total_workers":12,"on_count":10,"off_count":2,"unconfirmed_count":0,"by_project":[],"by_period":[],"available_projects":[]}}""")
                    path.startsWith("/api/partner/finance") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"overview":{"authorization_date":"2026-12-03","vendor":{"vendor_id":"v-1","display_name":"VD DHR"},"filters":{"project_id":null,"contract_type":"all"},"summary":{"payable_minor":"25000000","sub_ledger_advance_minor":"0","shared_advance_balance_minor":"0","shared_advance_movement_count":0,"sub_ledger_count":0,"has_any_ledger":false},"sub_ledgers":[],"available_projects":[]}}""")
                    path.startsWith("/api/public/jobs") -> MockResponse().setResponseCode(200).setBody(fakeJobsEnvelopeJson())
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        serversToClose.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val vendor = PortalActor(
            appUserId = "v-1",
            displayName = "VD DHR",
            partnerAccount = PartnerAccountInfo("VENDOR", "dhr.vd", "ACTIVE", false)
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(httpClient = client, initialActor = vendor)
            }
        }

        waitUntilOrFail("partner_recruitment_screen_loaded") {
            composeTestRule.onAllNodes(hasTestTag("partner_recruitment_screen")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("12", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_attendance").assertDoesNotExist()
        composeTestRule.onNodeWithText("12", useUnmergedTree = true).assertIsDisplayed()

        // Navigate to Sổ công nợ
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_partner_finance").performClick()
        waitUntilOrFail("partner_finance_screen_loaded") {
            composeTestRule.onAllNodes(hasTestTag("partner_finance_screen")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("25.000.000 ₫", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("25.000.000 ₫", useUnmergedTree = true).assertIsDisplayed()

        // Verify Partner job cards hide "Ứng tuyển ngay"
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_jobs").performClick()
        waitUntilOrFail("vendor_jobs_card") {
            composeTestRule.onAllNodes(hasTestTag("public_job_card_cong-ty-tnhh-luxshare-11111111-1111-4111-8111-111111111111"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("public_job_quick_apply_cong-ty-tnhh-luxshare-11111111-1111-4111-8111-111111111111")
            .assertDoesNotExist()

        // Simulate session expiration on next Vendor call -> wipes user state and lands on Login
        trigger401 = true
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_partner_workers").performClick()
        waitUntilOrFail("vendor_401_to_login") {
            composeTestRule.onAllNodes(hasTestTag("portal_login_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun workerAttendance_historyErrorKeepsPunchButtonInteractiveAndRetriesCleanly() {
        var historyShouldFail = true
        val contextJson = """
            {
              "ok": true,
              "today_vn": "2026-12-04",
              "server_now": "2026-12-04T02:00:00Z",
              "open_shift": null,
              "stale_open_shift": null,
              "eligible_episodes": [
                {
                  "entry_id": "ep-hist-1",
                  "employee_code": "HRP-901",
                  "project_id": "prj-alpha",
                  "project_display_name": "Dự án Alpha",
                  "project_version": 1,
                  "first_work_date": "2026-12-01",
                  "location": {
                    "latitude": 21.0285,
                    "longitude": 105.8048,
                    "radius_meters": 200,
                    "address": "KCN Quế Võ",
                    "confirmed_at": "2026-12-01T01:00:00Z"
                  }
                }
              ],
              "ineligible_episodes": [],
              "selection_required": false,
              "h_max_hours": 16,
              "photo_required": false,
              "gps_policy": {
                "max_radius_meters": 200,
                "max_accuracy_meters": 50,
                "max_gps_age_seconds": 60
              }
            }
        """.trimIndent()

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/worker/attendance/context") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(contextJson)
                    path.startsWith("/api/worker/attendance/history") -> if (historyShouldFail) {
                        MockResponse()
                            .setResponseCode(500)
                            .setBody("""{"ok":false,"code":"HISTORY_TEMPORARY_DOWN"}""")
                    } else {
                        MockResponse()
                            .setResponseCode(200)
                            .setBody(
                                """{"ok":true,"items":[{"event_id":"ev-recovered","entry_id":"ep-hist-1","punch_type":"CHECK_IN","recorded_at":"2026-12-04T01:15:00Z","shift_business_date":"2026-12-04","project":"Dự án Alpha","has_photo":false}],"pagination":{"page":1,"page_size":20,"has_more":false}}"""
                            )
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val client = trackClient(
            PortalHttpClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                cookieJar = HostScopedCookieJar(cipher = testCipher())
            )
        )
        val worker = PortalActor(
            appUserId = "u-worker-hist",
            displayName = "NLĐ Test",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1, "001199000123")
        )
        val fakeLocationProvider = object : AttendanceLocationProvider {
            override fun isLocationEnabled(context: Context): Boolean = true
            override suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix> =
                Result.success(CapturedGpsFix(21.0285, 105.8048, 8.0, "2026-12-04T02:00:00Z"))
        }

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_ATTENDANCE,
                    locationProvider = fakeLocationProvider,
                    bypassRuntimePermissionsInTest = true
                )
            }
        }

        waitUntilOrFail("punch_button_visible_even_when_history_fails") {
            composeTestRule.onAllNodes(hasTestTag("attendance_punch_button")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("attendance_history_retry_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("attendance_active_project_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_punch_button").assertIsEnabled()
        composeTestRule.onNodeWithTag("attendance_history_error_box").assertIsDisplayed()

        historyShouldFail = false
        composeTestRule.onNodeWithTag("attendance_history_retry_button").performScrollTo().performClick()

        waitUntilOrFail("history_recovered_after_retry") {
            composeTestRule.onAllNodes(hasTestTag("attendance_shift_ev-recovered")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("attendance_history_error_box").assertDoesNotExist()
        composeTestRule.onNodeWithText("08:15", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun workerChangePassword_handles401InvalidCurrent422WeakAndClearsMustChangeNoticeWithoutRelogin() {
        var attempt = 0
        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/worker/profile" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "profile": {
                                "worker_account_id": "wa-cpw-1",
                                "worker_id": "33333333-3333-4333-8333-333333333333",
                                "worker_code": "NLD-0001234",
                                "app_user_id": "w-cpw-1",
                                "display_name": "Nguyễn Văn An",
                                "cccd_masked": "********0123",
                                "cccd_last4": "0123",
                                "account_state": "ACTIVE",
                                "activated_at": "2026-12-01T08:00:00Z",
                                "must_change_password": true,
                                "password_changed_at": null,
                                "verified_episode_count": 1,
                                "version": 1
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/auth/change-password" && request.method == "POST" -> {
                        attempt++
                        when (attempt) {
                            1 -> MockResponse()
                                .setResponseCode(401)
                                .setBody("""{"ok":false,"code":"AUTH_INVALID_CURRENT_PASSWORD"}""")
                            2 -> MockResponse()
                                .setResponseCode(422)
                                .setBody("""{"ok":false,"code":"AUTH_PASSWORD_TOO_WEAK"}""")
                            else -> MockResponse()
                                .setResponseCode(200)
                                .setBody("""{"ok":true}""")
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val client = trackClient(
            PortalHttpClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                cookieJar = HostScopedCookieJar(cipher = testCipher())
            )
        )
        val worker = PortalActor(
            appUserId = "w-cpw-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", true, 1, "001199000123")
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_PROFILE
                )
            }
        }

        waitUntilOrFail("worker_profile_notice_visible") {
            composeTestRule.onAllNodes(hasTestTag("worker_voluntary_password_notice")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            composeTestRule.onAllNodesWithText("tự nguyện", substring = true, ignoreCase = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("worker_change_password_button").performScrollTo().performClick()
        waitUntilOrFail("change_password_dialog_open") {
            composeTestRule.onAllNodes(hasTestTag("change_password_dialog")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            composeTestRule.onAllNodesWithText("tự nguyện", substring = true, ignoreCase = true, useUnmergedTree = true)
                .fetchSemanticsNodes().isEmpty()
        )

        // 1) 401 AUTH_INVALID_CURRENT_PASSWORD -> stays logged in & displays Vietnamese error
        composeTestRule.onNodeWithTag("change_password_current_input").performTextReplacement("wrongpw")
        composeTestRule.onNodeWithTag("change_password_new_input").performTextReplacement("StrongPass#2026")
        composeTestRule.onNodeWithTag("change_password_confirm_input").performTextReplacement("StrongPass#2026")
        composeTestRule.onNodeWithTag("change_password_submit_button").performClick()

        waitUntilOrFail("change_pw_401_error") {
            attempt >= 1 &&
                composeTestRule.onAllNodes(hasTestTag("change_password_error_box")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("portal_login_screen").assertDoesNotExist()
        composeTestRule.onNodeWithTag("change_password_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Mật khẩu hiện tại chưa chính xác.", useUnmergedTree = true).assertIsDisplayed()

        // 2) 422 AUTH_PASSWORD_TOO_WEAK -> displays weak password message
        composeTestRule.onNodeWithTag("change_password_current_input").performTextReplacement("hrp12345")
        composeTestRule.onNodeWithTag("change_password_new_input").performTextReplacement("hrp12345")
        composeTestRule.onNodeWithTag("change_password_confirm_input").performTextReplacement("hrp12345")
        composeTestRule.onNodeWithTag("change_password_submit_button").performClick()

        waitUntilOrFail("change_pw_422_error") {
            attempt >= 2 &&
                composeTestRule.onAllNodesWithText(
                    "Mật khẩu mới cần tối thiểu 8 ký tự và không được trùng mật khẩu mặc định.",
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
        }

        // 3) 200 {ok:true} -> clears mustChangePassword notice without re-login
        composeTestRule.onNodeWithTag("change_password_new_input").performTextReplacement("StrongPass#2026")
        composeTestRule.onNodeWithTag("change_password_confirm_input").performTextReplacement("StrongPass#2026")
        composeTestRule.onNodeWithTag("change_password_submit_button").performClick()

        waitUntilOrFail("change_pw_200_success") {
            attempt >= 3 &&
                composeTestRule.onAllNodes(hasTestTag("change_password_success_box")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("change_password_close_button").performClick()
        waitUntilOrFail("change_pw_notice_cleared") {
            composeTestRule.onAllNodes(hasTestTag("change_password_dialog")).fetchSemanticsNodes().isEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("worker_voluntary_password_notice")).fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNodeWithTag("worker_profile_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_voluntary_password_notice").assertDoesNotExist()
    }

    @Test
    fun workerProfileZeroEpisodes_displaysWorkerCodeAnd401OnEpisodesWipesToLogin() {
        var episodesCallCount = 0
        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/worker/profile" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "profile": {
                                "worker_account_id": "wa-0",
                                "worker_id": "44444444-4444-4444-8444-444444444444",
                                "worker_code": "NLD-0001234",
                                "app_user_id": "w-0",
                                "display_name": "Lê Thị Hoa",
                                "cccd_masked": "********0888",
                                "cccd_last4": "0888",
                                "account_state": "ACTIVE",
                                "activated_at": "2026-12-01T08:00:00Z",
                                "must_change_password": false,
                                "password_changed_at": null,
                                "verified_episode_count": 0,
                                "version": 1
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/worker/episodes") -> {
                        episodesCallCount++
                        if (episodesCallCount == 1) {
                            MockResponse()
                                .setResponseCode(200)
                                .setBody("""{"ok":true,"worker_account_id":"wa-0","page":1,"page_size":25,"total":0,"episodes":[]}""")
                        } else {
                            MockResponse()
                                .setResponseCode(401)
                                .setBody("""{"ok":false,"code":"UNAUTHENTICATED"}""")
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val jar = HostScopedCookieJar(cipher = testCipher())
        jar.saveFromResponse(
            "$baseUrl/api/auth/login".toHttpUrl(),
            listOf(
                Cookie.Builder()
                    .name("vlmb_sid")
                    .value("worker-0-session")
                    .domain("127.0.0.1")
                    .path("/")
                    .expiresAt(System.currentTimeMillis() + 3_600_000L)
                    .httpOnly()
                    .build()
            )
        )
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = jar))
        val worker = PortalActor(
            appUserId = "w-0",
            displayName = "Lê Thị Hoa",
            workerAccount = WorkerAccountInfo("********0888", "0888", "ACTIVE", false, 0, "001199000888")
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_PROFILE
                )
            }
        }

        waitUntilOrFail("worker_zero_profile_loaded") {
            composeTestRule.onAllNodesWithText("NLD-0001234", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("NLD-0001234", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("0 đợt làm việc", useUnmergedTree = true).assertIsDisplayed()

        // Episodes entry inside Profile -> 0 episodes empty message
        composeTestRule.onNodeWithTag("worker_profile_episodes_button").performClick()
        waitUntilOrFail("worker_zero_episodes_empty_shown") {
            episodesCallCount >= 1 &&
                composeTestRule.onAllNodesWithText(
                    "Chưa có lịch sử đợt làm việc nào được liên kết.",
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Chưa có lịch sử đợt làm việc nào được liên kết.", useUnmergedTree = true)
            .assertIsDisplayed()

        // Subsequent 401 UNAUTHENTICATED on /api/worker/episodes -> wipes session cookies & returns to Login
        composeTestRule.onNodeWithTag("worker_episodes_back_button").performClick()
        waitUntilOrFail("back_on_worker_profile") {
            composeTestRule.onAllNodes(hasTestTag("worker_profile_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("worker_profile_episodes_button").performClick()
        waitUntilOrFail("worker_episodes_401_to_login") {
            episodesCallCount >= 2 &&
                composeTestRule.onAllNodes(hasTestTag("portal_login_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue("401 UNAUTHENTICATED must wipe stored session cookies", jar.loadForRequest("$baseUrl/api/worker/episodes".toHttpUrl()).isEmpty())
        composeTestRule.onNodeWithText("Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại.", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun workerEpisodes_paginationOver25MultiProjectAndNullSafeDetail() {
        val requestedPaths = CopyOnWriteArrayList<String>()

        fun episodeJson(
            index: Int,
            entryId: String,
            projectName: String,
            status: String,
            firstWorkDate: String,
            leaveDate: String?
        ): String {
            val leaveField = leaveDate?.let { "\"$it\"" } ?: "null"
            return """
                {
                  "entry_id": "$entryId",
                  "link_id": "lk-$index",
                  "employee_code": "HRP-${index.toString().padStart(3, '0')}",
                  "project_id": "prj-$index",
                  "project_name": "$projectName",
                  "first_work_date": "$firstWorkDate",
                  "labor_type": "THOI_VU",
                  "labor_type_display": "Thời vụ",
                  "provider_type": "INTERNAL",
                  "employment_status": "$status",
                  "employment_status_effective_date": "${leaveDate ?: firstWorkDate}",
                  "leave_date": $leaveField,
                  "verified_at": "2026-12-01T08:00:00Z",
                  "entry_version": 1
                }
            """.trimIndent()
        }

        val page1Episodes = (1..25).joinToString(",") { idx ->
            when (idx) {
                1 -> episodeJson(1, "ep-1", "Luxshare ICT", "ON", "2026-10-01", null)
                2 -> episodeJson(2, "ep-2", "Foxconn Bắc Giang", "OFF", "2026-09-01", "2026-11-20")
                else -> episodeJson(idx, "ep-$idx", "Dự án $idx", "ON", "2026-08-01", null)
            }
        }
        val page2Episodes = (26..27).joinToString(",") { idx ->
            episodeJson(idx, "ep-$idx", "Dự án $idx", "OFF", "2026-07-01", "2026-07-31")
        }

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path.startsWith("/api/worker/episodes/ep-1") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "episode": {
                                "worker_account_id": "wa-ep-1",
                                "entry_id": "ep-1",
                                "link_id": "lk-1",
                                "verified_at": "2026-12-01T08:00:00Z",
                                "employee_code": "HRP-001",
                                "project_id": "prj-1",
                                "project_name": "Luxshare ICT",
                                "first_work_date": "2026-10-01",
                                "labor_type_display": "Thời vụ",
                                "provider_type": "INTERNAL",
                                "recruiter_name": null,
                                "employment_status": "ON",
                                "employment_status_effective_date": "2026-10-01",
                                "leave_date": null,
                                "display_name": "Nguyễn Văn An",
                                "gender": null,
                                "date_of_birth": null,
                                "cccd_masked": "********0123",
                                "address_masked": null,
                                "phone_masked": null,
                                "employment_status_history": [
                                  {
                                    "event_id": "ev-on",
                                    "status": "ON",
                                    "effective_date": "2026-10-01",
                                    "leave_date": null,
                                    "version": 1,
                                    "applied_at": "2026-10-01T02:00:00Z"
                                  },
                                  {
                                    "event_id": "ev-off",
                                    "status": "OFF",
                                    "effective_date": "2026-11-20",
                                    "leave_date": "2026-11-20",
                                    "version": 2,
                                    "applied_at": "2026-11-20T08:00:00Z"
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/worker/episodes/ep-2") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "episode": {
                                "worker_account_id": "wa-ep-1",
                                "entry_id": "ep-2",
                                "link_id": "lk-2",
                                "verified_at": "2026-12-01T08:00:00Z",
                                "employee_code": "HRP-002",
                                "project_id": "prj-2",
                                "project_name": "Foxconn Bắc Giang",
                                "first_work_date": "2026-09-01",
                                "labor_type_display": "Thời vụ",
                                "provider_type": "INTERNAL",
                                "recruiter_name": null,
                                "employment_status": "OFF",
                                "employment_status_effective_date": "2026-11-20",
                                "leave_date": "2026-11-20",
                                "display_name": "Nguyễn Văn An",
                                "gender": "FEMALE",
                                "date_of_birth": "",
                                "cccd_masked": "********0123",
                                "address_masked": null,
                                "phone_masked": null,
                                "employment_status_history": [
                                  {
                                    "event_id": "ev-2-on",
                                    "status": "ON",
                                    "effective_date": "2026-09-01",
                                    "leave_date": null,
                                    "version": 1,
                                    "applied_at": "2026-09-01T02:00:00Z"
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/episodes?page=2&page_size=25" -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"worker_account_id":"wa-ep-1","page":2,"page_size":25,"total":27,"episodes":[$page2Episodes]}""")
                    path.startsWith("/api/worker/episodes") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"worker_account_id":"wa-ep-1","page":1,"page_size":25,"total":27,"episodes":[$page1Episodes]}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val client = trackClient(
            PortalHttpClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                cookieJar = HostScopedCookieJar(cipher = testCipher())
            )
        )
        val worker = PortalActor(
            appUserId = "w-ep-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 27, "001199000123")
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_EPISODES
                )
            }
        }

        waitUntilOrFail("worker_episodes_page1_loaded") {
            composeTestRule.onAllNodes(hasTestTag("worker_episode_ep-1")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Tổng cộng 27 đợt", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Luxshare ICT", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Đang làm", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("Foxconn Bắc Giang", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã nghỉ", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Ngày nghỉ việc: 20/11/2026", useUnmergedTree = true).assertIsDisplayed()

        // Open episode 1 detail (date_of_birth: null, gender: null, phone_masked: null, address_masked: null)
        composeTestRule.onNodeWithTag("worker_episode_ep-1").performClick()
        waitUntilOrFail("worker_episode_ep1_detail_loaded") {
            composeTestRule.onAllNodes(hasTestTag("worker_episode_detail_dialog")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("Chưa cập nhật", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Chưa cập nhật", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("• Đang làm (01/10/2026)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("• Đã nghỉ (20/11/2026)", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("null", substring = true, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithText("Đóng").performClick()
        composeTestRule.waitForIdle()

        // Open episode 2 detail (date_of_birth: "", leave_date: 2026-11-20)
        composeTestRule.onNodeWithTag("worker_episode_ep-2").performClick()
        waitUntilOrFail("worker_episode_ep2_detail_loaded") {
            composeTestRule.onAllNodes(hasTestTag("worker_episode_detail_dialog")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("Chưa cập nhật", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Chưa cập nhật", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Nữ", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("20/11/2026", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("FEMALE", substring = true, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeTestRule.onAllNodesWithText("null", substring = true, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        composeTestRule.onNodeWithText("Đóng").performClick()
        composeTestRule.waitForIdle()

        // Pagination >25 -> click "Tải thêm đợt làm việc" -> fetches ?page=2&page_size=25 -> shows items 26..27
        val verticalListMatcher = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        composeTestRule.onNode(verticalListMatcher).performScrollToNode(hasTestTag("worker_episodes_load_more"))
        composeTestRule.onNodeWithText("Tải thêm đợt làm việc", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_episodes_load_more").performClick()

        waitUntilOrFail("worker_episodes_page2_loaded", debugInfo = { "requestedPaths=$requestedPaths" }) {
            requestedPaths.any { it == "/api/worker/episodes?page=2&page_size=25" } &&
                composeTestRule.onAllNodes(hasTestTag("worker_episodes_load_more")).fetchSemanticsNodes().isEmpty()
        }
        composeTestRule.onNode(verticalListMatcher).performScrollToNode(hasTestTag("worker_episode_ep-27"))
        composeTestRule.onNodeWithTag("worker_episode_ep-26").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_episode_ep-27").assertIsDisplayed()
    }

    @Test
    fun partnerFinance_emptyLedgerTabRetryAndNetAdvanceMonthlyReport() {
        var overviewAttempts = 0
        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/partner/finance/monthly") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "report": {
                                "filters": {"month": null, "period_id": null, "project_id": null, "contract_type": "all"},
                                "partner": {"partner_kind": "VENDOR", "partner_id": "v-adv", "display_name": "VD Dư Ứng", "tax_type": null},
                                "totals": {
                                  "sub_ledger_count": 0,
                                  "obligations_in_month_minor": "0",
                                  "paid_in_month_minor": "0",
                                  "advanced_in_month_minor": "5000000000",
                                  "closing_payable_minor": "0",
                                  "closing_advance_minor": "5000000000"
                                },
                                "rows": []
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/partner/finance") -> {
                        overviewAttempts++
                        if (overviewAttempts == 1) {
                            MockResponse()
                                .setResponseCode(503)
                                .setBody("""{"ok":false,"code":"PARTNER_FINANCE_UNAVAILABLE"}""")
                        } else {
                            MockResponse()
                                .setResponseCode(200)
                                .setBody(
                                    """
                                    {
                                      "ok": true,
                                      "overview": {
                                        "authorization_date": "2026-12-08",
                                        "partner": {"partner_kind": "VENDOR", "partner_id": "v-adv", "display_name": "VD Dư Ứng", "tax_type": null},
                                        "periods": [],
                                        "summary": {
                                          "payable_minor": "0",
                                          "sub_ledger_advance_minor": "0",
                                          "shared_advance_balance_minor": "5000000000",
                                          "shared_advance_movement_count": 1,
                                          "sub_ledger_count": 0,
                                          "has_any_ledger": false
                                        },
                                        "sub_ledgers": [],
                                        "available_projects": []
                                      }
                                    }
                                    """.trimIndent()
                                )
                        }
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val client = trackClient(
            PortalHttpClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                cookieJar = HostScopedCookieJar(cipher = testCipher())
            )
        )
        val vendor = PortalActor(
            appUserId = "v-adv",
            displayName = "VD Dư Ứng",
            partnerAccount = PartnerAccountInfo("VENDOR", "vd.adv", "ACTIVE", false)
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = vendor,
                    initialTab = PortalAppTab.PARTNER_FINANCE
                )
            }
        }

        // Initial error shows retry button "Thử lại" -> click recovers Overview empty-ledger card
        waitUntilOrFail("finance_overview_retry_visible") {
            overviewAttempts >= 1 &&
                composeTestRule.onAllNodes(hasTestTag("partner_finance_retry_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("partner_finance_error_box").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thử lại", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("partner_finance_retry_button").performClick()

        waitUntilOrFail("finance_overview_empty_ledger_recovered") {
            overviewAttempts >= 2 &&
                composeTestRule.onAllNodes(hasTestTag("partner_finance_overview_empty")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("partner_finance_error_box").assertDoesNotExist()
        composeTestRule.onNodeWithText("Chưa có sổ công nợ", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("5.000.000.000 ₫", useUnmergedTree = true).assertIsDisplayed()

        // Monthly report with net advance (closing_advance_minor > 0) and filters.month: null
        composeTestRule.onNodeWithTag("partner_finance_tab_report").performClick()
        waitUntilOrFail("finance_monthly_net_advance_loaded") {
            composeTestRule.onAllNodesWithText("Cuối kỳ đối tác dư ứng", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Cuối kỳ đối tác dư ứng", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("5.000.000.000 ₫", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText("null", substring = true, ignoreCase = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun workerAttendance_monthCalendarToggleLoadsFullMonthShowsSummaryAndFiltersDay() {
        val todayIso = VlmbAttendanceDateUtils.todayIsoVietnam()
        val currentYm = VlmbAttendanceDateUtils.yearMonthFromIso(todayIso)
        val firstOfMonthIso = VlmbAttendanceDateUtils.monthStartIso(currentYm)
        val prevYm = VlmbAttendanceDateUtils.shiftYearMonth(currentYm, -1)
        val prevMonthIso = "$prevYm-15"
        val requestedHistoryPages = mutableListOf<String>()

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/worker/attendance/context") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "ok": true,
                          "worker_account_id": "wa-m1",
                          "server_now": "${todayIso}T02:00:00Z",
                          "today_vn": "$todayIso",
                          "eligible_episodes": [{
                            "entry_id": "ep-m1",
                            "employee_code": "HRP-901",
                            "project_id": "prj-1",
                            "project_display_name": "Luxshare ICT",
                            "location": { "address": "KCN Quang Châu", "latitude": 21.3, "longitude": 105.6, "radius_meters": 200 }
                          }],
                          "selection_required": false,
                          "open_shift": null,
                          "stale_open_shift": null,
                          "ineligible_episodes": [],
                          "h_max_hours": 16,
                          "photo_required": true,
                          "gps_policy": { "max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60 }
                        }
                        """.trimIndent()
                    )
                    path == "/api/worker/attendance/history?page=1" -> {
                        requestedHistoryPages.add(path)
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "has_more": true,
                              "items": [{
                                "event_id": "ev-cur-1",
                                "checkout_event_id": "ev-cur-1-out",
                                "project": "Luxshare ICT",
                                "recorded_at": "${todayIso}T01:00:00Z",
                                "checkout_at": "${todayIso}T10:00:00Z",
                                "checkin_photo_state": "NONE",
                                "checkout_photo_state": "NONE",
                                "status": "COMPLETED"
                              }]
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/worker/attendance/history?page=2" -> {
                        requestedHistoryPages.add(path)
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "ok": true,
                              "has_more": false,
                              "items": [
                                {
                                  "event_id": "ev-cur-2",
                                  "checkout_event_id": null,
                                  "project": "Samsung Bắc Ninh",
                                  "recorded_at": "${firstOfMonthIso}T01:30:00Z",
                                  "checkout_at": null,
                                  "checkin_photo_state": "NONE",
                                  "checkout_photo_state": "NONE",
                                  "status": "OPEN"
                                },
                                {
                                  "event_id": "ev-prev-1",
                                  "checkout_event_id": "ev-prev-1-out",
                                  "project": "Foxconn Bắc Giang",
                                  "recorded_at": "${prevMonthIso}T01:00:00Z",
                                  "checkout_at": "${prevMonthIso}T10:00:00Z",
                                  "checkin_photo_state": "NONE",
                                  "checkout_photo_state": "NONE",
                                  "status": "COMPLETED"
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val client = trackClient(
            PortalHttpClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                cookieJar = HostScopedCookieJar(cipher = testCipher())
            )
        )
        val worker = PortalActor(
            appUserId = "w-m1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_ATTENDANCE,
                    bypassRuntimePermissionsInTest = true
                )
            }
        }

        waitUntilOrFail("attendance_month_initial_week_strip") {
            composeTestRule.onAllNodes(hasTestTag("attendance_history_week_strip")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("attendance_shift_ev-cur-1")).fetchSemanticsNodes().isNotEmpty()
        }

        // Toggle full-month view -> auto-fetches page=2 and renders full-month summary + current-month shifts only
        composeTestRule.onNodeWithTag("attendance_history_month_toggle").performScrollTo().performClick()
        waitUntilOrFail("attendance_month_calendar_loaded") {
            composeTestRule.onAllNodes(hasTestTag("attendance_history_month_calendar")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("attendance_shift_ev-cur-2")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(requestedHistoryPages.contains("/api/worker/attendance/history?page=2"))
        composeTestRule.onNodeWithTag("attendance_history_month_summary").performScrollTo().assertIsDisplayed()
        val expectedWorkedDays = if (todayIso == firstOfMonthIso) "1 ngày" else "2 ngày"
        composeTestRule.onNodeWithText(expectedWorkedDays, useUnmergedTree = true).performScrollTo().assertIsDisplayed()
        assertEquals(2, composeTestRule.onAllNodesWithText("1 ca", useUnmergedTree = true).fetchSemanticsNodes().size)
        composeTestRule.onNodeWithTag("attendance_shift_ev-cur-1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_shift_ev-cur-2").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_shift_ev-prev-1").assertDoesNotExist()

        // Tap a day cell in month calendar to filter, then tap "Cả tháng" to restore
        if (todayIso != firstOfMonthIso) {
            composeTestRule.onNodeWithTag("attendance_history_month_day_$firstOfMonthIso").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("attendance_shift_ev-cur-2").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithTag("attendance_shift_ev-cur-1").assertDoesNotExist()

            composeTestRule.onNodeWithTag("attendance_history_month_all_chip").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("attendance_shift_ev-cur-1").performScrollTo().assertIsDisplayed()
        }

        // Switch to previous month -> shows previous month label and ev-prev-1 shift
        composeTestRule.onNodeWithTag("attendance_history_month_prev").performScrollTo().performClick()
        waitUntilOrFail("attendance_prev_month_displayed") {
            composeTestRule.onAllNodes(hasTestTag("attendance_shift_ev-prev-1")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText(VlmbAttendanceDateUtils.formatMonthYearFromYmVi(prevYm), useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_shift_ev-cur-1").assertDoesNotExist()

        // Toggle back to week strip
        composeTestRule.onNodeWithTag("attendance_history_month_toggle").performScrollTo().performClick()
        waitUntilOrFail("attendance_back_to_week_strip") {
            composeTestRule.onAllNodes(hasTestTag("attendance_history_week_strip")).fetchSemanticsNodes().isNotEmpty()
        }

        // Tapping "Tháng MM, YYYY" pill in week strip opens the inline month calendar without crashing
        composeTestRule.onNodeWithTag("attendance_history_week_strip_month_picker").performScrollTo().performClick()
        waitUntilOrFail("attendance_month_picker_opens_calendar") {
            composeTestRule.onAllNodes(hasTestTag("attendance_history_month_calendar")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("attendance_history_month_calendar").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun partnerProfile_hidesNullFieldsSyncsAfterSave_andMonthlyReportRendersLegacyRows() {
        var patchBody: JSONObject? = null
        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/partner/profile" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "profile": {
                                "display_name": "Đối tác Mẫu",
                                "address": null,
                                "phone": null,
                                "code": "CTV_FALLBACK",
                                "partner_kind": "COLLABORATOR",
                                "version": 4
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/partner/profile" && request.method == "PATCH" -> {
                        patchBody = JSONObject(request.body.readUtf8())
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "profile": {
                                    "display_name": "Đối tác Đã Lưu",
                                    "address": null,
                                    "phone": "0366060116",
                                    "code": "CTV_FALLBACK",
                                    "partner_kind": "COLLABORATOR",
                                    "version": 5
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/partner/finance/overview") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "overview": {
                                "vendor": {"display_name": "Đối tác Mẫu"},
                                "summary": {
                                  "payable_minor": "0",
                                  "sub_ledger_advance_minor": "0",
                                  "shared_advance_balance_minor": "0",
                                  "shared_advance_movement_count": 0,
                                  "sub_ledger_count": 0,
                                  "has_any_ledger": true
                                },
                                "sub_ledgers": [],
                                "available_projects": []
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/partner/finance/monthly") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "report": {
                                "filters": {"month": "2026-12"},
                                "totals": {
                                  "sub_ledger_count": 0,
                                  "obligations_in_month_minor": "3000000",
                                  "paid_in_month_minor": "1000000",
                                  "advanced_in_month_minor": "0",
                                  "closing_payable_minor": "2000000",
                                  "closing_advance_minor": "0"
                                },
                                "rows": [],
                                "legacy_rows": [
                                  {
                                    "balance_before_month_minor": "500000",
                                    "obligations_in_month_minor": "2500000",
                                    "paid_and_advanced_in_month_minor": "1000000",
                                    "closing_balance_minor": "2000000",
                                    "closing_direction": "PAYABLE",
                                    "in_month_entry_count": 3,
                                    "overdue_payable_minor": "400000",
                                    "overdue_entry_count": 1
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val client = trackClient(
            PortalHttpClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                cookieJar = HostScopedCookieJar(cipher = testCipher())
            )
        )
        val ctv = PortalActor(
            appUserId = "ctv-null-1",
            displayName = "Đối tác Mẫu",
            partnerAccount = PartnerAccountInfo("COLLABORATOR", "CTV_FALLBACK", "ACTIVE", false)
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = ctv,
                    initialTab = PortalAppTab.PARTNER_PROFILE
                )
            }
        }

        waitUntilOrFail("partner_profile_loaded") {
            composeTestRule.onAllNodes(hasTestTag("partner_profile_display_name")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("null").assertDoesNotExist()
        composeTestRule.onNodeWithTag("partner_profile_display_name").performTextReplacement("Đối tác Đã Lưu")
        composeTestRule.onNodeWithTag("partner_profile_phone").performTextReplacement("0366060116")
        composeTestRule.onNodeWithTag("partner_profile_save_button").performScrollTo().performClick()

        waitUntilOrFail("partner_profile_saved") {
            composeTestRule.onAllNodes(hasTestTag("partner_profile_save_success")).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("", patchBody?.optString("address"))
        composeTestRule.onNodeWithText("null").assertDoesNotExist()

        // Navigate to Sổ công nợ -> Tab Theo tháng -> renders legacy_rows even when project rows empty
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_partner_finance").performClick()
        waitUntilOrFail("partner_finance_loaded") {
            composeTestRule.onAllNodes(hasTestTag("partner_finance_tab_report")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("partner_finance_tab_report").performClick()
        waitUntilOrFail("partner_finance_legacy_row_visible") {
            composeTestRule.onAllNodes(hasTestTag("partner_finance_monthly_legacy_row_0")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("partner_finance_monthly_legacy_header").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Sổ chưa phân bổ dự án", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun workerSalaryAdvances_populatedList_monthSwitch_lightboxZoomRotateReset_and401Redirect() {
        val bmp = android.graphics.Bitmap.createBitmap(24, 24, android.graphics.Bitmap.Config.ARGB_8888)
        bmp.eraseColor(android.graphics.Color.rgb(234, 88, 12))
        val photoOut = java.io.ByteArrayOutputStream()
        bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, photoOut)
        val samplePngBytes = photoOut.toByteArray()
        bmp.recycle()

        var return401OnSalaryAdvances = false
        val requestedPaths = java.util.Collections.synchronizedList(mutableListOf<String>())
        val server = MockWebServer().apply {
            dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    val path = request.path.orEmpty()
                    requestedPaths.add(path)
                    return when {
                        path == "/api/worker/salary-advances/req-12-1/evidence/2/preview" -> MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "image/png")
                            .setBody(okio.Buffer().write(samplePngBytes))
                        path.startsWith("/api/worker/salary-advances") -> {
                            if (return401OnSalaryAdvances) {
                                MockResponse().setResponseCode(401).setBody("""{"code":"UNAUTHENTICATED"}""")
                            } else if (path.contains("month=2026-11")) {
                                MockResponse().setResponseCode(200).setBody(
                                    """
                                    {
                                      "ok": true,
                                      "worker_account_id": "wa-1",
                                      "page": 1,
                                      "page_size": 25,
                                      "total": 1,
                                      "month": "2026-11",
                                      "available_months": ["2026-12", "2026-11"],
                                      "summary": {
                                        "total_count": 1,
                                        "approved_count": 1,
                                        "approved_amount_vnd": "900000",
                                        "disbursed_count": 1,
                                        "disbursed_amount_vnd": "900000",
                                        "pending_count": 0,
                                        "this_month_amount_vnd": "900000"
                                      },
                                      "items": [
                                        {
                                          "request_id": "req-11-1",
                                          "voucher_code": "UL-NOV0001",
                                          "employee_code": "NV001",
                                          "project_id": "PROJ_B",
                                          "project_name": "Dự án B",
                                          "requested_amount_vnd": "900000",
                                          "payment_method": "BANK_TRANSFER",
                                          "request_state": "APPROVED",
                                          "is_disbursed": true,
                                          "disbursed_at": "2026-11-15T09:00:00Z",
                                          "created_at": "2026-11-15T08:00:00Z",
                                          "effective_date": "2026-11-15",
                                          "evidence_photos": []
                                        }
                                      ]
                                    }
                                    """.trimIndent()
                                )
                            } else {
                                MockResponse().setResponseCode(200).setBody(
                                    """
                                    {
                                      "ok": true,
                                      "worker_account_id": "wa-1",
                                      "page": 1,
                                      "page_size": 25,
                                      "total": 1,
                                      "month": null,
                                      "available_months": ["2026-12", "2026-11"],
                                      "summary": {
                                        "total_count": 1,
                                        "approved_count": 1,
                                        "approved_amount_vnd": "1500000",
                                        "disbursed_count": 1,
                                        "disbursed_amount_vnd": "1500000",
                                        "pending_count": 0,
                                        "this_month_amount_vnd": "1500000"
                                      },
                                      "items": [
                                        {
                                          "request_id": "req-12-1",
                                          "voucher_code": "UL-DEC0001",
                                          "employee_code": "NV001",
                                          "project_id": "PROJ_A",
                                          "project_name": "Dự án A",
                                          "requested_amount_vnd": "1500000",
                                          "payment_method": "CASH",
                                          "request_state": "APPROVED",
                                          "is_disbursed": true,
                                          "disbursed_at": "2026-12-20T09:30:00Z",
                                          "created_at": "2026-12-20T07:15:00Z",
                                          "effective_date": "2026-12-20",
                                          "evidence_photos": [
                                            {
                                              "version": 2,
                                              "evidence_kind": "CASH_HANDOVER_PHOTO",
                                              "mime_type": "image/png",
                                              "size_bytes": ${samplePngBytes.size},
                                              "uploaded_at": "2026-12-20T09:20:00Z",
                                              "preview_url": "/api/worker/salary-advances/req-12-1/evidence/2/preview"
                                            }
                                          ]
                                        }
                                      ]
                                    }
                                    """.trimIndent()
                                )
                            }
                        }
                        else -> MockResponse().setResponseCode(404)
                    }
                }
            }
            start(InetAddress.getByName("127.0.0.1"), 0)
            serversToClose.add(this)
        }

        val client = trackClient(
            PortalHttpClient(
                baseUrl = server.url("/").toString().trimEnd('/'),
                cookieJar = HostScopedCookieJar(cipher = testCipher())
            )
        )
        val worker = PortalActor(
            appUserId = "w-sa-1",
            displayName = "Nguyễn Văn An",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = worker,
                    initialTab = PortalAppTab.WORKER_PAYROLL,
                    deepLinkPath = "/worker/salary-advances"
                )
            }
        }

        // Wait for populated list and evidence photo (defaults to current/latest month 2026-12)
        waitUntilOrFail("salary_advance_card_req-12-1") {
            composeTestRule.onAllNodes(hasTestTag("salary_advance_card_req-12-1")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(
            "Initial load should request month filter (2026-12)",
            requestedPaths.any { it.contains("month=2026-12") }
        )
        // Month chips appear FIRST, "Tất cả" LAST
        val decLeft = composeTestRule.onNodeWithTag("salary_advances_month_chip_2026-12").fetchSemanticsNode().boundsInRoot.left
        val novLeft = composeTestRule.onNodeWithTag("salary_advances_month_chip_2026-11").fetchSemanticsNode().boundsInRoot.left
        val allLeft = composeTestRule.onNodeWithTag("salary_advances_month_chip_ALL").fetchSemanticsNode().boundsInRoot.left
        assertTrue("Expected chip order Tháng 12 -> Tháng 11 -> Tất cả", decLeft < novLeft && novLeft < allLeft)

        // Non-overlapping summary cards: Đã nhận tiền, Đang chờ nhận, Tổng phiếu
        composeTestRule.onNodeWithTag("salary_advances_kpi_disbursed").assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advances_kpi_waiting").assertIsDisplayed()
        composeTestRule.onNodeWithTag("salary_advances_kpi_total").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Đã nhận tiền", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("Đang chờ nhận", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tổng phiếu", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("UL-DEC0001", useUnmergedTree = true).assertIsDisplayed()
        // Only 2 occurrences of 1.500.000 ₫ total (1 hero summary card + 1 slip card), never 3 summary cards!
        assertEquals(
            2,
            composeTestRule.onAllNodesWithText("1.500.000 ₫", useUnmergedTree = true).fetchSemanticsNodes().size
        )
        // Plain Vietnamese date label: "Ngày ứng", never "Ngày hiệu lực"
        composeTestRule.onNodeWithText("Ngày ứng: 20/12/2026", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Ngày hiệu lực", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Đã chi lúc:", substring = true, useUnmergedTree = true).assertIsDisplayed()

        // Tap evidence photo -> opens zoom/rotate lightbox
        composeTestRule.onNodeWithTag("salary_advance_photo_req-12-1_v2").performScrollTo().performClick()
        waitUntilOrFail("vlmb_lightbox_zoom_label") {
            composeTestRule.onAllNodes(hasTestTag("vlmb_lightbox_zoom_label")).fetchSemanticsNodes().isNotEmpty()
        }
        // Bottom control bar fits comfortably inside even a 360dp-wide phone viewport
        val controlsBounds = composeTestRule.onNodeWithTag("vlmb_lightbox_bottom_controls").fetchSemanticsNode().boundsInRoot
        val dialogBounds = composeTestRule.onNodeWithTag("salary_advance_photo_viewer_dialog").fetchSemanticsNode().boundsInRoot
        val density = composeTestRule.density.density
        assertTrue(
            "Expected lightbox controls inside dialog bounds ($controlsBounds vs $dialogBounds)",
            controlsBounds.left >= dialogBounds.left &&
                controlsBounds.right <= dialogBounds.right &&
                controlsBounds.bottom <= dialogBounds.bottom
        )
        assertTrue(
            "Expected lightbox controls width <= 336dp for 360dp phones (got ${controlsBounds.width / density}dp)",
            controlsBounds.width / density <= 336f
        )
        composeTestRule.onNodeWithTag("vlmb_lightbox_zoom_label", useUnmergedTree = true).assertTextEquals("100%")
        composeTestRule.onNodeWithTag("vlmb_lightbox_zoom_in_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlmb_lightbox_zoom_label", useUnmergedTree = true).assertTextEquals("150%")
        composeTestRule.onNodeWithTag("vlmb_lightbox_rotate_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlmb_lightbox_reset_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlmb_lightbox_zoom_label", useUnmergedTree = true).assertTextEquals("100%")
        composeTestRule.onNodeWithTag("vlmb_lightbox_close_button").performClick()
        composeTestRule.waitForIdle()

        // Month switch chip filters list and updates summary KPI
        composeTestRule.onNodeWithTag("salary_advances_month_chip_2026-11").performClick()
        waitUntilOrFail("salary_advance_card_req-11-1") {
            composeTestRule.onAllNodes(hasTestTag("salary_advance_card_req-11-1")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("UL-NOV0001", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("900.000 ₫", useUnmergedTree = true).onFirst().assertIsDisplayed()
        assertTrue(requestedPaths.any { it.contains("month=2026-11") })

        // HTTP 401 on refresh redirects cleanly to Login
        return401OnSalaryAdvances = true
        composeTestRule.onNodeWithTag("salary_advances_refresh_button").performClick()
        waitUntilOrFail("login_submit_button") {
            composeTestRule.onAllNodes(hasTestTag("login_submit_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("login_submit_button").assertIsDisplayed()
    }

    @Test
    fun workerAttendance_proactivelyRequestsPermissionsOnce_andShowsRecoveryAndResumeRefresh() {
        val launchedPermissionBatches = CopyOnWriteArrayList<List<String>>()
        val gpsEnabledState = java.util.concurrent.atomic.AtomicBoolean(false)
        var gpsCaptureCalls = 0

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/worker/attendance/context" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "worker_account_id": "wa-perm-1",
                              "server_now": "2026-12-27T02:00:00Z",
                              "today_vn": "2026-12-27",
                              "selection_required": false,
                              "h_max_hours": 16,
                              "photo_required": true,
                              "gps_policy": {"max_radius_meters": 200, "max_accuracy_meters": 50, "max_gps_age_seconds": 60},
                              "eligible_episodes": [{
                                "entry_id": "99999999-9999-4999-8999-999999999999",
                                "employee_code": "HRP-001",
                                "first_work_date": "2026-12-01",
                                "project_id": "PRJ_LUX",
                                "project_display_name": "Luxshare ICT",
                                "project_version": 1,
                                "location": {"address": "KCN Quang Châu", "latitude": 21.3, "longitude": 105.6, "radius_meters": 200, "confirmed_at": "2026-12-01T00:00:00Z"}
                              }],
                              "ineligible_episodes": [],
                              "open_shift": null,
                              "stale_open_shift": null
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/worker/attendance/history") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"has_more":false,"items":[]}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val workerService = vn.com.vieclammienbac.app.data.WorkerPortalService(client)
        val fakeGps = object : AttendanceLocationProvider {
            override fun isLocationEnabled(context: Context): Boolean = gpsEnabledState.get()
            override suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix> {
                gpsCaptureCalls++
                return Result.success(CapturedGpsFix(21.3001, 105.6001, 10.0, "2026-12-27T02:00:30.000Z"))
            }
        }
        val testRegistry = object : androidx.activity.result.ActivityResultRegistry() {
            override fun <I, O> onLaunch(
                requestCode: Int,
                contract: androidx.activity.result.contract.ActivityResultContract<I, O>,
                input: I,
                options: androidx.core.app.ActivityOptionsCompat?
            ) {
                @Suppress("UNCHECKED_CAST")
                val perms = (input as? Array<String>)?.toList().orEmpty()
                launchedPermissionBatches.add(perms)
                dispatchResult(
                    requestCode,
                    perms.associateWith { false }
                )
            }
        }
        val registryOwner = object : androidx.activity.result.ActivityResultRegistryOwner {
            override val activityResultRegistry: androidx.activity.result.ActivityResultRegistry = testRegistry
        }
        val lifecycleOwner = object : androidx.lifecycle.LifecycleOwner {
            val registry = androidx.lifecycle.LifecycleRegistry(this).apply {
                currentState = androidx.lifecycle.Lifecycle.State.RESUMED
            }
            override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
        }

        // Start WITHOUT runtime permission bypass -> proactively requests Location + Camera once on enter
        composeTestRule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.activity.compose.LocalActivityResultRegistryOwner provides registryOwner,
                androidx.lifecycle.compose.LocalLifecycleOwner provides lifecycleOwner
            ) {
                VlmbTheme {
                    vn.com.vieclammienbac.app.ui.screens.WorkerAttendanceScreen(
                        workerService = workerService,
                        locationProvider = fakeGps,
                        bypassRuntimePermissionsInTest = false
                    )
                }
            }
        }

        waitUntilOrFail("proactive_permission_prompt_and_recovery_card") {
            launchedPermissionBatches.isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("attendance_permission_recovery_card")).fetchSemanticsNodes().isNotEmpty()
        }
        // Prompt fired exactly ONCE (no loop after decline) with FINE, COARSE & CAMERA
        assertEquals(1, launchedPermissionBatches.size)
        assertTrue(launchedPermissionBatches[0].contains(android.Manifest.permission.ACCESS_FINE_LOCATION))
        assertTrue(launchedPermissionBatches[0].contains(android.Manifest.permission.ACCESS_COARSE_LOCATION))
        assertTrue(launchedPermissionBatches[0].contains(android.Manifest.permission.CAMERA))

        // Recovery card displays "Bật GPS" because device GPS is off
        composeTestRule.onNodeWithTag("attendance_permission_recovery_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_open_location_settings_button").assertIsDisplayed()

        // Simulate user going to Settings -> granting permissions + turning GPS on -> returning (ON_PAUSE -> ON_RESUME)
        composeTestRule.runOnUiThread {
            lifecycleOwner.registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_PAUSE)
            org.robolectric.Shadows.shadowOf(org.robolectric.RuntimeEnvironment.getApplication())
                .grantPermissions(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION,
                    android.Manifest.permission.CAMERA
                )
            gpsEnabledState.set(true)
            lifecycleOwner.registry.handleLifecycleEvent(androidx.lifecycle.Lifecycle.Event.ON_RESUME)
        }

        waitUntilOrFail("gps_ready_after_resume") {
            gpsCaptureCalls >= 1 &&
                composeTestRule.onAllNodes(hasTestTag("attendance_gps_ready_badge")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("attendance_permission_recovery_card").assertDoesNotExist()
        composeTestRule.onNodeWithText("✓ Đã lấy được vị trí hiện tại", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun workerLoginScreen_acceptsWorkerCodeAndCustomUid_andRejectsSpacesOrDiacritics() {
        val capturedEmails = java.util.Collections.synchronizedList(mutableListOf<String>())
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.path == "/api/auth/login") {
                    val body = org.json.JSONObject(request.body.readUtf8())
                    capturedEmails.add(body.optString("email"))
                    return MockResponse()
                        .setResponseCode(200)
                        .addHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "ok": true,
                              "actor": {
                                "app_user_id": "33333333-3333-4333-8333-333333333333",
                                "display_name": "Nguyễn Văn An",
                                "worker_account": {
                                  "cccd_masked": "********0123",
                                  "cccd_last4": "0123",
                                  "account_state": "ACTIVE",
                                  "must_change_password": false,
                                  "verified_episode_count": 1
                                }
                              }
                            }
                            """.trimIndent()
                        )
                }
                return MockResponse().setResponseCode(404)
            }
        }
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        serversToClose.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val authService = vn.com.vieclammienbac.app.data.PortalAuthService(client)
        val loggedInActors = mutableListOf<vn.com.vieclammienbac.app.data.PortalActor>()

        composeTestRule.setContent {
            VlmbTheme {
                vn.com.vieclammienbac.app.ui.screens.PortalLoginScreen(
                    authService = authService,
                    onLoginSuccess = { loggedInActors.add(it) },
                    onBrowseJobs = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        // Updated Worker label is displayed
        composeTestRule.onNodeWithText("CCCD, SĐT, mã NLĐ hoặc username", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_open_register_button").assertIsDisplayed()

        // 1. Rejects spaces and Vietnamese diacritics cleanly
        composeTestRule.onNodeWithTag("login_identifier_input").performTextReplacement("nguyễn văn an")
        composeTestRule.onNodeWithTag("login_password_input").performTextReplacement("hrp12345")
        composeTestRule.onNodeWithTag("login_submit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(
            vn.com.vieclammienbac.app.data.PortalAuthContract.WORKER_IDENTIFIER_ERROR_MESSAGE,
            useUnmergedTree = true
        ).assertIsDisplayed()
        assertTrue(capturedEmails.isEmpty())

        // 2. Accepts Mã NLĐ with uppercase letters & dashes -> submits lowercase
        composeTestRule.onNodeWithTag("login_identifier_input").performTextReplacement("HRP-2026-005362")
        composeTestRule.onNodeWithTag("login_submit_button").performClick()
        waitUntilOrFail("worker_code_login_success") { loggedInActors.size == 1 }
        assertEquals("hrp-2026-005362", capturedEmails[0])

        // 3. Accepts custom UID username with dot
        composeTestRule.onNodeWithTag("login_identifier_input").performTextReplacement("an.nguyen")
        composeTestRule.onNodeWithTag("login_submit_button").performClick()
        waitUntilOrFail("worker_uid_login_success") { loggedInActors.size == 2 }
        assertEquals("an.nguyen", capturedEmails[1])

        // 4. Accepts 10-digit VN phone
        composeTestRule.onNodeWithTag("login_identifier_input").performTextReplacement("0912345678")
        composeTestRule.onNodeWithTag("login_submit_button").performClick()
        waitUntilOrFail("worker_phone_login_success") { loggedInActors.size == 3 }
        assertEquals("0912345678", capturedEmails[2])
    }

    @Test
    fun workerSelfRegistration_flowReRegistersPushAndLandsOnReferralsWithGtCode() {
        val pushSyncCount = java.util.concurrent.atomic.AtomicInteger(0)
        val registerPayloads = CopyOnWriteArrayList<String>()

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/public/worker-register" && request.method == "POST" -> {
                        registerPayloads.add(request.body.readUtf8())
                        MockResponse()
                            .setResponseCode(201)
                            .addHeader("Set-Cookie", "sb=self_reg_cookie; Path=/; HttpOnly")
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "worker_account_id": "wa-self-1",
                                  "worker_code": "NLD-2027-000888",
                                  "login_username": "minh.selfreg",
                                  "registration_phone": "0912345678",
                                  "referral_code": "GT-NEWREG01",
                                  "account_origin": "SELF_REGISTERED",
                                  "cccd_masked": null,
                                  "cccd_last4": null,
                                  "actor": {
                                    "app_user_id": "u-self-1",
                                    "display_name": "Nguyễn Minh Tự Đăng Ký",
                                    "worker_account": {
                                      "cccd_masked": null,
                                      "cccd_last4": null,
                                      "account_state": "ACTIVE",
                                      "must_change_password": false,
                                      "verified_episode_count": 0
                                    }
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    path == "/api/public/jobs/push-devices" && request.method == "PUT" -> {
                        pushSyncCount.incrementAndGet()
                        MockResponse()
                            .setResponseCode(200)
                            .setBody(
                                """
                                {
                                  "ok": true,
                                  "device_registration_id": "dev-reg-1",
                                  "platform": "ANDROID",
                                  "device_id": "device-test-12345",
                                  "is_logged_in": true,
                                  "opt_in_promo": true,
                                  "opt_in_personal": true,
                                  "active": true
                                }
                                """.trimIndent()
                            )
                    }
                    path.startsWith("/api/worker/referrals") -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "worker_account_id": "wa-self-1",
                              "referral_code": "GT-NEWREG01",
                              "share_base_url": "https://hrpartner.vn",
                              "counts": {"total": 0, "submitted": 0, "contacting": 0, "hired": 0, "not_eligible": 0},
                              "total": 0,
                              "limit": 30,
                              "offset": 0,
                              "items": [],
                              "active_jobs": []
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/profile" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "ok": true,
                              "profile": {
                                "worker_account_id": "wa-self-1",
                                "app_user_id": "u-self-1",
                                "display_name": "Nguyễn Minh Tự Đăng Ký",
                                "cccd_masked": null,
                                "cccd_last4": null,
                                "login_username": "minh.selfreg",
                                "registration_phone": "0912345678",
                                "account_origin": "SELF_REGISTERED",
                                "referral_code": "GT-NEWREG01",
                                "account_state": "ACTIVE",
                                "must_change_password": false,
                                "verified_episode_count": 0,
                                "version": 1
                              }
                            }
                            """.trimIndent()
                        )
                    path.startsWith("/api/worker/notifications") -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"items":[],"unread_count":0,"total":0,"limit":1,"offset":0}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialTab = PortalAppTab.LOGIN,
                    pushTokenOverrideForTest = "fcm_token_valid_length_1234567890_abcdef"
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("login_open_register_button").performClick()
        waitUntilOrFail("worker_register_screen") {
            composeTestRule.onAllNodes(hasTestTag("worker_register_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        // Fill required fields, leave optional CCCD blank
        composeTestRule.onNodeWithTag("register_display_name_input").performTextReplacement("Nguyễn Minh Tự Đăng Ký")
        composeTestRule.onNodeWithTag("register_phone_input").performTextReplacement("0912345678")
        composeTestRule.onNodeWithTag("register_username_input").performTextReplacement("minh.selfreg")
        composeTestRule.onNodeWithTag("register_password_input").performTextReplacement("Password123")
        composeTestRule.onNodeWithTag("register_confirm_password_input").performTextReplacement("Password123")
        composeTestRule.onNodeWithTag("worker_register_privacy_notice").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Bằng việc bấm Đăng ký, bạn đồng ý với Chính sách bảo mật.",
            useUnmergedTree = true
        ).assertIsDisplayed()

        composeTestRule.onNodeWithTag("register_submit_button").performScrollTo().performClick()

        // Navigates straight to Giới thiệu bạn bè showing GT-NEWREG01 and re-registers push device
        waitUntilOrFail("referrals_after_register") {
            composeTestRule.onAllNodes(hasTestTag("worker_referrals_screen")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("GT-NEWREG01", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() &&
                pushSyncCount.get() >= 1
        }
        assertEquals(1, registerPayloads.size)
        val payload = JSONObject(registerPayloads[0])
        assertFalse("cccd must be omitted when left blank", payload.has("cccd"))
        assertEquals("0912345678", payload.getString("phone"))
        assertEquals("minh.selfreg", payload.getString("username"))

        // Profile screen renders "Chưa cập nhật" cleanly for nullable CCCD
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_profile").performClick()
        waitUntilOrFail("worker_profile_nullable_cccd") {
            composeTestRule.onAllNodes(hasTestTag("worker_profile_screen")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodesWithText("Chưa cập nhật", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("null", useUnmergedTree = true).assertDoesNotExist()
    }
}

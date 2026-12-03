package vn.com.vieclammienbac.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
        timeoutMillis: Long = 15_000,
        debugInfo: () -> String = { "" },
        condition: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeTestRule.mainClock.advanceTimeByFrame()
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

        // Worker lands on Chấm công (middle tab) right after login
        waitUntilOrFail("vlmb_attendance_screen") {
            composeTestRule.onAllNodes(hasTestTag("vlmb_attendance_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        val jobsLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_jobs").fetchSemanticsNode().boundsInRoot.left
        val payrollLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_payroll").fetchSemanticsNode().boundsInRoot.left
        val attendanceLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_attendance").fetchSemanticsNode().boundsInRoot.left
        val historyLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_history").fetchSemanticsNode().boundsInRoot.left
        val profileLeft = composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_profile").fetchSemanticsNode().boundsInRoot.left
        assertTrue(
            "Expected worker nav order Việc làm -> Bảng lương -> Chấm công -> Lịch sử -> Hồ sơ",
            jobsLeft < payrollLeft && payrollLeft < attendanceLeft && attendanceLeft < historyLeft && historyLeft < profileLeft
        )

        // Profile tab -> displays worker identity + voluntary password notice
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_profile").performClick()
        waitUntilOrFail("worker_profile_screen") {
            composeTestRule.onAllNodes(hasTestTag("worker_profile_screen")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onAllNodesWithText("Nguyễn Văn An", useUnmergedTree = true).onFirst().assertIsDisplayed()
        composeTestRule.onNodeWithText("001199000123", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đang hoạt động", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("ACTIVE", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_voluntary_password_notice").assertIsDisplayed()

        // Payroll tab -> Chờ triển khai
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_payroll").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlmb_payroll_screen").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Chờ triển khai", useUnmergedTree = true).onFirst().assertIsDisplayed()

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
        composeTestRule.onNodeWithTag("attendance_history_week_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_history_week_strip_all_chip").assertIsDisplayed()
        composeTestRule.onNodeWithText("03/12/2026", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("08:30", useUnmergedTree = true).assertIsDisplayed()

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
        composeTestRule.onNodeWithText("02/12/2026", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("07:05", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("17:15", useUnmergedTree = true).assertIsDisplayed()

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
    fun ctvDeepLinkToVendorFinanceIsBlockedWithoutCallingFinanceApi_andSessionExpiry401RedirectsToLogin() {
        val requestedPaths = CopyOnWriteArrayList<String>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                requestedPaths.add(path)
                return when {
                    path == "/api/partner/profile" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody("""{"ok":true,"profile":{"display_name":"CTV Minh Anh","address":"Hà Nội","phone":"0912000111","partner_code":"ctv_01","partner_kind":"COLLABORATOR","version":1}}""")
                    path == "/api/partner/profile" && request.method == "PATCH" -> MockResponse()
                        .setResponseCode(401)
                        .setBody("""{"ok":false,"code":"UNAUTHENTICATED"}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        serversToClose.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val ctv = PortalActor(
            appUserId = "ctv-1",
            displayName = "CTV Minh Anh",
            partnerAccount = PartnerAccountInfo("COLLABORATOR", "ctv_01", "ACTIVE", false)
        )

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    initialActor = ctv,
                    deepLinkPath = "/partner/finance"
                )
            }
        }

        waitUntilOrFail("ctv_denied_and_profile_screen") {
            composeTestRule.onAllNodes(hasTestTag("portal_access_denied_banner")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("partner_profile_screen")).fetchSemanticsNodes().isNotEmpty()
        }

        // CTV was denied /partner/finance and ZERO finance requests were issued
        assertTrue(requestedPaths.none { it.startsWith("/api/partner/finance") })
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_partner_finance").assertDoesNotExist()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_attendance").assertDoesNotExist()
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
}

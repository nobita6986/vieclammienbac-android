package vn.com.vieclammienbac.app

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.printToString
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import vn.com.vieclammienbac.app.data.ComplaintPhotoUpload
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
import java.util.concurrent.atomic.AtomicBoolean

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w480dp-h1400dp")
class WorkerComplaintsAndReferralsUiRobolectricTest {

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

    private fun testCipher(): CookieCipher = object : CookieCipher {
        override fun encrypt(plainBytes: ByteArray): ByteArray = plainBytes.reversedArray()
        override fun decrypt(cipherBytes: ByteArray): ByteArray = cipherBytes.reversedArray()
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

    private fun sampleWorkerActor(): PortalActor = PortalActor(
        appUserId = "w-100",
        displayName = "Nguyễn Văn An",
        workerAccount = WorkerAccountInfo(
            cccdMasked = "********0123",
            cccdLast4 = "0123",
            accountState = "ACTIVE",
            mustChangePassword = false,
            verifiedEpisodeCount = 1,
            cccdPlain = "001199000123"
        )
    )

    private fun sampleJobItemJson(slug: String): String = """
        {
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
        }
    """.trimIndent()

    @Test
    fun workerComplaintsUi_pmConfidentialLockMaxPhotosCreateReplyAndClosedView() {
        val createdBodies = CopyOnWriteArrayList<String>()
        val photoFetched = AtomicBoolean(false)
        val tinyJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/worker/profile" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "profile": {
                            "worker_account_id": "wa-100",
                            "app_user_id": "w-100",
                            "display_name": "Nguyễn Văn An",
                            "cccd_masked": "********0123",
                            "cccd_last4": "0123",
                            "account_state": "ACTIVE",
                            "activated_at": "2026-12-01T08:00:00Z",
                            "must_change_password": false,
                            "password_changed_at": null,
                            "verified_episode_count": 1,
                            "version": 1
                          }
                        }
                        """.trimIndent()
                    )
                    path.startsWith("/api/worker/complaints?") && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "worker_account_id": "wa-100",
                              "total": 1,
                              "limit": 20,
                              "offset": 0,
                              "counts": {"total": 1, "open": 0, "in_progress": 0, "resolved": 1, "rejected": 0},
                              "items": [
                                {
                                  "complaint_id": "cmp-closed",
                                  "complaint_code": "KN-202612-0001",
                                  "category": "ATTENDANCE",
                                  "is_confidential_to_pm": false,
                                  "routing_tier": "PROJECT_AND_HR",
                                  "title": "Thiếu công ca ngày",
                                  "status": "RESOLVED",
                                  "entry_id": "ep-1",
                                  "project_id": "chflex",
                                  "project_name": "CH FLEX",
                                  "photo_count": 0,
                                  "message_count": 1,
                                  "resolution_summary": "Đã bổ sung công vào kỳ lương tháng 12.",
                                  "version": 2,
                                  "created_at": "2026-12-10T05:00:00.000Z",
                                  "updated_at": "2026-12-11T05:00:00.000Z",
                                  "resolved_at": "2026-12-11T05:00:00.000Z"
                                }
                              ],
                              "episodes": [
                                {
                                  "entry_id": "ep-1",
                                  "employee_code": "HRP-001",
                                  "project_id": "chflex",
                                  "project_name": "CH FLEX",
                                  "first_work_date": "2026-12-01",
                                  "employment_status": "WORKING"
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/complaints" && request.method == "POST" -> {
                        createdBodies.add(request.body.readUtf8())
                        MockResponse().setResponseCode(201).setBody(
                            """
                            {
                              "idempotent_replay": false,
                              "complaint": {
                                "complaint_id": "cmp-new",
                                "complaint_code": "KN-202612-0002",
                                "category": "PROJECT_MANAGER",
                                "is_confidential_to_pm": true,
                                "routing_tier": "HR_BOD_ONLY",
                                "title": "Nguyễn Văn An - Khiếu nại Quản lý dự án",
                                "description": "Nội dung phản ánh QLDA cần chuyển thẳng HR xử lý.",
                                "status": "OPEN",
                                "entry_id": "ep-1",
                                "project_id": "chflex",
                                "project_name": "CH FLEX",
                                "resolution_summary": null,
                                "version": 1,
                                "created_at": "2026-12-16T05:30:00.000Z",
                                "updated_at": "2026-12-16T05:30:00.000Z",
                                "resolved_at": null,
                                "photos": [
                                  {
                                    "photo_id": "p-1",
                                    "sort_order": 1,
                                    "mime_type": "image/jpeg",
                                    "size_bytes": 4,
                                    "url": "/api/worker/complaints/cmp-new/photos/p-1",
                                    "created_at": "2026-12-16T05:30:00.000Z"
                                  }
                                ],
                                "messages": []
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/worker/complaints/cmp-new" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "complaint": {
                                "complaint_id": "cmp-new",
                                "complaint_code": "KN-202612-0002",
                                "category": "PROJECT_MANAGER",
                                "is_confidential_to_pm": true,
                                "routing_tier": "HR_BOD_ONLY",
                                "title": "Nguyễn Văn An - Khiếu nại Quản lý dự án",
                                "description": "Nội dung phản ánh QLDA cần chuyển thẳng HR xử lý.",
                                "status": "OPEN",
                                "entry_id": "ep-1",
                                "project_id": "chflex",
                                "project_name": "CH FLEX",
                                "resolution_summary": null,
                                "version": 1,
                                "created_at": "2026-12-16T05:30:00.000Z",
                                "updated_at": "2026-12-16T05:30:00.000Z",
                                "resolved_at": null,
                                "photos": [
                                  {
                                    "photo_id": "p-1",
                                    "sort_order": 1,
                                    "mime_type": "image/jpeg",
                                    "size_bytes": 4,
                                    "url": "/api/worker/complaints/cmp-new/photos/p-1",
                                    "created_at": "2026-12-16T05:30:00.000Z"
                                  }
                                ],
                                "messages": []
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/complaints/cmp-new/photos/p-1" -> {
                        photoFetched.set(true)
                        MockResponse()
                            .setResponseCode(200)
                            .setHeader("Content-Type", "image/jpeg")
                            .setBody(Buffer().write(tinyJpeg))
                    }
                    path == "/api/worker/complaints/cmp-new/messages" && request.method == "POST" -> MockResponse()
                        .setResponseCode(201)
                        .setBody(
                            """
                            {
                              "idempotent_replay": false,
                              "message": {
                                "message_id": "msg-1",
                                "sender_kind": "WORKER",
                                "sender_display_label": "Bạn",
                                "visibility": "PUBLIC",
                                "body": "Em bổ sung thêm thời gian ca đêm ạ.",
                                "created_at": "2026-12-16T05:35:00.000Z"
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/complaints/cmp-closed" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "complaint": {
                                "complaint_id": "cmp-closed",
                                "complaint_code": "KN-202612-0001",
                                "category": "ATTENDANCE",
                                "is_confidential_to_pm": false,
                                "routing_tier": "PROJECT_AND_HR",
                                "title": "Thiếu công ca ngày",
                                "description": "Thiếu công ngày 10/12.",
                                "status": "RESOLVED",
                                "entry_id": "ep-1",
                                "project_id": "chflex",
                                "project_name": "CH FLEX",
                                "resolution_summary": "Đã bổ sung công vào kỳ lương tháng 12.",
                                "version": 2,
                                "created_at": "2026-12-10T05:00:00.000Z",
                                "updated_at": "2026-12-11T05:00:00.000Z",
                                "resolved_at": "2026-12-11T05:00:00.000Z",
                                "photos": [],
                                "messages": []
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
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    initialActor = sampleWorkerActor(),
                    initialTab = PortalAppTab.WORKER_PROFILE,
                    directComplaintPhotoForTest = ComplaintPhotoUpload("ev.jpg", "image/jpeg", tinyJpeg)
                )
            }
        }
        waitUntilOrFail("worker_profile_complaints_button") {
            composeTestRule.onAllNodes(hasTestTag("worker_profile_complaints_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Kiến nghị - Khiếu nại", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("Khiếu nại của tôi", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("worker_profile_complaints_button").performClick()

        waitUntilOrFail("complaint_card_cmp-closed") {
            composeTestRule.onAllNodes(hasTestTag("complaint_card_cmp-closed")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Kiến nghị - Khiếu nại", useUnmergedTree = true).assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithText("Khiếu nại của tôi", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("worker_complaints_create_button").assertDoesNotExist()
        assertTrue(
            composeTestRule.onAllNodesWithText("Gửi khiếu nại", useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        )
        composeTestRule.onNodeWithTag("worker_complaint_quick_category_ATTENDANCE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_complaint_quick_category_PAYROLL_ADVANCE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_complaint_quick_category_WORKPLACE_ENVIRONMENT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_complaint_quick_category_PROJECT_MANAGER").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_complaint_quick_category_OTHER").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mới gửi (0)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã xong (1)", useUnmergedTree = true).assertIsDisplayed()

        // Open closed complaint -> reply disabled & closed notice + resolution shown
        composeTestRule.onNodeWithTag("complaint_card_cmp-closed").performClick()
        waitUntilOrFail("complaint_closed_notice") {
            composeTestRule.onAllNodes(hasTestTag("complaint_closed_notice")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("complaint_detail_resolution_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_reply_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_detail_close_button").performClick()
        composeTestRule.waitForIdle()

        // Tap PROJECT_MANAGER quick tile -> opens dialog pre-selected with compact row + BoD confidentiality banner
        composeTestRule.onNodeWithTag("worker_complaint_quick_category_PROJECT_MANAGER").performClick()
        waitUntilOrFail("create_complaint_dialog_pm") {
            composeTestRule.onAllNodes(hasTestTag("create_complaint_dialog")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("complaint_selected_category_label", useUnmergedTree = true)
            .assertTextEquals("Quản lý dự án")
        composeTestRule.onNodeWithTag("complaint_category_ATTENDANCE").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_pm_confidential_lock_notice").assertIsDisplayed()
        composeTestRule.onNodeWithText(
            "Chỉ gửi riêng cho cấp trên, Quản lý dự án không xem được.",
            useUnmergedTree = true
        ).assertIsDisplayed()

        // Tap "Đổi" -> expands 4-tile picker, switch away from PROJECT_MANAGER clears confidential notice & collapses
        composeTestRule.onNodeWithTag("complaint_change_category_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("complaint_category_ATTENDANCE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_category_PAYROLL_ADVANCE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_category_WORKPLACE_ENVIRONMENT").assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_category_PROJECT_MANAGER").assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_category_OTHER").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_category_ATTENDANCE").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("complaint_category_ATTENDANCE").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_selected_category_label", useUnmergedTree = true)
            .assertTextEquals("Chấm công")
        composeTestRule.onNodeWithTag("complaint_pm_confidential_lock_notice").assertDoesNotExist()

        // Dismiss and tap PAYROLL_ADVANCE -> fresh state, no stale PROJECT_MANAGER/ATTENDANCE, no BoD banner
        composeTestRule.onNodeWithTag("complaint_create_cancel_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_complaint_quick_category_PAYROLL_ADVANCE").performClick()
        waitUntilOrFail("create_complaint_dialog_payroll") {
            composeTestRule.onAllNodes(hasTestTag("create_complaint_dialog")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("complaint_selected_category_label", useUnmergedTree = true)
            .assertTextEquals("Lương & Ứng lương")
        composeTestRule.onNodeWithTag("complaint_category_ATTENDANCE").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_confidential_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_title_input").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_pm_confidential_lock_notice").assertDoesNotExist()

        // Switch to PROJECT_MANAGER via "Đổi" -> reveals plain reassuring lock notice (still no switch)
        composeTestRule.onNodeWithTag("complaint_change_category_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("complaint_category_PROJECT_MANAGER").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("complaint_category_PROJECT_MANAGER").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_confidential_switch").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_pm_confidential_lock_notice").assertIsDisplayed()

        // Add 10 photos -> hits max 10 and hides picker -> remove 1 -> 9 photos and picker reappears
        repeat(10) {
            composeTestRule.onNodeWithTag("complaint_pick_photo_button").performScrollTo().performClick()
            composeTestRule.waitForIdle()
        }
        composeTestRule.onNodeWithText("10/10", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_pick_photo_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_photo_remove_9").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("9/10", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_pick_photo_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("complaint_description_input")
            .performScrollTo()
            .performTextReplacement("Nội dung phản ánh QLDA cần chuyển thẳng HR xử lý.")
        composeTestRule.onNodeWithTag("complaint_create_submit_button").performClick()

        waitUntilOrFail("complaint_detail_open_after_create") {
            composeTestRule.onAllNodes(hasTestTag("complaint_reply_input")).fetchSemanticsNodes().isNotEmpty() &&
                photoFetched.get()
        }
        assertEquals(1, createdBodies.size)
        val wireBody = createdBodies[0]
        assertTrue(wireBody.contains("PROJECT_MANAGER"))
        assertFalse("Wire body must not contain title", wireBody.contains("name=\"title\""))
        assertFalse(
            "Wire body must not contain is_confidential_to_pm",
            wireBody.contains("name=\"is_confidential_to_pm\"")
        )
        for (i in 1..9) {
            assertTrue("Expected test_photo_$i.jpg in multipart body", wireBody.contains("test_photo_$i.jpg"))
        }
        composeTestRule.onNodeWithText("Nguyễn Văn An - Khiếu nại Quản lý dự án", useUnmergedTree = true).assertIsDisplayed()

        // Reply on open complaint
        composeTestRule.onNodeWithTag("complaint_reply_input")
            .performScrollTo()
            .performTextReplacement("Em bổ sung thêm thời gian ca đêm ạ.")
        composeTestRule.onNodeWithTag("complaint_reply_send_button").performScrollTo().performClick()
        waitUntilOrFail("complaint_message_msg-1") {
            composeTestRule.onAllNodes(hasTestTag("complaint_message_msg-1")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun workerReferralsUi_codeCopyShareFormErrorAndSuccess() {
        var postAttempt = 0
        val createdBodies = CopyOnWriteArrayList<JSONObject>()
        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/worker/profile" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "profile": {
                            "worker_account_id": "wa-100",
                            "app_user_id": "w-100",
                            "display_name": "Nguyễn Văn An",
                            "cccd_masked": "********0123",
                            "cccd_last4": "0123",
                            "account_state": "ACTIVE",
                            "activated_at": "2026-12-01T08:00:00Z",
                            "must_change_password": false,
                            "password_changed_at": null,
                            "verified_episode_count": 1,
                            "version": 1
                          }
                        }
                        """.trimIndent()
                    )
                    path.startsWith("/api/worker/referrals") && request.method == "GET" -> {
                        val itemsJson = if (postAttempt >= 2) {
                            """
                            [
                              {
                                "referral_id": "ref-new",
                                "source_mode": "DIRECT_FORM",
                                "candidate_name": "Trần Văn B",
                                "candidate_phone_masked": "09****5678",
                                "brief_id": "brief-1",
                                "job_title": "Tuyển công nhân CH FLEX",
                                "project_id": "chflex",
                                "project_name": "CH FLEX",
                                "progress_status": "SUBMITTED",
                                "note": null,
                                "created_at": "2026-12-16T05:40:00.000Z",
                                "updated_at": "2026-12-16T05:40:00.000Z"
                              }
                            ]
                            """.trimIndent()
                        } else {
                            "[]"
                        }
                        MockResponse().setResponseCode(200).setBody(
                            """
                            {
                              "worker_account_id": "wa-100",
                              "referral_code": "GT-7K9M2P4Q",
                              "share_base_url": "https://hrpartner.vn",
                              "counts": {"total": ${if (postAttempt >= 2) 1 else 0}, "submitted": ${if (postAttempt >= 2) 1 else 0}, "contacting": 0, "hired": 0, "not_eligible": 0},
                              "total": ${if (postAttempt >= 2) 1 else 0},
                              "limit": 30,
                              "offset": 0,
                              "items": $itemsJson,
                              "active_jobs": [
                                {
                                  "brief_id": "brief-1",
                                  "public_slug": "tuyen-cn-chflex-11111111-1111-4111-8111-111111111111",
                                  "job_title": "Tuyển công nhân CH FLEX",
                                  "project_id": "chflex",
                                  "project_name": "CH FLEX"
                                }
                              ]
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/worker/referrals" && request.method == "POST" -> {
                        createdBodies.add(JSONObject(request.body.readUtf8()))
                        postAttempt++
                        if (postAttempt == 1) {
                            MockResponse().setResponseCode(409).setBody(
                                """{"code":"WORKER_REFERRAL_DUPLICATE_ACTIVE","message":"Duplicate"}"""
                            )
                        } else {
                            MockResponse().setResponseCode(201).setBody(
                                """
                                {
                                  "idempotent_replay": false,
                                  "referral": {
                                    "referral_id": "ref-new",
                                    "source_mode": "DIRECT_FORM",
                                    "candidate_name": "Trần Văn B",
                                    "candidate_phone_masked": "09****5678",
                                    "brief_id": "brief-1",
                                    "job_title": "Tuyển công nhân CH FLEX",
                                    "project_id": "chflex",
                                    "project_name": "CH FLEX",
                                    "progress_status": "SUBMITTED",
                                    "note": null,
                                    "created_at": "2026-12-16T05:40:00.000Z",
                                    "updated_at": "2026-12-16T05:40:00.000Z"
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

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    initialActor = sampleWorkerActor(),
                    initialTab = PortalAppTab.WORKER_REFERRALS
                )
            }
        }
        waitUntilOrFail("worker_referral_code_value") {
            composeTestRule.onAllNodes(hasTestTag("worker_referral_code_value")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("GT-7K9M2P4Q", useUnmergedTree = true).assertIsDisplayed()
        // Opened as main bottom tab -> NO back arrow in header
        composeTestRule.onNodeWithTag("worker_referrals_back_button").assertDoesNotExist()
        // Simplified referral form: job dropdown removed, helpful placeholder in note field
        composeTestRule.onNodeWithTag("referral_job_selector").assertDoesNotExist()
        composeTestRule.onNodeWithText("Để công ty tự tư vấn việc phù hợp", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Ghi chú thêm (không bắt buộc)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("referral_note_input").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("VD: Công việc muốn làm, khu vực, ca ngày/đêm...", useUnmergedTree = true).assertIsDisplayed()

        // Copy code -> clipboard + notice
        composeTestRule.onNodeWithTag("worker_referral_copy_button").performClick()
        composeTestRule.waitForIdle()
        val cm = RuntimeEnvironment.getApplication().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("GT-7K9M2P4Q", cm.primaryClip?.getItemAt(0)?.text?.toString())
        composeTestRule.onNodeWithTag("worker_referral_copied_notice").assertIsDisplayed()

        // Share personal referral link
        composeTestRule.onNodeWithTag("worker_referral_share_button").performClick()
        composeTestRule.waitForIdle()
        val shareIntent = Shadows.shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertNotNull(shareIntent)
        assertEquals(Intent.ACTION_CHOOSER, shareIntent.action)
        @Suppress("DEPRECATION")
        val targetIntent = shareIntent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertEquals(Intent.ACTION_SEND, targetIntent?.action)
        assertTrue(targetIntent?.getStringExtra(Intent.EXTRA_TEXT)?.contains("https://hrpartner.vn/viec-lam?ref=GT-7K9M2P4Q") == true)

        // Submit form -> 409 duplicate inline error -> retry -> 201 success + item displayed
        composeTestRule.onNodeWithTag("referral_candidate_name_input").performTextReplacement("Trần Văn B")
        composeTestRule.onNodeWithTag("referral_candidate_phone_input").performTextReplacement("0912345678")
        composeTestRule.onNodeWithTag("referral_submit_button").performClick()
        waitUntilOrFail("referral_error_box") {
            composeTestRule.onAllNodes(hasTestTag("referral_error_box")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onAllNodesWithText("30 ngày", substring = true, useUnmergedTree = true).onFirst().assertIsDisplayed()

        composeTestRule.onNodeWithTag("referral_submit_button").performClick()
        waitUntilOrFail("referral_item_ref-new") {
            composeTestRule.onAllNodes(hasTestTag("referral_item_ref-new")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("09****5678", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Gửi trực tiếp", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã gửi", useUnmergedTree = true).assertIsDisplayed()
        assertTrue("Expected brief_id to be null in API payload", createdBodies.last().isNull("brief_id"))

        // Navigating to Referrals FROM Profile shows back arrow and returns to Profile
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_worker_profile").performClick()
        waitUntilOrFail("worker_profile_referrals_button_visible") {
            composeTestRule.onAllNodes(hasTestTag("worker_profile_referrals_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("worker_profile_referrals_button").performClick()
        waitUntilOrFail("worker_referrals_back_button_visible") {
            composeTestRule.onAllNodes(hasTestTag("worker_referrals_back_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("worker_referrals_back_button").performClick()
        waitUntilOrFail("returned_to_worker_profile") {
            composeTestRule.onAllNodes(hasTestTag("worker_profile_screen")).fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun publicJobsDeepLinkRef_passesRefCodeOnApplyAndActiveWorkerSharesJobReferralLink() {
        val slug = "cong-ty-tnhh-luxshare-11111111-1111-4111-8111-111111111111"
        val applyBodies = CopyOnWriteArrayList<JSONObject>()

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/public/jobs?") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "schema_version": 1,
                          "data": {
                            "items": [${sampleJobItemJson(slug)}],
                            "pagination": {"page": 1, "page_size": 12, "total_count": 1, "total_pages": 1},
                            "facets": {"total_published_count": 1, "provinces": [], "industrial_parks": [], "labor_types": []}
                          }
                        }
                        """.trimIndent()
                    )
                    path == "/api/public/jobs/$slug?include_contact=true" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "schema_version": 1,
                          "data": {
                            "match_status": "FOUND_CANONICAL",
                            "canonical_slug": "$slug",
                            "item": ${sampleJobItemJson(slug)},
                            "related_items": []
                          }
                        }
                        """.trimIndent()
                    )
                    path == "/api/public/jobs/$slug/apply" && request.method == "POST" -> {
                        applyBodies.add(JSONObject(request.body.readUtf8()))
                        MockResponse().setResponseCode(201).setBody(
                            """
                            {
                              "schema_version": 1,
                              "data": {
                                "status": "ACCEPTED",
                                "application_id": "77777777-7777-4777-8777-777777777777",
                                "submitted_at": "2026-12-16T05:30:00Z",
                                "idempotent_replay": false
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    path.startsWith("/api/worker/referrals") -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "worker_account_id": "wa-100",
                          "referral_code": "GT-7K9M2P4Q",
                          "share_base_url": "https://hrpartner.vn",
                          "counts": {"total": 0, "submitted": 0, "contacting": 0, "hired": 0, "not_eligible": 0},
                          "total": 0,
                          "limit": 1,
                          "offset": 0,
                          "items": [],
                          "active_jobs": []
                        }
                        """.trimIndent()
                    )
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        // Active worker opening deep link /viec-lam/{slug}?ref=GT-7K9M2P4Q
        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    initialActor = sampleWorkerActor(),
                    initialTab = PortalAppTab.JOBS,
                    deepLinkPath = "/viec-lam/$slug?ref=GT-7K9M2P4Q"
                )
            }
        }

        // Detail opens automatically with "Giới thiệu bạn bè" button
        waitUntilOrFail("public_job_detail_refer_share_button") {
            composeTestRule.onAllNodes(hasTestTag("public_job_detail_refer_share_button")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("public_job_detail_refer_share_button").performClick()
        waitUntilOrFail("share_job_intent") {
            val started = Shadows.shadowOf(RuntimeEnvironment.getApplication()).peekNextStartedActivity()
            started != null
        }
        val shareChooser = Shadows.shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, shareChooser.action)
        @Suppress("DEPRECATION")
        val innerSend = shareChooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
        assertEquals(Intent.ACTION_SEND, innerSend?.action)
        val sharedText = innerSend?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(
            "Expected job referral link in share text, got: $sharedText",
            sharedText.contains("https://hrpartner.vn/viec-lam/$slug?ref=GT-7K9M2P4Q")
        )

        // Click "Ứng tuyển ngay" -> Quick Apply shows ref badge & sends ref_code in POST body
        composeTestRule.onNodeWithTag("public_job_detail_quick_apply_button").performClick()
        waitUntilOrFail("quick_apply_ref_badge") {
            composeTestRule.onAllNodes(hasTestTag("quick_apply_ref_badge")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Được giới thiệu qua mã GT-7K9M2P4Q", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_apply_submit_button").performClick()
        waitUntilOrFail("quick_apply_success_card") {
            composeTestRule.onAllNodes(hasTestTag("quick_apply_success_card")).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(1, applyBodies.size)
        assertEquals("GT-7K9M2P4Q", applyBodies[0].getString("ref_code"))
    }

    @Test
    fun workerComplaintsUi_idempotencyKeyRetainsOn503RetryAndRotatesOnEditOrConflict() {
        val createKeys = CopyOnWriteArrayList<String>()
        val replyKeys = CopyOnWriteArrayList<String>()
        var createAttempt = 0
        var replyAttempt = 0

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/worker/complaints?") && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "worker_account_id": "wa-100",
                              "total": 0,
                              "limit": 20,
                              "offset": 0,
                              "counts": {"total": 0, "open": 0, "in_progress": 0, "resolved": 0, "rejected": 0},
                              "items": [],
                              "episodes": []
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/complaints" && request.method == "POST" -> {
                        createAttempt++
                        createKeys.add(request.getHeader("Idempotency-Key").orEmpty())
                        when (createAttempt) {
                            1 -> MockResponse().setResponseCode(503)
                                .setBody("""{"code":"WORKER_COMPLAINT_STORAGE_UNAVAILABLE","message":"Transient"}""")
                            2 -> MockResponse().setResponseCode(409)
                                .setBody("""{"code":"WORKER_COMPLAINT_IDEMPOTENCY_CONFLICT","message":"Conflict"}""")
                            else -> MockResponse().setResponseCode(201).setBody(
                                """
                                {
                                  "idempotent_replay": false,
                                  "complaint": {
                                    "complaint_id": "cmp-idem",
                                    "complaint_code": "KN-202612-0099",
                                    "category": "ATTENDANCE",
                                    "is_confidential_to_pm": false,
                                    "routing_tier": "PROJECT_AND_HR",
                                    "title": "Thiếu công ca đêm",
                                    "description": "Chi tiết thiếu công ca đêm cần kiểm tra lại.",
                                    "status": "OPEN",
                                    "entry_id": null,
                                    "project_id": null,
                                    "project_name": null,
                                    "resolution_summary": null,
                                    "version": 1,
                                    "created_at": "2026-12-16T05:30:00.000Z",
                                    "updated_at": "2026-12-16T05:30:00.000Z",
                                    "resolved_at": null,
                                    "photos": [],
                                    "messages": []
                                  }
                                }
                                """.trimIndent()
                            )
                        }
                    }
                    path == "/api/worker/complaints/cmp-idem" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "complaint": {
                                "complaint_id": "cmp-idem",
                                "complaint_code": "KN-202612-0099",
                                "category": "ATTENDANCE",
                                "is_confidential_to_pm": false,
                                "routing_tier": "PROJECT_AND_HR",
                                "title": "Thiếu công ca đêm",
                                "description": "Chi tiết thiếu công ca đêm cần kiểm tra lại.",
                                "status": "OPEN",
                                "entry_id": null,
                                "project_id": null,
                                "project_name": null,
                                "resolution_summary": null,
                                "version": 1,
                                "created_at": "2026-12-16T05:30:00.000Z",
                                "updated_at": "2026-12-16T05:30:00.000Z",
                                "resolved_at": null,
                                "photos": [],
                                "messages": []
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/complaints/cmp-idem/messages" && request.method == "POST" -> {
                        replyAttempt++
                        replyKeys.add(request.getHeader("Idempotency-Key").orEmpty())
                        when (replyAttempt) {
                            1, 2 -> MockResponse().setResponseCode(503)
                                .setBody("""{"code":"WORKER_COMPLAINT_STORAGE_UNAVAILABLE","message":"Retry"}""")
                            else -> MockResponse().setResponseCode(201).setBody(
                                """
                                {
                                  "idempotent_replay": false,
                                  "message": {
                                    "message_id": "m-rot",
                                    "sender_kind": "WORKER",
                                    "sender_display_label": "Bạn",
                                    "visibility": "PUBLIC",
                                    "body": "Nội dung đã chỉnh sửa",
                                    "created_at": "2026-12-16T05:35:00.000Z"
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

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    initialActor = sampleWorkerActor(),
                    initialTab = PortalAppTab.WORKER_COMPLAINTS
                )
            }
        }
        waitUntilOrFail("worker_complaints_empty") {
            composeTestRule.onAllNodes(hasTestTag("worker_complaints_empty")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Bạn chưa gửi khiếu nại nào", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_complaints_empty_create_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("worker_complaints_empty_hint").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_complaint_quick_category_ATTENDANCE").performClick()
        waitUntilOrFail("create_complaint_dialog") {
            composeTestRule.onAllNodes(hasTestTag("create_complaint_dialog")).fetchSemanticsNodes().isNotEmpty()
        }

        composeTestRule.onNodeWithTag("complaint_description_input")
            .performScrollTo()
            .performTextReplacement("Chi tiết thiếu công ca đêm cần kiểm tra lại.")

        // Attempt 1 -> 503
        composeTestRule.onNodeWithTag("complaint_create_submit_button").performClick()
        waitUntilOrFail("create_503") {
            createKeys.size == 1 &&
                composeTestRule.onAllNodes(hasTestTag("complaint_create_error_box")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("complaint_create_submit_button") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        // Attempt 2 (pure retry, no edit) -> MUST reuse exact same key, gets 409 conflict
        composeTestRule.onNodeWithTag("complaint_create_submit_button").performClick()
        waitUntilOrFail("create_409") {
            createKeys.size == 2 &&
                composeTestRule.onAllNodes(hasTestTag("complaint_create_error_box")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("complaint_create_submit_button") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("Pure retry after 503 must reuse same Idempotency-Key", createKeys[0], createKeys[1])

        // Attempt 3 after 409 -> MUST rotate to a fresh key and succeed
        composeTestRule.onNodeWithTag("complaint_create_submit_button").performClick()
        waitUntilOrFail("complaint_reply_input") {
            createKeys.size == 3 &&
                composeTestRule.onAllNodes(hasTestTag("complaint_reply_input") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue("409 conflict must rotate Idempotency-Key", createKeys[2] != createKeys[1])

        // Reply attempt 1 (503) -> attempt 2 pure retry (same key) -> edit body -> attempt 3 (rotated key)
        composeTestRule.onNodeWithTag("complaint_reply_input").performScrollTo().performTextReplacement("Nội dung ban đầu")
        composeTestRule.onNodeWithTag("complaint_reply_send_button").performScrollTo().performClick()
        waitUntilOrFail("reply_1") {
            replyKeys.size == 1 &&
                composeTestRule.onAllNodes(hasTestTag("complaint_reply_error")).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule.onAllNodes(hasTestTag("complaint_reply_input") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("complaint_reply_send_button").performScrollTo().performClick()
        waitUntilOrFail("reply_2") {
            replyKeys.size == 2 &&
                composeTestRule.onAllNodes(hasTestTag("complaint_reply_input") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("Pure reply retry must keep same Idempotency-Key", replyKeys[0], replyKeys[1])

        composeTestRule.onNodeWithTag("complaint_reply_input").performScrollTo().performTextReplacement("Nội dung đã chỉnh sửa")
        composeTestRule.onNodeWithTag("complaint_reply_send_button").performScrollTo().performClick()
        waitUntilOrFail("reply_3_success") {
            replyKeys.size == 3 &&
                composeTestRule.onAllNodes(hasTestTag("complaint_message_m-rot")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue("Editing reply body must rotate Idempotency-Key", replyKeys[2] != replyKeys[1])
    }

    @Test
    fun workerReferralsUi_loadMoreFailureShowsInlineError() {
        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path == "/api/worker/referrals?limit=30&offset=0" -> MockResponse().setResponseCode(200).setBody(
                        """
                        {
                          "worker_account_id": "wa-100",
                          "referral_code": "GT-7K9M2P4Q",
                          "share_base_url": "https://hrpartner.vn",
                          "counts": {"total": 2, "submitted": 2, "contacting": 0, "hired": 0, "not_eligible": 0},
                          "total": 2,
                          "limit": 30,
                          "offset": 0,
                          "items": [
                            {
                              "referral_id": "ref-page-1",
                              "source_mode": "DIRECT_FORM",
                              "candidate_name": "Nguyễn Văn Một",
                              "candidate_phone_masked": "09****1111",
                              "brief_id": null,
                              "job_title": null,
                              "project_id": null,
                              "project_name": null,
                              "progress_status": "SUBMITTED",
                              "note": null,
                              "created_at": "2026-12-16T05:00:00.000Z",
                              "updated_at": "2026-12-16T05:00:00.000Z"
                            }
                          ],
                          "active_jobs": []
                        }
                        """.trimIndent()
                    )
                    path == "/api/worker/referrals?limit=30&offset=1" -> MockResponse()
                        .setResponseCode(503)
                        .setBody("""{"code":"SERVICE_UNAVAILABLE","message":"Hệ thống tạm bận, thử lại sau."}""")
                    else -> MockResponse().setResponseCode(404)
                }
            }
        })

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    initialActor = sampleWorkerActor(),
                    initialTab = PortalAppTab.WORKER_REFERRALS
                )
            }
        }

        waitUntilOrFail("worker_referrals_list_loaded") {
            composeTestRule.onAllNodes(hasTestTag("worker_referral_code_value")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("worker_referrals_list")
            .performScrollToNode(hasTestTag("worker_referrals_load_more"))
        composeTestRule.onNodeWithTag("worker_referrals_load_more").performClick()

        waitUntilOrFail("worker_referrals_load_more_error") {
            composeTestRule.onAllNodes(hasTestTag("worker_referrals_load_more_error")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("worker_referrals_load_more_error").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_referrals_list")
            .performScrollToNode(hasTestTag("referral_item_ref-page-1"))
        composeTestRule.onNodeWithTag("referral_item_ref-page-1").assertIsDisplayed()
    }

    @Test
    fun workerComplaintsV2Ui_transparencyPhonesAndAppealToBodFlow() {
        val appealRequests = CopyOnWriteArrayList<Pair<String, JSONObject>>()
        val appealedState = AtomicBoolean(false)

        val server = startLoopbackServer(object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/worker/complaints?") && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "worker_account_id": "wa-100",
                              "total": 2,
                              "limit": 20,
                              "offset": 0,
                              "counts": {"total": 2, "open": 0, "in_progress": 0, "resolved": 2, "rejected": 0},
                              "items": [
                                {
                                  "complaint_id": "cmp-v2",
                                  "complaint_code": "KN-202612-0077",
                                  "category": "ATTENDANCE",
                                  "is_confidential_to_pm": ${appealedState.get()},
                                  "routing_tier": "${if (appealedState.get()) "HR_BOD_ONLY" else "PROJECT_AND_HR"}",
                                  "title": "Nguyễn Văn An - Khiếu nại Chấm công",
                                  "status": "${if (appealedState.get()) "IN_PROGRESS" else "RESOLVED"}",
                                  "entry_id": "ep-1",
                                  "project_id": "chflex",
                                  "project_name": "CH FLEX",
                                  "photo_count": 0,
                                  "message_count": 1,
                                  "resolution_summary": "Đã kiểm tra công.",
                                  "version": 2,
                                  "created_at": "2026-12-16T05:00:00Z",
                                  "updated_at": "2026-12-16T06:00:00Z",
                                  "resolved_at": "2026-12-16T06:00:00Z",
                                  "assigned_handler_name": "Nguyễn Văn B",
                                  "appealed_at": ${if (appealedState.get()) "\"2026-12-16T07:00:00Z\"" else "null"},
                                  "appeal_count": ${if (appealedState.get()) 1 else 0},
                                  "can_appeal": ${!appealedState.get()}
                                },
                                {
                                  "complaint_id": "cmp-final",
                                  "complaint_code": "KN-202612-0088",
                                  "category": "PAYROLL_ADVANCE",
                                  "is_confidential_to_pm": true,
                                  "routing_tier": "HR_BOD_ONLY",
                                  "title": "Nguyễn Văn An - Khiếu nại Lương & Ứng lương",
                                  "status": "RESOLVED",
                                  "entry_id": "ep-1",
                                  "project_id": "chflex",
                                  "project_name": "CH FLEX",
                                  "photo_count": 0,
                                  "message_count": 0,
                                  "resolution_summary": "Ban Điều hành đã duyệt bổ sung kỳ lương.",
                                  "version": 4,
                                  "created_at": "2026-12-15T05:00:00Z",
                                  "updated_at": "2026-12-16T08:00:00Z",
                                  "resolved_at": "2026-12-16T08:00:00Z",
                                  "assigned_handler_name": "Phạm Thành Luân",
                                  "appealed_at": "2026-12-16T06:00:00Z",
                                  "appeal_count": 1,
                                  "can_appeal": false
                                }
                              ],
                              "episodes": []
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/complaints/cmp-v2" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "complaint": {
                                "complaint_id": "cmp-v2",
                                "complaint_code": "KN-202612-0077",
                                "category": "ATTENDANCE",
                                "is_confidential_to_pm": false,
                                "routing_tier": "PROJECT_AND_HR",
                                "title": "Nguyễn Văn An - Khiếu nại Chấm công",
                                "description": "Thiếu 2 công ca đêm tháng 12.",
                                "status": "RESOLVED",
                                "entry_id": "ep-1",
                                "project_id": "chflex",
                                "project_name": "CH FLEX",
                                "resolution_summary": "Đã kiểm tra công.",
                                "version": 2,
                                "created_at": "2026-12-16T05:00:00Z",
                                "updated_at": "2026-12-16T06:00:00Z",
                                "resolved_at": "2026-12-16T06:00:00Z",
                                "hotline_phone": "0366 060 116",
                                "hotline_tel": "0366060116",
                                "recipients_summary": "Quản lý dự án & Phòng Nhân sự / Ban Điều hành",
                                "project_managers": [
                                  {"display_name": "Nguyễn Văn B", "role_label": "Quản lý dự án", "phone": "0912 345 678"}
                                ],
                                "assigned_handler": {"display_name": "Nguyễn Văn B", "role_label": "Quản lý dự án", "phone": "0912 345 678"},
                                "resolved_by_handler": {"display_name": "Phạm Thành Luân", "role_label": "Nhân sự / Ban Điều hành", "phone": "0366 060 116"},
                                "can_appeal": true,
                                "appeal_count": 0,
                                "appealed_at": null,
                                "appeal_reason": null,
                                "photos": [],
                                "messages": [
                                  {
                                    "message_id": "m-pm-1",
                                    "sender_kind": "STAFF",
                                    "sender_display_label": "Nguyễn Văn B · Quản lý dự án",
                                    "sender_role_label": "Quản lý dự án",
                                    "sender_phone": "0912 345 678",
                                    "visibility": "PUBLIC",
                                    "body": "Đã đối chiếu bảng công ca đêm.",
                                    "created_at": "2026-12-16T05:30:00Z"
                                  }
                                ]
                              }
                            }
                            """.trimIndent()
                        )
                    path == "/api/worker/complaints/cmp-v2/appeal" && request.method == "POST" -> {
                        appealedState.set(true)
                        appealRequests.add(
                            request.getHeader("Idempotency-Key").orEmpty() to JSONObject(request.body.readUtf8())
                        )
                        MockResponse().setResponseCode(201).setBody(
                            """
                            {
                              "ok": true,
                              "data": {
                                "idempotent_replay": false,
                                "complaint": {
                                  "complaint_id": "cmp-v2",
                                  "complaint_code": "KN-202612-0077",
                                  "category": "ATTENDANCE",
                                  "is_confidential_to_pm": true,
                                  "routing_tier": "HR_BOD_ONLY",
                                  "title": "Nguyễn Văn An - Khiếu nại Chấm công",
                                  "description": "Thiếu 2 công ca đêm tháng 12.",
                                  "status": "IN_PROGRESS",
                                  "entry_id": "ep-1",
                                  "project_id": "chflex",
                                  "project_name": "CH FLEX",
                                  "resolution_summary": null,
                                  "version": 3,
                                  "created_at": "2026-12-16T05:00:00Z",
                                  "updated_at": "2026-12-16T07:00:00Z",
                                  "resolved_at": null,
                                  "hotline_phone": "0366 060 116",
                                  "hotline_tel": "0366060116",
                                  "recipients_summary": "Phòng Nhân sự & Ban Điều hành (Gửi riêng, QLDA không xem được)",
                                  "project_managers": [],
                                  "assigned_handler": null,
                                  "resolved_by_handler": null,
                                  "can_appeal": false,
                                  "appeal_count": 1,
                                  "appealed_at": "2026-12-16T07:00:00Z",
                                  "appeal_reason": "Bảng công vẫn còn thiếu 2 ngày, mong Ban Giám đốc kiểm tra lại.",
                                  "photos": [],
                                  "messages": [
                                    {
                                      "message_id": "m-appeal-1",
                                      "sender_kind": "WORKER",
                                      "sender_display_label": "Bạn",
                                      "sender_role_label": "Người lao động",
                                      "sender_phone": null,
                                      "visibility": "PUBLIC",
                                      "body": "[Kháng cáo lên Ban Giám đốc] Bảng công vẫn còn thiếu 2 ngày, mong Ban Giám đốc kiểm tra lại.",
                                      "created_at": "2026-12-16T07:00:00Z"
                                    }
                                  ]
                                }
                              }
                            }
                            """.trimIndent()
                        )
                    }
                    path == "/api/worker/complaints/cmp-final" && request.method == "GET" -> MockResponse()
                        .setResponseCode(200)
                        .setBody(
                            """
                            {
                              "complaint": {
                                "complaint_id": "cmp-final",
                                "complaint_code": "KN-202612-0088",
                                "category": "PAYROLL_ADVANCE",
                                "is_confidential_to_pm": true,
                                "routing_tier": "HR_BOD_ONLY",
                                "title": "Nguyễn Văn An - Khiếu nại Lương & Ứng lương",
                                "description": "Thiếu phụ cấp ca đêm.",
                                "status": "RESOLVED",
                                "entry_id": "ep-1",
                                "project_id": "chflex",
                                "project_name": "CH FLEX",
                                "resolution_summary": "Ban Điều hành đã duyệt bổ sung kỳ lương.",
                                "version": 4,
                                "created_at": "2026-12-15T05:00:00Z",
                                "updated_at": "2026-12-16T08:00:00Z",
                                "resolved_at": "2026-12-16T08:00:00Z",
                                "hotline_phone": "0366 060 116",
                                "hotline_tel": "0366060116",
                                "project_managers": [],
                                "assigned_handler": {"display_name": "Phạm Thành Luân", "role_label": "Nhân sự / Ban Điều hành", "phone": "0366 060 116"},
                                "resolved_by_handler": {"display_name": "Phạm Thành Luân", "role_label": "Nhân sự / Ban Điều hành", "phone": "0366 060 116"},
                                "can_appeal": false,
                                "appeal_count": 1,
                                "appealed_at": "2026-12-16T06:00:00Z",
                                "appeal_reason": "Đề nghị Ban Giám đốc kiểm tra lại phụ cấp.",
                                "photos": [],
                                "messages": []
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
        val portalService = PublicJobsPortalService(baseUrl = baseUrl, client = client.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme {
                VlmbAppShell(
                    httpClient = client,
                    portalService = portalService,
                    initialActor = sampleWorkerActor(),
                    initialTab = PortalAppTab.WORKER_COMPLAINTS
                )
            }
        }

        waitUntilOrFail("complaint_card_cmp-v2") {
            composeTestRule.onAllNodes(hasTestTag("complaint_card_cmp-v2")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithText("Đang xử lý: Nguyễn Văn B", useUnmergedTree = true).assertIsDisplayed()

        // Open cmp-v2 -> check recipients, PM call, hotline call, staff message phone, and appeal flow
        composeTestRule.onNodeWithTag("complaint_card_cmp-v2").performClick()
        waitUntilOrFail("complaint_detail_recipients_card") {
            composeTestRule.onAllNodes(hasTestTag("complaint_detail_recipients_card")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("complaint_recipient_pm_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_assigned_handler_row").assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_message_call_m-pm-1").performScrollTo().assertIsDisplayed()

        // Tap official BoD Hotline -> ACTION_DIAL tel:0366060116
        composeTestRule.onNodeWithTag("complaint_detail_hotline_call_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val hotlineIntent = Shadows.shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertNotNull(hotlineIntent)
        assertEquals(Intent.ACTION_DIAL, hotlineIntent.action)
        assertEquals("tel:0366060116", hotlineIntent.dataString)

        // Tap PM call chip -> ACTION_DIAL tel:0912345678
        composeTestRule.onNodeWithTag("complaint_pm_call_0").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val pmIntent = Shadows.shadowOf(RuntimeEnvironment.getApplication()).nextStartedActivity
        assertNotNull(pmIntent)
        assertEquals(Intent.ACTION_DIAL, pmIntent.action)
        assertEquals("tel:0912345678", pmIntent.dataString)

        // Appeal to BoD -> submit -> hides PM, shows appealed badge & HR/BoD private notice
        composeTestRule.onNodeWithTag("complaint_appeal_open_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("complaint_appeal_reason_input")
            .performScrollTo()
            .performTextReplacement("Bảng công vẫn còn thiếu 2 ngày, mong Ban Giám đốc kiểm tra lại.")
        composeTestRule.onNodeWithTag("complaint_appeal_submit_button").performScrollTo().performClick()

        waitUntilOrFail("complaint_detail_appealed_badge") {
            appealRequests.size == 1 &&
                composeTestRule.onAllNodes(hasTestTag("complaint_detail_appealed_badge")).fetchSemanticsNodes().isNotEmpty()
        }
        assertTrue(appealRequests[0].first.length >= 16)
        assertEquals(
            "Bảng công vẫn còn thiếu 2 ngày, mong Ban Giám đốc kiểm tra lại.",
            appealRequests[0].second.getString("reason")
        )
        composeTestRule.onNodeWithTag("complaint_recipients_private_notice").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_recipient_pm_0").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_appeal_safeguard_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_detail_close_button").performClick()
        composeTestRule.waitForIdle()

        // Open cmp-final (closed after appeal) -> shows final BoD notice with hotline 0366 060 116 and no appeal button
        composeTestRule.onNodeWithTag("complaint_card_cmp-final").performClick()
        waitUntilOrFail("complaint_appeal_final_notice") {
            composeTestRule.onAllNodes(hasTestTag("complaint_appeal_final_notice")).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("complaint_appeal_open_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("complaint_recipients_private_notice").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("complaint_recipient_pm_0").assertDoesNotExist()
    }
}

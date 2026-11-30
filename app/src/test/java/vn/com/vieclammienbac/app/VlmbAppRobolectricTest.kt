package vn.com.vieclammienbac.app

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.ui.screens.VlmbAppShell
import vn.com.vieclammienbac.app.ui.screens.VlmbDestination
import vn.com.vieclammienbac.app.ui.theme.VlmbTheme

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w480dp-h1400dp")
class VlmbAppRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val serversToClose = mutableListOf<MockWebServer>()

    @After
    fun tearDown() {
        serversToClose.forEach { runCatching { it.shutdown() } }
        serversToClose.clear()
    }

    private fun sampleJobItemJson(
        briefId: String = "11111111-1111-4111-8111-111111111111",
        slugPrefix: String = "cong-ty-tnhh-luxshare-ict",
        customerName: String = "Công ty TNHH Luxshare ICT"
    ): String = """
        {
          "id": "$briefId",
          "brief_id": "$briefId",
          "public_slug": "$slugPrefix-$briefId",
          "version": 1,
          "published_at": "2026-11-28T08:00:00Z",
          "updated_at": "2026-11-29T10:15:00Z",
          "location": {
            "province_code": "BG",
            "province_name": "Bắc Giang",
            "industrial_park_code": "BG_QUANG_CHAU",
            "industrial_park_name": "KCN Quang Châu"
          },
          "general": {
            "customer_name": "$customerName",
            "investment_origin": "Trung Quốc",
            "manufacturing_industry": "Linh kiện điện tử",
            "job_description": "Lắp ráp linh kiện điện tử phòng sạch",
            "environment_types": ["CLEAN_ROOM"],
            "work_postures": ["SITTING"],
            "shift_pattern": "TWO_SHIFTS",
            "shift_details": "Ca ngày 08:00-20:00, ca đêm 20:00-08:00",
            "labor_types": [{"labor_type_key": "THOI_VU", "display_name": "Thời vụ"}],
            "supply_schedule_text": "Phỏng vấn hàng ngày",
            "expected_headcount": 100
          },
          "candidate": {
            "age_min": 18,
            "age_max": 40,
            "gender_requirement": "ANY",
            "gender_label": "Nam / Nữ",
            "education_requirement": "SECONDARY",
            "experience_required": false,
            "experience_details": null,
            "accept_former_customer_workers": true,
            "entry_assessment_text": "Test thị lực",
            "other_requirements_text": null
          },
          "compensation": {
            "base_salary_vnd": "8500000",
            "base_salary_conditions": "Đủ 26 công",
            "attendance_bonus_vnd": "500000",
            "attendance_bonus_conditions": null,
            "living_allowance_vnd": "300000",
            "living_allowance_conditions": null,
            "seniority_allowance_vnd": null,
            "seniority_allowance_conditions": null,
            "eyesight_allowance_vnd": null,
            "eyesight_allowance_conditions": null,
            "other_allowance_text": null,
            "average_income_min_vnd": "9500000",
            "average_income_max_vnd": "14000000",
            "salary_payment_schedule": "Ngày 15 hàng tháng",
            "salary_advance_available": true,
            "salary_advance_amount_vnd": "1000000",
            "salary_advance_schedule": "Thứ 6 hàng tuần",
            "weekly_salary_available": false,
            "weekly_salary_payment_schedule": null,
            "day_shift_8h_vnd": "280000",
            "day_shift_11h_vnd": "410000",
            "night_shift_8h_vnd": "340000",
            "night_shift_11h_vnd": "490000",
            "sunday_day_11h_vnd": null,
            "sunday_night_11h_vnd": null,
            "holiday_day_11h_vnd": null,
            "holiday_night_11h_vnd": null,
            "ppe_provided": true,
            "ppe_details": "Đồng phục phòng sạch",
            "other_benefits": null
          },
          "documents": {
            "require_original_cccd_and_copy": true,
            "require_certified_resume": false,
            "require_health_certificate_within_6_months": true,
            "require_photo_3x4": true,
            "require_degree_or_certificate": false,
            "require_social_insurance_book": false,
            "require_other_documents": false,
            "other_documents_text": null
          }
        }
    """.trimIndent()

    private fun listEnvelopeJson(itemsJson: String): String = """
        {
          "schema_version": 1,
          "data": {
            "items": [$itemsJson],
            "pagination": {"page": 1, "page_size": 12, "total_count": 1, "total_pages": 1},
            "facets": {
              "total_published_count": 1,
              "provinces": [{"province_code": "BG", "display_name": "Bắc Giang", "job_count": 1}],
              "industrial_parks": [{"industrial_park_code": "BG_QUANG_CHAU", "province_code": "BG", "display_name": "KCN Quang Châu", "job_count": 1}],
              "labor_types": [{"labor_type_key": "THOI_VU", "display_name": "Thời vụ", "job_count": 1}]
            }
          }
        }
    """.trimIndent()

    @Test
    fun appShell_launchesOnJobsTab_keepsFixedHeaderAndNavigatesFourTabs() {
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return if (path.startsWith("/api/public/jobs")) {
                    MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(listEnvelopeJson(sampleJobItemJson()))
                } else {
                    MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()
        serversToClose.add(server)

        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))

        composeTestRule.setContent {
            VlmbTheme(darkTheme = false) {
                VlmbAppShell(
                    portalService = service,
                    workerLoginEnabled = false
                )
            }
        }

        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_card_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Fixed header visible on Jobs tab
        composeTestRule.onNodeWithTag("vlmb_fixed_topbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_brand_title", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Việc làm Miền Bắc", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("vieclammienbac.com.vn", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_card_$slug").assertIsDisplayed()

        // Switch to Giới thiệu tab
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_about").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("public_about_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("HRP Việt Nam – Kết nối doanh nghiệp và người lao động", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Việc làm Miền Bắc", useUnmergedTree = true).assertIsDisplayed()

        // Switch to Liên hệ tab
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_contact").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("public_contact_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("CÔNG TY TNHH HRP VIỆT NAM", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("MST: 2500754513", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("0211 2216999", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("0964 984 866", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Việc làm Miền Bắc", useUnmergedTree = true).assertIsDisplayed()

        // Switch to Tài khoản tab
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_account").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_account_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Việc làm Miền Bắc", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun workerAccountScreen_whenLoginDisabled_showsUpcomingUtilitiesWithoutRoleSelector() {
        val server = MockWebServer().apply { start() }
        serversToClose.add(server)
        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))

        composeTestRule.setContent {
            VlmbTheme(darkTheme = false) {
                VlmbAppShell(
                    portalService = service,
                    workerLoginEnabled = false,
                    initialDestination = VlmbDestination.ACCOUNT
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("worker_account_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chấm công tại dự án tích điểm thưởng", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Lịch sử làm việc", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Lịch sử ứng lương", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Bảng lương", useUnmergedTree = true).assertIsDisplayed()

        // No dead login button, and strictly NO internal role selector (HRP / Vendor-CTV / NLĐ)
        composeTestRule.onNodeWithTag("worker_login_submit_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Vendor", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("CTV", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Nhân sự HRP", substring = true, useUnmergedTree = true).assertDoesNotExist()

        // Browse jobs button navigates back to Việc làm tab
        composeTestRule.onNodeWithTag("worker_account_browse_jobs_button")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("public_jobs_screen").assertIsDisplayed()
    }

    @Test
    fun workerAccountScreen_whenLoginEnabled_rendersSimpleOneStepLoginWithoutRoleSelector() {
        val server = MockWebServer().apply { start() }
        serversToClose.add(server)
        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))
        var submittedIdentifier: String? = null
        var submittedPassword: String? = null

        composeTestRule.setContent {
            VlmbTheme(darkTheme = false) {
                VlmbAppShell(
                    portalService = service,
                    workerLoginEnabled = true,
                    initialDestination = VlmbDestination.ACCOUNT,
                    onSignInSubmit = { id, pass ->
                        submittedIdentifier = id
                        submittedPassword = pass
                    }
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("worker_login_identifier_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_login_password_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_login_submit_button").assertIsDisplayed()

        // Strictly NO role selector
        composeTestRule.onNodeWithText("Vendor", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("CTV", substring = true, useUnmergedTree = true).assertDoesNotExist()

        composeTestRule.onNodeWithTag("worker_login_identifier_input").performTextReplacement(" 0964984866 ")
        composeTestRule.onNodeWithTag("worker_login_password_input").performTextReplacement("secret123")
        composeTestRule.onNodeWithTag("worker_login_submit_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals("0964984866", submittedIdentifier)
        assertEquals("secret123", submittedPassword)
    }

    @Test
    fun quickApplyDialog_normalizesInputsAndPreservesIdempotencyKeyAcrossRetry() {
        val briefId = "11111111-1111-4111-8111-111111111111"
        val slug = "cong-ty-tnhh-luxshare-ict-$briefId"
        val appId = "77777777-7777-4777-8777-777777777777"

        data class CapturedApplyRequest(
            val idempotencyKeyHeader: String?,
            val cookieHeader: String?,
            val bodyText: String
        )

        val capturedApplies = mutableListOf<CapturedApplyRequest>()
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/public/jobs?") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(listEnvelopeJson(sampleJobItemJson(briefId = briefId)))
                    path == "/api/public/jobs/$slug/apply" && request.method == "POST" -> {
                        val idx = capturedApplies.size
                        capturedApplies.add(
                            CapturedApplyRequest(
                                idempotencyKeyHeader = request.getHeader("Idempotency-Key"),
                                cookieHeader = request.getHeader("Cookie"),
                                bodyText = request.body.readUtf8()
                            )
                        )
                        val isReplay = idx > 0
                        MockResponse()
                            .setResponseCode(if (isReplay) 200 else 201)
                            .setHeader("Content-Type", "application/json")
                            .setBody(
                                """
                                {
                                  "schema_version": 1,
                                  "data": {
                                    "status": "ACCEPTED",
                                    "application_id": "$appId",
                                    "submitted_at": "2026-11-30T11:15:00Z",
                                    "idempotent_replay": $isReplay
                                  }
                                }
                                """.trimIndent()
                            )
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }
        server.start()
        serversToClose.add(server)

        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))

        composeTestRule.setContent {
            VlmbTheme(darkTheme = false) {
                VlmbAppShell(portalService = service)
            }
        }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_quick_apply_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("public_job_quick_apply_$slug").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_apply_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_apply_name_input").performTextReplacement("  Nguyễn   Văn A ")
        composeTestRule.onNodeWithTag("quick_apply_phone_input").performTextReplacement("+84 964.984-866")

        composeTestRule.onNodeWithTag("quick_apply_submit_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            capturedApplies.size == 1 &&
                composeTestRule.onAllNodes(hasTestTag("quick_apply_success_card"))
                    .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("quick_apply_success_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Đã tiếp nhận hồ sơ ứng tuyển", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Mã hồ sơ: $appId", useUnmergedTree = true).assertIsDisplayed()

        assertEquals(1, capturedApplies.size)
        val firstReq = capturedApplies[0]
        val key1 = firstReq.idempotencyKeyHeader
        assertNotNull(key1)
        assertTrue(key1!!.isNotBlank())
        assertNull(firstReq.cookieHeader)
        val body1 = JSONObject(firstReq.bodyText)
        assertEquals(setOf("applicant_name", "applicant_phone", "idempotency_key"), body1.keys().asSequence().toSet())
        assertEquals("Nguyễn Văn A", body1.getString("applicant_name"))
        assertEquals("0964984866", body1.getString("applicant_phone"))
        assertEquals(key1, body1.getString("idempotency_key"))

        composeTestRule.onNodeWithTag("quick_apply_submit_button").assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            capturedApplies.size == 2 &&
                composeTestRule.onAllNodes(
                    hasText("Đã ghi nhận trước đó (không tạo trùng đơn)"),
                    useUnmergedTree = true
                ).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        assertEquals(2, capturedApplies.size)
        val secondReq = capturedApplies[1]
        assertEquals(key1, secondReq.idempotencyKeyHeader)
        assertNull(secondReq.cookieHeader)
        val body2 = JSONObject(secondReq.bodyText)
        assertEquals(setOf("applicant_name", "applicant_phone", "idempotency_key"), body2.keys().asSequence().toSet())
        assertEquals(key1, body2.getString("idempotency_key"))
    }
}

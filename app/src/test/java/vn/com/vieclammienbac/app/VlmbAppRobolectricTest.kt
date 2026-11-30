package vn.com.vieclammienbac.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasAnyAncestor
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
import vn.com.vieclammienbac.app.ui.screens.VlmbAttendanceDateUtils
import vn.com.vieclammienbac.app.ui.screens.VlmbDestination
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.LocalVlmbPalette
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
        customerName: String = "Công ty TNHH Luxshare ICT",
        includeShiftRates: Boolean = true
    ): String {
        val day8 = if (includeShiftRates) "\"280000\"" else "null"
        val day11 = if (includeShiftRates) "\"410000\"" else "null"
        val night8 = if (includeShiftRates) "\"340000\"" else "null"
        val night11 = if (includeShiftRates) "\"490000\"" else "null"
        val attBonus = if (includeShiftRates) "\"500000\"" else "null"
        val livAllow = if (includeShiftRates) "\"300000\"" else "null"
        val ppeDetails = if (includeShiftRates) "\"Đồng phục phòng sạch\"" else "null"
        return """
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
                "attendance_bonus_vnd": $attBonus,
                "attendance_bonus_conditions": null,
                "living_allowance_vnd": $livAllow,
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
                "day_shift_8h_vnd": $day8,
                "day_shift_11h_vnd": $day11,
                "night_shift_8h_vnd": $night8,
                "night_shift_11h_vnd": $night11,
                "sunday_day_11h_vnd": null,
                "sunday_night_11h_vnd": null,
                "holiday_day_11h_vnd": null,
                "holiday_night_11h_vnd": null,
                "ppe_provided": true,
                "ppe_details": $ppeDetails,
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
    }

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
    fun appShell_launchesOnJobsTab_keepsHRPartnerHeaderAndNavigatesFiveTabs() {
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

        assertEquals(
            listOf(
                "jobs" to "Việc làm",
                "payroll" to "Bảng lương",
                "attendance" to "Chấm Công",
                "about" to "Về HRP",
                "account" to "Tài khoản"
            ),
            VlmbDestination.entries.map { it.route to it.label }
        )

        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_card_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Fixed header with HRPartner badge & vieclammienbac.com.vn subtitle (no NLĐ badge)
        composeTestRule.onNodeWithTag("vlmb_fixed_topbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_brand_title", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_brand_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("HRPartner", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("NLĐ", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("vieclammienbac.com.vn", useUnmergedTree = true).assertIsDisplayed()

        // Search input & filter button side-by-side; sort button removed
        composeTestRule.onNodeWithTag("public_jobs_sort_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mới cập nhật", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_jobs_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_filter_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lọc", useUnmergedTree = true).assertIsDisplayed()

        // Job card sequential index #1 and highlighted job description
        composeTestRule.onNodeWithTag("public_job_card_$slug").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_index_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("#1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_description_$slug", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Lắp ráp linh kiện điện tử phòng sạch", useUnmergedTree = true)
            .assertIsDisplayed()

        // All 5 footer tabs present with exact labels
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_jobs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_payroll").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_attendance").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_about").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_account").assertIsDisplayed()
        composeTestRule.onNodeWithText("Việc làm", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Bảng lương", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Chấm Công", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Về HRP", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Tài khoản", useUnmergedTree = true).assertIsDisplayed()

        // Tab 2: Bảng lương
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_payroll").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlmb_payroll_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bảng lương & Ứng lương NLĐ", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Sắp ra mắt", useUnmergedTree = true).assertIsDisplayed()

        // Tab 3: Chấm Công
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_attendance").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("vlmb_attendance_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_live_digital_clock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_week_strip").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_daily_history_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_checkin_preview_button")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("attendance_phase2_notice_card")
            .performScrollTo()
            .assertIsDisplayed()

        val todayIso = VlmbAttendanceDateUtils.todayIsoVietnam()
        val mondayIso = VlmbAttendanceDateUtils.mondayOfWeek(todayIso, todayIso)
        val otherDayIso = if (todayIso == mondayIso) {
            VlmbAttendanceDateUtils.addDays(mondayIso, 1)
        } else {
            mondayIso
        }
        composeTestRule.onNodeWithTag("attendance_week_strip_day_$otherDayIso")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(
            VlmbAttendanceDateUtils.formatVietnameseWeekdayAndDate(otherDayIso),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNodeWithTag("attendance_week_strip_today_chip").performClick()
        composeTestRule.waitForIdle()

        // Tab 4: Về HRP (merged with Contact channels: Website, Zalo OA, Fanpage Facebook, Hotlines, Map)
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_about").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("public_about_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("CÔNG TY TNHH HRP VIỆT NAM", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("MST: 2500754513", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("0211 2216999", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("0964 984 866", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("https://vieclammienbac.com.vn", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_contact_zalo_oa").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Zalo OA Việc làm Miền Bắc", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_contact_facebook").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Fanpage Facebook", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_contact_map").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("HRP Việt Nam – Kết nối doanh nghiệp và người lao động", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Tab 5: Tài khoản
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_account").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("worker_account_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("HRPartner", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun themePicker_defaultsToHrPartnerOrangeAndSwitchesFromHeaderAndAccount() {
        val server = MockWebServer().apply { start() }
        serversToClose.add(server)
        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))

        var activeThemeId by mutableStateOf(DEFAULT_VLMB_THEME_ID)
        var observedPrimaryColor: Color? = null
        var observedPaletteId: String? = null

        composeTestRule.setContent {
            VlmbTheme(themeId = activeThemeId, darkTheme = false) {
                observedPaletteId = LocalVlmbPalette.current.id
                observedPrimaryColor = LocalVlmbPalette.current.lightPrimary
                VlmbAppShell(
                    portalService = service,
                    selectedThemeId = activeThemeId,
                    onSelectTheme = { activeThemeId = it },
                    workerLoginEnabled = false,
                    initialDestination = VlmbDestination.ACCOUNT
                )
            }
        }
        composeTestRule.waitForIdle()

        // Default theme is HRPartner Orange (#EA580C)
        assertEquals("hr-partner", observedPaletteId)
        assertEquals(Color(0xFFEA580C), observedPrimaryColor)
        composeTestRule.onNodeWithTag("account_active_theme_label", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Đang dùng: HRPartner (HRP Brand Orange)", useUnmergedTree = true)
            .assertIsDisplayed()

        // Switch via header palette dialog
        composeTestRule.onNodeWithTag("topbar_theme_picker_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("theme_picker_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("header_theme_row_indigo-corporate").performClick()
        composeTestRule.waitForIdle()

        assertEquals("indigo-corporate", activeThemeId)
        assertEquals("indigo-corporate", observedPaletteId)
        assertEquals(Color(0xFF333F99), observedPrimaryColor)

        // Switch via Account color dots
        composeTestRule.onNodeWithTag("account_theme_emerald-growth").performClick()
        composeTestRule.waitForIdle()

        assertEquals("emerald-growth", activeThemeId)
        assertEquals("emerald-growth", observedPaletteId)
        assertEquals(Color(0xFF047857), observedPrimaryColor)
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
        composeTestRule.onNodeWithTag("account_theme_section").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chấm công tại dự án tích điểm thưởng", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Lịch sử làm việc", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Lịch sử ứng lương", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNode(
            hasText("Bảng lương") and hasAnyAncestor(hasTestTag("worker_account_screen")),
            useUnmergedTree = true
        )
            .performScrollTo()
            .assertIsDisplayed()

        // No dead login button, and strictly NO internal role selector (HRP / Vendor-CTV / NLĐ)
        composeTestRule.onNodeWithTag("worker_login_submit_button").assertDoesNotExist()
        composeTestRule.onNodeWithText("Vendor", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("CTV", substring = true, useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Nhân sự HRP", substring = true, useUnmergedTree = true).assertDoesNotExist()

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

        composeTestRule.onNodeWithTag("worker_login_identifier_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_login_password_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("worker_login_submit_button").performScrollTo().assertIsDisplayed()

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
    fun jobDetailDialog_hidesUnprovidedFieldsAndShiftBlockWhenEmpty_andShowsFixedFooter() {
        val briefId = "11111111-1111-4111-8111-111111111111"
        val slug = "cong-ty-tnhh-luxshare-ict-$briefId"
        val sparseItemJson = sampleJobItemJson(briefId = briefId, includeShiftRates = false)

        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val path = request.path.orEmpty()
                return when {
                    path.startsWith("/api/public/jobs?") -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(listEnvelopeJson(sparseItemJson))
                    path == "/api/public/jobs/$slug" -> MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Type", "application/json")
                        .setBody(
                            """
                            {
                              "schema_version": 1,
                              "data": {
                                "match_status": "FOUND_CANONICAL",
                                "canonical_slug": "$slug",
                                "item": $sparseItemJson,
                                "related_items": []
                              }
                            }
                            """.trimIndent()
                        )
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
            composeTestRule.onAllNodes(hasTestTag("public_job_detail_btn_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("public_job_detail_btn_$slug").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_detail_hero_card"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Redesigned blocks & fixed footer visible
        composeTestRule.onNodeWithTag("public_job_detail_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_detail_hero_card").assertIsDisplayed()
        composeTestRule.onNodeWithText("Thu nhập TB: 9.500.000 đ – 14.000.000 đ", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Lương cơ bản: 8.500.000 đ", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_detail_bottom_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_detail_quick_apply_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_detail_description", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Mô tả công việc", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Shift rates card hidden completely when all shift rate fields are null
        composeTestRule.onNodeWithTag("public_job_detail_shift_rates_card").assertDoesNotExist()

        // Clean data rule: NEVER display "Chưa cung cấp" anywhere inside the detail popup
        composeTestRule.onNodeWithText("Chưa cung cấp", substring = true, useUnmergedTree = true)
            .assertDoesNotExist()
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
        composeTestRule.onNodeWithTag("quick_apply_close_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quick_apply_submit_button").assertIsDisplayed()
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

    @Test
    @Config(sdk = [36], qualifiers = "w390dp-h780dp")
    fun filterDialog_rendersWithinPhoneViewportWithFixedFooterAndAppliesFilters() {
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
                VlmbAppShell(portalService = service)
            }
        }

        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            ShadowLooper.idleMainLooper()
            composeTestRule.onAllNodes(hasTestTag("public_job_card_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("public_jobs_filter_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("public_jobs_filter_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_filter_reset").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_filter_cancel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_filter_apply").assertIsDisplayed()

        composeTestRule.onNodeWithTag("public_jobs_filter_province_BG").performClick()
        composeTestRule.onNodeWithTag("public_jobs_filter_apply").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("public_jobs_filter_dialog").assertDoesNotExist()
        composeTestRule.onNodeWithText("Lọc (1)", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_clear_filters").assertIsDisplayed()
    }
}

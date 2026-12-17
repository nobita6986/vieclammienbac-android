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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PortalRouteGuard
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.ui.screens.VlmbAppShell
import vn.com.vieclammienbac.app.ui.screens.VlmbAttendanceDateUtils
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.LocalVlmbPalette
import vn.com.vieclammienbac.app.ui.theme.VlmbTheme
import java.net.InetAddress

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w480dp-h1400dp")
class VlmbAppRobolectricTest {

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

    private fun waitUntilOrFail(
        label: String,
        timeoutMillis: Long = 15_000,
        condition: () -> Boolean
    ) {
        val deadline = System.currentTimeMillis() + timeoutMillis
        while (System.currentTimeMillis() < deadline) {
            ShadowLooper.runUiThreadTasksIncludingDelayedTasks()
            composeTestRule.mainClock.advanceTimeByFrame()
            if (condition()) return
            Thread.sleep(25)
        }
        val tree = runCatching {
            composeTestRule.onRoot(useUnmergedTree = true).printToString()
        }.getOrElse { "<tree error: ${it.message}>" }
        throw AssertionError("$label timed out after ${timeoutMillis}ms:\n$tree")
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
    fun appShell_launchesOnJobsTab_keepsHRPartnerHeaderAndNavigatesFourGuestTabs() {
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
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        serversToClose.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar()))
        val service = PublicJobsPortalService(baseUrl = baseUrl, client = httpClient.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme(darkTheme = false) {
                VlmbAppShell(
                    httpClient = httpClient,
                    portalService = service
                )
            }
        }

        assertEquals(
            listOf(
                "jobs" to "Việc làm",
                "intro" to "Giới thiệu",
                "contact" to "Liên hệ",
                "login" to "Đăng nhập"
            ),
            PortalRouteGuard.tabsForRole(null).map { it.route to it.label }
        )
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.defaultLandingTab(null))

        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        waitUntilOrFail("guest_public_job_card") {
            composeTestRule.onAllNodes(hasTestTag("public_job_card_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        // Fixed header shows clean Việc làm HRPartner title without cramped badge or theme pill
        composeTestRule.onNodeWithTag("vlmb_fixed_topbar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_brand_title", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Việc làm HRPartner", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("topbar_brand_badge", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("topbar_theme_picker_button").assertDoesNotExist()

        // Search input & filter button side-by-side; sort button removed
        composeTestRule.onNodeWithTag("public_jobs_sort_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("public_jobs_search_input").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_jobs_filter_button").assertIsDisplayed()
        composeTestRule.onNodeWithText("Lọc", useUnmergedTree = true).assertIsDisplayed()

        // Job card sequential index #1 and highlighted job description
        composeTestRule.onNodeWithTag("public_job_card_$slug").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_index_1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("#1", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_job_description_$slug", useUnmergedTree = true).assertIsDisplayed()

        // Guest 4-tab footer navigation
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_jobs").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_intro").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_contact").assertIsDisplayed()
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_login").assertIsDisplayed()

        // Tab 2: Giới thiệu
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_intro").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("public_intro_screen").assertIsDisplayed()
        composeTestRule.onNodeWithText("CÔNG TY TNHH HRP VIỆT NAM", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("HRP Việt Nam – Kết nối doanh nghiệp và người lao động", useUnmergedTree = true)
            .performScrollTo()
            .assertIsDisplayed()

        // Tab 3: Liên hệ
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_contact").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("public_contact_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_contact_zalo_oa").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_contact_facebook").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("public_contact_map").performScrollTo().assertIsDisplayed()

        // Tab 4: Đăng nhập (dual-mode Worker / Vendor-CTV, strictly zero HRP tab)
        composeTestRule.onNodeWithTag("vlmb_bottom_nav_login").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("portal_login_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_type_WORKER").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_type_PARTNER").assertIsDisplayed()
        composeTestRule.onNodeWithTag("login_type_HRP").assertDoesNotExist()
    }

    @Test
    fun themePicker_defaultsToHrPartnerOrangeAndSwitchesFromHeader() {
        val server = MockWebServer().apply { start(InetAddress.getByName("127.0.0.1"), 0) }
        serversToClose.add(server)
        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar()))
        val service = PublicJobsPortalService(baseUrl = baseUrl, client = httpClient.okHttpClient)

        var activeThemeId by mutableStateOf(DEFAULT_VLMB_THEME_ID)
        var observedPrimaryColor: Color? = null
        var observedPaletteId: String? = null

        composeTestRule.setContent {
            VlmbTheme(themeId = activeThemeId, darkTheme = false) {
                observedPaletteId = LocalVlmbPalette.current.id
                observedPrimaryColor = LocalVlmbPalette.current.lightPrimary
                VlmbAppShell(
                    httpClient = httpClient,
                    portalService = service,
                    selectedThemeId = activeThemeId,
                    onSelectTheme = { activeThemeId = it },
                    initialTab = PortalAppTab.INTRO
                )
            }
        }
        composeTestRule.waitForIdle()

        assertEquals("hr-partner", observedPaletteId)
        assertEquals(Color(0xFFEA580C), observedPrimaryColor)
        composeTestRule.onNodeWithTag("topbar_theme_picker_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("intro_theme_dot_indigo-corporate")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("indigo-corporate", activeThemeId)
        assertEquals("indigo-corporate", observedPaletteId)
        assertEquals(Color(0xFF333F99), observedPrimaryColor)

        composeTestRule.onNodeWithTag("intro_theme_dot_emerald-growth")
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        assertEquals("emerald-growth", activeThemeId)
        assertEquals("emerald-growth", observedPaletteId)
        assertEquals(Color(0xFF047857), observedPrimaryColor)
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
                    path == "/api/public/jobs/$slug?include_contact=true" -> MockResponse()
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
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        serversToClose.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar()))
        val service = PublicJobsPortalService(baseUrl = baseUrl, client = httpClient.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme(darkTheme = false) {
                VlmbAppShell(httpClient = httpClient, portalService = service)
            }
        }

        waitUntilOrFail("public_job_detail_btn") {
            composeTestRule.onAllNodes(hasTestTag("public_job_detail_btn_$slug"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("public_job_detail_btn_$slug").performClick()
        waitUntilOrFail("public_job_detail_hero_card") {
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
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        serversToClose.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar()))
        val service = PublicJobsPortalService(baseUrl = baseUrl, client = httpClient.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme(darkTheme = false) {
                VlmbAppShell(httpClient = httpClient, portalService = service)
            }
        }

        waitUntilOrFail("public_job_quick_apply") {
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
        waitUntilOrFail("quick_apply_success_card") {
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
        waitUntilOrFail("quick_apply_idempotent_replay") {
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
        server.start(InetAddress.getByName("127.0.0.1"), 0)
        serversToClose.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = trackClient(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar()))
        val service = PublicJobsPortalService(baseUrl = baseUrl, client = httpClient.okHttpClient)

        composeTestRule.setContent {
            VlmbTheme(darkTheme = false) {
                VlmbAppShell(httpClient = httpClient, portalService = service)
            }
        }

        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        waitUntilOrFail("guest_public_job_card") {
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

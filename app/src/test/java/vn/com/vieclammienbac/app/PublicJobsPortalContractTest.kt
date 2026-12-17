package vn.com.vieclammienbac.app

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import kotlinx.coroutines.runBlocking
import okhttp3.CookieJar
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import vn.com.vieclammienbac.app.data.HrpCompanyProfileData
import vn.com.vieclammienbac.app.data.PartnerAccountInfo
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalRouteGuard
import vn.com.vieclammienbac.app.data.PublicJobsApiException
import vn.com.vieclammienbac.app.data.PublicJobsContract
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.PublicJobsQuery
import vn.com.vieclammienbac.app.data.WorkerAccountInfo
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.VlmbThemes
import androidx.compose.ui.graphics.Color

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PublicJobsPortalContractTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    private fun sampleJobJson(
        briefId: String = "11111111-1111-4111-8111-111111111111",
        slugPrefix: String = "cong-ty-tnhh-luxshare-ict",
        customerName: String = "Công ty TNHH Luxshare ICT",
        provinceCode: String = "BG",
        provinceName: String = "Bắc Giang",
        industrialParkCode: String = "BG_QUANG_CHAU",
        industrialParkName: String = "KCN Quang Châu",
        salaryAdvanceAvailable: Boolean = true,
        extraRootKeyValue: Pair<String, Any>? = null,
        extraGeneralKeyValue: Pair<String, Any>? = null
    ): String {
        val publicSlug = "$slugPrefix-$briefId"
        val extraRoot = extraRootKeyValue?.let { (k, v) ->
            val rendered = if (v is String) "\"$v\"" else v.toString()
            """, "$k": $rendered"""
        }.orEmpty()
        val extraGeneral = extraGeneralKeyValue?.let { (k, v) ->
            val rendered = if (v is String) "\"$v\"" else v.toString()
            """, "$k": $rendered"""
        }.orEmpty()
        val advAmount = if (salaryAdvanceAvailable) "\"1000000\"" else "null"
        val advSchedule = if (salaryAdvanceAvailable) "\"Thứ 6 hàng tuần\"" else "null"

        return """
            {
              "id": "$briefId",
              "brief_id": "$briefId",
              "public_slug": "$publicSlug",
              "version": 3,
              "published_at": "2026-11-28T08:00:00Z",
              "updated_at": "2026-11-29T10:15:00Z",
              "location": {
                "province_code": "$provinceCode",
                "province_name": "$provinceName",
                "industrial_park_code": "$industrialParkCode",
                "industrial_park_name": "$industrialParkName"
              },
              "general": {
                "customer_name": "$customerName",
                "investment_origin": "Trung Quốc",
                "manufacturing_industry": "Linh kiện điện tử",
                "job_description": "Lắp ráp và kiểm tra ngoại quan linh kiện",
                "environment_types": ["CLEAN_ROOM", "NORMAL_ROOM"],
                "work_postures": ["SITTING", "STANDING"],
                "shift_pattern": "TWO_SHIFTS",
                "shift_details": "Ca ngày 08:00-20:00, ca đêm 20:00-08:00",
                "labor_types": [
                  {"labor_type_key": "THOI_VU", "display_name": "Thời vụ"},
                  {"labor_type_key": "CHINH_THUC", "display_name": "Chính thức"}
                ],
                "supply_schedule_text": "Phỏng vấn hàng ngày",
                "expected_headcount": 120$extraGeneral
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
                "entry_assessment_text": "Test thị lực cơ bản",
                "other_requirements_text": "Chăm chỉ, chịu khó"
              },
              "compensation": {
                "base_salary_vnd": "8500000",
                "base_salary_conditions": "Đủ 26 công/tháng",
                "attendance_bonus_vnd": "500000",
                "attendance_bonus_conditions": "Không nghỉ không phép",
                "living_allowance_vnd": "300000",
                "living_allowance_conditions": "Hỗ trợ nhà trọ",
                "seniority_allowance_vnd": "200000",
                "seniority_allowance_conditions": "Từ tháng thứ 3",
                "eyesight_allowance_vnd": "200000",
                "eyesight_allowance_conditions": "Bộ phận kính hiển vi",
                "other_allowance_text": "Phụ cấp phòng sạch 300.000 đ",
                "average_income_min_vnd": "9500000",
                "average_income_max_vnd": "14500000",
                "salary_payment_schedule": "Ngày 15 hàng tháng",
                "salary_advance_available": $salaryAdvanceAvailable,
                "salary_advance_amount_vnd": $advAmount,
                "salary_advance_schedule": $advSchedule,
                "weekly_salary_available": false,
                "weekly_salary_payment_schedule": null,
                "day_shift_8h_vnd": "280000",
                "day_shift_11h_vnd": "410000",
                "night_shift_8h_vnd": "340000",
                "night_shift_11h_vnd": "490000",
                "sunday_day_11h_vnd": "580000",
                "sunday_night_11h_vnd": "660000",
                "holiday_day_11h_vnd": "850000",
                "holiday_night_11h_vnd": "950000",
                "ppe_provided": true,
                "ppe_details": "Áo phòng sạch, giày chống tĩnh điện",
                "other_benefits": "Thưởng lễ tết theo quy định"
              },
              "documents": {
                "require_original_cccd_and_copy": true,
                "require_certified_resume": false,
                "require_health_certificate_within_6_months": true,
                "require_photo_3x4": true,
                "require_degree_or_certificate": false,
                "require_social_insurance_book": false,
                "require_other_documents": true,
                "other_documents_text": "Bút bi xanh"
              }$extraRoot
            }
        """.trimIndent()
    }

    private fun listEnvelopeJson(
        itemsJson: String,
        page: Int = 1,
        pageSize: Int = 12,
        totalCount: Int = 1,
        totalPages: Int = 1,
        totalPublishedCount: Int = 18
    ): String = """
        {
          "schema_version": 1,
          "data": {
            "items": [$itemsJson],
            "pagination": {
              "page": $page,
              "page_size": $pageSize,
              "total_count": $totalCount,
              "total_pages": $totalPages
            },
            "facets": {
              "total_published_count": $totalPublishedCount,
              "provinces": [
                {"province_code": "BG", "display_name": "Bắc Giang", "job_count": 10},
                {"province_code": "VP", "display_name": "Vĩnh Phúc", "job_count": 8}
              ],
              "industrial_parks": [
                {"industrial_park_code": "BG_QUANG_CHAU", "province_code": "BG", "display_name": "KCN Quang Châu", "job_count": 6},
                {"industrial_park_code": "VP_BA_THIEN_1", "province_code": "VP", "display_name": "KCN Bá Thiện 1", "job_count": 8}
              ],
              "labor_types": [
                {"labor_type_key": "THOI_VU", "display_name": "Thời vụ", "job_count": 12},
                {"labor_type_key": "CHINH_THUC", "display_name": "Chính thức", "job_count": 6}
              ]
            }
          }
        }
    """.trimIndent()

    @Test
    fun buildListPath_formatsAllQueryParametersAndClampsBounds() {
        assertEquals(
            "/api/public/jobs?page=1&page_size=12&sort=updated_desc&include_contact=true",
            PublicJobsContract.buildListPath()
        )
        assertEquals(
            "/api/public/jobs/luxshare-bac-giang?include_contact=true",
            PublicJobsContract.buildDetailPath("luxshare-bac-giang")
        )

        val longQuery = "a".repeat(150)
        val fullPath = PublicJobsContract.buildListPath(
            PublicJobsQuery(
                q = "  $longQuery  ",
                provinceCode = "BG",
                industrialParkCode = "BG_QUANG_CHAU",
                laborTypeKey = "THOI_VU",
                shiftPattern = "TWO_SHIFTS",
                genderRequirement = "ANY",
                salaryAdvanceAvailable = true,
                sort = PublicJobsContract.SORT_PUBLISHED_DESC,
                page = 0,
                pageSize = 99
            )
        )
        assertTrue(fullPath.startsWith("/api/public/jobs?"))
        assertTrue(fullPath.contains("page=1"))
        assertTrue(fullPath.contains("page_size=50"))
        assertTrue(fullPath.contains("sort=published_desc"))
        assertTrue(fullPath.contains("include_contact=true"))
        assertTrue(fullPath.contains("q=${"a".repeat(120)}"))
        assertTrue(fullPath.contains("province_code=BG"))
        assertTrue(fullPath.contains("industrial_park_code=BG_QUANG_CHAU"))
        assertTrue(fullPath.contains("labor_type_key=THOI_VU"))
        assertTrue(fullPath.contains("shift_pattern=TWO_SHIFTS"))
        assertTrue(fullPath.contains("gender_requirement=ANY"))
        assertTrue(fullPath.contains("salary_advance_available=true"))
    }

    @Test
    fun parseListEnvelope_andFetchPublicJobs_parsesItemsPaginationAndFacets() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(listEnvelopeJson(sampleJobJson()))
        )

        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))
        val result = service.fetchPublicJobs(
            PublicJobsQuery(
                q = "Luxshare",
                provinceCode = "BG",
                industrialParkCode = "BG_QUANG_CHAU",
                laborTypeKey = "THOI_VU",
                shiftPattern = "TWO_SHIFTS",
                genderRequirement = "ANY",
                salaryAdvanceAvailable = true,
                sort = PublicJobsContract.SORT_PUBLISHED_DESC,
                page = 2,
                pageSize = 20
            )
        )

        val recorded = server.takeRequest()
        assertEquals("GET", recorded.method)
        val requestPath = recorded.path.orEmpty()
        assertTrue(requestPath.startsWith("/api/public/jobs?"))
        assertTrue(requestPath.contains("include_contact=true"))
        assertTrue(requestPath.contains("q=Luxshare"))
        assertTrue(requestPath.contains("province_code=BG"))
        assertTrue(requestPath.contains("industrial_park_code=BG_QUANG_CHAU"))
        assertTrue(requestPath.contains("labor_type_key=THOI_VU"))
        assertTrue(requestPath.contains("shift_pattern=TWO_SHIFTS"))
        assertTrue(requestPath.contains("gender_requirement=ANY"))
        assertTrue(requestPath.contains("salary_advance_available=true"))
        assertTrue(requestPath.contains("sort=published_desc"))
        assertTrue(requestPath.contains("page=2"))
        assertTrue(requestPath.contains("page_size=20"))

        assertEquals(1, result.items.size)
        val item = result.items.single()
        assertEquals("11111111-1111-4111-8111-111111111111", item.id)
        assertEquals("cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111", item.publicSlug)
        assertEquals("BG", item.location.provinceCode)
        assertEquals("BG_QUANG_CHAU", item.location.industrialParkCode)
        assertEquals("Nam / Nữ", item.candidate.genderLabel)

        assertEquals(1, result.pagination.page)
        assertEquals(12, result.pagination.pageSize)
        assertEquals(1, result.pagination.totalCount)
        assertEquals(1, result.pagination.totalPages)

        assertEquals(18, result.facets.totalPublishedCount)
        assertEquals(2, result.facets.provinces.size)
        assertEquals("BG", result.facets.provinces[0].provinceCode)
        assertEquals(10, result.facets.provinces[0].jobCount)
        assertEquals(2, result.facets.industrialParks.size)
        assertEquals("VP_BA_THIEN_1", result.facets.industrialParks[1].industrialParkCode)
        assertEquals("VP", result.facets.industrialParks[1].provinceCode)
        assertEquals(2, result.facets.laborTypes.size)
        assertEquals("THOI_VU", result.facets.laborTypes[0].laborTypeKey)

        val card = PublicJobsContract.toCardViewModel(item)
        assertEquals("Bắc Giang · KCN Quang Châu", card.locationDisplay)
        assertEquals("Nam / Nữ · Độ tuổi: 18 – 40 tuổi", card.genderAndAgeDisplay)
        assertEquals("LCB: 8.500.000 đ · Thu nhập: 9.500.000 đ – 14.500.000 đ", card.baseSalaryAndIncomeDisplay)
        assertTrue(card.salaryAdvanceAvailable)
    }

    @Test
    fun parseListEnvelope_rejectsForbiddenInternalKeysFailClosed() {
        val forbiddenRootPayloads = listOf(
            "project" to """{"project_id":"PRJ_1","display_name":"Internal"}""",
            "allowed_actions" to """{"can_edit":true,"can_withdraw":false}"""
        )
        for ((key, rawJsonValue) in forbiddenRootPayloads) {
            val itemJson = sampleJobJson().dropLast(1) + """, "$key": $rawJsonValue }"""
            val root = JSONObject(listEnvelopeJson(itemJson))
            try {
                PublicJobsContract.parseListEnvelope(root)
                fail("Expected fail-closed rejection when forbidden root key '$key' is present")
            } catch (e: PublicJobsApiException) {
                assertEquals("PUBLIC_JOBS_FORBIDDEN_INTERNAL_FIELDS", e.backendCode)
            }
        }

        val forbiddenGeneralKeys = listOf(
            "manager_name" to "Nguyễn Quản Lý",
            "manager_phone" to "0988111222"
        )
        for ((key, value) in forbiddenGeneralKeys) {
            val itemJson = sampleJobJson(extraGeneralKeyValue = key to value)
            val root = JSONObject(listEnvelopeJson(itemJson))
            try {
                PublicJobsContract.parseListEnvelope(root)
                fail("Expected fail-closed rejection when forbidden general key '$key' is present")
            } catch (e: PublicJobsApiException) {
                assertEquals("PUBLIC_JOBS_FORBIDDEN_INTERNAL_FIELDS", e.backendCode)
            }
        }
    }

    @Test
    fun parseDetailEnvelope_handlesCanonicalAndAliasAndMaxThreeRelatedAndBuildsDetailViewModel() = runBlocking {
        val canonicalId = "22222222-2222-4222-8222-222222222222"
        val rel1Id = "33333333-3333-4333-8333-333333333333"
        val rel2Id = "44444444-4444-4444-8444-444444444444"
        val rel3Id = "55555555-5555-4555-8555-555555555555"
        val rel4Id = "66666666-6666-4666-8666-666666666666"

        val mainItem = sampleJobJson(briefId = canonicalId, slugPrefix = "foxconn-bac-giang", customerName = "Foxconn Bắc Giang")
        val canonicalSlug = "foxconn-bac-giang-$canonicalId"
        val rel1 = sampleJobJson(briefId = rel1Id, slugPrefix = "rel-one", customerName = "Related 1")
        val rel2 = sampleJobJson(briefId = rel2Id, slugPrefix = "rel-two", customerName = "Related 2")
        val rel3 = sampleJobJson(briefId = rel3Id, slugPrefix = "rel-three", customerName = "Related 3")
        val rel4 = sampleJobJson(briefId = rel4Id, slugPrefix = "rel-four", customerName = "Related 4")

        val canonicalJson = """
            {
              "schema_version": 1,
              "data": {
                "match_status": "FOUND_CANONICAL",
                "canonical_slug": "$canonicalSlug",
                "item": $mainItem,
                "related_items": [$rel1, $rel2, $rel3]
              }
            }
        """.trimIndent()
        val aliasJson = """
            {
              "schema_version": 1,
              "data": {
                "match_status": "FOUND_ALIAS",
                "canonical_slug": "$canonicalSlug",
                "item": $mainItem,
                "related_items": [$rel1]
              }
            }
        """.trimIndent()

        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(canonicalJson))
        server.enqueue(MockResponse().setResponseCode(200).setHeader("Content-Type", "application/json").setBody(aliasJson))

        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))
        val canonicalResult = service.fetchPublicJobDetail(canonicalSlug)
        assertEquals("/api/public/jobs/$canonicalSlug?include_contact=true", server.takeRequest().path)
        assertEquals(PublicJobsContract.MATCH_STATUS_FOUND_CANONICAL, canonicalResult.matchStatus)
        assertEquals(canonicalSlug, canonicalResult.canonicalSlug)
        assertEquals(3, canonicalResult.relatedItems.size)
        assertEquals("Related 3", canonicalResult.relatedItems[2].general.customerName)

        val detailVm = PublicJobsContract.toDetailViewModel(canonicalResult.item)
        assertEquals("Foxconn Bắc Giang", detailVm.general.customerNameDisplay)
        assertEquals("Bắc Giang · KCN Quang Châu", detailVm.general.locationDisplay)
        assertEquals("Phòng sạch, Phòng thường", detailVm.general.environmentTypesDisplay)
        assertEquals("Ngồi, Đứng", detailVm.general.workPosturesDisplay)
        assertEquals("Hai ca", detailVm.general.shiftPatternDisplay)
        assertEquals("Nam / Nữ", detailVm.candidate.genderDisplay)
        assertEquals("18 – 40 tuổi", detailVm.candidate.ageRangeDisplay)
        assertEquals("8.500.000 đ", detailVm.compensation.baseSalaryVndDisplay)
        assertEquals("9.500.000 đ – 14.500.000 đ", detailVm.compensation.incomeRangeDisplay)
        assertEquals("Có yêu cầu", detailVm.documents.requireOriginalCccdAndCopyDisplay)
        assertEquals("Bút bi xanh", detailVm.documents.otherDocumentsTextDisplay)

        val aliasResult = service.fetchPublicJobDetail("old-alias-slug-$canonicalId")
        assertEquals(PublicJobsContract.MATCH_STATUS_FOUND_ALIAS, aliasResult.matchStatus)
        assertEquals(canonicalSlug, aliasResult.canonicalSlug)
        assertEquals(canonicalSlug, aliasResult.item.publicSlug)
        assertEquals(1, aliasResult.relatedItems.size)

        val tooManyRelated = JSONObject(
            """
            {
              "schema_version": 1,
              "data": {
                "match_status": "FOUND_CANONICAL",
                "canonical_slug": "$canonicalSlug",
                "item": $mainItem,
                "related_items": [$rel1, $rel2, $rel3, $rel4]
              }
            }
            """.trimIndent()
        )
        try {
            PublicJobsContract.parseDetailEnvelope(tooManyRelated)
            fail("Expected related_items > 3 to be rejected")
        } catch (e: PublicJobsApiException) {
            assertEquals("PUBLIC_JOBS_CONTRACT_INVALID", e.backendCode)
        }
    }

    @Test
    fun applicantValidation_normalizesNameAndVietnamPhoneAndRejectsInvalid() {
        assertEquals("Nguyễn Văn A", PublicJobsContract.normalizeApplicantName("  Nguyễn   Văn   A  "))
        assertEquals("An", PublicJobsContract.normalizeApplicantName(" An "))
        assertEquals("A".repeat(120), PublicJobsContract.normalizeApplicantName("A".repeat(120)))
        assertNull(PublicJobsContract.normalizeApplicantName("A"))
        assertNull(PublicJobsContract.normalizeApplicantName("   "))
        assertNull(PublicJobsContract.normalizeApplicantName("A".repeat(121)))
        assertNull(PublicJobsContract.normalizeApplicantName("Nguyễn\nVăn A"))
        assertNull(PublicJobsContract.normalizeApplicantName("Nguyễn\tVăn A"))
        assertNull(PublicJobsContract.normalizeApplicantName("Nguyễn\u0000Văn A"))
        assertNull(PublicJobsContract.normalizeApplicantName("Nguyễn\u007FVăn A"))

        assertEquals("0964984866", PublicJobsContract.normalizeVietnamPhone("+84 964.984-866"))
        assertEquals("02112216999", PublicJobsContract.normalizeVietnamPhone("+84 211.221-6999"))
        assertEquals("0912345678", PublicJobsContract.normalizeVietnamPhone("84912345678"))
        assertEquals("02112216999", PublicJobsContract.normalizeVietnamPhone("0211 221 6999"))
        assertEquals("0912345678", PublicJobsContract.normalizeVietnamPhone("  0912-345.678 "))
        assertNull(PublicJobsContract.normalizeVietnamPhone("+8491234567"))
        assertNull(PublicJobsContract.normalizeVietnamPhone("09123456"))
        assertNull(PublicJobsContract.normalizeVietnamPhone("+1 555 123 4567"))
        assertNull(PublicJobsContract.normalizeVietnamPhone("0912345678\n"))
        assertNull(PublicJobsContract.normalizeVietnamPhone("0912abc678"))
    }

    @Test
    fun quickApply_sendsStrictThreeKeyJsonMatchingIdempotencyHeaderHandlesReplayAndIsolatesCookies() = runBlocking {
        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        val appId = "77777777-7777-4777-8777-777777777777"
        val fixedKey = "12345678-1234-4123-8123-1234567890ab"

        val service = PublicJobsPortalService(
            baseUrl = server.url("/").toString().trimEnd('/')
        )
        assertEquals(CookieJar.NO_COOKIES, service.okHttpClient.cookieJar)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .addHeader("Set-Cookie", "sb-prod-auth-token=leak-jwt; Path=/; HttpOnly")
                .addHeader("Set-Cookie", "mini_bi_sid=leak-sid; Path=/; HttpOnly")
                .setBody(listEnvelopeJson(sampleJobJson()))
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .addHeader("Set-Cookie", "sb-prod-auth-token=leak-jwt-2; Path=/")
                .setBody(
                    """
                    {
                      "schema_version": 1,
                      "data": {
                        "status": "ACCEPTED",
                        "application_id": "$appId",
                        "submitted_at": "2026-11-30T11:00:00Z",
                        "idempotent_replay": false
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "schema_version": 1,
                      "data": {
                        "status": "ACCEPTED",
                        "application_id": "$appId",
                        "submitted_at": "2026-11-30T11:00:00Z",
                        "idempotent_replay": true
                      }
                    }
                    """.trimIndent()
                )
        )

        service.fetchPublicJobs()
        val firstRes = service.submitQuickApply(
            slug = slug,
            applicantName = "  Nguyễn   Văn A ",
            applicantPhone = "+84 964.984-866",
            idempotencyKey = fixedKey
        )
        val replayRes = service.submitQuickApply(
            slug = slug,
            applicantName = "Nguyễn Văn A",
            applicantPhone = "0964984866",
            idempotencyKey = fixedKey
        )

        assertEquals("ACCEPTED", firstRes.status)
        assertEquals(appId, firstRes.applicationId)
        assertFalse(firstRes.idempotentReplay)

        assertEquals("ACCEPTED", replayRes.status)
        assertEquals(appId, replayRes.applicationId)
        assertTrue(replayRes.idempotentReplay)

        val listReq = server.takeRequest()
        val applyReq1 = server.takeRequest()
        val applyReq2 = server.takeRequest()

        assertNull(listReq.getHeader("Cookie"))
        listOf(applyReq1, applyReq2).forEach { req ->
            assertEquals("POST", req.method)
            assertEquals("/api/public/jobs/$slug/apply", req.path)
            assertEquals(fixedKey, req.getHeader("Idempotency-Key"))
            assertFalse(req.getHeader("Origin").isNullOrBlank())
            assertNull(req.getHeader("Cookie"))
            assertNull(req.getHeader("Authorization"))
            val headerNames = req.headers.names().map { it.lowercase() }
            assertFalse(headerNames.any { it.contains("cookie") || it.contains("auth-token") })

            val bodyJson = JSONObject(req.body.readUtf8())
            val keys = bodyJson.keys().asSequence().toSet()
            assertEquals(setOf("applicant_name", "applicant_phone", "idempotency_key"), keys)
            assertEquals("Nguyễn Văn A", bodyJson.getString("applicant_name"))
            assertEquals("0964984866", bodyJson.getString("applicant_phone"))
            assertEquals(fixedKey, bodyJson.getString("idempotency_key"))
        }
    }

    @Test
    fun quickApplyAndList_maps404_422_429_and_503ErrorsCleanly() = runBlocking {
        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))

        server.enqueue(
            MockResponse()
                .setResponseCode(404)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":"APPLICATION_JOB_UNAVAILABLE"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(422)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":"APPLICATION_VALIDATION_FAILED","field":"applicant_phone"}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setHeader("Content-Type", "application/json")
                .setHeader("Retry-After", "45")
                .setBody("""{"code":"RATE_LIMITED","retry_after_seconds":30}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(503)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":"PUBLIC_JOBS_UNAVAILABLE"}""")
        )

        try {
            service.submitQuickApply(slug, "Nguyễn Văn A", "0964984866")
            fail("Expected 404 PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(404, e.statusCode)
            assertEquals("APPLICATION_JOB_UNAVAILABLE", e.backendCode)
        }

        try {
            service.submitQuickApply(slug, "Nguyễn Văn A", "0964984866")
            fail("Expected 422 PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(422, e.statusCode)
            assertEquals("APPLICATION_VALIDATION_FAILED", e.backendCode)
            assertEquals("applicant_phone", e.field)
        }

        try {
            service.submitQuickApply(slug, "Nguyễn Văn A", "0964984866")
            fail("Expected 429 PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(429, e.statusCode)
            assertEquals("RATE_LIMITED", e.backendCode)
            assertEquals(30, e.retryAfterSeconds)
            assertTrue(e.message.contains("30"))
        }

        try {
            service.fetchPublicJobs()
            fail("Expected 503 PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(503, e.statusCode)
            assertEquals("PUBLIC_JOBS_UNAVAILABLE", e.backendCode)
        }

        val headerFallback429 = PublicJobsContract.mapHttpError(
            statusCode = 429,
            bodyStr = """{"code":"RATE_LIMITED"}""",
            retryAfterHeader = "25"
        )
        assertEquals(429, headerFallback429.statusCode)
        assertEquals("RATE_LIMITED", headerFallback429.backendCode)
        assertEquals(25, headerFallback429.retryAfterSeconds)
        assertTrue(headerFallback429.message.contains("25"))
    }

    @Test
    fun companyProfileData_matchesVerbatimHrpFields() {
        val profile = HrpCompanyProfileData.profile
        assertEquals("CÔNG TY TNHH HRP VIỆT NAM", profile.legalName)
        assertEquals("HRP VIET NAM COMPANY LIMITED", profile.englishName)
        assertEquals("HRP Việt Nam", profile.brandName)
        assertEquals("2500754513", profile.taxCode)
        assertEquals("Connecting for Success.", profile.tagline)
        assertEquals(
            "Khu đất DV Tân Ngọc, Thống Nhất, Bắc Kế, Xã Bình Tuyền, Tỉnh Phú Thọ, Việt Nam",
            profile.address
        )
        assertEquals(2, profile.hotlines.size)
        assertEquals("0211 2216999", profile.hotlines[0].display)
        assertEquals("02112216999", profile.hotlines[0].digits)
        assertEquals("tel:02112216999", profile.hotlines[0].telUri)
        assertEquals("0366 060 116", profile.hotlines[1].display)
        assertEquals("0366060116", profile.hotlines[1].digits)
        assertEquals("tel:0366060116", profile.hotlines[1].telUri)
        assertEquals("0366 060 116", HrpCompanyProfileData.BOD_HOTLINE_DISPLAY)
        assertEquals("0366060116", HrpCompanyProfileData.BOD_HOTLINE_DIGITS)
        assertEquals("tel:0366060116", HrpCompanyProfileData.BOD_HOTLINE_TEL)
        assertEquals("nhanluchrp@gmail.com", profile.email)
        assertEquals("mailto:nhanluchrp@gmail.com", profile.emailMailtoUri)
        assertEquals("https://hrpartner.vn", profile.website)
        assertEquals("Zalo OA HRPartner", profile.zaloOaLabel)
        assertEquals("https://zalo.me/513711630796103098", profile.zaloOaUrl)
        assertEquals("Fanpage Facebook", profile.facebookFanpageLabel)
        assertEquals("https://www.facebook.com/profile.php?id=61592484350338", profile.facebookFanpageUrl)
        assertEquals("https://www.google.com/maps?q=21.314035,105.680883", profile.mapExternalUrl)

        assertEquals(
            listOf(
                "Cung ứng và cho thuê lại lao động thời vụ ngắn hạn, dài hạn",
                "Dịch vụ gia công và kiểm tra, phân loại linh kiện điện tử",
                "Dịch vụ giới thiệu lao động, việc làm",
                "Dịch vụ bốc xếp hàng hóa",
                "Dịch vụ đóng gói hàng hóa"
            ),
            profile.services
        )

        assertEquals(2, profile.aboutSections.size)
        assertEquals("HRP Việt Nam – Kết nối doanh nghiệp và người lao động", profile.aboutSections[0].title)
        assertEquals(3, profile.aboutSections[0].paragraphs.size)
        assertEquals("Sàn Việc Làm Miền Bắc", profile.aboutSections[1].title)
        assertEquals(3, profile.aboutSections[1].paragraphs.size)
    }

    @Test
    fun buildConfigAndPhase2Scaffold_matchV1ReleaseDefaults() {
        assertTrue(BuildConfig.WORKER_LOGIN_ENABLED)
        assertTrue(PublicJobsContract.normalizeBaseUrl(BuildConfig.PUBLIC_JOBS_PORTAL_URL).isNotBlank())
        assertTrue(PublicJobsContract.normalizeBaseUrl(BuildConfig.WORKER_API_BASE_URL).isNotBlank())
        assertEquals("vn.com.vieclammienbac.app", BuildConfig.APPLICATION_ID)
        assertTrue(
            "VERSION_NAME must match 1.0.<N>.<DDMMYYYY>, got=${BuildConfig.VERSION_NAME}",
            Regex("""^1\.0\.\d+\.\d{8}$""").matches(BuildConfig.VERSION_NAME)
        )
        assertTrue(
            "VERSION_CODE must be >= 23, got=${BuildConfig.VERSION_CODE}",
            BuildConfig.VERSION_CODE >= 23
        )

        assertEquals("hr-partner", DEFAULT_VLMB_THEME_ID)
        assertEquals(5, VlmbThemes.size)
        assertEquals("hr-partner", VlmbThemes.first().id)
        assertEquals(Color(0xFFEA580C), VlmbThemes.first().lightPrimary)

        val workerActor = PortalActor(
            appUserId = "u-worker",
            displayName = "NLĐ Demo",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val ctvActor = PortalActor(
            appUserId = "u-ctv",
            displayName = "CTV Demo",
            partnerAccount = PartnerAccountInfo("COLLABORATOR", "CTV01", "ACTIVE", false)
        )
        val vendorActor = PortalActor(
            appUserId = "u-vendor",
            displayName = "Vendor Demo",
            partnerAccount = PartnerAccountInfo("VENDOR", "VD01", "ACTIVE", false)
        )

        val guestTabs = PortalRouteGuard.tabsForRole(null)
        val workerTabs = PortalRouteGuard.tabsForRole(workerActor)
        val collaboratorTabs = PortalRouteGuard.tabsForRole(ctvActor)
        val vendorTabs = PortalRouteGuard.tabsForRole(vendorActor)

        assertEquals(
            listOf(PortalAppTab.JOBS, PortalAppTab.INTRO, PortalAppTab.CONTACT, PortalAppTab.LOGIN),
            guestTabs
        )
        assertEquals(
            listOf(
                PortalAppTab.JOBS,
                PortalAppTab.WORKER_PAYROLL,
                PortalAppTab.WORKER_ATTENDANCE,
                PortalAppTab.WORKER_EPISODES,
                PortalAppTab.WORKER_PROFILE
            ),
            workerTabs
        )
        assertEquals(PortalAppTab.WORKER_ATTENDANCE, PortalRouteGuard.defaultLandingTab(workerActor))
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.defaultLandingTab(null))
        assertEquals(PortalAppTab.PARTNER_RECRUITMENT, PortalRouteGuard.defaultLandingTab(vendorActor))
        assertEquals(PortalAppTab.PARTNER_PROFILE, PortalRouteGuard.defaultLandingTab(ctvActor))
        assertEquals(
            listOf(
                PortalAppTab.JOBS,
                PortalAppTab.PARTNER_FINANCE,
                PortalAppTab.PARTNER_PROFILE,
                PortalAppTab.INTRO,
                PortalAppTab.CONTACT
            ),
            collaboratorTabs
        )
        assertFalse(PortalAppTab.PARTNER_RECRUITMENT in collaboratorTabs)
        assertFalse(PortalAppTab.PARTNER_WORKERS in collaboratorTabs)
        assertEquals(
            listOf(
                PortalAppTab.JOBS,
                PortalAppTab.PARTNER_RECRUITMENT,
                PortalAppTab.PARTNER_WORKERS,
                PortalAppTab.PARTNER_FINANCE,
                PortalAppTab.PARTNER_PROFILE
            ),
            vendorTabs
        )
        assertTrue(
            listOf(guestTabs, workerTabs, collaboratorTabs, vendorTabs).all {
                it.firstOrNull() == PortalAppTab.JOBS
            }
        )
    }

    @Test
    fun publicJobsService_autoRetriesGetOnlyAndNeverRetriesApplyPost() = runBlocking {
        val baseUrl = server.url("/").toString().trimEnd('/')
        val service = PublicJobsPortalService(baseUrl = baseUrl)

        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(listEnvelopeJson(sampleJobJson()))
        )

        val listResult = service.fetchPublicJobs()
        assertEquals(1, listResult.items.size)
        val firstGet = server.takeRequest()
        val retryGet = server.takeRequest()
        assertNull(firstGet.getHeader("Connection"))
        assertEquals("close", retryGet.getHeader("Connection"))

        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"application":{"id":"app-1","status":"NEW","created_at":"2026-12-04T02:00:00Z"},"idempotency_replayed":false}""")
        )

        try {
            service.submitQuickApply(
                slug = "cong-ty-abc-11111111-1111-4111-8111-111111111111",
                applicantName = "Nguyễn Văn A",
                applicantPhone = "0366060116"
            )
            fail("Expected POST quick apply not to auto-retry on socket error")
        } catch (e: PublicJobsApiException) {
            assertEquals(0, e.statusCode)
            assertEquals("NETWORK_ERROR", e.backendCode)
        }
        server.takeRequest()
        // Consume queued fallback response safely to prove POST only sent 1 request
        assertEquals(3, server.requestCount)
    }

    @Test
    @Suppress("DEPRECATION")
    fun manifestDeepLinks_acceptOnlyHrPartnerHttpsAndIsolatedVlmbScheme() {
        val app = RuntimeEnvironment.getApplication()
        val pm = app.packageManager
        val mainActivityName = "vn.com.vieclammienbac.app.MainActivity"

        fun matchesMainActivity(uri: String): Boolean {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addCategory(Intent.CATEGORY_BROWSABLE)
                setPackage(app.packageName)
            }
            return pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
                .any { it.activityInfo?.name == mainActivityName }
        }

        assertTrue(matchesMainActivity("https://hrpartner.vn/partner/finance"))
        assertTrue(matchesMainActivity("vlmb://partner/finance"))
        assertFalse("x-ai.click must not be declared in release manifest", matchesMainActivity("https://x-ai.click/partner/finance"))
        assertFalse("vieclammienbac.com.vn must not be declared in release manifest", matchesMainActivity("https://vieclammienbac.com.vn/viec-lam"))
    }

    @Test
    fun parseEnvelopes_tolerateAdditivePublicFields_whileRejectingMissingRequiredAndForbiddenKeys() {
        val canonicalId = "88888888-8888-4888-8888-888888888888"
        val canonicalSlug = "luxshare-bac-giang-$canonicalId"
        val baseJob = JSONObject(sampleJobJson(briefId = canonicalId, slugPrefix = "luxshare-bac-giang"))
        baseJob.put("new_public_badge", "Tuyển gấp")
        baseJob.put("public_meta", JSONObject().put("highlight", true))
        baseJob.getJSONObject("location").put("district_name", "Việt Yên")
        val generalObj = baseJob.getJSONObject("general")
        generalObj.put("welfare_tags", listOf("Ăn trưa miễn phí"))
        generalObj.getJSONArray("labor_types").getJSONObject(0).put("badge_color", "orange")
        baseJob.getJSONObject("candidate").put("preferred_skills", "Linh kiện")
        baseJob.getJSONObject("compensation").put("meal_allowance_vnd", "500000")
        baseJob.getJSONObject("documents").put("digital_cv_supported", true)

        val listRoot = JSONObject(listEnvelopeJson(baseJob.toString())).apply {
            put("extra_root_notice", "ok")
            getJSONObject("data").apply {
                put("extra_data_field", "ok")
                getJSONObject("pagination").put("has_next", false)
                getJSONObject("facets").apply {
                    put("extra_facet_group", "ok")
                    getJSONArray("provinces").getJSONObject(0).put("region", "NORTH")
                    getJSONArray("industrial_parks").getJSONObject(0).put("zone_type", "KCN")
                    getJSONArray("labor_types").getJSONObject(0).put("sort_order", 1)
                }
            }
        }
        val listParsed = PublicJobsContract.parseListEnvelope(listRoot)
        assertEquals(1, listParsed.items.size)
        assertEquals(canonicalId, listParsed.items.single().id)

        val detailRoot = JSONObject(
            """
            {
              "schema_version": 1,
              "extra_envelope": true,
              "data": {
                "match_status": "FOUND_CANONICAL",
                "canonical_slug": "$canonicalSlug",
                "item": $baseJob,
                "related_items": [],
                "extra_detail_hint": "v2"
              }
            }
            """.trimIndent()
        )
        val detailParsed = PublicJobsContract.parseDetailEnvelope(detailRoot)
        assertEquals(canonicalSlug, detailParsed.canonicalSlug)

        // Missing required key still fails contract validation
        val missingRequiredRoot = JSONObject(listEnvelopeJson(sampleJobJson()))
        missingRequiredRoot.getJSONObject("data")
            .getJSONArray("items")
            .getJSONObject(0)
            .getJSONObject("general")
            .remove("customer_name")
        try {
            PublicJobsContract.parseListEnvelope(missingRequiredRoot)
            fail("Expected missing required field customer_name to fail validation")
        } catch (e: PublicJobsApiException) {
            assertEquals("PUBLIC_JOBS_CONTRACT_INVALID", e.backendCode)
        }

        // All 16 forbidden internal keys remain strictly blocked even inside nested additive public objects
        for (forbiddenKey in PublicJobsContract.FORBIDDEN_INTERNAL_KEYS) {
            val dirtyJob = JSONObject(sampleJobJson(briefId = canonicalId, slugPrefix = "luxshare-bac-giang"))
            dirtyJob.put("new_public_nested", JSONObject().put(forbiddenKey, "leak"))
            val dirtyEnvelope = JSONObject(listEnvelopeJson(dirtyJob.toString()))
            try {
                PublicJobsContract.parseListEnvelope(dirtyEnvelope)
                fail("Expected forbidden key '$forbiddenKey' to be rejected fail-closed")
            } catch (e: PublicJobsApiException) {
                assertEquals("PUBLIC_JOBS_FORBIDDEN_INTERNAL_FIELDS", e.backendCode)
            }
        }
    }

    @Test
    fun publicJobsService_attachesVersionHeaders_andMapsMaintenanceModeMessage() = runBlocking {
        val baseUrl = server.url("/").toString().trimEnd('/')
        val service = PublicJobsPortalService(baseUrl = baseUrl)
        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(listEnvelopeJson(sampleJobJson()))
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(503)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":"MAINTENANCE_MODE","message":"Hệ thống đang nâng cấp định kỳ 10 phút."}""")
        )

        service.fetchPublicJobs()
        val getReq = server.takeRequest()
        assertEquals(BuildConfig.VERSION_NAME, getReq.getHeader("X-App-Version"))
        assertEquals(BuildConfig.VERSION_CODE.toString(), getReq.getHeader("X-App-Build"))
        assertEquals("vn.com.vieclammienbac.app", getReq.getHeader("X-App-Id"))

        try {
            service.submitQuickApply(slug, "Nguyễn Văn A", "0366060116")
            fail("Expected 503 MAINTENANCE_MODE PublicJobsApiException")
        } catch (e: PublicJobsApiException) {
            assertEquals(503, e.statusCode)
            assertEquals("MAINTENANCE_MODE", e.backendCode)
            assertEquals("Hệ thống đang nâng cấp định kỳ 10 phút.", e.message)
        }
        val postReq = server.takeRequest()
        assertEquals(BuildConfig.VERSION_NAME, postReq.getHeader("X-App-Version"))
        assertEquals(BuildConfig.VERSION_CODE.toString(), postReq.getHeader("X-App-Build"))
        assertEquals("vn.com.vieclammienbac.app", postReq.getHeader("X-App-Id"))
    }

    @Test
    fun publicJobsContact_parsesPresentAndAbsentFieldsFormatsLabelsAndStillRejectsManagerKeys() {
        val mainId = "11111111-1111-4111-8111-111111111111"
        val relId = "22222222-2222-4222-8222-222222222222"
        val withContact = JSONObject(sampleJobJson(briefId = mainId)).apply {
            put("contact_phone", "0912 345 678")
            put("contact_name", "Nguyễn Văn Hùng")
            put("contact_role", "PROJECT_MANAGER")
        }
        val relWithNulls = JSONObject(sampleJobJson(briefId = relId, slugPrefix = "rel-job")).apply {
            put("contact_phone", JSONObject.NULL)
            put("contact_name", "   ")
            put("contact_role", "POSTER")
        }
        val legacyAbsent = JSONObject(sampleJobJson(briefId = relId, slugPrefix = "legacy-job"))

        val listParsed = PublicJobsContract.parseListEnvelope(
            JSONObject(listEnvelopeJson("$withContact,$legacyAbsent", totalCount = 2))
        )
        val first = listParsed.items[0]
        assertEquals("0912 345 678", first.contactPhone)
        assertEquals("Nguyễn Văn Hùng", first.contactName)
        assertEquals("PROJECT_MANAGER", first.contactRole)

        val card = PublicJobsContract.toCardViewModel(first)
        assertEquals("0912 345 678", card.contactPhone)
        assertEquals("Nguyễn Văn Hùng", card.contactName)
        assertEquals("PROJECT_MANAGER", card.contactRole)

        val second = listParsed.items[1]
        assertNull(second.contactPhone)
        assertNull(second.contactName)
        assertNull(second.contactRole)

        val detailParsed = PublicJobsContract.parseDetailEnvelope(
            JSONObject(
                """
                {
                  "schema_version": 1,
                  "data": {
                    "match_status": "FOUND_CANONICAL",
                    "canonical_slug": "cong-ty-tnhh-luxshare-ict-$mainId",
                    "item": $withContact,
                    "related_items": [$relWithNulls]
                  }
                }
                """.trimIndent()
            )
        )
        val detailVm = PublicJobsContract.toDetailViewModel(detailParsed.item)
        assertEquals("0912 345 678", detailVm.contactPhone)
        assertEquals("Nguyễn Văn Hùng", detailVm.contactName)
        assertEquals("PROJECT_MANAGER", detailVm.contactRole)
        assertNull(detailParsed.relatedItems.single().contactPhone)
        assertNull(detailParsed.relatedItems.single().contactName)
        assertEquals("POSTER", detailParsed.relatedItems.single().contactRole)

        assertEquals("QLDA · Nguyễn Văn Hùng", PublicJobsContract.formatContactLabel("PROJECT_MANAGER", "Nguyễn Văn Hùng"))
        assertEquals("QLDA", PublicJobsContract.formatContactLabel("PROJECT_MANAGER", null))
        assertEquals("Trần Thị Lan", PublicJobsContract.formatContactLabel("POSTER", "Trần Thị Lan"))
        assertEquals("Người đăng tin", PublicJobsContract.formatContactLabel("POSTER", ""))
        assertEquals("Phòng Tuyển dụng", PublicJobsContract.formatContactLabel("CONTACT", "Phòng Tuyển dụng"))
        assertEquals("Liên hệ", PublicJobsContract.formatContactLabel("CONTACT", null))
        assertEquals("Liên hệ", PublicJobsContract.formatContactLabel(null, null))

        // manager_phone & manager_name remain strictly rejected even alongside valid contact_* fields
        for (forbidden in listOf("manager_phone", "manager_name")) {
            val dirty = JSONObject(withContact.toString()).put(forbidden, "0900000000")
            try {
                PublicJobsContract.parseJobItem(dirty)
                fail("Expected $forbidden to remain rejected")
            } catch (e: PublicJobsApiException) {
                assertEquals("PUBLIC_JOBS_FORBIDDEN_INTERNAL_FIELDS", e.backendCode)
            }
        }
        assertTrue("manager_phone" in PublicJobsContract.FORBIDDEN_INTERNAL_KEYS)
        assertTrue("manager_name" in PublicJobsContract.FORBIDDEN_INTERNAL_KEYS)
    }
}

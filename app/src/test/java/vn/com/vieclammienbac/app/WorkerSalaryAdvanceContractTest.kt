package vn.com.vieclammienbac.app

import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.com.vieclammienbac.app.data.CookieCipher
import vn.com.vieclammienbac.app.data.DeepLinkDecision
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PartnerAccountInfo
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PortalRouteGuard
import vn.com.vieclammienbac.app.data.SalaryAdvanceBadgeTone
import vn.com.vieclammienbac.app.data.WorkerAccountInfo
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.data.WorkerSalaryAdvanceItem
import vn.com.vieclammienbac.app.data.WorkerSalaryAdvanceSummary
import vn.com.vieclammienbac.app.ui.components.VlmbImageLightboxTransform
import vn.com.vieclammienbac.app.ui.screens.computeSalaryAdvancePeriodMetrics
import vn.com.vieclammienbac.app.ui.screens.orderedSalaryAdvanceMonths
import vn.com.vieclammienbac.app.ui.screens.resolveDefaultSalaryAdvanceMonth

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkerSalaryAdvanceContractTest {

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

    private fun sampleItem(
        requestState: String = "OPEN",
        isDisbursed: Boolean = false
    ): WorkerSalaryAdvanceItem = WorkerSalaryAdvanceItem(
        requestId = "11111111-1111-4111-8111-111111111111",
        voucherCode = "UL-1A2B3C4D",
        workerEntryId = "22222222-2222-4222-8222-222222222222",
        employeeCode = "NV001",
        projectId = "PROJ_A",
        projectName = "Dự án A",
        requestedAmountVnd = "1500000",
        paymentMethod = "CASH",
        requestState = requestState,
        evidenceReviewState = null,
        isDisbursed = isDisbursed,
        disbursedAt = if (isDisbursed) "2026-12-20T09:30:00.000000Z" else null,
        decidedAt = null,
        createdAt = "2026-12-20T07:15:00.000000Z",
        effectiveDate = "2026-12-20",
        evidencePhotos = emptyList()
    )

    @Test
    fun parseSalaryAdvancesPage_parsesFullLockedContractAndFutureFields() {
        val json = JSONObject(
            """
            {
              "ok": true,
              "worker_account_id": "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa",
              "page": 1,
              "page_size": 25,
              "total": 4,
              "month": null,
              "available_months": ["2026-12", "2026-11", "bad-month", "2026-12"],
              "future_root_flag": true,
              "summary": {
                "total_count": 4,
                "approved_count": 3,
                "approved_amount_vnd": "4500000",
                "disbursed_count": 2,
                "disbursed_amount_vnd": 3000000,
                "pending_count": 1,
                "this_month_amount_vnd": "3000000",
                "future_summary_metric": 99
              },
              "items": [
                {
                  "request_id": "11111111-1111-4111-8111-111111111111",
                  "voucher_code": "UL-1A2B3C4D",
                  "worker_entry_id": "22222222-2222-4222-8222-222222222222",
                  "employee_code": "NV001",
                  "project_id": "PROJ_A",
                  "project_name": "Dự án A",
                  "requested_amount_vnd": "1500000",
                  "payment_method": "CASH",
                  "request_state": "APPROVED",
                  "evidence_review_state": "REVIEWED",
                  "is_disbursed": true,
                  "disbursed_at": "2026-12-20T09:30:00.000000Z",
                  "decided_at": "2026-12-20T08:00:00.000000Z",
                  "created_at": "2026-12-20T07:15:00.000000Z",
                  "effective_date": "2026-12-20",
                  "future_item_field": "ignored",
                  "evidence_photos": [
                    {
                      "version": 2,
                      "evidence_kind": "CASH_HANDOVER_PHOTO",
                      "mime_type": "image/jpeg",
                      "size_bytes": 245120,
                      "uploaded_at": "2026-12-20T09:20:00.000000Z",
                      "preview_url": "/api/worker/salary-advances/11111111-1111-4111-8111-111111111111/evidence/2/preview",
                      "extra_photo_meta": 123
                    },
                    {
                      "version": 1,
                      "evidence_kind": "BANK_TRANSFER_RECEIPT",
                      "mime_type": "image/png",
                      "size_bytes": 120000,
                      "uploaded_at": "2026-12-20T09:10:00.000000Z"
                    }
                  ]
                },
                {
                  "request_id": "33333333-3333-4333-8333-333333333333",
                  "voucher_code": "UL-99887766",
                  "requested_amount_vnd": 2500000,
                  "payment_method": "BANK_TRANSFER",
                  "request_state": "FUTURE_UNKNOWN_STATE",
                  "is_disbursed": false,
                  "created_at": "2026-12-21T07:15:00Z"
                }
              ]
            }
            """.trimIndent()
        )

        val parsed = WorkerPortalService.parseSalaryAdvancesPage(json)
        assertFalse(parsed.featureUnavailable)
        assertEquals("aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa", parsed.workerAccountId)
        assertEquals(1, parsed.page)
        assertEquals(25, parsed.pageSize)
        assertEquals(4, parsed.total)
        assertNull(parsed.month)
        assertEquals(listOf("2026-12", "2026-11"), parsed.availableMonths)

        assertEquals(4, parsed.summary.totalCount)
        assertEquals(3, parsed.summary.approvedCount)
        assertEquals("4500000", parsed.summary.approvedAmountVnd)
        assertEquals(2, parsed.summary.disbursedCount)
        assertEquals("3000000", parsed.summary.disbursedAmountVnd)
        assertEquals(1, parsed.summary.pendingCount)
        assertEquals("3000000", parsed.summary.thisMonthAmountVnd)

        assertEquals(2, parsed.items.size)
        val first = parsed.items[0]
        assertEquals("UL-1A2B3C4D", first.voucherCode)
        assertEquals("1500000", first.requestedAmountVnd)
        assertEquals("CASH", first.paymentMethod)
        assertTrue(first.isDisbursed)
        assertEquals(2, first.evidencePhotos.size)
        assertEquals(1, first.evidencePhotos[0].version)
        assertEquals(
            "/api/worker/salary-advances/11111111-1111-4111-8111-111111111111/evidence/1/preview",
            first.evidencePhotos[0].previewUrl
        )
        assertEquals(2, first.evidencePhotos[1].version)

        val second = parsed.items[1]
        assertEquals("2500000", second.requestedAmountVnd)
        assertEquals("BANK_TRANSFER", second.paymentMethod)
        assertEquals("FUTURE_UNKNOWN_STATE", second.requestState)
        val unknownBadge = WorkerPortalService.resolveSalaryAdvanceStatusBadge(second)
        assertEquals("Đang cập nhật", unknownBadge.label)
        assertEquals(SalaryAdvanceBadgeTone.NEUTRAL, unknownBadge.tone)
    }

    @Test
    fun parseSalaryAdvancesPage_handlesEmptyItemsAndMissingSummary() {
        val json = JSONObject("""{"ok":true,"items":[]}""")
        val parsed = WorkerPortalService.parseSalaryAdvancesPage(json, defaultPage = 2, defaultPageSize = 15)
        assertEquals(2, parsed.page)
        assertEquals(15, parsed.pageSize)
        assertEquals(0, parsed.total)
        assertTrue(parsed.items.isEmpty())
        assertTrue(parsed.availableMonths.isEmpty())
        assertEquals("0", parsed.summary.disbursedAmountVnd)
        assertEquals(0, parsed.summary.pendingCount)
    }

    @Test
    fun buildSalaryAdvancesPath_handlesFiltersClampingAndValidation() {
        assertEquals(
            "/api/worker/salary-advances?page=1&page_size=25",
            WorkerPortalService.buildSalaryAdvancesPath(month = null, page = 1, pageSize = 25)
        )
        assertEquals(
            "/api/worker/salary-advances?page=1&page_size=25",
            WorkerPortalService.buildSalaryAdvancesPath(month = "ALL", page = 1, pageSize = 25)
        )
        assertEquals(
            "/api/worker/salary-advances?page=1&page_size=1",
            WorkerPortalService.buildSalaryAdvancesPath(month = "  all  ", page = 0, pageSize = 0)
        )
        assertEquals(
            "/api/worker/salary-advances?page=1000&page_size=100&month=2026-12",
            WorkerPortalService.buildSalaryAdvancesPath(month = "2026-12", page = 5000, pageSize = 500)
        )

        for (badMonth in listOf("2026-13", "2026-00", "26-12", "2026/12", "../2026-12")) {
            try {
                WorkerPortalService.buildSalaryAdvancesPath(month = badMonth)
                fail("Expected invalid month rejected: $badMonth")
            } catch (e: PortalApiException) {
                assertEquals(400, e.statusCode)
                assertEquals("INVALID_MONTH_FILTER", e.backendCode)
            }
        }
    }

    @Test
    fun buildSalaryAdvanceEvidencePhotoPath_validatesIdAndVersion() {
        assertEquals(
            "/api/worker/salary-advances/11111111-1111-4111-8111-111111111111/evidence/2/preview",
            WorkerPortalService.buildSalaryAdvanceEvidencePhotoPath(
                requestId = "11111111-1111-4111-8111-111111111111",
                version = 2
            )
        )

        for (badId in listOf("", "../etc/passwd", "abc/def", "bad id", "a.b", "id?x=1")) {
            try {
                WorkerPortalService.buildSalaryAdvanceEvidencePhotoPath(badId, 1)
                fail("Expected unsafe requestId rejected: $badId")
            } catch (e: PortalApiException) {
                assertEquals(400, e.statusCode)
                assertEquals("INVALID_PATH_PARAM", e.backendCode)
            }
        }

        for (badVersion in listOf(0, -1, -100)) {
            try {
                WorkerPortalService.buildSalaryAdvanceEvidencePhotoPath("req-1", badVersion)
                fail("Expected invalid version rejected: $badVersion")
            } catch (e: PortalApiException) {
                assertEquals(400, e.statusCode)
                assertEquals("INVALID_EVIDENCE_VERSION", e.backendCode)
            }
        }
    }

    @Test
    fun formattingAndStatusBadgeHelpers_matchVietnameseContract() {
        assertEquals("Tháng 12/2026", WorkerPortalService.formatSalaryAdvanceMonthLabel("2026-12"))
        assertEquals("Tháng 01/2027", WorkerPortalService.formatSalaryAdvanceMonthLabel("2027-01"))
        assertEquals("invalid", WorkerPortalService.formatSalaryAdvanceMonthLabel("invalid"))

        assertEquals("Chuyển khoản", WorkerPortalService.formatSalaryAdvancePaymentMethodVi("BANK_TRANSFER"))
        assertEquals("Tiền mặt", WorkerPortalService.formatSalaryAdvancePaymentMethodVi("CASH"))
        assertEquals("Tiền mặt", WorkerPortalService.formatSalaryAdvancePaymentMethodVi(null))

        assertEquals("Bill chuyển khoản", WorkerPortalService.formatSalaryAdvanceEvidenceKindVi("BANK_TRANSFER_RECEIPT"))
        assertEquals("Ảnh nhận tiền mặt", WorkerPortalService.formatSalaryAdvanceEvidenceKindVi("CASH_HANDOVER_PHOTO"))
        assertEquals("Ảnh nhận tiền mặt", WorkerPortalService.formatSalaryAdvanceEvidenceKindVi(null))

        assertEquals("0 ₫", WorkerPortalService.formatVnd(null))
        assertEquals("0 ₫", WorkerPortalService.formatVnd("0"))
        assertEquals("1.500.000 ₫", WorkerPortalService.formatVnd("1500000"))
        assertEquals("1.500.000 ₫", WorkerPortalService.formatVnd("1500000.00"))
        assertEquals("5.000.000.000 ₫", WorkerPortalService.formatVnd("5000000000"))
        assertEquals("-500.000 ₫", WorkerPortalService.formatVnd("-500000"))
        assertEquals("0 ₫", WorkerPortalService.formatVnd("not-a-number"))

        val disbursed = WorkerPortalService.resolveSalaryAdvanceStatusBadge(sampleItem("APPROVED", isDisbursed = true))
        assertEquals("Đã nhận tiền", disbursed.label)
        assertEquals(SalaryAdvanceBadgeTone.SUCCESS, disbursed.tone)

        val approvedPending = WorkerPortalService.resolveSalaryAdvanceStatusBadge(sampleItem("APPROVED", isDisbursed = false))
        assertEquals("Đã duyệt · Chờ chi", approvedPending.label)
        assertEquals(SalaryAdvanceBadgeTone.INFO, approvedPending.tone)

        val open = WorkerPortalService.resolveSalaryAdvanceStatusBadge(sampleItem("OPEN", isDisbursed = false))
        assertEquals("Đang xử lý", open.label)
        assertEquals(SalaryAdvanceBadgeTone.WARNING, open.tone)

        val needsInfo = WorkerPortalService.resolveSalaryAdvanceStatusBadge(sampleItem("NEEDS_INFO", isDisbursed = false))
        assertEquals("Đang xử lý", needsInfo.label)
        assertEquals(SalaryAdvanceBadgeTone.WARNING, needsInfo.tone)

        val rejected = WorkerPortalService.resolveSalaryAdvanceStatusBadge(sampleItem("REJECTED", isDisbursed = false))
        assertEquals("Không được duyệt", rejected.label)
        assertEquals(SalaryAdvanceBadgeTone.ERROR, rejected.tone)

        val external = WorkerPortalService.resolveSalaryAdvanceStatusBadge(sampleItem("HANDLED_EXTERNALLY", isDisbursed = false))
        assertEquals("Xử lý ngoài hệ thống", external.label)
        assertEquals(SalaryAdvanceBadgeTone.NEUTRAL, external.tone)
    }

    @Test
    fun lightboxTransform_clampZoomRotateAndResetWorkCorrectly() {
        assertEquals(1f, VlmbImageLightboxTransform.clampZoom(0.2f), 0.001f)
        assertEquals(1f, VlmbImageLightboxTransform.clampZoom(Float.NaN), 0.001f)
        assertEquals(1f, VlmbImageLightboxTransform.clampZoom(Float.POSITIVE_INFINITY), 0.001f)
        assertEquals(2.5f, VlmbImageLightboxTransform.clampZoom(2.5f), 0.001f)
        assertEquals(4f, VlmbImageLightboxTransform.clampZoom(9f), 0.001f)

        val initial = VlmbImageLightboxTransform()
        assertFalse(initial.isTransformed)
        assertEquals(100, initial.zoomPercent)

        val r90 = initial.rotate90()
        assertEquals(90, r90.rotationDegrees)
        assertTrue(r90.isTransformed)
        val r180 = r90.rotate90()
        assertEquals(180, r180.rotationDegrees)
        val r270 = r180.rotate90()
        assertEquals(270, r270.rotationDegrees)
        val r0 = r270.rotate90()
        assertEquals(0, r0.rotationDegrees)
        assertEquals(0, VlmbImageLightboxTransform.rotate90Degrees(-90))

        val zoomed = initial.toggleDoubleTapZoom()
        assertEquals(2f, zoomed.scale, 0.001f)
        assertEquals(200, zoomed.zoomPercent)

        val panned = zoomed.panBy(500f, -500f, viewportSize = IntSize(400, 600))
        assertEquals(200f, panned.offsetX, 0.001f)
        assertEquals(-300f, panned.offsetY, 0.001f)

        val capped = panned.zoomBy(10f)
        assertEquals(4f, capped.scale, 0.001f)

        val unzoomed = capped.toggleDoubleTapZoom()
        assertEquals(1f, unzoomed.scale, 0.001f)
        assertEquals(0f, unzoomed.offsetX, 0.001f)
        assertEquals(0f, unzoomed.offsetY, 0.001f)

        val reset = panned.rotate90().reset()
        assertEquals(VlmbImageLightboxTransform(), reset)
    }

    @Test
    fun fetchSalaryAdvances_handlesHttp404GracefullyAndFetchesEvidenceBytes() = runBlocking {
        val server = startServer()
        val expectedPhoto = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0x01, 0x02)

        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"code":"NOT_FOUND"}"""))
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"ok":true,"worker_account_id":"wa-1","page":1,"page_size":25,"total":0,"available_months":[],"items":[]}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "image/jpeg")
                .setBody(Buffer().write(expectedPhoto))
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val unavailable = service.fetchSalaryAdvances(month = "ALL", page = 1, pageSize = 25)
        assertTrue(unavailable.featureUnavailable)
        assertTrue(unavailable.items.isEmpty())
        assertEquals("/api/worker/salary-advances?page=1&page_size=25", server.takeRequest().path)

        val filtered = service.fetchSalaryAdvances(month = "2026-12", page = 1, pageSize = 25)
        assertFalse(filtered.featureUnavailable)
        assertEquals("/api/worker/salary-advances?page=1&page_size=25&month=2026-12", server.takeRequest().path)

        val bytes = service.fetchSalaryAdvanceEvidencePhoto("req-abc_123", 2)
        assertArrayEquals(expectedPhoto, bytes)
        assertEquals(
            "/api/worker/salary-advances/req-abc_123/evidence/2/preview",
            server.takeRequest().path
        )
    }

    @Test
    fun parseSalaryAdvancesPage_skipsEvidencePhotosWithNonPositiveVersion() {
        val json = JSONObject(
            """
            {
              "ok": true,
              "worker_account_id": "wa-1",
              "page": 1,
              "page_size": 25,
              "total": 1,
              "available_months": ["2026-12"],
              "items": [
                {
                  "request_id": "req-1",
                  "voucher_code": "UL-0001",
                  "requested_amount_vnd": "1000000",
                  "payment_method": "CASH",
                  "request_state": "APPROVED",
                  "is_disbursed": true,
                  "evidence_photos": [
                    {"version": 0, "evidence_kind": "CASH_HANDOVER_PHOTO"},
                    {"version": -3, "evidence_kind": "BANK_TRANSFER_RECEIPT"},
                    {"version": 1, "evidence_kind": "CASH_HANDOVER_PHOTO"}
                  ]
                }
              ]
            }
            """.trimIndent()
        )
        val parsed = WorkerPortalService.parseSalaryAdvancesPage(json)
        assertEquals(1, parsed.items.size)
        assertEquals(listOf(1), parsed.items[0].evidencePhotos.map { it.version })
    }

    @Test
    fun fetchSalaryAdvances_propagatesHttp401WithoutSwallowing() = runBlocking {
        val server = startServer()
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"code":"UNAUTHENTICATED"}"""))

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        try {
            service.fetchSalaryAdvances(month = null, page = 1, pageSize = 25)
            fail("Expected PortalApiException with 401")
        } catch (e: PortalApiException) {
            assertEquals(401, e.statusCode)
            assertTrue(e.isSessionExpired)
        }
    }

    @Test
    fun deepLinkSalaryAdvances_routesWorkerAndDeniesGuestOrPartner() {
        val worker = PortalActor(
            appUserId = "w-1",
            displayName = "NLĐ Test",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val vendor = PortalActor(
            appUserId = "p-1",
            displayName = "Vendor Test",
            partnerAccount = PartnerAccountInfo("VENDOR", "vnd01", "ACTIVE", false)
        )
        val collaborator = PortalActor(
            appUserId = "c-1",
            displayName = "CTV Test",
            partnerAccount = PartnerAccountInfo("COLLABORATOR", "ctv01", "ACTIVE", false)
        )

        val workerDecision = PortalRouteGuard.resolveDeepLink("/worker/salary-advances", worker)
        assertEquals(
            DeepLinkDecision.OpenTab(
                tab = PortalAppTab.WORKER_PAYROLL,
                payrollSubTab = vn.com.vieclammienbac.app.data.WorkerPayrollSubTab.SALARY_ADVANCES
            ),
            workerDecision
        )

        val guestDecision = PortalRouteGuard.resolveDeepLink("/worker/salary-advances", null)
        assertTrue(guestDecision is DeepLinkDecision.Denied)
        assertEquals(PortalAppTab.LOGIN, (guestDecision as DeepLinkDecision.Denied).fallbackTab)

        val vendorDecision = PortalRouteGuard.resolveDeepLink("/worker/salary-advances", vendor)
        assertTrue(vendorDecision is DeepLinkDecision.Denied)
        assertEquals(PortalAppTab.PARTNER_RECRUITMENT, (vendorDecision as DeepLinkDecision.Denied).fallbackTab)

        val ctvDecision = PortalRouteGuard.resolveDeepLink("/worker/salary-advances", collaborator)
        assertTrue(ctvDecision is DeepLinkDecision.Denied)
        assertEquals(PortalAppTab.PARTNER_PROFILE, (ctvDecision as DeepLinkDecision.Denied).fallbackTab)
    }

    @Test
    fun defaultMonthOrderingAndDisjointPeriodMetrics_neverDuplicateAmounts() {
        val months = orderedSalaryAdvanceMonths(listOf("2026-10", "2026-12", "invalid", "2026-11", "2026-12"))
        assertEquals(listOf("2026-12", "2026-11", "2026-10"), months)

        // Current VN month present -> selects it
        assertEquals("2026-12", resolveDefaultSalaryAdvanceMonth("2026-12", months))
        // Current VN month absent -> selects latest month with data
        assertEquals("2026-12", resolveDefaultSalaryAdvanceMonth("2027-01", months))
        // No month chips -> falls back to null ("Tất cả")
        assertNull(resolveDefaultSalaryAdvanceMonth("2026-12", emptyList()))

        // Single disbursed slip: disbursed=500k (1), waiting=0 (0), total=1, other=0
        val singleDisbursed = sampleItem(requestState = "APPROVED", isDisbursed = true).copy(requestedAmountVnd = "500000")
        val singleMetrics = computeSalaryAdvancePeriodMetrics(
            items = listOf(singleDisbursed),
            total = 1,
            summary = WorkerSalaryAdvanceSummary(
                totalCount = 1,
                approvedCount = 1,
                approvedAmountVnd = "500000",
                disbursedCount = 1,
                disbursedAmountVnd = "500000",
                pendingCount = 0,
                thisMonthAmountVnd = "500000"
            ),
            selectedMonth = "2026-12"
        )
        assertEquals("Tháng 12/2026", singleMetrics.periodLabel)
        assertEquals("500000", singleMetrics.disbursedAmountVnd)
        assertEquals(1, singleMetrics.disbursedCount)
        assertEquals("0", singleMetrics.waitingAmountVnd)
        assertTrue(singleMetrics.waitingAmountKnown)
        assertEquals(0, singleMetrics.waitingCount)
        assertEquals(1, singleMetrics.totalCount)
        assertEquals(0, singleMetrics.otherCount)

        // Mixed slips: disbursed (1.5M) + approved-not-disbursed (500k) + open (300k) + rejected (400k)
        val mixedItems = listOf(
            sampleItem("APPROVED", isDisbursed = true).copy(requestId = "1", requestedAmountVnd = "1500000"),
            sampleItem("APPROVED", isDisbursed = false).copy(requestId = "2", requestedAmountVnd = "500000"),
            sampleItem("OPEN", isDisbursed = false).copy(requestId = "3", requestedAmountVnd = "300000"),
            sampleItem("REJECTED", isDisbursed = false).copy(requestId = "4", requestedAmountVnd = "400000")
        )
        val mixedMetrics = computeSalaryAdvancePeriodMetrics(
            items = mixedItems,
            total = 4,
            summary = null,
            selectedMonth = null
        )
        assertEquals("Tất cả", mixedMetrics.periodLabel)
        assertEquals("1500000", mixedMetrics.disbursedAmountVnd)
        assertEquals(1, mixedMetrics.disbursedCount)
        assertEquals("800000", mixedMetrics.waitingAmountVnd)
        assertTrue(mixedMetrics.waitingAmountKnown)
        assertEquals(2, mixedMetrics.waitingCount)
        assertEquals(4, mixedMetrics.totalCount)
        assertEquals(1, mixedMetrics.otherCount)

        // Partial page fallback (items.size < total): uses summary disjointly
        val partialMetrics = computeSalaryAdvancePeriodMetrics(
            items = listOf(mixedItems[0]),
            total = 5,
            summary = WorkerSalaryAdvanceSummary(
                totalCount = 5,
                approvedCount = 3,
                approvedAmountVnd = "4500000",
                disbursedCount = 2,
                disbursedAmountVnd = "3000000",
                pendingCount = 1,
                thisMonthAmountVnd = "3000000"
            ),
            selectedMonth = "2026-12"
        )
        assertEquals("3000000", partialMetrics.disbursedAmountVnd)
        assertEquals(2, partialMetrics.disbursedCount)
        assertEquals(2, partialMetrics.waitingCount)
        assertFalse(partialMetrics.waitingAmountKnown)
        assertEquals(5, partialMetrics.totalCount)
        assertEquals(1, partialMetrics.otherCount)
    }
}

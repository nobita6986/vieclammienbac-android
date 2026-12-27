package vn.com.vieclammienbac.app

import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okio.Buffer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import vn.com.vieclammienbac.app.data.ComplaintPhotoUpload
import vn.com.vieclammienbac.app.data.CookieCipher
import vn.com.vieclammienbac.app.data.DeepLinkDecision
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PartnerAccountInfo
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PortalRouteGuard
import vn.com.vieclammienbac.app.data.PublicJobsContract
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.WorkerAccountInfo
import vn.com.vieclammienbac.app.data.WorkerComplaintCategory
import vn.com.vieclammienbac.app.data.WorkerComplaintStatusContract
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.data.WorkerReferralContract
import vn.com.vieclammienbac.app.ui.components.ComplaintPhotoPreparer
import vn.com.vieclammienbac.app.ui.components.DefaultAttendancePhotoPreparer
import vn.com.vieclammienbac.app.ui.components.decodeLightboxSampledBitmap
import vn.com.vieclammienbac.app.ui.screens.computeComplaintDraftFingerprint
import vn.com.vieclammienbac.app.ui.screens.normalizeTelUri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkerComplaintsAndReferralsContractTest {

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
    fun complaintsPageParsing_toleratesUnknownKeysAndUnknownEnums() = runBlocking {
        val server = startServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "worker_account_id": "wa-111",
                      "total": 2,
                      "limit": 20,
                      "offset": 0,
                      "future_root_flag": true,
                      "counts": {
                        "total": 2,
                        "open": 1,
                        "in_progress": 1,
                        "resolved": 0,
                        "rejected": 0,
                        "escalated": 1
                      },
                      "items": [
                        {
                          "complaint_id": "c-001",
                          "complaint_code": "KN-202612-0001",
                          "category": "PROJECT_MANAGER",
                          "is_confidential_to_pm": true,
                          "routing_tier": "HR_BOD_ONLY",
                          "title": "Phản ánh thái độ điều phối ca",
                          "status": "OPEN",
                          "entry_id": "ep-001",
                          "project_id": "chflex",
                          "project_name": "Cty TNHH CH FLEX VINA",
                          "photo_count": 2,
                          "message_count": 1,
                          "resolution_summary": null,
                          "version": 1,
                          "created_at": "2026-12-16T05:30:00.123Z",
                          "updated_at": "2026-12-16T05:30:00.123Z",
                          "resolved_at": null,
                          "extra_future_col": "ignore-me"
                        },
                        {
                          "complaint_id": "c-002",
                          "complaint_code": "KN-202612-0002",
                          "category": "NEW_FUTURE_CATEGORY",
                          "is_confidential_to_pm": false,
                          "routing_tier": "FUTURE_TIER",
                          "title": "Phản ánh mục mới",
                          "status": "WAITING_WORKER_INFO",
                          "entry_id": null,
                          "project_id": null,
                          "project_name": null,
                          "photo_count": 0,
                          "message_count": 0,
                          "resolution_summary": null,
                          "version": 1,
                          "created_at": "2026-12-16T06:00:00.000Z",
                          "updated_at": "2026-12-16T06:00:00.000Z",
                          "resolved_at": null
                        }
                      ],
                      "episodes": [
                        {
                          "entry_id": "ep-001",
                          "employee_code": "HRP-001",
                          "project_id": "chflex",
                          "project_name": "Cty TNHH CH FLEX VINA",
                          "first_work_date": "2026-12-01",
                          "employment_status": "WORKING",
                          "extra_ep_field": 99
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val page = service.fetchComplaints(status = "OPEN", limit = 20, offset = 0)
        assertEquals("wa-111", page.workerAccountId)
        assertEquals(2, page.counts.total)
        assertEquals(1, page.counts.open)
        assertEquals(2, page.items.size)
        assertEquals("KN-202612-0001", page.items[0].complaintCode)
        assertTrue(page.items[0].isConfidentialToPm)
        assertEquals("HR_BOD_ONLY", page.items[0].routingTier)
        assertEquals("NEW_FUTURE_CATEGORY", page.items[1].category)
        assertEquals("NEW_FUTURE_CATEGORY", WorkerComplaintCategory.labelForWire(page.items[1].category))
        assertEquals("Khác", WorkerComplaintCategory.labelForWire("OTHER"))
        assertEquals("Mới gửi", WorkerComplaintStatusContract.labelVi(WorkerComplaintStatusContract.OPEN))
        assertEquals("Đang xử lý", WorkerComplaintStatusContract.labelVi(WorkerComplaintStatusContract.IN_PROGRESS))
        assertEquals("Đã xong", WorkerComplaintStatusContract.labelVi(WorkerComplaintStatusContract.RESOLVED))
        assertEquals("Từ chối", WorkerComplaintStatusContract.labelVi(WorkerComplaintStatusContract.REJECTED))
        assertEquals("WAITING_WORKER_INFO", WorkerComplaintStatusContract.labelVi(page.items[1].status))
        assertEquals(1, page.episodes.size)
        assertEquals("ep-001", page.episodes[0].entryId)

        val req = server.takeRequest()
        assertEquals("/api/worker/complaints?limit=20&offset=0&status=OPEN", req.path)
        assertEquals(BuildConfig.VERSION_NAME, req.getHeader("X-App-Version"))
        assertEquals(BuildConfig.VERSION_CODE.toString(), req.getHeader("X-App-Build"))
        assertEquals("vn.com.vieclammienbac.app", req.getHeader("X-App-Id"))
    }

    @Test
    fun complaintDetailMessagesAndPhoto_filtersInternalNotesAndAttachesAuthHeaders() = runBlocking {
        val server = startServer()
        val samplePhotoBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0xFF.toByte(), 0xD9.toByte())
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "complaint": {
                        "complaint_id": "cmp-100",
                        "complaint_code": "KN-202612-0100",
                        "category": "ATTENDANCE",
                        "is_confidential_to_pm": false,
                        "routing_tier": "PROJECT_AND_HR",
                        "title": "Thiếu công ca ngày",
                        "description": "Tôi đã chấm công đầy đủ ngày 10/12 nhưng bảng công bị thiếu.",
                        "status": "IN_PROGRESS",
                        "entry_id": "ep-1",
                        "project_id": "chflex",
                        "project_name": "CH FLEX",
                        "resolution_summary": null,
                        "version": 2,
                        "created_at": "2026-12-16T05:00:00.000Z",
                        "updated_at": "2026-12-16T05:10:00.000Z",
                        "resolved_at": null,
                        "photos": [
                          {
                            "photo_id": "p-2",
                            "sort_order": 2,
                            "mime_type": "image/webp",
                            "size_bytes": 54321,
                            "url": "/api/worker/complaints/cmp-100/photos/p-2",
                            "created_at": "2026-12-16T05:00:00.000Z"
                          },
                          {
                            "photo_id": "p-1",
                            "sort_order": 1,
                            "mime_type": "image/jpeg",
                            "size_bytes": 12345,
                            "url": "/api/worker/complaints/cmp-100/photos/p-1",
                            "created_at": "2026-12-16T05:00:00.000Z"
                          }
                        ],
                        "messages": [
                          {
                            "message_id": "m-1",
                            "sender_kind": "STAFF",
                            "sender_display_label": "Nhân sự / Ban Quản trị",
                            "visibility": "PUBLIC",
                            "body": "Chúng tôi đang đối chiếu lại nhật ký chấm công.",
                            "created_at": "2026-12-16T05:10:00.000Z"
                          },
                          {
                            "message_id": "m-secret",
                            "sender_kind": "STAFF",
                            "sender_display_label": "Internal",
                            "visibility": "INTERNAL_ONLY",
                            "body": "Ghi chú nội bộ không được hiển thị",
                            "created_at": "2026-12-16T05:11:00.000Z"
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "idempotent_replay": false,
                      "message": {
                        "message_id": "m-2",
                        "sender_kind": "WORKER",
                        "sender_display_label": "Bạn",
                        "visibility": "PUBLIC",
                        "body": "Em đã gửi thêm ảnh bảng chấm công.",
                        "created_at": "2026-12-16T05:15:00.000Z"
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "image/jpeg")
                .setBody(Buffer().write(samplePhotoBytes))
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val detail = service.fetchComplaintDetail("cmp-100")
        assertEquals(listOf("p-1", "p-2"), detail.photos.map { it.photoId })
        assertEquals(1, detail.messages.size)
        assertEquals("m-1", detail.messages.single().messageId)

        val msgKey = "complaint_msg_idemp_00000001"
        val posted = service.postComplaintMessage("cmp-100", "Em đã gửi thêm ảnh bảng chấm công.", msgKey)
        assertFalse(posted.idempotentReplay)
        assertEquals("m-2", posted.message.messageId)

        val fetchedBytes = service.fetchComplaintPhotoBytes("cmp-100", "p-1")
        assertArrayEquals(samplePhotoBytes, fetchedBytes)

        server.takeRequest() // GET detail
        val msgReq = server.takeRequest()
        assertEquals("/api/worker/complaints/cmp-100/messages", msgReq.path)
        assertEquals(msgKey, msgReq.getHeader("Idempotency-Key"))
        assertEquals(httpClient.origin, msgReq.getHeader("Origin"))
        val msgBody = JSONObject(msgReq.body.readUtf8())
        assertEquals(msgKey, msgBody.getString("idempotency_key"))
        assertEquals("Em đã gửi thêm ảnh bảng chấm công.", msgBody.getString("body"))

        val photoReq = server.takeRequest()
        assertEquals("/api/worker/complaints/cmp-100/photos/p-1", photoReq.path)
        assertEquals(BuildConfig.VERSION_NAME, photoReq.getHeader("X-App-Version"))
    }

    @Test
    fun createComplaintMultipart_enforcesFourCategoriesMaxTenPhotosAndOmitsTitleAndConfidential() = runBlocking {
        // Only 4 active categories are creatable; OTHER stays read-only for historical records
        assertEquals(
            listOf(
                WorkerComplaintCategory.ATTENDANCE,
                WorkerComplaintCategory.PAYROLL_ADVANCE,
                WorkerComplaintCategory.WORKPLACE_ENVIRONMENT,
                WorkerComplaintCategory.PROJECT_MANAGER
            ),
            WorkerComplaintCategory.creatableCategories
        )
        assertFalse(WorkerComplaintCategory.isCreatableWire("OTHER"))
        assertEquals("Khác", WorkerComplaintCategory.labelForWire("OTHER"))
        assertTrue(WorkerComplaintCategory.forcesConfidentialToPm("PROJECT_MANAGER"))
        assertFalse(WorkerComplaintCategory.forcesConfidentialToPm("ATTENDANCE"))

        val tinyJpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())

        // Category OTHER rejected locally for new complaint creation
        try {
            WorkerPortalService.buildCreateComplaintMultipartBody(
                category = "OTHER",
                description = "Nội dung chi tiết tối thiểu mười ký tự.",
                idempotencyKey = "idemp_complaint_other_cat_01"
            )
            fail("Expected WORKER_COMPLAINT_INVALID_INPUT for OTHER category")
        } catch (e: PortalApiException) {
            assertEquals("WORKER_COMPLAINT_INVALID_INPUT", e.backendCode)
            assertEquals("category", e.field)
        }

        // 10 photos accepted locally
        val tenPhotosBody = WorkerPortalService.buildCreateComplaintMultipartBody(
            category = "ATTENDANCE",
            description = "Nội dung chi tiết tối thiểu mười ký tự với 10 ảnh.",
            photos = List(10) { ComplaintPhotoUpload("p${it + 1}.jpg", "image/jpeg", tinyJpeg) },
            idempotencyKey = "idemp_complaint_ten_ok_0001"
        )
        assertEquals(13, tenPhotosBody.parts.size) // category, description, idempotency_key + 10 photos

        // 11 photos rejected locally
        try {
            WorkerPortalService.buildCreateComplaintMultipartBody(
                category = "ATTENDANCE",
                description = "Nội dung chi tiết tối thiểu mười ký tự.",
                photos = List(11) { ComplaintPhotoUpload("p$it.jpg", "image/jpeg", tinyJpeg) },
                idempotencyKey = "idemp_complaint_too_many_01"
            )
            fail("Expected WORKER_COMPLAINT_TOO_MANY_PHOTOS")
        } catch (e: PortalApiException) {
            assertEquals("WORKER_COMPLAINT_TOO_MANY_PHOTOS", e.backendCode)
        }

        // Unsupported mime rejected locally
        try {
            WorkerPortalService.buildCreateComplaintMultipartBody(
                category = "ATTENDANCE",
                description = "Nội dung chi tiết tối thiểu mười ký tự.",
                photos = listOf(ComplaintPhotoUpload("doc.pdf", "application/pdf", tinyJpeg)),
                idempotencyKey = "idemp_complaint_bad_mime_01"
            )
            fail("Expected WORKER_COMPLAINT_PHOTO_INVALID")
        } catch (e: PortalApiException) {
            assertEquals("WORKER_COMPLAINT_PHOTO_INVALID", e.backendCode)
        }

        // Photo > 10 MB rejected locally
        try {
            WorkerPortalService.buildCreateComplaintMultipartBody(
                category = "PAYROLL_ADVANCE",
                description = "Nội dung chi tiết tối thiểu mười ký tự.",
                photos = listOf(ComplaintPhotoUpload("huge.jpg", "image/jpeg", ByteArray(10 * 1024 * 1024 + 1))),
                idempotencyKey = "idemp_complaint_too_big_01"
            )
            fail("Expected WORKER_COMPLAINT_PHOTO_TOO_LARGE")
        } catch (e: PortalApiException) {
            assertEquals("WORKER_COMPLAINT_PHOTO_TOO_LARGE", e.backendCode)
        }

        // MockWebServer check: wire multipart omits title & is_confidential_to_pm; server auto-generates title & routing
        val server = startServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "idempotent_replay": false,
                      "complaint": {
                        "complaint_id": "cmp-pm-1",
                        "complaint_code": "KN-202612-0009",
                        "category": "PROJECT_MANAGER",
                        "is_confidential_to_pm": true,
                        "routing_tier": "HR_BOD_ONLY",
                        "title": "Nguyễn Văn A - Khiếu nại Quản lý dự án",
                        "description": "Chi tiết phản ánh về quản lý dự án cần HR xử lý.",
                        "status": "OPEN",
                        "entry_id": "ep-99",
                        "project_id": "chflex",
                        "project_name": "CH FLEX",
                        "resolution_summary": null,
                        "version": 1,
                        "created_at": "2026-12-16T05:30:00.123Z",
                        "updated_at": "2026-12-16T05:30:00.123Z",
                        "resolved_at": null,
                        "photos": [],
                        "messages": []
                      }
                    }
                    """.trimIndent()
                )
        )
        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)
        val key = "complaint_create_pm_idemp_001"

        val result = service.createComplaint(
            category = "PROJECT_MANAGER",
            description = "Chi tiết phản ánh về quản lý dự án cần HR xử lý.",
            entryId = "ep-99",
            photos = listOf(
                ComplaintPhotoUpload("img1.jpg", "image/jpeg", tinyJpeg),
                ComplaintPhotoUpload("img2.png", "image/png", tinyJpeg)
            ),
            idempotencyKey = key
        )
        assertEquals("KN-202612-0009", result.complaint.complaintCode)
        assertEquals("Nguyễn Văn A - Khiếu nại Quản lý dự án", result.complaint.title)
        assertTrue(result.complaint.isConfidentialToPm)

        val req = server.takeRequest()
        assertEquals("/api/worker/complaints", req.path)
        assertEquals(key, req.getHeader("Idempotency-Key"))
        assertEquals(httpClient.origin, req.getHeader("Origin"))
        val rawBody = req.body.readUtf8()
        assertTrue(rawBody.contains("name=\"category\""))
        assertTrue(rawBody.contains("PROJECT_MANAGER"))
        assertTrue(rawBody.contains("name=\"description\""))
        assertFalse("Wire body must NOT send title: $rawBody", rawBody.contains("name=\"title\""))
        assertFalse(
            "Wire body must NOT send is_confidential_to_pm: $rawBody",
            rawBody.contains("name=\"is_confidential_to_pm\"")
        )
        assertTrue(rawBody.contains("name=\"entry_id\""))
        assertTrue(rawBody.contains("ep-99"))
        assertTrue(rawBody.contains("name=\"idempotency_key\""))
        assertTrue(rawBody.contains(key))
        assertTrue(rawBody.contains("name=\"photos\"; filename=\"img1.jpg\""))
        assertTrue(rawBody.contains("name=\"photos\"; filename=\"img2.png\""))
    }

    @Test
    fun referralsParsingAndCreate_toleratesUnknownKeysAndValidatesInputs() = runBlocking {
        // Local validation checks
        try {
            WorkerPortalService.buildCreateReferralPayload("A", "0912345678", idempotencyKey = "ref_key_invalid_name_001")
            fail("Expected invalid name error")
        } catch (e: PortalApiException) {
            assertEquals("WORKER_REFERRAL_INVALID_INPUT", e.backendCode)
            assertEquals("candidate_name", e.field)
        }
        try {
            WorkerPortalService.buildCreateReferralPayload("Trần Văn B", "12345", idempotencyKey = "ref_key_invalid_phone_01")
            fail("Expected invalid phone error")
        } catch (e: PortalApiException) {
            assertEquals("WORKER_REFERRAL_INVALID_INPUT", e.backendCode)
            assertEquals("candidate_phone", e.field)
        }

        val server = startServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "worker_account_id": "wa-111",
                      "referral_code": "GT-7K9M2P4Q",
                      "share_base_url": "https://hrpartner.vn",
                      "extra_top_key": "ok",
                      "counts": {
                        "total": 2,
                        "submitted": 1,
                        "contacting": 1,
                        "hired": 0,
                        "not_eligible": 0,
                        "bonus_pending": 0
                      },
                      "total": 2,
                      "limit": 30,
                      "offset": 0,
                      "items": [
                        {
                          "referral_id": "ref-1",
                          "source_mode": "REFERRAL_LINK",
                          "candidate_name": "Lê Thị C",
                          "candidate_phone_masked": "09****4321",
                          "brief_id": "brief-1",
                          "job_title": "Tuyển công nhân CH FLEX",
                          "project_id": "chflex",
                          "project_name": "Cty TNHH CH FLEX VINA",
                          "progress_status": "CONTACTING",
                          "note": null,
                          "created_at": "2026-12-16T04:00:00.000Z",
                          "updated_at": "2026-12-16T05:00:00.000Z",
                          "unknown_item_meta": 123
                        },
                        {
                          "referral_id": "ref-2",
                          "source_mode": "QR_CODE_FUTURE",
                          "candidate_name": "Phạm Văn D",
                          "candidate_phone_masked": "03****9988",
                          "brief_id": null,
                          "job_title": null,
                          "project_id": null,
                          "project_name": null,
                          "progress_status": "INTERVIEW_SCHEDULED",
                          "note": "Ưu tiên ca ngày",
                          "created_at": "2026-12-16T04:30:00.000Z",
                          "updated_at": "2026-12-16T04:30:00.000Z"
                        }
                      ],
                      "active_jobs": [
                        {
                          "brief_id": "brief-1",
                          "public_slug": "tuyen-cong-nhan-chflex-11111111-1111-4111-8111-111111111111",
                          "job_title": "Tuyển công nhân CH FLEX",
                          "project_id": "chflex",
                          "project_name": "Cty TNHH CH FLEX VINA"
                        }
                      ]
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setBody(
                    """
                    {
                      "idempotent_replay": false,
                      "referral": {
                        "referral_id": "ref-3",
                        "source_mode": "DIRECT_FORM",
                        "candidate_name": "Trần Văn B",
                        "candidate_phone_masked": "09****5678",
                        "brief_id": "brief-1",
                        "job_title": "Tuyển công nhân CH FLEX",
                        "project_id": "chflex",
                        "project_name": "Cty TNHH CH FLEX VINA",
                        "progress_status": "SUBMITTED",
                        "note": "Có thể đi làm ngay",
                        "created_at": "2026-12-16T05:40:00.000Z",
                        "updated_at": "2026-12-16T05:40:00.000Z"
                      }
                    }
                    """.trimIndent()
                )
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val page = service.fetchReferrals(limit = 30, offset = 0)
        assertEquals("GT-7K9M2P4Q", page.referralCode)
        assertEquals("https://hrpartner.vn", page.shareBaseUrl)
        assertEquals(2, page.items.size)
        assertEquals("Qua link", WorkerReferralContract.sourceModeLabelVi(page.items[0].sourceMode))
        assertEquals("Đã liên hệ", WorkerReferralContract.progressLabelVi(page.items[0].progressStatus))
        assertEquals("Đã gửi", WorkerReferralContract.progressLabelVi(WorkerReferralContract.PROGRESS_SUBMITTED))
        assertEquals("Đã đi làm", WorkerReferralContract.progressLabelVi(WorkerReferralContract.PROGRESS_HIRED))
        assertEquals("Chưa phù hợp", WorkerReferralContract.progressLabelVi(WorkerReferralContract.PROGRESS_NOT_ELIGIBLE))
        assertEquals("QR_CODE_FUTURE", WorkerReferralContract.sourceModeLabelVi(page.items[1].sourceMode))
        assertEquals("INTERVIEW_SCHEDULED", WorkerReferralContract.progressLabelVi(page.items[1].progressStatus))
        assertEquals(1, page.activeJobs.size)

        val refKey = "worker_referral_create_0001"
        val created = service.createReferral(
            candidateName = "  Trần   Văn B ",
            candidatePhone = "+84 912-345-678",
            briefId = "brief-1",
            note = "Có thể đi làm ngay",
            idempotencyKey = refKey
        )
        assertEquals("ref-3", created.referral.referralId)
        assertEquals("09****5678", created.referral.candidatePhoneMasked)

        server.takeRequest() // GET referrals
        val postReq = server.takeRequest()
        assertEquals("/api/worker/referrals", postReq.path)
        assertEquals(refKey, postReq.getHeader("Idempotency-Key"))
        val body = JSONObject(postReq.body.readUtf8())
        assertEquals("Trần Văn B", body.getString("candidate_name"))
        assertEquals("0912345678", body.getString("candidate_phone"))
        assertEquals("brief-1", body.getString("brief_id"))
        assertEquals("Có thể đi làm ngay", body.getString("note"))
        assertEquals(refKey, body.getString("idempotency_key"))
    }

    @Test
    fun errorMapping_mapsAllComplaintAndReferralCodesToVietnamese() {
        val cases = listOf(
            409 to "WORKER_COMPLAINT_CLOSED" to "đã được đóng",
            409 to "WORKER_COMPLAINT_APPEAL_NOT_ALLOWED" to "Ban Giám đốc",
            400 to "WORKER_COMPLAINT_TOO_MANY_PHOTOS" to "tối đa 10 ảnh",
            413 to "WORKER_COMPLAINT_PHOTO_TOO_LARGE" to "Ảnh bằng chứng vượt quá dung lượng tối đa 10 MB",
            413 to "REQUEST_BODY_TOO_LARGE" to "Dữ liệu tải lên vượt quá dung lượng cho phép",
            422 to "WORKER_COMPLAINT_ENTRY_INVALID" to "Đợt làm việc",
            404 to "WORKER_COMPLAINT_NOT_FOUND" to "Không tìm thấy khiếu nại",
            403 to "WORKER_COMPLAINT_FORBIDDEN" to "không có quyền",
            422 to "WORKER_REFERRAL_SELF_FORBIDDEN" to "tự giới thiệu",
            409 to "WORKER_REFERRAL_DUPLICATE_ACTIVE" to "30 ngày",
            422 to "WORKER_REFERRAL_INVALID_INPUT" to "chưa hợp lệ",
            401 to "UNAUTHENTICATED" to "hết hạn"
        )
        cases.forEach { (statusAndCode, expectedSnippet) ->
            val (status, code) = statusAndCode
            val ex = PortalHttpClient.mapPortalHttpError(status, """{"code":"$code","message":"raw"}""")
            assertTrue(
                "Expected '$expectedSnippet' in mapped message for $code, got: ${ex.message}",
                ex.message.contains(expectedSnippet, ignoreCase = true)
            )
            assertFalse("Raw error code should not leak to user: ${ex.message}", ex.message.contains(code))
        }
        // Regression guard: generic 413 attendance still keeps attendance-specific message
        val attendance413 = PortalHttpClient.mapPortalHttpError(413, """{"code":"WORKER_ATTENDANCE_INVALID"}""")
        assertTrue(attendance413.message.contains("Ảnh chụp chấm công vượt quá dung lượng"))
    }

    @Test
    fun deepLinkRouting_parsesComplaintsReferralsAndJobReferralQueryParam() {
        val worker = PortalActor(
            appUserId = "w1",
            displayName = "Nguyễn Văn A",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )
        val vendor = PortalActor(
            appUserId = "v1",
            displayName = "VD DHR",
            partnerAccount = PartnerAccountInfo("VENDOR", "dhr.vd", "ACTIVE", false)
        )

        // Bottom bar has 5 tabs (Jobs, Payroll, Attendance, Referrals, Profile); Complaints & Episodes stay allowed sub-screens
        assertEquals(5, PortalRouteGuard.tabsForRole(worker).size)
        assertTrue(PortalRouteGuard.isTabAllowedForRole(PortalAppTab.WORKER_COMPLAINTS, worker))
        assertTrue(PortalRouteGuard.isTabAllowedForRole(PortalAppTab.WORKER_REFERRALS, worker))
        assertTrue(PortalRouteGuard.isTabAllowedForRole(PortalAppTab.WORKER_EPISODES, worker))
        assertTrue(PortalRouteGuard.isTabAllowedForRole(PortalAppTab.WORKER_ATTENDANCE, worker))
        assertFalse(PortalRouteGuard.isTabAllowedForRole(PortalAppTab.WORKER_COMPLAINTS, vendor))
        assertFalse(PortalRouteGuard.isTabAllowedForRole(PortalAppTab.WORKER_REFERRALS, null))
        assertEquals(
            PortalAppTab.WORKER_PROFILE,
            PortalRouteGuard.bottomNavHighlightTab(PortalAppTab.WORKER_COMPLAINTS, worker)
        )
        assertEquals(
            PortalAppTab.WORKER_PROFILE,
            PortalRouteGuard.bottomNavHighlightTab(PortalAppTab.WORKER_EPISODES, worker)
        )
        assertEquals(
            PortalAppTab.WORKER_ATTENDANCE,
            PortalRouteGuard.bottomNavHighlightTab(PortalAppTab.WORKER_ATTENDANCE, worker)
        )
        assertEquals(
            PortalAppTab.WORKER_REFERRALS,
            PortalRouteGuard.bottomNavHighlightTab(PortalAppTab.WORKER_REFERRALS, worker)
        )

        // URI extraction preserves query strings
        val slug = "tuyen-cong-nhan-chflex-11111111-1111-4111-8111-111111111111"
        val extractedHttps = extractPortalDeepLinkPath(Uri.parse("https://hrpartner.vn/viec-lam/$slug?ref=GT-7K9M2P4Q&utm=zalo"))
        assertEquals("/viec-lam/$slug?ref=GT-7K9M2P4Q&utm=zalo", extractedHttps)
        val extractedCustom = extractPortalDeepLinkPath(Uri.parse("vlmb://viec-lam/$slug?ref=gt-7k9m2p4q"))
        assertEquals("/viec-lam/$slug?ref=gt-7k9m2p4q", extractedCustom)
        assertEquals("/worker/complaints/cmp-42", extractPortalDeepLinkPath(Uri.parse("vlmb://worker/complaints/cmp-42")))
        assertEquals("/worker/referrals", extractPortalDeepLinkPath(Uri.parse("https://hrpartner.vn/worker/referrals")))

        // Deep link resolution: /viec-lam/{slug}?ref=GT-...
        val jobDecision = PortalRouteGuard.resolveDeepLink(extractedHttps, null)
        assertTrue(jobDecision is DeepLinkDecision.OpenTab)
        jobDecision as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.JOBS, jobDecision.tab)
        assertEquals(slug, jobDecision.jobSlug)
        assertEquals("GT-7K9M2P4Q", jobDecision.referralCode)

        // Lowercase ?ref= is normalized to uppercase
        val jobCustomDecision = PortalRouteGuard.resolveDeepLink(extractedCustom, worker) as DeepLinkDecision.OpenTab
        assertEquals(slug, jobCustomDecision.jobSlug)
        assertEquals("GT-7K9M2P4Q", jobCustomDecision.referralCode)

        // /worker/complaints & /worker/complaints/{id}
        val complaintsList = PortalRouteGuard.resolveDeepLink("/worker/complaints", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.WORKER_COMPLAINTS, complaintsList.tab)
        assertNull(complaintsList.complaintId)

        val complaintDetail = PortalRouteGuard.resolveDeepLink("/worker/complaints/cmp-42", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.WORKER_COMPLAINTS, complaintDetail.tab)
        assertEquals("cmp-42", complaintDetail.complaintId)

        // /worker/referrals
        val referrals = PortalRouteGuard.resolveDeepLink("/worker/referrals", worker) as DeepLinkDecision.OpenTab
        assertEquals(PortalAppTab.WORKER_REFERRALS, referrals.tab)

        // Non-workers / guests denied
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/complaints", null) is DeepLinkDecision.Denied)
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/complaints/cmp-42", vendor) is DeepLinkDecision.Denied)
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/referrals", null) is DeepLinkDecision.Denied)
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/referrals", vendor) is DeepLinkDecision.Denied)
    }

    @Test
    fun quickApply_serializesOptionalRefCodeOnlyWhenNonBlankAndKeeps4KeyResponse() = runBlocking {
        // Payload builder checks
        val withoutRef = PublicJobsContract.buildQuickApplyPayload(
            applicantName = "Nguyễn Văn A",
            applicantPhone = "0912345678",
            idempotencyKey = "apply_key_no_ref_00001",
            refCode = "   "
        )
        assertFalse(withoutRef.has("ref_code"))

        val withRef = PublicJobsContract.buildQuickApplyPayload(
            applicantName = "Nguyễn Văn A",
            applicantPhone = "0912345678",
            idempotencyKey = "apply_key_with_ref_001",
            refCode = " gt-7k9m2p4q "
        )
        assertEquals("GT-7K9M2P4Q", withRef.getString("ref_code"))

        val workerWithoutRef = PublicJobsContract.buildWorkerProfileApplyPayload(
            supplementalPhone = null,
            idempotencyKey = "worker_apply_no_ref_01",
            refCode = null
        )
        assertFalse(workerWithoutRef.has("ref_code"))

        val workerWithRef = PublicJobsContract.buildWorkerProfileApplyPayload(
            supplementalPhone = "0988777666",
            idempotencyKey = "worker_apply_ref_00001",
            refCode = "GT-7K9M2P4Q"
        )
        assertEquals("GT-7K9M2P4Q", workerWithRef.getString("ref_code"))

        // Share URL helper
        assertEquals(
            "https://hrpartner.vn/viec-lam/tuyen-cn-1111?ref=GT-7K9M2P4Q",
            PublicJobsContract.buildReferralJobShareUrl("https://hrpartner.vn/", "tuyen-cn-1111", "gt-7k9m2p4q")
        )

        // End-to-end MockWebServer Quick Apply with ref_code keeping exact 4-key response contract
        val server = startServer()
        val slug = "tuyen-cong-nhan-chflex-11111111-1111-4111-8111-111111111111"
        val appId = "88888888-8888-4888-8888-888888888888"
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "schema_version": 1,
                      "data": {
                        "status": "ACCEPTED",
                        "application_id": "$appId",
                        "submitted_at": "2026-12-16T05:30:00.000Z",
                        "idempotent_replay": false
                      }
                    }
                    """.trimIndent()
                )
        )
        val service = PublicJobsPortalService(baseUrl = server.url("/").toString().trimEnd('/'))
        val res = service.submitQuickApply(
            slug = slug,
            applicantName = "Trần Văn B",
            applicantPhone = "0912345678",
            idempotencyKey = "apply_ref_e2e_key_0001",
            refCode = "GT-7K9M2P4Q"
        )
        assertEquals("ACCEPTED", res.status)
        assertEquals(appId, res.applicationId)
        assertFalse(res.idempotentReplay)

        val req = server.takeRequest()
        val reqBody = JSONObject(req.body.readUtf8())
        assertEquals("GT-7K9M2P4Q", reqBody.getString("ref_code"))
    }

    @Test
    fun complaintPhotoPreparer_downscalesImageAndDeletesTempFile() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val tempInput = File(context.cacheDir, "raw_complaint_photo_test.png")
        val bmp = Bitmap.createBitmap(2400, 1800, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(24, 120, 210))
        }
        FileOutputStream(tempInput).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bmp.recycle()
        assertTrue(tempInput.exists())

        val compressed = ComplaintPhotoPreparer.prepareFromCameraFile(tempInput).getOrThrow()
        assertNotNull(compressed)
        assertTrue(compressed.isNotEmpty())
        assertTrue(compressed.size <= WorkerPortalService.MAX_COMPLAINT_PHOTO_BYTES)
        assertTrue(DefaultAttendancePhotoPreparer.isStrictBackendSafeJpeg(compressed))
        assertFalse("Temp camera file must be deleted after compression", tempInput.exists())
    }

    @Test
    fun pathSegmentGuard_rejectsDotsAndTraversalBeforeNetwork() = runBlocking {
        val server = startServer()
        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val badSegments = listOf(".", "..", "../admin", "a.b", "cmp/1", "")
        for (bad in badSegments) {
            try {
                service.fetchComplaintDetail(bad)
                fail("Expected INVALID_PATH_PARAM for complaintId='$bad'")
            } catch (e: PortalApiException) {
                assertEquals("INVALID_PATH_PARAM", e.backendCode)
            }
            try {
                service.fetchComplaintPhotoBytes("cmp-valid-1", bad)
                fail("Expected INVALID_PATH_PARAM for photoId='$bad'")
            } catch (e: PortalApiException) {
                assertEquals("INVALID_PATH_PARAM", e.backendCode)
            }
        }
        assertEquals("Rejected path segments must never hit network", 0, server.requestCount)
    }

    @Test
    fun sampledBitmapDecoderAndDraftFingerprint_subsampleAndDetectEdits() {
        val rawOut = ByteArrayOutputStream()
        val big = Bitmap.createBitmap(2048, 1024, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(40, 140, 200))
        }
        big.compress(Bitmap.CompressFormat.PNG, 100, rawOut)
        big.recycle()

        val thumb = decodeLightboxSampledBitmap(rawOut.toByteArray(), maxDimPx = 256)
        assertNotNull(thumb)
        assertTrue("Expected subsampled width <= 512, got ${thumb!!.width}", thumb.width <= 512)
        assertTrue("Expected subsampled height <= 256, got ${thumb.height}", thumb.height <= 256)
        assertNull(decodeLightboxSampledBitmap(ByteArray(0), maxDimPx = 256))
        assertNull(decodeLightboxSampledBitmap(rawOut.toByteArray(), maxDimPx = 0))

        val photoA = ComplaintPhotoUpload("a.jpg", "image/jpeg", byteArrayOf(1, 2, 3))
        val photoB = ComplaintPhotoUpload("a.jpg", "image/jpeg", byteArrayOf(1, 2, 4))
        val fp1 = computeComplaintDraftFingerprint("ATTENDANCE", "Description 12345", "ep-1", listOf(photoA))
        val fpSame = computeComplaintDraftFingerprint("ATTENDANCE", "Description 12345", "ep-1", listOf(photoA))
        val fpEditedDesc = computeComplaintDraftFingerprint("ATTENDANCE", "Description 67890", "ep-1", listOf(photoA))
        val fpEditedCat = computeComplaintDraftFingerprint("PROJECT_MANAGER", "Description 12345", "ep-1", listOf(photoA))
        val fpEditedPhoto = computeComplaintDraftFingerprint("ATTENDANCE", "Description 12345", "ep-1", listOf(photoB))
        assertEquals(fp1, fpSame)
        assertFalse(fp1 == fpEditedDesc)
        assertFalse(fp1 == fpEditedCat)
        assertFalse(fp1 == fpEditedPhoto)
    }

    @Test
    fun complaintV2TransparencyAndAppeal_parsesContactsEnforcesPrivacyAndSubmitsAppeal() = runBlocking {
        // normalizeTelUri helper checks
        assertEquals("tel:0366060116", normalizeTelUri("0366 060 116"))
        assertEquals("tel:0366060116", normalizeTelUri("tel:0366060116"))
        assertEquals("tel:+84912345678", normalizeTelUri("+84 912-345-678"))
        assertNull(normalizeTelUri("   "))
        assertNull(normalizeTelUri("123"))

        // Local appeal reason validation (< 10 chars rejected)
        try {
            WorkerPortalService.buildAppealComplaintPayload("Ngắn quá", "appeal_short_key_00001")
            fail("Expected WORKER_COMPLAINT_INVALID_INPUT for short appeal reason")
        } catch (e: PortalApiException) {
            assertEquals("WORKER_COMPLAINT_INVALID_INPUT", e.backendCode)
            assertEquals("reason", e.field)
        }

        // Privacy defense-in-depth: HR_BOD_ONLY detail strips any project_managers
        val leakedConfidentialJson = JSONObject(
            """
            {
              "complaint_id": "cmp-priv",
              "complaint_code": "KN-202612-0050",
              "category": "PROJECT_MANAGER",
              "is_confidential_to_pm": true,
              "routing_tier": "HR_BOD_ONLY",
              "title": "Nguyễn Văn A - Khiếu nại Quản lý dự án",
              "description": "Phản ánh riêng gửi cấp trên.",
              "status": "OPEN",
              "project_managers": [
                {"display_name": "QLDA Bí Mật", "role_label": "Quản lý dự án", "phone": "0988111222"}
              ],
              "photos": [],
              "messages": []
            }
            """.trimIndent()
        )
        val parsedPriv = WorkerPortalService.parseComplaintDetail(leakedConfidentialJson)
        assertTrue("HR_BOD_ONLY must never expose projectManagers on worker view", parsedPriv.projectManagers.isEmpty())
        assertEquals("0366 060 116", parsedPriv.hotlinePhone)
        assertEquals("0366060116", parsedPriv.hotlineTel)

        val server = startServer()
        // 1) GET /api/worker/complaints with V2 additive fields
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "worker_account_id": "wa-111",
                  "total": 1,
                  "limit": 20,
                  "offset": 0,
                  "counts": {"total": 1, "open": 0, "in_progress": 0, "resolved": 1, "rejected": 0},
                  "items": [
                    {
                      "complaint_id": "cmp-v2",
                      "complaint_code": "KN-202612-0077",
                      "category": "ATTENDANCE",
                      "is_confidential_to_pm": false,
                      "routing_tier": "PROJECT_AND_HR",
                      "title": "Nguyễn Văn A - Khiếu nại Chấm công",
                      "status": "RESOLVED",
                      "entry_id": "ep-1",
                      "project_id": "chflex",
                      "project_name": "CH FLEX",
                      "photo_count": 0,
                      "message_count": 1,
                      "resolution_summary": "Đã kiểm tra bảng công.",
                      "version": 2,
                      "created_at": "2026-12-16T05:00:00Z",
                      "updated_at": "2026-12-16T06:00:00Z",
                      "resolved_at": "2026-12-16T06:00:00Z",
                      "assigned_handler_name": "Nguyễn Văn B",
                      "appealed_at": null,
                      "appeal_count": 0,
                      "can_appeal": true
                    }
                  ],
                  "episodes": []
                }
                """.trimIndent()
            )
        )
        // 2) GET /api/worker/complaints/cmp-v2 with recipients, assigned handler, staff phone
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "complaint": {
                    "complaint_id": "cmp-v2",
                    "complaint_code": "KN-202612-0077",
                    "category": "ATTENDANCE",
                    "is_confidential_to_pm": false,
                    "routing_tier": "PROJECT_AND_HR",
                    "title": "Nguyễn Văn A - Khiếu nại Chấm công",
                    "description": "Thiếu 2 ngày công ca đêm tháng 12.",
                    "status": "RESOLVED",
                    "entry_id": "ep-1",
                    "project_id": "chflex",
                    "project_name": "CH FLEX",
                    "resolution_summary": "Đã kiểm tra bảng công.",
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
                        "message_id": "m-1",
                        "sender_kind": "STAFF",
                        "sender_display_label": "Nguyễn Văn B · Quản lý dự án",
                        "sender_role_label": "Quản lý dự án",
                        "sender_phone": "0912 345 678",
                        "visibility": "PUBLIC",
                        "body": "Anh đã rà soát lại công ngày 12/12.",
                        "created_at": "2026-12-16T05:30:00Z"
                      }
                    ]
                  }
                }
                """.trimIndent()
            )
        )
        // 3) POST /api/worker/complaints/cmp-v2/appeal returning { ok: true, data: { ... } } envelope
        server.enqueue(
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
                      "title": "Nguyễn Văn A - Khiếu nại Chấm công",
                      "description": "Thiếu 2 ngày công ca đêm tháng 12.",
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
                      "appeal_reason": "Bảng công vẫn thiếu 2 ngày ca đêm, đề nghị Ban Giám đốc kiểm tra lại.",
                      "photos": [],
                      "messages": [
                        {
                          "message_id": "m-appeal-1",
                          "sender_kind": "WORKER",
                          "sender_display_label": "Bạn",
                          "sender_role_label": "Người lao động",
                          "sender_phone": null,
                          "visibility": "PUBLIC",
                          "body": "[Kháng cáo lên Ban Giám đốc] Bảng công vẫn thiếu 2 ngày ca đêm, đề nghị Ban Giám đốc kiểm tra lại.",
                          "created_at": "2026-12-16T07:00:00Z"
                        }
                      ]
                    }
                  }
                }
                """.trimIndent()
            )
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val page = service.fetchComplaints()
        val item = page.items.single()
        assertEquals("Nguyễn Văn B", item.assignedHandlerName)
        assertNull(item.appealedAt)
        assertEquals(0, item.appealCount)
        assertTrue(item.canAppeal)

        val detail = service.fetchComplaintDetail("cmp-v2")
        assertEquals("0366 060 116", detail.hotlinePhone)
        assertEquals(1, detail.projectManagers.size)
        assertEquals("Nguyễn Văn B", detail.projectManagers[0].displayName)
        assertEquals("0912 345 678", detail.projectManagers[0].phone)
        assertEquals("Nguyễn Văn B", detail.assignedHandler?.displayName)
        assertEquals("Phạm Thành Luân", detail.resolvedByHandler?.displayName)
        assertEquals("0366 060 116", detail.resolvedByHandler?.phone)
        assertTrue(detail.canAppeal)
        assertEquals("0912 345 678", detail.messages.single().senderPhone)
        assertEquals("Quản lý dự án", detail.messages.single().senderRoleLabel)

        val appealKey = "complaint_appeal_idemp_0001"
        val appealed = service.appealComplaint(
            complaintId = "cmp-v2",
            reason = "Bảng công vẫn thiếu 2 ngày ca đêm, đề nghị Ban Giám đốc kiểm tra lại.",
            idempotencyKey = appealKey
        )
        assertFalse(appealed.idempotentReplay)
        assertEquals("HR_BOD_ONLY", appealed.complaint.routingTier)
        assertTrue(appealed.complaint.isConfidentialToPm)
        assertEquals(1, appealed.complaint.appealCount)
        assertFalse(appealed.complaint.canAppeal)
        assertNotNull(appealed.complaint.appealedAt)
        assertTrue(appealed.complaint.projectManagers.isEmpty())

        server.takeRequest() // GET list
        server.takeRequest() // GET detail
        val appealReq = server.takeRequest()
        assertEquals("/api/worker/complaints/cmp-v2/appeal", appealReq.path)
        assertEquals(appealKey, appealReq.getHeader("Idempotency-Key"))
        assertEquals(httpClient.origin, appealReq.getHeader("Origin"))
        val appealBody = JSONObject(appealReq.body.readUtf8())
        assertEquals(appealKey, appealBody.getString("idempotency_key"))
        assertEquals(
            "Bảng công vẫn thiếu 2 ngày ca đêm, đề nghị Ban Giám đốc kiểm tra lại.",
            appealBody.getString("reason")
        )
    }
}

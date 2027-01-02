package vn.com.vieclammienbac.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationManager
import android.media.ExifInterface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import java.util.concurrent.TimeUnit
import org.json.JSONObject
import org.junit.After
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
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import vn.com.vieclammienbac.app.data.CookieCipher
import vn.com.vieclammienbac.app.data.DeepLinkDecision
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PartnerAccountInfo
import vn.com.vieclammienbac.app.data.PartnerFinanceBalanceFilter
import vn.com.vieclammienbac.app.data.PartnerFinanceFormatters
import vn.com.vieclammienbac.app.data.PartnerFinanceOverviewHelper
import vn.com.vieclammienbac.app.data.PartnerFinanceSubLedger
import vn.com.vieclammienbac.app.data.PartnerFinanceSummary
import vn.com.vieclammienbac.app.data.PartnerPortalService
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalAuthContract
import vn.com.vieclammienbac.app.data.PortalAuthService
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PortalRouteGuard
import vn.com.vieclammienbac.app.data.PublicJobsApiException
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.WorkerAccountInfo
import vn.com.vieclammienbac.app.data.WorkerAttendancePunchRequest
import vn.com.vieclammienbac.app.data.WorkerPortalService
import vn.com.vieclammienbac.app.ui.components.DefaultAttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.DefaultAttendancePhotoPreparer
import vn.com.vieclammienbac.app.ui.screens.VlmbAttendanceDateUtils
import vn.com.vieclammienbac.app.ui.screens.collectMissingAttendancePermissions
import vn.com.vieclammienbac.app.ui.screens.computePartnerTotalPages
import vn.com.vieclammienbac.app.ui.screens.formatWorkerAccountStateVi
import vn.com.vieclammienbac.app.ui.screens.formatWorkerGenderVi
import vn.com.vieclammienbac.app.ui.screens.normalizeTelUri
import vn.com.vieclammienbac.app.ui.screens.resolveAttendancePermissionCardState
import java.io.File
import java.io.FileOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PortalAuthAndServicesContractTest {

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

    @Test
    fun hostScopedCookieJar_isolatesCookiesAcrossHostsEvenWhenDomainAttributeSet() {
        val tempFile = File.createTempFile("vlmb_cookies_test", ".enc").apply { deleteOnExit() }
        val jar = HostScopedCookieJar(storageFile = tempFile, cipher = testCipher())

        val uatPortalUrl = "https://x-ai.click/api/auth/login".toHttpUrl()
        val uatBiUrl = "https://bi.x-ai.click/api/auth/session".toHttpUrl()
        val prodPortalUrl = "https://hrpartner.vn/api/auth/session".toHttpUrl()

        // Even if server/proxy ever emitted Domain=.x-ai.click, host-only isolation must hold
        val broadCookie = Cookie.Builder()
            .name("sb-session")
            .value("uat-token-123")
            .domain("x-ai.click")
            .path("/")
            .expiresAt(System.currentTimeMillis() + 3_600_000L)
            .httpOnly()
            .secure()
            .build()
        jar.saveFromResponse(uatPortalUrl, listOf(broadCookie))

        assertEquals(1, jar.loadForRequest(uatPortalUrl).size)
        assertTrue("bi.x-ai.click must NEVER receive x-ai.click cookies", jar.loadForRequest(uatBiUrl).isEmpty())
        assertTrue("hrpartner.vn must NEVER receive x-ai.click cookies", jar.loadForRequest(prodPortalUrl).isEmpty())

        // Persisted encrypted reload preserves host-only isolation
        val reloaded = HostScopedCookieJar(storageFile = tempFile, cipher = testCipher())
        assertEquals(setOf("sb-session"), reloaded.cookieNamesForHost("x-ai.click"))
        assertTrue(reloaded.loadForRequest(uatBiUrl).isEmpty())
    }

    @Test
    fun authLoginAndChangePassword_preserveLeadingZeroCccdAndSendOriginHeader() = runBlocking {
        val server = MockWebServer()
        val loginBodyJson = """
            {
              "ok": true,
              "actor": {
                "app_user_id": "11111111-1111-4111-8111-111111111111",
                "display_name": "Nguyễn Văn An",
                "capabilities": [],
                "scopes": [],
                "self_recruiter_suggestion": null,
                "worker_account": {
                  "cccd_masked": "********0123",
                  "cccd_last4": "0123",
                  "account_state": "ACTIVE",
                  "must_change_password": true,
                  "verified_episode_count": 2
                }
              }
            }
        """.trimIndent()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .addHeader("Set-Cookie", "vlmb_sid=abc; Path=/; HttpOnly")
                .setBody(loginBodyJson)
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(loginBodyJson))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true}"""))
        server.enqueue(MockResponse().setResponseCode(204))
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val jar = HostScopedCookieJar(cipher = testCipher())
        val client = PortalHttpClient(baseUrl = baseUrl, cookieJar = jar)
        val authService = PortalAuthService(client)

        val actor = authService.loginWorker("001199000123", "hrp12345")
        assertTrue(actor.isWorker)
        assertEquals("Nguyễn Văn An", actor.displayName)
        assertEquals("0123", actor.workerAccount?.cccdLast4)
        assertEquals("001199000123", actor.workerAccount?.cccdPlain)
        assertEquals("001199000123", actor.workerAccount?.cccdDisplay)
        assertTrue(actor.mustChangePassword)

        val loginReq = server.takeRequest()
        assertEquals(client.origin, loginReq.getHeader("Origin"))
        val loginBody = JSONObject(loginReq.body.readUtf8())
        assertEquals("001199000123", loginBody.getString("email"))
        assertEquals("worker", loginBody.getString("login_mode"))

        // Session restore preserves unmasked 12-digit CCCD with leading 0
        val restored = authService.fetchSession()
        assertEquals("001199000123", restored?.workerAccount?.cccdPlain)
        assertEquals("001199000123", restored?.workerAccount?.cccdDisplay)
        server.takeRequest()

        // Change password sends exact 3 camelCase keys + cookie + Origin
        authService.changePassword("hrp12345", "NewSecret#2026", "NewSecret#2026")
        val pwReq = server.takeRequest()
        assertEquals(client.origin, pwReq.getHeader("Origin"))
        assertTrue(pwReq.getHeader("Cookie")?.contains("vlmb_sid=abc") == true)
        val pwBody = JSONObject(pwReq.body.readUtf8())
        assertEquals(setOf("currentPassword", "newPassword", "confirmPassword"), pwBody.keys().asSequence().toSet())

        authService.logout()
        val logoutReq = server.takeRequest()
        assertEquals(client.origin, logoutReq.getHeader("Origin"))
        assertFalse(authService.hasStoredSessionCookies())
        assertNull(jar.loadWorkerCccdForHost(baseUrl, "11111111-1111-4111-8111-111111111111", "0123"))
    }

    @Test
    fun workerIdentifierValidation_acceptsCccdWorkerCodeAndUid_andRejectsSpacesOrDiacritics() {
        assertEquals("001199000123", PortalAuthContract.normalizeWorkerIdentifier("001199000123"))
        assertEquals("036198001234", PortalAuthContract.normalizeWorkerIdentifier("  036198001234  "))
        assertEquals("0912345678", PortalAuthContract.normalizeWorkerIdentifier("0912345678"))
        assertEquals("0912345678", PortalAuthContract.normalizeWorkerIdentifier("  +84912345678 "))
        assertEquals("nld-2026-005362", PortalAuthContract.normalizeWorkerIdentifier("NLD-2026-005362"))
        assertEquals("hrp-2026-005362", PortalAuthContract.normalizeWorkerIdentifier("HRP-2026-005362"))
        assertEquals("hrp-2026-005362", PortalAuthContract.normalizeWorkerIdentifier("  HRP-2026-005362 "))
        assertEquals("an.nguyen", PortalAuthContract.normalizeWorkerIdentifier("an.nguyen"))
        assertEquals("an_nguyen-01", PortalAuthContract.normalizeWorkerIdentifier("An_Nguyen-01"))

        assertNull(PortalAuthContract.normalizeWorkerIdentifier(""))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier("   "))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier("an nguyen"))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier("0361 9800 1234"))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier("nguyễn.an"))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier("ân.nguyễn"))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier("ab"))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier(".an.nguyen"))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier("an@nguyen"))
        assertNull(PortalAuthContract.normalizeWorkerIdentifier("a".repeat(49)))
    }

    @Test
    fun workerLogin_supportsWorkerCodeAndCustomUid_normalizesLowercase_andRejectsInvalidIdentifiers() = runBlocking {
        val server = MockWebServer()
        val loginBodyJson = """
            {
              "ok": true,
              "actor": {
                "app_user_id": "22222222-2222-4222-8222-222222222222",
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
        server.enqueue(MockResponse().setResponseCode(200).setBody(loginBodyJson))
        server.enqueue(MockResponse().setResponseCode(200).setBody(loginBodyJson))
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val jar = HostScopedCookieJar(cipher = testCipher())
        val client = PortalHttpClient(baseUrl = baseUrl, cookieJar = jar)
        val authService = PortalAuthService(client)

        // 1. Mã NLĐ (uppercase input normalized to lowercase)
        val actorByCode = authService.loginWorker("  HRP-2026-005362  ", "hrp12345")
        assertTrue(actorByCode.isWorker)
        assertNull("Non-CCCD login must not overwrite cccdPlain", actorByCode.workerAccount?.cccdPlain)
        assertEquals("********0123", actorByCode.workerAccount?.cccdDisplay)
        val codeReq = JSONObject(server.takeRequest().body.readUtf8())
        assertEquals("hrp-2026-005362", codeReq.getString("email"))
        assertEquals("worker", codeReq.getString("login_mode"))

        // 2. Custom UID username
        val actorByUid = authService.loginWorker("an.nguyen", "hrp12345")
        assertTrue(actorByUid.isWorker)
        assertNull("Non-CCCD login must not overwrite cccdPlain", actorByUid.workerAccount?.cccdPlain)
        val uidReq = JSONObject(server.takeRequest().body.readUtf8())
        assertEquals("an.nguyen", uidReq.getString("email"))
        assertEquals("worker", uidReq.getString("login_mode"))

        // 3. Rejects spaces & Vietnamese diacritics client-side without hitting server
        listOf("an nguyen", "0361 9800 1234", "nguyễn.an", "hồ.văn.an").forEach { bad ->
            val ex = try {
                authService.loginWorker(bad, "hrp12345")
                null
            } catch (e: PortalApiException) {
                e
            }
            assertNotNull("Expected rejection for '$bad'", ex)
            assertEquals(400, ex!!.statusCode)
            assertEquals("WORKER_IDENTIFIER_INVALID", ex.backendCode)
            assertEquals(PortalAuthContract.WORKER_IDENTIFIER_ERROR_MESSAGE, ex.message)
        }
        assertEquals(2, server.requestCount)
    }

    @Test
    fun authLogin_rejectsHrpInternalActorOnPortalSurface() {
        val json = JSONObject(
            """
            {
              "ok": true,
              "actor": {
                "app_user_id": "11111111-1111-4111-8111-111111111111",
                "display_name": "Nhân viên HRP"
              }
            }
            """.trimIndent()
        )
        val ex = try {
            PortalAuthContract.parseActorEnvelope(json)
            null
        } catch (e: PortalApiException) {
            e
        }
        assertNotNull(ex)
        assertEquals(403, ex!!.statusCode)
    }

    @Test
    fun routeGuard_ordersJobsFirstAndBlocksCtvFromVendorOnlyRoutes() {
        val ctv = PortalActor(
            appUserId = "c1",
            displayName = "CTV Minh Anh",
            partnerAccount = PartnerAccountInfo("COLLABORATOR", "ctv_01", "ACTIVE", false)
        )
        val vendor = PortalActor(
            appUserId = "v1",
            displayName = "VD DHR",
            partnerAccount = PartnerAccountInfo("VENDOR", "dhr.vd", "ACTIVE", false)
        )
        val worker = PortalActor(
            appUserId = "w1",
            displayName = "Nguyễn Văn A",
            workerAccount = WorkerAccountInfo("********0123", "0123", "ACTIVE", false, 1)
        )

        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.tabsForRole(worker).first())
        assertEquals(
            listOf(
                PortalAppTab.JOBS,
                PortalAppTab.WORKER_PAYROLL,
                PortalAppTab.WORKER_ATTENDANCE,
                PortalAppTab.WORKER_REFERRALS,
                PortalAppTab.WORKER_PROFILE
            ),
            PortalRouteGuard.tabsForRole(worker)
        )
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.defaultLandingTab(worker))
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.tabsForRole(vendor).first())
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.tabsForRole(ctv).first())

        val ctvTabs = PortalRouteGuard.tabsForRole(ctv)
        assertTrue(PortalAppTab.PARTNER_FINANCE in ctvTabs)
        assertFalse(PortalAppTab.PARTNER_RECRUITMENT in ctvTabs)
        assertFalse(PortalAppTab.PARTNER_WORKERS in ctvTabs)
        assertFalse(PortalAppTab.WORKER_ATTENDANCE in ctvTabs)
        assertFalse(PortalAppTab.WORKER_ATTENDANCE in PortalRouteGuard.tabsForRole(vendor))
        assertFalse(PortalAppTab.WORKER_ATTENDANCE in PortalRouteGuard.tabsForRole(null))
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/attendance", null) is DeepLinkDecision.Denied)
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/attendance", vendor) is DeepLinkDecision.Denied)
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/attendance", ctv) is DeepLinkDecision.Denied)

        val allowedCtvFinance = PortalRouteGuard.resolveDeepLink("/partner/finance", ctv)
        assertTrue(allowedCtvFinance is DeepLinkDecision.OpenTab)
        assertEquals(PortalAppTab.PARTNER_FINANCE, (allowedCtvFinance as DeepLinkDecision.OpenTab).tab)

        val deniedRecruitment = PortalRouteGuard.resolveDeepLink("/partner/recruitment", ctv)
        assertTrue(deniedRecruitment is DeepLinkDecision.Denied)
        assertEquals(PortalAppTab.PARTNER_PROFILE, (deniedRecruitment as DeepLinkDecision.Denied).fallbackTab)

        val deniedWorkers = PortalRouteGuard.resolveDeepLink("/partner/workers", ctv)
        assertTrue(deniedWorkers is DeepLinkDecision.Denied)
        assertEquals(PortalAppTab.PARTNER_PROFILE, (deniedWorkers as DeepLinkDecision.Denied).fallbackTab)

        val allowedVendor = PortalRouteGuard.resolveDeepLink("/partner/finance", vendor)
        assertTrue(allowedVendor is DeepLinkDecision.OpenTab)
        assertEquals(PortalAppTab.PARTNER_FINANCE, (allowedVendor as DeepLinkDecision.OpenTab).tab)
    }

    @Test
    fun workerApply_handlesMissingPhone422AndRetainsSameIdempotencyKey() = runBlocking {
        val slug = "cong-ty-tnhh-luxshare-ict-11111111-1111-4111-8111-111111111111"
        val appId = "77777777-7777-4777-8777-777777777777"
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(422)
                .setHeader("Content-Type", "application/json")
                .setBody("""{"code":"APPLICATION_VALIDATION_FAILED","field":"applicant_phone"}""")
        )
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
                        "submitted_at": "2026-12-03T09:00:00Z",
                        "idempotent_replay": false
                      }
                    }
                    """.trimIndent()
                )
        )
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val jobsService = PublicJobsPortalService(baseUrl = baseUrl, client = httpClient.okHttpClient)
        val sameKey = "vlmb_worker_apply_idemp_00001234"

        val ex = try {
            jobsService.submitWorkerProfileQuickApply(slug = slug, supplementalPhone = null, idempotencyKey = sameKey)
            null
        } catch (e: PublicJobsApiException) {
            e
        }
        assertNotNull(ex)
        assertEquals(422, ex!!.statusCode)
        assertEquals("applicant_phone", ex.field)

        val res = jobsService.submitWorkerProfileQuickApply(
            slug = slug,
            supplementalPhone = "0964 984 866",
            idempotencyKey = sameKey
        )
        assertEquals(appId, res.applicationId)

        val req1 = server.takeRequest()
        val req2 = server.takeRequest()
        assertEquals(sameKey, req1.getHeader("Idempotency-Key"))
        assertEquals(sameKey, req2.getHeader("Idempotency-Key"))
        assertEquals(httpClient.origin, req1.getHeader("Origin"))
        val body1 = JSONObject(req1.body.readUtf8())
        assertTrue(body1.getBoolean("use_worker_profile"))
        assertFalse(body1.has("applicant_phone"))
        val body2 = JSONObject(req2.body.readUtf8())
        assertEquals("0964984866", body2.getString("applicant_phone"))
    }

    @Test
    fun workerAttendance_multipartPunchAnd410ExpiredPhotoContract() = runBlocking {
        val server = MockWebServer()
        val eventId = "22222222-2222-4222-8222-222222222222"
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"ok":true,"event_id":"$eventId","punch_type":"CHECK_IN","recorded_at":"2026-12-03T02:00:00Z","replayed":false}""")
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(410)
                .setBody("""{"ok":false,"code":"WORKER_ATTENDANCE_PHOTO_EXPIRED"}""")
        )
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val workerService = WorkerPortalService(httpClient)

        val jpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
        val punchRes = workerService.recordAttendancePunch(
            WorkerAttendancePunchRequest(
                clientRequestId = "66666666-6666-4666-8666-666666666666",
                punchType = "CHECK_IN",
                latitude = 21.314,
                longitude = 105.68,
                accuracyMeters = 12.0,
                gpsCapturedAtUtc = "2026-12-03T02:00:00.000Z",
                entryId = "99999999-9999-4999-8999-999999999999",
                photoJpegBytes = jpegBytes
            )
        )
        assertEquals(eventId, punchRes.eventId)

        val punchReq = server.takeRequest()
        assertEquals(httpClient.origin, punchReq.getHeader("Origin"))
        val rawBody = punchReq.body.readUtf8()
        assertTrue(rawBody.contains("name=\"metadata\""))
        assertTrue(rawBody.contains("name=\"photo\""))
        assertTrue(rawBody.contains("66666666-6666-4666-8666-666666666666"))

        val photoEx = try {
            workerService.fetchAttendancePhoto(eventId)
            null
        } catch (e: PortalApiException) {
            e
        }
        assertNotNull(photoEx)
        assertTrue(photoEx!!.isExpiredPhoto)
        assertEquals("Ảnh chấm công chỉ hiển thị trong 60 ngày.", photoEx.message)
    }

    @Test
    fun mapPortalHttpError_mapsAllAttendanceCodesAndHidesRawCodeFromUser() {
        val indeterminate = PortalHttpClient.mapPortalHttpError(
            503,
            """{"ok":false,"code":"WORKER_ATTENDANCE_COMMIT_INDETERMINATE"}"""
        )
        assertTrue(indeterminate.isRetryableSamePunch)
        assertFalse(indeterminate.isConflictReloadNeeded)
        assertTrue(indeterminate.message.contains("Gửi lại"))

        val storageErr = PortalHttpClient.mapPortalHttpError(
            503,
            """{"ok":false,"code":"WORKER_ATTENDANCE_STORAGE_UNAVAILABLE"}"""
        )
        assertTrue(storageErr.isRetryableSamePunch)
        assertTrue(storageErr.message.contains("gián đoạn"))

        val nonRetryable400s = listOf(
            "WORKER_ATTENDANCE_OUT_OF_RADIUS" to "200 m",
            "WORKER_ATTENDANCE_GPS_INVALID" to "GPS",
            "WORKER_ATTENDANCE_GPS_FUTURE_TIMESTAMP" to "lệch giờ",
            "WORKER_ATTENDANCE_PHOTO_SIZE_MISMATCH" to "Kích thước ảnh",
            "WORKER_ATTENDANCE_PHOTO_SHA256_MISMATCH" to "truyền tải"
        )
        nonRetryable400s.forEach { (code, expectedSnippet) ->
            val ex = PortalHttpClient.mapPortalHttpError(400, """{"ok":false,"code":"$code"}""")
            assertFalse("400 $code must NOT retry same punch", ex.isRetryableSamePunch)
            assertFalse(ex.isConflictReloadNeeded)
            assertTrue("Expected '$expectedSnippet' in '${ex.message}'", ex.message.contains(expectedSnippet))
        }

        val conflict409s = listOf(
            "WORKER_ATTENDANCE_SHIFT_PROJECT_MISMATCH",
            "WORKER_ATTENDANCE_PROJECT_CHANGED",
            "WORKER_ATTENDANCE_EPISODE_MISMATCH",
            "WORKER_ATTENDANCE_IDEMPOTENCY_CONFLICT"
        )
        conflict409s.forEach { code ->
            val ex = PortalHttpClient.mapPortalHttpError(409, """{"ok":false,"code":"$code"}""")
            assertFalse("409 $code must NOT retry same punch", ex.isRetryableSamePunch)
            assertTrue("409 $code must trigger context reload", ex.isConflictReloadNeeded)
            assertFalse(ex.message.contains(code))
        }

        val tooLarge = PortalHttpClient.mapPortalHttpError(413, """{"ok":false,"code":"WORKER_ATTENDANCE_INVALID"}""")
        assertFalse(tooLarge.isRetryableSamePunch)
        assertTrue(tooLarge.message.contains("vượt quá dung lượng"))

        val unknownFallback = PortalHttpClient.mapPortalHttpError(500, """{"ok":false,"code":"RAW_INTERNAL_SQL_ERR"}""")
        assertFalse("User-facing message must not expose raw backend code", unknownFallback.message.contains("RAW_INTERNAL_SQL_ERR"))
        assertEquals("RAW_INTERNAL_SQL_ERR", unknownFallback.backendCode)
    }

    @Test
    fun portalHttpClient_multipartUses90sHttp11AndAttachesNonPiiDiagnostic() = runBlocking {
        val defaultClient = PortalHttpClient(baseUrl = "https://x-ai.click", cookieJar = HostScopedCookieJar(cipher = testCipher()))
        assertEquals(90_000, defaultClient.multipartOkHttpClient.callTimeoutMillis)
        assertEquals(90_000, defaultClient.multipartOkHttpClient.readTimeoutMillis)
        assertEquals(90_000, defaultClient.multipartOkHttpClient.writeTimeoutMillis)
        assertEquals(listOf(okhttp3.Protocol.HTTP_1_1), defaultClient.multipartOkHttpClient.protocols)

        val server = MockWebServer()
        server.enqueue(MockResponse().setSocketPolicy(okhttp3.mockwebserver.SocketPolicy.NO_RESPONSE))
        server.start()
        servers.add(server)

        val jar = HostScopedCookieJar(cipher = testCipher())
        val shortOkHttp = okhttp3.OkHttpClient.Builder()
            .readTimeout(150, java.util.concurrent.TimeUnit.MILLISECONDS)
            .cookieJar(jar)
            .build()
        val httpClient = PortalHttpClient(
            baseUrl = server.url("/").toString().trimEnd('/'),
            cookieJar = jar,
            client = shortOkHttp
        )
        val service = WorkerPortalService(httpClient)
        val ex = try {
            service.recordAttendancePunch(
                WorkerAttendancePunchRequest(
                    clientRequestId = "66666666-6666-4666-8666-666666666666",
                    punchType = "CHECK_IN",
                    latitude = 21.314567,
                    longitude = 105.681234,
                    accuracyMeters = 10.0,
                    gpsCapturedAtUtc = "2026-12-03T02:00:00.000Z",
                    entryId = "99999999-9999-4999-8999-999999999999",
                    photoJpegBytes = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xD9.toByte())
                )
            )
            null
        } catch (e: PortalApiException) {
            e
        }
        assertNotNull(ex)
        val diag = ex!!.diagnostic
        assertNotNull(diag)
        assertEquals("punch_upload", diag!!.step)
        assertEquals("/api/worker/attendance/punch", diag.endpoint)
        assertEquals(0, diag.httpStatus)
        assertEquals("NETWORK_TIMEOUT", diag.backendErrorCode)
        assertNotNull(diag.ioExceptionClass)
        assertTrue((diag.payloadBytes ?: 0L) > 0L)
        val line = diag.toNonPiiLine()
        assertFalse(line.contains("21.314567"))
        assertFalse(line.contains("105.681234"))
    }

    @Test
    fun defaultAttendancePhotoPreparer_rotatesExifValidatesJpegAndDeletesTempFile() = runBlocking {
        val tempFile = File.createTempFile("vlmb_exif_test", ".jpg")
        val srcBitmap = Bitmap.createBitmap(240, 120, Bitmap.Config.ARGB_8888)
        FileOutputStream(tempFile).use { out ->
            srcBitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        srcBitmap.recycle()

        ExifInterface(tempFile.absolutePath).apply {
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_ROTATE_90.toString())
            saveAttributes()
        }

        val result = DefaultAttendancePhotoPreparer.readAndCompressJpeg(tempFile)
        assertTrue(result.isSuccess)
        assertFalse("Temp photo file must be deleted after reading", tempFile.exists())

        val bytes = result.getOrThrow()
        assertTrue(DefaultAttendancePhotoPreparer.isStrictBackendSafeJpeg(bytes))
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        assertNotNull(decoded)
        assertEquals(120, decoded!!.width)
        assertEquals(240, decoded.height)
        decoded.recycle()

        val missing = DefaultAttendancePhotoPreparer.readAndCompressJpeg(tempFile)
        assertTrue(missing.isFailure)
    }

    @Test
    fun defaultAttendanceLocationProvider_checksEnabledAndRespectsPolicyMaxAge() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val shadow = Shadows.shadowOf(manager)

        shadow.setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        shadow.setProviderEnabled(LocationManager.NETWORK_PROVIDER, false)
        assertFalse(DefaultAttendanceLocationProvider.isLocationEnabled(context))
        val disabledResult = DefaultAttendanceLocationProvider.captureFreshFixInternal(
            context = context,
            maxGpsAgeSeconds = 60,
            primaryTimeoutMs = 20L,
            fallbackTimeoutMs = 20L,
            singleTimeoutMs = 20L
        )
        assertTrue(disabledResult.isFailure)

        shadow.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        shadow.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)
        assertTrue(DefaultAttendanceLocationProvider.isLocationEnabled(context))

        val now = System.currentTimeMillis()
        val staleFor20sPolicy = Location(LocationManager.NETWORK_PROVIDER).apply {
            latitude = 21.314
            longitude = 105.68
            accuracy = 15f
            time = now - 12_000L
        }
        shadow.setLastKnownLocation(LocationManager.NETWORK_PROVIDER, staleFor20sPolicy)

        // With maxGpsAgeSeconds = 20, maxCacheAgeMs = (20_000 - 15_000) = 5_000ms -> 12s old cache is rejected
        val rejected = DefaultAttendanceLocationProvider.captureFreshFixInternal(
            context = context,
            maxGpsAgeSeconds = 20,
            primaryTimeoutMs = 20L,
            fallbackTimeoutMs = 20L,
            singleTimeoutMs = 20L
        )
        assertTrue(rejected.isFailure)

        // With maxGpsAgeSeconds = 60, maxCacheAgeMs = 45_000ms -> 12s old network fallback cache succeeds
        val accepted = DefaultAttendanceLocationProvider.captureFreshFixInternal(
            context = context,
            maxGpsAgeSeconds = 60,
            primaryTimeoutMs = 20L,
            fallbackTimeoutMs = 20L,
            singleTimeoutMs = 20L
        )
        assertTrue(accepted.isSuccess)
        assertEquals(21.314, accepted.getOrThrow().latitude, 0.0001)
    }

    @Test
    fun defaultAttendanceLocationProvider_prefersSharperGpsFixOverCoarse100mCache() = runBlocking {
        val context = RuntimeEnvironment.getApplication()
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val shadow = Shadows.shadowOf(manager)

        shadow.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        shadow.setProviderEnabled(LocationManager.NETWORK_PROVIDER, true)

        val now = System.currentTimeMillis()
        shadow.setLastKnownLocation(
            LocationManager.NETWORK_PROVIDER,
            Location(LocationManager.NETWORK_PROVIDER).apply {
                latitude = 21.300
                longitude = 105.600
                accuracy = 100f
                time = now - 3_000L
            }
        )
        shadow.setLastKnownLocation(
            LocationManager.GPS_PROVIDER,
            Location(LocationManager.GPS_PROVIDER).apply {
                latitude = 21.315
                longitude = 105.685
                accuracy = 12f
                time = now - 4_000L
            }
        )

        val resolved = DefaultAttendanceLocationProvider.captureFreshFixInternal(
            context = context,
            maxGpsAgeSeconds = 60,
            maxAccuracyMeters = 50,
            primaryTimeoutMs = 20L,
            fallbackTimeoutMs = 20L,
            singleTimeoutMs = 20L
        )
        assertTrue(resolved.isSuccess)
        val fix = resolved.getOrThrow()
        assertEquals(21.315, fix.latitude, 0.0001)
        assertEquals(12.0, fix.accuracyMeters, 0.1)
    }

    @Test
    fun attendancePermissions_collectMissingAndResolveRecoveryCardStates() {
        // All granted & photo required -> nothing missing
        assertEquals(
            emptyList<String>(),
            collectMissingAttendancePermissions(
                hasAnyLocation = true,
                hasFineLocation = true,
                hasCamera = true,
                photoRequired = true
            ).toList()
        )
        // Missing both location & camera when photo required
        assertEquals(
            listOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.CAMERA
            ),
            collectMissingAttendancePermissions(
                hasAnyLocation = false,
                hasFineLocation = false,
                hasCamera = false,
                photoRequired = true
            ).toList()
        )
        // Approximate-only upgrades to fine+coarse; camera skipped when photo not required
        assertEquals(
            listOf(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION
            ),
            collectMissingAttendancePermissions(
                hasAnyLocation = true,
                hasFineLocation = false,
                hasCamera = false,
                photoRequired = false
            ).toList()
        )

        // All OK + GPS on -> null (no recovery banner)
        assertNull(
            resolveAttendancePermissionCardState(
                hasAnyLocation = true,
                hasFineLocation = true,
                hasCamera = true,
                photoRequired = true,
                isLocationEnabled = true,
                locationPermanentlyDenied = false,
                cameraPermanentlyDenied = false
            )
        )
        // Denied location (rationale available) -> prompt button only
        val locDenied = resolveAttendancePermissionCardState(
            hasAnyLocation = false,
            hasFineLocation = false,
            hasCamera = true,
            photoRequired = true,
            isLocationEnabled = true,
            locationPermanentlyDenied = false,
            cameraPermanentlyDenied = false
        )!!
        assertEquals("Chưa có quyền Vị trí", locDenied.title)
        assertTrue(locDenied.canPromptPermissions)
        assertFalse(locDenied.needsAppSettings)
        assertFalse(locDenied.needsLocationSettings)

        // Permanently denied location -> Settings button only
        val locPermDenied = resolveAttendancePermissionCardState(
            hasAnyLocation = false,
            hasFineLocation = false,
            hasCamera = true,
            photoRequired = true,
            isLocationEnabled = true,
            locationPermanentlyDenied = true,
            cameraPermanentlyDenied = false
        )!!
        assertFalse(locPermDenied.canPromptPermissions)
        assertTrue(locPermDenied.needsAppSettings)

        // Approximate-only -> clear Vietnamese guidance
        val approxOnly = resolveAttendancePermissionCardState(
            hasAnyLocation = true,
            hasFineLocation = false,
            hasCamera = true,
            photoRequired = true,
            isLocationEnabled = true,
            locationPermanentlyDenied = false,
            cameraPermanentlyDenied = false
        )!!
        assertEquals("Chỉ đang cấp Vị trí gần đúng", approxOnly.title)
        assertTrue(approxOnly.message.contains("Vị trí chính xác"))

        // GPS off with permissions granted -> Bật GPS button only
        val gpsOff = resolveAttendancePermissionCardState(
            hasAnyLocation = true,
            hasFineLocation = true,
            hasCamera = true,
            photoRequired = true,
            isLocationEnabled = false,
            locationPermanentlyDenied = false,
            cameraPermanentlyDenied = false
        )!!
        assertEquals("Vị trí (GPS) đang tắt", gpsOff.title)
        assertFalse(gpsOff.canPromptPermissions)
        assertFalse(gpsOff.needsAppSettings)
        assertTrue(gpsOff.needsLocationSettings)

        // Camera permanently denied while location denied (not permanent) -> both actions visible
        val mixed = resolveAttendancePermissionCardState(
            hasAnyLocation = false,
            hasFineLocation = false,
            hasCamera = false,
            photoRequired = true,
            isLocationEnabled = false,
            locationPermanentlyDenied = false,
            cameraPermanentlyDenied = true
        )!!
        assertTrue(mixed.canPromptPermissions)
        assertTrue(mixed.needsAppSettings)
        assertTrue(mixed.needsLocationSettings)
    }

    @Test
    fun formatWorkerAccountStateVi_mapsBackendStatesForWorkers() {
        assertEquals("Đang hoạt động", formatWorkerAccountStateVi("ACTIVE"))
        assertEquals("Đang hoạt động", formatWorkerAccountStateVi(null))
        assertEquals("Chờ kích hoạt", formatWorkerAccountStateVi("PENDING"))
        assertEquals("Đang tạm khóa", formatWorkerAccountStateVi("LOCKED"))
        assertEquals("Đang tạm khóa", formatWorkerAccountStateVi("SUSPENDED"))
        assertEquals("Ngừng hoạt động", formatWorkerAccountStateVi("DISABLED"))
    }

    @Test
    fun formatWorkerGenderVi_mapsBackendGendersToVietnamese() {
        assertEquals("Nam", formatWorkerGenderVi("MALE"))
        assertEquals("Nữ", formatWorkerGenderVi("FEMALE"))
        assertEquals("Nữ", formatWorkerGenderVi("female"))
        assertEquals("Khác", formatWorkerGenderVi("OTHER"))
        assertNull(formatWorkerGenderVi(null))
        assertNull(formatWorkerGenderVi("   "))
    }

    @Test
    fun partnerFinanceOverview_parsesPr74FieldsAndLegacyFallback() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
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
                          "payable_minor": "12000000",
                          "sub_ledger_advance_minor": "0",
                          "shared_advance_balance_minor": "500000",
                          "shared_advance_movement_count": 1,
                          "sub_ledger_count": 1,
                          "has_any_ledger": true,
                          "overdue_payable_minor": "1500000",
                          "overdue_entry_count": 2
                        },
                        "sub_ledgers": [
                          {
                            "book_key": "PRJ_LUX:SEASONAL",
                            "ledger_scope": "PROJECT_ACCOUNTANT",
                            "project_id": "PRJ_LUX",
                            "project_display_name": "Luxshare ICT",
                            "contract_type": "SEASONAL",
                            "current_balance_minor": "12000000",
                            "balance_direction": "PAYABLE",
                            "payable_minor": "12000000",
                            "advance_minor": "0",
                            "entry_count": 4,
                            "latest_effective_date": "2026-12-03",
                            "overdue_payable_minor": "1500000",
                            "overdue_entry_count": 2
                          }
                        ],
                        "available_projects": [
                          {"project_id": "PRJ_LUX", "display_name": "Luxshare ICT", "active": true}
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "overview": {
                        "authorization_date": "2026-12-03",
                        "vendor": {"vendor_id": "v-legacy", "display_name": "VD Legacy"},
                        "summary": {
                          "payable_minor": "5000000",
                          "sub_ledger_advance_minor": "0",
                          "shared_advance_balance_minor": "0",
                          "shared_advance_movement_count": 0,
                          "sub_ledger_count": 1,
                          "has_any_ledger": true
                        },
                        "sub_ledgers": [
                          {
                            "book_key": "PRJ_1:OFFICIAL",
                            "ledger_scope": "PROJECT_ACCOUNTANT",
                            "project_id": "PRJ_1",
                            "project_display_name": "Foxconn",
                            "contract_type": "OFFICIAL",
                            "current_balance_minor": "5000000",
                            "balance_direction": "PAYABLE",
                            "payable_minor": "5000000",
                            "advance_minor": "0",
                            "entry_count": 1,
                            "latest_effective_date": "2026-12-01"
                          }
                        ],
                        "available_projects": []
                      }
                    }
                    """.trimIndent()
                )
        )
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = PartnerPortalService(httpClient)

        val v2 = service.fetchFinanceOverview()
        assertEquals("CTV Minh Anh", v2.vendorDisplayName)
        assertEquals("COLLABORATOR", v2.partner?.partnerKind)
        assertEquals("ctv-1", v2.partner?.partnerId)
        assertEquals("TNCN", v2.partner?.taxType)
        assertEquals(1, v2.periods.size)
        assertEquals("per-2026-12", v2.periods[0].periodId)
        assertEquals("Kỳ 12/2026", v2.periods[0].label)
        assertEquals("OPEN", v2.periods[0].status)
        assertEquals("1500000", v2.summary.overduePayableMinor)
        assertEquals(2, v2.summary.overdueEntryCount)
        assertEquals("1500000", v2.subLedgers[0].overduePayableMinor)
        assertEquals(2, v2.subLedgers[0].overdueEntryCount)

        val legacy = service.fetchFinanceOverview()
        assertEquals("VD Legacy", legacy.vendorDisplayName)
        assertNull(legacy.partner)
        assertTrue(legacy.periods.isEmpty())
        assertNull(legacy.summary.overduePayableMinor)
        assertEquals(0, legacy.summary.overdueEntryCount)
        assertNull(legacy.subLedgers[0].overduePayableMinor)
        assertEquals(0, legacy.subLedgers[0].overdueEntryCount)
    }

    @Test
    fun partnerFinanceTransactions_sendsPeriodIdWithoutMonthAndDueStatus_andParsesPr74Fields() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "transactions": {
                        "filters": {
                          "month": null,
                          "period_id": "per-2026-12",
                          "due_status": "OVERDUE"
                        },
                        "pagination": {"page": 1, "page_size": 25, "total_count": 1, "total_pages": 1},
                        "items": [
                          {
                            "transaction_id": "tx-rev-1",
                            "source_kind": "SUB_LEDGER",
                            "ledger_scope": "PROJECT_ACCOUNTANT",
                            "effective_date": "2026-12-01",
                            "document_no": "CN-2026-009",
                            "project_display_name": "Luxshare ICT",
                            "contract_type": "SEASONAL",
                            "transaction_type": "OBLIGATION",
                            "transaction_category": "REVERSAL",
                            "amount_minor": "3500000",
                            "balance_delta_minor": "-3500000",
                            "balance_after_minor": "8500000",
                            "is_reversed": true,
                            "due_date": "2026-11-25",
                            "reference_document_no": "REF-88",
                            "tax_type": "VAT",
                            "remaining_payable_minor": "3500000",
                            "due_status": "OVERDUE",
                            "overdue_days": 8,
                            "reversed_document_no": "CN-2026-001"
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "transactions": {
                        "filters": {"month": "2026-11", "period_id": null, "due_status": null},
                        "pagination": {"page": 1, "page_size": 25, "total_count": 0, "total_pages": 1},
                        "items": []
                      }
                    }
                    """.trimIndent()
                )
        )
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = PartnerPortalService(httpClient)

        val pageV2 = service.fetchFinanceTransactions(
            month = "2026-12",
            periodId = "per-2026-12",
            dueStatus = "overdue"
        )
        val req1 = server.takeRequest()
        val path1 = req1.path.orEmpty()
        assertTrue(path1.contains("period_id=per-2026-12"))
        assertFalse("period_id must exclude month query param", path1.contains("month="))
        assertTrue(path1.contains("due_status=OVERDUE"))

        assertNull(pageV2.month)
        assertEquals("per-2026-12", pageV2.periodId)
        assertEquals("OVERDUE", pageV2.dueStatus)
        assertEquals(1, pageV2.items.size)
        val item = pageV2.items.single()
        assertTrue(item.isReversed)
        assertEquals("2026-11-25", item.dueDate)
        assertEquals("REF-88", item.referenceDocumentNo)
        assertEquals("VAT", item.taxType)
        assertEquals("3500000", item.remainingPayableMinor)
        assertEquals("OVERDUE", item.dueStatus)
        assertEquals(8, item.overdueDays)
        assertEquals("CN-2026-001", item.reversedDocumentNo)

        val pageLegacy = service.fetchFinanceTransactions(
            month = "2026-11",
            periodId = null,
            dueStatus = "all"
        )
        val req2 = server.takeRequest()
        val path2 = req2.path.orEmpty()
        assertTrue(path2.contains("month=2026-11"))
        assertFalse(path2.contains("period_id="))
        assertFalse(path2.contains("due_status="))
        assertEquals("2026-11", pageLegacy.month)
        assertNull(pageLegacy.periodId)
        assertNull(pageLegacy.dueStatus)
    }

    @Test
    fun partnerFinanceMonthlyReport_handlesNullFiltersMonthAndPeriodWindow_vsLegacyMonth() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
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
                          "sub_ledger_count": 1,
                          "obligations_in_month_minor": "10000000",
                          "paid_in_month_minor": "4000000",
                          "advanced_in_month_minor": "0",
                          "closing_payable_minor": "6000000",
                          "closing_advance_minor": "0",
                          "overdue_payable_minor": "2000000",
                          "overdue_entry_count": 1
                        },
                        "rows": [
                          {
                            "book_key": "PRJ_1:SEASONAL",
                            "project_id": "PRJ_1",
                            "project_display_name": "Luxshare ICT",
                            "contract_type": "SEASONAL",
                            "balance_before_month_minor": "0",
                            "obligations_in_month_minor": "10000000",
                            "paid_and_advanced_in_month_minor": "4000000",
                            "closing_balance_minor": "6000000",
                            "closing_direction": "PAYABLE",
                            "in_month_entry_count": 3,
                            "overdue_payable_minor": "2000000",
                            "overdue_entry_count": 1
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "report": {
                        "filters": {"month": "2026-11", "project_id": null, "contract_type": "all"},
                        "totals": {
                          "sub_ledger_count": 0,
                          "obligations_in_month_minor": "0",
                          "paid_in_month_minor": "0",
                          "advanced_in_month_minor": "0",
                          "closing_payable_minor": "0",
                          "closing_advance_minor": "0"
                        },
                        "rows": []
                      }
                    }
                    """.trimIndent()
                )
        )
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = PartnerPortalService(httpClient)

        val periodReport = service.fetchFinanceMonthlyReport(month = "2026-12", periodId = "per-2026-12")
        val req1 = server.takeRequest()
        val path1 = req1.path.orEmpty()
        assertTrue(path1.contains("period_id=per-2026-12"))
        assertFalse("period_id query must not send month", path1.contains("month="))

        assertNull("JSON filters.month: null must become Kotlin null, not \"null\"", periodReport.month)
        assertEquals("VAT", periodReport.partner?.taxType)
        assertEquals("per-2026-12", periodReport.period?.periodId)
        assertEquals("2026-12", periodReport.period?.periodCode)
        assertEquals("Kỳ 12/2026", periodReport.period?.label)
        assertEquals("2026-12-01", periodReport.period?.startDate)
        assertEquals("2026-12-31", periodReport.period?.endDate)
        assertEquals("OPEN", periodReport.period?.status)
        assertNull(periodReport.period?.month)
        assertEquals("2000000", periodReport.totals.overduePayableMinor)
        assertEquals(1, periodReport.totals.overdueEntryCount)
        assertEquals("2000000", periodReport.rows.single().overduePayableMinor)
        assertEquals(1, periodReport.rows.single().overdueEntryCount)

        val legacyReport = service.fetchFinanceMonthlyReport(month = "2026-11", periodId = null)
        val req2 = server.takeRequest()
        val path2 = req2.path.orEmpty()
        assertTrue(path2.contains("month=2026-11"))
        assertFalse(path2.contains("period_id="))
        assertEquals("2026-11", legacyReport.month)
        assertNull(legacyReport.period)
        assertNull(legacyReport.partner)
    }

    @Test
    fun partnerFinanceFormatters_formatsPr74LabelsAndDirections() {
        assertEquals("Đối tác đang dư ứng", PartnerFinanceFormatters.directionLabel("ADVANCE"))
        assertEquals("HRP còn phải trả", PartnerFinanceFormatters.directionLabel("PAYABLE"))
        assertEquals("Cân bằng", PartnerFinanceFormatters.directionLabel("BALANCED"))

        assertEquals("Thuế GTGT (VAT)", PartnerFinanceFormatters.taxTypeLabel("VAT"))
        assertEquals("Thuế TNCN", PartnerFinanceFormatters.taxTypeLabel("TNCN"))
        assertEquals("Chưa phân loại thuế", PartnerFinanceFormatters.taxTypeLabel(null))

        assertEquals("Quá hạn 5 ngày", PartnerFinanceFormatters.dueStatusLabel("OVERDUE", 5))
        assertEquals("Quá hạn", PartnerFinanceFormatters.dueStatusLabel("OVERDUE", null))
        assertEquals("Quá hạn", PartnerFinanceFormatters.dueStatusLabel("OVERDUE", 0))
        assertEquals("Đến hạn hôm nay", PartnerFinanceFormatters.dueStatusLabel("DUE_TODAY"))
        assertEquals("Chưa đến hạn", PartnerFinanceFormatters.dueStatusLabel("UPCOMING"))
        assertEquals("Đã tất toán", PartnerFinanceFormatters.dueStatusLabel("PAID"))
        assertEquals("Không có hạn", PartnerFinanceFormatters.dueStatusLabel("NO_DUE_DATE"))
        assertNull(PartnerFinanceFormatters.dueStatusLabel(null))

        assertEquals("Đang mở", PartnerFinanceFormatters.periodStatusLabel("OPEN"))
        assertEquals("Đã khóa sổ", PartnerFinanceFormatters.periodStatusLabel("CLOSED"))
        assertEquals("Phát sinh công nợ", PartnerFinanceFormatters.transactionCategoryLabel("OBLIGATION"))
        assertEquals("Phiếu đảo", PartnerFinanceFormatters.transactionCategoryLabel("REVERSAL"))

        assertEquals("Dư ứng chung", PartnerFinanceFormatters.ledgerScopeLabel("SHARED_ADVANCE"))
        assertEquals("Sổ chưa phân bổ dự án", PartnerFinanceFormatters.ledgerScopeLabel("LEGACY_UNALLOCATED"))
        assertEquals("Sổ theo dự án", PartnerFinanceFormatters.ledgerScopeLabel("PROJECT_ACCOUNTANT"))
        assertEquals("5.000.000.000 ₫", PartnerFinanceFormatters.formatVndMinor("5000000000"))
        assertTrue(PartnerFinanceFormatters.isPositiveMinor("5000000000"))
        assertFalse(PartnerFinanceFormatters.isPositiveMinor("0"))
    }

    @Test
    fun mapPortalHttpError_keepsInvalidCurrentPasswordAuthenticatedAndMapsWeakPassword() {
        val invalidCurrentPw = PortalHttpClient.mapPortalHttpError(
            401,
            """{"ok":false,"code":"AUTH_INVALID_CURRENT_PASSWORD"}"""
        )
        assertFalse("Wrong current password must NOT expire session", invalidCurrentPw.isSessionExpired)
        assertEquals("Mật khẩu hiện tại chưa chính xác.", invalidCurrentPw.message)

        val invalidCredentials = PortalHttpClient.mapPortalHttpError(
            401,
            """{"ok":false,"code":"AUTH_INVALID_CREDENTIALS"}"""
        )
        assertFalse(invalidCredentials.isSessionExpired)

        val weakPw = PortalHttpClient.mapPortalHttpError(
            422,
            """{"ok":false,"code":"AUTH_PASSWORD_TOO_WEAK"}"""
        )
        assertFalse(weakPw.isSessionExpired)
        assertEquals(
            "Mật khẩu mới cần tối thiểu 8 ký tự và không được trùng mật khẩu mặc định.",
            weakPw.message
        )

        val unauth1 = PortalHttpClient.mapPortalHttpError(401, """{"ok":false,"code":"AUTH_UNAUTHENTICATED"}""")
        val unauth2 = PortalHttpClient.mapPortalHttpError(401, """{"ok":false,"code":"UNAUTHENTICATED"}""")
        assertTrue(unauth1.isSessionExpired)
        assertTrue(unauth2.isSessionExpired)
    }

    @Test
    fun workerProfileAndEpisodes_parsesWorkerCodeZeroEpisodesAndNullEpisodeDetailFields() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "profile": {
                        "worker_account_id": "wa-zero-1",
                        "worker_id": "22222222-2222-4222-8222-222222222222",
                        "worker_code": "NLD-0001234",
                        "app_user_id": "w-zero-1",
                        "display_name": "Trần Văn Bình",
                        "cccd_masked": "********0456",
                        "cccd_last4": "0456",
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
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "worker_account_id": "wa-zero-1",
                      "page": 1,
                      "page_size": 25,
                      "total": 0,
                      "episodes": []
                    }
                    """.trimIndent()
                )
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "ok": true,
                      "episode": {
                        "worker_account_id": "wa-zero-1",
                        "entry_id": "ep-null-1",
                        "link_id": "lk-1",
                        "verified_at": "2026-12-01T08:00:00Z",
                        "employee_code": "HRP-007",
                        "project_id": "prj-1",
                        "project_name": "Luxshare ICT",
                        "first_work_date": "2026-11-01",
                        "labor_type_display": "Thời vụ",
                        "provider_type": "INTERNAL",
                        "recruiter_name": null,
                        "employment_status": "OFF",
                        "employment_status_effective_date": "2026-11-20",
                        "leave_date": "2026-11-20",
                        "display_name": "Trần Văn Bình",
                        "gender": null,
                        "date_of_birth": "",
                        "cccd_masked": "********0456",
                        "address_masked": null,
                        "phone_masked": null,
                        "employment_status_history": [
                          {
                            "event_id": "ev-1",
                            "status": "ON",
                            "effective_date": "2026-11-01",
                            "leave_date": null,
                            "version": 1,
                            "applied_at": "2026-11-01T01:00:00Z"
                          },
                          {
                            "event_id": "ev-2",
                            "status": "OFF",
                            "effective_date": "2026-11-20",
                            "leave_date": "2026-11-20",
                            "version": 2,
                            "applied_at": "2026-11-20T09:00:00Z"
                          }
                        ]
                      }
                    }
                    """.trimIndent()
                )
        )
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerPortalService(httpClient)

        val profile = service.fetchProfile()
        assertEquals("22222222-2222-4222-8222-222222222222", profile.workerId)
        assertEquals("NLD-0001234", profile.workerCode)
        assertEquals(0, profile.verifiedEpisodeCount)

        val emptyEpisodes = service.fetchEpisodes(page = 1, pageSize = 25)
        assertEquals(0, emptyEpisodes.total)
        assertTrue(emptyEpisodes.episodes.isEmpty())

        val detail = service.fetchEpisodeDetail("ep-null-1")
        assertNull(detail.dateOfBirth)
        assertNull(detail.gender)
        assertNull(detail.phoneMasked)
        assertNull(detail.addressMasked)
        assertEquals("2026-11-20", detail.leaveDate)
        assertEquals(2, detail.employmentStatusHistory.size)
    }

    @Test
    fun portalHttpClient_retriesGetOnlyWithConnectionClose_andRethrowsCoroutineCancellation() = runBlocking {
        val server = MockWebServer()
        // 1) GET recovers on retry with Connection: close
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(MockResponse().setResponseCode(200).setBody("""{"ok":true,"ping":1}"""))
        // 2) GET exhausts 3 attempts -> prompts "Thử lại"
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        // 3) POST fails once -> zero auto-retry, prompts "Gửi lại"
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        // 4) Slow GET interrupted by coroutine cancel -> throws CancellationException
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody("""{"ok":true}""")
                .setBodyDelay(5, TimeUnit.SECONDS)
        )
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))

        val recovered = httpClient.getJson("/api/ping")
        assertEquals(1, recovered.getInt("ping"))
        val getReq1 = server.takeRequest()
        val getReq2 = server.takeRequest()
        assertNull(getReq1.getHeader("Connection"))
        assertEquals("close", getReq2.getHeader("Connection"))

        try {
            httpClient.getJson("/api/ping-fail")
            fail("Expected GET failure after retries exhausted")
        } catch (e: PortalApiException) {
            assertEquals(0, e.statusCode)
            assertTrue("Expected GET error to prompt Thử lại: ${e.message}", e.message.contains("Thử lại"))
        }
        server.takeRequest()
        server.takeRequest()
        server.takeRequest()

        try {
            httpClient.postJson("/api/write-once", JSONObject().put("a", 1))
            fail("Expected POST failure without auto-retry")
        } catch (e: PortalApiException) {
            assertEquals(0, e.statusCode)
            assertTrue("Expected POST error to prompt Gửi lại: ${e.message}", e.message.contains("Gửi lại"))
        }
        server.takeRequest()
        assertEquals(6, server.requestCount)

        val deferred = async {
            httpClient.getJson("/api/slow")
        }
        delay(120)
        deferred.cancel()
        try {
            deferred.await()
            fail("Expected CancellationException when coroutine is cancelled")
        } catch (_: CancellationException) {
            // Expected cancellation path without false network error banner
        }
    }

    @Test
    fun attendanceDateUtils_monthCalendarCellsAndRolloverAreDeterministic() {
        // December 2026 starts on Tuesday -> 1 leading null (Monday), 31 days -> 35 cells total
        val dec2026 = VlmbAttendanceDateUtils.buildMonthCalendarCells("2026-12")
        assertEquals(35, dec2026.size)
        assertNull(dec2026[0])
        assertEquals("2026-12-01", dec2026[1])
        assertEquals("2026-12-31", dec2026[31])
        assertNull(dec2026[32])
        assertEquals("Tháng 12, 2026", VlmbAttendanceDateUtils.formatMonthYearFromYmVi("2026-12"))

        // February 2026 (non-leap) = 28 days starting on Sunday (6 leading nulls)
        val feb2026 = VlmbAttendanceDateUtils.buildMonthCalendarCells("2026-02")
        assertEquals(35, feb2026.size)
        assertEquals(28, feb2026.count { it != null })
        assertEquals("2026-02-01", feb2026[6])
        assertEquals("2026-02-28", feb2026[33])

        // February 2024 (leap) = 29 days
        assertEquals(29, VlmbAttendanceDateUtils.buildMonthCalendarCells("2024-02").count { it != null })

        // Year rollover forward & backward
        assertEquals("2025-12", VlmbAttendanceDateUtils.shiftYearMonth("2026-01", -1))
        assertEquals("2026-01", VlmbAttendanceDateUtils.shiftYearMonth("2025-12", 1))
    }

    @Test
    fun attendanceDateUtils_normalizesPostgresMicrosecondsWithoutSixteenMinuteDrift() {
        val microUtc = "2026-12-13T01:00:00.999999Z"
        assertEquals("08:00 13/12/2026", VlmbAttendanceDateUtils.formatTimestampVi(microUtc))
        assertEquals("08:00", VlmbAttendanceDateUtils.formatShiftTimeDisplay(microUtc, "2026-12-13"))
        assertEquals("2026-12-13", VlmbAttendanceDateUtils.isoDateVietnamFromTimestamp(microUtc))

        // Near UTC boundary: 16:59:59.999999Z -> 23:59:59 VN on 2026-12-13 (must NOT drift to next day!)
        val lateVnUtc = "2026-12-13T16:59:59.999999Z"
        assertEquals("23:59 13/12/2026", VlmbAttendanceDateUtils.formatTimestampVi(lateVnUtc))
        assertEquals("23:59", VlmbAttendanceDateUtils.formatShiftTimeDisplay(lateVnUtc, "2026-12-13"))
        assertEquals("2026-12-13", VlmbAttendanceDateUtils.isoDateVietnamFromTimestamp(lateVnUtc))

        // 1-digit fractional second, offset +00:00, and whole seconds without fraction
        assertEquals("08:00 13/12/2026", VlmbAttendanceDateUtils.formatTimestampVi("2026-12-13T01:00:00.5Z"))
        assertEquals("08:00 13/12/2026", VlmbAttendanceDateUtils.formatTimestampVi("2026-12-13T01:00:00.123456+00:00"))
        assertEquals("08:00 13/12/2026", VlmbAttendanceDateUtils.formatTimestampVi("2026-12-13T01:00:00Z"))
    }

    @Test
    fun partnerProfileAndRecruitment_treatJsonNullAsEmptyAndFallbackPartnerCode() = runBlocking {
        val server = MockWebServer()
        server.start()
        servers.add(server)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "profile": {
                        "display_name": "CTV Nguyễn A",
                        "address": null,
                        "phone": null,
                        "code": "CTV09",
                        "partner_kind": "COLLABORATOR",
                        "version": 2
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
                      "profile": {
                        "display_name": "CTV Nguyễn A",
                        "address": null,
                        "phone": null,
                        "partner_code": "CTV09_V2",
                        "partner_kind": "COLLABORATOR",
                        "version": 3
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
                      "summary": {
                        "vendor_id": null,
                        "vendor_name": "Vendor A",
                        "date_from": null,
                        "date_to": null,
                        "project_id": null,
                        "group_by": null,
                        "total_workers": 5,
                        "on_count": 4,
                        "off_count": 1,
                        "unconfirmed_count": 0,
                        "by_project": [],
                        "by_period": [],
                        "available_projects": []
                      }
                    }
                    """.trimIndent()
                )
        )

        val httpClient = PortalHttpClient(
            baseUrl = server.url("/").toString().trimEnd('/'),
            cookieJar = HostScopedCookieJar(cipher = testCipher())
        )
        val service = PartnerPortalService(httpClient)

        val fetched = service.fetchProfile()
        assertEquals("CTV Nguyễn A", fetched.displayName)
        assertEquals("", fetched.address)
        assertEquals("", fetched.phone)
        assertEquals("CTV09", fetched.partnerCode)
        assertEquals("COLLABORATOR", fetched.partnerKind)
        assertEquals(2, fetched.version)

        val updated = service.updateProfile(
            displayName = fetched.displayName,
            address = fetched.address,
            phone = fetched.phone,
            expectedVersion = fetched.version,
            idempotencyKey = "idem-null-safe-123456"
        )
        assertEquals("", updated.address)
        assertEquals("", updated.phone)
        assertEquals("CTV09_V2", updated.partnerCode)

        val summary = service.fetchRecruitmentSummary()
        assertEquals("", summary.vendorId)
        assertEquals("", summary.dateFrom)
        assertEquals("", summary.dateTo)
        assertNull(summary.projectId)
        assertEquals("month", summary.groupBy)

        server.takeRequest()
        val patchReq = server.takeRequest()
        val patchBody = JSONObject(patchReq.body.readUtf8())
        assertEquals("", patchBody.getString("address"))
        assertEquals("", patchBody.getString("phone"))
        assertFalse(patchBody.toString().contains("\"null\""))
    }

    @Test
    fun mapPortalHttpError_mapsPartnerAndMaintenanceAndOpenShiftCodes() {
        val partnerInvalid = PortalHttpClient.mapPortalHttpError(400, """{"code":"PARTNER_INVALID"}""")
        assertEquals("PARTNER_INVALID", partnerInvalid.backendCode)
        assertTrue(partnerInvalid.message.contains("hợp lệ"))

        val partnerConflict = PortalHttpClient.mapPortalHttpError(409, """{"code":"PARTNER_CONFLICT"}""")
        assertEquals("PARTNER_CONFLICT", partnerConflict.backendCode)
        assertTrue(partnerConflict.isConflictReloadNeeded)
        assertTrue(partnerConflict.message.contains("thay đổi"))

        val openShiftMismatch = PortalHttpClient.mapPortalHttpError(409, """{"code":"OPEN_SHIFT_PROJECT_MISMATCH"}""")
        assertEquals("OPEN_SHIFT_PROJECT_MISMATCH", openShiftMismatch.backendCode)
        assertTrue(openShiftMismatch.isConflictReloadNeeded)
        assertTrue(openShiftMismatch.message.contains("ca đang mở"))

        val maintenanceWithMsg = PortalHttpClient.mapPortalHttpError(
            503,
            """{"code":"MAINTENANCE_MODE","message":"Hệ thống đang bảo trì đến 23:00 hôm nay."}"""
        )
        assertEquals(503, maintenanceWithMsg.statusCode)
        assertEquals("MAINTENANCE_MODE", maintenanceWithMsg.backendCode)
        assertEquals("Hệ thống đang bảo trì đến 23:00 hôm nay.", maintenanceWithMsg.message)

        val maintenanceDefaultMsg = PortalHttpClient.mapPortalHttpError(
            503,
            """{"code":"MAINTENANCE_MODE","message":null}"""
        )
        assertEquals("MAINTENANCE_MODE", maintenanceDefaultMsg.backendCode)
        assertTrue(maintenanceDefaultMsg.message.contains("bảo trì"))

        val attendanceUnavailable = PortalHttpClient.mapPortalHttpError(
            503,
            """{"code":"WORKER_ATTENDANCE_UNAVAILABLE"}"""
        )
        assertEquals("WORKER_ATTENDANCE_UNAVAILABLE", attendanceUnavailable.backendCode)
        assertTrue(attendanceUnavailable.message.contains("Gửi lại"))
    }

    @Test
    fun partnerFinanceMonthlyReport_parsesLegacyRowsAndToleratesEmptyOrMissing() = runBlocking {
        val server = MockWebServer()
        server.start()
        servers.add(server)

        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody(
                    """
                    {
                      "report": {
                        "filters": {"month": "2026-12"},
                        "totals": {
                          "sub_ledger_count": 1,
                          "obligations_in_month_minor": "2500000",
                          "paid_in_month_minor": "500000",
                          "advanced_in_month_minor": "0",
                          "closing_payable_minor": "2000000",
                          "closing_advance_minor": "0"
                        },
                        "rows": [],
                        "legacy_rows": [
                          {
                            "balance_before_month_minor": "100000",
                            "obligations_in_month_minor": "2400000",
                            "paid_and_advanced_in_month_minor": "500000",
                            "closing_balance_minor": "2000000",
                            "closing_direction": "PAYABLE",
                            "in_month_entry_count": 4,
                            "overdue_payable_minor": "600000",
                            "overdue_entry_count": 2
                          }
                        ]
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
                      "report": {
                        "filters": {"month": "2026-11"},
                        "totals": {
                          "sub_ledger_count": 0,
                          "obligations_in_month_minor": "0",
                          "paid_in_month_minor": "0",
                          "advanced_in_month_minor": "0",
                          "closing_payable_minor": "0",
                          "closing_advance_minor": "0"
                        },
                        "rows": []
                      }
                    }
                    """.trimIndent()
                )
        )

        val httpClient = PortalHttpClient(
            baseUrl = server.url("/").toString().trimEnd('/'),
            cookieJar = HostScopedCookieJar(cipher = testCipher())
        )
        val service = PartnerPortalService(httpClient)

        val withLegacy = service.fetchFinanceMonthlyReport(month = "2026-12")
        assertEquals(1, withLegacy.legacyRows.size)
        val row = withLegacy.legacyRows.single()
        assertEquals("100000", row.balanceBeforeMonthMinor)
        assertEquals("2400000", row.obligationsInMonthMinor)
        assertEquals("500000", row.paidAndAdvancedInMonthMinor)
        assertEquals("2000000", row.closingBalanceMinor)
        assertEquals("PAYABLE", row.closingDirection)
        assertEquals(4, row.inMonthEntryCount)
        assertEquals("600000", row.overduePayableMinor)
        assertEquals(2, row.overdueEntryCount)

        val withoutLegacy = service.fetchFinanceMonthlyReport(month = "2026-11")
        assertTrue(withoutLegacy.legacyRows.isEmpty())
    }

    @Test
    fun portalHttpClient_attachesVersionHeadersToPortalHostOnly_andSkipsExternalPresignedUrls() = runBlocking {
        val server = MockWebServer()
        server.start()
        servers.add(server)

        repeat(4) {
            server.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"ok":true}""")
            )
        }
        server.enqueue(MockResponse().setResponseCode(200).setBody("bytes"))

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(
            baseUrl = baseUrl,
            cookieJar = HostScopedCookieJar(cipher = testCipher())
        )

        httpClient.getJson("/api/ping")
        httpClient.postJson("/api/ping", JSONObject().put("x", 1))
        httpClient.patchJson("/api/ping", JSONObject().put("x", 2))
        httpClient.postMultipart(
            "/api/upload",
            okhttp3.MultipartBody.Builder().setType(okhttp3.MultipartBody.FORM)
                .addFormDataPart("a", "b")
                .build()
        )
        httpClient.getBytes("/api/photo")

        repeat(5) { idx ->
            val rec = server.takeRequest()
            assertEquals("Call #$idx missing X-App-Version", BuildConfig.VERSION_NAME, rec.getHeader("X-App-Version"))
            assertEquals("Call #$idx missing X-App-Build", BuildConfig.VERSION_CODE.toString(), rec.getHeader("X-App-Build"))
            assertEquals("Call #$idx missing X-App-Id", "vn.com.vieclammienbac.app", rec.getHeader("X-App-Id"))
        }

        // External presigned R2 / S3 PUT URLs must NEVER receive custom X-App-* headers
        val r2PresignedPut = okhttp3.Request.Builder()
            .url("https://bucket.acct.r2.cloudflarestorage.com/photo.jpg?X-Amz-Signature=deadbeef")
            .put("".toRequestBody(null))
            .build()
        val s3PresignedPut = okhttp3.Request.Builder()
            .url("https://my-bucket.s3.amazonaws.com/photo.jpg?X-Amz-Signature=deadbeef")
            .put("".toRequestBody(null))
            .build()
        val r2Processed = PortalHttpClient.withAppVersionHeaders(r2PresignedPut, "https://hrpartner.vn")
        val s3Processed = PortalHttpClient.withAppVersionHeaders(s3PresignedPut, "https://hrpartner.vn")
        assertNull(r2Processed.header("X-App-Version"))
        assertNull(r2Processed.header("X-App-Build"))
        assertNull(r2Processed.header("X-App-Id"))
        assertNull(s3Processed.header("X-App-Version"))
        assertNull(s3Processed.header("X-App-Build"))
        assertNull(s3Processed.header("X-App-Id"))

        // Non-matching arbitrary portal host also must not receive X-App-* headers
        val portalReq = okhttp3.Request.Builder()
            .url("https://hrpartner.vn/api/worker/attendance/context")
            .get()
            .build()
        val portalProcessed = PortalHttpClient.withAppVersionHeaders(portalReq, "https://hrpartner.vn")
        assertEquals(BuildConfig.VERSION_NAME, portalProcessed.header("X-App-Version"))
        assertEquals(BuildConfig.VERSION_CODE.toString(), portalProcessed.header("X-App-Build"))
        assertEquals("vn.com.vieclammienbac.app", portalProcessed.header("X-App-Id"))
    }

    @Test
    fun computePartnerTotalPages_handlesZeroBoundsAndInvalidPageSize() {
        assertEquals(0, computePartnerTotalPages(0, 20))
        assertEquals(0, computePartnerTotalPages(-5, 20))
        assertEquals(1, computePartnerTotalPages(1, 20))
        assertEquals(1, computePartnerTotalPages(20, 20))
        assertEquals(2, computePartnerTotalPages(21, 20))
        assertEquals(3, computePartnerTotalPages(45, 20))
        assertEquals(5, computePartnerTotalPages(5, 0))
    }

    @Test
    fun partnerFinanceOverview_sendsPeriodParamsAndParsesPeriodWindowAndMetrics_withLegacyFallback() = runBlocking {
        val server = MockWebServer()
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "overview": {
                    "period_window": {
                      "mode": "current",
                      "period_id": "per-2026-12",
                      "period_code": "2026-12",
                      "label": "Kỳ 12/2026",
                      "start_date": "2026-12-01",
                      "end_date": "2026-12-31",
                      "status": "OPEN",
                      "month": "2026-12"
                    },
                    "summary": {
                      "payable_minor": "7000000",
                      "sub_ledger_advance_minor": "500000",
                      "shared_advance_balance_minor": "100000",
                      "shared_advance_movement_count": 1,
                      "sub_ledger_count": 1,
                      "has_any_ledger": true,
                      "total_opening_balance_minor": "2000000",
                      "total_period_payable_minor": "8000000",
                      "total_period_paid_minor": "3000000"
                    },
                    "sub_ledgers": [
                      {
                        "book_key": "PRJ_1:SEASONAL",
                        "ledger_scope": "PROJECT_ACCOUNTANT",
                        "project_id": "PRJ_1",
                        "project_display_name": "Luxshare ICT",
                        "contract_type": "SEASONAL",
                        "current_balance_minor": "7000000",
                        "balance_direction": "PAYABLE",
                        "payable_minor": "7000000",
                        "advance_minor": "500000",
                        "entry_count": 6,
                        "latest_effective_date": "2026-12-10",
                        "opening_balance_minor": "2000000",
                        "period_payable_minor": "8000000",
                        "period_paid_minor": "3000000",
                        "period_payment_minor": "2500000",
                        "period_advance_offset_minor": "500000",
                        "period_entry_count": 4
                      }
                    ],
                    "available_projects": []
                  }
                }
                """.trimIndent()
            )
        )
        val legacyBody = """
                {
                  "ok": true,
                  "overview": {
                    "summary": {
                      "payable_minor": "1000000",
                      "sub_ledger_advance_minor": "0",
                      "shared_advance_balance_minor": "0",
                      "shared_advance_movement_count": 0,
                      "sub_ledger_count": 1,
                      "has_any_ledger": true
                    },
                    "sub_ledgers": [
                      {
                        "book_key": "PRJ_LEGACY:OFFICIAL",
                        "ledger_scope": "PROJECT_ACCOUNTANT",
                        "project_id": "PRJ_LEGACY",
                        "project_display_name": "Legacy",
                        "contract_type": "OFFICIAL",
                        "current_balance_minor": "1000000",
                        "balance_direction": "PAYABLE",
                        "payable_minor": "1000000",
                        "advance_minor": "0",
                        "entry_count": 1,
                        "latest_effective_date": "2026-12-01"
                      }
                    ],
                    "available_projects": []
                  }
                }
                """.trimIndent()
        repeat(6) {
            server.enqueue(MockResponse().setResponseCode(200).setBody(legacyBody))
        }
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val service = PartnerPortalService(PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher())))

        val rich = service.fetchFinanceOverview(
            periodMode = "current",
            periodId = "per-2026-12",
            month = "2026-12",
            fromDate = "2026-12-01",
            toDate = "2026-12-31"
        )
        val req1Path = server.takeRequest().path.orEmpty()
        assertTrue(req1Path.contains("period_id=per-2026-12"))
        assertFalse(req1Path.contains("period_mode="))
        assertFalse(req1Path.contains("month="))
        assertFalse(req1Path.contains("from_date="))
        assertFalse(req1Path.contains("to_date="))

        assertEquals("current", rich.periodWindow?.mode)
        assertEquals("per-2026-12", rich.periodWindow?.periodId)
        assertEquals("Kỳ 12/2026", rich.periodWindow?.label)
        assertEquals("OPEN", rich.periodWindow?.status)
        assertEquals("2000000", rich.summary.totalOpeningBalanceMinor)
        assertEquals("8000000", rich.summary.totalPeriodPayableMinor)
        assertEquals("3000000", rich.summary.totalPeriodPaidMinor)
        val sl = rich.subLedgers.single()
        assertEquals("2000000", sl.openingBalanceMinor)
        assertEquals("8000000", sl.periodPayableMinor)
        assertEquals("3000000", sl.periodPaidMinor)
        assertEquals("2500000", sl.periodPaymentMinor)
        assertEquals("500000", sl.periodAdvanceOffsetMinor)
        assertEquals(4, sl.periodEntryCount)

        val legacy = service.fetchFinanceOverview(periodMode = "current", month = "2026-12")
        val currentPath = server.takeRequest().path.orEmpty()
        assertTrue(currentPath.contains("period_mode=current"))
        assertFalse(currentPath.contains("period_id="))
        assertFalse(currentPath.contains("month="))
        assertNull(legacy.periodWindow)
        assertNull(legacy.summary.totalOpeningBalanceMinor)
        assertNull(legacy.summary.totalPeriodPayableMinor)
        assertNull(legacy.summary.totalPeriodPaidMinor)
        val legacySl = legacy.subLedgers.single()
        assertNull(legacySl.openingBalanceMinor)
        assertNull(legacySl.periodPayableMinor)
        assertNull(legacySl.periodPaidMinor)
        assertNull(legacySl.periodPaymentMinor)
        assertNull(legacySl.periodAdvanceOffsetMinor)
        assertNull(legacySl.periodEntryCount)

        service.fetchFinanceOverview(periodMode = "all", fromDate = "2026-01-01", toDate = "2026-12-31")
        val allPath = server.takeRequest().path.orEmpty()
        assertTrue(allPath.contains("period_mode=all"))
        assertFalse(allPath.contains("from_date="))
        assertFalse(allPath.contains("to_date="))

        service.fetchFinanceOverview(month = "2026-11", fromDate = "2026-11-01", toDate = "2026-11-30")
        val monthPath = server.takeRequest().path.orEmpty()
        assertTrue(monthPath.contains("month=2026-11"))
        assertFalse(monthPath.contains("from_date="))
        assertFalse(monthPath.contains("to_date="))

        service.fetchFinanceOverview(fromDate = "2026-11-01", toDate = "2026-11-15")
        val rangePath = server.takeRequest().path.orEmpty()
        assertTrue(rangePath.contains("from_date=2026-11-01"))
        assertTrue(rangePath.contains("to_date=2026-11-15"))

        service.fetchFinanceOverview(periodMode = "invalid", fromDate = "2026-11-01")
        val ignoredPath = server.takeRequest().path.orEmpty()
        assertFalse(ignoredPath.contains("period_mode="))
        assertFalse(ignoredPath.contains("from_date="))
    }

    @Test
    fun partnerFinanceOverviewHelper_filtersSortsAndRecomputesSummary() {
        fun ledger(
            key: String,
            balance: String,
            direction: String,
            payable: String = "0",
            advance: String = "0",
            overdue: String? = null,
            overdueCount: Int = 0,
            opening: String? = null,
            periodPayable: String? = null,
            periodPaid: String? = null
        ) = PartnerFinanceSubLedger(
            bookKey = key,
            ledgerScope = "PROJECT_ACCOUNTANT",
            projectId = key,
            projectDisplayName = key,
            contractType = "SEASONAL",
            currentBalanceMinor = balance,
            balanceDirection = direction,
            payableMinor = payable,
            advanceMinor = advance,
            entryCount = 1,
            latestEffectiveDate = "2026-12-10",
            overduePayableMinor = overdue,
            overdueEntryCount = overdueCount,
            openingBalanceMinor = opening,
            periodPayableMinor = periodPayable,
            periodPaidMinor = periodPaid
        )

        val zero = ledger("ZERO", "0", "BALANCED", opening = "0", periodPayable = "100", periodPaid = "100")
        val bigPayable = ledger(
            "BIG",
            "92233720368547758080",
            "PAYABLE",
            payable = "92233720368547758080",
            opening = "0",
            periodPayable = "92233720368547758080",
            periodPaid = "0"
        )
        val smallOverdue = ledger(
            "OD",
            "1000000",
            "PAYABLE",
            payable = "1000000",
            overdue = "500000",
            overdueCount = 1,
            opening = "-500000",
            periodPayable = "1000000",
            periodPaid = "0"
        )
        val advance = ledger("ADV", "-3000000", "ADVANCE", advance = "3000000", opening = "0", periodPayable = "0", periodPaid = "3000000")
        val all = listOf(zero, advance, bigPayable, smallOverdue)

        assertEquals(
            listOf("OD", "BIG", "ADV", "ZERO"),
            PartnerFinanceOverviewHelper.filterAndSortSubLedgers(all, PartnerFinanceBalanceFilter.ALL).map { it.bookKey }
        )
        assertEquals(
            listOf("OD", "BIG", "ADV"),
            PartnerFinanceOverviewHelper.filterAndSortSubLedgers(all, PartnerFinanceBalanceFilter.NON_ZERO).map { it.bookKey }
        )
        val payableOnly = PartnerFinanceOverviewHelper.filterAndSortSubLedgers(all, PartnerFinanceBalanceFilter.PAYABLE)
        assertEquals(listOf("OD", "BIG"), payableOnly.map { it.bookKey })
        assertEquals(
            listOf("OD"),
            PartnerFinanceOverviewHelper.filterAndSortSubLedgers(all, PartnerFinanceBalanceFilter.OVERDUE).map { it.bookKey }
        )

        val baseSummary = PartnerFinanceSummary(
            payableMinor = "9999999999",
            subLedgerAdvanceMinor = "3000000",
            sharedAdvanceBalanceMinor = "777000",
            sharedAdvanceMovementCount = 2,
            subLedgerCount = 4,
            hasAnyLedger = true,
            overduePayableMinor = "500000",
            overdueEntryCount = 1,
            totalOpeningBalanceMinor = "-500000",
            totalPeriodPayableMinor = "92233720368548758180",
            totalPeriodPaidMinor = "3000100"
        )
        assertEquals(baseSummary, PartnerFinanceOverviewHelper.resolveSummary(baseSummary, all, isFiltered = false))

        val recomputed = PartnerFinanceOverviewHelper.resolveSummary(baseSummary, payableOnly, isFiltered = true)
        assertEquals("92233720368548758080", recomputed.payableMinor)
        assertEquals("0", recomputed.subLedgerAdvanceMinor)
        assertEquals("777000", recomputed.sharedAdvanceBalanceMinor)
        assertEquals(2, recomputed.subLedgerCount)
        assertEquals("500000", recomputed.overduePayableMinor)
        assertEquals(1, recomputed.overdueEntryCount)
        assertEquals("-500000", recomputed.totalOpeningBalanceMinor)
        assertEquals("92233720368548758080", recomputed.totalPeriodPayableMinor)
        assertEquals("0", recomputed.totalPeriodPaidMinor)
        assertTrue(PartnerFinanceFormatters.isNonZeroMinor("-500000"))
        assertEquals("-500.000 ₫", PartnerFinanceFormatters.formatVndMinor("-500000"))
        assertFalse(PartnerFinanceFormatters.isNonZeroMinor("0"))
    }

    @Test
    fun normalizeTelUri_rejectsMaskedAndNonAsciiAndTrimsTelPrefix() {
        assertNull(normalizeTelUri("0912***678"))
        assertNull(normalizeTelUri("0912•••678"))
        assertNull(normalizeTelUri("0912XXX678"))
        assertNull(normalizeTelUri("٠٩١٢٣٤٥٦٧٨"))
        assertEquals("tel:+84912345678", normalizeTelUri("tel: +84 912 345 678"))
    }

    @Test
    fun workerRegister_withAndWithoutCccd_omitsBlankCccdAndDecodesNullableFields() = runBlocking {
        val server = MockWebServer()
        val registerNoCccdJson = """
            {
              "ok": true,
              "worker_account_id": "wa-reg-1",
              "worker_code": "NLD-2027-000101",
              "login_username": "minh.nguyen",
              "registration_phone": "0912345678",
              "referral_code": "GT-ABCD1234",
              "account_origin": "SELF_REGISTERED",
              "cccd_masked": null,
              "cccd_last4": null,
              "actor": {
                "app_user_id": "u-reg-1",
                "display_name": "Nguyễn Minh",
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
        val registerWithCccdJson = """
            {
              "ok": true,
              "worker_account_id": "wa-reg-2",
              "worker_code": "NLD-2027-000102",
              "login_username": "lan.tran",
              "registration_phone": "0987654321",
              "referral_code": "GT-EFGH5678",
              "account_origin": "SELF_REGISTERED",
              "cccd_masked": "********2345",
              "cccd_last4": "2345",
              "actor": {
                "app_user_id": "u-reg-2",
                "display_name": "Trần Lan",
                "worker_account": {
                  "cccd_masked": "********2345",
                  "cccd_last4": "2345",
                  "account_state": "ACTIVE",
                  "must_change_password": false,
                  "verified_episode_count": 0
                }
              }
            }
        """.trimIndent()
        val profileNoCccdJson = """
            {
              "ok": true,
              "profile": {
                "worker_account_id": "wa-reg-1",
                "app_user_id": "u-reg-1",
                "display_name": "Nguyễn Minh",
                "cccd_masked": null,
                "cccd_last4": null,
                "login_username": "minh.nguyen",
                "registration_phone": "0912345678",
                "account_origin": "SELF_REGISTERED",
                "referral_code": "GT-ABCD1234",
                "account_state": "ACTIVE",
                "must_change_password": false,
                "verified_episode_count": 0,
                "version": 1
              }
            }
        """.trimIndent()
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .addHeader("Set-Cookie", "vlmb_sid=reg1; Path=/; HttpOnly")
                .setBody(registerNoCccdJson)
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(201)
                .addHeader("Set-Cookie", "vlmb_sid=reg2; Path=/; HttpOnly")
                .setBody(registerWithCccdJson)
        )
        server.enqueue(MockResponse().setResponseCode(200).setBody(profileNoCccdJson))
        server.enqueue(MockResponse().setResponseCode(200).setBody(registerNoCccdJson))
        server.start()
        servers.add(server)

        val baseUrl = server.url("/").toString().trimEnd('/')
        val client = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val authService = PortalAuthService(client)
        val workerService = WorkerPortalService(client)

        // 1. Register WITHOUT CCCD -> omits cccd key, nullable cccdMasked/cccdLast4 decoded cleanly as null
        val actor1 = authService.registerWorker(
            displayName = "Nguyễn Minh",
            phone = "0912 345 678",
            username = "Minh.Nguyen",
            password = "Password123",
            cccd = "   "
        )
        assertTrue(actor1.isWorker)
        assertNull(actor1.workerAccount?.cccdMasked)
        assertNull(actor1.workerAccount?.cccdLast4)
        assertNull(actor1.workerAccount?.cccdDisplay)
        assertEquals("minh.nguyen", actor1.workerAccount?.loginUsername)
        assertEquals("0912345678", actor1.workerAccount?.registrationPhone)
        assertEquals("SELF_REGISTERED", actor1.workerAccount?.accountOrigin)
        assertEquals("GT-ABCD1234", actor1.workerAccount?.referralCode)
        val req1 = server.takeRequest()
        assertEquals("/api/public/worker-register", req1.path)
        val body1 = JSONObject(req1.body.readUtf8())
        assertFalse("cccd must be omitted when blank", body1.has("cccd"))
        assertEquals("0912345678", body1.getString("phone"))
        assertEquals("minh.nguyen", body1.getString("username"))

        // 2. Register WITH CCCD -> sends cccd and caches plain CCCD
        val actor2 = authService.registerWorker(
            displayName = "Trần Lan",
            phone = "0987654321",
            username = "lan.tran",
            password = "Password123",
            cccd = "001200012345"
        )
        assertEquals("********2345", actor2.workerAccount?.cccdMasked)
        assertEquals("2345", actor2.workerAccount?.cccdLast4)
        assertEquals("001200012345", actor2.workerAccount?.cccdPlain)
        assertEquals("GT-EFGH5678", actor2.workerAccount?.referralCode)
        val req2 = server.takeRequest()
        val body2 = JSONObject(req2.body.readUtf8())
        assertEquals("001200012345", body2.getString("cccd"))

        // 3. Profile endpoint decodes nullable cccd_masked/cccd_last4 cleanly
        val profile = workerService.fetchProfile()
        server.takeRequest()
        assertNull(profile.cccdMasked)
        assertNull(profile.cccdLast4)
        assertEquals("minh.nguyen", profile.loginUsername)
        assertEquals("0912345678", profile.registrationPhone)
        assertEquals("SELF_REGISTERED", profile.accountOrigin)

        // 4. 10-digit phone login works with nullable cccd envelope
        val phoneActor = authService.loginWorker("0912345678", "Password123")
        assertTrue(phoneActor.isWorker)
        assertNull(phoneActor.workerAccount?.cccdMasked)
        val phoneLoginReq = JSONObject(server.takeRequest().body.readUtf8())
        assertEquals("0912345678", phoneLoginReq.getString("email"))
        assertEquals("worker", phoneLoginReq.getString("login_mode"))
    }

    @Test
    fun workerRegister_errorMapping_mapsContractCodesToVietnamese() {
        val cases = listOf(
            Triple(409, "WORKER_PHONE_TAKEN", "đã được đăng ký"),
            Triple(409, "WORKER_USERNAME_TAKEN", "đã được sử dụng"),
            Triple(409, "WORKER_CCCD_TAKEN", "đã tồn tại"),
            Triple(400, "WORKER_DISPLAY_NAME_INVALID", "Họ và tên"),
            Triple(400, "WORKER_PHONE_INVALID", "Số điện thoại"),
            Triple(400, "WORKER_USERNAME_INVALID", "Username"),
            Triple(400, "WORKER_PASSWORD_WEAK", "8 ký tự"),
            Triple(400, "WORKER_CCCD_INVALID", "12 chữ số"),
            Triple(429, "RATE_LIMITED", "quá nhanh"),
            Triple(503, "REGISTRATION_UNAVAILABLE", "bảo trì")
        )
        cases.forEach { (status, code, snippet) ->
            val ex = PortalHttpClient.mapPortalHttpError(status, """{"ok":false,"code":"$code"}""")
            assertEquals(code, ex.backendCode)
            assertTrue("Expected '$snippet' in '${ex.message}' for $code", ex.message.contains(snippet))
            assertFalse("Raw code '$code' must not leak", ex.message.contains(code))
        }
        val rateLimitedWithRetry = PortalHttpClient.mapPortalHttpError(
            429,
            """{"ok":false,"code":"RATE_LIMITED"}""",
            retryAfterHeader = "45"
        )
        assertTrue(rateLimitedWithRetry.message.contains("45 giây"))
    }
}

package vn.com.vieclammienbac.app

import kotlinx.coroutines.runBlocking
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import vn.com.vieclammienbac.app.data.CookieCipher
import vn.com.vieclammienbac.app.data.DeepLinkDecision
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PartnerAccountInfo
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
import java.io.File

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
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.tabsForRole(vendor).first())
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.tabsForRole(ctv).first())

        val ctvTabs = PortalRouteGuard.tabsForRole(ctv)
        assertFalse(PortalAppTab.PARTNER_FINANCE in ctvTabs)
        assertFalse(PortalAppTab.PARTNER_RECRUITMENT in ctvTabs)
        assertFalse(PortalAppTab.PARTNER_WORKERS in ctvTabs)

        val denied = PortalRouteGuard.resolveDeepLink("/partner/finance", ctv)
        assertTrue(denied is DeepLinkDecision.Denied)
        assertEquals(PortalAppTab.PARTNER_PROFILE, (denied as DeepLinkDecision.Denied).fallbackTab)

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
}

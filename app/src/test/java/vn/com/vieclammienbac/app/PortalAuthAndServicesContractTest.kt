package vn.com.vieclammienbac.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationManager
import android.media.ExifInterface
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
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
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
import vn.com.vieclammienbac.app.ui.components.DefaultAttendanceLocationProvider
import vn.com.vieclammienbac.app.ui.components.DefaultAttendancePhotoPreparer
import vn.com.vieclammienbac.app.ui.screens.formatWorkerAccountStateVi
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
                PortalAppTab.WORKER_EPISODES,
                PortalAppTab.WORKER_PROFILE
            ),
            PortalRouteGuard.tabsForRole(worker)
        )
        assertEquals(PortalAppTab.WORKER_ATTENDANCE, PortalRouteGuard.defaultLandingTab(worker))
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.tabsForRole(vendor).first())
        assertEquals(PortalAppTab.JOBS, PortalRouteGuard.tabsForRole(ctv).first())

        val ctvTabs = PortalRouteGuard.tabsForRole(ctv)
        assertFalse(PortalAppTab.PARTNER_FINANCE in ctvTabs)
        assertFalse(PortalAppTab.PARTNER_RECRUITMENT in ctvTabs)
        assertFalse(PortalAppTab.PARTNER_WORKERS in ctvTabs)
        assertFalse(PortalAppTab.WORKER_ATTENDANCE in ctvTabs)
        assertFalse(PortalAppTab.WORKER_ATTENDANCE in PortalRouteGuard.tabsForRole(vendor))
        assertFalse(PortalAppTab.WORKER_ATTENDANCE in PortalRouteGuard.tabsForRole(null))
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/attendance", null) is DeepLinkDecision.Denied)
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/attendance", vendor) is DeepLinkDecision.Denied)
        assertTrue(PortalRouteGuard.resolveDeepLink("/worker/attendance", ctv) is DeepLinkDecision.Denied)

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
    fun formatWorkerAccountStateVi_mapsBackendStatesForWorkers() {
        assertEquals("Đang hoạt động", formatWorkerAccountStateVi("ACTIVE"))
        assertEquals("Đang hoạt động", formatWorkerAccountStateVi(null))
        assertEquals("Chờ kích hoạt", formatWorkerAccountStateVi("PENDING"))
        assertEquals("Đang tạm khóa", formatWorkerAccountStateVi("LOCKED"))
        assertEquals("Đang tạm khóa", formatWorkerAccountStateVi("SUSPENDED"))
        assertEquals("Ngừng hoạt động", formatWorkerAccountStateVi("DISABLED"))
    }
}

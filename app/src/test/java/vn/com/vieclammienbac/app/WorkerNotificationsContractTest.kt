package vn.com.vieclammienbac.app

import android.app.NotificationManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import vn.com.vieclammienbac.app.data.CookieCipher
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.VlmbPushContract
import vn.com.vieclammienbac.app.data.VlmbPushMessagePayload
import vn.com.vieclammienbac.app.data.VlmbPushNotificationManager
import vn.com.vieclammienbac.app.data.WorkerNotificationsService

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkerNotificationsContractTest {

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
    fun pushDevicesSyncAndUnlinkKeepGuest_matchesBackendContract() = runBlocking {
        val server = startServer()
        val fakeToken = "fcm_token_abcdefghijklmnopqrstuvwxyz_1234567890"
        val deviceId = "and-11111111-2222-4333-8444-555555555555"

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "device": {
                    "device_registration_id": "99999999-9999-4999-8999-999999999999",
                    "platform": "android_fcm",
                    "device_id": "$deviceId",
                    "apns_environment": null,
                    "app_bundle_id": "vn.com.vieclammienbac.app",
                    "app_version": "1.0.1.30122026",
                    "is_logged_in": false,
                    "preferred_province_id": null,
                    "last_project_id": null,
                    "opt_in_promo": true,
                    "opt_in_personal": false,
                    "active": true,
                    "last_seen_at": "2026-12-30T10:00:00Z",
                    "updated_at": "2026-12-30T10:00:00Z",
                    "future_extra_device_field": "ignored"
                  }
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "device": {
                    "updated": true,
                    "keep_guest": true,
                    "platform": "android_fcm",
                    "device_id": "$deviceId"
                  }
                }
                """.trimIndent()
            )
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerNotificationsService(httpClient)

        val reg = service.syncPushDevice(
            deviceId = deviceId,
            pushToken = fakeToken,
            preferredProvinceCode = "BG",
            optInPromo = true,
            optInPersonal = false
        )
        assertNotNull(reg)
        assertEquals("android_fcm", reg!!.platform)
        assertTrue(reg.optInPromo)
        assertFalse(reg.optInPersonal)
        assertTrue(reg.active)

        val putReq = server.takeRequest()
        assertEquals("PUT", putReq.method)
        assertEquals("/api/public/jobs/push-devices", putReq.path)
        assertEquals(httpClient.origin, putReq.getHeader("Origin"))
        val putBody = JSONObject(putReq.body.readUtf8())
        assertEquals("android_fcm", putBody.getString("platform"))
        assertEquals(deviceId, putBody.getString("device_id"))
        assertEquals(fakeToken, putBody.getString("push_token"))
        assertEquals("BG", putBody.getString("preferred_province_code"))
        assertTrue(putBody.getBoolean("opt_in_promo"))
        assertFalse(putBody.getBoolean("opt_in_personal"))

        val unlinked = service.unlinkWorkerKeepGuest(deviceId)
        assertTrue(unlinked)
        val delReq = server.takeRequest()
        assertEquals("DELETE", delReq.method)
        assertTrue(delReq.path!!.startsWith("/api/public/jobs/push-devices?"))
        assertTrue(delReq.path!!.contains("platform=android_fcm"))
        assertTrue(delReq.path!!.contains("keep_guest=true"))
    }

    @Test
    fun notificationsInboxAndTracking_parseForwardCompatibleSchemasAndCallExactEndpoints() = runBlocking {
        val server = startServer()
        val campaignId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val notifId = "11111111-2222-4333-8444-555555555555"
        val deviceId = "and-device-12345678"

        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "items": [{
                    "campaign_id": "$campaignId",
                    "title": "Tuyển gấp 500 công nhân Bắc Giang",
                    "body": "Thu nhập 12-15 triệu, hỗ trợ ứng lương",
                    "category": "HOT_JOB",
                    "image_url": "https://cdn.hrpartner.vn/banner.jpg",
                    "cta_label": "Ứng tuyển ngay",
                    "deep_link_path": "/viec-lam/luxshare-$campaignId",
                    "linked_post_id": null,
                    "sent_at": "2026-12-30T09:00:00Z",
                    "expires_at": null,
                    "future_campaign_key": 123
                  }],
                  "total": 1,
                  "limit": 20,
                  "offset": 0
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"campaign_id":"$campaignId","tracked":true,"open_count":15}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "ok": true,
                  "items": [{
                    "notification_id": "$notifId",
                    "event_type": "PAYSLIP_PUBLISHED",
                    "title": "Đã có phiếu lương tháng 12/2026",
                    "body": "Vui lòng kiểm tra và xác nhận phiếu lương.",
                    "deep_link_path": "/worker/payroll?tab=payslips",
                    "metadata": {"period_code": "2026-12"},
                    "read_at": null,
                    "is_read": false,
                    "created_at": "2026-12-30T10:30:00Z",
                    "future_notif_key": true
                  }],
                  "unread_count": 1,
                  "total": 1,
                  "limit": 20,
                  "offset": 0
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"notification_id":"$notifId","read_at":"2026-12-30T10:35:00Z","unread_count":0}"""
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{"ok":true,"marked_count":2,"unread_count":0,"read_at":"2026-12-30T10:36:00Z"}"""
            )
        )

        val baseUrl = server.url("/").toString().trimEnd('/')
        val httpClient = PortalHttpClient(baseUrl = baseUrl, cookieJar = HostScopedCookieJar(cipher = testCipher()))
        val service = WorkerNotificationsService(httpClient)

        val promoPage = service.fetchPublicNotifications(provinceCode = "BG")
        assertEquals(1, promoPage.items.size)
        assertEquals(campaignId, promoPage.items[0].campaignId)
        assertEquals("HOT_JOB", promoPage.items[0].category)
        assertTrue(server.takeRequest().path!!.contains("province_code=BG"))

        val tracked = service.trackCampaignOpen(campaignId, deviceId)
        assertNotNull(tracked)
        assertTrue(tracked!!.tracked)
        assertEquals(15, tracked.openCount)
        val trackReq = server.takeRequest()
        assertEquals("/api/public/jobs/notifications/$campaignId/track-open", trackReq.path)
        assertEquals(deviceId, JSONObject(trackReq.body.readUtf8()).getString("device_id"))

        val personalPage = service.fetchWorkerNotifications()
        assertEquals(1, personalPage.unreadCount)
        assertEquals(1, personalPage.items.size)
        assertFalse(personalPage.items[0].isRead)
        assertEquals("/worker/payroll?tab=payslips", personalPage.items[0].deepLinkPath)
        server.takeRequest()

        val readOne = service.markWorkerNotificationRead(notifId)
        assertEquals(0, readOne.unreadCount)
        assertEquals("/api/worker/notifications/$notifId/read", server.takeRequest().path)

        val readAll = service.markAllWorkerNotificationsRead()
        assertEquals(2, readAll.markedCount)
        assertEquals(0, readAll.unreadCount)
        assertEquals("/api/worker/notifications/read-all", server.takeRequest().path)
    }

    @Test
    fun pushManager_createsTwoChannelsBuildsBigPictureAndRoundTripsDeepLinkIntent() {
        val context = RuntimeEnvironment.getApplication()
        VlmbPushNotificationManager.ensureNotificationChannels(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            assertNotNull(nm.getNotificationChannel(VlmbPushContract.CHANNEL_ID_PROMO))
            assertNotNull(nm.getNotificationChannel(VlmbPushContract.CHANNEL_ID_PERSONAL))
        }

        val campaignId = "aaaaaaaa-bbbb-4ccc-8ddd-eeeeeeeeeeee"
        val payload = VlmbPushMessagePayload(
            title = "Việc hot Bắc Giang",
            body = "Lương 14 triệu",
            channelId = VlmbPushContract.CHANNEL_ID_PROMO,
            deepLinkPath = "/viec-lam/luxshare-11111111-1111-4111-8111-111111111111",
            imageUrl = "https://cdn.hrpartner.vn/hot.jpg",
            campaignId = campaignId,
            notificationId = null,
            eventType = "CAMPAIGN_PROMO"
        )
        val bitmap = Bitmap.createBitmap(120, 60, Bitmap.Config.ARGB_8888)
        val notification = VlmbPushNotificationManager.buildNotification(context, payload, bitmap)
        assertEquals(VlmbPushContract.CHANNEL_ID_PROMO, notification.channelId)
        assertNotNull(notification.contentIntent)

        val tapIntent = VlmbPushNotificationManager.buildTapIntent(context, payload)
        val extracted = extractPortalDeepLinkFromIntent(tapIntent)
        assertEquals(
            "/viec-lam/luxshare-11111111-1111-4111-8111-111111111111?campaign_id=$campaignId",
            extracted
        )
    }
}

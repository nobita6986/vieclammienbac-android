package vn.com.vieclammienbac.app.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.json.JSONArray
import org.json.JSONObject
import vn.com.vieclammienbac.app.BuildConfig
import java.util.Locale

data class PushDeviceRegistrationResult(
    val deviceRegistrationId: String,
    val platform: String,
    val deviceId: String,
    val isLoggedIn: Boolean,
    val preferredProvinceId: String?,
    val lastProjectId: String?,
    val optInPromo: Boolean,
    val optInPersonal: Boolean,
    val active: Boolean,
    val lastSeenAt: String?,
    val updatedAt: String?
)

data class PublicNotificationCampaignItem(
    val campaignId: String,
    val title: String,
    val body: String,
    val category: String,
    val imageUrl: String?,
    val ctaLabel: String?,
    val deepLinkPath: String?,
    val linkedPostId: String?,
    val sentAt: String?,
    val expiresAt: String?
)

data class PublicNotificationCampaignPage(
    val items: List<PublicNotificationCampaignItem>,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val featureUnavailable: Boolean = false
)

data class TrackCampaignOpenResult(
    val campaignId: String,
    val tracked: Boolean,
    val openCount: Int
)

data class WorkerPersonalNotificationItem(
    val notificationId: String,
    val eventType: String,
    val title: String,
    val body: String,
    val deepLinkPath: String?,
    val readAt: String?,
    val isRead: Boolean,
    val createdAt: String
)

data class WorkerPersonalNotificationPage(
    val items: List<WorkerPersonalNotificationItem>,
    val unreadCount: Int,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val featureUnavailable: Boolean = false
)

data class WorkerNotificationReadResult(
    val notificationId: String,
    val readAt: String?,
    val unreadCount: Int
)

data class WorkerNotificationReadAllResult(
    val markedCount: Int,
    val unreadCount: Int,
    val readAt: String?
)

class WorkerNotificationsService(
    private val httpClient: PortalHttpClient
) {
    suspend fun syncPushDevice(
        deviceId: String,
        pushToken: String,
        preferredProvinceCode: String? = null,
        optInPromo: Boolean = true,
        optInPersonal: Boolean = true,
        appBundleId: String = PortalHttpClient.APP_ID_VALUE,
        appVersion: String = BuildConfig.VERSION_NAME
    ): PushDeviceRegistrationResult? {
        val cleanDeviceId = deviceId.trim()
        val cleanToken = pushToken.trim()
        if (cleanDeviceId.length !in 8..128 || cleanToken.length !in 32..512) {
            return null
        }
        val payload = buildPushDevicePayload(
            deviceId = cleanDeviceId,
            pushToken = cleanToken,
            preferredProvinceCode = preferredProvinceCode,
            optInPromo = optInPromo,
            optInPersonal = optInPersonal,
            appBundleId = appBundleId,
            appVersion = appVersion
        )
        val (_, json) = httpClient.putJson(
            path = "/api/public/jobs/push-devices",
            bodyJson = payload
        )
        return parsePushDeviceRegistrationResult(json)
    }

    suspend fun unlinkWorkerKeepGuest(deviceId: String): Boolean {
        val cleanDeviceId = deviceId.trim()
        if (cleanDeviceId.length !in 8..128) return false
        val path = buildDeletePushDevicePath(deviceId = cleanDeviceId, keepGuest = true)
        return try {
            val (_, json) = httpClient.deleteJson(path)
            json.optBoolean("ok", true)
        } catch (_: Exception) {
            false
        }
    }

    suspend fun fetchPublicNotifications(
        provinceCode: String? = null,
        category: String? = null,
        limit: Int = 20,
        offset: Int = 0
    ): PublicNotificationCampaignPage {
        val safeLimit = limit.coerceIn(1, 50)
        val safeOffset = offset.coerceAtLeast(0)
        val path = buildPublicNotificationsPath(
            provinceCode = provinceCode,
            category = category,
            limit = safeLimit,
            offset = safeOffset
        )
        return try {
            val json = httpClient.getJson(path)
            parsePublicNotificationsPage(json, defaultLimit = safeLimit, defaultOffset = safeOffset)
        } catch (e: PortalApiException) {
            if (e.statusCode == 404) {
                PublicNotificationCampaignPage(
                    items = emptyList(),
                    total = 0,
                    limit = safeLimit,
                    offset = safeOffset,
                    featureUnavailable = true
                )
            } else {
                throw e
            }
        }
    }

    suspend fun trackCampaignOpen(
        campaignId: String,
        deviceId: String
    ): TrackCampaignOpenResult? {
        val cleanCampaignId = PublicJobsContract.normalizeCampaignId(campaignId) ?: return null
        val cleanDeviceId = deviceId.trim().takeIf { it.length in 8..128 } ?: return null
        return try {
            val payload = JSONObject().put("device_id", cleanDeviceId)
            val (_, json) = httpClient.postJson(
                path = "/api/public/jobs/notifications/$cleanCampaignId/track-open",
                bodyJson = payload
            )
            TrackCampaignOpenResult(
                campaignId = json.optString("campaign_id", cleanCampaignId).trim(),
                tracked = json.optBoolean("tracked", false),
                openCount = json.optInt("open_count", 0).coerceAtLeast(0)
            )
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchWorkerNotifications(
        unreadOnly: Boolean = false,
        limit: Int = 20,
        offset: Int = 0
    ): WorkerPersonalNotificationPage {
        val safeLimit = limit.coerceIn(1, 50)
        val safeOffset = offset.coerceAtLeast(0)
        val path = buildWorkerNotificationsPath(
            unreadOnly = unreadOnly,
            limit = safeLimit,
            offset = safeOffset
        )
        return try {
            val json = httpClient.getJson(path)
            parseWorkerNotificationsPage(json, defaultLimit = safeLimit, defaultOffset = safeOffset)
        } catch (e: PortalApiException) {
            if (e.statusCode == 404) {
                WorkerPersonalNotificationPage(
                    items = emptyList(),
                    unreadCount = 0,
                    total = 0,
                    limit = safeLimit,
                    offset = safeOffset,
                    featureUnavailable = true
                )
            } else {
                throw e
            }
        }
    }

    suspend fun markWorkerNotificationRead(notificationId: String): WorkerNotificationReadResult {
        val cleanId = PublicJobsContract.normalizeCampaignId(notificationId)
            ?: throw PortalApiException(400, "INVALID_UUID_PARAM", message = "Mã thông báo không hợp lệ.")
        val (_, json) = httpClient.postJson(
            path = "/api/worker/notifications/$cleanId/read",
            bodyJson = JSONObject()
        )
        return WorkerNotificationReadResult(
            notificationId = json.optString("notification_id", cleanId).trim(),
            readAt = json.optNullableNotifStr("read_at"),
            unreadCount = json.optInt("unread_count", 0).coerceAtLeast(0)
        )
    }

    suspend fun markAllWorkerNotificationsRead(): WorkerNotificationReadAllResult {
        val (_, json) = httpClient.postJson(
            path = "/api/worker/notifications/read-all",
            bodyJson = JSONObject()
        )
        return WorkerNotificationReadAllResult(
            markedCount = json.optInt("marked_count", 0).coerceAtLeast(0),
            unreadCount = json.optInt("unread_count", 0).coerceAtLeast(0),
            readAt = json.optNullableNotifStr("read_at")
        )
    }

    companion object {
        const val PLATFORM_ANDROID_FCM = "android_fcm"

        fun buildPushDevicePayload(
            deviceId: String,
            pushToken: String,
            preferredProvinceCode: String? = null,
            optInPromo: Boolean = true,
            optInPersonal: Boolean = true,
            appBundleId: String = PortalHttpClient.APP_ID_VALUE,
            appVersion: String = BuildConfig.VERSION_NAME
        ): JSONObject = JSONObject().apply {
            put("platform", PLATFORM_ANDROID_FCM)
            put("device_id", deviceId.trim())
            put("push_token", pushToken.trim())
            put("app_bundle_id", appBundleId.trim())
            put("app_version", appVersion.trim())
            val cleanProv = preferredProvinceCode?.trim()?.takeIf { it.isNotEmpty() }
            put("preferred_province_code", cleanProv ?: JSONObject.NULL)
            put("opt_in_promo", optInPromo)
            put("opt_in_personal", optInPersonal)
        }

        fun buildDeletePushDevicePath(deviceId: String, keepGuest: Boolean = true): String {
            val built = "https://placeholder.local/api/public/jobs/push-devices"
                .toHttpUrlOrNull()!!
                .newBuilder()
                .addQueryParameter("platform", PLATFORM_ANDROID_FCM)
                .addQueryParameter("device_id", deviceId.trim())
                .addQueryParameter("keep_guest", keepGuest.toString())
                .build()
            return buildString {
                append(built.encodedPath)
                built.encodedQuery?.let { append('?').append(it) }
            }
        }

        fun buildPublicNotificationsPath(
            provinceCode: String? = null,
            category: String? = null,
            limit: Int = 20,
            offset: Int = 0
        ): String {
            val builder = "https://placeholder.local/api/public/jobs/notifications"
                .toHttpUrlOrNull()!!
                .newBuilder()
                .addQueryParameter("limit", limit.coerceIn(1, 50).toString())
                .addQueryParameter("offset", offset.coerceAtLeast(0).toString())
            provinceCode?.trim()?.takeIf { it.isNotEmpty() }?.let {
                builder.addQueryParameter("province_code", it)
            }
            category?.trim()?.takeIf { it.isNotEmpty() }?.let {
                builder.addQueryParameter("category", it.uppercase(Locale.ROOT))
            }
            val built = builder.build()
            return buildString {
                append(built.encodedPath)
                built.encodedQuery?.let { append('?').append(it) }
            }
        }

        fun buildWorkerNotificationsPath(
            unreadOnly: Boolean = false,
            limit: Int = 20,
            offset: Int = 0
        ): String = "/api/worker/notifications?unread_only=$unreadOnly&limit=${limit.coerceIn(1, 50)}&offset=${offset.coerceAtLeast(0)}"

        fun parsePushDeviceRegistrationResult(json: JSONObject): PushDeviceRegistrationResult? {
            val device = json.optJSONObject("device") ?: return null
            return PushDeviceRegistrationResult(
                deviceRegistrationId = device.optString("device_registration_id", "").trim(),
                platform = device.optString("platform", PLATFORM_ANDROID_FCM).trim(),
                deviceId = device.optString("device_id", "").trim(),
                isLoggedIn = device.optBoolean("is_logged_in", false),
                preferredProvinceId = device.optNullableNotifStr("preferred_province_id"),
                lastProjectId = device.optNullableNotifStr("last_project_id"),
                optInPromo = device.optBoolean("opt_in_promo", true),
                optInPersonal = device.optBoolean("opt_in_personal", true),
                active = device.optBoolean("active", true),
                lastSeenAt = device.optNullableNotifStr("last_seen_at"),
                updatedAt = device.optNullableNotifStr("updated_at")
            )
        }

        fun parsePublicNotificationsPage(
            json: JSONObject,
            defaultLimit: Int = 20,
            defaultOffset: Int = 0
        ): PublicNotificationCampaignPage {
            val arr = json.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val campaignId = obj.optString("campaign_id", "").trim()
                    if (campaignId.isEmpty()) continue
                    add(
                        PublicNotificationCampaignItem(
                            campaignId = campaignId,
                            title = obj.optString("title", "").trim(),
                            body = obj.optString("body", "").trim(),
                            category = obj.optString("category", "HOT_JOB").trim().uppercase(Locale.ROOT),
                            imageUrl = obj.optNullableNotifStr("image_url"),
                            ctaLabel = obj.optNullableNotifStr("cta_label"),
                            deepLinkPath = obj.optNullableNotifStr("deep_link_path"),
                            linkedPostId = obj.optNullableNotifStr("linked_post_id"),
                            sentAt = obj.optNullableNotifStr("sent_at"),
                            expiresAt = obj.optNullableNotifStr("expires_at")
                        )
                    )
                }
            }
            return PublicNotificationCampaignPage(
                items = items,
                total = json.optInt("total", items.size).coerceAtLeast(0),
                limit = json.optInt("limit", defaultLimit).coerceAtLeast(1),
                offset = json.optInt("offset", defaultOffset).coerceAtLeast(0)
            )
        }

        fun parseWorkerNotificationsPage(
            json: JSONObject,
            defaultLimit: Int = 20,
            defaultOffset: Int = 0
        ): WorkerPersonalNotificationPage {
            val arr = json.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val notifId = obj.optString("notification_id", "").trim()
                    if (notifId.isEmpty()) continue
                    val readAt = obj.optNullableNotifStr("read_at")
                    val isRead = if (obj.has("is_read")) obj.optBoolean("is_read", readAt != null) else readAt != null
                    add(
                        WorkerPersonalNotificationItem(
                            notificationId = notifId,
                            eventType = obj.optString("event_type", "SYSTEM").trim().uppercase(Locale.ROOT),
                            title = obj.optString("title", "").trim(),
                            body = obj.optString("body", "").trim(),
                            deepLinkPath = obj.optNullableNotifStr("deep_link_path"),
                            readAt = readAt,
                            isRead = isRead,
                            createdAt = obj.optString("created_at", "").trim()
                        )
                    )
                }
            }
            return WorkerPersonalNotificationPage(
                items = items,
                unreadCount = json.optInt("unread_count", items.count { !it.isRead }).coerceAtLeast(0),
                total = json.optInt("total", items.size).coerceAtLeast(0),
                limit = json.optInt("limit", defaultLimit).coerceAtLeast(1),
                offset = json.optInt("offset", defaultOffset).coerceAtLeast(0)
            )
        }

        fun formatCampaignCategoryVi(category: String?): String = when (category?.trim()?.uppercase(Locale.ROOT)) {
            "HOT_JOB" -> "Việc hot"
            "BENEFIT_PROMO" -> "Ưu đãi"
            "EVENT_NEWS" -> "Tin tức"
            "REFERRAL_BONUS" -> "Thưởng giới thiệu"
            else -> "Thông báo"
        }

        fun formatPersonalEventTypeVi(eventType: String?): String {
            val norm = eventType?.trim()?.uppercase(Locale.ROOT).orEmpty()
            return when {
                norm.contains("WORKDAY") -> "Check công"
                norm.contains("PAYSLIP") || norm.contains("SALARY_PAID") -> "Phiếu lương"
                norm.contains("ADVANCE") -> "Ứng lương"
                norm.contains("COMPLAINT") || norm.contains("DISPUTE") -> "Khiếu nại"
                norm.contains("REFERRAL") -> "Giới thiệu"
                norm.contains("APPLICATION") || norm.contains("INTERVIEW") -> "Ứng tuyển"
                else -> "Của tôi"
            }
        }
    }
}

private fun JSONObject.optNullableNotifStr(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key, "").trim().ifEmpty { null }
}

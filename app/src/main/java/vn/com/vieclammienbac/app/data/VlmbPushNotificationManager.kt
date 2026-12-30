package vn.com.vieclammienbac.app.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import vn.com.vieclammienbac.app.MainActivity
import vn.com.vieclammienbac.app.R
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

object VlmbPushContract {
    const val CHANNEL_ID_PROMO = "vlmb_promo"
    const val CHANNEL_ID_PERSONAL = "vlmb_personal"

    const val EXTRA_DEEP_LINK_PATH = "vlmb_deep_link_path"
    const val EXTRA_CAMPAIGN_ID = "vlmb_campaign_id"
    const val EXTRA_NOTIFICATION_ID = "vlmb_notification_id"

    const val ACTION_OPEN_PUSH_DESTINATION = "vn.com.vieclammienbac.app.ACTION_OPEN_PUSH"

    fun normalizeChannelId(raw: String?): String =
        when (raw?.trim()?.lowercase(Locale.ROOT)) {
            CHANNEL_ID_PERSONAL -> CHANNEL_ID_PERSONAL
            else -> CHANNEL_ID_PROMO
        }

    fun buildDeepLinkWithCampaign(
        deepLinkPath: String?,
        campaignId: String?
    ): String {
        val basePath = deepLinkPath?.trim()?.takeIf { it.startsWith("/") } ?: "/notifications"
        val cleanCampaignId = PublicJobsContract.normalizeCampaignId(campaignId) ?: return basePath
        if (basePath.contains("campaign_id=", ignoreCase = true)) return basePath
        val separator = if (basePath.contains('?')) '&' else '?'
        return "$basePath${separator}campaign_id=$cleanCampaignId"
    }

    fun notificationIdFor(
        campaignId: String?,
        notificationId: String?,
        title: String,
        body: String
    ): Int {
        val seed = listOfNotNull(
            campaignId?.takeIf { it.isNotBlank() },
            notificationId?.takeIf { it.isNotBlank() }
        ).firstOrNull() ?: "$title|$body"
        return (seed.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000)
    }
}

data class VlmbPushMessagePayload(
    val title: String,
    val body: String,
    val channelId: String,
    val deepLinkPath: String?,
    val imageUrl: String?,
    val campaignId: String?,
    val notificationId: String?,
    val eventType: String?,
    val unreadCount: Int? = null,
    val ctaLabel: String? = null,
    val category: String? = null
)

sealed interface VlmbPushRuntimeEvent {
    data class TokenRefreshed(val token: String) : VlmbPushRuntimeEvent
    data class MessageReceived(val payload: VlmbPushMessagePayload) : VlmbPushRuntimeEvent
}

object VlmbPushRuntimeBridge {
    private val _events = MutableSharedFlow<VlmbPushRuntimeEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<VlmbPushRuntimeEvent> = _events.asSharedFlow()

    fun emit(event: VlmbPushRuntimeEvent) {
        _events.tryEmit(event)
    }
}

object VlmbPushNotificationManager {
    private const val LOG_TAG = "VlmbPushManager"
    private const val MAX_IMAGE_BYTES = 4 * 1024 * 1024

    private val imageHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        runCatching {
            val nm = context.applicationContext
                .getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (nm.getNotificationChannel(VlmbPushContract.CHANNEL_ID_PROMO) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        VlmbPushContract.CHANNEL_ID_PROMO,
                        "Việc hot & Ưu đãi",
                        NotificationManager.IMPORTANCE_DEFAULT
                    ).apply {
                        description = "Tin tuyển dụng việc làm hot, lương cao và ưu đãi thưởng"
                        setShowBadge(true)
                    }
                )
            }
            if (nm.getNotificationChannel(VlmbPushContract.CHANNEL_ID_PERSONAL) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        VlmbPushContract.CHANNEL_ID_PERSONAL,
                        "Công lương & Cá nhân",
                        NotificationManager.IMPORTANCE_HIGH
                    ).apply {
                        description = "Thông báo check công, phiếu lương, ứng lương, khiếu nại và giới thiệu"
                        setShowBadge(true)
                        enableVibration(true)
                    }
                )
            }
        }
    }

    fun buildTapIntent(
        context: Context,
        payload: VlmbPushMessagePayload
    ): Intent {
        val resolvedPath = VlmbPushContract.buildDeepLinkWithCampaign(
            deepLinkPath = payload.deepLinkPath,
            campaignId = payload.campaignId
        )
        return Intent(context.applicationContext, MainActivity::class.java).apply {
            action = VlmbPushContract.ACTION_OPEN_PUSH_DESTINATION
            data = Uri.parse("vlmb://${resolvedPath.trimStart('/')}")
            putExtra(VlmbPushContract.EXTRA_DEEP_LINK_PATH, resolvedPath)
            payload.campaignId?.let { putExtra(VlmbPushContract.EXTRA_CAMPAIGN_ID, it) }
            payload.notificationId?.let { putExtra(VlmbPushContract.EXTRA_NOTIFICATION_ID, it) }
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
    }

    fun buildNotification(
        context: Context,
        payload: VlmbPushMessagePayload,
        largePicture: Bitmap? = null
    ): Notification {
        val appContext = context.applicationContext
        ensureNotificationChannels(appContext)
        val channelId = VlmbPushContract.normalizeChannelId(payload.channelId)
        val notifId = VlmbPushContract.notificationIdFor(
            campaignId = payload.campaignId,
            notificationId = payload.notificationId,
            title = payload.title,
            body = payload.body
        )
        val tapIntent = buildTapIntent(appContext, payload)
        val pendingIntent = PendingIntent.getActivity(
            appContext,
            notifId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setPriority(
                if (channelId == VlmbPushContract.CHANNEL_ID_PERSONAL) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        if (largePicture != null) {
            builder.setLargeIcon(largePicture)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(largePicture)
                    .bigLargeIcon(null as Bitmap?)
                    .setSummaryText(payload.body)
            )
        } else {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
        }
        return builder.build()
    }

    suspend fun showNotification(
        context: Context,
        payload: VlmbPushMessagePayload
    ): Notification {
        val bitmap = payload.imageUrl?.let { fetchSafeBitmap(it) }
        val notification = buildNotification(context, payload, bitmap)
        val notifId = VlmbPushContract.notificationIdFor(
            campaignId = payload.campaignId,
            notificationId = payload.notificationId,
            title = payload.title,
            body = payload.body
        )
        runCatching {
            val nm = context.applicationContext
                .getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            nm?.notify(notifId, notification)
        }
        return notification
    }

    suspend fun fetchSafeBitmap(imageUrl: String): Bitmap? = withContext(Dispatchers.IO) {
        val clean = imageUrl.trim()
        if (!clean.startsWith("https://", ignoreCase = true)) return@withContext null
        runCatching {
            val request = Request.Builder().url(clean).get().build()
            imageHttpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val contentLength = resp.body?.contentLength() ?: -1L
                if (contentLength > MAX_IMAGE_BYTES) return@use null
                val bytes = resp.body?.bytes() ?: return@use null
                if (bytes.isEmpty() || bytes.size > MAX_IMAGE_BYTES) return@use null
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }
        }.getOrNull()
    }

    fun isFirebaseConfigured(context: Context): Boolean {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return false
        return runCatching {
            FirebaseApp.getApps(context.applicationContext).isNotEmpty() ||
                FirebaseApp.initializeApp(context.applicationContext) != null
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    suspend fun tryFetchFcmToken(context: Context): String? {
        if (!isFirebaseConfigured(context)) return null
        return runCatching {
            suspendCancellableCoroutine<String?> { cont ->
                FirebaseMessaging.getInstance().token
                    .addOnSuccessListener { token ->
                        if (cont.isActive) cont.resume(token?.trim()?.takeIf { it.isNotEmpty() })
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }.onFailure { err ->
            Log.d(LOG_TAG, "FCM token unavailable: ${err.javaClass.simpleName}")
        }.getOrNull()
    }

    fun parseRemoteMessage(message: RemoteMessage): VlmbPushMessagePayload? {
        val data = message.data
        val notif = message.notification
        val title = data["title"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: notif?.title?.trim()?.takeIf { it.isNotEmpty() }
            ?: return null
        val body = data["body"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: notif?.body?.trim()?.takeIf { it.isNotEmpty() }
            ?: ""
        val channelId = VlmbPushContract.normalizeChannelId(
            data["channel_id"] ?: notif?.channelId
        )
        val deepLinkPath = data["deep_link_path"]?.trim()?.takeIf { it.isNotEmpty() }
        val imageUrl = data["image_url"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: notif?.imageUrl?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        val campaignId = PublicJobsContract.normalizeCampaignId(data["campaign_id"])
        val notificationId = data["notification_id"]?.trim()?.takeIf { it.isNotEmpty() }
        val eventType = data["event_type"]?.trim()?.takeIf { it.isNotEmpty() }
        val unreadCount = data["unread_count"]?.trim()?.toIntOrNull()?.coerceAtLeast(0)
        val ctaLabel = data["cta_label"]?.trim()?.takeIf { it.isNotEmpty() }
        val category = data["category"]?.trim()?.takeIf { it.isNotEmpty() }

        return VlmbPushMessagePayload(
            title = title,
            body = body,
            channelId = channelId,
            deepLinkPath = deepLinkPath,
            imageUrl = imageUrl,
            campaignId = campaignId,
            notificationId = notificationId,
            eventType = eventType,
            unreadCount = unreadCount,
            ctaLabel = ctaLabel,
            category = category
        )
    }
}

class VlmbFirebaseMessagingService : FirebaseMessagingService() {
    private val serviceScope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, _ -> }
    )

    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val clean = token.trim()
        if (clean.isEmpty()) return
        serviceScope.launch {
            VlmbNotificationPreferences.savePushToken(applicationContext, clean)
            VlmbPushRuntimeBridge.emit(VlmbPushRuntimeEvent.TokenRefreshed(clean))
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val payload = VlmbPushNotificationManager.parseRemoteMessage(message) ?: return
        serviceScope.launch {
            VlmbPushNotificationManager.showNotification(applicationContext, payload)
            VlmbPushRuntimeBridge.emit(VlmbPushRuntimeEvent.MessageReceived(payload))
        }
    }
}

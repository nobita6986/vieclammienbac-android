package vn.com.vieclammienbac.app.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import vn.com.vieclammienbac.app.BuildConfig
import java.io.File
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface CookieCipher {
    fun encrypt(plainBytes: ByteArray): ByteArray
    fun decrypt(cipherBytes: ByteArray): ByteArray
}

class AndroidKeystoreAesGcmCipher(
    private val keyAlias: String = "vlmb_portal_cookie_key_v1"
) : CookieCipher {

    @Synchronized
    private fun getOrCreateKey(): SecretKey {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = (ks.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.secretKey
        if (existing != null) return existing
        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGen.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return keyGen.generateKey()
    }

    override fun encrypt(plainBytes: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainBytes)
        return ByteArray(1 + iv.size + encrypted.size).apply {
            this[0] = iv.size.toByte()
            System.arraycopy(iv, 0, this, 1, iv.size)
            System.arraycopy(encrypted, 0, this, 1 + iv.size, encrypted.size)
        }
    }

    override fun decrypt(cipherBytes: ByteArray): ByteArray {
        require(cipherBytes.size > 14) { "Invalid encrypted payload" }
        val ivLen = cipherBytes[0].toInt() and 0xFF
        require(ivLen in 12..16 && cipherBytes.size > 1 + ivLen) { "Invalid IV" }
        val iv = cipherBytes.copyOfRange(1, 1 + ivLen)
        val payload = cipherBytes.copyOfRange(1 + ivLen, cipherBytes.size)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return cipher.doFinal(payload)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

/**
 * Host-only CookieJar: strips Domain= sharing semantics so cookies on `hrpartner.vn`,
 * staging hosts, and `bi.*` are strictly isolated per request host.
 */
class HostScopedCookieJar(
    private val storageFile: File? = null,
    private val cipher: CookieCipher = AndroidKeystoreAesGcmCipher(),
    private val nowMillis: () -> Long = { System.currentTimeMillis() }
) : CookieJar {

    private data class HostCookieKey(
        val host: String,
        val path: String,
        val name: String
    )

    private data class StoredCookie(
        val host: String,
        val cookie: Cookie
    )

    private data class StoredWorkerCccd(
        val appUserId: String,
        val cccdLast4: String,
        val cccdPlain: String
    )

    private val lock = Any()
    private var loaded = false
    private val store = LinkedHashMap<HostCookieKey, StoredCookie>()
    private val workerCccds = LinkedHashMap<String, StoredWorkerCccd>()

    private fun normalizeHost(baseUrlOrHost: String): String =
        baseUrlOrHost.trim().toHttpUrlOrNull()?.host?.lowercase(Locale.ROOT)
            ?: baseUrlOrHost.trim().lowercase(Locale.ROOT)

    private fun ensureLoadedLocked() {
        if (loaded) return
        loaded = true
        val file = storageFile ?: return
        if (!file.exists() || !file.isFile || file.length() <= 0L) return
        try {
            val plain = cipher.decrypt(file.readBytes()).toString(Charsets.UTF_8).trim()
            val arr: JSONArray
            if (plain.startsWith("{")) {
                val root = JSONObject(plain)
                arr = root.optJSONArray("cookies") ?: JSONArray()
                val cccdsObj = root.optJSONObject("worker_cccds")
                cccdsObj?.keys()?.forEach { hostKey ->
                    val entry = cccdsObj.optJSONObject(hostKey) ?: return@forEach
                    val normalizedHost = hostKey.trim().lowercase(Locale.ROOT)
                    val appUserId = entry.optString("app_user_id", "").trim()
                    val last4 = entry.optString("cccd_last4", "").trim()
                    val plainCccd = entry.optString("cccd_plain", "").trim()
                    if (normalizedHost.isNotEmpty() && appUserId.isNotEmpty() && plainCccd.isNotEmpty()) {
                        workerCccds[normalizedHost] = StoredWorkerCccd(appUserId, last4, plainCccd)
                    }
                }
            } else {
                arr = JSONArray(plain)
            }
            val now = nowMillis()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val host = obj.optString("host", "").trim().lowercase(Locale.ROOT)
                val name = obj.optString("name", "")
                val value = obj.optString("value", "")
                val path = obj.optString("path", "/").ifBlank { "/" }
                val expiresAt = obj.optLong("expires_at", Long.MAX_VALUE)
                val secure = obj.optBoolean("secure", true)
                val httpOnly = obj.optBoolean("http_only", true)
                val persistent = obj.optBoolean("persistent", false)
                if (host.isEmpty() || name.isEmpty() || expiresAt <= now) continue
                val builder = Cookie.Builder()
                    .name(name)
                    .value(value)
                    .hostOnlyDomain(host)
                    .path(path)
                if (persistent && expiresAt < Long.MAX_VALUE) builder.expiresAt(expiresAt)
                if (secure) builder.secure()
                if (httpOnly) builder.httpOnly()
                val rebuilt = builder.build()
                store[HostCookieKey(host, path, name)] = StoredCookie(host, rebuilt)
            }
        } catch (_: Exception) {
            store.clear()
            workerCccds.clear()
            runCatching { file.delete() }
        }
    }

    private fun persistLocked() {
        val file = storageFile ?: return
        val now = nowMillis()
        if (store.isEmpty() && workerCccds.isEmpty()) {
            runCatching { file.delete() }
            return
        }
        val arr = JSONArray()
        store.values.forEach { entry ->
            val c = entry.cookie
            if (c.expiresAt <= now) return@forEach
            arr.put(
                JSONObject().apply {
                    put("host", entry.host)
                    put("name", c.name)
                    put("value", c.value)
                    put("path", c.path)
                    put("expires_at", c.expiresAt)
                    put("secure", c.secure)
                    put("http_only", c.httpOnly)
                    put("persistent", c.persistent)
                }
            )
        }
        val cccdsJson = JSONObject().apply {
            workerCccds.forEach { (host, entry) ->
                put(
                    host,
                    JSONObject().apply {
                        put("app_user_id", entry.appUserId)
                        put("cccd_last4", entry.cccdLast4)
                        put("cccd_plain", entry.cccdPlain)
                    }
                )
            }
        }
        val payload = JSONObject().apply {
            put("cookies", arr)
            put("worker_cccds", cccdsJson)
        }
        runCatching {
            val encrypted = cipher.encrypt(payload.toString().toByteArray(Charsets.UTF_8))
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeBytes(encrypted)
            if (!tmp.renameTo(file)) {
                file.writeBytes(encrypted)
                tmp.delete()
            }
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val reqHost = url.host.lowercase(Locale.ROOT)
        val now = nowMillis()
        synchronized(lock) {
            ensureLoadedLocked()
            cookies.forEach { rawCookie ->
                val path = rawCookie.path.ifBlank { "/" }
                val key = HostCookieKey(reqHost, path, rawCookie.name)
                if (rawCookie.expiresAt <= now || rawCookie.value.isEmpty() && rawCookie.expiresAt <= now) {
                    store.remove(key)
                } else {
                    val hostOnly = Cookie.Builder()
                        .name(rawCookie.name)
                        .value(rawCookie.value)
                        .hostOnlyDomain(reqHost)
                        .path(path)
                        .apply {
                            if (rawCookie.persistent) expiresAt(rawCookie.expiresAt)
                            if (rawCookie.secure) secure()
                            if (rawCookie.httpOnly) httpOnly()
                        }
                        .build()
                    store[key] = StoredCookie(reqHost, hostOnly)
                }
            }
            persistLocked()
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val reqHost = url.host.lowercase(Locale.ROOT)
        val reqPath = url.encodedPath.ifEmpty { "/" }
        val now = nowMillis()
        synchronized(lock) {
            ensureLoadedLocked()
            val expired = mutableListOf<HostCookieKey>()
            val matched = mutableListOf<Cookie>()
            store.forEach { (key, entry) ->
                if (entry.cookie.expiresAt <= now) {
                    expired.add(key)
                } else if (
                    key.host == reqHost &&
                    pathMatches(reqPath, key.path) &&
                    (!entry.cookie.secure || url.isHttps)
                ) {
                    matched.add(entry.cookie)
                }
            }
            if (expired.isNotEmpty()) {
                expired.forEach { store.remove(it) }
                persistLocked()
            }
            return matched.sortedByDescending { it.path.length }
        }
    }

    fun hasCookiesForBaseUrl(baseUrl: String): Boolean {
        val httpUrl = baseUrl.trim().toHttpUrlOrNull() ?: return false
        return loadForRequest(httpUrl).isNotEmpty()
    }

    fun saveWorkerCccdForHost(
        baseUrlOrHost: String,
        appUserId: String,
        cccdLast4: String,
        cccdPlain: String
    ) {
        val targetHost = normalizeHost(baseUrlOrHost)
        val cleanUserId = appUserId.trim()
        val cleanPlain = cccdPlain.trim()
        if (targetHost.isEmpty() || cleanUserId.isEmpty() || cleanPlain.isEmpty()) return
        synchronized(lock) {
            ensureLoadedLocked()
            workerCccds[targetHost] = StoredWorkerCccd(cleanUserId, cccdLast4.trim(), cleanPlain)
            persistLocked()
        }
    }

    fun loadWorkerCccdForHost(
        baseUrlOrHost: String,
        appUserId: String,
        cccdLast4: String
    ): String? {
        val targetHost = normalizeHost(baseUrlOrHost)
        val cleanUserId = appUserId.trim()
        if (targetHost.isEmpty() || cleanUserId.isEmpty()) return null
        synchronized(lock) {
            ensureLoadedLocked()
            val stored = workerCccds[targetHost] ?: return null
            if (stored.appUserId != cleanUserId) return null
            val cleanLast4 = cccdLast4.trim()
            if (cleanLast4.isNotEmpty() && stored.cccdLast4.isNotEmpty() && stored.cccdLast4 != cleanLast4) {
                return null
            }
            return stored.cccdPlain
        }
    }

    fun clearHost(baseUrlOrHost: String) {
        val targetHost = normalizeHost(baseUrlOrHost)
        if (targetHost.isEmpty()) return
        synchronized(lock) {
            ensureLoadedLocked()
            val removed = store.keys.filter { it.host == targetHost }
            removed.forEach { store.remove(it) }
            val removedCccd = workerCccds.remove(targetHost) != null
            if (removed.isNotEmpty() || removedCccd) persistLocked()
        }
    }

    fun clearAll() {
        synchronized(lock) {
            loaded = true
            store.clear()
            workerCccds.clear()
            storageFile?.let { runCatching { it.delete() } }
        }
    }

    private fun pathMatches(requestPath: String, cookiePath: String): Boolean {
        if (requestPath == cookiePath) return true
        if (!requestPath.startsWith(cookiePath)) return false
        return cookiePath.endsWith("/") || requestPath.getOrNull(cookiePath.length) == '/'
    }

    /** Test-only helper to inspect stored cookie names by host without touching network. */
    internal fun cookieNamesForHost(host: String): Set<String> {
        val target = host.trim().lowercase(Locale.ROOT)
        synchronized(lock) {
            ensureLoadedLocked()
            return store.keys.filter { it.host == target }.map { it.name }.toSet()
        }
    }

    companion object {
        fun encodeDebugValue(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    }
}

data class HttpCallDiagnostic(
    val timestampUtc: String,
    val step: String,
    val endpoint: String,
    val durationMs: Long,
    val httpStatus: Int,
    val backendErrorCode: String?,
    val ioExceptionClass: String?,
    val payloadBytes: Long?
) {
    fun toNonPiiLine(): String =
        "ts=$timestampUtc step=$step endpoint=$endpoint status=$httpStatus code=${backendErrorCode ?: "-"} ex=${ioExceptionClass ?: "-"} bytes=${payloadBytes ?: -1} dur=${durationMs}ms"
}

class PortalApiException(
    val statusCode: Int,
    val backendCode: String,
    val field: String? = null,
    val retryAfterSeconds: Int? = null,
    override val message: String,
    val diagnostic: HttpCallDiagnostic? = null,
    cause: Throwable? = null
) : Exception(message, cause) {
    val isSessionExpired: Boolean
        get() = when {
            backendCode == "AUTH_INVALID_CURRENT_PASSWORD" ||
                backendCode == "AUTH_INVALID_CREDENTIALS" -> false
            statusCode == 401 ||
                backendCode == "UNAUTHENTICATED" ||
                backendCode == "AUTH_UNAUTHENTICATED" -> true
            else -> false
        }
    val isForbidden: Boolean
        get() = statusCode == 403
    val isExpiredPhoto: Boolean
        get() = statusCode == 410 || backendCode == "WORKER_ATTENDANCE_PHOTO_EXPIRED"
    val isNetworkError: Boolean
        get() = statusCode == 0
    val isRetryableSamePunch: Boolean
        get() = statusCode == 0 || statusCode >= 500
    val isConflictReloadNeeded: Boolean
        get() = statusCode == 409

    fun withDiagnostic(diag: HttpCallDiagnostic): PortalApiException =
        if (diagnostic != null) this else PortalApiException(
            statusCode = statusCode,
            backendCode = backendCode,
            field = field,
            retryAfterSeconds = retryAfterSeconds,
            message = message,
            diagnostic = diag,
            cause = cause
        )
}

class PortalHttpClient(
    baseUrl: String = BuildConfig.PUBLIC_JOBS_PORTAL_URL,
    val cookieJar: HostScopedCookieJar = HostScopedCookieJar(),
    client: OkHttpClient? = null
) {
    val normalizedBaseUrl: String = PublicJobsContract.normalizeBaseUrl(baseUrl)
    val origin: String = resolveOrigin(normalizedBaseUrl)

    val okHttpClient: OkHttpClient = if (client == null) {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .pingInterval(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .connectionPool(ConnectionPool(5, 30, TimeUnit.SECONDS))
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .cookieJar(cookieJar)
            .build()
    } else if (client.cookieJar == cookieJar) {
        client
    } else {
        client.newBuilder()
            .cookieJar(cookieJar)
            .build()
    }

    internal val multipartOkHttpClient: OkHttpClient = if (client == null) {
        okHttpClient.newBuilder()
            .protocols(listOf(Protocol.HTTP_1_1))
            .callTimeout(90, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .build()
    } else {
        okHttpClient
    }

    suspend fun getJson(pathWithQuery: String): JSONObject {
        val request = Request.Builder()
            .url(resolveUrl(pathWithQuery))
            .get()
            .header("Accept", "application/json")
            .header("Cache-Control", "no-store")
            .build()
        return executeJson(request = request, isWrite = false).second
    }

    suspend fun postJson(
        path: String,
        bodyJson: JSONObject? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): Pair<Int, JSONObject> {
        val rawBody = (bodyJson?.toString() ?: "").toRequestBody(
            if (bodyJson != null) JSON_MEDIA_TYPE else EMPTY_MEDIA_TYPE
        )
        val builder = Request.Builder()
            .url(resolveUrl(path))
            .header("Accept", "application/json")
            .header("Origin", origin)
        if (bodyJson != null) {
            builder.header("Content-Type", "application/json")
        }
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        builder.post(rawBody)
        return executeJson(request = builder.build(), allowEmptySuccess = true, isWrite = true)
    }

    suspend fun patchJson(
        path: String,
        bodyJson: JSONObject,
        extraHeaders: Map<String, String> = emptyMap()
    ): JSONObject {
        val builder = Request.Builder()
            .url(resolveUrl(path))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("Origin", origin)
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        builder.patch(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
        return executeJson(request = builder.build(), isWrite = true).second
    }

    suspend fun putJson(
        path: String,
        bodyJson: JSONObject,
        extraHeaders: Map<String, String> = emptyMap()
    ): Pair<Int, JSONObject> {
        val builder = Request.Builder()
            .url(resolveUrl(path))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("Origin", origin)
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        builder.put(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
        return executeJson(request = builder.build(), allowEmptySuccess = true, isWrite = true)
    }

    suspend fun deleteJson(
        path: String,
        bodyJson: JSONObject? = null,
        extraHeaders: Map<String, String> = emptyMap()
    ): Pair<Int, JSONObject> {
        val builder = Request.Builder()
            .url(resolveUrl(path))
            .header("Accept", "application/json")
            .header("Origin", origin)
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        if (bodyJson != null) {
            builder.header("Content-Type", "application/json")
            builder.delete(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
        } else {
            builder.delete()
        }
        return executeJson(request = builder.build(), allowEmptySuccess = true, isWrite = true)
    }

    suspend fun postMultipart(
        path: String,
        multipartBody: RequestBody,
        step: String = "punch_upload",
        extraHeaders: Map<String, String> = emptyMap()
    ): JSONObject {
        val builder = Request.Builder()
            .url(resolveUrl(path))
            .header("Accept", "application/json")
            .header("Origin", origin)
        extraHeaders.forEach { (k, v) -> builder.header(k, v) }
        val request = builder
            .post(multipartBody)
            .build()
        return executeJson(
            request = request,
            httpClient = multipartOkHttpClient,
            step = step,
            isWrite = true
        ).second
    }

    suspend fun getBytes(pathWithQuery: String): ByteArray {
        val request = Request.Builder()
            .url(resolveUrl(pathWithQuery))
            .get()
            .header("Accept", "image/jpeg,image/png,image/webp,*/*")
            .build()
        return executeCall(request = request, isWrite = false) { response ->
            if (!response.isSuccessful) {
                throw mapPortalHttpError(
                    statusCode = response.code,
                    bodyStr = response.body?.string().orEmpty(),
                    retryAfterHeader = response.header("Retry-After")
                )
            }
            response.body?.bytes() ?: throw PortalApiException(
                statusCode = response.code,
                backendCode = "EMPTY_BODY",
                message = "Không đọc được dữ liệu từ máy chủ."
            )
        }
    }

    private suspend fun executeJson(
        request: Request,
        allowEmptySuccess: Boolean = false,
        httpClient: OkHttpClient = okHttpClient,
        step: String = "http_call",
        isWrite: Boolean = false
    ): Pair<Int, JSONObject> {
        return executeCall(
            request = request,
            httpClient = httpClient,
            step = step,
            isWrite = isWrite
        ) { response ->
            val bodyStr = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw mapPortalHttpError(
                    statusCode = response.code,
                    bodyStr = bodyStr,
                    retryAfterHeader = response.header("Retry-After")
                )
            }
            if (bodyStr.isBlank() && allowEmptySuccess) {
                return@executeCall response.code to JSONObject().put("ok", true)
            }
            val parsed = try {
                JSONObject(bodyStr)
            } catch (e: Exception) {
                throw PortalApiException(
                    statusCode = response.code,
                    backendCode = "CONTRACT_INVALID",
                    message = "Phản hồi từ máy chủ không đúng định dạng JSON hợp lệ.",
                    cause = e
                )
            }
            response.code to parsed
        }
    }

    private suspend inline fun <T> executeCall(
        request: Request,
        httpClient: OkHttpClient = okHttpClient,
        step: String = "http_call",
        isWrite: Boolean = false,
        crossinline onResponse: (okhttp3.Response) -> T
    ): T = withContext(Dispatchers.IO) {
        val baseRequest = withAppVersionHeaders(request, normalizedBaseUrl)
        val maxAttempts = if (isWrite) 1 else 3
        val retryDelaysMs = longArrayOf(200L, 500L)
        val endpoint = baseRequest.url.encodedPath
        val payloadBytes = runCatching { baseRequest.body?.contentLength() }.getOrNull()?.takeIf { it >= 0L }
        var attempt = 0
        while (true) {
            val attemptRequest = if (attempt == 0) {
                baseRequest
            } else {
                baseRequest.newBuilder().header("Connection", "close").build()
            }
            val startMs = System.currentTimeMillis()
            val call = httpClient.newCall(attemptRequest)
            val cancelHandle = currentCoroutineContext()[Job]?.invokeOnCompletion { cause ->
                if (cause is CancellationException) {
                    call.cancel()
                }
            }
            try {
                return@withContext call.execute().use(onResponse)
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                val diag = HttpCallDiagnostic(
                    timestampUtc = formatDiagnosticUtc(System.currentTimeMillis()),
                    step = step,
                    endpoint = endpoint,
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                    httpStatus = e.statusCode,
                    backendErrorCode = e.backendCode,
                    ioExceptionClass = null,
                    payloadBytes = payloadBytes
                )
                runCatching { Log.w(LOG_TAG, diag.toNonPiiLine()) }
                throw e.withDiagnostic(diag)
            } catch (e: SocketTimeoutException) {
                if (call.isCanceled() || !currentCoroutineContext().isActive) {
                    throw CancellationException("HTTP call cancelled", e)
                }
                val diag = HttpCallDiagnostic(
                    timestampUtc = formatDiagnosticUtc(System.currentTimeMillis()),
                    step = step,
                    endpoint = endpoint,
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                    httpStatus = 0,
                    backendErrorCode = "NETWORK_TIMEOUT",
                    ioExceptionClass = e.javaClass.simpleName,
                    payloadBytes = payloadBytes
                )
                runCatching { Log.w(LOG_TAG, diag.toNonPiiLine()) }
                if (!isWrite && attempt + 1 < maxAttempts) {
                    delay(retryDelaysMs[attempt])
                    attempt++
                    continue
                }
                val actionLabel = if (isWrite) "bấm Gửi lại" else "bấm Thử lại"
                throw PortalApiException(
                    statusCode = 0,
                    backendCode = "NETWORK_TIMEOUT",
                    message = "Kết nối tới máy chủ quá thời gian chờ. Vui lòng $actionLabel.",
                    diagnostic = diag,
                    cause = e
                )
            } catch (e: InterruptedIOException) {
                if (call.isCanceled() || !currentCoroutineContext().isActive) {
                    throw CancellationException("HTTP call cancelled", e)
                }
                val diag = HttpCallDiagnostic(
                    timestampUtc = formatDiagnosticUtc(System.currentTimeMillis()),
                    step = step,
                    endpoint = endpoint,
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                    httpStatus = 0,
                    backendErrorCode = "NETWORK_TIMEOUT",
                    ioExceptionClass = e.javaClass.simpleName,
                    payloadBytes = payloadBytes
                )
                runCatching { Log.w(LOG_TAG, diag.toNonPiiLine()) }
                if (!isWrite && attempt + 1 < maxAttempts) {
                    delay(retryDelaysMs[attempt])
                    attempt++
                    continue
                }
                val actionLabel = if (isWrite) "bấm Gửi lại" else "bấm Thử lại"
                throw PortalApiException(
                    statusCode = 0,
                    backendCode = "NETWORK_TIMEOUT",
                    message = "Kết nối tới máy chủ quá thời gian chờ. Vui lòng $actionLabel.",
                    diagnostic = diag,
                    cause = e
                )
            } catch (e: IOException) {
                if (call.isCanceled() || !currentCoroutineContext().isActive) {
                    throw CancellationException("HTTP call cancelled", e)
                }
                val diag = HttpCallDiagnostic(
                    timestampUtc = formatDiagnosticUtc(System.currentTimeMillis()),
                    step = step,
                    endpoint = endpoint,
                    durationMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                    httpStatus = 0,
                    backendErrorCode = "NETWORK_ERROR",
                    ioExceptionClass = e.javaClass.simpleName,
                    payloadBytes = payloadBytes
                )
                runCatching { Log.w(LOG_TAG, diag.toNonPiiLine()) }
                if (!isWrite && attempt + 1 < maxAttempts) {
                    delay(retryDelaysMs[attempt])
                    attempt++
                    continue
                }
                val actionLabel = if (isWrite) "bấm Gửi lại" else "bấm Thử lại"
                throw PortalApiException(
                    statusCode = 0,
                    backendCode = "NETWORK_ERROR",
                    message = "Mất kết nối mạng. Vui lòng kiểm tra Internet và $actionLabel.",
                    diagnostic = diag,
                    cause = e
                )
            } finally {
                cancelHandle?.dispose()
            }
        }
        @Suppress("UNREACHABLE_CODE")
        throw IllegalStateException("Unreachable")
    }

    private fun resolveUrl(relativePathAndQuery: String): HttpUrl {
        val normalizedPath = if (relativePathAndQuery.startsWith("/")) {
            relativePathAndQuery
        } else {
            "/$relativePathAndQuery"
        }
        return "$normalizedBaseUrl$normalizedPath".toHttpUrlOrNull() ?: throw PortalApiException(
            statusCode = 400,
            backendCode = "URL_INVALID",
            message = "Đường dẫn API không hợp lệ."
        )
    }

    companion object {
        private const val LOG_TAG = "VlmbPortalHttp"
        const val HEADER_APP_VERSION = "X-App-Version"
        const val HEADER_APP_BUILD = "X-App-Build"
        const val HEADER_APP_ID = "X-App-Id"
        const val APP_ID_VALUE = "vn.com.vieclammienbac.app"
        private val EXTERNAL_STORAGE_HOST_SUFFIXES = listOf(
            ".r2.cloudflarestorage.com",
            ".amazonaws.com",
            ".storage.googleapis.com"
        )
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        private val EMPTY_MEDIA_TYPE = "text/plain; charset=utf-8".toMediaType()

        fun shouldAttachAppVersionHeaders(requestUrl: HttpUrl, portalBaseUrl: String): Boolean {
            val portalHost = portalBaseUrl.toHttpUrlOrNull()?.host?.lowercase(Locale.ROOT) ?: return false
            val reqHost = requestUrl.host.lowercase(Locale.ROOT)
            if (reqHost != portalHost) return false
            return EXTERNAL_STORAGE_HOST_SUFFIXES.none { suffix -> reqHost.endsWith(suffix) }
        }

        fun withAppVersionHeaders(request: Request, portalBaseUrl: String): Request {
            if (!shouldAttachAppVersionHeaders(request.url, portalBaseUrl)) {
                return request
            }
            return request.newBuilder()
                .header(HEADER_APP_VERSION, BuildConfig.VERSION_NAME)
                .header(HEADER_APP_BUILD, BuildConfig.VERSION_CODE.toString())
                .header(HEADER_APP_ID, APP_ID_VALUE)
                .build()
        }

        private fun formatDiagnosticUtc(epochMs: Long): String =
            SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
                timeZone = TimeZone.getTimeZone("UTC")
            }.format(Date(epochMs))

        fun resolveOrigin(normalizedBaseUrl: String): String {
            val url = normalizedBaseUrl.toHttpUrlOrNull()
                ?: return normalizedBaseUrl.trimEnd('/')
            val isDefaultPort = (url.scheme == "https" && url.port == 443) ||
                (url.scheme == "http" && url.port == 80)
            return if (isDefaultPort) {
                "${url.scheme}://${url.host}"
            } else {
                "${url.scheme}://${url.host}:${url.port}"
            }
        }

        private fun JSONObject?.optNonBlankString(key: String): String? {
            if (this == null || !has(key) || isNull(key)) return null
            val raw = opt(key) as? String ?: return null
            return raw.trim().ifEmpty { null }
        }

        fun mapPortalHttpError(
            statusCode: Int,
            bodyStr: String,
            retryAfterHeader: String? = null
        ): PortalApiException {
            val errObj = runCatching { JSONObject(bodyStr) }.getOrNull()
            val nested = errObj?.optJSONObject("error")
            val code = (errObj.optNonBlankString("code")
                ?: nested.optNonBlankString("code")
                ?: "HTTP_$statusCode").uppercase(Locale.ROOT)
            val field = errObj.optNonBlankString("field")
                ?: nested.optNonBlankString("field")
            val backendMessage = errObj.optNonBlankString("message")
                ?: nested.optNonBlankString("message")
            val retryAfter = retryAfterHeader?.trim()?.toIntOrNull()?.takeIf { it > 0 }
                ?: errObj?.optInt("retry_after_seconds", 0)?.takeIf { it > 0 }

            val message = when {
                (statusCode == 401 &&
                    code != "AUTH_INVALID_CURRENT_PASSWORD" &&
                    code != "AUTH_INVALID_CREDENTIALS") ||
                    code == "UNAUTHENTICATED" ||
                    code == "AUTH_UNAUTHENTICATED" ->
                    "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
                code == "MAINTENANCE_MODE" ->
                    backendMessage ?: "Hệ thống đang bảo trì. Vui lòng thử lại sau."
                code == "WORKER_ATTENDANCE_PHOTO_EXPIRED" || statusCode == 410 ->
                    "Ảnh chấm công chỉ hiển thị trong 60 ngày."
                code == "AUTH_INVALID_CREDENTIALS" ->
                    "Thông tin đăng nhập chưa chính xác."
                code == "AUTH_LOGIN_MODE_MISMATCH" ->
                    "Loại tài khoản không đúng với tab đăng nhập đang chọn hoặc không được phép trên cổng Việc làm."
                code == "ACCOUNT_PENDING_ACTIVATION" ->
                    "Tài khoản đang chờ kích hoạt. Vui lòng liên hệ bộ phận HRP."
                code == "ACCOUNT_NOT_AVAILABLE" || code == "ACTOR_DISABLED" ->
                    "Tài khoản hiện không khả dụng trên cổng Việc làm."
                code == "WORKER_ACCOUNT_LOCKED" ->
                    "Tài khoản NLĐ đang tạm khóa. Vui lòng liên hệ nhân sự HRP."
                code == "WORKER_DISPLAY_NAME_INVALID" ->
                    "Họ và tên cần từ 2 đến 120 ký tự."
                code == "WORKER_PHONE_INVALID" ->
                    "Số điện thoại chưa hợp lệ. Vui lòng nhập SĐT Việt Nam gồm 10 số."
                code == "WORKER_PHONE_TAKEN" ->
                    "Số điện thoại này đã được đăng ký. Vui lòng đăng nhập hoặc dùng số khác."
                code == "WORKER_USERNAME_INVALID" ->
                    "Username cần 3–48 ký tự, chỉ gồm chữ thường không dấu, số, dấu chấm, gạch dưới hoặc gạch ngang."
                code == "WORKER_USERNAME_TAKEN" ->
                    "Username này đã được sử dụng. Vui lòng chọn username khác."
                code == "WORKER_PASSWORD_WEAK" ->
                    "Mật khẩu cần tối thiểu 8 ký tự."
                code == "WORKER_CCCD_INVALID" ->
                    "Số CCCD không hợp lệ. Vui lòng nhập đúng 12 chữ số hoặc để trống."
                code == "WORKER_CCCD_TAKEN" ->
                    "Số CCCD này đã tồn tại trên hệ thống. Vui lòng đăng nhập hoặc liên hệ HRP."
                code == "RATE_LIMITED" ->
                    if (retryAfter != null) "Bạn thao tác quá nhanh. Vui lòng thử lại sau $retryAfter giây."
                    else "Bạn thao tác quá nhanh. Vui lòng thử lại sau ít phút."
                code == "REGISTRATION_UNAVAILABLE" ->
                    "Chức năng đăng ký tài khoản đang tạm bảo trì. Vui lòng thử lại sau."
                code == "WORKER_PORTAL_DISABLED" || code == "WORKER_PORTAL_FORBIDDEN" ->
                    "Tài khoản không có quyền truy cập cổng Người lao động."
                code == "PARTNER_FORBIDDEN" ->
                    "Tài khoản không có quyền truy cập chức năng này."
                code == "PARTNER_INVALID" ->
                    "Dữ liệu đối tác hoặc bộ lọc không hợp lệ. Vui lòng kiểm tra lại."
                code == "PARTNER_CONFLICT" ->
                    "Dữ liệu đối tác đã thay đổi hoặc bị trùng lặp. Vui lòng tải lại và thử lại."
                code == "CSRF_REJECTED" ->
                    "Yêu cầu không hợp lệ về nguồn gốc truy cập. Vui lòng cập nhật app hoặc thử lại."
                code == "PASSWORD_CHANGE_INVALID" || code == "PASSWORD_POLICY_REJECTED" || code == "AUTH_PASSWORD_TOO_WEAK" ->
                    "Mật khẩu mới cần tối thiểu 8 ký tự và không được trùng mật khẩu mặc định."
                code == "CURRENT_PASSWORD_INVALID" || code == "AUTH_INVALID_CURRENT_PASSWORD" ->
                    "Mật khẩu hiện tại chưa chính xác."
                code == "VERSION_CONFLICT" ->
                    "Hồ sơ đã được cập nhật ở nơi khác. Vui lòng tải lại và thử lại."
                code == "WORKER_ATTENDANCE_OUT_OF_RADIUS" ->
                    "Bạn đang ở ngoài phạm vi 200 m của dự án nên chưa thể chấm công."
                code == "WORKER_ATTENDANCE_GPS_ACCURACY_TOO_POOR" ->
                    "Tín hiệu GPS chưa đủ chính xác. Vui lòng ra khu vực thoáng và lấy lại vị trí."
                code == "WORKER_ATTENDANCE_GPS_STALE" || code == "WORKER_ATTENDANCE_GPS_FUTURE_TIMESTAMP" ->
                    "Dữ liệu vị trí GPS đã cũ hoặc lệch giờ. Vui lòng lấy lại vị trí mới."
                code == "WORKER_ATTENDANCE_GPS_INVALID" ->
                    "Dữ liệu tọa độ GPS không hợp lệ. Vui lòng lấy lại vị trí mới."
                code == "WORKER_ATTENDANCE_PROJECT_LOCATION_UNCONFIRMED" ->
                    "Dự án chưa được xác nhận tọa độ chấm công."
                code == "WORKER_ATTENDANCE_EPISODE_SELECTION_REQUIRED" ->
                    "Bạn đang làm nhiều dự án, vui lòng chọn đúng dự án cần chấm công."
                code == "WORKER_ATTENDANCE_EPISODE_NOT_STARTED" || code == "WORKER_ATTENDANCE_EPISODE_NOT_ACTIVE" ->
                    "Hồ sơ làm việc tại dự án này chưa đến ngày bắt đầu hoặc không còn hoạt động."
                code == "WORKER_ATTENDANCE_OPEN_SHIFT_EXISTS" ->
                    "Bạn đang có ca mở chưa chấm công Ra. Vui lòng chấm công Ra trước."
                code == "WORKER_ATTENDANCE_NO_OPEN_SHIFT" || code == "WORKER_ATTENDANCE_SHIFT_ALREADY_CLOSED" ->
                    "Không tìm thấy ca đang mở hợp lệ để chấm công Ra."
                code == "WORKER_ATTENDANCE_SHIFT_PAIR_WINDOW_EXCEEDED" || code == "WORKER_ATTENDANCE_SHIFT_ALREADY_AUTO_CLOSED" ->
                    "Ca mở trước đó đã quá giới hạn thời gian ghép cặp."
                code == "WORKER_ATTENDANCE_SHIFT_PROJECT_MISMATCH" || code == "OPEN_SHIFT_PROJECT_MISMATCH" ->
                    "Dự án hiện tại không khớp với ca đang mở. Hệ thống sẽ tải lại trạng thái ca."
                code == "WORKER_ATTENDANCE_PROJECT_CHANGED" ->
                    "Dự án chấm công đã thay đổi. Vui lòng kiểm tra lại dự án trước khi chấm công."
                code == "WORKER_ATTENDANCE_EPISODE_MISMATCH" ->
                    "Đợt làm việc đã chọn không khớp với trạng thái hiện tại. Vui lòng kiểm tra lại."
                code == "WORKER_ATTENDANCE_IDEMPOTENCY_CONFLICT" ->
                    "Lượt chấm công này đã được ghi nhận trước đó với dữ liệu khác. Hệ thống sẽ tải lại trạng thái mới nhất."
                code == "WORKER_ATTENDANCE_CONFLICT" || code == "WORKER_ATTENDANCE_IMMUTABLE" ->
                    "Trạng thái ca làm việc vừa thay đổi. Vui lòng kiểm tra lại trước khi thao tác."
                code == "WORKER_ATTENDANCE_PHOTO_SIZE_MISMATCH" ->
                    "Kích thước ảnh chấm công không khớp hoặc vượt quá giới hạn. Vui lòng chụp lại ảnh."
                code == "WORKER_ATTENDANCE_PHOTO_SHA256_MISMATCH" ->
                    "Dữ liệu ảnh chấm công bị lỗi khi truyền tải. Vui lòng chụp lại ảnh."
                code == "WORKER_ATTENDANCE_PHOTO_METADATA_INVALID" || code == "WORKER_ATTENDANCE_PHOTO_CONTENT_INVALID" ->
                    "Ảnh chụp chấm công không hợp lệ. Vui lòng chụp lại ảnh."
                code == "WORKER_COMPLAINT_PHOTO_TOO_LARGE" ->
                    "Ảnh bằng chứng vượt quá dung lượng tối đa 10 MB. Vui lòng chọn ảnh nhỏ hơn."
                code == "REQUEST_BODY_TOO_LARGE" ->
                    "Dữ liệu tải lên vượt quá dung lượng cho phép. Vui lòng giảm kích thước ảnh và thử lại."
                statusCode == 413 ->
                    "Ảnh chụp chấm công vượt quá dung lượng cho phép. Vui lòng chụp lại ảnh."
                code == "WORKER_ATTENDANCE_INVALID" ->
                    "Dữ liệu chấm công chưa hợp lệ. Vui lòng thử lại."
                code == "WORKER_ATTENDANCE_COMMIT_INDETERMINATE" ->
                    "Máy chủ chưa xác nhận được kết quả ghi nhận. Vui lòng bấm Gửi lại để tránh trùng ca."
                code == "WORKER_ATTENDANCE_STORAGE_UNAVAILABLE" || code == "WORKER_ATTENDANCE_UNAVAILABLE" ->
                    "Hệ thống chấm công đang tạm thời gián đoạn. Vui lòng bấm Gửi lại."
                code == "WORKER_COMPLAINT_CLOSED" ->
                    "Khiếu nại này đã được đóng, không thể gửi thêm phản hồi."
                code == "WORKER_COMPLAINT_APPEAL_NOT_ALLOWED" ->
                    "Khiếu nại này không thể gửi lên Ban Giám đốc (chỉ áp dụng 1 lần sau khi đã có kết quả)."
                code == "WORKER_COMPLAINT_NOT_FOUND" ->
                    "Không tìm thấy khiếu nại hoặc bạn không có quyền truy cập."
                code == "WORKER_COMPLAINT_FORBIDDEN" ->
                    "Bạn không có quyền truy cập khiếu nại này."
                code == "WORKER_COMPLAINT_TOO_MANY_PHOTOS" ->
                    "Chỉ được đính kèm tối đa 10 ảnh bằng chứng cho mỗi khiếu nại."
                code == "WORKER_COMPLAINT_PHOTO_INVALID" || code == "WORKER_COMPLAINT_PHOTO_UNSUPPORTED" ->
                    "Định dạng ảnh bằng chứng không hợp lệ. Chỉ hỗ trợ JPEG, PNG hoặc WebP."
                code == "WORKER_COMPLAINT_ENTRY_INVALID" ->
                    "Đợt làm việc đã chọn không hợp lệ hoặc chưa được xác minh."
                code == "WORKER_COMPLAINT_INVALID_INPUT" ->
                    "Nội dung khiếu nại chưa hợp lệ. Vui lòng kiểm tra loại khiếu nại và nội dung (10–4000 ký tự)."
                code == "WORKER_COMPLAINT_IDEMPOTENCY_CONFLICT" ->
                    "Yêu cầu khiếu nại bị trùng khóa phiên với dữ liệu khác. Vui lòng thử lại."
                code == "WORKER_COMPLAINT_STORAGE_UNAVAILABLE" ->
                    "Hệ thống lưu trữ ảnh tạm thời gián đoạn. Vui lòng bấm Gửi lại."
                code == "WORKER_REFERRAL_SELF_FORBIDDEN" ->
                    "Bạn không thể tự giới thiệu số điện thoại của chính mình."
                code == "WORKER_REFERRAL_DUPLICATE_ACTIVE" ->
                    "Bạn đã giới thiệu số điện thoại này trong 30 ngày gần đây."
                code == "WORKER_REFERRAL_INVALID_INPUT" ->
                    "Thông tin giới thiệu chưa hợp lệ. Vui lòng kiểm tra họ tên và số điện thoại."
                code == "WORKER_REFERRAL_BRIEF_INVALID" ->
                    "Tin tuyển dụng đã chọn không còn mở hoặc không hợp lệ."
                code == "WORKDAY_ROW_NOT_FOUND" ->
                    "Không tìm thấy bảng công tương ứng."
                code == "WORKDAY_ROW_DISPUTED" ->
                    "Dòng công này đang có phiếu báo sai công nên không thể xác nhận đúng công."
                code == "WORKDAY_CHECK_FINALIZED" ->
                    "Kế toán đã chốt công cho kỳ này nên không thể thay đổi xác nhận."
                code == "WORKDAY_PAYSLIP_ROW_NOT_FOUND" ->
                    "Không tìm thấy phiếu lương tương ứng."
                code == "WORKDAY_PAYSLIP_ROW_DISPUTED" ->
                    "Phiếu lương này đang có phiếu báo sai lương chờ kế toán kiểm tra."
                code == "APPROVAL_INPUT_INVALID" ->
                    backendMessage ?: "Thông tin báo sai công chưa hợp lệ. Vui lòng kiểm tra lại."
                code == "APPROVAL_DUPLICATE_OPEN" || code == "APPROVAL_CONFLICT" ->
                    backendMessage ?: "Bạn đã gửi báo sai công cho kỳ này và đang chờ xử lý."
                statusCode == 503 ->
                    backendMessage ?: "Hệ thống đang bảo trì hoặc tạm thời không khả dụng. Vui lòng thử lại sau."
                statusCode == 429 ->
                    if (retryAfter != null) "Bạn thao tác quá nhanh. Vui lòng thử lại sau $retryAfter giây."
                    else "Bạn thao tác quá nhanh. Vui lòng thử lại sau ít phút."
                statusCode == 403 ->
                    "Bạn không có quyền thực hiện thao tác này."
                statusCode == 404 ->
                    "Không tìm thấy dữ liệu hoặc chức năng chưa được bật."
                else ->
                    "Không thể thực hiện yêu cầu lúc này. Vui lòng thử lại sau."
            }
            return PortalApiException(
                statusCode = statusCode,
                backendCode = code,
                field = field,
                retryAfterSeconds = retryAfter,
                message = message
            )
        }
    }
}

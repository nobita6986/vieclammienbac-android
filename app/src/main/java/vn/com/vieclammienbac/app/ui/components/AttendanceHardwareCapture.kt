package vn.com.vieclammienbac.app.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.location.LocationRequest
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.FileProvider
import androidx.core.location.LocationManagerCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.Granularity
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.max

data class CapturedGpsFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Double,
    val capturedAtIsoUtc: String,
    val capturedAtEpochMs: Long = parseUtcIsoEpochMs(capturedAtIsoUtc)
)

internal fun parseUtcIsoEpochMs(isoUtc: String): Long {
    val trimmed = isoUtc.trim()
    val patterns = arrayOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(trimmed)
        }.getOrNull()
        if (parsed != null) return parsed.time
    }
    return 0L
}

interface AttendanceLocationProvider {
    fun isLocationEnabled(context: Context): Boolean = true
    suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix>
    suspend fun captureFreshFix(context: Context, maxGpsAgeSeconds: Int): Result<CapturedGpsFix> =
        captureFreshFix(context)
    suspend fun captureFreshFix(
        context: Context,
        maxGpsAgeSeconds: Int,
        maxAccuracyMeters: Int
    ): Result<CapturedGpsFix> = captureFreshFix(context, maxGpsAgeSeconds)
}

interface AttendancePhotoPreparer {
    fun createTempCaptureFile(context: Context): Pair<File, Uri>
    suspend fun readAndCompressJpeg(file: File): Result<ByteArray>
}

object DefaultAttendanceLocationProvider : AttendanceLocationProvider {

    private const val PRIMARY_FIX_TIMEOUT_MS = 8_000L
    private const val FALLBACK_FIX_TIMEOUT_MS = 4_000L
    private const val SINGLE_PROVIDER_TIMEOUT_MS = 12_000L
    private const val MAX_CACHE_CAP_MS = 45_000L
    private const val CACHE_UPLOAD_BUFFER_MS = 15_000L

    private fun enabledProvidersInHighAccuracyOrder(manager: LocationManager): List<String> = buildList {
        if (runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
            add(LocationManager.GPS_PROVIDER)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            runCatching { manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
        ) {
            add(LocationManager.FUSED_PROVIDER)
        }
        if (runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
            add(LocationManager.NETWORK_PROVIDER)
        }
    }

    override fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return LocationManagerCompat.isLocationEnabled(manager) &&
            enabledProvidersInHighAccuracyOrder(manager).isNotEmpty()
    }

    override suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix> =
        captureFreshFix(context, maxGpsAgeSeconds = 60, maxAccuracyMeters = 50)

    override suspend fun captureFreshFix(context: Context, maxGpsAgeSeconds: Int): Result<CapturedGpsFix> =
        captureFreshFix(context, maxGpsAgeSeconds = maxGpsAgeSeconds, maxAccuracyMeters = 50)

    @SuppressLint("MissingPermission")
    override suspend fun captureFreshFix(
        context: Context,
        maxGpsAgeSeconds: Int,
        maxAccuracyMeters: Int
    ): Result<CapturedGpsFix> = captureFreshFixInternal(
        context = context,
        maxGpsAgeSeconds = maxGpsAgeSeconds,
        maxAccuracyMeters = maxAccuracyMeters,
        primaryTimeoutMs = PRIMARY_FIX_TIMEOUT_MS,
        fallbackTimeoutMs = FALLBACK_FIX_TIMEOUT_MS,
        singleTimeoutMs = SINGLE_PROVIDER_TIMEOUT_MS
    )

    private fun isValidFix(location: Location?): Boolean =
        location != null && !(location.latitude == 0.0 && location.longitude == 0.0)

    private fun isAcceptableAccuracy(location: Location?, maxAccuracyMeters: Int): Boolean =
        isValidFix(location) && location!!.accuracy <= maxAccuracyMeters.toFloat()

    private fun pickMoreAccurate(current: Location?, candidate: Location?): Location? {
        if (!isValidFix(candidate)) return current
        if (!isValidFix(current)) return candidate
        return if (candidate!!.accuracy < current!!.accuracy) candidate else current
    }

    @SuppressLint("MissingPermission")
    internal suspend fun captureFreshFixInternal(
        context: Context,
        maxGpsAgeSeconds: Int = 60,
        maxAccuracyMeters: Int = 50,
        primaryTimeoutMs: Long = PRIMARY_FIX_TIMEOUT_MS,
        fallbackTimeoutMs: Long = FALLBACK_FIX_TIMEOUT_MS,
        singleTimeoutMs: Long = SINGLE_PROVIDER_TIMEOUT_MS
    ): Result<CapturedGpsFix> {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.failure(IllegalStateException("Thiết bị không hỗ trợ dịch vụ định vị GPS."))

        val enabledProviders = enabledProvidersInHighAccuracyOrder(manager)
        if (enabledProviders.isEmpty()) {
            return Result.failure(
                IllegalStateException("Vui lòng bật Vị trí (GPS) trên điện thoại để chấm công.")
            )
        }

        val safePolicyAgeMs = maxGpsAgeSeconds.coerceAtLeast(1) * 1000L
        val maxCacheAgeMs = (safePolicyAgeMs - CACHE_UPLOAD_BUFFER_MS)
            .coerceIn(5_000L, MAX_CACHE_CAP_MS)
            .coerceAtMost(safePolicyAgeMs)

        var bestCandidate = pickMoreAccurate(
            null,
            requestPlayServicesHighAccuracyLocation(context, maxCacheAgeMs, primaryTimeoutMs)
        )

        if (!isAcceptableAccuracy(bestCandidate, maxAccuracyMeters)) {
            for (provider in enabledProviders) {
                val timeoutMs = when {
                    enabledProviders.size == 1 -> singleTimeoutMs
                    provider == LocationManager.NETWORK_PROVIDER -> fallbackTimeoutMs
                    else -> primaryTimeoutMs
                }
                val fix = requestProviderWithTimeout(context, manager, provider, timeoutMs)
                bestCandidate = pickMoreAccurate(bestCandidate, fix)
                if (isAcceptableAccuracy(bestCandidate, maxAccuracyMeters)) break
            }
        }

        if (!isAcceptableAccuracy(bestCandidate, maxAccuracyMeters)) {
            val cachedBest = enabledProviders
                .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
                .filter { loc ->
                    val ageMs = System.currentTimeMillis() - loc.time
                    isValidFix(loc) && ageMs in 0..maxCacheAgeMs
                }
                .minByOrNull { it.accuracy }
            bestCandidate = pickMoreAccurate(bestCandidate, cachedBest)
        }

        val resolved = bestCandidate ?: return Result.failure(
            IllegalStateException("Không lấy được tọa độ GPS mới. Vui lòng ra nơi thoáng và thử lại.")
        )
        val safeTimestampMs = resolved.time.takeIf { it > 0L } ?: System.currentTimeMillis()
        return Result.success(
            CapturedGpsFix(
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                accuracyMeters = resolved.accuracy.toDouble().coerceAtLeast(1.0),
                capturedAtIsoUtc = formatUtcIso(safeTimestampMs),
                capturedAtEpochMs = safeTimestampMs
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestPlayServicesHighAccuracyLocation(
        context: Context,
        maxCacheAgeMs: Long,
        timeoutMs: Long
    ): Location? {
        if (Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) return null
        return withTimeoutOrNull(timeoutMs) {
            runCatching {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val request = CurrentLocationRequest.Builder()
                    .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
                    .setGranularity(Granularity.GRANULARITY_FINE)
                    .setMaxUpdateAgeMillis(maxCacheAgeMs)
                    .setDurationMillis(timeoutMs)
                    .build()
                suspendCancellableCoroutine<Location?> { cont ->
                    val tokenSource = CancellationTokenSource()
                    cont.invokeOnCancellation { tokenSource.cancel() }
                    client.getCurrentLocation(request, tokenSource.token)
                        .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                        .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                        .addOnCanceledListener { if (cont.isActive) cont.resume(null) }
                }
            }.getOrNull()
        }
    }

    private suspend fun requestProviderWithTimeout(
        context: Context,
        manager: LocationManager,
        provider: String,
        timeoutMs: Long
    ): Location? = withTimeoutOrNull(timeoutMs) {
        requestCurrentLocationFromProvider(context, manager, provider, timeoutMs)
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocationFromProvider(
        context: Context,
        manager: LocationManager,
        provider: String,
        timeoutMs: Long
    ): Location? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    val request = LocationRequest.Builder(0L)
                        .setQuality(LocationRequest.QUALITY_HIGH_ACCURACY)
                        .setDurationMillis(timeoutMs)
                        .build()
                    manager.getCurrentLocation(
                        provider,
                        request,
                        signal,
                        context.mainExecutor
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    manager.getCurrentLocation(
                        provider,
                        signal,
                        context.mainExecutor
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                }.onFailure {
                    if (cont.isActive) cont.resume(null)
                }
            }
        }
        @Suppress("DEPRECATION")
        return suspendCancellableCoroutine { cont ->
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    runCatching { manager.removeUpdates(this) }
                    if (cont.isActive) cont.resume(location)
                }

                @Deprecated("Deprecated in API 29")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                override fun onProviderEnabled(provider: String) {}
                override fun onProviderDisabled(provider: String) {}
            }
            cont.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
            runCatching {
                manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
            }.onFailure {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    fun formatUtcIso(epochMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("UTC")
        return sdf.format(Date(epochMs))
    }
}

object DefaultAttendancePhotoPreparer : AttendancePhotoPreparer {

    private const val MAX_DIM_PX = 1600
    private const val FALLBACK_DIM_PX = 1280
    private const val MAX_RAW_FILE_BYTES = 60L * 1024L * 1024L
    private const val TARGET_PHOTO_BYTES = 1_200 * 1024
    private const val HARD_MAX_PHOTO_BYTES = 10 * 1024 * 1024
    private const val STALE_TEMP_FILE_AGE_MS = 3_600_000L
    private val JPEG_QUALITIES = intArrayOf(85, 75, 65, 55)
    private val FALLBACK_QUALITIES = intArrayOf(75, 65, 55)

    override fun createTempCaptureFile(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "attendance_photos").apply { mkdirs() }
        val now = System.currentTimeMillis()
        dir.listFiles()?.forEach { stale ->
            if (stale.isFile && now - stale.lastModified() > STALE_TEMP_FILE_AGE_MS) {
                runCatching { stale.delete() }
            }
        }
        val file = File(dir, "punch_$now.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    override suspend fun readAndCompressJpeg(file: File): Result<ByteArray> = withContext(Dispatchers.IO) {
        compressJpegInternal(file, TARGET_PHOTO_BYTES)
    }

    internal fun compressJpegInternal(
        file: File,
        targetMaxBytes: Int = TARGET_PHOTO_BYTES
    ): Result<ByteArray> = runCatching {
        try {
            require(file.exists() && file.length() > 0L) {
                "Không tìm thấy ảnh đã chụp. Vui lòng chụp lại."
            }
            require(file.length() <= MAX_RAW_FILE_BYTES) {
                "Ảnh chụp quá lớn (vượt quá 60 MB). Vui lòng chụp lại."
            }
            val exifOrientation = runCatching {
                ExifInterface(file.absolutePath).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
            require(bounds.outWidth > 0 && bounds.outHeight > 0) {
                "Ảnh chụp không hợp lệ. Vui lòng chụp lại."
            }

            var inSample = 1
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            if (maxSide > MAX_DIM_PX) {
                while (maxSide / (inSample * 2) >= MAX_DIM_PX) {
                    inSample *= 2
                }
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
            val decoded = BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
                ?: throw IllegalStateException("Ảnh chụp không hợp lệ.")
            val oriented = applyExifOrientation(decoded, exifOrientation)
            if (oriented !== decoded) decoded.recycle()

            val scaled = scaleToMaxDim(oriented, MAX_DIM_PX)
            if (scaled !== oriented) oriented.recycle()

            var fallbackScaled: Bitmap? = null
            try {
                var best = compressStepping(scaled, JPEG_QUALITIES, targetMaxBytes)
                if (best.size > targetMaxBytes && max(scaled.width, scaled.height) > FALLBACK_DIM_PX) {
                    fallbackScaled = scaleToMaxDim(scaled, FALLBACK_DIM_PX)
                    best = compressStepping(fallbackScaled, FALLBACK_QUALITIES, targetMaxBytes)
                }
                require(best.size <= HARD_MAX_PHOTO_BYTES && isStrictBackendSafeJpeg(best)) {
                    "Định dạng ảnh JPEG không hợp lệ hoặc vượt quá giới hạn dung lượng."
                }
                best
            } finally {
                fallbackScaled?.let { if (it !== scaled) it.recycle() }
                scaled.recycle()
            }
        } finally {
            runCatching { file.delete() }
        }
    }

    private fun scaleToMaxDim(bitmap: Bitmap, maxDim: Int): Bitmap {
        val curMax = max(bitmap.width, bitmap.height)
        if (curMax <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / curMax.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun compressStepping(bitmap: Bitmap, qualities: IntArray, targetMaxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        var lastBytes = ByteArray(0)
        for (quality in qualities) {
            out.reset()
            bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
            val candidate = out.toByteArray()
            lastBytes = candidate
            if (candidate.size <= targetMaxBytes && isStrictBackendSafeJpeg(candidate)) {
                return candidate
            }
        }
        return lastBytes
    }

    internal fun isStrictBackendSafeJpeg(bytes: ByteArray): Boolean {
        if (bytes.size < 4) return false
        return (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xD8 &&
            (bytes[2].toInt() and 0xFF) == 0xFF &&
            (bytes[bytes.size - 2].toInt() and 0xFF) == 0xFF &&
            (bytes[bytes.size - 1].toInt() and 0xFF) == 0xD9
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }
}

object ComplaintPhotoPreparer {
    private const val MAX_COPY_BYTES = 40L * 1024L * 1024L
    private const val TARGET_COMPLAINT_PHOTO_BYTES = 1_200 * 1024
    private const val STALE_TEMP_FILE_AGE_MS = 3_600_000L

    fun createTempCameraFile(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "complaint_photos").apply { mkdirs() }
        pruneStaleTempFiles(dir)
        val file = File(dir, "complaint_cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    suspend fun prepareFromCameraFile(file: File): Result<ByteArray> = withContext(Dispatchers.IO) {
        DefaultAttendancePhotoPreparer.compressJpegInternal(file, TARGET_COMPLAINT_PHOTO_BYTES)
    }

    suspend fun prepareFromContentUri(context: Context, uri: Uri): Result<ByteArray> =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.cacheDir, "complaint_photos").apply { mkdirs() }
                pruneStaleTempFiles(dir)
                val tempFile = File(dir, "complaint_pick_${System.nanoTime()}.img")
                try {
                    val copied = copyUriBounded(context, uri, tempFile)
                    require(copied > 0L) { "Không đọc được dữ liệu ảnh đã chọn." }
                    DefaultAttendancePhotoPreparer.compressJpegInternal(
                        tempFile,
                        TARGET_COMPLAINT_PHOTO_BYTES
                    ).getOrThrow()
                } finally {
                    runCatching { tempFile.delete() }
                }
            }
        }

    private fun copyUriBounded(context: Context, uri: Uri, dest: File): Long {
        val input = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Không thể mở ảnh đã chọn.")
        var total = 0L
        input.use { stream ->
            dest.outputStream().use { out ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val read = stream.read(buf)
                    if (read <= 0) break
                    total += read
                    if (total > MAX_COPY_BYTES) {
                        throw IllegalArgumentException("Ảnh quá lớn (vượt quá 40 MB). Vui lòng chọn ảnh nhỏ hơn.")
                    }
                    out.write(buf, 0, read)
                }
            }
        }
        return total
    }

    private fun pruneStaleTempFiles(dir: File) {
        val now = System.currentTimeMillis()
        dir.listFiles()?.forEach { stale ->
            if (stale.isFile && now - stale.lastModified() > STALE_TEMP_FILE_AGE_MS) {
                runCatching { stale.delete() }
            }
        }
    }
}

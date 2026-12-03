package vn.com.vieclammienbac.app.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.FileProvider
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
    val capturedAtIsoUtc: String
)

interface AttendanceLocationProvider {
    suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix>
}

interface AttendancePhotoPreparer {
    fun createTempCaptureFile(context: Context): Pair<File, Uri>
    suspend fun readAndCompressJpeg(file: File): Result<ByteArray>
}

object DefaultAttendanceLocationProvider : AttendanceLocationProvider {

    private const val FRESH_FIX_TIMEOUT_MS = 12_000L
    private const val MAX_ACCEPTABLE_CACHE_AGE_MS = 45_000L

    @SuppressLint("MissingPermission")
    override suspend fun captureFreshFix(context: Context): Result<CapturedGpsFix> {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return Result.failure(IllegalStateException("Thiết bị không hỗ trợ dịch vụ định vị GPS."))

        val enabledProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                manager.isProviderEnabled(LocationManager.FUSED_PROVIDER)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }
        if (enabledProviders.isEmpty()) {
            return Result.failure(
                IllegalStateException("Vui lòng bật Vị trí (GPS) trên điện thoại để chấm công.")
            )
        }

        val fresh = withTimeoutOrNull(FRESH_FIX_TIMEOUT_MS) {
            requestCurrentLocationFromBestProvider(context, manager, enabledProviders)
        }

        val resolved = fresh ?: enabledProviders
            .mapNotNull { provider -> runCatching { manager.getLastKnownLocation(provider) }.getOrNull() }
            .filter { loc ->
                val ageMs = System.currentTimeMillis() - loc.time
                ageMs in 0..MAX_ACCEPTABLE_CACHE_AGE_MS
            }
            .minByOrNull { it.accuracy }

        if (resolved == null) {
            return Result.failure(
                IllegalStateException("Không lấy được tọa độ GPS mới. Vui lòng ra nơi thoáng và thử lại.")
            )
        }
        if (resolved.latitude == 0.0 && resolved.longitude == 0.0) {
            return Result.failure(IllegalStateException("Tọa độ GPS không hợp lệ."))
        }
        val safeTimestampMs = resolved.time.takeIf { it > 0L } ?: System.currentTimeMillis()
        return Result.success(
            CapturedGpsFix(
                latitude = resolved.latitude,
                longitude = resolved.longitude,
                accuracyMeters = resolved.accuracy.toDouble().coerceAtLeast(1.0),
                capturedAtIsoUtc = formatUtcIso(safeTimestampMs)
            )
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocationFromBestProvider(
        context: Context,
        manager: LocationManager,
        providers: List<String>
    ): Location? {
        val primary = providers.first()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            return suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                cont.invokeOnCancellation { signal.cancel() }
                runCatching {
                    manager.getCurrentLocation(
                        primary,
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
                manager.requestSingleUpdate(primary, listener, Looper.getMainLooper())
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
    private const val JPEG_QUALITY = 82

    override fun createTempCaptureFile(context: Context): Pair<File, Uri> {
        val dir = File(context.cacheDir, "attendance_photos").apply { mkdirs() }
        val file = File(dir, "punch_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    override suspend fun readAndCompressJpeg(file: File): Result<ByteArray> = withContext(Dispatchers.IO) {
        runCatching {
            require(file.exists() && file.length() > 0L) {
                "Không tìm thấy ảnh đã chụp. Vui lòng chụp lại."
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, bounds)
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
            val scaled = try {
                val curMax = max(decoded.width, decoded.height)
                if (curMax > MAX_DIM_PX) {
                    val ratio = MAX_DIM_PX.toFloat() / curMax.toFloat()
                    Bitmap.createScaledBitmap(
                        decoded,
                        (decoded.width * ratio).toInt().coerceAtLeast(1),
                        (decoded.height * ratio).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    decoded
                }
            } finally {
                runCatching { file.delete() }
            }
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
            if (scaled !== decoded) scaled.recycle()
            decoded.recycle()
            val bytes = out.toByteArray()
            require(bytes.size >= 4 && (bytes[0].toInt() and 0xFF) == 0xFF && (bytes[1].toInt() and 0xFF) == 0xD8) {
                "Định dạng ảnh JPEG không hợp lệ."
            }
            bytes
        }
    }
}

package vn.com.vieclammienbac.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.tabularNums
import kotlin.math.roundToInt

data class VlmbImageLightboxTransform(
    val scale: Float = MIN_ZOOM,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotationDegrees: Int = 0
) {
    val zoomPercent: Int
        get() = (scale * 100f).roundToInt()

    val isTransformed: Boolean
        get() = scale > MIN_ZOOM + 0.01f || rotationDegrees != 0 || offsetX != 0f || offsetY != 0f

    fun zoomBy(factor: Float): VlmbImageLightboxTransform {
        if (factor.isNaN() || factor.isInfinite() || factor <= 0f) return this
        val nextScale = clampZoom(scale * factor)
        return if (nextScale <= MIN_ZOOM) {
            copy(scale = MIN_ZOOM, offsetX = 0f, offsetY = 0f)
        } else {
            copy(scale = nextScale)
        }
    }

    fun zoomTo(targetScale: Float): VlmbImageLightboxTransform {
        val nextScale = clampZoom(targetScale)
        return if (nextScale <= MIN_ZOOM) {
            copy(scale = MIN_ZOOM, offsetX = 0f, offsetY = 0f)
        } else {
            copy(scale = nextScale)
        }
    }

    fun zoomIn(): VlmbImageLightboxTransform = zoomTo(scale + ZOOM_STEP)

    fun zoomOut(): VlmbImageLightboxTransform = zoomTo(scale - ZOOM_STEP)

    fun toggleDoubleTapZoom(): VlmbImageLightboxTransform =
        if (scale > MIN_ZOOM + 0.05f) {
            copy(scale = MIN_ZOOM, offsetX = 0f, offsetY = 0f)
        } else {
            copy(scale = DOUBLE_TAP_ZOOM)
        }

    fun panBy(dx: Float, dy: Float, viewportSize: IntSize = IntSize.Zero): VlmbImageLightboxTransform {
        if (scale <= MIN_ZOOM) {
            return copy(offsetX = 0f, offsetY = 0f)
        }
        val rawX = offsetX + dx
        val rawY = offsetY + dy
        if (viewportSize.width <= 0 || viewportSize.height <= 0) {
            return copy(offsetX = rawX, offsetY = rawY)
        }
        val maxX = ((viewportSize.width * (scale - 1f)) / 2f).coerceAtLeast(0f)
        val maxY = ((viewportSize.height * (scale - 1f)) / 2f).coerceAtLeast(0f)
        return copy(
            offsetX = rawX.coerceIn(-maxX, maxX),
            offsetY = rawY.coerceIn(-maxY, maxY)
        )
    }

    fun rotate90(): VlmbImageLightboxTransform =
        copy(rotationDegrees = rotate90Degrees(rotationDegrees))

    fun reset(): VlmbImageLightboxTransform = VlmbImageLightboxTransform()

    companion object {
        const val MIN_ZOOM = 1f
        const val MAX_ZOOM = 4f
        const val DOUBLE_TAP_ZOOM = 2f
        const val ZOOM_STEP = 0.5f

        fun clampZoom(scale: Float): Float {
            if (scale.isNaN() || scale.isInfinite()) return MIN_ZOOM
            return scale.coerceIn(MIN_ZOOM, MAX_ZOOM)
        }

        fun rotate90Degrees(currentDegrees: Int): Int {
            val normalized = ((currentDegrees % 360) + 360) % 360
            return (normalized + 90) % 360
        }
    }
}

internal fun decodeLightboxSampledBitmap(bytes: ByteArray, maxDimPx: Int): ImageBitmap? {
    if (bytes.isEmpty() || maxDimPx <= 0) return null
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
        var inSample = 1
        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxSide / (inSample * 2) >= maxDimPx) {
            inSample *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
    }.getOrNull()
}

private sealed interface LightboxDecodedState {
    data object Idle : LightboxDecodedState
    data object Decoding : LightboxDecodedState
    data class Ready(val bitmap: ImageBitmap) : LightboxDecodedState
    data object Failed : LightboxDecodedState
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VlmbZoomableImageLightboxDialog(
    title: String,
    imageBytes: ByteArray?,
    onDismiss: () -> Unit,
    subtitle: String? = null,
    loading: Boolean = false,
    errorMessage: String? = null,
    isWarningMessage: Boolean = false,
    onRetry: (() -> Unit)? = null,
    dialogTestTag: String = "vlmb_image_lightbox_dialog",
    messageTestTag: String = "vlmb_image_lightbox_message",
    maxDecodeDimPx: Int = 1800
) {
    var transform by remember(imageBytes) { mutableStateOf(VlmbImageLightboxTransform()) }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }

    val decodedState by produceState<LightboxDecodedState>(
        initialValue = if (imageBytes == null) LightboxDecodedState.Idle else LightboxDecodedState.Decoding,
        key1 = imageBytes,
        key2 = maxDecodeDimPx
    ) {
        val raw = imageBytes
        if (raw == null) {
            value = LightboxDecodedState.Idle
            return@produceState
        }
        value = LightboxDecodedState.Decoding
        val decoded = withContext(Dispatchers.Default) {
            decodeLightboxSampledBitmap(raw, maxDecodeDimPx)
        }
        value = if (decoded != null) LightboxDecodedState.Ready(decoded) else LightboxDecodedState.Failed
    }

    val backdropColor = Color(0xF20B1220)
    val panelColor = Color(0xE61E293B)
    val panelBorder = Color.White.copy(alpha = 0.16f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backdropColor)
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .testTag(dialogTestTag)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (decodedState is LightboxDecodedState.Ready && !loading && errorMessage.isNullOrBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = panelColor,
                            border = BorderStroke(1.dp, panelBorder)
                        ) {
                            Text(
                                text = "${transform.zoomPercent}%",
                                style = MaterialTheme.typography.labelSmall.tabularNums(),
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                                    .testTag("vlmb_lightbox_zoom_label")
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = panelColor,
                        border = BorderStroke(1.dp, panelBorder)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("vlmb_lightbox_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Image viewport
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clipToBounds()
                        .onSizeChanged { viewportSize = it }
                        .pointerInput(decodedState is LightboxDecodedState.Ready) {
                            if (decodedState !is LightboxDecodedState.Ready) return@pointerInput
                            detectTapGestures(
                                onDoubleTap = {
                                    transform = transform.toggleDoubleTapZoom()
                                }
                            )
                        }
                        .pointerInput(decodedState is LightboxDecodedState.Ready, viewportSize) {
                            if (decodedState !is LightboxDecodedState.Ready) return@pointerInput
                            detectTransformGestures { _, pan, zoom, _ ->
                                val zoomed = transform.zoomBy(zoom)
                                transform = zoomed.panBy(pan.x, pan.y, viewportSize)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        loading || decodedState is LightboxDecodedState.Decoding -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = Color.White)
                                Text(
                                    text = "Đang tải ảnh…",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                            }
                        }

                        !errorMessage.isNullOrBlank() -> {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = if (isWarningMessage) SemanticColors.WarningBg else SemanticColors.ErrorBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isWarningMessage) SemanticColors.WarningBorder else SemanticColors.ErrorBorder
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .testTag(messageTestTag)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = errorMessage,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isWarningMessage) SemanticColors.WarningText else SemanticColors.ErrorText,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (onRetry != null && !isWarningMessage) {
                                            OutlinedButton(
                                                onClick = onRetry,
                                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS)
                                            ) {
                                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Text("  Thử lại", fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = onDismiss,
                                            shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS)
                                        ) {
                                            Text("Đóng", fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                }
                            }
                        }

                        decodedState is LightboxDecodedState.Ready -> {
                            val bmp = (decodedState as LightboxDecodedState.Ready).bitmap
                            Image(
                                bitmap = bmp,
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                                    .graphicsLayer {
                                        scaleX = transform.scale
                                        scaleY = transform.scale
                                        translationX = transform.offsetX
                                        translationY = transform.offsetY
                                        rotationZ = transform.rotationDegrees.toFloat()
                                    }
                                    .testTag("vlmb_lightbox_image")
                            )
                        }

                        decodedState is LightboxDecodedState.Failed -> {
                            Surface(
                                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                                color = SemanticColors.ErrorBg,
                                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 24.dp)
                                    .testTag(messageTestTag)
                            ) {
                                Text(
                                    text = "Không hiển thị được ảnh.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SemanticColors.ErrorText,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                }

                // Bottom controls
                if (decodedState is LightboxDecodedState.Ready && !loading && errorMessage.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(24.dp),
                            color = panelColor,
                            border = BorderStroke(1.dp, panelBorder),
                            modifier = Modifier.testTag("vlmb_lightbox_bottom_controls")
                        ) {
                            FlowRow(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically)
                            ) {
                                IconButton(
                                    onClick = { transform = transform.zoomOut() },
                                    enabled = transform.scale > VlmbImageLightboxTransform.MIN_ZOOM + 0.01f,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .align(Alignment.CenterVertically)
                                        .testTag("vlmb_lightbox_zoom_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Remove,
                                        contentDescription = "Thu nhỏ",
                                        tint = if (transform.scale > VlmbImageLightboxTransform.MIN_ZOOM + 0.01f) Color.White else Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { transform = transform.zoomIn() },
                                    enabled = transform.scale < VlmbImageLightboxTransform.MAX_ZOOM - 0.01f,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .align(Alignment.CenterVertically)
                                        .testTag("vlmb_lightbox_zoom_in_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Phóng to",
                                        tint = if (transform.scale < VlmbImageLightboxTransform.MAX_ZOOM - 0.01f) Color.White else Color.White.copy(alpha = 0.35f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                OutlinedButton(
                                    onClick = { transform = transform.rotate90() },
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .defaultMinSize(minWidth = 1.dp, minHeight = 36.dp)
                                        .height(36.dp)
                                        .testTag("vlmb_lightbox_rotate_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.RotateRight,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Xoay 90°",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                OutlinedButton(
                                    onClick = { transform = transform.reset() },
                                    enabled = transform.isTransformed,
                                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                                    border = BorderStroke(
                                        1.dp,
                                        if (transform.isTransformed) Color.White.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.12f)
                                    ),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .align(Alignment.CenterVertically)
                                        .defaultMinSize(minWidth = 1.dp, minHeight = 36.dp)
                                        .height(36.dp)
                                        .testTag("vlmb_lightbox_reset_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = null,
                                        tint = if (transform.isTransformed) Color.White else Color.White.copy(alpha = 0.4f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "Đặt lại",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (transform.isTransformed) Color.White else Color.White.copy(alpha = 0.4f),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

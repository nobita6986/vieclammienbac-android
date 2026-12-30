package vn.com.vieclammienbac.app.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import vn.com.vieclammienbac.app.R
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.VlmbThemes

object VlmbDesignTokens {
    val RadiusXS: Dp = 8.dp
    val RadiusMD: Dp = 12.dp
    val RadiusCard: Dp = 16.dp
    val RadiusHero: Dp = 22.dp
    val CardPadding: Dp = 14.dp
}

object VlmbHaptics {
    fun tick(hapticFeedback: HapticFeedback?) {
        if (hapticFeedback == null) return
        runCatching {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }
}

@Composable
fun Modifier.vlmbCardSurface(
    cornerRadius: Dp = VlmbDesignTokens.RadiusCard,
    containerColor: Color? = null,
    borderColor: Color? = null,
    shadowElevation: Dp = 0.5.dp
): Modifier {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val resolvedBg = containerColor ?: if (isDark) colorScheme.surface else SemanticColors.SurfaceLight
    val resolvedBorder = borderColor ?: if (isDark) colorScheme.outline else SemanticColors.SurfaceBorder
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .then(
            if (shadowElevation > 0.dp && !isDark) {
                Modifier.shadow(
                    elevation = shadowElevation,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.04f),
                    spotColor = Color.Black.copy(alpha = 0.06f)
                )
            } else {
                Modifier
            }
        )
        .background(color = resolvedBg, shape = shape)
        .border(width = 1.dp, color = resolvedBorder, shape = shape)
        .clip(shape)
}

@Composable
fun Modifier.vlmbMutedTile(
    cornerRadius: Dp = VlmbDesignTokens.RadiusMD,
    containerColor: Color? = null,
    borderColor: Color? = null
): Modifier {
    val colorScheme = MaterialTheme.colorScheme
    val isDark = colorScheme.surface.luminance() < 0.5f
    val resolvedBg = containerColor ?: if (isDark) colorScheme.surfaceVariant else SemanticColors.SurfaceSubtle
    val resolvedBorder = borderColor ?: if (isDark) colorScheme.outline else SemanticColors.SurfaceBorder
    val shape = RoundedCornerShape(cornerRadius)
    return this
        .background(color = resolvedBg, shape = shape)
        .border(width = 1.dp, color = resolvedBorder, shape = shape)
        .clip(shape)
}

fun Modifier.vlmbPressableScale(
    interactionSource: InteractionSource? = null,
    targetScale: Float = 0.98f,
    enabled: Boolean = true
): Modifier = composed {
    val resolvedInteractionSource = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by resolvedInteractionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) targetScale else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 600f),
        label = "vlmb_press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun VlmbStatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = containerColor,
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Fixed top-bar brand lockup for "Việc làm HRPartner" across every tab & sub-screen.
 */
@Composable
fun VlmbTopBarBrandIdentity(
    modifier: Modifier = Modifier,
    title: String = "Việc làm HRPartner",
    brandBadgeLabel: String? = null,
    subtitle: String = "hrpartner.vn",
    onLogoClick: (() -> Unit)? = null,
    logoTestTag: String = "topbar_brand_logo",
    titleTestTag: String = "topbar_brand_title",
    badgeTestTag: String = "topbar_brand_badge",
    subtitleTestTag: String = "topbar_brand_subtitle"
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
    ) {
        val logoModifier = Modifier
            .size(40.dp)
            .let { base -> if (onLogoClick != null) base.clickable(onClick = onLogoClick) else base }
            .testTag(logoTestTag)
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = SemanticColors.SurfaceLight,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = logoModifier
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_vlmb_icon),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag(titleTestTag)
                )
                if (!brandBadgeLabel.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag(badgeTestTag)
                    ) {
                        Text(
                            text = brandBadgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag(subtitleTestTag)
            )
        }
    }
}

/**
 * Color dot selector matching mini-bi-android's skin switcher.
 */
@Composable
fun VlmbThemeColorDotsRow(
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit,
    modifier: Modifier = Modifier,
    dotSize: Dp = 30.dp,
    testTagPrefix: String = "theme_dot_"
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        VlmbThemes.forEach { palette ->
            val selected = palette.id == selectedThemeId
            Box(
                modifier = Modifier
                    .size(if (selected) dotSize + 4.dp else dotSize)
                    .clip(CircleShape)
                    .background(palette.lightPrimary)
                    .then(
                        if (selected) {
                            Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                        } else {
                            Modifier.border(1.dp, SemanticColors.SurfaceBorder, CircleShape)
                        }
                    )
                    .clickable {
                        VlmbHaptics.tick(haptic)
                        onSelectTheme(palette.id)
                    }
                    .testTag("${testTagPrefix}${palette.id}"),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = palette.name,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

/**
 * Edge-to-edge safe dialog container:
 * 1. Fixed header (title + optional subtitle + close X button)
 * 2. Scrollable middle body (`weight(1f, fill = false)` + bottom padding)
 * 3. Fixed footer action bar strictly within `safeDrawingPadding()` and `imePadding()`
 *    and bounded by 80% of the viewport height so bottom buttons never clip.
 */
@Composable
fun VlmbSafeDialogShell(
    title: String,
    onDismiss: () -> Unit,
    dialogTestTag: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    dismissible: Boolean = true,
    @Suppress("UNUSED_PARAMETER") constrainHeight: Boolean = true,
    closeButtonTestTag: String = "${dialogTestTag}_close",
    footerSubtext: (@Composable () -> Unit)? = null,
    footer: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val maxDialogHeight = (LocalConfiguration.current.screenHeightDp * 0.80f).dp.coerceAtLeast(360.dp)
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = true,
            dismissOnBackPress = dismissible,
            dismissOnClickOutside = dismissible
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .safeDrawingPadding()
                .imePadding()
                .padding(horizontal = 12.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusCard),
                color = SemanticColors.SurfaceLight,
                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                shadowElevation = 6.dp,
                modifier = modifier
                    .fillMaxWidth()
                    .heightIn(max = maxDialogHeight)
                    .testTag(dialogTestTag)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = SemanticColors.TextPrimary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SemanticColors.TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            enabled = dismissible,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag(closeButtonTestTag)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Đóng",
                                tint = SemanticColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = SemanticColors.SurfaceBorder)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = content
                    )

                    HorizontalDivider(color = SemanticColors.SurfaceBorder)

                    Surface(color = SemanticColors.SurfaceLight) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                content = footer
                            )
                            footerSubtext?.invoke()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VlmbSkeletonCard(
    modifier: Modifier = Modifier,
    lineCount: Int = 3
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val baseColor = if (isDark) Color(0xFF283347) else Color(0xFFE6ECF4)
    val isRobolectric = remember { Build.FINGERPRINT.equals("robolectric", ignoreCase = true) }
    val brush = if (isRobolectric) {
        Brush.linearGradient(
            colors = listOf(
                baseColor.copy(alpha = 0.55f),
                baseColor.copy(alpha = 0.72f)
            )
        )
    } else {
        val transition = rememberInfiniteTransition(label = "vlmb_skeleton_shimmer")
        val translateAnim by transition.animateFloat(
            initialValue = 0f,
            targetValue = 900f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1150, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "vlmb_skeleton_translate"
        )
        Brush.linearGradient(
            colors = listOf(
                baseColor.copy(alpha = 0.42f),
                baseColor.copy(alpha = 0.82f),
                baseColor.copy(alpha = 0.42f)
            ),
            start = Offset(translateAnim - 300f, 0f),
            end = Offset(translateAnim, 180f)
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(14.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
            Box(
                modifier = Modifier
                    .width(64.dp)
                    .height(20.dp)
                    .clip(CircleShape)
                    .background(brush)
            )
        }
        val bodyLines = (lineCount - 1).coerceAtLeast(1)
        for (idx in 0 until bodyLines) {
            val widthFraction = if (idx == bodyLines - 1) 0.72f else 0.94f
            Box(
                modifier = Modifier
                    .fillMaxWidth(widthFraction)
                    .height(12.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(brush)
            )
        }
    }
}

data class VlmbFilterChipItem(
    val key: String,
    val label: String,
    val testTag: String? = null
)

@Composable
fun VlmbCompactFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(percent = 50)
    val chipModifier = modifier
        .height(32.dp)
        .let { m -> if (!testTag.isNullOrBlank()) m.testTag(testTag) else m }

    Surface(
        selected = selected,
        onClick = {
            VlmbHaptics.tick(haptic)
            onClick()
        },
        shape = pillShape,
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            SemanticColors.SurfaceLight
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                SemanticColors.SurfaceBorder
            }
        ),
        modifier = chipModifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    SemanticColors.TextSecondary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

data class VlmbShellNavItem<T>(
    val id: T,
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
fun <T> VlmbShellBottomBar(
    items: List<VlmbShellNavItem<T>>,
    selectedId: T,
    onSelect: (T) -> Unit,
    hapticFeedback: HapticFeedback? = null,
    itemTestTagPrefix: String = "bottom_nav_"
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        HorizontalDivider(thickness = 1.dp, color = SemanticColors.SurfaceBorder)
        val currentDensity = LocalDensity.current
        val bottomBarDensity = Density(
            density = currentDensity.density,
            fontScale = currentDensity.fontScale.coerceAtMost(1.05f)
        )
        CompositionLocalProvider(LocalDensity provides bottomBarDensity) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(NavigationBarDefaults.windowInsets)
                        .height(66.dp)
                        .selectableGroup()
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEach { item ->
                        val selected = selectedId == item.id
                        val activePillContainer = MaterialTheme.colorScheme.primaryContainer
                        val pillColor by animateColorAsState(
                            targetValue = if (selected) {
                                activePillContainer
                            } else {
                                activePillContainer.copy(alpha = 0f)
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "bottom_nav_pill_${item.route}"
                        )
                        val itemTint by animateColorAsState(
                            targetValue = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "bottom_nav_tint_${item.route}"
                        )
                        val interactionSource = remember(item.route) { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .selectable(
                                    selected = selected,
                                    interactionSource = interactionSource,
                                    indication = null,
                                    onClick = {
                                        VlmbHaptics.tick(hapticFeedback)
                                        onSelect(item.id)
                                    },
                                    role = Role.Tab
                                )
                                .padding(horizontal = 1.dp, vertical = 6.dp)
                                .testTag("${itemTestTagPrefix}${item.route}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(46.dp)
                                    .height(28.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(pillColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label,
                                    tint = itemTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 14.sp,
                                    letterSpacing = (-0.2).sp
                                ),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = itemTint,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

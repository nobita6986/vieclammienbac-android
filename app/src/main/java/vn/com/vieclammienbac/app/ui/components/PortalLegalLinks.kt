package vn.com.vieclammienbac.app.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import vn.com.vieclammienbac.app.data.HrpCompanyProfileData
import vn.com.vieclammienbac.app.ui.screens.PublicSectionHeading
import vn.com.vieclammienbac.app.ui.theme.SemanticColors

object PortalLegalUrls {
    const val PRIVACY_POLICY_PATH = "/chinh-sach-bao-mat"
    const val DATA_DELETION_PATH = "/xoa-du-lieu"

    fun normalizeBaseOrigin(portalBaseUrl: String?): String =
        portalBaseUrl?.trim()?.trimEnd('/')?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
            ?: HrpCompanyProfileData.profile.website

    fun privacyPolicyUrl(portalBaseUrl: String?): String =
        "${normalizeBaseOrigin(portalBaseUrl)}$PRIVACY_POLICY_PATH"

    fun dataDeletionUrl(portalBaseUrl: String?): String =
        "${normalizeBaseOrigin(portalBaseUrl)}$DATA_DELETION_PATH"
}

fun openPortalWebUrl(context: Context, url: String) {
    val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return
    val launchedCustomTab = runCatching {
        val customTabs = CustomTabsIntent.Builder()
            .setShowTitle(true)
            .build()
        if (context !is Activity) {
            customTabs.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        customTabs.launchUrl(context, parsed)
        true
    }.getOrDefault(false)
    if (!launchedCustomTab) {
        runCatching {
            val fallback = Intent(Intent.ACTION_VIEW, parsed)
            if (context !is Activity) {
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}

/**
 * Passive consent notice below the Quick Apply submit CTA (no checkbox — matches PR #156 parity).
 */
@Composable
fun QuickApplyPassiveConsentNotice(
    portalBaseUrl: String,
    modifier: Modifier = Modifier,
    onOpenPrivacyPolicy: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val privacyUrl = PortalLegalUrls.privacyPolicyUrl(portalBaseUrl)
    val linkColor = MaterialTheme.colorScheme.primary
    val annotated = buildAnnotatedString {
        append("Bằng việc bấm Gửi đơn, bạn đồng ý với ")
        withStyle(
            SpanStyle(
                color = linkColor,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline
            )
        ) {
            append("Chính sách bảo mật")
        }
        append(" của chúng tôi.")
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.labelSmall,
        color = SemanticColors.TextSecondary,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusXS))
            .clickable {
                if (onOpenPrivacyPolicy != null) {
                    onOpenPrivacyPolicy(privacyUrl)
                } else {
                    openPortalWebUrl(context, privacyUrl)
                }
            }
            .padding(vertical = 2.dp)
            .testTag("quick_apply_privacy_notice")
    )
}

/**
 * Passive consent notice below the Worker Self-Registration submit CTA (no checkbox).
 */
@Composable
fun WorkerRegisterPassiveConsentNotice(
    portalBaseUrl: String,
    modifier: Modifier = Modifier,
    onOpenPrivacyPolicy: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val privacyUrl = PortalLegalUrls.privacyPolicyUrl(portalBaseUrl)
    val linkColor = MaterialTheme.colorScheme.primary
    val annotated = buildAnnotatedString {
        append("Bằng việc bấm Đăng ký, bạn đồng ý với ")
        withStyle(
            SpanStyle(
                color = linkColor,
                fontWeight = FontWeight.SemiBold,
                textDecoration = TextDecoration.Underline
            )
        ) {
            append("Chính sách bảo mật")
        }
        append(".")
    }
    Text(
        text = annotated,
        style = MaterialTheme.typography.labelSmall,
        color = SemanticColors.TextSecondary,
        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusXS))
            .clickable {
                if (onOpenPrivacyPolicy != null) {
                    onOpenPrivacyPolicy(privacyUrl)
                } else {
                    openPortalWebUrl(context, privacyUrl)
                }
            }
            .padding(vertical = 4.dp)
            .testTag("worker_register_privacy_notice")
    )
}

/**
 * Legal & Privacy section required on Profile/Account and Login screens (Worker, Partner, Guest).
 */
@Composable
fun PortalLegalLinksCard(
    portalBaseUrl: String,
    sectionTestTag: String,
    modifier: Modifier = Modifier,
    onOpenUrl: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val privacyUrl = PortalLegalUrls.privacyPolicyUrl(portalBaseUrl)
    val deletionUrl = PortalLegalUrls.dataDeletionUrl(portalBaseUrl)
    val launcher: (String) -> Unit = { url ->
        if (onOpenUrl != null) onOpenUrl(url) else openPortalWebUrl(context, url)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .vlmbCardSurface()
            .padding(16.dp)
            .testTag(sectionTestTag),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PublicSectionHeading(title = "Pháp lý & Bảo mật dữ liệu")

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            color = SemanticColors.SurfaceSubtle,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
                .clickable { launcher(privacyUrl) }
                .testTag("${sectionTestTag}_privacy_policy")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Policy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Chính sách bảo mật",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Quyền riêng tư & bảo vệ dữ liệu cá nhân",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            color = SemanticColors.SurfaceSubtle,
            border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
                .clickable { launcher(deletionUrl) }
                .testTag("${sectionTestTag}_data_deletion")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = null,
                    tint = SemanticColors.ErrorText,
                    modifier = Modifier.size(20.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Yêu cầu xóa tài khoản & dữ liệu",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Gửi yêu cầu xóa hồ sơ hoặc dữ liệu ứng tuyển",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = SemanticColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

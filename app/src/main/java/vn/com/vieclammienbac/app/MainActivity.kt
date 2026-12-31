package vn.com.vieclammienbac.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.data.HostScopedCookieJar
import vn.com.vieclammienbac.app.data.PortalHttpClient
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.VlmbPushContract
import vn.com.vieclammienbac.app.data.VlmbPushNotificationManager
import vn.com.vieclammienbac.app.data.VlmbThemePreferences
import vn.com.vieclammienbac.app.ui.screens.VlmbAppShell
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.VlmbTheme
import java.io.File

class MainActivity : ComponentActivity() {
    private val pendingDeepLinkPath = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        VlmbPushNotificationManager.ensureNotificationChannels(applicationContext)
        pendingDeepLinkPath.value = extractDeepLinkPath(intent)
        setContent {
            val appContext = applicationContext
            val scope = rememberCoroutineScope()
            val selectedThemeId by remember(appContext) {
                VlmbThemePreferences.themeIdFlow(appContext)
            }.collectAsStateWithLifecycle(initialValue = DEFAULT_VLMB_THEME_ID)
            val deepLinkPath by pendingDeepLinkPath.collectAsStateWithLifecycle()

            val httpClient = remember(appContext) {
                PortalHttpClient(
                    baseUrl = BuildConfig.PUBLIC_JOBS_PORTAL_URL,
                    cookieJar = HostScopedCookieJar(
                        storageFile = File(appContext.filesDir, "vlmb_host_cookies.enc")
                    )
                )
            }
            val portalService = remember(httpClient) {
                PublicJobsPortalService(
                    baseUrl = httpClient.normalizedBaseUrl,
                    client = httpClient.okHttpClient
                )
            }

            VlmbTheme(themeId = selectedThemeId, darkTheme = false) {
                VlmbAppShell(
                    httpClient = httpClient,
                    portalService = portalService,
                    selectedThemeId = selectedThemeId,
                    onSelectTheme = { nextThemeId ->
                        scope.launch {
                            VlmbThemePreferences.saveThemeId(appContext, nextThemeId)
                        }
                    },
                    deepLinkPath = deepLinkPath,
                    onConsumeDeepLink = { pendingDeepLinkPath.value = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLinkPath.value = extractDeepLinkPath(intent)
    }

    private fun extractDeepLinkPath(intent: Intent?): String? =
        extractPortalDeepLinkFromIntent(intent)
}

internal fun extractPortalDeepLinkFromIntent(intent: Intent?): String? {
    if (intent == null) return null
    val extraPath = intent.getStringExtra(VlmbPushContract.EXTRA_DEEP_LINK_PATH)?.trim()
    val extraCampaign = intent.getStringExtra(VlmbPushContract.EXTRA_CAMPAIGN_ID)?.trim()
    if (!extraPath.isNullOrBlank()) {
        return VlmbPushContract.buildDeepLinkWithCampaign(extraPath, extraCampaign)
    }
    return extractPortalDeepLinkPath(intent.data)
}

internal fun extractPortalDeepLinkPath(data: Uri?): String? {
    if (data == null) return null
    val path = data.encodedPath?.takeIf { it.isNotBlank() }
    val query = data.encodedQuery?.takeIf { it.isNotBlank() }
    val basePath = if (data.scheme == "vlmb") {
        val hostPart = data.host?.takeIf { it.isNotBlank() }?.let { "/$it" }.orEmpty()
        (hostPart + (path ?: "")).takeIf { it.isNotBlank() }
    } else {
        path ?: if (query != null) "/" else null
    } ?: return null
    return if (query != null) "$basePath?$query" else basePath
}

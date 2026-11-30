package vn.com.vieclammienbac.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.data.VlmbThemePreferences
import vn.com.vieclammienbac.app.ui.screens.VlmbAppShell
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.VlmbTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appContext = applicationContext
            val scope = rememberCoroutineScope()
            val selectedThemeId by remember(appContext) {
                VlmbThemePreferences.themeIdFlow(appContext)
            }.collectAsStateWithLifecycle(initialValue = DEFAULT_VLMB_THEME_ID)
            val portalService = remember { PublicJobsPortalService() }

            VlmbTheme(themeId = selectedThemeId, darkTheme = false) {
                VlmbAppShell(
                    portalService = portalService,
                    selectedThemeId = selectedThemeId,
                    onSelectTheme = { nextThemeId ->
                        scope.launch {
                            VlmbThemePreferences.saveThemeId(appContext, nextThemeId)
                        }
                    }
                )
            }
        }
    }
}

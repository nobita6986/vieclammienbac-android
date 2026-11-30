package vn.com.vieclammienbac.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import vn.com.vieclammienbac.app.BuildConfig
import vn.com.vieclammienbac.app.R
import vn.com.vieclammienbac.app.data.PublicJobsPortalService
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbShellBottomBar
import vn.com.vieclammienbac.app.ui.components.VlmbShellNavItem
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.VlmbThemeColorDotsRow
import vn.com.vieclammienbac.app.ui.components.VlmbTopBarBrandIdentity
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.theme.DEFAULT_VLMB_THEME_ID
import vn.com.vieclammienbac.app.ui.theme.LocalVlmbPalette
import vn.com.vieclammienbac.app.ui.theme.SemanticColors
import vn.com.vieclammienbac.app.ui.theme.VlmbThemes
import vn.com.vieclammienbac.app.ui.theme.resolveVlmbPalette

enum class VlmbDestination(val route: String, val label: String) {
    JOBS("jobs", "Việc làm"),
    ATTENDANCE("attendance", "Chấm công"),
    FINANCE("finance", "Tài chính"),
    ABOUT("about", "Giới thiệu"),
    ACCOUNT("account", "Tài khoản")
}

private fun VlmbDestination.toNavItem(): VlmbShellNavItem<VlmbDestination> = when (this) {
    VlmbDestination.JOBS -> VlmbShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Filled.Work,
        unselectedIcon = Icons.Outlined.WorkOutline
    )
    VlmbDestination.ATTENDANCE -> VlmbShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Filled.EventAvailable,
        unselectedIcon = Icons.Outlined.EventAvailable
    )
    VlmbDestination.FINANCE -> VlmbShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Filled.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    )
    VlmbDestination.ABOUT -> VlmbShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Filled.Info,
        unselectedIcon = Icons.Outlined.Info
    )
    VlmbDestination.ACCOUNT -> VlmbShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Filled.Person,
        unselectedIcon = Icons.Outlined.PersonOutline
    )
}

@Composable
fun VlmbAppShell(
    portalService: PublicJobsPortalService,
    selectedThemeId: String = DEFAULT_VLMB_THEME_ID,
    onSelectTheme: (String) -> Unit = {},
    workerLoginEnabled: Boolean = BuildConfig.WORKER_LOGIN_ENABLED,
    initialDestination: VlmbDestination = VlmbDestination.JOBS,
    onSignInSubmit: ((String, String) -> Unit)? = null
) {
    val hapticFeedback = LocalHapticFeedback.current
    var activeDestination by rememberSaveable { mutableStateOf(initialDestination) }
    var themePickerOpen by remember { mutableStateOf(false) }
    val navItems = remember { VlmbDestination.entries.map { it.toNavItem() } }
    val activePalette = LocalVlmbPalette.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vlmb_fixed_topbar")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VlmbTopBarBrandIdentity(
                            modifier = Modifier.weight(1f),
                            brandBadgeLabel = "HRPartner",
                            onLogoClick = { activeDestination = VlmbDestination.JOBS }
                        )

                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    VlmbHaptics.tick(hapticFeedback)
                                    themePickerOpen = true
                                }
                                .testTag("topbar_theme_picker_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(activePalette.lightPrimary)
                                        .border(1.dp, Color.White, CircleShape)
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Palette,
                                    contentDescription = "Chọn chủ đề màu sắc",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        },
        bottomBar = {
            VlmbShellBottomBar(
                items = navItems,
                selectedId = activeDestination,
                onSelect = { activeDestination = it },
                hapticFeedback = hapticFeedback,
                itemTestTagPrefix = "vlmb_bottom_nav_"
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
        ) {
            when (activeDestination) {
                VlmbDestination.JOBS -> PublicJobsPortalContent(service = portalService)
                VlmbDestination.ATTENDANCE -> WorkerAttendanceComingSoonScreen(
                    onBrowseJobs = { activeDestination = VlmbDestination.JOBS }
                )
                VlmbDestination.FINANCE -> WorkerFinanceComingSoonScreen(
                    onBrowseJobs = { activeDestination = VlmbDestination.JOBS }
                )
                VlmbDestination.ABOUT -> PublicAboutScreen()
                VlmbDestination.ACCOUNT -> WorkerAccountScreen(
                    loginEnabled = workerLoginEnabled,
                    selectedThemeId = selectedThemeId,
                    onSelectTheme = onSelectTheme,
                    onBrowseJobs = { activeDestination = VlmbDestination.JOBS },
                    onSignInSubmit = onSignInSubmit
                )
            }
        }
    }

    if (themePickerOpen) {
        VlmbThemePickerDialog(
            selectedThemeId = selectedThemeId,
            onSelectTheme = { nextTheme ->
                onSelectTheme(nextTheme)
                themePickerOpen = false
            },
            onDismiss = { themePickerOpen = false }
        )
    }
}

@Composable
private fun VlmbThemePickerDialog(
    selectedThemeId: String,
    onSelectTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    VlmbSafeDialogShell(
        title = "Chủ đề màu sắc",
        subtitle = "Tùy chỉnh giao diện theo sở thích",
        onDismiss = onDismiss,
        dialogTestTag = "theme_picker_dialog",
        constrainHeight = false,
        footer = {
            Button(
                onClick = onDismiss,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("theme_picker_close_button")
            ) {
                Text("Xong", fontWeight = FontWeight.Bold)
            }
        }
    ) {
        VlmbThemeColorDotsRow(
            selectedThemeId = selectedThemeId,
            onSelectTheme = onSelectTheme,
            dotSize = 34.dp,
            testTagPrefix = "header_theme_dot_",
            modifier = Modifier.fillMaxWidth()
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            VlmbThemes.forEach { palette ->
                val selected = palette.id == selectedThemeId
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = if (selected) palette.lightPrimaryContainer else SemanticColors.SurfaceSubtle,
                    border = BorderStroke(
                        width = if (selected) 1.5.dp else 1.dp,
                        color = if (selected) palette.lightPrimary else SemanticColors.SurfaceBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
                        .clickable {
                            VlmbHaptics.tick(haptic)
                            onSelectTheme(palette.id)
                        }
                        .testTag("header_theme_row_${palette.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.lightPrimary)
                                .border(1.5.dp, Color.White, CircleShape)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = palette.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) palette.lightOnPrimaryContainer else SemanticColors.TextPrimary
                            )
                            Text(
                                text = palette.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "Đang chọn",
                                tint = palette.lightPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private data class WorkerFeatureHighlight(
    val icon: ImageVector,
    val title: String,
    val description: String
)

private val ATTENDANCE_UPCOMING_HIGHLIGHTS = listOf(
    WorkerFeatureHighlight(
        icon = Icons.Default.LocationOn,
        title = "Check-in tại dự án đang làm việc",
        description = "Xác nhận ca làm việc trực tiếp tại cổng nhà máy/KCN khi tính năng được mở."
    ),
    WorkerFeatureHighlight(
        icon = Icons.Default.CardGiftcard,
        title = "Tích điểm thưởng đổi phúc lợi",
        description = "Mỗi ngày công chấm công hợp lệ được cộng điểm thưởng và ưu đãi dành riêng cho NLĐ."
    ),
    WorkerFeatureHighlight(
        icon = Icons.Default.Schedule,
        title = "Lưu lịch sử ca làm minh bạch",
        description = "Theo dõi đầy đủ giờ vào/ra, tăng ca ngày thường, Chủ nhật và ngày lễ."
    )
)

private val FINANCE_UPCOMING_HIGHLIGHTS = listOf(
    WorkerFeatureHighlight(
        icon = Icons.Default.AccountBalanceWallet,
        title = "Tra cứu lịch sử ứng lương",
        description = "Theo dõi các lần đề xuất và giải ngân tạm ứng lương theo từng kỳ."
    ),
    WorkerFeatureHighlight(
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        title = "Xem bảng lương hàng tháng",
        description = "Hiển thị rõ lương cơ bản, chuyên cần, phụ cấp, tăng ca và thực lĩnh."
    ),
    WorkerFeatureHighlight(
        icon = Icons.Default.History,
        title = "Đối soát thu nhập mọi lúc",
        description = "Lưu trữ lịch sử thu nhập từng tháng để NLĐ dễ dàng kiểm tra và đối chiếu."
    )
)

private val WORKER_UPCOMING_FEATURES = listOf(
    WorkerFeatureHighlight(
        icon = Icons.Default.EventAvailable,
        title = "Chấm công tại dự án tích điểm thưởng",
        description = "Check-in tại dự án đang làm việc và tích điểm đổi quà phúc lợi."
    ),
    WorkerFeatureHighlight(
        icon = Icons.Default.History,
        title = "Lịch sử làm việc",
        description = "Theo dõi ca làm, dự án đã tham gia và ngày công theo từng tháng."
    ),
    WorkerFeatureHighlight(
        icon = Icons.Default.AccountBalanceWallet,
        title = "Lịch sử ứng lương",
        description = "Tra cứu trạng thái và lịch sử các lần tạm ứng lương minh bạch."
    ),
    WorkerFeatureHighlight(
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        title = "Bảng lương",
        description = "Xem chi tiết thu nhập, phụ cấp và quyết toán lương hàng kỳ."
    )
)

@Composable
fun WorkerAttendanceComingSoonScreen(
    onBrowseJobs: () -> Unit,
    modifier: Modifier = Modifier
) {
    WorkerUpcomingModuleScreen(
        testTag = "vlmb_attendance_screen",
        icon = Icons.Default.EventAvailable,
        title = "Chấm công tích điểm thưởng",
        subtitle = "Tính năng chấm công theo vị trí dự án đang được hoàn thiện cho Đợt 2. Ở phiên bản v1.0, ứng dụng không yêu cầu quyền Vị trí hoặc Camera.",
        highlightsTitle = "Tiện ích khi ra mắt",
        highlights = ATTENDANCE_UPCOMING_HIGHLIGHTS,
        onBrowseJobs = onBrowseJobs,
        browseButtonTestTag = "attendance_browse_jobs_button",
        modifier = modifier
    )
}

@Composable
fun WorkerFinanceComingSoonScreen(
    onBrowseJobs: () -> Unit,
    modifier: Modifier = Modifier
) {
    WorkerUpcomingModuleScreen(
        testTag = "vlmb_finance_screen",
        icon = Icons.Default.AccountBalanceWallet,
        title = "Tài chính & Bảng lương NLĐ",
        subtitle = "Mục Tài chính sẽ kết nối trực tiếp với hồ sơ NLĐ để theo dõi lịch sử ứng lương và bảng lương hàng tháng ngay khi mở cổng tài khoản Đợt 2.",
        highlightsTitle = "Tính năng tài chính sắp có",
        highlights = FINANCE_UPCOMING_HIGHLIGHTS,
        onBrowseJobs = onBrowseJobs,
        browseButtonTestTag = "finance_browse_jobs_button",
        modifier = modifier
    )
}

@Composable
private fun WorkerUpcomingModuleScreen(
    testTag: String,
    icon: ImageVector,
    title: String,
    subtitle: String,
    highlightsTitle: String,
    highlights: List<WorkerFeatureHighlight>,
    onBrowseJobs: () -> Unit,
    browseButtonTestTag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag(testTag),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    VlmbStatusBadge(
                        text = "Sắp ra mắt",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SemanticColors.TextSecondary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PublicSectionHeading(title = highlightsTitle)
            highlights.forEach { item ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusMD)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = SemanticColors.TextPrimary
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = SemanticColors.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(2.dp))

            OutlinedButton(
                onClick = onBrowseJobs,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .testTag(browseButtonTestTag)
            ) {
                Text("Xem việc làm đang tuyển", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/**
 * Simple NLĐ account screen:
 * - Never shows any internal role selector (HRP / Vendor-CTV / NLĐ).
 * - Includes 1-tap "Chủ đề màu sắc" selector synchronized with the header palette picker.
 * - In v1.0 (`loginEnabled == false`), shows upcoming NLĐ utilities with no dead login button.
 * - When `loginEnabled == true` (Phase 2), renders a 1-step NLĐ login form.
 */
@Composable
fun WorkerAccountScreen(
    loginEnabled: Boolean = BuildConfig.WORKER_LOGIN_ENABLED,
    selectedThemeId: String = DEFAULT_VLMB_THEME_ID,
    onSelectTheme: (String) -> Unit = {},
    onBrowseJobs: () -> Unit,
    onSignInSubmit: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val activePalette = resolveVlmbPalette(selectedThemeId)

    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var identifierError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("worker_account_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = Color.White,
                border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_vlmb_logo_full),
                    contentDescription = "Việc làm Miền Bắc",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(10.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Tài khoản Người lao động",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SemanticColors.TextPrimary
                )
                VlmbStatusBadge(
                    text = if (loginEnabled) "Đang mở" else "Sắp ra mắt",
                    containerColor = if (loginEnabled) SemanticColors.SuccessBg else MaterialTheme.colorScheme.primaryContainer,
                    contentColor = if (loginEnabled) SemanticColors.SuccessText else MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Text(
                text = if (loginEnabled) {
                    "Đăng nhập bằng Số điện thoại hoặc Mã NLĐ để theo dõi công, điểm thưởng và bảng lương."
                } else {
                    "Cổng việc làm v1.0 cho phép xem tin tuyển dụng và ứng tuyển nhanh không cần đăng nhập. Hệ thống tài khoản NLĐ sẽ được mở ở bản cập nhật tiếp theo."
                },
                style = MaterialTheme.typography.bodySmall,
                color = SemanticColors.TextSecondary
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp)
                .testTag("account_theme_section"),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PublicSectionHeading(title = "Chủ đề màu sắc")
            VlmbThemeColorDotsRow(
                selectedThemeId = activePalette.id,
                onSelectTheme = onSelectTheme,
                dotSize = 30.dp,
                testTagPrefix = "account_theme_"
            )
            Text(
                text = "Đang dùng: ${activePalette.name} (${activePalette.subtitle})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = SemanticColors.TextSecondary,
                modifier = Modifier.testTag("account_active_theme_label")
            )
        }

        if (loginEnabled) {
            val submitForm = {
                focusManager.clearFocus()
                keyboardController?.hide()
                val cleanId = identifier.trim()
                val cleanPass = password
                identifierError = if (cleanId.isEmpty()) "Vui lòng nhập SĐT hoặc Mã NLĐ." else null
                passwordError = if (cleanPass.isEmpty()) "Vui lòng nhập mật khẩu." else null
                if (identifierError == null && passwordError == null) {
                    onSignInSubmit?.invoke(cleanId, cleanPass)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vlmbCardSurface()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PublicSectionHeading(title = "Đăng nhập NLĐ")

                OutlinedTextField(
                    value = identifier,
                    onValueChange = {
                        identifier = it
                        identifierError = null
                    },
                    label = { Text("SĐT hoặc Mã NLĐ") },
                    placeholder = { Text("VD: 0912345678 hoặc NLD00123") },
                    isError = identifierError != null,
                    supportingText = identifierError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_login_identifier_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        passwordError = null
                    },
                    label = { Text("Mật khẩu") },
                    isError = passwordError != null,
                    supportingText = passwordError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                            )
                        }
                    },
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(onDone = { submitForm() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("worker_login_password_input")
                )

                Button(
                    onClick = submitForm,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("worker_login_submit_button")
                ) {
                    Text("Đăng nhập", fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .vlmbCardSurface()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PublicSectionHeading(title = "Tiện ích NLĐ sắp ra mắt")

                WORKER_UPCOMING_FEATURES.forEach { feature ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .vlmbMutedTile(cornerRadius = VlmbDesignTokens.RadiusMD)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = feature.icon,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = feature.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = SemanticColors.TextPrimary
                            )
                            Text(
                                text = feature.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = SemanticColors.TextSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                OutlinedButton(
                    onClick = onBrowseJobs,
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .testTag("worker_account_browse_jobs_button")
                ) {
                    Text("Xem việc làm đang tuyển", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

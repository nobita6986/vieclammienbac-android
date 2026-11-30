package vn.com.vieclammienbac.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Phone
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
import vn.com.vieclammienbac.app.ui.components.VlmbShellBottomBar
import vn.com.vieclammienbac.app.ui.components.VlmbShellNavItem
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.VlmbTopBarBrandIdentity
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.components.vlmbMutedTile
import vn.com.vieclammienbac.app.ui.theme.SemanticColors

enum class VlmbDestination(val route: String, val label: String) {
    JOBS("jobs", "Việc làm"),
    ABOUT("about", "Giới thiệu"),
    CONTACT("contact", "Liên hệ"),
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
    VlmbDestination.ABOUT -> VlmbShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Filled.Info,
        unselectedIcon = Icons.Outlined.Info
    )
    VlmbDestination.CONTACT -> VlmbShellNavItem(
        id = this,
        route = route,
        label = label,
        selectedIcon = Icons.Filled.Phone,
        unselectedIcon = Icons.Outlined.Phone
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
    workerLoginEnabled: Boolean = BuildConfig.WORKER_LOGIN_ENABLED,
    initialDestination: VlmbDestination = VlmbDestination.JOBS,
    onSignInSubmit: ((String, String) -> Unit)? = null
) {
    val hapticFeedback = LocalHapticFeedback.current
    var activeDestination by rememberSaveable { mutableStateOf(initialDestination) }
    val navItems = remember { VlmbDestination.entries.map { it.toNavItem() } }

    Scaffold(
        containerColor = SemanticColors.BackgroundLight,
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
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VlmbTopBarBrandIdentity(
                            modifier = Modifier.weight(1f),
                            onLogoClick = { activeDestination = VlmbDestination.JOBS }
                        )
                    }
                    HorizontalDivider(thickness = 1.dp, color = SemanticColors.SurfaceBorder)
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
                VlmbDestination.ABOUT -> PublicAboutScreen()
                VlmbDestination.CONTACT -> PublicContactScreen()
                VlmbDestination.ACCOUNT -> WorkerAccountScreen(
                    loginEnabled = workerLoginEnabled,
                    onBrowseJobs = { activeDestination = VlmbDestination.JOBS },
                    onSignInSubmit = onSignInSubmit
                )
            }
        }
    }
}

private data class WorkerUpcomingFeature(
    val icon: ImageVector,
    val title: String,
    val description: String
)

private val WORKER_UPCOMING_FEATURES = listOf(
    WorkerUpcomingFeature(
        icon = Icons.Default.EventAvailable,
        title = "Chấm công tại dự án tích điểm thưởng",
        description = "Check-in tại dự án đang làm việc và tích điểm đổi quà phúc lợi."
    ),
    WorkerUpcomingFeature(
        icon = Icons.Default.History,
        title = "Lịch sử làm việc",
        description = "Theo dõi ca làm, dự án đã tham gia và ngày công theo từng tháng."
    ),
    WorkerUpcomingFeature(
        icon = Icons.Default.AccountBalanceWallet,
        title = "Lịch sử ứng lương",
        description = "Tra cứu trạng thái và lịch sử các lần tạm ứng lương minh bạch."
    ),
    WorkerUpcomingFeature(
        icon = Icons.AutoMirrored.Filled.ReceiptLong,
        title = "Bảng lương",
        description = "Xem chi tiết thu nhập, phụ cấp và quyết toán lương hàng kỳ."
    )
)

/**
 * Simple NLĐ account screen:
 * - Never shows any internal role selector (HRP / Vendor-CTV / NLĐ).
 * - In v1.0 (`loginEnabled == false`), shows upcoming NLĐ utilities with no dead login button.
 * - When `loginEnabled == true` (Phase 2), renders a 1-step NLĐ login form.
 */
@Composable
fun WorkerAccountScreen(
    loginEnabled: Boolean = BuildConfig.WORKER_LOGIN_ENABLED,
    onBrowseJobs: () -> Unit,
    onSignInSubmit: ((String, String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var identifierError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SemanticColors.BackgroundLight)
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
                    containerColor = if (loginEnabled) SemanticColors.SuccessBg else SemanticColors.InfoBg,
                    contentColor = if (loginEnabled) SemanticColors.SuccessText else SemanticColors.InfoText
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

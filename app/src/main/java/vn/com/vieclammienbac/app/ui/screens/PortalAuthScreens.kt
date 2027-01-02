package vn.com.vieclammienbac.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockReset
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import vn.com.vieclammienbac.app.R
import vn.com.vieclammienbac.app.data.HrpCompanyProfileData
import vn.com.vieclammienbac.app.data.PortalActor
import vn.com.vieclammienbac.app.data.PortalApiException
import vn.com.vieclammienbac.app.data.PortalAppTab
import vn.com.vieclammienbac.app.data.PortalAuthContract
import vn.com.vieclammienbac.app.data.PortalAuthService
import vn.com.vieclammienbac.app.ui.components.PortalLegalLinksCard
import vn.com.vieclammienbac.app.ui.components.VlmbDesignTokens
import vn.com.vieclammienbac.app.ui.components.VlmbHaptics
import vn.com.vieclammienbac.app.ui.components.VlmbSafeDialogShell
import vn.com.vieclammienbac.app.ui.components.VlmbStatusBadge
import vn.com.vieclammienbac.app.ui.components.WorkerRegisterPassiveConsentNotice
import vn.com.vieclammienbac.app.ui.components.vlmbCardSurface
import vn.com.vieclammienbac.app.ui.theme.SemanticColors

enum class PortalLoginMode(val label: String) {
    WORKER("Người lao động"),
    PARTNER("Vendor / CTV")
}

@Composable
fun PortalLoginScreen(
    authService: PortalAuthService,
    sessionExpiredNotice: String? = null,
    portalBaseUrl: String = HrpCompanyProfileData.profile.website,
    onLoginSuccess: (PortalActor) -> Unit,
    onRegisterSuccess: (PortalActor) -> Unit = onLoginSuccess,
    onBrowseJobs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var showRegisterForm by rememberSaveable { mutableStateOf(false) }
    var loginMode by rememberSaveable { mutableStateOf(PortalLoginMode.WORKER) }
    var identifier by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var identifierError by remember { mutableStateOf<String?>(null) }
    var serverError by remember { mutableStateOf(sessionExpiredNotice) }
    var busy by remember { mutableStateOf(false) }

    if (showRegisterForm) {
        WorkerRegisterScreen(
            authService = authService,
            portalBaseUrl = portalBaseUrl,
            onRegisterSuccess = onRegisterSuccess,
            onBackToLogin = {
                showRegisterForm = false
                serverError = null
                identifierError = null
            },
            modifier = modifier
        )
        return
    }

    val submit: () -> Unit = submit@{
        if (busy) return@submit
        focusManager.clearFocus()
        keyboardController?.hide()
        identifierError = null
        serverError = null

        if (loginMode == PortalLoginMode.WORKER) {
            val workerIdentifier = PortalAuthContract.normalizeWorkerIdentifier(identifier)
            if (workerIdentifier == null) {
                identifierError = PortalAuthContract.WORKER_IDENTIFIER_ERROR_MESSAGE
                return@submit
            }
            if (password.isEmpty()) {
                serverError = "Vui lòng nhập mật khẩu."
                return@submit
            }
            busy = true
            scope.launch {
                try {
                    val actor = authService.loginWorker(workerIdentifier, password)
                    onLoginSuccess(actor)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: PortalApiException) {
                    serverError = e.message
                } catch (_: Exception) {
                    serverError = "Không thể kết nối máy chủ đăng nhập."
                } finally {
                    busy = false
                }
            }
        } else {
            val code = identifier.trim().lowercase()
            if (!PortalAuthContract.isValidPartnerCode(code)) {
                identifierError = "Mã Vendor / CTV chưa đúng định dạng."
                return@submit
            }
            if (password.isEmpty()) {
                serverError = "Vui lòng nhập mật khẩu."
                return@submit
            }
            busy = true
            scope.launch {
                try {
                    val actor = authService.loginPartner(code, password)
                    onLoginSuccess(actor)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: PortalApiException) {
                    serverError = e.message
                } catch (_: Exception) {
                    serverError = "Không thể kết nối máy chủ đăng nhập."
                } finally {
                    busy = false
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("portal_login_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = Color.White,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier.size(52.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vlmb_icon),
                        contentDescription = "Việc làm HRPartner",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Đăng nhập Việc làm HRPartner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Dành cho Người lao động (CCCD / SĐT / mã NLĐ / username) và Đối tác Vendor / CTV",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_mode_toggle")
            ) {
                PortalLoginMode.entries.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = loginMode == mode,
                        onClick = {
                            if (loginMode != mode && !busy) {
                                VlmbHaptics.tick(haptic)
                                focusManager.clearFocus()
                                keyboardController?.hide()
                                loginMode = mode
                                identifier = ""
                                password = ""
                                identifierError = null
                                serverError = null
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = PortalLoginMode.entries.size
                        ),
                        modifier = Modifier.testTag("login_type_${mode.name}")
                    ) {
                        Text(
                            text = mode.label,
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            OutlinedTextField(
                value = identifier,
                onValueChange = { updated ->
                    identifier = updated
                    identifierError = null
                    serverError = null
                },
                label = {
                    Text(
                        if (loginMode == PortalLoginMode.WORKER) {
                            "CCCD, SĐT, mã NLĐ hoặc username"
                        } else {
                            "Mã Vendor / CTV"
                        }
                    )
                },
                placeholder = {
                    Text(
                        if (loginMode == PortalLoginMode.WORKER) {
                            "VD: 036198001234, 0912345678, NLD-... hoặc an.nguyen"
                        } else {
                            "VD: dhr.vd hoặc ctv_01"
                        }
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                isError = identifierError != null,
                supportingText = identifierError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Next
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_identifier_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    serverError = null
                },
                label = { Text("Mật khẩu") },
                placeholder = { Text("Nhập mật khẩu") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                        )
                    }
                },
                singleLine = true,
                enabled = !busy,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_password_input")
            )

            if (!serverError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = SemanticColors.ErrorBg,
                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_error_banner")
                ) {
                    Text(
                        text = serverError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = submit,
                enabled = !busy && identifier.isNotBlank() && password.isNotBlank(),
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("login_submit_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Đang đăng nhập…", fontWeight = FontWeight.Bold)
                } else {
                    Text("Đăng nhập", fontWeight = FontWeight.Bold)
                }
            }

            if (loginMode == PortalLoginMode.WORKER) {
                TextButton(
                    onClick = {
                        if (!busy) {
                            VlmbHaptics.tick(haptic)
                            focusManager.clearFocus()
                            keyboardController?.hide()
                            showRegisterForm = true
                        }
                    },
                    enabled = !busy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("login_open_register_button")
                ) {
                    Text(
                        text = "Chưa có tài khoản? Đăng ký ngay",
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedButton(
                onClick = onBrowseJobs,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("login_browse_jobs_button")
            ) {
                Text(
                    text = "Xem việc làm công khai (không cần đăng nhập)",
                    textAlign = TextAlign.Center
                )
            }
        }

        PortalLegalLinksCard(
            portalBaseUrl = portalBaseUrl,
            sectionTestTag = "login_legal_section"
        )
    }
}

@Composable
fun WorkerRegisterScreen(
    authService: PortalAuthService,
    portalBaseUrl: String = HrpCompanyProfileData.profile.website,
    onRegisterSuccess: (PortalActor) -> Unit,
    onBackToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var displayName by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var username by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var cccd by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var usernameError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var confirmPasswordError by remember { mutableStateOf<String?>(null) }
    var cccdError by remember { mutableStateOf<String?>(null) }
    var serverError by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    BackHandler(enabled = !busy, onBack = onBackToLogin)

    val submit: () -> Unit = submit@{
        if (busy) return@submit
        focusManager.clearFocus()
        keyboardController?.hide()
        nameError = null
        phoneError = null
        usernameError = null
        passwordError = null
        confirmPasswordError = null
        cccdError = null
        serverError = null

        val normName = PortalAuthContract.normalizeWorkerDisplayName(displayName)
        if (normName == null) {
            nameError = "Họ và tên cần từ 2 đến 120 ký tự."
        }
        val normPhone = PortalAuthContract.normalizeWorkerPhone(phone)
        if (normPhone == null) {
            phoneError = "Số điện thoại chưa hợp lệ. Vui lòng nhập 10 số."
        }
        val normUsername = PortalAuthContract.normalizeWorkerRegisterUsername(username)
        if (normUsername == null) {
            usernameError = "Username cần 3–48 ký tự (chữ thường không dấu, số, . _ -)."
        }
        if (password.length < 8) {
            passwordError = "Mật khẩu cần tối thiểu 8 ký tự."
        }
        if (confirmPassword != password) {
            confirmPasswordError = "Mật khẩu nhập lại chưa khớp."
        }
        val rawCccd = cccd.trim()
        val normCccd = if (rawCccd.isEmpty()) {
            null
        } else {
            PortalAuthContract.normalizeWorkerCccd(rawCccd).also { parsed ->
                if (parsed == null) {
                    cccdError = "Số CCCD cần đúng 12 chữ số (hoặc để trống)."
                }
            }
        }
        if (
            nameError != null ||
            phoneError != null ||
            usernameError != null ||
            passwordError != null ||
            confirmPasswordError != null ||
            cccdError != null
        ) {
            return@submit
        }

        busy = true
        scope.launch {
            try {
                val actor = authService.registerWorker(
                    displayName = normName!!,
                    phone = normPhone!!,
                    username = normUsername!!,
                    password = password,
                    cccd = normCccd
                )
                onRegisterSuccess(actor)
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                serverError = e.message
            } catch (_: Exception) {
                serverError = "Không thể kết nối máy chủ đăng ký. Vui lòng thử lại."
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
            .testTag("worker_register_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .vlmbCardSurface()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = Color.White,
                    border = BorderStroke(1.dp, SemanticColors.SurfaceBorder),
                    modifier = Modifier.size(52.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_vlmb_icon),
                        contentDescription = "Việc làm HRPartner",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Đăng ký tài khoản NLĐ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = SemanticColors.TextPrimary
                    )
                    Text(
                        text = "Tạo tài khoản miễn phí để nhận mã giới thiệu bạn bè và theo dõi hồ sơ.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.TextSecondary
                    )
                }
            }

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it; nameError = null; serverError = null },
                label = { Text("Họ và tên *") },
                placeholder = { Text("VD: Nguyễn Văn An") },
                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                isError = nameError != null,
                supportingText = nameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_display_name_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; phoneError = null; serverError = null },
                label = { Text("Số điện thoại (10 số) *") },
                placeholder = { Text("VD: 0912345678") },
                leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                isError = phoneError != null,
                supportingText = phoneError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_phone_input")
            )

            OutlinedTextField(
                value = username,
                onValueChange = { username = it; usernameError = null; serverError = null },
                label = { Text("Username (chữ thường, số, . _ -) *") },
                placeholder = { Text("VD: an.nguyen") },
                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                isError = usernameError != null,
                supportingText = usernameError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_username_input")
            )

            OutlinedTextField(
                value = password,
                onValueChange = { password = it; passwordError = null; confirmPasswordError = null; serverError = null },
                label = { Text("Mật khẩu (≥ 8 ký tự) *") },
                placeholder = { Text("Tối thiểu 8 ký tự") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    IconButton(onClick = { passwordVisible = !passwordVisible }) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (passwordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                        )
                    }
                },
                isError = passwordError != null,
                supportingText = passwordError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !busy,
                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_password_input")
            )

            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it; confirmPasswordError = null; serverError = null },
                label = { Text("Nhập lại mật khẩu *") },
                placeholder = { Text("Nhập lại mật khẩu") },
                leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (confirmPasswordVisible) "Ẩn mật khẩu" else "Hiện mật khẩu"
                        )
                    }
                },
                isError = confirmPasswordError != null,
                supportingText = confirmPasswordError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !busy,
                visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_confirm_password_input")
            )

            OutlinedTextField(
                value = cccd,
                onValueChange = { cccd = it; cccdError = null; serverError = null },
                label = { Text("Số CCCD 12 số (tùy chọn)") },
                placeholder = { Text("Có thể bổ sung sau") },
                leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                isError = cccdError != null,
                supportingText = cccdError?.let { msg -> { Text(msg) } },
                singleLine = true,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_cccd_input")
            )

            if (!serverError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                    color = SemanticColors.ErrorBg,
                    border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("register_error_banner")
                ) {
                    Text(
                        text = serverError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = SemanticColors.ErrorText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = submit,
                enabled = !busy &&
                    displayName.isNotBlank() &&
                    phone.isNotBlank() &&
                    username.isNotBlank() &&
                    password.isNotEmpty() &&
                    confirmPassword.isNotEmpty(),
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("register_submit_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Đang đăng ký…", fontWeight = FontWeight.Bold)
                } else {
                    Text("Đăng ký", fontWeight = FontWeight.Bold)
                }
            }

            WorkerRegisterPassiveConsentNotice(
                portalBaseUrl = portalBaseUrl
            )

            OutlinedButton(
                onClick = onBackToLogin,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("register_back_to_login_button")
            ) {
                Text("Đã có tài khoản? Đăng nhập", textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
fun PortalChangePasswordDialog(
    authService: PortalAuthService,
    isWorkerVoluntaryNotice: Boolean = false,
    onPasswordChanged: () -> Unit = {},
    onSessionExpired: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }

    val submit: () -> Unit = submit@{
        if (busy) return@submit
        errorMsg = null
        successMsg = null
        busy = true
        scope.launch {
            try {
                authService.changePassword(currentPw, newPw, confirmPw)
                onPasswordChanged()
                successMsg = "Đổi mật khẩu thành công."
                currentPw = ""
                newPw = ""
                confirmPw = ""
            } catch (e: CancellationException) {
                throw e
            } catch (e: PortalApiException) {
                if (e.isSessionExpired) {
                    onSessionExpired()
                    return@launch
                }
                errorMsg = e.message
            } catch (_: Exception) {
                errorMsg = "Không thể đổi mật khẩu. Vui lòng thử lại."
            } finally {
                busy = false
            }
        }
    }

    VlmbSafeDialogShell(
        title = "Đổi mật khẩu",
        subtitle = if (isWorkerVoluntaryNotice) "Cập nhật mật khẩu để bảo mật tài khoản NLĐ" else "Tối thiểu 8 ký tự",
        onDismiss = onDismiss,
        dialogTestTag = "change_password_dialog",
        dismissible = !busy,
        constrainHeight = false,
        footer = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !busy,
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("change_password_close_button")
            ) {
                Text("Đóng")
            }
            Button(
                onClick = submit,
                enabled = !busy && currentPw.isNotEmpty() && newPw.isNotEmpty() && confirmPw.isNotEmpty(),
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                modifier = Modifier
                    .weight(1.3f)
                    .height(44.dp)
                    .testTag("change_password_submit_button")
            ) {
                if (busy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, color = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Text("Lưu mật khẩu", fontWeight = FontWeight.Bold)
                }
            }
        }
    ) {
        OutlinedTextField(
            value = currentPw,
            onValueChange = { currentPw = it; errorMsg = null },
            label = { Text("Mật khẩu hiện tại") },
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("change_password_current_input")
        )
        OutlinedTextField(
            value = newPw,
            onValueChange = { newPw = it; errorMsg = null },
            label = { Text("Mật khẩu mới (tối thiểu 8 ký tự)") },
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("change_password_new_input")
        )
        OutlinedTextField(
            value = confirmPw,
            onValueChange = { confirmPw = it; errorMsg = null },
            label = { Text("Nhập lại mật khẩu mới") },
            singleLine = true,
            enabled = !busy,
            visualTransformation = PasswordVisualTransformation(),
            shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("change_password_confirm_input")
        )
        if (!errorMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.ErrorBg,
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier.fillMaxWidth().testTag("change_password_error_box")
            ) {
                Text(errorMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SemanticColors.ErrorText, modifier = Modifier.padding(10.dp))
            }
        }
        if (!successMsg.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
                color = SemanticColors.SuccessBg,
                border = BorderStroke(1.dp, SemanticColors.SuccessBorder),
                modifier = Modifier.fillMaxWidth().testTag("change_password_success_box")
            ) {
                Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SemanticColors.SuccessText, modifier = Modifier.size(18.dp))
                    Text(successMsg.orEmpty(), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = SemanticColors.SuccessText)
                }
            }
        }
    }
}

private data class AccountMenuShortcut(
    val tab: PortalAppTab,
    val title: String,
    val icon: ImageVector,
    val testTag: String
)

/**
 * Account menu for non-HRP authenticated users (Worker, Vendor, CTV).
 * Places "Việc đang tuyển" BEFORE "Công việc của tôi" items.
 */
@Composable
fun PortalAccountMenuDialog(
    actor: PortalActor,
    onNavigateTab: (PortalAppTab) -> Unit,
    onOpenThemePicker: (() -> Unit)? = null,
    onOpenChangePassword: () -> Unit,
    onLogout: () -> Unit,
    onDismiss: () -> Unit
) {
    val myWorkItems = remember(actor.role) {
        when {
            actor.isWorker -> listOf(
                AccountMenuShortcut(PortalAppTab.WORKER_PROFILE, "Hồ sơ của tôi", Icons.Default.Badge, "menu_worker_profile"),
                AccountMenuShortcut(PortalAppTab.WORKER_ATTENDANCE, "Chấm công", Icons.Default.EventAvailable, "menu_worker_attendance"),
                AccountMenuShortcut(PortalAppTab.WORKER_EPISODES, "Lịch sử làm việc", Icons.Default.History, "menu_worker_history"),
                AccountMenuShortcut(PortalAppTab.WORKER_PAYROLL, "Bảng lương & Ứng lương", Icons.Default.AccountBalanceWallet, "menu_worker_payroll"),
                AccountMenuShortcut(PortalAppTab.WORKER_REFERRALS, "Giới thiệu bạn bè", Icons.Default.GroupAdd, "menu_worker_referrals"),
                AccountMenuShortcut(PortalAppTab.WORKER_COMPLAINTS, "Kiến nghị - Khiếu nại", Icons.Default.Feedback, "menu_worker_complaints")
            )
            actor.isVendor -> listOf(
                AccountMenuShortcut(PortalAppTab.PARTNER_RECRUITMENT, "Tuyển dụng của tôi", Icons.Default.Analytics, "menu_vendor_recruitment"),
                AccountMenuShortcut(PortalAppTab.PARTNER_WORKERS, "Danh sách NLĐ", Icons.Default.Groups, "menu_vendor_workers"),
                AccountMenuShortcut(PortalAppTab.PARTNER_FINANCE, "Sổ công nợ", Icons.Default.AccountBalanceWallet, "menu_vendor_finance"),
                AccountMenuShortcut(PortalAppTab.PARTNER_PROFILE, "Hồ sơ đối tác", Icons.Default.Badge, "menu_vendor_profile")
            )
            actor.isCollaborator -> listOf(
                AccountMenuShortcut(PortalAppTab.PARTNER_FINANCE, "Sổ công nợ", Icons.Default.AccountBalanceWallet, "menu_ctv_finance"),
                AccountMenuShortcut(PortalAppTab.PARTNER_PROFILE, "Hồ sơ của tôi", Icons.Default.Badge, "menu_ctv_profile")
            )
            else -> emptyList()
        }
    }

    VlmbSafeDialogShell(
        title = actor.displayName,
        subtitle = actor.role?.badgeLabel ?: "Tài khoản",
        onDismiss = onDismiss,
        dialogTestTag = "account_menu_dialog",
        constrainHeight = true,
        footer = {
            OutlinedButton(
                onClick = {
                    onDismiss()
                    onLogout()
                },
                shape = RoundedCornerShape(VlmbDesignTokens.RadiusXS),
                border = BorderStroke(1.dp, SemanticColors.ErrorBorder),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("account_menu_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = SemanticColors.ErrorText, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Đăng xuất", color = SemanticColors.ErrorText, fontWeight = FontWeight.Bold)
            }
        }
    ) {
        Text(
            text = "CỔNG VIỆC LÀM",
            style = MaterialTheme.typography.labelSmall,
            color = SemanticColors.TextMuted
        )
        AccountMenuRow(
            title = "Việc đang tuyển",
            icon = Icons.Default.Work,
            testTag = "menu_public_jobs_first",
            highlighted = true,
            onClick = {
                onDismiss()
                onNavigateTab(PortalAppTab.JOBS)
            }
        )

        if (myWorkItems.isNotEmpty()) {
            HorizontalDivider(color = SemanticColors.SurfaceBorder)
            Text(
                text = "CÔNG VIỆC CỦA TÔI",
                style = MaterialTheme.typography.labelSmall,
                color = SemanticColors.TextMuted
            )
            myWorkItems.forEach { item ->
                AccountMenuRow(
                    title = item.title,
                    icon = item.icon,
                    testTag = item.testTag,
                    onClick = {
                        onDismiss()
                        onNavigateTab(item.tab)
                    }
                )
            }
        }

        HorizontalDivider(color = SemanticColors.SurfaceBorder)
        AccountMenuRow(
            title = "Đổi mật khẩu",
            icon = Icons.Default.LockReset,
            testTag = "menu_change_password",
            onClick = {
                onDismiss()
                onOpenChangePassword()
            }
        )
        if (onOpenThemePicker != null) {
            AccountMenuRow(
                title = "Chủ đề màu sắc",
                icon = Icons.Default.Palette,
                testTag = "menu_theme_picker",
                onClick = {
                    onDismiss()
                    onOpenThemePicker()
                }
            )
        }
    }
}

@Composable
private fun AccountMenuRow(
    title: String,
    icon: ImageVector,
    testTag: String,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(VlmbDesignTokens.RadiusMD),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f) else SemanticColors.SurfaceSubtle,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(VlmbDesignTokens.RadiusMD))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = SemanticColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = SemanticColors.TextMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

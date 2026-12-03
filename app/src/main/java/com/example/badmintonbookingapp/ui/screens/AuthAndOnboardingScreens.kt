package com.example.badmintonbookingapp.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.badmintonbookingapp.R
import com.example.badmintonbookingapp.data.BadmiData
import com.example.badmintonbookingapp.ui.components.*
import com.example.badmintonbookingapp.ui.theme.*
import com.example.badmintonbookingapp.util.GoogleSignInHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit,
    onLoginClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BadmiBackground)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(40.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .background(BadmiPrimary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SportsTennis,
                    contentDescription = "BadmiSpot Logo",
                    tint = BadmiTextWhite,
                    modifier = Modifier.size(60.dp)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.app_name),
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextAccent
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.app_tagline),
                fontSize = 15.sp,
                color = BadmiTextSecondary,
                textAlign = TextAlign.Center
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BadmiButton(
                text = "Tạo tài khoản bằng Gmail →",
                onClick = onGetStarted
            )

            BadmiOutlinedButton(
                text = "Đã có tài khoản? Đăng nhập",
                onClick = onLoginClick
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginScreen(
    onLoginSuccess: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val focusManager = LocalFocusManager.current
    val passwordBringIntoView = remember { BringIntoViewRequester() }

    var accountInput by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var accountTouched by remember { mutableStateOf(false) }
    var passwordTouched by remember { mutableStateOf(false) }

    val submitLogin: () -> Unit = {
        focusManager.clearFocus()
        accountTouched = true
        passwordTouched = true
        if (!isLoading) {
            isLoading = true
            errorMsg = null
            val clean = accountInput.trim()
            if (clean.contains("@")) {
                scope.launch {
                    BadmiData.loginWithGmail(clean, password)
                        .onSuccess {
                            isLoading = false
                            onLoginSuccess()
                        }
                        .onFailure { err ->
                            isLoading = false
                            errorMsg = err.message
                        }
                }
            } else {
                BadmiData.login(clean, password)
                    .onSuccess {
                        isLoading = false
                        onLoginSuccess()
                    }
                    .onFailure { err ->
                        isLoading = false
                        errorMsg = err.message
                    }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = "",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Minimalist Brand Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(BadmiPrimary, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SportsTennis,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column {
                    Text(
                        text = "Đăng nhập BadmiSpot",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = BadmiTextPrimary
                    )
                    Text(
                        text = "Đặt sân đối tác & ghép kèo cầu lông",
                        fontSize = 12.sp,
                        color = BadmiTextSecondary
                    )
                }
            }

            // Clean Card Form (placed high on screen, safe from keyboard)
            BadmiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = accountInput,
                        onValueChange = {
                            accountInput = it
                            accountTouched = true
                            errorMsg = null
                        },
                        label = { Text("Gmail hoặc Số điện thoại") },
                        placeholder = { Text("VD: tenban@gmail.com hoặc 0908190228") },
                        leadingIcon = {
                            Icon(Icons.Default.PersonOutline, contentDescription = null, tint = BadmiPrimary)
                        },
                        isError = accountTouched && accountInput.isBlank(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(
                            onNext = { focusManager.moveFocus(FocusDirection.Down) }
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (accountTouched && accountInput.isBlank()) {
                        Text(
                            text = "Vui lòng nhập Gmail hoặc Số điện thoại",
                            color = BadmiDanger,
                            fontSize = 11.sp
                        )
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            passwordTouched = true
                            errorMsg = null
                        },
                        label = { Text("Mật khẩu") },
                        placeholder = { Text("Tối thiểu 6 ký tự") },
                        leadingIcon = {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = BadmiPrimary)
                        },
                        isError = passwordTouched && password.length < 6,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = { submitLogin() }
                        ),
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Hiện/Ẩn mật khẩu",
                                    tint = BadmiTextMuted
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(passwordBringIntoView)
                            .onFocusEvent { state ->
                                if (state.isFocused) {
                                    scope.launch {
                                        delay(260)
                                        passwordBringIntoView.bringIntoView()
                                    }
                                }
                            },
                        shape = RoundedCornerShape(14.dp)
                    )
                    if (passwordTouched && password.length < 6) {
                        Text(
                            text = "Mật khẩu phải từ 6 ký tự trở lên",
                            color = BadmiDanger,
                            fontSize = 11.sp
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Text(
                            text = stringResource(R.string.auth_forgot_password),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BadmiPrimary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { showForgotDialog = true }
                                .padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    if (errorMsg != null) {
                        Surface(
                            color = BadmiDangerLight,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMsg!!,
                                color = BadmiDanger,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    if (infoMessage != null) {
                        Surface(
                            color = BadmiMintSoft,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = infoMessage!!,
                                color = BadmiTextAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    BadmiButton(
                        text = if (isLoading) "Đang đăng nhập..." else stringResource(R.string.auth_login),
                        enabled = !isLoading,
                        onClick = submitLogin
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = BadmiBorder)
                Text(
                    text = "  hoặc  ",
                    fontSize = 12.sp,
                    color = BadmiTextMuted
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = BadmiBorder)
            }

            // Secondary Google Sign-In Button
            BadmiOutlinedButton(
                text = "Tiếp tục với Google (Gmail)",
                leadingIcon = Icons.Default.Mail,
                enabled = !isLoading,
                borderColor = BadmiBorder,
                contentColor = BadmiTextPrimary,
                onClick = {
                    if (isLoading) return@BadmiOutlinedButton
                    isLoading = true
                    errorMsg = null
                    scope.launch {
                        val tokenRes = GoogleSignInHelper.requestGoogleIdToken(context)
                        tokenRes.onSuccess { idToken ->
                            BadmiData.loginWithGoogleIdToken(idToken)
                                .onSuccess {
                                    isLoading = false
                                    Toast.makeText(context, "Chào mừng ${it.name}!", Toast.LENGTH_SHORT).show()
                                    onLoginSuccess()
                                }
                                .onFailure { err ->
                                    isLoading = false
                                    errorMsg = err.message
                                }
                        }.onFailure { err ->
                            isLoading = false
                            errorMsg = err.message
                        }
                    }
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Chưa có tài khoản? ", fontSize = 13.sp, color = BadmiTextSecondary)
                Text(
                    text = "Đăng ký bằng Gmail",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiPrimary,
                    modifier = Modifier.clickable { onNavigateToRegister() }
                )
            }

            // Compact 1-tap Demo Shortcut (doesn't push password down)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                BadmiChip(
                    text = "Dùng thử nhanh (Minh - Người chơi)",
                    isSelected = false,
                    icon = Icons.Default.SportsTennis,
                    onClick = {
                        BadmiData.login("0908 190 228", "123456").onSuccess { onLoginSuccess() }
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (showForgotDialog) {
        var resetTarget by remember { mutableStateOf(accountInput) }
        var otpCodeInput by remember { mutableStateOf("") }
        var issuedOtp by remember { mutableStateOf<String?>(null) }
        var newResetPwd by remember { mutableStateOf("") }
        var newResetPwdVisible by remember { mutableStateOf(false) }
        var dialogErr by remember { mutableStateOf<String?>(null) }
        val isCloud = BadmiData.isFirebaseConnected
        val resetPwdBringIntoView = remember { BringIntoViewRequester() }

        ModalBottomSheet(
            onDismissRequest = { showForgotDialog = false },
            containerColor = BadmiSurface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Khôi phục mật khẩu", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = BadmiTextPrimary)
                Text(
                    text = if (issuedOtp == null) {
                        "Nhập Gmail hoặc SĐT đã đăng ký để nhận mã OTP 6 số đổi mật khẩu ngay trong app (hoặc gửi link qua Gmail)."
                    } else {
                        "Mã OTP 6 số xác thực của bạn: $issuedOtp (hiệu lực ngay lúc này)."
                    },
                    fontSize = 12.sp,
                    color = if (issuedOtp != null) BadmiPrimary else BadmiTextSecondary,
                    fontWeight = if (issuedOtp != null) FontWeight.Bold else FontWeight.Normal
                )
                OutlinedTextField(
                    value = resetTarget,
                    onValueChange = {
                        resetTarget = it
                        dialogErr = null
                    },
                    label = { Text("Gmail hoặc Số điện thoại") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (issuedOtp != null) {
                    OutlinedTextField(
                        value = otpCodeInput,
                        onValueChange = {
                            otpCodeInput = it.filter { ch -> ch.isDigit() }.take(6)
                            dialogErr = null
                        },
                        label = { Text("Nhập mã OTP 6 số") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newResetPwd,
                        onValueChange = {
                            newResetPwd = it
                            dialogErr = null
                        },
                        label = { Text("Mật khẩu mới (tối thiểu 6 ký tự)") },
                        singleLine = true,
                        visualTransformation = if (newResetPwdVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { newResetPwdVisible = !newResetPwdVisible }) {
                                Icon(
                                    imageVector = if (newResetPwdVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Hiện/Ẩn mật khẩu"
                                )
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .bringIntoViewRequester(resetPwdBringIntoView)
                            .onFocusEvent { st ->
                                if (st.isFocused) {
                                    scope.launch {
                                        delay(260)
                                        resetPwdBringIntoView.bringIntoView()
                                    }
                                }
                            }
                    )
                } else if (isCloud && resetTarget.contains("@")) {
                    BadmiCompactOutlinedButton(
                        text = "Hoặc gửi link đặt lại mật khẩu qua Gmail",
                        onClick = {
                            scope.launch {
                                BadmiData.sendPasswordReset(resetTarget)
                                    .onSuccess {
                                        infoMessage = "Đã gửi link đặt lại mật khẩu tới $resetTarget. Vui lòng kiểm tra Hộp thư đến hoặc mục Spam."
                                        showForgotDialog = false
                                    }
                                    .onFailure { dialogErr = it.message }
                            }
                        },
                        cornerRadius = 10.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                if (dialogErr != null) {
                    Text(dialogErr!!, color = BadmiDanger, fontSize = 12.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BadmiOutlinedButton(
                        text = "Hủy",
                        onClick = { showForgotDialog = false },
                        modifier = Modifier.weight(0.8f)
                    )
                    BadmiButton(
                        text = if (issuedOtp == null) "Lấy mã OTP" else "Đổi mật khẩu",
                        onClick = {
                            if (issuedOtp == null) {
                                BadmiData.requestPasswordResetOtp(resetTarget)
                                    .onSuccess { otp -> issuedOtp = otp }
                                    .onFailure { dialogErr = it.message }
                            } else {
                                BadmiData.confirmPasswordResetWithOtp(otpCodeInput, newResetPwd)
                                    .onSuccess {
                                        infoMessage = "Đổi mật khẩu thành công! Bạn có thể đăng nhập bằng mật khẩu mới."
                                        showForgotDialog = false
                                    }
                                    .onFailure { dialogErr = it.message }
                            }
                        },
                        modifier = Modifier.weight(1.2f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onNavigateToOtp: () -> Unit,
    onBackClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var regPasswordVisible by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    val regPasswordBringIntoView = remember { BringIntoViewRequester() }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        topBar = {
            BadmiTopBar(
                title = "Đăng ký tài khoản Gmail",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        val regFocusManager = LocalFocusManager.current
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Tham gia cộng đồng BadmiSpot",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Text(
                text = "Đăng ký bằng Gmail qua Firebase Auth — hệ thống sẽ gửi email xác thực miễn phí vào hộp thư của bạn.",
                fontSize = 12.sp,
                color = BadmiTextSecondary
            )

            var nameTouched by remember { mutableStateOf(false) }
            var emailTouched by remember { mutableStateOf(false) }
            var phoneTouched by remember { mutableStateOf(false) }
            var passwordTouched by remember { mutableStateOf(false) }

            Text("Họ và tên", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            OutlinedTextField(
                value = fullName,
                onValueChange = {
                    fullName = it
                    nameTouched = true
                    errorMsg = null
                },
                placeholder = { Text("Ví dụ: Nguyễn Quốc Bảo") },
                isError = nameTouched && fullName.isBlank(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { regFocusManager.moveFocus(FocusDirection.Down) }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            if (nameTouched && fullName.isBlank()) {
                Text("Họ và tên không được để trống", color = BadmiDanger, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
            }

            val cleanEmailTrim = email.trim()
            val emailInvalid = cleanEmailTrim.isBlank() || !cleanEmailTrim.contains("@") || !cleanEmailTrim.contains(".")
            Text("Địa chỉ Gmail", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    emailTouched = true
                    errorMsg = null
                },
                placeholder = { Text("Ví dụ: quocbao@gmail.com") },
                isError = emailTouched && emailInvalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { regFocusManager.moveFocus(FocusDirection.Down) }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            if (emailTouched && emailInvalid) {
                Text(
                    text = if (cleanEmailTrim.isBlank()) "Email không được để trống" else "Email chưa đúng định dạng (VD: ten@gmail.com)",
                    color = BadmiDanger,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }

            Text("Số điện thoại liên hệ khi đặt sân", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            OutlinedTextField(
                value = phone,
                onValueChange = {
                    phone = it
                    phoneTouched = true
                    errorMsg = null
                },
                placeholder = { Text("Ví dụ: 0912345678") },
                isError = phoneTouched && !phone.trim().replace(" ", "").matches(Regex("^0\\d{9}$")),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { regFocusManager.moveFocus(FocusDirection.Down) }),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )
            if (phoneTouched && !phone.trim().replace(" ", "").matches(Regex("^0\\d{9}$"))) {
                Text("Số điện thoại phải gồm 10 số bắt đầu bằng 0", color = BadmiDanger, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
            }

            Text("Mật khẩu", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = BadmiTextPrimary)
            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    passwordTouched = true
                    errorMsg = null
                },
                placeholder = { Text("Tối thiểu 6 ký tự") },
                isError = passwordTouched && password.length < 6,
                visualTransformation = if (regPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { regPasswordVisible = !regPasswordVisible }) {
                        Icon(
                            imageVector = if (regPasswordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = "Hiện/Ẩn mật khẩu",
                            tint = BadmiTextMuted
                        )
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { regFocusManager.clearFocus() }),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .bringIntoViewRequester(regPasswordBringIntoView)
                    .onFocusEvent { st ->
                        if (st.isFocused) {
                            scope.launch {
                                delay(260)
                                regPasswordBringIntoView.bringIntoView()
                            }
                        }
                    },
                shape = RoundedCornerShape(14.dp)
            )
            if (passwordTouched && password.length < 6) {
                Text("Mật khẩu phải từ 6 ký tự trở lên", color = BadmiDanger, fontSize = 11.sp, modifier = Modifier.padding(start = 4.dp))
            }

            if (errorMsg != null) {
                Surface(
                    color = BadmiDangerLight,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMsg!!,
                        color = BadmiDanger,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            BadmiButton(
                text = if (isLoading) "Đang tạo tài khoản..." else "Đăng ký & Nhận mã OTP →",
                enabled = !isLoading,
                onClick = {
                    nameTouched = true
                    emailTouched = true
                    phoneTouched = true
                    passwordTouched = true
                    val validPhone = phone.trim().replace(" ", "").matches(Regex("^0\\d{9}$"))
                    if (fullName.trim().length < 2 || emailInvalid || !validPhone || password.length < 6) {
                        errorMsg = "Vui lòng hoàn thành đầy đủ thông tin hợp lệ ở các ô được đánh dấu."
                        return@BadmiButton
                    }
                    isLoading = true
                    errorMsg = null
                    scope.launch {
                        BadmiData.registerWithGmail(fullName, email, phone, password)
                            .onSuccess {
                                isLoading = false
                                onNavigateToOtp()
                            }
                            .onFailure { err ->
                                isLoading = false
                                errorMsg = err.message
                            }
                    }
                }
            )
        }
    }
}

@Composable
fun OtpScreen(
    onVerifySuccess: () -> Unit,
    onBackClick: () -> Unit
) {
    val user = BadmiData.sampleUser
    val isEmailFlow = user.authProvider == "email" || user.authProvider == "google"
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var countdown by remember { mutableIntStateOf(45) }
    var isChecking by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }

    // 6-digit Email OTP or 4-digit Phone OTP
    var emailOtpInput by remember { mutableStateOf("") }
    val activeEmailOtp = BadmiData.currentEmailOtp
    var otpCode by remember { mutableStateOf("") }
    val activeOtp = BadmiData.currentOtpCode

    LaunchedEffect(isEmailFlow, activeEmailOtp) {
        if (isEmailFlow && activeEmailOtp.isBlank()) {
            BadmiData.resendEmailOtp()
        }
    }

    LaunchedEffect(countdown) {
        if (countdown > 0) {
            delay(1000L)
            countdown--
        }
    }

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = if (isEmailFlow) "Xác thực địa chỉ Gmail" else stringResource(R.string.auth_otp_title),
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isEmailFlow) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .background(BadmiPrimaryLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MarkEmailRead,
                        contentDescription = null,
                        tint = BadmiPrimary,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Nhập mã OTP 6 số xác thực Gmail",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Mã xác thực 6 số đã được cấp cho tài khoản ${user.email} (lưu bảo mật trên Cloud Firestore, hiệu lực 5 phút).",
                    fontSize = 13.sp,
                    color = BadmiTextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Instant In-App Gmail OTP Card (avoids broken dynamic link issues on Spark plan)
                if (activeEmailOtp.isNotBlank()) {
                    Surface(
                        color = BadmiMintSoft,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, BadmiPrimary, RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Mã OTP cho ${user.email}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BadmiTextAccent
                                )
                                Text(
                                    text = "Mã xác nhận của bạn: $activeEmailOtp",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BadmiTextPrimary
                                )
                            }
                            BadmiCompactOutlinedButton(
                                text = "Điền nhanh",
                                onClick = {
                                    emailOtpInput = activeEmailOtp
                                    statusMsg = null
                                },
                                borderColor = BadmiPrimary.copy(alpha = 0.4f),
                                contentColor = BadmiPrimaryText,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // 6-digit OTP boxes
                BasicTextField(
                    value = emailOtpInput,
                    onValueChange = { input ->
                        emailOtpInput = input.filter { it.isDigit() }.take(6)
                        statusMsg = null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    decorationBox = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (index in 0 until 6) {
                                val digit = emailOtpInput.getOrNull(index)?.toString() ?: ""
                                val isFocused = emailOtpInput.length == index
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 52.dp)
                                        .background(BadmiSurface, RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isFocused || digit.isNotEmpty()) 1.8.dp else 1.dp,
                                            color = if (isFocused || digit.isNotEmpty()) BadmiPrimary else BadmiBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = digit,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BadmiTextAccent
                                    )
                                }
                            }
                        }
                    }
                )

                if (statusMsg != null) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        color = if (isError) BadmiDangerLight else BadmiMintSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMsg!!,
                            color = if (isError) BadmiDanger else BadmiTextAccent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                BadmiButton(
                    text = if (isChecking) "Đang xác thực..." else "Xác nhận mã OTP →",
                    enabled = emailOtpInput.length == 6 && !isChecking,
                    onClick = {
                        isChecking = true
                        statusMsg = null
                        scope.launch {
                            BadmiData.verifyEmailOtp(emailOtpInput)
                                .onSuccess {
                                    isChecking = false
                                    Toast.makeText(context, "Xác thực tài khoản Gmail thành công!", Toast.LENGTH_SHORT).show()
                                    onVerifySuccess()
                                }
                                .onFailure { err ->
                                    isChecking = false
                                    isError = true
                                    statusMsg = err.message
                                }
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                if (countdown > 0) {
                    Text(
                        text = "Gửi lại mã OTP sau ${countdown}s",
                        fontSize = 12.sp,
                        color = BadmiTextMuted
                    )
                } else {
                    BadmiOutlinedButton(
                        text = "Gửi lại mã OTP mới",
                        onClick = {
                            scope.launch {
                                BadmiData.resendEmailOtp()
                                    .onSuccess { newCode ->
                                        isError = false
                                        emailOtpInput = ""
                                        statusMsg = "Đã cấp mã OTP mới ($newCode) cho ${user.email}."
                                        countdown = 45
                                    }
                                    .onFailure { err ->
                                        isError = true
                                        statusMsg = err.message
                                    }
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
                BadmiCompactOutlinedButton(
                    text = "Xác thực sau, tiếp tục vào ứng dụng",
                    onClick = onVerifySuccess,
                    borderColor = BadmiBorder,
                    contentColor = BadmiTextSecondary,
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)
                )
            } else {
                // Fallback OTP flow for Phone registration
                Text(
                    text = "Nhập 4 chữ số xác nhận",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = BadmiTextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Mã xác thực tạm thời cho chế độ SĐT: $activeOtp",
                    fontSize = 13.sp,
                    color = BadmiPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(22.dp))

                BasicTextField(
                    value = otpCode,
                    onValueChange = { input ->
                        otpCode = input.filter { it.isDigit() }.take(4)
                        statusMsg = null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    decorationBox = {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            for (index in 0 until 4) {
                                val digit = otpCode.getOrNull(index)?.toString() ?: ""
                                val isFocused = otpCode.length == index
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(BadmiSurface, RoundedCornerShape(12.dp))
                                        .border(
                                            width = if (isFocused || digit.isNotEmpty()) 1.8.dp else 1.dp,
                                            color = if (isFocused || digit.isNotEmpty()) BadmiPrimary else BadmiBorder,
                                            shape = RoundedCornerShape(12.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = digit,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BadmiTextAccent
                                    )
                                }
                            }
                        }
                    }
                )

                if (statusMsg != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(statusMsg!!, color = BadmiDanger, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(24.dp))
                BadmiButton(
                    text = "Xác nhận hoàn tất",
                    enabled = otpCode.length == 4,
                    onClick = {
                        BadmiData.verifyOtp(otpCode)
                            .onSuccess { onVerifySuccess() }
                            .onFailure { statusMsg = it.message }
                    }
                )
            }
        }
    }
}

@Composable
fun SkillAssessmentScreen(
    onComplete: () -> Unit
) {
    var selectedLevel by remember { mutableStateOf("Trung bình khá (B+)") }
    val levels = listOf(
        Pair("Mới làm quen", "Mới chơi dưới 6 tháng, đang rèn cầm vợt và đánh đều"),
        Pair("Trung bình", "Đã nắm rõ luật, phát cầu chuẩn, giao lưu thoải mái"),
        Pair("Trung bình khá (B+)", "Đập cầu uy lực, bộ chân di chuyển linh hoạt, đánh chiến thuật"),
        Pair("Bán chuyên / Thi đấu", "Từng tham gia các giải phong trào, thể lực bền bỉ")
    )

    Scaffold(
        topBar = {
            BadmiTopBar(
                title = "Khảo sát trình độ",
                showBack = false
            )
        },
        bottomBar = {
            Surface(
                color = BadmiSurface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    BadmiButton(
                        text = "Vào ứng dụng ngay",
                        onClick = {
                            BadmiData.completeOnboarding(selectedLevel)
                            onComplete()
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(BadmiBackground)
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Bạn tự đánh giá mình ở trình độ nào?",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = BadmiTextPrimary
            )
            Text(
                text = "Giúp BadmiSpot gợi ý kèo đấu và đối thủ vừa tầm nhất cho bạn.",
                fontSize = 13.sp,
                color = BadmiTextSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            levels.forEach { (level, desc) ->
                val isSelected = selectedLevel == level
                BadmiCard(
                    onClick = { selectedLevel = level },
                    isSelected = isSelected
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = isSelected,
                            onClick = { selectedLevel = level },
                            colors = RadioButtonDefaults.colors(selectedColor = BadmiPrimary)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = level,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = BadmiTextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = desc,
                                fontSize = 12.sp,
                                color = BadmiTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

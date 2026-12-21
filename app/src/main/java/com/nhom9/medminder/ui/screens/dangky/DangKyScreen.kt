package com.nhom9.medminder.ui.screens.dangky

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.entity.VaiTroConst
import com.nhom9.medminder.ui.screens.dangnhap.AuthViewModel
import com.nhom9.medminder.ui.theme.*

/**
 * Màn hình "Tạo tài khoản": cho phép người dùng đăng ký tài khoản MedMinder mới
 * (lưu trong CSDL cục bộ Room). Sau khi đăng ký thành công sẽ tự động đăng nhập.
 */
@Composable
fun DangKyScreen(
    onDangKyThanhCong: (vaiTro: String) -> Unit,
    onQuayLaiDangNhap: () -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    var hoTen by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var matKhau by remember { mutableStateOf("") }
    var xacNhanMatKhau by remember { mutableStateOf("") }

    var loiEmail by remember { mutableStateOf<String?>(null) }
    var loiMatKhau by remember { mutableStateOf<String?>(null) }
    var loiXacNhan by remember { mutableStateOf<String?>(null) }
    var loi by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Tạo tài khoản", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onQuayLaiDangNhap) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgApp)
            )
        },
        containerColor = BgApp
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Tạo tài khoản để lưu thuốc, lịch nhắc và mời người thân theo dõi.",
                color = Muted
            )

            OutlinedTextField(
                value = hoTen,
                onValueChange = {
                    hoTen = it
                    loi = null
                },
                label = { Text("Họ và tên") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = email,
                onValueChange = { input ->
                    email = input
                    loi = null

                    val emailDaNhap = input.trim()
                    loiEmail = when {
                        emailDaNhap.isBlank() -> null
                        !android.util.Patterns.EMAIL_ADDRESS
                            .matcher(emailDaNhap).matches() ||
                                !emailDaNhap.endsWith("@gmail.com", ignoreCase = true) ->
                            "Nhập Gmail hợp lệ, ví dụ ten@gmail.com"
                        else -> null
                    }
                },
                label = { Text("Email") },
                singleLine = true,
                isError = loiEmail != null,
                supportingText = {
                    loiEmail?.let { Text(it) }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = matKhau,
                onValueChange = { input ->
                    matKhau = input
                    loi = null
                    loiMatKhau = when {
                        input.isBlank() -> null
                        input.length < 6 -> "Mật khẩu cần có ít nhất 6 ký tự"
                        else -> null
                    }
                    loiXacNhan = if (
                        xacNhanMatKhau.isNotBlank() &&
                        xacNhanMatKhau != input
                    ) {
                        "Mật khẩu xác nhận chưa khớp"
                    } else {
                        null
                    }
                },
                label = { Text("Mật khẩu (tối thiểu 6 ký tự)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                isError = loiMatKhau != null,
                supportingText = {
                    loiMatKhau?.let { Text(it) }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = xacNhanMatKhau,
                onValueChange = { input ->
                    xacNhanMatKhau = input
                    loi = null
                    loiXacNhan = when {
                        input.isBlank() -> null
                        input != matKhau -> "Mật khẩu xác nhận chưa khớp"
                        else -> null
                    }
                },
                label = { Text("Xác nhận mật khẩu") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                isError = loiXacNhan != null,
                supportingText = {
                    loiXacNhan?.let { Text(it) }
                },
                modifier = Modifier.fillMaxWidth()
            )

            loi?.let {
                Text(it, color = Rose, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val emailDaNhap = email.trim()

                    loiEmail = when {
                        emailDaNhap.isBlank() -> "Vui lòng nhập Gmail"
                        !android.util.Patterns.EMAIL_ADDRESS
                            .matcher(emailDaNhap).matches() ||
                                !emailDaNhap.endsWith("@gmail.com", ignoreCase = true) ->
                            "Nhập Gmail hợp lệ, ví dụ ten@gmail.com"
                        else -> null
                    }

                    loiMatKhau = when {
                        matKhau.isBlank() -> "Vui lòng nhập mật khẩu"
                        matKhau.length < 6 -> "Mật khẩu cần có ít nhất 6 ký tự"
                        else -> null
                    }

                    loiXacNhan = when {
                        xacNhanMatKhau.isBlank() -> "Vui lòng xác nhận mật khẩu"
                        xacNhanMatKhau != matKhau -> "Mật khẩu xác nhận chưa khớp"
                        else -> null
                    }

                    if (hoTen.isBlank()) {
                        loi = "Vui lòng nhập họ và tên"
                    } else if (
                        loiEmail == null &&
                        loiMatKhau == null &&
                        loiXacNhan == null
                    ) {
                        viewModel.dangKy(
                            hoTen = hoTen,
                            email = emailDaNhap,
                            matKhau = matKhau,
                            xacNhanMatKhau = xacNhanMatKhau,
                            vaiTroChon = VaiTroConst.BENH_NHAN,
                            onThanhCong = onDangKyThanhCong,
                            onLoi = { thongDiep -> loi = thongDiep }
                        )
                    }
                },
                enabled = !viewModel.dangXuLy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) {
                Text(
                    if (viewModel.dangXuLy) "Đang tạo tài khoản..."
                    else "Đăng ký"
                )
            }

            TextButton(
                onClick = onQuayLaiDangNhap,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Đã có tài khoản? Đăng nhập")
            }
        }
    }
}
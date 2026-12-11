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
            Modifier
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
                onValueChange = { hoTen = it; loi = null },
                label = { Text("Họ và tên") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; loi = null },
                label = { Text("Email") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = matKhau,
                onValueChange = { matKhau = it; loi = null },
                label = { Text("Mật khẩu (tối thiểu 6 ký tự)") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = xacNhanMatKhau,
                onValueChange = { xacNhanMatKhau = it; loi = null },
                label = { Text("Xác nhận mật khẩu") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            if (loi != null) {
                Text(loi!!, color = Rose, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    viewModel.dangKy(
                        hoTen = hoTen,
                        email = email,
                        matKhau = matKhau,
                        xacNhanMatKhau = xacNhanMatKhau,
                        vaiTroChon = VaiTroConst.BENH_NHAN,
                        onThanhCong = onDangKyThanhCong,
                        onLoi = { thongDiep -> loi = thongDiep }
                    )
                },
                enabled = !viewModel.dangXuLy,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) { Text(if (viewModel.dangXuLy) "Đang tạo tài khoản..." else "Đăng ký") }

            TextButton(onClick = onQuayLaiDangNhap, modifier = Modifier.fillMaxWidth()) {
                Text("Đã có tài khoản? Đăng nhập")
            }
        }
    }
}

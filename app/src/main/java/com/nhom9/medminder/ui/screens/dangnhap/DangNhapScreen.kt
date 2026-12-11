package com.nhom9.medminder.ui.screens.dangnhap

import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.session.SinhTracPrefs
import com.nhom9.medminder.util.SinhTracHelper
import com.nhom9.medminder.ui.theme.*

/**
 * Màn hình đăng nhập: đăng nhập bằng tài khoản đã đăng ký (CSDL cục bộ Room),
 * có lối vào Đăng ký tài khoản mới, và nút "Dùng thử" để vào thẳng Trang chủ
 * với 1 người dùng cục bộ mặc định, phục vụ demo khi bảo vệ.
 */
@Composable
fun DangNhapScreen(
    onDangNhapThanhCong: (vaiTro: String) -> Unit,
    onDangKy: () -> Unit,
    viewModel: AuthViewModel = viewModel()
) {
    var email by remember { mutableStateOf("") }
    var matKhau by remember { mutableStateOf("") }
    var loi by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    // Chỉ hiện nút khi tài khoản đã bật tính năng này VÀ máy vẫn còn khuôn mặt / vân tay đăng ký.
    val coSinhTrac = remember {
        SinhTracPrefs.daBat(context) && SinhTracHelper.trangThai(context) == SinhTracHelper.TrangThai.SAN_SANG
    }
    val emailSinhTrac = remember { SinhTracPrefs.email(context) ?: "" }

    fun dangNhapBangKhuonMat() {
        val activity = SinhTracHelper.timActivity(context)
        if (activity == null) {
            loi = "Không mở được xác thực sinh trắc học."
            return
        }
        SinhTracHelper.xacThuc(
            activity = activity,
            tieuDe = "Đăng nhập MedMinder",
            moTa = "Nhìn vào camera hoặc chạm vân tay để đăng nhập $emailSinhTrac",
            onThanhCong = {
                viewModel.dangNhapSinhTrac(
                    onThanhCong = onDangNhapThanhCong,
                    onLoi = { thongDiep -> loi = thongDiep }
                )
            },
            onLoi = { thongDiep -> loi = thongDiep }
        )
    }

    // Tự mở xác thực ngay khi vào màn hình đăng nhập (người dùng vẫn có thể hủy để nhập mật khẩu).
    LaunchedEffect(Unit) { if (coSinhTrac) dangNhapBangKhuonMat() }

    Box(Modifier.fillMaxSize().background(BgApp), contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(24.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MedMinderBrandMark()
            Spacer(Modifier.height(4.dp))
            Text(
                "MedMinder",
                style = MaterialTheme.typography.headlineLarge,
                color = TealDark
            )
            Text("Nhắc uống thuốc & theo dõi sức khỏe", color = Muted)

            com.nhom9.medminder.lan.LanConfigPanel()
            Spacer(Modifier.height(12.dp))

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
                label = { Text("Mật khẩu") },
                singleLine = true,
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )

            if (loi != null) {
                Text(loi!!, color = Rose, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    viewModel.dangNhap(
                        email = email,
                        matKhau = matKhau,
                        onThanhCong = onDangNhapThanhCong,
                        onLoi = { thongDiep -> loi = thongDiep }
                    )
                },
                enabled = !viewModel.dangXuLy,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) { Text(if (viewModel.dangXuLy) "Đang xử lý..." else "Đăng nhập") }

            if (coSinhTrac) {
                OutlinedButton(
                    onClick = { dangNhapBangKhuonMat() },
                    enabled = !viewModel.dangXuLy,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Face, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Đăng nhập bằng khuôn mặt / vân tay")
                }
            }

            TextButton(onClick = onDangKy, modifier = Modifier.fillMaxWidth()) {
                Text("Chưa có tài khoản? Tạo tài khoản mới")
            }

            OutlinedButton(
                onClick = { viewModel.dungThu { onDangNhapThanhCong(com.nhom9.medminder.data.entity.VaiTroConst.BENH_NHAN) } },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) { Text("Dùng thử không cần tài khoản") }
        }
    }
}

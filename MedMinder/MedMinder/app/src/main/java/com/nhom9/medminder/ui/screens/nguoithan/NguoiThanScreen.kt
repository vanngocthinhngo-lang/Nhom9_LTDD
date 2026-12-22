package com.nhom9.medminder.ui.screens.nguoithan

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.entity.LienKetNguoiThan
import com.nhom9.medminder.ui.theme.*

/**
 * Mời người thân theo dõi: lời mời chỉ được tạo khi email nhập vào đúng với
 * một tài khoản MedMinder đã đăng ký (kiểm tra qua NguoiThanViewModel).
 *
 * Màn hình này cũng hiển thị các lời mời mà TÀI KHOẢN KHÁC đã gửi TỚI tài khoản đang
 * đăng nhập: nếu bạn đăng xuất rồi đăng nhập đúng bằng tài khoản được mời, lời mời sẽ
 * hiện ở khu vực "Lời mời đang chờ bạn xác nhận" phía trên, kèm nút Chấp nhận / Từ chối.
 */
@Composable
fun NguoiThanScreen(
    onQuayLai: () -> Unit,
    onXemLichSuBenhNhan: (Int) -> Unit = {},
    viewModel: NguoiThanViewModel = viewModel()
) {
    val lanContext = androidx.compose.ui.platform.LocalContext.current
    if (com.nhom9.medminder.lan.LanApi.enabled(lanContext)) {
        com.nhom9.medminder.lan.LanFamilyScreen(onQuayLai)
        return
    }
    var emailNguoiThan by remember { mutableStateOf("") }
    var thongBao by remember { mutableStateOf<String?>(null) }
    var thongBaoLaLoi by remember { mutableStateOf(false) }
    val danhSachMoi by viewModel.danhSachMoi.collectAsState()
    val loiMoiChoToi by viewModel.loiMoiChoToi.collectAsState()
    val benhNhanDangTheoDoi by viewModel.benhNhanDangTheoDoi.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Người thân theo dõi", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onQuayLai) {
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
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // --- Lời mời người khác gửi tới tài khoản đang đăng nhập ---
            if (loiMoiChoToi.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.MailOutline, contentDescription = null, tint = Amber)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Lời mời đang chờ bạn xác nhận (${loiMoiChoToi.size})",
                        fontWeight = FontWeight.Bold
                    )
                }
                loiMoiChoToi.forEach { loiMoi ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(
                                "${loiMoi.hoTenNguoiMoi} muốn mời bạn theo dõi lịch uống thuốc",
                                fontWeight = FontWeight.Medium
                            )
                            Text(loiMoi.emailNguoiMoi, color = Muted, style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { viewModel.phanHoiLoiMoi(loiMoi.lienKetId, dongY = true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = Teal)
                                ) { Text("Chấp nhận") }
                                OutlinedButton(
                                    onClick = { viewModel.phanHoiLoiMoi(loiMoi.lienKetId, dongY = false) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose)
                                ) { Text("Từ chối") }
                            }
                        }
                    }
                }
                HorizontalDivider()
            }

            // --- Các bệnh nhân đang theo dõi (lời mời đã được chấp nhận) ---
            if (benhNhanDangTheoDoi.isNotEmpty()) {
                Text("Bệnh nhân bạn đang theo dõi", fontWeight = FontWeight.Bold)
                benhNhanDangTheoDoi.forEach { benhNhan ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable { onXemLichSuBenhNhan(benhNhan.id) }
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(benhNhan.hoTen, fontWeight = FontWeight.Medium)
                                Text(benhNhan.email, color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                            Text("Xem lịch sử", color = Teal, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                HorizontalDivider()
            }

            Text(
                "Mời người thân ĐÃ CÓ tài khoản MedMinder để họ nhận cảnh báo khi bạn bỏ lỡ liều thuốc.",
                color = Muted
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = emailNguoiThan,
                    onValueChange = { emailNguoiThan = it; thongBao = null },
                    label = { Text("Email người thân") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        viewModel.moiTheoDoi(emailNguoiThan) { thanhCong, thongDiep ->
                            thongBao = thongDiep
                            thongBaoLaLoi = !thanhCong
                            if (thanhCong) emailNguoiThan = ""
                        }
                    },
                    enabled = !viewModel.dangXuLy,
                    colors = ButtonDefaults.buttonColors(containerColor = Teal)
                ) { Text("Mời") }
            }

            if (thongBao != null) {
                Text(
                    thongBao!!,
                    color = if (thongBaoLaLoi) Rose else TealDark,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (danhSachMoi.isNotEmpty()) {
                Text("Người thân & lời mời", fontWeight = FontWeight.Bold)
                danhSachMoi.forEach { moi ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(moi.hoTen, fontWeight = FontWeight.Medium)
                                Text(moi.email, color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(nhanTrangThai(moi.trangThai), color = mauTrangThai(moi.trangThai))
                        }
                    }
                }
            } else {
                Text("Chưa có người thân nào được mời.", color = Muted)
            }
        }
    }
}

private fun nhanTrangThai(trangThai: String): String = when (trangThai) {
    LienKetNguoiThan.TRANG_THAI_DA_CHAP_NHAN -> "Đã chấp nhận"
    LienKetNguoiThan.TRANG_THAI_TU_CHOI -> "Đã từ chối"
    else -> "Chờ xác nhận"
}

@Composable
private fun mauTrangThai(trangThai: String) = when (trangThai) {
    LienKetNguoiThan.TRANG_THAI_DA_CHAP_NHAN -> Teal
    LienKetNguoiThan.TRANG_THAI_TU_CHOI -> Rose
    else -> Amber
}

package com.nhom9.medminder.ui.screens.caidat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.session.CaiDatPrefs
import com.nhom9.medminder.data.session.CheDoGiaoDien
import com.nhom9.medminder.data.session.SinhTracPrefs
import com.nhom9.medminder.util.SinhTracHelper
import com.nhom9.medminder.ui.theme.*

@Composable
fun CaiDatScreen(
    onNguoiThan: () -> Unit,
    onDanhSachThuoc: () -> Unit,
    onCauHinhNhac: () -> Unit,
    onThongBao: () -> Unit,
    onDangXuat: () -> Unit,
    onTroLyAi: () -> Unit = {},
    viewModel: CaiDatViewModel = viewModel()
) {
    val context = LocalContext.current
    // Đọc trực tiếp từ CaiDatPrefs (không dùng remember/mutableStateOf cục bộ nữa)
    // để giá trị được LƯU LẠI và áp dụng ngay cho cả app (đổi cỡ chữ / giao diện toàn bộ).
    val chuDoChuLon by CaiDatPrefs.chuDoChuLon.collectAsState()
    val cheDoGiaoDien by CaiDatPrefs.cheDoGiaoDien.collectAsState()
    var hienHopThoaiDangXuat by remember { mutableStateOf(false) }
    var hienSuaHoSo by remember { mutableStateOf(false) }
    var hienDoiMatKhau by remember { mutableStateOf(false) }

    val nguoiDung by viewModel.nguoiDungHienTai.collectAsState()
    val soLoiMoiDangCho by viewModel.soLoiMoiDangCho.collectAsState()
    val soThongBaoChuaXem by viewModel.soThongBaoChuaXem.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cá nhân & Cài đặt", fontWeight = FontWeight.Bold) },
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
                .verticalScroll(rememberScrollState())
        ) {

            // --- Thẻ thông tin tài khoản ---
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).background(TealSoft, RoundedCornerShape(24.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = TealDark)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(nguoiDung?.hoTen ?: "Người dùng", fontWeight = FontWeight.Bold)
                        Text(nguoiDung?.email ?: "", color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Text("Giao diện", fontWeight = FontWeight.Bold, color = Muted, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ChonGiaoDien("Hệ thống", cheDoGiaoDien == CheDoGiaoDien.HE_THONG) {
                    CaiDatPrefs.datCheDoGiaoDien(context, CheDoGiaoDien.HE_THONG)
                }
                ChonGiaoDien("Sáng", cheDoGiaoDien == CheDoGiaoDien.SANG) {
                    CaiDatPrefs.datCheDoGiaoDien(context, CheDoGiaoDien.SANG)
                }
                ChonGiaoDien("Tối", cheDoGiaoDien == CheDoGiaoDien.TOI) {
                    CaiDatPrefs.datCheDoGiaoDien(context, CheDoGiaoDien.TOI)
                }
            }

            Spacer(Modifier.height(8.dp))

            HangCaiDat(tieuDe = "Chế độ chữ lớn", moTa = "Phù hợp người cao tuổi") {
                Switch(
                    checked = chuDoChuLon,
                    onCheckedChange = { batTat -> CaiDatPrefs.datChuDoChuLon(context, batTat) }
                )
            }

            Spacer(Modifier.height(8.dp))

            // --- Đăng nhập bằng khuôn mặt / vân tay ---
            // Không áp dụng cho tài khoản dùng thử (không có mật khẩu).
            val laTaiKhoanThat = nguoiDung != null && nguoiDung?.email != "demo@medminder.vn"
            if (laTaiKhoanThat) {
                var dangBat by remember(nguoiDung?.id) {
                    mutableStateOf(SinhTracPrefs.nguoiDungId(context) == nguoiDung?.id)
                }
                HangCaiDat(
                    tieuDe = "Đăng nhập bằng khuôn mặt / vân tay",
                    moTa = if (dangBat) "Đang bật cho ${nguoiDung?.email}" else "Dùng sinh trắc học đã đăng ký trên điện thoại"
                ) {
                    Switch(
                        checked = dangBat,
                        onCheckedChange = { muonBat ->
                            if (!muonBat) {
                                SinhTracPrefs.tat(context)
                                dangBat = false
                            } else {
                                val tt = SinhTracHelper.trangThai(context)
                                val activity = SinhTracHelper.timActivity(context)
                                if (tt != SinhTracHelper.TrangThai.SAN_SANG || activity == null) {
                                    android.widget.Toast.makeText(
                                        context,
                                        tt.thongDiep.ifBlank { "Không mở được xác thực sinh trắc học." },
                                        android.widget.Toast.LENGTH_LONG
                                    ).show()
                                } else {
                                    // Phải xác thực thành công 1 lần thì mới được bật.
                                    SinhTracHelper.xacThuc(
                                        activity = activity,
                                        tieuDe = "Bật đăng nhập nhanh",
                                        moTa = "Xác thực để dùng khuôn mặt / vân tay đăng nhập MedMinder",
                                        onThanhCong = {
                                            nguoiDung?.let { SinhTracPrefs.bat(context, it.id, it.email) }
                                            com.nhom9.medminder.lan.LanApi.saoLuuChoSinhTrac(context)
                                            dangBat = true
                                        },
                                        onLoi = { tb ->
                                            android.widget.Toast.makeText(context, tb, android.widget.Toast.LENGTH_LONG).show()
                                        }
                                    )
                                }
                            }
                        }
                    )
                }
                Spacer(Modifier.height(8.dp))
            }

            HangDieuHuong(tieuDe = "Chỉnh sửa hồ sơ", onClick = { hienSuaHoSo = true })
            HangDieuHuong(tieuDe = "Đổi mật khẩu", onClick = { hienDoiMatKhau = true })
            HangDieuHuong(tieuDe = "Trợ lý AI (hỏi đáp, phân tích sức khỏe)", onClick = onTroLyAi)
            HangDieuHuong(tieuDe = "Thông báo", onClick = onThongBao, soLuongMoi = soThongBaoChuaXem)
            HangDieuHuong(tieuDe = "Cấu hình nhắc & thông báo", onClick = onCauHinhNhac)
            HangDieuHuong(tieuDe = "Quản lý thuốc đã lưu (sửa / xóa)", onClick = onDanhSachThuoc)
            HangDieuHuong(
                tieuDe = "Quản lý người thân theo dõi",
                onClick = onNguoiThan,
                soLuongMoi = soLoiMoiDangCho
            )

            Spacer(Modifier.height(24.dp))

            OutlinedButton(
                onClick = { hienHopThoaiDangXuat = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Rose)
            ) {
                Icon(Icons.Default.Logout, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Đăng xuất")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (hienSuaHoSo) {
        var hoTen by remember { mutableStateOf(nguoiDung?.hoTen ?: "") }
        var loi by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { hienSuaHoSo = false },
            title = { Text("Chỉnh sửa hồ sơ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hoTen,
                        onValueChange = { hoTen = it; loi = null },
                        label = { Text("Họ và tên") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Email: ${nguoiDung?.email ?: ""}", color = Muted, style = MaterialTheme.typography.bodySmall)
                    loi?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.capNhatHoTen(hoTen) { thanhCong, thongDiep ->
                        if (thanhCong) {
                            hienSuaHoSo = false
                            android.widget.Toast.makeText(context, thongDiep, android.widget.Toast.LENGTH_SHORT).show()
                        } else loi = thongDiep
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { hienSuaHoSo = false }) { Text("Hủy") } }
        )
    }

    if (hienDoiMatKhau) {
        var matKhauCu by remember { mutableStateOf("") }
        var matKhauMoi by remember { mutableStateOf("") }
        var xacNhan by remember { mutableStateOf("") }
        var loi by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { hienDoiMatKhau = false },
            title = { Text("Đổi mật khẩu") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = matKhauCu,
                        onValueChange = { matKhauCu = it; loi = null },
                        label = { Text("Mật khẩu hiện tại") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = matKhauMoi,
                        onValueChange = { matKhauMoi = it; loi = null },
                        label = { Text("Mật khẩu mới (tối thiểu 6 ký tự)") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = xacNhan,
                        onValueChange = { xacNhan = it; loi = null },
                        label = { Text("Xác nhận mật khẩu mới") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    loi?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.doiMatKhau(matKhauCu, matKhauMoi, xacNhan) { thanhCong, thongDiep ->
                        if (thanhCong) {
                            hienDoiMatKhau = false
                            android.widget.Toast.makeText(context, thongDiep, android.widget.Toast.LENGTH_SHORT).show()
                        } else loi = thongDiep
                    }
                }) { Text("Đổi mật khẩu") }
            },
            dismissButton = { TextButton(onClick = { hienDoiMatKhau = false }) { Text("Hủy") } }
        )
    }

    if (hienHopThoaiDangXuat) {
        AlertDialog(
            onDismissRequest = { hienHopThoaiDangXuat = false },
            title = { Text("Đăng xuất") },
            text = { Text("Bạn có chắc muốn đăng xuất khỏi tài khoản này?") },
            confirmButton = {
                TextButton(onClick = {
                    hienHopThoaiDangXuat = false
                    viewModel.dangXuat()
                    onDangXuat()
                }) { Text("Đăng xuất", color = Rose) }
            },
            dismissButton = {
                TextButton(onClick = { hienHopThoaiDangXuat = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun ChonGiaoDien(nhan: String, dangChon: Boolean, onClick: () -> Unit) {
    FilterChip(selected = dangChon, onClick = onClick, label = { Text(nhan) })
}

@Composable
private fun HangCaiDat(tieuDe: String, moTa: String?, control: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(tieuDe, fontWeight = FontWeight.Medium)
            if (moTa != null) Text(moTa, color = Muted, style = MaterialTheme.typography.bodyMedium)
        }
        control()
    }
}

@Composable
private fun HangDieuHuong(tieuDe: String, onClick: () -> Unit, soLuongMoi: Int = 0) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tieuDe, fontWeight = FontWeight.Medium)
            if (soLuongMoi > 0) {
                Spacer(Modifier.width(8.dp))
                Badge(containerColor = Rose) { Text("$soLuongMoi") }
            }
        }
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Muted)
    }
}

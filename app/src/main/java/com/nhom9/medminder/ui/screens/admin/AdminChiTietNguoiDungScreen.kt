package com.nhom9.medminder.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.VaiTroConst
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.dao.LienKetKemTen
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.data.entity.LienKetNguoiThan
import com.nhom9.medminder.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun dinhDangNgay(ms: Long): String =
    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("vi", "VN")).format(Date(ms))

@Composable
fun AdminChiTietNguoiDungScreen(
    onQuayLai: () -> Unit,
    viewModel: AdminChiTietNguoiDungViewModel = viewModel()
) {
    val nd by viewModel.nguoiDung.collectAsState()
    val thuoc by viewModel.danhSachThuoc.collectAsState()
    val thongKe by viewModel.thongKe.collectAsState()
    val chiSo by viewModel.chiSoGanDay.collectAsState()
    val nguoiThan by viewModel.nguoiThan.collectAsState()
    val benhNhan by viewModel.benhNhanTheoDoi.collectAsState()
    val lichSu by viewModel.lichSuGanDay.collectAsState()
    val context = LocalContext.current
    var hienDatLaiMatKhau by remember { mutableStateOf(false) }
    var hienXoaTaiKhoan by remember { mutableStateOf(false) }

    // Màu thương hiệu là getter @Composable -> đọc ở đây
    val mauTeal = Teal
    val mauAmber = Amber
    val mauRose = Rose

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chi tiết người dùng", fontWeight = FontWeight.Bold) },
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
        val hienTai = nd
        if (hienTai == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Không tìm thấy người dùng", color = Muted)
            }
            return@Scaffold
        }
        val nguoiDung = hienTai.nguoiDung
        val laChinhMinh = nguoiDung.id == viewModel.idAdminHienTai

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- Thông tin tài khoản ---
            item {
                TheNoiDung("Thông tin tài khoản") {
                    Text(nguoiDung.hoTen + if (laChinhMinh) " (bạn)" else "", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Dong("Email", nguoiDung.email)
                    Dong("Vai trò", tenHienThiVaiTro(hienTai.tenVaiTro))
                    Dong("Ngày tạo", dinhDangNgay(nguoiDung.ngayTao))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Trạng thái", color = Muted, style = MaterialTheme.typography.bodySmall)
                            Text(
                                if (nguoiDung.biKhoa) "Đã khóa" else "Đang hoạt động",
                                color = if (nguoiDung.biKhoa) mauRose else mauTeal,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!laChinhMinh) {
                            Switch(checked = !nguoiDung.biKhoa, onCheckedChange = { viewModel.doiKhoa() })
                        }
                    }
                    if (viewModel.coTheDoiVaiTro()) {
                        Spacer(Modifier.height(8.dp))
                        Text("Đổi vai trò", color = Muted, style = MaterialTheme.typography.bodySmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = hienTai.tenVaiTro == VaiTroConst.BENH_NHAN,
                                onClick = {
                                    viewModel.doiVaiTro(VaiTroConst.BENH_NHAN) {
                                        android.widget.Toast.makeText(context, "Đã đổi thành Bệnh nhân", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                },
                                label = { Text("Bệnh nhân") }
                            )
                            FilterChip(
                                selected = hienTai.tenVaiTro == VaiTroConst.NGUOI_THAN,
                                onClick = {
                                    viewModel.doiVaiTro(VaiTroConst.NGUOI_THAN) {
                                        android.widget.Toast.makeText(context, "Đã đổi thành Người thân", android.widget.Toast.LENGTH_SHORT).show()
                                    }
                                },
                                label = { Text("Người thân") }
                            )
                        }
                    }
                    if (!laChinhMinh) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { hienDatLaiMatKhau = true },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Đặt lại mật khẩu") }
                    }
                    if (viewModel.coTheXoa()) {
                        OutlinedButton(
                            onClick = { hienXoaTaiKhoan = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = mauRose)
                        ) { Text("Xóa tài khoản") }
                    }
                }
            }

            // --- Thống kê tuân thủ ---
            item {
                TheNoiDung("Thống kê uống thuốc") {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        SoLieu("${thuoc.size}", "Loại thuốc", mauTeal)
                        SoLieu("${thongKe.daUong}", "Đã uống", mauTeal)
                        SoLieu("${thongKe.boQua}", "Bỏ qua", mauAmber)
                        SoLieu("${thongKe.boLo}", "Bỏ lỡ", mauRose)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Tỉ lệ tuân thủ: ${thongKe.tyLeTuanThu}% (${thongKe.daUong}/${thongKe.tong} lượt)", color = Muted)
                    LinearProgressIndicator(
                        progress = { thongKe.tyLeTuanThu / 100f },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        color = mauTeal
                    )
                }
            }

            // --- Lịch sử uống thuốc gần đây ---
            item {
                TheNoiDung("Lịch sử uống thuốc gần đây") {
                    if (lichSu.isEmpty()) Text("Chưa có lượt nào", color = Muted)
                    lichSu.take(15).forEach { ls ->
                        Row(
                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text("${ls.tenThuoc} – ${ls.lieuLuong}", fontWeight = FontWeight.Medium)
                                Text(dinhDangNgay(ls.lichSu.thoiGianHen), color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                tenTrangThai(ls.lichSu.trangThai),
                                color = mauTrangThai(ls.lichSu.trangThai),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    if (lichSu.size > 15) {
                        Text("… và ${lichSu.size - 15} lượt cũ hơn", color = Muted, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            // --- Danh sách thuốc ---
            item {
                TheNoiDung("Danh sách thuốc (${thuoc.size})") {
                    if (thuoc.isEmpty()) Text("Chưa có thuốc nào", color = Muted)
                    thuoc.forEach { t ->
                        Column(Modifier.padding(vertical = 4.dp)) {
                            Text(t.tenThuoc, fontWeight = FontWeight.Bold)
                            Text(
                                t.lieuLuong + (t.ghiChu?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                                color = Muted, style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // --- Chỉ số sức khỏe gần đây ---
            item {
                TheNoiDung("Chỉ số sức khỏe gần đây") {
                    if (chiSo.isEmpty()) Text("Chưa có chỉ số nào", color = Muted)
                    chiSo.forEach { cs ->
                        Dong(tenChiSo(cs.loaiChiSo), giaTriChiSo(cs) + "  ·  " + dinhDangNgay(cs.thoiGianDo))
                    }
                }
            }

            // --- Liên kết người thân ---
            item {
                TheNoiDung("Liên kết người thân") {
                    if (nguoiThan.isEmpty() && benhNhan.isEmpty()) Text("Chưa có liên kết nào", color = Muted)
                    if (nguoiThan.isNotEmpty()) {
                        Text("Người thân đã mời", fontWeight = FontWeight.Bold)
                        nguoiThan.forEach { LienKetDong(it) }
                    }
                    if (benhNhan.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text("Đang theo dõi bệnh nhân", fontWeight = FontWeight.Bold)
                        benhNhan.forEach { LienKetDong(it) }
                    }
                }
            }
        }
    }

    if (hienDatLaiMatKhau) {
        AlertDialog(
            onDismissRequest = { hienDatLaiMatKhau = false },
            title = { Text("Đặt lại mật khẩu") },
            text = {
                Text("Mật khẩu của tài khoản này sẽ được đặt về \"${MedMinderApp.MAT_KHAU_DAT_LAI}\". Hãy báo cho người dùng và nhờ họ đổi lại sau khi đăng nhập.")
            },
            confirmButton = {
                TextButton(onClick = {
                    hienDatLaiMatKhau = false
                    viewModel.datLaiMatKhau { matKhauMoi ->
                        android.widget.Toast.makeText(
                            context, "Đã đặt lại mật khẩu thành $matKhauMoi", android.widget.Toast.LENGTH_LONG
                        ).show()
                    }
                }) { Text("Đặt lại") }
            },
            dismissButton = { TextButton(onClick = { hienDatLaiMatKhau = false }) { Text("Hủy") } }
        )
    }

    if (hienXoaTaiKhoan) {
        AlertDialog(
            onDismissRequest = { hienXoaTaiKhoan = false },
            title = { Text("Xóa tài khoản") },
            text = {
                Text("Xóa vĩnh viễn tài khoản này cùng toàn bộ thuốc, lịch sử uống, chỉ số sức khỏe và thông báo của họ? Không thể hoàn tác.")
            },
            confirmButton = {
                TextButton(onClick = {
                    hienXoaTaiKhoan = false
                    viewModel.xoaTaiKhoan {
                        android.widget.Toast.makeText(context, "Đã xóa tài khoản", android.widget.Toast.LENGTH_SHORT).show()
                        onQuayLai()
                    }
                }) { Text("Xóa", color = mauRose) }
            },
            dismissButton = { TextButton(onClick = { hienXoaTaiKhoan = false }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun TheNoiDung(tieuDe: String, noiDung: @Composable ColumnScope.() -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tieuDe, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            noiDung()
        }
    }
}

@Composable
private fun Dong(nhan: String, giaTri: String) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(nhan, color = Muted)
        Spacer(Modifier.width(12.dp))
        Text(giaTri, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun SoLieu(so: String, nhan: String, mau: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(so, style = MaterialTheme.typography.headlineSmall, color = mau, fontWeight = FontWeight.Bold)
        Text(nhan, color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun LienKetDong(lk: LienKetKemTen) {
    val trangThai = when (lk.trangThai) {
        LienKetNguoiThan.TRANG_THAI_DA_CHAP_NHAN -> "Đã chấp nhận"
        LienKetNguoiThan.TRANG_THAI_TU_CHOI -> "Đã từ chối"
        else -> "Chờ xác nhận"
    }
    Column(Modifier.padding(vertical = 3.dp)) {
        Text(lk.hoTen)
        Text("${lk.email} • $trangThai", color = Muted, style = MaterialTheme.typography.bodySmall)
    }
}

private fun tenChiSo(loai: String) = when (loai) {
    ChiSoSucKhoe.HUYET_AP -> "Huyết áp"
    ChiSoSucKhoe.DUONG_HUYET -> "Đường huyết"
    ChiSoSucKhoe.CAN_NANG -> "Cân nặng"
    ChiSoSucKhoe.NHIP_TIM -> "Nhịp tim"
    else -> loai
}

private fun giaTriChiSo(cs: ChiSoSucKhoe): String {
    fun so(d: Double) = if (d % 1.0 == 0.0) d.toInt().toString() else "%.1f".format(d)
    return when (cs.loaiChiSo) {
        ChiSoSucKhoe.HUYET_AP -> "${so(cs.giaTri)}/${cs.giaTri2?.let { so(it) } ?: "?"} mmHg"
        ChiSoSucKhoe.DUONG_HUYET -> "${so(cs.giaTri)} mg/dL"
        ChiSoSucKhoe.CAN_NANG -> "${so(cs.giaTri)} kg"
        ChiSoSucKhoe.NHIP_TIM -> "${so(cs.giaTri)} bpm"
        else -> so(cs.giaTri)
    }
}

package com.nhom9.medminder.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.ui.theme.*

/**
 * Trang tổng quan cho tài khoản Admin: thống kê toàn hệ thống (bấm vào thẻ Đã uống / Bỏ qua /
 * Bỏ lỡ để xem chi tiết từng lượt của mọi người dùng), danh sách người dùng cần chú ý,
 * lối vào Quản lý người dùng và Nhật ký uống thuốc, đổi mật khẩu và đăng xuất.
 */
@Composable
fun AdminTrangChuScreen(
    onQuanLyNguoiDung: () -> Unit,
    onXemNhatKy: (trangThai: String) -> Unit,
    onXemNguoiDung: (Int) -> Unit,
    onDangXuat: () -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val tongSoNguoiDung by viewModel.tongSoNguoiDung.collectAsState()
    val soBiKhoa by viewModel.soBiKhoa.collectAsState()
    val tongSoThuoc by viewModel.tongSoThuoc.collectAsState()
    val soDaUong by viewModel.soDaUong.collectAsState()
    val soBoQua by viewModel.soBoQua.collectAsState()
    val soBoLo by viewModel.soBoLo.collectAsState()
    val canChuY by viewModel.danhSachCanChuY.collectAsState()
    val context = LocalContext.current
    var hienDoiMatKhau by remember { mutableStateOf(false) }

    val tongLuot = soDaUong + soBoQua + soBoLo
    val tyLeChung = if (tongLuot == 0) 0 else (soDaUong * 100) / tongLuot

    val mauTeal = Teal
    val mauAmber = Amber
    val mauRose = Rose

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quản trị hệ thống", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { hienDoiMatKhau = true }) {
                        Icon(Icons.Default.Lock, contentDescription = "Đổi mật khẩu")
                    }
                    IconButton(onClick = { viewModel.dangXuat(); onDangXuat() }) {
                        Icon(Icons.Default.Logout, contentDescription = "Đăng xuất")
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
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Thống kê toàn hệ thống", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TheThongKe("Người dùng", "$tongSoNguoiDung", mauTeal, Modifier.weight(1f), onQuanLyNguoiDung)
                TheThongKe("Tài khoản bị khóa", "$soBiKhoa", if (soBiKhoa > 0) mauRose else mauTeal, Modifier.weight(1f), onQuanLyNguoiDung)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TheThongKe("Loại thuốc đã lưu", "$tongSoThuoc", mauTeal, Modifier.weight(1f), null)
                TheThongKe("Tuân thủ chung", "$tyLeChung%", if (tyLeChung < 70 && tongLuot > 0) mauRose else mauTeal, Modifier.weight(1f), null)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TheThongKe("Đã uống", "$soDaUong", mauTeal, Modifier.weight(1f)) { onXemNhatKy(LichSuUong.DA_UONG) }
                TheThongKe("Bỏ qua", "$soBoQua", mauAmber, Modifier.weight(1f)) { onXemNhatKy(LichSuUong.BO_QUA) }
                TheThongKe("Bỏ lỡ", "$soBoLo", mauRose, Modifier.weight(1f)) { onXemNhatKy(LichSuUong.BO_LO) }
            }
            Text("Bấm vào Đã uống / Bỏ qua / Bỏ lỡ để xem ai đã uống, ai bỏ qua, ai bỏ lỡ.", color = Muted, style = MaterialTheme.typography.bodySmall)

            // --- Người dùng cần chú ý ---
            Text("Người dùng cần chú ý (bỏ lỡ nhiều liều)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(Modifier.fillMaxWidth().padding(8.dp)) {
                    if (canChuY.isEmpty()) {
                        Text("Chưa có người dùng nào bỏ lỡ liều.", color = Muted, modifier = Modifier.padding(8.dp))
                    }
                    canChuY.forEach { (nd, tk) ->
                        Row(
                            Modifier.fillMaxWidth().clickable { onXemNguoiDung(nd.nguoiDung.id) }.padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(nd.nguoiDung.hoTen, fontWeight = FontWeight.Bold)
                                Text(nd.nguoiDung.email, color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Bỏ lỡ ${tk.boLo}", color = mauRose, fontWeight = FontWeight.Bold)
                                Text("Tuân thủ ${tk.tyLeTuanThu}%", color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            LoiVao(Icons.Default.Group, "Quản lý người dùng",
                "Danh sách, thống kê từng người, lọc, tạo / khóa / xóa tài khoản", onQuanLyNguoiDung)
            LoiVao(Icons.Default.History, "Nhật ký uống thuốc toàn hệ thống",
                "Xem lượt uống của mọi người, lọc theo đã uống / bỏ qua / bỏ lỡ",
                { onXemNhatKy(AdminNhatKyViewModel.LOC_TAT_CA) })
            Spacer(Modifier.height(8.dp))
        }
    }

    if (hienDoiMatKhau) {
        var matKhauCu by remember { mutableStateOf("") }
        var matKhauMoi by remember { mutableStateOf("") }
        var xacNhan by remember { mutableStateOf("") }
        var loi by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { hienDoiMatKhau = false },
            title = { Text("Đổi mật khẩu Admin") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = matKhauCu, onValueChange = { matKhauCu = it; loi = null },
                        label = { Text("Mật khẩu hiện tại") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = matKhauMoi, onValueChange = { matKhauMoi = it; loi = null },
                        label = { Text("Mật khẩu mới (tối thiểu 6 ký tự)") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = xacNhan, onValueChange = { xacNhan = it; loi = null },
                        label = { Text("Xác nhận mật khẩu mới") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                    )
                    loi?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.doiMatKhauCuaToi(matKhauCu, matKhauMoi, xacNhan) { thanhCong, thongDiep ->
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
}

@Composable
private fun TheThongKe(
    nhan: String,
    giaTri: String,
    mau: Color,
    modifier: Modifier,
    onClick: (() -> Unit)?
) {
    val noiDung: @Composable () -> Unit = {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(giaTri, style = MaterialTheme.typography.headlineSmall, color = mau, fontWeight = FontWeight.Bold)
            Text(nhan, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) { noiDung() }
    } else {
        Card(modifier = modifier, shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) { noiDung() }
    }
}

@Composable
private fun LoiVao(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tieuDe: String,
    moTa: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        onClick = onClick
    ) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Teal)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(tieuDe, fontWeight = FontWeight.Bold)
                Text(moTa, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

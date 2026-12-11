package com.nhom9.medminder.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.dao.NguoiDungKemVaiTro
import com.nhom9.medminder.data.entity.VaiTroConst
import com.nhom9.medminder.ui.theme.*

@Composable
fun AdminNguoiDungScreen(
    onQuayLai: () -> Unit,
    onXemChiTiet: (Int) -> Unit,
    viewModel: AdminViewModel = viewModel()
) {
    val danhSach by viewModel.danhSachLoc.collectAsState()
    val tuKhoa by viewModel.tuKhoa.collectAsState()
    val boLoc by viewModel.boLoc.collectAsState()
    val sapXepBoLo by viewModel.sapXepBoLoNhieu.collectAsState()
    val thongKe by viewModel.thongKeTungNguoi.collectAsState()
    val context = LocalContext.current
    var hienTaoTaiKhoan by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quản lý người dùng", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onQuayLai) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgApp)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { hienTaoTaiKhoan = true },
                containerColor = Teal,
                contentColor = SurfaceWhite,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Tạo tài khoản") }
            )
        },
        containerColor = BgApp
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = tuKhoa,
                    onValueChange = { viewModel.datTuKhoa(it) },
                    label = { Text("Tìm theo tên hoặc email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(BoLocNguoiDung.values().toList()) { loc ->
                        FilterChip(
                            selected = boLoc == loc,
                            onClick = { viewModel.datBoLoc(loc) },
                            label = { Text(loc.nhan) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = sapXepBoLo,
                            onClick = { viewModel.doiSapXepBoLo() },
                            label = { Text("Bỏ lỡ nhiều nhất") }
                        )
                    }
                }
            }
            item {
                Text("${danhSach.size} tài khoản", color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            if (danhSach.isEmpty()) {
                item { Text("Không tìm thấy người dùng nào", color = Muted) }
            }
            items(danhSach, key = { it.nguoiDung.id }) { nd ->
                HangNguoiDung(
                    nd = nd,
                    thongKe = thongKe[nd.nguoiDung.id],
                    laChinhMinh = nd.nguoiDung.id == viewModel.idAdminHienTai,
                    onDoiKhoa = { viewModel.doiKhoaTaiKhoan(nd.nguoiDung) },
                    onXemChiTiet = { onXemChiTiet(nd.nguoiDung.id) }
                )
            }
        }
    }

    if (hienTaoTaiKhoan) {
        var hoTen by remember { mutableStateOf("") }
        var email by remember { mutableStateOf("") }
        var matKhau by remember { mutableStateOf("") }
        var vaiTro by remember { mutableStateOf(VaiTroConst.BENH_NHAN) }
        var loi by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { hienTaoTaiKhoan = false },
            title = { Text("Tạo tài khoản mới") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hoTen, onValueChange = { hoTen = it; loi = null },
                        label = { Text("Họ và tên") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = email, onValueChange = { email = it; loi = null },
                        label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = matKhau, onValueChange = { matKhau = it; loi = null },
                        label = { Text("Mật khẩu (tối thiểu 6 ký tự)") }, singleLine = true,
                        visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
                    )
                    Text("Vai trò", fontWeight = FontWeight.Medium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = vaiTro == VaiTroConst.BENH_NHAN, onClick = { vaiTro = VaiTroConst.BENH_NHAN }, label = { Text("Bệnh nhân") })
                        FilterChip(selected = vaiTro == VaiTroConst.NGUOI_THAN, onClick = { vaiTro = VaiTroConst.NGUOI_THAN }, label = { Text("Người thân") })
                        FilterChip(selected = vaiTro == VaiTroConst.ADMIN, onClick = { vaiTro = VaiTroConst.ADMIN }, label = { Text("Admin") })
                    }
                    loi?.let { Text(it, color = Rose, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.taoTaiKhoan(hoTen, email, matKhau, vaiTro) { thanhCong, thongDiep ->
                        if (thanhCong) {
                            hienTaoTaiKhoan = false
                            android.widget.Toast.makeText(context, thongDiep, android.widget.Toast.LENGTH_SHORT).show()
                        } else loi = thongDiep
                    }
                }) { Text("Tạo") }
            },
            dismissButton = { TextButton(onClick = { hienTaoTaiKhoan = false }) { Text("Hủy") } }
        )
    }
}

@Composable
private fun HangNguoiDung(
    nd: NguoiDungKemVaiTro,
    thongKe: ThongKeTuanThu?,
    laChinhMinh: Boolean,
    onDoiKhoa: () -> Unit,
    onXemChiTiet: () -> Unit
) {
    val nguoiDung = nd.nguoiDung
    val mauTeal = Teal
    val mauAmber = Amber
    val mauRose = Rose
    Card(
        onClick = onXemChiTiet,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(nguoiDung.hoTen + if (laChinhMinh) " (bạn)" else "", fontWeight = FontWeight.Bold)
                Text(nguoiDung.email, color = Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                AssistChip(
                    onClick = {},
                    enabled = false,
                    label = { Text(tenHienThiVaiTro(nd.tenVaiTro)) },
                    colors = AssistChipDefaults.assistChipColors(disabledLabelColor = TealDark, disabledContainerColor = TealSoft)
                )
                // Thống kê uống thuốc của từng người (Admin không có lịch uống nên không hiển thị).
                if (nd.tenVaiTro != VaiTroConst.ADMIN) {
                    Spacer(Modifier.height(4.dp))
                    if (thongKe == null || thongKe.tong == 0) {
                        Text("Chưa có lịch sử uống thuốc", color = Muted, style = MaterialTheme.typography.bodySmall)
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Uống ${thongKe.daUong}", color = mauTeal, style = MaterialTheme.typography.bodySmall)
                            Text("Bỏ qua ${thongKe.boQua}", color = mauAmber, style = MaterialTheme.typography.bodySmall)
                            Text("Bỏ lỡ ${thongKe.boLo}", color = mauRose, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "Tuân thủ ${thongKe.tyLeTuanThu}%",
                            color = if (thongKe.tyLeTuanThu < 70) mauRose else Muted,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
            if (laChinhMinh) {
                Text("—", color = Muted)
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Switch(checked = !nguoiDung.biKhoa, onCheckedChange = { onDoiKhoa() })
                    Text(if (nguoiDung.biKhoa) "Đã khóa" else "Hoạt động", style = MaterialTheme.typography.bodySmall, color = if (nguoiDung.biKhoa) Rose else Muted)
                }
            }
        }
    }
}

internal fun tenHienThiVaiTro(ten: String): String = when (ten) {
    VaiTroConst.ADMIN -> "Admin"
    VaiTroConst.NGUOI_THAN -> "Người thân"
    else -> "Bệnh nhân"
}

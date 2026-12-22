package com.nhom9.medminder.ui.screens.chisosuckhoe

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val cacLoaiChiSo = listOf(
    ChiSoSucKhoe.HUYET_AP to "Huyết áp",
    ChiSoSucKhoe.DUONG_HUYET to "Đường huyết",
    ChiSoSucKhoe.CAN_NANG to "Cân nặng",
    ChiSoSucKhoe.NHIP_TIM to "Nhịp tim"
)

@Composable
fun ChiSoSucKhoeScreen(
    onQuayLai: () -> Unit,
    onXemBieuDo: () -> Unit,
    viewModel: ChiSoSucKhoeViewModel = viewModel()
) {
    val danhSach by viewModel.danhSach.collectAsState()
    val loaiDangChon by viewModel.loaiDangChon.collectAsState()
    val nguong by viewModel.nguong.collectAsState()
    var hienThoNhap by remember { mutableStateOf(false) }
    var hienDatNguong by remember { mutableStateOf(false) }
    val dinhDangNgay = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("vi", "VN")) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chỉ số sức khỏe", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onQuayLai) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IconButton(onClick = { hienDatNguong = true }) {
                        Icon(Icons.Default.Shield, contentDescription = "Đặt ngưỡng cảnh báo")
                    }
                    IconButton(onClick = onXemBieuDo) {
                        Icon(Icons.Default.ShowChart, contentDescription = "Xem biểu đồ")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgApp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { hienThoNhap = true }, containerColor = Teal) {
                Text("+", color = SurfaceWhite, style = MaterialTheme.typography.headlineSmall)
            }
        },
        containerColor = BgApp
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cacLoaiChiSo.forEach { (key, nhan) ->
                    FilterChip(
                        selected = loaiDangChon == key,
                        onClick = { viewModel.capNhatTheoLoai(key) },
                        label = { Text(nhan) }
                    )
                }
            }

            NhanNguong(nguong, onSua = { hienDatNguong = true })

            if (danhSach.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Chưa có dữ liệu.\nBấm nút + để ghi nhận chỉ số.", color = Muted)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(danhSach) { cs ->
                        val vuotNguong = viewModel.vuotNguong(cs.giaTri)
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (vuotNguong) RoseSoft else SurfaceWhite
                            )
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(dinhDangNgay.format(Date(cs.thoiGianDo)), color = Muted)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (vuotNguong) {
                                        Icon(
                                            Icons.Default.WarningAmber,
                                            contentDescription = "Ngoài ngưỡng an toàn",
                                            tint = Rose,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                    }
                                    Text(
                                        if (cs.giaTri2 != null) "${cs.giaTri.toInt()}/${cs.giaTri2.toInt()}" else "${cs.giaTri}",
                                        fontWeight = FontWeight.Bold,
                                        color = if (vuotNguong) Rose else TealDark
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (hienThoNhap) {
        ThoNhapChiSo(
            loai = loaiDangChon,
            onDong = { hienThoNhap = false },
            onLuu = { g1, g2 ->
                viewModel.ghiNhan(g1, g2)
                hienThoNhap = false
            }
        )
    }

    if (hienDatNguong) {
        ThoDatNguong(
            nguongHienTai = nguong,
            onDong = { hienDatNguong = false },
            onLuu = { min, max ->
                viewModel.luuNguong(min, max)
                hienDatNguong = false
            }
        )
    }
}

@Composable
private fun NhanNguong(nguong: com.nhom9.medminder.data.entity.NguongCanhBao?, onSua: () -> Unit) {
    val text = when {
        nguong == null || (nguong.mucTieuMin == null && nguong.mucTieuMax == null) -> "Chưa đặt ngưỡng cảnh báo"
        nguong.mucTieuMin != null && nguong.mucTieuMax != null -> "Ngưỡng an toàn: ${nguong.mucTieuMin} – ${nguong.mucTieuMax}"
        nguong.mucTieuMin != null -> "Ngưỡng an toàn: tối thiểu ${nguong.mucTieuMin}"
        else -> "Ngưỡng an toàn: tối đa ${nguong.mucTieuMax}"
    }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(TealSoft)
            .clickable(onClick = onSua)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text, color = TealDark, style = MaterialTheme.typography.bodySmall)
        Text("Sửa", color = TealDark, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun ThoNhapChiSo(loai: String, onDong: () -> Unit, onLuu: (Double, Double?) -> Unit) {
    var giaTri1 by remember { mutableStateOf("") }
    var giaTri2 by remember { mutableStateOf("") }
    val canGiaTriPhu = loai == ChiSoSucKhoe.HUYET_AP

    AlertDialog(
        onDismissRequest = onDong,
        title = { Text("Ghi nhận chỉ số") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = giaTri1,
                    onValueChange = { giaTri1 = it },
                    label = { Text(if (canGiaTriPhu) "Tâm thu" else "Giá trị") }
                )
                if (canGiaTriPhu) {
                    OutlinedTextField(
                        value = giaTri2,
                        onValueChange = { giaTri2 = it },
                        label = { Text("Tâm trương") }
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val g1 = giaTri1.toDoubleOrNull() ?: return@TextButton
                val g2 = if (canGiaTriPhu) giaTri2.toDoubleOrNull() else null
                onLuu(g1, g2)
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDong) { Text("Hủy") } }
    )
}

@Composable
private fun ThoDatNguong(
    nguongHienTai: com.nhom9.medminder.data.entity.NguongCanhBao?,
    onDong: () -> Unit,
    onLuu: (Double?, Double?) -> Unit
) {
    var min by remember { mutableStateOf(nguongHienTai?.mucTieuMin?.toString() ?: "") }
    var max by remember { mutableStateOf(nguongHienTai?.mucTieuMax?.toString() ?: "") }

    AlertDialog(
        onDismissRequest = onDong,
        title = { Text("Đặt ngưỡng cảnh báo") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Để trống nếu không muốn giới hạn. Khi chỉ số ghi nhận nằm ngoài khoảng này, " +
                        "bạn (và người thân đang theo dõi) sẽ nhận được cảnh báo.",
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(value = min, onValueChange = { min = it }, label = { Text("Tối thiểu") })
                OutlinedTextField(value = max, onValueChange = { max = it }, label = { Text("Tối đa") })
            }
        },
        confirmButton = {
            TextButton(onClick = { onLuu(min.toDoubleOrNull(), max.toDoubleOrNull()) }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDong) { Text("Hủy") } }
    )
}

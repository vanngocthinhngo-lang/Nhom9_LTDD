package com.nhom9.medminder.ui.screens.admin

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.dao.NhatKyHeThong
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Tên hiển thị của trạng thái một lượt uống thuốc. */
internal fun tenTrangThai(trangThai: String): String = when (trangThai) {
    LichSuUong.DA_UONG -> "Đã uống"
    LichSuUong.BO_QUA -> "Bỏ qua"
    LichSuUong.BO_LO -> "Bỏ lỡ"
    else -> trangThai
}

/** Màu tương ứng với trạng thái: đã uống = xanh, bỏ qua = vàng, bỏ lỡ = đỏ. */
@Composable
internal fun mauTrangThai(trangThai: String): Color = when (trangThai) {
    LichSuUong.DA_UONG -> Teal
    LichSuUong.BO_QUA -> Amber
    else -> Rose
}

@Composable
fun AdminNhatKyScreen(
    onQuayLai: () -> Unit,
    onXemNguoiDung: (Int) -> Unit,
    viewModel: AdminNhatKyViewModel = viewModel()
) {
    val danhSach by viewModel.danhSach.collectAsState()
    val loc by viewModel.loc.collectAsState()
    val tuKhoa by viewModel.tuKhoa.collectAsState()

    val cacLoc = listOf(
        AdminNhatKyViewModel.LOC_TAT_CA to "Tất cả",
        LichSuUong.DA_UONG to "Đã uống",
        LichSuUong.BO_QUA to "Bỏ qua",
        LichSuUong.BO_LO to "Bỏ lỡ"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nhật ký uống thuốc", fontWeight = FontWeight.Bold) },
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
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                OutlinedTextField(
                    value = tuKhoa,
                    onValueChange = { viewModel.datTuKhoa(it) },
                    label = { Text("Tìm theo người dùng, email hoặc tên thuốc") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cacLoc) { (khoa, nhan) ->
                        FilterChip(
                            selected = loc == khoa,
                            onClick = { viewModel.datLoc(khoa) },
                            label = { Text(nhan) }
                        )
                    }
                }
            }
            item {
                Text(
                    "${danhSach.size} lượt (hiển thị tối đa 500 lượt gần nhất)",
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (danhSach.isEmpty()) {
                item { Text("Chưa có lượt nào phù hợp", color = Muted) }
            }
            items(danhSach, key = { it.lichSu.id }) { nk ->
                HangNhatKy(nk = nk, onClick = { onXemNguoiDung(nk.nguoiDungId) })
            }
        }
    }
}

@Composable
private fun HangNhatKy(nk: NhatKyHeThong, onClick: () -> Unit) {
    val mau = mauTrangThai(nk.lichSu.trangThai)
    Card(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Row(
            Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(nk.hoTen, fontWeight = FontWeight.Bold)
                Text("${nk.tenThuoc} – ${nk.lieuLuong}")
                Text(
                    "Hẹn lúc " + SimpleDateFormat("HH:mm dd/MM/yyyy", Locale("vi", "VN"))
                        .format(Date(nk.lichSu.thoiGianHen)),
                    color = Muted,
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Text(tenTrangThai(nk.lichSu.trangThai), color = mau, fontWeight = FontWeight.Bold)
        }
    }
}

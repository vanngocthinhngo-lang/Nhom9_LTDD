package com.nhom9.medminder.ui.screens.chitietthuoc

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.ui.theme.*

/** Xem chi tiết 1 thuốc: tên, liều dùng, ghi chú/hướng dẫn, và toàn bộ khung giờ nhắc trong ngày. */
@Composable
fun ChiTietThuocScreen(
    thuocId: Int,
    onQuayLai: () -> Unit,
    onSua: () -> Unit,
    viewModel: ChiTietThuocViewModel = viewModel()
) {
    LaunchedEffect(thuocId) { viewModel.taiThuoc(thuocId) }

    val thuoc by viewModel.thuoc.collectAsState()
    val danhSachGio by viewModel.danhSachGio.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chi tiết thuốc", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onQuayLai) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    IconButton(onClick = onSua) {
                        Icon(Icons.Default.Edit, contentDescription = "Sửa thuốc", tint = Teal)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgApp)
            )
        },
        containerColor = BgApp
    ) { padding ->
        val t = thuoc
        if (t == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = Teal)
            }
            return@Scaffold
        }

        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(Modifier.fillMaxWidth().padding(20.dp)) {
                    Text(t.tenThuoc, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    HangThongTin("Liều dùng", t.lieuLuong)
                    if (!t.ghiChu.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        HangThongTin("Ghi chú / hướng dẫn", t.ghiChu)
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "Các khung giờ nhắc trong ngày (${danhSachGio.size})",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(Modifier.height(10.dp))

            if (danhSachGio.isEmpty()) {
                Text("Chưa có khung giờ nào.", color = Muted)
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(danhSachGio, key = { it.id }) { lich ->
                        Card(shape = RoundedCornerShape(12.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                            Row(
                                Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AccessTime, contentDescription = null, tint = Teal)
                                    Spacer(Modifier.width(10.dp))
                                    Text(lich.gio, fontWeight = FontWeight.Bold)
                                }
                                AssistChip(
                                    onClick = {},
                                    enabled = false,
                                    label = { Text(if (lich.trangThaiKichHoat) "Đang bật" else "Đã tắt") },
                                    colors = AssistChipDefaults.assistChipColors(
                                        disabledLabelColor = if (lich.trangThaiKichHoat) TealDark else Muted,
                                        disabledContainerColor = if (lich.trangThaiKichHoat) TealSoft else SurfaceVariantMed
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HangThongTin(nhan: String, giaTri: String) {
    Column {
        Text(nhan, color = Muted, style = MaterialTheme.typography.bodySmall)
        Text(giaTri, style = MaterialTheme.typography.bodyLarge)
    }
}

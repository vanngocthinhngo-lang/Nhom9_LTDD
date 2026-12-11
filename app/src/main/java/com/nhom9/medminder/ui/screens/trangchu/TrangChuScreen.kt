package com.nhom9.medminder.ui.screens.trangchu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.ui.theme.*

@Composable
fun TrangChuScreen(
    onThemThuoc: () -> Unit,
    onThongBao: () -> Unit = {},
    onXemChiTiet: (Int) -> Unit = {},
    onTroLyAi: () -> Unit = {},
    viewModel: TrangChuViewModel = viewModel()
) {
    val danhSach by viewModel.danhSach.collectAsState()
    val soThongBaoChuaXem by viewModel.soThongBaoChuaXem.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Lịch hôm nay", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onTroLyAi) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Trợ lý AI")
                    }
                    BadgedBox(
                        badge = {
                            if (soThongBaoChuaXem > 0) Badge(containerColor = Rose) { Text("$soThongBaoChuaXem") }
                        },
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        IconButton(onClick = onThongBao) {
                            Icon(Icons.Default.NotificationsNone, contentDescription = "Thông báo")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgApp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onThemThuoc, containerColor = Teal) {
                Icon(Icons.Default.Add, contentDescription = "Thêm thuốc", tint = SurfaceWhite)
            }
        },
        containerColor = BgApp
    ) { padding ->
        if (danhSach.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Chưa có lịch thuốc nào.\nBấm nút + để thêm thuốc mới.", color = Muted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(danhSach, key = { it.lich.lich.id }) { muc ->
                    MucThuocCard(
                        gio = muc.lich.lich.gio,
                        tenThuoc = muc.lich.tenThuoc,
                        lieuLuong = muc.lich.lieuLuong,
                        trangThai = muc.trangThai,
                        onDaUong = { viewModel.xacNhan(muc.lich.lich.id, muc.lich.lich.gio, LichSuUong.DA_UONG) },
                        onBoQua = { viewModel.xacNhan(muc.lich.lich.id, muc.lich.lich.gio, LichSuUong.BO_QUA) },
                        onNhanVaoThuoc = { onXemChiTiet(muc.lich.lich.thuocId) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MucThuocCard(
    gio: String,
    tenThuoc: String,
    lieuLuong: String,
    trangThai: String,
    onDaUong: () -> Unit,
    onBoQua: () -> Unit,
    onNhanVaoThuoc: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(48.dp).background(TealSoft, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(gio, color = TealDark, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.width(12.dp))
            // Bấm vào tên thuốc để xem chi tiết (liều dùng, ghi chú, các khung giờ khác trong
            // ngày) — giúp biết chính xác "uống thuốc loại nào" khi có nhiều thuốc cùng lúc.
            Column(
                Modifier.weight(1f).clickable(onClick = onNhanVaoThuoc)
            ) {
                Text(tenThuoc, fontWeight = FontWeight.Bold)
                Text(lieuLuong, color = Muted, style = MaterialTheme.typography.bodyMedium)
            }
            when (trangThai) {
                LichSuUong.CHUA_DEN_GIO -> {
                    IconButton(onClick = onBoQua) {
                        Icon(Icons.Default.Close, contentDescription = "Bỏ qua", tint = Muted)
                    }
                    IconButton(onClick = onDaUong) {
                        Icon(Icons.Default.Check, contentDescription = "Đã uống", tint = Teal)
                    }
                }
                else -> NhanTrangThai(trangThai)
            }
        }
    }
}

@Composable
private fun NhanTrangThai(trangThai: String) {
    val (nhan, mau) = when (trangThai) {
        LichSuUong.DA_UONG -> "Đã uống" to Teal
        LichSuUong.BO_QUA -> "Đã bỏ qua" to Amber
        else -> "Đã bỏ lỡ" to Rose
    }
    AssistChip(
        onClick = {},
        enabled = false,
        label = { Text(nhan) },
        colors = AssistChipDefaults.assistChipColors(
            disabledLabelColor = mau,
            disabledContainerColor = SurfaceVariantMed
        ),
        border = BorderStroke(0.dp, androidx.compose.ui.graphics.Color.Transparent)
    )
}

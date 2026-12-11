package com.nhom9.medminder.ui.screens.danhsachthuoc

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.entity.Thuoc
import com.nhom9.medminder.ui.theme.*

/** Danh sách thuốc đã lưu: cho phép Sửa (mở lại form Thêm thuốc ở chế độ sửa) hoặc Xóa. */
@Composable
fun DanhSachThuocScreen(
    onQuayLai: () -> Unit,
    onSuaThuoc: (Int) -> Unit,
    onXemChiTiet: (Int) -> Unit = {},
    viewModel: DanhSachThuocViewModel = viewModel()
) {
    val danhSach by viewModel.danhSach.collectAsState()
    var thuocDangXacNhanXoa by remember { mutableStateOf<Thuoc?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thuốc đã lưu", fontWeight = FontWeight.Bold) },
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
        if (danhSach.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Chưa có thuốc nào được lưu.", color = Muted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(danhSach, key = { it.id }) { thuoc ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f).clickable { onXemChiTiet(thuoc.id) }) {
                                Text(thuoc.tenThuoc, fontWeight = FontWeight.Bold)
                                Text(thuoc.lieuLuong, color = Muted, style = MaterialTheme.typography.bodyMedium)
                                if (!thuoc.ghiChu.isNullOrBlank()) {
                                    Text(thuoc.ghiChu, color = Muted, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            IconButton(onClick = { onSuaThuoc(thuoc.id) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Sửa thuốc", tint = Teal)
                            }
                            IconButton(onClick = { thuocDangXacNhanXoa = thuoc }) {
                                Icon(Icons.Default.Delete, contentDescription = "Xóa thuốc", tint = Rose)
                            }
                        }
                    }
                }
            }
        }
    }

    val thuocCanXoa = thuocDangXacNhanXoa
    if (thuocCanXoa != null) {
        AlertDialog(
            onDismissRequest = { thuocDangXacNhanXoa = null },
            title = { Text("Xóa thuốc") },
            text = {
                Text("Xóa \"${thuocCanXoa.tenThuoc}\"? Toàn bộ lịch nhắc và lịch sử của thuốc này cũng sẽ bị xóa.")
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.xoaThuoc(thuocCanXoa)
                    thuocDangXacNhanXoa = null
                }) { Text("Xóa", color = Rose) }
            },
            dismissButton = {
                TextButton(onClick = { thuocDangXacNhanXoa = null }) { Text("Hủy") }
            }
        )
    }
}

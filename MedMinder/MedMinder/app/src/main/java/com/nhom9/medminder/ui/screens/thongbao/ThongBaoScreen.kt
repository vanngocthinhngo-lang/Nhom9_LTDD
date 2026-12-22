package com.nhom9.medminder.ui.screens.thongbao

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.entity.ThongBao
import com.nhom9.medminder.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ThongBaoScreen(
    onQuayLai: () -> Unit,
    viewModel: ThongBaoViewModel = viewModel()
) {
    val danhSach by viewModel.danhSach.collectAsState()
    val dinhDangNgay = remember { SimpleDateFormat("HH:mm - dd/MM/yyyy", Locale("vi", "VN")) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Thông báo", fontWeight = FontWeight.Bold) },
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
                Text("Chưa có thông báo nào.", color = Muted)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(danhSach, key = { it.id }) { thongBao ->
                    HangThongBao(
                        thongBao = thongBao,
                        nhanNgay = dinhDangNgay.format(Date(thongBao.thoiGianGui)),
                        onBam = { if (!thongBao.daXem) viewModel.danhDauDaXem(thongBao.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun HangThongBao(thongBao: ThongBao, nhanNgay: String, onBam: () -> Unit) {
    val (icon, mauNen, mauIcon) = when (thongBao.loaiThongBao) {
        ThongBao.CANH_BAO_BO_LO -> Triple(Icons.Default.NotificationsActive, RoseSoft, Rose)
        ThongBao.CANH_BAO_CHI_SO -> Triple(Icons.Default.Favorite, AmberSoft, Amber)
        ThongBao.HE_THONG -> Triple(Icons.Default.MailOutline, TealSoft, Teal)
        else -> Triple(Icons.Default.Info, SurfaceVariantMed, Muted)
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (thongBao.daXem) SurfaceWhite else TealSoft.copy(alpha = 0.35f)
        ),
        modifier = Modifier.clickable(onClick = onBam)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(40.dp).background(mauNen, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = mauIcon)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(thongBao.noiDung, fontWeight = if (thongBao.daXem) FontWeight.Normal else FontWeight.Bold)
                Spacer(Modifier.height(4.dp))
                Text(nhanNgay, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            if (!thongBao.daXem) {
                Box(modifier = Modifier.size(8.dp).background(Rose, CircleShape))
            }
        }
    }
}

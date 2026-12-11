package com.nhom9.medminder.ui.screens.lichsu
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Mở không truyền [benhNhanId] (từ tab "Lịch sử"): xem lịch sử của chính mình.
 * Mở có truyền [benhNhanId] (từ "Người thân theo dõi" > chọn 1 bệnh nhân): xem lịch sử
 * (chỉ xem, không sửa/xóa) của bệnh nhân đó - chỉ tải được nếu họ đã chấp nhận cho theo dõi.
 */
@Composable
fun LichSuScreen(
    onQuayLai: () -> Unit,
    benhNhanId: Int? = null,
    viewModel: LichSuViewModel = viewModel()
) {
    LaunchedEffect(benhNhanId) {
        if (benhNhanId != null) viewModel.taiLichSu(benhNhanId)
    }

    val danhSach by viewModel.danhSach.collectAsState()
    val tenBenhNhanDangXem by viewModel.tenBenhNhanDangXem.collectAsState()
    val khongCoQuyenXem by viewModel.khongCoQuyenXem.collectAsState()
    val dinhDangNgay = remember { SimpleDateFormat("dd/MM/yyyy - HH:mm", Locale("vi", "VN")) }
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        tenBenhNhanDangXem?.let { "Lịch sử của $it" } ?: "Lịch sử uống thuốc",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onQuayLai) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    if (!khongCoQuyenXem && danhSach.isNotEmpty()) {
                        IconButton(
                            enabled = !viewModel.dangXuatPdf,
                            onClick = {
                                viewModel.xuatBaoCaoPdf(context) { uri ->
                                    if (uri != null) {
                                        val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        }
                                        runCatching {
                                            context.startActivity(android.content.Intent.createChooser(intent, "Mở báo cáo PDF"))
                                        }.onFailure {
                                            android.widget.Toast.makeText(
                                                context, "Không tìm thấy ứng dụng để mở file PDF", android.widget.Toast.LENGTH_LONG
                                            ).show()
                                        }
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "Xuất báo cáo PDF")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgApp)
            )
        },
        containerColor = BgApp
    ) { padding ->
        when {
            khongCoQuyenXem -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text(
                    "Bạn chưa được người này chấp nhận cho theo dõi nên không thể xem lịch sử.",
                    color = Muted,
                    modifier = Modifier.padding(24.dp)
                )
            }
            danhSach.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Chưa có lịch sử uống thuốc.", color = Muted)
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(danhSach) { muc ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val mau = when (muc.lichSu.trangThai) {
                                LichSuUong.DA_UONG -> Teal
                                LichSuUong.BO_QUA -> Amber
                                else -> Rose
                            }
                            Box(Modifier.size(10.dp).background(mau, CircleShape))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(muc.tenThuoc, fontWeight = FontWeight.Bold)
                                Text(
                                    dinhDangNgay.format(Date(muc.lichSu.thoiGianHen)),
                                    color = Muted,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                nhanTrangThai(muc.lichSu.trangThai),
                                color = mau,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun nhanTrangThai(trangThai: String): String = when (trangThai) {
    LichSuUong.DA_UONG -> "Đã uống"
    LichSuUong.BO_QUA -> "Bỏ qua"
    else -> "Bỏ lỡ"
}

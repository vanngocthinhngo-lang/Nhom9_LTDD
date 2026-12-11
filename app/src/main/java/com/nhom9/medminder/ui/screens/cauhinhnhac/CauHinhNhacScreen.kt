package com.nhom9.medminder.ui.screens.cauhinhnhac

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.CauHinhNhac
import com.nhom9.medminder.ui.theme.*

/**
 * Màn hình "Cấu hình nhắc & thông báo" — trước đây là tính năng còn thiếu: các trường
 * CauHinhNhac (thời gian nhắc lại, âm thanh, rung, gửi cảnh báo người thân) đã có sẵn trong
 * CSDL nhưng chưa có nơi nào cho người dùng chỉnh sửa hay lưu lại.
 */
@Composable
fun CauHinhNhacScreen(
    onQuayLai: () -> Unit,
    viewModel: CauHinhNhacViewModel = viewModel()
) {
    val cauHinhDaLuu by viewModel.cauHinh.collectAsState()

    var thoiGianNhacLai by remember { mutableFloatStateOf(cauHinhDaLuu.thoiGianNhacLai.toFloat()) }
    var amThanh by remember { mutableStateOf(cauHinhDaLuu.amThanh) }
    var rung by remember { mutableStateOf(cauHinhDaLuu.rung) }
    var guiCanhBaoNguoiThan by remember { mutableStateOf(cauHinhDaLuu.guiCanhBaoNguoiThan) }
    var daNapLanDau by remember { mutableStateOf(false) }
    var hienDaLuu by remember { mutableStateOf(false) }

    // Chỉ đổ dữ liệu đã lưu vào state cục bộ ĐÚNG 1 LẦN khi tải xong từ Room, tránh việc mỗi
    // lần cauHinhDaLuu phát ra lại ghi đè lựa chọn người dùng đang chỉnh dở trên màn hình.
    LaunchedEffect(cauHinhDaLuu, daNapLanDau) {
        if (!daNapLanDau) {
            thoiGianNhacLai = cauHinhDaLuu.thoiGianNhacLai.toFloat()
            amThanh = cauHinhDaLuu.amThanh
            rung = cauHinhDaLuu.rung
            guiCanhBaoNguoiThan = cauHinhDaLuu.guiCanhBaoNguoiThan
            daNapLanDau = true
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cấu hình nhắc & thông báo", fontWeight = FontWeight.Bold) },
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
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Nhắc lại nếu chưa xác nhận", fontWeight = FontWeight.Bold)
                    Text(
                        "Sau ${thoiGianNhacLai.toInt()} phút kể từ giờ hẹn mà chưa bấm \"Đã uống\"/\"Bỏ qua\", " +
                            "hệ thống sẽ coi là bỏ lỡ và phát cảnh báo.",
                        color = Muted,
                        style = MaterialTheme.typography.bodySmall
                    )
                    Slider(
                        value = thoiGianNhacLai,
                        onValueChange = { thoiGianNhacLai = it },
                        valueRange = 5f..30f,
                        steps = 4,
                        colors = SliderDefaults.colors(thumbColor = Teal, activeTrackColor = Teal)
                    )
                }
            }

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Âm thanh cảnh báo bỏ lỡ", fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = amThanh == MedMinderApp.AM_THANH_MANH,
                            onClick = { amThanh = MedMinderApp.AM_THANH_MANH },
                            label = { Text("Khẩn cấp (báo thức)") }
                        )
                        FilterChip(
                            selected = amThanh == MedMinderApp.AM_THANH_NHE,
                            onClick = { amThanh = MedMinderApp.AM_THANH_NHE },
                            label = { Text("Nhẹ nhàng (thông báo)") }
                        )
                    }
                }
            }

            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    HangCongTac(
                        tieuDe = "Rung khi nhắc",
                        moTa = "Rung thiết bị khi có thông báo nhắc uống thuốc hoặc cảnh báo bỏ lỡ",
                        checked = rung,
                        onCheckedChange = { rung = it }
                    )
                    HorizontalDivider(color = LineColor)
                    HangCongTac(
                        tieuDe = "Gửi cảnh báo cho người thân khi bỏ lỡ liều",
                        moTa = "Người thân đã được bạn chấp nhận theo dõi sẽ thấy cảnh báo trong mục Thông báo của họ",
                        checked = guiCanhBaoNguoiThan,
                        onCheckedChange = { guiCanhBaoNguoiThan = it }
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            if (hienDaLuu) {
                Text("Đã lưu cấu hình.", color = TealDark, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    viewModel.luu(thoiGianNhacLai.toInt(), amThanh, rung, guiCanhBaoNguoiThan)
                    hienDaLuu = true
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) { Text("Lưu cấu hình") }
        }
    }
}

@Composable
private fun HangCongTac(tieuDe: String, moTa: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(tieuDe, fontWeight = FontWeight.Medium)
            Text(moTa, color = Muted, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

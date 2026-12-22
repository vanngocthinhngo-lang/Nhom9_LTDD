package com.nhom9.medminder.ui.screens.bieudo

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.ui.screens.chisosuckhoe.ChiSoSucKhoeViewModel
import com.nhom9.medminder.ui.theme.*

/**
 * Vẽ biểu đồ đường bằng Canvas thuần, không phụ thuộc thư viện ngoài.
 *
 * LƯU Ý QUAN TRỌNG: lambda vẽ của Canvas (onDraw) là DrawScope.() -> Unit, KHÔNG phải
 * @Composable — nên không thể gọi trực tiếp các màu thương hiệu (Teal, Amber, Rose...) bên
 * trong nó, vì từ bản làm mới các màu này là thuộc tính @Composable (đọc theo MaterialTheme
 * để hỗ trợ chế độ tối). Vì vậy ta đọc TẤT CẢ màu cần dùng ra biến cục bộ (Color thường,
 * không còn là @Composable) NGAY TRƯỚC khi vào Canvas, rồi mới dùng các biến đó bên trong onDraw.
 */
@Composable
fun BieuDoScreen(
    onQuayLai: () -> Unit,
    viewModel: ChiSoSucKhoeViewModel = viewModel()
) {
    val danhSach by viewModel.danhSach.collectAsState()
    val nguong by viewModel.nguong.collectAsState()

    // Đọc màu trong ngữ cảnh Composable trước, để dùng an toàn bên trong Canvas onDraw.
    val mauDuong = Teal
    val mauDiem = Amber
    val mauNguong = Rose
    val mauLuoi = LineColor
    val mauNenDiem = SurfaceWhite

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Biểu đồ sức khỏe", fontWeight = FontWeight.Bold) },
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
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
            if (danhSach.size < 2) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Cần ít nhất 2 lần đo để vẽ biểu đồ xu hướng.", color = Muted)
                }
            } else {
                val giaTri = danhSach.reversed().map { it.giaTri.toFloat() }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .padding(16.dp)
                    ) {
                        val nguongMin = nguong?.mucTieuMin?.toFloat()
                        val nguongMax = nguong?.mucTieuMax?.toFloat()
                        val giaTriMax = listOfNotNull(giaTri.max(), nguongMax).max()
                        val giaTriMin = listOfNotNull(giaTri.min(), nguongMin).min()
                        val khoang = (giaTriMax - giaTriMin).coerceAtLeast(1f)
                        val stepX = size.width / (giaTri.size - 1).coerceAtLeast(1)

                        fun yCua(v: Float) = size.height - ((v - giaTriMin) / khoang) * size.height

                        // Lưới ngang tham chiếu
                        val netDut = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))
                        for (i in 0..3) {
                            val y = size.height / 3 * i
                            drawLine(mauLuoi, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f, pathEffect = netDut)
                        }

                        // Đường ngưỡng an toàn (nếu đã đặt) để dễ so sánh với xu hướng thực tế
                        nguongMin?.let { drawLine(mauNguong, Offset(0f, yCua(it)), Offset(size.width, yCua(it)), strokeWidth = 2.5f, pathEffect = netDut) }
                        nguongMax?.let { drawLine(mauNguong, Offset(0f, yCua(it)), Offset(size.width, yCua(it)), strokeWidth = 2.5f, pathEffect = netDut) }

                        val points = giaTri.mapIndexed { i, v -> Offset(x = i * stepX, y = yCua(v)) }

                        for (i in 0 until points.size - 1) {
                            drawLine(
                                color = mauDuong,
                                start = points[i],
                                end = points[i + 1],
                                strokeWidth = 6f,
                                cap = StrokeCap.Round
                            )
                        }
                        points.forEach { p ->
                            drawCircle(color = mauNenDiem, radius = 10f, center = p)
                            drawCircle(color = mauDiem, radius = 7f, center = p)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    if (nguong?.mucTieuMin != null || nguong?.mucTieuMax != null) {
                        "Đường xanh: xu hướng chỉ số theo thời gian. Chấm vàng: từng lần đo. " +
                            "Đường đỏ nét đứt: ngưỡng an toàn bạn đã đặt."
                    } else {
                        "Đường xanh: xu hướng chỉ số theo thời gian. Chấm vàng: từng lần đo."
                    },
                    color = Muted,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

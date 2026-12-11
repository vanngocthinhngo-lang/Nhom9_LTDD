package com.nhom9.medminder.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Biểu tượng thương hiệu MedMinder dùng trong app (màn hình Đăng nhập...) — cùng ý tưởng với
 * icon ứng dụng (viên thuốc trong vòng đồng hồ) nhưng vẽ bằng Canvas theo màu MaterialTheme
 * hiện hành, để tự đổi màu đúng khi bật chế độ tối thay vì dùng ảnh tĩnh cố định màu.
 */
@Composable
fun MedMinderBrandMark(modifier: Modifier = Modifier, kichThuoc: Dp = 72.dp) {
    val mauVong = Teal
    val mauVienNen = SurfaceWhite
    val mauNuaTren = Teal
    val mauNuaDuoi = Amber

    Canvas(modifier = modifier.size(kichThuoc)) {
        val banKinhVong = size.minDimension / 2f * 0.92f
        val tam = Offset(size.width / 2f, size.height / 2f)

        drawCircle(color = mauVienNen, radius = banKinhVong + size.minDimension * 0.02f, center = tam)
        drawCircle(
            color = mauVong,
            radius = banKinhVong,
            center = tam,
            style = Stroke(width = size.minDimension * 0.07f)
        )

        val doDaiVienCapsule = banKinhVong * 0.62f
        val goc = Math.toRadians(45.0)
        val dx = (doDaiVienCapsule * kotlin.math.cos(goc)).toFloat()
        val dy = (doDaiVienCapsule * kotlin.math.sin(goc)).toFloat()
        val doRong = size.minDimension * 0.22f

        drawLine(
            color = mauNuaTren,
            start = Offset(tam.x - dx, tam.y - dy),
            end = tam,
            strokeWidth = doRong,
            cap = StrokeCap.Round
        )
        drawLine(
            color = mauNuaDuoi,
            start = tam,
            end = Offset(tam.x + dx, tam.y + dy),
            strokeWidth = doRong,
            cap = StrokeCap.Round
        )
    }
}

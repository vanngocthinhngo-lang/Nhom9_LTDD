package com.nhom9.medminder.util

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.nhom9.medminder.data.dao.LichSuKemThuoc
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.data.entity.LichSuUong
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Xuất báo cáo sức khỏe (lịch sử uống thuốc + chỉ số sức khỏe gần đây) ra file PDF, dùng
 * android.graphics.pdf.PdfDocument có sẵn trong Android SDK — KHÔNG cần thêm thư viện ngoài.
 * File PDF được lưu tạm trong cacheDir/bao_cao rồi trả về content:// Uri (qua FileProvider,
 * cấu hình sẵn trong AndroidManifest) để màn hình gọi Intent chia sẻ / xem file.
 */
object BaoCaoPdfExporter {

    private const val RONG = 595   // khổ A4 ở 72dpi (điểm PDF)
    private const val CAO = 842
    private const val LE = 40f

    private val dinhDangNgayGio = SimpleDateFormat("HH:mm dd/MM/yyyy", Locale("vi", "VN"))
    private val dinhDangNgayXuat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("vi", "VN"))

    fun xuat(
        context: Context,
        tenBenhNhan: String,
        lichSu: List<LichSuKemThuoc>,
        chiSo: List<ChiSoSucKhoe> = emptyList(),
        tieuDe: String = "Báo cáo sức khỏe – MedMinder"
    ): Uri {
        val document = PdfDocument()
        val nghePaint = Paint().apply { isAntiAlias = true }

        var trang = document.startPage(PdfDocument.PageInfo.Builder(RONG, CAO, document.pages.size + 1).create())
        var canvas = trang.canvas
        var y = LE

        fun trangMoiNeuCan(chieuCaoCan: Float) {
            if (y + chieuCaoCan > CAO - LE) {
                document.finishPage(trang)
                trang = document.startPage(PdfDocument.PageInfo.Builder(RONG, CAO, document.pages.size + 1).create())
                canvas = trang.canvas
                y = LE
            }
        }

        // --- Tiêu đề ---
        nghePaint.apply { textSize = 20f; isFakeBoldText = true; color = Color.rgb(15, 155, 142) }
        canvas.drawText(tieuDe, LE, y + 20f, nghePaint)
        y += 34f

        nghePaint.apply { textSize = 12f; isFakeBoldText = false; color = Color.DKGRAY }
        canvas.drawText("Bệnh nhân: $tenBenhNhan", LE, y, nghePaint)
        y += 16f
        canvas.drawText("Ngày xuất: ${dinhDangNgayXuat.format(Date())}", LE, y, nghePaint)
        y += 24f

        drawDuongKe(canvas, y, nghePaint); y += 20f

        // --- Phần 1: Lịch sử uống thuốc ---
        nghePaint.apply { textSize = 14f; isFakeBoldText = true; color = Color.rgb(15, 155, 142) }
        canvas.drawText("Lịch sử uống thuốc (${lichSu.size} lần ghi nhận)", LE, y, nghePaint)
        y += 20f

        nghePaint.apply { textSize = 11f; isFakeBoldText = true; color = Color.BLACK }
        canvas.drawText("Thời gian hẹn", LE, y, nghePaint)
        canvas.drawText("Thuốc – liều lượng", LE + 130f, y, nghePaint)
        canvas.drawText("Trạng thái", LE + 360f, y, nghePaint)
        y += 14f
        drawDuongKe(canvas, y, nghePaint); y += 12f

        nghePaint.isFakeBoldText = false
        if (lichSu.isEmpty()) {
            canvas.drawText("Chưa có dữ liệu.", LE, y, nghePaint)
            y += 16f
        }
        lichSu.forEach { muc ->
            trangMoiNeuCan(16f)
            nghePaint.color = mauTrangThai(muc.lichSu.trangThai)
            canvas.drawText(dinhDangNgayGio.format(Date(muc.lichSu.thoiGianHen)), LE, y, nghePaint)
            nghePaint.color = Color.BLACK
            canvas.drawText("${muc.tenThuoc} – ${muc.lieuLuong}", LE + 130f, y, nghePaint)
            nghePaint.color = mauTrangThai(muc.lichSu.trangThai)
            canvas.drawText(nhanTrangThai(muc.lichSu.trangThai), LE + 360f, y, nghePaint)
            y += 16f
        }

        y += 16f
        trangMoiNeuCan(40f)
        drawDuongKe(canvas, y, nghePaint); y += 20f

        // --- Phần 2: Chỉ số sức khỏe ---
        nghePaint.apply { textSize = 14f; isFakeBoldText = true; color = Color.rgb(15, 155, 142) }
        canvas.drawText("Chỉ số sức khỏe gần đây (${chiSo.size} lần đo)", LE, y, nghePaint)
        y += 20f

        nghePaint.apply { textSize = 11f; isFakeBoldText = true; color = Color.BLACK }
        canvas.drawText("Thời gian đo", LE, y, nghePaint)
        canvas.drawText("Loại chỉ số", LE + 160f, y, nghePaint)
        canvas.drawText("Giá trị", LE + 340f, y, nghePaint)
        y += 14f
        drawDuongKe(canvas, y, nghePaint); y += 12f

        nghePaint.isFakeBoldText = false
        if (chiSo.isEmpty()) {
            canvas.drawText("Chưa có dữ liệu.", LE, y, nghePaint)
            y += 16f
        }
        chiSo.forEach { cs ->
            trangMoiNeuCan(16f)
            canvas.drawText(dinhDangNgayGio.format(Date(cs.thoiGianDo)), LE, y, nghePaint)
            canvas.drawText(tenLoaiChiSo(cs.loaiChiSo), LE + 160f, y, nghePaint)
            val giaTriText = if (cs.giaTri2 != null) "${cs.giaTri.toInt()}/${cs.giaTri2.toInt()}" else "${cs.giaTri}"
            canvas.drawText(giaTriText, LE + 340f, y, nghePaint)
            y += 16f
        }

        document.finishPage(trang)

        val thuMuc = File(context.cacheDir, "bao_cao").apply { mkdirs() }
        val tenFile = "bao_cao_${System.currentTimeMillis()}.pdf"
        val file = File(thuMuc, tenFile)
        FileOutputStream(file).use { document.writeTo(it) }
        document.close()

        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    private fun drawDuongKe(canvas: Canvas, y: Float, paint: Paint) {
        val cu = Paint(paint).apply { color = Color.LTGRAY; strokeWidth = 1f }
        canvas.drawLine(LE, y, RONG - LE, y, cu)
    }

    private fun mauTrangThai(trangThai: String): Int = when (trangThai) {
        LichSuUong.DA_UONG -> Color.rgb(15, 155, 142)
        LichSuUong.BO_QUA -> Color.rgb(178, 119, 10)
        else -> Color.rgb(194, 65, 90)
    }

    private fun nhanTrangThai(trangThai: String): String = when (trangThai) {
        LichSuUong.DA_UONG -> "Đã uống"
        LichSuUong.BO_QUA -> "Bỏ qua"
        else -> "Bỏ lỡ"
    }

    private fun tenLoaiChiSo(loai: String): String = when (loai) {
        ChiSoSucKhoe.HUYET_AP -> "Huyết áp"
        ChiSoSucKhoe.DUONG_HUYET -> "Đường huyết"
        ChiSoSucKhoe.CAN_NANG -> "Cân nặng"
        ChiSoSucKhoe.NHIP_TIM -> "Nhịp tim"
        else -> loai
    }
}

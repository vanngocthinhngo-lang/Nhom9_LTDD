package com.nhom9.medminder.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.data.entity.LichSuUong
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Một loại thuốc AI đọc được từ ảnh đơn thuốc — chỉ là GỢI Ý để người dùng kiểm tra lại. */
data class ThuocTuAnh(
    val tenThuoc: String,
    val lieuLuong: String,
    val ghiChu: String?,
    val gioGoiY: List<String>,
    val soNgay: Int?
)

/**
 * 3 chức năng AI của MedMinder (đều dùng Gemini qua [GeminiClient]):
 *  1. Trợ lý hỏi đáp thuốc & sức khỏe (chatbot)
 *  2. Phân tích chỉ số sức khỏe + mức tuân thủ uống thuốc
 *  3. Đọc ảnh đơn thuốc, gợi ý điền form Thêm thuốc
 */
object TroLyAi {

    const val CANH_BAO_Y_TE =
        "Thông tin do AI tạo ra chỉ mang tính tham khảo, không thay thế bác sĩ hoặc dược sĩ. " +
            "Không tự ý đổi liều hay ngừng thuốc."

    private const val QUY_TAC_CHUNG = """
Bạn là trợ lý sức khỏe trong ứng dụng nhắc uống thuốc MedMinder. Luôn trả lời bằng tiếng Việt, ngắn gọn, dễ hiểu cho người không chuyên.
QUY TẮC AN TOÀN:
- KHÔNG chẩn đoán bệnh, KHÔNG kê đơn, KHÔNG khuyên tự ý đổi liều, bỏ liều, ngừng hoặc kết hợp thêm thuốc. Với các việc đó, hãy khuyên hỏi bác sĩ hoặc dược sĩ.
- Nếu có dấu hiệu nguy hiểm (đau ngực, khó thở, ngất, yếu liệt, huyết áp hoặc đường huyết quá cao/quá thấp, phản ứng dị ứng nặng...), hãy khuyên đi cấp cứu hoặc gọi 115 ngay.
- Không bịa số liệu hay thông tin thuốc. Nếu không chắc, hãy nói rõ là không chắc.
- Chỉ dùng dữ liệu người dùng cung cấp bên dưới (nếu có), không suy đoán thêm.
- Dùng gạch đầu dòng ngắn, không dùng bảng.
"""

    private const val HE_THONG_CHAT = QUY_TAC_CHUNG + """
Bạn trả lời các câu hỏi chung về thuốc (công dụng thường gặp, cách dùng thông thường, lưu ý, tác dụng phụ hay gặp), thói quen uống thuốc đúng giờ và theo dõi sức khỏe. Kết thúc các câu trả lời quan trọng bằng một câu nhắc hỏi lại bác sĩ/dược sĩ.
"""

    private const val HE_THONG_PHAN_TICH = QUY_TAC_CHUNG + """
Nhiệm vụ: nhận xét dữ liệu 30 ngày gần nhất của người dùng. Trình bày theo đúng 5 mục, mỗi mục tối đa 3 gạch đầu dòng:
**Tóm tắt**, **Mức tuân thủ uống thuốc**, **Chỉ số đáng chú ý**, **Gợi ý nhỏ**, **Khi nào nên gặp bác sĩ**.
Nếu thiếu dữ liệu ở mục nào, ghi "Chưa đủ dữ liệu" thay vì đoán.
"""

    // ---------------------------------------------------------------------
    // 1. Chatbot
    // ---------------------------------------------------------------------
    suspend fun traLoi(lichSu: List<LuotChat>, nguCanh: String?): String {
        val heThong = if (nguCanh.isNullOrBlank()) HE_THONG_CHAT
        else HE_THONG_CHAT + "\nDỮ LIỆU CỦA NGƯỜI DÙNG (ẩn danh):\n" + nguCanh
        return GeminiClient.sinhNoiDung(lichSu = lichSu, heThong = heThong, nhietDo = 0.4)
    }

    // ---------------------------------------------------------------------
    // 2. Phân tích sức khỏe
    // ---------------------------------------------------------------------
    suspend fun phanTich(nguCanh: String): String =
        GeminiClient.sinhNoiDung(
            lichSu = listOf(LuotChat("user", "Hãy phân tích dữ liệu sau:\n$nguCanh")),
            heThong = HE_THONG_PHAN_TICH,
            nhietDo = 0.3
        )

    /**
     * Tổng hợp dữ liệu thuốc, tuân thủ và chỉ số sức khỏe thành 1 đoạn văn bản gửi cho AI.
     * KHÔNG gửi họ tên, email hay bất kỳ thông tin nhận dạng nào.
     */
    suspend fun xayDungNguCanh(app: MedMinderApp, nguoiDungId: Int, soNgay: Int = 30): String =
        withContext(Dispatchers.IO) {
            val dinhDangNgay = SimpleDateFormat("dd/MM", Locale("vi", "VN"))
            val tuMoc = System.currentTimeMillis() - soNgay * 24L * 3600_000L
            val sb = StringBuilder()

            // --- Thuốc đang dùng ---
            val dsThuoc = app.thuocRepository.danhSachThuoc(nguoiDungId).first()
            sb.appendLine("THUỐC ĐANG DÙNG:")
            if (dsThuoc.isEmpty()) sb.appendLine("- (chưa có)")
            dsThuoc.forEach { thuoc ->
                val gio = app.thuocRepository.lichTheoThuoc(thuoc.id).first().map { it.gio }.sorted()
                sb.appendLine(
                    "- ${thuoc.tenThuoc}, liều ${thuoc.lieuLuong}" +
                        (if (gio.isNotEmpty()) ", giờ uống ${gio.joinToString(", ")}" else "") +
                        (thuoc.ghiChu?.let { ", ghi chú: $it" } ?: "")
                )
            }

            // --- Tuân thủ ---
            val lichSu = app.thuocRepository.lichSu(nguoiDungId).first().filter { it.lichSu.thoiGianHen >= tuMoc }
            val daUong = lichSu.count { it.lichSu.trangThai == LichSuUong.DA_UONG }
            val boQua = lichSu.count { it.lichSu.trangThai == LichSuUong.BO_QUA }
            val boLo = lichSu.count { it.lichSu.trangThai == LichSuUong.BO_LO }
            val tong = daUong + boQua + boLo
            sb.appendLine()
            sb.appendLine("TUÂN THỦ UỐNG THUỐC $soNgay NGÀY QUA:")
            if (tong == 0) {
                sb.appendLine("- Chưa có lượt nào được ghi nhận.")
            } else {
                sb.appendLine("- Tổng $tong lượt: đã uống $daUong, bỏ qua $boQua, bỏ lỡ $boLo (đúng giờ ${daUong * 100 / tong}%).")
                lichSu.groupBy { it.tenThuoc }.forEach { (ten, ds) ->
                    val u = ds.count { it.lichSu.trangThai == LichSuUong.DA_UONG }
                    val l = ds.count { it.lichSu.trangThai == LichSuUong.BO_LO }
                    sb.appendLine("  + $ten: ${ds.size} lượt, đã uống $u, bỏ lỡ $l")
                }
            }

            // --- Chỉ số sức khỏe ---
            val loaiChiSo = listOf(
                ChiSoSucKhoe.HUYET_AP to "Huyết áp (tâm thu/tâm trương, mmHg)",
                ChiSoSucKhoe.DUONG_HUYET to "Đường huyết",
                ChiSoSucKhoe.CAN_NANG to "Cân nặng (kg)",
                ChiSoSucKhoe.NHIP_TIM to "Nhịp tim (lần/phút)"
            )
            sb.appendLine()
            sb.appendLine("CHỈ SỐ SỨC KHỎE (tối đa 10 lần đo gần nhất trong $soNgay ngày, mới nhất trước):")
            loaiChiSo.forEach { (loai, nhan) ->
                val ds = app.chiSoSucKhoeRepository.theoLoai(nguoiDungId, loai).first()
                    .filter { it.thoiGianDo >= tuMoc }
                    .take(10)
                val nguong = app.chiSoSucKhoeRepository.layNguong(nguoiDungId, loai)
                sb.append("- $nhan: ")
                if (ds.isEmpty()) {
                    sb.appendLine("chưa có lần đo nào")
                } else {
                    sb.append(ds.joinToString("; ") { c ->
                        val giaTri = if (c.giaTri2 != null) "${gon(c.giaTri)}/${gon(c.giaTri2)}" else gon(c.giaTri)
                        "${dinhDangNgay.format(Date(c.thoiGianDo))}: $giaTri"
                    })
                    if (nguong != null && (nguong.mucTieuMin != null || nguong.mucTieuMax != null)) {
                        sb.append(
                            " | ngưỡng người dùng đặt: " +
                                (nguong.mucTieuMin?.let { "tối thiểu ${gon(it)} " } ?: "") +
                                (nguong.mucTieuMax?.let { "tối đa ${gon(it)}" } ?: "")
                        )
                    }
                    sb.appendLine()
                }
            }
            sb.toString().trim()
        }

    private fun gon(x: Double): String = if (x % 1.0 == 0.0) x.toLong().toString() else "%.1f".format(Locale.US, x)

    // ---------------------------------------------------------------------
    // 3. Đọc đơn thuốc bằng AI
    // ---------------------------------------------------------------------
    private const val HE_THONG_DON_THUOC = """
Bạn là công cụ trích xuất dữ liệu từ ảnh đơn thuốc hoặc vỏ hộp thuốc. CHỈ lấy thông tin NHÌN THẤY RÕ trong ảnh, tuyệt đối KHÔNG suy đoán và KHÔNG bổ sung từ kiến thức bên ngoài.
Trả về DUY NHẤT một mảng JSON, mỗi phần tử là một loại thuốc với các trường:
- "tenThuoc": chuỗi, tên thuốc kèm hàm lượng nếu có (ví dụ "Metformin 500mg").
- "lieuLuong": chuỗi, lượng mỗi lần uống (ví dụ "1 viên"); nếu ảnh không ghi thì "".
- "ghiChu": chuỗi hoặc null, cách dùng ghi trong ảnh (ví dụ "Uống sau ăn").
- "gioGoiY": mảng chuỗi "HH:mm", chỉ khi ảnh ghi rõ buổi uống; quy đổi sáng=08:00, trưa=12:00, chiều=17:00, tối=20:00. Không thấy thì [].
- "soNgay": số nguyên hoặc null (số ngày dùng nếu ảnh ghi rõ).
Nếu ảnh không phải đơn thuốc/vỏ hộp thuốc hoặc không đọc được chữ, trả về [].
"""

    private val MAU_GIO = Regex("""^([01]\d|2[0-3]):[0-5]\d$""")

    suspend fun docDonThuoc(context: Context, anhUri: Uri): List<ThuocTuAnh> {
        val jpeg = withContext(Dispatchers.IO) { nenAnhThanhJpeg(context, anhUri) }
        val traLoi = GeminiClient.sinhNoiDung(
            lichSu = listOf(LuotChat("user", "Hãy trích xuất danh sách thuốc trong ảnh này.")),
            heThong = HE_THONG_DON_THUOC,
            anhJpeg = jpeg,
            traVeJson = true,
            nhietDo = 0.0
        )
        return phanTichJsonDonThuoc(traLoi)
    }

    internal fun phanTichJsonDonThuoc(tho: String): List<ThuocTuAnh> {
        // Phòng khi AI vẫn bọc trong ```json ... ```
        val sach = tho.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val mang: JSONArray = try {
            if (sach.startsWith("[")) JSONArray(sach)
            else {
                val obj = JSONObject(sach)
                obj.keys().asSequence().mapNotNull { obj.optJSONArray(it) }.firstOrNull() ?: JSONArray()
            }
        } catch (e: Exception) {
            throw LoiGemini("Không hiểu được kết quả AI trả về, hãy chụp lại ảnh rõ hơn.")
        }
        val ketQua = mutableListOf<ThuocTuAnh>()
        for (i in 0 until mang.length()) {
            val o = mang.optJSONObject(i) ?: continue
            val ten = o.optString("tenThuoc", "").trim()
            if (ten.isEmpty()) continue
            val gioList = mutableListOf<String>()
            o.optJSONArray("gioGoiY")?.let { g ->
                for (k in 0 until g.length()) {
                    val gio = g.optString(k, "").trim()
                    if (MAU_GIO.matches(gio) && gio !in gioList) gioList.add(gio)
                }
            }
            ketQua.add(
                ThuocTuAnh(
                    tenThuoc = ten,
                    lieuLuong = o.optString("lieuLuong", "").trim(),
                    ghiChu = if (o.isNull("ghiChu")) null else o.optString("ghiChu", "").trim().ifBlank { null },
                    gioGoiY = gioList.sorted(),
                    soNgay = if (o.isNull("soNgay")) null else o.optInt("soNgay", 0).takeIf { it in 1..365 }
                )
            )
        }
        return ketQua
    }

    /** Thu nhỏ ảnh (cạnh dài tối đa 1280px), xoay đúng chiều theo EXIF, nén JPEG để gửi nhanh và tiết kiệm. */
    private fun nenAnhThanhJpeg(context: Context, uri: Uri): ByteArray {
        val canDoc = context.contentResolver
        val kichThuoc = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        canDoc.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, kichThuoc) }
        var mau = 1
        val canhDai = maxOf(kichThuoc.outWidth, kichThuoc.outHeight)
        while (canhDai / mau > 2560) mau *= 2
        val tuyChon = BitmapFactory.Options().apply { inSampleSize = mau }
        var anh = canDoc.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, tuyChon) }
            ?: throw LoiGemini("Không mở được ảnh vừa chụp.")

        val gocXoay = try {
            canDoc.openInputStream(uri)?.use { luong ->
                when (ExifInterface(luong).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (e: Exception) {
            0f
        }
        val tiLe = 1280f / maxOf(anh.width, anh.height)
        if (gocXoay != 0f || tiLe < 1f) {
            val ma = Matrix().apply {
                if (tiLe < 1f) postScale(tiLe, tiLe)
                if (gocXoay != 0f) postRotate(gocXoay)
            }
            anh = Bitmap.createBitmap(anh, 0, 0, anh.width, anh.height, ma, true)
        }
        val ra = ByteArrayOutputStream()
        anh.compress(Bitmap.CompressFormat.JPEG, 85, ra)
        return ra.toByteArray()
    }
}

// Logic tro ly AI - Do Thi Thuy Trang

package com.nhom9.medminder.ai

import java.util.Locale

/**
 * Chuyển câu nói của người dùng (đã được Android chuyển thành chữ) thành thông tin thuốc.
 * Ví dụ: "Thêm thuốc Paracetamol 500mg mỗi lần 1 viên, uống lúc 8 giờ sáng và 8 giờ tối, sau ăn, trong 7 ngày".
 *
 * Ưu tiên nhờ Gemini (hiểu câu nói tự nhiên tốt hơn). Nếu chưa có khóa API hoặc lỗi mạng thì
 * dùng bộ tách cục bộ [tachCucBo] để chức năng vẫn chạy được khi offline.
 */
object GiongNoi {

    private const val HE_THONG = """
Bạn là công cụ trích xuất thông tin thuốc từ câu người dùng NÓI (đã chuyển thành chữ, có thể sai chính tả do nhận dạng giọng nói).
CHỈ lấy thông tin người dùng NÓI RÕ, tuyệt đối KHÔNG suy đoán hay bổ sung từ kiến thức bên ngoài.
Trả về DUY NHẤT một mảng JSON, mỗi phần tử là một loại thuốc với các trường:
- "tenThuoc": chuỗi, tên thuốc kèm hàm lượng nếu có (ví dụ "Metformin 500mg").
- "lieuLuong": chuỗi, lượng mỗi lần uống (ví dụ "1 viên"); không nói thì "".
- "ghiChu": chuỗi hoặc null, cách dùng (ví dụ "Uống sau ăn").
- "gioGoiY": mảng chuỗi "HH:mm" theo giờ người dùng nói; quy đổi: "8 giờ tối"=20:00, "7 giờ sáng"=07:00, "rưỡi"=:30. Nếu chỉ nói buổi: sáng=08:00, trưa=12:00, chiều=17:00, tối=20:00. Không nói thì [].
- "soNgay": số nguyên hoặc null (số ngày dùng nếu nói rõ).
Nếu câu nói không nhắc tới thuốc nào, trả về [].
"""

    suspend fun phanTich(cauNoi: String): List<ThuocTuAnh> {
        val sach = cauNoi.trim()
        if (sach.isEmpty()) return emptyList()
        if (GeminiClient.daCauHinhKhoa()) {
            try {
                val traLoi = GeminiClient.sinhNoiDung(
                    lichSu = listOf(LuotChat("user", sach)),
                    heThong = HE_THONG,
                    traVeJson = true,
                    nhietDo = 0.0
                )
                val kq = TroLyAi.phanTichJsonDonThuoc(traLoi)
                if (kq.isNotEmpty()) return kq
            } catch (_: Exception) {
                // Mất mạng / hết hạn mức: rơi xuống bộ tách cục bộ bên dưới.
            }
        }
        return tachCucBo(sach)?.let { listOf(it) } ?: emptyList()
    }

    // ------------------------------------------------------------------
    // Bộ tách cục bộ (không cần Internet)
    // ------------------------------------------------------------------

    private val MAU_LIEU = Regex(
        """(\d+(?:[.,]\d+)?|một|hai|ba|bốn|nửa)\s*(viên|ml|gói|ống|giọt|muỗng|thìa|lần xịt)""",
        RegexOption.IGNORE_CASE
    )
    private val MAU_GIO = Regex(
        """(\d{1,2})\s*(?:giờ|h|:)\s*(\d{1,2}|rưỡi)?\s*(?:phút)?\s*(sáng|trưa|chiều|tối|đêm)?""",
        RegexOption.IGNORE_CASE
    )
    private val MAU_SO_NGAY = Regex("""(?:trong|suốt|dùng)\s*(\d{1,3})\s*ngày""", RegexOption.IGNORE_CASE)
    private val MAU_BUOI = Regex("""\b(sáng|trưa|chiều|tối)\b""", RegexOption.IGNORE_CASE)
    private val MAU_GHI_CHU = Regex(
        """((?:sau|trước) (?:khi )?ăn(?: \d+ phút)?|khi đói|lúc đói|trong bữa ăn|trước khi ngủ)""",
        RegexOption.IGNORE_CASE
    )
    private val TIEN_TO = Regex("""^\s*(?:hãy\s+)?(?:thêm|nhập|tạo)?\s*(?:cho tôi\s+)?(?:thuốc|loại thuốc)?\s*""", RegexOption.IGNORE_CASE)
    private val DIEM_DUNG_TEN = Regex(
        """\s+(?:mỗi|ngày|liều|uống|dùng|lúc|vào|cứ|\d+\s*(?:viên|ml|gói|ống|giờ|h\b)|một viên|hai viên)""",
        RegexOption.IGNORE_CASE
    )

    internal fun tachCucBo(cau: String): ThuocTuAnh? {
        val van = cau.trim().replace(Regex("\\s+"), " ")

        val lieu = MAU_LIEU.find(van)?.let { chuanHoaLieu(it.groupValues[1], it.groupValues[2]) } ?: ""

        // Tên thuốc: phần đầu câu (bỏ "thêm thuốc") cho tới trước liều/giờ/từ khóa dùng thuốc.
        val sauTienTo = van.replace(TIEN_TO, "")
        val diemCat = DIEM_DUNG_TEN.find(sauTienTo)?.range?.first ?: sauTienTo.length
        val ten = sauTienTo.substring(0, diemCat).trim(' ', ',', '.')
        if (ten.isBlank()) return null
        val tenDep = ten.split(" ").joinToString(" ") { t ->
            t.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("vi")) else it.toString() }
        }

        val gio = linkedSetOf<String>()
        MAU_GIO.findAll(van).forEach { m ->
            val h = m.groupValues[1].toIntOrNull() ?: return@forEach
            val phut = when (val p = m.groupValues[2]) {
                "" -> 0
                "rưỡi" -> 30
                else -> p.toIntOrNull() ?: 0
            }
            val buoi = m.groupValues[3].lowercase()
            var gio24 = h
            if ((buoi == "chiều" || buoi == "tối") && h in 1..11) gio24 = h + 12
            if (buoi == "trưa" && h in 1..4) gio24 = h + 12
            if (buoi == "đêm" && h == 12) gio24 = 0
            if (gio24 in 0..23 && phut in 0..59) gio.add("%02d:%02d".format(gio24, phut))
        }
        if (gio.isEmpty()) {
            MAU_BUOI.findAll(van).forEach { m ->
                gio.add(
                    when (m.value.lowercase()) {
                        "sáng" -> "08:00"; "trưa" -> "12:00"; "chiều" -> "17:00"; else -> "20:00"
                    }
                )
            }
        }

        val ghiChu = MAU_GHI_CHU.find(van)?.value?.trim()?.replaceFirstChar { it.titlecase(Locale("vi")) }
        val soNgay = MAU_SO_NGAY.find(van)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it in 1..365 }

        return ThuocTuAnh(
            tenThuoc = tenDep,
            lieuLuong = lieu,
            ghiChu = ghiChu,
            gioGoiY = gio.sorted(),
            soNgay = soNgay
        )
    }

    private fun chuanHoaLieu(so: String, donVi: String): String {
        val soChuan = when (so.lowercase()) {
            "một" -> "1"; "hai" -> "2"; "ba" -> "3"; "bốn" -> "4"; "nửa" -> "1/2"
            else -> so
        }
        return "$soChuan ${donVi.lowercase()}"
    }
}

// Module nhap lieu bang giong noi - Do Thi Thuy Trang

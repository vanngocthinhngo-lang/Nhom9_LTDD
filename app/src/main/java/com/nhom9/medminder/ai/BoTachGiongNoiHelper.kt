package com.nhom9.medminder.ai

import java.util.Locale

data class ThongTinThuocTuGiongNoi(
    val tenThuoc: String,
    val lieuLuong: String,
    val ghiChu: String,
    val gioGoiY: List<String>,
    val soNgay: Int?
)

object BoTachGiongNoiHelper {

    private val TU_KHOA_BUOI_GIO = mapOf(
        "sáng sớm" to "06:30",
        "buổi sáng" to "07:30",
        "sáng" to "08:00",
        "trưa" to "12:00",
        "buổi trưa" to "12:00",
        "chiều" to "17:00",
        "buổi chiều" to "17:00",
        "tối" to "20:00",
        "buổi tối" to "20:00",
        "trước khi ngủ" to "22:00",
        "đêm" to "21:30"
    )

    private val TU_KHOA_CACH_DUNG = listOf(
        "sau ăn", "sau bữa ăn", "trước ăn", "trước bữa ăn",
        "trong bữa ăn", "khi đói", "sau khi ăn sáng",
        "sau khi ăn tối", "uống nhiều nước", "ngậm dưới lưỡi"
    )

    private val REGEX_GIO_CU_THE = Regex(
        """(\d{1,2})\s*(giờ|h|:)\s*(\d{1,2}|rưỡi)?\s*(sáng|trưa|chiều|tối|đêm)?""",
        RegexOption.IGNORE_CASE
    )

    private val REGEX_LIEU_LUONG = Regex(
        """(\d+(?:[.,]\d+)?|một|nửa|hai|ba)\s*(viên|gói|ống|ml|giọt|muỗng|thìa|lọ|liều)""",
        RegexOption.IGNORE_CASE
    )

    private val REGEX_SO_NGAY = Regex(
        """(trong|suốt|kéo dài)\s*(\d+)\s*(ngày|tuần|tháng)""",
        RegexOption.IGNORE_CASE
    )

    fun phanTichCauNoi(cauNoiGoc: String): ThongTinThuocTuGiongNoi {
        val cau = chuanHoaVanBan(cauNoiGoc)
        val gioList = trichXuatDanhSachGio(cau)
        val lieuLuong = trichXuatLieuLuong(cau)
        val ghiChu = trichXuatGhiChu(cau)
        val soNgay = trichXuatSoNgay(cau)
        val tenThuoc = trichXuatTenThuoc(cau)

        return ThongTinThuocTuGiongNoi(
            tenThuoc = tenThuoc,
            lieuLuong = lieuLuong,
            ghiChu = ghiChu,
            gioGoiY = gioList.ifEmpty { listOf("08:00") },
            soNgay = soNgay
        )
    }

    fun chuanHoaVanBan(vanBan: String): String {
        return vanBan
            .trim()
            .lowercase(Locale("vi", "VN"))
            .replace(Regex("""\s+"""), " ")
    }

    fun trichXuatDanhSachGio(cau: String): List<String> {
        val ketQua = linkedSetOf<String>()
        REGEX_GIO_CU_THE.findAll(cau).forEach { match ->
            var gio = match.groupValues[1].toIntOrNull() ?: return@forEach
            val phutRaw = match.groupValues[3]
            val buoi = match.groupValues[4]
            val phut = when {
                phutRaw.equals("rưỡi", ignoreCase = true) -> 30
                phutRaw.isNotBlank() -> phutRaw.toIntOrNull()?.coerceIn(0, 59) ?: 0
                else -> 0
            }
            if ((buoi == "chiều" || buoi == "tối" || buoi == "đêm") && gio in 1..11) {
                gio += 12
            } else if (buoi == "sáng" && gio == 12) {
                gio = 0
            }
            if (gio in 0..23) {
                ketQua.add(String.format(Locale.US, "%02d:%02d", gio, phut))
            }
        }
        if (ketQua.isEmpty()) {
            TU_KHOA_BUOI_GIO.forEach { (tuKhoa, gioMacDinh) ->
                if (cau.contains(tuKhoa)) ketQua.add(gioMacDinh)
            }
        }
        return ketQua.sorted()
    }

    fun trichXuatLieuLuong(cau: String): String {
        val match = REGEX_LIEU_LUONG.find(cau) ?: return ""
        val soLuong = when (match.groupValues[1]) {
            "một" -> "1"
            "hai" -> "2"
            "ba" -> "3"
            "nửa" -> "0.5"
            else -> match.groupValues[1].replace(",", ".")
        }
        return "$soLuong ${match.groupValues[2]}"
    }

    fun trichXuatGhiChu(cau: String): String {
        val ghiChuTimThay = TU_KHOA_CACH_DUNG.filter { cau.contains(it) }
        return if (ghiChuTimThay.isEmpty()) "" else ghiChuTimThay.joinToString(", ").replaceFirstChar { it.uppercase() }
    }

    fun trichXuatSoNgay(cau: String): Int? {
        val match = REGEX_SO_NGAY.find(cau) ?: return null
        val so = match.groupValues[2].toIntOrNull() ?: return null
        return when (match.groupValues[3]) {
            "tuần" -> so * 7
            "tháng" -> so * 30
            else -> so
        }
    }

    fun trichXuatTenThuoc(cau: String): String {
        val loaiBo = listOf(
            "thêm thuốc", "nhắc uống thuốc", "uống thuốc", "nhắc tôi uống",
            "mỗi lần", "uống lúc", "vào lúc", "ngày", "trong"
        )
        var ketQua = cau
        loaiBo.forEach { ketQua = ketQua.replace(it, "") }
        ketQua = REGEX_LIEU_LUONG.replace(ketQua, "")
        ketQua = REGEX_GIO_CU_THE.replace(ketQua, "")
        ketQua = REGEX_SO_NGAY.replace(ketQua, "")
        TU_KHOA_CACH_DUNG.forEach { ketQua = ketQua.replace(it, "") }
        return ketQua.replace(Regex("""[,.;:]+"""), " ").replace(Regex("""\s+"""), " ").trim().replaceFirstChar { it.uppercase() }
    }
}

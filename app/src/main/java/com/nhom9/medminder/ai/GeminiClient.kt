package com.nhom9.medminder.ai

import android.util.Base64
import com.nhom9.medminder.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Lỗi có thông điệp tiếng Việt, hiển thị thẳng cho người dùng. */
class LoiGemini(val thongDiep: String) : Exception(thongDiep)

/** Một lượt hội thoại. [vaiTro] là "user" hoặc "model". */
data class LuotChat(val vaiTro: String, val noiDung: String)

/**
 * Gọi Gemini API bằng REST (HttpURLConnection + org.json có sẵn trong Android),
 * KHÔNG cần thêm thư viện nào vào Gradle.
 *
 * Khóa API và tên model được đọc từ local.properties (xem app/build.gradle.kts)
 * và đưa vào BuildConfig lúc biên dịch.
 */
object GeminiClient {
    private const val URL_GOC = "https://generativelanguage.googleapis.com/v1beta/models"

    fun daCauHinhKhoa(): Boolean = BuildConfig.GEMINI_API_KEY.isNotBlank()

    const val THONG_BAO_CHUA_CO_KHOA =
        "Chưa cấu hình khóa Gemini API. Hãy thêm GEMINI_API_KEY vào file local.properties " +
            "rồi build lại ứng dụng (xem file HUONG_DAN_AI.md)."

    /**
     * Gửi hội thoại [lichSu] (lượt cuối phải là "user") và trả về văn bản AI trả lời.
     *
     * @param heThong   chỉ dẫn hệ thống (vai trò, quy tắc an toàn)
     * @param anhJpeg   ảnh JPEG đính kèm vào lượt user cuối (dùng cho đọc đơn thuốc)
     * @param traVeJson ép AI trả về JSON thuần
     */
    suspend fun sinhNoiDung(
        lichSu: List<LuotChat>,
        heThong: String? = null,
        anhJpeg: ByteArray? = null,
        traVeJson: Boolean = false,
        nhietDo: Double = 0.4
    ): String = withContext(Dispatchers.IO) {
        val khoa = BuildConfig.GEMINI_API_KEY
        if (khoa.isBlank()) throw LoiGemini(THONG_BAO_CHUA_CO_KHOA)

        val thanKhung = JSONObject()
        if (heThong != null) {
            thanKhung.put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", heThong)))
            )
        }
        val contents = JSONArray()
        lichSu.forEachIndexed { i, luot ->
            val parts = JSONArray().put(JSONObject().put("text", luot.noiDung))
            if (anhJpeg != null && i == lichSu.lastIndex && luot.vaiTro == "user") {
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject()
                            .put("mimeType", "image/jpeg")
                            .put("data", Base64.encodeToString(anhJpeg, Base64.NO_WRAP))
                    )
                )
            }
            contents.put(JSONObject().put("role", luot.vaiTro).put("parts", parts))
        }
        thanKhung.put("contents", contents)
        val cauHinhSinh = JSONObject().put("temperature", nhietDo)
        if (traVeJson) cauHinhSinh.put("responseMimeType", "application/json")
        thanKhung.put("generationConfig", cauHinhSinh)

        val ketNoi = URL("$URL_GOC/${BuildConfig.GEMINI_MODEL}:generateContent")
            .openConnection() as HttpURLConnection
        try {
            ketNoi.requestMethod = "POST"
            ketNoi.connectTimeout = 15_000
            ketNoi.readTimeout = 60_000
            ketNoi.doOutput = true
            ketNoi.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            // Khóa đặt trong header (không để trên URL để tránh bị lộ trong log).
            ketNoi.setRequestProperty("x-goog-api-key", khoa)

            ketNoi.outputStream.use { it.write(thanKhung.toString().toByteArray(Charsets.UTF_8)) }

            val ma = ketNoi.responseCode
            val luong = if (ma in 200..299) ketNoi.inputStream else ketNoi.errorStream
            val noiDung = luong?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            if (ma !in 200..299) throw LoiGemini(dichLoi(ma, noiDung))
            traVeVanBan(noiDung)
        } catch (e: LoiGemini) {
            throw e
        } catch (e: IOException) {
            throw LoiGemini("Không kết nối được tới máy chủ AI. Hãy kiểm tra Internet rồi thử lại.")
        } finally {
            ketNoi.disconnect()
        }
    }

    private fun traVeVanBan(json: String): String {
        val goc = try {
            JSONObject(json)
        } catch (e: Exception) {
            throw LoiGemini("Phản hồi từ AI không hợp lệ.")
        }
        val ungVien = goc.optJSONArray("candidates")
        if (ungVien == null || ungVien.length() == 0) {
            val lyDoChan = goc.optJSONObject("promptFeedback")?.optString("blockReason").orEmpty()
            throw LoiGemini(
                if (lyDoChan.isNotBlank()) "AI từ chối xử lý yêu cầu này ($lyDoChan)."
                else "AI không trả về nội dung nào."
            )
        }
        val parts = ungVien.getJSONObject(0).optJSONObject("content")?.optJSONArray("parts")
        val sb = StringBuilder()
        if (parts != null) {
            for (i in 0 until parts.length()) {
                val phan = parts.getJSONObject(i)
                // Bỏ qua phần "suy nghĩ" nội bộ của model (nếu có).
                if (!phan.optBoolean("thought", false)) sb.append(phan.optString("text", ""))
            }
        }
        val ketQua = sb.toString().trim()
        if (ketQua.isEmpty()) throw LoiGemini("AI không trả về nội dung nào, hãy thử lại.")
        return ketQua
    }

    private fun dichLoi(ma: Int, noiDung: String): String {
        val goc = try {
            JSONObject(noiDung).optJSONObject("error")?.optString("message").orEmpty()
        } catch (e: Exception) {
            ""
        }
        return when {
            ma == 400 && goc.contains("API key", ignoreCase = true) ->
                "Khóa Gemini API không hợp lệ. Hãy kiểm tra lại GEMINI_API_KEY trong local.properties."
            ma == 400 -> "Yêu cầu không hợp lệ: ${goc.take(160)}"
            ma == 401 || ma == 403 ->
                "Khóa API không có quyền sử dụng Gemini hoặc bị chặn theo khu vực/dự án."
            ma == 404 ->
                "Không tìm thấy model \"${BuildConfig.GEMINI_MODEL}\". Hãy sửa GEMINI_MODEL trong local.properties."
            ma == 429 -> "Đã hết hạn mức miễn phí của Gemini (theo phút hoặc theo ngày). Hãy đợi một lúc rồi thử lại."
            ma >= 500 -> "Máy chủ Gemini đang quá tải, hãy thử lại sau ít phút."
            else -> "Lỗi $ma từ Gemini: ${goc.take(160)}"
        }
    }
}

// Ket noi API Gemini AI - Do Thi Thuy Trang

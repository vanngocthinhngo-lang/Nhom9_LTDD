package com.nhom9.medminder.ocr

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Bọc ML Kit Text Recognition (đọc chữ trong ảnh - OCR) thành 1 hàm suspend đơn giản.
 *
 * LƯU Ý QUAN TRỌNG:
 * Đây là OCR — chỉ đọc CHỮ IN có trong ảnh (tên thuốc, hàm lượng... in trên đơn thuốc
 * hoặc vỏ hộp), KHÔNG PHẢI là AI nhận diện chính xác "đây là thuốc gì" từ hình ảnh
 * viên thuốc/hộp thuốc. Việc nhận diện thuốc bằng thị giác máy tính thật sự cần một
 * mô hình chuyên biệt huấn luyện trên dữ liệu dược phẩm, độ chính xác không tuyệt đối
 * và có thể gây nhầm lẫn nguy hiểm nếu tự động điền sai. Vì vậy hàm này chỉ trả về danh
 * sách các dòng chữ đọc được để NGƯỜI DÙNG tự chọn dòng đúng, ứng dụng không tự
 * khẳng định kết quả.
 *
 * @return danh sách các dòng văn bản đọc được trong ảnh (có thể rỗng nếu không đọc được gì).
 */
suspend fun nhanDangVanBanTuAnh(context: Context, anhUri: Uri): List<String> =
    suspendCancellableCoroutine { tiepTuc ->
        try {
            val anhDauVao = InputImage.fromFilePath(context, anhUri)
            val boNhanDang = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
            boNhanDang.process(anhDauVao)
                .addOnSuccessListener { ketQua ->
                    val cacDong = ketQua.textBlocks
                        .flatMap { khoi -> khoi.lines }
                        .map { dong -> dong.text.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    tiepTuc.resume(cacDong)
                }
                .addOnFailureListener { loi -> tiepTuc.resumeWithException(loi) }
        } catch (loi: Exception) {
            tiepTuc.resumeWithException(loi)
        }
    }

// Module nhan dang van ban don thuoc (OCR) - Do Thi Thuy Trang

package com.nhom9.medminder.util

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Xác thực sinh trắc học của hệ thống Android (khuôn mặt hoặc vân tay mà người dùng đã đăng ký
 * trong Cài đặt điện thoại). App KHÔNG tự lưu hay so khớp ảnh khuôn mặt - việc đó do hệ điều hành
 * làm, nên an toàn hơn và không đụng tới dữ liệu sinh trắc của người dùng.
 *
 * Dùng BIOMETRIC_WEAK để chấp nhận cả mở khóa khuôn mặt (nhiều máy xếp loại "weak").
 */
object SinhTracHelper {
    private const val LOAI = BIOMETRIC_STRONG or BIOMETRIC_WEAK

    /** Máy có phần cứng và đã đăng ký ít nhất một khuôn mặt / vân tay hay chưa. */
    fun trangThai(context: Context): TrangThai =
        when (BiometricManager.from(context).canAuthenticate(LOAI)) {
            BiometricManager.BIOMETRIC_SUCCESS -> TrangThai.SAN_SANG
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> TrangThai.CHUA_DANG_KY
            else -> TrangThai.KHONG_HO_TRO
        }

    enum class TrangThai(val thongDiep: String) {
        SAN_SANG(""),
        CHUA_DANG_KY("Máy chưa đăng ký khuôn mặt hoặc vân tay. Hãy vào Cài đặt điện thoại > Bảo mật để thêm."),
        KHONG_HO_TRO("Máy này không hỗ trợ xác thực khuôn mặt / vân tay.")
    }

    /** Lấy FragmentActivity từ Context của Compose (BiometricPrompt bắt buộc cần). */
    fun timActivity(context: Context): FragmentActivity? {
        var c: Context? = context
        while (c is ContextWrapper) {
            if (c is FragmentActivity) return c
            c = c.baseContext
        }
        return null
    }

    fun xacThuc(
        activity: FragmentActivity,
        tieuDe: String,
        moTa: String,
        onThanhCong: () -> Unit,
        onLoi: (String) -> Unit
    ) {
        val callback = object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onThanhCong()
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                // Người dùng tự hủy thì không báo lỗi.
                if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                    errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                    errorCode == BiometricPrompt.ERROR_CANCELED
                ) return
                onLoi(errString.toString())
            }
            // onAuthenticationFailed (sai mặt 1 lần): hệ thống tự cho thử lại, không cần xử lý.
        }
        val prompt = BiometricPrompt(activity, ContextCompat.getMainExecutor(activity), callback)
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(tieuDe)
            .setSubtitle(moTa)
            .setAllowedAuthenticators(LOAI)
            .setNegativeButtonText("Dùng mật khẩu")
            .build()
        prompt.authenticate(info)
    }
}

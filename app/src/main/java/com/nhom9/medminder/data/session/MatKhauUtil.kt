package com.nhom9.medminder.data.session

import java.security.MessageDigest

/** Băm mật khẩu bằng SHA-256 trước khi lưu / so sánh trong CSDL cục bộ. */
object MatKhauUtil {
    fun bam(matKhauThuong: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest(matKhauThuong.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

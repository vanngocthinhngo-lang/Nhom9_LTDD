package com.nhom9.medminder.data.session

import android.content.Context

/**
 * Lưu tài khoản đã bật "Đăng nhập bằng khuôn mặt / vân tay" trên máy này.
 * Dùng file riêng (khác SessionManager) để KHÔNG bị xóa khi đăng xuất - nếu không thì
 * sau khi đăng xuất sẽ không còn gì để đăng nhập nhanh.
 * Mỗi máy chỉ gắn với MỘT tài khoản.
 */
object SinhTracPrefs {
    private const val TEN_FILE = "medminder_sinh_trac"
    private const val KHOA_ID = "nguoi_dung_id"
    private const val KHOA_EMAIL = "email"
    private const val KHONG_CO = -1

    fun bat(context: Context, nguoiDungId: Int, email: String) {
        prefs(context).edit().putInt(KHOA_ID, nguoiDungId).putString(KHOA_EMAIL, email).apply()
    }

    fun tat(context: Context) {
        prefs(context).edit().clear().apply()
        com.nhom9.medminder.lan.LanApi.clearBiometric(context)
    }

    fun nguoiDungId(context: Context): Int? =
        prefs(context).getInt(KHOA_ID, KHONG_CO).takeIf { it != KHONG_CO }

    fun email(context: Context): String? = prefs(context).getString(KHOA_EMAIL, null)

    fun daBat(context: Context): Boolean = nguoiDungId(context) != null

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(TEN_FILE, Context.MODE_PRIVATE)
}

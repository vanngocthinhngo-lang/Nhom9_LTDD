package com.nhom9.medminder.data.session

import android.content.Context

/**
 * Quản lý phiên đăng nhập cục bộ bằng SharedPreferences.
 * Lưu id của người dùng đang đăng nhập để các màn hình (Trang chủ, Thêm thuốc,
 * Lịch sử, Sức khỏe, Người thân...) dùng thay cho việc hard-code nguoiDungId = 1
 * như bản skeleton trước đó.
 */
object SessionManager {
    private const val TEN_FILE = "medminder_phien_dang_nhap"
    private const val KHOA_NGUOI_DUNG_ID = "nguoi_dung_id"
    private const val KHOA_EMAIL = "email"
    private const val KHOA_VAI_TRO = "vai_tro"
    private const val KHONG_CO_ID = -1

    /** Id người dùng demo mặc định (được MedMinderApp khởi tạo sẵn), dùng cho nút "Dùng thử". */
    const val ID_NGUOI_DUNG_DEMO = 1

    fun luuPhien(context: Context, nguoiDungId: Int, email: String, vaiTro: String) {
        prefs(context).edit()
            .putInt(KHOA_NGUOI_DUNG_ID, nguoiDungId)
            .putString(KHOA_EMAIL, email)
            .putString(KHOA_VAI_TRO, vaiTro)
            .apply()
    }

    fun layNguoiDungIdHienTai(context: Context): Int? {
        val id = prefs(context).getInt(KHOA_NGUOI_DUNG_ID, KHONG_CO_ID)
        return if (id == KHONG_CO_ID) null else id
    }

    fun layEmailHienTai(context: Context): String? = prefs(context).getString(KHOA_EMAIL, null)

    /** Tên vai trò ("benh_nhan" | "nguoi_than" | "admin") của phiên đang đăng nhập, null nếu chưa đăng nhập. */
    fun layVaiTroHienTai(context: Context): String? = prefs(context).getString(KHOA_VAI_TRO, null)

    fun daDangNhap(context: Context): Boolean = layNguoiDungIdHienTai(context) != null

    fun xoaPhien(context: Context) {
        com.nhom9.medminder.lan.LanApi.clear(context)
        prefs(context).edit().clear().apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(TEN_FILE, Context.MODE_PRIVATE)
}

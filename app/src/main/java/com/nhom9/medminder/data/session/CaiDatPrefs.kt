package com.nhom9.medminder.data.session

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Lựa chọn giao diện sáng/tối của người dùng. */
enum class CheDoGiaoDien {
    HE_THONG, SANG, TOI
}

/**
 * Lưu các cài đặt hiển thị của người dùng (SharedPreferences) và phát ra dưới dạng
 * StateFlow để MỌI màn hình (đặc biệt là MedMinderTheme ở gốc cây Compose) tự động
 * cập nhật ngay khi người dùng bật/tắt ở màn hình Cài đặt — không cần khởi động lại app.
 */
object CaiDatPrefs {
    private const val TEN_FILE = "medminder_cai_dat"
    private const val KHOA_CHU_DO_CHU_LON = "chu_do_chu_lon"
    private const val KHOA_CHE_DO_GIAO_DIEN = "che_do_giao_dien"

    private val _chuDoChuLon = MutableStateFlow(false)
    /** true = đang bật chế độ chữ lớn cho người già. */
    val chuDoChuLon: StateFlow<Boolean> = _chuDoChuLon.asStateFlow()

    private val _cheDoGiaoDien = MutableStateFlow(CheDoGiaoDien.HE_THONG)
    /** Giao diện Sáng / Tối / Theo hệ thống, áp dụng ngay cho MedMinderTheme. */
    val cheDoGiaoDien: StateFlow<CheDoGiaoDien> = _cheDoGiaoDien.asStateFlow()

    /** Gọi 1 lần lúc mở app (MainActivity.onCreate) để nạp giá trị đã lưu từ lần trước. */
    fun khoiTao(context: Context) {
        val p = prefs(context)
        _chuDoChuLon.value = p.getBoolean(KHOA_CHU_DO_CHU_LON, false)
        _cheDoGiaoDien.value = runCatching {
            CheDoGiaoDien.valueOf(p.getString(KHOA_CHE_DO_GIAO_DIEN, CheDoGiaoDien.HE_THONG.name)!!)
        }.getOrDefault(CheDoGiaoDien.HE_THONG)
    }

    fun datChuDoChuLon(context: Context, batTat: Boolean) {
        prefs(context).edit().putBoolean(KHOA_CHU_DO_CHU_LON, batTat).apply()
        _chuDoChuLon.value = batTat
    }

    fun datCheDoGiaoDien(context: Context, cheDo: CheDoGiaoDien) {
        prefs(context).edit().putString(KHOA_CHE_DO_GIAO_DIEN, cheDo.name).apply()
        _cheDoGiaoDien.value = cheDo
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(TEN_FILE, Context.MODE_PRIVATE)
}

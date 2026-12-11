package com.nhom9.medminder.ui.screens.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.dao.NhatKyHeThong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Admin > Nhật ký uống thuốc: xem lượt uống của MỌI người dùng, lọc theo trạng thái
 * (đã uống / bỏ qua / bỏ lỡ) và tìm theo tên người dùng, email hoặc tên thuốc.
 * Bộ lọc ban đầu lấy từ tham số điều hướng "trangThai" (bấm vào thẻ thống kê ở trang chủ Admin).
 */
class AdminNhatKyViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(app) {
    private val db = (app as MedMinderApp).database

    private val _loc = MutableStateFlow(savedStateHandle.get<String>("trangThai") ?: LOC_TAT_CA)
    /** "all" | "da_uong" | "bo_qua" | "bo_lo" */
    val loc: StateFlow<String> = _loc.asStateFlow()

    private val _tuKhoa = MutableStateFlow("")
    val tuKhoa: StateFlow<String> = _tuKhoa.asStateFlow()

    private val tatCa: StateFlow<List<NhatKyHeThong>> = db.lichSuUongDao().layNhatKyToanHeThong()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val danhSach: StateFlow<List<NhatKyHeThong>> =
        combine(tatCa, _loc, _tuKhoa) { ds, loc, tu ->
            val k = tu.trim()
            ds.filter { nk ->
                val dungTrangThai = loc == LOC_TAT_CA || nk.lichSu.trangThai == loc
                val khopTuKhoa = k.isEmpty() ||
                    nk.hoTen.contains(k, ignoreCase = true) ||
                    nk.email.contains(k, ignoreCase = true) ||
                    nk.tenThuoc.contains(k, ignoreCase = true)
                dungTrangThai && khopTuKhoa
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun datLoc(loc: String) { _loc.value = loc }
    fun datTuKhoa(tuKhoa: String) { _tuKhoa.value = tuKhoa }

    companion object {
        const val LOC_TAT_CA = "all"
    }
}

package com.nhom9.medminder.ui.screens.danhsachthuoc

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.Thuoc
import com.nhom9.medminder.data.session.SessionManager
import com.nhom9.medminder.reminder.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class DanhSachThuocViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val repo = medApp.thuocRepository
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    private val _danhSach = MutableStateFlow<List<Thuoc>>(emptyList())
    val danhSach: StateFlow<List<Thuoc>> = _danhSach.asStateFlow()

    init {
        viewModelScope.launch {
            repo.danhSachThuoc(nguoiDungId).collect { _danhSach.value = it }
        }
    }

    /**
     * Xóa 1 thuốc đã lưu: hủy toàn bộ báo thức đang đặt cho thuốc này trước,
     * rồi mới xóa bản ghi Thuoc (Room sẽ tự xóa các dòng LichUongThuoc / LichSuUong
     * liên quan nhờ khóa ngoại CASCADE).
     */
    fun xoaThuoc(thuoc: Thuoc) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val danhSachLich = repo.lichTheoThuoc(thuoc.id).first()
                danhSachLich.forEach { AlarmScheduler.huyLich(medApp, it.id) }
                repo.xoaThuoc(thuoc)
            }
        }
    }
}

package com.nhom9.medminder.ui.screens.chitietthuoc

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.LichUongThuoc
import com.nhom9.medminder.data.entity.Thuoc
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Dữ liệu cho màn hình "Chi tiết thuốc" — mở ra khi bấm vào 1 thuốc (ở Trang chủ hoặc Danh
 * sách thuốc) để biết rõ ĐANG UỐNG THUỐC LOẠI NÀO: tên đầy đủ, liều dùng, ghi chú/hướng dẫn,
 * và toàn bộ các khung giờ nhắc trong ngày của thuốc đó.
 */
class ChiTietThuocViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val repo = medApp.thuocRepository

    private val _thuoc = MutableStateFlow<Thuoc?>(null)
    val thuoc: StateFlow<Thuoc?> = _thuoc.asStateFlow()

    private val _danhSachGio = MutableStateFlow<List<LichUongThuoc>>(emptyList())
    val danhSachGio: StateFlow<List<LichUongThuoc>> = _danhSachGio.asStateFlow()

    private var jobGio: Job? = null

    fun taiThuoc(thuocId: Int) {
        viewModelScope.launch {
            _thuoc.value = withContext(Dispatchers.IO) { repo.layThuocTheoId(thuocId) }
        }
        jobGio?.cancel()
        jobGio = viewModelScope.launch {
            repo.lichTheoThuoc(thuocId).collect { _danhSachGio.value = it.sortedBy { lich -> lich.gio } }
        }
    }
}

package com.nhom9.medminder.ui.screens.thongbao

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.ThongBao
import com.nhom9.medminder.data.session.SessionManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Trung tâm thông báo: gộp TẤT CẢ các ThongBao đã được các nơi trong app ghi vào (lời mời
 * người thân, cảnh báo bỏ lỡ liều — kể cả của bệnh nhân mình đang theo dõi, cảnh báo chỉ số
 * sức khỏe vượt ngưỡng, thông báo hệ thống) — trước đây các dòng này được ghi vào bảng
 * ThongBao nhưng KHÔNG có màn hình nào hiển thị lại, nên tính năng cảnh báo coi như vô hình
 * với người dùng. Màn hình này lấp đúng khoảng trống đó.
 */
class ThongBaoViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val thongBaoDao = medApp.database.thongBaoDao()
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    val danhSach: StateFlow<List<ThongBao>> = thongBaoDao.layTheoNguoiNhan(nguoiDungId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun danhDauDaXem(id: Int) {
        viewModelScope.launch { thongBaoDao.danhDauDaXem(id) }
    }
}

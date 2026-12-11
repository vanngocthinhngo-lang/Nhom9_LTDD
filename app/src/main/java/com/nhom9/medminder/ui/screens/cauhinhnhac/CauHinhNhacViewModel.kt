package com.nhom9.medminder.ui.screens.cauhinhnhac

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.CauHinhNhac
import com.nhom9.medminder.data.session.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Trước đây "Rung khi nhắc" và "Gửi cảnh báo cho người thân khi bỏ lỡ liều" chỉ là 2 biến
 * mutableStateOf CỤC BỘ trong CaiDatScreen — bật/tắt xong không hề được lưu (mở lại app là
 * mất) và cũng không nơi nào trong app đọc lại 2 giá trị này để áp dụng thật sự.
 * ViewModel này thay thế bằng dữ liệu thật, lưu trong bảng CauHinhNhac (Room) và được
 * ReminderBroadcastReceiver / MissedDoseReceiver đọc lại mỗi khi xử lý báo thức.
 */
class CauHinhNhacViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val dao = medApp.database.cauHinhNhacDao()
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    val cauHinh: StateFlow<CauHinhNhac> = dao.quanSat(nguoiDungId)
        .map { it ?: CauHinhNhac(nguoiDungId = nguoiDungId) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CauHinhNhac(nguoiDungId = nguoiDungId))

    fun luu(thoiGianNhacLai: Int, amThanh: String, rung: Boolean, guiCanhBaoNguoiThan: Boolean) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                dao.luu(
                    CauHinhNhac(
                        nguoiDungId = nguoiDungId,
                        thoiGianNhacLai = thoiGianNhacLai,
                        amThanh = amThanh,
                        rung = rung,
                        guiCanhBaoNguoiThan = guiCanhBaoNguoiThan
                    )
                )
                // Âm thanh của kênh thông báo "bỏ lỡ" chỉ đổi được nếu xóa + tạo lại kênh
                // (giới hạn của Android 8.0+) — xem ghi chú trong MedMinderApp.taoLaiKenhBoLo.
                medApp.taoLaiKenhBoLo(amThanh)
            }
        }
    }
}

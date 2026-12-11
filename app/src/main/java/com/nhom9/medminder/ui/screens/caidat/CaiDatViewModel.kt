package com.nhom9.medminder.ui.screens.caidat

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.NguoiDung
import com.nhom9.medminder.data.session.MatKhauUtil
import com.nhom9.medminder.data.session.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class CaiDatViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    private val _nguoiDungHienTai = MutableStateFlow<NguoiDung?>(null)
    val nguoiDungHienTai: StateFlow<NguoiDung?> = _nguoiDungHienTai.asStateFlow()

    /** Số lời mời người thân đang chờ tài khoản này xác nhận - dùng để hiện chấm đỏ (badge). */
    val soLoiMoiDangCho: StateFlow<Int> = medApp.database.lienKetNguoiThanDao()
        .layLoiMoiDangCho(nguoiDungId)
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    /** Số thông báo chưa xem (lời mời, cảnh báo bỏ lỡ liều, cảnh báo chỉ số...) - hiện badge ở mục "Thông báo". */
    val soThongBaoChuaXem: StateFlow<Int> = medApp.database.thongBaoDao()
        .demChuaXem(nguoiDungId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            medApp.database.nguoiDungDao().quanSatNguoiDung(nguoiDungId)
                .collect { _nguoiDungHienTai.value = it }
        }
    }

    /** Đổi họ tên hiển thị của tài khoản đang đăng nhập. */
    fun capNhatHoTen(hoTenMoi: String, onKetQua: (thanhCong: Boolean, thongDiep: String) -> Unit) {
        val ten = hoTenMoi.trim()
        if (ten.isBlank()) {
            onKetQua(false, "Họ tên không được để trống")
            return
        }
        viewModelScope.launch {
            val ketQua = withContext(Dispatchers.IO) {
                val dao = medApp.database.nguoiDungDao()
                val nd = dao.layTheoId(nguoiDungId)
                if (nd == null) false to "Không tìm thấy tài khoản"
                else {
                    dao.update(nd.copy(hoTen = ten))
                    true to "Đã cập nhật hồ sơ"
                }
            }
            onKetQua(ketQua.first, ketQua.second)
        }
    }

    /** Đổi mật khẩu: phải nhập đúng mật khẩu hiện tại, mật khẩu mới tối thiểu 6 ký tự. */
    fun doiMatKhau(
        matKhauCu: String,
        matKhauMoi: String,
        xacNhan: String,
        onKetQua: (thanhCong: Boolean, thongDiep: String) -> Unit
    ) {
        when {
            matKhauCu.isBlank() || matKhauMoi.isBlank() -> {
                onKetQua(false, "Vui lòng nhập đầy đủ mật khẩu"); return
            }
            matKhauMoi.length < 6 -> {
                onKetQua(false, "Mật khẩu mới cần tối thiểu 6 ký tự"); return
            }
            matKhauMoi != xacNhan -> {
                onKetQua(false, "Mật khẩu xác nhận không khớp"); return
            }
            matKhauMoi == matKhauCu -> {
                onKetQua(false, "Mật khẩu mới phải khác mật khẩu hiện tại"); return
            }
        }
        viewModelScope.launch {
            val ketQua = withContext(Dispatchers.IO) {
                val dao = medApp.database.nguoiDungDao()
                val nd = dao.layTheoId(nguoiDungId)
                when {
                    nd == null -> false to "Không tìm thấy tài khoản"
                    nd.matKhau.isEmpty() ->
                        false to "Tài khoản dùng thử không có mật khẩu. Hãy tạo tài khoản mới để dùng chức năng này."
                    nd.matKhau != MatKhauUtil.bam(matKhauCu) -> false to "Mật khẩu hiện tại không đúng"
                    else -> {
                        dao.update(nd.copy(matKhau = MatKhauUtil.bam(matKhauMoi)))
                        true to "Đổi mật khẩu thành công"
                    }
                }
            }
            onKetQua(ketQua.first, ketQua.second)
        }
    }

    /** Xóa phiên đăng nhập cục bộ. Màn hình gọi hàm điều hướng về Đăng nhập sau khi gọi hàm này. */
    fun dangXuat() {
        SessionManager.xoaPhien(medApp)
    }
}

package com.nhom9.medminder.ui.screens.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.dao.LienKetKemTen
import com.nhom9.medminder.data.dao.LichSuKemThuoc
import com.nhom9.medminder.data.dao.NguoiDungKemVaiTro
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.data.entity.Thuoc
import com.nhom9.medminder.data.entity.VaiTro
import com.nhom9.medminder.data.entity.VaiTroConst
import com.nhom9.medminder.data.session.MatKhauUtil
import com.nhom9.medminder.data.session.SessionManager
import com.nhom9.medminder.reminder.AlarmScheduler
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Thống kê tuân thủ uống thuốc của 1 người dùng. */
data class ThongKeTuanThu(val daUong: Int, val boQua: Int, val boLo: Int) {
    val tong: Int get() = daUong + boQua + boLo
    val tyLeTuanThu: Int get() = if (tong == 0) 0 else (daUong * 100) / tong
}

/** Dữ liệu cho màn hình Admin > Chi tiết người dùng. id lấy từ tham số điều hướng "nguoiDungId". */
class AdminChiTietNguoiDungViewModel(
    app: Application,
    savedStateHandle: SavedStateHandle
) : AndroidViewModel(app) {
    private val db = (app as MedMinderApp).database
    val nguoiDungId: Int = savedStateHandle.get<Int>("nguoiDungId") ?: -1
    val idAdminHienTai: Int? = SessionManager.layNguoiDungIdHienTai(app)

    val nguoiDung: StateFlow<NguoiDungKemVaiTro?> = db.nguoiDungDao().quanSatKemVaiTro(nguoiDungId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val danhSachThuoc: StateFlow<List<Thuoc>> = db.thuocDao().layDanhSach(nguoiDungId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lichSuGanDay: StateFlow<List<LichSuKemThuoc>> = db.lichSuUongDao().layLichSu(nguoiDungId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val thongKe: StateFlow<ThongKeTuanThu> = db.lichSuUongDao().layLichSu(nguoiDungId)
        .map { ds ->
            ThongKeTuanThu(
                daUong = ds.count { it.lichSu.trangThai == LichSuUong.DA_UONG },
                boQua = ds.count { it.lichSu.trangThai == LichSuUong.BO_QUA },
                boLo = ds.count { it.lichSu.trangThai == LichSuUong.BO_LO }
            )
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ThongKeTuanThu(0, 0, 0))

    val chiSoGanDay: StateFlow<List<ChiSoSucKhoe>> = db.chiSoSucKhoeDao().layGanDay(nguoiDungId, 5)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Người thân của người dùng này (khi họ là bệnh nhân). */
    val nguoiThan: StateFlow<List<LienKetKemTen>> = db.lienKetNguoiThanDao().layNguoiThanKemTen(nguoiDungId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Bệnh nhân mà người dùng này đang theo dõi (khi họ là người thân). */
    val benhNhanTheoDoi: StateFlow<List<LienKetKemTen>> = db.lienKetNguoiThanDao().layBenhNhanKemTen(nguoiDungId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Admin đặt lại mật khẩu cho người dùng quên mật khẩu về [MedMinderApp.MAT_KHAU_DAT_LAI]. */
    fun datLaiMatKhau(onXong: (String) -> Unit) {
        val nd = nguoiDung.value?.nguoiDung ?: return
        if (nd.id == idAdminHienTai) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                db.nguoiDungDao().update(nd.copy(matKhau = MatKhauUtil.bam(MedMinderApp.MAT_KHAU_DAT_LAI)))
            }
            onXong(MedMinderApp.MAT_KHAU_DAT_LAI)
        }
    }

    /** Chỉ đổi vai trò được cho tài khoản khác (không phải chính mình, không phải Admin). */
    fun coTheDoiVaiTro(): Boolean {
        val hienTai = nguoiDung.value ?: return false
        return hienTai.nguoiDung.id != idAdminHienTai && hienTai.tenVaiTro != VaiTroConst.ADMIN
    }

    /** Đổi vai trò giữa Bệnh nhân <-> Người thân. Tài khoản đang mở app sẽ có hiệu lực ở lần đăng nhập sau. */
    fun doiVaiTro(vaiTroMoi: String, onXong: () -> Unit) {
        val hienTai = nguoiDung.value ?: return
        if (!coTheDoiVaiTro() || hienTai.tenVaiTro == vaiTroMoi) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val vaiTroDao = db.vaiTroDao()
                val vaiTroId = vaiTroDao.timTheoTen(vaiTroMoi)?.id
                    ?: vaiTroDao.insert(VaiTro(tenVaiTro = vaiTroMoi, moTa = null)).toInt()
                db.nguoiDungDao().update(hienTai.nguoiDung.copy(vaiTroId = vaiTroId))
            }
            onXong()
        }
    }

    /** Có được phép xóa tài khoản này không: không xóa chính mình, tài khoản Admin, hay người dùng demo. */
    fun coTheXoa(): Boolean {
        val hienTai = nguoiDung.value ?: return false
        return hienTai.nguoiDung.id != idAdminHienTai &&
            hienTai.nguoiDung.id != SessionManager.ID_NGUOI_DUNG_DEMO &&
            hienTai.tenVaiTro != VaiTroConst.ADMIN
    }

    /**
     * Xóa tài khoản: hủy hết báo thức đang đặt cho các thuốc của người này (nếu không, máy vẫn
     * nhắc dù tài khoản đã mất), rồi xóa NguoiDung — Room tự xóa dữ liệu liên quan nhờ CASCADE.
     */
    fun xoaTaiKhoan(onXong: () -> Unit) {
        val nd = nguoiDung.value?.nguoiDung ?: return
        if (!coTheXoa()) return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                val medApp = getApplication<Application>()
                db.lichUongThuocDao().layTheoNguoiDung(nd.id).forEach { lich ->
                    AlarmScheduler.huyLich(medApp, lich.id)
                    AlarmScheduler.huyCanhBaoBoLo(medApp, lich.id)
                }
                db.nguoiDungDao().xoa(nd)
            }
            onXong()
        }
    }

    fun doiKhoa() {
        val nd = nguoiDung.value?.nguoiDung ?: return
        if (nd.id == idAdminHienTai) return
        viewModelScope.launch(Dispatchers.IO) {
            db.nguoiDungDao().update(nd.copy(biKhoa = !nd.biKhoa))
        }
    }
}

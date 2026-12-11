package com.nhom9.medminder.ui.screens.nguoithan

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.LienKetNguoiThan
import com.nhom9.medminder.data.entity.ThongBao
import com.nhom9.medminder.data.session.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Một dòng hiển thị trong danh sách "Người thân & lời mời" (lời mời do MÌNH gửi đi). */
data class MoiTheoDoi(
    val hoTen: String,
    val email: String,
    val trangThai: String
)

/** Một lời mời do NGƯỜI KHÁC gửi TỚI tài khoản đang đăng nhập, còn đang chờ mình xác nhận. */
data class LoiMoiDenToi(
    val lienKetId: Int,
    val hoTenNguoiMoi: String,
    val emailNguoiMoi: String
)

/** Một bệnh nhân mà tài khoản đang đăng nhập (với vai trò người thân) đang theo dõi. */
data class BenhNhanDangTheoDoi(
    val id: Int,
    val hoTen: String,
    val email: String
)

/**
 * Quản lý mời người thân theo dõi: chỉ tạo lời mời khi email nhập vào khớp với
 * MỘT tài khoản MedMinder đã tồn tại trong hệ thống (kiểm tra qua NguoiDungDao),
 * tránh gửi mời tới email chưa từng đăng ký.
 *
 * Khi gửi lời mời, hệ thống tạo thêm một ThongBao cho đúng tài khoản được mời, để khi
 * tài khoản đó đăng nhập (nhập đúng email/mật khẩu của họ) sẽ thấy có lời mời đang chờ.
 * Ngược lại khi tài khoản được mời chấp nhận/từ chối, người gửi lời mời cũng nhận được
 * ThongBao phản hồi tương ứng.
 */
class NguoiThanViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val nguoiDungDao = medApp.database.nguoiDungDao()
    private val lienKetDao = medApp.database.lienKetNguoiThanDao()
    private val thongBaoDao = medApp.database.thongBaoDao()
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    var dangXuLy by mutableStateOf(false)
        private set

    /** Danh sách người mình đã mời theo dõi (mình là bệnh nhân). */
    val danhSachMoi: StateFlow<List<MoiTheoDoi>> = lienKetDao.layNguoiThanCuaBenhNhan(nguoiDungId)
        .map { danhSachLienKet ->
            danhSachLienKet.mapNotNull { lienKet ->
                val nguoiThan = nguoiDungDao.layTheoId(lienKet.nguoiThanId)
                nguoiThan?.let { MoiTheoDoi(it.hoTen, it.email, lienKet.trangThai) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Lời mời người khác gửi TỚI tài khoản đang đăng nhập, đang chờ chấp nhận/từ chối. */
    val loiMoiChoToi: StateFlow<List<LoiMoiDenToi>> = lienKetDao.layLoiMoiDangCho(nguoiDungId)
        .map { danhSachLienKet ->
            danhSachLienKet.mapNotNull { lienKet ->
                val nguoiMoi = nguoiDungDao.layTheoId(lienKet.nguoiDungId)
                nguoiMoi?.let { LoiMoiDenToi(lienKet.id, it.hoTen, it.email) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /**
     * Các bệnh nhân mà tài khoản đang đăng nhập ĐANG THEO DÕI với vai trò người thân
     * (lời mời đã được chấp nhận) - bấm vào từng người để xem lịch sử uống thuốc của họ.
     */
    val benhNhanDangTheoDoi: StateFlow<List<BenhNhanDangTheoDoi>> = lienKetDao.layBenhNhanDangTheoDoi(nguoiDungId)
        .map { danhSachLienKet ->
            danhSachLienKet.mapNotNull { lienKet ->
                val benhNhan = nguoiDungDao.layTheoId(lienKet.nguoiDungId)
                benhNhan?.let { BenhNhanDangTheoDoi(it.id, it.hoTen, it.email) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Gửi lời mời theo dõi tới [email]; chỉ thành công nếu email đã có tài khoản MedMinder. */
    fun moiTheoDoi(email: String, onKetQua: (thanhCong: Boolean, thongDiep: String) -> Unit) {
        val emailSach = email.trim()
        if (emailSach.isBlank()) {
            onKetQua(false, "Vui lòng nhập email người thân")
            return
        }

        viewModelScope.launch {
            dangXuLy = true
            val (thanhCong, thongDiep) = withContext(Dispatchers.IO) {
                val nguoiThan = nguoiDungDao.timTheoEmail(emailSach)
                val toi = nguoiDungDao.layTheoId(nguoiDungId)
                when {
                    nguoiThan == null ->
                        false to "Không tìm thấy tài khoản MedMinder với email này"
                    nguoiThan.id == nguoiDungId ->
                        false to "Bạn không thể tự mời chính mình"
                    else -> try {
                        lienKetDao.insert(
                            LienKetNguoiThan(nguoiDungId = nguoiDungId, nguoiThanId = nguoiThan.id)
                        )
                        // Tạo thông báo cho đúng tài khoản được mời: khi tài khoản đó
                        // đăng nhập bằng email/mật khẩu của họ, họ sẽ thấy lời mời này.
                        thongBaoDao.insert(
                            ThongBao(
                                nguoiNhanId = nguoiThan.id,
                                noiDung = "${toi?.hoTen ?: "Một người dùng"} muốn mời bạn theo dõi lịch uống thuốc.",
                                loaiThongBao = ThongBao.HE_THONG
                            )
                        )
                        true to "Đã gửi lời mời tới ${nguoiThan.hoTen}"
                    } catch (loi: Exception) {
                        false to "Bạn đã gửi lời mời tới người này rồi"
                    }
                }
            }
            dangXuLy = false
            onKetQua(thanhCong, thongDiep)
        }
    }

    /** Chấp nhận hoặc từ chối một lời mời đang chờ được gửi tới tài khoản đang đăng nhập. */
    fun phanHoiLoiMoi(lienKetId: Int, dongY: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val lienKet = lienKetDao.layTheoId(lienKetId) ?: return@launch
            val trangThaiMoi = if (dongY) {
                LienKetNguoiThan.TRANG_THAI_DA_CHAP_NHAN
            } else {
                LienKetNguoiThan.TRANG_THAI_TU_CHOI
            }
            lienKetDao.capNhatTrangThai(lienKetId, trangThaiMoi)

            // Báo lại cho người đã gửi lời mời biết kết quả phản hồi.
            val toi = nguoiDungDao.layTheoId(lienKet.nguoiThanId)
            val loiPhanHoi = if (dongY) {
                "${toi?.hoTen ?: "Người thân"} đã chấp nhận lời mời theo dõi của bạn."
            } else {
                "${toi?.hoTen ?: "Người thân"} đã từ chối lời mời theo dõi của bạn."
            }
            thongBaoDao.insert(
                ThongBao(
                    nguoiNhanId = lienKet.nguoiDungId,
                    noiDung = loiPhanHoi,
                    loaiThongBao = ThongBao.HE_THONG
                )
            )
        }
    }
}

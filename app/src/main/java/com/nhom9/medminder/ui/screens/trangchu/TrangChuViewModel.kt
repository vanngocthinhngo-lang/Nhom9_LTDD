package com.nhom9.medminder.ui.screens.trangchu

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.dao.LichKemThuoc
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.data.entity.LichUongThuoc
import com.nhom9.medminder.data.entity.Thuoc
import com.nhom9.medminder.data.session.SessionManager
import com.nhom9.medminder.reminder.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MucLichHomNay(
    val lich: LichKemThuoc,
    val trangThai: String // "da_uong" | "bo_qua" | "bo_lo" | "chua_den_gio"
)

class TrangChuViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val repo = medApp.thuocRepository

    // ID người dùng đang đăng nhập; nếu chưa đăng nhập (vào bằng "Dùng thử") thì
    // dùng người dùng demo cục bộ được MedMinderApp khởi tạo sẵn.
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    private val _danhSach = MutableStateFlow<List<MucLichHomNay>>(emptyList())
    val danhSach: StateFlow<List<MucLichHomNay>> = _danhSach.asStateFlow()

    /** Số thông báo chưa xem - hiện chấm đỏ ở icon chuông trên Trang chủ. */
    val soThongBaoChuaXem: StateFlow<Int> = medApp.database.thongBaoDao()
        .demChuaXem(nguoiDungId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        viewModelScope.launch {
            repo.lichHomNay(nguoiDungId).collect { danhSachLich ->
                // Trước đây trạng thái luôn bị hard-code là "chua_den_gio" bất kể người dùng đã
                // xác nhận hay chưa, khiến thẻ thuốc trên Trang chủ luôn hiện 2 nút "Đã uống"/
                // "Bỏ qua" kể cả khi đã xác nhận trước đó (và có thể bấm lại nhiều lần, tạo dữ
                // liệu trùng). Nay tra lại đúng trạng thái đã ghi nhận (nếu có) cho "hôm nay".
                // Chỉ hiện những lịch áp dụng cho HÔM NAY (đúng thứ trong tuần, chưa quá ngày kết thúc).
                val homNay = java.util.Calendar.getInstance()
                _danhSach.value = danhSachLich.filter { AlarmScheduler.laNgayHopLe(it.lich, homNay) }.map { lich ->
                    val thoiGianHen = AlarmScheduler.thoiGianHenHomNay(lich.lich.gio)
                    val trangThai = repo.trangThaiDaGhi(lich.lich.id, thoiGianHen) ?: LichSuUong.CHUA_DEN_GIO
                    MucLichHomNay(lich, trangThai)
                }
            }
        }
    }

    fun xacNhan(lichUongId: Int, gio: String, trangThai: String) {
        viewModelScope.launch {
            val thoiGianHen = AlarmScheduler.thoiGianHenHomNay(gio)
            withContext(Dispatchers.IO) {
                repo.xacNhanLieu(lichUongId, thoiGianHen, trangThai)
            }
            // Đã xác nhận thủ công trong app thì không cần báo thức kiểm tra "bỏ lỡ" nữa.
            AlarmScheduler.huyCanhBaoBoLo(medApp, lichUongId)

            // QUAN TRỌNG: repo.lichHomNay() là Flow đọc từ bảng LichUongThuoc/Thuoc, còn
            // xacNhanLieu() vừa ghi vào bảng LichSuUong — Room CHỈ tự phát lại 1 Flow khi
            // đúng bảng mà câu lệnh đó đọc bị thay đổi, nên Flow trên sẽ KHÔNG tự bắn lại ở
            // đây, khiến màn hình vẫn hiện 2 nút cũ dù dữ liệu đã lưu đúng trong CSDL. Đây là
            // lỗi đã báo. Cách sửa: tự cập nhật ngay danh sách đang hiển thị trong bộ nhớ,
            // không chờ Flow (Flow vẫn đúng nếu sau này có lý do khác khiến nó phát lại).
            _danhSach.value = _danhSach.value.map { muc ->
                if (muc.lich.lich.id == lichUongId) muc.copy(trangThai = trangThai) else muc
            }
        }
    }

    // ==========================================
    // 1. CHỨC NĂNG XÓA
    // ==========================================
    /**
     * Xóa lịch uống thuốc theo ID (khi bấm nút X trên thẻ thuốc)
     */
    fun xoaLichUong(lichUongId: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.xoaLichUong(lichUongId)
        }
    }

    // ==========================================
    // 2. CHỨC NĂNG SỬA
    // ==========================================
    /**
     * Sửa liều lượng / thời gian uống của lịch
     */
    fun suaLichUong(lichUong: LichUongThuoc) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.capNhatLichUong(lichUong)
        }
    }

    /**
     * Sửa thông tin thuốc (tên thuốc, cách dùng,...)
     */
    fun suaThongTinThuoc(thuoc: Thuoc) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.capNhatThuoc(thuoc)
        }
    }
}

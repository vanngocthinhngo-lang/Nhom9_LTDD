package com.nhom9.medminder.ui.screens.lichsu

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.dao.LichSuKemThuoc
import com.nhom9.medminder.data.session.SessionManager
import com.nhom9.medminder.util.BaoCaoPdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Hiển thị lịch sử uống thuốc.
 * - Mặc định (mở từ tab "Lịch sử"): hiển thị lịch sử của CHÍNH tài khoản đang đăng nhập.
 * - Khi gọi [taiLichSu] với id của một bệnh nhân khác (mở từ "Người thân theo dõi" > chọn
 *   1 bệnh nhân): chỉ tải được nếu tài khoản đang đăng nhập đã được bệnh nhân đó CHẤP NHẬN
 *   cho theo dõi (kiểm tra qua LienKetNguoiThanDao.coQuyenTheoDoi), để tránh xem lịch sử
 *   của người chưa đồng ý chia sẻ.
 */
class LichSuViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val repo = medApp.thuocRepository
    private val nguoiDungDao = medApp.database.nguoiDungDao()
    private val lienKetDao = medApp.database.lienKetNguoiThanDao()
    private val nguoiDungIdHienTai = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    private val _danhSach = MutableStateFlow<List<LichSuKemThuoc>>(emptyList())
    val danhSach: StateFlow<List<LichSuKemThuoc>> = _danhSach.asStateFlow()

    /** Tên bệnh nhân đang xem, chỉ khác null khi đang xem lịch sử của MỘT NGƯỜI KHÁC. */
    private val _tenBenhNhanDangXem = MutableStateFlow<String?>(null)
    val tenBenhNhanDangXem: StateFlow<String?> = _tenBenhNhanDangXem.asStateFlow()

    /** true nếu vừa yêu cầu xem lịch sử người khác nhưng KHÔNG có quyền (chưa được chấp nhận). */
    private val _khongCoQuyenXem = MutableStateFlow(false)
    val khongCoQuyenXem: StateFlow<Boolean> = _khongCoQuyenXem.asStateFlow()

    /** id của người đang được xem lịch sử (chính mình hoặc 1 bệnh nhân đang theo dõi) — dùng khi xuất PDF. */
    private var idDangXem: Int = nguoiDungIdHienTai

    private var jobDangTai: Job? = null

    var dangXuatPdf by mutableStateOf(false)
        private set

    init {
        taiLichSu(nguoiDungIdHienTai)
    }

    /** Tải lịch sử của [nguoiDungId] (mặc định là chính mình nếu không truyền gì). */
    fun taiLichSu(nguoiDungId: Int = nguoiDungIdHienTai) {
        jobDangTai?.cancel()
        jobDangTai = viewModelScope.launch {
            if (nguoiDungId != nguoiDungIdHienTai) {
                val duocPhep = withContext(Dispatchers.IO) {
                    lienKetDao.coQuyenTheoDoi(benhNhanId = nguoiDungId, nguoiThanId = nguoiDungIdHienTai) > 0
                }
                if (!duocPhep) {
                    _khongCoQuyenXem.value = true
                    _danhSach.value = emptyList()
                    _tenBenhNhanDangXem.value = null
                    return@launch
                }
                _khongCoQuyenXem.value = false
                _tenBenhNhanDangXem.value = withContext(Dispatchers.IO) {
                    nguoiDungDao.layTheoId(nguoiDungId)?.hoTen
                }
            } else {
                _khongCoQuyenXem.value = false
                _tenBenhNhanDangXem.value = null
            }

            idDangXem = nguoiDungId
            repo.lichSu(nguoiDungId).collect { _danhSach.value = it }
        }
    }

    /**
     * Xuất báo cáo PDF (lịch sử uống thuốc + chỉ số sức khỏe gần đây) cho người đang được xem,
     * rồi trả kết quả qua [onXong] (Uri của file nếu thành công, null nếu có lỗi hoặc đang
     * xem lịch sử của người không có quyền). Màn hình dùng Uri này để mở Intent chia sẻ/xem PDF.
     */
    fun xuatBaoCaoPdf(context: Context, onXong: (Uri?) -> Unit) {
        if (_khongCoQuyenXem.value) { onXong(null); return }
        viewModelScope.launch {
            dangXuatPdf = true
            val uri = withContext(Dispatchers.IO) {
                runCatching {
                    val tenBenhNhan = _tenBenhNhanDangXem.value
                        ?: nguoiDungDao.layTheoId(idDangXem)?.hoTen
                        ?: "Tôi"
                    val chiSoGanDay = medApp.chiSoSucKhoeRepository.ganDay(idDangXem).first()
                    BaoCaoPdfExporter.xuat(
                        context = context,
                        tenBenhNhan = tenBenhNhan,
                        lichSu = _danhSach.value,
                        chiSo = chiSoGanDay
                    )
                }.getOrNull()
            }
            dangXuatPdf = false
            onXong(uri)
        }
    }
}

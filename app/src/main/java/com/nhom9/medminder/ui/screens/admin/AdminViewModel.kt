package com.nhom9.medminder.ui.screens.admin

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.dao.NguoiDungKemVaiTro
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.data.entity.NguoiDung
import com.nhom9.medminder.data.entity.VaiTro
import com.nhom9.medminder.data.entity.VaiTroConst
import com.nhom9.medminder.data.session.MatKhauUtil
import com.nhom9.medminder.data.session.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val REGEX_EMAIL_ADMIN = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

/** Bộ lọc danh sách người dùng ở màn Admin > Quản lý người dùng. */
enum class BoLocNguoiDung(val nhan: String) {
    TAT_CA("Tất cả"),
    BENH_NHAN("Bệnh nhân"),
    NGUOI_THAN("Người thân"),
    ADMIN("Admin"),
    BI_KHOA("Bị khóa")
}

/**
 * Dữ liệu cho khu vực Admin: thống kê toàn hệ thống, thống kê TỪNG người dùng (đã uống / bỏ qua /
 * bỏ lỡ / tỉ lệ tuân thủ), danh sách người cần chú ý, lọc + sắp xếp + tìm kiếm người dùng,
 * khóa / mở khóa, tạo tài khoản và đổi mật khẩu của chính Admin.
 */
class AdminViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val nguoiDungDao = medApp.database.nguoiDungDao()
    private val vaiTroDao = medApp.database.vaiTroDao()
    private val lichSuDao = medApp.database.lichSuUongDao()

    /** Id của chính admin đang đăng nhập — để không cho tự khóa tài khoản của mình. */
    val idAdminHienTai: Int? = SessionManager.layNguoiDungIdHienTai(app)

    val danhSachNguoiDung: StateFlow<List<NguoiDungKemVaiTro>> = nguoiDungDao.layTatCaKemVaiTro()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---------- Thống kê toàn hệ thống ----------
    val tongSoNguoiDung: StateFlow<Int> = nguoiDungDao.demTongSo()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val soBiKhoa: StateFlow<Int> = nguoiDungDao.demBiKhoa()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val tongSoThuoc: StateFlow<Int> = medApp.database.thuocDao().demTong()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val soDaUong: StateFlow<Int> = lichSuDao.demTheoTrangThai(LichSuUong.DA_UONG)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val soBoQua: StateFlow<Int> = lichSuDao.demTheoTrangThai(LichSuUong.BO_QUA)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val soBoLo: StateFlow<Int> = lichSuDao.demTheoTrangThai(LichSuUong.BO_LO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    // ---------- Thống kê TỪNG người dùng ----------
    val thongKeTungNguoi: StateFlow<Map<Int, ThongKeTuanThu>> = lichSuDao.thongKeTheoNguoiDung()
        .map { dong -> dong.associate { it.nguoiDungId to ThongKeTuanThu(it.daUong, it.boQua, it.boLo) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    /** Tối đa 5 người dùng bỏ lỡ nhiều liều nhất (chỉ tính người có ít nhất 1 liều bỏ lỡ) — "cần chú ý". */
    val danhSachCanChuY: StateFlow<List<Pair<NguoiDungKemVaiTro, ThongKeTuanThu>>> =
        combine(danhSachNguoiDung, thongKeTungNguoi) { ds, tk ->
            ds.filter { it.tenVaiTro != VaiTroConst.ADMIN }
                .mapNotNull { nd -> tk[nd.nguoiDung.id]?.let { nd to it } }
                .filter { it.second.boLo > 0 }
                .sortedByDescending { it.second.boLo }
                .take(5)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---------- Tìm kiếm / lọc / sắp xếp danh sách người dùng ----------
    private val _tuKhoa = MutableStateFlow("")
    /** Từ khóa tìm kiếm (theo họ tên hoặc email). */
    val tuKhoa: StateFlow<String> = _tuKhoa.asStateFlow()

    private val _boLoc = MutableStateFlow(BoLocNguoiDung.TAT_CA)
    val boLoc: StateFlow<BoLocNguoiDung> = _boLoc.asStateFlow()

    private val _sapXepBoLoNhieu = MutableStateFlow(false)
    /** true = xếp người bỏ lỡ nhiều liều nhất lên đầu. */
    val sapXepBoLoNhieu: StateFlow<Boolean> = _sapXepBoLoNhieu.asStateFlow()

    fun datTuKhoa(tuKhoa: String) { _tuKhoa.value = tuKhoa }
    fun datBoLoc(boLoc: BoLocNguoiDung) { _boLoc.value = boLoc }
    fun doiSapXepBoLo() { _sapXepBoLoNhieu.value = !_sapXepBoLoNhieu.value }

    val danhSachLoc: StateFlow<List<NguoiDungKemVaiTro>> =
        combine(danhSachNguoiDung, _tuKhoa, _boLoc, _sapXepBoLoNhieu, thongKeTungNguoi) { ds, tu, loc, sapXep, tk ->
            val k = tu.trim()
            val ketQua = ds.filter { nd ->
                val khopTuKhoa = k.isEmpty() ||
                    nd.nguoiDung.hoTen.contains(k, ignoreCase = true) ||
                    nd.nguoiDung.email.contains(k, ignoreCase = true)
                val dungLoc = when (loc) {
                    BoLocNguoiDung.TAT_CA -> true
                    BoLocNguoiDung.BENH_NHAN -> nd.tenVaiTro == VaiTroConst.BENH_NHAN
                    BoLocNguoiDung.NGUOI_THAN -> nd.tenVaiTro == VaiTroConst.NGUOI_THAN
                    BoLocNguoiDung.ADMIN -> nd.tenVaiTro == VaiTroConst.ADMIN
                    BoLocNguoiDung.BI_KHOA -> nd.nguoiDung.biKhoa
                }
                khopTuKhoa && dungLoc
            }
            if (sapXep) ketQua.sortedByDescending { tk[it.nguoiDung.id]?.boLo ?: 0 } else ketQua
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // ---------- Hành động ----------
    /** Khóa/mở khóa 1 tài khoản. Không áp dụng cho chính tài khoản admin đang dùng (chặn ở UI). */
    fun doiKhoaTaiKhoan(nguoiDung: NguoiDung) {
        if (nguoiDung.id == idAdminHienTai) return
        viewModelScope.launch(Dispatchers.IO) {
            nguoiDungDao.update(nguoiDung.copy(biKhoa = !nguoiDung.biKhoa))
        }
    }

    /** Admin tạo tài khoản mới (bệnh nhân / người thân / admin khác). */
    fun taoTaiKhoan(
        hoTen: String,
        email: String,
        matKhau: String,
        vaiTro: String,
        onKetQua: (thanhCong: Boolean, thongDiep: String) -> Unit
    ) {
        val ten = hoTen.trim()
        val emailSach = email.trim()
        when {
            ten.isBlank() || emailSach.isBlank() || matKhau.isBlank() -> {
                onKetQua(false, "Vui lòng nhập đầy đủ họ tên, email và mật khẩu"); return
            }
            !REGEX_EMAIL_ADMIN.matches(emailSach) -> {
                onKetQua(false, "Email không hợp lệ"); return
            }
            matKhau.length < 6 -> {
                onKetQua(false, "Mật khẩu cần tối thiểu 6 ký tự"); return
            }
        }
        viewModelScope.launch {
            val ketQua = withContext(Dispatchers.IO) {
                if (nguoiDungDao.timTheoEmail(emailSach) != null) {
                    false to "Email này đã được đăng ký"
                } else {
                    val vaiTroId = vaiTroDao.timTheoTen(vaiTro)?.id
                        ?: vaiTroDao.insert(VaiTro(tenVaiTro = vaiTro, moTa = null)).toInt()
                    nguoiDungDao.insert(
                        NguoiDung(
                            hoTen = ten,
                            email = emailSach,
                            matKhau = MatKhauUtil.bam(matKhau),
                            vaiTroId = vaiTroId
                        )
                    )
                    true to "Đã tạo tài khoản $emailSach"
                }
            }
            onKetQua(ketQua.first, ketQua.second)
        }
    }

    /** Admin đổi mật khẩu của CHÍNH MÌNH (phải nhập đúng mật khẩu hiện tại). */
    fun doiMatKhauCuaToi(
        matKhauCu: String,
        matKhauMoi: String,
        xacNhan: String,
        onKetQua: (thanhCong: Boolean, thongDiep: String) -> Unit
    ) {
        val id = idAdminHienTai
        when {
            id == null -> { onKetQua(false, "Chưa đăng nhập"); return }
            matKhauCu.isBlank() || matKhauMoi.isBlank() -> {
                onKetQua(false, "Vui lòng nhập đầy đủ mật khẩu"); return
            }
            matKhauMoi.length < 6 -> { onKetQua(false, "Mật khẩu mới cần tối thiểu 6 ký tự"); return }
            matKhauMoi != xacNhan -> { onKetQua(false, "Mật khẩu xác nhận không khớp"); return }
            matKhauMoi == matKhauCu -> { onKetQua(false, "Mật khẩu mới phải khác mật khẩu hiện tại"); return }
        }
        viewModelScope.launch {
            val ketQua = withContext(Dispatchers.IO) {
                val nd = nguoiDungDao.layTheoId(id!!)
                when {
                    nd == null -> false to "Không tìm thấy tài khoản"
                    nd.matKhau != MatKhauUtil.bam(matKhauCu) -> false to "Mật khẩu hiện tại không đúng"
                    else -> {
                        nguoiDungDao.update(nd.copy(matKhau = MatKhauUtil.bam(matKhauMoi)))
                        true to "Đổi mật khẩu thành công"
                    }
                }
            }
            onKetQua(ketQua.first, ketQua.second)
        }
    }

    fun dangXuat() {
        SessionManager.xoaPhien(medApp)
    }
}

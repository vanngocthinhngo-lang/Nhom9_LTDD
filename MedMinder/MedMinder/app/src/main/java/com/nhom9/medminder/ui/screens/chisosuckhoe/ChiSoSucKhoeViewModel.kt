package com.nhom9.medminder.ui.screens.chisosuckhoe

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.data.entity.LienKetNguoiThan
import com.nhom9.medminder.data.entity.NguongCanhBao
import com.nhom9.medminder.data.entity.ThongBao
import com.nhom9.medminder.data.session.SessionManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class ChiSoSucKhoeViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val repo = medApp.chiSoSucKhoeRepository
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    private val _danhSach = MutableStateFlow<List<ChiSoSucKhoe>>(emptyList())
    val danhSach: StateFlow<List<ChiSoSucKhoe>> = _danhSach.asStateFlow()

    private val _loaiDangChon = MutableStateFlow(ChiSoSucKhoe.HUYET_AP)
    val loaiDangChon: StateFlow<String> = _loaiDangChon.asStateFlow()

    /** Ngưỡng cảnh báo (nếu đã đặt) cho loại chỉ số đang chọn — tính năng trước đây bị thiếu UI. */
    private val _nguong = MutableStateFlow<NguongCanhBao?>(null)
    val nguong: StateFlow<NguongCanhBao?> = _nguong.asStateFlow()

    private var jobDanhSach: kotlinx.coroutines.Job? = null
    private var jobNguong: kotlinx.coroutines.Job? = null

    init {
        capNhatTheoLoai(ChiSoSucKhoe.HUYET_AP)
    }

    fun capNhatTheoLoai(loai: String) {
        _loaiDangChon.value = loai
        jobDanhSach?.cancel()
        jobNguong?.cancel()
        jobDanhSach = viewModelScope.launch {
            repo.theoLoai(nguoiDungId, loai).collect { _danhSach.value = it }
        }
        jobNguong = viewModelScope.launch {
            repo.quanSatNguong(nguoiDungId, loai).collect { _nguong.value = it }
        }
    }

    fun luuNguong(min: Double?, max: Double?) {
        viewModelScope.launch(Dispatchers.IO) {
            repo.luuNguong(nguoiDungId, _loaiDangChon.value, min, max, ghiChu = null)
        }
    }

    /** true nếu [giaTri] nằm ngoài ngưỡng min/max đã đặt cho loại chỉ số hiện tại (dùng để tô đỏ trong danh sách). */
    fun vuotNguong(giaTri: Double): Boolean {
        val n = _nguong.value ?: return false
        return (n.mucTieuMin != null && giaTri < n.mucTieuMin) || (n.mucTieuMax != null && giaTri > n.mucTieuMax)
    }

    fun ghiNhan(giaTri: Double, giaTri2: Double?) {
        val loai = _loaiDangChon.value
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repo.ghiNhan(
                    ChiSoSucKhoe(
                        nguoiDungId = nguoiDungId,
                        loaiChiSo = loai,
                        giaTri = giaTri,
                        giaTri2 = giaTri2
                    )
                )
                canhBaoNeuVuotNguong(loai, giaTri, giaTri2)
            }
        }
    }

    /**
     * Nếu chỉ số vừa ghi vượt ngưỡng đã đặt: ghi ThongBao (CANH_BAO_CHI_SO) cho chính người
     * dùng, và — giống cơ chế "cảnh báo người thân khi bỏ liều" — cho cả những người thân đã
     * được chấp nhận theo dõi, để họ cũng biết chỉ số sức khỏe bất thường của bệnh nhân.
     */
    private suspend fun canhBaoNeuVuotNguong(loai: String, giaTri: Double, giaTri2: Double?) {
        val n = repo.layNguong(nguoiDungId, loai) ?: return
        val vuot = (n.mucTieuMin != null && giaTri < n.mucTieuMin) || (n.mucTieuMax != null && giaTri > n.mucTieuMax)
        if (!vuot) return

        val benhNhan = medApp.database.nguoiDungDao().layTheoId(nguoiDungId) ?: return
        val tenLoai = tenLoaiChiSo(loai)
        val giaTriText = if (giaTri2 != null) "${giaTri.toInt()}/${giaTri2.toInt()}" else "$giaTri"
        val thongBaoDao = medApp.database.thongBaoDao()

        thongBaoDao.insert(
            ThongBao(
                nguoiNhanId = nguoiDungId,
                noiDung = "Chỉ số $tenLoai vừa ghi nhận ($giaTriText) đang ngoài ngưỡng an toàn bạn đã đặt.",
                loaiThongBao = ThongBao.CANH_BAO_CHI_SO
            )
        )

        val danhSachLienKet = medApp.database.lienKetNguoiThanDao().layNguoiThanCuaBenhNhan(nguoiDungId)
            .first()
            .filter { it.trangThai == LienKetNguoiThan.TRANG_THAI_DA_CHAP_NHAN }
        danhSachLienKet.forEach { lienKet ->
            thongBaoDao.insert(
                ThongBao(
                    nguoiNhanId = lienKet.nguoiThanId,
                    noiDung = "${benhNhan.hoTen} vừa ghi nhận chỉ số $tenLoai ($giaTriText) ngoài ngưỡng an toàn.",
                    loaiThongBao = ThongBao.CANH_BAO_CHI_SO
                )
            )
        }
    }

    private fun tenLoaiChiSo(loai: String): String = when (loai) {
        ChiSoSucKhoe.HUYET_AP -> "huyết áp"
        ChiSoSucKhoe.DUONG_HUYET -> "đường huyết"
        ChiSoSucKhoe.CAN_NANG -> "cân nặng"
        ChiSoSucKhoe.NHIP_TIM -> "nhịp tim"
        else -> loai
    }
}

package com.nhom9.medminder.ui.screens.themthuoc

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.LichUongThuoc
import com.nhom9.medminder.data.entity.Thuoc
import com.nhom9.medminder.data.session.SessionManager
import com.nhom9.medminder.reminder.AlarmScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Dữ liệu 1 thuốc + danh sách giờ nhắc hiện có, dùng để đổ sẵn lên form khi ở chế độ sửa. */
data class DuLieuThuocDeSua(
    val thuoc: Thuoc,
    val gioList: List<String>,
    val cacNgayTrongTuan: String = "ALL",
    val ngayKetThuc: Long? = null
)

private data class KetQuaCapNhatThuoc(
    val thuocCapNhat: Thuoc,
    val lichCanHuy: List<LichUongThuoc>,
    val lichMoiTao: List<LichUongThuoc>,
    val lichGiuLai: List<LichUongThuoc>
)

class ThemThuocViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val repo = medApp.thuocRepository
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    var dangTai by mutableStateOf(false)
        private set

    /** Nạp thuốc + giờ nhắc hiện có theo id, để hiển thị sẵn trên form Sửa thuốc. */
    fun taiThuocDeSua(thuocId: Int, onTai: (DuLieuThuocDeSua?) -> Unit) {
        viewModelScope.launch {
            dangTai = true
            val ketQua = withContext(Dispatchers.IO) {
                val thuoc = repo.layThuocTheoId(thuocId)
                val lichHienCo = if (thuoc != null) repo.lichTheoThuoc(thuocId).first() else emptyList()
                val gioList = lichHienCo.map { it.gio }.sorted()
                thuoc?.let {
                    DuLieuThuocDeSua(
                        thuoc = it,
                        gioList = gioList,
                        cacNgayTrongTuan = lichHienCo.firstOrNull()?.cacNgayTrongTuan ?: "ALL",
                        ngayKetThuc = lichHienCo.firstOrNull()?.ngayKetThuc
                    )
                }
            }
            dangTai = false
            onTai(ketQua)
        }
    }

    fun luuThuoc(
        tenThuoc: String,
        lieuLuong: String,
        ghiChu: String,
        gioList: List<String>,
        cacNgayTrongTuan: String = "ALL",
        ngayKetThuc: Long? = null,
        onXong: () -> Unit
    ) {
        if (tenThuoc.isBlank() || lieuLuong.isBlank() || gioList.isEmpty()) return

        viewModelScope.launch {
            val thuoc = Thuoc(
                nguoiDungId = nguoiDungId,
                tenThuoc = tenThuoc.trim(),
                lieuLuong = lieuLuong.trim(),
                ghiChu = ghiChu.trim().ifBlank { null }
            )
            val (thuocDaLuu, danhSachLich) = repo.themThuocVaLich(
                thuoc, gioList,
                ngayBatDau = System.currentTimeMillis(),
                cacNgayTrongTuan = cacNgayTrongTuan,
                ngayKetThuc = ngayKetThuc
            )

            // Đặt báo thức cho từng khung giờ vừa tạo
            danhSachLich.forEach { lich ->
                AlarmScheduler.datLichHangNgay(
                    context = medApp,
                    lich = lich,
                    thuocId = thuocDaLuu.id,
                    tenThuoc = thuocDaLuu.tenThuoc,
                    lieuLuong = thuocDaLuu.lieuLuong
                )
            }

            onXong()
        }
    }

    /**
     * Cập nhật một thuốc đã lưu: sửa tên / liều lượng / ghi chú, đồng thời đồng bộ
     * lại danh sách giờ nhắc (hủy báo thức + xóa giờ không còn dùng, đặt báo thức
     * mới cho giờ vừa thêm).
     */
    fun capNhatThuoc(
        thuocId: Int,
        tenThuoc: String,
        lieuLuong: String,
        ghiChu: String,
        gioListMoi: List<String>,
        cacNgayTrongTuan: String = "ALL",
        ngayKetThuc: Long? = null,
        onXong: () -> Unit
    ) {
        if (tenThuoc.isBlank() || lieuLuong.isBlank() || gioListMoi.isEmpty()) return

        viewModelScope.launch {
            val ketQua = withContext(Dispatchers.IO) {
                val thuocHienCo = repo.layThuocTheoId(thuocId) ?: return@withContext null

                val thuocCapNhat = thuocHienCo.copy(
                    tenThuoc = tenThuoc.trim(),
                    lieuLuong = lieuLuong.trim(),
                    ghiChu = ghiChu.trim().ifBlank { null }
                )
                repo.capNhatThuoc(thuocCapNhat)

                val lichHienCo = repo.lichTheoThuoc(thuocId).first()
                val gioHienCoSet = lichHienCo.map { it.gio }.toSet()
                val gioMoiSet = gioListMoi.toSet()

                val lichCanHuy = lichHienCo.filter { it.gio !in gioMoiSet }
                lichCanHuy.forEach { repo.xoaLichUong(it.id) }

                // Các khung giờ còn giữ lại: cập nhật ngày trong tuần / ngày kết thúc mới.
                val lichGiuLai = lichHienCo.filter { it.gio in gioMoiSet }.map { lich ->
                    lich.copy(cacNgayTrongTuan = cacNgayTrongTuan, ngayKetThuc = ngayKetThuc)
                        .also { repo.capNhatLichUong(it) }
                }

                val gioCanThem = gioMoiSet - gioHienCoSet
                val lichMoiTao = gioCanThem.map { gio ->
                    repo.themLichChoThuoc(
                        thuocId, gio,
                        ngayBatDau = System.currentTimeMillis(),
                        cacNgayTrongTuan = cacNgayTrongTuan,
                        ngayKetThuc = ngayKetThuc
                    )
                }

                KetQuaCapNhatThuoc(thuocCapNhat, lichCanHuy, lichMoiTao, lichGiuLai)
            }

            if (ketQua != null) {
                ketQua.lichCanHuy.forEach { AlarmScheduler.huyLich(medApp, it.id) }
                // Đặt lại báo thức cho các giờ còn giữ: cập nhật luôn tên/liều mới và ngày áp dụng
                // (trước đây báo thức cũ vẫn mang tên thuốc cũ sau khi sửa).
                ketQua.lichGiuLai.forEach { lich ->
                    AlarmScheduler.huyLich(medApp, lich.id)
                    AlarmScheduler.datLichHangNgay(
                        context = medApp,
                        lich = lich,
                        thuocId = thuocId,
                        tenThuoc = ketQua.thuocCapNhat.tenThuoc,
                        lieuLuong = ketQua.thuocCapNhat.lieuLuong
                    )
                }
                ketQua.lichMoiTao.forEach { lich ->
                    AlarmScheduler.datLichHangNgay(
                        context = medApp,
                        lich = lich,
                        thuocId = thuocId,
                        tenThuoc = ketQua.thuocCapNhat.tenThuoc,
                        lieuLuong = ketQua.thuocCapNhat.lieuLuong
                    )
                }
            }
            onXong()
        }
    }
}

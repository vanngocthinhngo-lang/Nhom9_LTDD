package com.nhom9.medminder.data.repository

import com.nhom9.medminder.data.dao.LichKemThuoc
import com.nhom9.medminder.data.dao.LichSuKemThuoc
import com.nhom9.medminder.data.dao.LichSuUongDao
import com.nhom9.medminder.data.dao.LichUongThuocDao
import com.nhom9.medminder.data.dao.ThuocDao
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.data.entity.LichUongThuoc
import com.nhom9.medminder.data.entity.Thuoc
import kotlinx.coroutines.flow.Flow

class ThuocRepository(
    private val thuocDao: ThuocDao,
    private val lichUongDao: LichUongThuocDao,
    private val lichSuDao: LichSuUongDao
) {
    // --- 1. Cho Thuốc ---
    suspend fun updateThuoc(thuoc: Thuoc) {
        thuocDao.updateThuoc(thuoc)
    }

    suspend fun capNhatThuoc(thuoc: Thuoc) {
        thuocDao.updateThuoc(thuoc)
    }

    suspend fun deleteThuoc(thuoc: Thuoc) {
        thuocDao.deleteThuoc(thuoc)
    }

    // --- 2. Cho Lịch uống (để hết lỗi đỏ bên TrangChuViewModel) ---
    suspend fun xoaLichUong(lichUongId: Int) {
        lichUongDao.xoaTheoId(lichUongId)
    }

    suspend fun capNhatLichUong(lichUong: LichUongThuoc) {
        lichUongDao.updateLichUong(lichUong)
    }
    fun danhSachThuoc(nguoiDungId: Int): Flow<List<Thuoc>> = thuocDao.layDanhSach(nguoiDungId)

    suspend fun layThuocTheoId(thuocId: Int): Thuoc? = thuocDao.layTheoId(thuocId)

    /** Danh sách khung giờ nhắc (LichUongThuoc) đang gắn với 1 thuốc, dùng để hiển thị lúc sửa và để hủy báo thức lúc xóa. */
    fun lichTheoThuoc(thuocId: Int): Flow<List<LichUongThuoc>> = lichUongDao.layTheoThuoc(thuocId)

    /** Thêm 1 khung giờ nhắc mới cho thuốc đã có sẵn (dùng khi sửa thuốc, thêm giờ mới). */
    suspend fun themLichChoThuoc(
        thuocId: Int,
        gio: String,
        ngayBatDau: Long,
        cacNgayTrongTuan: String = "ALL",
        ngayKetThuc: Long? = null
    ): LichUongThuoc {
        val lich = LichUongThuoc(
            thuocId = thuocId,
            gio = gio,
            ngayBatDau = ngayBatDau,
            cacNgayTrongTuan = cacNgayTrongTuan,
            ngayKetThuc = ngayKetThuc
        )
        val idMoi = lichUongDao.insert(lich).toInt()
        return lich.copy(id = idMoi)
    }

    fun lichHomNay(nguoiDungId: Int): Flow<List<LichKemThuoc>> = lichUongDao.layLichDangKichHoat(nguoiDungId)

    fun lichSu(nguoiDungId: Int): Flow<List<LichSuKemThuoc>> = lichSuDao.layLichSu(nguoiDungId)

    /** Thêm thuốc mới và tạo lịch uống đi kèm, trả về danh sách lịch vừa tạo để đặt báo thức. */
    suspend fun themThuocVaLich(
        thuoc: Thuoc,
        gioList: List<String>,
        ngayBatDau: Long,
        cacNgayTrongTuan: String = "ALL",
        ngayKetThuc: Long? = null
    ): Pair<Thuoc, List<LichUongThuoc>> {
        val thuocId = thuocDao.insert(thuoc).toInt()
        val thuocDaLuu = thuoc.copy(id = thuocId)
        val danhSachLich = gioList.map { gio ->
            val lich = LichUongThuoc(
                thuocId = thuocId,
                gio = gio,
                ngayBatDau = ngayBatDau,
                cacNgayTrongTuan = cacNgayTrongTuan,
                ngayKetThuc = ngayKetThuc
            )
            val lichId = lichUongDao.insert(lich).toInt()
            lich.copy(id = lichId)
        }
        return thuocDaLuu to danhSachLich
    }

    suspend fun xoaThuoc(thuoc: Thuoc) = thuocDao.delete(thuoc)
    suspend fun themThuoc(thuoc: Thuoc) = thuocDao.insert(thuoc)


    /** Ghi nhận trạng thái một liều: đã uống / bỏ qua / bỏ lỡ */
    suspend fun xacNhanLieu(lichUongId: Int, thoiGianHen: Long, trangThai: String) {
        val hienCo = lichSuDao.timBanGhi(lichUongId, thoiGianHen)
        if (hienCo != null) {
            lichSuDao.update(hienCo.copy(trangThai = trangThai, thoiGianXacNhan = System.currentTimeMillis()))
        } else {
            lichSuDao.insert(
                LichSuUong(
                    lichUongId = lichUongId,
                    thoiGianHen = thoiGianHen,
                    trangThai = trangThai,
                    thoiGianXacNhan = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun layTatCaLichDangBat(): List<LichUongThuoc> = lichUongDao.layTatCaLichDangBat()

    /**
     * Kiểm tra một liều (theo lichUongId + thoiGianHen) đã được người dùng xác nhận
     * (bấm "Đã uống" hoặc "Bỏ qua") hay chưa. Dùng để quyết định có đánh dấu "bỏ lỡ" hay không.
     */
    suspend fun laLieuChuaXacNhan(lichUongId: Int, thoiGianHen: Long): Boolean {
        return lichSuDao.timBanGhi(lichUongId, thoiGianHen) == null
    }

    /** Trạng thái đã ghi nhận (nếu có) cho 1 liều tại đúng mốc [thoiGianHen] — null nếu chưa xác nhận. */
    suspend fun trangThaiDaGhi(lichUongId: Int, thoiGianHen: Long): String? =
        lichSuDao.timBanGhi(lichUongId, thoiGianHen)?.trangThai
}

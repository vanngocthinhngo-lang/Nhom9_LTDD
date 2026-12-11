package com.nhom9.medminder.data.dao

import androidx.room.*
import com.nhom9.medminder.data.entity.LichUongThuoc
import kotlinx.coroutines.flow.Flow

/** Kết quả JOIN giữa LichUongThuoc và Thuoc, dùng để hiển thị "Lịch hôm nay" */
data class LichKemThuoc(
    @Embedded val lich: LichUongThuoc,
    val tenThuoc: String,
    val lieuLuong: String,
    val ghiChu: String?,
    val nguoiDungId: Int
)

@Dao
interface LichUongThuocDao {
    @Insert
    suspend fun insert(lich: LichUongThuoc): Long

    @Update
    suspend fun update(lich: LichUongThuoc)

    @Delete
    suspend fun delete(lich: LichUongThuoc)

    @Query("SELECT * FROM LichUongThuoc WHERE thuocId = :thuocId")
    fun layTheoThuoc(thuocId: Int): Flow<List<LichUongThuoc>>

    @Query(
        """
        SELECT lu.*, t.tenThuoc as tenThuoc, t.lieuLuong as lieuLuong, t.ghiChu as ghiChu, t.nguoiDungId as nguoiDungId
        FROM LichUongThuoc lu
        INNER JOIN Thuoc t ON t.id = lu.thuocId
        WHERE t.nguoiDungId = :nguoiDungId AND lu.trangThaiKichHoat = 1
        ORDER BY lu.gio ASC
        """
    )
    fun layLichDangKichHoat(nguoiDungId: Int): Flow<List<LichKemThuoc>>

    @Query("SELECT * FROM LichUongThuoc WHERE trangThaiKichHoat = 1")
    suspend fun layTatCaLichDangBat(): List<LichUongThuoc>

    /** Toàn bộ lịch của 1 người dùng — Admin dùng để hủy báo thức trước khi xóa tài khoản. */
    @Query(
        """
        SELECT lu.* FROM LichUongThuoc lu
        INNER JOIN Thuoc t ON t.id = lu.thuocId
        WHERE t.nguoiDungId = :nguoiDungId
        """
    )
    suspend fun layTheoNguoiDung(nguoiDungId: Int): List<LichUongThuoc>

    /** Lấy 1 lịch uống theo id — dùng trong các BroadcastReceiver (chỉ có lichUongId từ Intent
     * extras) để tra lại đầy đủ thông tin (giờ, thuocId...), phục vụ đặt lại báo thức cho ngày
     * mai và xác định bệnh nhân để gửi cảnh báo cho người thân khi bỏ lỡ liều. */
    @Query("SELECT * FROM LichUongThuoc WHERE id = :id")
    suspend fun layTheoId(id: Int): LichUongThuoc?
    @Query("DELETE FROM LichUongThuoc WHERE id = :id")
    suspend fun xoaTheoId(id: Int)

    @Update
    suspend fun updateLichUong(lichUong: LichUongThuoc)

}

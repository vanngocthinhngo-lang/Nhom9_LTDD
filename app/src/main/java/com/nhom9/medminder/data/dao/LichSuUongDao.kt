package com.nhom9.medminder.data.dao

import androidx.room.*
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.data.entity.LichUongThuoc
import kotlinx.coroutines.flow.Flow

/** Kết quả JOIN LichSuUong + LichUongThuoc + Thuoc, dùng cho màn hình Lịch sử */
data class LichSuKemThuoc(
    @Embedded val lichSu: LichSuUong,
    val tenThuoc: String,
    val lieuLuong: String,
    val gio: String
)

/** Một lượt uống thuốc kèm thông tin NGƯỜI DÙNG sở hữu — Admin dùng để xem nhật ký toàn hệ thống. */
data class NhatKyHeThong(
    @Embedded val lichSu: LichSuUong,
    val tenThuoc: String,
    val lieuLuong: String,
    val gio: String,
    val nguoiDungId: Int,
    val hoTen: String,
    val email: String
)

/** Số lượt đã uống / bỏ qua / bỏ lỡ của từng người dùng. */
data class ThongKeNguoiDungRow(
    val nguoiDungId: Int,
    val daUong: Int,
    val boQua: Int,
    val boLo: Int
)

@Dao
interface LichSuUongDao {
    // 1. Cập nhật / Sửa thông tin thuốc
    @Update
    suspend fun updateThuoc(thuoc: LichUongThuoc)

    // 2. Xóa thuốc
    @Delete
    suspend fun deleteThuoc(thuoc: LichUongThuoc)
    @Insert
    suspend fun insert(lichSu: LichSuUong): Long

    @Update
    suspend fun update(lichSu: LichSuUong)

    @Query("SELECT * FROM LichSuUong WHERE id = :id")
    suspend fun layTheoId(id: Int): LichSuUong?

    @Query(
        """
        SELECT ls.*, t.tenThuoc as tenThuoc, t.lieuLuong as lieuLuong, lu.gio as gio
        FROM LichSuUong ls
        INNER JOIN LichUongThuoc lu ON lu.id = ls.lichUongId
        INNER JOIN Thuoc t ON t.id = lu.thuocId
        WHERE t.nguoiDungId = :nguoiDungId
        ORDER BY ls.thoiGianHen DESC
        """
    )
    fun layLichSu(nguoiDungId: Int): Flow<List<LichSuKemThuoc>>

    @Query(
        """
        SELECT * FROM LichSuUong
        WHERE lichUongId = :lichUongId AND thoiGianHen = :thoiGianHen
        LIMIT 1
        """
    )
    suspend fun timBanGhi(lichUongId: Int, thoiGianHen: Long): LichSuUong?

    /** 500 lượt gần nhất của TOÀN HỆ THỐNG (mọi người dùng), mới nhất trước — cho Admin > Nhật ký uống thuốc. */
    @Query(
        """
        SELECT ls.*, t.tenThuoc as tenThuoc, t.lieuLuong as lieuLuong, lu.gio as gio,
               nd.id as nguoiDungId, nd.hoTen as hoTen, nd.email as email
        FROM LichSuUong ls
        INNER JOIN LichUongThuoc lu ON lu.id = ls.lichUongId
        INNER JOIN Thuoc t ON t.id = lu.thuocId
        INNER JOIN NguoiDung nd ON nd.id = t.nguoiDungId
        ORDER BY ls.thoiGianHen DESC
        LIMIT 500
        """
    )
    fun layNhatKyToanHeThong(): Flow<List<NhatKyHeThong>>

    /** Thống kê đã uống / bỏ qua / bỏ lỡ theo TỪNG người dùng (người chưa có lịch sử thì không có dòng). */
    @Query(
        """
        SELECT t.nguoiDungId as nguoiDungId,
               SUM(CASE WHEN ls.trangThai = 'da_uong' THEN 1 ELSE 0 END) as daUong,
               SUM(CASE WHEN ls.trangThai = 'bo_qua' THEN 1 ELSE 0 END) as boQua,
               SUM(CASE WHEN ls.trangThai = 'bo_lo' THEN 1 ELSE 0 END) as boLo
        FROM LichSuUong ls
        INNER JOIN LichUongThuoc lu ON lu.id = ls.lichUongId
        INNER JOIN Thuoc t ON t.id = lu.thuocId
        GROUP BY t.nguoiDungId
        """
    )
    fun thongKeTheoNguoiDung(): Flow<List<ThongKeNguoiDungRow>>

    /** Đếm tổng số lượt theo trạng thái (đã uống / bỏ qua / bỏ lỡ) trên TOÀN HỆ THỐNG, dùng cho thống kê Admin. */
    @Query("SELECT COUNT(*) FROM LichSuUong WHERE trangThai = :trangThai")
    fun demTheoTrangThai(trangThai: String): Flow<Int>
}

package com.nhom9.medminder.data.dao

import androidx.room.*
import com.nhom9.medminder.data.entity.CauHinhHeThong
import com.nhom9.medminder.data.entity.CauHinhNhac
import com.nhom9.medminder.data.entity.LienKetNguoiThan
import com.nhom9.medminder.data.entity.ThongBao
import kotlinx.coroutines.flow.Flow

@Dao
interface ThongBaoDao {
    @Insert
    suspend fun insert(thongBao: ThongBao): Long

    @Query("SELECT * FROM ThongBao WHERE nguoiNhanId = :nguoiNhanId ORDER BY thoiGianGui DESC")
    fun layTheoNguoiNhan(nguoiNhanId: Int): Flow<List<ThongBao>>

    /** Đếm số thông báo CHƯA XEM của một người dùng - dùng để hiện chấm đỏ (badge) trên UI. */
    @Query("SELECT COUNT(*) FROM ThongBao WHERE nguoiNhanId = :nguoiNhanId AND daXem = 0")
    fun demChuaXem(nguoiNhanId: Int): Flow<Int>

    @Query("UPDATE ThongBao SET daXem = 1 WHERE id = :id")
    suspend fun danhDauDaXem(id: Int)
}

/** Một liên kết người thân kèm họ tên/email của phía còn lại, dùng cho Admin > Chi tiết người dùng. */
data class LienKetKemTen(
    val trangThai: String,
    val hoTen: String,
    val email: String
)

@Dao
interface LienKetNguoiThanDao {
    /** Những người thân mà [nguoiDungId] (bệnh nhân) đã mời / liên kết. */
    @Query(
        """
        SELECT lk.trangThai as trangThai, nd.hoTen as hoTen, nd.email as email
        FROM LienKetNguoiThan lk
        INNER JOIN NguoiDung nd ON nd.id = lk.nguoiThanId
        WHERE lk.nguoiDungId = :nguoiDungId
        """
    )
    fun layNguoiThanKemTen(nguoiDungId: Int): Flow<List<LienKetKemTen>>

    /** Những bệnh nhân mà [nguoiThanId] đang theo dõi / được mời theo dõi. */
    @Query(
        """
        SELECT lk.trangThai as trangThai, nd.hoTen as hoTen, nd.email as email
        FROM LienKetNguoiThan lk
        INNER JOIN NguoiDung nd ON nd.id = lk.nguoiDungId
        WHERE lk.nguoiThanId = :nguoiThanId
        """
    )
    fun layBenhNhanKemTen(nguoiThanId: Int): Flow<List<LienKetKemTen>>

    @Insert
    suspend fun insert(lienKet: LienKetNguoiThan): Long

    @Update
    suspend fun update(lienKet: LienKetNguoiThan)

    @Query("SELECT * FROM LienKetNguoiThan WHERE id = :id")
    suspend fun layTheoId(id: Int): LienKetNguoiThan?

    /** Các lời mời do CHÍNH tài khoản đang đăng nhập gửi đi (mình là bệnh nhân đi mời người thân). */
    @Query("SELECT * FROM LienKetNguoiThan WHERE nguoiDungId = :nguoiDungId")
    fun layNguoiThanCuaBenhNhan(nguoiDungId: Int): Flow<List<LienKetNguoiThan>>

    @Query("SELECT * FROM LienKetNguoiThan WHERE nguoiThanId = :nguoiThanId AND trangThai = 'da_chap_nhan'")
    fun layBenhNhanDangTheoDoi(nguoiThanId: Int): Flow<List<LienKetNguoiThan>>

    /**
     * Kiểm tra quyền xem dữ liệu: [nguoiThanId] chỉ được xem lịch sử của [benhNhanId] khi đã có
     * một liên kết "đã chấp nhận" giữa 2 tài khoản này (tránh xem lịch sử của người chưa đồng ý).
     */
    @Query(
        "SELECT COUNT(*) FROM LienKetNguoiThan " +
        "WHERE nguoiDungId = :benhNhanId AND nguoiThanId = :nguoiThanId AND trangThai = 'da_chap_nhan'"
    )
    suspend fun coQuyenTheoDoi(benhNhanId: Int, nguoiThanId: Int): Int

    /**
     * Lời mời mà TÀI KHOẢN KHÁC đã gửi TỚI tài khoản đang đăng nhập (mình được mời làm
     * người thân theo dõi) và còn đang chờ xác nhận. Đây là phần hiển thị "thông báo lời mời"
     * ở phía tài khoản được nhập đúng email khi mời.
     */
    @Query("SELECT * FROM LienKetNguoiThan WHERE nguoiThanId = :nguoiThanId AND trangThai = 'cho_xac_nhan'")
    fun layLoiMoiDangCho(nguoiThanId: Int): Flow<List<LienKetNguoiThan>>

    @Query("UPDATE LienKetNguoiThan SET trangThai = :trangThai WHERE id = :id")
    suspend fun capNhatTrangThai(id: Int, trangThai: String)
}

@Dao
interface CauHinhNhacDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun luu(cauHinh: CauHinhNhac): Long

    @Query("SELECT * FROM CauHinhNhac WHERE nguoiDungId = :nguoiDungId LIMIT 1")
    suspend fun layTheoNguoiDung(nguoiDungId: Int): CauHinhNhac?

    @Query("SELECT * FROM CauHinhNhac WHERE nguoiDungId = :nguoiDungId LIMIT 1")
    fun quanSat(nguoiDungId: Int): Flow<CauHinhNhac?>
}

@Dao
interface CauHinhHeThongDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun luu(cauHinh: CauHinhHeThong): Long

    @Query("SELECT * FROM CauHinhHeThong WHERE khoaCauHinh = :khoa LIMIT 1")
    suspend fun layTheoKhoa(khoa: String): CauHinhHeThong?
}

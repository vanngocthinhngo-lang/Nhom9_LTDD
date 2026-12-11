package com.nhom9.medminder.data.dao

import androidx.room.*
import com.nhom9.medminder.data.entity.NguoiDung
import com.nhom9.medminder.data.entity.VaiTro
import kotlinx.coroutines.flow.Flow

@Dao
interface VaiTroDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(vaiTro: VaiTro): Long

    @Query("SELECT * FROM VaiTro WHERE tenVaiTro = :ten LIMIT 1")
    suspend fun timTheoTen(ten: String): VaiTro?

    @Query("SELECT * FROM VaiTro WHERE id = :id")
    suspend fun layTheoId(id: Int): VaiTro?

    @Query("SELECT * FROM VaiTro")
    fun layTatCa(): Flow<List<VaiTro>>
}

/** Kết quả JOIN NguoiDung + VaiTro, dùng cho màn hình Admin > Quản lý người dùng. */
data class NguoiDungKemVaiTro(
    @Embedded val nguoiDung: NguoiDung,
    val tenVaiTro: String
)

@Dao
interface NguoiDungDao {
    @Insert
    suspend fun insert(nguoiDung: NguoiDung): Long

    @Update
    suspend fun update(nguoiDung: NguoiDung)

    /** Xóa tài khoản (Room tự xóa thuốc, lịch, lịch sử, chỉ số, thông báo... nhờ khóa ngoại CASCADE). */
    @Delete
    suspend fun xoa(nguoiDung: NguoiDung)

    @Query("SELECT * FROM NguoiDung WHERE id = :id")
    suspend fun layTheoId(id: Int): NguoiDung?

    @Query("SELECT * FROM NguoiDung WHERE email = :email LIMIT 1")
    suspend fun timTheoEmail(email: String): NguoiDung?

    @Query("SELECT * FROM NguoiDung WHERE id = :id")
    fun quanSatNguoiDung(id: Int): Flow<NguoiDung?>

    @Query("SELECT COUNT(*) FROM NguoiDung")
    fun demTongSo(): Flow<Int>

    @Query("SELECT COUNT(*) FROM NguoiDung WHERE biKhoa = 1")
    fun demBiKhoa(): Flow<Int>

    /** Danh sách toàn bộ người dùng kèm tên vai trò, cho màn hình Admin > Quản lý người dùng. */
    @Query(
        """
        SELECT nd.*, vt.tenVaiTro as tenVaiTro
        FROM NguoiDung nd
        INNER JOIN VaiTro vt ON vt.id = nd.vaiTroId
        ORDER BY nd.ngayTao DESC
        """
    )
    fun layTatCaKemVaiTro(): Flow<List<NguoiDungKemVaiTro>>

    /** Một người dùng kèm tên vai trò — cho màn hình Admin > Chi tiết người dùng. */
    @Query(
        """
        SELECT nd.*, vt.tenVaiTro as tenVaiTro
        FROM NguoiDung nd
        INNER JOIN VaiTro vt ON vt.id = nd.vaiTroId
        WHERE nd.id = :id
        """
    )
    fun quanSatKemVaiTro(id: Int): Flow<NguoiDungKemVaiTro?>
}

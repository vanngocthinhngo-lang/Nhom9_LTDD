package com.nhom9.medminder.data.dao

import androidx.room.*
import com.nhom9.medminder.data.entity.Thuoc
import kotlinx.coroutines.flow.Flow

@Dao
interface ThuocDao {
    @Query("SELECT * FROM Thuoc WHERE nguoiDungId = :nguoiDungId")
    suspend fun layDanhSachMotLan(nguoiDungId: Int): List<Thuoc>

    @Query("DELETE FROM Thuoc WHERE nguoiDungId = :nguoiDungId")
    suspend fun xoaTheoNguoiDung(nguoiDungId: Int)

    // 1. Cập nhật / Sửa thông tin thuốc
    @Update
    suspend fun updateThuoc(thuoc: Thuoc)

    // 2. Xóa thuốc
    @Delete
    suspend fun deleteThuoc(thuoc: Thuoc)
    @Insert
    suspend fun insert(thuoc: Thuoc): Long

    @Update
    suspend fun update(thuoc: Thuoc)

    @Delete
    suspend fun delete(thuoc: Thuoc)

    @Query("SELECT * FROM Thuoc WHERE id = :id")
    suspend fun layTheoId(id: Int): Thuoc?

    /** Tổng số thuốc trên toàn hệ thống (thống kê Admin). */
    @Query("SELECT COUNT(*) FROM Thuoc")
    fun demTong(): Flow<Int>

    @Query("SELECT * FROM Thuoc WHERE nguoiDungId = :nguoiDungId ORDER BY tenThuoc ASC")
    fun layDanhSach(nguoiDungId: Int): Flow<List<Thuoc>>
}

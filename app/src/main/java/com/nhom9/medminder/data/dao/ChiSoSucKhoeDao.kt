package com.nhom9.medminder.data.dao

import androidx.room.*
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.data.entity.NguongCanhBao
import kotlinx.coroutines.flow.Flow

@Dao
interface ChiSoSucKhoeDao {
    @Query("DELETE FROM ChiSoSucKhoe WHERE nguoiDungId = :nguoiDungId")
    suspend fun xoaTheoNguoiDung(nguoiDungId: Int)

    @Insert
    suspend fun insert(chiSo: ChiSoSucKhoe): Long

    @Delete
    suspend fun delete(chiSo: ChiSoSucKhoe)

    @Query(
        "SELECT * FROM ChiSoSucKhoe WHERE nguoiDungId = :nguoiDungId AND loaiChiSo = :loaiChiSo ORDER BY thoiGianDo DESC"
    )
    fun layTheoLoai(nguoiDungId: Int, loaiChiSo: String): Flow<List<ChiSoSucKhoe>>

    @Query("SELECT * FROM ChiSoSucKhoe WHERE nguoiDungId = :nguoiDungId ORDER BY thoiGianDo DESC LIMIT :gioiHan")
    fun layGanDay(nguoiDungId: Int, gioiHan: Int = 20): Flow<List<ChiSoSucKhoe>>
}

@Dao
interface NguongCanhBaoDao {
    /** Lưu (thêm mới hoặc ghi đè nếu đã có) ngưỡng cho 1 (nguoiDungId, loaiChiSo). */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun luu(nguong: NguongCanhBao): Long

    @Query("SELECT * FROM NguongCanhBao WHERE nguoiDungId = :nguoiDungId AND loaiChiSo = :loaiChiSo LIMIT 1")
    suspend fun layTheoLoai(nguoiDungId: Int, loaiChiSo: String): NguongCanhBao?

    @Query("SELECT * FROM NguongCanhBao WHERE nguoiDungId = :nguoiDungId AND loaiChiSo = :loaiChiSo LIMIT 1")
    fun quanSat(nguoiDungId: Int, loaiChiSo: String): Flow<NguongCanhBao?>
}

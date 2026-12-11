package com.nhom9.medminder.data.repository

import com.nhom9.medminder.data.dao.ChiSoSucKhoeDao
import com.nhom9.medminder.data.dao.NguongCanhBaoDao
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.data.entity.NguongCanhBao
import kotlinx.coroutines.flow.Flow

class ChiSoSucKhoeRepository(
    private val dao: ChiSoSucKhoeDao,
    private val nguongDao: NguongCanhBaoDao
) {
    fun theoLoai(nguoiDungId: Int, loaiChiSo: String): Flow<List<ChiSoSucKhoe>> =
        dao.layTheoLoai(nguoiDungId, loaiChiSo)

    fun ganDay(nguoiDungId: Int): Flow<List<ChiSoSucKhoe>> = dao.layGanDay(nguoiDungId)

    suspend fun ghiNhan(chiSo: ChiSoSucKhoe): Long = dao.insert(chiSo)

    suspend fun xoa(chiSo: ChiSoSucKhoe) = dao.delete(chiSo)

    /** Ngưỡng cảnh báo hiện tại cho 1 loại chỉ số của người dùng (nếu đã đặt), tự cập nhật theo thời gian thực. */
    fun quanSatNguong(nguoiDungId: Int, loaiChiSo: String): Flow<NguongCanhBao?> =
        nguongDao.quanSat(nguoiDungId, loaiChiSo)

    suspend fun layNguong(nguoiDungId: Int, loaiChiSo: String): NguongCanhBao? =
        nguongDao.layTheoLoai(nguoiDungId, loaiChiSo)

    /** Lưu ngưỡng min/max cho 1 loại chỉ số; ghi đè nếu người dùng đã từng đặt trước đó. */
    suspend fun luuNguong(nguoiDungId: Int, loaiChiSo: String, min: Double?, max: Double?, ghiChu: String?) {
        nguongDao.luu(
            NguongCanhBao(
                nguoiDungId = nguoiDungId,
                loaiChiSo = loaiChiSo,
                mucTieuMin = min,
                mucTieuMax = max,
                ghiChu = ghiChu
            )
        )
    }
}

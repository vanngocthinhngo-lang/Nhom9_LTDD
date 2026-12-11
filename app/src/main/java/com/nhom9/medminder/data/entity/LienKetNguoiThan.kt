package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "LienKetNguoiThan",
    foreignKeys = [
        ForeignKey(entity = NguoiDung::class, parentColumns = ["id"], childColumns = ["nguoiDungId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = NguoiDung::class, parentColumns = ["id"], childColumns = ["nguoiThanId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["nguoiDungId", "nguoiThanId"], unique = true), Index("nguoiThanId")]
)
data class LienKetNguoiThan(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nguoiDungId: Int,     // id của bệnh nhân
    val nguoiThanId: Int,     // id của người thân theo dõi
    val trangThai: String = TRANG_THAI_CHO_XAC_NHAN,
    val ngayTao: Long = System.currentTimeMillis()
) {
    companion object {
        const val TRANG_THAI_CHO_XAC_NHAN = "cho_xac_nhan"
        const val TRANG_THAI_DA_CHAP_NHAN = "da_chap_nhan"
        const val TRANG_THAI_TU_CHOI = "tu_choi"
    }
}

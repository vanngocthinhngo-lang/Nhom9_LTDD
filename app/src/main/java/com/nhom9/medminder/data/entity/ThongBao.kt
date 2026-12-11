package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ThongBao",
    foreignKeys = [
        ForeignKey(entity = NguoiDung::class, parentColumns = ["id"], childColumns = ["nguoiNhanId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("nguoiNhanId")]
)
data class ThongBao(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nguoiNhanId: Int,
    val noiDung: String,
    val loaiThongBao: String,  // "nhac_uong" | "canh_bao_bo_lo" | "canh_bao_chi_so" | "he_thong"
    val thoiGianGui: Long = System.currentTimeMillis(),
    val daXem: Boolean = false
) {
    companion object {
        const val NHAC_UONG = "nhac_uong"
        const val CANH_BAO_BO_LO = "canh_bao_bo_lo"
        const val CANH_BAO_CHI_SO = "canh_bao_chi_so"
        const val HE_THONG = "he_thong"
    }
}

package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "ChiSoSucKhoe",
    foreignKeys = [
        ForeignKey(entity = NguoiDung::class, parentColumns = ["id"], childColumns = ["nguoiDungId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("nguoiDungId"), Index("loaiChiSo")]
)
data class ChiSoSucKhoe(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nguoiDungId: Int,
    val loaiChiSo: String,    // "huyet_ap" | "duong_huyet" | "can_nang" | "nhip_tim"
    val giaTri: Double,       // giá trị chính (hoặc huyết áp tâm thu)
    val giaTri2: Double? = null, // giá trị phụ (huyết áp tâm trương)
    val thoiGianDo: Long = System.currentTimeMillis()
) {
    companion object {
        const val HUYET_AP = "huyet_ap"
        const val DUONG_HUYET = "duong_huyet"
        const val CAN_NANG = "can_nang"
        const val NHIP_TIM = "nhip_tim"
    }
}

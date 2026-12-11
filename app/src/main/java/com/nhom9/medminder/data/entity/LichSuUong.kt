package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "LichSuUong",
    foreignKeys = [
        ForeignKey(entity = LichUongThuoc::class, parentColumns = ["id"], childColumns = ["lichUongId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("lichUongId"), Index("thoiGianHen")]
)
data class LichSuUong(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val lichUongId: Int,
    val thoiGianHen: Long,           // mốc giờ được hẹn thực tế (epoch millis)
    val trangThai: String,           // "da_uong" | "bo_qua" | "bo_lo"
    val thoiGianXacNhan: Long? = null
) {
    companion object {
        const val DA_UONG = "da_uong"
        const val BO_QUA = "bo_qua"
        const val BO_LO = "bo_lo"
        const val CHUA_DEN_GIO = "chua_den_gio" // trạng thái hiển thị phía UI, không lưu DB
    }
}

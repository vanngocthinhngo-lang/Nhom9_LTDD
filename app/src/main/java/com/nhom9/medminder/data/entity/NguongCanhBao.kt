package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Ngưỡng cảnh báo cho MỘT LOẠI chỉ số sức khỏe (huyết áp, đường huyết, cân nặng, nhịp tim...)
 * của MỘT người dùng — ví dụ "huyết áp tâm thu cảnh báo nếu > 140".
 *
 * Bản gốc (skeleton) gắn ngưỡng vào [chiSoSucKhoeId] — tức khóa ngoại tới MỘT LẦN ĐO cụ thể
 * (ChiSoSucKhoe.id), khiến ngưỡng không thể áp dụng chung cho các lần đo sau này và về cơ bản
 * không dùng được. Bản này sửa lại đúng theo nghiệp vụ: ngưỡng gắn với (nguoiDungId, loaiChiSo),
 * áp dụng cho MỌI lần đo thuộc loại đó của người dùng.
 */
@Entity(
    tableName = "NguongCanhBao",
    foreignKeys = [
        ForeignKey(entity = NguoiDung::class, parentColumns = ["id"], childColumns = ["nguoiDungId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["nguoiDungId", "loaiChiSo"], unique = true)]
)
data class NguongCanhBao(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nguoiDungId: Int,
    val loaiChiSo: String,   // khớp với ChiSoSucKhoe.HUYET_AP | DUONG_HUYET | CAN_NANG | NHIP_TIM
    val mucTieuMin: Double? = null,
    val mucTieuMax: Double? = null,
    val ghiChu: String? = null,
    val ngayCapNhat: Long = System.currentTimeMillis()
)

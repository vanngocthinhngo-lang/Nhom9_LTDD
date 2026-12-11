package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "LichUongThuoc",
    foreignKeys = [
        ForeignKey(entity = Thuoc::class, parentColumns = ["id"], childColumns = ["thuocId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("thuocId")]
)
data class LichUongThuoc(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val thuocId: Int,
    val gio: String,                       // "HH:mm", ví dụ "08:00"
    val cacNgayTrongTuan: String = "ALL",  // "ALL" hoặc "2,3,4,5,6,7,CN"
    val ngayBatDau: Long,                   // epoch millis (00:00 ngày bắt đầu)
    val ngayKetThuc: Long? = null,          // null nếu dùng duy trì
    val trangThaiKichHoat: Boolean = true
)

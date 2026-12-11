package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "CauHinhNhac",
    foreignKeys = [
        ForeignKey(entity = NguoiDung::class, parentColumns = ["id"], childColumns = ["nguoiDungId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("nguoiDungId", unique = true)]
)
data class CauHinhNhac(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nguoiDungId: Int,
    val thoiGianNhacLai: Int = 15,     // số phút chờ trước khi báo "bỏ lỡ" nếu chưa xác nhận
    val amThanh: String = "manh",      // "manh" (báo thức khẩn cấp) | "nhe" (thông báo nhẹ nhàng)
    val rung: Boolean = true,
    val guiCanhBaoNguoiThan: Boolean = true
)

package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "Thuoc",
    foreignKeys = [
        ForeignKey(entity = NguoiDung::class, parentColumns = ["id"], childColumns = ["nguoiDungId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index("nguoiDungId")]
)
data class Thuoc(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val nguoiDungId: Int,
    val tenThuoc: String,
    val lieuLuong: String,      // ví dụ: "1 viên", "10ml"
    val ghiChu: String? = null  // ví dụ: "Uống sau ăn 30 phút"
)

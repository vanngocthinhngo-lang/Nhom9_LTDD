package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "NguoiDung",
    foreignKeys = [
        ForeignKey(
            entity = VaiTro::class,
            parentColumns = ["id"],
            childColumns = ["vaiTroId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [Index("vaiTroId"), Index("email", unique = true)]
)
data class NguoiDung(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hoTen: String,
    val email: String,
    val matKhau: String, // lưu dạng đã băm (hash) khi triển khai thật
    val vaiTroId: Int,
    val ngayTao: Long = System.currentTimeMillis(),
    val biKhoa: Boolean = false // Admin khóa tài khoản này thì không đăng nhập được nữa
)

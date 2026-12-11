package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Bảng VaiTro: 'benh_nhan', 'nguoi_than', 'admin'
 * Tương ứng bảng VaiTro trong QL_UongThuocDungGio.sql
 */
@Entity(tableName = "VaiTro")
data class VaiTro(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val tenVaiTro: String,   // "benh_nhan" | "nguoi_than" | "admin"
    val moTa: String? = null
)

object VaiTroConst {
    const val BENH_NHAN = "benh_nhan"
    const val NGUOI_THAN = "nguoi_than"
    const val ADMIN = "admin"
}

package com.nhom9.medminder.data.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "CauHinhHeThong",
    foreignKeys = [
        ForeignKey(entity = VaiTro::class, parentColumns = ["id"], childColumns = ["apDungChoVaiTroId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("khoaCauHinh", unique = true), Index("apDungChoVaiTroId")]
)
data class CauHinhHeThong(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val khoaCauHinh: String,
    val giaTri: String,
    val moTa: String? = null,
    val apDungChoVaiTroId: Int? = null,
    val ngayCapNhat: Long = System.currentTimeMillis()
)

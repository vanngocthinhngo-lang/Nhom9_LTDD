package com.nhom9.medminder.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.nhom9.medminder.data.dao.*
import com.nhom9.medminder.data.entity.*

/**
 * CSDL cục bộ (Room/SQLite) - dịch trực tiếp từ script QL_UongThuocDungGio.sql
 * của nhóm sang các Entity Room tương ứng, dùng cho lưu trữ offline trên máy.
 */
@Database(
    entities = [
        VaiTro::class,
        NguoiDung::class,
        LienKetNguoiThan::class,
        Thuoc::class,
        LichUongThuoc::class,
        LichSuUong::class,
        ChiSoSucKhoe::class,
        NguongCanhBao::class,
        ThongBao::class,
        CauHinhNhac::class,
        CauHinhHeThong::class
    ],
    // v2: sửa lại NguongCanhBao để gắn ngưỡng theo (nguoiDungId, loaiChiSo) thay vì theo
    // từng lần đo (chiSoSucKhoeId) — xem ghi chú trong NguongCanhBao.kt.
    // v3: thêm NguoiDung.biKhoa (phục vụ Admin khóa/mở khóa tài khoản).
    // Dự án đang ở giai đoạn học tập/demo nên dùng fallbackToDestructiveMigration thay vì
    // viết Migration thủ công.
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun vaiTroDao(): VaiTroDao
    abstract fun nguoiDungDao(): NguoiDungDao
    abstract fun lienKetNguoiThanDao(): LienKetNguoiThanDao
    abstract fun thuocDao(): ThuocDao
    abstract fun lichUongThuocDao(): LichUongThuocDao
    abstract fun lichSuUongDao(): LichSuUongDao
    abstract fun chiSoSucKhoeDao(): ChiSoSucKhoeDao
    abstract fun nguongCanhBaoDao(): NguongCanhBaoDao
    abstract fun thongBaoDao(): ThongBaoDao
    abstract fun cauHinhNhacDao(): CauHinhNhacDao
    abstract fun cauHinhHeThongDao(): CauHinhHeThongDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "medminder.db"
                )
                    .fallbackToDestructiveMigration()
                    .build().also { INSTANCE = it }
            }
    }
}

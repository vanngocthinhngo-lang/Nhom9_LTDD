package com.nhom9.medminder.data.sample

import androidx.room.withTransaction
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.CauHinhHeThong
import com.nhom9.medminder.data.entity.ChiSoSucKhoe
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.data.entity.LichUongThuoc
import com.nhom9.medminder.data.entity.Thuoc
import com.nhom9.medminder.reminder.AlarmScheduler
import java.time.LocalDate
import java.time.ZoneId

/**
 * Ghi trực tiếp vào Room để các tab Trang chủ / Thuốc / Lịch sử / Sức khỏe cùng đọc được.
 * Thay dữ liệu thuốc và chỉ số của đúng hai tài khoản MỘT LẦN; không tạo lại sau khi sửa/xóa.
 * Marker nằm trong cùng transaction với dữ liệu, không dùng remote ID làm khóa ngoại Room.
 */
object DuLieuHaiTaiKhoan {
    suspend fun choTaiKhoan(app: MedMinderApp, localId: Int) {
        val database = app.database
        val user = database.nguoiDungDao().layTheoId(localId) ?: return
        val zone = ZoneId.systemDefault()
        val data = AccountSampleData.create(user.email, LocalDate.now(zone), zone) ?: return
        val marker = "du_lieu_truc_tiep_hai_tai_khoan_v2_$localId"
        val oldScheduleIds = mutableListOf<Int>()
        val newSchedules = mutableListOf<Pair<LichUongThuoc, Thuoc>>()
        database.withTransaction {
            if (database.cauHinhHeThongDao().layTheoKhoa(marker) != null) {
                // Sửa dữ liệu đã nạp trên bản cũ tại chỗ, giữ nguyên ID, lịch sử và chỉ số.
                val cleanupMarker = "cach_dung_thuoc_v4_$localId"
                if (database.cauHinhHeThongDao().layTheoKhoa(cleanupMarker) == null) {
                    val schedules = database.lichUongThuocDao().layTheoNguoiDung(localId)
                    database.thuocDao().layDanhSachMotLan(localId).forEach { drug ->
                        val medicine = data.medicines.firstOrNull {
                            drug.tenThuoc == it.name + " (mẫu)" ||
                                drug.tenThuoc == it.name
                        } ?: return@forEach
                        val updated = drug.copy(
                            tenThuoc = medicine.name,
                            lieuLuong = if (drug.lieuLuong == "Mẫu: " + medicine.dose) medicine.dose else drug.lieuLuong,
                            ghiChu = if (drug.ghiChu == AccountSampleData.LEGACY_NOTE ||
                                drug.ghiChu == AccountSampleData.legacyNoteV3(medicine.name)) medicine.note else drug.ghiChu
                        )
                        database.thuocDao().update(updated)
                        schedules.filter { it.thuocId == drug.id && it.trangThaiKichHoat }.forEach {
                            newSchedules.add(it to updated)
                        }
                    }
                    database.cauHinhHeThongDao().luu(CauHinhHeThong(
                        khoaCauHinh = cleanupMarker, giaTri = "1",
                        moTa = "Đã cập nhật tên thuốc và ghi chú."
                    ))
                }
                return@withTransaction
            }
            oldScheduleIds.addAll(database.lichUongThuocDao().layTheoNguoiDung(localId).map { it.id })
            // FK CASCADE tự xóa lịch/lịch sử của thuốc cũ, chỉ thuộc tài khoản đang xử lý.
            database.thuocDao().xoaTheoNguoiDung(localId)
            database.chiSoSucKhoeDao().xoaTheoNguoiDung(localId)
            val scheduleIds = data.medicines.map { medicine ->
                val id = database.thuocDao().insert(Thuoc(
                    nguoiDungId = localId, tenThuoc = medicine.name,
                    lieuLuong = medicine.dose, ghiChu = medicine.note
                )).toInt()
                val drug = Thuoc(id = id, nguoiDungId = localId, tenThuoc = medicine.name,
                    lieuLuong = medicine.dose, ghiChu = medicine.note)
                val schedule = LichUongThuoc(thuocId = id, gio = medicine.hour,
                    ngayBatDau = data.start, cacNgayTrongTuan = "ALL", trangThaiKichHoat = true)
                val scheduleId = database.lichUongThuocDao().insert(schedule).toInt()
                newSchedules.add(schedule.copy(id = scheduleId) to drug)
                scheduleId
            }
            data.history.forEach { row ->
                database.lichSuUongDao().insert(LichSuUong(
                    lichUongId = scheduleIds[row.medicineIndex], thoiGianHen = row.scheduled,
                    trangThai = row.status, thoiGianXacNhan = row.confirmed
                ))
            }
            data.metrics.forEach { row ->
                database.chiSoSucKhoeDao().insert(ChiSoSucKhoe(
                    nguoiDungId = localId, loaiChiSo = row.type, giaTri = row.value,
                    giaTri2 = row.value2, thoiGianDo = row.measured
                ))
            }
            database.cauHinhHeThongDao().luu(CauHinhHeThong(
                khoaCauHinh = marker, giaTri = "1", moTa = "Đã nạp dữ liệu mẫu trực tiếp: 10 thuốc, 70 lịch sử, 40 chỉ số."
            ))
        }
        oldScheduleIds.forEach { id ->
            AlarmScheduler.huyLich(app, id)
            AlarmScheduler.huyCanhBaoBoLo(app, id)
        }
        newSchedules.forEach { (schedule, drug) ->
            try {
                AlarmScheduler.datLichHangNgay(app, schedule, drug.id, drug.tenThuoc, drug.lieuLuong)
            } catch (_: SecurityException) {
                // Android có thể chưa cho phép báo thức chính xác; dữ liệu vẫn hiển thị đầy đủ.
            }
        }
    }

    suspend fun choTaiKhoanDaCo(app: MedMinderApp) {
        for (email in AccountSampleData.EMAILS) {
            val user = app.database.nguoiDungDao().timTheoEmail(email) ?: continue
            choTaiKhoan(app, user.id)
        }
    }
}

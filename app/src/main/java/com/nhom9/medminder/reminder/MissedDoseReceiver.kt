package com.nhom9.medminder.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.R
import com.nhom9.medminder.data.entity.LichSuUong
import com.nhom9.medminder.data.entity.LienKetNguoiThan
import com.nhom9.medminder.data.entity.ThongBao
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Được AlarmScheduler.datCanhBaoBoLo() gọi sau [MedMinderApp.SO_PHUT_CHO_TRUOC_KHI_BAO_BO_LO]
 * phút kể từ giờ hẹn uống thuốc.
 *
 * Nếu tới lúc này người dùng vẫn CHƯA bấm "Đã uống" hay "Bỏ qua" trên thông báo nhắc nhở
 * (tức là chưa có bản ghi LichSuUong nào cho lần hẹn này), receiver sẽ:
 *  1. Ghi nhận trạng thái "bo_lo" (bỏ lỡ) vào lịch sử.
 *  2. Hiển thị 1 thông báo mới trên kênh [MedMinderApp.CHANNEL_ID_BO_LO], kênh này được
 *     cấu hình sẵn âm thanh cảnh báo riêng nên hệ thống sẽ tự phát âm thanh khi thông báo
 *     hiện lên — không cần tự phát MediaPlayer thủ công.
 *  3. Ghi 1 ThongBao (loaiThongBao = CANH_BAO_BO_LO) cho CHÍNH bệnh nhân, để họ thấy lại
 *     trong màn hình "Thông báo".
 *  4. Nếu CauHinhNhac.guiCanhBaoNguoiThan đang bật (mặc định bật): ghi thêm 1 ThongBao cho
 *     TỪNG người thân đã được bệnh nhân chấp nhận cho theo dõi — đây chính là tính năng
 *     "Cảnh báo người thân khi bỏ liều". Vì đây là app cục bộ (không có máy chủ/Firebase),
 *     cảnh báo được lưu dưới dạng ThongBao trong CSDL cục bộ trên CHÍNH máy này — người thân
 *     sẽ thấy khi họ đăng nhập đúng tài khoản của họ trên máy này, đúng theo mô hình đăng
 *     nhập cục bộ (Room) mà dự án đang dùng, không giả lập việc đẩy thông báo sang máy khác.
 */
class MissedDoseReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val lichUongId = intent.getIntExtra(EXTRA_LICH_UONG_ID, -1)
        val thoiGianHen = intent.getLongExtra(EXTRA_THOI_GIAN_HEN, System.currentTimeMillis())
        val tenThuoc = intent.getStringExtra(EXTRA_TEN_THUOC) ?: "Thuốc"
        val lieuLuong = intent.getStringExtra(EXTRA_LIEU_LUONG) ?: ""
        if (lichUongId == -1) return

        // goAsync() cho phép BroadcastReceiver "sống" thêm một chút để chờ coroutine
        // đọc/ghi Room xong, tránh bị hệ thống hủy tiến trình giữa chừng.
        val ketQuaCho = goAsync()
        val app = context.applicationContext as MedMinderApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val chuaXacNhan = app.thuocRepository.laLieuChuaXacNhan(lichUongId, thoiGianHen)
                if (chuaXacNhan) {
                    app.thuocRepository.xacNhanLieu(lichUongId, thoiGianHen, LichSuUong.BO_LO)
                    hienThongBaoBoLo(context, lichUongId, tenThuoc, lieuLuong)
                    guiCanhBaoBoLo(app, lichUongId, thoiGianHen, tenThuoc, lieuLuong)
                }
            } finally {
                ketQuaCho.finish()
            }
        }
    }

    /** Ghi ThongBao cho bệnh nhân + (nếu bật) cho các người thân đang theo dõi, và rung theo cấu hình. */
    private suspend fun guiCanhBaoBoLo(
        app: MedMinderApp,
        lichUongId: Int,
        thoiGianHen: Long,
        tenThuoc: String,
        lieuLuong: String
    ) {
        val lich = app.database.lichUongThuocDao().layTheoId(lichUongId) ?: return
        val thuoc = app.database.thuocDao().layTheoId(lich.thuocId) ?: return
        val benhNhan = app.database.nguoiDungDao().layTheoId(thuoc.nguoiDungId) ?: return

        val cauHinh = app.database.cauHinhNhacDao().layTheoNguoiDung(benhNhan.id)
        val canGuiChoNguoiThan = cauHinh?.guiCanhBaoNguoiThan ?: true
        if (cauHinh?.rung != false) RungHelper.rungMot(app)

        val gioText = SimpleDateFormat("HH:mm dd/MM", Locale("vi", "VN")).format(Date(thoiGianHen))
        val thongBaoDao = app.database.thongBaoDao()

        // 1) Cho chính bệnh nhân
        thongBaoDao.insert(
            ThongBao(
                nguoiNhanId = benhNhan.id,
                noiDung = "Bạn đã bỏ lỡ liều $tenThuoc – $lieuLuong lúc $gioText.",
                loaiThongBao = ThongBao.CANH_BAO_BO_LO
            )
        )

        // 2) Cho từng người thân đã được CHẤP NHẬN theo dõi bệnh nhân này
        if (canGuiChoNguoiThan) {
            val lienKetDao = app.database.lienKetNguoiThanDao()
            val danhSachLienKet = lienKetDao.layNguoiThanCuaBenhNhan(benhNhan.id)
                .first()
                .filter { it.trangThai == LienKetNguoiThan.TRANG_THAI_DA_CHAP_NHAN }

            danhSachLienKet.forEach { lienKet ->
                thongBaoDao.insert(
                    ThongBao(
                        nguoiNhanId = lienKet.nguoiThanId,
                        noiDung = "${benhNhan.hoTen} đã bỏ lỡ liều $tenThuoc – $lieuLuong lúc $gioText.",
                        loaiThongBao = ThongBao.CANH_BAO_BO_LO
                    )
                )
            }
        }
    }

    private fun hienThongBaoBoLo(context: Context, lichUongId: Int, tenThuoc: String, lieuLuong: String) {
        // Dọn thông báo nhắc nhở gốc (nếu người dùng chưa gạt đi) rồi thay bằng cảnh báo bỏ lỡ.
        NotificationManagerCompat.from(context).cancel(lichUongId)

        val notification = NotificationCompat.Builder(context, MedMinderApp.CHANNEL_ID_BO_LO)
            .setSmallIcon(R.drawable.ic_notification_pill)
            .setContentTitle("⚠️ Đã bỏ lỡ liều thuốc")
            .setContentText("$tenThuoc – $lieuLuong chưa được xác nhận đã uống")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .build()

        // Dùng mã thông báo khác với thông báo nhắc gốc để 2 loại không đè lên nhau.
        NotificationManagerCompat.from(context).notify(MA_THONG_BAO_BO_LO_BASE + lichUongId, notification)
    }

    companion object {
        const val EXTRA_LICH_UONG_ID = "extra_lich_uong_id"
        const val EXTRA_THOI_GIAN_HEN = "extra_thoi_gian_hen"
        const val EXTRA_TEN_THUOC = "extra_ten_thuoc"
        const val EXTRA_LIEU_LUONG = "extra_lieu_luong"
        private const val MA_THONG_BAO_BO_LO_BASE = 800_000
    }
}

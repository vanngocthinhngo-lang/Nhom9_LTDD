package com.nhom9.medminder.reminder

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Được AlarmManager gọi đúng giờ uống thuốc.
 * Hiển thị thông báo kèm 2 nút hành động nhanh: "Đã uống" và "Bỏ qua".
 */
class ReminderBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val lichUongId = intent.getIntExtra(EXTRA_LICH_UONG_ID, -1)
        val thuocId = intent.getIntExtra(EXTRA_THUOC_ID, -1)
        val tenThuoc = intent.getStringExtra(EXTRA_TEN_THUOC) ?: "Thuốc"
        val lieuLuong = intent.getStringExtra(EXTRA_LIEU_LUONG) ?: ""
        val gio = intent.getStringExtra(EXTRA_GIO)
        // Dùng mốc "hôm nay lúc giờ này" thống nhất (xem AlarmScheduler.thoiGianHenHomNay)
        // thay vì System.currentTimeMillis(), để khớp với thời điểm người dùng có thể đã
        // xác nhận sẵn trong app trước khi báo thức kịp bắn.
        val thoiGianHen = gio?.let { AlarmScheduler.thoiGianHenHomNay(it) } ?: System.currentTimeMillis()

        val actionUong = buildActionIntent(context, lichUongId, thoiGianHen, ReminderActionReceiver.HANH_DONG_DA_UONG)
        val actionBoQua = buildActionIntent(context, lichUongId, thoiGianHen, ReminderActionReceiver.HANH_DONG_BO_QUA)

        val notification = NotificationCompat.Builder(context, MedMinderApp.CHANNEL_ID_NHAC_NHO)
            .setSmallIcon(R.drawable.ic_notification_pill)
            .setContentTitle("Đến giờ uống thuốc")
            .setContentText("$tenThuoc – $lieuLuong")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .addAction(0, "Đã uống", actionUong)
            .addAction(0, "Bỏ qua", actionBoQua)
            .build()

        NotificationManagerCompat.from(context).notify(lichUongId, notification)

        // goAsync() cho phép receiver "sống" thêm chút để: (1) đọc cấu hình của người dùng
        // (CauHinhNhac.thoiGianNhacLai/rung) từ Room rồi mới đặt báo thức "bỏ lỡ" đúng theo
        // cấu hình đó — TRƯỚC ĐÂY hàm luôn dùng cứng 15 phút bất kể người dùng đã chỉnh gì ở
        // màn hình Cấu hình nhắc; (2) rung theo cấu hình; (3) đọc lại LichUongThuoc để đặt lại
        // báo thức cho NGÀY MAI — trước đây bị bỏ qua (TODO cũ) nên lịch nhắc chỉ bắn được
        // đúng 1 lần rồi thôi, không lặp lại hằng ngày như mô tả trong cacNgayTrongTuan.
        val ketQuaCho = goAsync()
        val app = context.applicationContext as MedMinderApp
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val lich = app.database.lichUongThuocDao().layTheoId(lichUongId)
                val nguoiDungId = if (thuocId != -1) app.database.thuocDao().layTheoId(thuocId)?.nguoiDungId else null
                val cauHinh = nguoiDungId?.let { app.database.cauHinhNhacDao().layTheoNguoiDung(it) }

                // Đặt báo thức kiểm tra "bỏ lỡ": nếu sau [thoiGianNhacLai] phút người dùng vẫn
                // chưa bấm "Đã uống"/"Bỏ qua", MissedDoseReceiver sẽ đánh dấu bỏ lỡ và cảnh báo.
                AlarmScheduler.datCanhBaoBoLo(
                    context = context,
                    lichUongId = lichUongId,
                    thoiGianHen = thoiGianHen,
                    tenThuoc = tenThuoc,
                    lieuLuong = lieuLuong,
                    phutTre = cauHinh?.thoiGianNhacLai ?: MedMinderApp.SO_PHUT_CHO_TRUOC_KHI_BAO_BO_LO
                )

                if (cauHinh?.rung != false) RungHelper.rungMot(context)

                if (lich != null && lich.trangThaiKichHoat) {
                    AlarmScheduler.datLaiChoNgayMai(context, lich, thuocId, tenThuoc, lieuLuong)
                }
            } finally {
                ketQuaCho.finish()
            }
        }
    }

    private fun buildActionIntent(context: Context, lichUongId: Int, thoiGianHen: Long, hanhDong: String): PendingIntent {
        val intent = Intent(context, ReminderActionReceiver::class.java).apply {
            action = hanhDong
            putExtra(EXTRA_LICH_UONG_ID, lichUongId)
            putExtra(ReminderActionReceiver.EXTRA_THOI_GIAN_HEN, thoiGianHen)
        }
        return PendingIntent.getBroadcast(
            context, "$lichUongId$hanhDong".hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val EXTRA_LICH_UONG_ID = "extra_lich_uong_id"
        const val EXTRA_THUOC_ID = "extra_thuoc_id"
        const val EXTRA_TEN_THUOC = "extra_ten_thuoc"
        const val EXTRA_LIEU_LUONG = "extra_lieu_luong"
        const val EXTRA_GIO = "extra_gio"
    }
}

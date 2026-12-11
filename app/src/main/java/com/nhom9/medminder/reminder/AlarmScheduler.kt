package com.nhom9.medminder.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.nhom9.medminder.data.entity.LichUongThuoc
import java.util.Calendar

/**
 * Đặt / hủy báo thức cho một lịch uống thuốc bằng AlarmManager.
 * Dùng setExactAndAllowWhileIdle để thông báo vẫn đúng giờ kể cả khi máy ở chế độ Doze.
 */
object AlarmScheduler {

    fun datLichHangNgay(context: Context, lich: LichUongThuoc, thuocId: Int, tenThuoc: String, lieuLuong: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val (gio, phut) = parseGio(lich.gio)
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, gio)
            set(Calendar.MINUTE, phut)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (before(Calendar.getInstance())) add(Calendar.DAY_OF_YEAR, 1)
        }

        // Bỏ qua những ngày không nằm trong "các ngày trong tuần" đã chọn và không vượt quá
        // ngày kết thúc. Nếu đã hết hạn thì không đặt báo thức nữa (lịch tự dừng).
        var soNgayDaThu = 0
        while (!laNgayHopLe(lich, trigger) && soNgayDaThu < 14) {
            trigger.add(Calendar.DAY_OF_YEAR, 1)
            soNgayDaThu++
        }
        if (!laNgayHopLe(lich, trigger)) return

        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(ReminderBroadcastReceiver.EXTRA_LICH_UONG_ID, lich.id)
            putExtra(ReminderBroadcastReceiver.EXTRA_THUOC_ID, thuocId)
            putExtra(ReminderBroadcastReceiver.EXTRA_TEN_THUOC, tenThuoc)
            putExtra(ReminderBroadcastReceiver.EXTRA_LIEU_LUONG, lieuLuong)
            // Truyền kèm khung giờ "HH:mm" để receiver tự tính ra CÙNG một mốc thoiGianHen
            // ("hôm nay lúc giờ này") thay vì dùng System.currentTimeMillis() tại lúc báo thức
            // bắn — tránh lệch giá trị với lúc người dùng xác nhận thủ công trong app (xem
            // AlarmScheduler.thoiGianHenHomNay).
            putExtra(ReminderBroadcastReceiver.EXTRA_GIO, lich.gio)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, lich.id, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            pendingIntent
        )
    }

    /**
     * Lịch [lich] có áp dụng cho ngày [ngay] hay không:
     *  - [LichUongThuoc.cacNgayTrongTuan] là "ALL" hoặc danh sách như "2,3,4,5,6,7,CN"
     *    (2 = Thứ hai ... 7 = Thứ bảy, CN = Chủ nhật);
     *  - nếu có [LichUongThuoc.ngayKetThuc] thì ngày đó không được vượt quá mốc kết thúc.
     */
    fun laNgayHopLe(lich: LichUongThuoc, ngay: Calendar): Boolean {
        val ketThuc = lich.ngayKetThuc
        if (ketThuc != null && ngay.timeInMillis > ketThuc) return false

        val cacNgay = lich.cacNgayTrongTuan.trim()
        if (cacNgay.isEmpty() || cacNgay.equals("ALL", ignoreCase = true)) return true
        val khoaHomNay = if (ngay.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY) "CN"
        else ngay.get(Calendar.DAY_OF_WEEK).toString()
        return cacNgay.split(",").map { it.trim().uppercase() }.contains(khoaHomNay)
    }

    fun huyLich(context: Context, lichUongId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, lichUongId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    /** Sau khi ReminderBroadcastReceiver xử lý xong 1 lần bắn, gọi lại hàm này để đặt tiếp cho ngày mai. */
    fun datLaiChoNgayMai(context: Context, lich: LichUongThuoc, thuocId: Int, tenThuoc: String, lieuLuong: String) {
        datLichHangNgay(context, lich, thuocId, tenThuoc, lieuLuong)
    }

    /**
     * Mốc giờ hẹn của "hôm nay" cho khung giờ [gio] ("HH:mm") — LUÔN là ngày hôm nay, không
     * cộng thêm ngày như lúc đặt báo thức. Dùng làm "khóa" thoiGianHen thống nhất giữa:
     *  - ReminderBroadcastReceiver khi báo thức thật sự bắn,
     *  - MissedDoseReceiver khi kiểm tra bỏ lỡ,
     *  - và màn hình Trang chủ khi người dùng bấm "Đã uống"/"Bỏ qua" trực tiếp trong app
     *    (có thể bấm TRƯỚC khi báo thức kịp bắn).
     * Nếu 3 nơi trên tự tính thoiGianHen theo System.currentTimeMillis() tại các thời điểm
     * khác nhau, chúng sẽ KHÔNG khớp nhau trong LichSuUong (mỗi lần tạo 1 bản ghi khác nhau),
     * khiến app báo "bỏ lỡ" nhầm dù người dùng đã xác nhận. Quy về 1 hàm tính duy nhất giải
     * quyết triệt để lỗi này.
     */
    fun thoiGianHenHomNay(gio: String): Long {
        val (h, m) = parseGio(gio)
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    /**
     * Đặt 1 báo thức kiểm tra "bỏ lỡ liều" sau [phutTre] phút kể từ giờ hẹn.
     * Khi báo thức này bắn (MissedDoseReceiver), nếu liều vẫn chưa được xác nhận
     * ("Đã uống"/"Bỏ qua") thì sẽ bị đánh dấu bỏ lỡ và phát thông báo kèm âm thanh cảnh báo.
     */
    fun datCanhBaoBoLo(
        context: Context,
        lichUongId: Int,
        thoiGianHen: Long,
        tenThuoc: String,
        lieuLuong: String,
        phutTre: Int = com.nhom9.medminder.MedMinderApp.SO_PHUT_CHO_TRUOC_KHI_BAO_BO_LO
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MissedDoseReceiver::class.java).apply {
            putExtra(MissedDoseReceiver.EXTRA_LICH_UONG_ID, lichUongId)
            putExtra(MissedDoseReceiver.EXTRA_THOI_GIAN_HEN, thoiGianHen)
            putExtra(MissedDoseReceiver.EXTRA_TEN_THUOC, tenThuoc)
            putExtra(MissedDoseReceiver.EXTRA_LIEU_LUONG, lieuLuong)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context, MA_YEU_CAU_CANH_BAO_BO_LO + lichUongId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val gioBan = System.currentTimeMillis() + phutTre * 60_000L
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, gioBan, pendingIntent)
    }

    /** Hủy báo thức kiểm tra bỏ lỡ — gọi khi người dùng đã xác nhận liều trước khi hết giờ chờ. */
    fun huyCanhBaoBoLo(context: Context, lichUongId: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MissedDoseReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context, MA_YEU_CAU_CANH_BAO_BO_LO + lichUongId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun parseGio(gio: String): Pair<Int, Int> {
        val phan = gio.split(":")
        return phan[0].toInt() to phan.getOrElse(1) { "0" }.toInt()
    }

    // Cộng thêm 1 hằng số lớn vào lichUongId để mã yêu cầu (requestCode) của báo thức
    // "bỏ lỡ" không bao giờ trùng với mã yêu cầu của báo thức nhắc nhở gốc.
    private const val MA_YEU_CAU_CANH_BAO_BO_LO = 900_000
}

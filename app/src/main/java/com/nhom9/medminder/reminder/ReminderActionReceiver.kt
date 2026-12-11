package com.nhom9.medminder.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.LichSuUong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Xử lý khi người dùng bấm "Đã uống" hoặc "Bỏ qua" ngay trên thông báo,
 * không cần mở ứng dụng lên.
 */
class ReminderActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val lichUongId = intent.getIntExtra(EXTRA_LICH_UONG_ID, -1)
        val thoiGianHen = intent.getLongExtra(EXTRA_THOI_GIAN_HEN, System.currentTimeMillis())
        val trangThai = when (intent.action) {
            HANH_DONG_DA_UONG -> LichSuUong.DA_UONG
            else -> LichSuUong.BO_QUA
        }

        val app = context.applicationContext as MedMinderApp
        CoroutineScope(Dispatchers.IO).launch {
            app.thuocRepository.xacNhanLieu(lichUongId, thoiGianHen, trangThai)
        }

        // Người dùng đã phản hồi kịp thời -> hủy báo thức kiểm tra bỏ lỡ đã đặt trước đó,
        // tránh việc bị báo "bỏ lỡ" nhầm dù đã bấm xác nhận.
        AlarmScheduler.huyCanhBaoBoLo(context, lichUongId)

        NotificationManagerCompat.from(context).cancel(lichUongId)
    }

    companion object {
        const val HANH_DONG_DA_UONG = "com.nhom9.medminder.action.DA_UONG"
        const val HANH_DONG_BO_QUA = "com.nhom9.medminder.action.BO_QUA"
        const val EXTRA_LICH_UONG_ID = "extra_lich_uong_id"
        const val EXTRA_THOI_GIAN_HEN = "extra_thoi_gian_hen"
    }
}

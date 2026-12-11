package com.nhom9.medminder.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.nhom9.medminder.MedMinderApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Sau khi điện thoại khởi động lại, AlarmManager sẽ mất hết các báo thức đã đặt.
 * Receiver này đọc lại toàn bộ lịch đang bật trong Room và đặt lại từ đầu.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return

        val app = context.applicationContext as MedMinderApp
        CoroutineScope(Dispatchers.IO).launch {
            val danhSachLich = app.thuocRepository.layTatCaLichDangBat()
            danhSachLich.forEach { lich ->
                val thuoc = app.database.thuocDao().layTheoId(lich.thuocId)
                if (thuoc != null) {
                    AlarmScheduler.datLichHangNgay(context, lich, thuoc.id, thuoc.tenThuoc, thuoc.lieuLuong)
                }
            }
        }
    }
}

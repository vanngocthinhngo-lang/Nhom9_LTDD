package com.nhom9.medminder.reminder

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Rung thiết bị 1 lần khi có thông báo, ĐỘC LẬP với cấu hình rung của kênh thông báo hệ
 * thống — để công tắc "Rung khi nhắc" trong Cấu hình nhắc & thông báo (CauHinhNhac.rung)
 * thực sự có tác dụng bật/tắt được (khác với âm thanh kênh, rung có thể gọi trực tiếp qua
 * Vibrator ở bất kỳ thời điểm nào, không bị hệ thống khóa như NotificationChannel).
 */
object RungHelper {
    private const val THOI_GIAN_RUNG_MS = 400L

    fun rungMot(context: Context) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createOneShot(THOI_GIAN_RUNG_MS, VibrationEffect.DEFAULT_AMPLITUDE))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(THOI_GIAN_RUNG_MS)
        }
    }
}

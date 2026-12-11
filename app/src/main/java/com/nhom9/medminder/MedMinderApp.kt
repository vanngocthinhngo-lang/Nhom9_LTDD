package com.nhom9.medminder

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import com.nhom9.medminder.data.AppDatabase
import com.nhom9.medminder.data.entity.NguoiDung
import com.nhom9.medminder.data.entity.VaiTro
import com.nhom9.medminder.data.entity.VaiTroConst
import com.nhom9.medminder.data.repository.ChiSoSucKhoeRepository
import com.nhom9.medminder.data.repository.ThuocRepository
import com.nhom9.medminder.data.session.MatKhauUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

class MedMinderApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val thuocRepository: ThuocRepository by lazy {
        ThuocRepository(database.thuocDao(), database.lichUongThuocDao(), database.lichSuUongDao())
    }

    val chiSoSucKhoeRepository: ChiSoSucKhoeRepository by lazy {
        ChiSoSucKhoeRepository(database.chiSoSucKhoeDao(), database.nguongCanhBaoDao())
    }

    override fun onCreate() {
        super.onCreate()
        taoKenhThongBao()
        // Tạo sẵn 1 người dùng mặc định (id = 1) để các màn hình demo
        // (đang hard-code nguoiDungId = 1) có bản ghi NguoiDung hợp lệ để tham chiếu.
        // Nếu không có bước này, insert Thuoc/ChiSoSucKhoe sẽ vi phạm khóa ngoại và app bị crash.
        runBlocking(Dispatchers.IO) {
            khoiTaoNguoiDungMacDinh()
            com.nhom9.medminder.data.sample.DuLieuHaiTaiKhoan.choTaiKhoanDaCo(this@MedMinderApp)
        }
        com.nhom9.medminder.lan.LanSync.install(this)
    }

    private suspend fun khoiTaoNguoiDungMacDinh() {
        val nguoiDungDao = database.nguoiDungDao()
        val vaiTroDao = database.vaiTroDao()

        suspend fun layHoacTaoVaiTro(ten: String, moTa: String): Int =
            vaiTroDao.timTheoTen(ten)?.id
                ?: vaiTroDao.insert(VaiTro(tenVaiTro = ten, moTa = moTa)).toInt()

        // 1) Người dùng demo (id = 1) cho nút "Dùng thử".
        if (nguoiDungDao.layTheoId(1) == null) {
            nguoiDungDao.insert(
                NguoiDung(
                    hoTen = "Người dùng demo",
                    email = "demo@medminder.vn",
                    matKhau = "",
                    vaiTroId = layHoacTaoVaiTro(VaiTroConst.BENH_NHAN, "Bệnh nhân")
                )
            )
        }

        // 2) Tài khoản Admin có sẵn. Không còn cho tự đăng ký Admin ở màn Đăng ký nữa
        //    (trước đây ai cũng tự tạo được tài khoản quản trị).
        if (nguoiDungDao.timTheoEmail(EMAIL_ADMIN_MAC_DINH) == null) {
            nguoiDungDao.insert(
                NguoiDung(
                    hoTen = "Quản trị viên",
                    email = EMAIL_ADMIN_MAC_DINH,
                    matKhau = MatKhauUtil.bam(MAT_KHAU_ADMIN_MAC_DINH),
                    vaiTroId = layHoacTaoVaiTro(VaiTroConst.ADMIN, "Quản trị viên")
                )
            )
        }
    }

    /** Tạo 2 kênh thông báo (nhắc nhở bình thường + cảnh báo bỏ lỡ) với âm thanh mặc định. */
    private fun taoKenhThongBao() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)

        // Kênh nhắc giờ uống thuốc bình thường
        val kenhNhacNho = NotificationChannel(
            CHANNEL_ID_NHAC_NHO,
            getString(R.string.reminder_channel_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = getString(R.string.reminder_channel_desc)
        }
        manager.createNotificationChannel(kenhNhacNho)

        taoLaiKenhBoLo(amThanhBoLoDaLuu())
    }

    /**
     * (Re)tạo kênh "Cảnh báo bỏ lỡ liều" với âm thanh theo [amThanhKey] ("manh" | "nhe").
     * Trên Android 8.0+ (O+), âm thanh của 1 kênh thông báo là CỐ ĐỊNH ngay khi kênh được tạo lần
     * đầu — hệ thống bỏ qua Notification.Builder.setSound() sau đó. Vì vậy, để mục "Âm thanh cảnh
     * báo" trong màn hình Cấu hình nhắc thực sự có tác dụng, ta phải XÓA rồi TẠO LẠI kênh với âm
     * thanh mới mỗi khi người dùng đổi lựa chọn (gọi từ CauHinhNhacViewModel sau khi lưu).
     */
    fun taoLaiKenhBoLo(amThanhKey: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java)
        manager.deleteNotificationChannel(CHANNEL_ID_BO_LO)

        val amThanhUri: Uri = when (amThanhKey) {
            AM_THANH_NHE -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        } ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val thuocTinhAmThanh = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val kenhBoLo = NotificationChannel(
            CHANNEL_ID_BO_LO,
            "Cảnh báo bỏ lỡ liều thuốc",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Phát âm thanh cảnh báo khi một liều thuốc bị bỏ lỡ (không xác nhận đúng giờ)"
            enableVibration(true)
            setSound(amThanhUri, thuocTinhAmThanh)
        }
        manager.createNotificationChannel(kenhBoLo)
        luuAmThanhBoLo(amThanhKey)
    }

    private fun amThanhBoLoDaLuu(): String =
        getSharedPreferences(PREFS_AM_THANH, Context.MODE_PRIVATE).getString(KHOA_AM_THANH, AM_THANH_MANH) ?: AM_THANH_MANH

    private fun luuAmThanhBoLo(amThanhKey: String) {
        getSharedPreferences(PREFS_AM_THANH, Context.MODE_PRIVATE).edit()
            .putString(KHOA_AM_THANH, amThanhKey).apply()
    }

    companion object {
        const val CHANNEL_ID_NHAC_NHO = "kenh_nhac_uong_thuoc"
        const val CHANNEL_ID_BO_LO = "kenh_bo_lo_lieu"

        /** Số phút chờ sau giờ hẹn: nếu người dùng chưa bấm "Đã uống"/"Bỏ qua" thì coi là bỏ lỡ. */
        const val SO_PHUT_CHO_TRUOC_KHI_BAO_BO_LO = 5

        /** Tài khoản Admin được tạo sẵn khi cài app. */
        const val EMAIL_ADMIN_MAC_DINH = "admin@medminder.vn"
        const val MAT_KHAU_ADMIN_MAC_DINH = "admin123"

        /** Mật khẩu mà Admin đặt lại cho người dùng quên mật khẩu. */
        const val MAT_KHAU_DAT_LAI = "123456"

        const val AM_THANH_MANH = "manh"
        const val AM_THANH_NHE = "nhe"

        private const val PREFS_AM_THANH = "medminder_am_thanh"
        private const val KHOA_AM_THANH = "am_thanh_bo_lo"
    }
}

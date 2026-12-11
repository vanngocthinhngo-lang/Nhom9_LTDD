package com.nhom9.medminder.ui.screens.dangnhap

import android.app.Application
import com.nhom9.medminder.lan.LanApi
import org.json.JSONObject
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.NguoiDung
import com.nhom9.medminder.data.entity.VaiTro
import com.nhom9.medminder.data.entity.VaiTroConst
import com.nhom9.medminder.data.session.MatKhauUtil
import com.nhom9.medminder.data.session.SessionManager
import com.nhom9.medminder.data.session.SinhTracPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val REGEX_EMAIL = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")

/**
 * Xử lý Đăng nhập / Đăng ký tài khoản / Dùng thử.
 * Lưu ý: đây vẫn là bản CSDL cục bộ (Room), chưa nối Firebase Authentication -
 * mật khẩu được băm SHA-256 trước khi lưu để không lưu bản rõ trong máy.
 */
class AuthViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val nguoiDungDao = medApp.database.nguoiDungDao()
    private val vaiTroDao = medApp.database.vaiTroDao()

    var dangXuLy by mutableStateOf(false)
        private set

    /** [onThanhCong] nhận vào tên vai trò ("benh_nhan" | "nguoi_than" | "admin") để nơi gọi điều hướng đúng màn hình. */
    fun dangNhap(email: String, matKhau: String, onThanhCong: (String) -> Unit, onLoi: (String) -> Unit) {
        val emailSach = email.trim()
        if (emailSach.isBlank() || matKhau.isBlank()) {
            onLoi("Vui lòng nhập đầy đủ email và mật khẩu")
            return
        }

        if (LanApi.enabled(medApp)) {
            authLan(false, "", emailSach, matKhau, onThanhCong, onLoi)
            return
        }
        viewModelScope.launch {
            dangXuLy = true
            val ketQua = withContext(Dispatchers.IO) {
                val nguoiDung = nguoiDungDao.timTheoEmail(emailSach)
                val vaiTro = nguoiDung?.let { vaiTroDao.layTheoId(it.vaiTroId) }
                nguoiDung to vaiTro
            }
            dangXuLy = false
            val (nguoiDung, vaiTro) = ketQua

            val matKhauBam = MatKhauUtil.bam(matKhau)
            // So khớp cả mật khẩu đã băm lẫn bản rõ để tương thích với người dùng demo
            // được MedMinderApp tạo sẵn (matKhau = "").
            val mkHopLe = nguoiDung != null &&
                (nguoiDung.matKhau == matKhauBam || nguoiDung.matKhau == matKhau)

            when {
                nguoiDung == null || !mkHopLe -> onLoi("Email hoặc mật khẩu không đúng")
                nguoiDung.biKhoa -> onLoi("Tài khoản của bạn đã bị quản trị viên khóa.")
                else -> {
                    withContext(Dispatchers.IO) {
                        com.nhom9.medminder.data.sample.DuLieuHaiTaiKhoan.choTaiKhoan(medApp, nguoiDung.id)
                    }
                    val tenVaiTro = vaiTro?.tenVaiTro ?: VaiTroConst.BENH_NHAN
                    SessionManager.luuPhien(medApp, nguoiDung.id, nguoiDung.email, tenVaiTro)
                    onThanhCong(tenVaiTro)
                }
            }
        }
    }

    /**
     * Gọi SAU KHI BiometricPrompt đã xác thực thành công: đăng nhập vào tài khoản đã bật
     * "Đăng nhập bằng khuôn mặt / vân tay" trên máy này. Vẫn kiểm tra tài khoản còn tồn tại / bị khóa.
     */
    fun dangNhapSinhTrac(onThanhCong: (String) -> Unit, onLoi: (String) -> Unit) {
        val id = SinhTracPrefs.nguoiDungId(medApp)
        if (id == null) {
            onLoi("Chưa bật đăng nhập bằng khuôn mặt. Hãy đăng nhập bằng mật khẩu rồi bật trong Cá nhân & Cài đặt.")
            return
        }
        if (LanApi.enabled(medApp)) {
            viewModelScope.launch {
                try {
                    val nguoiDung = withContext(Dispatchers.IO) { nguoiDungDao.layTheoId(id) }
                    if (nguoiDung == null) {
                        SinhTracPrefs.tat(medApp)
                        onLoi("Tài khoản không còn tồn tại. Hãy đăng nhập bằng mật khẩu.")
                        return@launch
                    }
                    if (nguoiDung.biKhoa) { onLoi("Tài khoản của bạn đã bị quản trị viên khóa."); return@launch }

                    // Đăng xuất đã xóa token đang dùng -> lấy lại từ bản sao riêng của sinh trắc học.
                    var connection = LanApi.connection(medApp)?.takeIf { it.localId == id }
                    val khoiPhuc = connection == null
                    if (connection == null) connection = LanApi.khoiPhucChoSinhTrac(medApp, id)
                    if (connection == null) {
                        onLoi("Chưa có phiên Wi-Fi cho khuôn mặt/vân tay (máy chủ mới hoặc chưa đăng nhập bằng mật khẩu). " +
                            "Hãy đăng nhập bằng mật khẩu một lần.")
                        return@launch
                    }
                    try {
                        LanApi.call(connection, "/me") // kiểm tra token còn hiệu lực trên máy chủ
                    } catch (loi: com.nhom9.medminder.lan.LanException) {
                        if (loi.status == 401) {
                            LanApi.clear(medApp); LanApi.clearBiometric(medApp)
                            onLoi("Phiên Wi-Fi đã hết hạn. Hãy đăng nhập bằng mật khẩu để xác thực lại.")
                            return@launch
                        }
                        throw loi
                    }
                    if (khoiPhuc) {
                        SessionManager.luuPhien(medApp, nguoiDung.id, nguoiDung.email, VaiTroConst.BENH_NHAN)
                    }
                    onThanhCong(VaiTroConst.BENH_NHAN)
                } catch (cancel: CancellationException) { throw cancel
                } catch (error: Exception) { onLoi(error.message ?: "Không kết nối được máy chủ Wi-Fi") }
            }
            return
        }
        viewModelScope.launch {
            val (nguoiDung, vaiTro) = withContext(Dispatchers.IO) {
                val nd = nguoiDungDao.layTheoId(id)
                nd to nd?.let { vaiTroDao.layTheoId(it.vaiTroId) }
            }
            when {
                nguoiDung == null -> {
                    SinhTracPrefs.tat(medApp)
                    onLoi("Tài khoản không còn tồn tại. Hãy đăng nhập bằng mật khẩu.")
                }
                nguoiDung.biKhoa -> onLoi("Tài khoản của bạn đã bị quản trị viên khóa.")
                else -> {
                    withContext(Dispatchers.IO) {
                        com.nhom9.medminder.data.sample.DuLieuHaiTaiKhoan.choTaiKhoan(medApp, nguoiDung.id)
                    }
                    val tenVaiTro = vaiTro?.tenVaiTro ?: VaiTroConst.BENH_NHAN
                    SessionManager.luuPhien(medApp, nguoiDung.id, nguoiDung.email, tenVaiTro)
                    onThanhCong(tenVaiTro)
                }
            }
        }
    }

    fun dangKy(
        hoTen: String,
        email: String,
        matKhau: String,
        xacNhanMatKhau: String,
        vaiTroChon: String = VaiTroConst.BENH_NHAN,
        onThanhCong: (String) -> Unit,
        onLoi: (String) -> Unit
    ) {
        val hoTenSach = hoTen.trim()
        val emailSach = email.trim()

        // Tài khoản Admin chỉ do hệ thống tạo sẵn, không cho tự đăng ký.
        if (vaiTroChon == VaiTroConst.ADMIN) {
            onLoi("Không thể tự đăng ký tài khoản quản trị")
            return
        }

        when {
            hoTenSach.isBlank() || emailSach.isBlank() || matKhau.isBlank() -> {
                onLoi("Vui lòng nhập đầy đủ họ tên, email và mật khẩu"); return
            }
            !REGEX_EMAIL.matches(emailSach) -> {
                onLoi("Email không hợp lệ"); return
            }
            matKhau.length < 6 -> {
                onLoi("Mật khẩu cần tối thiểu 6 ký tự"); return
            }
            matKhau != xacNhanMatKhau -> {
                onLoi("Mật khẩu xác nhận không khớp"); return
            }
        }

        if (LanApi.enabled(medApp)) {
            authLan(true, hoTenSach, emailSach, matKhau, onThanhCong, onLoi)
            return
        }
        viewModelScope.launch {
            dangXuLy = true
            val idMoi = withContext(Dispatchers.IO) {
                val daTonTai = nguoiDungDao.timTheoEmail(emailSach)
                if (daTonTai != null) return@withContext null

                val vaiTroHienCo = vaiTroDao.timTheoTen(vaiTroChon)
                val vaiTroId = vaiTroHienCo?.id
                    ?: vaiTroDao.insert(VaiTro(tenVaiTro = vaiTroChon, moTa = null)).toInt()

                nguoiDungDao.insert(
                    NguoiDung(
                        hoTen = hoTenSach,
                        email = emailSach,
                        matKhau = MatKhauUtil.bam(matKhau),
                        vaiTroId = vaiTroId
                    )
                ).toInt()
            }
            dangXuLy = false

            if (idMoi != null) {
                SessionManager.luuPhien(medApp, idMoi, emailSach, vaiTroChon)
                onThanhCong(vaiTroChon)
            } else {
                onLoi("Email này đã được đăng ký, vui lòng đăng nhập")
            }
        }
    }


    /** Authenticate centrally, then map to a LOCAL Room ID. Never use remote IDs as Room keys. */
    private fun authLan(register: Boolean, name: String, email: String, password: String,
                        success: (String) -> Unit, failure: (String) -> Unit) {
        if (dangXuLy) return
        viewModelScope.launch {
            dangXuLy = true
            try {
                val normalized = email.trim().lowercase(java.util.Locale.ROOT)
                val address = LanApi.server(medApp)
                // Protect pre-existing local records from being attached to an unrelated remote identity.
                val local = withContext(Dispatchers.IO) { nguoiDungDao.timTheoEmail(normalized) ?: nguoiDungDao.timTheoEmail(email.trim()) }
                if (local != null && local.matKhau != MatKhauUtil.bam(password) && local.matKhau != password) {
                    failure("Mật khẩu khác tài khoản đang lưu trên máy. Hãy dùng cùng mật khẩu hoặc email mới.")
                    return@launch
                }
                if (local?.biKhoa == true) { failure("Tài khoản cục bộ đã bị khóa"); return@launch }
                val response = LanApi.request(address, if (register) "/register" else "/login", "POST",
                    JSONObject().put("email", normalized).put("password", password).put("name", name))
                val person = response.getJSONObject("user")
                val localId = withContext(Dispatchers.IO) {
                    if (local != null) local.id else {
                        val role = vaiTroDao.timTheoTen(VaiTroConst.BENH_NHAN)?.id
                            ?: vaiTroDao.insert(VaiTro(tenVaiTro=VaiTroConst.BENH_NHAN, moTa=null)).toInt()
                        nguoiDungDao.insert(NguoiDung(hoTen=person.getString("name"),email=normalized,
                            matKhau=MatKhauUtil.bam(password),vaiTroId=role)).toInt()
                    }
                }
                check(address == LanApi.server(medApp)) { "Địa chỉ máy chủ đã thay đổi; hãy đăng nhập lại" }
                withContext(Dispatchers.IO) {
                    com.nhom9.medminder.data.sample.DuLieuHaiTaiKhoan.choTaiKhoan(medApp, localId)
                }
                LanApi.bind(medApp, localId, response)
                SessionManager.luuPhien(medApp,localId,normalized,VaiTroConst.BENH_NHAN)
                success(VaiTroConst.BENH_NHAN)
            } catch (cancel: CancellationException) { throw cancel
            } catch (error: Exception) {
                failure(error.message ?: "Không kết nối được máy chủ. Kiểm tra Wi-Fi, IP và cổng 8080.")
            } finally { dangXuLy = false }
        }
    }

    /** Vào thẳng ứng dụng với người dùng demo cục bộ (không cần tạo tài khoản) - luôn là bệnh nhân. */
    fun dungThu(onXong: () -> Unit) {
        LanApi.clear(medApp)
        SessionManager.luuPhien(medApp, SessionManager.ID_NGUOI_DUNG_DEMO, "demo@medminder.vn", VaiTroConst.BENH_NHAN)
        onXong()
    }
}

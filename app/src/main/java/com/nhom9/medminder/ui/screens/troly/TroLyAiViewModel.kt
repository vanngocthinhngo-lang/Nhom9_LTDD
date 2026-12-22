package com.nhom9.medminder.ui.screens.troly

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.ai.LoiGemini
import com.nhom9.medminder.ai.LuotChat
import com.nhom9.medminder.ai.TroLyAi
import com.nhom9.medminder.data.session.SessionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Một tin nhắn trong khung chat. [laLoi] = true cho thông báo lỗi (không gửi lại cho AI). */
data class TinNhan(val laNguoiDung: Boolean, val noiDung: String, val laLoi: Boolean = false)

class TroLyAiViewModel(app: Application) : AndroidViewModel(app) {
    private val medApp = app as MedMinderApp
    private val nguoiDungId = SessionManager.layNguoiDungIdHienTai(app) ?: SessionManager.ID_NGUOI_DUNG_DEMO

    // --- Chatbot ---
    val tinNhan = mutableStateListOf<TinNhan>()
    var dangTraLoi by mutableStateOf(false)
        private set

    /** Bật = gửi kèm danh sách thuốc, tuân thủ và chỉ số sức khỏe (ẩn danh) để AI trả lời sát hơn. */
    var kemDuLieu by mutableStateOf(false)

    // --- Phân tích ---
    var dangPhanTich by mutableStateOf(false)
        private set
    var ketQuaPhanTich by mutableStateOf<String?>(null)
        private set
    var loiPhanTich by mutableStateOf<String?>(null)
        private set

    fun gui(noiDung: String) {
        val cauHoi = noiDung.trim()
        if (cauHoi.isEmpty() || dangTraLoi) return
        tinNhan.add(TinNhan(laNguoiDung = true, noiDung = cauHoi))
        dangTraLoi = true
        viewModelScope.launch {
            try {
                val nguCanh = if (kemDuLieu) TroLyAi.xayDungNguCanh(medApp, nguoiDungId) else null
                val traLoi = TroLyAi.traLoi(xayLichSu(), nguCanh)
                tinNhan.add(TinNhan(laNguoiDung = false, noiDung = traLoi))
            } catch (e: CancellationException) {
                throw e
            } catch (e: LoiGemini) {
                tinNhan.add(TinNhan(false, e.thongDiep, laLoi = true))
            } catch (e: Exception) {
                tinNhan.add(TinNhan(false, "Đã xảy ra lỗi, vui lòng thử lại.", laLoi = true))
            } finally {
                dangTraLoi = false
            }
        }
    }

    fun xoaCuocTroChuyen() {
        if (!dangTraLoi) tinNhan.clear()
    }

    fun phanTichSucKhoe() {
        if (dangPhanTich) return
        dangPhanTich = true
        loiPhanTich = null
        viewModelScope.launch {
            try {
                val nguCanh = TroLyAi.xayDungNguCanh(medApp, nguoiDungId)
                ketQuaPhanTich = TroLyAi.phanTich(nguCanh)
            } catch (e: CancellationException) {
                throw e
            } catch (e: LoiGemini) {
                loiPhanTich = e.thongDiep
            } catch (e: Exception) {
                loiPhanTich = "Đã xảy ra lỗi, vui lòng thử lại."
            } finally {
                dangPhanTich = false
            }
        }
    }

    /** Ghép các tin nhắn thành lịch sử xen kẽ user/model (bỏ tin lỗi), tối đa 20 lượt gần nhất, bắt đầu bằng user. */
    private fun xayLichSu(): List<LuotChat> {
        val ketQua = mutableListOf<LuotChat>()
        tinNhan.filter { !it.laLoi }.forEach { t ->
            val vaiTro = if (t.laNguoiDung) "user" else "model"
            if (ketQua.isNotEmpty() && ketQua.last().vaiTro == vaiTro) {
                ketQua[ketQua.lastIndex] = ketQua.last().copy(noiDung = ketQua.last().noiDung + "\n" + t.noiDung)
            } else {
                ketQua.add(LuotChat(vaiTro, t.noiDung))
            }
        }
        val ganDay = ketQua.takeLast(20).toMutableList()
        while (ganDay.isNotEmpty() && ganDay.first().vaiTro != "user") ganDay.removeAt(0)
        return ganDay
    }
}

// ViewModel tro ly AI - Do Thi Thuy Trang

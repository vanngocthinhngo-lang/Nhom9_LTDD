package com.nhom9.medminder.lan

import android.content.Context
import com.nhom9.medminder.BuildConfig
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.session.SessionManager
import com.nhom9.medminder.data.session.SinhTracPrefs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

class LanException(val status: Int, message: String) : Exception(message)

/** A request captures server, token and local account together, avoiding account-switch races. */
data class LanConnection(val server: String, val token: String, val localId: Int, val remoteId: Int)

object LanApi {
    private fun prefs(c: Context) = c.getSharedPreferences("medminder_lan", Context.MODE_PRIVATE)
    fun server(c: Context): String = prefs(c).getString("server", "") ?: ""
    fun enabled(c: Context) = server(c).isNotBlank()
    fun configure(c: Context, address: String) {
        val raw = address.trim().trimEnd('/')
        if (raw.isNotBlank()) {
            val url = try { URL(raw) } catch (_: Exception) { throw Exception("Nhập địa chỉ dạng http://192.168.1.10:8080") }
            require(url.protocol in listOf("http", "https") && url.host.isNotBlank() &&
                url.userInfo == null && url.query == null && url.ref == null && url.path in listOf("", "/")) {
                "Địa chỉ chỉ gồm giao thức, IP/tên máy và cổng"
            }
            require(BuildConfig.DEBUG || url.protocol == "https") { "Bản release yêu cầu HTTPS; demo Wi-Fi hãy cài bản debug" }
        }
        if (raw != server(c)) {
            prefs(c).edit().remove("token").remove("localId").remove("remoteId").putString("server", raw).apply()
            clearBiometric(c) // token cũ thuộc máy chủ khác, không dùng lại được
        }
    }
    fun bind(c: Context, localId: Int, response: JSONObject) {
        prefs(c).edit().putString("token",response.getString("token"))
            .putInt("localId",localId).putInt("remoteId",response.getJSONObject("user").getInt("id")).apply()
        // Tài khoản này đang bật khuôn mặt/vân tay -> giữ 1 bản token riêng sống qua đăng xuất.
        if (SinhTracPrefs.nguoiDungId(c) == localId) saoLuuChoSinhTrac(c)
    }

    // --- Token dành riêng cho đăng nhập khuôn mặt/vân tay (file riêng, không bị xóa khi đăng xuất) ---
    private fun bioPrefs(c: Context) = c.getSharedPreferences("medminder_lan_bio", Context.MODE_PRIVATE)

    /** Sao lưu token hiện tại (nếu có) cho đăng nhập sinh trắc học. */
    fun saoLuuChoSinhTrac(c: Context) {
        val p = prefs(c)
        val token = p.getString("token", null) ?: return
        bioPrefs(c).edit().putString("server", server(c)).putString("token", token)
            .putInt("localId", p.getInt("localId", -1)).putInt("remoteId", p.getInt("remoteId", -1)).apply()
    }

    fun clearBiometric(c: Context) { bioPrefs(c).edit().clear().apply() }

    /** Khôi phục phiên Wi-Fi từ bản sao; chỉ khi cùng máy chủ và cùng tài khoản [localId]. */
    fun khoiPhucChoSinhTrac(c: Context, localId: Int): LanConnection? {
        val b = bioPrefs(c)
        val token = b.getString("token", null) ?: return null
        if (b.getInt("localId", -1) != localId || b.getString("server", "") != server(c) || !enabled(c)) return null
        val remoteId = b.getInt("remoteId", -1)
        prefs(c).edit().putString("token", token).putInt("localId", localId).putInt("remoteId", remoteId).apply()
        return LanConnection(server(c), token, localId, remoteId)
    }
    fun clear(c: Context) { prefs(c).edit().remove("token").remove("localId").remove("remoteId").apply() }
    fun connection(c: Context): LanConnection? {
        val p=prefs(c)
        val id=SessionManager.layNguoiDungIdHienTai(c) ?: return null
        val token=p.getString("token",null) ?: return null
        if (id != p.getInt("localId",-1) || !enabled(c)) return null
        return LanConnection(server(c),token,id,p.getInt("remoteId",-1))
    }
    fun device(c: Context): String {
        val p=prefs(c)
        return p.getString("device",null) ?: UUID.randomUUID().toString().also { p.edit().putString("device",it).apply() }
    }
    suspend fun request(server: String, path: String, method: String = "GET", body: JSONObject? = null, token: String = ""): JSONObject = withContext(Dispatchers.IO) {
        val conn=(URL(server+path).openConnection() as HttpURLConnection)
        try {
            conn.connectTimeout=6000
            conn.readTimeout=12000
            conn.instanceFollowRedirects=false
            conn.requestMethod=method
            conn.setRequestProperty("Accept","application/json")
            if (token.isNotBlank()) conn.setRequestProperty("Authorization","Bearer $token")
            if (body != null) {
                conn.doOutput=true
                conn.setRequestProperty("Content-Type","application/json; charset=utf-8")
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code=conn.responseCode
            val stream=if (code in 200..299) conn.inputStream else conn.errorStream
            val raw=stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val result=try { JSONObject(raw) } catch (_: Exception) { throw Exception("Máy chủ trả dữ liệu không hợp lệ; kiểm tra IP và cổng") }
            if (code !in 200..299) throw LanException(code,result.optString("error","Lỗi kết nối $code"))
            result
        } finally { conn.disconnect() }
    }
    suspend fun call(connection: LanConnection, path: String, method: String = "GET", body: JSONObject? = null) =
        request(connection.server,path,method,body,connection.token)

    /** Per-device snapshots avoid mixing Room integer IDs from different phones. */
    suspend fun sync(app: MedMinderApp) {
        val c=connection(app) ?: return
        val history=app.database.lichSuUongDao().layLichSu(c.localId).first().take(500)
        val metrics=app.database.chiSoSucKhoeDao().layGanDay(c.localId,500).first()
        val rows=JSONArray()
        history.forEach { row ->
            rows.put(JSONObject().put("id",row.lichSu.id).put("medicine",row.tenThuoc).put("dose",row.lieuLuong)
                .put("hour",row.gio).put("scheduled",row.lichSu.thoiGianHen).put("status",row.lichSu.trangThai)
                .put("confirmed",row.lichSu.thoiGianXacNhan ?: JSONObject.NULL))
        }
        val values=JSONArray()
        metrics.forEach { row ->
            values.put(JSONObject().put("id",row.id).put("type",row.loaiChiSo).put("value",row.giaTri)
                .put("value2",row.giaTri2 ?: JSONObject.NULL).put("measured",row.thoiGianDo))
        }
        if (connection(app) != c) return
        call(c,"/snapshot","POST",JSONObject().put("device",device(app)).put("history",rows).put("metrics",values))
    }
}

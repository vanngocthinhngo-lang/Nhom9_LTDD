package com.nhom9.medminder.lan

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nhom9.medminder.MedMinderApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LanConfigPanel() {
    val context=LocalContext.current
    var show by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf(LanApi.server(context)) }
    var message by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope=rememberCoroutineScope()
    OutlinedButton(onClick={ show=true }) {
        Text(if (LanApi.enabled(context)) "Máy chủ: ${LanApi.server(context)}" else "Thiết lập kết nối Wi-Fi hai điện thoại")
    }
    if (show) AlertDialog(onDismissRequest={ if (!busy) show=false }, title={ Text("Máy chủ MedMinder") },text={
        Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            Text("Nhập cùng địa chỉ laptop trên cả hai điện thoại. Để trống để dùng dữ liệu cục bộ.")
            OutlinedTextField(value=address,onValueChange={ address=it; message="" },singleLine=true,
                enabled=!busy,label={ Text("http://192.168.1.10:8080") })
            Text("HTTP dành cho demo với dữ liệu giả trên Wi-Fi tin cậy. Bản release dùng HTTPS.",style=MaterialTheme.typography.bodySmall)
            if (message.isNotBlank()) Text(message)
        }
    },confirmButton={
        TextButton(enabled=!busy,onClick={
            scope.launch {
                busy=true
                try {
                    val candidate=address.trim().trimEnd('/')
                    if (candidate.isNotBlank()) {
                        val health=LanApi.request(candidate,"/health")
                        check(health.optString("service")=="MedMinder LAN") { "Địa chỉ này không phải máy chủ MedMinder" }
                    }
                    LanApi.configure(context,address)
                    show=false
                } catch (cancel: CancellationException) { throw cancel
                } catch (error: Exception) { message=error.message ?: "Không kết nối được máy chủ"
                } finally { busy=false }
            }
        }) { Text(if (busy) "Đang kiểm tra..." else "Kiểm tra & lưu") }
    },dismissButton={ TextButton(enabled=!busy,onClick={ show=false }) { Text("Hủy") } })
}

private fun JSONArray.objects(): List<JSONObject> = (0 until length()).map { getJSONObject(it) }
private fun date(millis: Long): String = SimpleDateFormat("dd/MM/yyyy HH:mm",Locale.getDefault()).format(Date(millis))
private fun status(raw: String) = when(raw) {
    "da_chap_nhan" -> "Đã liên kết"
    "cho_xac_nhan" -> "Chờ xác nhận"
    "tu_choi" -> "Đã từ chối"
    "da_uong" -> "Đã uống"
    "bo_qua" -> "Bỏ qua"
    "bo_lo" -> "Bỏ lỡ"
    else -> raw
}

@Composable
fun LanFamilyScreen(onBack: () -> Unit) {
    val app=LocalContext.current.applicationContext as MedMinderApp
    val scope=rememberCoroutineScope()
    var links by remember { mutableStateOf<List<JSONObject>>(emptyList()) }
    var self by remember { mutableStateOf(-1) }
    var email by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var connectionError by remember { mutableStateOf("") }
    var updated by remember { mutableStateOf<Long?>(null) }
    var selected by remember { mutableStateOf<Int?>(null) }
    var patient by remember { mutableStateOf<JSONObject?>(null) }
    var busy by remember { mutableStateOf(false) }
    var revoke by remember { mutableStateOf<Int?>(null) }
    val connection=LanApi.connection(app)

    suspend fun refresh() {
        val c=LanApi.connection(app) ?: throw Exception("Hãy đăng xuất rồi đăng nhập bằng tài khoản trên máy chủ Wi-Fi. Dùng thử không kết nối hai máy.")
        LanApi.sync(app)
        val data=LanApi.call(c,"/links")
        links=data.getJSONArray("items").objects()
        self=data.getInt("userId")
        val id=selected
        if (id != null) {
            try { patient=LanApi.call(c,"/patients/$id") }
            catch (error: Exception) { patient=null; throw error }
        }
        updated=System.currentTimeMillis()
        connectionError=""
    }
    fun action(path: String, method: String, body: JSONObject?=null) {
        if (busy) return
        scope.launch {
            busy=true
            try {
                val c=LanApi.connection(app) ?: throw Exception("Cần đăng nhập máy chủ Wi-Fi")
                LanApi.call(c,path,method,body)
                message="Đã cập nhật"
                refresh()
            } catch (cancel: CancellationException) { throw cancel
            } catch (error: Exception) { message=error.message ?: "Lỗi kết nối"
            } finally { busy=false }
        }
    }
    LaunchedEffect(selected,connection) {
        while (true) {
            try { refresh() }
            catch (cancel: CancellationException) { throw cancel
            } catch (error: Exception) {
                connectionError=error.message ?: "Mất kết nối; đang chờ thử lại"
                // Do not leave previously authorized health records visible after a failed permission check.
                patient=null
                links=emptyList()
            }
            delay(5000)
        }
    }
    Scaffold(topBar={ TopAppBar(title={ Text(if (selected==null) "Người thân qua Wi-Fi" else "Sức khỏe người thân") },
        navigationIcon={ TextButton(onClick={ if (selected!=null) { selected=null; patient=null } else onBack() }) { Text("Quay lại") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement=Arrangement.spacedBy(12.dp)) {
            Text("Máy chủ: ${LanApi.server(app)}",style=MaterialTheme.typography.bodySmall)
            Text("Tự cập nhật khoảng 5 giây khi mở ứng dụng. Đồng bộ nền có thể chậm hơn.",style=MaterialTheme.typography.bodySmall)
            updated?.let { Text("Lần tải thành công: ${date(it)}",style=MaterialTheme.typography.bodySmall) }
            if (connectionError.isNotBlank()) Text(connectionError,color=MaterialTheme.colorScheme.error)
            if (message.isNotBlank()) Text(message)
            if (selected == null) {
                OutlinedTextField(value=email,onValueChange={ email=it },label={ Text("Email người thân đã đăng ký") },
                    modifier=Modifier.fillMaxWidth(),singleLine=true)
                Button(enabled=!busy && connection!=null && email.isNotBlank(),onClick={ action("/links","POST",JSONObject().put("email",email)) }) { Text("Mời theo dõi sức khỏe của tôi") }
                Text("Lời mời nhận được",style=MaterialTheme.typography.titleMedium)
                val incoming=links.filter { it.getInt("relative")==self && it.getString("status")=="cho_xac_nhan" }
                if (incoming.isEmpty()) Text("Chưa có lời mời đang chờ")
                incoming.forEach { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${item.getString("patientName")} (${item.getString("patientEmail")})")
                            Row {
                                TextButton(enabled=!busy,onClick={ action("/links/${item.getInt("id")}","POST",JSONObject().put("accept",true)) }) { Text("Chấp nhận") }
                                TextButton(enabled=!busy,onClick={ action("/links/${item.getInt("id")}","POST",JSONObject().put("accept",false)) }) { Text("Từ chối") }
                            }
                        }
                    }
                }
                Text("Người tôi đang theo dõi",style=MaterialTheme.typography.titleMedium)
                val following=links.filter { it.getInt("relative")==self && it.getString("status")=="da_chap_nhan" }
                if (following.isEmpty()) Text("Chưa liên kết với người nào")
                following.forEach { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text(item.getString("patientName"))
                            Text(item.getString("patientEmail"))
                            TextButton(onClick={ patient=null; selected=item.getInt("patient") }) { Text("Xem lịch sử & chỉ số sức khỏe") }
                            TextButton(enabled=!busy,onClick={ revoke=item.getInt("id") }) { Text("Dừng theo dõi") }
                        }
                    }
                }
                Text("Người được tôi mời",style=MaterialTheme.typography.titleMedium)
                val outgoing=links.filter { it.getInt("patient")==self }
                if (outgoing.isEmpty()) Text("Chưa gửi lời mời")
                outgoing.forEach { item ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(12.dp)) {
                            Text("${item.getString("relativeName")} — ${status(item.getString("status"))}")
                            Text(item.getString("relativeEmail"))
                            TextButton(enabled=!busy,onClick={ revoke=item.getInt("id") }) { Text("Hủy lời mời / thu hồi quyền") }
                        }
                    }
                }
            } else {
                patient?.let { PatientDetails(it) }
                if (patient==null && connectionError.isBlank()) Text("Đang tải dữ liệu...")
            }
        }
    }
    if (revoke!=null) AlertDialog(onDismissRequest={ revoke=null },title={ Text("Hủy liên kết?") },
        text={ Text("Người thân sẽ không được tải thêm dữ liệu sau khi hủy liên kết.") },
        confirmButton={ TextButton(onClick={ val id=revoke; revoke=null; action("/links/$id","DELETE") }) { Text("Hủy liên kết") } },
        dismissButton={ TextButton(onClick={ revoke=null }) { Text("Giữ lại") } })
}

@Composable
private fun PatientDetails(data: JSONObject) {
    val devices=data.getJSONArray("devices").objects()
    Text(data.getJSONObject("user").getString("name"),style=MaterialTheme.typography.headlineSmall)
    if (devices.isEmpty()) Text("Người này chưa đồng bộ. Hãy mở ứng dụng trên điện thoại của họ.")
    devices.forEach { device ->
        Text("Thiết bị ${device.getString("device").take(8)} · đồng bộ ${date(device.getLong("updated"))}",style=MaterialTheme.typography.bodySmall)
        Text("Chỉ số sức khỏe gần đây",style=MaterialTheme.typography.titleMedium)
        val metrics=device.getJSONArray("metrics").objects()
        if (metrics.isEmpty()) Text("Chưa có chỉ số")
        metrics.take(100).forEach { row ->
            val type=row.getString("type")
            val label=when(type) { "huyet_ap" -> "Huyết áp"; "duong_huyet" -> "Đường huyết"; "nhip_tim" -> "Nhịp tim"; "can_nang" -> "Cân nặng"; else -> type }
            val extra=if (!row.isNull("value2")) "/${row.getDouble("value2")}" else ""
            val unit=when(type) { "huyet_ap" -> "mmHg"; "can_nang" -> "kg"; "nhip_tim" -> "lần/phút"; else -> "" }
            Text("$label: ${row.getDouble("value")}$extra $unit · ${date(row.getLong("measured"))}")
        }
        Text("Lịch sử uống thuốc",style=MaterialTheme.typography.titleMedium)
        val history=device.getJSONArray("history").objects()
        if (history.isEmpty()) Text("Chưa có lịch sử")
        history.take(100).forEach { row ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text("${row.getString("medicine")} · ${row.getString("dose")}")
                    Text("${date(row.getLong("scheduled"))} · ${status(row.getString("status"))}")
                    if (!row.isNull("confirmed")) Text("Xác nhận: ${date(row.getLong("confirmed"))}")
                }
            }
        }
    }
}

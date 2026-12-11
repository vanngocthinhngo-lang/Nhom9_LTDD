package com.nhom9.medminder.ui.screens.themthuoc

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.ai.GeminiClient
import com.nhom9.medminder.ai.GiongNoi
import com.nhom9.medminder.ai.LoiGemini
import com.nhom9.medminder.ai.ThuocTuAnh
import com.nhom9.medminder.ai.TroLyAi
import com.nhom9.medminder.ocr.nhanDangVanBanTuAnh
import com.nhom9.medminder.ui.theme.*
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/**
 * Màn hình Thêm thuốc mới / Sửa thuốc đã lưu.
 * Truyền [thuocId] khi vào từ "Thuốc đã lưu" > Sửa để tự nạp sẵn dữ liệu lên form.
 */
@Composable
fun ThemThuocScreen(
    onQuayLai: () -> Unit,
    thuocId: Int? = null,
    viewModel: ThemThuocViewModel = viewModel()
) {
    val dangSua = thuocId != null
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tenThuoc by remember { mutableStateOf("") }
    var lieuLuong by remember { mutableStateOf("") }
    var ghiChu by remember { mutableStateOf("") }
    var gioMoi by remember { mutableStateOf("") }
    val danhSachGio = remember { mutableStateListOf<String>() }

    // Các ngày trong tuần áp dụng (theo Calendar.DAY_OF_WEEK: 1 = Chủ nhật, 2 = Thứ hai ... 7 = Thứ bảy)
    // và ngày kết thúc (null = dùng liên tục).
    val ngayDuocChon = remember { mutableStateListOf(2, 3, 4, 5, 6, 7, 1) }
    var ngayKetThuc by remember { mutableStateOf<Long?>(null) }
    var hienChonNgayKetThuc by remember { mutableStateOf(false) }

    // --- Chụp ảnh đơn thuốc + đọc chữ (OCR) để gợi ý điền tên thuốc ---
    var anhUriTam by remember { mutableStateOf<Uri?>(null) }
    var dangDocAnh by remember { mutableStateOf(false) }
    var cacDongDocDuoc by remember { mutableStateOf<List<String>>(emptyList()) }
    var loiChupAnh by remember { mutableStateOf<String?>(null) }

    // --- Đọc đơn thuốc bằng AI (Gemini): gợi ý điền form, người dùng phải kiểm tra lại ---
    var cheDoAi by remember { mutableStateOf(false) }
    var dangDocAi by remember { mutableStateOf(false) }
    var cacThuocAi by remember { mutableStateOf<List<ThuocTuAnh>>(emptyList()) }

    fun docChuTrongAnh(uri: Uri) {
        dangDocAnh = true
        scope.launch {
            try {
                val ketQua = nhanDangVanBanTuAnh(context, uri)
                dangDocAnh = false
                if (ketQua.isEmpty()) {
                    loiChupAnh = "Không đọc được chữ nào rõ ràng trong ảnh, hãy thử chụp lại rõ hơn."
                } else {
                    cacDongDocDuoc = ketQua
                }
            } catch (e: Exception) {
                dangDocAnh = false
                loiChupAnh = "Có lỗi khi đọc ảnh, vui lòng thử lại."
            }
        }
    }

    fun docDonBangAi(uri: Uri) {
        dangDocAi = true
        scope.launch {
            try {
                val ketQua = TroLyAi.docDonThuoc(context, uri)
                if (ketQua.isEmpty()) {
                    loiChupAnh = "AI không tìm thấy thuốc nào trong ảnh. Hãy chụp lại rõ nét, đủ sáng và thấy trọn tờ đơn."
                } else {
                    cacThuocAi = ketQua
                }
            } catch (e: LoiGemini) {
                loiChupAnh = e.thongDiep
            } catch (e: Exception) {
                loiChupAnh = "Có lỗi khi đọc ảnh bằng AI, vui lòng thử lại."
            } finally {
                dangDocAi = false
            }
        }
    }

    /** Điền 1 thuốc AI đọc được vào form (chỉ ghi đè những trường AI có dữ liệu). */
    fun dienTuThuocAi(t: ThuocTuAnh) {
        tenThuoc = t.tenThuoc
        if (t.lieuLuong.isNotBlank()) lieuLuong = t.lieuLuong
        if (!t.ghiChu.isNullOrBlank()) ghiChu = t.ghiChu
        if (t.gioGoiY.isNotEmpty()) {
            danhSachGio.clear()
            danhSachGio.addAll(t.gioGoiY)
        }
        if (t.soNgay != null) {
            ngayKetThuc = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, t.soNgay - 1)
                set(Calendar.HOUR_OF_DAY, 23); set(Calendar.MINUTE, 59); set(Calendar.SECOND, 59)
                set(Calendar.MILLISECOND, 999)
            }.timeInMillis
        }
        cacThuocAi = emptyList()
    }

    // --- Thêm thuốc bằng giọng nói ---
    var dangPhanTichGiong by remember { mutableStateOf(false) }
    var cauDaNoi by remember { mutableStateOf<String?>(null) }

    fun xuLyCauNoi(cau: String) {
        cauDaNoi = cau
        dangPhanTichGiong = true
        scope.launch {
            try {
                val ketQua = GiongNoi.phanTich(cau)
                when {
                    ketQua.isEmpty() ->
                        loiChupAnh = "Chưa nghe ra tên thuốc nào. Hãy nói rõ, ví dụ: \"Thêm thuốc Paracetamol 500mg, 1 viên, uống lúc 8 giờ sáng và 8 giờ tối, sau ăn\"."
                    ketQua.size == 1 -> dienTuThuocAi(ketQua.first())
                    else -> cacThuocAi = ketQua
                }
            } catch (e: Exception) {
                loiChupAnh = "Có lỗi khi xử lý giọng nói, vui lòng thử lại."
            } finally {
                dangPhanTichGiong = false
            }
        }
    }

    val giongNoiLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { ketQua ->
        if (ketQua.resultCode == android.app.Activity.RESULT_OK) {
            val cau = ketQua.data
                ?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!cau.isNullOrBlank()) xuLyCauNoi(cau)
        }
    }

    fun batDauNoi() {
        val intent = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, "vi-VN")
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "vi-VN")
            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Nói tên thuốc, liều và giờ uống")
            putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        // Máy / emulator không có dịch vụ nhận dạng giọng nói (thiếu app Google) -> báo thay vì crash.
        if (intent.resolveActivity(context.packageManager) == null) {
            loiChupAnh = "Máy không có dịch vụ nhận dạng giọng nói. Hãy cài / bật ứng dụng Google và thử lại."
            return
        }
        try {
            giongNoiLauncher.launch(intent)
        } catch (e: Exception) {
            loiChupAnh = "Không mở được chức năng nhận dạng giọng nói."
        }
    }

    val chupAnhLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { thanhCong ->
        val uri = anhUriTam
        if (thanhCong && uri != null) {
            if (cheDoAi) docDonBangAi(uri) else docChuTrongAnh(uri)
        }
    }

    /**
     * Mở camera hệ thống, có kiểm tra trước và bắt lỗi để không bao giờ làm crash app
     * (ví dụ: máy/emulator không cài app Camera nào, hoặc thiếu khai báo <queries>).
     */
    fun moCameraAnToan() {
        val intentChupAnh = android.content.Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE)
        val coAppXuLy = intentChupAnh.resolveActivity(context.packageManager) != null
        if (!coAppXuLy) {
            loiChupAnh = "Không tìm thấy ứng dụng Camera nào trên máy để chụp ảnh."
            return
        }
        try {
            val uriMoi = taoUriAnhDonThuocTam(context)
            anhUriTam = uriMoi
            chupAnhLauncher.launch(uriMoi)
        } catch (e: Exception) {
            loiChupAnh = "Không mở được Camera, vui lòng thử lại."
        }
    }

    val xinQuyenCameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { duocCap ->
        if (duocCap) {
            moCameraAnToan()
        } else {
            loiChupAnh = "Cần cấp quyền Camera để chụp ảnh đơn thuốc."
        }
    }

    fun batDauChupAnh() {
        val daCoQuyen = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (daCoQuyen) {
            moCameraAnToan()
        } else {
            xinQuyenCameraLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(thuocId) {
        if (thuocId != null) {
            viewModel.taiThuocDeSua(thuocId) { duLieu ->
                if (duLieu != null) {
                    tenThuoc = duLieu.thuoc.tenThuoc
                    lieuLuong = duLieu.thuoc.lieuLuong
                    ghiChu = duLieu.thuoc.ghiChu ?: ""
                    danhSachGio.clear()
                    danhSachGio.addAll(duLieu.gioList)
                    ngayDuocChon.clear()
                    ngayDuocChon.addAll(chuoiThanhCacNgay(duLieu.cacNgayTrongTuan))
                    ngayKetThuc = duLieu.ngayKetThuc
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (dangSua) "Sửa thuốc" else "Thêm thuốc mới", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onQuayLai) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgApp)
            )
        },
        containerColor = BgApp
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = tenThuoc,
                onValueChange = { tenThuoc = it },
                label = { Text("Tên thuốc") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = lieuLuong,
                onValueChange = { lieuLuong = it },
                label = { Text("Liều lượng (VD: 1 viên, 10ml)") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = ghiChu,
                onValueChange = { ghiChu = it },
                label = { Text("Ghi chú (VD: uống sau ăn)") },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedButton(
                onClick = {
                    cheDoAi = false
                    batDauChupAnh()
                },
                enabled = !dangDocAnh && !dangDocAi,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (dangDocAnh) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Đang đọc chữ trong ảnh…")
                } else {
                    Icon(Icons.Default.CameraAlt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Chụp ảnh đơn thuốc để đọc tên thuốc")
                }
            }

            OutlinedButton(
                onClick = {
                    if (!GeminiClient.daCauHinhKhoa()) {
                        loiChupAnh = GeminiClient.THONG_BAO_CHUA_CO_KHOA
                    } else {
                        cheDoAi = true
                        batDauChupAnh()
                    }
                },
                enabled = !dangDocAnh && !dangDocAi,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (dangDocAi) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("AI đang đọc đơn thuốc…")
                } else {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Đọc đơn thuốc bằng AI và tự điền form")
                }
            }

            OutlinedButton(
                onClick = { batDauNoi() },
                enabled = !dangDocAnh && !dangDocAi && !dangPhanTichGiong,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (dangPhanTichGiong) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Đang xử lý giọng nói…")
                } else {
                    Icon(Icons.Default.Mic, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Nói để thêm thuốc")
                }
            }
            cauDaNoi?.let {
                Text("Bạn đã nói: \"$it\"", color = Muted, style = MaterialTheme.typography.bodySmall)
            }

            Text("Giờ nhắc uống", fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = gioMoi,
                    onValueChange = { gioMoi = it },
                    label = { Text("HH:mm, VD 08:00") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(
                    onClick = {
                        if (gioMoi.matches(Regex("""^([01]\d|2[0-3]):[0-5]\d$""")) && gioMoi !in danhSachGio) {
                            danhSachGio.add(gioMoi)
                            gioMoi = ""
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = Teal)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Thêm giờ", tint = SurfaceWhite)
                }
            }

            if (danhSachGio.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(danhSachGio) { gio ->
                        AssistChip(
                            onClick = { danhSachGio.remove(gio) },
                            label = { Text(gio) }
                        )
                    }
                }
            }

            // --- Các ngày trong tuần ---
            Text("Uống vào những ngày", fontWeight = FontWeight.Bold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                THU_TRONG_TUAN.forEach { (ngay, nhan) ->
                    val dangChon = ngay in ngayDuocChon
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(if (dangChon) Teal else TealSoft)
                            .clickable {
                                if (dangChon) {
                                    // Luôn giữ lại ít nhất 1 ngày được chọn.
                                    if (ngayDuocChon.size > 1) ngayDuocChon.remove(ngay)
                                } else {
                                    ngayDuocChon.add(ngay)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            nhan,
                            color = if (dangChon) SurfaceWhite else TealDark,
                            fontWeight = FontWeight.Medium,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // --- Ngày kết thúc ---
            Text("Thời gian dùng thuốc", fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = ngayKetThuc?.let { "Đến hết ngày ${dinhDangNgayNgan(it)}" }
                        ?: "Dùng liên tục (không có ngày kết thúc)",
                    modifier = Modifier.weight(1f),
                    color = Muted
                )
                TextButton(onClick = { hienChonNgayKetThuc = true }) {
                    Text(if (ngayKetThuc == null) "Chọn ngày kết thúc" else "Đổi")
                }
                if (ngayKetThuc != null) {
                    TextButton(onClick = { ngayKetThuc = null }) { Text("Bỏ") }
                }
            }

            Spacer(Modifier.height(8.dp))

            Button(
                onClick = {
                    val cacNgayChuoi = cacNgayThanhChuoi(ngayDuocChon.toList())
                    if (dangSua) {
                        viewModel.capNhatThuoc(
                            thuocId = thuocId!!,
                            tenThuoc = tenThuoc,
                            lieuLuong = lieuLuong,
                            ghiChu = ghiChu,
                            gioListMoi = danhSachGio.toList(),
                            cacNgayTrongTuan = cacNgayChuoi,
                            ngayKetThuc = ngayKetThuc
                        ) { onQuayLai() }
                    } else {
                        viewModel.luuThuoc(
                            tenThuoc = tenThuoc,
                            lieuLuong = lieuLuong,
                            ghiChu = ghiChu,
                            gioList = danhSachGio.toList(),
                            cacNgayTrongTuan = cacNgayChuoi,
                            ngayKetThuc = ngayKetThuc
                        ) { onQuayLai() }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Teal)
            ) {
                Text(if (dangSua) "Lưu thay đổi" else "Lưu thuốc và đặt lịch nhắc")
            }
        }
    }

    // --- Hộp chọn ngày kết thúc ---
    if (hienChonNgayKetThuc) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { hienChonNgayKetThuc = false },
            confirmButton = {
                TextButton(onClick = {
                    val chon = datePickerState.selectedDateMillis
                    if (chon != null) {
                        val cuoiNgay = cuoiNgayTuUtcMillis(chon)
                        if (cuoiNgay < System.currentTimeMillis()) {
                            loiChupAnh = "Ngày kết thúc phải từ hôm nay trở đi."
                        } else {
                            ngayKetThuc = cuoiNgay
                        }
                    }
                    hienChonNgayKetThuc = false
                }) { Text("Chọn") }
            },
            dismissButton = {
                TextButton(onClick = { hienChonNgayKetThuc = false }) { Text("Hủy") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // --- Dialog kết quả đọc đơn thuốc bằng AI ---
    if (cacThuocAi.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { cacThuocAi = emptyList() },
            title = { Text("AI đọc được ${cacThuocAi.size} thuốc") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Đây chỉ là GỢI Ý từ AI, có thể sai. Hãy đối chiếu với đơn thuốc thật " +
                            "(hoặc hỏi dược sĩ) trước khi lưu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                    cacThuocAi.forEach { t ->
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = TealSoft)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(t.tenThuoc, fontWeight = FontWeight.Bold)
                                if (t.lieuLuong.isNotBlank()) Text("Liều: ${t.lieuLuong}")
                                if (!t.ghiChu.isNullOrBlank()) Text("Cách dùng: ${t.ghiChu}")
                                if (t.gioGoiY.isNotEmpty()) Text("Giờ gợi ý: ${t.gioGoiY.joinToString(", ")}")
                                if (t.soNgay != null) Text("Số ngày dùng: ${t.soNgay}")
                                TextButton(onClick = { dienTuThuocAi(t) }) { Text("Điền vào form") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { cacThuocAi = emptyList() }) { Text("Đóng") }
            }
        )
    }

    // --- Dialog chọn dòng chữ đúng là tên thuốc, từ kết quả OCR ---
    if (cacDongDocDuoc.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { cacDongDocDuoc = emptyList() },
            title = { Text("Chọn dòng đúng tên thuốc") },
            text = {
                Column {
                    Text(
                        "Đây là chữ đọc được từ ảnh (OCR). Ứng dụng KHÔNG tự xác định " +
                            "chính xác đó là thuốc gì — hãy chọn đúng dòng ghi tên thuốc và " +
                            "kiểm tra lại với đơn thuốc/dược sĩ trước khi lưu.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Muted
                    )
                    Spacer(Modifier.height(12.dp))
                    cacDongDocDuoc.forEach { dong ->
                        Text(
                            dong,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    tenThuoc = dong
                                    cacDongDocDuoc = emptyList()
                                }
                                .padding(vertical = 10.dp)
                        )
                        HorizontalDivider()
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { cacDongDocDuoc = emptyList() }) { Text("Đóng") }
            }
        )
    }

    // --- Thông báo lỗi chụp ảnh / OCR (quyền bị từ chối, ảnh mờ...) ---
    loiChupAnh?.let { thongDiep ->
        AlertDialog(
            onDismissRequest = { loiChupAnh = null },
            title = { Text("Thông báo") },
            text = { Text(thongDiep) },
            confirmButton = {
                TextButton(onClick = { loiChupAnh = null }) { Text("Đã hiểu") }
            }
        )
    }
}

/** Tạo 1 file ảnh tạm trong cacheDir + trả về Uri qua FileProvider để giao cho ứng dụng Camera hệ thống ghi ảnh vào. */
private fun taoUriAnhDonThuocTam(context: android.content.Context): Uri {
    val thuMuc = File(context.cacheDir, "anh_don_thuoc").apply { mkdirs() }
    val file = File(thuMuc, "don_thuoc_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

/** Thứ tự hiển thị T2 → CN, kèm mã Calendar.DAY_OF_WEEK tương ứng (CN = 1). */
private val THU_TRONG_TUAN = listOf(
    2 to "T2", 3 to "T3", 4 to "T4", 5 to "T5", 6 to "T6", 7 to "T7", 1 to "CN"
)

/** Danh sách ngày đã chọn -> chuỗi lưu DB: "ALL" nếu đủ 7 ngày, ngược lại dạng "2,4,6,CN". */
private fun cacNgayThanhChuoi(ngayDuocChon: List<Int>): String {
    if (ngayDuocChon.toSet().size == 7) return "ALL"
    return THU_TRONG_TUAN
        .filter { (ngay, _) -> ngay in ngayDuocChon }
        .joinToString(",") { (ngay, _) -> if (ngay == 1) "CN" else ngay.toString() }
}

/** Chuỗi lưu DB ("ALL" hoặc "2,4,6,CN") -> danh sách mã Calendar.DAY_OF_WEEK. */
private fun chuoiThanhCacNgay(chuoi: String): List<Int> {
    if (chuoi.isBlank() || chuoi.equals("ALL", ignoreCase = true)) return THU_TRONG_TUAN.map { it.first }
    val ketQua = chuoi.split(",").mapNotNull { phan ->
        val p = phan.trim().uppercase()
        if (p == "CN") 1 else p.toIntOrNull()?.takeIf { it in 2..7 }
    }
    return ketQua.ifEmpty { THU_TRONG_TUAN.map { it.first } }
}

private fun dinhDangNgayNgan(ms: Long): String =
    SimpleDateFormat("dd/MM/yyyy", Locale("vi", "VN")).format(java.util.Date(ms))

/**
 * DatePicker của Material3 trả về mốc 00:00 UTC của ngày được chọn. Đổi thành 23:59:59.999 của
 * CÙNG ngày lịch đó theo múi giờ máy, để lịch còn hiệu lực đến hết ngày kết thúc.
 */
private fun cuoiNgayTuUtcMillis(utcMillis: Long): Long {
    val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = utcMillis }
    return Calendar.getInstance().apply {
        set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH), 23, 59, 59)
        set(Calendar.MILLISECOND, 999)
    }.timeInMillis
}

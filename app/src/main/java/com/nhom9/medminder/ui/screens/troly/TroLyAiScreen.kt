package com.nhom9.medminder.ui.screens.troly

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nhom9.medminder.ai.GeminiClient
import com.nhom9.medminder.ai.TroLyAi
import com.nhom9.medminder.ui.theme.*

/** Màn hình Trợ lý AI: tab "Trò chuyện" (chatbot) và tab "Phân tích" (đánh giá chỉ số + tuân thủ). */
@Composable
fun TroLyAiScreen(
    onQuayLai: () -> Unit,
    viewModel: TroLyAiViewModel = viewModel()
) {
    var tab by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Trợ lý AI", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onQuayLai) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Quay lại")
                    }
                },
                actions = {
                    if (tab == 0 && viewModel.tinNhan.isNotEmpty()) {
                        IconButton(onClick = { viewModel.xoaCuocTroChuyen() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = "Xóa cuộc trò chuyện")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = BgApp)
            )
        },
        containerColor = BgApp
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = tab, containerColor = BgApp) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Trò chuyện") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Phân tích") })
            }

            if (!GeminiClient.daCauHinhKhoa()) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = AmberSoft)
                ) {
                    Text(
                        "Chưa có khóa Gemini API. Thêm GEMINI_API_KEY vào local.properties rồi build lại " +
                            "(xem HUONG_DAN_AI.md).",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (tab == 0) TabTroChuyen(viewModel) else TabPhanTich(viewModel)
        }
    }
}

private val CAU_HOI_GOI_Y = listOf(
    "Uống thuốc sau ăn nghĩa là uống lúc nào?",
    "Quên một liều thuốc thì nên làm gì?",
    "Làm sao để nhớ uống thuốc đều đặn?"
)

@Composable
private fun TabTroChuyen(viewModel: TroLyAiViewModel) {
    var oNhap by remember { mutableStateOf("") }
    val danhSach = viewModel.tinNhan
    val trangThaiCuon = rememberLazyListState()
    val soMuc = danhSach.size + if (viewModel.dangTraLoi) 1 else 0

    LaunchedEffect(soMuc) {
        if (soMuc > 0) trangThaiCuon.animateScrollToItem(soMuc - 1)
    }

    Column(Modifier.fillMaxSize()) {
        Text(
            TroLyAi.CANH_BAO_Y_TE,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            style = MaterialTheme.typography.bodySmall,
            color = Muted
        )

        if (danhSach.isEmpty()) {
            Column(
                Modifier.weight(1f).fillMaxWidth().padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Bạn có thể hỏi về thuốc, thói quen uống thuốc hoặc theo dõi sức khỏe. Thử một câu:", color = Muted)
                CAU_HOI_GOI_Y.forEach { cau ->
                    SuggestionChip(onClick = { viewModel.gui(cau) }, label = { Text(cau) })
                }
            }
        } else {
            LazyColumn(
                state = trangThaiCuon,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(danhSach) { tin -> BongBong(tin) }
                if (viewModel.dangTraLoi) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            Spacer(Modifier.width(8.dp))
                            Text("AI đang trả lời…", color = Muted)
                        }
                    }
                }
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(checked = viewModel.kemDuLieu, onCheckedChange = { viewModel.kemDuLieu = it })
            Spacer(Modifier.width(8.dp))
            Column {
                Text("Kèm dữ liệu thuốc & sức khỏe của tôi", style = MaterialTheme.typography.bodyMedium)
                Text(
                    "Gửi ẩn danh (không tên, không email) tới Gemini",
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted
                )
            }
        }

        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = oNhap,
                onValueChange = { oNhap = it },
                placeholder = { Text("Nhập câu hỏi…") },
                modifier = Modifier.weight(1f),
                maxLines = 4,
                shape = RoundedCornerShape(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            FilledIconButton(
                onClick = {
                    viewModel.gui(oNhap)
                    oNhap = ""
                },
                enabled = oNhap.isNotBlank() && !viewModel.dangTraLoi,
                colors = IconButtonDefaults.filledIconButtonColors(containerColor = Teal)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Gửi", tint = SurfaceWhite)
            }
        }
    }
}

@Composable
private fun BongBong(tin: TinNhan) {
    val mauNen = when {
        tin.laLoi -> RoseSoft
        tin.laNguoiDung -> Teal
        else -> SurfaceWhite
    }
    val mauChu = when {
        tin.laLoi -> MaterialTheme.colorScheme.onErrorContainer
        tin.laNguoiDung -> MaterialTheme.colorScheme.onPrimary
        else -> Ink
    }
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = if (tin.laNguoiDung) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = mauNen,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = if (tin.laNguoiDung) AnnotatedString(tin.noiDung) else dinhDangVanBan(tin.noiDung),
                color = mauChu,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
            )
        }
    }
}

@Composable
private fun TabPhanTich(viewModel: TroLyAiViewModel) {
    Column(
        Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "AI sẽ đọc lịch sử uống thuốc và các chỉ số sức khỏe trong 30 ngày gần nhất của bạn " +
                "rồi tóm tắt xu hướng và đưa ra gợi ý. Dữ liệu được gửi ẩn danh tới Gemini.",
            color = Muted
        )
        Button(
            onClick = { viewModel.phanTichSucKhoe() },
            enabled = !viewModel.dangPhanTich,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Teal)
        ) {
            if (viewModel.dangPhanTich) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = SurfaceWhite)
                Spacer(Modifier.width(8.dp))
                Text("AI đang phân tích…")
            } else {
                Text("Phân tích 30 ngày gần nhất")
            }
        }

        viewModel.loiPhanTich?.let { loi ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = RoseSoft)
            ) {
                Text(
                    loi,
                    modifier = Modifier.padding(12.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }

        viewModel.ketQuaPhanTich?.let { ketQua ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite)
            ) {
                Text(dinhDangVanBan(ketQua), modifier = Modifier.padding(16.dp), color = Ink)
            }
            Text(TroLyAi.CANH_BAO_Y_TE, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
    }
}

/**
 * Gemini thường trả về Markdown đơn giản. Hàm này chuyển **chữ đậm**, gạch đầu dòng (* / -)
 * và tiêu đề (#) thành văn bản Compose để hiển thị đẹp mà không cần thư viện Markdown.
 */
private fun dinhDangVanBan(tho: String): AnnotatedString = buildAnnotatedString {
    tho.lines().forEachIndexed { i, dong ->
        if (i > 0) append("\n")
        val goc = dong.trim()
        val laTieuDe = goc.startsWith("#")
        val noiDung = when {
            goc.startsWith("* ") || goc.startsWith("- ") -> "• " + goc.drop(2)
            laTieuDe -> goc.trimStart('#').trim()
            else -> dong.trimEnd()
        }
        noiDung.split("**").forEachIndexed { k, phan ->
            if (laTieuDe || k % 2 == 1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(phan) }
            } else {
                append(phan)
            }
        }
    }
}

// Giao dien tro ly AI - Do Thi Thuy Trang

package com.nhom9.medminder

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.nhom9.medminder.data.session.CaiDatPrefs
import com.nhom9.medminder.data.session.CheDoGiaoDien
import com.nhom9.medminder.ui.navigation.MedMinderNavGraph
import com.nhom9.medminder.ui.theme.BgApp
import com.nhom9.medminder.ui.theme.MedMinderTheme

class MainActivity : FragmentActivity() {

    private val xinQuyenThongBao = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {

    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            xinQuyenThongBao.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        // Nạp cài đặt "Chế độ chữ lớn" + "Chế độ giao diện" đã lưu từ lần trước (nếu có).
        CaiDatPrefs.khoiTao(this)

        setContent {
            val chuDoChuLon by CaiDatPrefs.chuDoChuLon.collectAsState()
            val cheDoGiaoDien by CaiDatPrefs.cheDoGiaoDien.collectAsState()
            val toiTheoHeThong = isSystemInDarkTheme()
            val dungGiaoDienToi = when (cheDoGiaoDien) {
                CheDoGiaoDien.HE_THONG -> toiTheoHeThong
                CheDoGiaoDien.SANG -> false
                CheDoGiaoDien.TOI -> true
            }
            MedMinderTheme(darkTheme = dungGiaoDienToi, chuDoChuLon = chuDoChuLon) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgApp) {
                    MedMinderNavGraph()
                }
            }
        }
    }
}

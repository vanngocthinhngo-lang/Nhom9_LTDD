package com.nhom9.medminder.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nhom9.medminder.MedMinderApp
import com.nhom9.medminder.data.entity.VaiTroConst
import com.nhom9.medminder.data.session.SessionManager
import com.nhom9.medminder.ui.screens.admin.AdminChiTietNguoiDungScreen
import com.nhom9.medminder.ui.screens.admin.AdminNguoiDungScreen
import com.nhom9.medminder.ui.screens.admin.AdminNhatKyScreen
import com.nhom9.medminder.ui.screens.admin.AdminTrangChuScreen
import com.nhom9.medminder.ui.screens.bieudo.BieuDoScreen
import com.nhom9.medminder.ui.screens.caidat.CaiDatScreen
import com.nhom9.medminder.ui.screens.cauhinhnhac.CauHinhNhacScreen
import com.nhom9.medminder.ui.screens.chisosuckhoe.ChiSoSucKhoeScreen
import com.nhom9.medminder.ui.screens.chitietthuoc.ChiTietThuocScreen
import com.nhom9.medminder.ui.screens.dangky.DangKyScreen
import com.nhom9.medminder.ui.screens.dangnhap.DangNhapScreen
import com.nhom9.medminder.ui.screens.danhsachthuoc.DanhSachThuocScreen
import com.nhom9.medminder.ui.screens.lichsu.LichSuScreen
import com.nhom9.medminder.ui.screens.nguoithan.NguoiThanScreen
import com.nhom9.medminder.ui.screens.thongbao.ThongBaoScreen
import com.nhom9.medminder.ui.screens.troly.TroLyAiScreen
import com.nhom9.medminder.ui.screens.themthuoc.ThemThuocScreen
import com.nhom9.medminder.ui.screens.trangchu.TrangChuScreen
import com.nhom9.medminder.ui.theme.SurfaceWhite
import com.nhom9.medminder.ui.theme.Teal

/** Toàn bộ tên route trong app - khớp với "Danh sách màn hình dự kiến" trong báo cáo. */
object Man {
    const val DANG_NHAP = "dang_nhap"
    const val DANG_KY = "dang_ky"
    const val TRANG_CHU = "trang_chu"
    const val THEM_THUOC = "them_thuoc"
    const val DANH_SACH_THUOC = "danh_sach_thuoc"
    const val LICH_SU = "lich_su"
    const val CHI_SO_SUC_KHOE = "chi_so_suc_khoe"
    const val BIEU_DO = "bieu_do"
    const val NGUOI_THAN = "nguoi_than"
    const val LICH_SU_BENH_NHAN = "lich_su_benh_nhan"
    const val CA_NHAN = "ca_nhan"
    const val CAU_HINH_NHAC = "cau_hinh_nhac"
    const val THONG_BAO = "thong_bao"
    const val CHI_TIET_THUOC = "chi_tiet_thuoc"
    const val ADMIN_TRANG_CHU = "admin_trang_chu"
    const val ADMIN_NGUOI_DUNG = "admin_nguoi_dung"
    const val ADMIN_CHI_TIET_NGUOI_DUNG = "admin_chi_tiet_nguoi_dung"
    const val ADMIN_NHAT_KY = "admin_nhat_ky"
    const val TRO_LY_AI = "tro_ly_ai"
}

/** Vào thẳng đúng màn hình chính theo vai trò sau khi đăng nhập/đăng ký. */
private fun manChinhTheoVaiTro(vaiTro: String): String =
    if (vaiTro == VaiTroConst.ADMIN) Man.ADMIN_TRANG_CHU else Man.TRANG_CHU

private data class TabDuoi(val route: String, val nhan: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

private val cacTab = listOf(
    TabDuoi(Man.TRANG_CHU, "Trang chủ", Icons.Default.Home),
    TabDuoi(Man.LICH_SU, "Lịch sử", Icons.Default.List),
    TabDuoi(Man.CHI_SO_SUC_KHOE, "Sức khỏe", Icons.Default.Favorite),
    TabDuoi(Man.CA_NHAN, "Cá nhân", Icons.Default.Person),
)

@Composable
fun MedMinderNavGraph() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val context = LocalContext.current
    // Nếu đã có phiên đăng nhập từ trước (chưa đăng xuất), vào thẳng Trang chủ (hoặc
    // Trang quản trị nếu tài khoản đó là Admin).
    val manBatDau = remember {
        if (SessionManager.daDangNhap(context)) {
            manChinhTheoVaiTro(SessionManager.layVaiTroHienTai(context) ?: VaiTroConst.BENH_NHAN)
        } else Man.DANG_NHAP
    }

    val hienThanhDuoi = currentRoute in cacTab.map { it.route }

    // Theo dõi tài khoản đang đăng nhập: nếu Admin vừa khóa hoặc xóa tài khoản này thì tự
    // đăng xuất ngay (trước đây chỉ kiểm tra lúc đăng nhập nên người đang mở sẵn app vẫn dùng tiếp).
    LaunchedEffect(currentRoute) {
        if (currentRoute == null || currentRoute == Man.DANG_NHAP || currentRoute == Man.DANG_KY) {
            return@LaunchedEffect
        }
        val id = SessionManager.layNguoiDungIdHienTai(context) ?: return@LaunchedEffect
        val db = (context.applicationContext as MedMinderApp).database
        db.nguoiDungDao().quanSatNguoiDung(id).collect { nguoiDung ->
            if (nguoiDung == null || nguoiDung.biKhoa) {
                SessionManager.xoaPhien(context)
                android.widget.Toast.makeText(
                    context,
                    "Tài khoản của bạn đã bị khóa hoặc không còn tồn tại.",
                    android.widget.Toast.LENGTH_LONG
                ).show()
                navController.navigate(Man.DANG_NHAP) {
                    popUpTo(0) { inclusive = true }
                }
            }
        }
    }

    Scaffold(
        bottomBar = {
            if (hienThanhDuoi) {
                NavigationBar(containerColor = SurfaceWhite) {
                    cacTab.forEach { tab ->
                        NavigationBarItem(
                            selected = currentRoute == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.nhan) },
                            label = { Text(tab.nhan) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Teal, indicatorColor = SurfaceWhite)
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = manBatDau,
            modifier = androidx.compose.ui.Modifier.padding(if (hienThanhDuoi) padding else androidx.compose.foundation.layout.PaddingValues(0.dp))
        ) {
            composable(Man.DANG_NHAP) {
                DangNhapScreen(
                    onDangNhapThanhCong = { vaiTro ->
                        navController.navigate(manChinhTheoVaiTro(vaiTro)) {
                            popUpTo(Man.DANG_NHAP) { inclusive = true }
                        }
                    },
                    onDangKy = { navController.navigate(Man.DANG_KY) }
                )
            }
            composable(Man.DANG_KY) {
                DangKyScreen(
                    onDangKyThanhCong = { vaiTro ->
                        navController.navigate(manChinhTheoVaiTro(vaiTro)) {
                            popUpTo(Man.DANG_NHAP) { inclusive = true }
                        }
                    },
                    onQuayLaiDangNhap = { navController.popBackStack() }
                )
            }
            composable(Man.TRANG_CHU) {
                TrangChuScreen(
                    onThemThuoc = { navController.navigate(Man.THEM_THUOC) },
                    onThongBao = { navController.navigate(Man.THONG_BAO) },
                    onXemChiTiet = { thuocId -> navController.navigate("${Man.CHI_TIET_THUOC}/$thuocId") },
                    onTroLyAi = { navController.navigate(Man.TRO_LY_AI) }
                )
            }
            composable(Man.TRO_LY_AI) {
                TroLyAiScreen(onQuayLai = { navController.popBackStack() })
            }
            composable(
                route = "${Man.CHI_TIET_THUOC}/{thuocId}",
                arguments = listOf(navArgument("thuocId") { type = NavType.IntType })
            ) { backStackEntry ->
                val thuocId = backStackEntry.arguments?.getInt("thuocId") ?: -1
                ChiTietThuocScreen(
                    thuocId = thuocId,
                    onQuayLai = { navController.popBackStack() },
                    onSua = { navController.navigate("${Man.THEM_THUOC}?thuocId=$thuocId") }
                )
            }
            composable(Man.ADMIN_TRANG_CHU) {
                AdminTrangChuScreen(
                    onQuanLyNguoiDung = { navController.navigate(Man.ADMIN_NGUOI_DUNG) },
                    onXemNhatKy = { trangThai -> navController.navigate("${Man.ADMIN_NHAT_KY}?trangThai=$trangThai") },
                    onXemNguoiDung = { id -> navController.navigate("${Man.ADMIN_CHI_TIET_NGUOI_DUNG}/$id") },
                    onDangXuat = {
                        navController.navigate(Man.DANG_NHAP) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable(
                route = "${Man.ADMIN_NHAT_KY}?trangThai={trangThai}",
                arguments = listOf(navArgument("trangThai") {
                    type = NavType.StringType
                    defaultValue = "all"
                })
            ) {
                AdminNhatKyScreen(
                    onQuayLai = { navController.popBackStack() },
                    onXemNguoiDung = { id -> navController.navigate("${Man.ADMIN_CHI_TIET_NGUOI_DUNG}/$id") }
                )
            }
            composable(Man.ADMIN_NGUOI_DUNG) {
                AdminNguoiDungScreen(
                    onQuayLai = { navController.popBackStack() },
                    onXemChiTiet = { id -> navController.navigate("${Man.ADMIN_CHI_TIET_NGUOI_DUNG}/$id") }
                )
            }
            composable(
                route = "${Man.ADMIN_CHI_TIET_NGUOI_DUNG}/{nguoiDungId}",
                arguments = listOf(navArgument("nguoiDungId") { type = NavType.IntType })
            ) {
                AdminChiTietNguoiDungScreen(onQuayLai = { navController.popBackStack() })
            }
            composable(
                route = "${Man.THEM_THUOC}?thuocId={thuocId}",
                arguments = listOf(navArgument("thuocId") {
                    type = NavType.IntType
                    defaultValue = -1
                })
            ) { backStackEntry ->
                val thuocId = backStackEntry.arguments?.getInt("thuocId")?.takeIf { it != -1 }
                ThemThuocScreen(
                    onQuayLai = { navController.popBackStack() },
                    thuocId = thuocId
                )
            }
            composable(Man.DANH_SACH_THUOC) {
                DanhSachThuocScreen(
                    onQuayLai = { navController.popBackStack() },
                    onSuaThuoc = { thuocId -> navController.navigate("${Man.THEM_THUOC}?thuocId=$thuocId") },
                    onXemChiTiet = { thuocId -> navController.navigate("${Man.CHI_TIET_THUOC}/$thuocId") }
                )
            }
            composable(Man.LICH_SU) {
                LichSuScreen(onQuayLai = { navController.popBackStack() })
            }
            composable(Man.CHI_SO_SUC_KHOE) {
                ChiSoSucKhoeScreen(
                    onQuayLai = { navController.popBackStack() },
                    onXemBieuDo = { navController.navigate(Man.BIEU_DO) }
                )
            }
            composable(Man.BIEU_DO) {
                BieuDoScreen(onQuayLai = { navController.popBackStack() })
            }
            composable(Man.NGUOI_THAN) {
                NguoiThanScreen(
                    onQuayLai = { navController.popBackStack() },
                    onXemLichSuBenhNhan = { benhNhanId ->
                        navController.navigate("${Man.LICH_SU_BENH_NHAN}/$benhNhanId")
                    }
                )
            }
            composable(
                route = "${Man.LICH_SU_BENH_NHAN}/{benhNhanId}",
                arguments = listOf(navArgument("benhNhanId") { type = NavType.IntType })
            ) { backStackEntry ->
                val benhNhanId = backStackEntry.arguments?.getInt("benhNhanId")
                LichSuScreen(onQuayLai = { navController.popBackStack() }, benhNhanId = benhNhanId)
            }
            composable(Man.CA_NHAN) {
                CaiDatScreen(
                    onNguoiThan = { navController.navigate(Man.NGUOI_THAN) },
                    onDanhSachThuoc = { navController.navigate(Man.DANH_SACH_THUOC) },
                    onCauHinhNhac = { navController.navigate(Man.CAU_HINH_NHAC) },
                    onThongBao = { navController.navigate(Man.THONG_BAO) },
                    onTroLyAi = { navController.navigate(Man.TRO_LY_AI) },
                    onDangXuat = {
                        navController.navigate(Man.DANG_NHAP) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable(Man.CAU_HINH_NHAC) {
                CauHinhNhacScreen(onQuayLai = { navController.popBackStack() })
            }
            composable(Man.THONG_BAO) {
                ThongBaoScreen(onQuayLai = { navController.popBackStack() })
            }
        }
    }
}

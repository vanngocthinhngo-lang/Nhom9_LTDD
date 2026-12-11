package com.nhom9.medminder.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

private val AppTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 34.sp, letterSpacing = (-0.5).sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, letterSpacing = (-0.3).sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 26.sp, letterSpacing = (-0.2).sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 0.1.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 22.sp),
    bodyMedium = TextStyle(fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp, letterSpacing = 0.2.sp),
    labelSmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.2.sp)
)

/** Hệ số phóng to chữ khi bật "Chế độ chữ lớn" cho người già. */
private const val HE_SO_CHU_LON = 1.3f

/** Nhân fontSize (và lineHeight nếu có) của 1 TextStyle lên [heSo] lần. */
private fun TextStyle.phongTo(heSo: Float): TextStyle {
    val cachFontSize = if (fontSize.type == TextUnitType.Sp) fontSize * heSo else fontSize
    val cachLineHeight = if (lineHeight.type == TextUnitType.Sp) lineHeight * heSo else lineHeight
    return copy(fontSize = cachFontSize, lineHeight = cachLineHeight)
}

/** Nhân toàn bộ 15 kiểu chữ của Material3 Typography lên [heSo] lần, kể cả các kiểu dùng giá trị mặc định. */
private fun Typography.phongTo(heSo: Float): Typography = copy(
    displayLarge = displayLarge.phongTo(heSo),
    displayMedium = displayMedium.phongTo(heSo),
    displaySmall = displaySmall.phongTo(heSo),
    headlineLarge = headlineLarge.phongTo(heSo),
    headlineMedium = headlineMedium.phongTo(heSo),
    headlineSmall = headlineSmall.phongTo(heSo),
    titleLarge = titleLarge.phongTo(heSo),
    titleMedium = titleMedium.phongTo(heSo),
    titleSmall = titleSmall.phongTo(heSo),
    bodyLarge = bodyLarge.phongTo(heSo),
    bodyMedium = bodyMedium.phongTo(heSo),
    bodySmall = bodySmall.phongTo(heSo),
    labelLarge = labelLarge.phongTo(heSo),
    labelMedium = labelMedium.phongTo(heSo),
    labelSmall = labelSmall.phongTo(heSo)
)

/**
 * Theme gốc của MedMinder — nay đã hỗ trợ ĐẦY ĐỦ chế độ tối (trước đây [darkTheme] bị bỏ
 * qua, luôn dùng bảng màu sáng bất kể tham số truyền vào hay cấu hình hệ thống).
 * [darkTheme] do MainActivity tính từ lựa chọn của người dùng (Hệ thống / Sáng / Tối)
 * lưu trong CaiDatPrefs; mặc định theo hệ thống nếu không truyền.
 */
@Composable
fun MedMinderTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    chuDoChuLon: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) medDarkColorScheme else medLightColorScheme
    val typography = if (chuDoChuLon) AppTypography.phongTo(HE_SO_CHU_LON) else AppTypography

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity ?: return@SideEffect
            val window = activity.window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content
    )
}

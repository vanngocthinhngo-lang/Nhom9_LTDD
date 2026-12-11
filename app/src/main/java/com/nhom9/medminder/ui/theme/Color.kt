package com.nhom9.medminder.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Bảng màu thương hiệu MedMinder (bản làm mới) — hệ màu "y tế hiện đại": teal làm màu
 * chủ đạo (tin cậy, y tế), cam hổ phách cho nhắc nhở/khẩn cấp, tím nhạt cho điểm nhấn phụ.
 * Có đủ 2 bộ: LightBrand (nền sáng) và DarkBrand (nền tối) để MedMinderTheme dựng
 * ColorScheme Material 3 đầy đủ cho cả 2 chế độ sáng / tối.
 */
private object LightBrand {
    val Primary = Color(0xFF0F9B8E)
    val OnPrimary = Color(0xFFFFFFFF)
    val PrimaryContainer = Color(0xFFCFF3EC)
    val OnPrimaryContainer = Color(0xFF003D37)

    val Secondary = Color(0xFFB4770A)
    val OnSecondary = Color(0xFFFFFFFF)
    val SecondaryContainer = Color(0xFFFFEACB)
    val OnSecondaryContainer = Color(0xFF4A3300)

    val Tertiary = Color(0xFF6656D6)
    val OnTertiary = Color(0xFFFFFFFF)
    val TertiaryContainer = Color(0xFFE6E1FF)
    val OnTertiaryContainer = Color(0xFF241C5E)

    val Error = Color(0xFFC2415A)
    val OnError = Color(0xFFFFFFFF)
    val ErrorContainer = Color(0xFFFFDADE)
    val OnErrorContainer = Color(0xFF5E0F1F)

    val Background = Color(0xFFF5F8F7)
    val OnBackground = Color(0xFF12262A)
    val Surface = Color(0xFFFFFFFF)
    val OnSurface = Color(0xFF12262A)
    val SurfaceVariant = Color(0xFFE4EFEC)
    val OnSurfaceVariant = Color(0xFF526361)
    val Outline = Color(0xFF7C908D)
    val OutlineVariant = Color(0xFFD7E4E1)
}

private object DarkBrand {
    val Primary = Color(0xFF5FE0D2)
    val OnPrimary = Color(0xFF00382F)
    val PrimaryContainer = Color(0xFF00504A)
    val OnPrimaryContainer = Color(0xFF94F5E8)

    val Secondary = Color(0xFFF5BE6E)
    val OnSecondary = Color(0xFF452C00)
    val SecondaryContainer = Color(0xFF614100)
    val OnSecondaryContainer = Color(0xFFFFDDA6)

    val Tertiary = Color(0xFFC3B8FF)
    val OnTertiary = Color(0xFF322875)
    val TertiaryContainer = Color(0xFF493F8D)
    val OnTertiaryContainer = Color(0xFFE4DEFF)

    val Error = Color(0xFFFF8A9B)
    val OnError = Color(0xFF660020)
    val ErrorContainer = Color(0xFF8A0F2C)
    val OnErrorContainer = Color(0xFFFFD9DF)

    val Background = Color(0xFF0E1614)
    val OnBackground = Color(0xFFE1EDE9)
    val Surface = Color(0xFF16211F)
    val OnSurface = Color(0xFFE1EDE9)
    val SurfaceVariant = Color(0xFF26332F)
    val OnSurfaceVariant = Color(0xFFA9BAB5)
    val Outline = Color(0xFF7E938E)
    val OutlineVariant = Color(0xFF2E3B37)
}

internal val medLightColorScheme = androidx.compose.material3.lightColorScheme(
    primary = LightBrand.Primary,
    onPrimary = LightBrand.OnPrimary,
    primaryContainer = LightBrand.PrimaryContainer,
    onPrimaryContainer = LightBrand.OnPrimaryContainer,
    secondary = LightBrand.Secondary,
    onSecondary = LightBrand.OnSecondary,
    secondaryContainer = LightBrand.SecondaryContainer,
    onSecondaryContainer = LightBrand.OnSecondaryContainer,
    tertiary = LightBrand.Tertiary,
    onTertiary = LightBrand.OnTertiary,
    tertiaryContainer = LightBrand.TertiaryContainer,
    onTertiaryContainer = LightBrand.OnTertiaryContainer,
    error = LightBrand.Error,
    onError = LightBrand.OnError,
    errorContainer = LightBrand.ErrorContainer,
    onErrorContainer = LightBrand.OnErrorContainer,
    background = LightBrand.Background,
    onBackground = LightBrand.OnBackground,
    surface = LightBrand.Surface,
    onSurface = LightBrand.OnSurface,
    surfaceVariant = LightBrand.SurfaceVariant,
    onSurfaceVariant = LightBrand.OnSurfaceVariant,
    outline = LightBrand.Outline,
    outlineVariant = LightBrand.OutlineVariant
)

internal val medDarkColorScheme = androidx.compose.material3.darkColorScheme(
    primary = DarkBrand.Primary,
    onPrimary = DarkBrand.OnPrimary,
    primaryContainer = DarkBrand.PrimaryContainer,
    onPrimaryContainer = DarkBrand.OnPrimaryContainer,
    secondary = DarkBrand.Secondary,
    onSecondary = DarkBrand.OnSecondary,
    secondaryContainer = DarkBrand.SecondaryContainer,
    onSecondaryContainer = DarkBrand.OnSecondaryContainer,
    tertiary = DarkBrand.Tertiary,
    onTertiary = DarkBrand.OnTertiary,
    tertiaryContainer = DarkBrand.TertiaryContainer,
    onTertiaryContainer = DarkBrand.OnTertiaryContainer,
    error = DarkBrand.Error,
    onError = DarkBrand.OnError,
    errorContainer = DarkBrand.ErrorContainer,
    onErrorContainer = DarkBrand.OnErrorContainer,
    background = DarkBrand.Background,
    onBackground = DarkBrand.OnBackground,
    surface = DarkBrand.Surface,
    onSurface = DarkBrand.OnSurface,
    surfaceVariant = DarkBrand.SurfaceVariant,
    onSurfaceVariant = DarkBrand.OnSurfaceVariant,
    outline = DarkBrand.Outline,
    outlineVariant = DarkBrand.OutlineVariant
)

/**
 * Các "bí danh" màu ngữ nghĩa dùng xuyên suốt toàn app — CỐ Ý giữ nguyên tên cũ
 * (Teal, TealDark, SurfaceWhite, BgApp, Muted, Rose, Amber...) để không phải sửa lại
 * hàng chục màn hình đang tham chiếu chúng, nhưng đổi bản chất từ hằng số cố định
 * sang thuộc tính @Composable đọc theo MaterialTheme.colorScheme hiện hành.
 * => Nhờ vậy, TOÀN BỘ app tự động đổi màu đúng khi bật Chế độ tối, không cần sửa
 * từng màn hình riêng lẻ.
 *
 * Lưu ý: vì đây là thuộc tính @Composable, chỉ được gọi trong ngữ cảnh Composable.
 * Nếu cần dùng màu bên trong một lambda KHÔNG composable (ví dụ Canvas onDraw),
 * hãy gán ra biến local ở ngoài trước rồi mới dùng biến đó bên trong.
 */
val Teal: Color @Composable get() = MaterialTheme.colorScheme.primary
val TealDark: Color @Composable get() = MaterialTheme.colorScheme.onPrimaryContainer
val TealSoft: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
val Amber: Color @Composable get() = MaterialTheme.colorScheme.secondary
val AmberSoft: Color @Composable get() = MaterialTheme.colorScheme.secondaryContainer
val Violet: Color @Composable get() = MaterialTheme.colorScheme.tertiary
val VioletSoft: Color @Composable get() = MaterialTheme.colorScheme.tertiaryContainer
val Rose: Color @Composable get() = MaterialTheme.colorScheme.error
val RoseSoft: Color @Composable get() = MaterialTheme.colorScheme.errorContainer
val Ink: Color @Composable get() = MaterialTheme.colorScheme.onBackground
val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
val BgApp: Color @Composable get() = MaterialTheme.colorScheme.background
val SurfaceWhite: Color @Composable get() = MaterialTheme.colorScheme.surface
val SurfaceVariantMed: Color @Composable get() = MaterialTheme.colorScheme.surfaceVariant
val LineColor: Color @Composable get() = MaterialTheme.colorScheme.outlineVariant

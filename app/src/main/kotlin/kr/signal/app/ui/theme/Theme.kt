package kr.signal.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * SignalKit 디자인 시스템
 * - 색: 브랜드 블루 + 중립 회색 + 상태색(성공/경고/오류). 라이트/다크 각각 대비 4.5:1 이상을 목표로 조정
 * - 글꼴: 시스템 기본(삼성 One UI 의 한글 글꼴 그대로). 한국어 가독성을 위해 줄 간격을 넉넉히, 자간 0
 * - 여백: 4의 배수 토큰
 */

private val Light = lightColorScheme(
    primary = Color(0xFF2563EB), onPrimary = Color.White,
    primaryContainer = Color(0xFFDBE7FE), onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF475569), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0), onSecondaryContainer = Color(0xFF1E293B),
    background = Color(0xFFF5F7FA), onBackground = Color(0xFF111827),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF111827),
    surfaceVariant = Color(0xFFEEF2F7), onSurfaceVariant = Color(0xFF64748B),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9), surfaceContainerHigh = Color(0xFFEAEFF5), surfaceContainerHighest = Color(0xFFE2E8F0),
    outline = Color(0xFFCBD5E1), outlineVariant = Color(0xFFE5E9F0),
    error = Color(0xFFDC2626), onError = Color.White, errorContainer = Color(0xFFFEE2E2), onErrorContainer = Color(0xFF7F1D1D),
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6EA0FF), onPrimary = Color(0xFF0B1B44),
    primaryContainer = Color(0xFF1E3A8A), onPrimaryContainer = Color(0xFFDBE7FE),
    secondary = Color(0xFFA5B4C8), onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF263244), onSecondaryContainer = Color(0xFFE2E8F0),
    background = Color(0xFF0B0F17), onBackground = Color(0xFFE8EDF4),
    surface = Color(0xFF141A24), onSurface = Color(0xFFE8EDF4),
    surfaceVariant = Color(0xFF1E2633), onSurfaceVariant = Color(0xFF9AA8BC),
    surfaceContainerLowest = Color(0xFF0B0F17), surfaceContainerLow = Color(0xFF111722),
    surfaceContainer = Color(0xFF18202C), surfaceContainerHigh = Color(0xFF1F2835), surfaceContainerHighest = Color(0xFF283242),
    outline = Color(0xFF3A475A), outlineVariant = Color(0xFF263142),
    error = Color(0xFFF87171), onError = Color(0xFF450A0A), errorContainer = Color(0xFF5C1515), onErrorContainer = Color(0xFFFEE2E2),
)

/** Material 기본 색에 없는 상태 색 */
@Immutable
data class StatusColors(
    val success: Color, val successContainer: Color,
    val warning: Color, val warningContainer: Color,
    val danger: Color, val dangerContainer: Color,
    val neutral: Color, val neutralContainer: Color,
    val sms: Color, val push: Color,
)

private val LightStatus = StatusColors(
    success = Color(0xFF15803D), successContainer = Color(0xFFDCFCE7),
    warning = Color(0xFFB45309), warningContainer = Color(0xFFFEF3C7),
    danger = Color(0xFFDC2626), dangerContainer = Color(0xFFFEE2E2),
    neutral = Color(0xFF475569), neutralContainer = Color(0xFFEEF2F7),
    sms = Color(0xFF0EA5E9), push = Color(0xFF2563EB),
)

private val DarkStatus = StatusColors(
    success = Color(0xFF4ADE80), successContainer = Color(0xFF14361F),
    warning = Color(0xFFFBBF24), warningContainer = Color(0xFF3B2A0B),
    danger = Color(0xFFF87171), dangerContainer = Color(0xFF4A1414),
    neutral = Color(0xFFA5B4C8), neutralContainer = Color(0xFF1E2633),
    sms = Color(0xFF38BDF8), push = Color(0xFF6EA0FF),
)

val LocalStatusColors = staticCompositionLocalOf { LightStatus }

/**
 * 이벤트 종류별 대표색(앱 도메인 표시용, SDK 와 무관). 아이콘 모양·규칙 이름과 함께 쓰며 색만으로 구분하지 않는다.
 */
data class CategoryColors(
    val card: Color, val cancel: Color, val deposit: Color, val withdraw: Color,
    val pay: Color, val parcel: Color, val subscription: Color, val trade: Color,
)

private val LightCategory = CategoryColors(
    card = Color(0xFF2563EB), cancel = Color(0xFFEA580C), deposit = Color(0xFF16A34A), withdraw = Color(0xFFE11D48),
    pay = Color(0xFF7C3AED), parcel = Color(0xFFB45309), subscription = Color(0xFF0D9488), trade = Color(0xFF4F46E5),
)

private val DarkCategory = CategoryColors(
    card = Color(0xFF6EA0FF), cancel = Color(0xFFFB923C), deposit = Color(0xFF4ADE80), withdraw = Color(0xFFFB7185),
    pay = Color(0xFFA78BFA), parcel = Color(0xFFFBBF24), subscription = Color(0xFF2DD4BF), trade = Color(0xFF818CF8),
)

val LocalCategoryColors = staticCompositionLocalOf { LightCategory }

/** 여백 토큰 */
object Spacing {
    val xxs = 2.dp
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
    /** 화면 좌우 기본 여백 */
    val screen = 20.dp
}

private val SignalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private fun ts(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = 0.sp)

/** 한국어 기준 타입 스케일(자간 0, 줄 간격 1.4~1.5배) */
private val SignalTypography = Typography(
    displaySmall = ts(32, 42, FontWeight.Bold),
    headlineLarge = ts(28, 38, FontWeight.Bold),
    headlineMedium = ts(24, 33, FontWeight.Bold),
    headlineSmall = ts(21, 29, FontWeight.Bold),
    titleLarge = ts(19, 27, FontWeight.Bold),
    titleMedium = ts(16, 23, FontWeight.SemiBold),
    titleSmall = ts(15, 21, FontWeight.SemiBold),
    bodyLarge = ts(16, 24, FontWeight.Normal),
    bodyMedium = ts(15, 22, FontWeight.Normal),
    bodySmall = ts(13, 19, FontWeight.Normal),
    labelLarge = ts(15, 21, FontWeight.SemiBold),
    labelMedium = ts(13, 18, FontWeight.Medium),
    labelSmall = ts(12, 16, FontWeight.Medium),
)

@Composable
fun SignalTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalStatusColors provides if (dark) DarkStatus else LightStatus,
        LocalCategoryColors provides if (dark) DarkCategory else LightCategory,
    ) {
        MaterialTheme(
            colorScheme = if (dark) Dark else Light,
            typography = SignalTypography,
            shapes = SignalShapes,
            content = content,
        )
    }
}

object SignalTheme {
    val status: StatusColors @Composable get() = LocalStatusColors.current
    val category: CategoryColors @Composable get() = LocalCategoryColors.current
}

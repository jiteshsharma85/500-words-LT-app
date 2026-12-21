package lt.zodziai.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---- Palette: mint + brown + white ----
val Mint = Color(0xFFB1DDC6)
val MintDeep = Color(0xFF7FBF9F)
val MintLight = Color(0xFFE4F3EB)
val MintDark = Color(0xFF4E9877)
val Brown = Color(0xFF6B4A35)
val BrownDark = Color(0xFF4A3223)
val BrownLight = Color(0xFFA47551)
val Cream = Color(0xFFFFFDF8)
val Sand = Color(0xFFF4EDE3)
val SandDark = Color(0xFFE2D6C6)
val Amber = Color(0xFFE8B04B)
val AmberLight = Color(0xFFFBEBC8)
val Terracotta = Color(0xFFD9734E)
val TerracottaLight = Color(0xFFF8DED3)
val Sky = Color(0xFF8EC5E8)
val SkyLight = Color(0xFFDCEEF9)
val Ink = Color(0xFF3B2A1F)
val Muted = Color(0xFF8A7A6D)

private val ZodziaiColors = lightColorScheme(
    primary = Brown,
    onPrimary = Color.White,
    primaryContainer = Mint,
    onPrimaryContainer = BrownDark,
    secondary = MintDeep,
    onSecondary = BrownDark,
    secondaryContainer = Mint,
    onSecondaryContainer = BrownDark,
    tertiary = Amber,
    onTertiary = BrownDark,
    tertiaryContainer = AmberLight,
    onTertiaryContainer = BrownDark,
    error = Terracotta,
    onError = Color.White,
    errorContainer = TerracottaLight,
    onErrorContainer = BrownDark,
    background = Cream,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Sand,
    onSurfaceVariant = Muted,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Cream,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Sand,
    surfaceContainerHighest = SandDark,
    outline = SandDark,
    outlineVariant = Sand,
    inverseSurface = BrownDark,
    inverseOnSurface = Cream,
    inversePrimary = Mint,
)

private val base = Typography()

val ZodziaiTypography = Typography(
    displayLarge = base.displayLarge.copy(fontWeight = FontWeight.ExtraBold, color = Brown),
    displayMedium = base.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    bodyLarge = base.bodyLarge.copy(lineHeight = 24.sp),
    bodyMedium = base.bodyMedium,
    bodySmall = base.bodySmall,
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium),
    labelSmall = base.labelSmall,
)

val ZodziaiShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZodziaiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ZodziaiColors,
        typography = ZodziaiTypography,
        shapes = ZodziaiShapes,
        content = content,
    )
}

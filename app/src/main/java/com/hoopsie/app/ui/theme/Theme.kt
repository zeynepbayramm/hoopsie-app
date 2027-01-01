package com.hoopsie.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hoopsie.app.R

object HoopsieColors {
    val Burgundy = Color(0xFF9B1230)
    val Cream = Color(0xFFFFF6F1)
    val Paper = Color(0xFFFFFAF6)
    val Powder = Color(0xFFEFB0BC)
    val Linen = Color(0xFFDCC8D4)
    val Plum = Color(0xFF54212B)
    val Cinnamon = Color(0xFF85503F)
}

private val colors = lightColorScheme(
    primary = HoopsieColors.Burgundy,
    onPrimary = HoopsieColors.Cream,
    primaryContainer = HoopsieColors.Powder,
    onPrimaryContainer = HoopsieColors.Plum,
    secondary = HoopsieColors.Burgundy,
    onSecondary = HoopsieColors.Cream,
    secondaryContainer = HoopsieColors.Powder,
    onSecondaryContainer = HoopsieColors.Plum,
    background = HoopsieColors.Linen,
    onBackground = HoopsieColors.Plum,
    surface = HoopsieColors.Cream,
    onSurface = HoopsieColors.Plum,
    onSurfaceVariant = HoopsieColors.Cinnamon,
    surfaceContainerLow = HoopsieColors.Paper,
    surfaceContainer = HoopsieColors.Paper,
    surfaceContainerHigh = HoopsieColors.Paper,
    outline = HoopsieColors.Burgundy,
    outlineVariant = HoopsieColors.Powder,
)

private val Script = FontFamily(Font(R.font.pinyon_script))
private val Mono = FontFamily(Font(R.font.dm_mono_regular), Font(R.font.dm_mono_medium, FontWeight.Medium))

private val typography = Typography(
    displaySmall = TextStyle(fontFamily = Script, fontSize = 44.sp, lineHeight = 50.sp),
    headlineMedium = TextStyle(fontFamily = Script, fontSize = 34.sp, lineHeight = 40.sp),
    headlineSmall = TextStyle(fontFamily = Script, fontSize = 30.sp, lineHeight = 36.sp),
    titleMedium = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Mono, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Mono, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Mono, fontSize = 12.sp, lineHeight = 17.sp),
    labelLarge = TextStyle(fontFamily = Mono, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontFamily = Mono, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Mono, fontSize = 11.sp, lineHeight = 14.sp),
)

private val shapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
)

@Composable
fun HoopsieTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, typography = typography, shapes = shapes, content = content)
}

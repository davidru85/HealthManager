package com.ruizurraca.healthmanager.ui.theme

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.ruizurraca.healthmanager.R

val provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

val HankenGroteskFont = GoogleFont("Hanken Grotesk")

val HankenGroteskFontFamily = FontFamily(
    Font(googleFont = HankenGroteskFont, fontProvider = provider, weight = FontWeight.Normal),
    Font(googleFont = HankenGroteskFont, fontProvider = provider, weight = FontWeight.Medium),
    Font(googleFont = HankenGroteskFont, fontProvider = provider, weight = FontWeight.SemiBold),
    Font(googleFont = HankenGroteskFont, fontProvider = provider, weight = FontWeight.Bold),
    Font(googleFont = HankenGroteskFont, fontProvider = provider, weight = FontWeight.Black)
)

val defaultTypography = Typography()

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = HankenGroteskFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = HankenGroteskFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = HankenGroteskFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = HankenGroteskFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp
    ),
    // Map other styles to maintain Hanken Grotesk font throughout the app
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = HankenGroteskFontFamily),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = HankenGroteskFontFamily),
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = HankenGroteskFontFamily),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = HankenGroteskFontFamily),
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = HankenGroteskFontFamily, fontWeight = FontWeight.Bold),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = HankenGroteskFontFamily),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = HankenGroteskFontFamily),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = HankenGroteskFontFamily),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = HankenGroteskFontFamily),
    labelLarge = defaultTypography.labelLarge.copy(fontFamily = HankenGroteskFontFamily),
    labelMedium = defaultTypography.labelMedium.copy(fontFamily = HankenGroteskFontFamily)
)

fun getAppTypography(context: Context): Typography {
    val isGmsAvailable = try {
        context.packageManager.getPackageInfo("com.google.android.gms", 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
    
    val fontFamily = if (isGmsAvailable) HankenGroteskFontFamily else FontFamily.Default
    
    return Typography(
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 32.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp
        ),
        displayMedium = defaultTypography.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = defaultTypography.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = fontFamily),
        headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = defaultTypography.titleLarge.copy(fontFamily = fontFamily, fontWeight = FontWeight.Bold),
        titleMedium = defaultTypography.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = defaultTypography.titleSmall.copy(fontFamily = fontFamily),
        bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = defaultTypography.bodySmall.copy(fontFamily = fontFamily),
        labelLarge = defaultTypography.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = defaultTypography.labelMedium.copy(fontFamily = fontFamily)
    )
}
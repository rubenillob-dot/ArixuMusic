package com.imarixu.arixumusic.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import arixumusic.composeapp.generated.resources.Res
import arixumusic.composeapp.generated.resources.jetbrains_mono_bold
import arixumusic.composeapp.generated.resources.jetbrains_mono_regular
import arixumusic.composeapp.generated.resources.jetbrains_mono_semibold
import arixumusic.composeapp.generated.resources.outfit_bold
import arixumusic.composeapp.generated.resources.outfit_regular
import arixumusic.composeapp.generated.resources.outfit_semibold
import arixumusic.composeapp.generated.resources.plus_jakarta_sans_bold
import arixumusic.composeapp.generated.resources.plus_jakarta_sans_regular
import arixumusic.composeapp.generated.resources.plus_jakarta_sans_semibold
import arixumusic.composeapp.generated.resources.syne_bold
import arixumusic.composeapp.generated.resources.syne_extrabold
import arixumusic.composeapp.generated.resources.syne_semibold
import com.imarixu.arixumusic.domain.settings.FontPresetOption
import org.jetbrains.compose.resources.Font

/**
 * Par de familias tipográficas usadas por un [FontPresetOption]:
 * - [heading]: aplicada a encabezados, títulos y versos principales.
 * - [body]: aplicada a textos de lectura, listas, subtítulos y etiquetas.
 *
 * Todas las fuentes empaquetadas en `composeResources/font/` cuentan con licencia abierta SIL OFL 1.1:
 * Plus Jakarta Sans, Outfit, Syne y JetBrains Mono.
 */
@Immutable
data class ArixuFontPair(
    val heading: FontFamily,
    val body: FontFamily,
)

/**
 * Resuelve de forma segura y perezosa las fuentes Compose Multiplatform (Android + JS + WasmJs)
 * únicamente para el [preset] solicitado.
 */
@Composable
fun rememberArixuFontPair(preset: FontPresetOption): ArixuFontPair = when (preset) {
    FontPresetOption.EDITORIAL_SANS -> {
        val regular = Font(Res.font.plus_jakarta_sans_regular, FontWeight.Normal)
        val medium = Font(Res.font.plus_jakarta_sans_regular, FontWeight.Medium)
        val semiBold = Font(Res.font.plus_jakarta_sans_semibold, FontWeight.SemiBold)
        val bold = Font(Res.font.plus_jakarta_sans_bold, FontWeight.Bold)
        val extraBold = Font(Res.font.plus_jakarta_sans_bold, FontWeight.ExtraBold)
        remember(regular, medium, semiBold, bold, extraBold) {
            val family = FontFamily(regular, medium, semiBold, bold, extraBold)
            ArixuFontPair(heading = family, body = family)
        }
    }

    FontPresetOption.GEOMETRIC_MODERN -> {
        val regular = Font(Res.font.outfit_regular, FontWeight.Normal)
        val medium = Font(Res.font.outfit_regular, FontWeight.Medium)
        val semiBold = Font(Res.font.outfit_semibold, FontWeight.SemiBold)
        val bold = Font(Res.font.outfit_bold, FontWeight.Bold)
        val extraBold = Font(Res.font.outfit_bold, FontWeight.ExtraBold)
        remember(regular, medium, semiBold, bold, extraBold) {
            val family = FontFamily(regular, medium, semiBold, bold, extraBold)
            ArixuFontPair(heading = family, body = family)
        }
    }

    FontPresetOption.DISPLAY_BOLD -> {
        val syneSemiBold = Font(Res.font.syne_semibold, FontWeight.Normal)
        val syneMedium = Font(Res.font.syne_semibold, FontWeight.Medium)
        val syneSemi = Font(Res.font.syne_semibold, FontWeight.SemiBold)
        val syneBold = Font(Res.font.syne_bold, FontWeight.Bold)
        val syneExtraBold = Font(Res.font.syne_extrabold, FontWeight.ExtraBold)

        val bodyRegular = Font(Res.font.plus_jakarta_sans_regular, FontWeight.Normal)
        val bodyMedium = Font(Res.font.plus_jakarta_sans_regular, FontWeight.Medium)
        val bodySemiBold = Font(Res.font.plus_jakarta_sans_semibold, FontWeight.SemiBold)
        val bodyBold = Font(Res.font.plus_jakarta_sans_bold, FontWeight.Bold)
        val bodyExtraBold = Font(Res.font.plus_jakarta_sans_bold, FontWeight.ExtraBold)

        remember(
            syneSemiBold, syneMedium, syneSemi, syneBold, syneExtraBold,
            bodyRegular, bodyMedium, bodySemiBold, bodyBold, bodyExtraBold,
        ) {
            ArixuFontPair(
                heading = FontFamily(syneSemiBold, syneMedium, syneSemi, syneBold, syneExtraBold),
                body = FontFamily(bodyRegular, bodyMedium, bodySemiBold, bodyBold, bodyExtraBold),
            )
        }
    }

    FontPresetOption.COMPACT_TECH -> {
        val regular = Font(Res.font.jetbrains_mono_regular, FontWeight.Normal)
        val medium = Font(Res.font.jetbrains_mono_regular, FontWeight.Medium)
        val semiBold = Font(Res.font.jetbrains_mono_semibold, FontWeight.SemiBold)
        val bold = Font(Res.font.jetbrains_mono_bold, FontWeight.Bold)
        val extraBold = Font(Res.font.jetbrains_mono_bold, FontWeight.ExtraBold)
        remember(regular, medium, semiBold, bold, extraBold) {
            val family = FontFamily(regular, medium, semiBold, bold, extraBold)
            ArixuFontPair(heading = family, body = family)
        }
    }
}

/**
 * Construye una escala completa de Material 3 (`display*`, `headline*`, `title*`, `body*`, `label*`)
 * calibrada para cada [FontPresetOption] para mantener proporciones, legibilidad y ausencia de recortes.
 * Función pura verificable en tests multiplataforma.
 */
fun buildArixuTypography(
    preset: FontPresetOption,
    headingFont: FontFamily = FontFamily.SansSerif,
    bodyFont: FontFamily = FontFamily.SansSerif,
): Typography = when (preset) {
    FontPresetOption.EDITORIAL_SANS -> Typography(
        displayLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.8).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.6).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.3).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.2).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.2).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.2.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.8.sp,
        ),
    )

    FontPresetOption.GEOMETRIC_MODERN -> Typography(
        displayLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 37.sp,
            lineHeight = 43.sp,
            letterSpacing = (-0.6).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 31.sp,
            lineHeight = 37.sp,
            letterSpacing = (-0.4).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 27.sp,
            lineHeight = 33.sp,
            letterSpacing = (-0.3).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 27.sp,
            lineHeight = 33.sp,
            letterSpacing = (-0.35).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 27.sp,
            letterSpacing = (-0.2).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.1).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 19.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.1).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.5.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.5.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.1.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.1.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 19.sp,
            letterSpacing = 0.1.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.15.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.25.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.35.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.0.sp,
        ),
    )

    FontPresetOption.DISPLAY_BOLD -> Typography(
        displayLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 34.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.9).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
            letterSpacing = (-0.7).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 24.sp,
            lineHeight = 30.sp,
            letterSpacing = (-0.6).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp,
            lineHeight = 26.sp,
            letterSpacing = (-0.4).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 17.sp,
            lineHeight = 23.sp,
            letterSpacing = (-0.3).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            lineHeight = 23.sp,
            letterSpacing = (-0.3).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 14.5.sp,
            lineHeight = 20.sp,
            letterSpacing = (-0.15).sp,
        ),
        titleSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = (-0.1).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.2.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = 0.35.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 9.5.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.1.sp,
        ),
    )

    FontPresetOption.COMPACT_TECH -> Typography(
        displayLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 31.sp,
            lineHeight = 37.sp,
            letterSpacing = (-0.8).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.6).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.5).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 18.5.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.4).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            lineHeight = 21.sp,
            letterSpacing = (-0.3).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.Bold,
            fontSize = 16.5.sp,
            lineHeight = 22.sp,
            letterSpacing = (-0.35).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 19.sp,
            letterSpacing = (-0.25).sp,
        ),
        titleSmall = TextStyle(
            fontFamily = headingFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            lineHeight = 17.sp,
            letterSpacing = (-0.2).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 20.sp,
            letterSpacing = (-0.2).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            letterSpacing = (-0.15).sp,
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 11.sp,
            lineHeight = 15.sp,
            letterSpacing = (-0.1).sp,
        ),
        labelLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = (-0.1).sp,
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = 10.5.sp,
            lineHeight = 14.sp,
            letterSpacing = 0.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 9.5.sp,
            lineHeight = 13.sp,
            letterSpacing = 0.4.sp,
        ),
    )
}

@Composable
fun rememberArixuTypography(preset: FontPresetOption): Typography {
    val pair = rememberArixuFontPair(preset)
    return remember(preset, pair) {
        buildArixuTypography(
            preset = preset,
            headingFont = pair.heading,
            bodyFont = pair.body,
        )
    }
}

package com.ruizurraca.healthmanager.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/**
 * DESIGN §3.7-3.8 assign every role. A role left out falls back to Material's baseline purple, which no
 * code review notices and every user does: this file is the only place that checks the assignment.
 *
 * Expected values are written as the design table reads, not derived from the theme, so a token edited
 * in one place and not the other fails here.
 */
@RunWith(RobolectricTestRunner::class)
class HmThemeRolesTest {
    @get:Rule
    val composeRule = createComposeRule()

    /**
     * Both themes from one composition: `setContent` may be called only once per test, and capturing
     * the pair together is also what proves the two do not leak into each other.
     */
    private fun capture(): Pair<Captured, Captured> {
        var dark: Captured? = null
        var light: Captured? = null
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                dark = Captured(MaterialTheme.colorScheme, MaterialTheme.typography)
            }
            HmTheme(darkTheme = false, dynamicColor = false) {
                light = Captured(MaterialTheme.colorScheme, MaterialTheme.typography)
            }
        }
        composeRule.waitForIdle()
        return requireNotNull(dark) to requireNotNull(light)
    }

    private data class Captured(
        val colors: androidx.compose.material3.ColorScheme,
        val typography: androidx.compose.material3.Typography,
    )

    @Test
    fun `given the dark theme then every colour role carries the design token`() {
        assertEquals(darkRoles(), roles(capture().first.colors))
    }

    @Test
    fun `given the light theme then every colour role carries the design token`() {
        assertEquals(lightRoles(), roles(capture().second.colors))
    }

    @Test
    fun `given either theme then no colour role is left unspecified`() {
        val (dark, light) = capture()
        listOf(dark.colors, light.colors).forEach { scheme ->
            val unspecified = roles(scheme).filter { it.value == Color.Unspecified }.keys
            assertTrue(unspecified.isEmpty(), "roles left unspecified: $unspecified")
        }
    }

    @Test
    fun `given either theme then every type role uses the design scale`() {
        val (dark, light) = capture()
        assertEquals(expectedTypography(), typographyRoles(dark.typography))
        assertEquals(expectedTypography(), typographyRoles(light.typography))
    }

    @Test
    fun `given the material defaults then no type role keeps them`() {
        val defaults = typographyRoles(androidx.compose.material3.Typography())

        val kept =
            typographyRoles(capture().first.typography)
                .filter { (role, style) -> style == defaults.getValue(role) }

        assertTrue(kept.isEmpty(), "type roles still on the Material scale: ${kept.keys}")
    }

    @Test
    fun `given either theme then every emphasized role uses the design scale`() {
        val (dark, light) = capture()
        assertEquals(expectedEmphasizedTypography(), emphasizedTypographyRoles(dark.typography))
        assertEquals(expectedEmphasizedTypography(), emphasizedTypographyRoles(light.typography))
    }

    /**
     * DESIGN §14.2: fifteen emphasized roles, and the library's defaults are not the design's. A role
     * left at its default would look like the baseline (or, worse, like a slightly different weight),
     * which no review notices.
     */
    @Test
    fun `given the material defaults then no emphasized role keeps them`() {
        val defaults = emphasizedTypographyRoles(androidx.compose.material3.Typography())

        val kept =
            emphasizedTypographyRoles(capture().first.typography)
                .filter { (role, style) -> style == defaults.getValue(role) }

        assertTrue(kept.isEmpty(), "emphasized roles still on the Material scale: ${kept.keys}")
    }

    @Test
    fun `given the theme then the shape scale is the design scale`() {
        var shapes: List<androidx.compose.ui.graphics.Shape>? = null
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                shapes =
                    listOf(
                        MaterialTheme.shapes.extraSmall,
                        MaterialTheme.shapes.small,
                        MaterialTheme.shapes.medium,
                        MaterialTheme.shapes.large,
                        MaterialTheme.shapes.extraLarge,
                        MaterialTheme.shapes.largeIncreased,
                        MaterialTheme.shapes.extraLargeIncreased,
                        MaterialTheme.shapes.extraExtraLarge,
                    )
            }
        }
        composeRule.waitForIdle()

        // DESIGN §14.3: 28 dp is now a dialog, not a card; the three new roles carry the cards.
        assertEquals(
            listOf(
                RoundedCornerShape(4.dp),
                RoundedCornerShape(8.dp),
                RoundedCornerShape(12.dp),
                RoundedCornerShape(16.dp),
                RoundedCornerShape(28.dp),
                RoundedCornerShape(20.dp),
                RoundedCornerShape(32.dp),
                RoundedCornerShape(48.dp),
            ),
            requireNotNull(shapes),
        )
    }

    @Test
    fun `given dynamic colour then only the roles the design names take it`() {
        val wallpaper = androidx.compose.material3.lightColorScheme()

        val themed = HmColorRoles.withDynamic(HmColorRoles.dark, wallpaper)

        assertEquals(wallpaper.primary, themed.primary)
        assertEquals(wallpaper.onPrimary, themed.onPrimary)
        assertEquals(wallpaper.primaryContainer, themed.primaryContainer)
        assertEquals(wallpaper.onPrimaryContainer, themed.onPrimaryContainer)
        assertEquals(wallpaper.secondary, themed.secondary)
        assertEquals(wallpaper.onSecondary, themed.onSecondary)
        assertEquals(wallpaper.inversePrimary, themed.inversePrimary)
        // Everything else keeps the measured palette: the six type accents and the error and warning
        // tones do not follow the wallpaper.
        val unchanged = darkRoles().filterKeys { it !in DYNAMIC_ROLES }
        assertEquals(unchanged, roles(themed).filterKeys { it !in DYNAMIC_ROLES })
    }

    @Test
    fun `given a dark theme then its extended colours are the dark ones`() {
        var extended: HmExtendedColors? = null
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) {
                extended =
                    LocalHmExtendedColors.current
            }
        }
        composeRule.waitForIdle()

        val colors = requireNotNull(extended)
        assertEquals(HmDarkColors.warning, colors.warning)
        assertEquals(HmDarkColors.onWarning, colors.onWarning)
        assertEquals(HmAccents.dark(AccentKey.STEPS), colors.accent(AccentKey.STEPS))
        assertEquals(HmStages.dark, colors.stages)
    }

    @Test
    fun `given a light theme then its extended colours are the light ones`() {
        var extended: HmExtendedColors? = null
        composeRule.setContent {
            HmTheme(darkTheme = false, dynamicColor = false) {
                extended =
                    LocalHmExtendedColors.current
            }
        }
        composeRule.waitForIdle()

        val colors = requireNotNull(extended)
        assertEquals(HmLightColors.warning, colors.warning)
        assertEquals(HmLightColors.onWarning, colors.onWarning)
        assertEquals(HmAccents.light(AccentKey.STEPS), colors.accent(AccentKey.STEPS))
        assertNotEquals(HmAccents.dark(AccentKey.STEPS), colors.accent(AccentKey.STEPS))
        assertEquals(HmStages.light, colors.stages)
        assertNotEquals(HmStages.dark, colors.stages)
    }

    @Test
    fun `given hmAccent inside each theme then it follows the theme`() {
        var dark: Color? = null
        var light: Color? = null
        composeRule.setContent {
            HmTheme(darkTheme = true, dynamicColor = false) { dark = hmAccent(AccentKey.SLEEP) }
            HmTheme(darkTheme = false, dynamicColor = false) { light = hmAccent(AccentKey.SLEEP) }
        }
        composeRule.waitForIdle()

        assertEquals(HmAccents.dark(AccentKey.SLEEP), dark)
        assertEquals(HmAccents.light(AccentKey.SLEEP), light)
    }
}

/** The seven roles dynamic colour may replace, DESIGN §3.7. */
private val DYNAMIC_ROLES =
    setOf(
        "primary",
        "onPrimary",
        "primaryContainer",
        "onPrimaryContainer",
        "secondary",
        "onSecondary",
        "inversePrimary",
    )

/** All 48 roles by name, so a role the library adds shows up as a missing key instead of a silent pass. */
internal fun roles(scheme: androidx.compose.material3.ColorScheme): Map<String, Color> =
    linkedMapOf(
        "primary" to scheme.primary,
        "onPrimary" to scheme.onPrimary,
        "primaryContainer" to scheme.primaryContainer,
        "onPrimaryContainer" to scheme.onPrimaryContainer,
        "inversePrimary" to scheme.inversePrimary,
        "secondary" to scheme.secondary,
        "onSecondary" to scheme.onSecondary,
        "secondaryContainer" to scheme.secondaryContainer,
        "onSecondaryContainer" to scheme.onSecondaryContainer,
        "tertiary" to scheme.tertiary,
        "onTertiary" to scheme.onTertiary,
        "tertiaryContainer" to scheme.tertiaryContainer,
        "onTertiaryContainer" to scheme.onTertiaryContainer,
        "background" to scheme.background,
        "onBackground" to scheme.onBackground,
        "surface" to scheme.surface,
        "onSurface" to scheme.onSurface,
        "surfaceVariant" to scheme.surfaceVariant,
        "onSurfaceVariant" to scheme.onSurfaceVariant,
        "surfaceTint" to scheme.surfaceTint,
        "inverseSurface" to scheme.inverseSurface,
        "inverseOnSurface" to scheme.inverseOnSurface,
        "error" to scheme.error,
        "onError" to scheme.onError,
        "errorContainer" to scheme.errorContainer,
        "onErrorContainer" to scheme.onErrorContainer,
        "outline" to scheme.outline,
        "outlineVariant" to scheme.outlineVariant,
        "scrim" to scheme.scrim,
        "surfaceBright" to scheme.surfaceBright,
        "surfaceDim" to scheme.surfaceDim,
        "surfaceContainer" to scheme.surfaceContainer,
        "surfaceContainerHigh" to scheme.surfaceContainerHigh,
        "surfaceContainerHighest" to scheme.surfaceContainerHighest,
        "surfaceContainerLow" to scheme.surfaceContainerLow,
        "surfaceContainerLowest" to scheme.surfaceContainerLowest,
        "primaryFixed" to scheme.primaryFixed,
        "primaryFixedDim" to scheme.primaryFixedDim,
        "onPrimaryFixed" to scheme.onPrimaryFixed,
        "onPrimaryFixedVariant" to scheme.onPrimaryFixedVariant,
        "secondaryFixed" to scheme.secondaryFixed,
        "secondaryFixedDim" to scheme.secondaryFixedDim,
        "onSecondaryFixed" to scheme.onSecondaryFixed,
        "onSecondaryFixedVariant" to scheme.onSecondaryFixedVariant,
        "tertiaryFixed" to scheme.tertiaryFixed,
        "tertiaryFixedDim" to scheme.tertiaryFixedDim,
        "onTertiaryFixed" to scheme.onTertiaryFixed,
        "onTertiaryFixedVariant" to scheme.onTertiaryFixedVariant,
    )

internal fun darkRoles(): Map<String, Color> =
    linkedMapOf(
        "primary" to HmDarkColors.primary,
        "onPrimary" to HmDarkColors.background,
        "primaryContainer" to HmDarkColors.surfaceHeroStart,
        "onPrimaryContainer" to HmDarkColors.onSurface,
        "inversePrimary" to HmLightColors.primary,
        "secondary" to HmDarkColors.primary,
        "onSecondary" to HmDarkColors.background,
        "secondaryContainer" to HmDarkColors.outline,
        "onSecondaryContainer" to HmDarkColors.onSurface,
        "tertiary" to HmDarkColors.eyebrow,
        "onTertiary" to HmDarkColors.background,
        "tertiaryContainer" to HmDarkColors.surfaceHeroStart,
        "onTertiaryContainer" to HmDarkColors.onSurface,
        "background" to HmDarkColors.background,
        "onBackground" to HmDarkColors.onSurface,
        "surface" to HmDarkColors.surface,
        "onSurface" to HmDarkColors.onSurface,
        "surfaceVariant" to HmDarkColors.surface,
        "onSurfaceVariant" to HmDarkColors.onSurfaceVariant,
        "surfaceTint" to HmDarkColors.surface,
        "inverseSurface" to HmLightColors.surface,
        "inverseOnSurface" to HmLightColors.onSurface,
        "error" to HmDarkColors.error,
        "onError" to HmDarkColors.onError,
        "errorContainer" to HmDarkColors.error,
        "onErrorContainer" to HmDarkColors.onError,
        "outline" to HmDarkColors.outline,
        "outlineVariant" to HmDarkColors.outline,
        "scrim" to HmDarkColors.background,
        "surfaceBright" to HmDarkColors.surface,
        "surfaceDim" to HmDarkColors.surface,
        "surfaceContainer" to HmDarkColors.surface,
        "surfaceContainerHigh" to HmDarkColors.surface,
        "surfaceContainerHighest" to HmDarkColors.surface,
        "surfaceContainerLow" to HmDarkColors.surface,
        "surfaceContainerLowest" to HmDarkColors.surface,
        "primaryFixed" to HmDarkColors.surfaceHeroStart,
        "primaryFixedDim" to HmDarkColors.outline,
        "onPrimaryFixed" to HmDarkColors.onSurface,
        "onPrimaryFixedVariant" to HmDarkColors.onSurfaceVariant,
        "secondaryFixed" to HmDarkColors.outline,
        "secondaryFixedDim" to HmDarkColors.outline,
        "onSecondaryFixed" to HmDarkColors.onSurface,
        "onSecondaryFixedVariant" to HmDarkColors.onSurfaceVariant,
        "tertiaryFixed" to HmDarkColors.surfaceHeroStart,
        "tertiaryFixedDim" to HmDarkColors.outline,
        "onTertiaryFixed" to HmDarkColors.onSurface,
        "onTertiaryFixedVariant" to HmDarkColors.onSurfaceVariant,
    )

internal fun lightRoles(): Map<String, Color> =
    linkedMapOf(
        "primary" to HmLightColors.primary,
        "onPrimary" to Color.White,
        "primaryContainer" to HmLightColors.surfaceHeroStart,
        "onPrimaryContainer" to HmLightColors.onSurface,
        "inversePrimary" to HmDarkColors.primary,
        "secondary" to HmLightColors.primary,
        "onSecondary" to Color.White,
        "secondaryContainer" to HmLightColors.outline,
        "onSecondaryContainer" to HmLightColors.onSurface,
        "tertiary" to HmLightColors.eyebrow,
        "onTertiary" to Color.White,
        "tertiaryContainer" to HmLightColors.surfaceHeroStart,
        "onTertiaryContainer" to HmLightColors.onSurface,
        "background" to HmLightColors.background,
        "onBackground" to HmLightColors.onSurface,
        "surface" to HmLightColors.surface,
        "onSurface" to HmLightColors.onSurface,
        "surfaceVariant" to HmLightColors.surface,
        "onSurfaceVariant" to HmLightColors.onSurfaceVariant,
        "surfaceTint" to HmLightColors.surface,
        "inverseSurface" to HmDarkColors.surface,
        "inverseOnSurface" to HmDarkColors.onSurface,
        "error" to HmLightColors.error,
        "onError" to HmLightColors.onError,
        "errorContainer" to HmLightColors.error,
        "onErrorContainer" to HmLightColors.onError,
        "outline" to HmLightColors.outline,
        "outlineVariant" to HmLightColors.outline,
        "scrim" to HmLightColors.background,
        "surfaceBright" to HmLightColors.surface,
        "surfaceDim" to HmLightColors.surface,
        "surfaceContainer" to HmLightColors.surface,
        "surfaceContainerHigh" to HmLightColors.surface,
        "surfaceContainerHighest" to HmLightColors.surface,
        "surfaceContainerLow" to HmLightColors.surface,
        "surfaceContainerLowest" to HmLightColors.surface,
        "primaryFixed" to HmLightColors.surfaceHeroStart,
        "primaryFixedDim" to HmLightColors.outline,
        "onPrimaryFixed" to HmLightColors.onSurface,
        "onPrimaryFixedVariant" to HmLightColors.onSurfaceVariant,
        "secondaryFixed" to HmLightColors.outline,
        "secondaryFixedDim" to HmLightColors.outline,
        "onSecondaryFixed" to HmLightColors.onSurface,
        "onSecondaryFixedVariant" to HmLightColors.onSurfaceVariant,
        "tertiaryFixed" to HmLightColors.surfaceHeroStart,
        "tertiaryFixedDim" to HmLightColors.outline,
        "onTertiaryFixed" to HmLightColors.onSurface,
        "onTertiaryFixedVariant" to HmLightColors.onSurfaceVariant,
    )

/** DESIGN §3.8, role by role: the expected style names the token, never `HmType.typography()`. */
internal fun expectedTypography(): Map<String, TextStyle> =
    linkedMapOf(
        "displayLarge" to HmType.heroValue,
        "displayMedium" to HmType.heroValue,
        "displaySmall" to HmType.heroValue.copy(fontSize = 36.sp),
        "headlineLarge" to HmType.title,
        "headlineMedium" to HmType.cardValue,
        "headlineSmall" to HmType.headlineSmall,
        "titleLarge" to HmType.titleLarge,
        "titleMedium" to HmType.titleMedium,
        "titleSmall" to HmType.titleSmall,
        "bodyLarge" to HmType.body,
        "bodyMedium" to HmType.caption,
        "bodySmall" to HmType.bodySmall,
        "labelLarge" to HmType.buttonLabel,
        "labelMedium" to HmType.unit,
        "labelSmall" to HmType.cardLabel,
    )

/**
 * DESIGN §14.2, role by role: the baseline style with the table's emphasized weight. Where both
 * weights are Bold the two are the same object, which is what the serif roles say out loud.
 */
internal fun expectedEmphasizedTypography(): Map<String, TextStyle> =
    linkedMapOf(
        "displayLarge" to HmType.heroValue,
        "displayMedium" to HmType.heroValue,
        "displaySmall" to HmType.heroValue.copy(fontSize = 36.sp),
        "headlineLarge" to HmType.title,
        "headlineMedium" to HmType.cardValue,
        "headlineSmall" to HmType.headlineSmall.copy(fontWeight = FontWeight.Bold),
        "titleLarge" to HmType.titleLarge.copy(fontWeight = FontWeight.Bold),
        "titleMedium" to HmType.titleMedium.copy(fontWeight = FontWeight.Bold),
        "titleSmall" to HmType.titleSmall.copy(fontWeight = FontWeight.Bold),
        "bodyLarge" to HmType.body.copy(fontWeight = FontWeight.Medium),
        "bodyMedium" to HmType.caption.copy(fontWeight = FontWeight.Medium),
        "bodySmall" to HmType.bodySmall.copy(fontWeight = FontWeight.Medium),
        "labelLarge" to HmType.buttonLabel.copy(fontWeight = FontWeight.Bold),
        "labelMedium" to HmType.unit.copy(fontWeight = FontWeight.Bold),
        "labelSmall" to HmType.cardLabel,
    )

/** The fifteen emphasized roles, in the order Material declares them. */
internal fun emphasizedTypographyRoles(typography: androidx.compose.material3.Typography): Map<String, TextStyle> =
    linkedMapOf(
        "displayLarge" to typography.displayLargeEmphasized,
        "displayMedium" to typography.displayMediumEmphasized,
        "displaySmall" to typography.displaySmallEmphasized,
        "headlineLarge" to typography.headlineLargeEmphasized,
        "headlineMedium" to typography.headlineMediumEmphasized,
        "headlineSmall" to typography.headlineSmallEmphasized,
        "titleLarge" to typography.titleLargeEmphasized,
        "titleMedium" to typography.titleMediumEmphasized,
        "titleSmall" to typography.titleSmallEmphasized,
        "bodyLarge" to typography.bodyLargeEmphasized,
        "bodyMedium" to typography.bodyMediumEmphasized,
        "bodySmall" to typography.bodySmallEmphasized,
        "labelLarge" to typography.labelLargeEmphasized,
        "labelMedium" to typography.labelMediumEmphasized,
        "labelSmall" to typography.labelSmallEmphasized,
    )

/** The fifteen type roles, in the order Material declares them. */
internal fun typographyRoles(typography: androidx.compose.material3.Typography): Map<String, TextStyle> =
    linkedMapOf(
        "displayLarge" to typography.displayLarge,
        "displayMedium" to typography.displayMedium,
        "displaySmall" to typography.displaySmall,
        "headlineLarge" to typography.headlineLarge,
        "headlineMedium" to typography.headlineMedium,
        "headlineSmall" to typography.headlineSmall,
        "titleLarge" to typography.titleLarge,
        "titleMedium" to typography.titleMedium,
        "titleSmall" to typography.titleSmall,
        "bodyLarge" to typography.bodyLarge,
        "bodyMedium" to typography.bodyMedium,
        "bodySmall" to typography.bodySmall,
        "labelLarge" to typography.labelLarge,
        "labelMedium" to typography.labelMedium,
        "labelSmall" to typography.labelSmall,
    )

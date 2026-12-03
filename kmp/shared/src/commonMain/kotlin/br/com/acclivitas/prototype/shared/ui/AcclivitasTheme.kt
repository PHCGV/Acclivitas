package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import br.com.acclivitas.prototype.shared.media.*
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.acclivitas.prototype.shared.presentation.LivaVariant
import br.com.acclivitas.prototype.shared.resources.Res
import br.com.acclivitas.prototype.shared.resources.bricolage_display
import br.com.acclivitas.prototype.shared.resources.bricolage_medium
import br.com.acclivitas.prototype.shared.resources.source_bold
import br.com.acclivitas.prototype.shared.resources.source_regular
import br.com.acclivitas.prototype.shared.resources.source_semibold
import org.jetbrains.compose.resources.Font

internal val BrandBlue = Color(0xFF2074BA)
internal val BrandRed = Color(0xFFEE1D23)
internal val PureWhite = Color(0xFFFFFFFF)

internal object AcclivitasDimens {
    val PageSpace = 18.dp
    val SectionGap = 12.dp
    val CardRadius = 21.dp
    val ControlRadius = 20.dp
    val MinTouchTarget = 48.dp
    val HomeFeatureMinHeight = 190.dp
    val NavBarMinHeight = 56.dp
    val CardShape = RoundedCornerShape(CardRadius)
    val ButtonShape = RoundedCornerShape(ControlRadius)
    val SmallShape = RoundedCornerShape(14.dp)
}

@Immutable
internal data class AcclivitasTokens(
    val isDark: Boolean,
    val paper: Color,
    val surface: Color,
    val soft: Color,
    val ink: Color,
    val muted: Color,
    val line: Color,
    val accent: Color,
    val onAccent: Color,
    val studyBlue: Color,
    val studyOnBlue: Color,
    val studyBlueSoft: Color,
    val heroStart: Color,
    val heroEnd: Color,
    val heroText: Color,
    val heroSoft: Color,
    val good: Color,
    val goodBg: Color,
    val error: Color,
    val errorBg: Color,
    val reward: Color,
    val rewardBg: Color,
    val pieSocial: Color,
    val avatarDiscBg: Color,
)

private val LightTokens = AcclivitasTokens(
    isDark = false,
    paper = Color(0xFFF4F8FC),
    surface = PureWhite,
    soft = Color(0xFFE8F2FB),
    ink = Color(0xFF152E49),
    muted = Color(0xFF4D657E),
    line = Color(0xFFCBDCE8),
    accent = Color(0xFF17649F),
    onAccent = PureWhite,
    studyBlue = BrandBlue,
    studyOnBlue = PureWhite,
    studyBlueSoft = Color(0xFFE0EFFB),
    heroStart = Color(0xFF143B68),
    heroEnd = Color(0xFF1A6096),
    heroText = Color(0xFFF1F8FF),
    heroSoft = Color(0xFFCFE6FB),
    good = Color(0xFF146749),
    goodBg = Color(0xFFE5F7EE),
    error = Color(0xFF942C31),
    errorBg = Color(0xFFFCEAE9),
    reward = Color(0xFF795000),
    rewardBg = Color(0xFFFFF0CB),
    pieSocial = Color(0xFF7C93AA),
    avatarDiscBg = Color(0xFFD6EAFF),
)

private val DarkTokens = AcclivitasTokens(
    isDark = true,
    paper = Color(0xFF12151C),
    surface = Color(0xFF202632),
    soft = Color(0xFF2A3547),
    ink = Color(0xFFF2F5FA),
    muted = Color(0xFFB5BFCE),
    line = Color(0xFF627086),
    accent = Color(0xFF82BEFF),
    onAccent = Color(0xFF091E35),
    studyBlue = Color(0xFF171D27),
    studyOnBlue = Color(0xFFF1F8FF),
    studyBlueSoft = Color(0xFFD6EDFF),
    heroStart = Color(0xFF202632),
    heroEnd = Color(0xFF2A3547),
    heroText = PureWhite,
    heroSoft = Color(0xFFD6EDFF),
    good = Color(0xFF99E5C1),
    goodBg = Color(0xFF133D32),
    error = Color(0xFFFFADAB),
    errorBg = Color(0xFF4A242C),
    reward = Color(0xFFFFDB85),
    rewardBg = Color(0xFF49371F),
    pieSocial = Color(0xFF607891),
    avatarDiscBg = Color(0xFFD6EAFF),
)

internal val LocalAcclivitasTokens = staticCompositionLocalOf { LightTokens }
internal val LocalLivaVariant = staticCompositionLocalOf { LivaVariant.THREE_D }

private fun AcclivitasTokens.toLightColorScheme() = lightColorScheme(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = soft,
    onPrimaryContainer = ink,
    secondary = accent,
    onSecondary = onAccent,
    secondaryContainer = soft,
    onSecondaryContainer = ink,
    tertiary = good,
    onTertiary = PureWhite,
    tertiaryContainer = goodBg,
    onTertiaryContainer = good,
    background = paper,
    onBackground = ink,
    surface = surface,
    onSurface = ink,
    surfaceVariant = soft,
    onSurfaceVariant = muted,
    outline = muted,
    outlineVariant = line,
    error = error,
    onError = PureWhite,
    errorContainer = errorBg,
    onErrorContainer = error,
)

private fun AcclivitasTokens.toDarkColorScheme() = darkColorScheme(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = soft,
    onPrimaryContainer = ink,
    secondary = accent,
    onSecondary = onAccent,
    secondaryContainer = soft,
    onSecondaryContainer = ink,
    tertiary = good,
    onTertiary = Color(0xFF0A2A1E),
    tertiaryContainer = goodBg,
    onTertiaryContainer = good,
    background = paper,
    onBackground = ink,
    surface = surface,
    onSurface = ink,
    surfaceVariant = soft,
    onSurfaceVariant = muted,
    outline = muted,
    outlineVariant = line,
    error = error,
    onError = Color(0xFF4A1016),
    errorContainer = errorBg,
    onErrorContainer = error,
)

@Composable
internal fun AcclivitasTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    livaVariant: LivaVariant = LivaVariant.THREE_D,
    speechGateway: SpeechGateway = UnavailableSpeechGateway,
    ttsGateway: TtsGateway = UnavailableTtsGateway,
    requestMicrophonePermission: (() -> Unit)? = null,
    voicePermissionRevision: Int = 0,
    localMedia: LocalMediaGateway = UnavailableLocalMediaGateway,
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) DarkTokens else LightTokens
    val colorScheme = if (darkTheme) DarkTokens.toDarkColorScheme() else LightTokens.toLightColorScheme()

    val displayFont = FontFamily(
        Font(Res.font.bricolage_medium, FontWeight(600)),
        Font(Res.font.bricolage_display, FontWeight(775)),
    )
    val bodyFont = FontFamily(
        Font(Res.font.source_regular, FontWeight(400)),
        Font(Res.font.source_semibold, FontWeight(650)),
        Font(Res.font.source_bold, FontWeight(750)),
    )
    val baseBody = TextStyle(
        fontFamily = bodyFont,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight(400),
    )

    val typography = Typography(
        displayLarge = baseBody.copy(
            fontFamily = displayFont,
            fontSize = 54.sp,
            lineHeight = 56.sp,
            fontWeight = FontWeight(775),
            letterSpacing = (-1.8).sp,
            fontFeatureSettings = "tnum",
        ),
        displayMedium = baseBody.copy(
            fontFamily = displayFont,
            fontSize = 50.sp,
            lineHeight = 52.sp,
            fontWeight = FontWeight(775),
            letterSpacing = (-1.8).sp,
            fontFeatureSettings = "tnum",
        ),
        displaySmall = baseBody.copy(
            fontFamily = displayFont,
            fontSize = 40.sp,
            lineHeight = 42.sp,
            fontWeight = FontWeight(775),
            letterSpacing = (-1.2).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineLarge = baseBody.copy(
            fontFamily = displayFont,
            fontSize = 32.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight(775),
            letterSpacing = (-1.2).sp,
        ),
        headlineMedium = baseBody.copy(
            fontFamily = displayFont,
            fontSize = 22.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight(775),
            letterSpacing = (-0.5).sp,
        ),
        titleLarge = baseBody.copy(
            fontFamily = displayFont,
            fontSize = 20.sp,
            lineHeight = 24.sp,
            fontWeight = FontWeight(600),
            letterSpacing = (-0.3).sp,
        ),
        titleMedium = baseBody.copy(
            fontSize = 16.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight(650),
        ),
        bodyLarge = baseBody,
        bodyMedium = baseBody.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight(400)),
        bodySmall = baseBody.copy(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight(400)),
        labelLarge = baseBody.copy(fontSize = 16.sp, lineHeight = 20.sp, fontWeight = FontWeight(750)),
        labelMedium = baseBody.copy(fontSize = 14.sp, lineHeight = 19.sp, fontWeight = FontWeight(650)),
        labelSmall = baseBody.copy(fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight(650)),
    )

    val shapes = Shapes(
        small = AcclivitasDimens.SmallShape,
        medium = AcclivitasDimens.ButtonShape,
        large = AcclivitasDimens.CardShape,
    )

    CompositionLocalProvider(
        LocalAcclivitasTokens provides tokens,
        LocalLivaVariant provides livaVariant,
        LocalContentColor provides tokens.ink,
        LocalSpeechGateway provides speechGateway,
        LocalTtsGateway provides ttsGateway,
        LocalStudyMedia provides localMedia,
        LocalVoiceActions provides VoiceActions(requestMicrophonePermission, voicePermissionRevision),
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

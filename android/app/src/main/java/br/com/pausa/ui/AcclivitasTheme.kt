package br.com.pausa.ui

import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.pausa.R

internal val BrandBlue = Color(0xFF2074BA)
internal val Red = Color(0xFFEE1D23)
internal val Ink: Color @Composable get() = MaterialTheme.colorScheme.onSurface
internal val Blue: Color @Composable get() = MaterialTheme.colorScheme.primary
internal val Paper: Color @Composable get() = MaterialTheme.colorScheme.background
internal val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
internal val Teal: Color @Composable get() = MaterialTheme.colorScheme.tertiary
internal val BlueSoft: Color @Composable get() = MaterialTheme.colorScheme.primaryContainer
internal val SuccessSoft: Color @Composable get() = MaterialTheme.colorScheme.tertiaryContainer
internal val ErrorSoft: Color @Composable get() = MaterialTheme.colorScheme.errorContainer
internal val ErrorInk: Color @Composable get() = MaterialTheme.colorScheme.error

internal fun acclivitasColors(dark: Boolean): ColorScheme = if(dark) darkColorScheme(
    primary=Color(0xFF91CAFF),onPrimary=Color(0xFF073354),primaryContainer=Color(0xFF153C58),onPrimaryContainer=Color(0xFFD1E9FF),
    secondary=Color(0xFF91CAFF),onSecondary=Color(0xFF073354),secondaryContainer=Color(0xFF153C58),onSecondaryContainer=Color(0xFFD1E9FF),
    tertiary=Color(0xFF8BDCB4),tertiaryContainer=Color(0xFF163F31),onTertiaryContainer=Color(0xFFB1F3CE),
    background=Color(0xFF101820),onBackground=Color(0xFFE5EEF5),surface=Color(0xFF1A2631),onSurface=Color(0xFFE5EEF5),
    surfaceContainerHigh=Color(0xFF1A2631),surfaceContainerHighest=Color(0xFF253744),surfaceContainer=Color(0xFF1A2631),surfaceContainerLow=Color(0xFF101820),
    surfaceVariant=Color(0xFF253744),onSurfaceVariant=Color(0xFFB7C9D7),outline=Color(0xFF91A6B5),outlineVariant=Color(0xFF465C6C),
    error=Color(0xFFFFB4B9),errorContainer=Color(0xFF521F2A),onErrorContainer=Color(0xFFFFDADC))
else lightColorScheme(primary=BrandBlue,onPrimary=Color.White,primaryContainer=Color(0xFFF0F7FC),onPrimaryContainer=Color(0xFF195F99),
    secondary=BrandBlue,onSecondary=Color.White,secondaryContainer=Color(0xFFF0F7FC),onSecondaryContainer=Color(0xFF195F99),
    tertiary=Color(0xFF156647),tertiaryContainer=Color(0xFFE8F4ED),onTertiaryContainer=Color(0xFF156647),
    background=Color(0xFFF4F7FA),onBackground=Color(0xFF182B3A),surface=Color.White,onSurface=Color(0xFF182B3A),
    surfaceContainerHigh=Color.White,surfaceContainerHighest=Color(0xFFEAF3FA),surfaceContainer=Color(0xFFF4F7FA),surfaceContainerLow=Color(0xFFF4F7FA),
    surfaceVariant=Color(0xFFEAF3FA),onSurfaceVariant=Color(0xFF526778),outline=Color(0xFF7B8B99),outlineVariant=Color(0xFFC5D1DC),
    error=Color(0xFFA61B2B),errorContainer=Color(0xFFFFF0EF),onErrorContainer=Color(0xFFA61B2B))

@OptIn(ExperimentalTextApi::class)
internal val DisplayFont = FontFamily(
    Font(R.font.bricolage,FontWeight.SemiBold,variationSettings=FontVariation.Settings(FontVariation.weight(650),FontVariation.Setting("opsz",24f))),
    Font(R.font.bricolage,FontWeight.Bold,variationSettings=FontVariation.Settings(FontVariation.weight(720),FontVariation.Setting("opsz",32f))))
@OptIn(ExperimentalTextApi::class)
internal val BodyFont = FontFamily(listOf(400,500,600,700).map { weight ->
    Font(R.font.source_sans,FontWeight(weight),variationSettings=FontVariation.Settings(FontVariation.weight(weight)))
})
internal val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable internal fun AcclivitasTheme(reduceMotion: Boolean = false, themeMode: String = "SYSTEM", soundEffects: Boolean = true, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val systemDark=androidx.compose.foundation.isSystemInDarkTheme()
    val dark=when(themeMode) {"DARK"->true;"LIGHT"->false;else->systemDark}
    val sounds=remember(context) {UiSounds(context)}
    DisposableEffect(sounds) {onDispose {sounds.close()}}
    SideEffect {
        sounds.enabled=soundEffects
        (context as? android.app.Activity)?.let { activity ->
            androidx.core.view.WindowCompat.getInsetsController(activity.window,activity.window.decorView).apply {
                isAppearanceLightStatusBars=!dark;isAppearanceLightNavigationBars=!dark
            }
        }
    }
    fun animationsDisabled() = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    var systemReduced by remember { mutableStateOf(animationsDisabled()) }
    DisposableEffect(context) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { systemReduced = animationsDisabled() }
        }
        context.contentResolver.registerContentObserver(Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false, observer)
        onDispose { context.contentResolver.unregisterContentObserver(observer) }
    }
    val body = TextStyle(fontFamily = BodyFont, fontSize = 17.sp, lineHeight = 25.sp)
    CompositionLocalProvider(LocalReducedMotion provides (reduceMotion || systemReduced),LocalUiSounds provides sounds) {
        MaterialTheme(
            colorScheme = acclivitasColors(dark),
            typography = Typography(
                displaySmall = body.copy(fontFamily = DisplayFont, fontSize = 40.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold),
                headlineLarge = body.copy(fontFamily = DisplayFont, fontSize = 32.sp, lineHeight = 37.sp, fontWeight = FontWeight.Bold),
                headlineMedium = body.copy(fontFamily = DisplayFont, fontSize = 27.sp, lineHeight = 33.sp, fontWeight = FontWeight.SemiBold),
                titleLarge = body.copy(fontFamily = DisplayFont, fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.SemiBold),
                titleMedium = body.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                bodyLarge = body, bodyMedium = body.copy(fontSize = 16.sp, lineHeight = 23.sp),
                bodySmall = body.copy(fontSize = 14.sp, lineHeight = 20.sp),
                labelLarge = body.copy(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold),
                labelMedium = body.copy(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold),
                labelSmall = body.copy(fontSize = 14.sp, lineHeight = 18.sp)),
            shapes = Shapes(small = RoundedCornerShape(14.dp), medium = RoundedCornerShape(22.dp), large = RoundedCornerShape(32.dp)),
            content = content)
    }
}

internal enum class LivaExpression(val asset: Int, val duration: Int) {
    WAVE(R.drawable.liva_wave, 620), GUIDE(R.drawable.liva_guide, 420), THINK(R.drawable.liva_think, 560),
    LISTEN(R.drawable.liva_listen, 600), SPEAK(R.drawable.liva_speak, 480), FOCUS(R.drawable.liva_focus, 360),
    CELEBRATE(R.drawable.liva_celebrate, 560), CORRECT(R.drawable.liva_correct, 360), ERROR(R.drawable.liva_error, 400),
    IDENTITY(R.drawable.liva, 0)
}

@Composable internal fun Liva(expression: LivaExpression, modifier: Modifier = Modifier,
    eventKey: String = expression.name, animate: Boolean = true) {
    val reduced = LocalReducedMotion.current
    val progress = remember { Animatable(1f) }
    var played by rememberSaveable(eventKey) { mutableStateOf(false) }
    LaunchedEffect(eventKey, reduced, animate) {
        if (!animate || reduced || played || expression.duration == 0) { progress.snapTo(1f); return@LaunchedEffect }
        played = true
        progress.snapTo(0f)
        progress.animateTo(1f, keyframes { durationMillis = expression.duration })
    }
    val t = progress.value
    val wave = kotlin.math.sin(t * Math.PI * 2).toFloat() * (1f - t)
    Image(painterResource(expression.asset), contentDescription = null,
        modifier = modifier.size(112.dp).graphicsLayer {
            rotationZ = when(expression) {
                LivaExpression.WAVE -> wave * 14f
                LivaExpression.ERROR -> wave * 11f
                LivaExpression.THINK, LivaExpression.LISTEN -> wave * 6f
                else -> 0f
            }
            translationY = when(expression) {
                LivaExpression.CELEBRATE -> -kotlin.math.sin(t * Math.PI).toFloat() * 14.dp.toPx()
                LivaExpression.GUIDE -> wave * 7.dp.toPx()
                LivaExpression.FOCUS -> (1f-t) * -5.dp.toPx()
                else -> 0f
            }
            val scale = when(expression) {
                LivaExpression.CORRECT -> .9f + t * .1f
                LivaExpression.SPEAK -> 1f + kotlin.math.sin(t * Math.PI * 4).toFloat() * .025f * (1f-t)
                else -> 1f
            }
            scaleX = scale; scaleY = scale
        }.testTag("liva_${expression.name.lowercase()}"))
}

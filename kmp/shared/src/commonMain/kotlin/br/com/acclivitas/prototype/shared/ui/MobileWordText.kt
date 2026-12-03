package br.com.acclivitas.prototype.shared.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.*
import androidx.compose.ui.window.*
import br.com.acclivitas.prototype.shared.data.MobileLessonText

internal data class MobileTooltip(val owner: Any, val key: Int, val title: String?, val meaning: String, val bounds: Rect, val fragment: Int = 0)

internal class MobileTooltipState {
    var active by mutableStateOf<MobileTooltip?>(null)
    private val targets = mutableMapOf<Any, Map<Int, List<Rect>>>()
    fun register(owner: Any, bounds: Map<Int, List<Rect>>, viewport: Rect) {
        targets[owner] = bounds
        val current = active?.takeIf { it.owner == owner } ?: return
        val next = bounds[current.key]?.getOrNull(current.fragment)
        active = if (next == null || !next.overlaps(viewport)) null else current.copy(bounds = next)
    }
    fun remove(owner: Any) { targets.remove(owner); if (active?.owner == owner) active = null }
    fun isTarget(position: Offset) = targets.values.any { words -> words.values.any { fragments -> fragments.any { it.contains(position) } } }
    fun toggle(owner: Any, key: Int, title: String?, meaning: String, fragment: Int = 0) {
        val bounds = targets[owner]?.get(key)?.getOrNull(fragment) ?: return
        active = if (active?.owner == owner && active?.key == key) null else MobileTooltip(owner, key, title, meaning, bounds, fragment)
    }
}
private val LocalMobileTooltips = staticCompositionLocalOf { MobileTooltipState() }

/** Outside touches are consumed before a card, answer option or footer can use the same gesture. */
@Composable
internal fun MobileTooltipHost(state: MobileTooltipState = remember { MobileTooltipState() }, content: @Composable () -> Unit) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    CompositionLocalProvider(LocalMobileTooltips provides state) {
        Box(Modifier.onGloballyPositioned { origin = it.positionInWindow() }.pointerInput(state, origin) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (state.active != null && !state.isTarget(down.position + origin)) {
                    state.active = null
                    down.consume()
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                }
            }
        }) {
            content()
            state.active?.let { tip ->
                val r = tip.bounds.translate(-origin)
                SmallWordBalloon(tip.title, tip.meaning,
                    IntRect(r.left.toInt(), r.top.toInt(), r.right.toInt(), r.bottom.toInt()), onDismiss = { state.active = null })
            }
        }
        SystemBackHandler(enabled = state.active != null, onBack = { state.active = null })
    }
}

private class MobileWordGeometry {
    var layout: TextLayoutResult? = null
    var coordinates: LayoutCoordinates? = null
}

/** Native text plus per-word controls: consultation consumes its tap before a card or option. */
@Composable
internal fun MobileWordText(
    content: MobileLessonText, modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: Color = LocalAcclivitasTokens.current.ink,
    highlightEnglish: Boolean = false, enabled: Boolean = true,
    textAlign: TextAlign? = null, emphasis: IntRange? = null,
    locale: String? = "en-US",
    onConsult: ((br.com.acclivitas.prototype.shared.data.MobileWordSense, (String) -> Unit) -> Unit)? = null,
) {
    val tokens = LocalAcclivitasTokens.current
    val tooltips = LocalMobileTooltips.current
    val consultation by rememberUpdatedState(onConsult)
    val owner = remember(content) { Any() }
    val geometry = remember(content) { MobileWordGeometry() }
    var wordBoxes by remember(content) { mutableStateOf<Map<Int, List<Rect>>>(emptyMap()) }
    var focusedWord by remember(content) { mutableStateOf<Int?>(null) }
    val density = LocalDensity.current
    DisposableEffect(owner) { onDispose { tooltips.remove(owner) } }
    val annotated = remember(content, color, highlightEnglish, tokens.accent, tokens.soft, emphasis, locale) { buildAnnotatedString {
        append(content.text)
        content.words.forEach { word ->
            addStyle(SpanStyle(localeList = locale?.let { LocaleList(it) }, color = if (highlightEnglish) tokens.accent else color,
                fontWeight = if (highlightEnglish) FontWeight.SemiBold else null,
                textDecoration = TextDecoration.Underline), word.start, word.end)

        }
        emphasis?.takeIf { it.first >= 0 && it.last < content.text.length }?.let {
            addStyle(SpanStyle(background = tokens.soft, fontWeight = FontWeight.Bold), it.first, it.last + 1)
        }
    }
    }
    fun registerGeometry() {
        val result = geometry.layout
        val measured = geometry.coordinates
        if (result != null && measured != null && measured.isAttached) {
            val offset = measured.positionInWindow()
            // An authorized lookup disables taps while it commits; keep its measured anchor for the reply.
            val bounds = if (!enabled && onConsult == null) emptyMap() else content.words.associate { word ->
                word.start to wordFragments(result, word.start, word.end).map { it.translate(offset) }
            }
            tooltips.register(owner, bounds, measured.findRootCoordinates().boundsInWindow())
        }
    }
    LaunchedEffect(content, enabled, style) {
        withFrameNanos { }
        registerGeometry()
    }
    Box(modifier) {
        Text(annotated, style = style.copy(fontFamily = curriculumFontFor(content.text) ?: style.fontFamily), color = color, textAlign = textAlign,
            onTextLayout = { result ->
                geometry.layout = result
                wordBoxes = content.words.associate { word ->
                    word.start to wordFragments(result, word.start, word.end)
                }
            },
            modifier = Modifier.onGloballyPositioned { geometry.coordinates = it; registerGeometry() })
        if (enabled) Box(Modifier.matchParentSize()) {
            content.words.forEach { word ->
                wordBoxes[word.start]?.forEachIndexed { fragment, bounds ->
                    val activate = {
                        val reveal: (String) -> Unit = { meaning -> tooltips.toggle(owner, word.start, word.surface, meaning, fragment) }
                        val authorize = consultation
                        if (authorize != null) authorize(word, reveal) else reveal(word.meaning)
                    }
                    val interaction = if (fragment == 0) Modifier.clickable(role = Role.Button,
                        onClickLabel = "Consultar ${word.surface}", onClick = activate)
                        .semantics { contentDescription = "Consultar ${word.surface}" }
                    else Modifier.pointerInput(owner, word.start, fragment) { detectTapGestures { activate() } }.clearAndSetSemantics { }
                    Box(Modifier.absoluteOffset { IntOffset(bounds.left.toInt(), bounds.top.toInt()) }
                        .size(with(density) { bounds.width.toDp() }, with(density) { bounds.height.toDp() })
                        .then(if (focusedWord == word.start) Modifier.border(1.dp, tokens.accent, RoundedCornerShape(3.dp)) else Modifier)
                        .onFocusChanged { if (it.isFocused) focusedWord = word.start else if (focusedWord == word.start) focusedWord = null }
                        .then(interaction))
                }
            }
        }
    }
}

@Composable
internal fun TooltipControl(modifier: Modifier = Modifier, title: String?, meaning: String, content: @Composable (Modifier, () -> Unit) -> Unit) {
    val state = LocalMobileTooltips.current
    val owner = remember { Any() }
    DisposableEffect(owner) { onDispose { state.remove(owner) } }
    content(modifier.onGloballyPositioned { coordinates ->
        state.register(owner, mapOf(0 to listOf(coordinates.boundsInWindow())), coordinates.findRootCoordinates().boundsInWindow())
    }) { state.toggle(owner, 0, title, meaning) }
}

/** Separate line fragments prevent a wrapped expression from covering its neighbours. */
private fun wordFragments(layout: TextLayoutResult, start: Int, end: Int): List<Rect> =
    (start until end).groupBy { layout.getLineForOffset(it) }.values.map { offsets ->
        val boxes = offsets.map { layout.getBoundingBox(it) }
        Rect(boxes.minOf { it.left }, boxes.minOf { it.top }, boxes.maxOf { it.right }, boxes.maxOf { it.bottom })
    }

@Composable
internal fun SmallWordBalloon(title: String?, meaning: String, anchor: IntRect? = null, onDismiss: () -> Unit) {
    val position = remember(anchor) { object : PopupPositionProvider {
        override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
            val left = anchorBounds.left + (anchor?.left ?: 0)
            val top = anchorBounds.top + (anchor?.top ?: 0)
            val bottom = anchorBounds.top + (anchor?.bottom ?: anchorBounds.height)
            val x = (left - popupContentSize.width / 3).coerceIn(8, (windowSize.width - popupContentSize.width - 8).coerceAtLeast(8))
            val below = bottom + 10
            val y = if (below + popupContentSize.height <= windowSize.height - 8) below else top - popupContentSize.height - 10
            return IntOffset(x, y.coerceIn(8, (windowSize.height - popupContentSize.height - 8).coerceAtLeast(8)))
        }
    } }
    Popup(popupPositionProvider = position, onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false, dismissOnClickOutside = false, dismissOnBackPress = false)) {
        val tokens = LocalAcclivitasTokens.current
        Surface(color = tokens.ink, contentColor = tokens.paper, shadowElevation = 6.dp,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.widthIn(max = 250.dp).semantics {
                paneTitle = "Significado"
                liveRegion = LiveRegionMode.Polite
            }) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                title?.let { Text(it, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
                Text(meaning, style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

package to.wim.quicksettings.ui.theme

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

// Design kit for this app: how things change. Android's "Remove animations" (and this app's own
// Animations setting) switches all of it off: Compose follows the phone's animator duration scale.

/**
 * A main page (the enum's first value) and its child pages, changing with Material's shared-axis
 * transition. With the back gesture the child page follows the finger and shrinks, with the main
 * page behind it; letting go early puts it back. A page keeps its place in the list while another
 * one shows.
 */
@Composable
fun <T : Enum<T>> Pages(
    page: T,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val pages = remember { SeekableTransitionState(page) }
    val home = remember(page) { page.declaringJavaClass.enumConstants!!.first() }
    val kept = rememberSaveableStateHolder()
    val scope = rememberCoroutineScope()
    val latest by rememberUpdatedState(page)
    var dragging by remember { mutableStateOf(false) }
    // Putting the page back after a gesture that was let go early.
    val settling = remember { mutableStateOf<Job?>(null) }
    LaunchedEffect(page) {
        settling.value?.cancel()
        pages.animateTo(page)
        dragging = false
    }
    PredictiveBackHandler(enabled = page != home) { gesture ->
        settling.value?.cancel()
        try {
            gesture.collect {
                dragging = true
                pages.seekTo(it.progress * DragPart, home)
            }
            onBack()
        } catch (cancelled: CancellationException) {
            // The Back button was used meanwhile: that change is already on its way.
            if (latest != page) throw cancelled
            // Run the drag backwards. Animating to the page itself would bring it in as a new one, over the old.
            settling.value =
                scope.launch {
                    coroutineScope {
                        animate(pages.fraction, 0f) { fraction, _ -> launch { pages.seekTo(fraction.coerceIn(0f, 1f), home) } }
                    }
                    pages.snapTo(page)
                    dragging = false
                }
            throw cancelled
        }
    }
    rememberTransition(pages, label = "page").AnimatedContent(
        modifier = modifier,
        transitionSpec = { if (dragging) dragBack() else sharedAxis(forward = targetState > initialState) },
    ) { shown ->
        val scrim = MaterialTheme.colorScheme.scrim
        // Lifts together with the fade of the page that leaves.
        val dim by transition.animateFloat({ tween(FadeOutMillis, delayMillis = FadeInMillis) }, label = "scrim") {
            if (it == EnterExitState.Visible) 0f else ScrimAlpha
        }
        val look =
            when {
                !dragging -> Modifier
                // The pages have the same colour: the scrim keeps them apart.
                shown == home -> Modifier.drawWithContent {
                    drawContent()
                    drawRect(scrim, alpha = dim)
                }
                else -> Modifier.clip(MaterialTheme.shapes.extraLarge)
            }
        Box(look) { kept.SaveableStateProvider(shown) { content(shown) } }
    }
}

/** The page on top shrinks and moves aside; it only fades once the finger lets go. */
private fun dragBack(): ContentTransform =
    ContentTransform(
        EnterTransition.None,
        scaleOut(tween(SlideMillis, easing = LinearEasing), targetScale = 0.85f) +
            slideOutHorizontally(tween(SlideMillis, easing = LinearEasing)) { it / SlidePart } +
            fadeOut(tween(FadeOutMillis, delayMillis = FadeInMillis)),
        targetContentZIndex = -1f,
        sizeTransform = null,
    )

/** Material's shared axis X: the new page slides in a little from the side it comes from while the old one fades. */
fun sharedAxis(forward: Boolean): ContentTransform {
    val sign = if (forward) 1 else -1
    return ContentTransform(
        slideInHorizontally(tween(SlideMillis)) { sign * it / SlidePart } + fadeIn(tween(FadeInMillis, delayMillis = FadeOutMillis)),
        slideOutHorizontally(tween(SlideMillis)) { -sign * it / SlidePart } + fadeOut(tween(FadeOutMillis)),
        sizeTransform = SizeTransform(clip = false),
    )
}

/** One icon taking another's place: it grows in as the old one shrinks away. */
fun iconSwap(): ContentTransform = (scaleIn() + fadeIn()).togetherWith(scaleOut() + fadeOut())

/** A container's colour that follows a state (a tile lighting up), in the theme's motion. */
@Composable
fun animateColor(color: Color): State<Color> = animateColorAsState(color, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "color")

private const val SlideMillis = 300
private const val FadeOutMillis = 90
private const val FadeInMillis = SlideMillis - FadeOutMillis

/** How far the back gesture drags the transition along; the fade comes after it. */
private const val DragPart = 0.6f

private const val ScrimAlpha = 0.2f

/** The slide is a twelfth of the width, about 30dp on a phone. */
private const val SlidePart = 12

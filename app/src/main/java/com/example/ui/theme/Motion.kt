package com.example.ui.theme

import android.content.Context
import android.database.ContentObserver
import android.graphics.drawable.ColorDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.example.R
import kotlinx.coroutines.delay

val LocalAnimationsEnabled = compositionLocalOf { true }

/**
 * Instant [MotionScheme] used automatically when system Animator Duration Scale is 0.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object InstantMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = snap()
    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = snap()
}

object TraceMotion {
    val EmphasizedEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val EmphasizedDecelerateEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    val EmphasizedAccelerateEasing = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    val StandardEasing = CubicBezierEasing(0.2f, 0.0f, 0.0f, 1.0f)
    val StandardDecelerateEasing = LinearOutSlowInEasing
    val StandardAccelerateEasing = FastOutLinearInEasing

    const val DURATION_QUICK = 150
    const val DURATION_PILL = 200
    const val DURATION_MEDIUM = 250
    const val DURATION_SHARED_AXIS = 300
    const val DURATION_CONTAINER_TRANSFORM = 350
    const val DURATION_COUNTDOWN_IN = 400
    const val MORPH_TAP_HOLD_MS = 120L

    fun duration(baseMs: Int, animationsEnabled: Boolean): Int =
        if (animationsEnabled) baseMs else 0
}

fun Context.areSystemAnimationsEnabled(): Boolean {
    return runCatching {
        Settings.Global.getFloat(
            contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) > 0f
    }.getOrDefault(true)
}

/**
 * Live observer for Settings.Global.ANIMATOR_DURATION_SCALE so toggling animations
 * in Developer Options takes effect immediately without restarting the app.
 */
@Composable
fun observeSystemAnimationsEnabled(): Boolean {
    val context = LocalContext.current
    var enabled by remember(context) { mutableStateOf(context.areSystemAnimationsEnabled()) }

    DisposableEffect(context) {
        val resolver = context.contentResolver
        val uri = Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE)
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                enabled = context.areSystemAnimationsEnabled()
            }
        }
        runCatching {
            resolver.registerContentObserver(uri, false, observer)
        }
        onDispose {
            runCatching {
                resolver.unregisterContentObserver(observer)
            }
        }
    }
    return enabled
}

@Composable
fun rememberAnimationsEnabled(): Boolean = LocalAnimationsEnabled.current

/**
 * Returns true while [interactionSource] is pressed and holds briefly after release so even
 * very quick taps visibly trigger corner-shape morphing and expressive spring rebound.
 */
@Composable
fun rememberExpressiveMorphed(
    interactionSource: InteractionSource,
    enabled: Boolean = true
): Boolean {
    val animationsEnabled = rememberAnimationsEnabled()
    val isPressed by interactionSource.collectIsPressedAsState()
    var holdActive by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed, enabled, animationsEnabled) {
        if (!enabled || !animationsEnabled) {
            holdActive = false
        } else if (isPressed) {
            holdActive = true
        } else if (holdActive) {
            delay(TraceMotion.MORPH_TAP_HOLD_MS)
            holdActive = false
        }
    }

    return enabled && animationsEnabled && (isPressed || holdActive)
}

/**
 * Spring-animated corner radius for press/selection shape morphing using MaterialTheme.motionScheme.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberMorphingCornerRadius(
    selected: Boolean,
    pressed: Boolean = false,
    defaultRadius: Dp = 24.dp,
    selectedRadius: Dp = 18.dp,
    pressedRadius: Dp = 12.dp
): Dp {
    val target = when {
        pressed -> pressedRadius
        selected -> selectedRadius
        else -> defaultRadius
    }
    val corner by animateDpAsState(
        targetValue = target,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "morph_corner_radius"
    )
    return corner
}

/**
 * Spring-animated per-corner [RoundedCornerShape] that visibly morphs on press/click
 * using [MaterialTheme.motionScheme.fastSpatialSpec].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun rememberMorphingCornerShape(
    topStart: Dp,
    topEnd: Dp,
    bottomStart: Dp,
    bottomEnd: Dp,
    pressed: Boolean,
    pressedTopStart: Dp = 12.dp,
    pressedTopEnd: Dp = 12.dp,
    pressedBottomStart: Dp = 12.dp,
    pressedBottomEnd: Dp = 12.dp
): RoundedCornerShape {
    val spatialSpec = MaterialTheme.motionScheme.fastSpatialSpec<Dp>()
    val animTopStart by animateDpAsState(
        targetValue = if (pressed) pressedTopStart else topStart,
        animationSpec = spatialSpec,
        label = "morph_ts"
    )
    val animTopEnd by animateDpAsState(
        targetValue = if (pressed) pressedTopEnd else topEnd,
        animationSpec = spatialSpec,
        label = "morph_te"
    )
    val animBottomStart by animateDpAsState(
        targetValue = if (pressed) pressedBottomStart else bottomStart,
        animationSpec = spatialSpec,
        label = "morph_bs"
    )
    val animBottomEnd by animateDpAsState(
        targetValue = if (pressed) pressedBottomEnd else bottomEnd,
        animationSpec = spatialSpec,
        label = "morph_be"
    )
    return RoundedCornerShape(
        topStart = animTopStart,
        topEnd = animTopEnd,
        bottomStart = animBottomStart,
        bottomEnd = animBottomEnd
    )
}

/**
 * Grouped-list row shape that morphs its corners with expressive spring motion on press/click.
 * Items inside a multi-row group spring toward pill corners (28.dp); standalone rows compress to 12.dp.
 */
@Composable
fun rememberGroupedMorphingShape(
    index: Int,
    count: Int,
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 6.dp,
    pressedGroupRadius: Dp = 28.dp,
    pressedSingleRadius: Dp = 12.dp
): RoundedCornerShape {
    val isMorphed = rememberExpressiveMorphed(interactionSource, enabled = enabled)
    val restingTop = if (count <= 1 || index == 0) outerRadius else innerRadius
    val restingBottom = if (count <= 1 || index == count - 1) outerRadius else innerRadius
    val pressedTarget = if (count <= 1) pressedSingleRadius else pressedGroupRadius
    return rememberMorphingCornerShape(
        topStart = restingTop,
        topEnd = restingTop,
        bottomStart = restingBottom,
        bottomEnd = restingBottom,
        pressed = isMorphed,
        pressedTopStart = pressedTarget,
        pressedTopEnd = pressedTarget,
        pressedBottomStart = pressedTarget,
        pressedBottomEnd = pressedTarget
    )
}

/**
 * Compact Expressive Switch with Check icon when checked and Close icon when unchecked.
 */
@Composable
fun ExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        thumbContent = {
            Icon(
                imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                contentDescription = null,
                modifier = Modifier.size(SwitchDefaults.IconSize)
            )
        },
        colors = SwitchDefaults.colors(
            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
            checkedTrackColor = MaterialTheme.colorScheme.primary,
            checkedIconColor = MaterialTheme.colorScheme.primary,
            uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            uncheckedBorderColor = MaterialTheme.colorScheme.outline,
            uncheckedIconColor = MaterialTheme.colorScheme.surfaceContainerHighest
        )
    )
}

/**
 * LoadingIndicator for short waits; renders a static progress indicator when animations are disabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveLoadingIndicator(
    modifier: Modifier = Modifier
) {
    val animationsEnabled = rememberAnimationsEnabled()
    if (animationsEnabled) {
        LoadingIndicator(
            modifier = modifier,
            color = MaterialTheme.colorScheme.primary
        )
    } else {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = modifier.size(20.dp)
        )
    }
}

/**
 * LinearWavyProgressIndicator for longer tasks; falls back to static LinearProgressIndicator when disabled.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveWavyLinearProgress(
    modifier: Modifier = Modifier,
    progress: Float? = null
) {
    val animationsEnabled = rememberAnimationsEnabled()
    if (animationsEnabled) {
        if (progress != null) {
            LinearWavyProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = modifier
            )
        } else {
            LinearWavyProgressIndicator(modifier = modifier)
        }
    } else {
        if (progress != null) {
            LinearProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = modifier
            )
        } else {
            LinearProgressIndicator(
                progress = { 0.5f },
                modifier = modifier
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.pressScale(
    interactionSource: InteractionSource,
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val isMorphed = rememberExpressiveMorphed(interactionSource, enabled = enabled)
    val scale by animateFloatAsState(
        targetValue = if (isMorphed) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "press_scale"
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
fun Modifier.tapPressScale(
    enabled: Boolean = true,
    pressedScale: Float = 0.96f
): Modifier = composed {
    val animationsEnabled = rememberAnimationsEnabled()
    var isPressed by remember { mutableStateOf(false) }
    var holdActive by remember { mutableStateOf(false) }

    LaunchedEffect(isPressed, enabled, animationsEnabled) {
        if (!enabled || !animationsEnabled) {
            holdActive = false
        } else if (isPressed) {
            holdActive = true
        } else if (holdActive) {
            delay(TraceMotion.MORPH_TAP_HOLD_MS)
            holdActive = false
        }
    }

    val isMorphed = enabled && animationsEnabled && (isPressed || holdActive)
    val scale by animateFloatAsState(
        targetValue = if (isMorphed) pressedScale else 1f,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "tap_press_scale"
    )
    this
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val anyPressed = event.changes.any { it.pressed }
                    if (isPressed != anyPressed) {
                        isPressed = anyPressed
                    }
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

fun Modifier.sliderLabelTransition(
    interactionSource: InteractionSource
): Modifier = composed {
    val animationsEnabled = rememberAnimationsEnabled()
    val isDragged by interactionSource.collectIsDraggedAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = isDragged || isPressed
    val dur = TraceMotion.duration(TraceMotion.DURATION_QUICK, animationsEnabled)
    val alpha by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = dur, easing = TraceMotion.StandardEasing),
        label = "slider_label_alpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (active) 1f else 0.9f,
        animationSpec = tween(durationMillis = dur, easing = TraceMotion.EmphasizedDecelerateEasing),
        label = "slider_label_scale"
    )
    this.graphicsLayer {
        this.alpha = alpha
        this.scaleX = scale
        this.scaleY = scale
    }
}

@Composable
fun SheetDelayedContent(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animationsEnabled = rememberAnimationsEnabled()
    var visible by remember { mutableStateOf(!animationsEnabled) }
    LaunchedEffect(Unit) {
        visible = true
    }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = if (animationsEnabled) {
            tween(
                durationMillis = 200,
                delayMillis = 50,
                easing = TraceMotion.StandardDecelerateEasing
            )
        } else {
            snap()
        },
        label = "sheet_content_fade"
    )
    Box(
        modifier = modifier.graphicsLayer {
            this.alpha = alpha
        }
    ) {
        content()
    }
}

@Composable
fun StaggeredSettingsCardEntrance(
    index: Int,
    playEntrance: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val shouldAnimate = animationsEnabled && playEntrance
    var started by remember { mutableStateOf(!shouldAnimate) }
    LaunchedEffect(Unit) {
        started = true
    }
    val offsetPx = with(LocalDensity.current) { 8.dp.toPx() }
    val delayMs = (index.coerceAtLeast(0) * 35)

    val progress by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = if (shouldAnimate) {
            tween(
                durationMillis = TraceMotion.DURATION_MEDIUM,
                delayMillis = delayMs,
                easing = TraceMotion.EmphasizedDecelerateEasing
            )
        } else {
            snap()
        },
        label = "settings_card_entrance_$index"
    )

    Box(
        modifier = modifier.graphicsLayer {
            alpha = progress
            translationY = (1f - progress) * offsetPx
        }
    ) {
        content()
    }
}

@Composable
fun AnimatedMaterialDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val transitionState = remember { MutableTransitionState(false) }
    transitionState.targetState = visible

    if (visible || transitionState.currentState || !transitionState.isIdle) {
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val view = LocalView.current
            val dialogWindowProvider = view.parent as? DialogWindowProvider

            remember(dialogWindowProvider) {
                dialogWindowProvider?.window?.apply {
                    setWindowAnimations(R.style.Animation_Trace_DialogWindow)
                    setDimAmount(0f)
                    clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                    setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                    setLayout(
                        WindowManager.LayoutParams.MATCH_PARENT,
                        WindowManager.LayoutParams.MATCH_PARENT
                    )
                }
                true
            }
            SideEffect {
                dialogWindowProvider?.window?.apply {
                    setWindowAnimations(R.style.Animation_Trace_DialogWindow)
                    setDimAmount(0f)
                    clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
                }
            }

            val enterDur = TraceMotion.duration(TraceMotion.DURATION_MEDIUM, animationsEnabled)
            val exitDur = TraceMotion.duration(TraceMotion.DURATION_QUICK, animationsEnabled)

            val transition = rememberTransition(transitionState, label = "material_dialog_transition")
            val progress by transition.animateFloat(
                transitionSpec = {
                    if (targetState) {
                        if (animationsEnabled) {
                            tween(
                                durationMillis = enterDur,
                                easing = TraceMotion.EmphasizedDecelerateEasing
                            )
                        } else {
                            snap()
                        }
                    } else {
                        if (animationsEnabled) {
                            tween(
                                durationMillis = exitDur,
                                easing = TraceMotion.StandardAccelerateEasing
                            )
                        } else {
                            snap()
                        }
                    }
                },
                label = "dialog_progress"
            ) { isVisible ->
                if (isVisible) 1f else 0f
            }

            val isOpening = transition.targetState
            val scrimInteractionSource = remember { MutableInteractionSource() }

            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = progress }
                        .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                        .clickable(
                            interactionSource = scrimInteractionSource,
                            indication = null,
                            enabled = visible,
                            onClick = onDismissRequest
                        )
                )

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .graphicsLayer {
                            val scale = if (isOpening) {
                                0.85f + (0.15f * progress)
                            } else {
                                0.95f + (0.05f * progress)
                            }
                            alpha = progress
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin.Center
                        }
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val event = awaitPointerEvent(PointerEventPass.Final)
                                    event.changes.forEach { it.consume() }
                                }
                            }
                        }
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun AnimatedSnackbarContainer(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val animationsEnabled = rememberAnimationsEnabled()
    val dur = TraceMotion.duration(TraceMotion.DURATION_MEDIUM, animationsEnabled)
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = tween(durationMillis = dur, easing = TraceMotion.EmphasizedDecelerateEasing)
        ) + fadeIn(
            animationSpec = tween(durationMillis = dur, easing = TraceMotion.StandardDecelerateEasing)
        ),
        exit = slideOutVertically(
            targetOffsetY = { it / 2 },
            animationSpec = tween(durationMillis = dur, easing = TraceMotion.EmphasizedAccelerateEasing)
        ) + fadeOut(
            animationSpec = tween(durationMillis = dur, easing = TraceMotion.StandardAccelerateEasing)
        ),
        modifier = modifier
    ) {
        content()
    }
}

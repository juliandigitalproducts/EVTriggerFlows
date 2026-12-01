package de.juliandigitalproducts.evtriggerflows.ui.components.car

import android.animation.ValueAnimator
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState

/**
 * Whether endless decorative animations may run right now: the screen is in the foreground (resumed) and
 * animations are on. With animations turned off (developer options or accessibility "Remove animations", animator
 * duration scale 0) everything stands still: an endless frame loop would otherwise keep the UI from ever being idle
 * (UI Automator and Espresso tests wait for that), and nothing is drawn for a screen that isn't visible.
 */
@Composable
fun rememberAmbientMotion(): Boolean {
  val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
  val animatorsOn = remember { ValueAnimator.areAnimatorsEnabled() }
  return animatorsOn && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
}

/**
 * Wall-clock time, updated every frame while [active] is true and [rememberAmbientMotion] allows it (the car's
 * animations). Otherwise it holds the last value, so the car stays still. In Compose UI tests the
 * infinite-animation policy stops the loop as well.
 */
@Composable
fun rememberFrameClock(active: Boolean = true): State<Long> {
  val running = active && rememberAmbientMotion()
  return produceState(System.currentTimeMillis(), running) {
    if (!running) return@produceState
    while (true) withInfiniteAnimationFrameMillis { value = System.currentTimeMillis() }
  }
}

/**
 * An endless back-and-forth value between [from] and [to] for pulses and glows. Stands still at [rest] when
 * [rememberAmbientMotion] says no (animations off, screen in the background), so it never blocks an idle UI.
 */
@Composable
fun rememberAmbientPulse(
  from: Float,
  to: Float,
  durationMs: Int,
  label: String,
  rest: Float = 1f,
  easing: Easing = FastOutSlowInEasing,
  enabled: Boolean = true,
): State<Float> {
  if (!enabled || !rememberAmbientMotion()) return remember(rest) { mutableFloatStateOf(rest) }
  return rememberInfiniteTransition(label = label)
    .animateFloat(from, to, infiniteRepeatable(tween(durationMs, easing = easing), RepeatMode.Reverse), label = label)
}

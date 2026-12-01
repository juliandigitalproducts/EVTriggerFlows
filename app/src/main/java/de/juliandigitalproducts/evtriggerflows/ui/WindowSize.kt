package de.juliandigitalproducts.evtriggerflows.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.DpSize

/** Size of the app's window (split screen and freeform included), in dp. */
@Composable
fun windowSize(): DpSize {
  val size = LocalWindowInfo.current.containerSize
  return with(LocalDensity.current) { DpSize(size.width.toDp(), size.height.toDp()) }
}

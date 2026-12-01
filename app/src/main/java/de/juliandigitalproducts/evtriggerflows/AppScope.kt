package de.juliandigitalproducts.evtriggerflows

import android.util.Log
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Error handling for fire-and-forget coroutines (code review EVT-R2). Without a handler, an exception that escapes
 * such a coroutine (an unreadable DataStore, an IO error, a launcher refusing a shortcut) crashes the whole process,
 * at app start or in a broadcast receiver. Here it is logged instead.
 */
object AppScope {
  private const val TAG = "EV Trigger Flows"

  fun logErrors(what: String): CoroutineExceptionHandler =
    CoroutineExceptionHandler { _, e -> Log.w(TAG, "$what failed", e) }

  /** Process-wide scope for short background work. SupervisorJob: one failure never cancels other work. */
  val background: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default + logErrors("background work"))
}

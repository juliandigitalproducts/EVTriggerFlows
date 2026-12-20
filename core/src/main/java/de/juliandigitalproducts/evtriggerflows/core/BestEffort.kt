package de.juliandigitalproducts.evtriggerflows.core

import android.util.Log

/**
 * Optional work must not undo the command that triggered it. Keep the existing runCatching
 * boundary and only log static operation names and failure types, never payloads or messages.
 */
inline fun runBestEffort(operation: String, block: () -> Unit) {
  val failure = runCatching(block).exceptionOrNull() ?: return
  val tag = "EV Trigger Flows"
  if (Log.isLoggable(tag, Log.DEBUG)) {
    Log.d(tag, "$operation failed (${failure.javaClass.simpleName})")
  }
}

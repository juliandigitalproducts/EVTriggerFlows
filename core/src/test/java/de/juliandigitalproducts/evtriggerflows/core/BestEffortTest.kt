package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Test

class BestEffortTest {
  @Test fun failedRefreshDoesNotRetryOrBlockLaterUpdates() {
    val calls = mutableListOf<String>()
    runBestEffort("first update") {
      calls.add("first")
      error("optional service unavailable")
    }
    runBestEffort("second update") { calls.add("second") }
    assertEquals(listOf("first", "second"), calls)
  }
}

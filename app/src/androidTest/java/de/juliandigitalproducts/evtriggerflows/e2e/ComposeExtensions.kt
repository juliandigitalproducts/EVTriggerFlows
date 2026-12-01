package de.juliandigitalproducts.evtriggerflows.e2e

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText

/** Number of nodes showing [text] right now (0 instead of an assertion error when there are none). */
fun ComposeTestRule.onAllNodesWithTextCount(text: String, substring: Boolean = false): Int =
  onAllNodesWithText(text, substring = substring).fetchSemanticsNodes().size

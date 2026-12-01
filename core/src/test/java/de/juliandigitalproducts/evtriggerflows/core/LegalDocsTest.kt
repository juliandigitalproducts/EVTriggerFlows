package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Regression tests for the legal and store texts fixed in the review of 20.11.2026 (B2–B8). */
class LegalDocsTest {
  private val policy by lazy { RepoFiles.read("docs/privacy-policy.md") }
  private val playConsole by lazy { RepoFiles.read("docs/play/PLAY_CONSOLE.md") }
  private val notices by lazy { RepoFiles.read("THIRD_PARTY_NOTICES.md") }

  /** B2: Play needs its own background-location declaration, not only the foreground-service one. */
  @Test
  fun playConsoleRequiresTheBackgroundLocationDeclaration() {
    assertFalse(playConsole.contains("Pflicht ist nur die Erklärung zum **Vordergrunddienst**"))
    assertTrue(playConsole.contains("Standort im Hintergrund (Pflicht)"))
  }

  /** B3: these entries are merged into the watch's release manifest by WorkManager and Play services. */
  @Test
  fun watchTableListsTheLibraryMergedPermissions() {
    val merged = listOf("WAKE_LOCK", "ACCESS_NETWORK_STATE", "RECEIVE_BOOT_COMPLETED", "FOREGROUND_SERVICE_CONNECTED_DEVICE")
    for ((start, end) in listOf("### Watch" to "## Data shared", "### Uhr" to "## Weitergabe")) {
      val table = RepoFiles.section(policy, start, end)
      for (p in merged) assertTrue("$p missing in $start", table.contains("`android.permission.$p`"))
    }
    assertFalse(policy.contains("does not include `INTERNET`, `ACCESS_NETWORK_STATE`, `WAKE_LOCK`"))
    assertFalse(policy.contains("kein Starten beim Hochfahren"))
  }

  /** B4: the optional status broadcast sends vehicle data to other apps and must be disclosed in both languages. */
  @Test
  fun statusBroadcastIsDisclosedInBothLanguages() {
    for ((start, end) in listOf("## Data shared" to "## Children", "## Weitergabe" to "## Kinder")) {
      val shared = RepoFiles.section(policy, start, end)
      assertTrue("status broadcast missing in $start", shared.contains("Tasker, MacroDroid und Automate") || shared.contains("Tasker, MacroDroid and Automate"))
    }
  }

  /** B5: the GitHub report button was removed (EVT-R8); the texts must not describe it any more. */
  @Test
  fun noRemovedGitHubReportButtonInTheTexts() {
    for (text in listOf("GitHub (soon)", "GitHub (bald)")) assertFalse(text, policy.contains(text))
    assertFalse(playConsole.contains("vorausgefülltes GitHub-Issue"))
  }

  /** B6: Play and direct download use the same package; the old text named it twice as if they differed. */
  @Test
  fun packageNameIsNotListedTwiceAsDifferentPackages() {
    assertFalse(policy.contains("direct\ndownload: `de.juliandigitalproducts.evtriggerflows`"))
    assertFalse(policy.contains("Direkt-Download: `de.juliandigitalproducts.evtriggerflows`"))
    assertFalse(policy.contains("and the Play package (`de.juliandigitalproducts.evtriggerflows`)"))
  }

  /** B7: every direct dependency of the version catalog that the notices list must show the catalog's version. */
  @Test
  fun noticesMatchTheVersionCatalog() {
    val catalog = RepoFiles.read("gradle/libs.versions.toml")
    val versions = RepoFiles.section(catalog, "[versions]", "[libraries]").lineSequence()
      .mapNotNull { Regex("""^(\w+)\s*=\s*"([^"]+)"""").find(it.trim())?.destructured }
      .associate { (key, value) -> key to value }
    val libraries = Regex("""group\s*=\s*"([^"]+)",\s*name\s*=\s*"([^"]+)",\s*version\.ref\s*=\s*"([^"]+)"""")
      .findAll(catalog).map { it.destructured }.toList()
    assertTrue("no libraries parsed", libraries.isNotEmpty())
    var checked = 0
    for ((group, name, ref) in libraries) {
      val row = notices.lineSequence().firstOrNull { it.contains("(`$group:$name`)") } ?: continue
      val version = versions.getValue(ref)
      assertTrue("$group:$name should be $version in THIRD_PARTY_NOTICES.md: $row", row.split('|')[2].contains(version))
      checked++
    }
    assertTrue("too few notice rows matched the catalog ($checked)", checked >= 10)
  }

  /** B7: the BSD-licensed protobuf runtime inside Preferences DataStore must be listed. */
  @Test
  fun noticesListTheDataStoreProtobufArtifacts() {
    val row = notices.lineSequence().firstOrNull { it.contains("`androidx.datastore:datastore-preferences-external-protobuf`") }
    assertTrue("datastore-preferences-external-protobuf missing", row != null && row.contains("BSD"))
    assertTrue(notices.contains("`androidx.datastore:datastore-preferences-proto`"))
  }

  /** B8: rename leftover "EV Trigger Flows - EV Trigger Flows" in NOTICE. */
  @Test
  fun noticeHeaderNamesTheAppOnce() {
    assertEquals("EV Trigger Flows", RepoFiles.read("NOTICE").lineSequence().first().trim())
  }
}

package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Checks the About copy that does not need a device: license wording and the public links. */
class AboutCopyTest {
  @Test
  fun germanLicenseLineIsSourceAvailableNotOpenSource() {
    val de = read("app/src/main/res/values-de/strings.xml")
    val license = stringValue(de, "about_license")
    assertEquals(
      "Quellcode öffentlich einsehbar. Lizenz: PolyForm Noncommercial 1.0.0 (nicht kommerziell). Kommerzielle Nutzung nur mit gesonderter schriftlicher Lizenz von Julian Digital Products.",
      license,
    )
    assertFalse(license.contains("Quelloffen"))
  }

  @Test
  fun englishLicenseLineStaysSourceAvailable() {
    val en = read("app/src/main/res/values/strings.xml")
    assertEquals(
      "Source code is publicly viewable. License: PolyForm Noncommercial 1.0.0 (non-commercial). Commercial use requires a separate written license from Julian Digital Products.",
      stringValue(en, "about_license"),
    )
  }

  /** From the version after v1.0.6 on, EV Trigger Flows is licensed under PolyForm Noncommercial 1.0.0. */
  @Test
  fun licenseTextsNamePolyFormNoncommercial() {
    val license = read("LICENSE")
    assertTrue(license.startsWith("Required Notice: Copyright (C) 2026 Julian Digital Products\n"))
    assertTrue(license.contains("# PolyForm Noncommercial License 1.0.0"))
    assertTrue(read("NOTICE").contains("Required Notice: Copyright (C) 2026 Julian Digital Products"))
    val texts = mapOf(
      "about_notice_body en" to stringValue(read("app/src/main/res/values/strings.xml"), "about_notice_body"),
      "about_notice_body de" to stringValue(read("app/src/main/res/values-de/strings.xml"), "about_notice_body"),
      "wear_about_license en" to stringValue(read("wear/src/main/res/values/strings.xml"), "wear_about_license"),
      "wear_about_license de" to stringValue(read("wear/src/main/res/values-de/strings.xml"), "wear_about_license"),
    )
    for ((name, text) in texts) {
      assertTrue("$name must name PolyForm", text.contains("PolyForm Noncommercial"))
      assertFalse("$name still names the old license", text.contains("Source-Available") || text.contains("EVTF-Lizenz"))
    }
  }

  @Test
  fun aboutLinksMatchThePublishedUrls() {
    val en = read("app/src/main/res/values/strings.xml")
    val de = read("app/src/main/res/values-de/strings.xml")
    assertEquals(
      "https://juliandigitalproducts.de/datenschutzerklaerung/",
      stringValue(en, "about_privacy_url"),
    )
    assertEquals("Open source licenses", stringValue(en, "about_licenses"))
    assertEquals("Open-Source-Lizenzen", stringValue(de, "about_licenses"))
    assertEquals("Privacy policy", stringValue(en, "about_privacy"))
    assertEquals("Datenschutzerklärung", stringValue(de, "about_privacy"))
    // The source code link stays disabled until the GitHub repository is public.
    assertEquals("GitHub (soon)", stringValue(en, "github_soon"))
    assertEquals("GitHub (bald)", stringValue(de, "github_soon"))
    assertEquals("Notices", stringValue(en, "about_notices"))
    assertEquals("Hinweise (NOTICE)", stringValue(de, "about_notices"))
    assertTrue(read("docs/play/PLAY_CONSOLE.md").contains(stringValue(en, "about_privacy_url")))
  }

  @Test
  fun noticeBodyListsPlayServicesAsProprietary() {
    val en = stringValue(read("app/src/main/res/values/strings.xml"), "about_notice_body")
    val de = stringValue(read("app/src/main/res/values-de/strings.xml"), "about_notice_body")
    assertTrue(en.contains("both listed under Open source licenses"))
    assertTrue(en.contains("The Google Play services library is proprietary (Android SDK / Google Play services terms)."))
    assertTrue(de.contains("beide unter „Open-Source-Lizenzen“ aufgeführt"))
    assertTrue(de.contains("Die Google-Play-Dienste-Bibliothek ist proprietär (Android SDK / Google Play services terms)."))
    assertFalse(de.contains("stehen unter Open-Source-Lizenzen"))
    val notices = read("THIRD_PARTY_NOTICES.md")
    assertTrue(notices.contains("The watch shows the same list offline under About → Licenses."))
    assertFalse(notices.contains("The phone app shows the same data offline"))
  }

  /** The predecessor app was called ATA; user-facing texts must only name EV Trigger Flows (EVT-R3). */
  @Test
  fun userFacingTextsDoNotNameTheOldApp() {
    // "\nATA" inside string resources: the escaped newline must not hide the word from the check.
    val oldName = Regex("""(?<![A-Za-z_])ATA(?![A-Za-z_])|\\nATA(?![A-Za-z_])""")
    val files = listOf(
      "app/src/main/res/values/strings.xml",
      "app/src/main/res/values-de/strings.xml",
      "fastlane/metadata/android/de-DE/full_description.txt",
      "fastlane/metadata/android/en-US/full_description.txt",
      "docs/play/release-notes.txt",
    )
    for (f in files) {
      val hit = oldName.find(read(f))
      assertTrue("$f still names ATA: …${hit?.let { read(f).substring((it.range.first - 30).coerceAtLeast(0), it.range.last + 1) }}", hit == null)
    }
  }

  private fun read(relative: String): String {
    val file = listOf(File(relative), File("../$relative"), File("../../$relative")).firstOrNull { it.isFile }
      ?: error("Missing $relative from ${File(".").absolutePath}")
    return file.readText()
  }

  private fun stringValue(xml: String, name: String): String {
    val pattern = Regex("""<string name="$name"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
    val raw = pattern.find(xml)?.groupValues?.get(1) ?: error("string $name not found")
    return raw
      .replace("\\'", "'")
      .replace("\\\"", "\"")
      .replace("&amp;", "&")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .trim()
  }
}

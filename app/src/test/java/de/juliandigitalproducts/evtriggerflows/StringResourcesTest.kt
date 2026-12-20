package de.juliandigitalproducts.evtriggerflows

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Every text exists in every app language (English and German), in the phone and the watch app. The UX texts of
 * review 20.11.2026 (U1–U13) are also checked by name, so a removed translation fails here, not on a device.
 */
class StringResourcesTest {
  private val keyPattern = Regex("""<(?:string|plurals|string-array) name="([^"]+)"(?![^>]*translatable="false")""")

  private fun keys(file: File) = keyPattern.findAll(file.readText()).map { it.groupValues[1] }.toSet()

  private fun languages(module: String): List<File> =
    File("../$module/src/main/res").listFiles { f -> f.name.startsWith("values") }!!
      .map { File(it, "strings.xml") }.filter { it.isFile }

  @Test
  fun everyLanguageHasEveryText() {
    for (module in listOf("app", "wear")) {
      val files = languages(module)
      assertTrue("$module: fewer than two languages", files.size >= 2)
      val base = keys(files.single { requireNotNull(it.parentFile).name == "values" })
      for (file in files) assertEquals("$module/${requireNotNull(file.parentFile).name}", emptySet<String>(), base - keys(file))
    }
  }

  @Test
  fun uxTextsExist() {
    val ux = listOf(
      "tab_favorites", "favorites_title_switch", "seat_level_off", "tile_blocked_ble_features", "tile_blocked_bluetooth",
      "tile_blocked_no_vehicle", "tile_blocked_not_reachable", "turn_on", "vehicle_name_required", "vehicle_vin_required",
      "vehicle_vin_invalid", "vehicle_vin_duplicate", "automation_demo_hint", "address_missing", "address_add", "vehicle_address_hint",
      "proximity_sheet_title", "proximity_sheet_text", "action_continue", "not_now", "proximity_location_missing",
      "proximity_denied", "retry", "settings_short", "nfc_triggers_unavailable", "nfc_off_title", "close",
    )
    for (file in languages("app")) {
      val present = keys(file)
      for (key in ux) assertTrue("$key missing in ${requireNotNull(file.parentFile).name}", key in present)
    }
  }

  @Test
  fun germanUxTextsAreMirasWording() {
    val de = File("src/main/res/values-de/strings.xml").readText()
    for (text in listOf(
      "Kein Fahrzeug eingerichtet.", "Fahrzeug nicht in Reichweite.", "Bitte gib einen Namen ein.",
      "Bitte gib die VIN ein (17 Zeichen).", "Dieses Fahrzeug ist schon angelegt (%1\$s).",
      "Demo-Modus: Es werden keine Befehle ans Fahrzeug gesendet.",
      "Adresse fehlt. Hinterlege eine Heim- oder Arbeitsadresse unter Einstellungen → Adressen.",
      "Ohne Standort funktioniert das Entriegeln bei Annäherung nicht.",
      "Dieses Gerät hat kein NFC. NFC-Auslöser sind hier nicht verfügbar.", "NFC ist aus.",
    )) assertTrue(text, de.contains(">$text<"))
  }
}

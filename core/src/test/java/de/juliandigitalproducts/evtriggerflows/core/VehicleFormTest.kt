package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleFormTest {
  private val vin = "5YJ3E7EA2KF123456"
  private val stored = listOf(Vehicle("a", "Weißer Blitz", vin), Vehicle("b", "Zweitwagen", "5YJYGDEE1LF000001"))

  @Test
  fun vinIsUpperCasedAndSpacesRemoved() {
    assertEquals(vin, Vin.normalize(" 5yj3e7ea2kf 123456 "))
    assertTrue(Vin.isValid(Vin.normalize("5yj 3e7ea2kf123456")))
  }

  @Test
  fun vinNeedsExactly17Characters() {
    assertFalse(Vin.isValid(vin.dropLast(1)))
    assertFalse(Vin.isValid(vin + "7"))
    assertTrue(Vin.isValid(vin))
  }

  @Test
  fun vinNeverContainsIOrQ() {
    for (bad in listOf('I', 'O', 'Q')) {
      assertFalse("$bad", Vin.isValid(vin.dropLast(1) + bad))
      assertEquals(VinError.Invalid, VehicleForm.validate("Auto", vin.dropLast(1) + bad, emptyList(), null).vin)
    }
    assertFalse(Vin.isValid(vin.dropLast(1) + "-"))
  }

  @Test
  fun emptyFieldsAreReportedTogether() {
    val errors = VehicleForm.validate("  ", "", emptyList(), null)
    assertTrue(errors.nameMissing)
    assertEquals(VinError.Empty, errors.vin)
    assertFalse(errors.valid)
  }

  @Test
  fun validFormHasNoErrors() {
    val errors = VehicleForm.validate("Auto", vin.lowercase(), emptyList(), null)
    assertTrue(errors.valid)
    assertNull(errors.vin)
  }

  @Test
  fun duplicateVinNamesTheStoredVehicle() {
    val errors = VehicleForm.validate("Neu", vin.lowercase(), stored, editingId = null)
    assertEquals(VinError.Duplicate("Weißer Blitz"), errors.vin)
    assertFalse(errors.valid)
  }

  @Test
  fun editingKeepsItsOwnVin() {
    assertTrue(VehicleForm.validate("Weißer Blitz", vin, stored, editingId = "a").valid)
    // … but cannot take the VIN of another vehicle.
    assertEquals(VinError.Duplicate("Zweitwagen"), VehicleForm.validate("Weißer Blitz", "5YJYGDEE1LF000001", stored, editingId = "a").vin)
  }

  @Test
  fun duplicateMatchesStoredVinsWrittenDifferently() {
    val legacy = listOf(Vehicle("x", "Alt", vin.lowercase()))
    assertEquals("Alt", VehicleForm.duplicateOf(vin, legacy, null)?.name)
    assertNull(VehicleForm.duplicateOf("", legacy, null))
  }

  /** U-c: ✕ / Back only asks when something was really changed. */
  @Test
  fun changesAreDetectedIgnoringSpacesAndVinCase() {
    val car = Vehicle("a", "Weißer Blitz", vin, navHome = "Berlin", paint = "ULTRA_RED")
    assertFalse(VehicleForm.hasChanges(car, car))
    assertFalse(VehicleForm.hasChanges(car, car.copy(name = " Weißer Blitz ", vin = " 5yj3e7ea2kf 123456", navHome = "Berlin ")))
    assertTrue(VehicleForm.hasChanges(car, car.copy(name = "Blitz")))
    assertTrue(VehicleForm.hasChanges(car, car.copy(vin = "5YJYGDEE1LF000001")))
    assertTrue(VehicleForm.hasChanges(car, car.copy(navWork = "Hamburg")))
    assertTrue(VehicleForm.hasChanges(car, car.copy(bodyStyle = "MODEL_Y")))
    assertTrue(VehicleForm.hasChanges(car, car.copy(paint = "")))
    assertTrue(VehicleForm.hasChanges(car, car.copy(neonColor = "PINK")))
  }

  @Test
  fun emptyNewVehicleHasNoChanges() {
    val empty = Vehicle("", "", "")
    assertFalse(VehicleForm.hasChanges(null, empty))
    assertFalse(VehicleForm.hasChanges(null, empty.copy(name = "  ")))
    assertTrue(VehicleForm.hasChanges(null, empty.copy(name = "Neu")))
    assertTrue(VehicleForm.hasChanges(null, empty.copy(neonColor = "PINK")))
  }
}

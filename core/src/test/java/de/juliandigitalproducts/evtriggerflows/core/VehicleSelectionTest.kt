package de.juliandigitalproducts.evtriggerflows.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VehicleSelectionTest {
  private val a = Vehicle(id = "a", name = "A", vin = "5YJ3E7EB0KF000001")
  private val b = Vehicle(id = "b", name = "B", vin = "5YJ3E7EB0KF000002")

  @Test
  fun namedVehicleIsUsedWhenItExists() {
    assertEquals(b, VehicleSelection.pick(listOf(a, b), requestedId = "b", selectedId = "a"))
  }

  @Test
  fun unknownNamedVehicleNeverFallsBackToAnotherCar() {
    assertNull(VehicleSelection.pick(listOf(a, b), requestedId = "deleted", selectedId = "a"))
  }

  @Test
  fun withoutNamedVehicleTheSelectedOneIsUsed() {
    assertEquals(b, VehicleSelection.pick(listOf(a, b), requestedId = null, selectedId = "b"))
    assertEquals(b, VehicleSelection.pick(listOf(a, b), requestedId = "", selectedId = "b"))
  }

  @Test
  fun withoutNamedOrValidSelectionTheFirstOneIsUsed() {
    assertEquals(a, VehicleSelection.pick(listOf(a, b), requestedId = null, selectedId = "gone"))
    assertEquals(a, VehicleSelection.pick(listOf(a, b), requestedId = null, selectedId = null))
    assertNull(VehicleSelection.pick(emptyList(), requestedId = null, selectedId = null))
  }
}

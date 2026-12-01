package de.juliandigitalproducts.evtriggerflows.core

/** Problems of the vehicle form, checked when "Save" is pressed. */
sealed interface VinError {
  data object Empty : VinError

  /** Not 17 characters, or contains I, O, Q or other characters a VIN never has. */
  data object Invalid : VinError

  /** Another stored vehicle already has this VIN; [name] is that vehicle's name. */
  data class Duplicate(val name: String) : VinError
}

data class VehicleFormErrors(val nameMissing: Boolean, val vin: VinError?) {
  val valid: Boolean get() = !nameMissing && vin == null
}

object VehicleForm {
  /**
   * Validates the form. [editingId] is the vehicle being edited (its own VIN is no duplicate);
   * null when a new vehicle is added.
   */
  fun validate(name: String, vin: String, vehicles: List<Vehicle>, editingId: String?): VehicleFormErrors {
    val normalized = Vin.normalize(vin)
    val vinError = when {
      normalized.isEmpty() -> VinError.Empty
      !Vin.isValid(normalized) -> VinError.Invalid
      else -> duplicateOf(normalized, vehicles, editingId)?.let { VinError.Duplicate(it.name) }
    }
    return VehicleFormErrors(nameMissing = name.isBlank(), vin = vinError)
  }

  /**
   * Whether the form differs from what is stored ([original], null for a new vehicle), so closing it with ✕ or
   * Back asks before throwing the input away (emulator finding U-c). Spaces around text and VIN case/spaces don't count.
   */
  fun hasChanges(original: Vehicle?, draft: Vehicle): Boolean {
    val before = original ?: Vehicle(id = "", name = "", vin = "")
    return draft.name.trim() != before.name.trim() ||
      Vin.normalize(draft.vin) != Vin.normalize(before.vin) ||
      draft.navHome.trim() != before.navHome.trim() ||
      draft.navWork.trim() != before.navWork.trim() ||
      draft.bodyStyle != before.bodyStyle ||
      draft.paint != before.paint ||
      draft.neonColor != before.neonColor
  }

  /** The other stored vehicle with the same VIN (case and spaces ignored), if any. */
  fun duplicateOf(vin: String, vehicles: List<Vehicle>, editingId: String?): Vehicle? {
    val normalized = Vin.normalize(vin)
    if (normalized.isEmpty()) return null
    return vehicles.firstOrNull { it.id != editingId && Vin.normalize(it.vin) == normalized }
  }
}

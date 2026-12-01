package de.juliandigitalproducts.evtriggerflows.core

/** Which vehicle a request or screen works with. */
object VehicleSelection {
  /** The vehicle the user selected ([selectedId]); if it is gone or none is selected, the first one. */
  fun selected(vehicles: List<Vehicle>, selectedId: String?): Vehicle? =
    vehicles.firstOrNull { it.id == selectedId } ?: vehicles.firstOrNull()

  /**
   * A request that names a vehicle ([requestedId], e.g. Tasker's `vehicle_id` extra or a confirmed request) runs only
   * on exactly that vehicle; if it no longer exists the result is null ("no vehicle") instead of silently falling
   * back to another car. Without a named vehicle: [selected].
   */
  fun pick(vehicles: List<Vehicle>, requestedId: String?, selectedId: String?): Vehicle? =
    if (requestedId.isNullOrBlank()) selected(vehicles, selectedId) else vehicles.firstOrNull { it.id == requestedId }
}

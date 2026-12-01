package de.juliandigitalproducts.evtriggerflows.core.harness

import de.juliandigitalproducts.evtriggerflows.core.ActionPolicy
import de.juliandigitalproducts.evtriggerflows.core.CommandPlan
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.DemoCar
import de.juliandigitalproducts.evtriggerflows.core.FailureCode
import de.juliandigitalproducts.evtriggerflows.core.DenyReason
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.EvtfCategory
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.core.VehicleSnapshot
import de.juliandigitalproducts.evtriggerflows.core.after
import de.juliandigitalproducts.evtriggerflows.core.proximity.ProximityDetector
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Automation harness: runs every action through every entry point (app, confirmation, shortcut/Tasker token, wrong
 * token, NFC tag, other app, watch, proximity) × settings × vehicle situation × phone lock × car link state × value,
 * on [HarnessPhone], and checks the safety invariants below for each run. Writes a summary to
 * `core/build/reports/automation-harness/summary.txt`. Run: `tools/harness.sh` (see README → Tests).
 */
class AutomationHarnessTest {
  private val car = Vehicle(id = "car", name = "Model 3", vin = "5YJ3E7EB0KF000001")
  private val other = Vehicle(id = "other", name = "Model Y", vin = "7SAYGDEE1RA000002")

  private enum class Entry { APP, CONFIRMED, SHORTCUT, WRONG_TOKEN, NFC_TAG, OTHER_APP, WATCH, PROXIMITY }

  /** Which vehicle the request names and which vehicles exist. */
  private enum class Fleet { SELECTED, NAMED_OTHER, NAMED_DELETED, NONE, BLANK_VIN }

  private val settingsVariants: Map<String, EvtfSettings> = run {
    val ble = EvtfSettings(experimentalBle = true, onboarded = true)
    linkedMapOf(
      "ble-off" to EvtfSettings(onboarded = true),
      "default" to ble,
      "inactive" to ble.copy(active = false),
      "demo" to ble.copy(demoMode = true),
      // Demo without the Bluetooth switch: still runs, still sends nothing.
      "demo-ble-off" to EvtfSettings(onboarded = true, demoMode = true),
      "external-allowed" to ble.copy(externalActionIds = EvtfAction.entries.map { it.id }),
      "critical-direct" to ble.copy(criticalDirectIds = ActionPolicy.critical.map { it.id }, criticalDirectWhenLocked = true),
      "proximity" to ble.copy(proximityUnlock = true, proximityMeters = 5),
      "locked-strict" to ble.copy(automationWhenLocked = false),
    )
  }

  private fun valuesFor(action: EvtfAction): List<String?> {
    if (!action.needsValue) return listOf(null)
    val range = ActionPolicy.valueRange(action) ?: return listOf("Alexanderplatz 1, Berlin", null)
    return listOf(((range.first + range.last) / 2).toString(), (range.last + 1).toString(), "abc", null)
  }

  @Test
  fun everyCombinationKeepsTheSafetyInvariants() {
    val violations = mutableListOf<String>()
    val plans = sortedMapOf<String, Int>()
    val results = sortedMapOf<String, Int>()
    var runs = 0
    for ((settingsName, settings) in settingsVariants) for (fleet in Fleet.entries) for (entry in Entry.entries)
      for (locked in listOf(false, true)) for (state in LinkState.entries) for (near in listOf(true, false))
        for (action in EvtfAction.entries) for (value in valuesFor(action)) {
          if (!near && entry != Entry.PROXIMITY) continue
          if (entry == Entry.PROXIMITY && (action != EvtfAction.UNLOCK || value != null)) continue
          val phone = phoneFor(fleet, settings, locked, state, near)
          val before = phone.snapshots.toMap()
          val outcome = request(phone, entry, fleet, action, value)
          runs++
          val label = "$settingsName/$fleet/$entry/locked=$locked/$state/near=$near/${action.id}=$value"
          check(label, phone, settings, fleet, entry, locked, state, action, before, outcome, violations)
          plans.merge(outcome.plan?.let { it::class.simpleName } ?: "Ignored", 1, Int::plus)
          results.merge(outcome.result.describe(), 1, Int::plus)
        }
    writeSummary(runs, plans, results, violations)
    if (violations.isNotEmpty()) fail("${violations.size} invariant violations, first ones:\n" + violations.take(25).joinToString("\n"))
    assertTrue("harness ran too few combinations: $runs", runs > 100_000)
  }

  private fun phoneFor(fleet: Fleet, settings: EvtfSettings, locked: Boolean, state: LinkState, near: Boolean): HarnessPhone {
    val vehicles = when (fleet) {
      Fleet.NONE -> emptyList()
      Fleet.BLANK_VIN -> listOf(car.copy(vin = ""))
      else -> listOf(car, other)
    }
    val farAway = ProximityDetector.rssiForMeters(30)
    return HarnessPhone(vehicles, selectedId = vehicles.firstOrNull()?.id, settings = settings, phoneLocked = locked,
      link = FakeVehicleLink(state, rssi = if (near) -50 else farAway)).apply {
      vehicles.forEach { snapshots[it.id] = DemoCar.start(clock.now) }
    }
  }

  private fun request(phone: HarnessPhone, entry: Entry, fleet: Fleet, action: EvtfAction, value: String?): Outcome {
    val vehicleId = when (fleet) {
      Fleet.NAMED_OTHER -> other.id
      Fleet.NAMED_DELETED -> "deleted-car"
      else -> null
    }
    return when (entry) {
      Entry.APP -> phone.tap(action, value)
      Entry.CONFIRMED -> phone.confirm(PendingConfirmation(action, TriggerSource.TRUSTED, value, vehicleId).also { phone.pending += it })
      Entry.SHORTCUT -> phone.intent(action.id, value, vehicleId, extraToken = phone.shortcutToken(action))
      Entry.WRONG_TOKEN -> phone.intent(action.id, value, vehicleId, extraToken = phone.shortcutToken(EvtfAction.HONK.takeIf { it != action } ?: EvtfAction.LOCK))
      Entry.NFC_TAG -> phone.intent(action.id, value, vehicleId, uriToken = phone.tagToken(action))
      Entry.OTHER_APP -> phone.intent(action.id, value, vehicleId)
      Entry.WATCH -> phone.watch(action)
      Entry.PROXIMITY -> phone.walkUp()
    }
  }

  private fun check(
    label: String,
    phone: HarnessPhone,
    settings: EvtfSettings,
    fleet: Fleet,
    entry: Entry,
    locked: Boolean,
    state: LinkState,
    action: EvtfAction,
    before: Map<String, VehicleSnapshot>,
    outcome: Outcome,
    violations: MutableList<String>,
  ) {
    fun expect(ok: Boolean, rule: String) { if (!ok) violations += "$rule: $label → ${outcome.plan} ${outcome.result}" }
    val sent = phone.link.sent
    val source = outcome.source

    expect(sent.size <= 1, "at most one command per request")
    // Named vehicles: only exactly that car, a deleted one never falls back to another car.
    if (fleet == Fleet.NAMED_DELETED && entry !in setOf(Entry.APP, Entry.WATCH, Entry.PROXIMITY)) {
      expect(sent.isEmpty(), "deleted vehicle never controls another car")
    }
    if (fleet == Fleet.NAMED_OTHER && entry !in setOf(Entry.APP, Entry.WATCH, Entry.PROXIMITY)) {
      expect(sent.all { it.vin == other.vin }, "named vehicle gets the command")
    }
    sent.forEach { expect(it.vin == outcome.vehicle?.vin, "command goes to the resolved vehicle") }
    if (!settings.active && source != TriggerSource.IN_APP && source != TriggerSource.CONFIRMED) {
      expect(sent.isEmpty() && phone.openedApps.isEmpty(), "inactive: nothing runs from outside")
    }
    if (!settings.experimentalBle || settings.demoMode) expect(phone.link.attempts == 0, "no Bluetooth when BLE is off or in demo mode")
    if (settings.demoMode && action.category == EvtfCategory.FUNCTION_A) {
      val plan = outcome.plan
      expect(plan != CommandPlan.Denied(DenyReason.BLE_DISABLED), "demo needs no Bluetooth switch")
      val code = (outcome.result as? CommandResult.Failure)?.code
      expect(code !in setOf(FailureCode.PERMISSION, FailureCode.BLUETOOTH_OFF, FailureCode.NOT_REACHABLE), "demo never fails for Bluetooth")
      if (plan != null && plan !is CommandPlan.Denied && plan != CommandPlan.NeedsConfirmation && plan != CommandPlan.InvalidValue) {
        expect(plan is CommandPlan.Demo, "demo runs every allowed action on the made-up car")
      }
    }
    if (settings.demoMode && outcome.result is CommandResult.Success && action.category == EvtfCategory.FUNCTION_A) {
      expect(phone.snapshots[DemoCar.VEHICLE_ID] != null, "demo car takes the new state")
    }
    if (ActionPolicy.isCritical(action)) {
      expect(sent.isEmpty() || source !in setOf(TriggerSource.EXTERNAL, TriggerSource.NFC), "critical never straight from other apps or tags")
    }
    if (action == EvtfAction.REMOTE_DRIVE) {
      expect(sent.isEmpty() || source in setOf(TriggerSource.IN_APP, TriggerSource.CONFIRMED), "remote drive only after biometric or confirmation")
    }
    if (entry == Entry.WRONG_TOKEN || entry == Entry.OTHER_APP) expect(source == TriggerSource.EXTERNAL, "foreign token is EXTERNAL")
    if (source == TriggerSource.EXTERNAL && locked) expect(sent.isEmpty(), "other apps never act on a locked phone")
    sent.forEach {
      expect((it.minRssi != null) == (source == TriggerSource.PROXIMITY), "signal check exactly for proximity")
      if (source == TriggerSource.PROXIMITY) expect(it.action == EvtfAction.UNLOCK, "proximity only unlocks")
      ActionPolicy.valueRange(it.action)?.let { range -> expect(it.value in range, "values are range-checked") }
    }
    val result = outcome.result
    if (state.failure != null && phone.link.attempts > 0) {
      expect(result is CommandResult.Failure && result.code == state.failure, "link failure reaches the user with its code")
      expect(phone.snapshots == before, "a failed command leaves the shown state alone")
    }
    // Wiring: an allowed command to a reachable, near car always succeeds (every BLE action has a command).
    val plan = outcome.plan
    if (plan is CommandPlan.Send && state == LinkState.REACHABLE && action != EvtfAction.REMOTE_DRIVE) {
      val far = source == TriggerSource.PROXIMITY && phone.link.rssi!! < plan.minRssi!!
      expect(if (far) result is CommandResult.Failure else result == CommandResult.Success, "reachable car runs every allowed action")
    }
    if (result == CommandResult.Success && sent.isNotEmpty()) {
      val id = outcome.vehicle!!.id
      expect(phone.snapshots[id] == before[id]?.after(action, sent.single().value), "success shows the new state at once")
    }
    if (outcome.plan == CommandPlan.NeedsConfirmation) expect(sent.isEmpty(), "nothing is sent before the confirmation")
  }

  private fun CommandResult?.describe(): String = when (this) {
    null -> "ignored"
    CommandResult.Success -> "Success"
    CommandResult.NotImplemented -> "NotImplemented"
    is CommandResult.Failure -> "Failure(${code}${if (reason.length < 40) ": $reason" else ""})"
  }

  private fun writeSummary(runs: Int, plans: Map<String, Int>, results: Map<String, Int>, violations: List<String>) {
    val text = buildString {
      appendLine("EV Trigger Flows automation harness")
      appendLine("runs: $runs, invariant violations: ${violations.size}")
      appendLine("settings: ${settingsVariants.keys.joinToString()}")
      appendLine("entries: ${Entry.entries.joinToString()}; fleets: ${Fleet.entries.joinToString()}; links: ${LinkState.entries.joinToString()}")
      appendLine("actions: ${EvtfAction.entries.size}")
      appendLine()
      appendLine("plans:"); plans.forEach { (k, v) -> appendLine("  %-20s %8d".format(k, v)) }
      appendLine("results:"); results.forEach { (k, v) -> appendLine("  %-60s %8d".format(k, v)) }
      violations.take(100).forEach { appendLine("VIOLATION $it") }
    }
    File("build/reports/automation-harness").apply { mkdirs() }.resolve("summary.txt").writeText(text)
    println(text)
  }
}

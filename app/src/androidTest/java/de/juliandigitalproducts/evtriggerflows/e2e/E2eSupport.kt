package de.juliandigitalproducts.evtriggerflows.e2e

import android.content.Context
import androidx.annotation.StringRes
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.data.EvtfStore
import de.juliandigitalproducts.evtriggerflows.ui.MainActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.rules.ExternalResource

/**
 * Turns the device's animations off for the test (animator, transition and window scale 0) and restores them.
 * The car's endless frame loop and the battery ring stop at scale 0, so UI Automator and Compose can get idle.
 */
class DisableAnimationsRule : ExternalResource() {
  private val keys = listOf("animator_duration_scale", "transition_animation_scale", "window_animation_scale")
  private val previous = mutableMapOf<String, String>()

  override fun before() {
    for (key in keys) {
      previous[key] = shell("settings get global $key").trim().takeUnless { it.isBlank() || it == "null" } ?: "1"
      shell("settings put global $key 0")
    }
  }

  override fun after() {
    for ((key, value) in previous) shell("settings put global $key $value")
  }
}

/** Runs a shell command with the instrumentation's shell rights and returns its output. */
fun shell(command: String): String {
  val pfd = InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
  return android.os.ParcelFileDescriptor.AutoCloseInputStream(pfd).bufferedReader().use { it.readText() }
}

val appContext: Context get() = ApplicationProvider.getApplicationContext()

fun string(@StringRes res: Int, vararg args: Any): String = appContext.getString(res, *args)

/** Puts the app into a known state before it starts: [settings], [vehicles] (first one selected), no demo snapshot. */
fun seedApp(settings: EvtfSettings = EvtfSettings(onboarded = true), vehicles: List<Vehicle> = emptyList()) = runBlocking {
  val store = EvtfStore.get(appContext)
  store.updateSettings { settings }
  store.saveVehicles(vehicles)
  store.selectVehicle(vehicles.firstOrNull()?.id)
}

fun storedSettings(): EvtfSettings = runBlocking { EvtfStore.get(appContext).settings.first() }

fun storedVehicles(): List<Vehicle> = runBlocking { EvtfStore.get(appContext).vehicles.first() }

fun launchApp(): ActivityScenario<MainActivity> = ActivityScenario.launch(MainActivity::class.java)

/** Waits up to [timeoutMs] for [condition] (DataStore writes are asynchronous). */
fun eventually(timeoutMs: Long = 5_000, condition: () -> Boolean): Boolean {
  val end = System.currentTimeMillis() + timeoutMs
  while (System.currentTimeMillis() < end) {
    if (condition()) return true
    Thread.sleep(100)
  }
  return condition()
}

package de.juliandigitalproducts.evtriggerflows.core.ble

import androidx.core.content.edit
import android.content.Context
import android.content.SharedPreferences
import de.juliandigitalproducts.evtriggerflows.core.Vin
import java.util.Collections

/**
 * Trust On First Use (TOFU) pinning for BLE response encryption.
 * Once a vehicle (VIN) and domain have successfully delivered an authenticated/encrypted reply,
 * this state is pinned. Afterwards, unauthenticated plaintext replies for this vehicle and domain
 * are strictly rejected to prevent spoofing.
 */
object TofuPinning {
  private const val PREFS = "evtf_tofu_pinning"
  private const val KEY = "pinned_domains"

  private val inMemoryPinned: MutableSet<String> = Collections.synchronizedSet(HashSet())
  private var prefs: SharedPreferences? = null

  fun init(context: Context) {
    if (prefs == null) {
      prefs = runCatching { context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }.getOrNull()
      prefs?.getStringSet(KEY, emptySet())?.let { set ->
        inMemoryPinned.addAll(set)
      }
    }
  }

  fun isPinned(vin: String, domain: Int): Boolean {
    val norm = Vin.normalize(vin)
    if (norm.isEmpty()) return false
    val key = "$norm:$domain"
    if (inMemoryPinned.contains(key)) return true
    return prefs?.getStringSet(KEY, emptySet())?.contains(key) == true
  }

  fun pin(vin: String, domain: Int) {
    val norm = Vin.normalize(vin)
    if (norm.isEmpty()) return
    val key = "$norm:$domain"
    inMemoryPinned.add(key)
    prefs?.let { p ->
      val current = p.getStringSet(KEY, emptySet())?.toMutableSet() ?: mutableSetOf()
      if (current.add(key)) {
        p.edit { putStringSet(KEY, current) }
      }
    }
  }

  fun unpin(vin: String) {
    val norm = Vin.normalize(vin)
    if (norm.isEmpty()) return
    val prefix = "$norm:"
    inMemoryPinned.removeAll { it.startsWith(prefix) }
    prefs?.let { p ->
      val current = p.getStringSet(KEY, emptySet())?.toMutableSet() ?: mutableSetOf()
      if (current.removeAll { it.startsWith(prefix) }) {
        p.edit { putStringSet(KEY, current) }
      }
    }
  }

  fun clearForTest() {
    inMemoryPinned.clear()
    prefs?.edit { clear() }
  }
}

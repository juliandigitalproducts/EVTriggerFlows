package de.juliandigitalproducts.evtriggerflows.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import de.juliandigitalproducts.evtriggerflows.core.ActionTokens
import de.juliandigitalproducts.evtriggerflows.core.EvtfSettings
import de.juliandigitalproducts.evtriggerflows.core.SettingsBackup
import de.juliandigitalproducts.evtriggerflows.core.TriggerSource
import de.juliandigitalproducts.evtriggerflows.core.Vehicle
import de.juliandigitalproducts.evtriggerflows.core.VehicleSnapshot

/**
 * A corrupt "evtf" file (CorruptionException) used to throw on every read, so the app crashed at start until the user
 * cleared its data – which also deletes the vehicle key in the Android Keystore. Now the file is replaced with an
 * empty one (code review EVT-R2). That is safe: settings fall back to their defaults, which are the strict side
 * (critical actions need confirmation, no direct or external actions, proximity unlock and status broadcast off);
 * the vehicle list is empty until the user adds the car again; both install secrets are created anew, so every old
 * shortcut, widget, Tasker and NFC token stops working (fail closed; shortcuts are re-issued at app start). The
 * Keystore key and the paired-car list (SharedPreferences) stay, so the car does not need to be paired again.
 */
internal fun evtfCorruptionHandler(
  log: (Throwable) -> Unit = { android.util.Log.w("EV Trigger Flows", "settings file corrupt, reset to defaults", it) },
): ReplaceFileCorruptionHandler<Preferences> = ReplaceFileCorruptionHandler { e ->
  log(e)
  emptyPreferences()
}

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(
  "evtf",
  corruptionHandler = evtfCorruptionHandler(),
)

class EvtfStore(private val context: Context) {
  // coerceInputValues: an unknown enum value (newer version, downgrade) falls back to its default instead of
  // failing the whole document – which used to reset ALL settings on the next write.
  private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; coerceInputValues = true }
  private val keySettingsBroken = stringPreferencesKey("settings_unreadable")

  private val keySettings = stringPreferencesKey("settings")
  private val keyVehicles = stringPreferencesKey("vehicles")
  private val keySelected = stringPreferencesKey("selected_vehicle")
  private val keySnapshotPrefix = "snapshot_"
  private val keyToken = stringPreferencesKey("trigger_token")
  private val keyNfcToken = stringPreferencesKey("nfc_token")
  private val keyGrantSecret = stringPreferencesKey("grant_secret")
  private val keyGrants = stringSetPreferencesKey("app_grants")

  val settings: Flow<EvtfSettings> = context.dataStore.data.map { prefs ->
    prefs[keySettings]?.let { runCatching { json.decodeFromString<EvtfSettings>(it) }.getOrNull() }
      ?: EvtfSettings()
  }

  val vehicles: Flow<List<Vehicle>> = context.dataStore.data.map { prefs ->
    prefs[keyVehicles]?.let {
      runCatching { json.decodeFromString(ListSerializer(Vehicle.serializer()), it) }.getOrNull()
    } ?: emptyList()
  }

  val selectedVehicleId: Flow<String?> = context.dataStore.data.map { it[keySelected] }

  suspend fun updateSettings(transform: (EvtfSettings) -> EvtfSettings) {
    context.dataStore.edit { prefs ->
      val raw = prefs[keySettings]
      val decoded = raw?.let { runCatching { json.decodeFromString<EvtfSettings>(it) }.getOrNull() }
      // Never silently replace an unreadable document with defaults: keep the original for recovery.
      if (raw != null && decoded == null && prefs[keySettingsBroken] == null) prefs[keySettingsBroken] = raw
      prefs[keySettings] = json.encodeToString(EvtfSettings.serializer(), transform(decoded ?: EvtfSettings()))
    }
  }

  suspend fun saveVehicles(list: List<Vehicle>) {
    context.dataStore.edit {
      it[keyVehicles] = json.encodeToString(ListSerializer(Vehicle.serializer()), list)
    }
  }

  suspend fun selectVehicle(id: String?) {
    context.dataStore.edit {
      if (id == null) it.remove(keySelected) else it[keySelected] = id
    }
  }

  fun snapshot(vehicleId: String): Flow<VehicleSnapshot?> =
    context.dataStore.data.map { prefs ->
      prefs[stringPreferencesKey(keySnapshotPrefix + vehicleId)]?.let {
        runCatching { json.decodeFromString<VehicleSnapshot>(it) }.getOrNull()
      }
    }

  /**
   * Per-install secret. It never leaves the app: shortcuts, widgets and Tasker get the token of one action
   * ([actionToken], code review A2).
   */
  suspend fun triggerToken(): String = tokenFor(keyToken)

  /** Token that makes requests for [actionId] trusted (see [ActionTokens]). */
  suspend fun actionToken(actionId: String): String = ActionTokens.forAction(triggerToken(), actionId)

  /** Separate secret for NFC tags (anyone holding a tag can read it), so tags can be revoked on their own. */
  suspend fun nfcToken(): String = tokenFor(keyNfcToken)

  suspend fun rotateTriggerToken(): String = newToken().also { t -> context.dataStore.edit { it[keyToken] = t } }

  suspend fun rotateNfcToken(): String = newToken().also { t -> context.dataStore.edit { it[keyNfcToken] = t } }

  /** Grants for other apps (code review E1), newest first. */
  val grants: Flow<List<AppGrant>> = context.dataStore.data.map { prefs ->
    prefs[keyGrants].orEmpty().mapNotNull(AppGrant::decode).sortedByDescending { it.createdAt }
  }

  /** Creates a revocable grant for [packageName] and returns its token, bound to [actionId] and [value]. */
  suspend fun createGrant(packageName: String?, actionId: String, value: String?): String {
    val id = java.util.UUID.randomUUID().toString().replace("-", "").take(20)
    val grant = AppGrant(id, packageName.orEmpty(), actionId, value?.trim().orEmpty(), System.currentTimeMillis())
    val secret = tokenFor(keyGrantSecret)
    context.dataStore.edit { it[keyGrants] = it[keyGrants].orEmpty() + grant.encode() }
    return ActionTokens.forGrant(secret, id, actionId, value)
  }

  suspend fun revokeGrant(id: String) {
    context.dataStore.edit { prefs -> prefs[keyGrants] = prefs[keyGrants].orEmpty().filterNot { AppGrant.decode(it)?.id == id }.toSet() }
  }

  /** Decides the trust level of an incoming request for [actionId], see [ActionTokens.resolveSource]. */
  suspend fun resolveSource(actionId: String?, extraToken: String?, uriToken: String?, value: String? = null): TriggerSource {
    val grantSecret = if (ActionTokens.grantIdOf(extraToken) != null) tokenFor(keyGrantSecret) else ""
    val active = if (grantSecret.isNotEmpty()) grants.first().map { it.id }.toSet() else emptySet()
    return ActionTokens.resolveSource(
      actionId, extraToken, uriToken, triggerSecret = { triggerToken() }, nfcSecret = { nfcToken() },
      grantCheck = { ActionTokens.matchesGrant(it, grantSecret, actionId, value) { id -> id in active } },
    )
  }

  /** Reads or creates the secret in one edit, so two first callers can never create two different secrets. */
  private suspend fun tokenFor(key: androidx.datastore.preferences.core.Preferences.Key<String>): String {
    context.dataStore.data.map { it[key] }.first()?.takeIf { it.isNotBlank() }?.let { return it }
    var result = ""
    context.dataStore.edit { prefs ->
      val existing = prefs[key]
      result = if (existing.isNullOrBlank()) newToken().also { prefs[key] = it } else existing
    }
    return result
  }

  private fun newToken(): String {
    val bytes = ByteArray(24).also { java.security.SecureRandom().nextBytes(it) }
    return bytes.joinToString("") { "%02x".format(it) }
  }

  /**
   * One edit for a settings backup: vehicles, the whitelisted settings, then the selection.
   * Tokens and snapshots stay untouched. A null result from [block] writes nothing.
   */
  suspend fun importLayout(
    block: (EvtfSettings, List<Vehicle>, String?) -> SettingsBackup.Write?,
  ): Boolean {
    var wrote = false
    context.dataStore.edit { prefs ->
      val current = prefs[keySettings]?.let {
        runCatching { json.decodeFromString<EvtfSettings>(it) }.getOrNull()
      } ?: EvtfSettings()
      val list = prefs[keyVehicles]?.let {
        runCatching { json.decodeFromString(ListSerializer(Vehicle.serializer()), it) }.getOrNull()
      } ?: emptyList()
      val write = block(current, list, prefs[keySelected]) ?: return@edit
      prefs[keyVehicles] = json.encodeToString(ListSerializer(Vehicle.serializer()), write.vehicles)
      prefs[keySettings] = json.encodeToString(EvtfSettings.serializer(), write.settings)
      val selected = write.selectedId
      if (selected == null) prefs.remove(keySelected) else prefs[keySelected] = selected
      wrote = true
    }
    return wrote
  }

  suspend fun deleteSnapshot(vehicleId: String) {
    context.dataStore.edit { it.remove(stringPreferencesKey(keySnapshotPrefix + vehicleId)) }
  }

  /**
   * Reads, changes and writes a snapshot in one DataStore transaction, so a demo command and a status read running
   * at the same moment can't overwrite each other's change (e.g. a seat level lost to the demo's charging update).
   * [transform] gets null when there is no snapshot yet; returning null leaves the store unchanged.
   */
  suspend fun updateSnapshot(vehicleId: String, transform: (VehicleSnapshot?) -> VehicleSnapshot?): VehicleSnapshot? {
    var result: VehicleSnapshot? = null
    context.dataStore.edit { prefs ->
      val key = stringPreferencesKey(keySnapshotPrefix + vehicleId)
      val current = prefs[key]?.let { runCatching { json.decodeFromString<VehicleSnapshot>(it) }.getOrNull() }
      result = transform(current)
      result?.let { prefs[key] = json.encodeToString(VehicleSnapshot.serializer(), it) }
    }
    return result
  }

  suspend fun saveSnapshot(vehicleId: String, snapshot: VehicleSnapshot) {
    context.dataStore.edit {
      it[stringPreferencesKey(keySnapshotPrefix + vehicleId)] =
        json.encodeToString(VehicleSnapshot.serializer(), snapshot)
    }
  }

  companion object {
    // Holds only the application context (see get), which lives as long as the process.
    @android.annotation.SuppressLint("StaticFieldLeak")
    @Volatile private var instance: EvtfStore? = null
    fun get(context: Context): EvtfStore =
      instance ?: synchronized(this) {
        instance ?: EvtfStore(context.applicationContext).also { instance = it }
      }
  }
}

/** One other app allowed to run one action with one value (code review E1). */
data class AppGrant(val id: String, val packageName: String, val actionId: String, val value: String, val createdAt: Long) {
  fun encode(): String = listOf(id, packageName, actionId, value, createdAt.toString()).joinToString("\t") { it.replace("\t", " ") }

  companion object {
    fun decode(raw: String): AppGrant? {
      val p = raw.split("\t")
      if (p.size != 5) return null
      return AppGrant(p[0], p[1], p[2], p[3], p[4].toLongOrNull() ?: 0L)
    }
  }
}

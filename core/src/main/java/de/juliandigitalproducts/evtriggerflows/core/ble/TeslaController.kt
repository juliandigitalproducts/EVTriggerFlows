package de.juliandigitalproducts.evtriggerflows.core.ble

import android.os.Build
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import de.juliandigitalproducts.evtriggerflows.core.EvtfAction
import de.juliandigitalproducts.evtriggerflows.core.CommandResult
import de.juliandigitalproducts.evtriggerflows.core.FailureCode
import de.juliandigitalproducts.evtriggerflows.core.VehicleSnapshot
import de.juliandigitalproducts.evtriggerflows.core.Vin
import java.security.SecureRandom

enum class PairOutcome { ADDED, AWAITING_CONFIRMATION, FAILED }

/** Progress of [TeslaController.pairKey], for the pairing assistant. */
enum class PairStep { SEARCHING, CONNECTING, WAITING_FOR_CARD }

data class PairResult(val outcome: PairOutcome, val code: FailureCode? = null, val detail: String = "")

/** Result of [TeslaController.probe]: whether the car was reached and answered over Bluetooth. */
data class ProbeResult(
  val reached: Boolean,
  val code: FailureCode? = null,
  val locked: Boolean? = null,
  val asleep: Boolean? = null,
  /** Whether this device's key is on the car's key list (null: not checked). */
  val paired: Boolean? = null,
)

object TeslaController {
  private const val SCAN_TIMEOUT = 20_000L
  private const val CONNECT_TIMEOUT = 20_000L
  private const val KNOWN_CONNECT_TIMEOUT = 8_000L
  private const val REPLY_TIMEOUT = 10_000L
  private const val STATUS_TIMEOUT = 5_000L
  private const val PAIR_TIMEOUT = 60_000L
  private const val MAX_BUSY_RETRIES = 3
  private const val MAX_WAIT_TIMEOUT = 30_000L
  private const val WAKE_POLLS = 10

  /** Faults that carry fresh session info: re-handshake once and resend (protocol.md "Recovering"). */
  private val RESYNC_FAULTS = setOf(5, 6, 15, 17)

  private val random = SecureRandom()
  private val mutex = Mutex()

  private class BleException(
    val code: FailureCode,
    message: String,
    val resync: Boolean = false,
  ) : Exception(message)

  /** Everything EV Trigger Flows asks for before Bluetooth use. Location: Android hides the car's iBeacon advertisement without it. */
  val BLE_PERMISSIONS = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) arrayOf(
    Manifest.permission.BLUETOOTH_SCAN,
    Manifest.permission.BLUETOOTH_CONNECT,
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION,
  ) else emptyArray()

  fun hasBlePermission(context: Context): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
      arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT).all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
      }

  /**
   * [minRssi]: only send when the car's signal on the authenticated connection is at least this strong. Used by
   * proximity unlock: the advertisement that triggered it can be faked, the handshake with the car cannot.
   */
  suspend fun sendCommand(context: Context, vin: String, action: EvtfAction, value: Int? = null, minRssi: Int? = null): CommandResult =
    mutex.withLock {
      val command = Commands.forAction(action, value)
        ?: return@withLock if (action.needsValue) {
          CommandResult.Failure("missing or invalid value", FailureCode.INVALID_VALUE)
        } else {
          CommandResult.NotImplemented
        }
      withVehicle<CommandResult>(context, vin, onError = { code, msg -> CommandResult.Failure(msg, code) }) { conn ->
        BleLog.add("--- command ${action.id}${value?.let { " = $it" } ?: ""} ---")
        val routing = newId()
        val infotainment = command.domain == Domain.INFOTAINMENT
        if (infotainment) ensureAwake(conn, vin, routing)
        val attempts = if (infotainment) 3 else 1
        var session = handshakeWithRetry(conn, vin, command.domain, routing, attempts)
        if (minRssi != null) {
          val rssi = conn.readRssi()
          BleLog.add("proximity check on the car's own connection: rssi=$rssi (need ≥ $minRssi)")
          if (rssi == null || rssi < minRssi) throw BleException(FailureCode.NOT_REACHABLE, "car not near enough")
        }
        // One side's temperature: the car sets both at once, so keep the other side's current setting.
        val payload = if (action in Commands.ONE_SIDE_TEMPERATURE) {
          val climate = runCatching {
            execute(conn, session, Commands.vehicleData(Commands.DATA_CLIMATE).payload, routing, Domain.INFOTAINMENT)
          }.getOrNull()?.let { StatusParser.temperatureSettings(it) }
          BleLog.add("temperature settings: $climate")
          (Commands.forAction(action, value, climate) ?: command).payload
        } else {
          command.payload
        }
        try {
          execute(conn, session, payload, routing, command.domain)
        } catch (e: BleException) {
          if (!e.resync) throw e
          session = handshakeWithRetry(conn, vin, command.domain, routing, 1)
          execute(conn, session, payload, routing, command.domain)
        }
        PairedKeys.set(context, vin, true)
        CommandResult.Success
      }
    }

  /**
   * Reads the vehicle status. Without [wake], a sleeping car is not woken: only VCSEC (locks) is asked and the
   * result has `asleep = true` (callers keep battery/range from the previous reading).
   */
  suspend fun readStatus(context: Context, vin: String, wake: Boolean = false): VehicleSnapshot? =
    mutex.withLock {
      BleLog.add("--- status read (wake=$wake) ---")
      withVehicle<VehicleSnapshot?>(context, vin, onError = { _, _ -> null }) { conn ->
        val routing = newId()
        val vcsec = vcsecStatus(conn, routing)
        BleLog.add("status: locked=${vcsec?.locked} asleep=${vcsec?.asleep}")
        if (!wake && vcsec?.asleep == true) {
          return@withVehicle VehicleSnapshot(locked = vcsec.locked, asleep = true, updatedAt = System.currentTimeMillis())
        }
        // No answer from the security controller: without [wake] the infotainment handshake is not tried, it could
        // wake the car (and costs a long timeout).
        if (!wake && vcsec == null) {
          BleLog.add("status: no VCSEC answer, car not woken")
          return@withVehicle null
        }
        if (wake) ensureAwake(conn, vin, routing)
        val session = handshakeWithRetry(conn, vin, Domain.INFOTAINMENT, routing, if (wake) 3 else 1)
        PairedKeys.set(context, vin, true)
        BleLog.add("infotainment session ok")
        val parts = Commands.STATUS_CATEGORIES.mapNotNull { category ->
          try {
            val part = execute(conn, session, Commands.vehicleData(category).payload, routing, Domain.INFOTAINMENT)
            BleLog.add("vehicle data $category: ${part?.size ?: 0} bytes")
            part
          } catch (e: BleException) {
            // One category failing (e.g. too large) shouldn't cost the others.
            BleLog.add("vehicle data $category failed: ${e.message}")
            if (e.code == FailureCode.NOT_REACHABLE) throw e
            null
          }
        }
        val bytes = StatusParser.combine(parts)
        if (bytes == null) {
          BleLog.add("vehicle data: no answer")
          return@withVehicle null
        }
        val snapshot = StatusParser.parse(bytes)
        if (snapshot == null) {
          BleLog.add("vehicle data could not be parsed")
          return@withVehicle null
        }
        BleLog.add(
          "parsed: battery=${snapshot.batteryPercent}% range=${snapshot.rangeKm}km inside=${snapshot.insideTempC} " +
            "outside=${snapshot.outsideTempC} charging=${snapshot.charging} locked=${snapshot.locked}",
        )
        if (vcsec != null) snapshot.copy(locked = vcsec.locked) else snapshot
      }
    }

  /**
   * Connection test without a key: finds the car, connects and asks VCSEC for its (unauthenticated) status.
   * Shows whether scanning, connecting and receiving replies work before pairing.
   */
  suspend fun probe(context: Context, vin: String): ProbeResult =
    mutex.withLock {
      BleLog.reset()
      withVehicle<ProbeResult>(context, vin, onError = { code, _ -> ProbeResult(false, code) }) { conn ->
        val status = vcsecStatus(conn, newId())
        if (status == null) {
          BleLog.add("no status reply from the car")
          ProbeResult(false, FailureCode.NO_RESPONSE)
        } else {
          BleLog.add("status reply: locked=${status.locked} asleep=${status.asleep}")
          val paired = runCatching { keyAccepted(conn, vin) }.getOrNull()
          BleLog.add("key paired: $paired")
          if (paired != null) PairedKeys.set(context, vin, paired)
          ProbeResult(true, locked = status.locked, asleep = status.asleep, paired = paired)
        }
      }
    }

  /**
   * Asks the car to add this device's key. The car then shows a prompt and the owner confirms by tapping an
   * already-paired key card on the card reader. While waiting, a VCSEC handshake is tried every few seconds:
   * it only succeeds once the key is on the car's key list, so [PairOutcome.ADDED] is never a guess.
   */
  suspend fun pairKey(
    context: Context,
    vin: String,
    owner: Boolean = false,
    onStep: (PairStep) -> Unit = {},
  ): PairResult =
    mutex.withLock {
      BleLog.reset()
      withVehicle<PairResult>(context, vin, onError = { code, msg -> PairResult(PairOutcome.FAILED, code, msg) }, onStep = onStep) { conn ->
        val routing = newId()
        // Like Tesla's vehicle-command: the add-key request is a bare ToVCSECMessage (signature type PRESENT_KEY),
        // not wrapped in a RoutableMessage. Wrapped, the car can't decode it (fault 10).
        if (!conn.send(addKeyRequest(VehicleKey.publicKeyBytes(), owner))) {
          return@withVehicle PairResult(PairOutcome.FAILED, FailureCode.NOT_REACHABLE, "send failed")
        }
        BleLog.add("add-key request sent, waiting for the key card tap")
        onStep(PairStep.WAITING_FOR_CARD)
        // Wait quietly: the car answers once the owner tapped the key card (or rejected the request).
        // No other requests meanwhile, so the prompt on the car screen isn't disturbed.
        var alreadyListed = false
        val deadline = monotonicMs() + PAIR_TIMEOUT
        while (monotonicMs() < deadline) {
          val raw = receive(conn, deadline - monotonicMs()) ?: break
          val parsed = runCatching { ParsedResponse(raw) }.getOrNull()
          if (parsed != null && parsed.toRoutingAddress != null && !parsed.isFor(routing)) {
            BleLog.add("ignored reply for another app")
            continue
          }
          val vcsec = parsed?.protobufBytes ?: raw
          BleLog.add("reply: ${VcsecReply.describe(vcsec)} fault=${parsed?.fault ?: 0} payload=${vcsec.hexPrefix()}")
          if (parsed != null && parsed.fault != 0) {
            return@withVehicle PairResult(PairOutcome.FAILED, FailureCode.VEHICLE_REJECTED, faultName(parsed.fault))
          }
          // Replies may come as a RoutableMessage or as a bare FromVCSECMessage.
          if (VcsecReply.alreadyOnWhitelist(vcsec)) {
            BleLog.add("this key is already on the car's key list")
            alreadyListed = true
          }
          when (val reply = VcsecReply.forWhitelist(vcsec)) {
            is AppReply.Error -> return@withVehicle PairResult(PairOutcome.FAILED, FailureCode.VEHICLE_REJECTED, reply.detail)
            AppReply.Done -> break
            else -> Unit
          }
        }
        // Confirm with a handshake: it only succeeds once the key is on the car's key list.
        if (keyAccepted(conn, vin)) {
          BleLog.add("key accepted by the car")
          PairedKeys.set(context, vin, true)
          return@withVehicle PairResult(PairOutcome.ADDED)
        }
        if (alreadyListed) {
          return@withVehicle PairResult(PairOutcome.FAILED, FailureCode.VEHICLE_REJECTED, "key on the key list, but no session")
        }
        PairResult(PairOutcome.AWAITING_CONFIRMATION)
      }
    }

  /** True once the car knows this key: a VCSEC session can be established. */
  private suspend fun keyAccepted(conn: BleConnection, vin: String): Boolean =
    try {
      handshake(conn, vin, Domain.VEHICLE_SECURITY, newId()) != null
    } catch (e: BleException) {
      BleLog.add("key check: ${e.message}")
      if (e.code == FailureCode.KEY_NOT_PAIRED) false else throw e
    }

  private suspend fun <T> withVehicle(
    context: Context,
    vin: String,
    onError: (FailureCode, String) -> T,
    onStep: (PairStep) -> Unit = {},
    block: suspend (BleConnection) -> T,
  ): T {
    if (!VehicleKey.isSupported) return onError(FailureCode.UNSUPPORTED_DEVICE, "Android 12 or newer required")
    if (!hasBlePermission(context)) return onError(FailureCode.PERMISSION, "Bluetooth permission missing")
    if (!BleTransport.isBluetoothOn(context)) return onError(FailureCode.BLUETOOTH_OFF, "Bluetooth is off")
    TofuPinning.init(context)
    BleLog.add("Android ${android.os.Build.VERSION.SDK_INT}, ${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
    var connection: BleConnection? = null
    return try {
      onStep(PairStep.SEARCHING)
      val name = Vin.bleLocalName(Vin.normalize(vin))
      BleLog.add("looking for $name")
      // 1. Link the Tesla app (or EV Trigger Flows) already holds, 2. last known address, 3. scan.
      var conn = BleTransport.connectedDevice(context, name)?.let {
        onStep(PairStep.CONNECTING)
        BleTransport.connect(context, it, CONNECT_TIMEOUT)
      }
      if (conn == null) {
        conn = BleTransport.knownDevice(context, name)?.let {
          BleLog.add("trying last known address")
          onStep(PairStep.CONNECTING)
          BleTransport.connect(context, it, KNOWN_CONNECT_TIMEOUT)
        }
      }
      if (conn == null) {
        onStep(PairStep.SEARCHING)
        val device = BleTransport.scanDevice(context, name, SCAN_TIMEOUT)
          ?: return onError(
            FailureCode.NOT_REACHABLE,
            if (BleTransport.hasLocationPermission(context) && BleTransport.isLocationOn(context)) "vehicle not found" else "vehicle not found (location off)",
          )
        onStep(PairStep.CONNECTING)
        // The first GATT connection often fails on Android (status 133): retry once.
        conn = BleTransport.connect(context, device, CONNECT_TIMEOUT)
          ?: run { delay(1_500); BleLog.add("retrying connection"); BleTransport.connect(context, device, CONNECT_TIMEOUT) }
          ?: return onError(FailureCode.NOT_REACHABLE, "connection failed")
      }
      BleTransport.remember(context, name, conn.address)
      connection = conn
      block(conn)
    } catch (e: CancellationException) {
      throw e
    } catch (e: BleException) {
      BleLog.add("failed: ${e.code} ${e.message}")
      if (e.code == FailureCode.KEY_NOT_PAIRED) PairedKeys.set(context, vin, false)
      onError(e.code, e.message ?: "error")
    } catch (e: SecurityException) {
      onError(FailureCode.PERMISSION, "Bluetooth permission missing")
    } catch (e: UnsupportedOperationException) {
      onError(FailureCode.UNSUPPORTED_DEVICE, e.message ?: "unsupported")
    } catch (e: Exception) {
      BleLog.add("error: ${e.javaClass.simpleName}: ${e.message}")
      onError(FailureCode.OTHER, e.message ?: e.javaClass.simpleName)
    } finally {
      connection?.close()
    }
  }

  /** Wakes infotainment only if VCSEC reports it asleep, then waits until it is up. */
  private suspend fun ensureAwake(conn: BleConnection, vin: String, routing: ByteArray) {
    val status = vcsecStatus(conn, routing)
    if (status != null && !status.asleep) return
    val session = handshakeWithRetry(conn, vin, Domain.VEHICLE_SECURITY, routing, 1)
    val wake = Commands.forAction(EvtfAction.WAKE, null) ?: return
    execute(conn, session, wake.payload, routing, Domain.VEHICLE_SECURITY)
    repeat(WAKE_POLLS) {
      delay(2_000)
      val now = vcsecStatus(conn, routing)
      if (now != null && !now.asleep) return
    }
  }

  /** Unauthenticated VCSEC GET_STATUS: locks + sleep state, works while the car sleeps and doesn't wake it. */
  private suspend fun vcsecStatus(conn: BleConnection, routing: ByteArray): VcsecStatus? {
    val request = unsignedRequest(Domain.VEHICLE_SECURITY, Commands.statusRequest().payload, newId(), routing)
    if (!conn.send(request)) return null
    val deadline = monotonicMs() + STATUS_TIMEOUT
    while (monotonicMs() < deadline) {
      val raw = receive(conn, deadline - monotonicMs()) ?: return null
      val parsed = ParsedResponse(raw)
      if (!parsed.isFor(routing)) {
        BleLog.add("ignored reply for another app")
        continue
      }
      VcsecReply.vehicleStatus(parsed.protobufBytes)?.let { return it }
      BleLog.add("unexpected status reply fault=${parsed.fault} payload=${parsed.protobufBytes?.hexPrefix()}")
    }
    return null
  }

  private suspend fun handshakeWithRetry(
    conn: BleConnection,
    vin: String,
    domain: Int,
    routing: ByteArray,
    attempts: Int,
  ): Session {
    repeat(attempts) { attempt ->
      handshake(conn, vin, domain, routing)?.let { return it }
      if (attempt < attempts - 1) delay(2_000)
    }
    throw BleException(FailureCode.NO_RESPONSE, "handshake timed out")
  }

  private suspend fun handshake(conn: BleConnection, vin: String, domain: Int, routing: ByteArray): Session? {
    val uuid = newId()
    val publicKey = VehicleKey.publicKeyBytes()
    if (!conn.send(sessionInfoRequest(domain, publicKey, uuid, routing))) {
      throw BleException(FailureCode.NOT_REACHABLE, "send failed")
    }
    val vinBytes = Vin.normalize(vin).toByteArray(Charsets.US_ASCII)
    val deadline = monotonicMs() + REPLY_TIMEOUT
    while (monotonicMs() < deadline) {
      val raw = receive(conn, deadline - monotonicMs()) ?: return null
      val parsed = ParsedResponse(raw)
      if (parsed.toRoutingAddress != null && !parsed.isFor(routing)) continue
      if (parsed.fault != 0) throw faultException(parsed.fault)
      val info = parsed.sessionInfo ?: continue
      if (SessionInfo(info).status == SESSION_STATUS_KEY_NOT_ON_WHITELIST) {
        throw BleException(FailureCode.KEY_NOT_PAIRED, "key not paired with this car")
      }
      val tag = parsed.sessionInfoTag ?: continue
      // A wrong tag means a reply to another request (or tampering): ignore it.
      Session.fromHandshake(domain, vinBytes, VehicleKey.privateKey(), publicKey, uuid, info, tag)?.let { return it }
    }
    return null
  }

  /**
   * Sends a signed command and reads replies until a terminal one. Returns the reply payload (plaintext),
   * throws [BleException] when the car rejects the command or doesn't answer.
   */
  private suspend fun execute(
    conn: BleConnection,
    session: Session,
    payload: ByteArray,
    routing: ByteArray,
    domain: Int,
  ): ByteArray? {
    for (attempt in 0 until MAX_BUSY_RETRIES) {
      if (!conn.send(session.signedCommand(payload, routing))) {
        // Part of the command may already be at the car: report "no response" (never relayed or retried
        // elsewhere) instead of "not reachable", so a toggle like the trunk cannot run twice.
        if (conn.lastSendReachedRadio) throw BleException(FailureCode.NO_RESPONSE, "send not confirmed")
        throw BleException(FailureCode.NOT_REACHABLE, "send failed")
      }
      var busy = false
      val sendTime = monotonicMs()
      var deadline = sendTime + REPLY_TIMEOUT
      val maxWaitDeadline = sendTime + MAX_WAIT_TIMEOUT
      while (!busy && monotonicMs() < deadline) {
        val remaining = minOf(deadline, maxWaitDeadline) - monotonicMs()
        val raw = receive(conn, remaining)
          ?: throw BleException(FailureCode.NO_RESPONSE, "no response")
        val parsed = ParsedResponse(raw)
        if (!parsed.isFor(routing)) continue
        if (parsed.fault != 0) throw faultException(parsed.fault)
        if (parsed.operationStatus == OPERATION_STATUS_WAIT) {
          // Vehicle operation in progress (WAIT): wait for completion up to MAX_WAIT_TIMEOUT
          val now = monotonicMs()
          if (now >= maxWaitDeadline) {
            throw BleException(FailureCode.NO_RESPONSE, "operation wait timed out")
          }
          deadline = minOf(now + REPLY_TIMEOUT, maxWaitDeadline)
          continue
        }
        val body = when (val reply = session.readReply(parsed)) {
          is ReplyPayload.Plain -> reply.bytes
          is ReplyPayload.Decrypted -> reply.bytes
          ReplyPayload.AuthFailed, ReplyPayload.Replayed -> continue
        }
        val app = if (domain == Domain.VEHICLE_SECURITY) VcsecReply.forCommand(body) else CarServerReply.parse(body)
        when (app) {
          AppReply.Done -> return body
          AppReply.KeepWaiting -> Unit
          AppReply.Busy -> busy = true
          is AppReply.Error -> throw BleException(FailureCode.VEHICLE_REJECTED, app.detail)
        }
      }
      if (!busy) throw BleException(FailureCode.NO_RESPONSE, "no response")
      delay(1_000L * (attempt + 1))
    }
    throw BleException(FailureCode.VEHICLE_REJECTED, "vehicle busy")
  }

  /** Monotonic clock for timeouts: a wall-clock change (time sync, time zone) must not cut or stretch a wait (code review A32). */
  private fun monotonicMs(): Long = System.nanoTime() / 1_000_000L

  private fun faultException(fault: Int): BleException =
    if (fault == FAULT_UNKNOWN_KEY_ID) {
      BleException(FailureCode.KEY_NOT_PAIRED, "key not paired with this car")
    } else {
      BleException(FailureCode.VEHICLE_REJECTED, faultName(fault), resync = fault in RESYNC_FAULTS)
    }

  private suspend fun receive(conn: BleConnection, timeoutMs: Long): ByteArray? {
    if (timeoutMs <= 0) return null
    return withTimeoutOrNull(timeoutMs) { conn.inbox.receiveCatching().getOrNull() }
  }

  private fun newId(): ByteArray = ByteArray(16).also { random.nextBytes(it) }

  private fun ParsedResponse.isFor(routing: ByteArray): Boolean = toRoutingAddress?.contentEquals(routing) == true

}

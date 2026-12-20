package de.juliandigitalproducts.evtriggerflows.core.ble

import androidx.core.content.edit
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import de.juliandigitalproducts.evtriggerflows.core.runBestEffort
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

@SuppressLint("MissingPermission")
class BleConnection internal constructor(private val context: Context) : BluetoothGattCallback() {
  val inbox = Channel<ByteArray>(Channel.UNLIMITED)

  private var gatt: BluetoothGatt? = null
  private var writeChar: BluetoothGattCharacteristic? = null
  private var blockLength = 20
  private val opMutex = Mutex()
  private val buffer = ByteArrayOutputStream()
  private var lastRx = 0L

  private var connectedDef = CompletableDeferred<Boolean>()
  private var servicesDef = CompletableDeferred<Boolean>()
  private var mtuDef = CompletableDeferred<Int>()
  private var writeDef: CompletableDeferred<Boolean>? = null
  private var descDef: CompletableDeferred<Boolean>? = null
  private var rssiDef: CompletableDeferred<Int?>? = null

  private fun abortPending(cause: Throwable) {
    if (!connectedDef.isCompleted) connectedDef.complete(false)
    if (!servicesDef.isCompleted) servicesDef.completeExceptionally(cause)
    if (!mtuDef.isCompleted) mtuDef.completeExceptionally(cause)
    writeDef?.takeIf { !it.isCompleted }?.completeExceptionally(cause)
    descDef?.takeIf { !it.isCompleted }?.completeExceptionally(cause)
    inbox.close(cause)
  }

  override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
    BleLog.add("connection state=$newState status=$status")
    when (newState) {
      BluetoothProfile.STATE_CONNECTED -> {
        if (status == BluetoothGatt.GATT_SUCCESS) {
          if (!connectedDef.isCompleted) connectedDef.complete(true)
        } else {
          abortPending(java.io.IOException("GATT connect failed status=$status"))
        }
      }
      BluetoothProfile.STATE_DISCONNECTED -> {
        abortPending(java.io.IOException("Bluetooth disconnected status=$status"))
      }
    }
  }

  override fun onReadRemoteRssi(gatt: BluetoothGatt, rssi: Int, status: Int) {
    rssiDef?.complete(if (status == BluetoothGatt.GATT_SUCCESS) rssi else null)
  }

  /** Signal strength of this (authenticated) connection, or null when it cannot be read. */
  @android.annotation.SuppressLint("MissingPermission")
  suspend fun readRssi(): Int? = opMutex.withLock {
    val g = gatt ?: return null
    val def = CompletableDeferred<Int?>()
    rssiDef = def
    if (!runCatching { g.readRemoteRssi() }.getOrDefault(false)) return null
    runCatching { withTimeoutOrNull(2_000) { def.await() } }.getOrNull()
  }

  override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
    BleLog.add("services discovered status=$status count=${gatt.services.size}")
    if (!servicesDef.isCompleted) servicesDef.complete(status == BluetoothGatt.GATT_SUCCESS)
  }

  override fun onMtuChanged(gatt: BluetoothGatt, mtu: Int, status: Int) {
    BleLog.add("mtu=$mtu status=$status")
    if (!mtuDef.isCompleted) mtuDef.complete(mtu)
  }

  override fun onCharacteristicWrite(gatt: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) {
    writeDef?.takeIf { !it.isCompleted }?.complete(status == BluetoothGatt.GATT_SUCCESS)
  }

  override fun onDescriptorWrite(gatt: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) {
    BleLog.add("subscribe status=$status")
    descDef?.takeIf { !it.isCompleted }?.complete(status == BluetoothGatt.GATT_SUCCESS)
  }

  @Deprecated("Deprecated in Java")
  override fun onCharacteristicChanged(gatt: BluetoothGatt, c: BluetoothGattCharacteristic) {
    rx(c.value ?: return)
  }

  override fun onCharacteristicChanged(gatt: BluetoothGatt, c: BluetoothGattCharacteristic, value: ByteArray) {
    rx(value)
  }

  /** Bluetooth address of the connected car, remembered for direct connections without scanning. */
  var address: String = ""
    private set

  internal suspend fun open(device: BluetoothDevice, timeoutMs: Long): Boolean {
    address = device.address
    val g = device.connectGatt(context, false, this, BluetoothDevice.TRANSPORT_LE)
    gatt = g
    val ok = runCatching {
      withTimeoutOrNull(timeoutMs) {
        if (!connectedDef.await()) return@withTimeoutOrNull false
        if (!g.discoverServices()) return@withTimeoutOrNull false
        if (!servicesDef.await()) return@withTimeoutOrNull false
        val service = g.getService(SERVICE)
        if (service == null) {
          BleLog.add("Tesla service not found on this device")
          return@withTimeoutOrNull false
        }
        val write = service.getCharacteristic(WRITE)
        val read = service.getCharacteristic(READ)
        if (write == null || read == null) {
          BleLog.add("Tesla characteristics missing (write=${write != null} read=${read != null})")
          return@withTimeoutOrNull false
        }
        writeChar = write
        BleLog.add("characteristics ok, read properties=0x${Integer.toHexString(read.properties)}")
        g.setCharacteristicNotification(read, true)
        val cccd = read.getDescriptor(CCCD)
        if (cccd != null) {
          // The car answers on this characteristic with indications or notifications: subscribe to what it offers.
          val value = if (read.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) {
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
          } else {
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
          }
          descDef = CompletableDeferred()
          writeDescriptor(g, cccd, value)
          val subOk = runCatching { withTimeoutOrNull(5_000) { descDef?.await() } }.getOrNull()
          if (subOk != true) BleLog.add("subscribe timed out or failed")
        } else {
          BleLog.add("no CCCD descriptor on read characteristic")
        }
        g.requestMtu(512)
        val mtu = runCatching { withTimeoutOrNull(3000) { mtuDef.await() } }.getOrNull() ?: 23
        blockLength = mtu.coerceIn(23, 517) - 3
        true
      } ?: false
    }.getOrDefault(false)
    if (!ok) {
      BleLog.add("connection setup failed")
      close()
    }
    return ok
  }

  /**
   * True when the last [send] handed at least one chunk to the Bluetooth stack. A failed send with this flag may
   * still have reached the car, so the command must not be repeated elsewhere (watch → phone relay).
   */
  @Volatile var lastSendReachedRadio: Boolean = false
    private set

  suspend fun send(message: ByteArray): Boolean = opMutex.withLock {
    lastSendReachedRadio = false
    val g = gatt ?: return false
    val char = writeChar ?: return false
    val framed = ByteArray(message.size + 2)
    framed[0] = (message.size ushr 8).toByte()
    framed[1] = message.size.toByte()
    System.arraycopy(message, 0, framed, 2, message.size)
    var offset = 0
    while (offset < framed.size) {
      val end = (offset + blockLength).coerceAtMost(framed.size)
      val chunk = framed.copyOfRange(offset, end)
      val def = CompletableDeferred<Boolean>()
      writeDef = def
      val submitted = writeChunk(g, char, chunk)
      if (!submitted) { BleLog.add("write rejected by Android"); return false }
      lastSendReachedRadio = true
      val writeConfirmed = runCatching { withTimeoutOrNull(3000) { def.await() } }.getOrNull()
      if (writeConfirmed != true) { BleLog.add("write not confirmed"); return false }
      offset = end
    }
    BleLog.add("sent ${message.size} bytes")
    true
  }

  @Suppress("DEPRECATION")
  private fun writeDescriptor(g: BluetoothGatt, d: BluetoothGattDescriptor, value: ByteArray) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      g.writeDescriptor(d, value)
    } else {
      d.value = value
      g.writeDescriptor(d)
    }
  }

  @Suppress("DEPRECATION")
  private fun writeChunk(g: BluetoothGatt, char: BluetoothGattCharacteristic, chunk: ByteArray): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      g.writeCharacteristic(char, chunk, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) ==
        android.bluetooth.BluetoothStatusCodes.SUCCESS
    } else {
      char.writeType = BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT
      char.value = chunk
      g.writeCharacteristic(char)
    }

  private fun rx(data: ByteArray) {
    val now = System.nanoTime() / 1_000_000L // monotonic (code review A32)
    if (now - lastRx > RX_TIMEOUT_MS) buffer.reset()
    lastRx = now
    buffer.write(data)
    var bytes = buffer.toByteArray()
    while (bytes.size >= 2) {
      val len = ((bytes[0].toInt() and 0xFF) shl 8) or (bytes[1].toInt() and 0xFF)
      if (len > 1024) { buffer.reset(); return }
      if (bytes.size < len + 2) break
      BleLog.add("received $len bytes")
      inbox.trySend(bytes.copyOfRange(2, 2 + len))
      val remaining = bytes.copyOfRange(2 + len, bytes.size)
      buffer.reset()
      buffer.write(remaining)
      bytes = remaining
    }
  }

  fun close() {
    abortPending(java.io.IOException("Connection closed"))
    runBestEffort("disconnect Bluetooth") { gatt?.disconnect() }
    runBestEffort("close Bluetooth") { gatt?.close() }
    gatt = null
  }

  companion object {
    private const val RX_TIMEOUT_MS = 1000L
    private val SERVICE = UUID.fromString(de.juliandigitalproducts.evtriggerflows.core.Ble.SERVICE_UUID)
    private val WRITE = UUID.fromString(de.juliandigitalproducts.evtriggerflows.core.Ble.WRITE_UUID)
    private val READ = UUID.fromString(de.juliandigitalproducts.evtriggerflows.core.Ble.READ_UUID)
    private val CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
  }
}

@SuppressLint("MissingPermission")
object BleTransport {
  /** iBeacon UUID Tesla vehicles advertise (manufacturer data of Apple, 0x004C). */
  private val TESLA_BEACON = byteArrayOf(
    0x74, 0x27, 0x8B.toByte(), 0xDA.toByte(), 0xB6.toByte(), 0x44, 0x45, 0x20,
    0x8F.toByte(), 0x0C, 0x72, 0x0E, 0xAF.toByte(), 0x05, 0x99.toByte(), 0x35,
  )

  private fun isTeslaBeacon(result: ScanResult): Boolean {
    val data = result.scanRecord?.getManufacturerSpecificData(0x004C) ?: return false
    return data.size >= 18 && data[0] == 0x02.toByte() && data[1] == 0x15.toByte() &&
      data.copyOfRange(2, 18).contentEquals(TESLA_BEACON)
  }

  /** Tesla BLE names: "S" + 16 hex digits + a letter (C = car). */
  private val TESLA_NAME = Regex("^S[0-9a-f]{16}[A-Z]$")

  fun isBluetoothOn(context: Context): Boolean {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    return manager?.adapter?.isEnabled == true
  }

  /**
   * Finds the car by its BLE local name. First with a hardware name filter; some phones don't match names in
   * the controller, so the rest of the time is spent on an unfiltered scan that compares names in software.
   * Returns the device from the scan result (keeps the car's random address type for connecting).
   */
  fun hasLocationPermission(context: Context): Boolean =
    androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.ACCESS_FINE_LOCATION) ==
      android.content.pm.PackageManager.PERMISSION_GRANTED

  fun isLocationOn(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager ?: return false
    return androidx.core.location.LocationManagerCompat.isLocationEnabled(lm)
  }

  /**
   * Finds the car by its BLE local name. First with a hardware name filter; some phones don't match names in
   * the controller, so the rest of the time is spent on an unfiltered scan that compares names in software.
   * The car's advertisement contains an iBeacon: Android only reports it to apps with location access.
   */
  suspend fun scanDevice(context: Context, localName: String, timeoutMs: Long): BluetoothDevice? {
    BleLog.add("location permission=${hasLocationPermission(context)} location on=${isLocationOn(context)}")
    val filtered = scan(context, localName, timeoutMs / 2, useFilter = true)
    return filtered ?: scan(context, localName, timeoutMs - timeoutMs / 2, useFilter = false)
  }

  /**
   * The car may already be connected to this device (e.g. by the Tesla app) and then not be found by a scan.
   * Android shares that link: EV Trigger Flows can open its own GATT client on the same device.
   */
  fun connectedDevice(context: Context, localName: String): BluetoothDevice? {
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val connected = runCatching { manager.getConnectedDevices(BluetoothProfile.GATT) }.getOrDefault(emptyList())
    BleLog.add("already connected: " + connected.joinToString { it.name ?: "?" }.ifEmpty { "none" })
    return connected.firstOrNull { it.name == localName }?.also { BleLog.add("using existing connection") }
  }

  /** The car's address from the last successful connection, to connect without scanning. */
  fun knownDevice(context: Context, localName: String): BluetoothDevice? {
    val address = prefs(context).getString(localName, null) ?: return null
    val adapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter ?: return null
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        adapter.getRemoteLeDevice(address, BluetoothDevice.ADDRESS_TYPE_RANDOM)
      } else {
        adapter.getRemoteDevice(address)
      }
    }.getOrNull()
  }

  fun remember(context: Context, localName: String, address: String) {
    if (address.isNotBlank()) prefs(context).edit { putString(localName, address) }
  }

  fun forget(context: Context, localName: String) {
    prefs(context).edit { remove(localName) }
  }

  private fun prefs(context: Context) = context.getSharedPreferences("evtf_ble_devices", Context.MODE_PRIVATE)

  // Android silently ignores a sixth scan start within 30 s (no callback at all). Starts are counted here and
  // spaced out, so quick repeated commands get a real scan instead of a mysterious "vehicle not found".
  private val scanStarts = ArrayDeque<Long>()
  private val scanSlotLock = kotlinx.coroutines.sync.Mutex()
  private const val SCAN_WINDOW_MS = 30_000L
  private const val SCAN_STARTS_PER_WINDOW = 5

  private suspend fun awaitScanSlot(maxWaitMs: Long): Boolean = scanSlotLock.withLock {
    val now = System.currentTimeMillis()
    while (scanStarts.isNotEmpty() && now - scanStarts.first() > SCAN_WINDOW_MS) scanStarts.removeFirst()
    if (scanStarts.size >= SCAN_STARTS_PER_WINDOW) {
      val wait = scanStarts.first() + SCAN_WINDOW_MS - now + 200
      if (wait > maxWaitMs) {
        BleLog.add("scan limit reached (Android allows $SCAN_STARTS_PER_WINDOW starts per 30 s)")
        return false
      }
      BleLog.add("waiting ${wait} ms for Android's scan limit")
      kotlinx.coroutines.delay(wait)
      scanStarts.removeFirst()
    }
    scanStarts.addLast(System.currentTimeMillis())
    true
  }

  private suspend fun scan(context: Context, localName: String, timeoutMs: Long, useFilter: Boolean): BluetoothDevice? {
    if (!awaitScanSlot(maxWaitMs = timeoutMs)) return null
    val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
    val scanner = manager.adapter?.takeIf { it.isEnabled }?.bluetoothLeScanner ?: return null
    val found = CompletableDeferred<BluetoothDevice?>()
    val teslas = mutableSetOf<String>()
    val beacons = mutableSetOf<String>()
    var seen = 0
    val cb = object : ScanCallback() {
      override fun onScanResult(callbackType: Int, result: ScanResult) {
        seen++
        val name = result.scanRecord?.deviceName ?: result.device.name
        if (name != null && TESLA_NAME.matches(name) && teslas.add(name)) BleLog.add("Tesla seen: $name rssi=${result.rssi}")
        if (name == null && isTeslaBeacon(result) && beacons.add(result.device.address)) {
          BleLog.add("Tesla beacon without name seen rssi=${result.rssi}")
        }
        if (name == localName && !found.isCompleted) found.complete(result.device)
      }

      override fun onBatchScanResults(results: MutableList<ScanResult>) {
        results.forEach { onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, it) }
      }

      override fun onScanFailed(errorCode: Int) {
        BleLog.add("scan failed error=$errorCode")
        if (!found.isCompleted) found.complete(null)
      }
    }
    val filters = if (useFilter) listOf(ScanFilter.Builder().setDeviceName(localName).build()) else emptyList()
    val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
    BleLog.add(if (useFilter) "scan with name filter" else "scan without filter")
    scanner.startScan(filters, settings, cb)
    return try {
      withTimeoutOrNull(timeoutMs) { found.await() }.also {
        BleLog.add(if (it != null) "car found" else "not found ($seen advertisements seen)")
      }
    } finally {
      runBestEffort("stop Bluetooth scan") { scanner.stopScan(cb) }
    }
  }

  suspend fun connect(context: Context, device: BluetoothDevice, timeoutMs: Long): BleConnection? {
    val connection = BleConnection(context)
    return if (connection.open(device, timeoutMs)) connection else null
  }
}

package de.juliandigitalproducts.evtriggerflows.core.ble

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class KeyCardCryptoTest {

  @Test
  fun normalizeSecretPreservesExact32Bytes() {
    val exact32 = ByteArray(32) { (it + 1).toByte() }
    val normalized = KeyCardCrypto.normalizeSecret(exact32)
    assertArrayEquals(exact32, normalized)
    assertEquals(32, normalized.size)
  }

  @Test
  fun normalizeSecretStripsLeadingZeroSignByte() {
    val withSign = byteArrayOf(0) + ByteArray(32) { (it + 1).toByte() }
    val normalized = KeyCardCrypto.normalizeSecret(withSign)
    assertEquals(32, normalized.size)
    assertArrayEquals(ByteArray(32) { (it + 1).toByte() }, normalized)
  }

  @Test
  fun normalizeSecretPadsLeadingZeroesWhenLessThan32Bytes() {
    val shortSecret = ByteArray(30) { (it + 1).toByte() }
    val normalized = KeyCardCrypto.normalizeSecret(shortSecret)
    assertEquals(32, normalized.size)
    assertEquals(0.toByte(), normalized[0])
    assertEquals(0.toByte(), normalized[1])
    assertEquals(1.toByte(), normalized[2])
    assertEquals(30.toByte(), normalized[31])
  }
}

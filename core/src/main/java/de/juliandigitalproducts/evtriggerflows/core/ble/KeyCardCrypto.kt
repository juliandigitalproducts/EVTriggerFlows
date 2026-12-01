package de.juliandigitalproducts.evtriggerflows.core.ble

import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.spec.SecretKeySpec

/**
 * Tesla NFC key-card authentication with the device's own card key ([KeyCardKey], separate from the BLE key so
 * the car can add it as a new card). Protocol: ECDH(P-256) with the reader's ephemeral public
 * key, session key = SHA1(sharedSecret)[:16], response = AES-128-ECB(challenge).
 *
 * Ref: github.com/pccr10001/TeslaWearKey, gist darconeous/2cd2de11148e3a75685940158bddf933
 */
object KeyCardCrypto {

  /** 65-byte uncompressed public key (0x04 || X || Y) presented to the reader. */
  fun publicKey(): ByteArray = KeyCardKey.publicKeyBytes()

  /**
   * Normalizes an ECDH shared secret to exactly 32 bytes (BIG_ENDIAN 32 bytes).
   * Strips any leading sign byte (> 32) and zero-pads on the left if truncated (< 32).
   */
  fun normalizeSecret(secret: ByteArray): ByteArray = when {
    secret.size == 32 -> secret
    secret.size > 32 -> secret.copyOfRange(secret.size - 32, secret.size)
    else -> ByteArray(32).also { System.arraycopy(secret, 0, it, 32 - secret.size, secret.size) }
  }

  /**
   * @param readerPublicKey 65-byte uncompressed EC public key from the car's reader.
   * @param challenge16 the 16-byte challenge sent by the reader (after its 65-byte ephemeral key).
   * @return 16-byte AES-ECB ciphertext.
   */
  // ECB on exactly one 16-byte block is what the car's key-card protocol specifies; there is no chaining to protect.
  @android.annotation.SuppressLint("GetInstance")
  fun authenticate(readerPublicKey: ByteArray, challenge16: ByteArray): ByteArray {
    val ka = KeyAgreement.getInstance("ECDH", "AndroidKeyStore")
    ka.init(KeyCardKey.privateKey())
    ka.doPhase(Ec.publicKeyFromUncompressed(readerPublicKey), true)
    val shared = normalizeSecret(ka.generateSecret())
    val key = MessageDigest.getInstance("SHA-1").digest(shared).copyOf(16)
    val cipher = Cipher.getInstance("AES/ECB/NoPadding")
    cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
    return cipher.doFinal(challenge16)
  }
}

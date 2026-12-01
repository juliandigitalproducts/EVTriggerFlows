package de.juliandigitalproducts.evtriggerflows.core.ble

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Code review A7: after an authenticated reply, plain replies of the same domain are ignored (TOFU pinned). */
class SessionReplyTest {
  private val vin = "5YJ3E1EA1KF000001".toByteArray()
  private val key = ByteArray(16) { it.toByte() }
  private val domain = 3

  @Before fun setUp() {
    TofuPinning.clearForTest()
  }

  private fun session() = Session(domain, vin, ByteArray(65), key, ByteArray(16), 5, System.currentTimeMillis())

  private fun plainReply(body: ByteArray) = ParsedResponse(buildProto {
    message(Rm.FROM_DESTINATION, buildProto { enum(DestF.DOMAIN, domain) })
    bytes(Rm.PROTOBUF_BYTES, body)
  })

  private fun encryptedReply(s: Session, body: ByteArray, counter: Int): ParsedResponse {
    val nonce = ByteArray(12) { (it + counter).toByte() }
    val aad = Crypto.sha256(Session.responseMetadata(domain, vin, counter, 0, s.lastHashForTest(), 0))
    val sealed = Crypto.aesGcmEncrypt(key, nonce, body, aad)
    val ct = sealed.copyOfRange(0, sealed.size - 16)
    val tag = sealed.copyOfRange(sealed.size - 16, sealed.size)
    return ParsedResponse(buildProto {
      message(Rm.FROM_DESTINATION, buildProto { enum(DestF.DOMAIN, domain) })
      bytes(Rm.PROTOBUF_BYTES, ct)
      message(Rm.SIGNATURE_DATA, buildProto {
        message(SigF.AES_GCM_RESPONSE, buildProto { bytes(RespF.NONCE, nonce); varint(RespF.COUNTER, counter.toLong()); bytes(RespF.TAG, tag) })
      })
    })
  }

  @Test fun plainRepliesWorkForFirmwareWithoutEncryption() {
    val r = session().readReply(plainReply(byteArrayOf(1, 2)))
    assertTrue(r is ReplyPayload.Plain)
  }

  @Test fun afterAnEncryptedReplyPlainOnesAreIgnored() {
    val s = session()
    s.signedCommand(byteArrayOf(9), ByteArray(16))
    val first = s.readReply(encryptedReply(s, byteArrayOf(7), counter = 1))
    assertTrue(first is ReplyPayload.Decrypted)
    assertEquals(ReplyPayload.AuthFailed, s.readReply(plainReply(byteArrayOf(1))))
  }

  @Test fun tofuPinningPersistsAcrossSessionsForSameVinAndDomain() {
    val s1 = session()
    s1.signedCommand(byteArrayOf(9), ByteArray(16))
    val first = s1.readReply(encryptedReply(s1, byteArrayOf(7), counter = 1))
    assertTrue(first is ReplyPayload.Decrypted)

    val s2 = session()
    assertEquals(ReplyPayload.AuthFailed, s2.readReply(plainReply(byteArrayOf(1))))

    val otherVinSession = Session(domain, "5YJ3E1EA1KF000002".toByteArray(), ByteArray(65), key, ByteArray(16), 5, System.currentTimeMillis())
    assertTrue(otherVinSession.readReply(plainReply(byteArrayOf(1))) is ReplyPayload.Plain)
  }
}

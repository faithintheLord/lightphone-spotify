package com.lightphone.spotify

import com.lightphone.spotify.data.parsePairingPayload
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PairingPayloadTest {
  private val clientId = "a".repeat(32)

  @Test
  fun acceptsV1Payload() {
    val json = """{"v":1,"client_id":"$clientId","refresh_token":"rtok"}"""
    val pairing = parsePairingPayload(json).getOrThrow()
    assertEquals(clientId, pairing.clientId.value)
    assertEquals("rtok", pairing.refreshToken.value)
  }

  @Test
  fun rejectsWrongVersion() {
    val json = """{"v":2,"client_id":"$clientId","refresh_token":"rtok"}"""
    assertTrue(parsePairingPayload(json).isFailure)
  }
}
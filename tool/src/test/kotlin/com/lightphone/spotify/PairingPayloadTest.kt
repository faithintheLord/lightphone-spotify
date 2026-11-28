package com.lightphone.spotify

import com.lightphone.spotify.data.parsePairingPayload
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PairingPayloadTest {
  private val clientId = "a".repeat(32)

  @Test
  fun acceptsV2AuthCodePayload() {
    val json =
      """{"v":2,"client_id":"$clientId","code":"authcode","code_verifier":"verifier","redirect_uri":"https://example.com/pair/"}"""
    val pairing = parsePairingPayload(json).getOrThrow()
    assertEquals(clientId, pairing.clientId.value)
    assertEquals("authcode", pairing.code)
    assertEquals("verifier", pairing.codeVerifier)
    assertEquals("https://example.com/pair/", pairing.redirectUri)
  }

  @Test
  fun rejectsRefreshTokenPayload() {
    val json = """{"v":1,"client_id":"$clientId","refresh_token":"rtok"}"""
    assertTrue(parsePairingPayload(json).isFailure)
  }

  @Test
  fun rejectsWrongVersion() {
    val json =
      """{"v":3,"client_id":"$clientId","code":"c","code_verifier":"v","redirect_uri":"https://example.com/"}"""
    assertTrue(parsePairingPayload(json).isFailure)
  }
}

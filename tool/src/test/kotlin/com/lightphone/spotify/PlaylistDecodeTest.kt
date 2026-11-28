package com.lightphone.spotify

import com.lightphone.spotify.data.PagingDto
import com.lightphone.spotify.data.PlaylistItemDto
import com.lightphone.spotify.data.spotifyJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class PlaylistDecodeTest {
  @Test
  fun playlistItemsPagingDecodesWithItemField() {
    val json =
      """
      {
        "items": [
          {
            "item": {
              "uri": "spotify:track:abc",
              "name": "Hello",
              "artists": [{"name": "World"}],
              "album": {"uri": "spotify:album:xyz", "name": "LP"}
            }
          }
        ],
        "total": 1
      }
      """.trimIndent()
    val paging = spotifyJson.decodeFromString<PagingDto<PlaylistItemDto>>(json)
    assertEquals(1, paging.total)
    val content = assertNotNull(paging.items.single().content())
    assertEquals("spotify:track:abc", content.uri)
    assertEquals("Hello", content.name)
  }

  @Test
  fun playlistItemsAcceptLegacyTrackField() {
    val json =
      """{"items":[{"track":{"uri":"spotify:track:t","name":"Legacy"}}],"total":1}"""
    val paging = spotifyJson.decodeFromString<PagingDto<PlaylistItemDto>>(json)
    assertEquals("Legacy", paging.items.single().content()?.name)
  }
}

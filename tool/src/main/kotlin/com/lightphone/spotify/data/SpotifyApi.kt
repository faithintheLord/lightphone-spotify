package com.lightphone.spotify.data

import com.lightphone.spotify.model.BrowsePage
import com.lightphone.spotify.model.BrowseRow
import com.lightphone.spotify.model.BrowseSection
import com.lightphone.spotify.model.BrowseSource
import com.lightphone.spotify.model.Device
import com.lightphone.spotify.model.PlayRequest
import com.lightphone.spotify.model.Playback
import com.lightphone.spotify.model.Queue
import com.lightphone.spotify.model.SearchResults
import com.lightphone.spotify.model.SpotifyError
import com.lightphone.spotify.model.SpotifyUri
import com.lightphone.spotify.model.Track
import com.lightphone.spotify.model.UserProfile
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString

class SpotifyApi(
    private val auth: SpotifyAuth,
    private val client: HttpClient = defaultClient(),
) {
    suspend fun profile(): UserProfile {
        val text = getText("/v1/me")
        return spotifyJson.decodeFromString<UserDto>(text).toProfile()
    }

    suspend fun playback(): Playback {
        val response = raw { token -> client.get("$API/v1/me/player") { bearer(token) } }
        return when (response.status) {
            HttpStatusCode.NoContent -> Playback.Idle
            HttpStatusCode.OK -> spotifyJson.decodeFromString<PlayerDto>(response.bodyAsText()).toPlayback()
            else -> throw mapError(response)
        }
    }

    suspend fun devices(): List<Device> {
        val text = getText("/v1/me/player/devices")
        return spotifyJson.decodeFromString<DevicesResponseDto>(text).devices.map { it.toDevice() }
    }

    suspend fun queue(): Queue {
        val text = getText("/v1/me/player/queue")
        return spotifyJson.decodeFromString<QueueDto>(text).toQueue()
    }

    suspend fun search(query: String): SearchResults {
        val text = getText("/v1/search", "q" to query, "type" to "track,artist,album,playlist", "limit" to "10")
        val dto = spotifyJson.decodeFromString<SearchResponseDto>(text)
        return SearchResults(
            query = query,
            tracks = dto.tracks?.items.orEmpty().map { it.toTrack() },
            artists = dto.artists?.items.orEmpty().map { it.toArtist() },
            albums = dto.albums?.items.orEmpty().map { it.toAlbum() },
            playlists = dto.playlists?.items.orEmpty().map { it.toPlaylist() },
        )
    }

    suspend fun browse(source: BrowseSource): BrowsePage = when (source) {
        is BrowseSource.Album -> albumPage(source.uri, source.name)
        is BrowseSource.Playlist -> playlistPage(source.uri, source.name)
        is BrowseSource.Artist -> artistPage(source.uri, source.name)
        BrowseSource.Playlists -> libraryPlaylists()
        BrowseSource.LikedSongs -> likedSongs()
        BrowseSource.SavedAlbums -> savedAlbums()
        BrowseSource.FollowedArtists -> followedArtists()
        BrowseSource.RecentlyPlayed -> recentlyPlayed()
        BrowseSource.TopTracks -> topTracks()
        BrowseSource.TopArtists -> topArtists()
        is BrowseSource.Search -> searchPage(source.query)
    }

    suspend fun play(request: PlayRequest) {
        val body = when (request) {
            is PlayRequest.Context -> PlayBody(
                contextUri = request.contextUri.value,
                offset = request.offset?.let { PlayOffset(uri = it.value) },
            )
            is PlayRequest.Tracks -> PlayBody(
                uris = request.uris.map { it.value },
                offset = request.offset?.let { PlayOffset(uri = it.value) },
            )
        }
        putBody("/v1/me/player/play", spotifyJson.encodeToString(body))
    }

    suspend fun resume() = put("/v1/me/player/play")
    suspend fun pause() = put("/v1/me/player/pause")
    suspend fun next() = post("/v1/me/player/next")
    suspend fun previous() = post("/v1/me/player/previous")
    suspend fun shuffle(state: Boolean) = put("/v1/me/player/shuffle", "state" to state.toString())
    suspend fun repeat(mode: String) = put("/v1/me/player/repeat", "state" to mode)
    suspend fun volume(percent: Int) = put("/v1/me/player/volume", "volume_percent" to percent.coerceIn(0, 100).toString())
    suspend fun transfer(deviceId: String, play: Boolean = true) =
        putBody("/v1/me/player", spotifyJson.encodeToString(TransferBody(listOf(deviceId), play)))

    suspend fun saveToLibrary(uri: SpotifyUri) {
        val response = raw { token ->
            client.put("$API/v1/me/library") {
                bearer(token)
                parameter("uris", uri.value)
            }
        }
        ensureOk(response)
    }

    suspend fun removeFromLibrary(uri: SpotifyUri) {
        val response = raw { token ->
            client.delete("$API/v1/me/library") {
                bearer(token)
                parameter("uris", uri.value)
            }
        }
        ensureOk(response)
    }

    private suspend fun albumPage(uri: SpotifyUri, title: String): BrowsePage {
        val id = uri.value.removePrefix("spotify:album:")
        val dto = spotifyJson.decodeFromString<AlbumDto>(getText("/v1/albums/$id"))
        val tracks = dto.tracks?.items.orEmpty().map { BrowseRow.TrackRow(it.toTrack()) }
        return BrowsePage(
            title = title.ifBlank { dto.name },
            subtitle = dto.artists.joinToString { it.name },
            playContextUri = uri,
            sections = listOf(BrowseSection("Tracks", tracks)),
            truncatedNote = dto.tracks?.total?.let { if (it > tracks.size) "Showing ${tracks.size} of $it" else null },
        )
    }

    private suspend fun playlistPage(uri: SpotifyUri, title: String): BrowsePage {
        val id = uri.value.removePrefix("spotify:playlist:")
        val meta = spotifyJson.decodeFromString<PlaylistMetaDto>(getText("/v1/playlists/$id"))
        val paging = spotifyJson.decodeFromString<PagingDto<PlaylistItemDto>>(
            getText("/v1/playlists/$id/items", "limit" to "50"),
        )
        val rows = paging.items.mapNotNull { row ->
            val item = row.content() ?: return@mapNotNull null
            val trackUri = item.uri ?: return@mapNotNull null
            val name = item.name ?: return@mapNotNull null
            BrowseRow.TrackRow(
                Track(
                    uri = SpotifyUri(trackUri),
                    name = name,
                    artistNames = item.artists.orEmpty().joinToString { it.name },
                    albumName = item.album?.name.orEmpty(),
                    albumUri = item.album?.uri?.let { SpotifyUri(it) },
                ),
            )
        }
        return BrowsePage(
            title = title.ifBlank { meta.name },
            subtitle = meta.owner?.name,
            playContextUri = uri,
            sections = listOf(
                BrowseSection(
                    "Tracks",
                    rows,
                    note = if (rows.isEmpty()) "Tracks load for playlists you own or collaborate on." else null,
                ),
            ),
            truncatedNote = paging.total?.let { if (it > rows.size) "Showing ${rows.size} of $it" else null },
        )
    }

    private suspend fun artistPage(uri: SpotifyUri, title: String): BrowsePage {
        val id = uri.value.removePrefix("spotify:artist:")
        val dto = spotifyJson.decodeFromString<PagingDto<SimplifiedAlbumDto>>(getText("/v1/artists/$id/albums", "limit" to "50"))
        val rows = dto.items.map { BrowseRow.AlbumRow(it.toAlbum()) }
        return BrowsePage(
            title = title,
            sections = listOf(BrowseSection("Albums", rows)),
            truncatedNote = dto.total?.let { if (it > rows.size) "Showing ${rows.size} of $it" else null },
        )
    }

    private suspend fun libraryPlaylists(): BrowsePage {
        val dto = spotifyJson.decodeFromString<PagingDto<SimplifiedPlaylistDto>>(getText("/v1/me/playlists", "limit" to "50"))
        val rows = dto.items.map { BrowseRow.PlaylistRow(it.toPlaylist()) }
        return BrowsePage(
            title = "Playlists",
            sections = listOf(BrowseSection("", rows)),
            truncatedNote = dto.total?.let { if (it > rows.size) "Showing ${rows.size} of $it" else null },
        )
    }

    private suspend fun likedSongs(): BrowsePage {
        val dto = spotifyJson.decodeFromString<PagingDto<TrackWrapperDto>>(getText("/v1/me/tracks", "limit" to "50"))
        val rows = dto.items.map { BrowseRow.TrackRow(it.track.toTrack()) }
        return BrowsePage(
            title = "Liked Songs",
            sections = listOf(BrowseSection("", rows)),
            truncatedNote = dto.total?.let { if (it > rows.size) "Showing ${rows.size} of $it" else null },
        )
    }

    private suspend fun savedAlbums(): BrowsePage {
        val dto = spotifyJson.decodeFromString<PagingDto<AlbumWrapperDto>>(getText("/v1/me/albums", "limit" to "50"))
        val rows = dto.items.map { BrowseRow.AlbumRow(it.album.toAlbum()) }
        return BrowsePage(
            title = "Saved Albums",
            sections = listOf(BrowseSection("", rows)),
            truncatedNote = dto.total?.let { if (it > rows.size) "Showing ${rows.size} of $it" else null },
        )
    }

    private suspend fun followedArtists(): BrowsePage {
        val dto = spotifyJson.decodeFromString<FollowingResponseDto>(getText("/v1/me/following", "type" to "artist", "limit" to "50"))
        val rows = dto.artists.items.map { BrowseRow.ArtistRow(it.toArtist()) }
        return BrowsePage(
            title = "Artists",
            sections = listOf(BrowseSection("", rows)),
            truncatedNote = dto.artists.total?.let { if (it > rows.size) "Showing ${rows.size} of $it" else null },
        )
    }

    private suspend fun recentlyPlayed(): BrowsePage {
        val dto = spotifyJson.decodeFromString<RecentlyPlayedDto>(getText("/v1/me/player/recently-played", "limit" to "50"))
        val rows = dto.items.mapNotNull { row -> row.track?.toTrack()?.let { BrowseRow.TrackRow(it) } }
        return BrowsePage(title = "Recently Played", sections = listOf(BrowseSection("", rows)))
    }

    private suspend fun topTracks(): BrowsePage {
        val dto = spotifyJson.decodeFromString<PagingDto<TrackDto>>(getText("/v1/me/top/tracks", "limit" to "50"))
        val rows = dto.items.map { BrowseRow.TrackRow(it.toTrack()) }
        return BrowsePage(title = "Top Songs", sections = listOf(BrowseSection("", rows)))
    }

    private suspend fun topArtists(): BrowsePage {
        val dto = spotifyJson.decodeFromString<PagingDto<SimplifiedArtistDto>>(getText("/v1/me/top/artists", "limit" to "50"))
        val rows = dto.items.map { BrowseRow.ArtistRow(it.toArtist()) }
        return BrowsePage(title = "Top Artists", sections = listOf(BrowseSection("", rows)))
    }

    private suspend fun searchPage(query: String): BrowsePage {
        val results = search(query)
        return BrowsePage(
            title = "Search",
            subtitle = query,
            sections = listOf(
                BrowseSection("Songs", results.tracks.map { BrowseRow.TrackRow(it) }),
                BrowseSection("Artists", results.artists.map { BrowseRow.ArtistRow(it) }),
                BrowseSection("Albums", results.albums.map { BrowseRow.AlbumRow(it) }),
                BrowseSection("Playlists", results.playlists.map { BrowseRow.PlaylistRow(it) }),
            ),
        )
    }

    private suspend fun getText(path: String, vararg params: Pair<String, String>): String {
        val response = raw { token ->
            client.get("$API$path") {
                bearer(token)
                params.forEach { (k, v) -> parameter(k, v) }
            }
        }
        ensureOk(response)
        return response.bodyAsText()
    }

    private suspend fun put(path: String, vararg params: Pair<String, String>) {
        val response = raw { token ->
            client.put("$API$path") {
                bearer(token)
                params.forEach { (k, v) -> parameter(k, v) }
            }
        }
        ensureOk(response)
    }

    private suspend fun post(path: String) {
        val response = raw { token -> client.post("$API$path") { bearer(token) } }
        ensureOk(response)
    }

    private suspend fun putBody(path: String, json: String) {
        val response = raw { token ->
            client.put("$API$path") {
                bearer(token)
                header(HttpHeaders.ContentType, "application/json")
                setBody(json)
            }
        }
        ensureOk(response)
    }

    private suspend fun raw(block: suspend (String) -> HttpResponse): HttpResponse {
        return try {
            var token = auth.getAccessToken()
            var response = block(token)
            if (response.status == HttpStatusCode.Unauthorized) {
                token = auth.getAccessToken(forceRefresh = true)
                response = block(token)
            }
            response
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (e: SpotifyError) {
            throw e
        } catch (_: Exception) {
            throw SpotifyError.Network
        }
    }

    private fun io.ktor.client.request.HttpRequestBuilder.bearer(token: String) {
        header(HttpHeaders.Authorization, "Bearer $token")
    }

    private suspend fun ensureOk(response: HttpResponse) {
        if (response.status.isSuccess() || response.status == HttpStatusCode.NoContent) return
        throw mapError(response)
    }

    private suspend fun mapError(response: HttpResponse): SpotifyError {
        val body = runCatching { response.bodyAsText() }.getOrNull()
        val dto = body?.let { runCatching { spotifyJson.decodeFromString<SpotifyErrorBodyDto>(it) }.getOrNull() }
        val message = dto?.error?.message.orEmpty()
        val reason = dto?.error?.reason.orEmpty()
        if (response.status == HttpStatusCode.TooManyRequests && reason == "QUOTA_EXCEEDED") {
            return SpotifyError.QuotaExceeded
        }
        if (response.status == HttpStatusCode.TooManyRequests) {
            val retry = response.headers[HttpHeaders.RetryAfter]?.toIntOrNull()
            return SpotifyError.RateLimited(retry)
        }
        if (reason.equals("NO_ACTIVE_DEVICE", ignoreCase = true) ||
            message.contains("NO_ACTIVE_DEVICE", ignoreCase = true)
        ) {
            return SpotifyError.NoActiveDevice
        }
        if (reason.equals("PREMIUM_REQUIRED", ignoreCase = true) ||
            message.contains("PREMIUM_REQUIRED", ignoreCase = true)
        ) {
            return SpotifyError.PremiumRequired
        }
        return SpotifyError.Unexpected(response.status.value, body)
    }

    companion object {
        private const val API = "https://api.spotify.com"

        private fun defaultClient() = HttpClient(OkHttp) {
            install(ContentNegotiation) { json(spotifyJson) }
            install(HttpTimeout) {
                requestTimeoutMillis = 30_000
                connectTimeoutMillis = 15_000
            }
        }
    }
}

@Serializable
private data class PlayBody(
    @SerialName("context_uri") val contextUri: String? = null,
    val uris: List<String>? = null,
    val offset: PlayOffset? = null,
)

@Serializable
private data class PlayOffset(val uri: String? = null, val position: Int? = null)

@Serializable
private data class TransferBody(
    @SerialName("device_ids") val deviceIds: List<String>,
    val play: Boolean,
)

@Serializable private data class TrackWrapperDto(val track: TrackDto)
@Serializable private data class AlbumWrapperDto(val album: SimplifiedAlbumDto)
@Serializable private data class FollowingResponseDto(val artists: PagingDto<SimplifiedArtistDto>)
@Serializable private data class RecentlyPlayedDto(val items: List<RecentlyPlayedItemDto>)
@Serializable private data class RecentlyPlayedItemDto(val track: TrackDto?)
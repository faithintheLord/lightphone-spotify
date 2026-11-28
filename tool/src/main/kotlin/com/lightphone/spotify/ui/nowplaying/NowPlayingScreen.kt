package com.lightphone.spotify.ui.nowplaying

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.lightphone.spotify.model.NowPlayingItem
import com.lightphone.spotify.model.Playback
import com.lightphone.spotify.ui.browse.BrowseScreen
import com.lightphone.spotify.ui.queue.QueueScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightFullscreenModal
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

class NowPlayingScreen(sealedActivity: SealedLightActivity) :
    LightScreen<Unit, NowPlayingViewModel>(sealedActivity) {

    override val viewModelClass: Class<NowPlayingViewModel> = NowPlayingViewModel::class.java
    override fun createViewModel(): NowPlayingViewModel = NowPlayingViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()
        val active = state.playback as? Playback.Active

        LightTheme(colors = themeColors) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightThemeTokens.colors.background),
                ) {
                    LightTopBar(
                        leftButton = LightBarButton.LightIcon(
                            icon = com.thelightphone.sdk.ui.LightIcons.BACK,
                            onClick = { goBack() },
                        ),
                        center = LightTopBarCenter.Text("Now Playing"),
                    )
                    LightScrollView(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 1f.gridUnitsAsDp()),
                    ) {
                        when {
                            state.isLoading -> LightText("Loading…", variant = LightTextVariant.Copy)
                            active == null -> LightText("Nothing playing on Spotify.", variant = LightTextVariant.Copy)
                            else -> {
                                val (title, subtitle, album) = labelFor(active.item)
                                LightText(title, variant = LightTextVariant.Heading)
                                LightText(subtitle, variant = LightTextVariant.Copy)
                                LightText(album, variant = LightTextVariant.Detail, lighten = true)
                                active.device?.let {
                                    LightText("Device: ${it.name}", variant = LightTextVariant.Detail)
                                }
                                val progress = formatMs(state.displayProgressMs)
                                val duration = formatMs(active.durationMs)
                                LightText("$progress / $duration", variant = LightTextVariant.Copy)
                                menuRow("Up Next") { navigateTo(screenFactory = { QueueScreen(it) }) }
                                viewModel.albumSource()?.let { src ->
                                    menuRow("Go to album") { navigateTo(screenFactory = { BrowseScreen(it, src) }) }
                                }
                                menuRow("Shuffle: ${if (active.shuffle) "on" else "off"}") { viewModel.toggleShuffle() }
                                menuRow("Repeat: ${active.repeatMode.name.lowercase()}") { viewModel.cycleRepeat() }
                            }
                        }
                    }
                    if (active != null) {
                        LightBottomBar(
                            listOf(
                                LightBarButton.Text("PREV", onClick = viewModel::previous),
                                LightBarButton.Text(if (active.isPlaying) "PAUSE" else "PLAY", onClick = viewModel::togglePlay),
                                LightBarButton.Text("NEXT", onClick = viewModel::next),
                            ),
                        )
                    }
                }
                state.message?.let { LightFullscreenModal(it, onClose = viewModel::dismissMessage) }
            }
        }
    }

    @Composable
    private fun menuRow(label: String, onClick: () -> Unit) {
        LightText(
            text = label,
            variant = LightTextVariant.Heading,
            modifier = Modifier
                .fillMaxWidth()
                .lightClickable(onClick = onClick)
                .padding(vertical = 0.75f.gridUnitsAsDp()),
        )
    }

    private fun labelFor(item: NowPlayingItem): Triple<String, String, String> = when (item) {
        is NowPlayingItem.Song -> Triple(item.track.name, item.track.artistNames, item.track.albumName)
        is NowPlayingItem.Podcast -> Triple(item.episode.name, item.episode.showName, "Episode")
    }

    private fun formatMs(ms: Long): String {
        val totalSec = (ms / 1000).toInt()
        val min = totalSec / 60
        val sec = totalSec % 60
        return "%d:%02d".format(min, sec)
    }
}
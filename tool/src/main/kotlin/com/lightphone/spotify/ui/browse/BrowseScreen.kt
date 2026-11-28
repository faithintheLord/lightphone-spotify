package com.lightphone.spotify.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.lightphone.spotify.model.BrowseRow
import com.lightphone.spotify.model.BrowseSource
import com.lightphone.spotify.ui.components.BrowsePageContent
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightFullscreenModal
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp

class BrowseScreen(
    sealedActivity: SealedLightActivity,
    private val source: BrowseSource,
) : LightScreen<Unit, BrowseViewModel>(sealedActivity) {

    override val viewModelClass: Class<BrowseViewModel>
        get() = BrowseViewModel::class.java

    override fun createViewModel(): BrowseViewModel = BrowseViewModel(lightContext, source)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()

        LightTheme(colors = themeColors) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightThemeTokens.colors.background),
                ) {
                    LightTopBar(
                        leftButton = com.thelightphone.sdk.ui.LightBarButton.LightIcon(
                            icon = com.thelightphone.sdk.ui.LightIcons.BACK,
                            onClick = { goBack() },
                        ),
                        center = LightTopBarCenter.Text(state.title),
                        modifier = Modifier.padding(bottom = 0.5f.gridUnitsAsDp()),
                    )
                    BrowsePageContent(
                        page = state.page ?: com.lightphone.spotify.model.BrowsePage(state.title, sections = emptyList()),
                        isLoading = state.isLoading,
                        errorMessage = state.errorMessage,
                        onRowClick = ::onRow,
                        modifier = Modifier.weight(1f),
                    )
                    if (state.page?.playContextUri != null && !state.isLoading) {
                        LightBottomBar(
                            listOf(LightBarButton.Text("PLAY", onClick = viewModel::playCollection)),
                        )
                    }
                }
                state.actionMessage?.let {
                    LightFullscreenModal(message = it, onClose = viewModel::dismissAction)
                }
            }
        }
    }

    private fun onRow(row: BrowseRow) {
        viewModel.childSourceForRow(row)?.let { child ->
            navigateTo(screenFactory = { BrowseScreen(it, child) })
            return
        }
        viewModel.onRow(row)
    }
}
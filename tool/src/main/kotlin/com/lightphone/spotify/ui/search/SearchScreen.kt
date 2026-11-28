package com.lightphone.spotify.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import com.lightphone.spotify.model.BrowseSource
import com.lightphone.spotify.ui.browse.BrowseScreen
import com.thelightphone.sdk.LightScreen
import com.thelightphone.sdk.SealedLightActivity
import com.thelightphone.sdk.rememberKeyboardOptions
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightIcons
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextInputEditor
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightTheme
import com.thelightphone.sdk.ui.LightThemeController
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp

class SearchScreen(sealedActivity: SealedLightActivity) : LightScreen<String, SearchViewModel>(sealedActivity) {
    override val viewModelClass: Class<SearchViewModel> = SearchViewModel::class.java
    override fun createViewModel(): SearchViewModel = SearchViewModel(lightContext)

    @Composable
    override fun Content() {
        val themeColors by LightThemeController.colors.collectAsState()
        val state by viewModel.state.collectAsState()
        val keyboardOptionsFlow = rememberKeyboardOptions()

        LaunchedEffect(state.navigateQuery) {
            val q = state.navigateQuery ?: return@LaunchedEffect
            navigateTo(screenFactory = { BrowseScreen(it, BrowseSource.Search(q)) })
            viewModel.consumeNavigate()
        }

        LightTheme(colors = themeColors) {
            if (state.showEditor) {
                key(state.editorSession) {
                    val textState = rememberTextFieldState(state.query)
                    LightTextInputEditor(
                        title = "Search",
                        editorKey = state.editorSession,
                        keyboardOptionsFlow = keyboardOptionsFlow,
                        state = textState,
                        onSubmit = viewModel::submitQuery,
                        onBack = viewModel::cancelEditor,
                        submitIcon = LightIcons.SEARCH,
                        showBackButton = true,
                        modifier = Modifier.fillMaxSize().background(LightThemeTokens.colors.background),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LightThemeTokens.colors.background),
                ) {
                    LightTopBar(
                        leftButton = LightBarButton.LightIcon(icon = LightIcons.BACK, onClick = { goBack() }),
                        center = LightTopBarCenter.Text("Search"),
                    )
                    LightText(
                        text = if (state.query.isBlank()) "TAP TO SEARCH" else state.query,
                        variant = LightTextVariant.Heading,
                        modifier = Modifier
                            .padding(horizontal = 1f.gridUnitsAsDp())
                            .clickable { viewModel.openEditor() }
                            .padding(bottom = 1f.gridUnitsAsDp()),
                    )
                    if (state.isSearching) {
                        LightScrollView(Modifier.weight(1f).fillMaxWidth().padding(start = 1f.gridUnitsAsDp())) {
                            LightText("Searching…", variant = LightTextVariant.Copy)
                        }
                    } else if (state.errorMessage != null) {
                        LightScrollView(Modifier.weight(1f).fillMaxWidth().padding(start = 1f.gridUnitsAsDp())) {
                            LightText(state.errorMessage!!, variant = LightTextVariant.Copy)
                        }
                    }
                }
            }
        }
    }

}
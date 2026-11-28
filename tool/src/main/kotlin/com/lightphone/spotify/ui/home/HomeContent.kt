package com.lightphone.spotify.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thelightphone.sdk.ui.LightBarButton
import com.thelightphone.sdk.ui.LightBottomBar
import com.thelightphone.sdk.ui.LightLazyScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.LightThemeTokens
import com.thelightphone.sdk.ui.LightTopBar
import com.thelightphone.sdk.ui.LightTopBarCenter
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

const val PAIR_PAGE_URL = "faithinthelord.github.io/lightphone-spotify/pair"

@Composable
fun HomeContent(
    isPaired: Boolean,
    onScan: () -> Unit,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(LightThemeTokens.colors.background),
    ) {
        LightTopBar(center = LightTopBarCenter.Text("Remote"))
        if (!isPaired) {
            LightText(
                text = "On a computer, open\n$PAIR_PAGE_URL\nSign in to Spotify, then scan the QR code.",
                variant = LightTextVariant.Copy,
                modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp(), vertical = 1f.gridUnitsAsDp()),
            )
            LightBottomBar(listOf(LightBarButton.Text("SCAN", onClick = onScan)))
        } else {
            val items = listOf(
                "Now Playing" to "now",
                "Search" to "search",
                "Library" to "library",
                "Devices" to "devices",
                "Account" to "account",
            )
            LightLazyScrollView(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(start = 1f.gridUnitsAsDp()),
                uniformItemHeightGridUnits = 2.5f,
            ) {
                items(items) { (label, route) ->
                    LightText(
                        text = label,
                        variant = LightTextVariant.Heading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .lightClickable { onNavigate(route) }
                            .padding(vertical = 0.75f.gridUnitsAsDp()),
                    )
                }
            }
        }
    }
}
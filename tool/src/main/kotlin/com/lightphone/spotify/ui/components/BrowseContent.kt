package com.lightphone.spotify.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.lightphone.spotify.model.BrowsePage
import com.lightphone.spotify.model.BrowseRow
import com.lightphone.spotify.ui.labelForRow
import com.thelightphone.sdk.ui.LightLazyScrollView
import com.thelightphone.sdk.ui.LightScrollView
import com.thelightphone.sdk.ui.LightText
import com.thelightphone.sdk.ui.LightTextVariant
import com.thelightphone.sdk.ui.gridUnitsAsDp
import com.thelightphone.sdk.ui.lightClickable

private const val ROW_HEIGHT = 3.5f

@Composable
fun BrowsePageContent(
    page: BrowsePage,
    isLoading: Boolean,
    errorMessage: String?,
    onRowClick: (BrowseRow) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        isLoading -> {
            LightScrollView(modifier = modifier.fillMaxSize()) {
                LightText(text = "Loading…", variant = LightTextVariant.Copy)
            }
        }
        errorMessage != null -> {
            LightScrollView(modifier = modifier.fillMaxSize()) {
                LightText(text = errorMessage, variant = LightTextVariant.Copy)
            }
        }
        else -> {
            Column(modifier = modifier.fillMaxSize()) {
                page.subtitle?.let {
                    LightText(
                        text = it,
                        variant = LightTextVariant.Detail,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp(), vertical = 0.5f.gridUnitsAsDp()),
                    )
                }
                page.truncatedNote?.let {
                    LightText(
                        text = it,
                        variant = LightTextVariant.Detail,
                        lighten = true,
                        modifier = Modifier.padding(horizontal = 1f.gridUnitsAsDp()),
                    )
                }
                val rows = page.sections.flatMap { section ->
                    buildList {
                        if (section.heading.isNotBlank()) add(SectionHeader(section.heading, section.note))
                        section.rows.forEach { add(DataRow(it)) }
                    }
                }
                LightLazyScrollView(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 1f.gridUnitsAsDp()),
                    uniformItemHeightGridUnits = ROW_HEIGHT,
                ) {
                    items(
                        rows.size,
                        key = { index -> "${index}:${rows[index].key}" },
                    ) { index ->
                        when (val item = rows[index]) {
                            is SectionHeader -> LightText(
                                text = item.heading + (item.note?.let { "\n$it" } ?: ""),
                                variant = LightTextVariant.Heading,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(ROW_HEIGHT.gridUnitsAsDp())
                                    .padding(vertical = 0.5f.gridUnitsAsDp()),
                            )
                            is DataRow -> LightText(
                                text = labelForRow(item.row),
                                variant = LightTextVariant.Detail,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(ROW_HEIGHT.gridUnitsAsDp())
                                    .lightClickable { onRowClick(item.row) }
                                    .padding(vertical = 0.5f.gridUnitsAsDp()),
                            )
                        }
                    }
                }
            }
        }
    }
}

private sealed interface ListItem {
    val key: String
}

private data class SectionHeader(val heading: String, val note: String?) : ListItem {
    override val key: String = "h:$heading"
}

private data class DataRow(val row: BrowseRow) : ListItem {
    override val key: String = when (row) {
        is BrowseRow.TrackRow -> "t:${row.track.uri.value}"
        is BrowseRow.AlbumRow -> "a:${row.album.uri.value}"
        is BrowseRow.ArtistRow -> "r:${row.artist.uri.value}"
        is BrowseRow.PlaylistRow -> "p:${row.playlist.uri.value}"
    }
}
package com.bytecoder.galleria.feature.recent.component

import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.domain.model.MediaItem
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Immutable
private data class MediaDaySection(
    val dayMillis: Long,
    val title: String,
    val dateLabel: String,
    val items: List<MediaItem>,
)

@Composable
fun RecentMediaGrid(
    media: List<MediaItem>,
    onMediaClicked: (MediaItem) -> Unit,
    onMediaLongPressed: (MediaItem) -> Unit,
    selectedIds: Set<Long> = emptySet(),
    columns: Int = 3,
    onColumnsChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    val transformState = rememberTransformableState { zoomChange, _, _ ->
        scale *= zoomChange
        if (scale > 1.35f) {
            if (columns > 2) {
                onColumnsChanged(columns - 1)
                scale = 1f
            }
        } else if (scale < 0.7f) {
            if (columns < 5) {
                onColumnsChanged(columns + 1)
                scale = 1f
            }
        }
    }

    val sections = remember(media) {
        if (media.isEmpty()) return@remember emptyList()
        val calendar = Calendar.getInstance()
        val formatter = SimpleDateFormat("MMM d", Locale.getDefault())
        val today = startOfDay(System.currentTimeMillis() / 1000L, calendar)
        val yesterday = today - 24L * 60L * 60L * 1000L
        val grouped = LinkedHashMap<Long, MutableList<MediaItem>>()
        for (i in media.indices) {
            val item = media[i]
            val day = startOfDay(item.dateAddedSeconds, calendar)
            grouped.getOrPut(day) { ArrayList() }.add(item)
        }
        grouped.map { (day, dayMedia) ->
            val dateLabel = formatter.format(Date(day))
            val title = when (day) {
                today -> "Today"
                yesterday -> "Yesterday"
                else -> dateLabel
            }
            MediaDaySection(
                dayMillis = day,
                title = title,
                dateLabel = dateLabel,
                items = dayMedia,
            )
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier
            .fillMaxSize()
            .transformable(transformState),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        sections.forEach { section ->
            item(
                key = "header_${section.dayMillis}",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "header",
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(section.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(section.dateLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(
                items = section.items,
                key = { it.id },
                contentType = { "media" },
            ) { item ->
                RecentMediaItem(
                    item = item,
                    isSelectedProvider = { item.id in selectedIds },
                    onClick = { onMediaClicked(item) },
                    onLongClick = { onMediaLongPressed(item) },
                )
            }
        }
    }
}

private fun startOfDay(seconds: Long, calendar: Calendar): Long {
    calendar.timeInMillis = seconds * 1000L
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}

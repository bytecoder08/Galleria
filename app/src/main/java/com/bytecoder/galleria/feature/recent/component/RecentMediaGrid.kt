package com.bytecoder.galleria.feature.recent.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.domain.model.MediaItem

@Composable
fun RecentMediaGrid(
    media: List<MediaItem>,
    onMediaClicked: (MediaItem) -> Unit,
    onMediaLongPressed: (MediaItem) -> Unit,
    selectedIds: Set<Long> = emptySet(),
    columns: Int = 3,
    modifier: Modifier = Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        media.groupBy { startOfDay(it.dateAddedSeconds) }.forEach { (day, dayMedia) ->
            item(span = { GridItemSpan(maxLineSpan) }) {
                val title = dayTitle(day)
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(title.first, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(title.second, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(dayMedia, key = { it.id }) { item ->
                RecentMediaItem(item = item, selected = item.id in selectedIds, onClick = { onMediaClicked(item) }, onLongClick = { onMediaLongPressed(item) })
            }
        }
    }
}

private fun startOfDay(seconds: Long): Long {
    val calendar = Calendar.getInstance().apply { timeInMillis = seconds * 1000L }
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)
    return calendar.timeInMillis
}

private fun dayTitle(dayMillis: Long): Pair<String, String> {
    val today = startOfDay(System.currentTimeMillis() / 1000L)
    val title = when (dayMillis) {
        today -> "Today"
        today - 24L * 60L * 60L * 1000L -> "Yesterday"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(dayMillis))
    }
    return title to SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(dayMillis))
}

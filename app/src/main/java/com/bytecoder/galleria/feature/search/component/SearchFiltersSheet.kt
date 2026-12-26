package com.bytecoder.galleria.feature.search.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppFilterChip

@Composable
fun SearchFiltersSheet(
    initialType: String = "All",
    initialRange: String = "Any time",
    onChanged: (type: String, range: String, location: String, person: String, tag: String) -> Unit,
) {
    var selectedType by remember(initialType) { mutableStateOf(initialType) }
    var selectedRange by remember(initialRange) { mutableStateOf(initialRange) }
    var selectedLocation by remember { mutableStateOf("Any location") }
    var selectedPerson by remember { mutableStateOf("Any person") }
    var selectedTag by remember { mutableStateOf("Any tag") }

    fun notify() = onChanged(selectedType, selectedRange, selectedLocation, selectedPerson, selectedTag)

    Column(
        modifier = Modifier.padding(bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Media type", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf("All", "Photos", "Videos").forEach { type ->
                AppFilterChip(selected = selectedType == type, label = type, onClick = { selectedType = type; notify() })
            }
        }

        Text("Date", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        FilterSelectRow(Icons.Default.DateRange, selectedRange, listOf("Any time", "This year", "This month")) { selectedRange = it; notify() }

        Text("Location", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        FilterSelectRow(Icons.Default.LocationOn, selectedLocation, listOf("Any location", "Camera locations", "Places")) { selectedLocation = it; notify() }

        Text("People", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        FilterSelectRow(Icons.Default.PersonOutline, selectedPerson, listOf("Any person", "People albums", "Unidentified")) { selectedPerson = it; notify() }

        Text("Tags", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        FilterSelectRow(Icons.Default.LocalOffer, selectedTag, listOf("Any tag", "Favorites", "Screenshots")) { selectedTag = it; notify() }
    }
}

@Composable
private fun FilterSelectRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    options: List<String>,
    onSelected: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded },
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(end = 12.dp))
                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Icon(Icons.Default.ExpandMore, contentDescription = "Choose $value", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (expanded) {
                options.forEach { option ->
                    Text(
                        text = option,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (option == value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                onSelected(option)
                                expanded = false
                            }
                            .padding(start = 48.dp, top = 8.dp, bottom = 8.dp),
                    )
                }
            }
        }
    }
}

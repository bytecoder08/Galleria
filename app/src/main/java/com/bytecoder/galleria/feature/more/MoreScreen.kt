package com.bytecoder.galleria.feature.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppGalleryTopBar
import com.bytecoder.galleria.domain.model.LocalProfile
import com.bytecoder.galleria.core.di.AppContainer

@Composable
@androidx.compose.material3.ExperimentalMaterial3Api
fun MoreScreen(
    appContainer: AppContainer,
    profile: LocalProfile,
    onOpenLibrary: (String) -> Unit,
    onOpenVault: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDetail: (String) -> Unit,
    onOpenSpecial: (String) -> Unit,
    onSearch: () -> Unit = {},
) {
    val groups = listOf(
        "Your library" to listOf("Favorites" to "Your favorite memories", "Memories" to "Revisit special moments", "People" to "Browse memories by person", "Places" to "Browse memories by location"),
        "Manage media" to listOf("Downloads" to "Media saved to your device", "Archived" to "Memories you have hidden", "Recycle Bin" to "Recently removed media", "Camera collection" to "Photos from your camera", "WhatsApp collection" to "Photos shared through WhatsApp"),
        "Private space" to listOf("Vault" to "Keep private media secure"),
    )
    Column(Modifier.fillMaxSize()) {
        AppGalleryTopBar(
            title = "More",
            onSearch = onSearch,
            profile = profile,
            onProfileItemSelected = { item ->
                    when (item) {
                        "Settings" -> onOpenSettings()
                        "What's new" -> onOpenSpecial("What's new")
                        else -> onOpenDetail(item)
                    }
                },
        )
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Text("Everything in one place", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 16.dp, bottom = 24.dp)) {
            groups.forEach { (groupTitle, actions) ->
                item { Text(groupTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
                items(actions) { (title, subtitle) ->
                    AppActionRow(title = title, subtitle = subtitle, leadingContent = {
                        Icon(
                            imageVector = when (title) {
                                "Favorites" -> Icons.Default.Favorite
                                "Memories" -> Icons.Default.AutoAwesome
                                "People" -> Icons.Default.People
                                "Places" -> Icons.Default.Place
                                "Downloads" -> Icons.Default.Download
                                "Archived" -> Icons.Default.Archive
                                "Recycle Bin" -> Icons.Default.Delete
                                "Vault" -> Icons.Default.Lock
                                "Camera collection" -> Icons.Default.PhotoCamera
                                "WhatsApp collection" -> Icons.Default.ChatBubbleOutline
                                else -> Icons.Default.Folder
                            },
                            contentDescription = null,
                            tint = when (title) {
                                "Recycle Bin" -> MaterialTheme.colorScheme.error
                                "Vault" -> MaterialTheme.colorScheme.secondary
                                else -> MaterialTheme.colorScheme.primary
                            },
                        )
                    }, onClick = {
                        when (title) {
                            "Favorites", "Memories", "People", "Places", "Downloads", "Archived", "Recycle Bin" -> onOpenLibrary(title)
                            "Vault" -> onOpenVault()
                            "Settings" -> onOpenSettings()
                            else -> onOpenSpecial(title)
                        }
                    })
                }
            }
        }
        }
    }
}

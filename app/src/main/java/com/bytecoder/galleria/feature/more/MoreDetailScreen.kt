package com.bytecoder.galleria.feature.more

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar
import com.bytecoder.galleria.feature.profile.ProfileScreen

/** Routes detail pages to their owning page implementation. */
@Composable
@androidx.compose.material3.ExperimentalMaterial3Api
fun MoreDetailScreen(title: String, onBack: () -> Unit, onAction: (String) -> Unit = {}, appContainer: AppContainer) {
    when (title) {
        "Profile" -> ProfileScreen(onBack = onBack, onAction = onAction, appContainer = appContainer)
        else -> DetailListScreen(title = title, onBack = onBack, onAction = onAction)
    }
}

@Composable
private fun DetailListScreen(title: String, onBack: () -> Unit, onAction: (String) -> Unit) {
    val rows = when (title) {
        "Help and support" -> listOf("Guides" to "Learn how Galleria works", "Contact support" to "We are here to help")
        else -> listOf("Version" to "Galleria 1.0", "What’s new" to "Latest improvements")
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        AppTopBar(title = title, onBack = onBack)
        rows.forEach { (rowTitle, subtitle) ->
            AppActionRow(rowTitle, subtitle = subtitle, onClick = { onAction(rowTitle) })
        }
    }
}

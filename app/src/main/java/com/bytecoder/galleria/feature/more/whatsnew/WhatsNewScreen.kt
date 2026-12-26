package com.bytecoder.galleria.feature.more.whatsnew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun WhatsNewScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        AppTopBar(title = "What’s new", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "The latest from Galleria",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
            AppActionRow("A calmer gallery", "Explore the new Aura Lens visual system")
            AppActionRow("Faster navigation", "Move between your collections with ease")
            AppActionRow("Private by design", "Vault and app lock improvements")
        }
    }
}

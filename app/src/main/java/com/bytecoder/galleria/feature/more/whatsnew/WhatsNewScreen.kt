package com.bytecoder.galleria.feature.more.whatsnew

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppActionRow
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun WhatsNewScreen(onBack: () -> Unit) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppTopBar(title = "What’s new", onBack = onBack)
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text("The latest from Galleria", modifier = Modifier.padding(vertical = 12.dp))
            AppActionRow("A calmer gallery", "Explore the new Aura Lens visual system")
            AppActionRow("Faster navigation", "Move between your collections with ease")
            AppActionRow("Private by design", "Vault and app lock improvements")
        }
    }
}

package com.bytecoder.galleria.feature.permissions

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PermissionScreen(hasAccess: Boolean, permissionDenied: Boolean, onContinue: () -> Unit, onOpenSettings: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Bring your memories together", style = MaterialTheme.typography.headlineMedium)
        Text(when { permissionDenied -> "Media access was denied. Allow photo and video access to show your gallery. You can retry or open app settings."; hasAccess -> "Media access is partially available. You can continue now or grant the remaining access in Settings."; else -> "Galleria needs photo and video access to build your calm, organized gallery." }, modifier = Modifier.padding(top = 12.dp, bottom = 28.dp))
        Button(onClick = onContinue) { Text(if (hasAccess) "Continue with available media" else "Allow access") }
        if (permissionDenied || hasAccess) OutlinedButton(onClick = onOpenSettings, modifier = Modifier.padding(top = 10.dp)) { Text("Manage access") }
        Text("Back", modifier = Modifier.padding(top = 20.dp).clickable(onClick = onBack))
    }
}

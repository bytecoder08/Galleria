package com.bytecoder.galleria.feature.splash

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.ui.components.AppLogo

@Composable
fun SplashScreen(onContinue: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        AppLogo(Modifier.size(112.dp)); Text("Galleria", style = MaterialTheme.typography.displayMedium); Text("MEMORIES UNLOCKED", color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 8.dp)); Button(onClick = onContinue, modifier = Modifier.padding(top = 32.dp)) { Text("Continue") }
    }
}

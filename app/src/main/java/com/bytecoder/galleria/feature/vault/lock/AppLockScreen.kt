package com.bytecoder.galleria.feature.vault.lock

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.bytecoder.galleria.core.di.AppContainer
import com.bytecoder.galleria.feature.vault.lock.AppLockViewModel
import com.bytecoder.galleria.feature.vault.lock.AppLockViewModelFactory
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bytecoder.galleria.core.ui.components.AppTopBar

@Composable
fun AppLockScreen(appContainer: AppContainer, onBack: () -> Unit, allowChange: Boolean = true, onSuccess: () -> Unit = onBack) {
    val viewModel: AppLockViewModel = viewModel(factory = AppLockViewModelFactory(appContainer.setAppLockPinUseCase, appContainer.verifyAppLockPinUseCase))
    var pin by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var changingPin by rememberSaveable { mutableStateOf(false) }
    var failedAttempts by rememberSaveable { mutableStateOf(0) }
    val hasPin = appContainer.hasAppLockPin
    val verifying = hasPin && !changingPin
    fun addDigit(digit: String) {
        if (pin.length < 4) { pin += digit; message = null }
    }
    fun submit() {
        if (verifying) {
            if (viewModel.isValid(pin)) {
                if (allowChange) { changingPin = true; pin = ""; confirmation = ""; failedAttempts = 0 }
                else onSuccess()
            } else {
                failedAttempts++
                pin = ""
                message = if (failedAttempts >= 5) "Too many attempts. Try again later." else "Incorrect PIN"
            }
        } else if (pin.length == 4 && pin == confirmation) {
            viewModel.savePin(pin)
            onSuccess()
        } else message = "PINs must match and contain 4 digits"
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AppTopBar(title = "Vault", onBack = onBack, modifier = Modifier.padding(horizontal = 0.dp))
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp)) {
            Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer) { Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(18.dp).size(34.dp)) }
            Text(if (changingPin) "Choose a new PIN" else if (verifying) "Enter your PIN" else "Create your vault PIN", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 14.dp))
            Text("Keep your media private", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 16.dp)) {
                repeat(4) { index -> Surface(shape = CircleShape, color = if (index < pin.length) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.size(10.dp)) {} }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp)) }
            if (!verifying) {
                Text("Confirm PIN", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(4) { index -> Surface(shape = CircleShape, color = if (index < confirmation.length) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceContainerHighest, modifier = Modifier.size(8.dp)) {} }
                }
            }
            PinPad(onDigit = ::addDigit, onBackspace = { if (pin.isNotEmpty()) pin = pin.dropLast(1) }, onSubmit = ::submit)
            if (verifying) Text("Forgot PIN? Reset it from App Lock settings", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 14.dp))
        }
    }
}

@Composable
private fun PinPad(onDigit: (String) -> Unit, onBackspace: () -> Unit, onSubmit: () -> Unit) {
    val rows = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("", "0", "back"))
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                row.forEach { key ->
                    if (key == "back") IconButton(onClick = onBackspace, modifier = Modifier.size(54.dp)) { Icon(Icons.Default.Backspace, contentDescription = "Delete digit") }
                    else if (key.isBlank()) Modifier.size(54.dp)
                    else Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.size(54.dp).clickable { onDigit(key) }) { BoxCenter { Text(key, style = MaterialTheme.typography.titleMedium) } }
                }
            }
        }
        Text("Continue", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clickable(onClick = onSubmit).padding(10.dp))
    }
}

@Composable
private fun BoxCenter(content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center, modifier = Modifier.size(54.dp)) { content() }
}
